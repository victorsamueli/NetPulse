package com.netpulse.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.netpulse.app.NetPulseApp
import com.netpulse.app.data.LiveMonitorState
import com.netpulse.app.domain.AppSettings
import com.netpulse.app.domain.AppSortOrder
import com.netpulse.app.domain.AppUsage
import com.netpulse.app.domain.DailyUsage
import com.netpulse.app.domain.DisplayMode
import com.netpulse.app.domain.HistoryRange
import com.netpulse.app.domain.IndicatorMode
import com.netpulse.app.domain.NumberBase
import com.netpulse.app.domain.SpeedTestPhase
import com.netpulse.app.domain.SpeedTestResult
import com.netpulse.app.domain.SpeedTestState
import com.netpulse.app.domain.ThemeMode
import com.netpulse.app.domain.UnitType
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
  private val container = (application as NetPulseApp).container

  val liveState: StateFlow<LiveMonitorState> = container.stateHolder.state
  val settingsOrNull: StateFlow<AppSettings?> = container.settingsRepository.settings
    .map<AppSettings, AppSettings?> { it }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000L),
      initialValue = null,
    )
  val settings: StateFlow<AppSettings> = container.settingsRepository.settings.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000L),
    initialValue = AppSettings(),
  )

  val isSpeedTestAvailable: Boolean = container.speedTestClient.isAvailable
  val speedTestUnavailableReason: String? = container.speedTestClient.unavailableReason

  private val _speedTestState = MutableStateFlow(SpeedTestState())
  val speedTestState: StateFlow<SpeedTestState> = _speedTestState.asStateFlow()

  private val _speedTestHistory = MutableStateFlow<List<SpeedTestResult>>(emptyList())
  val speedTestHistory: StateFlow<List<SpeedTestResult>> = _speedTestHistory.asStateFlow()

  private val _historyRange = MutableStateFlow(HistoryRange.SEVEN_DAYS)
  val historyRange: StateFlow<HistoryRange> = _historyRange.asStateFlow()

  private val _historyEntries = MutableStateFlow<List<DailyUsage>>(emptyList())
  val historyEntries: StateFlow<List<DailyUsage>> = _historyEntries.asStateFlow()

  private val _appUsage = MutableStateFlow<List<AppUsage>>(emptyList())
  val appUsage: StateFlow<List<AppUsage>> = _appUsage.asStateFlow()

  private val _appQuery = MutableStateFlow("")
  val appQuery: StateFlow<String> = _appQuery.asStateFlow()

  private val _appSort = MutableStateFlow(AppSortOrder.TOTAL)
  val appSort: StateFlow<AppSortOrder> = _appSort.asStateFlow()

  private val _showSystemApps = MutableStateFlow(false)
  val showSystemApps: StateFlow<Boolean> = _showSystemApps.asStateFlow()

  private val _hasUsageAccess = MutableStateFlow(container.usageStatsReader.hasUsageAccess())
  val hasUsageAccess: StateFlow<Boolean> = _hasUsageAccess.asStateFlow()

  private var speedTestJob: Job? = null

  init {
    refreshLinkAndUsage()
    refreshSpeedTestHistory()
  }

  fun refreshPermissions() {
    _hasUsageAccess.value = container.usageStatsReader.hasUsageAccess()
  }

  fun refreshLinkAndUsage() {
    viewModelScope.launch {
      _hasUsageAccess.value = container.usageStatsReader.hasUsageAccess()
      container.stateHolder.updateLinkInfo(container.linkInfoProvider.read())
      if (_hasUsageAccess.value) {
        val today = container.usageStatsReader.readDailyUsage()
        container.stateHolder.updateTodayUsage(today)
        container.database.upsertDailyUsage(today)
      }
    }
  }

  fun setMonitoring(enabled: Boolean) {
    viewModelScope.launch {
      container.settingsRepository.setMonitoringEnabled(enabled)
      val mode = settings.value.indicatorMode
      if (mode == IndicatorMode.ZERO_NOTIFICATION) {
        // NetPulseAccessibilityService observes monitoringEnabled directly; keep FGS stopped.
        container.serviceController.stop()
      } else {
        if (enabled) container.serviceController.start() else container.serviceController.stop()
      }
    }
  }

  fun resetPeaks() = container.stateHolder.resetPeaks()

  // --- Speed Test (M-Lab NDT7) ---
  fun startSpeedTest() {
    if (!isSpeedTestAvailable) return
    speedTestJob?.cancel()
    val transport = container.linkInfoProvider.read().transport
    speedTestJob = viewModelScope.launch {
      container.speedTestClient.runTest(transport).collect { st ->
        _speedTestState.value = st
        if (st.phase == SpeedTestPhase.DONE && st.result != null) {
          container.database.insertSpeedTest(st.result)
          refreshSpeedTestHistory()
        }
      }
    }
  }

  fun cancelSpeedTest() {
    speedTestJob?.cancel()
    _speedTestState.value = SpeedTestState()
  }

  fun acceptMlabConsent() {
    viewModelScope.launch { container.settingsRepository.setMlabConsentAccepted(true) }
  }

  fun refreshSpeedTestHistory() {
    viewModelScope.launch {
      _speedTestHistory.value = container.database.getSpeedTests()
    }
  }

  fun deleteSpeedTest(id: Long) {
    viewModelScope.launch {
      container.database.deleteSpeedTest(id)
      refreshSpeedTestHistory()
    }
  }

  // --- History ---
  fun selectHistoryRange(range: HistoryRange) {
    _historyRange.value = range
    loadHistory(range)
  }

  fun loadHistory(range: HistoryRange = _historyRange.value) {
    viewModelScope.launch {
      _hasUsageAccess.value = container.usageStatsReader.hasUsageAccess()
      val entries = if (_hasUsageAccess.value) {
        container.usageStatsReader.readRecentDays(range.days)
      } else {
        container.database.getDailyUsageSince(range.days)
      }
      _historyEntries.value = entries
    }
  }

  fun buildHistoryCsv(): String = container.database.exportUsageToCsv(_historyEntries.value)

  // --- Per-App Usage ---
  fun loadAppUsage() {
    viewModelScope.launch {
      _hasUsageAccess.value = container.usageStatsReader.hasUsageAccess()
      if (_hasUsageAccess.value) {
        _appUsage.value = container.usageStatsReader.readPerAppUsage(days = 30)
      }
    }
  }

  fun setAppQuery(q: String) {
    _appQuery.value = q
  }

  fun setAppSort(order: AppSortOrder) {
    _appSort.value = order
  }

  fun setShowSystemApps(show: Boolean) {
    _showSystemApps.value = show
  }

  // --- Settings ---
  fun setDisplayMode(mode: DisplayMode) = viewModelScope.launch { container.settingsRepository.setDisplayMode(mode) }
  fun setUnitType(type: UnitType) = viewModelScope.launch { container.settingsRepository.setUnitType(type) }
  fun setNumberBase(base: NumberBase) = viewModelScope.launch { container.settingsRepository.setNumberBase(base) }
  fun setDecimalPrecision(d: Int) = viewModelScope.launch { container.settingsRepository.setDecimalPrecision(d) }
  fun setRefreshIntervalMs(ms: Long) = viewModelScope.launch { container.settingsRepository.setRefreshIntervalMs(ms) }
  fun setSmoothing(enabled: Boolean) = viewModelScope.launch { container.settingsRepository.setSmoothingEnabled(enabled) }
  fun setPauseOnScreenOff(enabled: Boolean) = viewModelScope.launch { container.settingsRepository.setPauseOnScreenOff(enabled) }
  fun setHideWhenOffline(enabled: Boolean) = viewModelScope.launch { container.settingsRepository.setHideWhenOffline(enabled) }
  fun setIdleHideBps(bps: Long) = viewModelScope.launch { container.settingsRepository.setIdleHideBytesPerSec(bps) }
  fun setShowOnLockScreen(show: Boolean) = viewModelScope.launch { container.settingsRepository.setShowOnLockScreen(show) }
  fun setShowDailySummary(show: Boolean) = viewModelScope.launch { container.settingsRepository.setShowDailySummary(show) }
  fun setBoldStatusIcon(bold: Boolean) = viewModelScope.launch { container.settingsRepository.setBoldStatusIcon(bold) }
  fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { container.settingsRepository.setThemeMode(mode) }
  fun setDynamicColor(enabled: Boolean) = viewModelScope.launch { container.settingsRepository.setDynamicColor(enabled) }
  fun setDailyMobileCapMb(capMb: Long) = viewModelScope.launch { container.settingsRepository.setDailyMobileCapMb(capMb) }
  fun setBillingCycleDay(day: Int) = viewModelScope.launch { container.settingsRepository.setBillingCycleDay(day) }
  fun setGuidedTourCompleted(completed: Boolean) = viewModelScope.launch {
    container.settingsRepository.setGuidedTourCompleted(completed)
  }
  fun setIndicatorMode(mode: IndicatorMode) = viewModelScope.launch {
    container.settingsRepository.setIndicatorMode(mode)
    if (mode == IndicatorMode.ZERO_NOTIFICATION && settings.value.overlayOffsetX <= 0) {
      // Place cleanly beside the clock on first switch to Zero-Notification mode.
      container.settingsRepository.setOverlayOffsetX(148)
    }
    val enabled = settings.value.monitoringEnabled
    if (mode == IndicatorMode.ZERO_NOTIFICATION) {
      container.serviceController.stop()
    } else if (enabled) {
      container.serviceController.start()
    }
  }
  fun setOverlayLocked(locked: Boolean) = viewModelScope.launch {
    container.settingsRepository.setOverlayLocked(locked)
  }
  fun setOverlayTextSizeSp(sizeSp: Float) = viewModelScope.launch {
    container.settingsRepository.setOverlayTextSizeSp(sizeSp)
  }
  fun setOverlayOffsetX(offsetX: Int) = viewModelScope.launch {
    container.settingsRepository.setOverlayOffsetX(offsetX)
  }
  fun setOverlayOffsetY(offsetY: Int) = viewModelScope.launch {
    container.settingsRepository.setOverlayOffsetY(offsetY)
  }
  fun setOverlayShowBackground(show: Boolean) = viewModelScope.launch {
    container.settingsRepository.setOverlayShowBackground(show)
  }
  fun resetOverlayPosition() = viewModelScope.launch {
    container.settingsRepository.setOverlayOffsetX(0)
    container.settingsRepository.setOverlayOffsetY(6)
  }
  fun setKeepAliveInBackground(enabled: Boolean) = viewModelScope.launch {
    container.settingsRepository.setKeepAliveInBackground(enabled)
  }

  fun getElapsedNowMs(): Long = container.clock.elapsedRealtimeMs()
}
