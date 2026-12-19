package com.netpulse.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.netpulse.app.NetPulseApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Restarts [SpeedMonitorService] after device reboot or app update when previously enabled. */
class BootReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
      intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
    ) return

    val pending = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val app = context.applicationContext as NetPulseApp
        val settings = app.container.settingsRepository.settings.first()
        if (settings.monitoringEnabled &&
          settings.indicatorMode != com.netpulse.app.domain.IndicatorMode.ZERO_NOTIFICATION
        ) {
          app.container.serviceController.start()
          SpeedWatchdogWorker.scheduleIfEnabled(context, settings.keepAliveInBackground)
        }
      } finally {
        pending.finish()
      }
    }
  }
}
