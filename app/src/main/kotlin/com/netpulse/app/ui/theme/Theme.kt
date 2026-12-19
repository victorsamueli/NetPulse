package com.netpulse.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.netpulse.app.domain.ThemeMode

val DownloadAccent = Color(0xFF00C896)
val UploadAccent = Color(0xFF4F8CFF)
val WifiAccent = Color(0xFF3B82F6)
val MobileAccent = Color(0xFFFF8A3D)
val AlertAmber = Color(0xFFF59E0B)

private val BrandLightScheme = lightColorScheme(
  primary = Color(0xFF006C52),
  onPrimary = Color.White,
  primaryContainer = Color(0xFF9DF2D5),
  onPrimaryContainer = Color(0xFF002117),
  secondary = Color(0xFF2D5FD1),
  onSecondary = Color.White,
  background = Color(0xFFF6FAF8),
  surface = Color(0xFFF6FAF8),
  surfaceContainer = Color(0xFFEDF3F0),
)

private val BrandDarkScheme = darkColorScheme(
  primary = Color(0xFF5CE1B8),
  onPrimary = Color(0xFF003828),
  primaryContainer = Color(0xFF00513C),
  onPrimaryContainer = Color(0xFF9DF2D5),
  secondary = Color(0xFF8AB4FF),
  onSecondary = Color(0xFF002B75),
  background = Color(0xFF0F1413),
  surface = Color(0xFF0F1413),
  surfaceContainer = Color(0xFF171E1C),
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

  MaterialTheme(
    colorScheme = colorScheme,
    content = content,
  )
}
