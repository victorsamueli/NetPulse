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
import com.netpulse.app.domain.IconSize
import com.netpulse.app.domain.SpeedFormatter
import com.netpulse.app.domain.SpeedSample

/**
 * Renders crisp white throughput glyphs into a 96×96 ARGB_8888 status-bar bitmap.
 * - Uses double-buffered ARGB_8888 to avoid OEM ALPHA_8 drops and Binder IPC race conditions.
 * - Single [IconSize] tier (Small / Medium / Large) automatically adjusts stroke weight for legibility.
 * - Compresses horizontally slightly before reducing vertical height so multi-digit speeds stay uniform.
 * - Computes a single shared font size & scaleX for BOTH ↑ and ↓ lines so they always match pixel-for-pixel.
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
    paint.typeface = resolveTypeface(settings.iconSize)
    paint.textScaleX = 1f

    val upGlyph = settings.arrowStyle.upGlyph
    val downGlyph = settings.arrowStyle.downGlyph

    when (settings.displayMode) {
      DisplayMode.BOTH -> {
        val up = upGlyph + SpeedFormatter.formatCompact(sample.uploadBytesPerSec, settings.unitType, settings.numberBase)
        val down = downGlyph + SpeedFormatter.formatCompact(sample.downloadBytesPerSec, settings.unitType, settings.numberBase)
        val base = twoLineBaseSize(settings.iconSize)
        paint.textSize = base
        val fitted = computeFittedTypography(
          measuredFirst = paint.measureText(up),
          measuredSecond = paint.measureText(down),
          maxWidth = MAX_TEXT_WIDTH,
          baseSize = base,
        )
        paint.textSize = fitted.textSize
        paint.textScaleX = fitted.scaleX
        target.drawText(up, SIZE_PX / 2f, UP_BASELINE_PX, paint)
        target.drawText(down, SIZE_PX / 2f, DOWN_BASELINE_PX, paint)
      }
      DisplayMode.DOWNLOAD -> {
        val down = SpeedFormatter.formatCompact(sample.downloadBytesPerSec, settings.unitType, settings.numberBase)
        drawFittedText(target, "$downGlyph$down", SINGLE_BASELINE_PX, singleLineBaseSize(settings.iconSize))
      }
      DisplayMode.UPLOAD -> {
        val up = SpeedFormatter.formatCompact(sample.uploadBytesPerSec, settings.unitType, settings.numberBase)
        drawFittedText(target, "$upGlyph$up", SINGLE_BASELINE_PX, singleLineBaseSize(settings.iconSize))
      }
      DisplayMode.TOTAL -> {
        val total = SpeedFormatter.formatCompact(sample.totalBytesPerSec, settings.unitType, settings.numberBase)
        drawFittedText(target, total, SINGLE_BASELINE_PX, singleLineBaseSize(settings.iconSize))
      }
    }
  }

  private fun drawFittedText(target: Canvas, text: String, baselineY: Float, baseSize: Float) {
    paint.textScaleX = 1f
    paint.textSize = baseSize
    val fitted = computeFittedTypography(
      measuredFirst = paint.measureText(text),
      measuredSecond = 0f,
      maxWidth = MAX_TEXT_WIDTH,
      baseSize = baseSize,
    )
    paint.textSize = fitted.textSize
    paint.textScaleX = fitted.scaleX
    target.drawText(text, SIZE_PX / 2f, baselineY, paint)
  }

  data class FittedTypography(val textSize: Float, val scaleX: Float)

  companion object {
    const val SIZE_PX = 96
    private const val MAX_TEXT_WIDTH = 94f
    const val MIN_TEXT_SCALE_X = 0.85f
    private const val UP_BASELINE_PX = 41f
    private const val DOWN_BASELINE_PX = 86f
    private const val SINGLE_BASELINE_PX = 64f

    fun twoLineBaseSize(size: IconSize): Float = when (size) {
      IconSize.SMALL -> 32f
      IconSize.MEDIUM -> 38f
      IconSize.LARGE -> 44f
    }

    fun singleLineBaseSize(size: IconSize): Float = when (size) {
      IconSize.SMALL -> 38f
      IconSize.MEDIUM -> 45f
      IconSize.LARGE -> 52f
    }

    fun resolveTypeface(size: IconSize): Typeface =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val numeric = when (size) {
          IconSize.SMALL -> 450
          IconSize.MEDIUM -> 600
          IconSize.LARGE -> 750
        }
        Typeface.create(Typeface.SANS_SERIF, numeric, false)
      } else {
        Typeface.create(
          Typeface.SANS_SERIF,
          if (size == IconSize.SMALL) Typeface.NORMAL else Typeface.BOLD,
        )
      }

    /**
     * Fits both lines equally inside [maxWidth] by applying mild horizontal compression down to
     * [minScaleX] before reducing vertical [baseSize], preserving consistent digit height.
     */
    fun computeFittedTypography(
      measuredFirst: Float,
      measuredSecond: Float,
      maxWidth: Float,
      baseSize: Float,
      minScaleX: Float = MIN_TEXT_SCALE_X,
    ): FittedTypography {
      val widest = maxOf(measuredFirst, measuredSecond)
      if (widest <= maxWidth || widest <= 0f) {
        return FittedTypography(textSize = baseSize, scaleX = 1f)
      }
      val compressedWidth = widest * minScaleX
      return if (compressedWidth <= maxWidth) {
        FittedTypography(
          textSize = baseSize,
          scaleX = (maxWidth / widest).coerceIn(minScaleX, 1f),
        )
      } else {
        FittedTypography(
          textSize = baseSize * (maxWidth / compressedWidth),
          scaleX = minScaleX,
        )
      }
    }
  }
}
