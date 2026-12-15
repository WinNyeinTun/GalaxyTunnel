package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.i18n.GalaxyCopy
import com.example.model.AppLanguage
import com.example.model.SplashStepInfo
import com.example.model.SplashStepStatus
import com.example.model.StartupPipelineState
import com.example.ui.theme.FiraCodeFontFamily
import com.example.ui.theme.GalaxyAmberLight
import com.example.ui.theme.GalaxyBlue
import com.example.ui.theme.GalaxyCyan
import com.example.ui.theme.GalaxyEmeraldLight
import com.example.ui.theme.GalaxyIndigo
import com.example.ui.theme.SpaceDeepBg
import com.example.ui.theme.SpaceGroteskFontFamily

private val StarPositions = listOf(
    0.12f to 0.10f,
    0.26f to 0.60f,
    0.41f to 0.30f,
    0.58f to 0.85f,
    0.74f to 0.20f,
    0.88f to 0.70f,
)

@Composable
fun SplashScreenOverlay(
    pipeline: StartupPipelineState,
    language: AppLanguage,
    copy: GalaxyCopy,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = pipeline.isVisible,
        exit = fadeOut(tween(420)) + scaleOut(targetScale = 1.06f, animationSpec = tween(460)),
        modifier = modifier.fillMaxSize(),
    ) {
        val infinite = rememberInfiniteTransition(label = "splash_anim")
        val orbitRotation by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
            label = "orbit_spin",
        )
        val breatheScale by infinite.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.04f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "logo_breathe",
        )
        val starProgress by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(if (pipeline.isLaunching) 380 else 1400, easing = LinearEasing),
            ),
            label = "warp_stars",
        )

        val animatedProgress by animateFloatAsState(
            targetValue = pipeline.progress.coerceIn(0f, 1f),
            animationSpec = tween(260, easing = FastOutSlowInEasing),
            label = "splash_progress",
        )
        val launchZoomScale by animateFloatAsState(
            targetValue = if (pipeline.isLaunching) 1.45f else breatheScale,
            animationSpec = tween(520, easing = FastOutSlowInEasing),
            label = "logo_launch_scale",
        )
        val textFade by animateFloatAsState(
            targetValue = if (pipeline.isLaunching) 0f else 1f,
            animationSpec = tween(280),
            label = "splash_text_fade",
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SpaceDeepBg),
            contentAlignment = Alignment.Center,
        ) {
            // Deep space radial glow + falling warp stars
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x3600D4F5), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.38f),
                        radius = size.maxDimension * 0.52f,
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x222563EB), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.80f),
                        radius = size.maxDimension * 0.50f,
                    )
                )

                val streakLength = if (pipeline.isLaunching) 72.dp.toPx() else 28.dp.toPx()
                StarPositions.forEach { (xFrac, phaseOffset) ->
                    val yFrac = (starProgress + phaseOffset) % 1f
                    val x = size.width * xFrac
                    val y = -streakLength + yFrac * (size.height + streakLength * 2f)
                    val alpha = if (pipeline.isLaunching) 0.85f else 0.45f
                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0xFF7DD3FC).copy(alpha = alpha)),
                            startY = y - streakLength,
                            endY = y,
                        ),
                        start = Offset(x, y - streakLength),
                        end = Offset(x, y),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Exact Galaxy Tunnel GT Concentric Rings Emblem + Orbit Glow
                Box(
                    modifier = Modifier.size(152.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(GalaxyCyan.copy(alpha = 0.32f), Color.Transparent),
                            ),
                            radius = size.minDimension * 0.50f,
                        )
                        rotate(degrees = orbitRotation) {
                            drawCircle(
                                color = GalaxyCyan.copy(alpha = 0.36f),
                                radius = 64.dp.toPx(),
                                style = Stroke(
                                    width = 1.5.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
                                ),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(110.dp)
                            .scale(launchZoomScale)
                            .clip(CircleShape)
                            .background(Color.Black),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_galaxy_tunnel_logo),
                            contentDescription = stringResource(R.string.cd_brand_logo),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(textFade),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "GALAXY TUNNEL",
                        color = Color.White,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 24.sp,
                        letterSpacing = 2.sp,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = copy.splashTagline,
                        color = GalaxyCyan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 2.sp,
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    // Real-time 3-step pipeline checklist card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.045f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.11f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PipelineStepRow(label = copy.stepCore, info = pipeline.coreStep)
                            PipelineStepRow(label = copy.stepSync, info = pipeline.syncStep)
                            PipelineStepRow(label = copy.stepPing, info = pipeline.pingStep)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Smooth progress bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedProgress)
                                .height(7.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(GalaxyCyan, GalaxyBlue, GalaxyIndigo),
                                    )
                                ),
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (language == AppLanguage.MY) pipeline.statusTextMy else pipeline.statusTextEn,
                            color = Color(0xFF94A3B8),
                            fontFamily = FiraCodeFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                        )
                        Text(
                            text = "${(animatedProgress * 100).toInt()}%",
                            color = GalaxyCyan,
                            fontFamily = FiraCodeFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PipelineStepRow(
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
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
        ) {
            when (info.status) {
                SplashStepStatus.ACTIVE -> CircularProgressIndicator(
                    modifier = Modifier.size(12.dp),
                    strokeWidth = 1.8.dp,
                    color = GalaxyCyan,
                )
                SplashStepStatus.DONE -> Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = GalaxyEmeraldLight,
                    modifier = Modifier.size(13.dp),
                )
                SplashStepStatus.WARN -> Icon(
                    imageVector = Icons.Filled.Error,
                    contentDescription = null,
                    tint = GalaxyAmberLight,
                    modifier = Modifier.size(13.dp),
                )
                SplashStepStatus.WAIT -> Icon(
                    imageVector = Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = Color(0xFF64748B),
                    modifier = Modifier.size(13.dp),
                )
            }
            Text(
                text = label,
                color = textColor,
                fontFamily = FiraCodeFontFamily,
                fontSize = 10.5.sp,
                fontWeight = if (info.status == SplashStepStatus.ACTIVE) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = info.detail,
            color = textColor.copy(alpha = 0.9f),
            fontFamily = FiraCodeFontFamily,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
