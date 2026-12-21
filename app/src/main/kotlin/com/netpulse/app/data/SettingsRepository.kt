package com.netpulse.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.netpulse.app.domain.AppSettings
import com.netpulse.app.domain.ArrowStyle
import com.netpulse.app.domain.DisplayMode
import com.netpulse.app.domain.IconFontWeight
import com.netpulse.app.domain.IndicatorMode
import com.netpulse.app.domain.NumberBase
import com.netpulse.app.domain.ThemeMode
import com.netpulse.app.domain.UnitType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.netPulseDataStore: DataStore<Preferences> by preferencesDataStore(name = "netpulse_settings")

class SettingsRepository(private val context: Context) {
  private object Keys {
    val MONITORING_ENABLED = booleanPreferencesKey("monitoring_enabled")
    val DISPLAY_MODE = stringPreferencesKey("display_mode")
    val UNIT_TYPE = stringPreferencesKey("unit_type")
    val NUMBER_BASE = stringPreferencesKey("number_base")
    val DECIMAL_PRECISION = intPreferencesKey("decimal_precision")
    val REFRESH_INTERVAL_MS = longPreferencesKey("refresh_interval_ms")
    val SMOOTHING_ENABLED = booleanPreferencesKey("smoothing_enabled")
    val PAUSE_ON_SCREEN_OFF = booleanPreferencesKey("pause_on_screen_off")
    val HIDE_WHEN_OFFLINE = booleanPreferencesKey("hide_when_offline")
    val IDLE_HIDE_BPS = longPreferencesKey("idle_hide_bps")
    val IDLE_HIDE_DELAY_SEC = intPreferencesKey("idle_hide_delay_sec")
    val SHOW_ON_LOCK_SCREEN = booleanPreferencesKey("show_on_lock_screen")
    val SHOW_DAILY_SUMMARY = booleanPreferencesKey("show_daily_summary")
    val BOLD_STATUS_ICON = booleanPreferencesKey("bold_status_icon")
    val ARROW_STYLE = stringPreferencesKey("arrow_style")
    val ICON_FONT_WEIGHT = stringPreferencesKey("icon_font_weight")
    val ICON_TEXT_SCALE = floatPreferencesKey("icon_text_scale")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val DAILY_MOBILE_CAP_MB = longPreferencesKey("daily_mobile_cap_mb")
    val MLAB_CONSENT = booleanPreferencesKey("mlab_consent_accepted")
    val BILLING_CYCLE_DAY = intPreferencesKey("billing_cycle_day")
    val GUIDED_TOUR_COMPLETED = booleanPreferencesKey("guided_tour_completed")
    val INDICATOR_MODE = stringPreferencesKey("indicator_mode")
    val OVERLAY_LOCKED = booleanPreferencesKey("overlay_locked")
    val OVERLAY_TEXT_SIZE_SP = floatPreferencesKey("overlay_text_size_sp")
    val OVERLAY_OFFSET_X = intPreferencesKey("overlay_offset_x")
    val OVERLAY_OFFSET_Y = intPreferencesKey("overlay_offset_y")
    val OVERLAY_SHOW_BG = booleanPreferencesKey("overlay_show_background")
    val KEEP_ALIVE_BG = booleanPreferencesKey("keep_alive_in_background")
  }

  val settings: Flow<AppSettings> = context.netPulseDataStore.data
    .catch { e ->
      if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw e
    }
    .map { prefs ->
      AppSettings(
        monitoringEnabled = prefs[Keys.MONITORING_ENABLED] ?: false,
        displayMode = enumOrDefault(prefs[Keys.DISPLAY_MODE], DisplayMode.BOTH),
        unitType = enumOrDefault(prefs[Keys.UNIT_TYPE], UnitType.BYTES),
        numberBase = enumOrDefault(prefs[Keys.NUMBER_BASE], NumberBase.BINARY),
        decimalPrecision = (prefs[Keys.DECIMAL_PRECISION] ?: 1).coerceIn(0, 2),
        refreshIntervalMs = (prefs[Keys.REFRESH_INTERVAL_MS] ?: 1_000L).coerceIn(500L, 5_000L),
        smoothingEnabled = prefs[Keys.SMOOTHING_ENABLED] ?: false,
        pauseOnScreenOff = prefs[Keys.PAUSE_ON_SCREEN_OFF] ?: true,
        hideWhenOffline = prefs[Keys.HIDE_WHEN_OFFLINE] ?: true,
        idleHideBytesPerSec = (prefs[Keys.IDLE_HIDE_BPS] ?: 0L).coerceAtLeast(0L),
        idleHideDelaySec = (prefs[Keys.IDLE_HIDE_DELAY_SEC] ?: 5).coerceIn(1, 30),
        showOnLockScreen = prefs[Keys.SHOW_ON_LOCK_SCREEN] ?: true,
        showDailySummaryInNotification = prefs[Keys.SHOW_DAILY_SUMMARY] ?: true,
        arrowStyle = ArrowStyle.fromStored(prefs[Keys.ARROW_STYLE]),
        iconFontWeight = IconFontWeight.fromStored(prefs[Keys.ICON_FONT_WEIGHT], prefs[Keys.BOLD_STATUS_ICON]),
        iconTextScale = (prefs[Keys.ICON_TEXT_SCALE] ?: 1.0f).coerceIn(0.75f, 1.15f),
        themeMode = ThemeMode.fromStored(prefs[Keys.THEME_MODE]),
        dailyMobileCapMb = (prefs[Keys.DAILY_MOBILE_CAP_MB] ?: 0L).coerceAtLeast(0L),
        mlabConsentAccepted = prefs[Keys.MLAB_CONSENT] ?: false,
        billingCycleDay = (prefs[Keys.BILLING_CYCLE_DAY] ?: 1).coerceIn(1, 28),
        guidedTourCompleted = prefs[Keys.GUIDED_TOUR_COMPLETED] ?: false,
        indicatorMode = IndicatorMode.fromStored(prefs[Keys.INDICATOR_MODE]),
        overlayLocked = prefs[Keys.OVERLAY_LOCKED] ?: false,
        overlayTextSizeSp = (prefs[Keys.OVERLAY_TEXT_SIZE_SP] ?: 10f).coerceIn(8f, 14f),
        overlayOffsetX = prefs[Keys.OVERLAY_OFFSET_X] ?: 0,
        overlayOffsetY = prefs[Keys.OVERLAY_OFFSET_Y] ?: 6,
        overlayShowBackground = prefs[Keys.OVERLAY_SHOW_BG] ?: false,
        keepAliveInBackground = prefs[Keys.KEEP_ALIVE_BG] ?: true,
      )
    }

  suspend fun setMonitoringEnabled(enabled: Boolean) = context.netPulseDataStore.edit {
    it[Keys.MONITORING_ENABLED] = enabled
  }

  suspend fun setDisplayMode(mode: DisplayMode) = context.netPulseDataStore.edit {
    it[Keys.DISPLAY_MODE] = mode.name
  }

  suspend fun setUnitType(unitType: UnitType) = context.netPulseDataStore.edit {
    it[Keys.UNIT_TYPE] = unitType.name
  }

  suspend fun setNumberBase(base: NumberBase) = context.netPulseDataStore.edit {
    it[Keys.NUMBER_BASE] = base.name
  }

  suspend fun setDecimalPrecision(decimals: Int) = context.netPulseDataStore.edit {
    it[Keys.DECIMAL_PRECISION] = decimals.coerceIn(0, 2)
  }

  suspend fun setRefreshIntervalMs(ms: Long) = context.netPulseDataStore.edit {
    it[Keys.REFRESH_INTERVAL_MS] = ms.coerceIn(500L, 5_000L)
  }

  suspend fun setSmoothingEnabled(enabled: Boolean) = context.netPulseDataStore.edit {
    it[Keys.SMOOTHING_ENABLED] = enabled
  }

  suspend fun setPauseOnScreenOff(enabled: Boolean) = context.netPulseDataStore.edit {
    it[Keys.PAUSE_ON_SCREEN_OFF] = enabled
  }

  suspend fun setHideWhenOffline(enabled: Boolean) = context.netPulseDataStore.edit {
    it[Keys.HIDE_WHEN_OFFLINE] = enabled
  }

  suspend fun setIdleHideBytesPerSec(bps: Long) = context.netPulseDataStore.edit {
    it[Keys.IDLE_HIDE_BPS] = bps.coerceAtLeast(0L)
  }

  suspend fun setShowOnLockScreen(show: Boolean) = context.netPulseDataStore.edit {
    it[Keys.SHOW_ON_LOCK_SCREEN] = show
  }

  suspend fun setShowDailySummary(show: Boolean) = context.netPulseDataStore.edit {
    it[Keys.SHOW_DAILY_SUMMARY] = show
  }

  suspend fun setArrowStyle(style: ArrowStyle) = context.netPulseDataStore.edit {
    it[Keys.ARROW_STYLE] = style.name
  }

  suspend fun setIconFontWeight(weight: IconFontWeight) = context.netPulseDataStore.edit {
    it[Keys.ICON_FONT_WEIGHT] = weight.name
    it[Keys.BOLD_STATUS_ICON] = (weight != IconFontWeight.REGULAR)
  }

  suspend fun setIconTextScale(scale: Float) = context.netPulseDataStore.edit {
    it[Keys.ICON_TEXT_SCALE] = scale.coerceIn(0.75f, 1.15f)
  }

  suspend fun setThemeMode(mode: ThemeMode) = context.netPulseDataStore.edit {
    it[Keys.THEME_MODE] = mode.name
  }

  suspend fun setDailyMobileCapMb(capMb: Long) = context.netPulseDataStore.edit {
    it[Keys.DAILY_MOBILE_CAP_MB] = capMb.coerceAtLeast(0L)
  }

  suspend fun setMlabConsentAccepted(accepted: Boolean) = context.netPulseDataStore.edit {
    it[Keys.MLAB_CONSENT] = accepted
  }

  suspend fun setBillingCycleDay(day: Int) = context.netPulseDataStore.edit {
    it[Keys.BILLING_CYCLE_DAY] = day.coerceIn(1, 28)
  }

  suspend fun setGuidedTourCompleted(completed: Boolean) = context.netPulseDataStore.edit {
    it[Keys.GUIDED_TOUR_COMPLETED] = completed
  }

  suspend fun setIndicatorMode(mode: IndicatorMode) = context.netPulseDataStore.edit {
    it[Keys.INDICATOR_MODE] = mode.name
  }

  suspend fun setOverlayLocked(locked: Boolean) = context.netPulseDataStore.edit {
    it[Keys.OVERLAY_LOCKED] = locked
  }

  suspend fun setOverlayTextSizeSp(sizeSp: Float) = context.netPulseDataStore.edit {
    it[Keys.OVERLAY_TEXT_SIZE_SP] = sizeSp.coerceIn(8f, 14f)
  }

  suspend fun setOverlayOffsetX(offsetX: Int) = context.netPulseDataStore.edit {
    it[Keys.OVERLAY_OFFSET_X] = offsetX
  }

  suspend fun setOverlayOffsetY(offsetY: Int) = context.netPulseDataStore.edit {
    it[Keys.OVERLAY_OFFSET_Y] = offsetY.coerceIn(0, 120)
  }

  suspend fun setOverlayShowBackground(show: Boolean) = context.netPulseDataStore.edit {
    it[Keys.OVERLAY_SHOW_BG] = show
  }

  suspend fun setKeepAliveInBackground(enabled: Boolean) = context.netPulseDataStore.edit {
    it[Keys.KEEP_ALIVE_BG] = enabled
  }

  private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T =
    if (raw == null) default else runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
}
