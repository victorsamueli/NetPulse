package com.netpulse.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

data class TourStep(
  val anchorKey: String,
  val title: String,
  val description: String,
)

val DefaultNetPulseTourSteps = listOf(
  TourStep(
    anchorKey = "start_button",
    title = "Start Live Monitoring",
    description = "Tap Start to place your real-time upload and download speed right in the top status bar.",
  ),
  TourStep(
    anchorKey = "tab_test",
    title = "Active Speed Test",
    description = "Measure your real maximum download, upload, ping, and jitter with free M-Lab NDT7 servers.",
  ),
  TourStep(
    anchorKey = "tab_history",
    title = "Usage History & Export",
    description = "View 7-day, 1-month, and 3-month Wi-Fi vs mobile charts and export your logs to CSV.",
  ),
  TourStep(
    anchorKey = "tab_apps",
    title = "Per-App Breakdown",
    description = "See which apps use the most Wi-Fi and mobile data with search, sorting, and system filters.",
  ),
  TourStep(
    anchorKey = "tab_settings",
    title = "Customize & Feedback",
    description = "Preview your status-bar icon live, pick System/Light/Dark mode, set data alerts, replay this tour, or send suggestions.",
  ),
)

/**
 * Full-screen interactive spotlight/coachmark overlay anchored to real UI bounds.
 */
@Composable
fun GuidedTourOverlay(
  steps: List<TourStep>,
  currentStepIndex: Int,
  anchors: Map<String, Rect>,
  onNext: () -> Unit,
  onBack: () -> Unit,
  onSkip: () -> Unit,
) {
  val step = steps.getOrNull(currentStepIndex) ?: return
  val targetRect = anchors[step.anchorKey]
  val density = LocalDensity.current
  val accentColor = MaterialTheme.colorScheme.primary
  var containerSize by remember { mutableStateOf(IntSize.Zero) }
  var cardHeightPx by remember { mutableStateOf(0) }

  val padPx = with(density) { 8.dp.toPx() }
  val cornerPx = with(density) { 16.dp.toPx() }
  val marginPx = with(density) { 16.dp.toPx() }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .onSizeChanged { containerSize = it }
      .pointerInput(currentStepIndex) {
        detectTapGestures { /* Consume background taps while tour is active */ }
      },
  ) {
    // Dimmed scrim with transparent spotlight cutout
    Canvas(
      modifier = Modifier
        .fillMaxSize()
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
    ) {
      drawRect(color = Color.Black.copy(alpha = 0.72f))
      if (targetRect != null) {
        val left = (targetRect.left - padPx).coerceAtLeast(0f)
        val top = (targetRect.top - padPx).coerceAtLeast(0f)
        val right = (targetRect.right + padPx).coerceAtMost(size.width)
        val bottom = (targetRect.bottom + padPx).coerceAtMost(size.height)
        val cutSize = Size((right - left).coerceAtLeast(0f), (bottom - top).coerceAtLeast(0f))
        drawRoundRect(
          color = Color.Transparent,
          topLeft = Offset(left, top),
          size = cutSize,
          cornerRadius = CornerRadius(cornerPx, cornerPx),
          blendMode = BlendMode.Clear,
        )
        drawRoundRect(
          color = accentColor,
          topLeft = Offset(left, top),
          size = cutSize,
          cornerRadius = CornerRadius(cornerPx, cornerPx),
          style = Stroke(width = 5f),
        )
      }
    }

    // Smartly positioned callout card (above target if target is in lower half, else below)
    val cardY = if (containerSize.height > 0 && targetRect != null) {
      val showAbove = targetRect.center.y > containerSize.height * 0.55f
      val rawY = if (showAbove) {
        targetRect.top - padPx - cardHeightPx - marginPx
      } else {
        targetRect.bottom + padPx + marginPx
      }
      rawY.coerceIn(
        marginPx * 2.5f,
        (containerSize.height - cardHeightPx - marginPx * 2f).coerceAtLeast(marginPx * 2.5f),
      ).roundToInt()
    } else {
      (containerSize.height / 3f).roundToInt()
    }

    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
      shape = RoundedCornerShape(20.dp),
      elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
      modifier = Modifier
        .offset { IntOffset(0, cardY) }
        .fillMaxWidth()
        .padding(horizontal = 16.dp)
        .onSizeChanged { cardHeightPx = it.height },
    ) {
      Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Step ${currentStepIndex + 1} of ${steps.size}",
          style = MaterialTheme.typography.labelSmall,
          color = accentColor,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = step.title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = step.description,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
          TextButton(onClick = onSkip) { Text("Skip") }
          Spacer(Modifier.weight(1f))
          if (currentStepIndex > 0) {
            TextButton(onClick = onBack) { Text("Back") }
          }
          val isLast = currentStepIndex == steps.lastIndex
          Button(onClick = onNext, shape = RoundedCornerShape(12.dp)) {
            Text(if (isLast) "Got it" else "Next")
          }
        }
      }
    }
  }
}
