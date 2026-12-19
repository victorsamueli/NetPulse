package com.netpulse.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.netpulse.app.R
import com.netpulse.app.data.LiveMonitorState
import com.netpulse.app.domain.AppSettings
import com.netpulse.app.domain.SpeedFormatter
import com.netpulse.app.domain.SpeedSample
import com.netpulse.app.domain.ThemeMode
import com.netpulse.app.ui.theme.DownloadAccent
import com.netpulse.app.ui.theme.HeroSlateDark
import com.netpulse.app.ui.theme.HeroSlateLight
import com.netpulse.app.ui.theme.MobileAccent
import com.netpulse.app.ui.theme.UploadAccent
import com.netpulse.app.ui.theme.WifiAccent

@Composable
fun DashboardScreen(
  live: LiveMonitorState,
  settings: AppSettings,
  hasNotificationPermission: Boolean,
  elapsedNowMs: Long,
  onToggleMonitoring: (Boolean) -> Unit,
  onRequestNotifications: () -> Unit,
  onResetPeaks: () -> Unit,
  onRefreshLink: () -> Unit,
  onStartButtonBounds: (Rect) -> Unit = {},
) {
  val isDark = when (settings.themeMode) {
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
  }
  val heroBg = if (isDark) HeroSlateDark else HeroSlateLight
  val cardBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
  val (totalVal, totalUnit) = SpeedFormatter.formatParts(
    live.currentSample.totalBytesPerSec,
    settings.unitType,
    settings.numberBase,
    settings.decimalPrecision,
  )
  val dlText = SpeedFormatter.formatFull(
    live.currentSample.downloadBytesPerSec,
    settings.unitType,
    settings.numberBase,
    settings.decimalPrecision,
  )
  val ulText = SpeedFormatter.formatFull(
    live.currentSample.uploadBytesPerSec,
    settings.unitType,
    settings.numberBase,
    settings.decimalPrecision,
  )

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Top Header — NetPulse app logo + name at top-left, power button at top-right (keeps tour anchor)
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = Color(0xFF0B1320),
          shadowElevation = 2.dp,
          modifier = Modifier.size(44.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Image(
              painter = painterResource(id = R.drawable.ic_launcher_background),
              contentDescription = null,
              modifier = Modifier.fillMaxSize(),
            )
            Image(
              painter = painterResource(id = R.drawable.ic_launcher_foreground),
              contentDescription = "NetPulse logo",
              modifier = Modifier.size(42.dp),
            )
          }
        }
        Column {
          Text(
            text = "NetPulse",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Real-time Monitor",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Surface(
        shape = CircleShape,
        color = if (live.isRunning) DownloadAccent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
          1.dp,
          if (live.isRunning) DownloadAccent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
          .size(48.dp)
          .onGloballyPositioned { coords -> onStartButtonBounds(coords.boundsInRoot()) }
          .clip(CircleShape)
          .clickable { onToggleMonitoring(!live.isRunning) },
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.PowerSettingsNew,
            contentDescription = if (live.isRunning) "Stop monitoring" else "Start monitoring",
            tint = if (live.isRunning) DownloadAccent else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(24.dp),
          )
        }
      }
    }

    if (!hasNotificationPermission) {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().clickable { onRequestNotifications() },
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(Icons.Rounded.NotificationsOff, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
          Column(modifier = Modifier.weight(1f)) {
            Text(
              "Notifications permission needed",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Text(
              "Tap to allow the persistent status-bar speed indicator.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
            )
          }
        }
      }
    }

    // Hero Speed Card (NetSpeedIndicator-inspired dark slate card with inner DL/UL pills)
    Surface(
      color = heroBg,
      shape = RoundedCornerShape(26.dp),
      shadowElevation = 2.dp,
      modifier = Modifier.fillMaxWidth().clickable { onResetPeaks() },
    ) {
      Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            color = Color.White.copy(alpha = 0.14f),
            shape = RoundedCornerShape(50),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Surface(
                color = when {
                  live.isRunning && !live.isScreenPaused -> DownloadAccent
                  live.isScreenPaused -> Color(0xFFF59E0B)
                  else -> Color.White.copy(alpha = 0.6f)
                },
                shape = CircleShape,
                modifier = Modifier.size(8.dp),
              ) {}
              Text(
                text = when {
                  !live.isRunning -> "STOPPED"
                  live.isScreenPaused -> "PAUSED"
                  !live.linkInfo.isConnected -> "OFFLINE"
                  else -> "LIVE SESSION"
                },
                color = Color.White,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
          Icon(
            imageVector = Icons.Rounded.GraphicEq,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.65f),
            modifier = Modifier.size(22.dp),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column {
            Text(
              "TOTAL SPEED",
              color = Color.White.copy(alpha = 0.72f),
              style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.9.sp),
              fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = totalVal,
                color = Color.White,
                style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = totalUnit,
                color = Color.White.copy(alpha = 0.82f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(bottom = 5.dp),
              )
            }
          }
          Surface(
            color = Color.White.copy(alpha = 0.14f),
            shape = CircleShape,
            modifier = Modifier.size(54.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.Speed,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(26.dp),
              )
            }
          }
        }

        // Inner Download / Upload tiles
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          HeroSubMetric(
            modifier = Modifier.weight(1f),
            label = "Download",
            value = dlText,
            icon = Icons.Rounded.ArrowDownward,
          )
          HeroSubMetric(
            modifier = Modifier.weight(1f),
            label = "Upload",
            value = ulText,
            icon = Icons.Rounded.ArrowUpward,
          )
        }

        val sessionMs = if (live.isRunning && live.sessionStartElapsedMs > 0L) {
          (elapsedNowMs - live.sessionStartElapsedMs).coerceAtLeast(0L)
        } else 0L
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text(
            "Peak ↓ ${SpeedFormatter.formatFull(live.peakDownloadBps, settings.unitType, settings.numberBase, settings.decimalPrecision)}",
            color = Color.White.copy(alpha = 0.7f),
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
          )
          Text(
            "Session ${SpeedFormatter.formatDuration(sessionMs)}",
            color = Color.White.copy(alpha = 0.7f),
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
          )
        }
      }
    }

    // Today's Usage Section Header
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text("Today's Usage", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
      Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(50),
        border = cardBorder,
      ) {
        Text(
          "Reset 12:00 AM",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
      }
    }

    // Total Usage + Circular Donut Ring Card
    val wifiBytes = live.todayUsage.wifiTotal
    val mobileBytes = live.todayUsage.mobileTotal
    val totalBytes = live.todayUsage.grandTotal
    val wifiShare = if (totalBytes > 0L) (wifiBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
    val sharePct = (wifiShare * 100f).toInt()
    val (totUsageVal, totUsageUnit) = splitValueAndUnit(SpeedFormatter.formatBytes(totalBytes, settings.numberBase))

    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
      shape = RoundedCornerShape(24.dp),
      border = cardBorder,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            "TOTAL USAGE",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
          )
          Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              totUsageVal,
              style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"),
              fontWeight = FontWeight.Bold,
            )
            Text(
              totUsageUnit,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(bottom = 4.dp),
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
              color = if (live.isRunning) DownloadAccent else MaterialTheme.colorScheme.outline,
              shape = CircleShape,
              modifier = Modifier.size(7.dp),
            ) {}
            Text(
              if (live.isRunning) "ACTIVE MONITORING" else "STANDBY",
              style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        DonutShareRing(
          wifiFraction = wifiShare,
          hasData = totalBytes > 0L,
          percentage = sharePct,
          modifier = Modifier.size(104.dp),
        )
      }
    }

    // Two softly tinted Wi-Fi / Mobile breakdown cards
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      TintedUsageCard(
        modifier = Modifier.weight(1f),
        label = "Wi-Fi",
        formatted = SpeedFormatter.formatBytes(wifiBytes, settings.numberBase),
        accent = WifiAccent,
        icon = Icons.Rounded.Wifi,
      )
      TintedUsageCard(
        modifier = Modifier.weight(1f),
        label = "Mobile",
        formatted = SpeedFormatter.formatBytes(mobileBytes, settings.numberBase),
        accent = MobileAccent,
        icon = Icons.Rounded.CellTower,
      )
    }

    // Live Throughput Waveform Card
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
      shape = RoundedCornerShape(24.dp),
      border = cardBorder,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(18.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Live Throughput", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
          Text(
            "${settings.refreshIntervalMs} ms",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Spacer(Modifier.height(10.dp))
        SpeedWaveformChart(
          samples = live.waveform,
          modifier = Modifier.fillMaxWidth().height(110.dp),
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
          LegendDot("Download", DownloadAccent)
          LegendDot("Upload", UploadAccent)
        }
      }
    }

    // Link Diagnostics Card
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
      shape = RoundedCornerShape(24.dp),
      border = cardBorder,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
              imageVector = when (live.linkInfo.transport) {
                "Wi-Fi" -> Icons.Rounded.Wifi
                "Mobile" -> Icons.Rounded.CellTower
                else -> Icons.Rounded.WifiOff
              },
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Text("Link Diagnostics", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            if (live.linkInfo.isVpnActive) {
              Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(8.dp),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                  Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(12.dp))
                  Text("VPN", style = MaterialTheme.typography.labelSmall)
                }
              }
            }
          }
          IconButton(onClick = onRefreshLink, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh link info", modifier = Modifier.size(18.dp))
          }
        }

        val info = live.linkInfo
        DiagnosticRow("Connection", listOf(info.transport, info.networkName).filter { it.isNotBlank() }.joinToString(" · "))
        if (info.linkDownMbps > 0 || info.linkUpMbps > 0) {
          DiagnosticRow("Negotiated Link", "↓ ${info.linkDownMbps} Mbps  ↑ ${info.linkUpMbps} Mbps")
        }
        if (info.frequencyLabel.isNotBlank()) {
          DiagnosticRow("Band", info.frequencyLabel)
        }
        info.signalDbm?.let { rssi ->
          DiagnosticRow("Signal (RSSI)", "$rssi dBm")
        }
      }
    }

    Spacer(Modifier.height(6.dp))
  }
}

@Composable
private fun HeroSubMetric(
  modifier: Modifier,
  label: String,
  value: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
) {
  Surface(
    color = Color.White.copy(alpha = 0.11f),
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier
          .size(34.dp)
          .background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
      }
      Column {
        Text(label, color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.labelSmall)
        Text(
          value,
          color = Color.White,
          style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

@Composable
private fun DonutShareRing(
  wifiFraction: Float,
  hasData: Boolean,
  percentage: Int,
  modifier: Modifier = Modifier,
) {
  val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
  Box(contentAlignment = Alignment.Center, modifier = modifier) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val stroke = Stroke(width = 18f, cap = StrokeCap.Butt)
      drawArc(trackColor, startAngle = 0f, sweepAngle = 360f, useCenter = false, style = stroke)
      if (hasData) {
        val wifiSweep = 360f * wifiFraction
        val mobSweep = 360f * (1f - wifiFraction)
        if (wifiSweep > 0f) {
          drawArc(WifiAccent, startAngle = -90f, sweepAngle = wifiSweep, useCenter = false, style = stroke)
        }
        if (mobSweep > 0f) {
          drawArc(MobileAccent, startAngle = -90f + wifiSweep, sweepAngle = mobSweep, useCenter = false, style = stroke)
        }
      }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text("TODAY", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text(
        if (hasData) "$percentage%" else "0%",
        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
        fontWeight = FontWeight.Bold,
      )
      Text("WI-FI", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@Composable
private fun TintedUsageCard(
  modifier: Modifier,
  label: String,
  formatted: String,
  accent: Color,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
) {
  val (value, unit) = splitValueAndUnit(formatted)
  Card(
    colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.08f)),
    shape = RoundedCornerShape(22.dp),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.18f)),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Surface(color = accent, shape = CircleShape, modifier = Modifier.size(7.dp)) {}
          Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
        }
        Icon(icon, contentDescription = null, tint = accent.copy(alpha = 0.45f), modifier = Modifier.size(22.dp))
      }
      Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          value,
          style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
          fontWeight = FontWeight.Bold,
        )
        Text(
          unit,
          style = MaterialTheme.typography.labelMedium,
          color = accent,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.padding(bottom = 3.dp),
        )
      }
    }
  }
}

private fun splitValueAndUnit(formatted: String): Pair<String, String> {
  val parts = formatted.trim().split(" ")
  return if (parts.size >= 2) parts[0] to parts[1] else formatted to ""
}

@Composable
private fun SpeedWaveformChart(samples: List<SpeedSample>, modifier: Modifier = Modifier) {
  val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    for (i in 1..3) {
      val y = h * i / 4f
      drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
    }
    if (samples.size < 2) return@Canvas

    val maxVal = samples.maxOf { maxOf(it.downloadBytesPerSec, it.uploadBytesPerSec) }
      .coerceAtLeast(1024L).toFloat()
    val stepX = w / (samples.size - 1).coerceAtLeast(1)

    fun drawSeries(color: Color, selector: (SpeedSample) -> Long, fill: Boolean) {
      val linePath = Path()
      samples.forEachIndexed { idx, s ->
        val x = idx * stepX
        val y = h - (selector(s).toFloat() / maxVal) * (h * 0.9f)
        if (idx == 0) linePath.moveTo(x, y) else linePath.lineTo(x, y)
      }
      if (fill) {
        val fillPath = Path().apply {
          addPath(linePath)
          lineTo(w, h)
          lineTo(0f, h)
          close()
        }
        drawPath(
          fillPath,
          brush = Brush.verticalGradient(listOf(color.copy(alpha = 0.25f), Color.Transparent)),
        )
      }
      drawPath(linePath, color = color, style = Stroke(width = 4f, cap = StrokeCap.Round))
    }

    drawSeries(UploadAccent, { it.uploadBytesPerSec }, fill = false)
    drawSeries(DownloadAccent, { it.downloadBytesPerSec }, fill = true)
  }
}

@Composable
private fun LegendDot(label: String, color: Color) {
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    Surface(color = color, shape = RoundedCornerShape(4.dp), modifier = Modifier.size(10.dp)) {}
    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Medium)
  }
}
