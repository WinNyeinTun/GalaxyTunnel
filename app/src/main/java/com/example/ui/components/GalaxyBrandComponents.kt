package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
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
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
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
import com.example.ui.theme.GalaxyTheme
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Observes app lifecycle resume state so decorative fluid animations pause when backgrounded
 * (zero idle GPU / battery drain).
 */
@Composable
fun rememberIsAppResumed(): Boolean {
    val lifecycleOwner = LocalLifecycleOwner.current
    var resumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> resumed = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> resumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return resumed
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
    val isResumed = rememberIsAppResumed()

    val shift = if (isResumed) {
        val infinite = rememberInfiniteTransition(label = "liquid_text_flow")
        val value by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "liquid_text_shift",
        )
        value
    } else {
        0.15f
    }

    val stops = remember(isDark) {
        if (isDark) {
            listOf(
                Color(0xFF38BDF8),
                Color(0xFF818CF8),
                Color(0xFFF472B6),
                Color(0xFFFB923C),
                Color(0xFF38BDF8),
            )
        } else {
            listOf(
                Color(0xFF0284C7),
                Color(0xFF4F46E5),
                Color(0xFFDB2777),
                Color(0xFFEA580C),
                Color(0xFF0284C7),
            )
        }
    }

    val spanPx = 560f
    val offsetPx = shift * spanPx
    val brush = Brush.linearGradient(
        colors = stops,
        start = Offset(offsetPx, 0f),
        end = Offset(offsetPx + spanPx, 72f),
        tileMode = TileMode.Repeated,
    )

    Text(
        text = text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = TextStyle(
            brush = brush,
            fontFamily = fontFamily,
            fontWeight = fontWeight,
            fontSize = fontSize,
            letterSpacing = letterSpacing,
        ),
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
    val isResumed = rememberIsAppResumed()
    val phase = if (isResumed) {
        val infinite = rememberInfiniteTransition(label = "badge_fluid")
        val value by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "badge_phase",
        )
        value
    } else {
        0.6f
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
        // Dark glass base + 3 swirling colored fluid blobs + glossy top dome reflection
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Deep dark glass radial base
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF1E293B), Color(0xFF090D18)),
                    center = Offset(w * 0.30f, h * 0.20f),
                    radius = w * 1.15f,
                ),
            )

            // Blob 1: Cyan -> Blue swirl
            val b1 = Offset(
                x = w * (0.28f + 0.26f * cos(phase)),
                y = h * (0.28f + 0.22f * sin(phase)),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xEE22D3EE), Color(0xAA3B82F6), Color.Transparent),
                    center = b1,
                    radius = w * 0.62f,
                ),
                center = b1,
                radius = w * 0.62f,
                blendMode = BlendMode.Screen,
            )

            // Blob 2: Rose -> Purple counter-swirl
            val b2 = Offset(
                x = w * (0.72f + 0.24f * cos(-phase * 0.85f + 1.2f)),
                y = h * (0.72f + 0.24f * sin(-phase * 0.85f + 1.2f)),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xEEF43F5E), Color(0xAAA855F7), Color.Transparent),
                    center = b2,
                    radius = w * 0.62f,
                ),
                center = b2,
                radius = w * 0.62f,
                blendMode = BlendMode.Screen,
            )

            // Blob 3: Amber -> Rose glow
            val b3 = Offset(
                x = w * (0.50f + 0.18f * sin(phase * 1.15f)),
                y = h * (0.48f + 0.22f * cos(phase * 1.15f)),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xA6FBBF24), Color(0x88FB7185), Color.Transparent),
                    center = b3,
                    radius = w * 0.48f,
                ),
                center = b3,
                radius = w * 0.48f,
                blendMode = BlendMode.Screen,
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
                        Color.White.copy(alpha = 0.48f),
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
) {
    val isResumed = rememberIsAppResumed()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = tween(140, easing = FastOutSlowInEasing),
        label = "orb_press_scale",
    )

    val isConnected = vpnState == VpnConnectionState.CONNECTED
    val isConnecting = vpnState == VpnConnectionState.CONNECTING

    // Smoothly transition fluid palette between states
    val blob1Inner by animateColorAsState(
        targetValue = when (vpnState) {
            VpnConnectionState.CONNECTED -> Color(0xFF34D399)
            VpnConnectionState.CONNECTING -> Color(0xFFFDE047)
            VpnConnectionState.DISCONNECTED -> Color(0xFF38BDF8)
        },
        animationSpec = tween(480),
        label = "blob1_inner",
    )
    val blob1Mid by animateColorAsState(
        targetValue = when (vpnState) {
            VpnConnectionState.CONNECTED -> Color(0xFF059669)
            VpnConnectionState.CONNECTING -> Color(0xFFF97316)
            VpnConnectionState.DISCONNECTED -> Color(0xFF2563EB)
        },
        animationSpec = tween(480),
        label = "blob1_mid",
    )

    val blob2Inner by animateColorAsState(
        targetValue = when (vpnState) {
            VpnConnectionState.CONNECTED -> Color(0xFF22D3EE)
            VpnConnectionState.CONNECTING -> Color(0xFFFB7185)
            VpnConnectionState.DISCONNECTED -> Color(0xFFF43F5E)
        },
        animationSpec = tween(480),
        label = "blob2_inner",
    )
    val blob2Mid by animateColorAsState(
        targetValue = when (vpnState) {
            VpnConnectionState.CONNECTED -> Color(0xFF0284C7)
            VpnConnectionState.CONNECTING -> Color(0xFFF59E0B)
            VpnConnectionState.DISCONNECTED -> Color(0xFF9333EA)
        },
        animationSpec = tween(480),
        label = "blob2_mid",
    )

    val blob3Inner by animateColorAsState(
        targetValue = when (vpnState) {
            VpnConnectionState.CONNECTED -> Color(0xFFA3E635)
            VpnConnectionState.CONNECTING -> Color(0xFF38BDF8)
            VpnConnectionState.DISCONNECTED -> Color(0xFF22D3EE)
        },
        animationSpec = tween(480),
        label = "blob3_inner",
    )
    val blob3Mid by animateColorAsState(
        targetValue = when (vpnState) {
            VpnConnectionState.CONNECTED -> Color(0xFF10B981)
            VpnConnectionState.CONNECTING -> Color(0xFFF59E0B)
            VpnConnectionState.DISCONNECTED -> Color(0xFF6366F1)
        },
        animationSpec = tween(480),
        label = "blob3_mid",
    )

    val rimColor by animateColorAsState(
        targetValue = when (vpnState) {
            VpnConnectionState.CONNECTED -> Color(0x9E34D399)
            VpnConnectionState.CONNECTING -> Color(0x8CFBBF24)
            VpnConnectionState.DISCONNECTED -> Color(0x47FFFFFF)
        },
        animationSpec = tween(400),
        label = "orb_rim",
    )

    val outerGlowColor by animateColorAsState(
        targetValue = when (vpnState) {
            VpnConnectionState.CONNECTED -> Color(0x6610B981)
            VpnConnectionState.CONNECTING -> Color(0x55F59E0B)
            VpnConnectionState.DISCONNECTED -> Color(0x3D38BDF8)
        },
        animationSpec = tween(400),
        label = "orb_glow",
    )

    val orbitDuration = when (vpnState) {
        VpnConnectionState.CONNECTING -> 3400
        VpnConnectionState.CONNECTED -> 5800
        VpnConnectionState.DISCONNECTED -> 7800
    }

    val orbitPhase = if (isResumed) {
        val infinite = rememberInfiniteTransition(label = "orb_fluid_orbit")
        val value by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = orbitDuration, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "orb_orbit_phase",
        )
        value
    } else {
        0.5f
    }

    Box(
        modifier = modifier.size(144.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Ambient radial aura behind orb
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(outerGlowColor, Color.Transparent),
                    center = center,
                    radius = size.minDimension * 0.52f,
                ),
                center = center,
                radius = size.minDimension * 0.52f,
            )
        }

        // Expanding emerald pulse ring when connected
        if (isConnected && isResumed) {
            val pulseInfinite = rememberInfiniteTransition(label = "orb_connected_pulse")
            val pulseScale by pulseInfinite.animateFloat(
                initialValue = 0.90f,
                targetValue = 1.38f,
                animationSpec = infiniteRepeatable(
                    animation = tween(2000, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "orb_pulse_scale",
            )
            val pulseAlpha by pulseInfinite.animateFloat(
                initialValue = 0.55f,
                targetValue = 0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(2000, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "orb_pulse_alpha",
            )
            Box(
                modifier = Modifier
                    .size(112.dp)
                    .scale(pulseScale)
                    .alpha(pulseAlpha)
                    .clip(CircleShape)
                    .background(GalaxyEmeraldLight.copy(alpha = 0.24f)),
            )
        }

        // Main 112dp Crystal Glass Sphere Button
        Box(
            modifier = Modifier
                .size(112.dp)
                .scale(pressScale)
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
            // Swirling colored fluid layers + crystal dome specular highlights
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val r = size.minDimension / 2f

                // Deep cosmic glass dome base
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xE01C263E), Color(0xF5080C18)),
                        center = Offset(w * 0.35f, h * 0.22f),
                        radius = w * 0.95f,
                    ),
                    radius = r,
                    center = center,
                )

                val blobAlpha = if (isConnected || isConnecting) 0.92f else 0.78f

                // Swirling Fluid Blob 1
                val c1 = Offset(
                    x = w * (0.34f + 0.28f * cos(orbitPhase)),
                    y = h * (0.34f + 0.24f * sin(orbitPhase)),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            blob1Inner.copy(alpha = blobAlpha),
                            blob1Mid.copy(alpha = blobAlpha * 0.72f),
                            Color.Transparent,
                        ),
                        center = c1,
                        radius = w * 0.56f,
                    ),
                    center = c1,
                    radius = w * 0.56f,
                    blendMode = BlendMode.Screen,
                )

                // Swirling Fluid Blob 2 (counter-orbit)
                val c2 = Offset(
                    x = w * (0.68f + 0.26f * cos(-orbitPhase * 0.88f + 1.1f)),
                    y = h * (0.66f + 0.26f * sin(-orbitPhase * 0.88f + 1.1f)),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            blob2Inner.copy(alpha = blobAlpha * 0.96f),
                            blob2Mid.copy(alpha = blobAlpha * 0.68f),
                            Color.Transparent,
                        ),
                        center = c2,
                        radius = w * 0.54f,
                    ),
                    center = c2,
                    radius = w * 0.54f,
                    blendMode = BlendMode.Screen,
                )

                // Swirling Fluid Blob 3 (center pulse drift)
                val c3 = Offset(
                    x = w * (0.50f + 0.16f * sin(orbitPhase * 1.2f)),
                    y = h * (0.50f + 0.20f * cos(orbitPhase * 1.2f)),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            blob3Inner.copy(alpha = blobAlpha * 0.75f),
                            blob3Mid.copy(alpha = blobAlpha * 0.55f),
                            Color.Transparent,
                        ),
                        center = c3,
                        radius = w * 0.44f,
                    ),
                    center = c3,
                    radius = w * 0.44f,
                    blendMode = BlendMode.Screen,
                )

                // Top glossy crystal dome specular reflection (::after)
                drawOval(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.52f),
                            Color.White.copy(alpha = 0.12f),
                            Color.Transparent,
                        ),
                        startY = 4.dp.toPx(),
                        endY = h * 0.46f,
                    ),
                    topLeft = Offset(w * 0.16f, 4.dp.toPx()),
                    size = Size(w * 0.68f, h * 0.40f),
                )

                // Subtle bottom caustic light inside glass sphere (::before)
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.26f),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.5f, h * 0.86f),
                        radius = w * 0.30f,
                    ),
                    topLeft = Offset(w * 0.22f, h * 0.74f),
                    size = Size(w * 0.56f, h * 0.22f),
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
                        imageVector = if (isConnected) Icons.Filled.VerifiedUser else Icons.Filled.PowerSettingsNew,
                        contentDescription = stringResource(R.string.cd_vpn_power),
                        tint = Color.White.copy(alpha = 0.94f),
                        modifier = Modifier.size(32.dp),
                    )
                }

                Text(
                    text = statusLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    style = TextStyle(
                        color = Color.White.copy(alpha = 0.90f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.9.sp,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.55f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 4f,
                        ),
                    ),
                )
            }
        }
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
            .testTag("server_card_$index")
            .background(rowBg)
            .clickable(onClick = onSelect)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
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

        // Server Name + clean single metadata row (Protocol · Health · Ping ms)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = server.name,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = server.protocol.uppercase(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary.copy(alpha = 0.72f),
                    maxLines = 1,
                )
                Text(
                    text = "·",
                    fontSize = 11.sp,
                    color = colors.textSecondary.copy(alpha = 0.45f),
                )
                Text(
                    text = healthLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = healthColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (server.pingMs > 0) {
                    Text(
                        text = "·",
                        fontSize = 11.sp,
                        color = colors.textSecondary.copy(alpha = 0.45f),
                    )
                    Text(
                        text = "${server.pingMs} ms",
                        fontFamily = FiraCodeFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = pingColor,
                        maxLines = 1,
                    )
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
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val colors = GalaxyTheme.colors
    var focused by remember { mutableStateOf(false) }
    val borderColor = if (focused) GalaxyBlue.copy(alpha = 0.65f) else colors.border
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
