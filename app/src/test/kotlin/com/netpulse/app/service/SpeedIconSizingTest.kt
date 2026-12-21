package com.netpulse.app.service

import com.netpulse.app.domain.ArrowStyle
import com.netpulse.app.domain.IconFontWeight
import com.netpulse.app.domain.IndicatorMode
import org.junit.Assert.assertEquals
import org.junit.Test

class SpeedIconSizingTest {
  @Test
  fun sharedTextSizeUsesBaseWhenBothLinesFit() {
    val size = SpeedIconRenderer.computeSharedTextSize(
      measuredFirst = 60f,
      measuredSecond = 82f,
      maxWidth = 94f,
      baseSize = 40f,
    )
    assertEquals(40f, size, 0.001f)
  }

  @Test
  fun sharedTextSizeShrinksEquallyBasedOnWidestLine() {
    // Line 1 is narrow ("↑0B"), Line 2 is wide ("↓12.4M" = 188px vs 94px max) -> BOTH get 20f
    val size = SpeedIconRenderer.computeSharedTextSize(
      measuredFirst = 50f,
      measuredSecond = 188f,
      maxWidth = 94f,
      baseSize = 40f,
    )
    assertEquals(20f, size, 0.001f)
  }

  @Test
  fun indicatorModeFallbackDefaultsAndMigratesSafely() {
    assertEquals(IndicatorMode.STATUS_BAR, IndicatorMode.fromStored(null))
    assertEquals(IndicatorMode.STATUS_BAR, IndicatorMode.fromStored("UNKNOWN"))
    assertEquals(IndicatorMode.FLOATING_PILL, IndicatorMode.fromStored("FLOATING_PILL"))
    assertEquals(IndicatorMode.FLOATING_PILL, IndicatorMode.fromStored("ZERO_NOTIFICATION"))
    assertEquals(IndicatorMode.BOTH, IndicatorMode.fromStored("BOTH"))
  }

  @Test
  fun arrowStyleAndFontWeightFallbacksAndMigration() {
    assertEquals(ArrowStyle.ARROWS, ArrowStyle.fromStored(null))
    assertEquals(ArrowStyle.TRIANGLES, ArrowStyle.fromStored("TRIANGLES"))
    assertEquals(ArrowStyle.CHEVRONS, ArrowStyle.fromStored("CHEVRONS"))
    assertEquals(ArrowStyle.NONE, ArrowStyle.fromStored("NONE"))
    assertEquals(IconFontWeight.REGULAR, IconFontWeight.fromStored(null, legacyBold = false))
    assertEquals(IconFontWeight.BOLD, IconFontWeight.fromStored(null, legacyBold = true))
    assertEquals(IconFontWeight.MEDIUM, IconFontWeight.fromStored("MEDIUM", legacyBold = false))
  }
}
