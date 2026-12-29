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
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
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
        // Read animation phases strictly inside draw/graphicsLayer phases (zero per-frame recomposition)
        val starCycleState: State<Float> = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (isLaunching) 360 else 1400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "warp_stars_cycle",
        )
        val hoverCycleState: State<Float> = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "rocket_hover",
        )
        val rumblePhaseState: State<Float> = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 6.283185f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 120, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "rocket_rumble",
        )
        val flameFlickerState: State<Float> = infinite.animateFloat(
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
            // Deep Space Dual Radial Glows (cached) + 6 Falling Warp Star Streaks
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val w = size.width
                        val h = size.height
                        val blueCenter = Offset(w * 0.50f, h * 0.42f)
                        val blueRadius = w * 0.85f
                        val blueGlow = Brush.radialGradient(
                            colors = listOf(Color(0x382563EB), Color.Transparent),
                            center = blueCenter,
                            radius = blueRadius,
                        )
                        val skyCenter = Offset(w * 0.50f, h * 0.80f)
                        val skyRadius = w * 0.72f
                        val skyGlow = Brush.radialGradient(
                            colors = listOf(Color(0x240EA5E9), Color.Transparent),
                            center = skyCenter,
                            radius = skyRadius,
                        )
                        val starXs = floatArrayOf(0.12f, 0.26f, 0.41f, 0.58f, 0.74f, 0.88f)
                        val starOffsets = floatArrayOf(0.08f, 0.43f, 0.21f, 0.65f, 0.14f, 0.52f)
                        val streakLen = if (isLaunching) 75.dp.toPx() else 26.dp.toPx()
                        val baseAlpha = if (isLaunching) 0.90f else 0.48f
                        val strokeW = 2.dp.toPx()
                        val corner = CornerRadius(strokeW, strokeW)

                        onDrawBehind {
                            drawCircle(brush = blueGlow, center = blueCenter, radius = blueRadius)
                            drawCircle(brush = skyGlow, center = skyCenter, radius = skyRadius)

                            val starCycle = starCycleState.value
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
                                    color = Color(0xFF7DD3FC).copy(alpha = alpha * 0.85f),
                                    topLeft = Offset(x, yTop),
                                    size = Size(strokeW, streakLen),
                                    cornerRadius = corner,
                                )
                            }
                        }
                    },
            )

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
                    modifier = Modifier.size(width = 156.dp, height = 156.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    // Subtle 3D launch-pad contact shadow/glow beneath the hovering rocket
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                            .size(width = 76.dp, height = 18.dp)
                            .graphicsLayer {
                                val b = blastProgress.value
                                val lift = when {
                                    isLaunching -> (1f - b).coerceIn(0f, 1f)
                                    else -> 0.88f + 0.12f * (1f - hoverCycleState.value)
                                }
                                scaleX = 0.72f + 0.36f * lift
                                alpha = (0.30f + 0.45f * animatedProgress) * lift
                            }
                            .drawWithCache {
                                val padCenter = Offset(size.width / 2f, size.height / 2f)
                                val padGlow = Brush.radialGradient(
                                    colors = listOf(
                                        if (pct >= 35f || isLaunching) Color(0x99FB923C) else Color(0x6638BDF8),
                                        Color.Transparent,
                                    ),
                                    center = padCenter,
                                    radius = size.width * 0.50f,
                                )
                                onDrawBehind {
                                    drawOval(brush = padGlow)
                                }
                            },
                    )

                    // Ambient radial glow behind rocket (cached brush, alpha animated on GPU layer)
                    val ambientAlpha = (0.16f + animatedProgress * 0.55f).coerceIn(0f, 0.85f)
                    Box(
                        modifier = Modifier
                            .size(width = 152.dp, height = 156.dp)
                            .graphicsLayer { alpha = ambientAlpha }
                            .drawWithCache {
                                val centerOffset = Offset(size.width / 2f, size.height / 2f)
                                val glowBrush = Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFFF97316).copy(alpha = 0.42f),
                                        Color(0xFFF43F5E).copy(alpha = 0.28f),
                                        Color(0xFF38BDF8).copy(alpha = 0.20f),
                                        Color.Transparent,
                                    ),
                                    center = centerOffset,
                                    radius = size.maxDimension * 0.52f,
                                )
                                onDrawBehind {
                                    drawOval(brush = glowBrush, topLeft = Offset.Zero, size = size)
                                }
                            },
                    )

                    // Rocket Transform & cached vector geometry (zero per-frame recomposition or Path allocation)
                    Box(
                        modifier = Modifier
                            .size(width = 120.dp, height = 144.dp)
                            .graphicsLayer {
                                val b = blastProgress.value
                                val ty = when {
                                    isLaunching -> {
                                        if (b < 0.20f) {
                                            (b / 0.20f) * 12f
                                        } else {
                                            val launchT = (b - 0.20f) / 0.80f
                                            12f - launchT * 920f
                                        }
                                    }
                                    isIgniting -> sin(rumblePhaseState.value * 1.7f) * 0.9f
                                    else -> -4f * hoverCycleState.value
                                }
                                val tx = if (isIgniting) sin(rumblePhaseState.value) * 1.2f else 0f
                                val sx = when {
                                    isLaunching && b < 0.20f -> 1f - 0.05f * (b / 0.20f)
                                    isLaunching -> 1f + 0.12f * ((b - 0.20f) / 0.80f)
                                    else -> 1f
                                }
                                val sy = when {
                                    isLaunching && b < 0.20f -> 1f + 0.05f * (b / 0.20f)
                                    isLaunching -> 1f + 0.12f * ((b - 0.20f) / 0.80f)
                                    else -> 1f
                                }
                                val rAlpha = if (isLaunching && b > 0.65f) {
                                    (1f - ((b - 0.65f) / 0.35f) * 0.85f).coerceIn(0.15f, 1f)
                                } else {
                                    1f
                                }
                                translationX = tx.dp.toPx()
                                translationY = ty.dp.toPx()
                                scaleX = sx
                                scaleY = sy
                                alpha = rAlpha
                            }
                            .drawWithCache {
                                val geometry = buildSplashRocketGeometry(size)
                                onDrawBehind {
                                    drawProgressiveSplashRocket(
                                        geometry = geometry,
                                        pct = pct,
                                        isLaunching = isLaunching,
                                        flicker = flameFlickerState.value,
                                    )
                                }
                            },
                    )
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

private class SplashRocketGeometry(
    val s: Float,
    val ox: Float,
    val oy: Float,
    val leftFin: Path,
    val rightFin: Path,
    val fuselage: Path,
    val nozzle: Path,
    val centerFin: Path,
    val outerFlame: Path,
    val innerFlame: Path,
    val fullSilhouette: Path,
    val fuselage3dBrush: Brush,
    val nose3dBrush: Brush,
    val band3dBrush: Brush,
    val leftFinBrush: Brush,
    val rightFinBrush: Brush,
    val centerFinBrush: Brush,
    val nozzle3dBrush: Brush,
    val bezel3dBrush: Brush,
    val portholeGlassBrush: Brush,
    val outerFlameBrush: Brush,
    val innerFlameBrush: Brush,
) {
    fun px(x: Float) = ox + x * s
    fun py(y: Float) = oy + y * s
}

private fun buildSplashRocketGeometry(size: Size): SplashRocketGeometry {
    // Short, balanced rocket proportions (matching the 64×64 badge rocket body + flame room)
    val s = minOf(size.width / 64f, size.height / 76f)
    val ox = (size.width - 64f * s) / 2f
    val oy = (size.height - 76f * s) / 2f
    fun px(x: Float) = ox + x * s
    fun py(y: Float) = oy + y * s

    val leftFin = Path().apply {
        moveTo(px(23f), py(32f))
        cubicTo(px(16.5f), py(35.5f), px(13f), py(41f), px(13.5f), py(46.5f))
        cubicTo(px(17f), py(44.8f), px(20.5f), py(44f), px(23.5f), py(44.5f))
        close()
    }
    val rightFin = Path().apply {
        moveTo(px(41f), py(32f))
        cubicTo(px(47.5f), py(35.5f), px(51f), py(41f), px(50.5f), py(46.5f))
        cubicTo(px(47f), py(44.8f), px(43.5f), py(44f), px(40.5f), py(44.5f))
        close()
    }
    val fuselage = Path().apply {
        moveTo(px(32f), py(7f))
        cubicTo(px(24.5f), py(14f), px(21.5f), py(24f), px(22.5f), py(43.5f))
        cubicTo(px(22.6f), py(45f), px(23.8f), py(46f), px(25.3f), py(46f))
        lineTo(px(38.7f), py(46f))
        cubicTo(px(40.2f), py(46f), px(41.4f), py(45f), px(41.5f), py(43.5f))
        cubicTo(px(42.5f), py(24f), px(39.5f), py(14f), px(32f), py(7f))
        close()
    }
    val nozzle = Path().apply {
        moveTo(px(25.5f), py(46f))
        lineTo(px(38.5f), py(46f))
        lineTo(px(39.4f), py(49.6f))
        cubicTo(px(39.5f), py(50.2f), px(39f), py(50.6f), px(38.4f), py(50.6f))
        lineTo(px(25.6f), py(50.6f))
        cubicTo(px(25f), py(50.6f), px(24.5f), py(50.2f), px(24.6f), py(49.6f))
        close()
    }
    val centerFin = Path().apply {
        moveTo(px(30.9f), py(39.5f))
        cubicTo(px(30.9f), py(38.8f), px(31.4f), py(38.3f), px(32f), py(38.3f))
        cubicTo(px(32.6f), py(38.3f), px(33.1f), py(38.8f), px(33.1f), py(39.5f))
        lineTo(px(33.4f), py(46.2f))
        lineTo(px(30.6f), py(46.2f))
        close()
    }
    val outerFlame = Path().apply {
        moveTo(px(26.2f), py(50.4f))
        cubicTo(px(24.6f), py(56.8f), px(27.2f), py(64.5f), px(32f), py(71.5f))
        cubicTo(px(36.8f), py(64.5f), px(39.4f), py(56.8f), px(37.8f), py(50.4f))
        close()
    }
    val innerFlame = Path().apply {
        moveTo(px(28.8f), py(50.4f))
        cubicTo(px(28f), py(55.2f), px(29.6f), py(60.5f), px(32f), py(64.5f))
        cubicTo(px(34.4f), py(60.5f), px(36f), py(55.2f), px(35.2f), py(50.4f))
        close()
    }
    val fullSilhouette = Path().apply {
        addPath(leftFin)
        addPath(rightFin)
        addPath(fuselage)
        addPath(nozzle)
    }

    // Soft-3D studio lighting brushes (upper-left key light -> cool right shadow)
    val fuselage3dBrush = Brush.horizontalGradient(
        colorStops = arrayOf(
            0.0f to Color(0xFFE2E8F0),
            0.22f to Color(0xFFFFFFFF),
            0.48f to Color(0xFFF1F5F9),
            0.78f to Color(0xFFCBD5E1),
            1.0f to Color(0xFF64748B),
        ),
        startX = px(22f),
        endX = px(42f),
    )
    val nose3dBrush = Brush.horizontalGradient(
        colorStops = arrayOf(
            0.0f to Color(0xFFFB7185),
            0.26f to Color(0xFFFDA4AF),
            0.52f to Color(0xFFF43F5E),
            0.84f to Color(0xFFBE123C),
            1.0f to Color(0xFF881337),
        ),
        startX = px(23f),
        endX = px(41f),
    )
    val band3dBrush = Brush.horizontalGradient(
        colorStops = arrayOf(
            0.0f to Color(0xFFFB7185),
            0.30f to Color(0xFFF43F5E),
            0.75f to Color(0xFFE11D48),
            1.0f to Color(0xFF881337),
        ),
        startX = px(22f),
        endX = px(42f),
    )
    val leftFinBrush = Brush.linearGradient(
        colors = listOf(Color(0xFFFB7185), Color(0xFFF43F5E), Color(0xFFBE123C)),
        start = Offset(px(14f), py(33f)),
        end = Offset(px(23f), py(46f)),
    )
    val rightFinBrush = Brush.linearGradient(
        colors = listOf(Color(0xFFE11D48), Color(0xFFBE123C), Color(0xFF881337)),
        start = Offset(px(41f), py(33f)),
        end = Offset(px(50f), py(46f)),
    )
    val centerFinBrush = Brush.horizontalGradient(
        colors = listOf(Color(0xFFFB7185), Color(0xFFE11D48), Color(0xFF9F1239)),
        startX = px(30.5f),
        endX = px(33.5f),
    )
    val nozzle3dBrush = Brush.horizontalGradient(
        colorStops = arrayOf(
            0.0f to Color(0xFF94A3B8),
            0.28f to Color(0xFF64748B),
            0.65f to Color(0xFF334155),
            1.0f to Color(0xFF0F172A),
        ),
        startX = px(24.5f),
        endX = px(39.5f),
    )
    val bezel3dBrush = Brush.linearGradient(
        colors = listOf(Color(0xFFFFFFFF), Color(0xFFCBD5E1), Color(0xFF475569)),
        start = Offset(px(26.5f), py(23f)),
        end = Offset(px(37.5f), py(34f)),
    )
    val portholeGlassBrush = Brush.radialGradient(
        colors = listOf(Color(0xFF7DD3FC), Color(0xFF0284C7), Color(0xFF0C4A6E), Color(0xFF082F49)),
        center = Offset(px(30.2f), py(26.7f)),
        radius = 6.2f * s,
    )
    val outerFlameBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFFFB923C), Color(0xFFF97316), Color(0x00EF4444)),
        startY = py(50f),
        endY = py(71.5f),
    )
    val innerFlameBrush = Brush.verticalGradient(
        colors = listOf(Color.White, Color(0xFFFDE047), Color(0x00FB923C)),
        startY = py(50f),
        endY = py(64.5f),
    )

    return SplashRocketGeometry(
        s = s,
        ox = ox,
        oy = oy,
        leftFin = leftFin,
        rightFin = rightFin,
        fuselage = fuselage,
        nozzle = nozzle,
        centerFin = centerFin,
        outerFlame = outerFlame,
        innerFlame = innerFlame,
        fullSilhouette = fullSilhouette,
        fuselage3dBrush = fuselage3dBrush,
        nose3dBrush = nose3dBrush,
        band3dBrush = band3dBrush,
        leftFinBrush = leftFinBrush,
        rightFinBrush = rightFinBrush,
        centerFinBrush = centerFinBrush,
        nozzle3dBrush = nozzle3dBrush,
        bezel3dBrush = bezel3dBrush,
        portholeGlassBrush = portholeGlassBrush,
        outerFlameBrush = outerFlameBrush,
        innerFlameBrush = innerFlameBrush,
    )
}

/**
 * Lightweight soft-3D 64×76 rocket vector rendered natively in Compose Canvas using pre-cached geometry:
 * - Dynamic bottom-to-top color fill controlled by `pct` (0..100)
 * - Cylindrical shading, specular dome highlights, sculpted fins & beveled glass porthole
 * - Igniting & flickering orange/yellow thruster flame + soft white smoke puffs from 35% upward
 */
private fun DrawScope.drawProgressiveSplashRocket(
    geometry: SplashRocketGeometry,
    pct: Float,
    isLaunching: Boolean,
    flicker: Float,
) {
    val s = geometry.s
    fun px(x: Float) = geometry.px(x)
    fun py(y: Float) = geometry.py(y)

    // 1. Progressive soft white exhaust smoke puffs & thruster flame (ignites at 35%+)
    if (pct >= 35f || isLaunching) {
        val ignition = if (isLaunching) 1f else ((pct - 35f) / 65f).coerceIn(0f, 1f)
        val flameAlpha = if (isLaunching) 1f else (0.25f + ignition * 0.75f)
        val baseScaleY = if (isLaunching) 1.65f else (0.45f + ignition * 0.60f)
        val baseScaleX = if (isLaunching) 1.16f else (0.86f + ignition * 0.18f)
        val flickY = 1f + 0.22f * flicker
        val flickX = 1f - 0.08f * flicker

        // Soft 3D smoke puffs fanning slightly below the nozzle
        val puffAlpha = if (isLaunching) 0.42f else (ignition * 0.26f)
        val puffDrift = flicker * 2.5f
        drawCircle(
            color = Color.White.copy(alpha = puffAlpha * 0.65f),
            radius = (5.0f + ignition * 2.2f) * s,
            center = Offset(px(27.8f), py(58.5f + puffDrift)),
        )
        drawCircle(
            color = Color.White.copy(alpha = puffAlpha * 0.58f),
            radius = (4.6f + ignition * 2.0f) * s,
            center = Offset(px(36.2f), py(59.2f + puffDrift * 0.8f)),
        )
        drawCircle(
            color = Color.White.copy(alpha = puffAlpha * 0.42f),
            radius = (6.4f + ignition * 3.0f) * s,
            center = Offset(px(32f), py(63.8f + puffDrift * 1.2f)),
        )

        scale(
            scaleX = baseScaleX * flickX,
            scaleY = baseScaleY * flickY,
            pivot = Offset(px(32f), py(50.5f)),
        ) {
            drawPath(
                path = geometry.outerFlame,
                brush = geometry.outerFlameBrush,
                alpha = flameAlpha,
            )
            drawPath(
                path = geometry.innerFlame,
                brush = geometry.innerFlameBrush,
                alpha = flameAlpha,
            )
        }
    }

    // 2. LAYER 1: Dormant Monochrome Outline Rocket (0% state)
    val dormantFill = Color(0xFF94A3B8)
    drawPath(geometry.leftFin, color = dormantFill.copy(alpha = 0.08f))
    drawPath(geometry.leftFin, color = dormantFill.copy(alpha = 0.38f), style = Stroke(width = 1.4f * s, join = StrokeJoin.Round))

    drawPath(geometry.rightFin, color = dormantFill.copy(alpha = 0.08f))
    drawPath(geometry.rightFin, color = dormantFill.copy(alpha = 0.38f), style = Stroke(width = 1.4f * s, join = StrokeJoin.Round))

    drawPath(geometry.fuselage, color = dormantFill.copy(alpha = 0.10f))
    drawPath(geometry.fuselage, color = dormantFill.copy(alpha = 0.45f), style = Stroke(width = 1.5f * s, join = StrokeJoin.Round))

    drawPath(geometry.nozzle, color = dormantFill.copy(alpha = 0.12f))
    drawPath(geometry.nozzle, color = dormantFill.copy(alpha = 0.40f), style = Stroke(width = 1.3f * s, join = StrokeJoin.Round))

    drawCircle(color = Color(0x800F172A), radius = 5.5f * s, center = Offset(px(32f), py(28.5f)))
    drawCircle(
        color = dormantFill.copy(alpha = 0.42f),
        radius = 5.5f * s,
        center = Offset(px(32f), py(28.5f)),
        style = Stroke(width = 1.4f * s),
    )
    drawLine(
        color = dormantFill.copy(alpha = 0.28f),
        start = Offset(px(23.2f), py(37f)),
        end = Offset(px(40.8f), py(37f)),
        strokeWidth = 1.2f * s,
    )

    // 3. LAYER 2: Soft-3D Full-Color Rocket revealed smoothly from bottom to top
    val totalH = 44.5f
    val fillH = (pct / 100f) * totalH
    val fillY = 51f - fillH

    if (fillH > 0.2f) {
        clipRect(
            left = px(0f),
            top = py(fillY),
            right = px(64f),
            bottom = py(52f),
        ) {
            // Swept 3D side fins with bevel highlight on lit left fin
            drawPath(geometry.leftFin, brush = geometry.leftFinBrush)
            drawLine(
                color = Color.White.copy(alpha = 0.36f),
                start = Offset(px(22.2f), py(33.2f)),
                end = Offset(px(14.5f), py(44.8f)),
                strokeWidth = 1.0f * s,
            )
            drawPath(geometry.rightFin, brush = geometry.rightFinBrush)

            // Cylindrical 3D fuselage base
            drawPath(geometry.fuselage, brush = geometry.fuselage3dBrush)

            clipPath(geometry.fuselage) {
                // 3D curved nose cone
                drawRect(
                    brush = geometry.nose3dBrush,
                    topLeft = Offset(px(16f), py(0f)),
                    size = Size(32f * s, 18.6f * s),
                )
                // Curved highlight sheen on upper-left nose cheek
                drawOval(
                    color = Color.White.copy(alpha = 0.36f),
                    topLeft = Offset(px(26.4f), py(10.8f)),
                    size = Size(3.6f * s, 6.8f * s),
                )
                // Sleek 3D racing band around lower hull
                drawRect(
                    brush = geometry.band3dBrush,
                    topLeft = Offset(px(18f), py(35.4f)),
                    size = Size(28f * s, 3.0f * s),
                )
                // Continuous soft vertical specular highlight along the lit left curve of the body
                drawOval(
                    color = Color.White.copy(alpha = 0.42f),
                    topLeft = Offset(px(25.0f), py(19.6f)),
                    size = Size(3.2f * s, 14.5f * s),
                )
                // Subtle cool right-edge Fresnel rim bounce light
                drawOval(
                    color = Color(0xFF7DD3FC).copy(alpha = 0.22f),
                    topLeft = Offset(px(38.6f), py(20.0f)),
                    size = Size(2.4f * s, 18.5f * s),
                )
                // Soft warm ambient bounce along bottom tail edge when thruster fires
                if (pct >= 35f || isLaunching) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0x55FB923C)),
                            startY = py(40f),
                            endY = py(46f),
                        ),
                        topLeft = Offset(px(21f), py(40f)),
                        size = Size(22f * s, 6f * s),
                    )
                }
            }

            // Sculpted center tail fin with subtle left specular ridge
            drawPath(geometry.centerFin, brush = geometry.centerFinBrush)
            drawLine(
                color = Color.White.copy(alpha = 0.32f),
                start = Offset(px(31.4f), py(39.4f)),
                end = Offset(px(31.2f), py(45.6f)),
                strokeWidth = 0.8f * s,
            )

            // 3D metallic exhaust nozzle with warm inner rim reflection
            drawPath(geometry.nozzle, brush = geometry.nozzle3dBrush)
            drawLine(
                color = if (pct >= 35f || isLaunching) Color(0xAAFB923C) else Color(0x44FFFFFF),
                start = Offset(px(25.4f), py(50.2f)),
                end = Offset(px(38.6f), py(50.2f)),
                strokeWidth = 1.0f * s,
            )

            // 3D beveled metallic porthole bezel + glossy dome glass + curved glint
            val winCenter = Offset(px(32f), py(28.5f))
            drawCircle(color = Color(0x550F172A), radius = 6.5f * s, center = Offset(px(32.5f), py(29.1f)))
            drawCircle(brush = geometry.bezel3dBrush, radius = 6.1f * s, center = winCenter)
            drawCircle(brush = geometry.portholeGlassBrush, radius = 4.5f * s, center = winCenter)
            drawOval(
                color = Color.White.copy(alpha = 0.72f),
                topLeft = Offset(px(29.0f), py(25.4f)),
                size = Size(3.6f * s, 2.0f * s),
            )
            drawCircle(
                color = Color(0xFFE0F2FE).copy(alpha = 0.92f),
                radius = 1.05f * s,
                center = Offset(px(30.4f), py(26.8f)),
            )
        }
    }

    // 4. Rising luminous cyan fill edge clipped inside the rocket silhouette
    if (pct in 2f..98f) {
        clipPath(geometry.fullSilhouette) {
            drawRoundRect(
                color = Color(0xFF38BDF8).copy(alpha = 0.88f),
                topLeft = Offset(px(10f), py(fillY - 1.1f)),
                size = Size(44f * s, 2.4f * s),
                cornerRadius = CornerRadius(1.2f * s, 1.2f * s),
            )
        }
    }
}
