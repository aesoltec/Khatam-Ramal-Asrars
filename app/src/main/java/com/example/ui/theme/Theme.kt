package com.example.ui.theme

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
    primaryContainer = Color(0xFF4A311A),
    onPrimaryContainer = Color(0xFFFBE4C0),
    secondary = SandSecondaryDark,
    onSecondary = Color(0xFF1E1208),
    secondaryContainer = Color(0xFF3E2818),
    onSecondaryContainer = Color(0xFFF6DEC4),
    tertiary = SandTertiaryDark,
    onTertiary = Color(0xFFFFFFFF),
    background = SandBackgroundDark,
    onBackground = SandOnBackgroundDark,
    surface = SandSurfaceDark,
    onSurface = SandOnSurfaceDark,
    surfaceVariant = Color(0xFF322116),
    onSurfaceVariant = Color(0xFFD6C2A9),
    outline = Color(0xFF8C643E),
    outlineVariant = Color(0xFF553A23)
  )

private val LightColorScheme =
  lightColorScheme(
    primary = SandPrimaryLight,
    onPrimary = SandOnPrimary,
    primaryContainer = Color(0xFFE8D0AE),
    onPrimaryContainer = Color(0xFF331D08),
    secondary = SandSecondaryLight,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE2CBB0),
    onSecondaryContainer = Color(0xFF301A0A),
    tertiary = SandTertiaryLight,
    onTertiary = Color(0xFFFFFFFF),
    background = SandBackgroundLight,
    onBackground = SandOnBackground,
    surface = SandSurfaceLight,
    onSurface = SandOnSurface,
    surfaceVariant = Color(0xFFE2CEAD),
    onSurfaceVariant = Color(0xFF4C3623),
    outline = Color(0xFF9E7750),
    outlineVariant = Color(0xFFC7AC8B)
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
