package com.netpulse.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.netpulse.app.domain.AppSettings
import com.netpulse.app.domain.DailyUsage
import com.netpulse.app.domain.HistoryRange
import com.netpulse.app.domain.SpeedFormatter
import com.netpulse.app.ui.theme.MobileAccent
import com.netpulse.app.ui.theme.WifiAccent
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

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
  val cardBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))

  Column(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
      modifier = Modifier.weight(1f).padding(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column {
            Text("History", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text(
              "Data Usage Logs",
              style = MaterialTheme.typography.bodyMedium,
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
            shape = RoundedCornerShape(18.dp),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(Icons.Rounded.Lock, contentDescription = null)
              Column {
                Text("Grant Usage Access", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                  "Required for accurate Wi-Fi & mobile history. On Android 13+ sideloads, open App Info → ⋮ → Allow restricted settings if greyed out.",
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            }
          }
        }
      }

      // Full-width segmented pill selector
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = RoundedCornerShape(14.dp),
          border = cardBorder,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(modifier = Modifier.padding(4.dp)) {
            val labels = mapOf(
              HistoryRange.SEVEN_DAYS to "Last 7 Days",
              HistoryRange.THIRTY_DAYS to "This Month",
              HistoryRange.NINETY_DAYS to "Last 3M",
            )
            HistoryRange.entries.forEach { r ->
              val selected = range == r
              Box(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(10.dp))
                  .background(
                    if (selected) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent,
                  )
                  .clickable { onSelectRange(r) }
                  .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = labels[r] ?: r.label,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                  color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      // Compact bar chart card
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          shape = RoundedCornerShape(22.dp),
          border = cardBorder,
          modifier = Modifier.fillMaxWidth(),
        ) {
          UsageBarChart(
            entries = entries.reversed().takeLast(30),
            modifier = Modifier.fillMaxWidth().padding(16.dp).height(100.dp),
          )
        }
      }

      // Clean bordered table card
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(22.dp),
          border = cardBorder,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              "DATE",
              style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.weight(1.1f),
            )
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.CellTower, contentDescription = null, modifier = Modifier.size(13.dp), tint = MobileAccent)
              Text(" MOBILE", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.5.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.Wifi, contentDescription = null, modifier = Modifier.size(13.dp), tint = WifiAccent)
              Text(" WI-FI", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.5.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
              "TOTAL",
              style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.End,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      itemsIndexed(entries, key = { _, it -> it.dateIso }) { idx, day ->
        val (primaryLabel, secondaryLabel) = formatFriendlyDate(day.dateIso)
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1.1f)) {
              Text(primaryLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
              Text(secondaryLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
              SpeedFormatter.formatBytes(day.mobileTotal, settings.numberBase),
              style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
              textAlign = TextAlign.End,
              modifier = Modifier.weight(1f),
            )
            Text(
              SpeedFormatter.formatBytes(day.wifiTotal, settings.numberBase),
              style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
              textAlign = TextAlign.End,
              modifier = Modifier.weight(1f),
            )
            Text(
              SpeedFormatter.formatBytes(day.grandTotal, settings.numberBase),
              style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
              textAlign = TextAlign.End,
              modifier = Modifier.weight(1f),
            )
          }
          if (idx < entries.lastIndex) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
          }
        }
      }
    }

    // Opaque pinned summary footer card
    Surface(
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      shadowElevation = 6.dp,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text(
            "PERIOD SUMMARY",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.7.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
          )
          Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(50)) {
            Text(
              "${entries.size} days",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            )
          }
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
          Column(modifier = Modifier.weight(1.2f)) {
            Text(
              SpeedFormatter.formatBytes(grandTotal, settings.numberBase),
              style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
              fontWeight = FontWeight.Bold,
            )
            Text("TOTAL USAGE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Box(
            modifier = Modifier
              .width(1.dp)
              .height(34.dp)
              .background(MaterialTheme.colorScheme.outlineVariant),
          )
          Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
            Text("MOBILE", style = MaterialTheme.typography.labelSmall, color = MobileAccent)
            Text(
              SpeedFormatter.formatBytes(totalMobile, settings.numberBase),
              style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
              fontWeight = FontWeight.Bold,
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text("WI-FI", style = MaterialTheme.typography.labelSmall, color = WifiAccent)
            Text(
              SpeedFormatter.formatBytes(totalWifi, settings.numberBase),
              style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}

private fun formatFriendlyDate(iso: String): Pair<String, String> = runCatching {
  val date = LocalDate.parse(iso)
  val today = LocalDate.now()
  val primary = when (date) {
    today -> "Today"
    today.minusDays(1) -> "Yesterday"
    else -> date.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }.take(3)
  }
  val secondary = date.format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))
  primary to secondary
}.getOrDefault(iso to "")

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
