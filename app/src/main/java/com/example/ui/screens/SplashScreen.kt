package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.ui.theme.GalaxyTheme
import com.example.ui.theme.SpaceGroteskFontFamily

/**
 * Clean, timeless monochrome Dark & White Loading Screen.
 * Automatically adapts to the user's selected Dark (#0C0C0E) or Light (#FFFFFF) theme
 * with zero flashy distractions and seamless transition from the app's launcher icon.
 */
@Composable
fun SplashScreenOverlay(
    pipeline: StartupPipelineState,
    language: AppLanguage,
    copy: GalaxyCopy,
    modifier: Modifier = Modifier,
) {
    val colors = GalaxyTheme.colors
    val splashBg = if (colors.isDark) Color(0xFF0C0C0E) else Color(0xFFFFFFFF)
    val trackColor = if (colors.isDark) Color(0x1FFFFFFF) else Color(0x14000000)
    val iconBorder = if (colors.isDark) Color(0x24FFFFFF) else Color(0x18000000)

    AnimatedVisibility(
        visible = pipeline.isVisible,
        exit = fadeOut(tween(280, easing = FastOutSlowInEasing)),
        modifier = modifier
            .fillMaxSize()
            .testTag("splash_screen_overlay"),
    ) {
        var appeared by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { appeared = true }

        val entranceAlpha by animateFloatAsState(
            targetValue = if (appeared) 1f else 0f,
            animationSpec = tween(320, easing = FastOutSlowInEasing),
            label = "splash_alpha",
        )
        val entranceScale by animateFloatAsState(
            targetValue = if (appeared) 1f else 0.94f,
            animationSpec = tween(360, easing = FastOutSlowInEasing),
            label = "splash_scale",
        )
        val animatedProgress by animateFloatAsState(
            targetValue = pipeline.progress.coerceIn(0f, 1f),
            animationSpec = tween(240, easing = FastOutSlowInEasing),
            label = "splash_progress",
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
                .background(splashBg),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.weight(1f))

                // Centered Brand Identity (App Icon + Clean Name)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.graphicsLayer {
                        alpha = entranceAlpha
                        scaleX = entranceScale
                        scaleY = entranceScale
                    },
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color(0xFF020612),
                        border = BorderStroke(1.dp, iconBorder),
                        shadowElevation = if (colors.isDark) 0.dp else 6.dp,
                        modifier = Modifier.size(82.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_galaxy_tunnel_launcher),
                            contentDescription = stringResource(R.string.cd_brand_logo),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(22.dp)),
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = copy.appTitle,
                        color = colors.textPrimary,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        letterSpacing = 0.5.sp,
                        maxLines = 1,
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                // Minimalist Bottom Loading Bar + Live Status + Version
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 28.dp)
                        .graphicsLayer { alpha = entranceAlpha },
                ) {
                    AnimatedContent(
                        targetState = statusLabel,
                        transitionSpec = {
                            fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                        },
                        label = "splash_status_fade",
                    ) { text ->
                        Text(
                            text = text,
                            color = colors.textSecondary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Sleek monochrome progress bar (Pure White in Dark / Pure Black in Light)
                    Box(
                        modifier = Modifier
                            .width(136.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(trackColor),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedProgress.coerceAtLeast(0.05f))
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(colors.accentPrimary),
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "$percentInt%  ·  v${BuildConfig.VERSION_NAME}",
                        color = colors.textSecondary.copy(alpha = 0.72f),
                        fontFamily = FiraCodeFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.5.sp,
                    )
                }
            }
        }
    }
}
