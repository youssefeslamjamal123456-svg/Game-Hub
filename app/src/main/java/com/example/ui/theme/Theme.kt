package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = VividPurple,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF4C1D95),
    onPrimaryContainer = Color(0xFFF3E8FF),
    secondary = NeonMagenta,
    onSecondary = Color(0xFF2E0521),
    secondaryContainer = Color(0xFF5B184B),
    onSecondaryContainer = Color(0xFFFCE7F3),
    tertiary = WarmGold,
    onTertiary = Color(0xFF2E1A00),
    background = VioletDeep,
    onBackground = Color.White,
    surface = Color(0xFF230E48),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF34186B),
    onSurfaceVariant = Color(0xFFE2D4FA),
    outline = Color(0x70C084FC),
    error = CrimsonAlert
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF7C3AED),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF3B0764),
    secondary = Color(0xFFDB2777),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFCE7F3),
    onSecondaryContainer = Color(0xFF500724),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    background = LightBgMid,
    onBackground = LightInk,
    surface = Color(0xFFFCF9FF),
    onSurface = LightInk,
    surfaceVariant = Color(0xFFEFE6FF),
    onSurfaceVariant = LightMuted,
    outline = Color(0x4D7C3AED),
    error = CrimsonAlert
)

@Composable
fun LammaGamesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}
