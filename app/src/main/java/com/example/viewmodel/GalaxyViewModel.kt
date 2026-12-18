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
import com.example.model.ConnectionLogEntry
import com.example.model.ConnectionMode
import com.example.model.CoreSettings
import com.example.model.DnsFeedbackMessage
import com.example.model.DnsPreset
import com.example.model.DomainStrategy
import com.example.model.ExitIpState
import com.example.model.ImportStatusMessage
import com.example.model.InstalledAppInfo
import com.example.model.LogCategory
import com.example.model.LogFilter
import com.example.model.LogLevel
import com.example.model.ProtocolBuilderDraft
import com.example.model.ServerGeoInfo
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
    val activeServerIndex: Int = 0,
    val isServerListExpanded: Boolean = true,
    val serverSearchQuery: String = "",
    val sortServersByPing: Boolean = false,
    val isUpdatingServers: Boolean = false,
    val serverUpdateStatus: String? = null,
    val serverUpdateTone: UpdateTone = UpdateTone.NORMAL,
    // Import Config state
    val importInputText: String = "",
    val importStatus: ImportStatusMessage? = null,
    val builderDraft: ProtocolBuilderDraft = ProtocolBuilderDraft(),
    val builderExpandTrigger: Int = 0,
    // Settings & Split Tunnel state
    val coreSettings: CoreSettings = CoreSettings(),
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

    val filteredServers: List<ServerNode>
        get() {
            val q = serverSearchQuery.trim().lowercase()
            val matched = if (q.isEmpty()) {
                servers
            } else {
                servers.filter { node ->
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

    private val _uiState = MutableStateFlow(
        GalaxyUiState(
            language = prefs.getLanguage(),
            themeMode = prefs.getThemeMode(),
            fontSize = prefs.getFontSize(),
            coreSettings = prefs.getCoreSettings(),
            importedConfigs = prefs.getImportedConfigs(),
            isOnline = feedRepo.isNetworkConnected(),
        )
    )
    val uiState: StateFlow<GalaxyUiState> = _uiState.asStateFlow()

    private val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.US)
    private val shortTimeFormatter = SimpleDateFormat("HH:mm", Locale.US)
    private var geoCache: MutableMap<String, ServerGeoInfo> = prefs.getGeoCache().toMutableMap()
    private var geoJob: Job? = null
    private var exitIpJob: Job? = null
    private var orbHintJob: Job? = null
    private var dnsFeedbackJob: Job? = null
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
                    val err = intent.getStringExtra(VpnIpc.EXTRA_ERROR)
                    _uiState.update { s ->
                        s.copy(
                            vpnState = vpnState,
                            sessionDuration = formatDuration(durationSec),
                            downSpeed = formatSpeed(downBps),
                            upSpeed = formatSpeed(upBps),
                            sessionDlBytes = if (vpnState == VpnConnectionState.DISCONNECTED) 0L else totalDl,
                            sessionUlBytes = if (vpnState == VpnConnectionState.DISCONNECTED) 0L else totalUl,
                            exitIpState = if (vpnState == VpnConnectionState.DISCONNECTED) ExitIpState.Idle else s.exitIpState,
                            vpnErrorMessage = err ?: if (vpnState == VpnConnectionState.CONNECTED) null else s.vpnErrorMessage,
                        )
                    }
                    if (vpnState == VpnConnectionState.CONNECTED && prevState != VpnConnectionState.CONNECTED) {
                        checkRealExitIp(initialDelayMs = 350L)
                    } else if (vpnState == VpnConnectionState.DISCONNECTED && prevState != VpnConnectionState.DISCONNECTED) {
                        cancelExitIpCheck()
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

            val customNodes = prefs.getImportedConfigs()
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

            val effectiveRemote = fetchedNodes ?: prefs.getCachedRemoteServers()
            val merged = applyGeoCache(effectiveRemote + customNodes)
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

            var checkedActiveIndex = -1
            if (online && merged.isNotEmpty()) {
                checkedActiveIndex = selectedIdx
                val activeNode = merged[selectedIdx]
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
                    updateServerAt(selectedIdx) {
                        it.copy(health = pingRes.health, pingMs = pingRes.pingMs)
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

            if (syncSuccess && online) {
                sweepServerHealth(skipIndex = checkedActiveIndex)
            }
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

    fun selectFastestServer() {
        triggerHaptic(HapticStyle.MEDIUM_CLICK)
        val current = _uiState.value.servers
        if (current.isEmpty()) {
            notifyNoServerSelected()
            return
        }
        val reachable = current
            .mapIndexed { idx, node -> idx to node }
            .filter { (_, node) ->
                (node.health == ServerHealth.ONLINE || node.health == ServerHealth.SLOW) && node.pingMs > 0
            }
            .minByOrNull { (_, node) -> node.pingMs }

        if (reachable == null) {
            if (_uiState.value.isOnline) {
                sweepServerHealth()
            } else {
                triggerOfflineBlockedFeedback()
            }
            return
        }
        val (idx, best) = reachable
        val wasConnected = _uiState.value.vpnState == VpnConnectionState.CONNECTED
        val sameServer = _uiState.value.activeServer?.id == best.id
        prefs.setSelectedConfig(best.config)
        _uiState.update { state ->
            state.copy(
                activeServerIndex = idx,
                vpnErrorMessage = null,
                serverUpdateTone = UpdateTone.SUCCESS,
                serverUpdateStatus = if (state.language == AppLanguage.MY) {
                    "အမြန်ဆုံးရွေးပြီး: ${best.name} (${best.pingMs} ms)"
                } else {
                    "Fastest selected: ${best.name} (${best.pingMs} ms)"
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
                addLog(LogLevel.OK, LogCategory.NET, "Exit IP verified: ${info.ip}$placeLabel")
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

    fun stopTunnelNow() {
        cancelExitIpCheck()
        _uiState.update { it.copy(vpnErrorMessage = null) }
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
                val merged = applyGeoCache(remoteNodes + customNodes)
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
                sweepServerHealth()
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

            if (xrayDelayMs > 0L) {
                val ms = xrayDelayMs.toInt()
                val health = if (ms < 850) ServerHealth.ONLINE else ServerHealth.SLOW
                updateServerAt(index) { it.copy(health = health, pingMs = ms) }
                addLog(LogLevel.OK, LogCategory.NET, "Xray Real Delay [$serverName]: $ms ms")
            } else if (xrayDelayMs == -1L) {
                updateServerAt(index) { it.copy(health = ServerHealth.OFFLINE, pingMs = 0) }
                addLog(LogLevel.WARN, LogCategory.NET, "Xray Real Delay [$serverName]: Timeout / Offline")
            } else {
                val tcpResult = feedRepo.measureTcpLatency(server)
                updateServerAt(index) { it.copy(health = tcpResult.health, pingMs = tcpResult.pingMs) }
                addLog(
                    if (tcpResult.pingMs > 0) LogLevel.OK else LogLevel.WARN,
                    LogCategory.NET,
                    "TCP Ping [$serverName]: ${if (tcpResult.pingMs > 0) "${tcpResult.pingMs} ms" else "Offline"}",
                )
            }
        }
    }

    private fun sweepServerHealth(skipIndex: Int = -1) {
        viewModelScope.launch {
            val snapshot = _uiState.value.servers
            if (snapshot.isEmpty()) return@launch

            val indicesToCheck = snapshot.indices.filter { idx ->
                if (idx == skipIndex) {
                    val existing = snapshot[idx].health
                    existing == ServerHealth.UNKNOWN || existing == ServerHealth.CHECKING
                } else {
                    true
                }
            }
            if (indicesToCheck.isEmpty()) return@launch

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
                    serverUpdateTone = UpdateTone.NORMAL,
                    serverUpdateStatus = if (state.language == AppLanguage.MY) {
                        "${snapshot.size} ဆာဗာ၏ အခြေအနေကို စစ်ဆေးနေသည်..."
                    } else {
                        "Checking health of ${snapshot.size} servers..."
                    },
                )
            }

            indicesToCheck.chunked(2).forEach { batch ->
                batch.map { idx ->
                    async {
                        val node = _uiState.value.servers.getOrNull(idx) ?: return@async
                        val result = feedRepo.measureTcpLatency(node, timeoutMs = 1800)
                        updateServerAt(idx) { it.copy(health = result.health, pingMs = result.pingMs) }
                    }
                }.awaitAll()
            }

            val latest = _uiState.value.servers
            val healthyCount = latest.count {
                it.health == ServerHealth.ONLINE || it.health == ServerHealth.SLOW
            }
            _uiState.update { state ->
                state.copy(
                    serverUpdateTone = if (healthyCount > 0) UpdateTone.SUCCESS else UpdateTone.ERROR,
                    serverUpdateStatus = if (state.language == AppLanguage.MY) {
                        "$healthyCount/${latest.size} ဆာဗာ အဆင်ပြေသည်"
                    } else {
                        "$healthyCount/${latest.size} servers healthy"
                    },
                )
            }
            addLog(
                if (healthyCount > 0) LogLevel.OK else LogLevel.WARN,
                LogCategory.NET,
                "Server health sweep complete: $healthyCount/${latest.size} reachable.",
            )
        }
    }

    private fun updateServerAt(index: Int, transform: (ServerNode) -> ServerNode) {
        _uiState.update { state ->
            if (index !in state.servers.indices) return@update state
            val mutable = state.servers.toMutableList()
            mutable[index] = transform(mutable[index])
            state.copy(servers = mutable)
        }
    }

    private fun applyGeoCache(nodes: List<ServerNode>): List<ServerNode> {
        if (geoCache.isEmpty()) return nodes
        return nodes.map { node ->
            val host = GeoIpResolver.extractHostFromUri(node.config)
            val cached = if (!host.isNullOrBlank()) geoCache[host.lowercase()] else null
            if (cached != null) node.copy(geo = cached) else node
        }
    }

    private fun resolveAllServerLocations() {
        geoJob?.cancel()
        geoJob = viewModelScope.launch {
            val pm = getApplication<Application>().getSystemService(Context.POWER_SERVICE) as? PowerManager
            if (pm?.isPowerSaveMode == true) return@launch
            val snapshot = _uiState.value.servers
            if (snapshot.isEmpty() || !feedRepo.isNetworkConnected()) return@launch
            val hostsNeeded = snapshot
                .mapNotNull { GeoIpResolver.extractHostFromUri(it.config)?.lowercase() }
                .distinct()
                .filter { host ->
                    !GeoIpResolver.isPrivateOrLocalHost(host) && !geoCache.containsKey(host)
                }
            if (hostsNeeded.isEmpty()) return@launch

            var cacheUpdated = false
            hostsNeeded.chunked(3).forEach { batch ->
                val resolvedBatch = batch.map { host ->
                    async {
                        val sampleConfig = snapshot.firstOrNull {
                            GeoIpResolver.extractHostFromUri(it.config)?.equals(host, ignoreCase = true) == true
                        }?.config ?: return@async null
                        val info = GeoIpResolver.lookupServerGeo(sampleConfig) ?: return@async null
                        host to info
                    }
                }.awaitAll().filterNotNull()

                if (resolvedBatch.isNotEmpty()) {
                    resolvedBatch.forEach { (host, info) ->
                        geoCache[host] = info
                    }
                    cacheUpdated = true
                    _uiState.update { state ->
                        val updatedServers = state.servers.map { node ->
                            val host = GeoIpResolver.extractHostFromUri(node.config)?.lowercase()
                            val info = if (host != null) geoCache[host] else null
                            if (info != null) node.copy(geo = info) else node
                        }
                        state.copy(servers = updatedServers)
                    }
                }
            }
            if (cacheUpdated) {
                prefs.saveGeoCache(geoCache)
            }
        }
    }

    // === IMPORT CONFIG & CUSTOM PROTOCOL BUILDER ===

    fun updateImportInputText(text: String) {
        _uiState.update { it.copy(importInputText = text) }
    }

    fun importFromClipboard() {
        triggerHaptic(HapticStyle.MEDIUM_CLICK)
        val clipboard =
            getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val text = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(getApplication())?.toString().orEmpty()
        if (text.isBlank()) {
            setImportStatus(
                my = "Clipboard ထဲတွင် Config link မတွေ့ပါ။ အောက်ပါနေရာတွင် ကိုယ်တိုင်ကူးထည့်နိုင်သည်။",
                en = "No clipboard text found. Paste a link into the box below.",
                isError = true,
            )
            return
        }
        placeImportedContent(text, "Clipboard")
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
        if (uris.isEmpty()) {
            setImportStatus(
                my = "Config link မတွေ့ပါ။ VLESS, VMess, Trojan သို့မဟုတ် SS link ပါဝင်ကြောင်း စစ်ပါ။",
                en = "No supported config links found. Use VLESS, VMess, Trojan, or SS links.",
                isError = true,
            )
            return
        }
        _uiState.update { it.copy(importInputText = uris.joinToString("\n")) }
        setImportStatus(
            my = "$sourceLabel မှ link ${uris.size} ခု ရရှိပါပြီ။ စစ်ဆေးပြီး Save Config(s) ကိုနှိပ်ပါ။",
            en = "${uris.size} link(s) loaded from $sourceLabel. Review them, then tap Save Config(s).",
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
        triggerHaptic(HapticStyle.HEAVY_ACTION)
        val extracted = ConfigUriCodec.extractConfigUris(_uiState.value.importInputText)
        if (extracted.isEmpty()) {
            setImportStatus(
                my = "သိမ်းဆည်းနိုင်သော Config link မတွေ့ပါ။",
                en = "No supported config links to save.",
                isError = true,
            )
            return
        }

        val currentCustom = _uiState.value.importedConfigs.toMutableList()
        var addedCount = 0
        extracted.forEach { uri ->
            if (currentCustom.any { it.config == uri }) return@forEach
            val protocol = feedRepo.detectProtocol(uri)
            val hashIdx = uri.lastIndexOf('#')
            val name = if (hashIdx != -1 && hashIdx < uri.lastIndex) {
                try {
                    URLDecoder.decode(uri.substring(hashIdx + 1), StandardCharsets.UTF_8.name())
                } catch (_: Exception) {
                    uri.substring(hashIdx + 1)
                }
            } else {
                "Imported ${currentCustom.size + 1}"
            }
            currentCustom.add(
                ServerNode(
                    id = "custom-${System.currentTimeMillis()}-$addedCount",
                    name = name.ifBlank { "Imported ${currentCustom.size + 1}" },
                    description = "Custom",
                    location = "Custom",
                    protocol = protocol,
                    config = uri,
                    pingMs = 0,
                    health = ServerHealth.UNKNOWN,
                    isCustom = true,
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
        val remoteOnly = _uiState.value.servers.filterNot { it.isCustom }
        val merged = remoteOnly + currentCustom
        val selectedConfig = _uiState.value.activeServer?.config ?: prefs.getSelectedConfig()
        val activeIdx = merged.indexOfFirst { it.config == selectedConfig }.takeIf { it >= 0 } ?: 0

        _uiState.update {
            it.copy(
                importInputText = "",
                importedConfigs = currentCustom,
                servers = merged,
                activeServerIndex = activeIdx,
            )
        }
        setImportStatus(
            my = "Config $addedCount ခု အောင်မြင်စွာ ထည့်သွင်းပြီးပါပြီ။",
            en = "$addedCount config(s) added successfully.",
            isError = false,
        )
        addLog(LogLevel.OK, LogCategory.SYS, "Imported $addedCount custom config(s).")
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
        if (preset == DnsPreset.CUSTOM) return
        updateCoreSettings("DNS preset applied: ${preset.label}.") {
            it.copy(remoteDns = preset.remoteDoh, directDns = preset.directDns)
        }
        showDnsSavedFeedback(preset.label)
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
    }
}
