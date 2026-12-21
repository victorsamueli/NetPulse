package com.netpulse.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import com.netpulse.app.service.NotificationFactory
import com.netpulse.app.ui.MainViewModel
import com.netpulse.app.ui.PermissionHelper
import com.netpulse.app.ui.components.DefaultNetPulseTourSteps
import com.netpulse.app.ui.components.FeedbackDialog
import com.netpulse.app.ui.components.GuidedTourOverlay
import com.netpulse.app.ui.screens.AppsScreen
import com.netpulse.app.ui.screens.DashboardScreen
import com.netpulse.app.ui.screens.HistoryScreen
import com.netpulse.app.ui.screens.SettingsScreen
import com.netpulse.app.ui.screens.SpeedTestScreen
import com.netpulse.app.ui.theme.NetPulseTheme

private enum class NavTab(val label: String, val icon: ImageVector) {
  DASHBOARD("Live", Icons.Rounded.Dashboard),
  SPEEDTEST("Test", Icons.Rounded.Speed),
  HISTORY("History", Icons.Rounded.History),
  APPS("Apps", Icons.Rounded.Apps),
  SETTINGS("Settings", Icons.Rounded.Settings),
}

class MainActivity : ComponentActivity() {
  private val vm: MainViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    setContent {
      val context = LocalContext.current
      val settingsOrNull by vm.settingsOrNull.collectAsState()
      val settings = settingsOrNull ?: com.netpulse.app.domain.AppSettings()
      val live by vm.liveState.collectAsState()
      val testState by vm.speedTestState.collectAsState()
      val testHistory by vm.speedTestHistory.collectAsState()
      val historyRange by vm.historyRange.collectAsState()
      val historyEntries by vm.historyEntries.collectAsState()
      val appUsage by vm.appUsage.collectAsState()
      val appQuery by vm.appQuery.collectAsState()
      val appSort by vm.appSort.collectAsState()
      val showSystemApps by vm.showSystemApps.collectAsState()
      val hasUsageAccess by vm.hasUsageAccess.collectAsState()

      var selectedTab by rememberSaveable { mutableIntStateOf(0) }
      var hasNotifPerm by remember { mutableStateOf(NotificationFactory.hasNotificationPermission(context)) }
      var showFeedbackDialog by remember { mutableStateOf(false) }
      var tourActive by rememberSaveable { mutableStateOf(false) }
      var tourStep by rememberSaveable { mutableIntStateOf(0) }
      var tourAutoChecked by rememberSaveable { mutableStateOf(false) }
      val tourAnchors = remember { mutableStateMapOf<String, Rect>() }

      LaunchedEffect(settingsOrNull) {
        val loaded = settingsOrNull
        if (loaded != null && !tourAutoChecked) {
          tourAutoChecked = true
          if (!loaded.guidedTourCompleted) {
            selectedTab = 0
            tourStep = 0
            tourActive = true
          }
        }
      }

      val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
      ) { granted ->
        hasNotifPerm = granted
      }

      val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv"),
      ) { uri ->
        if (uri != null) {
          runCatching {
            contentResolver.openOutputStream(uri)?.use { out ->
              out.write(vm.buildHistoryCsv().toByteArray(Charsets.UTF_8))
            }
          }
        }
      }

      LaunchedEffect(selectedTab) {
        hasNotifPerm = NotificationFactory.hasNotificationPermission(context)
        vm.refreshPermissions()
        when (NavTab.entries[selectedTab]) {
          NavTab.HISTORY -> vm.loadHistory()
          NavTab.APPS -> vm.loadAppUsage()
          NavTab.SPEEDTEST -> vm.refreshSpeedTestHistory()
          else -> Unit
        }
      }

      NetPulseTheme(themeMode = settings.themeMode) {
        Box {
          Scaffold(
            bottomBar = {
              NavigationBar {
                NavTab.entries.forEachIndexed { idx, tab ->
                  val anchorKey = when (tab) {
                    NavTab.DASHBOARD -> "tab_live"
                    NavTab.SPEEDTEST -> "tab_test"
                    NavTab.HISTORY -> "tab_history"
                    NavTab.APPS -> "tab_apps"
                    NavTab.SETTINGS -> "tab_settings"
                  }
                  NavigationBarItem(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                    label = { Text(tab.label) },
                    modifier = Modifier.onGloballyPositioned { coords ->
                      tourAnchors[anchorKey] = coords.boundsInRoot()
                    },
                  )
                }
              }
            },
          ) { padding ->
            Box(modifier = Modifier.padding(padding)) {
              when (NavTab.entries[selectedTab]) {
                NavTab.DASHBOARD -> DashboardScreen(
                  live = live,
                  settings = settings,
                  hasNotificationPermission = hasNotifPerm,
                  elapsedNowMs = vm.getElapsedNowMs(),
                  onToggleMonitoring = { enable ->
                    if (enable && !hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                      notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    vm.setMonitoring(enable)
                  },
                  onRequestNotifications = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                      notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                      PermissionHelper.openAppNotificationSettings(context)
                    }
                  },
                  onResetPeaks = vm::resetPeaks,
                  onRefreshLink = vm::refreshLinkAndUsage,
                  onStartButtonBounds = { rect -> tourAnchors["start_button"] = rect },
                )

                NavTab.SPEEDTEST -> SpeedTestScreen(
                  isAvailable = vm.isSpeedTestAvailable,
                  unavailableReason = vm.speedTestUnavailableReason,
                  state = testState,
                  history = testHistory,
                  consentAccepted = settings.mlabConsentAccepted,
                  onAcceptConsent = vm::acceptMlabConsent,
                  onStartTest = vm::startSpeedTest,
                  onCancelTest = vm::cancelSpeedTest,
                  onDeleteHistoryItem = vm::deleteSpeedTest,
                )

                NavTab.HISTORY -> HistoryScreen(
                  range = historyRange,
                  entries = historyEntries,
                  settings = settings,
                  hasUsageAccess = hasUsageAccess,
                  onSelectRange = vm::selectHistoryRange,
                  onRequestUsageAccess = { PermissionHelper.openUsageAccessSettings(context) },
                  onExportCsv = { csvLauncher.launch("netpulse_usage_${historyRange.label.lowercase()}.csv") },
                )

                NavTab.APPS -> AppsScreen(
                  apps = appUsage,
                  query = appQuery,
                  sortOrder = appSort,
                  showSystemApps = showSystemApps,
                  hasUsageAccess = hasUsageAccess,
                  settings = settings,
                  onQueryChange = vm::setAppQuery,
                  onSortChange = vm::setAppSort,
                  onToggleSystemApps = vm::setShowSystemApps,
                  onRequestUsageAccess = { PermissionHelper.openUsageAccessSettings(context) },
                )

                NavTab.SETTINGS -> SettingsScreen(
                  settings = settings,
                  isSpeedTestAvailable = vm.isSpeedTestAvailable,
                  onSetDisplayMode = vm::setDisplayMode,
                  onSetUnitType = vm::setUnitType,
                  onSetNumberBase = vm::setNumberBase,
                  onSetPrecision = vm::setDecimalPrecision,
                  onSetRefreshInterval = vm::setRefreshIntervalMs,
                  onSetSmoothing = vm::setSmoothing,
                  onSetPauseScreenOff = vm::setPauseOnScreenOff,
                  onSetHideOffline = vm::setHideWhenOffline,
                  onSetIdleHideBps = vm::setIdleHideBps,
                  onSetLockScreen = vm::setShowOnLockScreen,
                  onSetDailySummary = vm::setShowDailySummary,
                  onSetArrowStyle = vm::setArrowStyle,
                  onSetIconFontWeight = vm::setIconFontWeight,
                  onSetIconTextScale = vm::setIconTextScale,
                  onSetThemeMode = vm::setThemeMode,
                  onSetDailyCapMb = vm::setDailyMobileCapMb,
                  onOpenFeedback = { showFeedbackDialog = true },
                  onReplayTour = {
                    selectedTab = 0
                    tourStep = 0
                    tourActive = true
                  },
                  onSetIndicatorMode = vm::setIndicatorMode,
                  onSetOverlayLocked = vm::setOverlayLocked,
                  onSetOverlayTextSize = vm::setOverlayTextSizeSp,
                  onSetOverlayOffsetX = vm::setOverlayOffsetX,
                  onSetOverlayOffsetY = vm::setOverlayOffsetY,
                  onSetOverlayShowBackground = vm::setOverlayShowBackground,
                  onResetOverlayPosition = vm::resetOverlayPosition,
                  onSetKeepAlive = vm::setKeepAliveInBackground,
                )
              }
            }
          }

          if (tourActive) {
            GuidedTourOverlay(
              steps = DefaultNetPulseTourSteps,
              currentStepIndex = tourStep,
              anchors = tourAnchors,
              onNext = {
                if (tourStep < DefaultNetPulseTourSteps.lastIndex) {
                  tourStep++
                } else {
                  tourActive = false
                  vm.setGuidedTourCompleted(true)
                }
              },
              onBack = { if (tourStep > 0) tourStep-- },
              onSkip = {
                tourActive = false
                vm.setGuidedTourCompleted(true)
              },
            )
          }

          if (showFeedbackDialog) {
            FeedbackDialog(onDismiss = { showFeedbackDialog = false })
          }
        }
      }
    }
  }

  override fun onResume() {
    super.onResume()
    vm.refreshPermissions()
    vm.refreshLinkAndUsage()
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
  }
}
