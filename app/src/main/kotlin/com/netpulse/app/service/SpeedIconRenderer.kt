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
 * Renders crisp white throughput glyphs into a 96×96 ARGB_8888 status-bar bitmap.
 * Using double-buffered / fresh ARGB_8888 avoids OEM ALPHA_8 drops (Samsung, MIUI/HyperOS, ColorOS)
 * and prevents Binder IPC from reading a canvas while the next tick clears it.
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
    paint.typeface = if (settings.boldStatusIcon) {
      Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    } else {
      Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }

    when (settings.displayMode) {
      DisplayMode.BOTH -> {
        val up = "↑" + SpeedFormatter.formatCompact(sample.uploadBytesPerSec, settings.unitType, settings.numberBase)
        val down = "↓" + SpeedFormatter.formatCompact(sample.downloadBytesPerSec, settings.unitType, settings.numberBase)
        // Use ONE shared font size so up and down lines always match pixel-for-pixel.
        paint.textSize = TWO_LINE_TEXT_SIZE
        val sharedSize = computeSharedTextSize(
          measuredFirst = paint.measureText(up),
          measuredSecond = paint.measureText(down),
          maxWidth = MAX_TEXT_WIDTH,
          baseSize = TWO_LINE_TEXT_SIZE,
        )
        paint.textSize = sharedSize
        target.drawText(up, SIZE_PX / 2f, UP_BASELINE_PX, paint)
        target.drawText(down, SIZE_PX / 2f, DOWN_BASELINE_PX, paint)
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
    private const val MAX_TEXT_WIDTH = 94f
    private const val TWO_LINE_TEXT_SIZE = 40f
    private const val SINGLE_TEXT_SIZE = 46f
    private const val UP_BASELINE_PX = 40f
    private const val DOWN_BASELINE_PX = 86f
    private const val SINGLE_BASELINE_PX = 64f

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
