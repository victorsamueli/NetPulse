package com.netpulse.app.service

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.Typeface
import com.netpulse.app.domain.AppSettings
import com.netpulse.app.domain.DisplayMode
import com.netpulse.app.domain.SpeedFormatter
import com.netpulse.app.domain.SpeedSample

/**
 * Renders live throughput directly into a single reused 96×96 ALPHA_8 bitmap (zero allocations per tick).
 * Sized at 96×96 so high-density devices (Pixel xxxhdpi) never drop the status-bar small icon.
 */
class SpeedIconRenderer {
  private val bitmap: Bitmap by lazy(LazyThreadSafetyMode.NONE) {
    Bitmap.createBitmap(SIZE_PX, SIZE_PX, Bitmap.Config.ALPHA_8)
  }
  private val canvas: Canvas by lazy(LazyThreadSafetyMode.NONE) { Canvas(bitmap) }

  private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = Color.WHITE
    textAlign = Paint.Align.CENTER
    fontFeatureSettings = "tnum"
  }

  /** Redraws the reused bitmap for the notification small icon and returns it. */
  fun render(sample: SpeedSample, settings: AppSettings): Bitmap {
    drawInto(canvas, sample, settings, Color.WHITE)
    return bitmap
  }

  /** Draws a fresh ARGB_8888 bitmap for the in-app Settings live icon preview. */
  fun renderPreview(sample: SpeedSample, settings: AppSettings, foregroundColor: Int): Bitmap {
    val preview = Bitmap.createBitmap(SIZE_PX, SIZE_PX, Bitmap.Config.ARGB_8888)
    drawInto(Canvas(preview), sample, settings, foregroundColor)
    return preview
  }

  private fun drawInto(
    target: Canvas,
    sample: SpeedSample,
    settings: AppSettings,
    color: Int,
  ) {
    target.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
    paint.color = color
    paint.typeface = if (settings.boldStatusIcon) {
      Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    } else {
      Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }

    when (settings.displayMode) {
      DisplayMode.BOTH -> {
        val up = "↑" + SpeedFormatter.formatCompact(sample.uploadBytesPerSec, settings.unitType, settings.numberBase)
        val down = "↓" + SpeedFormatter.formatCompact(sample.downloadBytesPerSec, settings.unitType, settings.numberBase)
        drawFittedText(target, up, UP_BASELINE_PX, TWO_LINE_TEXT_SIZE)
        drawFittedText(target, down, DOWN_BASELINE_PX, TWO_LINE_TEXT_SIZE)
      }
      DisplayMode.DOWNLOAD -> {
        val down = SpeedFormatter.formatCompact(sample.downloadBytesPerSec, settings.unitType, settings.numberBase)
        drawFittedText(target, "↓$down", SINGLE_BASELINE_PX, SINGLE_TEXT_SIZE)
      }
      DisplayMode.UPLOAD -> {
        val up = SpeedFormatter.formatCompact(sample.uploadBytesPerSec, settings.unitType, settings.numberBase)
        drawFittedText(target, "↑$up", SINGLE_BASELINE_PX, SINGLE_TEXT_SIZE)
      }
      DisplayMode.TOTAL -> {
        val total = SpeedFormatter.formatCompact(sample.totalBytesPerSec, settings.unitType, settings.numberBase)
        drawFittedText(target, total, SINGLE_BASELINE_PX, SINGLE_TEXT_SIZE)
      }
    }
  }

  private fun drawFittedText(target: Canvas, text: String, baselineY: Float, baseSize: Float) {
    paint.textSize = baseSize
    val measured = paint.measureText(text)
    if (measured > MAX_TEXT_WIDTH && measured > 0f) {
      paint.textSize = baseSize * (MAX_TEXT_WIDTH / measured)
    }
    target.drawText(text, SIZE_PX / 2f, baselineY, paint)
  }

  companion object {
    const val SIZE_PX = 96
    private const val MAX_TEXT_WIDTH = 90f
    private const val TWO_LINE_TEXT_SIZE = 34f
    private const val SINGLE_TEXT_SIZE = 42f
    private const val UP_BASELINE_PX = 38f
    private const val DOWN_BASELINE_PX = 82f
    private const val SINGLE_BASELINE_PX = 62f
  }
}
