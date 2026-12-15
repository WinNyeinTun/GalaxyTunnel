package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Galaxy Tunnel Deep Space & Slate Charcoal Navy Surface Tokens
val SpaceDeepBg = Color(0xFF020612)
val DarkBgPrimary = Color(0xFF11151C)
val DarkBgSecondary = Color(0xFF181E29)
val DarkSurfaceElevated = Color(0xFF1E2634)
val DarkBorder = Color(0x12FFFFFF) // rgba(255, 255, 255, 0.07)
val DarkTextPrimary = Color(0xFFEAEFF7)
val DarkTextSecondary = Color(0xFF8F9BB0)

val LightBgPrimary = Color(0xFFEEF2F6)
val LightBgSecondary = Color(0xFFFFFFFF)
val LightSurfaceElevated = Color(0xFFE2E8F0)
val LightBorder = Color(0xFFCBD5E1)
val LightTextPrimary = Color(0xFF0F172A)
val LightTextSecondary = Color(0xFF475569)

// Brand & Semantic Accents (Dark / vivid)
val GalaxyBlue = Color(0xFF3B82F6)
val GalaxyBlueDeep = Color(0xFF2563EB)
val GalaxyCyan = Color(0xFF22D3EE)
val GalaxySky = Color(0xFF38BDF8)
val GalaxyIndigo = Color(0xFF818CF8)
val GalaxyEmerald = Color(0xFF10B981)
val GalaxyEmeraldLight = Color(0xFF34D399)
val GalaxyAmber = Color(0xFFF59E0B)
val GalaxyAmberLight = Color(0xFFFBBF24)
val GalaxyRose = Color(0xFFF43F5E)
val GalaxyRoseLight = Color(0xFFFB7185)
val GalaxyViolet = Color(0xFF8B5CF6)
val GalaxyTeal = Color(0xFF14B8A6)
val GalaxyOrange = Color(0xFFF97316)

// Light-mode high-contrast semantic accents (WCAG AA on white/light surfaces)
val LightAccentBlue = Color(0xFF1D4ED8)
val LightAccentCyan = Color(0xFF0E7490)
val LightAccentSky = Color(0xFF0369A1)
val LightAccentIndigo = Color(0xFF4338CA)
val LightAccentEmerald = Color(0xFF047857)
val LightAccentAmber = Color(0xFFB45309)
val LightAccentRose = Color(0xFFBE123C)
val LightAccentViolet = Color(0xFF6D28D9)
val LightAccentTeal = Color(0xFF0F766E)
val LightAccentOrange = Color(0xFFC2410C)

data class NeonPalette(
    val glowPrimary: Color,
    val glowSecondary: Color,
    val accent: Color,
    val badgeBg: Color,
    val badgeBorder: Color,
)

val GalaxyNeonPalettes = listOf(
    NeonPalette(Color(0xFF22D3EE), Color(0xFF60A5FA), Color(0xFF22D3EE), Color(0x1A06B6D4), Color(0x4D06B6D4)),
    NeonPalette(Color(0xFF34D399), Color(0xFF2DD4BF), Color(0xFF34D399), Color(0x1A10B981), Color(0x4D10B981)),
    NeonPalette(Color(0xFFC084FC), Color(0xFFA78BFA), Color(0xFFC084FC), Color(0x1A8B5CF6), Color(0x4D8B5CF6)),
    NeonPalette(Color(0xFFFBBF24), Color(0xFFFB923C), Color(0xFFFBBF24), Color(0x1AF59E0B), Color(0x4DF59E0B)),
    NeonPalette(Color(0xFF818CF8), Color(0xFF60A5FA), Color(0xFF818CF8), Color(0x1A6366F1), Color(0x4D6366F1)),
    NeonPalette(Color(0xFFFB7185), Color(0xFFFDA4AF), Color(0xFFFB7185), Color(0x1AF43F5E), Color(0x4DF43F5E)),
    NeonPalette(Color(0xFF2DD4BF), Color(0xFF67E8F9), Color(0xFF2DD4BF), Color(0x1A14B8A6), Color(0x4D14B8A6)),
    NeonPalette(Color(0xFFA3E635), Color(0xFFBEF264), Color(0xFFA3E635), Color(0x1A84CC16), Color(0x4D84CC16)),
    NeonPalette(Color(0xFFF0ABFC), Color(0xFFE879F9), Color(0xFFF0ABFC), Color(0x1AD946EF), Color(0x4DD946EF)),
    NeonPalette(Color(0xFFFDBA74), Color(0xFFFCA5A5), Color(0xFFFDBA74), Color(0x1AF97316), Color(0x4DF97316)),
    NeonPalette(Color(0xFF93C5FD), Color(0xFFA5B4FC), Color(0xFF93C5FD), Color(0x1A3B82F6), Color(0x4D3B82F6)),
    NeonPalette(Color(0xFF86EFAC), Color(0xFF99F6E4), Color(0xFF4ADE80), Color(0x1A22C55E), Color(0x4D22C55E)),
)

val GalaxyLightNeonPalettes = listOf(
    NeonPalette(Color(0xFF0891B2), Color(0xFF2563EB), Color(0xFF0E7490), Color(0x1F0891B2), Color(0x660891B2)),
    NeonPalette(Color(0xFF059669), Color(0xFF0D9488), Color(0xFF047857), Color(0x1F059669), Color(0x66059669)),
    NeonPalette(Color(0xFF7C3AED), Color(0xFF6366F1), Color(0xFF6D28D9), Color(0x1F7C3AED), Color(0x667C3AED)),
    NeonPalette(Color(0xFFD97706), Color(0xFFEA580C), Color(0xFFB45309), Color(0x1FD97706), Color(0x66D97706)),
    NeonPalette(Color(0xFF4F46E5), Color(0xFF2563EB), Color(0xFF4338CA), Color(0x1F4F46E5), Color(0x664F46E5)),
    NeonPalette(Color(0xFFE11D48), Color(0xFFF43F5E), Color(0xFFBE123C), Color(0x1FE11D48), Color(0x66E11D48)),
    NeonPalette(Color(0xFF0D9488), Color(0xFF0891B2), Color(0xFF0F766E), Color(0x1F0D9488), Color(0x660D9488)),
    NeonPalette(Color(0xFF65A30D), Color(0xFF16A34A), Color(0xFF4D7C0F), Color(0x1F65A30D), Color(0x6665A30D)),
    NeonPalette(Color(0xFFC026D3), Color(0xFF9333EA), Color(0xFFA21CAF), Color(0x1FC026D3), Color(0x66C026D3)),
    NeonPalette(Color(0xFFEA580C), Color(0xFFDC2626), Color(0xFFC2410C), Color(0x1FEA580C), Color(0x66EA580C)),
    NeonPalette(Color(0xFF2563EB), Color(0xFF4F46E5), Color(0xFF1D4ED8), Color(0x1F2563EB), Color(0x662563EB)),
    NeonPalette(Color(0xFF16A34A), Color(0xFF059669), Color(0xFF15803D), Color(0x1F16A34A), Color(0x6616A34A)),
)
