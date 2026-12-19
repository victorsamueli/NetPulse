package com.netpulse.app.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class SpeedServiceController(private val context: Context) {
  fun start() {
    val intent = Intent(context, SpeedMonitorService::class.java).apply {
      action = SpeedMonitorService.ACTION_START
    }
    ContextCompat.startForegroundService(context, intent)
  }

  fun stop() {
    val intent = Intent(context, SpeedMonitorService::class.java).apply {
      action = SpeedMonitorService.ACTION_STOP
    }
    context.stopService(intent)
  }
}
