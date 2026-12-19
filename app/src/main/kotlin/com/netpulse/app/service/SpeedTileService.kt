package com.netpulse.app.service

import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.netpulse.app.NetPulseApp
import com.netpulse.app.domain.SpeedFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Quick Settings Tile showing live ↓/↑ speeds while the notification shade / options slider is open,
 * and toggling NetPulse monitoring on tap.
 */
class SpeedTileService : TileService() {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var observeJob: Job? = null

  override fun onStartListening() {
    super.onStartListening()
    val app = applicationContext as NetPulseApp
    observeJob?.cancel()
    observeJob = scope.launch {
      combine(
        app.container.stateHolder.state,
        app.container.settingsRepository.settings,
      ) { live, settings -> live to settings }.collect { (live, settings) ->
        qsTile?.let { tile ->
          if (live.isRunning) {
            val down = SpeedFormatter.formatCompact(live.currentSample.downloadBytesPerSec, settings.unitType, settings.numberBase)
            val up = SpeedFormatter.formatCompact(live.currentSample.uploadBytesPerSec, settings.unitType, settings.numberBase)
            val compactPair = "↓$down  ↑$up"
            tile.state = Tile.STATE_ACTIVE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
              tile.label = "NetPulse"
              tile.subtitle = compactPair
            } else {
              tile.label = compactPair
            }
          } else {
            tile.state = Tile.STATE_INACTIVE
            tile.label = "NetPulse"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
              tile.subtitle = "Off"
            }
          }
          tile.updateTile()
        }
      }
    }
  }

  override fun onStopListening() {
    observeJob?.cancel()
    observeJob = null
    super.onStopListening()
  }

  override fun onClick() {
    super.onClick()
    val app = applicationContext as NetPulseApp
    val currentlyRunning = app.container.stateHolder.state.value.isRunning
    val nextEnabled = !currentlyRunning
    scope.launch(Dispatchers.IO) {
      app.container.settingsRepository.setMonitoringEnabled(nextEnabled)
      val mode = app.container.settingsRepository.settings.first().indicatorMode
      if (mode != com.netpulse.app.domain.IndicatorMode.ZERO_NOTIFICATION) {
        if (nextEnabled) app.container.serviceController.start() else app.container.serviceController.stop()
      } else {
        app.container.serviceController.stop()
      }
    }
    qsTile?.let { tile ->
      tile.state = if (nextEnabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        tile.subtitle = if (nextEnabled) "Starting…" else "Off"
      }
      tile.updateTile()
    }
  }

  companion object {
    fun requestTileUpdate(context: Context) {
      runCatching {
        requestListeningState(context, ComponentName(context, SpeedTileService::class.java))
      }
    }
  }
}
