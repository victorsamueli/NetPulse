package com.netpulse.app.service

import android.content.ComponentName
import android.content.Context
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.netpulse.app.NetPulseApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Quick Settings Tile allowing instant start/stop of the NetPulse status-bar speed monitor. */
class SpeedTileService : TileService() {
  override fun onStartListening() {
    super.onStartListening()
    syncTileState()
  }

  override fun onClick() {
    super.onClick()
    val app = applicationContext as NetPulseApp
    val currentlyRunning = app.container.stateHolder.state.value.isRunning
    val nextEnabled = !currentlyRunning
    CoroutineScope(Dispatchers.IO).launch {
      app.container.settingsRepository.setMonitoringEnabled(nextEnabled)
    }
    if (nextEnabled) {
      app.container.serviceController.start()
    } else {
      app.container.serviceController.stop()
    }
    qsTile?.let { tile ->
      tile.state = if (nextEnabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
      tile.subtitle = if (nextEnabled) "Live" else "Off"
      tile.updateTile()
    }
  }

  private fun syncTileState() {
    val app = applicationContext as NetPulseApp
    val isRunning = app.container.stateHolder.state.value.isRunning
    qsTile?.let { tile ->
      tile.state = if (isRunning) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
      tile.subtitle = if (isRunning) "Live" else "Off"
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
