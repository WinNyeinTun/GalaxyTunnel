package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class GalaxyExtendedColors(
    val isDark: Boolean,
    val bgPrimary: Color,
    val bgSecondary: Color,
    val surfaceElevated: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accentPrimary: Color,
    val onAccentPrimary: Color,
    val accentBlue: Color,
    val accentCyan: Color,
    val accentSky: Color,
    val accentIndigo: Color,
    val accentEmerald: Color,
    val accentAmber: Color,
    val accentRose: Color,
    val accentViolet: Color,
    val accentTeal: Color,
    val accentOrange: Color,
)

private val DarkExtendedColors = GalaxyExtendedColors(
    isDark = true,
    bgPrimary = DarkBgPrimary,
    bgSecondary = DarkBgSecondary,
    surfaceElevated = DarkSurfaceElevated,
    border = DarkBorder,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    accentPrimary = Color(0xFFFFFFFF),
    onAccentPrimary = Color(0xFF0C0C0E),
    accentBlue = Color(0xFFFFFFFF),
    accentCyan = Color(0xFFE4E4E7),
    accentSky = Color(0xFFFFFFFF),
    accentIndigo = Color(0xFFD4D4D8),
    accentEmerald = GalaxyEmeraldLight,
    accentAmber = GalaxyAmberLight,
    accentRose = GalaxyRoseLight,
    accentViolet = Color(0xFFD4D4D8),
    accentTeal = GalaxyEmeraldLight,
    accentOrange = GalaxyOrange,
)

private val LightExtendedColors = GalaxyExtendedColors(
    isDark = false,
    bgPrimary = LightBgPrimary,
    bgSecondary = LightBgSecondary,
    surfaceElevated = LightSurfaceElevated,
    border = LightBorder,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    accentPrimary = Color(0xFF111113),
    onAccentPrimary = Color(0xFFFFFFFF),
    accentBlue = Color(0xFF111113),
    accentCyan = Color(0xFF27272A),
    accentSky = Color(0xFF111113),
    accentIndigo = Color(0xFF3F3F46),
    accentEmerald = LightAccentEmerald,
    accentAmber = LightAccentAmber,
    accentRose = LightAccentRose,
    accentViolet = Color(0xFF3F3F46),
    accentTeal = LightAccentEmerald,
    accentOrange = LightAccentOrange,
)

val LocalGalaxyColors = staticCompositionLocalOf { DarkExtendedColors }

private val GalaxyDarkColorScheme = darkColorScheme(
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF0C0C0E),
    primaryContainer = Color(0xFF27272A),
    onPrimaryContainer = Color(0xFFF7F7F8),
    secondary = Color(0xFFD4D4D8),
    onSecondary = Color(0xFF0C0C0E),
    tertiary = GalaxyEmeraldLight,
    background = DarkBgPrimary,
    onBackground = DarkTextPrimary,
    surface = DarkBgSecondary,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    outlineVariant = Color(0x26FFFFFF),
    error = GalaxyRoseLight,
    onError = Color.White,
)

private val GalaxyLightColorScheme = lightColorScheme(
    primary = Color(0xFF111113),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE4E4E7),
    onPrimaryContainer = Color(0xFF111113),
    secondary = Color(0xFF3F3F46),
    onSecondary = Color.White,
    tertiary = LightAccentEmerald,
    background = LightBgPrimary,
    onBackground = LightTextPrimary,
    surface = LightBgSecondary,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    outlineVariant = Color(0x22000000),
    error = LightAccentRose,
    onError = Color.White,
)

@Composable
fun GalaxyTunnelTheme(
    darkTheme: Boolean = true,
    fontScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) GalaxyDarkColorScheme else GalaxyLightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val currentDensity = androidx.compose.ui.platform.LocalDensity.current
    val effectiveDensity = androidx.compose.ui.unit.Density(
        density = currentDensity.density,
        fontScale = currentDensity.fontScale.coerceIn(0.85f, 1.15f) * fontScale,
    )

    CompositionLocalProvider(
        LocalGalaxyColors provides extendedColors,
        androidx.compose.ui.platform.LocalDensity provides effectiveDensity,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = createGalaxyTypography(1f),
            content = content,
        )
    }
}

object GalaxyTheme {
    val colors: GalaxyExtendedColors
        @Composable get() = LocalGalaxyColors.current
}
