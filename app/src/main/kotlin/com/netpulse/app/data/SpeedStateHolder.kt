package com.netpulse.app.data

import com.netpulse.app.domain.DailyUsage
import com.netpulse.app.domain.LinkInfo
import com.netpulse.app.domain.SpeedSample
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate

data class LiveMonitorState(
  val isRunning: Boolean = false,
  val isScreenPaused: Boolean = false,
  val currentSample: SpeedSample = SpeedSample.ZERO,
  val peakDownloadBps: Long = 0L,
  val peakUploadBps: Long = 0L,
  val sessionStartElapsedMs: Long = 0L,
  val waveform: List<SpeedSample> = emptyList(),
  val linkInfo: LinkInfo = LinkInfo(),
  val todayUsage: DailyUsage = DailyUsage(LocalDate.now().toString(), 0L, 0L, 0L, 0L),
)

/** Single shared state bridge between [SpeedMonitorService] and Compose ViewModels. */
class SpeedStateHolder(private val maxWaveformPoints: Int = 60) {
  private val _state = MutableStateFlow(LiveMonitorState())
  val state: StateFlow<LiveMonitorState> = _state.asStateFlow()

  fun markStarted(startElapsedMs: Long) {
    _state.update {
      it.copy(
        isRunning = true,
        isScreenPaused = false,
        sessionStartElapsedMs = startElapsedMs,
        peakDownloadBps = 0L,
        peakUploadBps = 0L,
        waveform = emptyList(),
      )
    }
  }

  fun markStopped() {
    _state.update {
      it.copy(
        isRunning = false,
        isScreenPaused = false,
        currentSample = SpeedSample.ZERO,
      )
    }
  }

  fun setScreenPaused(paused: Boolean) {
    _state.update { it.copy(isScreenPaused = paused) }
  }

  fun publishSample(sample: SpeedSample) {
    _state.update { current ->
      val nextWave = (current.waveform + sample).takeLast(maxWaveformPoints)
      current.copy(
        currentSample = sample,
        peakDownloadBps = maxOf(current.peakDownloadBps, sample.downloadBytesPerSec),
        peakUploadBps = maxOf(current.peakUploadBps, sample.uploadBytesPerSec),
        waveform = nextWave,
      )
    }
  }

  fun resetPeaks() {
    _state.update { it.copy(peakDownloadBps = 0L, peakUploadBps = 0L) }
  }

  fun updateLinkInfo(info: LinkInfo) {
    _state.update { it.copy(linkInfo = info) }
  }

  fun updateTodayUsage(usage: DailyUsage) {
    _state.update { it.copy(todayUsage = usage) }
  }
}
