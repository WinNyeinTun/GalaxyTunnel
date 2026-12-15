package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.i18n.GalaxyCopy
import com.example.model.ServerHealth
import com.example.model.ServerNode
import com.example.ui.theme.FiraCodeFontFamily
import com.example.ui.theme.GalaxyBlueDeep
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
    containerSize: Dp = 32.dp,
    iconSize: Dp = 28.dp,
    cornerRadius: Dp = 9.dp,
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
    cornerRadius: Dp = 10.dp,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val colors = GalaxyTheme.colors
    var focused by remember { mutableStateOf(false) }
    val borderColor = if (focused) colors.accentBlue else colors.border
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
                    cursorBrush = SolidColor(colors.accentBlue),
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
 * Sleek, compact toggle switch sized harmoniously for dense mobile settings cards.
 */
@Composable
fun GalaxyCompactSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GalaxyTheme.colors
    val trackColor by animateColorAsState(
        targetValue = if (checked) GalaxyBlueDeep else colors.surfaceElevated,
        animationSpec = tween(180),
        label = "switch_track",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) GalaxyBlueDeep else colors.border,
        animationSpec = tween(180),
        label = "switch_border",
    )
    val thumbColor by animateColorAsState(
        targetValue = when {
            checked -> Color.White
            colors.isDark -> Color(0xFFA8A29E)
            else -> Color(0xFF475569)
        },
        animationSpec = tween(180),
        label = "switch_thumb",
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
                .background(trackColor)
                .border(1.dp, borderColor, CircleShape),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(thumbColor),
            )
        }
    }
}

fun paletteForServer(server: ServerNode, fallbackIndex: Int, isDark: Boolean): NeonPalette {
    val palettes = if (isDark) GalaxyNeonPalettes else GalaxyLightNeonPalettes
    val seed = server.id.ifBlank { server.config.ifBlank { fallbackIndex.toString() } }
    val idx = abs(seed.hashCode()) % palettes.size
    return palettes[idx]
}

/**
 * Low-power Neon Edge-Glow Server Card using a crisp static gradient rim (zero idle 60fps GPU drain).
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

    val outerShape = RoundedCornerShape(12.dp)
    val innerShape = RoundedCornerShape(10.5.dp)
    val borderBrush = remember(palette, isActive, colors.isDark) {
        val primaryAlpha = when {
            isActive && colors.isDark -> 0.85f
            isActive && !colors.isDark -> 0.90f
            colors.isDark -> 0.36f
            else -> 0.48f
        }
        val midAlpha = when {
            isActive && colors.isDark -> 0.30f
            isActive && !colors.isDark -> 0.42f
            colors.isDark -> 0.14f
            else -> 0.22f
        }
        val secondaryAlpha = when {
            isActive && colors.isDark -> 0.95f
            isActive && !colors.isDark -> 0.95f
            colors.isDark -> 0.42f
            else -> 0.56f
        }
        Brush.linearGradient(
            colors = listOf(
                palette.glowPrimary.copy(alpha = primaryAlpha),
                palette.glowPrimary.copy(alpha = midAlpha),
                palette.glowSecondary.copy(alpha = secondaryAlpha),
            ),
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("server_card_$index")
            .clip(outerShape)
            .background(borderBrush)
            .padding(if (isActive) 1.7.dp else 1.2.dp)
            .clip(innerShape)
            .background(colors.bgSecondary)
            .clickable(onClick = onSelect),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = palette.badgeBg,
                        border = BorderStroke(1.dp, palette.badgeBorder),
                    ) {
                        Text(
                            text = server.protocol.uppercase(),
                            color = palette.accent,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
                        )
                    }

                    if (server.pingMs > 0) {
                        Text(
                            text = "${server.pingMs}ms",
                            color = colors.accentEmerald,
                            fontFamily = FiraCodeFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    ServerHealthBadge(health = server.health, copy = copy)

                    Spacer(modifier = Modifier.weight(1f))

                    if (isActive) {
                        Surface(
                            shape = CircleShape,
                            color = colors.accentEmerald.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, colors.accentEmerald.copy(alpha = 0.35f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = colors.accentEmerald,
                                    modifier = Modifier.size(9.dp),
                                )
                                Text(
                                    text = copy.healthActive,
                                    color = colors.accentEmerald,
                                    fontSize = 8.sp,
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

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onPing)
                    .testTag("ping_server_button_$index"),
                contentAlignment = Alignment.Center,
            ) {
                if (server.health == ServerHealth.CHECKING) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 1.8.dp,
                        color = colors.accentAmber,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = stringResource(R.string.cd_ping_server),
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp),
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
        shape = RoundedCornerShape(5.dp),
        color = tint.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.24f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.5.dp, vertical = 1.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        ) {
            when (health) {
                ServerHealth.CHECKING -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(8.dp),
                        strokeWidth = 1.5.dp,
                        color = tint,
                    )
                }
                ServerHealth.ONLINE -> Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(9.dp),
                )
                ServerHealth.SLOW -> Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(9.dp),
                )
                ServerHealth.OFFLINE -> Icon(
                    imageVector = Icons.Filled.Cancel,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(9.dp),
                )
                ServerHealth.UNKNOWN -> Icon(
                    imageVector = Icons.Filled.HelpOutline,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(9.dp),
                )
            }
            Text(
                text = label,
                color = tint,
                fontSize = 8.sp,
                fontWeight = FontWeight.Black,
            )
        }
    }
}
