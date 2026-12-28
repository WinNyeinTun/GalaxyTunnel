package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.model.CUSTOM_GROUP_ID
import com.example.model.ExitIpState
import com.example.model.OFFICIAL_GROUP_ID
import com.example.model.ServerNode
import com.example.model.UpdateTone
import com.example.model.VpnConnectionState
import com.example.ui.components.GalaxyCompactTextField
import com.example.ui.components.LiquidGlassPowerOrb
import com.example.ui.components.ServerGroupManagerDialog
import com.example.ui.components.UnifiedServerRow
import com.example.ui.theme.FiraCodeFontFamily
import com.example.ui.theme.GalaxyBlue
import com.example.ui.theme.GalaxyBlueDeep
import com.example.ui.theme.GalaxyEmerald
import com.example.ui.theme.GalaxyTheme
import com.example.viewmodel.GalaxyUiState
import com.example.vpn.formatBytes

@Composable
fun ServersScreen(
    state: GalaxyUiState,
    copy: GalaxyCopy,
    onPowerClick: () -> Unit,
    onDismissVpnError: () -> Unit,
    onManualUpdate: () -> Unit,
    onRetryInternet: () -> Unit,
    onRefreshExitIp: () -> Unit,
    onPingAll: () -> Unit,
    onSelectFastest: () -> Unit,
    onToggleSortByPing: () -> Unit,
    onToggleServerList: () -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectServer: (ServerNode) -> Unit,
    onPingServer: (ServerNode) -> Unit,
    onSwitchGroup: (String) -> Unit,
    onCreateGroup: (String) -> Pair<Boolean, String>,
    onDeleteGroup: (String) -> String?,
    onNavigateToImportForGroup: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showGroupManager by remember { mutableStateOf(false) }
    val colors = GalaxyTheme.colors
    val filtered = state.filteredServers

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("servers_screen_list"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Offline banner (shown only when offline)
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
                                color = GalaxyBlue,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp,
                            )
                        }
                    }
                }
            }
        }

        // Section 1: VPN Dashboard HUD Card (with Liquid Glass Power Orb)
        item(key = "vpn_hud") {
            VpnConnectionHudCard(
                state = state,
                copy = copy,
                onPowerClick = onPowerClick,
                onRefreshExitIp = onRefreshExitIp,
            )
        }

        // Live VPN error banner (only shown when an error occurs)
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

        // Section 2: Unified Grouped Server List Card (Header + Group Tabs + Search/Update Toolbar + Divided Rows)
        item(key = "unified_server_card") {
            UnifiedServerListCard(
                state = state,
                filtered = filtered,
                copy = copy,
                onToggleExpand = onToggleServerList,
                onSearchChange = onSearchChange,
                onManualUpdate = onManualUpdate,
                onPingAll = onPingAll,
                onSelectFastest = onSelectFastest,
                onToggleSortByPing = onToggleSortByPing,
                onSelectServer = onSelectServer,
                onPingServer = onPingServer,
                onSwitchGroup = onSwitchGroup,
                onOpenGroupManager = { showGroupManager = true },
                onImportForActiveGroup = { onNavigateToImportForGroup(state.activeServerGroupId) },
            )
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    if (showGroupManager) {
        ServerGroupManagerDialog(
            state = state,
            copy = copy,
            onCreateGroup = onCreateGroup,
            onDeleteGroup = onDeleteGroup,
            onAddConfigsForGroup = onNavigateToImportForGroup,
            onDismiss = { showGroupManager = false },
        )
    }
}

@Composable
private fun VpnConnectionHudCard(
    state: GalaxyUiState,
    copy: GalaxyCopy,
    onPowerClick: () -> Unit,
    onRefreshExitIp: () -> Unit,
) {
    val colors = GalaxyTheme.colors
    val isConnected = state.vpnState == VpnConnectionState.CONNECTED
    val isOfflineBlocked = !state.isOnline && state.vpnState == VpnConnectionState.DISCONNECTED

    val statusLabel = when {
        isOfflineBlocked -> copy.statusNoInternet
        state.vpnState == VpnConnectionState.CONNECTED -> copy.statusConnected
        state.vpnState == VpnConnectionState.CONNECTING -> copy.statusConnecting
        else -> copy.statusOffline
    }

    val active = state.activeServer
    val activeDesc = if (active == null) {
        copy.tapUpdateToFetch
    } else {
        buildList {
            add(active.protocol.uppercase())
            if (active.groupId != OFFICIAL_GROUP_ID) {
                add(state.groupDisplayName(active.groupId))
            }
            if (active.pingMs > 0) add("${active.pingMs} ms")
        }.joinToString(" · ")
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.bgSecondary,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = if (colors.isDark) 0.dp else 1.5.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 13.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = copy.vpnConnectionTitle,
                color = colors.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.3.sp,
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Liquid Glass Swirling VPN Power Orb (96dp crystal dome)
            LiquidGlassPowerOrb(
                vpnState = state.vpnState,
                statusLabel = statusLabel,
                isOfflineNet = isOfflineBlocked,
                shakeTrigger = state.orbShakeTrigger,
                onClick = onPowerClick,
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Selected Server Summary
            Text(
                text = copy.selectedServer,
                color = colors.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = active?.name ?: copy.noServerSelected,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = activeDesc,
                color = colors.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )

            // Offline / No-Server temporary hint under server description
            val hintText = state.orbHintMessage ?: if (isOfflineBlocked) copy.noInternetHint else null
            AnimatedVisibility(visible = !hintText.isNullOrBlank()) {
                Text(
                    text = hintText.orEmpty(),
                    color = colors.accentOrange,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp, start = 8.dp, end = 8.dp),
                )
            }

            // Real Exit IP Verification Bar (visible when connected)
            AnimatedVisibility(
                visible = isConnected,
                enter = fadeIn(tween(200)) + expandVertically(tween(220)),
                exit = fadeOut(tween(160)) + shrinkVertically(tween(180)),
            ) {
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = GalaxyEmerald.copy(alpha = if (colors.isDark) 0.10f else 0.08f),
                    border = BorderStroke(1.dp, GalaxyEmerald.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .fillMaxWidth()
                        .testTag("exit_ip_bar"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            when (val exit = state.exitIpState) {
                                is ExitIpState.Verified -> {
                                    val locationPrefix = listOf(exit.info.flag, exit.info.place)
                                        .filter { it.isNotEmpty() }
                                        .joinToString(" ")
                                    val topLine = if (locationPrefix.isNotEmpty()) {
                                        "$locationPrefix · ${exit.info.ip}"
                                    } else {
                                        exit.info.ip
                                    }
                                    Text(
                                        text = topLine,
                                        color = colors.accentEmerald,
                                        fontFamily = FiraCodeFontFamily,
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (exit.info.org.isNotEmpty()) {
                                        Text(
                                            text = exit.info.org,
                                            color = colors.textSecondary,
                                            fontSize = 10.sp,
                                            lineHeight = 13.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                ExitIpState.Unavailable -> {
                                    Text(
                                        text = copy.exitIpUnavailable,
                                        color = colors.accentEmerald,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                ExitIpState.Checking, ExitIpState.Idle -> {
                                    Text(
                                        text = copy.checkingExitIp,
                                        color = colors.accentEmerald,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .clickable(
                                    enabled = state.exitIpState != ExitIpState.Checking,
                                    onClick = onRefreshExitIp,
                                )
                                .testTag("refresh_exit_ip_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (state.exitIpState == ExitIpState.Checking) {
                                SpinningRefreshIcon(tint = colors.accentEmerald)
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = copy.refreshExitIpDesc,
                                    tint = colors.accentEmerald,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Compact 3-Column Live Telemetry Strip + Session Data Usage Row
            AnimatedVisibility(
                visible = isConnected,
                enter = fadeIn(tween(220)) + expandVertically(tween(240)),
                exit = fadeOut(tween(180)) + shrinkVertically(tween(200)),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (colors.isDark) Color.White.copy(alpha = 0.03f) else Color(0xFFFAFAF9),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .testTag("vpn_telemetry_bar"),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TelemetryMetricColumn(
                                icon = null,
                                label = copy.duration,
                                value = state.sessionDuration,
                                accentColor = colors.textSecondary,
                                modifier = Modifier.weight(1f),
                            )
                            TelemetryMetricColumn(
                                icon = Icons.Rounded.ArrowDownward,
                                label = copy.downLinkLabel,
                                value = state.downSpeed,
                                accentColor = colors.accentEmerald,
                                modifier = Modifier.weight(1f),
                            )
                            TelemetryMetricColumn(
                                icon = Icons.Rounded.ArrowUpward,
                                label = copy.upLinkLabel,
                                value = state.upSpeed,
                                accentColor = colors.accentIndigo,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        HorizontalDivider(color = colors.border.copy(alpha = 0.65f))
                        val totalBytes = state.sessionDlBytes + state.sessionUlBytes
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = copy.sessionDataLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Text(
                                    text = formatBytes(totalBytes),
                                    fontFamily = FiraCodeFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                )
                                Text(
                                    text = "(↓ ${formatBytes(state.sessionDlBytes)} · ↑ ${formatBytes(state.sessionUlBytes)})",
                                    fontFamily = FiraCodeFontFamily,
                                    fontSize = 10.sp,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnifiedServerListCard(
    state: GalaxyUiState,
    filtered: List<ServerNode>,
    copy: GalaxyCopy,
    onToggleExpand: () -> Unit,
    onSearchChange: (String) -> Unit,
    onManualUpdate: () -> Unit,
    onPingAll: () -> Unit,
    onSelectFastest: () -> Unit,
    onToggleSortByPing: () -> Unit,
    onSelectServer: (ServerNode) -> Unit,
    onPingServer: (ServerNode) -> Unit,
    onSwitchGroup: (String) -> Unit,
    onOpenGroupManager: () -> Unit,
    onImportForActiveGroup: () -> Unit,
) {
    val colors = GalaxyTheme.colors
    val chevronRotation by animateFloatAsState(
        targetValue = if (state.isServerListExpanded) 180f else 0f,
        animationSpec = tween(200),
        label = "server_chevron_rotate",
    )

    val statusText = state.serverUpdateStatus?.takeIf { it.isNotBlank() } ?: copy.serverUpdateDefaultStatus
    val statusColor = when (state.serverUpdateTone) {
        UpdateTone.SUCCESS -> colors.accentEmerald
        UpdateTone.ERROR -> colors.accentRose
        UpdateTone.NORMAL -> colors.textSecondary
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.bgSecondary,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = if (colors.isDark) 0.dp else 1.5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("server_list_toggle_card"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Card Header (Expandable Accordion Trigger)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Dns,
                    contentDescription = null,
                    tint = GalaxyBlue,
                    modifier = Modifier.size(18.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = copy.serverListLabel,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1,
                        )
                        if (state.servers.isNotEmpty()) {
                            Text(
                                text = "(${state.servers.size})",
                                fontFamily = FiraCodeFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textSecondary,
                            )
                        }
                    }
                    Text(
                        text = statusText,
                        fontSize = 11.sp,
                        color = statusColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.Filled.ExpandMore,
                    contentDescription = stringResource(R.string.cd_toggle_server_list),
                    tint = colors.textSecondary,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(chevronRotation),
                )
            }

            // Expandable Body: Inner Toolbar (Search + Blue Update Button) + Divided Server Rows
            AnimatedVisibility(
                visible = state.isServerListExpanded,
                enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(180)),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = colors.border.copy(alpha = 0.7f))

                    // v2rayNG-style Server Group Tabs + Manage "+" button
                    ServerGroupTabsRow(
                        state = state,
                        copy = copy,
                        onSwitchGroup = onSwitchGroup,
                        onOpenGroupManager = onOpenGroupManager,
                    )

                    HorizontalDivider(color = colors.border.copy(alpha = 0.55f))

                    // Inner Search + Blue Update Toolbar + Ping All / Fastest / Sort Row
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (colors.isDark) Color.White.copy(alpha = 0.015f)
                                else Color(0x80FAFAF9),
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                                        modifier = Modifier.size(15.dp),
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("server_search_input"),
                            )

                            // Blue Update Button matching HTML `bg-blue-600 text-white`
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = GalaxyBlueDeep,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(11.dp))
                                    .clickable(enabled = !state.isUpdatingServers, onClick = onManualUpdate)
                                    .testTag("manual_server_update_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    if (state.isUpdatingServers) {
                                        SpinningRefreshIcon(tint = Color.White)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.Refresh,
                                            contentDescription = stringResource(R.string.cd_refresh_servers),
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                    Text(
                                        text = if (state.isUpdatingServers) copy.updatingBtn else copy.updateBtn,
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }

                        // Ping All, Fastest Server & Sort by Ping Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            // Ping All button (per-group manual sweep with 30s cooldown)
                            val pinging = state.pingAllInFlight
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (pinging) {
                                    GalaxyBlue.copy(alpha = if (colors.isDark) 0.14f else 0.08f)
                                } else {
                                    colors.bgSecondary
                                },
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (pinging) GalaxyBlue.copy(alpha = 0.45f) else colors.border,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = !pinging, onClick = onPingAll)
                                    .testTag("ping_all_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (pinging) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(13.dp),
                                            strokeWidth = 2.dp,
                                            color = colors.accentBlue,
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.Speed,
                                            contentDescription = null,
                                            tint = colors.accentBlue,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text(
                                        text = if (pinging) copy.pingingAllBtn else copy.pingAllBtn,
                                        color = if (pinging) colors.accentBlue else colors.textPrimary,
                                        fontSize = 11.sp,
                                        lineHeight = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            // Fastest Server button
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = GalaxyEmerald.copy(alpha = if (colors.isDark) 0.12f else 0.09f),
                                border = BorderStroke(1.dp, GalaxyEmerald.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = !pinging, onClick = onSelectFastest)
                                    .testTag("fastest_server_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Bolt,
                                        contentDescription = null,
                                        tint = colors.accentEmerald,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(modifier = Modifier.size(3.dp))
                                    Text(
                                        text = copy.fastestBtn,
                                        color = colors.accentEmerald,
                                        fontSize = 11.sp,
                                        lineHeight = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            // Sort button
                            val sortActive = state.sortServersByPing
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (sortActive) {
                                    GalaxyBlue.copy(alpha = if (colors.isDark) 0.16f else 0.10f)
                                } else {
                                    colors.bgSecondary
                                },
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (sortActive) GalaxyBlue.copy(alpha = 0.45f) else colors.border,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onToggleSortByPing)
                                    .testTag("sort_ping_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SwapVert,
                                        contentDescription = null,
                                        tint = if (sortActive) colors.accentBlue else colors.textSecondary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(modifier = Modifier.size(3.dp))
                                    Text(
                                        text = if (sortActive) copy.sortByPing else copy.sortDefault,
                                        color = if (sortActive) colors.accentBlue else colors.textPrimary,
                                        fontSize = 11.sp,
                                        lineHeight = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = colors.border.copy(alpha = 0.7f))

                    // Divided Server Rows inside the unified card
                    if (filtered.isEmpty()) {
                        val isOfficial = state.activeServerGroupId == OFFICIAL_GROUP_ID
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = if (isOfficial) copy.noServersEmpty else copy.groupEmptyLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                            if (!isOfficial) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = GalaxyBlue.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, GalaxyBlue.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(onClick = onImportForActiveGroup)
                                        .testTag("empty_group_import_cta"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = null,
                                            tint = colors.accentBlue,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = copy.groupEmptyImportCta,
                                            color = colors.accentBlue,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            filtered.forEachIndexed { idx, server ->
                                val isActive = state.activeServer?.id == server.id
                                UnifiedServerRow(
                                    server = server,
                                    index = idx,
                                    isActive = isActive,
                                    copy = copy,
                                    onSelect = { onSelectServer(server) },
                                    onPing = { onPingServer(server) },
                                )
                                if (idx < filtered.lastIndex) {
                                    HorizontalDivider(
                                        color = if (colors.isDark) {
                                            Color.White.copy(alpha = 0.06f)
                                        } else {
                                            colors.border.copy(alpha = 0.75f)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ServerGroupTabsRow(
    state: GalaxyUiState,
    copy: GalaxyCopy,
    onSwitchGroup: (String) -> Unit,
    onOpenGroupManager: () -> Unit,
) {
    val colors = GalaxyTheme.colors
    val officialCount = state.serversInGroup(OFFICIAL_GROUP_ID).size
    val customCount = state.serversInGroup(CUSTOM_GROUP_ID).size
    val visibleTabs = buildList {
        add(Triple(OFFICIAL_GROUP_ID, copy.groupOfficial, officialCount))
        if (customCount > 0 || state.activeServerGroupId == CUSTOM_GROUP_ID) {
            add(Triple(CUSTOM_GROUP_ID, copy.groupCustom, customCount))
        }
        state.serverGroups.forEach { g ->
            add(Triple(g.id, g.name, state.serversInGroup(g.id).size))
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        visibleTabs.forEach { (id, label, count) ->
            val selected = state.activeServerGroupId == id
            val tabInteraction = remember { MutableInteractionSource() }
            // Keep visible pill compact (34dp) while reserving accessible 48dp outer tap target
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(
                        interactionSource = tabInteraction,
                        indication = null,
                        onClick = { onSwitchGroup(id) },
                    )
                    .testTag("server_group_tab_$id"),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) {
                        GalaxyBlue.copy(alpha = if (colors.isDark) 0.16f else 0.10f)
                    } else {
                        colors.surfaceElevated.copy(alpha = if (colors.isDark) 0.65f else 0.9f)
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selected) GalaxyBlue.copy(alpha = 0.45f) else colors.border.copy(alpha = 0.8f),
                    ),
                    modifier = Modifier
                        .heightIn(min = 34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(
                            interactionSource = tabInteraction,
                            indication = LocalIndication.current,
                            onClick = { onSwitchGroup(id) },
                        ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) colors.accentBlue else colors.textSecondary,
                            maxLines = 1,
                        )
                        Text(
                            text = count.toString(),
                            fontFamily = FiraCodeFontFamily,
                            fontSize = 10.5.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = (if (selected) colors.accentBlue else colors.textSecondary).copy(alpha = 0.72f),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Add / Manage Server Groups button (32dp visible box inside 48dp outer tap target)
        val addInteraction = remember { MutableInteractionSource() }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clickable(
                    interactionSource = addInteraction,
                    indication = null,
                    onClick = onOpenGroupManager,
                )
                .testTag("manage_server_groups_button"),
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(
                        interactionSource = addInteraction,
                        indication = LocalIndication.current,
                        onClick = onOpenGroupManager,
                    ),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = copy.groupManageTitle,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SpinningRefreshIcon(tint: Color) {
    val infinite = rememberInfiniteTransition(label = "refresh_spin")
    val angleState = infinite.animateFloat(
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
            .size(15.dp)
            .graphicsLayer { rotationZ = angleState.value },
    )
}

@Composable
private fun TelemetryMetricColumn(
    icon: ImageVector?,
    label: String,
    value: String,
    accentColor: Color,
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
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(15.dp),
                )
            }
            Text(
                text = label,
                color = accentColor,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
        Text(
            text = value,
            color = colors.textPrimary,
            fontFamily = FiraCodeFontFamily,
            fontSize = 12.5.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}
