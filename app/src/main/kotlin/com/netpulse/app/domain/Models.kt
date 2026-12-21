package com.netpulse.app.domain

import kotlinx.serialization.Serializable

enum class DisplayMode(val label: String) {
  BOTH("Up & Down"),
  DOWNLOAD("Download"),
  UPLOAD("Upload"),
  TOTAL("Total"),
}

enum class IndicatorMode(val label: String) {
  STATUS_BAR("Status Bar"),
  FLOATING_PILL("Floating Pill"),
  BOTH("Both");

  companion object {
    /** Safely migrates legacy stored values (e.g. removed ZERO_NOTIFICATION -> FLOATING_PILL). */
    fun fromStored(raw: String?): IndicatorMode = when (raw) {
      "ZERO_NOTIFICATION" -> FLOATING_PILL
      else -> entries.firstOrNull { it.name == raw } ?: STATUS_BAR
    }
  }
}

enum class ArrowStyle(val label: String, val upGlyph: String, val downGlyph: String) {
  ARROWS("Arrows (↑ ↓)", "↑", "↓"),
  TRIANGLES("Triangles (▲ ▼)", "▲", "▼"),
  CHEVRONS("Chevrons (⌃ ⌄)", "⌃", "⌄"),
  NONE("None", "", "");

  companion object {
    fun fromStored(raw: String?): ArrowStyle =
      entries.firstOrNull { it.name == raw } ?: ARROWS
  }
}

enum class IconFontWeight(val label: String) {
  REGULAR("Regular"),
  MEDIUM("Medium"),
  BOLD("Bold");

  companion object {
    fun fromStored(raw: String?, legacyBold: Boolean?): IconFontWeight =
      entries.firstOrNull { it.name == raw }
        ?: if (legacyBold == false) REGULAR else BOLD
  }
}

enum class UnitType(val label: String) {
  BYTES("Bytes/s (KB/s, MB/s)"),
  BITS("Bits/s (Kbps, Mbps)"),
}

enum class NumberBase(val factor: Double, val label: String) {
  BINARY(1024.0, "Binary (1024)"),
  SI(1000.0, "SI Decimal (1000)"),
}

enum class ThemeMode(val label: String) {
  SYSTEM("System Default"),
  LIGHT("Light"),
  DARK("Dark");

  companion object {
    /** Safely migrates legacy stored values (e.g. removed "OLED" mode -> DARK). */
    fun fromStored(raw: String?): ThemeMode = when (raw) {
      "OLED" -> DARK
      "LIGHT" -> LIGHT
      "DARK" -> DARK
      else -> SYSTEM
    }
  }
}

enum class HistoryRange(val days: Int, val label: String) {
  SEVEN_DAYS(7, "7D"),
  THIRTY_DAYS(30, "1M"),
  NINETY_DAYS(90, "3M"),
}

enum class AppSortOrder(val label: String) {
  TOTAL("Total"),
  WIFI("Wi-Fi"),
  MOBILE("Mobile"),
  NAME("Name"),
}

data class AppSettings(
  val monitoringEnabled: Boolean = false,
  val displayMode: DisplayMode = DisplayMode.BOTH,
  val unitType: UnitType = UnitType.BYTES,
  val numberBase: NumberBase = NumberBase.BINARY,
  val decimalPrecision: Int = 1,
  val refreshIntervalMs: Long = 1_000L,
  val smoothingEnabled: Boolean = false,
  val pauseOnScreenOff: Boolean = true,
  val hideWhenOffline: Boolean = true,
  val idleHideBytesPerSec: Long = 0L,
  val idleHideDelaySec: Int = 5,
  val showOnLockScreen: Boolean = true,
  val showDailySummaryInNotification: Boolean = true,
  val arrowStyle: ArrowStyle = ArrowStyle.ARROWS,
  val iconFontWeight: IconFontWeight = IconFontWeight.BOLD,
  val iconTextScale: Float = 1.0f,
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val dailyMobileCapMb: Long = 0L,
  val mlabConsentAccepted: Boolean = false,
  val billingCycleDay: Int = 1,
  val guidedTourCompleted: Boolean = false,
  val indicatorMode: IndicatorMode = IndicatorMode.STATUS_BAR,
  val overlayLocked: Boolean = false,
  val overlayTextSizeSp: Float = 10f,
  val overlayOffsetX: Int = 0,
  val overlayOffsetY: Int = 6,
  val overlayShowBackground: Boolean = false,
  val keepAliveInBackground: Boolean = true,
)

data class SpeedSample(
  val downloadBytesPerSec: Long,
  val uploadBytesPerSec: Long,
  val elapsedMs: Long,
) {
  val totalBytesPerSec: Long get() = (downloadBytesPerSec + uploadBytesPerSec).coerceAtLeast(0L)

  companion object {
    val ZERO = SpeedSample(0L, 0L, 0L)
  }
}

data class LinkInfo(
  val isConnected: Boolean = false,
  val transport: String = "Offline",
  val isVpnActive: Boolean = false,
  val networkName: String = "",
  val linkDownMbps: Int = 0,
  val linkUpMbps: Int = 0,
  val frequencyLabel: String = "",
  val signalDbm: Int? = null,
)

@Serializable
data class DailyUsage(
  val dateIso: String,
  val wifiRxBytes: Long,
  val wifiTxBytes: Long,
  val mobileRxBytes: Long,
  val mobileTxBytes: Long,
) {
  val wifiTotal: Long get() = wifiRxBytes + wifiTxBytes
  val mobileTotal: Long get() = mobileRxBytes + mobileTxBytes
  val grandTotal: Long get() = wifiTotal + mobileTotal
}

data class AppUsage(
  val packageName: String,
  val appName: String,
  val uid: Int,
  val isSystemApp: Boolean,
  val wifiBytes: Long,
  val mobileBytes: Long,
) {
  val totalBytes: Long get() = wifiBytes + mobileBytes
}

@Serializable
data class SpeedTestResult(
  val id: Long = 0L,
  val timestampMs: Long,
  val downloadMbps: Double,
  val uploadMbps: Double,
  val pingMs: Double,
  val jitterMs: Double,
  val serverName: String,
  val serverCity: String,
  val transport: String,
)

enum class SpeedTestPhase {
  IDLE,
  LOCATING,
  DOWNLOADING,
  UPLOADING,
  DONE,
  ERROR,
}

data class SpeedTestState(
  val phase: SpeedTestPhase = SpeedTestPhase.IDLE,
  val progress: Float = 0f,
  val liveDownloadMbps: Double = 0.0,
  val liveUploadMbps: Double = 0.0,
  val pingMs: Double = 0.0,
  val jitterMs: Double = 0.0,
  val serverName: String = "",
  val serverCity: String = "",
  val errorMessage: String? = null,
  val result: SpeedTestResult? = null,
)
