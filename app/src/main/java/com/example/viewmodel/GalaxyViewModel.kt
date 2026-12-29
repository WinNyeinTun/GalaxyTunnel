package com.example.viewmodel

import android.app.Application
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.PowerManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DnsStabilityTester
import com.example.data.GalaxyPreferences
import com.example.data.GeoIpResolver
import com.example.data.ServerFeedRepository
import com.example.model.AppDestination
import com.example.model.AppFontSize
import com.example.model.AppLanguage
import com.example.model.AppThemeMode
import com.example.model.BuilderProtocol
import com.example.model.BuilderTransport
import com.example.model.BypassMode
import com.example.model.CUSTOM_GROUP_ID
import com.example.model.ConnectionLogEntry
import com.example.model.ConnectionMode
import com.example.model.CoreSettings
import com.example.model.DnsAutoCache
import com.example.model.DnsFeedbackMessage
import com.example.model.DnsMode
import com.example.model.DnsPreset
import com.example.model.DnsTestPhase
import com.example.model.DomainStrategy
import com.example.model.ExitIpState
import com.example.model.ImportStatusMessage
import com.example.model.InstalledAppInfo
import com.example.model.LogCategory
import com.example.model.LogFilter
import com.example.model.LogLevel
import com.example.model.OFFICIAL_GROUP_ID
import com.example.model.PingCacheEntry
import com.example.model.ProtocolBuilderDraft
import com.example.model.ServerGroup
import com.example.model.ServerHealth
import com.example.model.ServerNode
import com.example.model.SplashStepInfo
import com.example.model.SplashStepStatus
import com.example.model.SplitTunnelMode
import com.example.model.StartupPipelineState
import com.example.model.UpdateTone
import com.example.model.VpnConnectionState
import com.example.util.ConfigUriCodec
import com.example.util.HapticFeedbackManager
import com.example.util.HapticStyle
import com.example.util.QrDecoder
import com.example.vpn.GalaxyTunnelVpnService
import com.example.vpn.VpnIpc
import com.example.vpn.formatDuration
import com.example.vpn.formatSpeed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class GalaxyUiState(
    val language: AppLanguage = AppLanguage.MY,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val fontSize: AppFontSize = AppFontSize.MEDIUM,
    val currentDestination: AppDestination = AppDestination.SERVERS,
    val startup: StartupPipelineState = StartupPipelineState(),
    val isOnline: Boolean = true,
    val vpnState: VpnConnectionState = VpnConnectionState.DISCONNECTED,
    val pauseRemainingSeconds: Long = 0L,
    val sessionDuration: String = "00:00:00",
    val downSpeed: String = "0.0 KB/s",
    val upSpeed: String = "0.0 KB/s",
    val sessionDlBytes: Long = 0L,
    val sessionUlBytes: Long = 0L,
    val exitIpState: ExitIpState = ExitIpState.Idle,
    val orbShakeTrigger: Int = 0,
    val orbHintMessage: String? = null,
    val vpnErrorMessage: String? = null,
    val coreVersion: String = "Xray Core",
    val servers: List<ServerNode> = emptyList(),
    val importedConfigs: List<ServerNode> = emptyList(),
    val serverGroups: List<ServerGroup> = emptyList(),
    val activeServerGroupId: String = OFFICIAL_GROUP_ID,
    val importTargetGroupId: String = CUSTOM_GROUP_ID,
    val activeServerIndex: Int = 0,
    val isServerListExpanded: Boolean = true,
    val serverSearchQuery: String = "",
    val sortServersByPing: Boolean = false,
    val pingAllInFlight: Boolean = false,
    val isUpdatingServers: Boolean = false,
    val serverUpdateStatus: String? = null,
    val serverUpdateTone: UpdateTone = UpdateTone.NORMAL,
    // Import Config state
    val importInputText: String = "",
    val importStatus: ImportStatusMessage? = null,
    val isImportingSubscription: Boolean = false,
    val builderDraft: ProtocolBuilderDraft = ProtocolBuilderDraft(),
    val builderExpandTrigger: Int = 0,
    // Settings & Split Tunnel state
    val coreSettings: CoreSettings = CoreSettings(),
    val dnsMode: DnsMode = DnsMode.MANUAL,
    val dnsAutoCache: DnsAutoCache = DnsAutoCache(),
    val dnsTestRunning: Boolean = false,
    val dnsFeedback: DnsFeedbackMessage? = null,
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val isLoadingApps: Boolean = false,
    // Logs & UI feedback
    val logs: List<ConnectionLogEntry> = emptyList(),
    val logFilter: LogFilter = LogFilter.ALL,
    val snackbarMessage: String? = null,
) {
    val activeServer: ServerNode?
        get() = servers.getOrNull(activeServerIndex) ?: servers.firstOrNull()

    fun serversInGroup(groupId: String): List<ServerNode> =
        servers.filter { it.groupId == groupId }

    fun groupDisplayName(groupId: String): String = when (groupId) {
        OFFICIAL_GROUP_ID -> if (language == AppLanguage.MY) "မူရင်း" else "Official"
        CUSTOM_GROUP_ID -> if (language == AppLanguage.MY) "ကိုယ်ပိုင်" else "Custom"
        else -> serverGroups.firstOrNull { it.id == groupId }?.name
            ?: if (language == AppLanguage.MY) "ကိုယ်ပိုင်" else "Custom"
    }

    val filteredServers: List<ServerNode>
        get() {
            val groupNodes = servers.filter { it.groupId == activeServerGroupId }
            val q = serverSearchQuery.trim().lowercase()
            val matched = if (q.isEmpty()) {
                groupNodes
            } else {
                groupNodes.filter { node ->
                    node.name.lowercase().contains(q) ||
                        node.protocol.lowercase().contains(q) ||
                        node.location.lowercase().contains(q) ||
                        node.geo?.country?.lowercase()?.contains(q) == true ||
                        node.geo?.city?.lowercase()?.contains(q) == true ||
                        node.geo?.countryCode?.lowercase()?.contains(q) == true
                }
            }
            if (!sortServersByPing) return matched
            return matched.sortedWith(
                compareBy<ServerNode> { node ->
                    when {
                        (node.health == ServerHealth.ONLINE || node.health == ServerHealth.SLOW) && node.pingMs > 0 -> 0
                        node.health == ServerHealth.UNKNOWN || node.health == ServerHealth.CHECKING -> 1
                        else -> 2
                    }
                }.thenBy { node ->
                    if (node.pingMs > 0) node.pingMs else Int.MAX_VALUE
                }
            )
        }

    val filteredLogs: List<ConnectionLogEntry>
        get() = when (logFilter) {
            LogFilter.ALL -> logs
            LogFilter.VPN -> logs.filter { it.category == LogCategory.VPN }
            LogFilter.NET -> logs.filter { it.category == LogCategory.NET }
            LogFilter.SYS -> logs.filter { it.category == LogCategory.SYS }
        }
}

class GalaxyViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = GalaxyPreferences(application)
    private val feedRepo = ServerFeedRepository(application)
    private val haptics = HapticFeedbackManager(application)

    private val initialGroups = prefs.getServerGroups()
    private val initialActiveGroup = prefs.getActiveGroupId().let { id ->
        if (id == OFFICIAL_GROUP_ID || id == CUSTOM_GROUP_ID || initialGroups.any { it.id == id }) id
        else OFFICIAL_GROUP_ID
    }
    private val initialDnsMode = prefs.getDnsMode()
    private val initialDnsAutoCache = prefs.getDnsAutoCache()
    private val pingCacheMap = prefs.getPingCache().toMutableMap()
    private val pingAllCooldownByGroup = mutableMapOf<String, Long>()

    private val _uiState = MutableStateFlow(
        GalaxyUiState(
            language = prefs.getLanguage(),
            themeMode = prefs.getThemeMode(),
            fontSize = prefs.getFontSize(),
            coreSettings = prefs.getCoreSettings(),
            importedConfigs = normalizeImportedConfigs(prefs.getImportedConfigs(), initialGroups),
            serverGroups = initialGroups,
            activeServerGroupId = initialActiveGroup,
            importTargetGroupId = if (initialActiveGroup == OFFICIAL_GROUP_ID) CUSTOM_GROUP_ID else initialActiveGroup,
            dnsMode = initialDnsMode,
            dnsAutoCache = initialDnsAutoCache,
            isOnline = feedRepo.isNetworkConnected(),
        )
    )
    val uiState: StateFlow<GalaxyUiState> = _uiState.asStateFlow()

    private val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.US)
    private val shortTimeFormatter = SimpleDateFormat("HH:mm", Locale.US)
    private var geoJob: Job? = null
    private var exitIpJob: Job? = null
    private var orbHintJob: Job? = null
    private var dnsFeedbackJob: Job? = null
    private var dnsTunnelCheckJob: Job? = null
    private var exitIpRequestToken: Long = 0L

    private val vpnIpcReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent == null) return
            when (intent.action) {
                VpnIpc.ACTION_STATE_UPDATE -> {
                    val prevState = _uiState.value.vpnState
                    val stateName = intent.getStringExtra(VpnIpc.EXTRA_STATE)
                    val vpnState = runCatching {
                        VpnConnectionState.valueOf(stateName.orEmpty())
                    }.getOrDefault(VpnConnectionState.DISCONNECTED)
                    val durationSec = intent.getLongExtra(VpnIpc.EXTRA_DURATION_SEC, 0L)
                    val downBps = intent.getLongExtra(VpnIpc.EXTRA_DOWN_BPS, 0L)
                    val upBps = intent.getLongExtra(VpnIpc.EXTRA_UP_BPS, 0L)
                    val totalDl = intent.getLongExtra(VpnIpc.EXTRA_TOTAL_DOWN_BYTES, 0L)
                    val totalUl = intent.getLongExtra(VpnIpc.EXTRA_TOTAL_UP_BYTES, 0L)
                    val pauseRemSec = intent.getLongExtra(VpnIpc.EXTRA_PAUSE_REMAINING_SEC, 0L)
                    val err = intent.getStringExtra(VpnIpc.EXTRA_ERROR)
                    _uiState.update { s ->
                        s.copy(
                            vpnState = vpnState,
                            pauseRemainingSeconds = if (vpnState == VpnConnectionState.PAUSED) pauseRemSec else 0L,
                            sessionDuration = formatDuration(durationSec),
                            downSpeed = formatSpeed(downBps),
                            upSpeed = formatSpeed(upBps),
                            sessionDlBytes = if (vpnState == VpnConnectionState.DISCONNECTED || vpnState == VpnConnectionState.PAUSED) 0L else totalDl,
                            sessionUlBytes = if (vpnState == VpnConnectionState.DISCONNECTED || vpnState == VpnConnectionState.PAUSED) 0L else totalUl,
                            exitIpState = if (vpnState == VpnConnectionState.DISCONNECTED || vpnState == VpnConnectionState.PAUSED) ExitIpState.Idle else s.exitIpState,
                            vpnErrorMessage = err ?: if (vpnState == VpnConnectionState.CONNECTED || vpnState == VpnConnectionState.PAUSED) null else s.vpnErrorMessage,
                        )
                    }
                    if (vpnState == VpnConnectionState.CONNECTED && prevState != VpnConnectionState.CONNECTED) {
                        maybeRecheckTunnelDns()
                    } else if ((vpnState == VpnConnectionState.DISCONNECTED || vpnState == VpnConnectionState.PAUSED) && prevState == VpnConnectionState.CONNECTED) {
                        cancelExitIpCheck()
                        dnsTunnelCheckJob?.cancel()
                    }
                }

                VpnIpc.ACTION_LOG_EVENT -> {
                    val level = runCatching {
                        LogLevel.valueOf(intent.getStringExtra(VpnIpc.EXTRA_LOG_LEVEL).orEmpty())
                    }.getOrDefault(LogLevel.INFO)
                    val category = runCatching {
                        LogCategory.valueOf(intent.getStringExtra(VpnIpc.EXTRA_LOG_CATEGORY).orEmpty())
                    }.getOrDefault(LogCategory.VPN)
                    val message = intent.getStringExtra(VpnIpc.EXTRA_LOG_MESSAGE).orEmpty()
                    if (message.isNotBlank()) {
                        addLog(level, category, message)
                    }
                }

                VpnIpc.ACTION_CORE_INFO -> {
                    val rawVer = intent.getStringExtra(VpnIpc.EXTRA_CORE_VERSION).orEmpty().trim()
                    val geoReady = intent.getBooleanExtra(VpnIpc.EXTRA_GEO_READY, true)
                    val coreBadge = when {
                        rawVer.isBlank() -> "Xray Core"
                        rawVer.startsWith("Xray", ignoreCase = true) -> rawVer
                        else -> "Xray $rawVer"
                    }
                    _uiState.update { it.copy(coreVersion = coreBadge) }
                    addLog(
                        LogLevel.OK,
                        LogCategory.SYS,
                        "Core engine ready ($coreBadge, GeoIP/Site: ${if (geoReady) "OK" else "Fallback"}).",
                    )
                }

                VpnIpc.ACTION_PING_RESULT -> {
                    val serverId = intent.getStringExtra(VpnIpc.EXTRA_SERVER_ID).orEmpty()
                    val serverName = intent.getStringExtra(VpnIpc.EXTRA_SERVER_NAME).orEmpty()
                    val delayMs = intent.getLongExtra(VpnIpc.EXTRA_PING_MS, -1L)
                    handleCorePingResult(serverId, serverName, delayMs)
                }
            }
        }
    }

    init {
        registerVpnIpcReceiver()
        runStartupPipeline()
    }

    private fun registerVpnIpcReceiver() {
        val filter = IntentFilter().apply {
            addAction(VpnIpc.ACTION_STATE_UPDATE)
            addAction(VpnIpc.ACTION_LOG_EVENT)
            addAction(VpnIpc.ACTION_CORE_INFO)
            addAction(VpnIpc.ACTION_PING_RESULT)
        }
        ContextCompat.registerReceiver(
            getApplication(),
            vpnIpcReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    override fun onCleared() {
        try {
            getApplication<Application>().unregisterReceiver(vpnIpcReceiver)
        } catch (_: Exception) {
        }
        super.onCleared()
    }

    fun triggerHaptic(style: HapticStyle = HapticStyle.LIGHT_TAP) {
        haptics.perform(_uiState.value.coreSettings.vibrationEnabled, style)
    }

    private fun runStartupPipeline() {
        viewModelScope.launch {
            val startTime = System.currentTimeMillis()
            val online = feedRepo.isNetworkConnected()
            _uiState.update {
                it.copy(
                    isOnline = online,
                    startup = it.startup.copy(
                        progress = 0.14f,
                        statusTextMy = "ချိတ်ဆက်မှု စစ်ဆေးနေသည်...",
                        statusTextEn = "Checking connection...",
                        coreStep = SplashStepInfo(SplashStepStatus.ACTIVE, "Init"),
                    ),
                )
            }

            // Initialize Xray Core & Geo assets inside isolated :xray process
            GalaxyTunnelVpnService.requestCoreInit(getApplication())
            delay(220)
            val mode = _uiState.value.coreSettings.connectionMode.key
            val coreBadge = _uiState.value.coreVersion
            addLog(
                LogLevel.OK,
                LogCategory.SYS,
                "Galaxy Tunnel initialized ($coreBadge, Mode: $mode).",
            )

            _uiState.update {
                it.copy(
                    startup = it.startup.copy(
                        progress = 0.30f,
                        statusTextMy = "အချက်အလက်များ စစ်ဆေးနေသည်...",
                        statusTextEn = "Checking info...",
                        coreStep = SplashStepInfo(SplashStepStatus.DONE, coreBadge),
                        syncStep = SplashStepInfo(
                            SplashStepStatus.ACTIVE,
                            if (online) "Syncing" else "Offline",
                        ),
                    ),
                )
            }

            val customNodes = normalizeImportedConfigs(prefs.getImportedConfigs(), _uiState.value.serverGroups)
            val fetchedNodes = if (online) {
                val result = feedRepo.fetchRemoteServers(isStartup = true) { ratio ->
                    val progress = 0.28f + ratio * 0.37f
                    _uiState.update { state ->
                        state.copy(
                            startup = state.startup.copy(
                                progress = progress.coerceAtMost(0.66f),
                                statusTextMy = "ဆာဗာစာရင်း ရယူနေသည်...",
                                statusTextEn = "Checking server list...",
                            )
                        )
                    }
                }
                result.getOrNull()?.also { remote ->
                    prefs.saveCachedRemoteServers(remote)
                }
            } else {
                null
            }

            val effectiveRemote = (fetchedNodes ?: prefs.getCachedRemoteServers())
                .map { it.copy(groupId = OFFICIAL_GROUP_ID) }
            val merged = applyPingCache(applyGeoCache(effectiveRemote + customNodes))
            val savedSelected = prefs.getSelectedConfig()
            val selectedIdx = merged.indexOfFirst { it.config == savedSelected }.takeIf { it >= 0 } ?: 0

            val syncSuccess = fetchedNodes != null
            val syncDetail = if (syncSuccess) {
                "${effectiveRemote.size} Nodes"
            } else {
                "${merged.size} Cached"
            }

            addLog(
                if (syncSuccess) LogLevel.OK else LogLevel.WARN,
                LogCategory.NET,
                if (syncSuccess) {
                    "Server feed synced (${effectiveRemote.size} remote, ${customNodes.size} custom)."
                } else {
                    "Using cached server list (${merged.size} node(s))."
                },
            )

            val nowStr = shortTimeFormatter.format(Date())
            val lang = _uiState.value.language
            val syncStatusMsg = when {
                syncSuccess -> if (lang == AppLanguage.MY) {
                    "${effectiveRemote.size} ဆာဗာ ရရှိ · $nowStr တွင် အပ်ဒိတ်လုပ်ပြီး"
                } else {
                    "${effectiveRemote.size} servers available · Updated $nowStr"
                }
                !online -> if (lang == AppLanguage.MY) {
                    "Offline Mode — သိမ်းဆည်းထားသော ဆာဗာများကို သုံးနေသည်"
                } else {
                    "Offline mode — using saved servers"
                }
                else -> if (lang == AppLanguage.MY) {
                    "Cache ဆာဗာစာရင်းကို အသုံးပြုနေသည်"
                } else {
                    "Using cached server list"
                }
            }

            _uiState.update {
                it.copy(
                    servers = merged,
                    importedConfigs = customNodes,
                    activeServerIndex = selectedIdx,
                    serverUpdateStatus = syncStatusMsg,
                    serverUpdateTone = if (syncSuccess) UpdateTone.SUCCESS else UpdateTone.NORMAL,
                    startup = it.startup.copy(
                        progress = 0.68f,
                        statusTextMy = if (syncSuccess) {
                            "${effectiveRemote.size} ဆာဗာ ရရှိပြီးပါပြီ"
                        } else {
                            "Cache ဆာဗာစာရင်းကို အသုံးပြုနေသည်"
                        },
                        statusTextEn = if (syncSuccess) {
                            "Loaded ${effectiveRemote.size} nodes"
                        } else {
                            "Using cached server list"
                        },
                        syncStep = SplashStepInfo(
                            if (syncSuccess) SplashStepStatus.DONE else SplashStepStatus.WARN,
                            syncDetail,
                        ),
                    ),
                )
            }

            if (online && merged.isNotEmpty()) {
                val activeNode = merged[selectedIdx]
                val nowMs = System.currentTimeMillis()
                val ageMs = if (activeNode.pingTestedAt > 0L) nowMs - activeNode.pingTestedAt else Long.MAX_VALUE
                if (activeNode.pingMs > 0 && ageMs < STARTUP_ACTIVE_PING_TTL_MS) {
                    val detail = "${activeNode.pingMs} ms (cached)"
                    addLog(LogLevel.OK, LogCategory.NET, "Startup using cached latency [${activeNode.name}]: $detail")
                    _uiState.update {
                        it.copy(
                            startup = it.startup.copy(
                                progress = 0.96f,
                                statusTextMy = "Cache လိုင်းအခြေအနေ အသင့်ရှိ (${activeNode.pingMs} ms)",
                                statusTextEn = "Cached latency ready (${activeNode.pingMs} ms)",
                                pingStep = SplashStepInfo(SplashStepStatus.DONE, "${activeNode.pingMs} ms"),
                            ),
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            startup = it.startup.copy(
                                progress = 0.80f,
                                statusTextMy = "ဆာဗာလိုင်း စစ်ဆေးနေသည်...",
                                statusTextEn = "Checking node latency...",
                                pingStep = SplashStepInfo(SplashStepStatus.ACTIVE, "Testing"),
                            ),
                        )
                    }

                    val pingRes = withTimeoutOrNull(1800L) {
                        feedRepo.measureTcpLatency(activeNode, timeoutMs = 1700)
                    }

                    if (pingRes != null) {
                        val testedAt = System.currentTimeMillis()
                        savePingCacheEntry(activeNode, pingRes.pingMs, pingRes.health, testedAt)
                        updateServerAt(selectedIdx) {
                            it.copy(health = pingRes.health, pingMs = pingRes.pingMs, pingTestedAt = testedAt)
                        }
                    }

                    val pingDetail = when {
                        pingRes != null && pingRes.pingMs > 0 -> "${pingRes.pingMs} ms"
                        pingRes?.health == ServerHealth.OFFLINE -> "Timeout"
                        else -> "Ready"
                    }
                    addLog(
                        if (pingRes != null && pingRes.pingMs > 0) LogLevel.OK else LogLevel.WARN,
                        LogCategory.NET,
                        "Startup latency check [${activeNode.name}]: $pingDetail",
                    )

                    _uiState.update {
                        it.copy(
                            startup = it.startup.copy(
                                progress = 0.96f,
                                statusTextMy = "လိုင်းစစ်ဆေးပြီး ($pingDetail)",
                                statusTextEn = "Node ready ($pingDetail)",
                                pingStep = SplashStepInfo(
                                    if (pingRes != null && pingRes.pingMs > 0) {
                                        SplashStepStatus.DONE
                                    } else {
                                        SplashStepStatus.WARN
                                    },
                                    pingDetail,
                                ),
                            ),
                        )
                    }
                }
            } else {
                val skipDetail = if (!online) "Offline" else "No Node"
                _uiState.update {
                    it.copy(
                        startup = it.startup.copy(
                            progress = 0.96f,
                            statusTextMy = "သိမ်းထားသော ဆာဗာများဖြင့် ဝင်မည်",
                            statusTextEn = "Using saved nodes",
                            pingStep = SplashStepInfo(SplashStepStatus.WARN, skipDetail),
                        ),
                    )
                }
            }

            val elapsed = System.currentTimeMillis() - startTime
            if (elapsed < 900L) delay(900L - elapsed)

            _uiState.update {
                it.copy(
                    startup = it.startup.copy(
                        progress = 1f,
                        isLaunching = false,
                        statusTextMy = "စတင်ပျံသန်းနေပါပြီ...",
                        statusTextEn = "Launching...",
                    ),
                )
            }
            delay(180L)
            _uiState.update {
                it.copy(startup = it.startup.copy(isLaunching = true))
            }
            delay(680L)
            _uiState.update {
                it.copy(startup = it.startup.copy(isVisible = false))
            }

            // Per-device ping cache protects Cloudflare Workers: no auto ping-all sweep on startup.
            if (online && _uiState.value.servers.isNotEmpty()) {
                resolveAllServerLocations()
            }
        }
    }

    // === NAVIGATION & APPEARANCE ===

    fun setLanguage(language: AppLanguage) {
        triggerHaptic(HapticStyle.LIGHT_TAP)
        prefs.setLanguage(language)
        _uiState.update { it.copy(language = language) }
    }

    fun setThemeMode(mode: AppThemeMode) {
        triggerHaptic(HapticStyle.LIGHT_TAP)
        prefs.setThemeMode(mode)
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun setFontSize(size: AppFontSize) {
        triggerHaptic(HapticStyle.LIGHT_TAP)
        prefs.setFontSize(size)
        _uiState.update { it.copy(fontSize = size) }
    }

    fun navigateTo(destination: AppDestination) {
        if (_uiState.value.currentDestination != destination) {
            triggerHaptic(HapticStyle.LIGHT_TAP)
        }
        _uiState.update { it.copy(currentDestination = destination) }
    }

    // === SERVERS & PING ===

    fun toggleServerListExpanded() {
        triggerHaptic(HapticStyle.LIGHT_TAP)
        _uiState.update { it.copy(isServerListExpanded = !it.isServerListExpanded) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(serverSearchQuery = query) }
    }

    fun selectServer(server: ServerNode) {
        val index = _uiState.value.servers.indexOfFirst { it.id == server.id }
        if (index == -1) return
        val wasConnected = _uiState.value.vpnState == VpnConnectionState.CONNECTED
        val sameServer = _uiState.value.activeServer?.id == server.id
        triggerHaptic(HapticStyle.MEDIUM_CLICK)
        prefs.setSelectedConfig(server.config)
        _uiState.update { it.copy(activeServerIndex = index, vpnErrorMessage = null) }
        addLog(LogLevel.INFO, LogCategory.VPN, "Selected node: ${server.name} (${server.protocol})")

        if (wasConnected && !sameServer) {
            GalaxyTunnelVpnService.start(
                getApplication(),
                server.name,
                server.config,
                _uiState.value.coreSettings,
            )
        }
    }

    fun toggleSortByPing() {
        triggerHaptic(HapticStyle.LIGHT_TAP)
        _uiState.update { it.copy(sortServersByPing = !it.sortServersByPing) }
    }

    // === SERVER GROUPS ===

    fun switchServerGroup(groupId: String) {
        triggerHaptic(HapticStyle.LIGHT_TAP)
        val safeId = groupId.ifBlank { OFFICIAL_GROUP_ID }
        prefs.setActiveGroupId(safeId)
        _uiState.update {
            it.copy(
                activeServerGroupId = safeId,
                importTargetGroupId = if (safeId == OFFICIAL_GROUP_ID) CUSTOM_GROUP_ID else safeId,
            )
        }
    }

    fun setImportTargetGroup(groupId: String) {
        val safeId = groupId.ifBlank { CUSTOM_GROUP_ID }
        _uiState.update { it.copy(importTargetGroupId = safeId) }
    }

    fun navigateToImportForGroup(groupId: String) {
        triggerHaptic(HapticStyle.LIGHT_TAP)
        val safeId = if (groupId == OFFICIAL_GROUP_ID) CUSTOM_GROUP_ID else groupId
        _uiState.update {
            it.copy(
                importTargetGroupId = safeId,
                currentDestination = AppDestination.IMPORT,
            )
        }
    }

    fun createServerGroup(rawName: String): Pair<Boolean, String> {
        val name = rawName.trim()
        val isMy = _uiState.value.language == AppLanguage.MY
        if (name.isEmpty()) {
            return false to (if (isMy) "Group နာမည်လေး ရိုက်ထည့်ပါ။" else "Please enter a group name.")
        }
        val lower = name.lowercase()
        val duplicate = lower == OFFICIAL_GROUP_ID ||
            lower == CUSTOM_GROUP_ID ||
            lower == "မူရင်း" ||
            lower == "ကိုယ်ပိုင်" ||
            _uiState.value.serverGroups.any { it.name.lowercase() == lower }
        if (duplicate) {
            return false to (if (isMy) "ဒီနာမည်နဲ့ Group ရှိပြီးသားဖြစ်နေပါတယ်။" else "A group with this name already exists.")
        }
        val newGroup = ServerGroup(id = "grp-${System.currentTimeMillis()}", name = name)
        val updatedGroups = _uiState.value.serverGroups + newGroup
        prefs.saveServerGroups(updatedGroups)
        prefs.setActiveGroupId(newGroup.id)
        _uiState.update {
            it.copy(
                serverGroups = updatedGroups,
                activeServerGroupId = newGroup.id,
                importTargetGroupId = newGroup.id,
            )
        }
        triggerHaptic(HapticStyle.MEDIUM_CLICK)
        addLog(LogLevel.OK, LogCategory.SYS, "Created server group: $name")
        return true to (if (isMy) "\"$name\" Group ဖန်တီးပြီးပါပြီ။" else "Created group \"$name\".")
    }

    fun deleteServerGroup(groupId: String): String? {
        val currentGroups = _uiState.value.serverGroups
        val target = currentGroups.firstOrNull { it.id == groupId } ?: return null
        val updatedGroups = currentGroups.filterNot { it.id == groupId }
        prefs.saveServerGroups(updatedGroups)

        val updatedCustom = _uiState.value.importedConfigs.map { node ->
            if (node.groupId == groupId) node.copy(groupId = CUSTOM_GROUP_ID) else node
        }
        prefs.saveImportedConfigs(updatedCustom)

        val updatedServers = _uiState.value.servers.map { node ->
            if (node.groupId == groupId) node.copy(groupId = CUSTOM_GROUP_ID) else node
        }
        val nextActive = if (_uiState.value.activeServerGroupId == groupId) {
            if (updatedServers.any { it.groupId == CUSTOM_GROUP_ID }) CUSTOM_GROUP_ID else OFFICIAL_GROUP_ID
        } else {
            _uiState.value.activeServerGroupId
        }
        val nextTarget = if (_uiState.value.importTargetGroupId == groupId) CUSTOM_GROUP_ID else _uiState.value.importTargetGroupId
        prefs.setActiveGroupId(nextActive)
        _uiState.update {
            it.copy(
                serverGroups = updatedGroups,
                importedConfigs = updatedCustom,
                servers = updatedServers,
                activeServerGroupId = nextActive,
                importTargetGroupId = nextTarget,
            )
        }
        triggerHaptic(HapticStyle.MEDIUM_CLICK)
        val isMy = _uiState.value.language == AppLanguage.MY
        addLog(LogLevel.INFO, LogCategory.SYS, "Deleted server group: ${target.name}")
        return if (isMy) {
            "\"${target.name}\" ကို ဖျက်ပြီး Config များကို \"ကိုယ်ပိုင်\" Tab သို့ ရွှေ့ပြီးပါပြီ။"
        } else {
            "Deleted \"${target.name}\"; configs moved to Custom."
        }
    }

    fun manualPingAllActiveGroup() {
        if (_uiState.value.pingAllInFlight) return
        val isMy = _uiState.value.language == AppLanguage.MY
        if (!_uiState.value.isOnline) {
            _uiState.update {
                it.copy(
                    serverUpdateTone = UpdateTone.ERROR,
                    serverUpdateStatus = if (isMy) {
                        "အင်တာနက်မရှိသေးလို့ Ping စစ်မရပါ"
                    } else {
                        "Cannot ping while offline"
                    },
                )
            }
            return
        }
        val groupId = _uiState.value.activeServerGroupId
        val groupNodes = _uiState.value.serversInGroup(groupId)
        if (groupNodes.isEmpty()) {
            _uiState.update {
                it.copy(
                    serverUpdateTone = UpdateTone.ERROR,
                    serverUpdateStatus = if (isMy) {
                        "ဒီ Group ထဲမှာ ဆာဗာ မရှိသေးပါ"
                    } else {
                        "No servers in this group yet"
                    },
                )
            }
            return
        }
        val lastSweep = pingAllCooldownByGroup[groupId] ?: 0L
        val remainingMs = PING_ALL_COOLDOWN_MS - (System.currentTimeMillis() - lastSweep)
        if (remainingMs > 0L) {
            val waitSec = ((remainingMs + 999L) / 1000L).toInt()
            _uiState.update {
                it.copy(
                    serverUpdateTone = UpdateTone.NORMAL,
                    serverUpdateStatus = if (isMy) {
                        "ခဏစောင့်ပြီးမှ ထပ်စစ်ပါ (${waitSec}s)"
                    } else {
                        "Please wait ${waitSec}s before pinging again"
                    },
                )
            }
            return
        }
        triggerHaptic(HapticStyle.MEDIUM_CLICK)
        pingAllCooldownByGroup[groupId] = System.currentTimeMillis()
        sweepServerHealth(targetGroupId = groupId)
    }

    fun selectFastestServer() {
        triggerHaptic(HapticStyle.MEDIUM_CLICK)
        viewModelScope.launch {
            val state = _uiState.value
            val isMy = state.language == AppLanguage.MY
            val groupId = state.activeServerGroupId
            val groupNodes = state.serversInGroup(groupId)
            if (groupNodes.isEmpty()) {
                _uiState.update {
                    it.copy(
                        serverUpdateTone = UpdateTone.ERROR,
                        serverUpdateStatus = if (isMy) {
                            "ဒီ Group ထဲမှာ ဆာဗာ မရှိသေးပါ"
                        } else {
                            "No servers in this group yet"
                        },
                    )
                }
                return@launch
            }
            val now = System.currentTimeMillis()
            val hasFreshCached = groupNodes.any { node ->
                node.pingMs > 0 &&
                    (node.health == ServerHealth.ONLINE || node.health == ServerHealth.SLOW) &&
                    node.pingTestedAt > 0L && (now - node.pingTestedAt) < FASTEST_CACHE_TTL_MS
            }
            if (!hasFreshCached && state.isOnline) {
                sweepServerHealthAndAwait(targetGroupId = groupId)
            }
            val latest = _uiState.value
            val best = latest.serversInGroup(groupId)
                .filter {
                    (it.health == ServerHealth.ONLINE || it.health == ServerHealth.SLOW) && it.pingMs > 0
                }
                .minByOrNull { it.pingMs }
            if (best == null) {
                _uiState.update {
                    it.copy(
                        serverUpdateTone = UpdateTone.ERROR,
                        serverUpdateStatus = if (isMy) {
                            "Ping အမြန်ဆုံးဆာဗာ မတွေ့သေးပါ"
                        } else {
                            "No reachable server with ping yet"
                        },
                    )
                }
                return@launch
            }
            val idx = latest.servers.indexOfFirst { it.id == best.id }
            if (idx == -1) return@launch
            val wasConnected = latest.vpnState == VpnConnectionState.CONNECTED
            val sameServer = latest.activeServer?.id == best.id
            prefs.setSelectedConfig(best.config)
            val ageHint = formatPingAgeShort(best.pingTestedAt, latest.language)
            val suffix = if (ageHint.isNotEmpty()) " · $ageHint" else ""
            _uiState.update { s ->
                s.copy(
                    activeServerIndex = idx,
                    vpnErrorMessage = null,
                    serverUpdateTone = UpdateTone.SUCCESS,
                    serverUpdateStatus = if (s.language == AppLanguage.MY) {
                        "အမြန်ဆုံးရွေးပြီး: ${best.name} (${best.pingMs} ms$suffix)"
                    } else {
                        "Fastest selected: ${best.name} (${best.pingMs} ms$suffix)"
                    },
                )
            }
            addLog(LogLevel.OK, LogCategory.NET, "Fastest server selected: ${best.name} (${best.pingMs} ms).")
            if (wasConnected && !sameServer) {
                GalaxyTunnelVpnService.start(
                    getApplication(),
                    best.name,
                    best.config,
                    _uiState.value.coreSettings,
                )
            }
        }
    }

    fun checkRealExitIp(initialDelayMs: Long = 0L) {
        val token = ++exitIpRequestToken
        exitIpJob?.cancel()
        exitIpJob = viewModelScope.launch {
            _uiState.update { it.copy(exitIpState = ExitIpState.Checking) }
            if (initialDelayMs > 0L) delay(initialDelayMs)
            if (token != exitIpRequestToken || _uiState.value.vpnState != VpnConnectionState.CONNECTED) {
                return@launch
            }
            val info = GeoIpResolver.fetchRealExitIp()
            if (token != exitIpRequestToken || _uiState.value.vpnState != VpnConnectionState.CONNECTED) {
                return@launch
            }
            if (info != null) {
                _uiState.update { it.copy(exitIpState = ExitIpState.Verified(info)) }
                val placeLabel = if (info.place.isNotEmpty()) " (${info.place})" else ""
                val orgLabel = if (info.org.isNotEmpty()) " · ${info.org}" else ""
                addLog(LogLevel.OK, LogCategory.NET, "Exit IP verified: ${info.ip}$placeLabel$orgLabel")
            } else {
                _uiState.update { it.copy(exitIpState = ExitIpState.Unavailable) }
                addLog(LogLevel.WARN, LogCategory.NET, "Exit IP lookup unavailable.")
            }
        }
    }

    private fun cancelExitIpCheck() {
        exitIpRequestToken++
        exitIpJob?.cancel()
        exitIpJob = null
        _uiState.update { it.copy(exitIpState = ExitIpState.Idle) }
    }

    fun triggerOfflineBlockedFeedback() {
        triggerHaptic(HapticStyle.HEAVY_ACTION)
        val msg = if (_uiState.value.language == AppLanguage.MY) {
            "အင်တာနက် မချိတ်ဆက်ရသေးပါ။ Wi-Fi သို့မဟုတ် Mobile Data ဖွင့်ပါ။"
        } else {
            "Device is offline. Enable Wi-Fi or Mobile Data first."
        }
        showTemporaryOrbHint(msg)
        addLog(LogLevel.WARN, LogCategory.NET, "Blocked VPN connect attempt while device is offline.")
    }

    private fun showTemporaryOrbHint(message: String) {
        orbHintJob?.cancel()
        _uiState.update {
            it.copy(
                orbShakeTrigger = it.orbShakeTrigger + 1,
                orbHintMessage = message,
            )
        }
        orbHintJob = viewModelScope.launch {
            delay(2400L)
            _uiState.update { it.copy(orbHintMessage = null) }
        }
    }

    fun startTunnelNow() {
        val online = feedRepo.isNetworkConnected()
        if (!online) {
            _uiState.update { it.copy(isOnline = false) }
            triggerOfflineBlockedFeedback()
            return
        }
        _uiState.update { it.copy(isOnline = true) }
        val active = _uiState.value.activeServer
        if (active == null) {
            notifyNoServerSelected()
            return
        }
        _uiState.update { it.copy(vpnErrorMessage = null, sessionDlBytes = 0L, sessionUlBytes = 0L) }
        GalaxyTunnelVpnService.start(
            getApplication(),
            active.name,
            active.config,
            _uiState.value.coreSettings,
        )
    }

    fun pauseTunnel(durationSeconds: Long) {
        triggerHaptic(HapticStyle.MEDIUM_CLICK)
        if (_uiState.value.vpnState != VpnConnectionState.CONNECTED) return
        cancelExitIpCheck()
        _uiState.update { it.copy(vpnErrorMessage = null) }
        GalaxyTunnelVpnService.pause(getApplication(), durationSeconds)
    }

    fun resumeTunnelNow() {
        triggerHaptic(HapticStyle.HEAVY_ACTION)
        val online = feedRepo.isNetworkConnected()
        if (!online) {
            _uiState.update { it.copy(isOnline = false) }
            triggerOfflineBlockedFeedback()
            return
        }
        _uiState.update { it.copy(isOnline = true, vpnErrorMessage = null) }
        GalaxyTunnelVpnService.resume(getApplication())
    }

    fun stopTunnelNow() {
        cancelExitIpCheck()
        _uiState.update { it.copy(vpnErrorMessage = null, pauseRemainingSeconds = 0L) }
        GalaxyTunnelVpnService.stop(getApplication())
    }

    fun notifyNoServerSelected() {
        val msg = if (_uiState.value.language == AppLanguage.MY) {
            "ချိတ်ဆက်ရန် ဆာဗာတစ်ခု အရင်ရွေးချယ်ပါ။"
        } else {
            "Please select or import a server first."
        }
        showTemporaryOrbHint(msg)
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    fun onVpnPermissionDenied() {
        addLog(LogLevel.WARN, LogCategory.VPN, "VPN permission request was declined by user.")
        val msg = if (_uiState.value.language == AppLanguage.MY) {
            "VPN ချိတ်ဆက်ရန် ခွင့်ပြုချက် (OK) ပေးဖို့ လိုအပ်ပါသည်။"
        } else {
            "VPN permission is required to start Galaxy Tunnel."
        }
        _uiState.update { it.copy(vpnErrorMessage = msg) }
    }

    fun dismissVpnError() {
        _uiState.update { it.copy(vpnErrorMessage = null) }
    }

    fun refreshServersManually() {
        if (_uiState.value.isUpdatingServers) return
        triggerHaptic(HapticStyle.MEDIUM_CLICK)
        viewModelScope.launch {
            val lang = _uiState.value.language
            _uiState.update {
                it.copy(
                    isUpdatingServers = true,
                    serverUpdateTone = UpdateTone.NORMAL,
                    serverUpdateStatus = if (lang == AppLanguage.MY) {
                        "GitHub မှ ဆာဗာအသစ်များ ရယူနေသည်..."
                    } else {
                        "Fetching latest servers from GitHub..."
                    },
                )
            }
            addLog(LogLevel.INFO, LogCategory.NET, "Manual server feed update started...")

            val online = feedRepo.isNetworkConnected()
            if (!online) {
                _uiState.update {
                    it.copy(
                        isOnline = false,
                        isUpdatingServers = false,
                        serverUpdateTone = UpdateTone.ERROR,
                        serverUpdateStatus = if (it.language == AppLanguage.MY) {
                            "Offline Mode — သိမ်းဆည်းထားသော ဆာဗာများကို သုံးနေသည်"
                        } else {
                            "Offline mode — using saved servers"
                        },
                    )
                }
                addLog(LogLevel.WARN, LogCategory.NET, "Manual update skipped: device is offline.")
                return@launch
            }

            val result = feedRepo.fetchRemoteServers(isStartup = false)
            result.onSuccess { remoteNodes ->
                prefs.saveCachedRemoteServers(remoteNodes)
                val customNodes = _uiState.value.importedConfigs
                val currentConfig = _uiState.value.activeServer?.config ?: prefs.getSelectedConfig()
                val officialNodes = remoteNodes.map { it.copy(groupId = OFFICIAL_GROUP_ID) }
                val merged = applyPingCache(applyGeoCache(officialNodes + customNodes))
                val newIdx = merged.indexOfFirst { it.config == currentConfig }.takeIf { it >= 0 } ?: 0
                val nowStr = shortTimeFormatter.format(Date())

                _uiState.update { state ->
                    state.copy(
                        isOnline = true,
                        isUpdatingServers = false,
                        servers = merged,
                        activeServerIndex = newIdx,
                        serverUpdateTone = UpdateTone.SUCCESS,
                        serverUpdateStatus = if (state.language == AppLanguage.MY) {
                            "${remoteNodes.size} ဆာဗာ ရရှိ · $nowStr တွင် အပ်ဒိတ်လုပ်ပြီး"
                        } else {
                            "${remoteNodes.size} servers available · Updated $nowStr"
                        },
                    )
                }
                addLog(
                    LogLevel.OK,
                    LogCategory.NET,
                    "Server feed synced (${remoteNodes.size} remote, ${customNodes.size} custom).",
                )
                // Manual Ping All protects Cloudflare Workers: no auto sweep after feed refresh.
                resolveAllServerLocations()
            }.onFailure { err ->
                _uiState.update { state ->
                    state.copy(
                        isUpdatingServers = false,
                        serverUpdateTone = UpdateTone.ERROR,
                        serverUpdateStatus = if (state.language == AppLanguage.MY) {
                            "ဆာဗာရယူမရပါ · လက်ရှိစာရင်းကို ဆက်သုံးနေသည်"
                        } else {
                            "Update failed · keeping current server list"
                        },
                    )
                }
                addLog(
                    LogLevel.WARN,
                    LogCategory.NET,
                    "Server feed fetch failed (${err.message ?: "network error"}).",
                )
            }
        }
    }

    fun checkConnectivityAndRetry() {
        triggerHaptic(HapticStyle.LIGHT_TAP)
        viewModelScope.launch {
            val reachable = feedRepo.checkInternetReachable()
            _uiState.update { state ->
                state.copy(
                    isOnline = reachable,
                    serverUpdateTone = if (reachable) UpdateTone.SUCCESS else UpdateTone.ERROR,
                    serverUpdateStatus = if (reachable) {
                        if (state.language == AppLanguage.MY) {
                            "အင်တာနက် ချိတ်ဆက်မှု အဆင်ပြေပါသည်"
                        } else {
                            "Internet is available"
                        }
                    } else {
                        if (state.language == AppLanguage.MY) {
                            "အင်တာနက် မရပါ · သိမ်းထားသော ဆာဗာများကို ဆက်သုံးနေသည်"
                        } else {
                            "Internet unavailable · using saved configs"
                        }
                    },
                )
            }
            addLog(
                if (reachable) LogLevel.OK else LogLevel.WARN,
                LogCategory.NET,
                if (reachable) "Connectivity verified (Online)." else "Connectivity check failed (Offline).",
            )
            if (reachable) {
                resolveAllServerLocations()
            }
        }
    }

    fun pingServer(server: ServerNode) {
        triggerHaptic(HapticStyle.LIGHT_TAP)
        val index = _uiState.value.servers.indexOfFirst { it.id == server.id }
        if (index == -1) return

        updateServerAt(index) { it.copy(health = ServerHealth.CHECKING, pingMs = 0) }
        GalaxyTunnelVpnService.requestServerPing(
            getApplication(),
            server.id,
            server.name,
            server.config,
        )
    }

    private fun handleCorePingResult(serverId: String, serverName: String, xrayDelayMs: Long) {
        viewModelScope.launch {
            val index = _uiState.value.servers.indexOfFirst { it.id == serverId }
            if (index == -1) return@launch
            val server = _uiState.value.servers[index]
            val testedAt = System.currentTimeMillis()

            if (xrayDelayMs > 0L) {
                val ms = xrayDelayMs.toInt()
                val health = if (ms < 850) ServerHealth.ONLINE else ServerHealth.SLOW
                savePingCacheEntry(server, ms, health, testedAt)
                updateServerAt(index) { it.copy(health = health, pingMs = ms, pingTestedAt = testedAt) }
                addLog(LogLevel.OK, LogCategory.NET, "Xray Real Delay [$serverName]: $ms ms")
            } else if (xrayDelayMs == -1L) {
                savePingCacheEntry(server, 0, ServerHealth.OFFLINE, testedAt)
                updateServerAt(index) { it.copy(health = ServerHealth.OFFLINE, pingMs = 0, pingTestedAt = testedAt) }
                addLog(LogLevel.WARN, LogCategory.NET, "Xray Real Delay [$serverName]: Timeout / Offline")
            } else {
                val tcpResult = feedRepo.measureTcpLatency(server)
                val ts = System.currentTimeMillis()
                savePingCacheEntry(server, tcpResult.pingMs, tcpResult.health, ts)
                updateServerAt(index) { it.copy(health = tcpResult.health, pingMs = tcpResult.pingMs, pingTestedAt = ts) }
                addLog(
                    if (tcpResult.pingMs > 0) LogLevel.OK else LogLevel.WARN,
                    LogCategory.NET,
                    "TCP Ping [$serverName]: ${if (tcpResult.pingMs > 0) "${tcpResult.pingMs} ms" else "Offline"}",
                )
            }
        }
    }

    private fun sweepServerHealth(targetGroupId: String? = null, skipIndex: Int = -1) {
        viewModelScope.launch {
            sweepServerHealthAndAwait(targetGroupId = targetGroupId, skipIndex = skipIndex)
        }
    }

    private suspend fun sweepServerHealthAndAwait(targetGroupId: String? = null, skipIndex: Int = -1) {
        if (_uiState.value.pingAllInFlight) return
        val snapshot = _uiState.value.servers
        if (snapshot.isEmpty()) return

        val indicesToCheck = snapshot.indices.filter { idx ->
            val node = snapshot[idx]
            if (targetGroupId != null && node.groupId != targetGroupId) return@filter false
            if (idx == skipIndex) {
                val existing = node.health
                existing == ServerHealth.UNKNOWN || existing == ServerHealth.CHECKING
            } else {
                true
            }
        }
        if (indicesToCheck.isEmpty()) return

        val groupCount = indicesToCheck.size
        _uiState.update { state ->
            val updated = state.servers.mapIndexed { idx, node ->
                if (idx in indicesToCheck) {
                    node.copy(health = ServerHealth.CHECKING, pingMs = 0)
                } else {
                    node
                }
            }
            state.copy(
                servers = updated,
                pingAllInFlight = true,
                serverUpdateTone = UpdateTone.NORMAL,
                serverUpdateStatus = if (state.language == AppLanguage.MY) {
                    "$groupCount ဆာဗာ၏ အခြေအနေကို စစ်ဆေးနေသည်..."
                } else {
                    "Checking health of $groupCount servers..."
                },
            )
        }

        try {
            indicesToCheck.chunked(2).forEach { batch ->
                kotlinx.coroutines.coroutineScope {
                    batch.map { idx ->
                        async {
                            val node = _uiState.value.servers.getOrNull(idx) ?: return@async
                            val result = feedRepo.measureTcpLatency(node, timeoutMs = 1800)
                            val ts = System.currentTimeMillis()
                            savePingCacheEntry(node, result.pingMs, result.health, ts)
                            updateServerAt(idx) {
                                it.copy(health = result.health, pingMs = result.pingMs, pingTestedAt = ts)
                            }
                        }
                    }.awaitAll()
                }
            }
        } finally {
            val latest = _uiState.value.servers
            val checkedNodes = indicesToCheck.mapNotNull { latest.getOrNull(it) }
            val healthyCount = checkedNodes.count {
                it.health == ServerHealth.ONLINE || it.health == ServerHealth.SLOW
            }
            _uiState.update { state ->
                state.copy(
                    pingAllInFlight = false,
                    serverUpdateTone = if (healthyCount > 0) UpdateTone.SUCCESS else UpdateTone.ERROR,
                    serverUpdateStatus = if (state.language == AppLanguage.MY) {
                        "$healthyCount/${checkedNodes.size} ဆာဗာ အဆင်ပြေသည်"
                    } else {
                        "$healthyCount/${checkedNodes.size} servers healthy"
                    },
                )
            }
            addLog(
                if (healthyCount > 0) LogLevel.OK else LogLevel.WARN,
                LogCategory.NET,
                "Server health sweep complete: $healthyCount/${checkedNodes.size} reachable.",
            )
        }
    }

    private fun normalizeImportedConfigs(
        configs: List<ServerNode>,
        groups: List<ServerGroup>,
    ): List<ServerNode> {
        val validIds = groups.map { it.id }.toSet()
        var dirty = false
        val normalized = configs.map { node ->
            if (node.groupId != CUSTOM_GROUP_ID && node.groupId !in validIds) {
                dirty = true
                node.copy(groupId = CUSTOM_GROUP_ID)
            } else {
                node
            }
        }
        if (dirty) prefs.saveImportedConfigs(normalized)
        return normalized
    }

    private fun pingCacheKey(node: ServerNode): String {
        val raw = node.config
        var h = 2166136261L
        for (ch in raw) {
            h = h xor ch.code.toLong()
            h = (h * 16777619L) and 0xFFFFFFFFL
        }
        return "p_${h.toString(36)}_${raw.length}"
    }

    private fun applyPingCache(nodes: List<ServerNode>): List<ServerNode> {
        val now = System.currentTimeMillis()
        return nodes.map { node ->
            if (node.pingMs > 0 && node.pingTestedAt > 0L) return@map node
            val entry = pingCacheMap[pingCacheKey(node)] ?: return@map node
            if (entry.testedAt > 0L && now - entry.testedAt < GalaxyPreferences.PING_CACHE_TTL_MS) {
                node.copy(pingMs = entry.pingMs, health = entry.health, pingTestedAt = entry.testedAt)
            } else {
                node
            }
        }
    }

    private fun savePingCacheEntry(node: ServerNode, pingMs: Int, health: ServerHealth, testedAt: Long) {
        pingCacheMap[pingCacheKey(node)] = PingCacheEntry(
            pingMs = pingMs,
            health = health,
            testedAt = testedAt,
        )
        prefs.savePingCache(pingCacheMap)
    }

    private fun formatPingAgeShort(ts: Long, language: AppLanguage): String {
        if (ts <= 0L) return ""
        val diffSec = ((System.currentTimeMillis() - ts) / 1000L).coerceAtLeast(0L)
        if (diffSec < 60L) return if (language == AppLanguage.MY) "ယခု" else "now"
        val min = diffSec / 60L
        if (min < 60L) return "${min}m"
        val hr = min / 60L
        if (hr < 24L) return "${hr}h"
        return "${hr / 24L}d"
    }

    private fun updateServerAt(index: Int, transform: (ServerNode) -> ServerNode) {
        _uiState.update { state ->
            if (index !in state.servers.indices) return@update state
            val mutable = state.servers.toMutableList()
            mutable[index] = transform(mutable[index])
            state.copy(servers = mutable)
        }
    }

    private fun applyGeoCache(nodes: List<ServerNode>): List<ServerNode> = nodes

    private fun resolveAllServerLocations() {
        geoJob?.cancel()
        // Per-server GeoIP lookup (CDN/city/flag) disabled per user preference; also saves battery and data.
    }

    // === IMPORT CONFIG & CUSTOM PROTOCOL BUILDER ===

    fun updateImportInputText(text: String) {
        _uiState.update { it.copy(importInputText = text) }
    }

    fun importFromClipboard() {
        if (_uiState.value.isImportingSubscription) return
        triggerHaptic(HapticStyle.MEDIUM_CLICK)
        val clipboard =
            getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val text = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(getApplication())?.toString().orEmpty()
        if (text.isBlank()) {
            setImportStatus(
                my = "Clipboard ထဲတွင် Config link သို့မဟုတ် URL မတွေ့ပါ။",
                en = "No clipboard text found. Copy a config link or subscription URL first.",
                isError = true,
            )
            return
        }
        importRawOrSubscription(
            rawContent = text,
            sourceLabel = "Clipboard",
            clearInputOnSave = false,
            autoSave = true,
        )
    }

    fun importFromLocalFileUri(uri: Uri) {
        triggerHaptic(HapticStyle.MEDIUM_CLICK)
        viewModelScope.launch {
            val content = withContext(Dispatchers.IO) {
                try {
                    getApplication<Application>().contentResolver
                        .openInputStream(uri)
                        ?.bufferedReader()
                        ?.use { it.readText() }
                } catch (_: Exception) {
                    null
                }
            }
            if (content.isNullOrBlank()) {
                setImportStatus(
                    my = "ဖိုင်ကို ဖတ်မရပါ သို့မဟုတ် အလွတ်ဖြစ်နေပါသည်။",
                    en = "Could not read the selected file.",
                    isError = true,
                )
            } else {
                placeImportedContent(content, "Local file")
            }
        }
    }

    fun decodeQrImageUri(uri: Uri) {
        triggerHaptic(HapticStyle.LIGHT_TAP)
        viewModelScope.launch {
            val decoded = QrDecoder.decodeFromImageUri(getApplication(), uri)
            if (decoded.isNullOrBlank()) {
                setImportStatus(
                    my = "ဤပုံထဲတွင် QR ကုဒ် မတွေ့ပါ။ ပိုကြည်လင်သော QR ပုံကို ထပ်ရွေးကြည့်ပါ။",
                    en = "No QR code detected in this image. Please try a clearer QR image.",
                    isError = true,
                )
            } else {
                onQrCodeScanned(decoded)
            }
        }
    }

    fun onQrCodeScanned(rawValue: String) {
        triggerHaptic(HapticStyle.HEAVY_ACTION)
        placeImportedContent(rawValue, "QR code")
    }

    private fun placeImportedContent(rawContent: String, sourceLabel: String) {
        val uris = ConfigUriCodec.extractConfigUris(rawContent)
        val subUrls = ConfigUriCodec.extractSubscriptionUrls(rawContent)
        val combined = (uris + subUrls).distinct()
        if (combined.isEmpty()) {
            setImportStatus(
                my = "Config link သို့မဟုတ် Subscription URL မတွေ့ပါ။",
                en = "No supported config links or subscription URLs found.",
                isError = true,
            )
            return
        }
        _uiState.update { it.copy(importInputText = combined.joinToString("\n")) }
        setImportStatus(
            my = "$sourceLabel မှ ${combined.size} ခု ရရှိပါပြီ။ အောက်ပါ Save ခလုတ်ကိုနှိပ်ပြီး သိမ်းပါ။",
            en = "${combined.size} item(s) loaded from $sourceLabel. Tap Save to import.",
            isError = false,
        )
    }

    fun selectBuilderProtocol(protocol: BuilderProtocol) {
        triggerHaptic(HapticStyle.LIGHT_TAP)
        _uiState.update { state ->
            val current = state.builderDraft
            val updatedRemarks = if (current.remarks.startsWith("Galaxy-")) {
                "Galaxy-${protocol.name}"
            } else {
                current.remarks
            }
            state.copy(builderDraft = current.copy(protocol = protocol, remarks = updatedRemarks))
        }
    }

    fun selectBuilderTransport(transport: BuilderTransport) {
        triggerHaptic(HapticStyle.LIGHT_TAP)
        _uiState.update { state ->
            state.copy(builderDraft = state.builderDraft.copy(transport = transport))
        }
    }

    fun updateBuilderDraft(transform: (ProtocolBuilderDraft) -> ProtocolBuilderDraft) {
        _uiState.update { state ->
            state.copy(builderDraft = transform(state.builderDraft))
        }
    }

    fun loadUriIntoBuilder() {
        triggerHaptic(HapticStyle.LIGHT_TAP)
        val raw = _uiState.value.importInputText.trim()
        ConfigUriCodec.parseUriToDraft(raw)
            .onSuccess { draft ->
                _uiState.update { it.copy(builderDraft = draft) }
                setImportStatus(
                    my = "URI ကို Protocol Builder ထဲသို့ ထည့်သွင်းပြီးပါပြီ။",
                    en = "Loaded URI into Custom Protocol Builder.",
                    isError = false,
                )
            }
            .onFailure {
                setImportStatus(
                    my = "မှန်ကန်သော VLESS / VMess / Trojan / SS URI ကို အပေါ်ကအကွက်တွင် ထည့်ပါ။",
                    en = "Paste a valid VLESS / VMess / Trojan / SS URI in the box above first.",
                    isError = true,
                )
            }
    }

    fun buildUriFromBuilder() {
        triggerHaptic(HapticStyle.MEDIUM_CLICK)
        ConfigUriCodec.buildUri(_uiState.value.builderDraft)
            .onSuccess { uri ->
                _uiState.update { it.copy(importInputText = uri) }
                setImportStatus(
                    my = "URI တည်ဆောက်ပြီးပါပြီ။ Save Config(s) ကိုနှိပ်ပြီး သိမ်းဆည်းပါ။",
                    en = "URI built successfully. Tap Save Config(s) to save.",
                    isError = false,
                )
            }
            .onFailure { err ->
                val (my, en) = when (err.message) {
                    "MISSING_UUID" -> "UUID ဖြည့်ပါ။" to "Please enter a valid UUID."
                    "MISSING_PASSWORD" -> "Password ဖြည့်ပါ။" to "Please enter a Password."
                    "MISSING_SS_CREDS" -> "Encryption method နဲ့ Password ဖြည့်ပါ။" to "Please enter encryption method and password."
                    else -> "Address နဲ့ Port (1-65535) မှန်ကန်စွာ ဖြည့်ပါ။" to "Please enter a valid Address and Port."
                }
                setImportStatus(my, en, isError = true)
            }
    }

    fun saveImportedConfigs() {
        if (_uiState.value.isImportingSubscription) return
        triggerHaptic(HapticStyle.HEAVY_ACTION)
        importRawOrSubscription(
            rawContent = _uiState.value.importInputText,
            sourceLabel = "Manual",
            clearInputOnSave = true,
            autoSave = false,
        )
    }

    private fun importRawOrSubscription(
        rawContent: String,
        sourceLabel: String,
        clearInputOnSave: Boolean,
        autoSave: Boolean,
    ) {
        val directUris = ConfigUriCodec.extractConfigUris(rawContent)
        val subUrls = ConfigUriCodec.extractSubscriptionUrls(rawContent)
        if (directUris.isEmpty() && subUrls.isEmpty()) {
            setImportStatus(
                my = "Config link သို့မဟုတ် Subscription URL မတွေ့ပါ။ VLESS, VMess, Trojan, SS သို့မဟုတ် http(s):// link ထည့်ပါ။",
                en = "No supported config links or subscription URLs found.",
                isError = true,
            )
            return
        }

        if (subUrls.isEmpty()) {
            saveConfigUrisInternal(
                extracted = directUris,
                sourceLabel = sourceLabel,
                clearInputOnSave = clearInputOnSave,
                autoSave = autoSave,
            )
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isImportingSubscription = true) }
            setImportStatus(
                my = "Subscription URL ${subUrls.size} ခုမှ Config များ ရယူနေပါသည်...",
                en = "Fetching configs from ${subUrls.size} subscription link(s)...",
                isError = false,
            )

            val collected = mutableListOf<String>()
            collected.addAll(directUris)
            var failedCount = 0
            var lastError: String? = null

            subUrls.forEach { url ->
                feedRepo.fetchSubscriptionText(url)
                    .onSuccess { text ->
                        collected.addAll(ConfigUriCodec.extractConfigUris(text))
                    }
                    .onFailure { err ->
                        failedCount++
                        lastError = err.message
                    }
            }

            _uiState.update { it.copy(isImportingSubscription = false) }
            val mergedUris = collected.distinct()
            if (mergedUris.isEmpty()) {
                val reason = when (lastError) {
                    "TOO_LARGE" -> "ဖိုင်အရွယ်အစား ကြီးလွန်းပါသည်။" to "Response exceeded size limit."
                    "INVALID_URL" -> "URL ပုံစံ မမှန်ပါ။" to "Invalid subscription URL."
                    null -> "URL ထဲတွင် Config link မတွေ့ပါ။" to "No supported config links found inside the subscription."
                    else -> "Subscription URL ကို ဖတ်မရပါ (${lastError ?: "network"})။ အင်တာနက် စစ်ပြီး ထပ်စမ်းပါ။" to
                        "Failed to fetch subscription (${lastError ?: "network error"})."
                }
                setImportStatus(my = reason.first, en = reason.second, isError = true)
                return@launch
            }

            saveConfigUrisInternal(
                extracted = mergedUris,
                sourceLabel = if (failedCount > 0) "$sourceLabel (URL)" else "$sourceLabel · URL",
                clearInputOnSave = clearInputOnSave,
                autoSave = autoSave,
                partialFailures = failedCount,
            )
        }
    }

    private fun saveConfigUrisInternal(
        extracted: List<String>,
        sourceLabel: String,
        clearInputOnSave: Boolean,
        autoSave: Boolean,
        partialFailures: Int = 0,
    ) {
        if (extracted.isEmpty()) {
            setImportStatus(
                my = "သိမ်းဆည်းနိုင်သော Config link မတွေ့ပါ။",
                en = "No supported config links to save.",
                isError = true,
            )
            return
        }

        val currentCustom = _uiState.value.importedConfigs.toMutableList()
        val rawTargetGroup = _uiState.value.importTargetGroupId
        val targetGroupId = if (
            rawTargetGroup == CUSTOM_GROUP_ID ||
            _uiState.value.serverGroups.any { it.id == rawTargetGroup }
        ) rawTargetGroup else CUSTOM_GROUP_ID
        val targetGroupName = _uiState.value.groupDisplayName(targetGroupId)
        var addedCount = 0
        extracted.forEach { uri ->
            if (currentCustom.any { it.config == uri }) return@forEach
            val protocol = feedRepo.detectProtocol(uri)
            val fallbackName = "Imported ${currentCustom.size + 1}"
            val rawRemark = feedRepo.extractRemark(uri, protocol, currentCustom.size)
            val name = if (rawRemark.startsWith("Server ") && !uri.contains('#') && protocol != "VMESS") {
                fallbackName
            } else {
                rawRemark.ifBlank { fallbackName }
            }
            currentCustom.add(
                ServerNode(
                    id = "custom-${System.currentTimeMillis()}-$addedCount",
                    name = name,
                    description = "Custom",
                    location = "Custom",
                    protocol = protocol,
                    config = uri,
                    pingMs = 0,
                    health = ServerHealth.UNKNOWN,
                    isCustom = true,
                    groupId = targetGroupId,
                )
            )
            addedCount++
        }

        if (addedCount == 0) {
            setImportStatus(
                my = "ဒီ Config link များကို ထည့်သွင်းပြီးသား ဖြစ်ပါသည်။",
                en = "These config links are already imported.",
                isError = true,
            )
            return
        }

        prefs.saveImportedConfigs(currentCustom)
        prefs.setActiveGroupId(targetGroupId)
        val remoteOnly = _uiState.value.servers.filterNot { it.isCustom }
        val merged = applyPingCache(remoteOnly + currentCustom)
        val selectedConfig = _uiState.value.activeServer?.config ?: prefs.getSelectedConfig()
        val activeIdx = merged.indexOfFirst { it.config == selectedConfig }.takeIf { it >= 0 } ?: 0

        _uiState.update {
            it.copy(
                importInputText = if (clearInputOnSave) "" else it.importInputText,
                importedConfigs = currentCustom,
                servers = merged,
                activeServerIndex = activeIdx,
                activeServerGroupId = targetGroupId,
                importTargetGroupId = targetGroupId,
            )
        }
        val partialSuffixMy = if (partialFailures > 0) " (URL $partialFailures ခု မရပါ)" else ""
        val partialSuffixEn = if (partialFailures > 0) " ($partialFailures URL(s) failed)" else ""
        if (autoSave) {
            setImportStatus(
                my = "$sourceLabel မှ Config $addedCount ခုကို \"$targetGroupName\" Group ထဲ အလိုအလျောက် သိမ်းပြီးပါပြီ$partialSuffixMy။",
                en = "Auto-saved $addedCount config(s) from $sourceLabel to \"$targetGroupName\"$partialSuffixEn.",
                isError = false,
            )
        } else {
            setImportStatus(
                my = "Config $addedCount ခုကို \"$targetGroupName\" Group ထဲ သိမ်းပြီးပါပြီ$partialSuffixMy။",
                en = "$addedCount config(s) added to \"$targetGroupName\"$partialSuffixEn.",
                isError = false,
            )
        }
        addLog(LogLevel.OK, LogCategory.SYS, "Imported $addedCount custom config(s) via $sourceLabel into [$targetGroupName].")
        if (_uiState.value.isOnline) {
            resolveAllServerLocations()
        }
    }

    fun copyImportedConfig(node: ServerNode) {
        triggerHaptic(HapticStyle.LIGHT_TAP)
        val clipboard =
            getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(node.name, node.config))
        setImportStatus(
            my = "\"${node.name}\" URI ကို Clipboard သို့ ကူးယူပြီးပါပြီ။",
            en = "Copied URI for \"${node.name}\" to clipboard.",
            isError = false,
        )
    }

    fun editImportedConfig(node: ServerNode) {
        triggerHaptic(HapticStyle.LIGHT_TAP)
        _uiState.update { it.copy(importInputText = node.config) }
        ConfigUriCodec.parseUriToDraft(node.config)
            .onSuccess { draft ->
                _uiState.update {
                    it.copy(
                        builderDraft = draft,
                        builderExpandTrigger = it.builderExpandTrigger + 1,
                    )
                }
                setImportStatus(
                    my = "\"${node.name}\" ကို Protocol Builder ထဲသို့ ထည့်သွင်းပြီးပါပြီ။",
                    en = "Loaded \"${node.name}\" into Custom Protocol Builder.",
                    isError = false,
                )
            }
            .onFailure {
                setImportStatus(
                    my = "\"${node.name}\" URI ကို အကွက်ထဲသို့ ထည့်ပြီးပါပြီ။",
                    en = "Loaded \"${node.name}\" URI into the input box.",
                    isError = false,
                )
            }
    }

    fun deleteImportedConfig(node: ServerNode) {
        triggerHaptic(HapticStyle.MEDIUM_CLICK)
        val updatedCustom = _uiState.value.importedConfigs.filterNot { it.id == node.id }
        prefs.saveImportedConfigs(updatedCustom)

        val remoteOnly = _uiState.value.servers.filterNot { it.isCustom }
        val merged = remoteOnly + updatedCustom
        val selectedConfig = _uiState.value.activeServer?.config ?: prefs.getSelectedConfig()
        val activeIdx = merged.indexOfFirst { it.config == selectedConfig }.takeIf { it >= 0 } ?: 0

        _uiState.update {
            it.copy(
                importedConfigs = updatedCustom,
                servers = merged,
                activeServerIndex = activeIdx,
            )
        }
        addLog(LogLevel.INFO, LogCategory.SYS, "Removed custom config [${node.name}].")
    }

    private fun setImportStatus(my: String, en: String, isError: Boolean) {
        val text = if (_uiState.value.language == AppLanguage.MY) my else en
        _uiState.update { it.copy(importStatus = ImportStatusMessage(text, isError)) }
    }

    // === CORE SETTINGS, DNS, SPLIT TUNNEL & VIBRATION ===

    private fun updateCoreSettings(
        logMessage: String? = null,
        transform: (CoreSettings) -> CoreSettings,
    ) {
        val updated = transform(_uiState.value.coreSettings)
        prefs.saveCoreSettings(updated)
        _uiState.update { it.copy(coreSettings = updated) }
        if (!logMessage.isNullOrBlank()) {
            addLog(LogLevel.INFO, LogCategory.SYS, logMessage)
        }
    }

    fun setConnectionMode(mode: ConnectionMode) {
        triggerHaptic(HapticStyle.MEDIUM_CLICK)
        updateCoreSettings("Tunnel mode set to ${mode.key}.") {
            it.copy(connectionMode = mode)
        }
    }

    fun setBypassMode(mode: BypassMode) {
        triggerHaptic(HapticStyle.LIGHT_TAP)
        updateCoreSettings("Bypass routing set to ${mode.key}.") {
            it.copy(bypassMode = mode)
        }
    }

    fun applyDnsPreset(preset: DnsPreset) {
        triggerHaptic(HapticStyle.LIGHT_TAP)
        clearDnsFeedback()
        prefs.setDnsMode(DnsMode.MANUAL)
        _uiState.update { it.copy(dnsMode = DnsMode.MANUAL) }
        if (preset == DnsPreset.CUSTOM) return
        updateCoreSettings("DNS preset applied: ${preset.label}.") {
            it.copy(remoteDns = preset.remoteDoh, directDns = preset.directDns)
        }
        showDnsSavedFeedback(preset.label)
    }

    fun selectAutoDns() {
        triggerHaptic(HapticStyle.MEDIUM_CLICK)
        clearDnsFeedback()
        prefs.setDnsMode(DnsMode.AUTO)
        _uiState.update { it.copy(dnsMode = DnsMode.AUTO) }
        runDnsStabilityTest(isManual = true)
    }

    fun markDnsManualMode() {
        if (_uiState.value.dnsMode != DnsMode.MANUAL) {
            prefs.setDnsMode(DnsMode.MANUAL)
            _uiState.update { it.copy(dnsMode = DnsMode.MANUAL) }
        }
    }

    private fun maybeRecheckTunnelDns() {
        if (_uiState.value.dnsMode != DnsMode.AUTO) return
        val lastTunnel = _uiState.value.dnsAutoCache.tunnel
        val ageMs = if (lastTunnel != null) System.currentTimeMillis() - lastTunnel.timestamp else Long.MAX_VALUE
        if (ageMs < DNS_TUNNEL_RECHECK_MS) return
        dnsTunnelCheckJob?.cancel()
        dnsTunnelCheckJob = viewModelScope.launch {
            delay(950L)
            if (_uiState.value.vpnState == VpnConnectionState.CONNECTED && _uiState.value.dnsMode == DnsMode.AUTO) {
                runDnsStabilityTest(isManual = false)
            }
        }
    }

    fun runDnsStabilityTest(isManual: Boolean = false) {
        if (_uiState.value.dnsTestRunning) return
        val isMy = _uiState.value.language == AppLanguage.MY
        if (!_uiState.value.isOnline) {
            if (isManual) {
                _uiState.update {
                    it.copy(
                        dnsFeedback = DnsFeedbackMessage(
                            message = if (isMy) {
                                "အင်တာနက်မရှိသေးလို့ DNS စစ်ဆေးလို့ မရသေးပါ။"
                            } else {
                                "Cannot test DNS while device is offline."
                            },
                            isError = true,
                        ),
                    )
                }
            }
            return
        }
        if (isManual) triggerHaptic(HapticStyle.MEDIUM_CLICK)
        val inTunnel = _uiState.value.vpnState == VpnConnectionState.CONNECTED
        val phaseLabel = if (inTunnel) "tunnel" else "direct"
        _uiState.update { it.copy(dnsTestRunning = true) }

        viewModelScope.launch {
            try {
                val entry = DnsStabilityTester.runTest(inTunnel = inTunnel)
                val updatedCache = if (entry.phase == DnsTestPhase.TUNNEL) {
                    _uiState.value.dnsAutoCache.copy(tunnel = entry)
                } else {
                    _uiState.value.dnsAutoCache.copy(direct = entry)
                }
                prefs.saveDnsAutoCache(updatedCache)
                _uiState.update { it.copy(dnsAutoCache = updatedCache) }

                val winner = entry.results.firstOrNull { it.okCount > 0 }
                val winnerPreset = winner?.let { w ->
                    DnsPreset.entries.firstOrNull { it.key == w.presetKey && it != DnsPreset.CUSTOM }
                }

                if (_uiState.value.dnsMode == DnsMode.AUTO && winner != null && winnerPreset != null) {
                    val prevRemote = _uiState.value.coreSettings.remoteDns
                    updateCoreSettings("Auto DNS ($phaseLabel) selected ${winner.label} (${winner.avgMs}ms, jitter ±${winner.jitterMs}ms, ${winner.okCount}/${winner.total}).") {
                        it.copy(remoteDns = winnerPreset.remoteDoh, directDns = winnerPreset.directDns)
                    }
                    val connected = _uiState.value.vpnState == VpnConnectionState.CONNECTED
                    val text = if (connected && prevRemote != winnerPreset.remoteDoh) {
                        if (isMy) {
                            "အတည်ငြိမ်ဆုံး ${winner.label} (${winner.avgMs} ms, ±${winner.jitterMs}) ကို ရွေးပြီးပါပြီ · ပြောင်းသုံးရန် VPN ပြန်ချိတ်ပါ"
                        } else {
                            "Auto picked ${winner.label} (${winner.avgMs} ms, ±${winner.jitterMs}) · Reconnect VPN to apply"
                        }
                    } else {
                        if (isMy) {
                            "Auto: ${winner.label} (${winner.avgMs} ms · ±${winner.jitterMs} ms) ကို သိမ်းပြီးပါပြီ"
                        } else {
                            "Auto picked ${winner.label} (${winner.avgMs} ms · ±${winner.jitterMs} ms)"
                        }
                    }
                    showDnsCustomFeedback(text, isError = false)
                } else if (isManual) {
                    if (winner != null) {
                        val text = if (isMy) {
                            "စစ်ဆေးပြီးပါပြီ · အတည်ငြိမ်ဆုံးမှာ ${winner.label} (${winner.avgMs} ms, ±${winner.jitterMs})"
                        } else {
                            "Test complete · Most stable: ${winner.label} (${winner.avgMs} ms, ±${winner.jitterMs})"
                        }
                        showDnsCustomFeedback(text, isError = false)
                    } else {
                        val text = if (isMy) {
                            "DNS အားလုံး Timeout ဖြစ်နေပါသည် · လိုင်းကို ပြန်စစ်ပါ။"
                        } else {
                            "All DNS resolvers timed out. Check your connection."
                        }
                        showDnsCustomFeedback(text, isError = true)
                    }
                }
            } finally {
                _uiState.update { it.copy(dnsTestRunning = false) }
            }
        }
    }

    private fun showDnsCustomFeedback(message: String, isError: Boolean) {
        dnsFeedbackJob?.cancel()
        _uiState.update {
            it.copy(dnsFeedback = DnsFeedbackMessage(message = message, isError = isError, errorField = null))
        }
        if (!isError) {
            dnsFeedbackJob = viewModelScope.launch {
                delay(4200L)
                _uiState.update { state ->
                    if (state.dnsFeedback?.isError == false) state.copy(dnsFeedback = null) else state
                }
            }
        }
    }

    fun clearDnsFeedback() {
        dnsFeedbackJob?.cancel()
        _uiState.update { it.copy(dnsFeedback = null) }
    }

    fun validateAndSaveDns(remoteRaw: String, directRaw: String): Boolean {
        triggerHaptic(HapticStyle.MEDIUM_CLICK)
        val remote = DnsPreset.normalizeLegacyRemoteDoh(remoteRaw)
        val direct = directRaw.trim()
        val isMy = _uiState.value.language == AppLanguage.MY

        if (!isValidDohHttpsUrl(remote)) {
            _uiState.update {
                it.copy(
                    dnsFeedback = DnsFeedbackMessage(
                        message = if (isMy) {
                            "Remote DNS နေရာတွင် မှန်ကန်သော https:// DoH URL တစ်ခုသာ ထည့်ပါ။"
                        } else {
                            "Remote DNS must be a single valid https:// DoH URL."
                        },
                        isError = true,
                        errorField = "remote",
                    ),
                )
            }
            return false
        }

        val ipParts = direct.split(',').map { it.trim() }.filter { it.isNotEmpty() }
        if (ipParts.isEmpty() || ipParts.any { !isValidDnsIp(it) }) {
            _uiState.update {
                it.copy(
                    dnsFeedback = DnsFeedbackMessage(
                        message = if (isMy) {
                            "Direct DNS နေရာတွင် မှန်ကန်သော IPv4/IPv6 လိပ်စာများကို ကော်မာဖြင့် ခွဲထည့်ပါ။"
                        } else {
                            "Direct DNS must contain valid comma-separated IPv4 or IPv6 addresses."
                        },
                        isError = true,
                        errorField = "direct",
                    ),
                )
            }
            return false
        }

        val normalizedDirect = ipParts.joinToString(", ")
        prefs.setDnsMode(DnsMode.MANUAL)
        _uiState.update { it.copy(dnsMode = DnsMode.MANUAL) }
        updateCoreSettings("DNS settings updated (DoH: $remote).") {
            it.copy(remoteDns = remote, directDns = normalizedDirect)
        }
        showDnsSavedFeedback(null)
        return true
    }

    private fun showDnsSavedFeedback(presetLabel: String?) {
        dnsFeedbackJob?.cancel()
        val isMy = _uiState.value.language == AppLanguage.MY
        val connected = _uiState.value.vpnState == VpnConnectionState.CONNECTED
        val text = when {
            connected && isMy -> "DNS သိမ်းဆည်းပြီး · ပြောင်းလဲမှုအတွက် VPN ပြန်ချိတ်ပါ"
            connected -> "DNS saved · Reconnect VPN to apply"
            presetLabel != null && isMy -> "$presetLabel ကို အသုံးပြုပြီးပါပြီ"
            presetLabel != null -> "$presetLabel applied"
            isMy -> "DNS ဆက်တင် သိမ်းဆည်းပြီးပါပြီ"
            else -> "DNS saved"
        }
        _uiState.update {
            it.copy(dnsFeedback = DnsFeedbackMessage(message = text, isError = false, errorField = null))
        }
        dnsFeedbackJob = viewModelScope.launch {
            delay(3600L)
            _uiState.update { state ->
                if (state.dnsFeedback?.isError == false) state.copy(dnsFeedback = null) else state
            }
        }
    }

    private fun isValidDohHttpsUrl(raw: String): Boolean {
        if (raw.isBlank() || raw.contains(',') || raw.any(Char::isWhitespace)) return false
        return try {
            val uri = java.net.URI(raw)
            uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank() && uri.host.contains('.')
        } catch (_: Exception) {
            false
        }
    }

    private fun isValidDnsIp(raw: String): Boolean {
        val v4 = raw.split('.')
        if (v4.size == 4 && v4.all { part -> part.isNotEmpty() && part.all(Char::isDigit) && (part.toIntOrNull() in 0..255) }) {
            return true
        }
        if (raw.contains(':')) {
            val cleaned = raw.trim('[', ']')
            return try {
                java.net.InetAddress.getByName(cleaned) is java.net.Inet6Address &&
                    Regex("""^[0-9a-fA-F:]+$""").matches(cleaned)
            } catch (_: Exception) {
                false
            }
        }
        return false
    }

    fun updateRemoteDns(url: String) {
        updateCoreSettings { it.copy(remoteDns = url) }
    }

    fun updateDirectDns(ips: String) {
        updateCoreSettings { it.copy(directDns = ips) }
    }

    fun setDomainStrategy(strategy: DomainStrategy) {
        triggerHaptic(HapticStyle.LIGHT_TAP)
        updateCoreSettings("Domain strategy set to ${strategy.key}.") {
            it.copy(domainStrategy = strategy)
        }
    }

    fun setSniffingEnabled(enabled: Boolean) {
        triggerHaptic(HapticStyle.LIGHT_TAP)
        updateCoreSettings("Traffic sniffing: ${if (enabled) "ON" else "OFF"}.") {
            it.copy(enableSniffing = enabled)
        }
    }

    fun setMuxEnabled(enabled: Boolean) {
        triggerHaptic(HapticStyle.LIGHT_TAP)
        updateCoreSettings("Mux multiplexing: ${if (enabled) "ON" else "OFF"}.") {
            it.copy(enableMux = enabled)
        }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        updateCoreSettings("Vibration feedback: ${if (enabled) "ON" else "OFF"}.") {
            it.copy(vibrationEnabled = enabled)
        }
        if (enabled) {
            haptics.perform(true, HapticStyle.MEDIUM_CLICK)
        }
    }

    fun setSplitTunnelMode(mode: SplitTunnelMode) {
        triggerHaptic(HapticStyle.LIGHT_TAP)
        updateCoreSettings("Split-tunnel mode set to ${mode.key}.") {
            it.copy(splitTunnelMode = mode)
        }
    }

    fun loadInstalledApps() {
        if (_uiState.value.isLoadingApps || _uiState.value.installedApps.isNotEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingApps = true) }
            val apps = withContext(Dispatchers.IO) {
                val app = getApplication<Application>()
                val pm = app.packageManager
                val selfPkg = app.packageName
                val intent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                }
                val resolved = pm.queryIntentActivities(intent, 0)
                resolved
                    .mapNotNull { info ->
                        val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                        if (pkg == selfPkg) return@mapNotNull null
                        val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkg }
                        InstalledAppInfo(packageName = pkg, label = label)
                    }
                    .distinctBy { it.packageName }
                    .sortedBy { it.label.lowercase() }
            }
            _uiState.update { it.copy(installedApps = apps, isLoadingApps = false) }
        }
    }

    fun saveSelectedAppPackages(packages: Set<String>) {
        triggerHaptic(HapticStyle.MEDIUM_CLICK)
        updateCoreSettings("Split-tunnel app filter updated (${packages.size} apps).") {
            it.copy(selectedAppPackages = packages)
        }
    }

    // === LOGS ===

    fun setLogFilter(filter: LogFilter) {
        triggerHaptic(HapticStyle.LIGHT_TAP)
        _uiState.update { it.copy(logFilter = filter) }
    }

    fun clearLogs() {
        triggerHaptic(HapticStyle.MEDIUM_CLICK)
        _uiState.update { it.copy(logs = emptyList()) }
        addLog(LogLevel.INFO, LogCategory.SYS, "Connection logs cleared.")
    }

    fun copyLogsToClipboard() {
        triggerHaptic(HapticStyle.LIGHT_TAP)
        val text = _uiState.value.logs
            .asReversed()
            .joinToString("\n") { "[${it.timestamp}] [${it.category}/${it.level}] ${it.message}" }
        if (text.isBlank()) return
        val clipboard =
            getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Galaxy Tunnel Logs", text))
        addLog(LogLevel.OK, LogCategory.SYS, "Diagnostic logs copied to clipboard.")
        val msg = if (_uiState.value.language == AppLanguage.MY) {
            "မှတ်တမ်းများကို Clipboard သို့ ကူးယူပြီးပါပြီ"
        } else {
            "Diagnostic logs copied to clipboard."
        }
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun addLog(level: LogLevel, category: LogCategory, message: String) {
        val entry = ConnectionLogEntry(
            id = UUID.randomUUID().toString(),
            timestamp = timeFormatter.format(Date()),
            level = level,
            category = category,
            message = message.trim().take(400),
        )
        _uiState.update { state ->
            val updated = (listOf(entry) + state.logs).take(MAX_LOGS)
            state.copy(logs = updated)
        }
    }

    companion object {
        private const val MAX_LOGS = 60
        const val STARTUP_ACTIVE_PING_TTL_MS = 10L * 60L * 1000L
        const val FASTEST_CACHE_TTL_MS = 15L * 60L * 1000L
        const val PING_STALE_MS = 30L * 60L * 1000L
        const val PING_ALL_COOLDOWN_MS = 30L * 1000L
        const val DNS_TUNNEL_RECHECK_MS = 10L * 60L * 1000L
    }
}
