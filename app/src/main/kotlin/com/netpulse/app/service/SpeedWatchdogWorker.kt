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

/** Low-frequency WorkManager watchdog to recover the monitor service if killed by OEM power managers. */
class SpeedWatchdogWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val app = applicationContext as? NetPulseApp ?: return Result.success()
    val enabled = app.container.settingsRepository.settings.first().monitoringEnabled
    val running = app.container.stateHolder.state.value.isRunning
    if (enabled && !running && NotificationFactory.hasNotificationPermission(applicationContext)) {
      runCatching { app.container.serviceController.start() }
    }
    return Result.success()
  }

  companion object {
    private const val WORK_NAME = "netpulse_service_watchdog"

    fun scheduleIfEnabled(context: Context) {
      val request = PeriodicWorkRequestBuilder<SpeedWatchdogWorker>(6, TimeUnit.HOURS).build()
      WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        WORK_NAME,
        ExistingPeriodicWorkPolicy.KEEP,
        request,
      )
    }
  }
}
