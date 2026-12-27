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
    accentPrimary = GalaxyBlueDeep,
    onAccentPrimary = Color.White,
    accentBlue = GalaxyBlue,
    accentCyan = GalaxyCyan,
    accentSky = GalaxySky,
    accentIndigo = GalaxyIndigo,
    accentEmerald = GalaxyEmeraldLight,
    accentAmber = GalaxyAmberLight,
    accentRose = GalaxyRoseLight,
    accentViolet = GalaxyViolet,
    accentTeal = GalaxyTeal,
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
    accentPrimary = GalaxyBlueDeep,
    onAccentPrimary = Color.White,
    accentBlue = LightAccentBlue,
    accentCyan = LightAccentCyan,
    accentSky = LightAccentSky,
    accentIndigo = LightAccentIndigo,
    accentEmerald = LightAccentEmerald,
    accentAmber = LightAccentAmber,
    accentRose = LightAccentRose,
    accentViolet = LightAccentViolet,
    accentTeal = LightAccentTeal,
    accentOrange = LightAccentOrange,
)

val LocalGalaxyColors = staticCompositionLocalOf { DarkExtendedColors }

private val GalaxyDarkColorScheme = darkColorScheme(
    primary = GalaxyBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = GalaxySky,
    onSecondary = Color(0xFF0A0A09),
    tertiary = GalaxyEmeraldLight,
    background = DarkBgPrimary,
    onBackground = DarkTextPrimary,
    surface = DarkBgSecondary,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    outlineVariant = Color(0xFF33332F),
    error = GalaxyRoseLight,
    onError = Color.White,
)

private val GalaxyLightColorScheme = lightColorScheme(
    primary = GalaxyBlueDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = LightAccentSky,
    onSecondary = Color.White,
    tertiary = LightAccentEmerald,
    background = LightBgPrimary,
    onBackground = LightTextPrimary,
    surface = LightBgSecondary,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    outlineVariant = Color(0xFFD6D3D1),
    error = LightAccentRose,
    onError = Color.White,
)

@Composable
fun GalaxyTunnelTheme(
    darkTheme: Boolean = true,
    fontScale: Float = 1f,
    isMyanmar: Boolean = false,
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
            typography = createGalaxyTypography(scale = 1f, isMyanmar = isMyanmar),
            content = content,
        )
    }
}

object GalaxyTheme {
    val colors: GalaxyExtendedColors
        @Composable get() = LocalGalaxyColors.current
}
