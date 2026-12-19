package com.netpulse.app.service

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.TrafficStats
import android.os.PowerManager
import android.provider.Settings
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat
import com.netpulse.app.NetPulseApp
import com.netpulse.app.domain.AppSettings
import com.netpulse.app.domain.IndicatorMode
import com.netpulse.app.domain.SpeedCalculator
import com.netpulse.app.domain.SpeedSample
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Zero-Notification overlay engine powered by TYPE_ACCESSIBILITY_OVERLAY.
 *
 * Strict privacy: `accessibilityEventTypes=""` and `canRetrieveWindowContent="false"`.
 * This service NEVER reads screen content or app events — it exists purely to draw the live
 * speed indicator right next to the clock with ZERO notification cards in the shade.
 */
class NetPulseAccessibilityService : AccessibilityService() {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private val calculator = SpeedCalculator()

  private lateinit var overlayController: FloatingOverlayController
  private lateinit var cm: ConnectivityManager

  @Volatile private var currentSettings = AppSettings()
  @Volatile private var isScreenOn = true
  @Volatile private var isOnline = true
  @Volatile private var idleSinceMs: Long? = null
  private var lastUsageRefreshMs = 0L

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
            overlayController.update(SpeedSample.ZERO, currentSettings, visible = false)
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
        delay(2_000L)
        val info = (application as NetPulseApp).container.linkInfoProvider.read()
        isOnline = info.isConnected
        (application as NetPulseApp).container.stateHolder.updateLinkInfo(info)
      }
    }
  }

  override fun onServiceConnected() {
    super.onServiceConnected()
    val container = (application as NetPulseApp).container
    cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
    isScreenOn = pm.isInteractive

    overlayController = FloatingOverlayController(
      context = this,
      windowType = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
      anchorStart = true,
      onPositionChanged = { x, y ->
        scope.launch {
          container.settingsRepository.setOverlayOffsetX(x)
          container.settingsRepository.setOverlayOffsetY(y)
        }
      },
    )

    val filter = IntentFilter().apply {
      addAction(Intent.ACTION_SCREEN_OFF)
      addAction(Intent.ACTION_SCREEN_ON)
    }
    ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    runCatching { cm.registerDefaultNetworkCallback(networkCallback) }

    settingsJob = scope.launch {
      container.settingsRepository.settings.collect { settings ->
        currentSettings = settings
        val shouldRun = settings.monitoringEnabled && settings.indicatorMode == IndicatorMode.ZERO_NOTIFICATION
        if (shouldRun) {
          // Ensure no foreground-service notification card remains active.
          stopService(Intent(this@NetPulseAccessibilityService, SpeedMonitorService::class.java))
          if (samplingJob?.isActive != true) {
            container.stateHolder.markStarted(container.clock.elapsedRealtimeMs())
            refreshLinkInfo()
            startLoop()
          }
          overlayController.update(
            sample = container.stateHolder.state.value.currentSample,
            settings = settings,
            visible = isScreenOn || !settings.pauseOnScreenOff,
          )
        } else {
          samplingJob?.cancel()
          samplingJob = null
          overlayController.remove()
          if (settings.indicatorMode == IndicatorMode.ZERO_NOTIFICATION) {
            container.stateHolder.markStopped()
          }
        }
      }
    }
  }

  private fun startLoop() {
    val container = (application as NetPulseApp).container
    samplingJob = scope.launch {
      while (isActive) {
        val settings = currentSettings
        if (!settings.monitoringEnabled || settings.indicatorMode != IndicatorMode.ZERO_NOTIFICATION) {
          break
        }
        val nowMs = container.clock.elapsedRealtimeMs()
        if (!isScreenOn && settings.pauseOnScreenOff) {
          delay(1_000L)
          continue
        }

        if (nowMs - lastUsageRefreshMs >= 60_000L) {
          lastUsageRefreshMs = nowMs
          refreshLinkInfo()
          val today = container.usageStatsReader.readDailyUsage()
          container.stateHolder.updateTodayUsage(today)
          container.database.upsertDailyUsage(today)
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

        val hidden = (!isOnline && settings.hideWhenOffline) || isIdle
        overlayController.update(sample, settings, visible = !hidden)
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

  override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

  override fun onInterrupt() = Unit

  override fun onDestroy() {
    samplingJob?.cancel()
    settingsJob?.cancel()
    offlineGraceJob?.cancel()
    if (::overlayController.isInitialized) overlayController.remove()
    runCatching { unregisterReceiver(screenReceiver) }
    if (::cm.isInitialized) runCatching { cm.unregisterNetworkCallback(networkCallback) }
    scope.cancel()
    super.onDestroy()
  }

  companion object {
    fun isServiceEnabled(context: Context): Boolean {
      val expected = ComponentName(context, NetPulseAccessibilityService::class.java)
      val enabled = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
      ) ?: return false
      return enabled.split(':').any { item ->
        ComponentName.unflattenFromString(item) == expected
      }
    }
  }
}
