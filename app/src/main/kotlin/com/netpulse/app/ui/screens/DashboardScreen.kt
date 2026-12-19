package com.netpulse.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.netpulse.app.data.LiveMonitorState
import com.netpulse.app.domain.AppSettings
import com.netpulse.app.domain.SpeedFormatter
import com.netpulse.app.domain.SpeedSample
import com.netpulse.app.ui.theme.DownloadAccent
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
  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Header + Start/Stop action
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column {
        Text("NetPulse", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
          text = when {
            !live.isRunning -> "Monitor stopped"
            live.isScreenPaused -> "Paused (screen off)"
            !live.linkInfo.isConnected -> "Offline — waiting for network"
            else -> "Live in status bar · ${settings.refreshIntervalMs} ms"
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Button(
        onClick = { onToggleMonitoring(!live.isRunning) },
        colors = ButtonDefaults.buttonColors(
          containerColor = if (live.isRunning) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primary,
          contentColor = if (live.isRunning) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimary,
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.onGloballyPositioned { coords ->
          onStartButtonBounds(coords.boundsInRoot())
        },
      ) {
        Icon(
          imageVector = if (live.isRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(if (live.isRunning) "Stop" else "Start")
      }
    }

    if (!hasNotificationPermission) {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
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

    // Hero Download / Upload cards
    val (dlVal, dlUnit) = SpeedFormatter.formatParts(
      live.currentSample.downloadBytesPerSec,
      settings.unitType,
      settings.numberBase,
      settings.decimalPrecision,
    )
    val (ulVal, ulUnit) = SpeedFormatter.formatParts(
      live.currentSample.uploadBytesPerSec,
      settings.unitType,
      settings.numberBase,
      settings.decimalPrecision,
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      SpeedMetricCard(
        modifier = Modifier.weight(1f),
        label = "Download",
        value = dlVal,
        unit = dlUnit,
        peakText = "Peak ${SpeedFormatter.formatFull(live.peakDownloadBps, settings.unitType, settings.numberBase, settings.decimalPrecision)}",
        accent = DownloadAccent,
        icon = Icons.Rounded.ArrowDownward,
        onClick = onResetPeaks,
      )
      SpeedMetricCard(
        modifier = Modifier.weight(1f),
        label = "Upload",
        value = ulVal,
        unit = ulUnit,
        peakText = "Peak ${SpeedFormatter.formatFull(live.peakUploadBps, settings.unitType, settings.numberBase, settings.decimalPrecision)}",
        accent = UploadAccent,
        icon = Icons.Rounded.ArrowUpward,
        onClick = onResetPeaks,
      )
    }

    // Live Waveform card
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
      shape = RoundedCornerShape(20.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Live Throughput", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
          val sessionMs = if (live.isRunning && live.sessionStartElapsedMs > 0L) {
            (elapsedNowMs - live.sessionStartElapsedMs).coerceAtLeast(0L)
          } else 0L
          Text(
            "Session ${SpeedFormatter.formatDuration(sessionMs)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Spacer(Modifier.height(10.dp))
        SpeedWaveformChart(
          samples = live.waveform,
          modifier = Modifier.fillMaxWidth().height(120.dp),
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
          LegendDot("Download", DownloadAccent)
          LegendDot("Upload", UploadAccent)
        }
      }
    }

    // Today's data usage summary
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
      shape = RoundedCornerShape(20.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Today's Usage", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          UsageMiniStat("Wi-Fi", SpeedFormatter.formatBytes(live.todayUsage.wifiTotal, settings.numberBase), WifiAccent)
          UsageMiniStat("Mobile", SpeedFormatter.formatBytes(live.todayUsage.mobileTotal, settings.numberBase), MobileAccent)
          UsageMiniStat("Total", SpeedFormatter.formatBytes(live.todayUsage.grandTotal, settings.numberBase), MaterialTheme.colorScheme.primary)
        }
      }
    }

    // Link Diagnostics Card
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
      shape = RoundedCornerShape(20.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

    Spacer(Modifier.height(8.dp))
  }
}

@Composable
private fun SpeedMetricCard(
  modifier: Modifier,
  label: String,
  value: String,
  unit: String,
  peakText: String,
  accent: Color,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  onClick: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    shape = RoundedCornerShape(20.dp),
    modifier = modifier.clickable { onClick() },
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = value,
          style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"),
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = unit,
          style = MaterialTheme.typography.labelMedium,
          color = accent,
          modifier = Modifier.padding(bottom = 5.dp),
        )
      }
      Text(
        text = peakText,
        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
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
private fun UsageMiniStat(label: String, value: String, color: Color) {
  Column {
    Text(label, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.SemiBold)
    Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Bold)
  }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Medium)
  }
}
