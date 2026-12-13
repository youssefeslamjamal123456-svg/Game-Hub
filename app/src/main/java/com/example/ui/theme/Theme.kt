package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = NeonMagenta,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF4B1D5C),
    onPrimaryContainer = Color(0xFFFFD8EC),
    secondary = ElectricTeal,
    onSecondary = Color(0xFF062925),
    secondaryContainer = Color(0xFF0E4A50),
    onSecondaryContainer = Color(0xFFB5FFF4),
    tertiary = WarmGold,
    onTertiary = Color(0xFF2B2000),
    background = IndigoNight,
    onBackground = Color.White,
    surface = Color(0xFF1F164A),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF2D2166),
    onSurfaceVariant = Color(0xFFD5CEF2),
    outline = Color(0x66FFFFFF),
    error = CrimsonAlert
)

private val LightColors = lightColorScheme(
    primary = Color(0xFFD81B60),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD9E6),
    onPrimaryContainer = Color(0xFF4A001E),
    secondary = Color(0xFF00897B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC2F5ED),
    onSecondaryContainer = Color(0xFF00362F),
    tertiary = Color(0xFFF59E0B),
    onTertiary = Color(0xFF241600),
    background = LightBgMid,
    onBackground = LightInk,
    surface = Color(0xFFFDFBFF),
    onSurface = LightInk,
    surfaceVariant = Color(0xFFEDE8FA),
    onSurfaceVariant = LightMuted,
    outline = Color(0x401E1448),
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
