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
 * Manages a subtle translucent floating pill at the top edge of the screen.
 * - Horizontally draggable along the status bar when unlocked
 * - Renders both ↑ and ↓ lines at identical font size with tabular numerals
 * - Uses TYPE_APPLICATION_OVERLAY (requires user-granted SYSTEM_ALERT_WINDOW)
 */
class FloatingOverlayController(
  private val context: Context,
  private val onOffsetChanged: (Int) -> Unit,
) {
  private val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
  private val mainHandler = Handler(Looper.getMainLooper())

  private var rootView: LinearLayout? = null
  private var line1: TextView? = null
  private var line2: TextView? = null
  private var layoutParams: WindowManager.LayoutParams? = null
  private var isAttached = false
  private var currentSettings = AppSettings()

  fun update(sample: SpeedSample, settings: AppSettings, visible: Boolean) {
    currentSettings = settings
    val shouldShow = visible &&
      (settings.indicatorMode == IndicatorMode.FLOATING_PILL || settings.indicatorMode == IndicatorMode.BOTH) &&
      Settings.canDrawOverlays(context)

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

    val density = context.resources.displayMetrics.density
    val padH = (6 * density).roundToInt()
    val padV = (2 * density).roundToInt()

    val bg = GradientDrawable().apply {
      shape = GradientDrawable.RECTANGLE
      cornerRadius = 10f * density
      setColor(Color.argb(185, 17, 22, 34))
      setStroke((0.8f * density).roundToInt().coerceAtLeast(1), Color.argb(70, 255, 255, 255))
    }

    val container = LinearLayout(context).apply {
      orientation = LinearLayout.VERTICAL
      gravity = Gravity.CENTER_HORIZONTAL
      background = bg
      setPadding(padH, padV, padH, padV)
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
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
      android.graphics.PixelFormat.TRANSLUCENT,
    ).apply {
      gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
      x = settings.overlayOffsetX
      y = (2 * density).roundToInt()
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
      }
    }

    var startX = 0
    var startTouchX = 0f
    container.setOnTouchListener { _, event ->
      if (currentSettings.overlayLocked) return@setOnTouchListener false
      when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
          startX = params.x
          startTouchX = event.rawX
          true
        }
        MotionEvent.ACTION_MOVE -> {
          val maxOffset = (context.resources.displayMetrics.widthPixels * 0.44f).roundToInt()
          val nextX = (startX + (event.rawX - startTouchX)).roundToInt().coerceIn(-maxOffset, maxOffset)
          params.x = nextX
          runCatching { wm.updateViewLayout(container, params) }
          true
        }
        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
          onOffsetChanged(params.x)
          true
        }
        else -> false
      }
    }

    val added = runCatching {
      wm.addView(container, params)
    }.isSuccess
    if (added) {
      rootView = container
      line1 = first
      line2 = second
      layoutParams = params
      isAttached = true
    }
  }

  private fun applyContentAndStyle(sample: SpeedSample, settings: AppSettings) {
    val first = line1 ?: return
    val second = line2 ?: return
    val sizeSp = settings.overlayTextSizeSp.coerceIn(8f, 14f)
    val typeface = if (settings.boldStatusIcon) {
      Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    } else {
      Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }

    first.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
    second.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
    first.typeface = typeface
    second.typeface = typeface

    when (settings.displayMode) {
      DisplayMode.BOTH -> {
        first.text = "↑" + SpeedFormatter.formatCompact(sample.uploadBytesPerSec, settings.unitType, settings.numberBase)
        second.text = "↓" + SpeedFormatter.formatCompact(sample.downloadBytesPerSec, settings.unitType, settings.numberBase)
        second.visibility = View.VISIBLE
      }
      DisplayMode.DOWNLOAD -> {
        first.text = "↓" + SpeedFormatter.formatCompact(sample.downloadBytesPerSec, settings.unitType, settings.numberBase)
        second.visibility = View.GONE
      }
      DisplayMode.UPLOAD -> {
        first.text = "↑" + SpeedFormatter.formatCompact(sample.uploadBytesPerSec, settings.unitType, settings.numberBase)
        second.visibility = View.GONE
      }
      DisplayMode.TOTAL -> {
        first.text = SpeedFormatter.formatCompact(sample.totalBytesPerSec, settings.unitType, settings.numberBase)
        second.visibility = View.GONE
      }
    }

    // Keep position synced when Reset Position is tapped in Settings.
    val params = layoutParams
    val root = rootView
    if (params != null && root != null && settings.overlayLocked && params.x != settings.overlayOffsetX) {
      params.x = settings.overlayOffsetX
      runCatching { wm.updateViewLayout(root, params) }
    } else if (params != null && root != null && settings.overlayOffsetX == 0 && params.x != 0) {
      params.x = 0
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
    setLineSpacing(0f, 0.95f)
    fontFeatureSettings = "tnum"
    gravity = Gravity.CENTER
  }
}
