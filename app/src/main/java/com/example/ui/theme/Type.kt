package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val SpaceGroteskFontFamily = FontFamily(
    Font(R.font.space_grotesk_500, FontWeight.Normal),
    Font(R.font.space_grotesk_500, FontWeight.Medium),
    Font(R.font.space_grotesk_700, FontWeight.SemiBold),
    Font(R.font.space_grotesk_700, FontWeight.Bold),
    Font(R.font.space_grotesk_700, FontWeight.ExtraBold),
    Font(R.font.space_grotesk_700, FontWeight.Black),
)

val InterFontFamily = FontFamily(
    Font(R.font.inter_400, FontWeight.Normal),
    Font(R.font.inter_500, FontWeight.Medium),
    Font(R.font.inter_600, FontWeight.SemiBold),
    Font(R.font.inter_700, FontWeight.Bold),
    Font(R.font.inter_800, FontWeight.ExtraBold),
    Font(R.font.inter_800, FontWeight.Black),
)

val NotoSansMyanmarFontFamily = FontFamily(
    Font(R.font.noto_sans_myanmar_400, FontWeight.Normal),
    Font(R.font.noto_sans_myanmar_400, FontWeight.Medium),
    Font(R.font.noto_sans_myanmar_600, FontWeight.SemiBold),
    Font(R.font.noto_sans_myanmar_700, FontWeight.Bold),
    Font(R.font.noto_sans_myanmar_700, FontWeight.ExtraBold),
    Font(R.font.noto_sans_myanmar_700, FontWeight.Black),
)

val FiraCodeFontFamily = FontFamily(
    Font(R.font.fira_code_400, FontWeight.Normal),
    Font(R.font.fira_code_500, FontWeight.Medium),
    Font(R.font.fira_code_700, FontWeight.SemiBold),
    Font(R.font.fira_code_700, FontWeight.Bold),
)

fun createGalaxyTypography(
    scale: Float = 1f,
    isMyanmar: Boolean = false,
): Typography {
    val bodyFamily = if (isMyanmar) NotoSansMyanmarFontFamily else InterFontFamily
    val displayFamily = if (isMyanmar) NotoSansMyanmarFontFamily else SpaceGroteskFontFamily
    val bodyLineBump = if (isMyanmar) 2f else 0f

    return Typography(
        displaySmall = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.Black,
            fontSize = (24 * scale).sp,
            lineHeight = ((30 + bodyLineBump) * scale).sp,
            letterSpacing = if (isMyanmar) 0.sp else (-0.4).sp,
        ),
        headlineMedium = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (19.5f * scale).sp,
            lineHeight = ((25 + bodyLineBump) * scale).sp,
            letterSpacing = if (isMyanmar) 0.sp else (-0.25).sp,
        ),
        headlineSmall = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (17 * scale).sp,
            lineHeight = ((23 + bodyLineBump) * scale).sp,
        ),
        titleLarge = TextStyle(
            fontFamily = displayFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = (16 * scale).sp,
            lineHeight = ((21 + bodyLineBump) * scale).sp,
        ),
        titleMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (14 * scale).sp,
            lineHeight = ((19 + bodyLineBump) * scale).sp,
        ),
        titleSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (12.5f * scale).sp,
            lineHeight = ((17 + bodyLineBump) * scale).sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (14.5f * scale).sp,
            lineHeight = ((20 + bodyLineBump) * scale).sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (13 * scale).sp,
            lineHeight = ((18 + bodyLineBump) * scale).sp,
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (11.5f * scale).sp,
            lineHeight = ((16 + bodyLineBump) * scale).sp,
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (12.5f * scale).sp,
            lineHeight = ((17 + bodyLineBump) * scale).sp,
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (11 * scale).sp,
            lineHeight = ((15 + bodyLineBump) * scale).sp,
            letterSpacing = if (isMyanmar) 0.1.sp else 0.25.sp,
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (10 * scale).sp,
            lineHeight = ((14 + bodyLineBump) * scale).sp,
            letterSpacing = if (isMyanmar) 0.1.sp else 0.3.sp,
        ),
    )
}
