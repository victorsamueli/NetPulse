package com.netpulse.app.domain

import java.util.Locale
import kotlin.math.floor
import kotlin.math.roundToLong

/**
 * Formats throughput rates and byte totals with configurable unit systems:
 * - [UnitType.BYTES] vs [UnitType.BITS]
 * - [NumberBase.BINARY] (1024) vs [NumberBase.SI] (1000)
 * - Fixed-width-friendly compact formatting for the status bar icon (<= 4 chars where practical).
 */
object SpeedFormatter {
  private val BYTE_UNITS_SI = arrayOf("B/s", "KB/s", "MB/s", "GB/s", "TB/s")
  private val BYTE_UNITS_BIN = arrayOf("B/s", "KiB/s", "MiB/s", "GiB/s", "TiB/s")
  private val BIT_UNITS = arrayOf("bps", "Kbps", "Mbps", "Gbps", "Tbps")
  private val COMPACT_SUFFIX = arrayOf("", "K", "M", "G", "T")

  fun formatFull(
    bytesPerSec: Long,
    unitType: UnitType = UnitType.BYTES,
    numberBase: NumberBase = NumberBase.BINARY,
    decimals: Int = 1,
  ): String {
    val (value, unit) = formatParts(bytesPerSec, unitType, numberBase, decimals)
    return "$value $unit"
  }

  fun formatParts(
    bytesPerSec: Long,
    unitType: UnitType = UnitType.BYTES,
    numberBase: NumberBase = NumberBase.BINARY,
    decimals: Int = 1,
  ): Pair<String, String> {
    val safeBps = bytesPerSec.coerceAtLeast(0L)
    val base = if (unitType == UnitType.BITS) 1000.0 else numberBase.factor
    val scaledInput = if (unitType == UnitType.BITS) safeBps * 8.0 else safeBps.toDouble()
    val units = when {
      unitType == UnitType.BITS -> BIT_UNITS
      numberBase == NumberBase.SI -> BYTE_UNITS_SI
      else -> BYTE_UNITS_BIN
    }

    var value = scaledInput
    var unitIdx = 0
    while (value >= base && unitIdx < units.lastIndex) {
      value /= base
      unitIdx++
    }

    val safeDecimals = decimals.coerceIn(0, 2)
    val formatted = if (unitIdx == 0 || safeDecimals == 0) {
      value.roundToLong().toString()
    } else {
      String.format(Locale.US, "%.${safeDecimals}f", value)
    }
    return formatted to units[unitIdx]
  }

  /**
   * Compact 3–4 char value suitable for the 96×96 status-bar bitmap (e.g. "0", "480K", "1.4M").
   */
  fun formatCompact(
    bytesPerSec: Long,
    unitType: UnitType = UnitType.BYTES,
    numberBase: NumberBase = NumberBase.BINARY,
  ): String {
    val safeBps = bytesPerSec.coerceAtLeast(0L)
    val base = if (unitType == UnitType.BITS) 1000.0 else numberBase.factor
    var value = if (unitType == UnitType.BITS) safeBps * 8.0 else safeBps.toDouble()
    var unitIdx = 0

    while (value >= base && unitIdx < COMPACT_SUFFIX.lastIndex) {
      value /= base
      unitIdx++
    }

    val suffix = if (unitIdx == 0) {
      if (unitType == UnitType.BITS) "b" else "B"
    } else {
      COMPACT_SUFFIX[unitIdx]
    }

    if (unitIdx == 0) {
      return "${value.toLong()}$suffix"
    }

    // Keep within ~4 chars: 1 decimal when < 10 (e.g. "1.4M"), integer when >= 10 (e.g. "124K").
    return if (value < 10.0) {
      val floored = floor(value * 10.0) / 10.0
      if (floored % 1.0 == 0.0) {
        "${floored.toLong()}$suffix"
      } else {
        String.format(Locale.US, "%.1f%s", floored, suffix)
      }
    } else {
      "${value.roundToLong()}$suffix"
    }
  }

  fun formatBytes(bytes: Long, base: NumberBase = NumberBase.BINARY): String {
    val safe = bytes.coerceAtLeast(0L)
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var value = safe.toDouble()
    var idx = 0
    val step = base.factor
    while (value >= step && idx < units.lastIndex) {
      value /= step
      idx++
    }
    return when {
      idx == 0 -> "${safe} B"
      value >= 100.0 -> String.format(Locale.US, "%.0f %s", value, units[idx])
      value >= 10.0 -> String.format(Locale.US, "%.1f %s", value, units[idx])
      else -> String.format(Locale.US, "%.2f %s", value, units[idx])
    }
  }

  fun formatDuration(elapsedMs: Long): String {
    val totalSec = (elapsedMs / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0) {
      String.format(Locale.US, "%dh %02dm %02ds", h, m, s)
    } else {
      String.format(Locale.US, "%02dm %02ds", m, s)
    }
  }
}
