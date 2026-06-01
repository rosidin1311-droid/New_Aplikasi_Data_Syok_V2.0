package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

import androidx.compose.ui.graphics.Color

private val DarkColorScheme =
  darkColorScheme(
    primary = IndustrialPink,
    secondary = SteelGray,
    tertiary = LightPinkAccent,
    background = DarkCharcoal,
    surface = DarkCharcoal,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = DarkCharcoal,
    onBackground = Color.White,
    onSurface = Color.White
  )

private val LightColorScheme =
  lightColorScheme(
    primary = IndustrialPink,
    secondary = SteelGray,
    tertiary = LightPinkAccent,
    background = Color.White,
    surface = SoftWhite,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = DarkCharcoal,
    surfaceVariant = SteelBlueLight,
    onSurfaceVariant = DarkCharcoal,
    onBackground = DarkCharcoal,
    onSurface = DarkCharcoal
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Dynamic color is false by default to ensure our branding is preserved
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
