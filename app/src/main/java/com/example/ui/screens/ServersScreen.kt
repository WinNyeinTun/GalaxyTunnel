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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.model.VpnConnectionState
import com.example.ui.components.GalaxyCompactTextField
import com.example.ui.components.NeonServerCard
import com.example.ui.theme.FiraCodeFontFamily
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
    var showSearchBar by remember { mutableStateOf(false) }
    val searchVisible = showSearchBar || state.serverSearchQuery.isNotEmpty()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("servers_screen_list"),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Offline banner (shown only when offline)
        if (!state.isOnline) {
            item(key = "offline_banner") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.accentOrange.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, colors.accentOrange.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WifiOff,
                            contentDescription = null,
                            tint = colors.accentOrange,
                            modifier = Modifier.size(17.dp),
                        )
                        Text(
                            text = copy.offlineBanner,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = onRetryInternet,
                            modifier = Modifier.testTag("offline_retry_button"),
                        ) {
                            Text(
                                text = copy.retryBtn,
                                color = colors.accentSky,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                            )
                        }
                    }
                }
            }
        }

        // Section 1: Clean VPN Connection HUD Card
        item(key = "vpn_hud") {
            VpnConnectionHudCard(
                state = state,
                copy = copy,
                onPowerClick = onPowerClick,
            )
        }

        // Live VPN error banner (only shown when a real error occurs)
        item(key = "vpn_error_banner") {
            val errorMsg = state.vpnErrorMessage
            AnimatedVisibility(
                visible = !errorMsg.isNullOrBlank(),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.accentRose.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, colors.accentRose.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = colors.accentRose,
                            modifier = Modifier.size(17.dp),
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

        // Section 2: Merged Single-Row Server Quick Header (Count + Search Toggle + Refresh + Expand)
        item(key = "server_quick_header") {
            ServerQuickHeaderRow(
                serverCount = state.servers.size,
                isExpanded = state.isServerListExpanded,
                isUpdating = state.isUpdatingServers,
                searchActive = searchVisible,
                copy = copy,
                onToggleExpand = onToggleServerList,
                onToggleSearch = {
                    if (searchVisible) {
                        showSearchBar = false
                        if (state.serverSearchQuery.isNotEmpty()) onSearchChange("")
                    } else {
                        if (!state.isServerListExpanded) onToggleServerList()
                        showSearchBar = true
                    }
                },
                onManualUpdate = onManualUpdate,
            )
        }

        // Section 3: Collapsible Search + Calm Single-Accent Server List
        if (state.isServerListExpanded) {
            item(key = "server_search_collapsible") {
                AnimatedVisibility(
                    visible = searchVisible,
                    enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                    exit = fadeOut(tween(140)) + shrinkVertically(tween(180)),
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
                            .fillMaxWidth()
                            .testTag("server_search_input"),
                    )
                }
            }

            if (filtered.isEmpty()) {
                item(key = "servers_empty") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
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
                                .padding(vertical = 26.dp, horizontal = 16.dp),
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
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun ServerQuickHeaderRow(
    serverCount: Int,
    isExpanded: Boolean,
    isUpdating: Boolean,
    searchActive: Boolean,
    copy: GalaxyCopy,
    onToggleExpand: () -> Unit,
    onToggleSearch: () -> Unit,
    onManualUpdate: () -> Unit,
) {
    val colors = GalaxyTheme.colors
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(220),
        label = "chevron_rotate",
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.bgSecondary,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("server_list_toggle_card"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Left: Clean "Servers (N)" label — taps toggle expand/collapse
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onToggleExpand)
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Dns,
                    contentDescription = null,
                    tint = colors.accentSky,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "${copy.serverListLabel} ($serverCount)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Right: Search Toggle + Spinning Refresh + Expand Chevron
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (searchActive) colors.accentSky.copy(alpha = 0.14f) else Color.Transparent)
                        .clickable(onClick = onToggleSearch)
                        .testTag("server_search_toggle_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (searchActive) Icons.Filled.Close else Icons.Filled.Search,
                        contentDescription = copy.searchServersPlaceholder,
                        tint = if (searchActive) colors.accentSky else colors.textSecondary,
                        modifier = Modifier.size(17.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (isUpdating) colors.accentSky.copy(alpha = 0.14f) else Color.Transparent)
                        .clickable(enabled = !isUpdating, onClick = onManualUpdate)
                        .testTag("manual_server_update_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isUpdating) {
                        SpinningRefreshIcon(tint = colors.accentSky)
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.cd_refresh_servers),
                            tint = colors.accentSky,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleExpand),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.ExpandMore,
                        contentDescription = stringResource(R.string.cd_toggle_server_list),
                        tint = colors.textSecondary,
                        modifier = Modifier
                            .size(19.dp)
                            .rotate(chevronRotation),
                    )
                }
            }
        }
    }
}

@Composable
private fun SpinningRefreshIcon(tint: Color) {
    val infinite = rememberInfiniteTransition(label = "refresh_spin")
    val angle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "refresh_angle",
    )
    Icon(
        imageVector = Icons.Filled.Refresh,
        contentDescription = stringResource(R.string.cd_refresh_servers),
        tint = tint,
        modifier = Modifier
            .size(18.dp)
            .rotate(angle),
    )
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
        VpnConnectionState.DISCONNECTED -> if (colors.isDark) Color(0xFF2E2E35) else Color(0xFFD4D4D8)
    }
    val statusColor = when (state.vpnState) {
        VpnConnectionState.CONNECTED -> colors.accentEmerald
        VpnConnectionState.CONNECTING -> colors.accentAmber
        VpnConnectionState.DISCONNECTED -> colors.textSecondary
    }
    val statusLabel = when (state.vpnState) {
        VpnConnectionState.CONNECTED -> copy.statusConnected
        VpnConnectionState.CONNECTING -> copy.statusConnecting
        VpnConnectionState.DISCONNECTED -> copy.statusOffline
    }
    val powerIconTint = when (state.vpnState) {
        VpnConnectionState.CONNECTED -> colors.accentEmerald
        VpnConnectionState.CONNECTING -> colors.accentAmber
        VpnConnectionState.DISCONNECTED -> colors.accentSky
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.bgSecondary,
        border = BorderStroke(
            width = 1.dp,
            color = if (isConnected) colors.accentEmerald.copy(alpha = 0.28f) else colors.border,
        ),
        shadowElevation = if (colors.isDark) 0.dp else 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 15.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Crisp Power Button — clean icon inside, zero cramped text!
            Box(
                modifier = Modifier.size(104.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (isConnected) {
                    ConnectedPulseRing(color = colors.accentEmerald)
                }

                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .testTag("vpn_power_button")
                        .clip(CircleShape)
                        .background(
                            when (state.vpnState) {
                                VpnConnectionState.CONNECTED -> colors.accentEmerald.copy(alpha = 0.12f)
                                VpnConnectionState.CONNECTING -> colors.accentAmber.copy(alpha = 0.10f)
                                VpnConnectionState.DISCONNECTED -> colors.surfaceElevated
                            }
                        )
                        .border(width = 3.dp, color = ringBorderColor, shape = CircleShape)
                        .clickable(onClick = onPowerClick),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isConnecting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 2.6.dp,
                            color = colors.accentAmber,
                        )
                    } else {
                        Icon(
                            imageVector = if (isConnected) Icons.Filled.Shield else Icons.Filled.PowerSettingsNew,
                            contentDescription = stringResource(R.string.cd_vpn_power),
                            tint = powerIconTint,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Clean Status Pill right below the power circle (never clips!)
            Surface(
                shape = CircleShape,
                color = statusColor.copy(alpha = if (isConnected || isConnecting) 0.13f else 0.08f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 3.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(statusColor),
                    )
                    Text(
                        text = statusLabel,
                        color = statusColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }

            Spacer(modifier = Modifier.height(11.dp))
            HorizontalDivider(color = colors.border)
            Spacer(modifier = Modifier.height(10.dp))

            // De-duplicated Active Server Info (Name + Ping only; protocol/region live in list)
            val active = state.activeServer
            Text(
                text = copy.selectedServer,
                color = colors.textSecondary,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.6.sp,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = active?.name ?: copy.noServerSelected,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (active != null && active.pingMs > 0) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${active.pingMs} ms",
                        color = colors.accentSky,
                        fontFamily = FiraCodeFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
            if (active == null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = copy.tapUpdateToFetch,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(11.dp))
            HorizontalDivider(color = colors.border)
            Spacer(modifier = Modifier.height(10.dp))

            // Live Telemetry Strip with bold, clearly visible vector Down & Up arrows
            val telemetryAlpha = if (isConnected) 1f else 0.72f
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(telemetryAlpha)
                    .testTag("vpn_telemetry_bar"),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TelemetryMetricColumn(
                    icon = Icons.Rounded.Schedule,
                    label = copy.duration,
                    value = state.sessionDuration,
                    accentColor = colors.textSecondary,
                    iconSizeDp = 14,
                    modifier = Modifier.weight(1f),
                )
                TelemetryMetricColumn(
                    icon = Icons.Rounded.ArrowDownward,
                    label = copy.downLinkLabel,
                    value = state.downSpeed,
                    accentColor = colors.accentEmerald,
                    iconSizeDp = 16,
                    modifier = Modifier.weight(1f),
                )
                TelemetryMetricColumn(
                    icon = Icons.Rounded.ArrowUpward,
                    label = copy.upLinkLabel,
                    value = state.upSpeed,
                    accentColor = colors.accentSky,
                    iconSizeDp = 16,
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
        targetValue = 1.30f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse_scale",
    )
    val pulseAlpha by infinite.animateFloat(
        initialValue = 0.42f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse_alpha",
    )
    Box(
        modifier = Modifier
            .size(86.dp)
            .scale(pulseScale)
            .alpha(pulseAlpha)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.25f)),
    )
}

@Composable
private fun TelemetryMetricColumn(
    icon: ImageVector,
    label: String,
    value: String,
    accentColor: Color,
    iconSizeDp: Int,
    modifier: Modifier = Modifier,
) {
    val colors = GalaxyTheme.colors
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(iconSizeDp.dp),
            )
            Text(
                text = label,
                color = accentColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.6.sp,
                maxLines = 1,
            )
        }
        Text(
            text = value,
            color = colors.textPrimary,
            fontFamily = FiraCodeFontFamily,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}
