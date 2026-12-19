package com.netpulse.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SpeedCalculatorTest {
  @Test
  fun firstTickReturnsZeroAndEstablishesBaseline() {
    val calc = SpeedCalculator()
    val sample = calc.onSample(rxBytes = 10_000L, txBytes = 5_000L, elapsedMs = 1_000L)
    assertEquals(0L, sample.downloadBytesPerSec)
    assertEquals(0L, sample.uploadBytesPerSec)
  }

  @Test
  fun driftCorrectedRateAccountsForActualElapsedTime() {
    val calc = SpeedCalculator()
    calc.onSample(rxBytes = 0L, txBytes = 0L, elapsedMs = 1_000L)
    // 2000 bytes in 2000 ms => 1000 B/s (not 2000 B/s)
    val sample = calc.onSample(rxBytes = 2_000L, txBytes = 1_000L, elapsedMs = 3_000L)
    assertEquals(1_000L, sample.downloadBytesPerSec)
    assertEquals(500L, sample.uploadBytesPerSec)
  }

  @Test
  fun counterResetClampsNegativeDeltaToZero() {
    val calc = SpeedCalculator()
    calc.onSample(rxBytes = 50_000L, txBytes = 20_000L, elapsedMs = 1_000L)
    val sample = calc.onSample(rxBytes = 1_000L, txBytes = 500L, elapsedMs = 2_000L)
    assertEquals(0L, sample.downloadBytesPerSec)
    assertEquals(0L, sample.uploadBytesPerSec)
  }

  @Test
  fun negativeTrafficStatsResetsBaselineSafely() {
    val calc = SpeedCalculator()
    calc.onSample(rxBytes = 1_000L, txBytes = 1_000L, elapsedMs = 1_000L)
    val bad = calc.onSample(rxBytes = -1L, txBytes = -1L, elapsedMs = 2_000L)
    assertEquals(0L, bad.downloadBytesPerSec)
    // Next valid sample acts as fresh baseline
    val fresh = calc.onSample(rxBytes = 5_000L, txBytes = 2_000L, elapsedMs = 3_000L)
    assertEquals(0L, fresh.downloadBytesPerSec)
  }

  @Test
  fun smoothingDampensSpikes() {
    val calc = SpeedCalculator(emaAlpha = 0.5)
    calc.onSample(0L, 0L, 0L, smoothing = true)
    val s1 = calc.onSample(10_000L, 0L, 1_000L, smoothing = true)
    assertEquals(5_000L, s1.downloadBytesPerSec)
  }
}
