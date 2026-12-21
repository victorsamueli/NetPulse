package com.netpulse.app.service

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.netpulse.app.domain.AppSettings
import com.netpulse.app.domain.DisplayMode
import com.netpulse.app.domain.IndicatorMode
import com.netpulse.app.domain.SpeedFormatter
import com.netpulse.app.domain.SpeedSample
import kotlin.math.roundToInt

/**
 * Top-bar overlay controller using [WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY]
 * (`Floating Pill` / `Both`).
 *
 * Supports plain text (default for blending neatly in the status bar) or translucent rounded pill
 * background, dragging (when unlocked), X/Y slider offsets, and identical ↑/↓ font sizing.
 */
class FloatingOverlayController(
  private val context: Context,
  private val onPositionChanged: (xPx: Int, yPx: Int) -> Unit,
) {
  private val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
  private val mainHandler = Handler(Looper.getMainLooper())

  private var rootView: LinearLayout? = null
  private var line1: TextView? = null
  private var line2: TextView? = null
  private var layoutParams: WindowManager.LayoutParams? = null
  private var isAttached = false
  private var isDragging = false
  private var currentSettings = AppSettings()

  fun update(sample: SpeedSample, settings: AppSettings, visible: Boolean) {
    currentSettings = settings
    val modeMatches = settings.indicatorMode == IndicatorMode.FLOATING_PILL ||
      settings.indicatorMode == IndicatorMode.BOTH
    val shouldShow = visible && modeMatches && Settings.canDrawOverlays(context)

    mainHandler.post {
      if (!shouldShow) {
        detachInternal()
        return@post
      }
      if (!isAttached) attachInternal(settings)
      applyContentAndStyle(sample, settings)
    }
  }

  fun remove() {
    mainHandler.post { detachInternal() }
  }

  @SuppressLint("ClickableViewAccessibility")
  private fun attachInternal(settings: AppSettings) {
    if (isAttached) return

    val container = LinearLayout(context).apply {
      orientation = LinearLayout.VERTICAL
      gravity = Gravity.CENTER_HORIZONTAL
    }

    val first = makeTextView(settings)
    val second = makeTextView(settings)
    container.addView(first)
    container.addView(second)

    val params = WindowManager.LayoutParams(
      WindowManager.LayoutParams.WRAP_CONTENT,
      WindowManager.LayoutParams.WRAP_CONTENT,
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
      android.graphics.PixelFormat.TRANSLUCENT,
    ).apply {
      gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
      x = settings.overlayOffsetX
      y = settings.overlayOffsetY
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
      }
    }

    var startX = 0
    var startY = 0
    var startTouchX = 0f
    var startTouchY = 0f
    container.setOnTouchListener { _, event ->
      if (currentSettings.overlayLocked) return@setOnTouchListener false
      when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
          isDragging = true
          startX = params.x
          startY = params.y
          startTouchX = event.rawX
          startTouchY = event.rawY
          true
        }
        MotionEvent.ACTION_MOVE -> {
          val maxW = context.resources.displayMetrics.widthPixels
          val half = (maxW * 0.45f).roundToInt()
          val nextX = (startX + (event.rawX - startTouchX)).roundToInt().coerceIn(-half, half)
          val nextY = (startY + (event.rawY - startTouchY)).roundToInt().coerceIn(0, 120)
          params.x = nextX
          params.y = nextY
          runCatching { wm.updateViewLayout(container, params) }
          true
        }
        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
          isDragging = false
          onPositionChanged(params.x, params.y)
          true
        }
        else -> false
      }
    }

    val added = runCatching { wm.addView(container, params) }.isSuccess
    if (added) {
      rootView = container
      line1 = first
      line2 = second
      layoutParams = params
      isAttached = true
    }
  }

  private fun applyContentAndStyle(sample: SpeedSample, settings: AppSettings) {
    val root = rootView ?: return
    val first = line1 ?: return
    val second = line2 ?: return
    val density = context.resources.displayMetrics.density

    if (settings.overlayShowBackground) {
      val padH = (6 * density).roundToInt()
      val padV = (2 * density).roundToInt()
      root.background = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = 9f * density
        setColor(Color.argb(190, 17, 22, 34))
        setStroke((0.8f * density).roundToInt().coerceAtLeast(1), Color.argb(75, 255, 255, 255))
      }
      root.setPadding(padH, padV, padH, padV)
      first.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
      second.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
    } else {
      root.background = null
      root.setPadding((2 * density).roundToInt(), 0, (2 * density).roundToInt(), 0)
      first.setShadowLayer(2.5f, 0f, 1f, Color.argb(170, 0, 0, 0))
      second.setShadowLayer(2.5f, 0f, 1f, Color.argb(170, 0, 0, 0))
    }

    val sizeSp = settings.overlayTextSizeSp.coerceIn(8f, 14f)
    val typeface = SpeedIconRenderer.resolveTypeface(settings.iconFontWeight)

    first.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
    second.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
    first.typeface = typeface
    second.typeface = typeface

    val upGlyph = settings.arrowStyle.upGlyph
    val downGlyph = settings.arrowStyle.downGlyph
    when (settings.displayMode) {
      DisplayMode.BOTH -> {
        first.text = upGlyph + SpeedFormatter.formatCompact(sample.uploadBytesPerSec, settings.unitType, settings.numberBase)
        second.text = downGlyph + SpeedFormatter.formatCompact(sample.downloadBytesPerSec, settings.unitType, settings.numberBase)
        second.visibility = View.VISIBLE
      }
      DisplayMode.DOWNLOAD -> {
        first.text = downGlyph + SpeedFormatter.formatCompact(sample.downloadBytesPerSec, settings.unitType, settings.numberBase)
        second.visibility = View.GONE
      }
      DisplayMode.UPLOAD -> {
        first.text = upGlyph + SpeedFormatter.formatCompact(sample.uploadBytesPerSec, settings.unitType, settings.numberBase)
        second.visibility = View.GONE
      }
      DisplayMode.TOTAL -> {
        first.text = SpeedFormatter.formatCompact(sample.totalBytesPerSec, settings.unitType, settings.numberBase)
        second.visibility = View.GONE
      }
    }

    // Sync X/Y layout immediately from Settings sliders when not actively dragging.
    val params = layoutParams
    if (params != null && !isDragging && (params.x != settings.overlayOffsetX || params.y != settings.overlayOffsetY)) {
      params.x = settings.overlayOffsetX
      params.y = settings.overlayOffsetY
      runCatching { wm.updateViewLayout(root, params) }
    }
  }

  private fun detachInternal() {
    val view = rootView
    if (isAttached && view != null) {
      runCatching { wm.removeViewImmediate(view) }
    }
    rootView = null
    line1 = null
    line2 = null
    layoutParams = null
    isAttached = false
  }

  private fun makeTextView(settings: AppSettings): TextView = TextView(context).apply {
    setTextColor(Color.WHITE)
    setTextSize(TypedValue.COMPLEX_UNIT_SP, settings.overlayTextSizeSp.coerceIn(8f, 14f))
    includeFontPadding = false
    setLineSpacing(0f, 0.92f)
    fontFeatureSettings = "tnum"
    gravity = Gravity.CENTER
  }
}
