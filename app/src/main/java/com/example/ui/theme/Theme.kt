package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
  primary = AccentCyan,
  onPrimary = Color.Black,
  secondary = AccentPurple,
  onSecondary = Color.White,
  tertiary = AccentBlue,
  background = DarkBackground,
  surface = Color(0xFF131B2E),
  onBackground = DarkTextPrimary,
  onSurface = DarkTextPrimary,
  outline = DarkGlassBorder
)

private val LightColorScheme = lightColorScheme(
  primary = AccentBlue,
  onPrimary = Color.White,
  secondary = AccentCyan,
  onSecondary = Color.White,
  tertiary = AccentPurple,
  background = GlassBackground,
  surface = Color.White,
  onBackground = TextPrimary,
  onSurface = TextPrimary,
  outline = GlassBorder
)

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false, // Keep intentional custom glassmorphic palette
  content: @Composable () -> Unit
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    content = content
  )
}
