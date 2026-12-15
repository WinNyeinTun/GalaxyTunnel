package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.i18n.GalaxyCopy
import com.example.model.AppLanguage
import com.example.model.StartupPipelineState
import com.example.ui.theme.FiraCodeFontFamily
import com.example.ui.theme.GalaxyBlue
import com.example.ui.theme.GalaxyCyan
import com.example.ui.theme.GalaxySky
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class CosmicStar(
    val xFrac: Float,
    val yFrac: Float,
    val radiusDp: Float,
    val phase: Float,
)

private val AmbientStars = listOf(
    CosmicStar(0.11f, 0.12f, 1.1f, 0.0f),
    CosmicStar(0.84f, 0.09f, 1.3f, 0.22f),
    CosmicStar(0.24f, 0.21f, 0.9f, 0.45f),
    CosmicStar(0.76f, 0.24f, 1.0f, 0.68f),
    CosmicStar(0.91f, 0.37f, 1.2f, 0.14f),
    CosmicStar(0.08f, 0.48f, 1.0f, 0.56f),
    CosmicStar(0.67f, 0.53f, 0.9f, 0.31f),
    CosmicStar(0.19f, 0.64f, 1.2f, 0.78f),
    CosmicStar(0.87f, 0.68f, 1.1f, 0.40f),
    CosmicStar(0.14f, 0.83f, 0.9f, 0.89f),
    CosmicStar(0.79f, 0.86f, 1.2f, 0.19f),
    CosmicStar(0.49f, 0.15f, 0.85f, 0.61f),
)

private val CosmosBgTop = Color(0xFF020612)
private val CosmosBgMid = Color(0xFF040D20)
private val CosmosBgBottom = Color(0xFF02050F)

@Composable
fun SplashScreenOverlay(
    pipeline: StartupPipelineState,
    language: AppLanguage,
    copy: GalaxyCopy,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = pipeline.isVisible,
        exit = fadeOut(tween(380, easing = FastOutSlowInEasing)) +
            scaleOut(targetScale = 1.04f, animationSpec = tween(420, easing = FastOutSlowInEasing)),
        modifier = modifier
            .fillMaxSize()
            .testTag("splash_screen_overlay"),
    ) {
        var appeared by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { appeared = true }

        val entranceAlpha by animateFloatAsState(
            targetValue = if (appeared) 1f else 0f,
            animationSpec = tween(460, easing = FastOutSlowInEasing),
            label = "splash_entrance_alpha",
        )
        val entranceOffsetY by animateFloatAsState(
            targetValue = if (appeared) 0f else 18f,
            animationSpec = tween(520, easing = FastOutSlowInEasing),
            label = "splash_entrance_offset",
        )

        val infinite = rememberInfiniteTransition(label = "cosmic_splash")
        val spiralRotation by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "spiral_spin",
        )
        val auraPulse by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "aura_pulse",
        )
        val starTwinkle by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "star_twinkle",
        )

        val animatedProgress by animateFloatAsState(
            targetValue = pipeline.progress.coerceIn(0f, 1f),
            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
            label = "splash_progress",
        )
        val launchFade by animateFloatAsState(
            targetValue = if (pipeline.isLaunching) 0f else 1f,
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
            label = "splash_launch_fade",
        )
        val brandLaunchScale by animateFloatAsState(
            targetValue = if (pipeline.isLaunching) 1.06f else (0.99f + auraPulse * 0.02f),
            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            label = "brand_launch_scale",
        )

        val statusLabel = if (language == AppLanguage.MY) {
            pipeline.statusTextMy
        } else {
            pipeline.statusTextEn
        }
        val percentInt = (animatedProgress * 100f).toInt().coerceIn(0, 100)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(CosmosBgTop, CosmosBgMid, CosmosBgBottom),
                    )
                ),
        ) {
            // Subtle deep-space ambient halos & slow twinkling stars
            Canvas(modifier = Modifier.fillMaxSize()) {
                val upperGlowAlpha = 0.11f + auraPulse * 0.06f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            GalaxySky.copy(alpha = upperGlowAlpha),
                            GalaxyBlue.copy(alpha = upperGlowAlpha * 0.45f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.34f, size.height * 0.38f),
                        radius = size.minDimension * 0.52f,
                    ),
                    center = Offset(size.width * 0.34f, size.height * 0.38f),
                    radius = size.minDimension * 0.52f,
                )

                val lowerGlowAlpha = 0.10f + (1f - auraPulse) * 0.05f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            GalaxyCyan.copy(alpha = lowerGlowAlpha),
                            GalaxyBlue.copy(alpha = lowerGlowAlpha * 0.35f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.72f),
                        radius = size.minDimension * 0.36f,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.72f),
                    radius = size.minDimension * 0.36f,
                )

                AmbientStars.forEach { star ->
                    val wave = 0.5f + 0.5f * sin(starTwinkle + star.phase * (2.0 * PI).toFloat())
                    val alpha = (0.10f + wave * 0.34f) * entranceAlpha
                    drawCircle(
                        color = Color(0xFFBAE6FD).copy(alpha = alpha),
                        radius = star.radiusDp.dp.toPx(),
                        center = Offset(size.width * star.xFrac, size.height * star.yFrac),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .graphicsLayer {
                        alpha = entranceAlpha
                        translationY = entranceOffsetY
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Upper flexible space positions hero lockup cleanly at ~36% screen height
                Spacer(modifier = Modifier.weight(0.95f))

                // Hero Horizontal Lockup: Glowing Metallic Galaxy Emblem + GALAXY TUNNEL
                Row(
                    modifier = Modifier
                        .widthIn(max = 360.dp)
                        .scale(brandLaunchScale),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier.size(68.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        // Subtle breathing cyan aura behind circular emblem
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        GalaxySky.copy(alpha = 0.28f + auraPulse * 0.14f),
                                        GalaxyBlue.copy(alpha = 0.10f),
                                        Color.Transparent,
                                    ),
                                ),
                                radius = size.minDimension * 0.56f,
                            )
                        }
                        Image(
                            painter = painterResource(id = R.drawable.ic_galaxy_tunnel_launcher),
                            contentDescription = stringResource(R.string.cd_brand_logo),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape),
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Text(
                        text = "GALAXY TUNNEL",
                        color = Color(0xFFF8FAFC),
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        letterSpacing = 2.6.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible,
                    )
                }

                // Generous open cosmic breathing space matching reference layout
                Spacer(modifier = Modifier.weight(1.25f))

                // Lower Loading Cluster: 3D Tilted Spinning Spiral + Dynamic Status + Slim Progress
                Column(
                    modifier = Modifier
                        .widthIn(max = 300.dp)
                        .alpha(launchFade),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CosmicSpiralLoader(
                        rotationDeg = spiralRotation,
                        pulse = auraPulse,
                        modifier = Modifier.size(width = 66.dp, height = 46.dp),
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    AnimatedContent(
                        targetState = statusLabel,
                        transitionSpec = {
                            fadeIn(tween(220)) togetherWith fadeOut(tween(160))
                        },
                        label = "splash_status_transition",
                    ) { text ->
                        Text(
                            text = text,
                            color = Color(0xFFE2E8F0),
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.5.sp,
                            letterSpacing = 0.2.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Razor-thin glowing cosmic progress track
                    Box(
                        modifier = Modifier
                            .width(148.dp)
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedProgress.coerceAtLeast(0.04f))
                                .height(2.5.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(GalaxyBlue, GalaxySky, GalaxyCyan),
                                    )
                                ),
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "$percentInt%  ·  v${BuildConfig.VERSION_NAME}",
                        color = Color(0xFF94A3B8).copy(alpha = 0.85f),
                        fontFamily = FiraCodeFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        letterSpacing = 0.6.sp,
                        textAlign = TextAlign.Center,
                    )
                }

                Spacer(modifier = Modifier.weight(0.55f))
            }
        }
    }
}

/**
 * Lightweight 3D-tilted spinning logarithmic spiral galaxy loader rendered cleanly in Canvas.
 * Uses perspective tilt (rotationX) over a circular spin so the galaxy rotates smoothly with zero wobble.
 */
@Composable
private fun CosmicSpiralLoader(
    rotationDeg: Float,
    pulse: Float,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .size(56.dp)
                .graphicsLayer {
                    rotationX = 52f
                    rotationZ = -10f
                    cameraDistance = 14f * density
                },
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension * 0.48f

            // Ambient galactic core glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.90f),
                        GalaxyCyan.copy(alpha = 0.55f + pulse * 0.15f),
                        GalaxyBlue.copy(alpha = 0.22f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = maxR * 0.95f,
                ),
                center = center,
                radius = maxR * 0.95f,
            )

            // 3 luminous sweeping logarithmic spiral arms
            rotate(degrees = rotationDeg, pivot = center) {
                val armCount = 3
                val segments = 26
                for (arm in 0 until armCount) {
                    val baseAngle = (arm * 120.0) * (PI / 180.0)
                    val path = Path()
                    val innerPath = Path()
                    for (i in 0..segments) {
                        val t = i.toFloat() / segments.toFloat()
                        val angle = baseAngle + t * 2.85 * PI * 0.55
                        val r = maxR * (0.10f + 0.88f * t * t.coerceAtLeast(0.28f))
                        val x = center.x + (r * cos(angle)).toFloat()
                        val y = center.y + (r * sin(angle)).toFloat()
                        if (i == 0) {
                            path.moveTo(x, y)
                            innerPath.moveTo(x, y)
                        } else {
                            path.lineTo(x, y)
                            if (i <= segments * 2 / 3) innerPath.lineTo(x, y)
                        }
                    }

                    // Soft outer blue aura stroke
                    drawPath(
                        path = path,
                        brush = Brush.radialGradient(
                            colors = listOf(
                                GalaxyCyan.copy(alpha = 0.72f),
                                GalaxyBlue.copy(alpha = 0.40f),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = maxR,
                        ),
                        style = Stroke(width = 4.2.dp.toPx(), cap = StrokeCap.Round),
                    )

                    // Crisp bright cyan-white spiral filament
                    drawPath(
                        path = innerPath,
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.96f),
                                Color(0xFFBAE6FD).copy(alpha = 0.82f),
                                GalaxySky.copy(alpha = 0.25f),
                            ),
                            center = center,
                            radius = maxR * 0.78f,
                        ),
                        style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }

            // Bright white galactic nucleus
            drawCircle(
                color = Color.White,
                radius = maxR * (0.15f + pulse * 0.03f),
                center = center,
            )
        }
    }
}
