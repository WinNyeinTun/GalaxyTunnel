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
 * Clean, single-accent Server Card designed for Slate/Charcoal Dark & Crisp Light themes.
 * Uses calm surface elevation + subtle soft cyan highlight only for the selected server,
 * replacing rainbow borders and cluttered multi-badge rows.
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
    val shape = RoundedCornerShape(12.dp)

    val cardBg = if (isActive) {
        if (colors.isDark) colors.surfaceElevated else colors.accentSky.copy(alpha = 0.08f)
    } else {
        colors.bgSecondary
    }
    val cardBorderColor = if (isActive) {
        colors.accentSky.copy(alpha = if (colors.isDark) 0.58f else 0.70f)
    } else {
        colors.border
    }

    val statusDotColor = when (server.health) {
        ServerHealth.ONLINE -> colors.accentEmerald
        ServerHealth.SLOW, ServerHealth.CHECKING -> colors.accentAmber
        ServerHealth.OFFLINE -> colors.accentRose
        ServerHealth.UNKNOWN -> colors.textSecondary.copy(alpha = 0.55f)
    }
    val pingColor = when {
        server.health == ServerHealth.OFFLINE -> colors.accentRose
        server.pingMs in 1..180 -> colors.accentEmerald
        server.pingMs in 181..360 -> colors.accentAmber
        server.pingMs > 360 -> colors.accentRose
        else -> colors.textSecondary
    }

    Surface(
        shape = shape,
        color = cardBg,
        border = BorderStroke(if (isActive) 1.2.dp else 1.dp, cardBorderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("server_card_$index")
            .clip(shape)
            .clickable(onClick = onSelect),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Left active bar (subtle cyan accent only when selected)
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(26.dp)
                    .clip(CircleShape)
                    .background(if (isActive) colors.accentSky else Color.Transparent),
            )

            // Compact online/health dot
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(statusDotColor),
            )

            // Server Name + subtle single protocol/location subtitle
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = server.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (isActive) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = copy.healthActive,
                            tint = colors.accentSky,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }

                val metaText = buildString {
                    append(server.protocol.uppercase())
                    if (server.location.isNotBlank()) {
                        append(" · ")
                        append(server.location)
                    }
                }
                Text(
                    text = metaText,
                    color = colors.textSecondary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Ping readout + quick ping button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val pingLabel = when {
                    server.health == ServerHealth.CHECKING -> "..."
                    server.pingMs > 0 -> "${server.pingMs} ms"
                    server.health == ServerHealth.OFFLINE -> copy.healthOffline
                    else -> "--"
                }
                Text(
                    text = pingLabel,
                    color = pingColor,
                    fontFamily = FiraCodeFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )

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
                            tint = if (isActive) colors.accentSky else colors.textSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

