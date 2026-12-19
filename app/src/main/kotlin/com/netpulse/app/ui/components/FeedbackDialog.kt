package com.netpulse.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.netpulse.app.ui.FeedbackCategory
import com.netpulse.app.ui.FeedbackHelper

@Composable
fun FeedbackDialog(
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  var category by remember { mutableStateOf(FeedbackCategory.SUGGESTION) }
  var title by remember { mutableStateOf("") }
  var details by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Send Suggestion / Feedback") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FeedbackCategory.entries.forEach { entry ->
            FilterChip(
              selected = category == entry,
              onClick = { category = entry },
              label = { Text(entry.label) },
            )
          }
        }
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Title (optional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = details,
          onValueChange = { details = it },
          label = { Text("Describe your idea or issue") },
          minLines = 3,
          maxLines = 5,
          modifier = Modifier.fillMaxWidth(),
        )
        Text(
          "Opens a pre-filled GitHub Issue on victorsamueli/NetPulse with app version, Android version, and device model attached.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    confirmButton = {
      Button(onClick = {
        val url = FeedbackHelper.buildIssueUrl(category = category, title = title, details = details)
        FeedbackHelper.openFeedbackInBrowser(context, url)
        onDismiss()
      }) {
        Text("Open on GitHub")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
