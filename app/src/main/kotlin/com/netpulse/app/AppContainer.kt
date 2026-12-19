package com.netpulse.app

import android.content.Context
import com.netpulse.app.data.LinkInfoProvider
import com.netpulse.app.data.NetPulseDatabase
import com.netpulse.app.data.SettingsRepository
import com.netpulse.app.data.SpeedStateHolder
import com.netpulse.app.data.UsageStatsReader
import com.netpulse.app.domain.ElapsedClock
import com.netpulse.app.domain.SpeedTestClient
import com.netpulse.app.domain.SystemElapsedClock
import com.netpulse.app.service.SpeedServiceController
import com.netpulse.app.speedtest.SpeedTestProvider

/** Lightweight manual DI container (avoids Hilt/KSP overhead while keeping components testable). */
class AppContainer(context: Context) {
  private val appContext = context.applicationContext

  val clock: ElapsedClock = SystemElapsedClock()
  val settingsRepository = SettingsRepository(appContext)
  val stateHolder = SpeedStateHolder()
  val database = NetPulseDatabase(appContext)
  val usageStatsReader = UsageStatsReader(appContext)
  val linkInfoProvider = LinkInfoProvider(appContext)
  val serviceController = SpeedServiceController(appContext)
  val speedTestClient: SpeedTestClient = SpeedTestProvider.create()
}
