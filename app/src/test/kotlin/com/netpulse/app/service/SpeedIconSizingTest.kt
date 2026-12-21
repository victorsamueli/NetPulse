package com.netpulse.app.service

import com.netpulse.app.domain.ArrowStyle
import com.netpulse.app.domain.IconSize
import org.junit.Assert.assertEquals
import org.junit.Test

class SpeedIconSizingTest {
  @Test
  fun fittedTypographyUsesBaseSizeWhenBothLinesFit() {
    val fitted = SpeedIconRenderer.computeFittedTypography(
      measuredFirst = 60f,
      measuredSecond = 82f,
      maxWidth = 94f,
      baseSize = 38f,
    )
    assertEquals(38f, fitted.textSize, 0.001f)
    assertEquals(1f, fitted.scaleX, 0.001f)
  }

  @Test
  fun fittedTypographyCompressesHorizontallyBeforeShrinkingHeight() {
    // Widest is 105px vs 94px max -> fits with scaleX = 94/105 (~0.895) at FULL 38f height
    val fitted = SpeedIconRenderer.computeFittedTypography(
      measuredFirst = 50f,
      measuredSecond = 105f,
      maxWidth = 94f,
      baseSize = 38f,
    )
    assertEquals(38f, fitted.textSize, 0.001f)
    assertEquals(94f / 105f, fitted.scaleX, 0.001f)
  }

  @Test
  fun fittedTypographyShrinksEquallyBeyondMinScaleX() {
    // Widest is 188px; at minScaleX=0.85 -> 159.8px > 94px -> BOTH lines shrink evenly
    val fitted = SpeedIconRenderer.computeFittedTypography(
      measuredFirst = 50f,
      measuredSecond = 188f,
      maxWidth = 94f,
      baseSize = 38f,
    )
    val expectedSize = 38f * (94f / (188f * SpeedIconRenderer.MIN_TEXT_SCALE_X))
    assertEquals(expectedSize, fitted.textSize, 0.001f)
    assertEquals(SpeedIconRenderer.MIN_TEXT_SCALE_X, fitted.scaleX, 0.001f)
  }

  @Test
  fun arrowStyleAndIconSizeFallbacksAndMigration() {
    assertEquals(ArrowStyle.ARROWS, ArrowStyle.fromStored(null))
    assertEquals(ArrowStyle.TRIANGLES, ArrowStyle.fromStored("TRIANGLES"))
    assertEquals(ArrowStyle.CHEVRONS, ArrowStyle.fromStored("CHEVRONS"))
    assertEquals(ArrowStyle.NONE, ArrowStyle.fromStored("NONE"))
    assertEquals(IconSize.MEDIUM, IconSize.fromStored(null, legacyScale = null))
    assertEquals(IconSize.SMALL, IconSize.fromStored(null, legacyScale = 0.80f))
    assertEquals(IconSize.MEDIUM, IconSize.fromStored(null, legacyScale = 1.0f))
    assertEquals(IconSize.LARGE, IconSize.fromStored(null, legacyScale = 1.15f))
    assertEquals(IconSize.LARGE, IconSize.fromStored("LARGE", legacyScale = 0.80f))
  }
}
