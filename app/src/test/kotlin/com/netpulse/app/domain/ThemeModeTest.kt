package com.netpulse.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeModeTest {
  @Test
  fun exactlyThreeThemeOptionsExist() {
    assertEquals(listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK), ThemeMode.entries)
  }

  @Test
  fun legacyOledMigratesSafelyToDark() {
    assertEquals(ThemeMode.DARK, ThemeMode.fromStored("OLED"))
    assertEquals(ThemeMode.DARK, ThemeMode.fromStored("DARK"))
    assertEquals(ThemeMode.LIGHT, ThemeMode.fromStored("LIGHT"))
    assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStored("SYSTEM"))
    assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStored(null))
    assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStored("UNKNOWN"))
  }
}
