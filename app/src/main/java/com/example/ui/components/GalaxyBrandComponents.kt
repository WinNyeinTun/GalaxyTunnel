package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.i18n.GalaxyCopy
import com.example.model.ServerHealth
import com.example.model.ServerNode
import com.example.ui.theme.FiraCodeFontFamily
import com.example.ui.theme.GalaxyCyan
import com.example.ui.theme.GalaxyLightNeonPalettes
import com.example.ui.theme.GalaxyNeonPalettes
import com.example.ui.theme.GalaxyTheme
import com.example.ui.theme.NeonPalette
import kotlin.math.abs

/**
 * Galaxy Tunnel exact GT concentric cyan rings brand badge (used in header, sidebar, and about).
 */
@Composable
fun GalaxyRocketBadge(
    modifier: Modifier = Modifier,
    containerSize: Dp = 36.dp,
    iconSize: Dp = 30.dp,
    cornerRadius: Dp = 11.dp,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(containerSize)
            .clip(shape)
            .background(Color.Black)
            .border(
                width = 1.dp,
                color = GalaxyCyan.copy(alpha = 0.40f),
                shape = shape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_galaxy_tunnel_logo),
            contentDescription = stringResource(R.string.cd_brand_logo),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(iconSize)
                .clip(CircleShape),
        )
    }
}

fun paletteForServer(server: ServerNode, fallbackIndex: Int, isDark: Boolean): NeonPalette {
    val palettes = if (isDark) GalaxyNeonPalettes else GalaxyLightNeonPalettes
    val seed = server.id.ifBlank { server.config.ifBlank { fallbackIndex.toString() } }
    val idx = abs(seed.hashCode()) % palettes.size
    return palettes[idx]
}

/**
 * Animated Neon Edge-Glow Server Card faithfully replicating the rotating conic beam from the HTML design.
 */
@Composable
fun NeonServerCard(
    server: ServerNode,
    index: Int,
    isActive: Boolean,
    copy: GalaxyCopy,
    onSelect: () -> Unit,
    onPing: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GalaxyTheme.colors
    val palette = paletteForServer(server, index, colors.isDark)
    val infiniteTransition = rememberInfiniteTransition(label = "edge_beam_$index")
    val beamAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isActive) 5200 else 7200,
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "beam_angle_$index",
    )

    val outerShape = RoundedCornerShape(14.dp)
    val innerShape = RoundedCornerShape(12.dp)
    val baseBorderAlpha = when {
        isActive && colors.isDark -> 0.28f
        isActive && !colors.isDark -> 0.42f
        colors.isDark -> 0.14f
        else -> 0.26f
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("server_card_$index")
            .clip(outerShape)
            .drawBehind {
                // Base subtle border glow
                drawRoundRect(
                    color = palette.glowPrimary.copy(alpha = baseBorderAlpha),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                )
                // Rotating neon edge sweep
                rotate(degrees = beamAngle) {
                    val sweep = Brush.sweepGradient(
                        0.00f to Color.Transparent,
                        0.64f to Color.Transparent,
                        0.76f to palette.glowPrimary.copy(alpha = if (isActive) 0.80f else 0.52f),
                        0.89f to palette.glowSecondary.copy(alpha = if (isActive) 0.96f else 0.78f),
                        1.00f to Color.Transparent,
                    )
                    drawRect(
                        brush = sweep,
                        topLeft = Offset(-size.maxDimension, -size.maxDimension),
                        size = Size(size.maxDimension * 3f, size.maxDimension * 3f),
                    )
                }
            }
            .padding(2.dp)
            .clip(innerShape)
            .background(colors.bgSecondary)
            .clickable(onClick = onSelect),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    // Protocol pill
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = palette.badgeBg,
                        border = BorderStroke(1.dp, palette.badgeBorder),
                    ) {
                        Text(
                            text = server.protocol.uppercase(),
                            color = palette.accent,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }

                    // Ping ms
                    if (server.pingMs > 0) {
                        Text(
                            text = "${server.pingMs}ms",
                            color = colors.accentEmerald,
                            fontFamily = FiraCodeFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    // Health pill
                    ServerHealthBadge(health = server.health, copy = copy)

                    Spacer(modifier = Modifier.weight(1f))

                    if (isActive) {
                        Surface(
                            shape = CircleShape,
                            color = colors.accentEmerald.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, colors.accentEmerald.copy(alpha = 0.35f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = colors.accentEmerald,
                                    modifier = Modifier.size(10.dp),
                                )
                                Text(
                                    text = copy.healthActive,
                                    color = colors.accentEmerald,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                        }
                    }
                }

                Text(
                    text = server.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(
                onClick = onPing,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("ping_server_button_$index"),
            ) {
                if (server.health == ServerHealth.CHECKING) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = colors.accentAmber,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = stringResource(R.string.cd_ping_server),
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ServerHealthBadge(
    health: ServerHealth,
    copy: GalaxyCopy,
) {
    val colors = GalaxyTheme.colors
    val (tint, label) = when (health) {
        ServerHealth.CHECKING -> colors.accentAmber to copy.healthChecking
        ServerHealth.ONLINE -> colors.accentEmerald to copy.healthOnline
        ServerHealth.SLOW -> colors.accentAmber to copy.healthSlow
        ServerHealth.OFFLINE -> colors.accentRose to copy.healthOffline
        ServerHealth.UNKNOWN -> colors.textSecondary to copy.healthNotChecked
    }

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = tint.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.24f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            when (health) {
                ServerHealth.CHECKING -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(9.dp),
                        strokeWidth = 1.5.dp,
                        color = tint,
                    )
                }
                ServerHealth.ONLINE -> Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(10.dp),
                )
                ServerHealth.SLOW -> Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(10.dp),
                )
                ServerHealth.OFFLINE -> Icon(
                    imageVector = Icons.Filled.Cancel,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(10.dp),
                )
                ServerHealth.UNKNOWN -> Icon(
                    imageVector = Icons.Filled.HelpOutline,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(10.dp),
                )
            }
            Text(
                text = label,
                color = tint,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Black,
            )
        }
    }
}
