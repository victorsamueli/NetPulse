package com.netpulse.app.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.netpulse.app.domain.ThemeMode

val DownloadAccent = Color(0xFF00C896)
val UploadAccent = Color(0xFF4F8CFF)
val WifiAccent = Color(0xFF3B82F6)
val MobileAccent = Color(0xFFFF8A3D)
val AlertAmber = Color(0xFFF59E0B)
val HeroSlateLight = Color(0xFF495276)
val HeroSlateDark = Color(0xFF283049)

private val BrandLightScheme = lightColorScheme(
  primary = Color(0xFF485178),
  onPrimary = Color.White,
  primaryContainer = Color(0xFFDCE1F5),
  onPrimaryContainer = Color(0xFF171D35),
  secondary = Color(0xFF008F6B),
  onSecondary = Color.White,
  background = Color(0xFFF8F9FD),
  surface = Color(0xFFF8F9FD),
  surfaceContainer = Color(0xFFF1F3F9),
  surfaceContainerLow = Color(0xFFFFFFFF),
  surfaceContainerHigh = Color(0xFFE7EAF4),
  outlineVariant = Color(0xFFDDE1EE),
)

private val BrandDarkScheme = darkColorScheme(
  primary = Color(0xFF9BA8DF),
  onPrimary = Color(0xFF171F40),
  primaryContainer = Color(0xFF2F385C),
  onPrimaryContainer = Color(0xFFDCE1F5),
  secondary = Color(0xFF5CE1B8),
  onSecondary = Color(0xFF003828),
  background = Color(0xFF10131C),
  surface = Color(0xFF10131C),
  surfaceContainer = Color(0xFF181C28),
  surfaceContainerLow = Color(0xFF141822),
  surfaceContainerHigh = Color(0xFF212636),
  outlineVariant = Color(0xFF2C3347),
)

@Composable
fun NetPulseTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  dynamicColor: Boolean = true,
  content: @Composable () -> Unit,
) {
  val context = LocalContext.current
  val systemDark = isSystemInDarkTheme()
  val isDark = when (themeMode) {
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
    ThemeMode.SYSTEM -> systemDark
  }

  val colorScheme = when {
    dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
      if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    isDark -> BrandDarkScheme
    else -> BrandLightScheme
  }

  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window ?: return@SideEffect
      val controller = WindowCompat.getInsetsController(window, view)
      controller.isAppearanceLightStatusBars = !isDark
      controller.isAppearanceLightNavigationBars = !isDark
    }
  }

  MaterialTheme(
    colorScheme = colorScheme,
    content = content,
  )
}
