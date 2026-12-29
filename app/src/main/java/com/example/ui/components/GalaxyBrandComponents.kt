package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.i18n.GalaxyCopy
import com.example.model.ServerHealth
import com.example.model.ServerNode
import com.example.model.VpnConnectionState
import com.example.ui.theme.FiraCodeFontFamily
import com.example.ui.theme.GalaxyAmber
import com.example.ui.theme.GalaxyBlue
import com.example.ui.theme.GalaxyBlueDeep
import com.example.ui.theme.GalaxyEmerald
import com.example.ui.theme.GalaxyEmeraldLight
import com.example.ui.theme.GalaxyRose
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.example.ui.theme.GalaxyTheme
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Allows hiding decorative GPU/CPU animations on screens obscured by an opaque overlay (e.g. Splash).
 */
val LocalDecorativeAnimationsEnabled = compositionLocalOf { true }

/**
 * Observes app lifecycle resume state, system Power Saver mode, and Animator Duration Scale
 * so decorative fluid animations automatically pause when backgrounded, obscured, or saving battery.
 */
@Composable
fun rememberIsAppResumed(): Boolean {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val parentEnabled = LocalDecorativeAnimationsEnabled.current
    var resumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    var powerSave by remember {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        mutableStateOf(pm?.isPowerSaveMode == true)
    }
    val animatorEnabled = remember(resumed) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) > 0f
        } catch (_: Exception) {
            true
        }
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    resumed = true
                    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                    powerSave = pm?.isPowerSaveMode == true
                }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> resumed = false
                else -> Unit
            }
        }
        val powerReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                powerSave = pm?.isPowerSaveMode == true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        try {
            ContextCompat.registerReceiver(
                context,
                powerReceiver,
                IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        } catch (_: Exception) {
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            try {
                context.unregisterReceiver(powerReceiver)
            } catch (_: Exception) {
            }
        }
    }
    return parentEnabled && resumed && !powerSave && animatorEnabled
}

/**
 * Animated flowing multi-color gradient brand text matching `.liquid-brand-text` in HTML reference.
 */
@Composable
fun LiquidBrandText(
    text: String,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight = FontWeight.ExtraBold,
    letterSpacing: TextUnit = (-0.2).sp,
    fontFamily: FontFamily = SpaceGroteskFontFamily,
    forceBrightGradient: Boolean = false,
) {
    val isDark = forceBrightGradient || GalaxyTheme.colors.isDark
    val stops = remember(isDark) {
        if (isDark) {
            listOf(
                Color(0xFF38BDF8),
                Color(0xFF818CF8),
                Color(0xFFF472B6),
                Color(0xFFFB923C),
            )
        } else {
            listOf(
                Color(0xFF0284C7),
                Color(0xFF4F46E5),
                Color(0xFFDB2777),
                Color(0xFFEA580C),
            )
        }
    }

    // Static GPU-cached gradient brush: zero per-frame text relayout or CPU recomposition drain
    val staticStyle = remember(isDark, fontSize, fontWeight, letterSpacing, fontFamily) {
        TextStyle(
            brush = Brush.linearGradient(
                colors = stops,
                start = Offset(0f, 0f),
                end = Offset(420f, 36f),
            ),
            fontFamily = fontFamily,
            fontWeight = fontWeight,
            fontSize = fontSize,
            letterSpacing = letterSpacing,
        )
    }

    Text(
        text = text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = staticStyle,
        modifier = modifier,
    )
}

/**
 * Liquid Glass Rocket Emblem Capsule matching `.liquid-glass-badge` + 45°-rotated SVG rocket
 * in Header, Sidebar, and About App.
 */
@Composable
fun GalaxyRocketBadge(
    modifier: Modifier = Modifier,
    containerSize: Dp = 36.dp,
    iconSize: Dp = 24.dp,
    cornerRadius: Dp = 11.dp,
) {
    val shouldAnimate = rememberIsAppResumed()
    val phaseState: State<Float> = if (shouldAnimate) {
        val infinite = rememberInfiniteTransition(label = "badge_fluid")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 11000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "badge_phase",
        )
    } else {
        remember { mutableStateOf(0.6f) }
    }

    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(containerSize)
            .clip(shape)
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.25f),
                shape = shape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Cached static dark dome + specular highlight; fluid phase read strictly inside draw phase (no recomposition)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.ModulateAlpha },
        ) {
            val w = size.width
            val h = size.height
            val phase = phaseState.value

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF1E293B), Color(0xFF090D18)),
                    center = Offset(w * 0.30f, h * 0.20f),
                    radius = w * 1.15f,
                ),
            )

            // Blob 1: Cyan -> Blue swirl (SrcOver alpha avoids BlendMode.Screen framebuffer readback stalls)
            val b1 = Offset(
                x = w * (0.28f + 0.24f * cos(phase)),
                y = h * (0.28f + 0.20f * sin(phase)),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xC022D3EE), Color(0x663B82F6), Color.Transparent),
                    center = b1,
                    radius = w * 0.62f,
                ),
                center = b1,
                radius = w * 0.62f,
            )

            // Blob 2: Rose -> Purple counter-swirl
            val b2 = Offset(
                x = w * (0.72f + 0.22f * cos(-phase * 0.85f + 1.2f)),
                y = h * (0.72f + 0.22f * sin(-phase * 0.85f + 1.2f)),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xB8F43F5E), Color(0x66A855F7), Color.Transparent),
                    center = b2,
                    radius = w * 0.62f,
                ),
                center = b2,
                radius = w * 0.62f,
            )

            // Crisp 45°-rotated vector rocket emblem inside
            val iconPx = iconSize.toPx()
            val scale = iconPx / 64f
            val leftOffset = (w - iconPx) / 2f
            val topOffset = (h - iconPx) / 2f
            drawBadgeRocket(leftOffset, topOffset, scale)

            // Glossy top crystal specular highlight
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.44f),
                        Color.White.copy(alpha = 0.08f),
                        Color.Transparent,
                    ),
                    startY = 0f,
                    endY = h * 0.48f,
                ),
                topLeft = Offset(w * 0.06f, 1.dp.toPx()),
                size = Size(w * 0.88f, h * 0.46f),
                cornerRadius = CornerRadius(h * 0.25f, h * 0.25f),
            )
        }
    }
}

private fun DrawScope.drawBadgeRocket(ox: Float, oy: Float, s: Float) {
    fun px(x: Float) = ox + x * s
    fun py(y: Float) = oy + y * s

    rotate(degrees = 45f, pivot = Offset(px(32f), py(32f))) {
        // Outer orange thruster flame
        val outerFlame = Path().apply {
            moveTo(px(26.5f), py(47f))
            cubicTo(px(25f), py(53f), px(27.5f), py(58f), px(32f), py(61f))
            cubicTo(px(36.5f), py(58f), px(39f), py(53f), px(37.5f), py(47f))
            close()
        }
        drawPath(outerFlame, color = Color(0xFFF97316))

        // Inner yellow flame core
        val innerFlame = Path().apply {
            moveTo(px(29f), py(47f))
            cubicTo(px(28.5f), py(51.5f), px(29.8f), py(54.5f), px(32f), py(56.8f))
            cubicTo(px(34.2f), py(54.5f), px(35.5f), py(51.5f), px(35f), py(47f))
            close()
        }
        drawPath(innerFlame, color = Color(0xFFFDE047))

        // Left & right swept fins
        val leftFin = Path().apply {
            moveTo(px(23f), py(32f))
            cubicTo(px(16.5f), py(35.5f), px(13f), py(41f), px(13.5f), py(46.5f))
            cubicTo(px(17f), py(44.8f), px(20.5f), py(44f), px(23.5f), py(44.5f))
            close()
        }
        drawPath(leftFin, color = Color(0xFFF43F5E))

        val rightFin = Path().apply {
            moveTo(px(41f), py(32f))
            cubicTo(px(47.5f), py(35.5f), px(51f), py(41f), px(50.5f), py(46.5f))
            cubicTo(px(47f), py(44.8f), px(43.5f), py(44f), px(40.5f), py(44.5f))
            close()
        }
        drawPath(rightFin, color = Color(0xFFE11D48))

        // Fuselage base
        val fuselage = Path().apply {
            moveTo(px(32f), py(7f))
            cubicTo(px(24.5f), py(14f), px(21.5f), py(24f), px(22.5f), py(43.5f))
            cubicTo(px(22.6f), py(45f), px(23.8f), py(46f), px(25.3f), py(46f))
            lineTo(px(38.7f), py(46f))
            cubicTo(px(40.2f), py(46f), px(41.4f), py(45f), px(41.5f), py(43.5f))
            cubicTo(px(42.5f), py(24f), px(39.5f), py(14f), px(32f), py(7f))
            close()
        }
        drawPath(fuselage, color = Color(0xFFF8FAFC))

        // Right-half 3D shading
        val rightShade = Path().apply {
            moveTo(px(32f), py(7f))
            cubicTo(px(39.5f), py(14f), px(42.5f), py(24f), px(41.5f), py(43.5f))
            cubicTo(px(41.4f), py(45f), px(40.2f), py(46f), px(38.7f), py(46f))
            lineTo(px(32f), py(46f))
            close()
        }
        drawPath(rightShade, color = Color(0xFFE2E8F0))

        // Red nose cone
        val nose = Path().apply {
            moveTo(px(32f), py(7f))
            cubicTo(px(28f), py(10.8f), px(25.4f), py(14.5f), px(24.1f), py(18.5f))
            lineTo(px(39.9f), py(18.5f))
            cubicTo(px(38.6f), py(14.5f), px(36f), py(10.8f), px(32f), py(7f))
            close()
        }
        drawPath(nose, color = Color(0xFFF43F5E))

        // Engine nozzle
        drawRoundRect(
            color = Color(0xFF475569),
            topLeft = Offset(px(25.5f), py(45f)),
            size = Size(13f * s, 3.5f * s),
            cornerRadius = CornerRadius(1.5f * s, 1.5f * s),
        )

        // Porthole window
        drawCircle(color = Color(0xFFCBD5E1), radius = 6f * s, center = Offset(px(32f), py(28.5f)))
        drawCircle(color = Color(0xFF0EA5E9), radius = 4.3f * s, center = Offset(px(32f), py(28.5f)))
        drawCircle(color = Color(0xFFE0F2FE), radius = 1.4f * s, center = Offset(px(30.6f), py(27.1f)))
    }
}

/**
 * Liquid Glass VPN Power Orb matching `.liquid-power-orb` (`112.dp`) in HTML reference:
 * - Swirling 3-blob luminous fluid inside a dark crystal dome
 * - Distinct Offline (Cyan/Blue/Rose), Connecting (Amber/Orange/Coral fast swirl), and
 *   Connected (Emerald/Aqua/Lime + expanding pulse ring) states
 * - Glossy top specular dome reflection + subtle bottom caustic light
 * - Automatically pauses infinite fluid motion when app is backgrounded
 */
@Composable
fun LiquidGlassPowerOrb(
    vpnState: VpnConnectionState,
    statusLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isOfflineNet: Boolean = false,
    shakeTrigger: Int = 0,
) {
    val isResumed = rememberIsAppResumed()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = tween(140, easing = FastOutSlowInEasing),
        label = "orb_press_scale",
    )

    val shakeOffsetDp = remember { Animatable(0f) }
    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            shakeOffsetDp.snapTo(0f)
            shakeOffsetDp.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 360
                    -6f at 60
                    6f at 120
                    -5f at 180
                    4f at 240
                    -2f at 300
                    0f at 360
                },
            )
        }
    }

    val isConnected = vpnState == VpnConnectionState.CONNECTED
    val isConnecting = vpnState == VpnConnectionState.CONNECTING
    val isPaused = vpnState == VpnConnectionState.PAUSED
    val blockedOffline = isOfflineNet && vpnState == VpnConnectionState.DISCONNECTED

    // Smoothly transition fluid palette between states
    val blob1Inner by animateColorAsState(
        targetValue = when {
            blockedOffline -> Color(0xFFFB923C)
            vpnState == VpnConnectionState.PAUSED -> Color(0xFFFBBF24)
            vpnState == VpnConnectionState.CONNECTED -> Color(0xFF34D399)
            vpnState == VpnConnectionState.CONNECTING -> Color(0xFFFDE047)
            else -> Color(0xFF38BDF8)
        },
        animationSpec = tween(480),
        label = "blob1_inner",
    )
    val blob1Mid by animateColorAsState(
        targetValue = when {
            blockedOffline -> Color(0xFF64748B)
            vpnState == VpnConnectionState.PAUSED -> Color(0xFFB45309)
            vpnState == VpnConnectionState.CONNECTED -> Color(0xFF059669)
            vpnState == VpnConnectionState.CONNECTING -> Color(0xFFF97316)
            else -> Color(0xFF2563EB)
        },
        animationSpec = tween(480),
        label = "blob1_mid",
    )

    val blob2Inner by animateColorAsState(
        targetValue = when {
            blockedOffline -> Color(0xFFF59E0B)
            vpnState == VpnConnectionState.PAUSED -> Color(0xFFFB923C)
            vpnState == VpnConnectionState.CONNECTED -> Color(0xFF22D3EE)
            vpnState == VpnConnectionState.CONNECTING -> Color(0xFFFB7185)
            else -> Color(0xFFF43F5E)
        },
        animationSpec = tween(480),
        label = "blob2_inner",
    )
    val blob2Mid by animateColorAsState(
        targetValue = when {
            blockedOffline -> Color(0xFF475569)
            vpnState == VpnConnectionState.PAUSED -> Color(0xFF334155)
            vpnState == VpnConnectionState.CONNECTED -> Color(0xFF0284C7)
            vpnState == VpnConnectionState.CONNECTING -> Color(0xFFF59E0B)
            else -> Color(0xFF9333EA)
        },
        animationSpec = tween(480),
        label = "blob2_mid",
    )

    val blob3Inner by animateColorAsState(
        targetValue = when {
            blockedOffline -> Color(0xFF94A3B8)
            vpnState == VpnConnectionState.PAUSED -> Color(0xFFFDE68A)
            vpnState == VpnConnectionState.CONNECTED -> Color(0xFFA3E635)
            vpnState == VpnConnectionState.CONNECTING -> Color(0xFF38BDF8)
            else -> Color(0xFF22D3EE)
        },
        animationSpec = tween(480),
        label = "blob3_inner",
    )
    val blob3Mid by animateColorAsState(
        targetValue = when {
            blockedOffline -> Color(0xFF334155)
            vpnState == VpnConnectionState.PAUSED -> Color(0xFF78350F)
            vpnState == VpnConnectionState.CONNECTED -> Color(0xFF10B981)
            vpnState == VpnConnectionState.CONNECTING -> Color(0xFFF59E0B)
            else -> Color(0xFF6366F1)
        },
        animationSpec = tween(480),
        label = "blob3_mid",
    )

    val rimColor by animateColorAsState(
        targetValue = when {
            blockedOffline -> Color(0x7AFB923C)
            vpnState == VpnConnectionState.PAUSED -> Color(0x8CFBBF24)
            vpnState == VpnConnectionState.CONNECTED -> Color(0x9E34D399)
            vpnState == VpnConnectionState.CONNECTING -> Color(0x8CFBBF24)
            else -> Color(0x47FFFFFF)
        },
        animationSpec = tween(400),
        label = "orb_rim",
    )

    val outerGlowColor by animateColorAsState(
        targetValue = when {
            blockedOffline -> Color(0x3DFB923C)
            vpnState == VpnConnectionState.PAUSED -> Color(0x4DF59E0B)
            vpnState == VpnConnectionState.CONNECTED -> Color(0x6610B981)
            vpnState == VpnConnectionState.CONNECTING -> Color(0x55F59E0B)
            else -> Color(0x3D38BDF8)
        },
        animationSpec = tween(400),
        label = "orb_glow",
    )

    val orbitDuration = when {
        blockedOffline -> 16000
        vpnState == VpnConnectionState.PAUSED -> 15500
        vpnState == VpnConnectionState.CONNECTING -> 4200
        vpnState == VpnConnectionState.CONNECTED -> 8500
        else -> 11500
    }

    // Read animated phase only inside draw/graphicsLayer blocks to avoid per-frame recomposition
    val orbitPhaseState: State<Float> = if (isResumed) {
        val infinite = rememberInfiniteTransition(label = "orb_fluid_orbit")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = orbitDuration, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "orb_orbit_phase",
        )
    } else {
        remember { mutableStateOf(0.5f) }
    }

    // Parked at upper-right ~2 o'clock along the -9° tilted equatorial ring (front pass, clear of planet rim)
    val rocketRestPhase = 0.28f
    val lapProgress = remember { Animatable(0f) }
    val trailAlphaAnim = remember { Animatable(0f) }
    val flameAnim = remember { Animatable(if (isConnected) 0.24f else 0f) }
    var wasConnected by remember { mutableStateOf(isConnected) }

    LaunchedEffect(isConnected, isConnecting, isResumed) {
        val justConnected = isConnected && !wasConnected
        wasConnected = isConnected
        when {
            justConnected && isResumed -> {
                // Launch one crisp, fast celebratory lap around the glass planet
                lapProgress.snapTo(0f)
                trailAlphaAnim.snapTo(0.96f)
                flameAnim.snapTo(1.0f)
                lapProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 1550,
                        easing = CubicBezierEasing(0.32f, 0f, 0.18f, 1f),
                    ),
                )
                // Dock cleanly at 2 o'clock and let the white contrail dissolve gently
                flameAnim.animateTo(0.24f, animationSpec = tween(320))
                trailAlphaAnim.animateTo(0f, animationSpec = tween(720, easing = FastOutSlowInEasing))
                lapProgress.snapTo(0f)
            }
            isConnecting -> {
                lapProgress.snapTo(0f)
                flameAnim.animateTo(0.78f, animationSpec = tween(220))
                trailAlphaAnim.animateTo(0.22f, animationSpec = tween(260))
            }
            isConnected -> {
                lapProgress.snapTo(0f)
                flameAnim.animateTo(0.24f, animationSpec = tween(260))
                trailAlphaAnim.animateTo(0f, animationSpec = tween(300))
            }
            else -> {
                lapProgress.snapTo(0f)
                flameAnim.animateTo(0f, animationSpec = tween(220))
                trailAlphaAnim.animateTo(0f, animationSpec = tween(260))
            }
        }
    }

    // Subtle engine-spool flicker & vibration ONLY while connecting or mid-launch
    val flickerActive = isResumed && (isConnecting || lapProgress.isRunning)
    val rocketFlickerState: State<Float> = if (flickerActive) {
        val rocketInfinite = rememberInfiniteTransition(label = "orb_rocket_flicker")
        rocketInfinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 420, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "orb_rocket_flicker_phase",
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    val noseAccent by animateColorAsState(
        targetValue = when {
            blockedOffline -> Color(0xFFFB923C)
            vpnState == VpnConnectionState.PAUSED -> Color(0xFFFBBF24)
            vpnState == VpnConnectionState.CONNECTED -> Color(0xFF34D399)
            vpnState == VpnConnectionState.CONNECTING -> Color(0xFFFBBF24)
            else -> Color(0xFF38BDF8)
        },
        animationSpec = tween(400),
        label = "rocket_nose_accent",
    )

    val flameOuterColor by animateColorAsState(
        targetValue = when {
            blockedOffline -> Color(0x99F97316)
            vpnState == VpnConnectionState.CONNECTED -> Color(0xCC22D3EE)
            vpnState == VpnConnectionState.CONNECTING -> Color(0xDDF97316)
            else -> Color(0xBB38BDF8)
        },
        animationSpec = tween(400),
        label = "rocket_flame_outer",
    )

    val planetSize = 116.dp
    val orbitTiltDeg = -9f

    // 192x148dp orbital stage so the 3D rocket clears the 116dp glass planet cleanly on left & right
    Box(
        modifier = modifier
            .width(192.dp)
            .height(148.dp)
            .graphicsLayer { translationX = shakeOffsetDp.value.dp.toPx() },
        contentAlignment = Alignment.Center,
    ) {
        // Ambient radial planet aura
        Box(
            modifier = Modifier
                .size(168.dp)
                .drawWithCache {
                    val centerOffset = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension * 0.50f
                    val glowBrush = Brush.radialGradient(
                        colors = listOf(outerGlowColor, Color.Transparent),
                        center = centerOffset,
                        radius = radius,
                    )
                    onDrawBehind {
                        drawCircle(
                            brush = glowBrush,
                            center = centerOffset,
                            radius = radius,
                        )
                    }
                },
        )

        // Expanding emerald pulse ring when connected (GPU graphicsLayer, zero recomposition)
        if (isConnected && isResumed) {
            val pulseInfinite = rememberInfiniteTransition(label = "orb_connected_pulse")
            val pulseScaleState = pulseInfinite.animateFloat(
                initialValue = 0.90f,
                targetValue = 1.36f,
                animationSpec = infiniteRepeatable(
                    animation = tween(2400, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "orb_pulse_scale",
            )
            val pulseAlphaState = pulseInfinite.animateFloat(
                initialValue = 0.45f,
                targetValue = 0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(2400, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "orb_pulse_alpha",
            )
            Box(
                modifier = Modifier
                    .size(planetSize)
                    .graphicsLayer {
                        val s = pulseScaleState.value
                        scaleX = s
                        scaleY = s
                        alpha = pulseAlphaState.value
                    }
                    .clip(CircleShape)
                    .background(GalaxyEmeraldLight.copy(alpha = 0.22f)),
            )
        }

        // PASS 1 (BEHIND PLANET): Back arc of thin white smoke trail + rocket when behind globe
        Canvas(modifier = Modifier.fillMaxSize()) {
            val rx = 80.dp.toPx()
            val ry = 19.dp.toPx()
            val progress = lapProgress.value
            val twoPi = (2.0 * PI).toFloat()
            val rPhase = rocketRestPhase - progress * twoPi
            val dynamicTrailArc = if (progress > 0f && progress < 1f) {
                minOf(2.35f, progress * twoPi)
            } else {
                if (isConnecting) 0.36f else 1.85f
            }
            val padJitter = if (isConnecting && isResumed) sin(rocketFlickerState.value * 3f) * 0.9.dp.toPx() else 0f
            drawOrbitLayer(
                phase = rPhase,
                rx = rx,
                ry = ry,
                tiltDeg = orbitTiltDeg,
                isFrontPass = false,
                noseColor = noseAccent,
                flameOuter = flameOuterColor,
                orbitDirection = -1f,
                trailArc = dynamicTrailArc,
                trailAlpha = trailAlphaAnim.value,
                flameIntensity = flameAnim.value,
                flickerPhase = rocketFlickerState.value + progress * 14f,
                padJitterPx = padJitter,
            )
        }

        // Main 116dp Upgraded Liquid Glass Planet Sphere Button
        Box(
            modifier = Modifier
                .size(planetSize)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .testTag("vpn_power_button")
                .clip(CircleShape)
                .border(width = 1.5.dp, color = rimColor, shape = CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            // Deep multi-layer liquid glass aurora + specular reflections
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val r = size.minDimension / 2f
                val orbitPhase = orbitPhaseState.value

                // Deep cosmic glass core with rich radial depth
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xF0243354), Color(0xFA0C1324), Color(0xFF050811)),
                        center = Offset(w * 0.34f, h * 0.24f),
                        radius = w * 0.92f,
                    ),
                    radius = r,
                    center = center,
                )

                val blobAlpha = when {
                    blockedOffline -> 0.40f
                    isConnected || isConnecting -> 0.86f
                    else -> 0.72f
                }

                // Swirling Liquid Aurora Blob 1
                val c1 = Offset(
                    x = w * (0.32f + 0.27f * cos(orbitPhase)),
                    y = h * (0.32f + 0.24f * sin(orbitPhase)),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            blob1Inner.copy(alpha = blobAlpha),
                            blob1Mid.copy(alpha = blobAlpha * 0.62f),
                            Color.Transparent,
                        ),
                        center = c1,
                        radius = w * 0.58f,
                    ),
                    center = c1,
                    radius = w * 0.58f,
                )

                // Swirling Liquid Aurora Blob 2 (counter-orbit)
                val c2 = Offset(
                    x = w * (0.68f + 0.25f * cos(-orbitPhase * 0.9f + 1.2f)),
                    y = h * (0.66f + 0.24f * sin(-orbitPhase * 0.9f + 1.2f)),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            blob2Inner.copy(alpha = blobAlpha * 0.92f),
                            blob2Mid.copy(alpha = blobAlpha * 0.56f),
                            Color.Transparent,
                        ),
                        center = c2,
                        radius = w * 0.56f,
                    ),
                    center = c2,
                    radius = w * 0.56f,
                )

                // Swirling Liquid Aurora Blob 3 (bright inner liquid core drift)
                val c3 = Offset(
                    x = w * (0.50f + 0.16f * sin(orbitPhase * 1.3f)),
                    y = h * (0.48f + 0.19f * cos(orbitPhase * 1.3f)),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            blob3Inner.copy(alpha = blobAlpha * 0.68f),
                            blob3Mid.copy(alpha = blobAlpha * 0.42f),
                            Color.Transparent,
                        ),
                        center = c3,
                        radius = w * 0.44f,
                    ),
                    center = c3,
                    radius = w * 0.44f,
                )

                // Subtle rotating translucent liquid sheen wave across center
                rotate(degrees = 26f, pivot = center) {
                    val shift = 0.08f * sin(orbitPhase * 0.8f)
                    drawOval(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.11f),
                                Color.Transparent,
                            ),
                            start = Offset(w * (0.1f + shift), 0f),
                            end = Offset(w * (0.9f + shift), h),
                        ),
                        topLeft = Offset(-w * 0.1f, h * (0.26f + shift * 0.6f)),
                        size = Size(w * 1.2f, h * 0.34f),
                    )
                }

                // Broad top crystal dome reflection
                drawOval(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.54f),
                            Color.White.copy(alpha = 0.14f),
                            Color.Transparent,
                        ),
                        startY = 4.dp.toPx(),
                        endY = h * 0.44f,
                    ),
                    topLeft = Offset(w * 0.14f, 4.dp.toPx()),
                    size = Size(w * 0.72f, h * 0.40f),
                )

                // Razor-sharp curved upper-left liquid glass highlight crescent
                drawArc(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.78f),
                            Color.White.copy(alpha = 0.08f),
                        ),
                        start = Offset(w * 0.18f, h * 0.10f),
                        end = Offset(w * 0.72f, h * 0.34f),
                    ),
                    startAngle = 202f,
                    sweepAngle = 72f,
                    useCenter = false,
                    topLeft = Offset(w * 0.10f, h * 0.09f),
                    size = Size(w * 0.80f, h * 0.80f),
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
                )

                // Luminous bottom internal caustic reflection
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            blob1Inner.copy(alpha = 0.30f),
                            Color.White.copy(alpha = 0.24f),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.5f, h * 0.87f),
                        radius = w * 0.34f,
                    ),
                    topLeft = Offset(w * 0.18f, h * 0.72f),
                    size = Size(w * 0.64f, h * 0.24f),
                )

                // Crisp inner Fresnel glass rim glow
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.38f),
                            Color.Transparent,
                            blob1Inner.copy(alpha = 0.32f),
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(w, h),
                    ),
                    radius = r - 2.dp.toPx(),
                    center = center,
                    style = Stroke(width = 2.6.dp.toPx()),
                )
            }

            // Foreground crisp icon + concise status label
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(horizontal = 8.dp),
            ) {
                if (isConnecting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(30.dp),
                        strokeWidth = 2.8.dp,
                        color = Color.White,
                    )
                } else {
                    Icon(
                        imageVector = when {
                            isConnected -> Icons.Filled.VerifiedUser
                            isPaused -> Icons.Filled.PlayArrow
                            else -> Icons.Filled.PowerSettingsNew
                        },
                        contentDescription = stringResource(R.string.cd_vpn_power),
                        tint = Color.White.copy(alpha = 0.96f),
                        modifier = Modifier.size(if (isPaused) 36.dp else 33.dp),
                    )
                }

                Text(
                    text = statusLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.94f),
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp,
                        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.58f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 4f,
                        ),
                    ),
                )
            }
        }

        // PASS 2 (IN FRONT OF PLANET): Front arc of thin white smoke trail + rocket passing in front
        Canvas(modifier = Modifier.fillMaxSize()) {
            val rx = 80.dp.toPx()
            val ry = 19.dp.toPx()
            val progress = lapProgress.value
            val twoPi = (2.0 * PI).toFloat()
            val rPhase = rocketRestPhase - progress * twoPi
            val dynamicTrailArc = if (progress > 0f && progress < 1f) {
                minOf(2.35f, progress * twoPi)
            } else {
                if (isConnecting) 0.36f else 1.85f
            }
            val padJitter = if (isConnecting && isResumed) sin(rocketFlickerState.value * 3f) * 0.9.dp.toPx() else 0f
            drawOrbitLayer(
                phase = rPhase,
                rx = rx,
                ry = ry,
                tiltDeg = orbitTiltDeg,
                isFrontPass = true,
                noseColor = noseAccent,
                flameOuter = flameOuterColor,
                orbitDirection = -1f,
                trailArc = dynamicTrailArc,
                trailAlpha = trailAlphaAnim.value,
                flameIntensity = flameAnim.value,
                flickerPhase = rocketFlickerState.value + progress * 14f,
                padJitterPx = padJitter,
            )
        }
    }
}

/**
 * Draws either the back pass (behind the glass planet) or the front pass (in front of it)
 * of the 90°-equatorial thin white smoke trail and the tilted 3D miniature rocket.
 */
private fun DrawScope.drawOrbitLayer(
    phase: Float,
    rx: Float,
    ry: Float,
    tiltDeg: Float,
    isFrontPass: Boolean,
    noseColor: Color,
    flameOuter: Color,
    orbitDirection: Float,
    trailArc: Float,
    trailAlpha: Float,
    flameIntensity: Float,
    flickerPhase: Float,
    padJitterPx: Float,
) {
    rotate(degrees = tiltDeg, pivot = center) {
        val cx = center.x
        val cy = center.y

        // 1. Subtle ultra-thin white orbital guide ring (gives crisp 90° Saturn-ring silhouette)
        val guideSteps = 64
        for (i in 0 until guideSteps) {
            val a0 = (i.toFloat() / guideSteps) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / guideSteps) * (2f * PI.toFloat())
            val midSin = sin((a0 + a1) * 0.5f)
            if (isFrontPass && midSin < 0f) continue
            if (!isFrontPass && midSin >= 0f) continue
            val guideAlpha = if (isFrontPass) 0.14f else 0.07f
            drawLine(
                color = Color.White.copy(alpha = guideAlpha),
                start = Offset(cx + rx * cos(a0), cy + ry * sin(a0)),
                end = Offset(cx + rx * cos(a1), cy + ry * sin(a1)),
                strokeWidth = (if (isFrontPass) 0.95f else 0.7f).dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        // 2. Dynamic tapering thin white smoke/contrail ribbon behind the rocket
        if (trailAlpha > 0.01f && trailArc > 0.02f) {
            val trailSegments = 34
            for (i in 0 until trailSegments) {
                val t0 = i.toFloat() / trailSegments        // 0 = oldest tail, 1 = right behind flame
                val t1 = (i + 1).toFloat() / trailSegments
                val a0 = phase - orbitDirection * trailArc * (1f - t0)
                val a1 = phase - orbitDirection * trailArc * (1f - t1)
                val midSin = sin((a0 + a1) * 0.5f)
                if (isFrontPass && midSin < 0f) continue
                if (!isFrontPass && midSin >= 0f) continue

                val depthScale = if (isFrontPass) 1f else 0.62f
                val alpha = (t1 * t1 * 0.80f) * depthScale * trailAlpha
                val strokeW = (0.55f + 2.45f * t1).dp.toPx() * (if (isFrontPass) 1f else 0.78f)
                drawLine(
                    color = Color.White.copy(alpha = alpha),
                    start = Offset(cx + rx * cos(a0), cy + ry * sin(a0)),
                    end = Offset(cx + rx * cos(a1), cy + ry * sin(a1)),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round,
                )
            }
        }

        // 3. Draw the 3D miniature rocket ONLY on its current depth pass (back vs front occlusion)
        val rocketSin = sin(phase)
        val isRocketInFront = rocketSin >= 0f
        if (isRocketInFront == isFrontPass) {
            val rocketX = cx + rx * cos(phase)
            val rocketY = cy + ry * rocketSin + padJitterPx
            val dx = -rx * rocketSin * orbitDirection
            val dy = ry * cos(phase) * orbitDirection
            val tangentDeg = atan2(dy, dx) * (180f / PI.toFloat())
            val depth = (rocketSin + 1f) * 0.5f // 0 = far back, 1 = closest front
            val perspectiveScale = 0.70f + 0.44f * depth
            val rocketAlpha = 0.66f + 0.34f * depth

            draw3dOrbitRocket(
                position = Offset(rocketX, rocketY),
                rotationDeg = tangentDeg,
                scale = perspectiveScale,
                alpha = rocketAlpha,
                noseColor = noseColor,
                flameOuter = flameOuter,
                flickerPhase = flickerPhase,
                flameIntensity = flameIntensity,
            )
        }
    }
}

/**
 * Draws a crisp 3D-shaded miniature rocket pointing along +X (so rotating by orbit tangent
 * banks it sideways at 90° smoothly around the planet).
 */
private fun DrawScope.draw3dOrbitRocket(
    position: Offset,
    rotationDeg: Float,
    scale: Float,
    alpha: Float,
    noseColor: Color,
    flameOuter: Color,
    flickerPhase: Float,
    flameIntensity: Float,
) {
    val bodyLen = 18.dp.toPx()
    val bodyHalfH = 4.0.dp.toPx()
    val noseLen = 7.5.dp.toPx()
    val flicker = 0.86f + 0.26f * sin(flickerPhase)
    val flameLen = (4.dp.toPx() + 11.dp.toPx() * flameIntensity) * flicker

    withTransform({
        translate(left = position.x, top = position.y)
        rotate(degrees = rotationDeg, pivot = Offset.Zero)
        scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
    }) {
        // Exhaust thruster flame glow (only visible while igniting, launching, or faint connected idle)
        if (flameIntensity > 0.02f) {
            val outerFlame = Path().apply {
                moveTo(-bodyLen * 0.52f, -bodyHalfH * 0.62f)
                quadraticTo(
                    -bodyLen * 0.52f - flameLen * 0.55f,
                    0f,
                    -bodyLen * 0.52f - flameLen,
                    0f,
                )
                quadraticTo(
                    -bodyLen * 0.52f - flameLen * 0.55f,
                    0f,
                    -bodyLen * 0.52f,
                    bodyHalfH * 0.62f,
                )
                close()
            }
            drawPath(
                path = outerFlame,
                color = flameOuter.copy(alpha = flameOuter.alpha * alpha * flameIntensity),
            )

            val innerFlame = Path().apply {
                moveTo(-bodyLen * 0.52f, -bodyHalfH * 0.34f)
                lineTo(-bodyLen * 0.52f - flameLen * 0.58f, 0f)
                lineTo(-bodyLen * 0.52f, bodyHalfH * 0.34f)
                close()
            }
            drawPath(
                path = innerFlame,
                color = Color.White.copy(alpha = 0.94f * alpha * flameIntensity),
            )
        }

        // Top & bottom swept fins (slightly darker for 3D depth)
        val topFin = Path().apply {
            moveTo(-bodyLen * 0.42f, -bodyHalfH * 0.78f)
            lineTo(-bodyLen * 0.58f, -bodyHalfH * 1.9f)
            lineTo(-bodyLen * 0.14f, -bodyHalfH * 0.85f)
            close()
        }
        val bottomFin = Path().apply {
            moveTo(-bodyLen * 0.42f, bodyHalfH * 0.78f)
            lineTo(-bodyLen * 0.58f, bodyHalfH * 1.9f)
            lineTo(-bodyLen * 0.14f, bodyHalfH * 0.85f)
            close()
        }
        drawPath(topFin, color = noseColor.copy(alpha = 0.92f * alpha))
        drawPath(bottomFin, color = noseColor.copy(alpha = 0.68f * alpha))

        // Engine nozzle cap
        drawRect(
            color = Color(0xFF475569).copy(alpha = alpha),
            topLeft = Offset(-bodyLen * 0.55f, -bodyHalfH * 0.55f),
            size = Size(3.2.dp.toPx(), bodyHalfH * 1.1f),
        )

        // 3D cylindrical fuselage (bright highlight top -> cool slate shadow bottom)
        val hullPath = Path().apply {
            moveTo(-bodyLen * 0.48f, -bodyHalfH * 0.86f)
            quadraticTo(0f, -bodyHalfH * 1.18f, bodyLen * 0.30f, -bodyHalfH * 0.82f)
            lineTo(bodyLen * 0.30f, bodyHalfH * 0.82f)
            quadraticTo(0f, bodyHalfH * 1.18f, -bodyLen * 0.48f, bodyHalfH * 0.86f)
            close()
        }
        drawPath(
            path = hullPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFFFFFF).copy(alpha = alpha),
                    Color(0xFFE2E8F0).copy(alpha = alpha),
                    Color(0xFF64748B).copy(alpha = alpha),
                ),
                startY = -bodyHalfH * 1.1f,
                endY = bodyHalfH * 1.1f,
            ),
        )

        // Pointed 3D nose cone
        val nosePath = Path().apply {
            moveTo(bodyLen * 0.28f, -bodyHalfH * 0.84f)
            quadraticTo(
                bodyLen * 0.30f + noseLen * 0.52f,
                -bodyHalfH * 0.46f,
                bodyLen * 0.30f + noseLen,
                0f,
            )
            quadraticTo(
                bodyLen * 0.30f + noseLen * 0.52f,
                bodyHalfH * 0.46f,
                bodyLen * 0.28f,
                bodyHalfH * 0.84f,
            )
            close()
        }
        drawPath(
            path = nosePath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.55f * alpha),
                    noseColor.copy(alpha = alpha),
                    Color(0xFF0F172A).copy(alpha = 0.35f * alpha),
                ),
                startY = -bodyHalfH,
                endY = bodyHalfH,
            ),
        )

        // Tiny glossy porthole window
        val windowCenter = Offset(bodyLen * 0.04f, -bodyHalfH * 0.06f)
        drawCircle(
            color = Color(0xFF0F172A).copy(alpha = 0.85f * alpha),
            radius = 2.0.dp.toPx(),
            center = windowCenter,
        )
        drawCircle(
            color = Color(0xFF38BDF8).copy(alpha = 0.85f * alpha),
            radius = 1.25.dp.toPx(),
            center = windowCenter,
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.9f * alpha),
            radius = 0.45.dp.toPx(),
            center = Offset(windowCenter.x - 0.35.dp.toPx(), windowCenter.y - 0.35.dp.toPx()),
        )
    }
}

/**
 * Clean divided server row inside the Unified Grouped Server List Card
 * (100% matched to `renderServersList` in HTML reference).
 */
@Composable
fun UnifiedServerRow(
    server: ServerNode,
    index: Int,
    isActive: Boolean,
    copy: GalaxyCopy,
    onSelect: () -> Unit,
    onPing: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GalaxyTheme.colors
    val rowBg = if (isActive) {
        GalaxyBlue.copy(alpha = if (colors.isDark) 0.11f else 0.07f)
    } else {
        Color.Transparent
    }

    val (healthLabel, healthColor) = when (server.health) {
        ServerHealth.ONLINE -> copy.healthOnline to colors.accentEmerald
        ServerHealth.SLOW -> copy.healthSlow to colors.accentAmber
        ServerHealth.CHECKING -> copy.healthChecking to colors.accentAmber
        ServerHealth.OFFLINE -> copy.healthOffline to colors.accentRose
        ServerHealth.UNKNOWN -> copy.healthNotChecked to colors.textSecondary
    }

    val pingColor = when {
        server.pingMs > 400 -> colors.accentAmber
        server.pingMs > 0 -> colors.accentEmerald
        else -> colors.textSecondary
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("server_card_$index")
            .background(rowBg)
            .clickable(onClick = onSelect)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Left radio / check circle indicator
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(if (isActive) GalaxyBlue else Color.Transparent)
                .border(
                    width = if (isActive) 0.dp else 1.2.dp,
                    color = if (isActive) Color.Transparent else colors.border,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (isActive) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = copy.healthActive,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp),
                )
            }
        }

        // Server Name + clean compact metadata row (Protocol · Health · Ping ms)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = server.name,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Bold,
                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
                ),
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                val metaStyle = TextStyle(
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
                )
                Text(
                    text = server.protocol.uppercase(),
                    color = colors.textPrimary.copy(alpha = 0.72f),
                    maxLines = 1,
                    style = metaStyle,
                )
                Text(
                    text = "·",
                    color = colors.textSecondary.copy(alpha = 0.45f),
                    style = metaStyle,
                )
                Text(
                    text = healthLabel,
                    color = healthColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = metaStyle,
                )
                if (server.pingMs > 0) {
                    val ageMs = if (server.pingTestedAt > 0L) {
                        (System.currentTimeMillis() - server.pingTestedAt).coerceAtLeast(0L)
                    } else {
                        0L
                    }
                    val isStale = server.pingTestedAt > 0L && ageMs >= com.example.viewmodel.GalaxyViewModel.PING_STALE_MS
                    val ageLabel = if (server.pingTestedAt > 0L) {
                        val diffSec = ageMs / 1000L
                        when {
                            diffSec < 60L -> copy.pingAgeNow
                            diffSec < 3600L -> "${diffSec / 60L}m"
                            diffSec < 86400L -> "${diffSec / 3600L}h"
                            else -> "${diffSec / 86400L}d"
                        }
                    } else {
                        ""
                    }
                    Text(
                        text = "·",
                        color = colors.textSecondary.copy(alpha = 0.45f),
                        style = metaStyle,
                    )
                    Text(
                        text = "${server.pingMs} ms",
                        color = if (isStale) pingColor.copy(alpha = 0.55f) else pingColor,
                        maxLines = 1,
                        style = metaStyle.copy(fontFamily = FiraCodeFontFamily),
                    )
                    if (ageLabel.isNotEmpty()) {
                        Text(
                            text = ageLabel,
                            color = colors.textSecondary.copy(alpha = if (isStale) 0.50f else 0.72f),
                            maxLines = 1,
                            style = metaStyle.copy(
                                fontFamily = FiraCodeFontFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                    }
                }
            }
        }

        // Right quick Ping bolt button (36dp)
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onPing)
                .testTag("ping_server_button_$index"),
            contentAlignment = Alignment.Center,
        ) {
            if (server.health == ServerHealth.CHECKING) {
                CircularProgressIndicator(
                    modifier = Modifier.size(15.dp),
                    strokeWidth = 2.dp,
                    color = GalaxyAmber,
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = stringResource(R.string.cd_ping_server),
                    tint = if (isActive) GalaxyBlue else colors.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/**
 * Sleek, compact text input avoiding Material 3's bulky 56dp OutlinedTextField minimum height.
 */
@Composable
fun GalaxyCompactTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    textStyle: TextStyle = MaterialTheme.typography.bodySmall,
    containerColor: Color = GalaxyTheme.colors.surfaceElevated,
    cornerRadius: Dp = 12.dp,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    isError: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val colors = GalaxyTheme.colors
    var focused by remember { mutableStateOf(false) }
    val borderColor = when {
        isError -> GalaxyRose
        focused -> GalaxyBlue.copy(alpha = 0.65f)
        else -> colors.border
    }
    val resolvedStyle = textStyle.copy(color = colors.textPrimary)

    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(if (focused) 1.3.dp else 1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (singleLine) 38.dp else 72.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = if (singleLine) 8.dp else 9.dp),
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            if (leadingIcon != null) {
                leadingIcon()
            }
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
            ) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        style = resolvedStyle.copy(color = colors.textSecondary.copy(alpha = 0.65f)),
                        maxLines = if (singleLine) 1 else maxLines,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = singleLine,
                    minLines = minLines,
                    maxLines = maxLines,
                    textStyle = resolvedStyle,
                    cursorBrush = SolidColor(GalaxyBlue),
                    keyboardOptions = keyboardOptions,
                    visualTransformation = visualTransformation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused },
                )
            }
        }
    }
}

/**
 * Sleek, compact toggle switch matching Tailwind blue-600 peer toggle in HTML reference.
 */
@Composable
fun GalaxyCompactSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GalaxyTheme.colors
    val trackColor by animateColorAsState(
        targetValue = if (checked) GalaxyBlueDeep else if (colors.isDark) Color(0xFF3F3F46) else Color(0xFFD6D3D1),
        animationSpec = tween(180),
        label = "switch_track",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 18.dp else 2.dp,
        animationSpec = tween(180),
        label = "switch_offset",
    )

    Box(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            )
            .padding(vertical = 6.dp, horizontal = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(38.dp)
                .height(21.dp)
                .clip(CircleShape)
                .background(trackColor),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(Color.White),
            )
        }
    }
}
