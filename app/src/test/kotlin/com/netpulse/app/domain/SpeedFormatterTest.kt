package com.netpulse.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SpeedFormatterTest {
  @Test
  fun binaryBytesFormatting() {
    assertEquals("0 B/s", SpeedFormatter.formatFull(0L, UnitType.BYTES, NumberBase.BINARY, 1))
    assertEquals("1.0 KiB/s", SpeedFormatter.formatFull(1_024L, UnitType.BYTES, NumberBase.BINARY, 1))
    assertEquals("2.0 MiB/s", SpeedFormatter.formatFull(2L * 1024 * 1024, UnitType.BYTES, NumberBase.BINARY, 1))
  }

  @Test
  fun siBitsFormatting() {
    assertEquals("0 bps", SpeedFormatter.formatFull(0L, UnitType.BITS, NumberBase.SI, 1))
    assertEquals("8.0 Kbps", SpeedFormatter.formatFull(1_000L, UnitType.BITS, NumberBase.SI, 1))
    assertEquals("8.0 Mbps", SpeedFormatter.formatFull(1_000_000L, UnitType.BITS, NumberBase.SI, 1))
  }

  @Test
  fun compactStatusBarFormattingStaysShort() {
    assertEquals("0B", SpeedFormatter.formatCompact(0L, UnitType.BYTES, NumberBase.BINARY))
    assertEquals("480K", SpeedFormatter.formatCompact(480L * 1024, UnitType.BYTES, NumberBase.BINARY))
    assertEquals("1.4M", SpeedFormatter.formatCompact((1.45 * 1024 * 1024).toLong(), UnitType.BYTES, NumberBase.BINARY))
    assertEquals("12M", SpeedFormatter.formatCompact(12L * 1024 * 1024, UnitType.BYTES, NumberBase.BINARY))
    assertEquals("1.2G", SpeedFormatter.formatCompact(150_000_000L, UnitType.BITS, NumberBase.SI))
  }

  @Test
  fun durationFormatting() {
    assertEquals("00m 05s", SpeedFormatter.formatDuration(5_000L))
    assertEquals("02m 15s", SpeedFormatter.formatDuration(135_000L))
    assertEquals("1h 01m 01s", SpeedFormatter.formatDuration(3_661_000L))
  }
}
