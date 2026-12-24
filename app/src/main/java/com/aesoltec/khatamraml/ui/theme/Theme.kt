package com.aesoltec.khatamraml.ui.theme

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

private val DarkColorScheme =
  darkColorScheme(
    primary = SandPrimaryDark,
    onPrimary = SandOnPrimaryDark,
    primaryContainer = Color(0xFF422C16),
    onPrimaryContainer = Color(0xFFFCE6BE),
    secondary = SandSecondaryDark,
    onSecondary = Color(0xFF201308),
    secondaryContainer = Color(0xFF352417),
    onSecondaryContainer = Color(0xFFF2DBC1),
    tertiary = SandTertiaryDark,
    onTertiary = Color(0xFF3B0912),
    tertiaryContainer = Color(0xFF561824),
    onTertiaryContainer = Color(0xFFFFD9DF),
    background = SandBackgroundDark,
    onBackground = SandOnBackgroundDark,
    surface = SandSurfaceDark,
    onSurface = SandOnSurfaceDark,
    surfaceVariant = Color(0xFF2E231A),
    onSurfaceVariant = Color(0xFFD4C1AB),
    surfaceContainerLowest = Color(0xFF100C09),
    surfaceContainerLow = Color(0xFF1A140F),
    surfaceContainer = Color(0xFF221A14),
    surfaceContainerHigh = Color(0xFF2C221A),
    surfaceContainerHighest = Color(0xFF362A20),
    outline = Color(0xFF8C6B49),
    outlineVariant = Color(0xFF4B3726)
  )

private val LightColorScheme =
  lightColorScheme(
    primary = SandPrimaryLight,
    onPrimary = SandOnPrimary,
    primaryContainer = Color(0xFFF1DFC2),
    onPrimaryContainer = Color(0xFF2E1A07),
    secondary = SandSecondaryLight,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEBE0CE),
    onSecondaryContainer = Color(0xFF2B1A0E),
    tertiary = SandTertiaryLight,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF8DEE2),
    onTertiaryContainer = Color(0xFF3B0A13),
    background = SandBackgroundLight,
    onBackground = SandOnBackground,
    surface = SandSurfaceLight,
    onSurface = SandOnSurface,
    surfaceVariant = Color(0xFFECE1CE),
    onSurfaceVariant = Color(0xFF52402E),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFDF8F0),
    surfaceContainer = Color(0xFFF4ECDE),
    surfaceContainerHigh = Color(0xFFECE1CE),
    surfaceContainerHighest = Color(0xFFE4D6BF),
    outline = Color(0xFF9C7B58),
    outlineVariant = Color(0xFFD4C1A6)
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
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
