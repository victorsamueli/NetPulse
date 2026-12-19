package com.netpulse.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.netpulse.app.domain.AppSettings
import com.netpulse.app.domain.DisplayMode
import com.netpulse.app.domain.IndicatorMode
import com.netpulse.app.domain.NumberBase
import com.netpulse.app.domain.SpeedSample
import com.netpulse.app.domain.ThemeMode
import com.netpulse.app.domain.UnitType
import com.netpulse.app.service.SpeedIconRenderer
import com.netpulse.app.ui.AutoStartHelper
import com.netpulse.app.ui.PermissionHelper
import kotlin.math.roundToInt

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
  onSetIndicatorMode: (IndicatorMode) -> Unit = {},
  onSetOverlayLocked: (Boolean) -> Unit = {},
  onSetOverlayTextSize: (Float) -> Unit = {},
  onSetOverlayOffsetX: (Int) -> Unit = {},
  onSetOverlayOffsetY: (Int) -> Unit = {},
  onSetOverlayShowBackground: (Boolean) -> Unit = {},
  onResetOverlayPosition: () -> Unit = {},
  onSetKeepAlive: (Boolean) -> Unit = {},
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
      .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Column {
      Text("Settings", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
      Text(
        "Preferences & Customization",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    // APPEARANCE
    SectionLabel("APPEARANCE")
    SettingsCard {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PastelIconBadge(Icons.Rounded.Palette, Color(0xFF4F8CFF))
        Column {
          Text("App Theme", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
          Text("Choose System Default, Light, or Dark", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
      Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ThemeMode.entries.forEach { mode ->
          FilterChip(selected = settings.themeMode == mode, onClick = { onSetThemeMode(mode) }, label = { Text(mode.label) })
        }
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
      BadgedSwitchRow(
        icon = Icons.Rounded.ColorLens,
        tint = Color(0xFFA855F7),
        title = "Dynamic Color",
        subtitle = "Match system wallpaper palette (Android 12+)",
        checked = settings.dynamicColor,
        onCheckedChange = onSetDynamicColor,
      )
    }

    // STATUS BAR ICON
    SectionLabel("STATUS BAR ICON")
    SettingsCard {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(Color(0xFF151921), RoundedCornerShape(14.dp))
          .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text("14:32", color = Color.White, style = MaterialTheme.typography.labelLarge)
        Box(
          modifier = Modifier
            .size(30.dp)
            .background(Color(0xFF282E3A), RoundedCornerShape(7.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Image(bitmap = previewBitmap, contentDescription = "Live icon preview", modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.weight(1f))
        Text("5G  88%", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelMedium)
      }
      Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DisplayMode.entries.forEach { mode ->
          FilterChip(selected = settings.displayMode == mode, onClick = { onSetDisplayMode(mode) }, label = { Text(mode.label) })
        }
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
      Text("Indicator Mode", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        IndicatorMode.entries.forEach { mode ->
          FilterChip(selected = settings.indicatorMode == mode, onClick = { onSetIndicatorMode(mode) }, label = { Text(mode.label) })
        }
      }
      val isOverlayMode = settings.indicatorMode == IndicatorMode.FLOATING_PILL ||
        settings.indicatorMode == IndicatorMode.BOTH ||
        settings.indicatorMode == IndicatorMode.ZERO_NOTIFICATION
      if (isOverlayMode) {
        if (settings.indicatorMode == IndicatorMode.ZERO_NOTIFICATION) {
          val a11yEnabledState = androidx.compose.runtime.remember {
            androidx.compose.runtime.mutableStateOf(PermissionHelper.isAccessibilityEnabled(context))
          }
          androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
            a11yEnabledState.value = PermissionHelper.isAccessibilityEnabled(context)
          }
          val a11yEnabled = a11yEnabledState.value
          BadgedActionRow(
            icon = Icons.Rounded.Security,
            tint = if (a11yEnabled) Color(0xFF00C896) else Color(0xFFF59E0B),
            title = if (a11yEnabled) "Accessibility Service Active" else "Enable Accessibility Service",
            subtitle = if (a11yEnabled) {
              "Zero notification cards · screen content is never read"
            } else {
              "Tap to enable NetPulse Status-Bar Speed (Android 13+ sideloads: allow restricted settings in App Info → ⋮ first)"
            },
            onClick = { PermissionHelper.openAccessibilitySettings(context) },
          )
          if (!a11yEnabled) {
            TextButton(onClick = { PermissionHelper.openAppDetailsSettings(context) }) {
              Text("Open App Info (Restricted Settings)")
            }
          }
        } else {
          val overlayAllowed = PermissionHelper.canDrawOverlays(context)
          if (!overlayAllowed) {
            BadgedActionRow(
              icon = Icons.Rounded.Layers,
              tint = Color(0xFFF59E0B),
              title = "Grant Overlay Permission",
              subtitle = "Required to display the floating top-bar pill",
              onClick = { PermissionHelper.openOverlayPermissionSettings(context) },
            )
          }
        }
        BadgedSwitchRow(
          icon = Icons.Rounded.Layers,
          tint = Color(0xFF8B5CF6),
          title = "Show Pill Background",
          subtitle = "Off = plain text next to clock · On = rounded dark pill",
          checked = settings.overlayShowBackground,
          onCheckedChange = onSetOverlayShowBackground,
        )
        BadgedSwitchRow(
          icon = Icons.Rounded.Lock,
          tint = Color(0xFF4F8CFF),
          title = "Lock Pill Position",
          subtitle = if (settings.overlayLocked) "Unlock to drag along top bar" else "Drag directly on the status bar or use sliders below",
          checked = settings.overlayLocked,
          onCheckedChange = onSetOverlayLocked,
        )
        Column {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
              "Text Size: ${settings.overlayTextSizeSp.roundToInt()} sp",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onResetOverlayPosition) { Text("Reset Position") }
          }
          Slider(
            value = settings.overlayTextSizeSp,
            onValueChange = onSetOverlayTextSize,
            valueRange = 8f..14f,
            steps = 5,
          )
          val maxX = if (settings.indicatorMode == IndicatorMode.ZERO_NOTIFICATION) 800f else 420f
          val minX = if (settings.indicatorMode == IndicatorMode.ZERO_NOTIFICATION) 0f else -420f
          Text(
            "Horizontal Position (X): ${settings.overlayOffsetX} px",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Slider(
            value = settings.overlayOffsetX.toFloat().coerceIn(minX, maxX),
            onValueChange = { onSetOverlayOffsetX(it.roundToInt()) },
            valueRange = minX..maxX,
          )
          Text(
            "Vertical Position (Y): ${settings.overlayOffsetY} px",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Slider(
            value = settings.overlayOffsetY.toFloat().coerceIn(0f, 96f),
            onValueChange = { onSetOverlayOffsetY(it.roundToInt()) },
            valueRange = 0f..96f,
          )
        }
        Text(
          text = if (settings.indicatorMode == IndicatorMode.ZERO_NOTIFICATION) {
            "Zero-Notification mode shows NO NetPulse card and NO 'displaying over other apps' card in the shade."
          } else {
            "Floating Pill mode uses a minimal background notification. For zero shade cards, switch to Zero-Notification mode."
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
      BadgedSwitchRow(
        icon = Icons.Rounded.FormatBold,
        tint = Color(0xFF00C896),
        title = "Bold Icon Text",
        subtitle = "Improves legibility in the status bar",
        checked = settings.boldStatusIcon,
        onCheckedChange = onSetBoldIcon,
      )
    }

    // DISPLAY & SAMPLING
    SectionLabel("DISPLAY & SAMPLING")
    SettingsCard {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PastelIconBadge(Icons.Rounded.Speed, Color(0xFF10B981))
        Column {
          Text("Unit Display", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
          Text("Bytes/s vs Bits/s and number base", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
      Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        UnitType.entries.forEach { u ->
          FilterChip(selected = settings.unitType == u, onClick = { onSetUnitType(u) }, label = { Text(u.label) })
        }
      }
      if (settings.unitType == UnitType.BYTES) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          NumberBase.entries.forEach { b ->
            FilterChip(selected = settings.numberBase == b, onClick = { onSetNumberBase(b) }, label = { Text(b.label) })
          }
        }
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Decimals:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        listOf(0, 1, 2).forEach { d ->
          FilterChip(selected = settings.decimalPrecision == d, onClick = { onSetPrecision(d) }, label = { Text("$d") })
        }
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        listOf(500L to "0.5s", 1000L to "1s", 2000L to "2s", 5000L to "5s").forEach { (ms, label) ->
          FilterChip(selected = settings.refreshIntervalMs == ms, onClick = { onSetRefreshInterval(ms) }, label = { Text(label) })
        }
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
      BadgedSwitchRow(
        icon = Icons.Rounded.Tune,
        tint = Color(0xFF6366F1),
        title = "Smooth Readings",
        subtitle = "Reduces jitter with EMA filtering",
        checked = settings.smoothingEnabled,
        onCheckedChange = onSetSmoothing,
      )
    }

    // BATTERY & NOTIFICATION
    SectionLabel("BATTERY & NOTIFICATION")
    SettingsCard {
      BadgedSwitchRow(
        icon = Icons.Rounded.RocketLaunch,
        tint = Color(0xFF00C896),
        title = "Keep Alive After Closing App",
        subtitle = "Auto-restarts monitor if swiped from Recents",
        checked = settings.keepAliveInBackground,
        onCheckedChange = onSetKeepAlive,
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
      BadgedSwitchRow(
        icon = Icons.Rounded.PowerSettingsNew,
        tint = Color(0xFFF59E0B),
        title = "Pause When Screen Off",
        subtitle = "Saves battery while device sleeps",
        checked = settings.pauseOnScreenOff,
        onCheckedChange = onSetPauseScreenOff,
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
      BadgedSwitchRow(
        icon = Icons.Rounded.WifiOff,
        tint = Color(0xFF64748B),
        title = "Hide When Offline",
        subtitle = "Quiet icon when disconnected",
        checked = settings.hideWhenOffline,
        onCheckedChange = onSetHideOffline,
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
      BadgedSwitchRow(
        icon = Icons.Rounded.LockClock,
        tint = Color(0xFFEAB308),
        title = "Lock Screen Display",
        subtitle = "Show speed notification when locked",
        checked = settings.showOnLockScreen,
        onCheckedChange = onSetLockScreen,
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
      BadgedSwitchRow(
        icon = Icons.Rounded.Notifications,
        tint = Color(0xFFEC4899),
        title = "Daily Usage Summary",
        subtitle = "Show Wi-Fi & mobile totals in shade",
        checked = settings.showDailySummaryInNotification,
        onCheckedChange = onSetDailySummary,
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
      Text("Idle Hide Threshold", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(0L to "Off", 1024L to "1 KB/s", 10240L to "10 KB/s").forEach { (bps, label) ->
          FilterChip(selected = settings.idleHideBytesPerSec == bps, onClick = { onSetIdleHideBps(bps) }, label = { Text(label) })
        }
      }
    }

    // DATA ALERTS
    SectionLabel("DATA ALERTS")
    SettingsCard {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PastelIconBadge(Icons.Rounded.DataUsage, Color(0xFFFF8A3D))
        Column {
          Text("Daily Mobile Cap", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
          Text("Quiet alerts at 75%, 90%, and 100%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
      Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(0L to "Off", 500L to "500 MB", 1024L to "1 GB", 2048L to "2 GB", 5120L to "5 GB").forEach { (mb, label) ->
          FilterChip(selected = settings.dailyMobileCapMb == mb, onClick = { onSetDailyCapMb(mb) }, label = { Text(label) })
        }
      }
    }

    // SYSTEM & PERMISSIONS
    SectionLabel("SYSTEM")
    SettingsCard {
      BadgedActionRow(
        icon = Icons.Rounded.Security,
        tint = Color(0xFF0EA5E9),
        title = "Usage Access",
        subtitle = "Required for Wi-Fi, mobile & per-app history",
        onClick = { PermissionHelper.openUsageAccessSettings(context) },
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
      BadgedActionRow(
        icon = Icons.Rounded.BatteryChargingFull,
        tint = Color(0xFF22C55E),
        title = "Battery Optimization",
        subtitle = if (PermissionHelper.isIgnoringBatteryOptimizations(context)) "Unrestricted (recommended)" else "Tap to disable restrictions",
        onClick = { PermissionHelper.openBatteryOptimizationSettings(context) },
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
      BadgedActionRow(
        icon = Icons.Rounded.Notifications,
        tint = Color(0xFFEC4899),
        title = "Notification Settings",
        subtitle = "If hidden next to clock, enable status-bar icons / disable Hide silent notifications",
        onClick = { PermissionHelper.openAppNotificationSettings(context) },
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
      BadgedActionRow(
        icon = Icons.Rounded.RocketLaunch,
        tint = Color(0xFF8B5CF6),
        title = "OEM Auto-Start Settings",
        subtitle = "Whitelist NetPulse on Xiaomi, Oppo, Realme, Vivo, OnePlus & Samsung",
        onClick = { AutoStartHelper.openAutoStartSettings(context) },
      )
      Text(
        "Tip: Android automatically hides left-side notification icons while pulling down the shade. Add the NetPulse Quick Settings tile or enable Floating Pill mode to see speed during pull-down.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    // SUPPORT & FEEDBACK
    SectionLabel("SUPPORT & FEEDBACK")
    SettingsCard {
      BadgedActionRow(
        icon = Icons.Rounded.Feedback,
        tint = Color(0xFF4F8CFF),
        title = "Send Suggestion / Report Bug",
        subtitle = "Pre-filled GitHub Issue on victorsamueli/NetPulse",
        onClick = onOpenFeedback,
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
      BadgedActionRow(
        icon = Icons.AutoMirrored.Rounded.HelpOutline,
        tint = Color(0xFF00C896),
        title = "Replay Guided Tour",
        subtitle = "Walk through the app options again",
        onClick = onReplayTour,
      )
    }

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
private fun SectionLabel(text: String) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.9.sp),
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    fontWeight = FontWeight.SemiBold,
    modifier = Modifier.padding(start = 6.dp, top = 2.dp),
  )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = RoundedCornerShape(22.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      content()
    }
  }
}

@Composable
private fun PastelIconBadge(icon: ImageVector, tint: Color) {
  Box(
    modifier = Modifier
      .size(40.dp)
      .background(tint.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
    contentAlignment = Alignment.Center,
  ) {
    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
  }
}

@Composable
private fun BadgedSwitchRow(
  icon: ImageVector,
  tint: Color,
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) },
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    PastelIconBadge(icon, tint)
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}

@Composable
private fun BadgedActionRow(
  icon: ImageVector,
  tint: Color,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    PastelIconBadge(icon, tint)
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Icon(
      Icons.Rounded.ChevronRight,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(20.dp),
    )
  }
}
