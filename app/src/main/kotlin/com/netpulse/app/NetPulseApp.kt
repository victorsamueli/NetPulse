package com.netpulse.app

import android.app.Application
import com.netpulse.app.service.NotificationFactory
import com.netpulse.app.service.SpeedWatchdogWorker

class NetPulseApp : Application() {
  lateinit var container: AppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    container = AppContainer(this)
    NotificationFactory.ensureChannels(this)
    SpeedWatchdogWorker.scheduleIfEnabled(this)
  }
}
