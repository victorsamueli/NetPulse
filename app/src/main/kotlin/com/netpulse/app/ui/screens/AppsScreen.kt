package com.netpulse.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.netpulse.app.domain.AppSettings
import com.netpulse.app.domain.AppSortOrder
import com.netpulse.app.domain.AppUsage
import com.netpulse.app.domain.SpeedFormatter
import com.netpulse.app.ui.theme.MobileAccent
import com.netpulse.app.ui.theme.WifiAccent

@Composable
fun AppsScreen(
  apps: List<AppUsage>,
  query: String,
  sortOrder: AppSortOrder,
  showSystemApps: Boolean,
  hasUsageAccess: Boolean,
  settings: AppSettings,
  onQueryChange: (String) -> Unit,
  onSortChange: (AppSortOrder) -> Unit,
  onToggleSystemApps: (Boolean) -> Unit,
  onRequestUsageAccess: () -> Unit,
) {
  val filtered = remember(apps, query, sortOrder, showSystemApps) {
    val q = query.trim().lowercase()
    apps.filter { app ->
      (showSystemApps || !app.isSystemApp) &&
        (q.isEmpty() || app.appName.lowercase().contains(q) || app.packageName.lowercase().contains(q))
    }.let { list ->
      when (sortOrder) {
        AppSortOrder.TOTAL -> list.sortedByDescending { it.totalBytes }
        AppSortOrder.WIFI -> list.sortedByDescending { it.wifiBytes }
        AppSortOrder.MOBILE -> list.sortedByDescending { it.mobileBytes }
        AppSortOrder.NAME -> list.sortedBy { it.appName.lowercase() }
      }
    }
  }
  val maxTotal = (filtered.maxOfOrNull { it.totalBytes } ?: 1L).coerceAtLeast(1L)

  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Column {
        Text("Per-App Usage", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
          "Last 30 days · Wi-Fi & mobile breakdown",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    if (!hasUsageAccess) {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
          modifier = Modifier.fillMaxWidth().clickable { onRequestUsageAccess() },
          shape = RoundedCornerShape(16.dp),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(Icons.Rounded.Lock, contentDescription = null)
            Text(
              "Tap to grant Usage Access so NetPulse can read per-app data totals.",
              style = MaterialTheme.typography.bodyMedium,
            )
          }
        }
      }
    } else {
      item {
        OutlinedTextField(
          value = query,
          onValueChange = onQueryChange,
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          placeholder = { Text("Search apps…") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )
      }
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          AppSortOrder.entries.forEach { order ->
            FilterChip(
              selected = sortOrder == order,
              onClick = { onSortChange(order) },
              label = { Text(order.label) },
            )
          }
        }
      }
      item {
        FilterChip(
          selected = showSystemApps,
          onClick = { onToggleSystemApps(!showSystemApps) },
          label = { Text("Include system apps") },
        )
      }
      items(filtered, key = { "${it.uid}_${it.packageName}" }) { app ->
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(app.appName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
              Text(
                SpeedFormatter.formatBytes(app.totalBytes, settings.numberBase),
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold,
              )
            }
            StackedUsageBar(
              wifiBytes = app.wifiBytes,
              mobileBytes = app.mobileBytes,
              maxTotal = maxTotal,
              modifier = Modifier.fillMaxWidth().height(6.dp),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(
                "Wi-Fi ${SpeedFormatter.formatBytes(app.wifiBytes, settings.numberBase)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = WifiAccent,
              )
              Text(
                "Mobile ${SpeedFormatter.formatBytes(app.mobileBytes, settings.numberBase)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MobileAccent,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StackedUsageBar(
  wifiBytes: Long,
  mobileBytes: Long,
  maxTotal: Long,
  modifier: Modifier = Modifier,
) {
  val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
  Canvas(modifier = modifier.clip(RoundedCornerShape(50))) {
    drawRect(color = trackColor)
    if (maxTotal <= 0L) return@Canvas
    val w = size.width
    val h = size.height
    val rawWifiW = (wifiBytes.toFloat() / maxTotal.toFloat()).coerceIn(0f, 1f) * w
    val rawMobileW = (mobileBytes.toFloat() / maxTotal.toFloat()).coerceIn(0f, 1f) * w
    val hasBoth = wifiBytes > 0L && mobileBytes > 0L
    val gapPx = if (hasBoth) 1.5.dp.toPx() else 0f
    val minSliverPx = 2.dp.toPx()
    var wifiW = if (wifiBytes > 0L) rawWifiW.coerceAtLeast(minSliverPx) else 0f
    var mobileW = if (mobileBytes > 0L) rawMobileW.coerceAtLeast(minSliverPx) else 0f
    val overflow = (wifiW + gapPx + mobileW) - w
    if (overflow > 0f) {
      if (wifiW >= mobileW) wifiW = (wifiW - overflow).coerceAtLeast(0f)
      else mobileW = (mobileW - overflow).coerceAtLeast(0f)
    }
    if (wifiW > 0f) {
      drawRect(color = WifiAccent, topLeft = Offset.Zero, size = Size(wifiW, h))
    }
    if (mobileW > 0f) {
      drawRect(
        color = MobileAccent,
        topLeft = Offset(wifiW + gapPx, 0f),
        size = Size(mobileW, h),
      )
    }
  }
}
