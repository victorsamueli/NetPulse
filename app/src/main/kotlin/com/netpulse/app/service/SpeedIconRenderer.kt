package com.netpulse.app.service

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.Typeface
import android.os.Build
import com.netpulse.app.domain.AppSettings
import com.netpulse.app.domain.DisplayMode
import com.netpulse.app.domain.IconFontWeight
import com.netpulse.app.domain.SpeedFormatter
import com.netpulse.app.domain.SpeedSample

/**
 * Renders crisp white throughput glyphs into a 96×96 ARGB_8888 status-bar bitmap.
 * - Uses double-buffered ARGB_8888 to avoid OEM ALPHA_8 drops and Binder IPC race conditions.
 * - Computes a single shared font size for BOTH ↑ and ↓ lines so they always match pixel-for-pixel.
 * - Supports customizable [ArrowStyle], [IconFontWeight], and `iconTextScale` (`0.75f..1.15f`).
 */
class SpeedIconRenderer {
  private val buffers = arrayOf(
    Bitmap.createBitmap(SIZE_PX, SIZE_PX, Bitmap.Config.ARGB_8888),
    Bitmap.createBitmap(SIZE_PX, SIZE_PX, Bitmap.Config.ARGB_8888),
  )
  private val canvases = arrayOf(Canvas(buffers[0]), Canvas(buffers[1]))
  private var bufferIdx = 0

  private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = Color.WHITE
    textAlign = Paint.Align.CENTER
    fontFeatureSettings = "tnum"
  }

  /** Renders into the inactive ARGB_8888 buffer so Binder always sees a complete frame. */
  fun render(sample: SpeedSample, settings: AppSettings): Bitmap {
    bufferIdx = (bufferIdx + 1) and 1
    drawInto(canvases[bufferIdx], sample, settings, Color.WHITE)
    return buffers[bufferIdx]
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
    paint.typeface = resolveTypeface(settings.iconFontWeight)

    val scale = settings.iconTextScale.coerceIn(0.75f, 1.15f)
    val upGlyph = settings.arrowStyle.upGlyph
    val downGlyph = settings.arrowStyle.downGlyph

    when (settings.displayMode) {
      DisplayMode.BOTH -> {
        val up = upGlyph + SpeedFormatter.formatCompact(sample.uploadBytesPerSec, settings.unitType, settings.numberBase)
        val down = downGlyph + SpeedFormatter.formatCompact(sample.downloadBytesPerSec, settings.unitType, settings.numberBase)
        val base = TWO_LINE_TEXT_SIZE * scale
        paint.textSize = base
        val sharedSize = computeSharedTextSize(
          measuredFirst = paint.measureText(up),
          measuredSecond = paint.measureText(down),
          maxWidth = MAX_TEXT_WIDTH,
          baseSize = base,
        )
        paint.textSize = sharedSize
        target.drawText(up, SIZE_PX / 2f, UP_BASELINE_PX, paint)
        target.drawText(down, SIZE_PX / 2f, DOWN_BASELINE_PX, paint)
      }
      DisplayMode.DOWNLOAD -> {
        val down = SpeedFormatter.formatCompact(sample.downloadBytesPerSec, settings.unitType, settings.numberBase)
        drawFittedText(target, "$downGlyph$down", SINGLE_BASELINE_PX, SINGLE_TEXT_SIZE * scale)
      }
      DisplayMode.UPLOAD -> {
        val up = SpeedFormatter.formatCompact(sample.uploadBytesPerSec, settings.unitType, settings.numberBase)
        drawFittedText(target, "$upGlyph$up", SINGLE_BASELINE_PX, SINGLE_TEXT_SIZE * scale)
      }
      DisplayMode.TOTAL -> {
        val total = SpeedFormatter.formatCompact(sample.totalBytesPerSec, settings.unitType, settings.numberBase)
        drawFittedText(target, total, SINGLE_BASELINE_PX, SINGLE_TEXT_SIZE * scale)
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
    private const val MAX_TEXT_WIDTH = 94f
    private const val TWO_LINE_TEXT_SIZE = 40f
    private const val SINGLE_TEXT_SIZE = 46f
    private const val UP_BASELINE_PX = 40f
    private const val DOWN_BASELINE_PX = 86f
    private const val SINGLE_BASELINE_PX = 64f

    fun resolveTypeface(weight: IconFontWeight): Typeface =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val numeric = when (weight) {
          IconFontWeight.REGULAR -> 400
          IconFontWeight.MEDIUM -> 550
          IconFontWeight.BOLD -> 750
        }
        Typeface.create(Typeface.SANS_SERIF, numeric, false)
      } else {
        Typeface.create(
          Typeface.SANS_SERIF,
          if (weight == IconFontWeight.REGULAR) Typeface.NORMAL else Typeface.BOLD,
        )
      }

    /** Returns the single text size guaranteed to fit both lines equally inside [maxWidth]. */
    fun computeSharedTextSize(
      measuredFirst: Float,
      measuredSecond: Float,
      maxWidth: Float,
      baseSize: Float,
    ): Float {
      val widest = maxOf(measuredFirst, measuredSecond)
      return if (widest > maxWidth && widest > 0f) {
        baseSize * (maxWidth / widest)
      } else {
        baseSize
      }
    }
  }
}
