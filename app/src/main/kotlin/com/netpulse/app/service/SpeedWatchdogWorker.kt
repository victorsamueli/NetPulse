package com.netpulse.app.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.netpulse.app.NetPulseApp
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/** WorkManager watchdog to recover the monitor service if stopped by aggressive OEM power managers. */
class SpeedWatchdogWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val app = applicationContext as? NetPulseApp ?: return Result.success()
    val settings = app.container.settingsRepository.settings.first()
    val running = app.container.stateHolder.state.value.isRunning
    if (settings.monitoringEnabled && settings.keepAliveInBackground &&
      settings.indicatorMode != com.netpulse.app.domain.IndicatorMode.ZERO_NOTIFICATION &&
      !running &&
      NotificationFactory.hasNotificationPermission(applicationContext)
    ) {
      runCatching { app.container.serviceController.start() }
    }
    return Result.success()
  }

  companion object {
    private const val WORK_NAME = "netpulse_service_watchdog"

    fun scheduleIfEnabled(context: Context, aggressive: Boolean = true) {
      val intervalMinutes = if (aggressive) 15L else 360L
      val request = PeriodicWorkRequestBuilder<SpeedWatchdogWorker>(
        intervalMinutes,
        TimeUnit.MINUTES,
      ).build()
      WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        WORK_NAME,
        ExistingPeriodicWorkPolicy.UPDATE,
        request,
      )
    }
  }
}
