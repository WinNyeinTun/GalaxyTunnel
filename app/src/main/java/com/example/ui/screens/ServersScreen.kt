package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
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
import com.example.model.OFFICIAL_GROUP_ID
import com.example.model.ServerNode
import com.example.model.UpdateTone
import com.example.model.VpnConnectionState
import com.example.ui.components.LiquidGlassPowerOrb
import com.example.ui.components.ServerGroupManagerDialog
import com.example.ui.components.UnifiedServerRow
import com.example.ui.theme.FiraCodeFontFamily
import com.example.ui.theme.GalaxyBlue
import com.example.ui.theme.GalaxyEmerald
import com.example.ui.theme.GalaxyTheme
import com.example.viewmodel.GalaxyUiState

@Composable
fun ServersScreen(
    state: GalaxyUiState,
    copy: GalaxyCopy,
    onPowerClick: () -> Unit,
    onPauseTunnel: (Long) -> Unit,
    onResumeTunnel: () -> Unit,
    onDismissVpnError: () -> Unit,
    onManualUpdate: () -> Unit,
    onRetryInternet: () -> Unit,
    onPingAll: () -> Unit,
    onSelectFastest: () -> Unit,
    onToggleSortByPing: () -> Unit,
    onToggleServerList: () -> Unit,
    onSelectServer: (ServerNode) -> Unit,
    onPingServer: (ServerNode) -> Unit,
    onSwitchGroup: (String) -> Unit,
    onCreateGroup: (String) -> Pair<Boolean, String>,
    onDeleteGroup: (String) -> String?,
    onNavigateToImportForGroup: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isCurtainOpen by remember { mutableStateOf(false) }
    var showPausePicker by remember { mutableStateOf(false) }
    var showGroupManager by remember { mutableStateOf(false) }
    val colors = GalaxyTheme.colors
    val filtered = state.filteredServers

    // Auto-roll curtain back UP whenever VPN starts connecting or becomes connected
    LaunchedEffect(state.vpnState) {
        if (state.vpnState == VpnConnectionState.CONNECTING || state.vpnState == VpnConnectionState.CONNECTED) {
            isCurtainOpen = false
        }
        if (state.vpnState != VpnConnectionState.CONNECTED) {
            showPausePicker = false
        }
    }

    // Pressing system Back while curtain is open smoothly rolls it back up
    BackHandler(enabled = isCurtainOpen) {
        isCurtainOpen = false
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .testTag("servers_screen_list"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Offline banner (shown only when offline)
        if (!state.isOnline) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.accentOrange.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, colors.accentOrange.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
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

        // Tier 1: Connect Orb shifted gently lower into a balanced optical sweet spot
        Spacer(modifier = Modifier.height(38.dp))

        VpnHeroOrbSection(
            state = state,
            copy = copy,
            showPausePicker = showPausePicker,
            onTogglePausePicker = { showPausePicker = !showPausePicker },
            onSelectPauseDuration = { sec ->
                showPausePicker = false
                onPauseTunnel(sec)
            },
            onResumeTunnel = onResumeTunnel,
            onPowerClick = {
                isCurtainOpen = false
                showPausePicker = false
                onPowerClick()
            },
        )

        // Live VPN error banner (only shown when an error occurs)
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
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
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

        Spacer(modifier = Modifier.height(20.dp))

        // Tier 2: Standalone steady utility chips row (never jumps when server curtain expands!)
        StandaloneServerToolsRow(
            state = state,
            copy = copy,
            onManualUpdate = onManualUpdate,
            onPingAll = onPingAll,
            onSelectFastest = onSelectFastest,
            onToggleSortByPing = onToggleSortByPing,
        )

        // Subtle live update status caption directly beneath the tool chips
        val statusText = state.serverUpdateStatus?.takeIf { it.isNotBlank() } ?: copy.serverUpdateDefaultStatus
        val statusColor = when (state.serverUpdateTone) {
            UpdateTone.SUCCESS -> colors.accentEmerald
            UpdateTone.ERROR -> colors.accentRose
            UpdateTone.NORMAL -> colors.textSecondary.copy(alpha = 0.78f)
        }
        Text(
            text = statusText,
            fontSize = 10.5.sp,
            color = statusColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Tier 3: Flowing Active Server Bar + Side-by-Side DL/UL + Top-Down Curtain Server Drawer
        ActiveServerWithCurtainSection(
            state = state,
            filtered = filtered,
            copy = copy,
            isCurtainOpen = isCurtainOpen,
            onToggleCurtain = {
                isCurtainOpen = !isCurtainOpen
                onToggleServerList()
            },
            onSelectServer = { server ->
                onSelectServer(server)
                isCurtainOpen = false
            },
            onPingServer = onPingServer,
            onSwitchGroup = onSwitchGroup,
            onOpenGroupManager = { showGroupManager = true },
            onImportForActiveGroup = {
                isCurtainOpen = false
                onNavigateToImportForGroup(state.activeServerGroupId)
            },
        )

        Spacer(modifier = Modifier.height(20.dp))
    }

    if (showGroupManager) {
        ServerGroupManagerDialog(
            state = state,
            copy = copy,
            onCreateGroup = onCreateGroup,
            onDeleteGroup = onDeleteGroup,
            onAddConfigsForGroup = { groupId ->
                showGroupManager = false
                isCurtainOpen = false
                onNavigateToImportForGroup(groupId)
            },
            onDismiss = { showGroupManager = false },
        )
    }
}

@Composable
private fun VpnHeroOrbSection(
    state: GalaxyUiState,
    copy: GalaxyCopy,
    showPausePicker: Boolean,
    onTogglePausePicker: () -> Unit,
    onSelectPauseDuration: (Long) -> Unit,
    onResumeTunnel: () -> Unit,
    onPowerClick: () -> Unit,
) {
    val colors = GalaxyTheme.colors
    val isConnected = state.vpnState == VpnConnectionState.CONNECTED
    val isPaused = state.vpnState == VpnConnectionState.PAUSED
    val isOfflineBlocked = !state.isOnline && state.vpnState == VpnConnectionState.DISCONNECTED

    val statusLabel = when {
        isOfflineBlocked -> copy.statusNoInternet
        isPaused -> copy.statusPaused
        isConnected -> copy.statusConnected
        state.vpnState == VpnConnectionState.CONNECTING -> copy.statusConnecting
        else -> copy.statusOffline
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LiquidGlassPowerOrb(
            vpnState = state.vpnState,
            statusLabel = statusLabel,
            isOfflineNet = isOfflineBlocked,
            shakeTrigger = state.orbShakeTrigger,
            onClick = onPowerClick,
        )

        // Compact Pause chip when CONNECTED (expands inline duration strip)
        AnimatedVisibility(
            visible = isConnected,
            enter = fadeIn(tween(180)) + expandVertically(tween(200)),
            exit = fadeOut(tween(140)) + shrinkVertically(tween(180)),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = if (showPausePicker) {
                        colors.accentAmber.copy(alpha = if (colors.isDark) 0.18f else 0.14f)
                    } else if (colors.isDark) {
                        Color.White.copy(alpha = 0.06f)
                    } else {
                        Color.Black.copy(alpha = 0.05f)
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(99.dp))
                        .clickable(onClick = onTogglePausePicker)
                        .testTag("vpn_pause_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Pause,
                            contentDescription = copy.pauseBtn,
                            tint = colors.accentAmber,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = copy.pauseBtn,
                            color = if (showPausePicker) colors.accentAmber else colors.textPrimary,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier
                                .size(14.dp)
                                .rotate(if (showPausePicker) 180f else 0f),
                        )
                    }
                }

                // Inline compact Pause Duration selector (5m · 15m · 30m · Manual)
                AnimatedVisibility(
                    visible = showPausePicker,
                    enter = fadeIn(tween(150)) + expandVertically(tween(180)),
                    exit = fadeOut(tween(120)) + shrinkVertically(tween(160)),
                ) {
                    Row(
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val options = listOf(
                            300L to copy.pause5m,
                            900L to copy.pause15m,
                            1800L to copy.pause30m,
                            0L to copy.pauseManual,
                        )
                        options.forEach { (sec, label) ->
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = colors.accentAmber.copy(alpha = if (colors.isDark) 0.13f else 0.10f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(9.dp))
                                    .clickable { onSelectPauseDuration(sec) }
                                    .testTag("pause_option_$sec"),
                            ) {
                                Text(
                                    text = label,
                                    color = colors.accentAmber,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Amber Paused status + 1-tap Resume chip when PAUSED
        AnimatedVisibility(
            visible = isPaused,
            enter = fadeIn(tween(180)) + expandVertically(tween(200)),
            exit = fadeOut(tween(140)) + shrinkVertically(tween(180)),
        ) {
            val remSec = state.pauseRemainingSeconds
            val pausedLabel = if (remSec > 0L) {
                val m = remSec / 60L
                val s = remSec % 60L
                String.format(java.util.Locale.US, "%02d:%02d", m, s)
            } else {
                copy.pausedDirectHint
            }
            Row(
                modifier = Modifier.padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = colors.accentAmber.copy(alpha = if (colors.isDark) 0.14f else 0.11f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Pause,
                            contentDescription = null,
                            tint = colors.accentAmber,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = pausedLabel,
                            color = colors.accentAmber,
                            fontFamily = if (remSec > 0L) FiraCodeFontFamily else null,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = GalaxyEmerald.copy(alpha = if (colors.isDark) 0.18f else 0.14f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(99.dp))
                        .clickable(onClick = onResumeTunnel)
                        .testTag("vpn_resume_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = copy.resumeBtn,
                            tint = colors.accentEmerald,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = copy.resumeBtn,
                            color = colors.accentEmerald,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        val hintText = state.orbHintMessage ?: if (isOfflineBlocked) copy.noInternetHint else null
        AnimatedVisibility(visible = !hintText.isNullOrBlank()) {
            Text(
                text = hintText.orEmpty(),
                color = colors.accentOrange,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp, start = 12.dp, end = 12.dp),
            )
        }
    }
}

/**
 * Flowing Active Server Bar (with side-by-side responsive DL/UL) + attached top-down Curtain Drawer.
 * Tapping the server bar or chevron unrolls the server list directly downward like a curtain;
 * tapping a server OR connecting VPN rolls it smoothly back up.
 */
@Composable
private fun ActiveServerWithCurtainSection(
    state: GalaxyUiState,
    filtered: List<ServerNode>,
    copy: GalaxyCopy,
    isCurtainOpen: Boolean,
    onToggleCurtain: () -> Unit,
    onSelectServer: (ServerNode) -> Unit,
    onPingServer: (ServerNode) -> Unit,
    onSwitchGroup: (String) -> Unit,
    onOpenGroupManager: () -> Unit,
    onImportForActiveGroup: () -> Unit,
) {
    val colors = GalaxyTheme.colors
    val isConnected = state.vpnState == VpnConnectionState.CONNECTED
    val fontScale = LocalDensity.current.fontScale
    val chevronRotation by animateFloatAsState(
        targetValue = if (isCurtainOpen) 180f else 0f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "curtain_chevron_rotation",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 540.dp)
            .testTag("server_list_toggle_card"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val barShape = if (isCurtainOpen) {
            RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
        } else {
            RoundedCornerShape(14.dp)
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val sideBySide = isConnected && maxWidth >= 300.dp && fontScale <= 1.25f

            if (sideBySide) {
                FlowingActiveBarShell(
                    isConnected = true,
                    shape = barShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vpn_telemetry_bar"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ActiveServerPickerContent(
                            state = state,
                            copy = copy,
                            compact = true,
                            chevronRotation = chevronRotation,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 54.dp)
                                .clickable(onClick = onToggleCurtain)
                                .padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp)
                                .testTag("active_server_picker_bar"),
                        )

                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(30.dp)
                                .background(colors.border.copy(alpha = 0.72f)),
                        )

                        Column(
                            modifier = Modifier
                                .widthIn(min = 98.dp)
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            CompactSpeedReadout(
                                icon = Icons.Rounded.ArrowDownward,
                                value = state.downSpeed,
                                color = colors.accentEmerald,
                                contentDescription = copy.downLinkLabel,
                            )
                            CompactSpeedReadout(
                                icon = Icons.Rounded.ArrowUpward,
                                value = state.upSpeed,
                                color = colors.accentIndigo,
                                contentDescription = copy.upLinkLabel,
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FlowingActiveBarShell(
                        isConnected = isConnected,
                        shape = barShape,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ActiveServerPickerContent(
                            state = state,
                            copy = copy,
                            compact = false,
                            chevronRotation = chevronRotation,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clickable(onClick = onToggleCurtain)
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                                .testTag("active_server_picker_bar"),
                        )
                    }

                    if (isConnected) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp)
                                .testTag("vpn_telemetry_bar"),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CompactMetricColumn(
                                icon = null,
                                label = copy.duration,
                                value = state.sessionDuration,
                                color = colors.textSecondary,
                                modifier = Modifier.weight(1f),
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(24.dp)
                                    .background(colors.border.copy(alpha = 0.65f)),
                            )
                            CompactMetricColumn(
                                icon = Icons.Rounded.ArrowDownward,
                                label = copy.downLinkLabel,
                                value = state.downSpeed,
                                color = colors.accentEmerald,
                                modifier = Modifier.weight(1f),
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(24.dp)
                                    .background(colors.border.copy(alpha = 0.65f)),
                            )
                            CompactMetricColumn(
                                icon = Icons.Rounded.ArrowUpward,
                                label = copy.upLinkLabel,
                                value = state.upSpeed,
                                color = colors.accentIndigo,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // Top-Down Curtain Dropdown unrolling directly from underneath the Active Server bar
        AnimatedVisibility(
            visible = isCurtainOpen,
            enter = expandVertically(
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                expandFrom = Alignment.Top,
            ) + fadeIn(tween(180)),
            exit = shrinkVertically(
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                shrinkTowards = Alignment.Top,
            ) + fadeOut(tween(150)),
        ) {
            Surface(
                shape = RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp),
                color = colors.bgSecondary,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isConnected) {
                        GalaxyEmerald.copy(alpha = if (colors.isDark) 0.24f else 0.26f)
                    } else {
                        colors.border.copy(alpha = 0.65f)
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("server_curtain_drawer"),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Compact underline Group Tabs + "+" Manager
                    ServerGroupTabsRow(
                        state = state,
                        copy = copy,
                        onSwitchGroup = onSwitchGroup,
                        onOpenGroupManager = onOpenGroupManager,
                    )

                    HorizontalDivider(color = colors.border.copy(alpha = 0.55f))

                    // Compact hairline-divided Server List inside curtain
                    if (filtered.isEmpty()) {
                        val isOfficial = state.activeServerGroupId == OFFICIAL_GROUP_ID
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 22.dp),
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
                                            Color.White.copy(alpha = 0.055f)
                                        } else {
                                            colors.border.copy(alpha = 0.65f)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Subtle session timer directly beneath when connected & curtain is closed
        AnimatedVisibility(
            visible = isConnected && !isCurtainOpen && fontScale <= 1.25f,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(150)),
        ) {
            Row(
                modifier = Modifier.padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(colors.accentEmerald),
                )
                Text(
                    text = state.sessionDuration,
                    fontFamily = FiraCodeFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Standalone, neatly grouped utility row completely separate from the server dropdown curtain:
 * Update | Ping | Fastest | Sort
 */
@Composable
private fun StandaloneServerToolsRow(
    state: GalaxyUiState,
    copy: GalaxyCopy,
    onManualUpdate: () -> Unit,
    onPingAll: () -> Unit,
    onSelectFastest: () -> Unit,
    onToggleSortByPing: () -> Unit,
) {
    val colors = GalaxyTheme.colors
    val pinging = state.pingAllInFlight
    val sortActive = state.sortServersByPing
    val neutralChipBg = if (colors.isDark) {
        Color.White.copy(alpha = 0.055f)
    } else {
        Color.Black.copy(alpha = 0.045f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 540.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompactToolChip(
            label = if (state.isUpdatingServers) copy.updatingBtn else copy.updateBtn,
            tint = colors.accentBlue,
            containerColor = GalaxyBlue.copy(alpha = if (colors.isDark) 0.14f else 0.10f),
            enabled = !state.isUpdatingServers,
            loading = state.isUpdatingServers,
            icon = Icons.Filled.Refresh,
            spinIcon = state.isUpdatingServers,
            onClick = onManualUpdate,
            testTag = "manual_server_update_button",
        )

        CompactToolChip(
            label = if (pinging) copy.pingingAllBtn else copy.pingAllBtn,
            tint = if (pinging) colors.accentBlue else colors.textPrimary,
            iconTint = colors.accentBlue,
            containerColor = if (pinging) GalaxyBlue.copy(alpha = if (colors.isDark) 0.14f else 0.09f) else neutralChipBg,
            enabled = !pinging,
            loading = pinging,
            icon = Icons.Filled.Speed,
            onClick = onPingAll,
            testTag = "ping_all_button",
        )

        CompactToolChip(
            label = copy.fastestBtn,
            tint = colors.accentEmerald,
            containerColor = GalaxyEmerald.copy(alpha = if (colors.isDark) 0.12f else 0.09f),
            enabled = !pinging,
            icon = Icons.Filled.Bolt,
            onClick = onSelectFastest,
            testTag = "fastest_server_button",
        )

        CompactToolChip(
            label = if (sortActive) copy.sortByPing else copy.sortDefault,
            tint = if (sortActive) colors.accentBlue else colors.textPrimary,
            iconTint = if (sortActive) colors.accentBlue else colors.textSecondary,
            containerColor = if (sortActive) GalaxyBlue.copy(alpha = if (colors.isDark) 0.14f else 0.09f) else neutralChipBg,
            icon = Icons.Filled.SwapVert,
            onClick = onToggleSortByPing,
            testTag = "sort_ping_button",
        )
    }
}

/**
 * Subtle animated flowing light sweep across the Active Server strip (GPU drawBehind, zero recomposition).
 */
@Composable
private fun FlowingActiveBarShell(
    isConnected: Boolean,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = GalaxyTheme.colors
    val infinite = rememberInfiniteTransition(label = "server_bar_flow")
    val sweepState = infinite.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isConnected) 2600 else 3800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "server_bar_sweep",
    )

    val baseBg = if (colors.isDark) {
        Color.White.copy(alpha = if (isConnected) 0.055f else 0.045f)
    } else {
        Color.Black.copy(alpha = if (isConnected) 0.045f else 0.035f)
    }
    val sweepTint = if (isConnected) {
        GalaxyEmerald.copy(alpha = if (colors.isDark) 0.16f else 0.12f)
    } else {
        GalaxyBlue.copy(alpha = if (colors.isDark) 0.12f else 0.09f)
    }
    val borderColor = if (isConnected) {
        GalaxyEmerald.copy(alpha = if (colors.isDark) 0.28f else 0.30f)
    } else {
        colors.border.copy(alpha = 0.68f)
    }

    Surface(
        shape = shape,
        color = baseBg,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.clip(shape),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val w = size.width
                    val h = size.height
                    val x = w * sweepState.value
                    val beamW = w * 0.42f
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, sweepTint, Color.Transparent),
                            start = Offset(x - beamW, 0f),
                            end = Offset(x + beamW, h),
                        ),
                    )
                },
        ) {
            content()
        }
    }
}

@Composable
private fun ActiveServerPickerContent(
    state: GalaxyUiState,
    copy: GalaxyCopy,
    compact: Boolean,
    chevronRotation: Float,
    modifier: Modifier = Modifier,
) {
    val colors = GalaxyTheme.colors
    val active = state.activeServer
    val isConnected = state.vpnState == VpnConnectionState.CONNECTED

    val pingColor = when {
        active == null || active.pingMs <= 0 -> colors.textSecondary
        active.pingMs <= 180 -> colors.accentEmerald
        active.pingMs <= 400 -> colors.accentAmber
        else -> colors.accentOrange
    }

    val dotAlphaState = if (isConnected) {
        val pulse = rememberInfiniteTransition(label = "ping_dot_pulse")
        pulse.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1200),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "ping_dot_alpha",
        )
    } else {
        null
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .graphicsLayer { alpha = dotAlphaState?.value ?: 0.85f }
                .clip(CircleShape)
                .background(pingColor),
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = active?.name ?: copy.noServerSelected,
                color = colors.textPrimary,
                fontSize = if (compact) 13.sp else 14.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                modifier = Modifier.basicMarquee(
                    iterations = Int.MAX_VALUE,
                    repeatDelayMillis = 1200,
                    velocity = 28.dp,
                ),
            )
            val metaText = if (active == null) {
                copy.tapUpdateToFetch
            } else {
                buildList {
                    add(active.protocol.uppercase())
                    if (active.pingMs > 0) add("${active.pingMs} ms")
                }.joinToString(" · ")
            }
            Text(
                text = metaText,
                color = if (active != null && active.pingMs > 0) pingColor else colors.textSecondary,
                fontFamily = FiraCodeFontFamily,
                fontSize = 10.5.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Icon(
            imageVector = Icons.Filled.KeyboardArrowDown,
            contentDescription = stringResource(R.string.cd_toggle_server_list),
            tint = colors.textSecondary,
            modifier = Modifier
                .size(20.dp)
                .rotate(chevronRotation),
        )
    }
}

@Composable
private fun CompactSpeedReadout(
    icon: ImageVector,
    value: String,
    color: Color,
    contentDescription: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = color,
            modifier = Modifier.size(13.dp),
        )
        Text(
            text = value,
            color = GalaxyTheme.colors.textPrimary,
            fontFamily = FiraCodeFontFamily,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun CompactMetricColumn(
    icon: ImageVector?,
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val colors = GalaxyTheme.colors
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = color,
                    modifier = Modifier.size(13.dp),
                )
            }
            Text(
                text = label,
                color = color,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
        Text(
            text = value,
            color = colors.textPrimary,
            fontFamily = FiraCodeFontFamily,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun CompactToolChip(
    label: String,
    tint: Color,
    containerColor: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    iconTint: Color = tint,
    enabled: Boolean = true,
    loading: Boolean = false,
    spinIcon: Boolean = false,
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = containerColor,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 34.dp)
            .clip(RoundedCornerShape(9.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            when {
                spinIcon -> SpinningRefreshIcon(tint = iconTint)
                loading -> CircularProgressIndicator(
                    modifier = Modifier.size(13.dp),
                    strokeWidth = 2.dp,
                    color = iconTint,
                )
                else -> Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = label,
                color = tint,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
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
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        visibleTabs.forEach { (id, label, count) ->
            val selected = state.activeServerGroupId == id
            val tabInteraction = remember { MutableInteractionSource() }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(
                        interactionSource = tabInteraction,
                        indication = LocalIndication.current,
                        onClick = { onSwitchGroup(id) },
                    )
                    .padding(horizontal = 4.dp)
                    .testTag("server_group_tab_$id"),
            ) {
                Row(
                    modifier = Modifier.padding(top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = if (selected) colors.accentBlue else colors.textSecondary,
                        maxLines = 1,
                    )
                    Text(
                        text = count.toString(),
                        fontFamily = FiraCodeFontFamily,
                        fontSize = 10.5.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = (if (selected) colors.accentBlue else colors.textSecondary).copy(alpha = 0.68f),
                        maxLines = 1,
                    )
                }
                Box(
                    modifier = Modifier
                        .width(if (selected) 26.dp else 0.dp)
                        .height(2.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(if (selected) colors.accentBlue else Color.Transparent),
                )
            }
        }

        val addInteraction = remember { MutableInteractionSource() }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(8.dp))
                .clickable(
                    interactionSource = addInteraction,
                    indication = LocalIndication.current,
                    onClick = onOpenGroupManager,
                )
                .testTag("manage_server_groups_button"),
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = copy.groupManageTitle,
                tint = colors.textSecondary,
                modifier = Modifier.size(18.dp),
            )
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
            .size(14.dp)
            .graphicsLayer { rotationZ = angleState.value },
    )
}
