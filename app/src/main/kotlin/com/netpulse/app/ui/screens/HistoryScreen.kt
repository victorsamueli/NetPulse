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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.netpulse.app.domain.AppSettings
import com.netpulse.app.domain.DailyUsage
import com.netpulse.app.domain.HistoryRange
import com.netpulse.app.domain.SpeedFormatter
import com.netpulse.app.ui.theme.MobileAccent
import com.netpulse.app.ui.theme.WifiAccent

@Composable
fun HistoryScreen(
  range: HistoryRange,
  entries: List<DailyUsage>,
  settings: AppSettings,
  hasUsageAccess: Boolean,
  onSelectRange: (HistoryRange) -> Unit,
  onRequestUsageAccess: () -> Unit,
  onExportCsv: () -> Unit,
) {
  val totalWifi = entries.sumOf { it.wifiTotal }
  val totalMobile = entries.sumOf { it.mobileTotal }
  val grandTotal = totalWifi + totalMobile

  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text("Usage History", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
          Text(
            "Wi-Fi & mobile totals",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(onClick = onExportCsv, enabled = entries.isNotEmpty()) {
          Icon(Icons.Rounded.FileDownload, contentDescription = "Export CSV")
        }
      }
    }

    if (!hasUsageAccess) {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
          modifier = Modifier.fillMaxWidth().clickable { onRequestUsageAccess() },
          shape = RoundedCornerShape(16.dp),
        ) {
          Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.Lock, contentDescription = null)
            Column {
              Text("Grant Usage Access", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
              Text(
                "Required for accurate Wi-Fi & mobile history. For sideloaded APKs on Android 13+, tap App Info → ⋮ → Allow restricted settings if greyed out.",
                style = MaterialTheme.typography.bodySmall,
              )
            }
          }
        }
      }
    }

    item {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HistoryRange.entries.forEach { r ->
          FilterChip(
            selected = range == r,
            onClick = { onSelectRange(r) },
            label = { Text(r.label) },
          )
        }
      }
    }

    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
              Text("Total", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(
                SpeedFormatter.formatBytes(grandTotal, settings.numberBase),
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                "Wi-Fi ${SpeedFormatter.formatBytes(totalWifi, settings.numberBase)}",
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = WifiAccent,
              )
              Text(
                "Mobile ${SpeedFormatter.formatBytes(totalMobile, settings.numberBase)}",
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = MobileAccent,
              )
            }
          }
          UsageBarChart(
            entries = entries.reversed().takeLast(30),
            modifier = Modifier.fillMaxWidth().height(120.dp),
          )
        }
      }
    }

    items(entries, key = { it.dateIso }) { day ->
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(day.dateIso, style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), fontWeight = FontWeight.Medium)
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              SpeedFormatter.formatBytes(day.wifiTotal, settings.numberBase),
              style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
              color = WifiAccent,
            )
            Spacer(Modifier.width(12.dp))
            Text(
              SpeedFormatter.formatBytes(day.mobileTotal, settings.numberBase),
              style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
              color = MobileAccent,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun UsageBarChart(entries: List<DailyUsage>, modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    if (entries.isEmpty()) return@Canvas
    val maxBytes = entries.maxOf { it.grandTotal }.coerceAtLeast(1024L).toFloat()
    val slotW = size.width / entries.size.toFloat()
    val barW = (slotW * 0.65f).coerceIn(4f, 36f)
    entries.forEachIndexed { idx, day ->
      val x = idx * slotW + (slotW - barW) / 2f
      val wifiH = (day.wifiTotal.toFloat() / maxBytes) * (size.height * 0.92f)
      val mobH = (day.mobileTotal.toFloat() / maxBytes) * (size.height * 0.92f)
      if (mobH > 0f) {
        drawRoundRect(
          color = MobileAccent,
          topLeft = Offset(x, size.height - mobH),
          size = Size(barW, mobH),
          cornerRadius = CornerRadius(4f, 4f),
        )
      }
      if (wifiH > 0f) {
        drawRoundRect(
          color = WifiAccent,
          topLeft = Offset(x, size.height - mobH - wifiH),
          size = Size(barW, wifiH),
          cornerRadius = CornerRadius(4f, 4f),
        )
      }
    }
  }
}
