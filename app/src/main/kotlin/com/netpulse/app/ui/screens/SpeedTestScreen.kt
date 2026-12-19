package com.netpulse.app.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.netpulse.app.domain.SpeedTestPhase
import com.netpulse.app.domain.SpeedTestResult
import com.netpulse.app.domain.SpeedTestState
import com.netpulse.app.ui.theme.DownloadAccent
import com.netpulse.app.ui.theme.UploadAccent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SpeedTestScreen(
  isAvailable: Boolean,
  unavailableReason: String?,
  state: SpeedTestState,
  history: List<SpeedTestResult>,
  consentAccepted: Boolean,
  onAcceptConsent: () -> Unit,
  onStartTest: () -> Unit,
  onCancelTest: () -> Unit,
  onDeleteHistoryItem: (Long) -> Unit,
) {
  var showConsentDialog by remember { mutableStateOf(false) }

  if (showConsentDialog) {
    AlertDialog(
      onDismissRequest = { showConsentDialog = false },
      title = { Text("M-Lab NDT7 Open-Data Notice") },
      text = {
        Text(
          "Active bandwidth tests run against free public servers operated by Measurement Lab (M-Lab).\n\n" +
            "• Data usage: a full test typically transfers 20–200 MB.\n" +
            "• Open data: M-Lab publishes test metrics (including your IP address) under a CC0 waiver for internet research.\n\n" +
            "Passive status-bar monitoring always stays 100% local and offline.",
        )
      },
      confirmButton = {
        Button(onClick = {
          showConsentDialog = false
          onAcceptConsent()
          onStartTest()
        }) {
          Text("I Understand, Run Test")
        }
      },
      dismissButton = {
        TextButton(onClick = { showConsentDialog = false }) { Text("Cancel") }
      },
    )
  }

  val isRunning = state.phase in setOf(
    SpeedTestPhase.LOCATING,
    SpeedTestPhase.DOWNLOADING,
    SpeedTestPhase.UPLOADING,
  )

  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Column {
        Text("Speed Test", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
          "Active bandwidth test via M-Lab NDT7 (free, open-data)",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    if (!isAvailable) {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
              unavailableReason ?: "Speed test is disabled in this offline build.",
              style = MaterialTheme.typography.bodyMedium,
            )
          }
        }
      }
    } else {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            val activeMbps = when (state.phase) {
              SpeedTestPhase.UPLOADING -> state.liveUploadMbps
              else -> state.liveDownloadMbps
            }
            val gaugeColor = if (state.phase == SpeedTestPhase.UPLOADING) UploadAccent else DownloadAccent
            val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)

            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(180.dp)) {
              Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(
                  color = trackColor,
                  startAngle = 140f,
                  sweepAngle = 260f,
                  useCenter = false,
                  style = Stroke(width = 20f, cap = StrokeCap.Round),
                )
                drawArc(
                  color = gaugeColor,
                  startAngle = 140f,
                  sweepAngle = 260f * state.progress.coerceIn(0f, 1f),
                  useCenter = false,
                  style = Stroke(width = 20f, cap = StrokeCap.Round),
                )
              }
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text = String.format(Locale.US, "%.1f", activeMbps),
                  style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                  fontWeight = FontWeight.Bold,
                )
                Text("Mbps", style = MaterialTheme.typography.labelMedium, color = gaugeColor)
                Text(
                  text = when (state.phase) {
                    SpeedTestPhase.IDLE -> "Ready"
                    SpeedTestPhase.LOCATING -> "Finding server…"
                    SpeedTestPhase.DOWNLOADING -> "Testing download…"
                    SpeedTestPhase.UPLOADING -> "Testing upload…"
                    SpeedTestPhase.DONE -> "Complete"
                    SpeedTestPhase.ERROR -> "Failed"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            if (state.serverCity.isNotBlank()) {
              Text(
                "${state.serverCity} · ${state.serverName}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            state.errorMessage?.let { err ->
              Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
              MiniResult("Download", String.format(Locale.US, "%.1f Mbps", state.liveDownloadMbps), DownloadAccent)
              MiniResult("Upload", String.format(Locale.US, "%.1f Mbps", state.liveUploadMbps), UploadAccent)
              MiniResult("Ping", String.format(Locale.US, "%.1f ms", state.pingMs), MaterialTheme.colorScheme.primary)
              MiniResult("Jitter", String.format(Locale.US, "%.1f ms", state.jitterMs), MaterialTheme.colorScheme.tertiary)
            }

            if (isRunning) {
              OutlinedButton(onClick = onCancelTest, modifier = Modifier.fillMaxWidth()) {
                Text("Cancel Test")
              }
            } else {
              Button(
                onClick = {
                  if (consentAccepted) onStartTest() else showConsentDialog = true
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
              ) {
                Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(if (state.phase == SpeedTestPhase.DONE) "Run Again" else "Start Speed Test")
              }
            }
          }
        }
      }
    }

    if (history.isNotEmpty()) {
      item {
        Text(
          "Recent Tests",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.padding(top = 6.dp),
        )
      }
      items(history, key = { it.id }) { item ->
        val dateStr = remember(item.timestampMs) {
          SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(item.timestampMs))
        }
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "↓ ${String.format(Locale.US, "%.1f", item.downloadMbps)}   ↑ ${String.format(Locale.US, "%.1f", item.uploadMbps)} Mbps",
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "$dateStr · ${item.transport} · ${String.format(Locale.US, "%.0f ms", item.pingMs)} · ${item.serverCity}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(onClick = { onDeleteHistoryItem(item.id) }) {
              Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete test", modifier = Modifier.size(18.dp))
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MiniResult(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(label, style = MaterialTheme.typography.labelSmall, color = color)
    Text(
      value,
      style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
      fontWeight = FontWeight.Bold,
    )
  }
}
