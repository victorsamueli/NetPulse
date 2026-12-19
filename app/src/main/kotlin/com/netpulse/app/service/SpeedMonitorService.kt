package com.netpulse.app.service

import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.TrafficStats
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.netpulse.app.NetPulseApp
import com.netpulse.app.domain.AppSettings
import com.netpulse.app.domain.SpeedCalculator
import com.netpulse.app.domain.SpeedFormatter
import com.netpulse.app.domain.SpeedSample
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Battery-aware, zero-allocation foreground service showing live upload/download speed.
 * - Uses FOREGROUND_SERVICE_TYPE_SPECIAL_USE (no Android 15 6h dataSync cap)
 * - Uses monotonic elapsedRealtime via [SpeedCalculator]
 * - Reuses a single 96×96 ALPHA_8 bitmap in [SpeedIconRenderer]
 * - Pauses sampling on ACTION_SCREEN_OFF and resumes immediately on ACTION_SCREEN_ON
 * - Guards every notify() call with POST_NOTIFICATIONS check
 */
class SpeedMonitorService : Service() {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private val calculator = SpeedCalculator()
  private val iconRenderer = SpeedIconRenderer()

  private lateinit var nm: NotificationManager
  private lateinit var cm: ConnectivityManager

  @Volatile private var currentSettings = AppSettings()
  @Volatile private var isScreenOn = true
  @Volatile private var isOnline = true
  @Volatile private var idleSinceMs: Long? = null
  private var lastUsageRefreshMs = 0L
  private var lastAlertDateIso: String? = null
  private var lastAlertTier = 0

  private var samplingJob: Job? = null
  private var settingsJob: Job? = null
  private var offlineGraceJob: Job? = null

  private val screenReceiver = object : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
      val container = (application as NetPulseApp).container
      when (intent.action) {
        Intent.ACTION_SCREEN_OFF -> {
          isScreenOn = false
          if (currentSettings.pauseOnScreenOff) {
            calculator.reset()
            container.stateHolder.setScreenPaused(true)
          }
        }
        Intent.ACTION_SCREEN_ON -> {
          isScreenOn = true
          container.stateHolder.setScreenPaused(false)
          calculator.reset()
        }
      }
    }
  }

  private val networkCallback = object : ConnectivityManager.NetworkCallback() {
    override fun onAvailable(network: Network) {
      offlineGraceJob?.cancel()
      isOnline = true
      refreshLinkInfo()
    }

    override fun onLost(network: Network) {
      offlineGraceJob?.cancel()
      offlineGraceJob = scope.launch {
        delay(NETWORK_TRANSITION_GRACE_MS)
        val info = (application as NetPulseApp).container.linkInfoProvider.read()
        isOnline = info.isConnected
        (application as NetPulseApp).container.stateHolder.updateLinkInfo(info)
      }
    }
  }

  override fun onCreate() {
    super.onCreate()
    nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
    isScreenOn = pm.isInteractive

    NotificationFactory.ensureChannels(this)
    registerScreenReceiver()
    runCatching { cm.registerDefaultNetworkCallback(networkCallback) }

    val container = (application as NetPulseApp).container
    settingsJob = scope.launch {
      container.settingsRepository.settings.collect { settings ->
        currentSettings = settings
      }
    }
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (intent?.action == ACTION_STOP) {
      scope.launch {
        (application as NetPulseApp).container.settingsRepository.setMonitoringEnabled(false)
      }
      stopSelf()
      return START_NOT_STICKY
    }

    val container = (application as NetPulseApp).container
    val initialNotification = NotificationFactory.buildSpeedNotification(
      context = this,
      renderer = iconRenderer,
      sample = SpeedSample.ZERO,
      settings = currentSettings,
      todayUsage = container.stateHolder.state.value.todayUsage,
      isOffline = false,
    )

    val fgType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
    } else 0

    ServiceCompat.startForeground(
      this,
      NotificationFactory.SPEED_NOTIFICATION_ID,
      initialNotification,
      fgType,
    )

    container.stateHolder.markStarted(container.clock.elapsedRealtimeMs())
    refreshLinkInfo()
    startSamplingLoop()
    SpeedTileService.requestTileUpdate(this)
    return START_STICKY
  }

  private fun startSamplingLoop() {
    if (samplingJob?.isActive == true) return
    val container = (application as NetPulseApp).container

    samplingJob = scope.launch {
      while (isActive) {
        val settings = currentSettings
        val nowMs = container.clock.elapsedRealtimeMs()

        // Pause polling while screen is off when enabled.
        if (!isScreenOn && settings.pauseOnScreenOff) {
          delay(1_000L)
          continue
        }

        // Periodically refresh Wi-Fi/Mobile totals from NetworkStatsManager + persist to SQLite.
        if (nowMs - lastUsageRefreshMs >= USAGE_REFRESH_INTERVAL_MS) {
          lastUsageRefreshMs = nowMs
          refreshLinkInfo()
          val today = container.usageStatsReader.readDailyUsage()
          container.stateHolder.updateTodayUsage(today)
          container.database.upsertDailyUsage(today)
          checkDailyMobileCap(settings, today.mobileTotal)
        }

        val sample = if (isOnline) {
          calculator.onSample(
            rxBytes = TrafficStats.getTotalRxBytes(),
            txBytes = TrafficStats.getTotalTxBytes(),
            elapsedMs = nowMs,
            smoothing = settings.smoothingEnabled,
          )
        } else {
          calculator.reset()
          SpeedSample.ZERO.copy(elapsedMs = nowMs)
        }

        container.stateHolder.publishSample(sample)

        // Track idle duration for optional idle-hide.
        val isIdle = if (settings.idleHideBytesPerSec > 0L) {
          val below = sample.totalBytesPerSec < settings.idleHideBytesPerSec
          if (below) {
            if (idleSinceMs == null) idleSinceMs = nowMs
            (nowMs - (idleSinceMs ?: nowMs)) >= settings.idleHideDelaySec * 1_000L
          } else {
            idleSinceMs = null
            false
          }
        } else {
          idleSinceMs = null
          false
        }

        if (NotificationFactory.hasNotificationPermission(this@SpeedMonitorService)) {
          val notification = NotificationFactory.buildSpeedNotification(
            context = this@SpeedMonitorService,
            renderer = iconRenderer,
            sample = sample,
            settings = settings,
            todayUsage = container.stateHolder.state.value.todayUsage,
            isOffline = (!isOnline && settings.hideWhenOffline) || isIdle,
          )
          nm.notify(NotificationFactory.SPEED_NOTIFICATION_ID, notification)
        }

        delay(settings.refreshIntervalMs.coerceIn(500L, 5_000L))
      }
    }
  }

  private fun refreshLinkInfo() {
    val container = (application as NetPulseApp).container
    val info = container.linkInfoProvider.read()
    isOnline = info.isConnected
    container.stateHolder.updateLinkInfo(info)
  }

  private fun checkDailyMobileCap(settings: AppSettings, mobileUsedBytes: Long) {
    val capMb = settings.dailyMobileCapMb
    if (capMb <= 0L) return
    val capBytes = capMb * 1024L * 1024L
    val today = LocalDate.now().toString()
    if (lastAlertDateIso != today) {
      lastAlertDateIso = today
      lastAlertTier = 0
    }
    val pct = (mobileUsedBytes * 100L / capBytes).toInt()
    val tier = when {
      pct >= 100 -> 100
      pct >= 90 -> 90
      pct >= 75 -> 75
      else -> 0
    }
    if (tier > lastAlertTier && NotificationFactory.hasNotificationPermission(this)) {
      lastAlertTier = tier
      val msg = "Used ${SpeedFormatter.formatBytes(mobileUsedBytes, settings.numberBase)} " +
        "of your ${capMb} MB daily mobile limit ($pct%)."
      nm.notify(
        NotificationFactory.CAP_ALERT_NOTIFICATION_ID,
        NotificationFactory.buildCapAlertNotification(this, "Mobile Data Alert ($tier%)", msg),
      )
    }
  }

  private fun registerScreenReceiver() {
    val filter = IntentFilter().apply {
      addAction(Intent.ACTION_SCREEN_OFF)
      addAction(Intent.ACTION_SCREEN_ON)
    }
    ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
  }

  override fun onDestroy() {
    samplingJob?.cancel()
    settingsJob?.cancel()
    offlineGraceJob?.cancel()
    runCatching { unregisterReceiver(screenReceiver) }
    runCatching { cm.unregisterNetworkCallback(networkCallback) }
    (application as NetPulseApp).container.stateHolder.markStopped()
    SpeedTileService.requestTileUpdate(this)
    scope.cancel()
    super.onDestroy()
  }

  override fun onBind(intent: Intent?): IBinder? = null

  companion object {
    const val ACTION_START = "com.netpulse.app.action.START"
    const val ACTION_STOP = "com.netpulse.app.action.STOP"
    private const val NETWORK_TRANSITION_GRACE_MS = 2_000L
    private const val USAGE_REFRESH_INTERVAL_MS = 60_000L
  }
}
