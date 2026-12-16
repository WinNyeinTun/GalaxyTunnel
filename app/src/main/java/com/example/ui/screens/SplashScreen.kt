package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.GalaxyCopy
import com.example.model.AppLanguage
import com.example.model.SplashStepInfo
import com.example.model.SplashStepStatus
import com.example.model.StartupPipelineState
import com.example.ui.components.LiquidBrandText
import com.example.ui.theme.FiraCodeFontFamily
import com.example.ui.theme.SpaceDeepBg
import kotlin.math.sin

private val BlastOffEasing = CubicBezierEasing(0.55f, 0.03f, 0.68f, 0.19f)

/**
 * Rocket Launch & Real-Time Pipeline Splash Screen matching `#splash-screen` in HTML reference:
 * - Deep cosmos background with blue/sky radial glows & 6 falling warp star streaks
 * - Bottom-to-top progressive color-filling Rocket vector synced to real startup %
 * - Igniting flickering thruster flame at 35%+, rumble at 88%+, full blast-off at 100%
 * - Flowing gradient GALAXY TUNNEL title, 3-step live pipeline checklist, rose->orange->sky bar & %
 */
@Composable
fun SplashScreenOverlay(
    pipeline: StartupPipelineState,
    language: AppLanguage,
    copy: GalaxyCopy,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = pipeline.isVisible,
        exit = fadeOut(tween(420, easing = FastOutSlowInEasing)) +
            scaleOut(targetScale = 1.06f, animationSpec = tween(480, easing = FastOutSlowInEasing)),
        modifier = modifier
            .fillMaxSize()
            .testTag("splash_screen_overlay"),
    ) {
        val animatedProgress by animateFloatAsState(
            targetValue = pipeline.progress.coerceIn(0f, 1f),
            animationSpec = tween(280, easing = FastOutSlowInEasing),
            label = "splash_progress",
        )
        val pct = (animatedProgress * 100f).coerceIn(0f, 100f)
        val percentInt = pct.toInt()
        val isLaunching = pipeline.isLaunching
        val isIgniting = !isLaunching && pct >= 88f

        // Rocket blast-off animation controller
        val blastProgress = remember { Animatable(0f) }
        LaunchedEffect(isLaunching) {
            if (isLaunching) {
                blastProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 680, easing = BlastOffEasing),
                )
            }
        }

        // Text block fades down cleanly during blast-off
        val textAlpha by animateFloatAsState(
            targetValue = if (isLaunching) 0f else 1f,
            animationSpec = tween(260),
            label = "splash_text_alpha",
        )
        val textShiftY by animateFloatAsState(
            targetValue = if (isLaunching) 16f else 0f,
            animationSpec = tween(260),
            label = "splash_text_shift",
        )

        // Infinite warp stars, hover/rumble, and flame flicker
        val infinite = rememberInfiniteTransition(label = "splash_motion")
        val starCycle by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (isLaunching) 360 else 1400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "warp_stars_cycle",
        )
        val hoverCycle by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "rocket_hover",
        )
        val rumblePhase by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 6.283185f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 120, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "rocket_rumble",
        )
        val flameFlicker by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "flame_flicker",
        )

        val statusLabel = if (language == AppLanguage.MY) {
            pipeline.statusTextMy
        } else {
            pipeline.statusTextEn
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SpaceDeepBg),
            contentAlignment = Alignment.Center,
        ) {
            // Deep Space Dual Radial Glows + 6 Falling Warp Star Streaks
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Radial blue glow (50%, 42%)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x382563EB), Color.Transparent),
                        center = Offset(w * 0.50f, h * 0.42f),
                        radius = w * 0.85f,
                    ),
                    center = Offset(w * 0.50f, h * 0.42f),
                    radius = w * 0.85f,
                )
                // Radial sky glow (50%, 80%)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x240EA5E9), Color.Transparent),
                        center = Offset(w * 0.50f, h * 0.80f),
                        radius = w * 0.72f,
                    ),
                    center = Offset(w * 0.50f, h * 0.80f),
                    radius = w * 0.72f,
                )

                // 6 falling warp star streaks
                val starXs = floatArrayOf(0.12f, 0.26f, 0.41f, 0.58f, 0.74f, 0.88f)
                val starOffsets = floatArrayOf(0.08f, 0.43f, 0.21f, 0.65f, 0.14f, 0.52f)
                val streakLen = if (isLaunching) 75.dp.toPx() else 26.dp.toPx()
                val baseAlpha = if (isLaunching) 0.90f else 0.48f
                val strokeW = 2.dp.toPx()

                for (i in starXs.indices) {
                    val t = (starCycle + starOffsets[i]) % 1f
                    val yTop = (-0.10f + t * 1.20f) * h
                    val edgeFade = when {
                        t < 0.18f -> t / 0.18f
                        t > 0.85f -> (1f - t) / 0.15f
                        else -> 1f
                    }
                    val alpha = (baseAlpha * edgeFade).coerceIn(0f, 1f)
                    val x = w * starXs[i]
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0xFF7DD3FC).copy(alpha = alpha)),
                            startY = yTop,
                            endY = yTop + streakLen,
                        ),
                        topLeft = Offset(x, yTop),
                        size = Size(strokeW, streakLen),
                        cornerRadius = CornerRadius(strokeW, strokeW),
                    )
                }
            }

            // Main Centered Content Column
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                // Rocket Stage + Ambient Glow
                Box(
                    modifier = Modifier.size(width = 160.dp, height = 196.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    // Ambient radial glow behind rocket (fades brighter as progress increases)
                    val ambientAlpha = (0.16f + animatedProgress * 0.55f).coerceIn(0f, 0.85f)
                    Canvas(modifier = Modifier.size(width = 152.dp, height = 196.dp)) {
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFF97316).copy(alpha = ambientAlpha * 0.42f),
                                    Color(0xFFF43F5E).copy(alpha = ambientAlpha * 0.28f),
                                    Color(0xFF38BDF8).copy(alpha = ambientAlpha * 0.20f),
                                    Color.Transparent,
                                ),
                                center = center,
                                radius = size.maxDimension * 0.52f,
                            ),
                            topLeft = Offset.Zero,
                            size = size,
                        )
                    }

                    // Rocket Transform (Hover -> Rumble -> Recoil & Blast-Off)
                    val b = blastProgress.value
                    val rocketTranslationY = when {
                        isLaunching -> {
                            // 0..0.20 recoil down +12dp, 0.20..1.0 shoot straight up!
                            if (b < 0.20f) {
                                (b / 0.20f) * 12f
                            } else {
                                val launchT = (b - 0.20f) / 0.80f
                                12f - launchT * 920f
                            }
                        }
                        isIgniting -> (sin(rumblePhase * 1.7f) * 0.9f)
                        else -> -4f * hoverCycle
                    }
                    val rocketTranslationX = if (isIgniting) sin(rumblePhase) * 1.2f else 0f
                    val rocketScaleX = when {
                        isLaunching && b < 0.20f -> 1f - 0.05f * (b / 0.20f)
                        isLaunching -> 1f + 0.12f * ((b - 0.20f) / 0.80f)
                        else -> 1f
                    }
                    val rocketScaleY = when {
                        isLaunching && b < 0.20f -> 1f + 0.05f * (b / 0.20f)
                        isLaunching -> 1f + 0.12f * ((b - 0.20f) / 0.80f)
                        else -> 1f
                    }
                    val rocketAlpha = if (isLaunching && b > 0.65f) {
                        (1f - ((b - 0.65f) / 0.35f) * 0.85f).coerceIn(0.15f, 1f)
                    } else {
                        1f
                    }

                    Canvas(
                        modifier = Modifier
                            .size(width = 112.dp, height = 192.dp)
                            .graphicsLayer {
                                translationX = rocketTranslationX.dp.toPx()
                                translationY = rocketTranslationY.dp.toPx()
                                scaleX = rocketScaleX
                                scaleY = rocketScaleY
                                alpha = rocketAlpha
                            },
                    ) {
                        drawProgressiveSplashRocket(
                            pct = pct,
                            isLaunching = isLaunching,
                            flicker = flameFlicker,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Title + Pipeline Checklist + Progress Bar Block
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = textAlpha
                            translationY = textShiftY.dp.toPx()
                        },
                ) {
                    LiquidBrandText(
                        text = "GALAXY TUNNEL",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.6.sp,
                        forceBrightGradient = true,
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = copy.splashTagline,
                        color = Color(0xFF22D3EE),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Real-Time 3-Step Pipeline Checklist Card
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.04f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                        modifier = Modifier.width(264.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SplashStepRow(label = copy.stepCore, info = pipeline.coreStep)
                            SplashStepRow(label = copy.stepSync, info = pipeline.syncStep)
                            SplashStepRow(label = copy.stepPing, info = pipeline.pingStep)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Smooth Rose -> Orange -> Sky Gradient Progress Bar
                    Box(
                        modifier = Modifier
                            .width(264.dp)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.06f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedProgress.coerceAtLeast(0.02f))
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xFFF43F5E),
                                            Color(0xFFFB923C),
                                            Color(0xFF38BDF8),
                                        ),
                                    ),
                                ),
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Live Status Text + Tabular Percentage
                    Row(
                        modifier = Modifier.width(264.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = statusLabel,
                            color = Color(0xFF94A3B8),
                            fontFamily = FiraCodeFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                        )
                        Text(
                            text = "$percentInt%",
                            color = Color(0xFF22D3EE),
                            fontFamily = FiraCodeFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SplashStepRow(
    label: String,
    info: SplashStepInfo,
) {
    val textColor = when (info.status) {
        SplashStepStatus.DONE -> Color(0xFF6EE7B7)
        SplashStepStatus.ACTIVE -> Color.White
        SplashStepStatus.WARN -> Color(0xFFFCD34D)
        SplashStepStatus.WAIT -> Color(0xFF64748B)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.weight(1f),
        ) {
            when (info.status) {
                SplashStepStatus.ACTIVE -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(13.dp),
                        strokeWidth = 1.9.dp,
                        color = Color(0xFF22D3EE),
                    )
                }
                SplashStepStatus.DONE -> {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF34D399),
                        modifier = Modifier.size(14.dp),
                    )
                }
                SplashStepStatus.WARN -> {
                    Icon(
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = Color(0xFFFBBF24),
                        modifier = Modifier.size(14.dp),
                    )
                }
                SplashStepStatus.WAIT -> {
                    Icon(
                        imageVector = Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = Color(0xFF475569),
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            Text(
                text = label,
                color = textColor,
                fontFamily = FiraCodeFontFamily,
                fontSize = 11.sp,
                fontWeight = if (info.status == SplashStepStatus.ACTIVE) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = info.detail,
            color = textColor.copy(alpha = 0.90f),
            fontFamily = FiraCodeFontFamily,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

/**
 * Exact 64×116 SVG rocket vector rendered natively in Compose Canvas with:
 * - Dynamic bottom-to-top color fill controlled by `pct` (0..100)
 * - Rising luminous cyan charge line inside the silhouette
 * - Igniting & flickering orange/yellow thruster flame from 35% upward and full flare on launch
 */
private fun DrawScope.drawProgressiveSplashRocket(
    pct: Float,
    isLaunching: Boolean,
    flicker: Float,
) {
    val s = minOf(size.width / 64f, size.height / 116f)
    val ox = (size.width - 64f * s) / 2f
    val oy = (size.height - 116f * s) / 2f
    fun px(x: Float) = ox + x * s
    fun py(y: Float) = oy + y * s

    // Reusable paths matching exact HTML SVG viewBox (0 0 64 116)
    val leftFin = Path().apply {
        moveTo(px(22.6f), py(52f))
        cubicTo(px(15.8f), py(57.5f), px(12.2f), py(65.5f), px(12.8f), py(74.5f))
        cubicTo(px(16.6f), py(72.2f), px(20.2f), py(71.2f), px(23.4f), py(71.8f))
        close()
    }
    val rightFin = Path().apply {
        moveTo(px(41.4f), py(52f))
        cubicTo(px(48.2f), py(57.5f), px(51.8f), py(65.5f), px(51.2f), py(74.5f))
        cubicTo(px(47.4f), py(72.2f), px(43.8f), py(71.2f), px(40.6f), py(71.8f))
        close()
    }
    val fuselage = Path().apply {
        moveTo(px(32f), py(4f))
        cubicTo(px(24.6f), py(14.5f), px(21.8f), py(30f), px(22.8f), py(71f))
        cubicTo(px(23f), py(73f), px(24.3f), py(74.5f), px(26.2f), py(74.5f))
        lineTo(px(37.8f), py(74.5f))
        cubicTo(px(39.7f), py(74.5f), px(41f), py(73f), px(41.2f), py(71f))
        cubicTo(px(42.2f), py(30f), px(39.4f), py(14.5f), px(32f), py(4f))
        close()
    }
    val nozzle = Path().apply {
        moveTo(px(26f), py(74.5f))
        lineTo(px(38f), py(74.5f))
        lineTo(px(39.2f), py(79.5f))
        cubicTo(px(39.3f), py(80.2f), px(38.8f), py(80.8f), px(38f), py(80.8f))
        lineTo(px(26f), py(80.8f))
        cubicTo(px(25.2f), py(80.8f), px(24.7f), py(80.2f), px(24.8f), py(79.5f))
        close()
    }

    // 1. Progressive Thruster Flame (ignites at 35%+, flares hugely during blast-off)
    if (pct >= 35f || isLaunching) {
        val ignition = if (isLaunching) 1f else ((pct - 35f) / 65f).coerceIn(0f, 1f)
        val flameAlpha = if (isLaunching) 1f else (0.25f + ignition * 0.75f)
        val baseScaleY = if (isLaunching) 2.15f else (0.45f + ignition * 0.70f)
        val baseScaleX = if (isLaunching) 1.20f else (0.85f + ignition * 0.20f)
        val flickY = 1f + 0.22f * flicker
        val flickX = 1f - 0.08f * flicker

        scale(
            scaleX = baseScaleX * flickX,
            scaleY = baseScaleY * flickY,
            pivot = Offset(px(32f), py(81f)),
        ) {
            val outerFlame = Path().apply {
                moveTo(px(25.5f), py(80.5f))
                cubicTo(px(23.2f), py(90f), px(26.6f), py(101f), px(32f), py(112f))
                cubicTo(px(37.4f), py(101f), px(40.8f), py(90f), px(38.5f), py(80.5f))
                close()
            }
            drawPath(
                path = outerFlame,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFB923C).copy(alpha = flameAlpha),
                        Color(0xFFF97316).copy(alpha = flameAlpha),
                        Color(0xFFEF4444).copy(alpha = 0f),
                    ),
                    startY = py(80f),
                    endY = py(112f),
                ),
            )

            val innerFlame = Path().apply {
                moveTo(px(28.5f), py(80.5f))
                cubicTo(px(27.5f), py(87.5f), px(29.4f), py(95.5f), px(32f), py(102f))
                cubicTo(px(34.6f), py(95.5f), px(36.5f), py(87.5f), px(35.5f), py(80.5f))
                close()
            }
            drawPath(
                path = innerFlame,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = flameAlpha),
                        Color(0xFFFDE047).copy(alpha = flameAlpha),
                        Color(0xFFFB923C).copy(alpha = 0f),
                    ),
                    startY = py(80f),
                    endY = py(102f),
                ),
            )
        }
    }

    // 2. LAYER 1: Dormant Monochrome Outline Rocket (0% state)
    val dormantFill = Color(0xFF94A3B8)
    drawPath(leftFin, color = dormantFill.copy(alpha = 0.08f))
    drawPath(leftFin, color = dormantFill.copy(alpha = 0.38f), style = Stroke(width = 1.4f * s, join = StrokeJoin.Round))

    drawPath(rightFin, color = dormantFill.copy(alpha = 0.08f))
    drawPath(rightFin, color = dormantFill.copy(alpha = 0.38f), style = Stroke(width = 1.4f * s, join = StrokeJoin.Round))

    drawPath(fuselage, color = dormantFill.copy(alpha = 0.10f))
    drawPath(fuselage, color = dormantFill.copy(alpha = 0.45f), style = Stroke(width = 1.5f * s, join = StrokeJoin.Round))

    drawPath(nozzle, color = dormantFill.copy(alpha = 0.12f))
    drawPath(nozzle, color = dormantFill.copy(alpha = 0.40f), style = Stroke(width = 1.3f * s, join = StrokeJoin.Round))

    drawCircle(color = Color(0x800F172A), radius = 5.6f * s, center = Offset(px(32f), py(36.5f)))
    drawCircle(
        color = dormantFill.copy(alpha = 0.42f),
        radius = 5.6f * s,
        center = Offset(px(32f), py(36.5f)),
        style = Stroke(width = 1.4f * s),
    )
    drawLine(
        color = dormantFill.copy(alpha = 0.28f),
        start = Offset(px(23.5f), py(60.5f)),
        end = Offset(px(40.5f), py(60.5f)),
        strokeWidth = 1.2f * s,
    )

    // 3. LAYER 2: Full-Color Sleek Rocket revealed smoothly from bottom to top
    val totalH = 78.5f
    val fillH = (pct / 100f) * totalH
    val fillY = 81.5f - fillH

    if (fillH > 0.2f) {
        clipRect(
            left = px(0f),
            top = py(fillY),
            right = px(64f),
            bottom = py(82f),
        ) {
            // Swept Side Fins
            drawPath(leftFin, color = Color(0xFFF43F5E))
            drawPath(rightFin, color = Color(0xFFE11D48))

            // Main Sleek Fuselage
            drawPath(fuselage, color = Color(0xFFF8FAFC))

            // Fuselage Clipped Details: 3D Shading, Red Nose Cone & Lower Stripe
            clipPath(fuselage) {
                drawRect(
                    color = Color(0xFFE2E8F0).copy(alpha = 0.85f),
                    topLeft = Offset(px(32f), py(0f)),
                    size = Size(20f * s, 80f * s),
                )
                drawRect(
                    color = Color(0xFFF43F5E),
                    topLeft = Offset(px(16f), py(0f)),
                    size = Size(32f * s, 21.5f * s),
                )
                drawRect(
                    color = Color(0xFFE11D48).copy(alpha = 0.50f),
                    topLeft = Offset(px(32f), py(0f)),
                    size = Size(16f * s, 21.5f * s),
                )
                drawRect(
                    color = Color(0xFFF43F5E),
                    topLeft = Offset(px(18f), py(58.5f)),
                    size = Size(28f * s, 3.2f * s),
                )
                drawRect(
                    color = Color(0xFFBE123C).copy(alpha = 0.45f),
                    topLeft = Offset(px(32f), py(58.5f)),
                    size = Size(14f * s, 3.2f * s),
                )
            }

            // Center Fin Accent
            val centerFin = Path().apply {
                moveTo(px(30.8f), py(63.5f))
                cubicTo(px(30.8f), py(62.6f), px(31.3f), py(62f), px(32f), py(62f))
                cubicTo(px(32.7f), py(62f), px(33.2f), py(62.6f), px(33.2f), py(63.5f))
                lineTo(px(33.6f), py(74.8f))
                lineTo(px(30.4f), py(74.8f))
                close()
            }
            drawPath(centerFin, color = Color(0xFFF43F5E))

            // Tapered Engine Nozzle
            drawPath(nozzle, color = Color(0xFF475569))
            val nozzleRight = Path().apply {
                moveTo(px(32f), py(74.5f))
                lineTo(px(38f), py(74.5f))
                lineTo(px(39.2f), py(79.5f))
                cubicTo(px(39.3f), py(80.2f), px(38.8f), py(80.8f), px(38f), py(80.8f))
                lineTo(px(32f), py(80.8f))
                close()
            }
            drawPath(nozzleRight, color = Color(0xFF334155))

            // Porthole Window
            drawCircle(color = Color(0xFFCBD5E1), radius = 6f * s, center = Offset(px(32f), py(36.5f)))
            drawCircle(color = Color(0xFF0EA5E9), radius = 4.3f * s, center = Offset(px(32f), py(36.5f)))
            drawCircle(color = Color(0xFFE0F2FE), radius = 1.4f * s, center = Offset(px(30.6f), py(35.1f)))
        }
    }

    // 4. Rising luminous cyan fill edge clipped inside the rocket silhouette
    if (pct in 2f..98f) {
        val fullSilhouette = Path().apply {
            addPath(leftFin)
            addPath(rightFin)
            addPath(fuselage)
            addPath(nozzle)
        }
        clipPath(fullSilhouette) {
            drawRoundRect(
                color = Color(0xFF38BDF8).copy(alpha = 0.88f),
                topLeft = Offset(px(10f), py(fillY - 1.2f)),
                size = Size(44f * s, 2.6f * s),
                cornerRadius = CornerRadius(1.3f * s, 1.3f * s),
            )
        }
    }
}
