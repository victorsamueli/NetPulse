package com.netpulse.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.netpulse.app.domain.AppSettings
import com.netpulse.app.domain.DisplayMode
import com.netpulse.app.domain.NumberBase
import com.netpulse.app.domain.SpeedSample
import com.netpulse.app.domain.ThemeMode
import com.netpulse.app.domain.UnitType
import com.netpulse.app.service.SpeedIconRenderer
import com.netpulse.app.ui.PermissionHelper

@Composable
fun SettingsScreen(
  settings: AppSettings,
  isSpeedTestAvailable: Boolean,
  onSetDisplayMode: (DisplayMode) -> Unit,
  onSetUnitType: (UnitType) -> Unit,
  onSetNumberBase: (NumberBase) -> Unit,
  onSetPrecision: (Int) -> Unit,
  onSetRefreshInterval: (Long) -> Unit,
  onSetSmoothing: (Boolean) -> Unit,
  onSetPauseScreenOff: (Boolean) -> Unit,
  onSetHideOffline: (Boolean) -> Unit,
  onSetIdleHideBps: (Long) -> Unit,
  onSetLockScreen: (Boolean) -> Unit,
  onSetDailySummary: (Boolean) -> Unit,
  onSetBoldIcon: (Boolean) -> Unit,
  onSetThemeMode: (ThemeMode) -> Unit,
  onSetDynamicColor: (Boolean) -> Unit,
  onSetDailyCapMb: (Long) -> Unit,
  onOpenFeedback: () -> Unit = {},
  onReplayTour: () -> Unit = {},
) {
  val context = LocalContext.current
  val renderer = remember { SpeedIconRenderer() }
  val sample = remember { SpeedSample(downloadBytesPerSec = 1_450_000L, uploadBytesPerSec = 320_000L, elapsedMs = 0L) }
  val previewColor = Color.White.toArgb()
  val previewBitmap = remember(
    settings.displayMode,
    settings.unitType,
    settings.numberBase,
    settings.boldStatusIcon,
  ) {
    renderer.renderPreview(sample, settings, previewColor).asImageBitmap()
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Text("Settings", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

    // Live Status-Bar Icon Preview
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
      shape = RoundedCornerShape(20.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Status-Bar Icon Preview", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1A1D21), RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text("14:32", color = Color.White, style = MaterialTheme.typography.labelLarge)
          Box(
            modifier = Modifier
              .size(28.dp)
              .background(Color(0xFF2B3038), RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center,
          ) {
            Image(bitmap = previewBitmap, contentDescription = "Live icon preview", modifier = Modifier.size(24.dp))
          }
          Spacer(Modifier.weight(1f))
          Text("5G  88%", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelMedium)
        }

        Text("Icon Content", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          DisplayMode.entries.forEach { mode ->
            FilterChip(
              selected = settings.displayMode == mode,
              onClick = { onSetDisplayMode(mode) },
              label = { Text(mode.label) },
            )
          }
        }
        SwitchRow("Bold icon text", "Improves legibility on small screens", settings.boldStatusIcon, onSetBoldIcon)
      }
    }

    // Units & Sampling
    SettingsSection("Units & Sampling") {
      Text("Speed Unit", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        UnitType.entries.forEach { u ->
          FilterChip(selected = settings.unitType == u, onClick = { onSetUnitType(u) }, label = { Text(u.label) })
        }
      }
      if (settings.unitType == UnitType.BYTES) {
        Text("Number Base", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          NumberBase.entries.forEach { b ->
            FilterChip(selected = settings.numberBase == b, onClick = { onSetNumberBase(b) }, label = { Text(b.label) })
          }
        }
      }
      Text("Decimals", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(0, 1, 2).forEach { d ->
          FilterChip(selected = settings.decimalPrecision == d, onClick = { onSetPrecision(d) }, label = { Text("$d") })
        }
      }
      Text("Refresh Interval", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(500L to "0.5s", 1000L to "1s", 2000L to "2s", 5000L to "5s").forEach { (ms, label) ->
          FilterChip(
            selected = settings.refreshIntervalMs == ms,
            onClick = { onSetRefreshInterval(ms) },
            label = { Text(label) },
          )
        }
      }
      SwitchRow("Smooth speed readings", "Reduces jitter with EMA filtering", settings.smoothingEnabled, onSetSmoothing)
    }

    // Battery & Visibility
    SettingsSection("Battery & Notification") {
      SwitchRow("Pause when screen is off", "Saves battery while idle", settings.pauseOnScreenOff, onSetPauseScreenOff)
      SwitchRow("Hide icon when offline", "Swap to quiet icon with no connection", settings.hideWhenOffline, onSetHideOffline)
      SwitchRow("Show on lock screen", "Display speed notification when locked", settings.showOnLockScreen, onSetLockScreen)
      SwitchRow("Daily usage in notification", "Show today's Wi-Fi & mobile totals", settings.showDailySummaryInNotification, onSetDailySummary)

      Text("Idle Hide Threshold", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(0L to "Off", 1024L to "1 KB/s", 10240L to "10 KB/s").forEach { (bps, label) ->
          FilterChip(
            selected = settings.idleHideBytesPerSec == bps,
            onClick = { onSetIdleHideBps(bps) },
            label = { Text(label) },
          )
        }
      }
    }

    // Daily Mobile Data Cap Alert
    SettingsSection("Daily Mobile Data Alert") {
      Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(0L to "Off", 500L to "500 MB", 1024L to "1 GB", 2048L to "2 GB", 5120L to "5 GB").forEach { (mb, label) ->
          FilterChip(
            selected = settings.dailyMobileCapMb == mb,
            onClick = { onSetDailyCapMb(mb) },
            label = { Text(label) },
          )
        }
      }
      Text(
        "Sends quiet alerts at 75%, 90%, and 100% of your daily mobile limit.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    // Appearance
    SettingsSection("Appearance") {
      Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ThemeMode.entries.forEach { mode ->
          FilterChip(selected = settings.themeMode == mode, onClick = { onSetThemeMode(mode) }, label = { Text(mode.label) })
        }
      }
      SwitchRow("Material You dynamic color", "Match system wallpaper palette (Android 12+)", settings.dynamicColor, onSetDynamicColor)
    }

    // Permissions & Reliability
    SettingsSection("Permissions & Reliability") {
      ActionRow(
        icon = Icons.Rounded.BatteryChargingFull,
        title = "Battery optimization",
        subtitle = if (PermissionHelper.isIgnoringBatteryOptimizations(context)) "Unrestricted (recommended)" else "Tap to disable restrictions",
        onClick = { PermissionHelper.openBatteryOptimizationSettings(context) },
      )
      HorizontalDivider()
      ActionRow(
        icon = Icons.Rounded.Notifications,
        title = "Notification settings",
        subtitle = "Adjust channel importance or quietness",
        onClick = { PermissionHelper.openAppNotificationSettings(context) },
      )
      HorizontalDivider()
      ActionRow(
        icon = Icons.Rounded.Security,
        title = "Usage access",
        subtitle = "Needed for Wi-Fi, mobile & per-app history",
        onClick = { PermissionHelper.openUsageAccessSettings(context) },
      )
    }

    // Support & Feedback
    SettingsSection("Support & Feedback") {
      ActionRow(
        icon = Icons.Rounded.Feedback,
        title = "Send Suggestion / Report Bug",
        subtitle = "Opens a pre-filled GitHub Issue (victorsamueli/NetPulse)",
        onClick = onOpenFeedback,
      )
      HorizontalDivider()
      ActionRow(
        icon = Icons.AutoMirrored.Rounded.HelpOutline,
        title = "Replay Guided Tour",
        subtitle = "Walk through the app options again",
        onClick = onReplayTour,
      )
    }

    // Build / Privacy info
    Text(
      text = if (isSpeedTestAvailable) {
        "NetPulse Full Build · Passive monitor is 100% offline; INTERNET is used only when you run an M-Lab NDT7 speed test."
      } else {
        "NetPulse Offline Build (F-Droid) · Contains NO INTERNET permission and zero network code."
      },
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(horizontal = 4.dp),
    )
    Spacer(Modifier.height(12.dp))
  }
}

@Composable
private fun SettingsSection(title: String, content: @Composable () -> Unit) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    shape = RoundedCornerShape(20.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
      content()
    }
  }
}

@Composable
private fun SwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) },
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}

@Composable
private fun ActionRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}
