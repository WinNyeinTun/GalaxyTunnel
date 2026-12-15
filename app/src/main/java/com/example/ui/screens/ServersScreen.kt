package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.i18n.GalaxyCopy
import com.example.model.ServerNode
import com.example.model.UpdateTone
import com.example.model.VpnConnectionState
import com.example.ui.components.GalaxyCompactTextField
import com.example.ui.components.NeonServerCard
import com.example.ui.theme.GalaxyBlue
import com.example.ui.theme.GalaxyBlueDeep
import com.example.ui.theme.GalaxyTheme
import com.example.viewmodel.GalaxyUiState

@Composable
fun ServersScreen(
    state: GalaxyUiState,
    copy: GalaxyCopy,
    onPowerClick: () -> Unit,
    onDismissVpnError: () -> Unit,
    onManualUpdate: () -> Unit,
    onRetryInternet: () -> Unit,
    onToggleServerList: () -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectServer: (ServerNode) -> Unit,
    onPingServer: (ServerNode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GalaxyTheme.colors
    val filtered = state.filteredServers

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("servers_screen_list"),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        // Offline banner
        if (!state.isOnline) {
            item(key = "offline_banner") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.accentOrange.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, colors.accentOrange.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WifiOff,
                            contentDescription = null,
                            tint = colors.accentOrange,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = copy.offlineBanner,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = onRetryInternet,
                            modifier = Modifier.testTag("offline_retry_button"),
                        ) {
                            Text(
                                text = copy.retryBtn,
                                color = colors.accentBlue,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp,
                            )
                        }
                    }
                }
            }
        }

        // VPN Connection HUD Card
        item(key = "vpn_hud") {
            VpnConnectionHudCard(
                state = state,
                copy = copy,
                onPowerClick = onPowerClick,
            )
        }

        // Live VPN error banner (shown only when a real connection/config/permission error occurs)
        item(key = "vpn_error_banner") {
            val errorMsg = state.vpnErrorMessage
            AnimatedVisibility(
                visible = !errorMsg.isNullOrBlank(),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.accentRose.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, colors.accentRose.copy(alpha = 0.32f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = colors.accentRose,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = errorMsg.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onDismissVpnError,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("dismiss_vpn_error_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.cd_close_menu),
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        // Manual Server Update Card
        item(key = "server_update_card") {
            ManualServerUpdateCard(
                state = state,
                copy = copy,
                onManualUpdate = onManualUpdate,
            )
        }

        // Collapsible Server List Header
        item(key = "server_list_toggle") {
            val chevronRotation by animateFloatAsState(
                targetValue = if (state.isServerListExpanded) 180f else 0f,
                animationSpec = tween(220),
                label = "chevron_rotate",
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.bgSecondary,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("server_list_toggle_card")
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggleServerList),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                            contentDescription = null,
                            tint = colors.accentBlue,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = copy.serverListLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                        )
                        Surface(
                            shape = CircleShape,
                            color = colors.accentBlue.copy(alpha = 0.12f),
                        ) {
                            Text(
                                text = "${state.servers.size} ${copy.nodesCountSuffix}",
                                color = colors.accentBlue,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.5.dp),
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Filled.ExpandMore,
                        contentDescription = stringResource(R.string.cd_toggle_server_list),
                        tint = colors.textSecondary,
                        modifier = Modifier
                            .size(18.dp)
                            .rotate(chevronRotation),
                    )
                }
            }
        }

        // Search & Refresh controls + Neon Server Cards
        if (state.isServerListExpanded) {
            item(key = "server_search_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GalaxyCompactTextField(
                        value = state.serverSearchQuery,
                        onValueChange = onSearchChange,
                        placeholder = copy.searchServersPlaceholder,
                        containerColor = colors.bgSecondary,
                        cornerRadius = 11.dp,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("server_search_input"),
                    )

                    Surface(
                        shape = RoundedCornerShape(11.dp),
                        color = colors.surfaceElevated,
                        border = BorderStroke(1.dp, colors.border),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .clickable(enabled = !state.isUpdatingServers, onClick = onManualUpdate)
                                .testTag("server_refresh_icon_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (state.isUpdatingServers) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.accentBlue,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = stringResource(R.string.cd_refresh_servers),
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item(key = "servers_empty") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.bgSecondary,
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = copy.noServersEmpty,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp, horizontal = 16.dp),
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = filtered,
                    key = { _, item -> item.id },
                ) { idx, server ->
                    val isActive = state.activeServer?.id == server.id
                    NeonServerCard(
                        server = server,
                        index = idx,
                        isActive = isActive,
                        copy = copy,
                        onSelect = { onSelectServer(server) },
                        onPing = { onPingServer(server) },
                    )
                }
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun VpnConnectionHudCard(
    state: GalaxyUiState,
    copy: GalaxyCopy,
    onPowerClick: () -> Unit,
) {
    val colors = GalaxyTheme.colors
    val isConnected = state.vpnState == VpnConnectionState.CONNECTED
    val isConnecting = state.vpnState == VpnConnectionState.CONNECTING

    val ringBorderColor = when (state.vpnState) {
        VpnConnectionState.CONNECTED -> colors.accentEmerald
        VpnConnectionState.CONNECTING -> colors.accentAmber
        VpnConnectionState.DISCONNECTED -> if (colors.isDark) Color(0xFF3F3F3B) else Color(0xFF94A3B8)
    }
    val statusColor = when (state.vpnState) {
        VpnConnectionState.CONNECTED -> colors.accentEmerald
        VpnConnectionState.CONNECTING -> colors.accentAmber
        VpnConnectionState.DISCONNECTED -> if (colors.isDark) colors.textSecondary else Color(0xFF334155)
    }
    val statusLabel = when (state.vpnState) {
        VpnConnectionState.CONNECTED -> copy.statusConnected
        VpnConnectionState.CONNECTING -> copy.statusConnecting
        VpnConnectionState.DISCONNECTED -> copy.statusOffline
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.bgSecondary,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = if (colors.isDark) 0.dp else 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = copy.vpnConnectionTitle,
                color = colors.textSecondary,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.4.sp,
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Power Button + Pulse Ring (animation only runs while connected)
            Box(
                modifier = Modifier.size(108.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (isConnected) {
                    ConnectedPulseRing(color = colors.accentEmerald)
                }

                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .testTag("vpn_power_button")
                        .clip(CircleShape)
                        .background(
                            if (isConnected) {
                                colors.accentEmerald.copy(alpha = 0.08f)
                            } else {
                                colors.surfaceElevated
                            }
                        )
                        .border(width = 3.5.dp, color = ringBorderColor, shape = CircleShape)
                        .clickable(onClick = onPowerClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        if (isConnecting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.4.dp,
                                color = colors.accentAmber,
                            )
                        } else {
                            Icon(
                                imageVector = if (isConnected) Icons.Filled.Shield else Icons.Filled.PowerSettingsNew,
                                contentDescription = stringResource(R.string.cd_vpn_power),
                                tint = statusColor,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = statusLabel,
                            color = statusColor,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = colors.border)
            Spacer(modifier = Modifier.height(9.dp))

            Text(
                text = copy.selectedServer,
                color = colors.textSecondary,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.1.sp,
            )
            Spacer(modifier = Modifier.height(2.dp))

            val active = state.activeServer
            Text(
                text = active?.name ?: copy.noServerSelected,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = if (active != null) {
                    buildString {
                        append("${active.location} · ${active.protocol}")
                        if (active.pingMs > 0) append(" · ${active.pingMs} ms")
                    }
                } else {
                    copy.tapUpdateToFetch
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = colors.border)
            Spacer(modifier = Modifier.height(9.dp))

            // Live Telemetry Strip: Duration | ⬇ DOWN | ⬆ UP
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vpn_telemetry_bar"),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TelemetryMetricColumn(
                    label = copy.duration,
                    value = state.sessionDuration,
                    labelColor = colors.textSecondary,
                    modifier = Modifier.weight(1f),
                )
                TelemetryMetricColumn(
                    label = copy.downLinkLabel,
                    value = state.downSpeed,
                    labelColor = colors.accentEmerald,
                    modifier = Modifier.weight(1f),
                )
                TelemetryMetricColumn(
                    label = copy.upLinkLabel,
                    value = state.upSpeed,
                    labelColor = colors.accentBlue,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ConnectedPulseRing(color: Color) {
    val infinite = rememberInfiniteTransition(label = "hud_pulse")
    val pulseScale by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.32f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse_scale",
    )
    val pulseAlpha by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse_alpha",
    )
    Box(
        modifier = Modifier
            .size(88.dp)
            .scale(pulseScale)
            .alpha(pulseAlpha)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.25f)),
    )
}

@Composable
private fun TelemetryMetricColumn(
    label: String,
    value: String,
    labelColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = GalaxyTheme.colors
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = label,
            color = labelColor,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.7.sp,
            maxLines = 1,
        )
        Text(
            text = value,
            color = colors.textPrimary,
            fontFamily = com.example.ui.theme.FiraCodeFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun ManualServerUpdateCard(
    state: GalaxyUiState,
    copy: GalaxyCopy,
    onManualUpdate: () -> Unit,
) {
    val colors = GalaxyTheme.colors
    val statusToneColor = when (state.serverUpdateTone) {
        UpdateTone.SUCCESS -> colors.accentEmerald
        UpdateTone.ERROR -> colors.accentRose
        UpdateTone.NORMAL -> colors.textSecondary
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.bgSecondary,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.accentBlue.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.CloudDownload,
                    contentDescription = null,
                    tint = colors.accentBlue,
                    modifier = Modifier.size(17.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = copy.serverUpdateTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary,
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = state.serverUpdateStatus ?: copy.serverUpdateDefaultStatus,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = statusToneColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Surface(
                shape = RoundedCornerShape(9.dp),
                color = if (state.isUpdatingServers) GalaxyBlueDeep.copy(alpha = 0.7f) else GalaxyBlueDeep,
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .clickable(enabled = !state.isUpdatingServers, onClick = onManualUpdate)
                    .testTag("manual_server_update_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (state.isUpdatingServers) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 1.8.dp,
                            color = Color.White,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                    Text(
                        text = if (state.isUpdatingServers) copy.updatingBtn else copy.updateBtn,
                        color = Color.White,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
