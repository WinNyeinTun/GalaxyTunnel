package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AltRoute
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.i18n.GalaxyCopy
import com.example.model.AppFontSize
import com.example.model.AppThemeMode
import com.example.model.BypassMode
import com.example.model.ConnectionMode
import com.example.model.DnsMode
import com.example.model.DnsPreset
import com.example.model.DnsTestGrade
import com.example.model.DnsTestPhase
import com.example.model.DomainStrategy
import com.example.model.InstalledAppInfo
import com.example.model.SplitTunnelMode
import com.example.model.VpnConnectionState
import androidx.compose.foundation.border
import com.example.ui.components.GalaxyCompactSwitch
import com.example.ui.components.GalaxyCompactTextField
import com.example.ui.theme.FiraCodeFontFamily
import com.example.ui.theme.GalaxyBlue
import com.example.ui.theme.GalaxyBlueDeep
import com.example.ui.theme.GalaxyTheme
import com.example.viewmodel.GalaxyUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val DNS_OPTION_AUTO = "AUTO"

@Composable
fun SettingsScreenFull(
    state: GalaxyUiState,
    copy: GalaxyCopy,
    onSetConnectionMode: (ConnectionMode) -> Unit,
    onSetBypassMode: (BypassMode) -> Unit,
    onApplyDnsPreset: (DnsPreset) -> Unit,
    onSelectAutoDns: () -> Unit,
    onRunDnsStabilityTest: () -> Unit,
    onSelectDnsFromTestResult: (String) -> Unit,
    onMarkDnsManual: () -> Unit,
    onSaveDns: (String, String) -> Boolean,
    onClearDnsFeedback: () -> Unit,
    onSetSplitTunnelMode: (SplitTunnelMode) -> Unit,
    onLoadInstalledApps: () -> Unit,
    onSaveSelectedApps: (Set<String>) -> Unit,
    onSetDomainStrategy: (DomainStrategy) -> Unit,
    onSetSniffing: (Boolean) -> Unit,
    onSetMux: (Boolean) -> Unit,
    onSetVibration: (Boolean) -> Unit,
    onSetTheme: (AppThemeMode) -> Unit,
    onSetFontSize: (AppFontSize) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GalaxyTheme.colors
    val core = state.coreSettings
    val activeDnsPreset = remember(core.remoteDns, core.directDns) {
        DnsPreset.detect(core.remoteDns, core.directDns)
    }
    val isAutoDns = state.dnsMode == DnsMode.AUTO
    val shortTimeFmt = remember { SimpleDateFormat("HH:mm", Locale.US) }

    var showAppPicker by remember { mutableStateOf(false) }
    var dnsEditorExpanded by remember { mutableStateOf(!isAutoDns && activeDnsPreset == DnsPreset.CUSTOM) }
    var draftRemoteDns by remember(core.remoteDns) { mutableStateOf(core.remoteDns) }
    var draftDirectDns by remember(core.directDns) { mutableStateOf(core.directDns) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen_list"),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "settings_header") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = copy.settingsTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = colors.textPrimary,
                )
                Text(
                    text = copy.settingsSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }

        item(key = "settings_main_card") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.bgSecondary,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // 1. Connection Mode
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        SettingsSectionTitle(Icons.Filled.Hub, colors.accentIndigo, copy.connModeLabel)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SettingsChoiceButton(
                                label = copy.vpnModeBtn,
                                icon = Icons.Filled.Shield,
                                iconTint = colors.accentEmerald,
                                selected = core.connectionMode == ConnectionMode.VPN,
                                activeColor = colors.accentEmerald,
                                onClick = { onSetConnectionMode(ConnectionMode.VPN) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("conn_mode_vpn_button"),
                            )
                            SettingsChoiceButton(
                                label = copy.proxyModeBtn,
                                icon = Icons.Filled.Power,
                                iconTint = colors.accentAmber,
                                selected = core.connectionMode == ConnectionMode.PROXY,
                                activeColor = colors.accentAmber,
                                onClick = { onSetConnectionMode(ConnectionMode.PROXY) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("conn_mode_proxy_button"),
                            )
                        }
                    }

                    HorizontalDivider(color = colors.border)

                    // 2. Bypass Mode (Routing Rules)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SettingsSectionTitle(Icons.Filled.AltRoute, colors.accentCyan, copy.bypassModeLabel)
                        SettingsDropdownSelector(
                            selectedLabel = when (core.bypassMode) {
                                BypassMode.GLOBAL -> copy.bypassGlobal
                                BypassMode.LAN_CHINA -> copy.bypassLanChina
                                BypassMode.LAN -> copy.bypassLan
                            },
                            options = listOf(
                                BypassMode.GLOBAL to copy.bypassGlobal,
                                BypassMode.LAN_CHINA to copy.bypassLanChina,
                                BypassMode.LAN to copy.bypassLan,
                            ),
                            onSelect = onSetBypassMode,
                            testTag = "bypass_mode_dropdown",
                        )
                    }

                    HorizontalDivider(color = colors.border)

                    // 3. DNS Settings (Preset Summary + Collapsible Custom Editor + Validation)
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                SettingsSectionTitle(Icons.Filled.Language, colors.accentBlue, copy.dnsSettingsLabel)
                            }
                            if (!dnsEditorExpanded && (isAutoDns || activeDnsPreset != DnsPreset.CUSTOM)) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.accentBlue.copy(alpha = 0.12f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            onMarkDnsManual()
                                            draftRemoteDns = core.remoteDns
                                            draftDirectDns = core.directDns
                                            dnsEditorExpanded = true
                                        }
                                        .testTag("customize_dns_button"),
                                ) {
                                    Text(
                                        text = copy.customizeDnsBtn,
                                        color = colors.accentBlue,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }

                        Text(
                            text = copy.dnsPresetsLabel,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textSecondary,
                        )
                        val dnsOptions = remember(copy.dnsAutoPresetLabel) {
                            listOf(DNS_OPTION_AUTO to copy.dnsAutoPresetLabel) +
                                DnsPreset.entries.map { it.key to it.label }
                        }
                        val selectedDnsLabel = when {
                            dnsEditorExpanded -> DnsPreset.CUSTOM.label
                            isAutoDns -> copy.dnsAutoPresetLabel
                            else -> activeDnsPreset.label
                        }
                        SettingsDropdownSelector(
                            selectedLabel = selectedDnsLabel,
                            options = dnsOptions,
                            onSelect = { key ->
                                when (key) {
                                    DNS_OPTION_AUTO -> {
                                        dnsEditorExpanded = false
                                        onSelectAutoDns()
                                    }
                                    DnsPreset.CUSTOM.key -> {
                                        onMarkDnsManual()
                                        draftRemoteDns = core.remoteDns
                                        draftDirectDns = core.directDns
                                        dnsEditorExpanded = true
                                        onClearDnsFeedback()
                                    }
                                    else -> {
                                        val preset = DnsPreset.entries.firstOrNull { it.key == key }
                                        if (preset != null) {
                                            onApplyDnsPreset(preset)
                                            draftRemoteDns = preset.remoteDoh
                                            draftDirectDns = preset.directDns
                                            dnsEditorExpanded = false
                                        }
                                    }
                                }
                            },
                            testTag = "dns_preset_dropdown",
                        )

                        val currentPhase = if (state.vpnState == VpnConnectionState.CONNECTED) {
                            DnsTestPhase.TUNNEL
                        } else {
                            DnsTestPhase.DIRECT
                        }
                        val phaseCacheEntry = if (currentPhase == DnsTestPhase.TUNNEL) {
                            state.dnsAutoCache.tunnel ?: state.dnsAutoCache.direct
                        } else {
                            state.dnsAutoCache.direct ?: state.dnsAutoCache.tunnel
                        }

                        // Compact read-only summary when a preset or Auto is active and custom editor is collapsed
                        if (!dnsEditorExpanded && (isAutoDns || activeDnsPreset != DnsPreset.CUSTOM)) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.surfaceElevated,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (isAutoDns) {
                                        val phaseLabel = if (phaseCacheEntry != null && phaseCacheEntry.timestamp > 0L) {
                                            val lbl = if (phaseCacheEntry.phase == DnsTestPhase.TUNNEL) {
                                                copy.dnsPhaseInTunnel
                                            } else {
                                                copy.dnsPhasePreVpn
                                            }
                                            "$lbl · ${shortTimeFmt.format(Date(phaseCacheEntry.timestamp))}"
                                        } else {
                                            copy.dnsAutoNotTested
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = GalaxyBlue.copy(alpha = 0.14f),
                                            ) {
                                                Text(
                                                    text = "Auto · ${activeDnsPreset.label}",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.accentBlue,
                                                    maxLines = 1,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                                )
                                            }
                                            Text(
                                                text = phaseLabel,
                                                fontFamily = FiraCodeFontFamily,
                                                fontSize = 9.5.sp,
                                                color = colors.textSecondary,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${copy.dnsDohPrefix}: ${core.remoteDns}",
                                        fontFamily = FiraCodeFontFamily,
                                        fontSize = 10.5.sp,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${copy.dnsDirectPrefix}: ${core.directDns}",
                                        fontFamily = FiraCodeFontFamily,
                                        fontSize = 10.5.sp,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        // Test DNS Stability button (adapts to Before VPN / In Tunnel)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = GalaxyBlue.copy(alpha = if (colors.isDark) 0.14f else 0.08f),
                            border = BorderStroke(1.dp, GalaxyBlue.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = !state.dnsTestRunning, onClick = onRunDnsStabilityTest)
                                .testTag("test_dns_stability_button"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (state.dnsTestRunning) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = colors.accentBlue,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Speed,
                                        contentDescription = null,
                                        tint = colors.accentBlue,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        state.dnsTestRunning -> copy.dnsTestingBtn
                                        currentPhase == DnsTestPhase.TUNNEL -> copy.dnsTestBtnInTunnel
                                        else -> copy.dnsTestBtnPreVpn
                                    },
                                    color = colors.accentBlue,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }

                        // Ranked DNS Stability Results List
                        if (phaseCacheEntry != null && phaseCacheEntry.results.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dns_test_results_list"),
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = (if (phaseCacheEntry.phase == DnsTestPhase.TUNNEL) {
                                            copy.dnsPhaseInTunnelFull
                                        } else {
                                            copy.dnsPhasePreVpnFull
                                        }).uppercase(),
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (phaseCacheEntry.timestamp > 0L) {
                                        Text(
                                            text = shortTimeFmt.format(Date(phaseCacheEntry.timestamp)),
                                            fontFamily = FiraCodeFontFamily,
                                            fontSize = 9.5.sp,
                                            color = colors.textSecondary,
                                        )
                                    }
                                }

                                phaseCacheEntry.results.forEachIndexed { idx, res ->
                                    val isWinner = idx == 0 && res.okCount > 0
                                    val isSelected = res.presetKey == activeDnsPreset.key
                                    val (gradeText, gradeColor) = when (res.grade) {
                                        DnsTestGrade.SMOOTH -> copy.dnsGradeSmooth to colors.accentEmerald
                                        DnsTestGrade.STABLE -> copy.dnsGradeStable to colors.accentBlue
                                        DnsTestGrade.UNSTABLE -> copy.dnsGradeUnstable to colors.accentAmber
                                        DnsTestGrade.TIMEOUT -> copy.dnsGradeTimeout to colors.accentRose
                                    }
                                    val metrics = if (res.okCount > 0) {
                                        "${res.avgMs} ms · ±${res.jitterMs} · ${res.okCount}/${res.total}"
                                    } else {
                                        "0/${res.total}"
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) {
                                            GalaxyBlue.copy(alpha = if (colors.isDark) 0.12f else 0.07f)
                                        } else {
                                            colors.surfaceElevated.copy(alpha = if (colors.isDark) 0.6f else 0.85f)
                                        },
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = if (isSelected) GalaxyBlue.copy(alpha = 0.45f) else colors.border.copy(alpha = 0.7f),
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                dnsEditorExpanded = false
                                                onSelectDnsFromTestResult(res.presetKey)
                                            }
                                            .testTag("dns_result_row_${res.presetKey.lowercase()}"),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                ) {
                                                    Text(
                                                        text = res.label,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = colors.textPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    if (isWinner) {
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(5.dp))
                                                                .background(colors.accentEmerald.copy(alpha = 0.15f))
                                                                .padding(horizontal = 5.dp, vertical = 1.dp),
                                                        ) {
                                                            Text(
                                                                text = copy.dnsBestBadge,
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = colors.accentEmerald,
                                                            )
                                                        }
                                                    }
                                                    if (isSelected) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Check,
                                                            contentDescription = null,
                                                            tint = colors.accentBlue,
                                                            modifier = Modifier.size(13.dp),
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = metrics,
                                                    fontFamily = FiraCodeFontFamily,
                                                    fontSize = 10.sp,
                                                    color = colors.textSecondary,
                                                    maxLines = 1,
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(gradeColor.copy(alpha = 0.12f))
                                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                                            ) {
                                                Text(
                                                    text = gradeText,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = gradeColor,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Collapsible Custom DNS Editor
                        AnimatedVisibility(visible = dnsEditorExpanded || (!isAutoDns && activeDnsPreset == DnsPreset.CUSTOM)) {
                            val errField = state.dnsFeedback?.takeIf { it.isError }?.errorField
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SettingsLabeledInput(
                                    label = copy.remoteDnsLabel,
                                    value = draftRemoteDns,
                                    placeholder = "https://cloudflare-dns.com/dns-query",
                                    isError = errField == "remote",
                                    onValueChange = {
                                        draftRemoteDns = it
                                        if (errField == "remote") onClearDnsFeedback()
                                    },
                                    testTag = "remote_dns_input",
                                )
                                SettingsLabeledInput(
                                    label = copy.directDnsLabel,
                                    value = draftDirectDns,
                                    placeholder = "1.1.1.1, 1.0.0.1",
                                    isError = errField == "direct",
                                    onValueChange = {
                                        draftDirectDns = it
                                        if (errField == "direct") onClearDnsFeedback()
                                    },
                                    testTag = "direct_dns_input",
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Info,
                                        contentDescription = null,
                                        tint = colors.accentBlue,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(13.dp),
                                    )
                                    Text(
                                        text = copy.dnsHelperNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Normal,
                                        color = colors.textSecondary,
                                        lineHeight = 15.sp,
                                    )
                                }
                                Button(
                                    onClick = {
                                        val ok = onSaveDns(draftRemoteDns, draftDirectDns)
                                        if (ok && DnsPreset.detect(draftRemoteDns, draftDirectDns) != DnsPreset.CUSTOM) {
                                            dnsEditorExpanded = false
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = GalaxyBlueDeep,
                                        contentColor = Color.White,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("save_dns_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = copy.saveDnsBtn,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }

                        // Inline DNS validation error / save confirmation banner
                        state.dnsFeedback?.let { fb ->
                            val tone = if (fb.isError) colors.accentRose else colors.accentEmerald
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = tone.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, tone.copy(alpha = 0.30f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dns_feedback_banner"),
                            ) {
                                Text(
                                    text = fb.message,
                                    color = tone,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = colors.border)

                    // 4. Split Tunneling (App Filter)
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                SettingsSectionTitle(Icons.Filled.FilterAlt, colors.accentEmerald, copy.splitTunnelLabel)
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.accentBlue.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onLoadInstalledApps()
                                        showAppPicker = true
                                    }
                                    .testTag("open_app_selector_button"),
                            ) {
                                Text(
                                    text = copy.selectAppsBtn,
                                    color = colors.accentBlue,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                )
                            }
                        }

                        Text(
                            text = "${core.selectedAppPackages.size} apps selected",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SettingsChoiceButton(
                                label = copy.splitBypassMode,
                                selected = core.splitTunnelMode == SplitTunnelMode.BYPASS_SELECTED,
                                activeColor = colors.accentEmerald,
                                onClick = { onSetSplitTunnelMode(SplitTunnelMode.BYPASS_SELECTED) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("split_mode_bypass"),
                            )
                            SettingsChoiceButton(
                                label = copy.splitProxyOnlyMode,
                                selected = core.splitTunnelMode == SplitTunnelMode.PROXY_ONLY_SELECTED,
                                activeColor = colors.accentBlue,
                                onClick = { onSetSplitTunnelMode(SplitTunnelMode.PROXY_ONLY_SELECTED) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("split_mode_proxy_only"),
                            )
                        }
                    }

                    HorizontalDivider(color = colors.border)

                    // 5. Core Advanced Settings
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingsSectionTitle(Icons.Filled.Memory, colors.accentViolet, copy.coreSettingsLabel)

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = copy.domainStrategyLabel,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textSecondary,
                            )
                            SettingsDropdownSelector(
                                selectedLabel = when (core.domainStrategy) {
                                    DomainStrategy.IP_IF_NON_MATCH -> copy.domainStrategyDefault
                                    DomainStrategy.AS_IS -> copy.domainStrategyAsIs
                                    DomainStrategy.IP_ON_DEMAND -> copy.domainStrategyOnDemand
                                },
                                options = listOf(
                                    DomainStrategy.IP_IF_NON_MATCH to copy.domainStrategyDefault,
                                    DomainStrategy.AS_IS to copy.domainStrategyAsIs,
                                    DomainStrategy.IP_ON_DEMAND to copy.domainStrategyOnDemand,
                                ),
                                onSelect = onSetDomainStrategy,
                                testTag = "domain_strategy_dropdown",
                            )
                        }

                        SettingsSwitchRow(
                            title = copy.trafficSniffingTitle,
                            subtitle = copy.trafficSniffingDesc,
                            checked = core.enableSniffing,
                            onCheckedChange = onSetSniffing,
                            testTag = "sniffing_switch",
                        )

                        SettingsSwitchRow(
                            title = copy.muxTitle,
                            subtitle = copy.muxDesc,
                            checked = core.enableMux,
                            onCheckedChange = onSetMux,
                            testTag = "mux_switch",
                        )
                    }

                    HorizontalDivider(color = colors.border)

                    // 6. Vibration / Haptic Feedback Toggle
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SettingsSectionTitle(Icons.Filled.Vibration, colors.accentCyan, copy.vibrationTitle)
                        SettingsSwitchRow(
                            title = copy.vibrationTitle,
                            subtitle = copy.vibrationDesc,
                            checked = core.vibrationEnabled,
                            onCheckedChange = onSetVibration,
                            testTag = "vibration_switch",
                        )
                    }

                    HorizontalDivider(color = colors.border)

                    // 7. Theme Selector
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingsSectionTitle(Icons.Filled.Palette, colors.accentAmber, copy.themeLabel)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            SettingsChoiceButton(
                                label = copy.themeLight,
                                icon = Icons.Filled.LightMode,
                                iconTint = colors.accentAmber,
                                selected = state.themeMode == AppThemeMode.LIGHT,
                                activeColor = colors.accentAmber,
                                onClick = { onSetTheme(AppThemeMode.LIGHT) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_light_button"),
                            )
                            SettingsChoiceButton(
                                label = copy.themeDark,
                                icon = Icons.Filled.DarkMode,
                                iconTint = colors.accentIndigo,
                                selected = state.themeMode == AppThemeMode.DARK,
                                activeColor = colors.accentIndigo,
                                onClick = { onSetTheme(AppThemeMode.DARK) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_dark_button"),
                            )
                        }
                    }

                    HorizontalDivider(color = colors.border)

                    // 8. Font Size Selector
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingsSectionTitle(Icons.Filled.FormatSize, colors.accentRose, copy.textSizeLabel)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SettingsChoiceButton(
                                label = copy.fontSmall,
                                selected = state.fontSize == AppFontSize.SMALL,
                                activeColor = colors.accentBlue,
                                onClick = { onSetFontSize(AppFontSize.SMALL) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("font_small_button"),
                            )
                            SettingsChoiceButton(
                                label = copy.fontMedium,
                                selected = state.fontSize == AppFontSize.MEDIUM,
                                activeColor = colors.accentBlue,
                                onClick = { onSetFontSize(AppFontSize.MEDIUM) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("font_medium_button"),
                            )
                            SettingsChoiceButton(
                                label = copy.fontLarge,
                                selected = state.fontSize == AppFontSize.LARGE,
                                activeColor = colors.accentBlue,
                                onClick = { onSetFontSize(AppFontSize.LARGE) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("font_large_button"),
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showAppPicker) {
        SplitTunnelAppPickerDialog(
            apps = state.installedApps,
            isLoading = state.isLoadingApps,
            initialSelected = core.selectedAppPackages,
            copy = copy,
            onRequestLoad = onLoadInstalledApps,
            onSave = { selected ->
                onSaveSelectedApps(selected)
                showAppPicker = false
            },
            onDismiss = { showAppPicker = false },
        )
    }
}

@Composable
private fun SettingsSectionTitle(
    icon: ImageVector,
    tint: Color,
    label: String,
) {
    val colors = GalaxyTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = label.uppercase(),
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.7.sp,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SettingsChoiceButton(
    label: String,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = activeColor,
) {
    val colors = GalaxyTheme.colors
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) activeColor.copy(alpha = 0.12f) else Color.Transparent,
        border = BorderStroke(
            width = if (selected) 1.4.dp else 1.dp,
            color = if (selected) activeColor else colors.border,
        ),
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 7.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = label,
                color = if (selected) activeColor else colors.textPrimary,
                fontSize = 10.5.sp,
                lineHeight = 14.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun <T> SettingsDropdownSelector(
    selectedLabel: String,
    options: List<Pair<T, String>>,
    onSelect: (T) -> Unit,
    testTag: String,
) {
    val colors = GalaxyTheme.colors
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = colors.surfaceElevated,
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
                .clip(RoundedCornerShape(10.dp))
                .clickable { expanded = true },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = selectedLabel,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp),
                )
                Icon(
                    imageVector = Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = colors.bgSecondary,
        ) {
            options.forEach { (value, label) ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary,
                        )
                    },
                    onClick = {
                        onSelect(value)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun SettingsLabeledInput(
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    testTag: String,
    isError: Boolean = false,
) {
    val colors = GalaxyTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = label,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (isError) colors.accentRose else colors.textSecondary,
        )
        GalaxyCompactTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = placeholder,
            singleLine = true,
            isError = isError,
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    val colors = GalaxyTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Normal,
                color = colors.textSecondary,
                lineHeight = 13.5.sp,
            )
        }
        GalaxyCompactSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun SplitTunnelAppPickerDialog(
    apps: List<InstalledAppInfo>,
    isLoading: Boolean,
    initialSelected: Set<String>,
    copy: GalaxyCopy,
    onRequestLoad: () -> Unit,
    onSave: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = GalaxyTheme.colors
    var search by remember { mutableStateOf("") }
    var workingSelection by remember(initialSelected) { mutableStateOf(initialSelected) }

    LaunchedEffect(Unit) {
        onRequestLoad()
    }

    val filtered = remember(apps, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) apps
        else apps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.bgSecondary,
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${copy.selectAppsDialogTitle} (${workingSelection.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Black,
                        color = colors.textPrimary,
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = copy.cancelBtn,
                            tint = colors.textSecondary,
                        )
                    }
                }
                HorizontalDivider(color = colors.border)

                Box(modifier = Modifier.padding(10.dp)) {
                    GalaxyCompactTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = copy.searchAppsPlaceholder,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        modifier = Modifier.testTag("split_tunnel_app_search"),
                    )
                }

                HorizontalDivider(color = colors.border)

                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(min = 200.dp, max = 330.dp)
                        .fillMaxWidth(),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center),
                            color = colors.accentBlue,
                        )
                    } else if (filtered.isEmpty()) {
                        Text(
                            text = "No apps found",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            items(items = filtered, key = { it.packageName }) { app ->
                                val checked = app.packageName in workingSelection
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            workingSelection = if (checked) {
                                                workingSelection - app.packageName
                                            } else {
                                                workingSelection + app.packageName
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (checked) colors.accentPrimary else colors.surfaceElevated)
                                            .border(
                                                width = 1.dp,
                                                color = if (checked) colors.accentPrimary else colors.border,
                                                shape = RoundedCornerShape(6.dp),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (checked) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = colors.onAccentPrimary,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = app.packageName,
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

                HorizontalDivider(color = colors.border)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { workingSelection = emptySet() },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text(copy.clearAllBtn, color = colors.textSecondary, fontSize = 11.5.sp)
                    }
                    Button(
                        onClick = { onSave(workingSelection) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentPrimary,
                            contentColor = colors.onAccentPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("save_split_tunnel_apps_button"),
                    ) {
                        Text(
                            text = copy.saveSelectionBtn,
                            color = colors.onAccentPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
