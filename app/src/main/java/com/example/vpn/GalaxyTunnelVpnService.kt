package com.example.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.GalaxyPreferences
import com.example.model.ConnectionMode
import com.example.model.CoreSettings
import com.example.model.LogCategory
import com.example.model.LogLevel
import com.example.model.SplitTunnelMode
import com.example.model.VpnConnectionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import libv2ray.CoreCallbackHandler
import libv2ray.CoreController
import libv2ray.Libv2ray

/**
 * Runs in dedicated ":xray" process so libgojni.so never interferes with UI RenderThread logging
 * and Xray-core maintains an independent lifecycle from the UI Activity.
 */
class GalaxyTunnelVpnService : VpnService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var startStopJob: Job? = null
    private var telemetryJob: Job? = null
    private var pauseJob: Job? = null

    @Volatile
    private var coreController: CoreController? = null

    @Volatile
    private var vpnInterface: ParcelFileDescriptor? = null

    @Volatile
    private var currentSnapshot: VpnRuntimeSnapshot = VpnRuntimeSnapshot()

    @Volatile
    private var isUiVisible: Boolean = true

    @Volatile
    private var sessionStartedAtMs: Long = 0L

    @Volatile
    private var pauseResumeAtMs: Long = 0L

    private var currentServerName: String = ""
    private var currentServerUri: String = ""
    private var currentSettingsJson: String? = null
    private var currentModeLabel: String = "VPN"

    private val uiVisibilityReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != VpnIpc.ACTION_UI_VISIBILITY) return
            val visible = intent.getBooleanExtra(VpnIpc.EXTRA_UI_VISIBLE, true)
            val becameVisible = !isUiVisible && visible
            isUiVisible = visible
            if (becameVisible && currentSnapshot.state == VpnConnectionState.CONNECTED) {
                val nowSec = if (sessionStartedAtMs > 0L) {
                    ((System.currentTimeMillis() - sessionStartedAtMs) / 1000L).coerceAtLeast(0L)
                } else {
                    currentSnapshot.durationSeconds
                }
                val synced = currentSnapshot.copy(durationSeconds = nowSec)
                currentSnapshot = synced
                broadcastState(synced)
            } else if (becameVisible && currentSnapshot.state == VpnConnectionState.PAUSED) {
                val remSec = if (pauseResumeAtMs > 0L) {
                    ((pauseResumeAtMs - System.currentTimeMillis() + 999L) / 1000L).coerceAtLeast(0L)
                } else {
                    0L
                }
                val synced = currentSnapshot.copy(pauseRemainingSeconds = remSec)
                currentSnapshot = synced
                broadcastState(synced)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        ContextCompat.registerReceiver(
            this,
            uiVisibilityReceiver,
            IntentFilter(VpnIpc.ACTION_UI_VISIBILITY),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopTunnel(userRequested = true)
                return START_NOT_STICKY
            }

            ACTION_PAUSE -> {
                val durationSec = intent.getLongExtra(EXTRA_PAUSE_DURATION_SEC, 0L).coerceAtLeast(0L)
                pauseTunnel(durationSec)
                return START_STICKY
            }

            ACTION_RESUME -> {
                resumeTunnel()
                return START_STICKY
            }

            ACTION_INIT_CORE -> {
                handleCoreInitRequest()
                return START_NOT_STICKY
            }

            ACTION_PING_SERVER -> {
                val serverId = intent.getStringExtra(EXTRA_SERVER_ID).orEmpty()
                val serverName = intent.getStringExtra(EXTRA_SERVER_NAME).orEmpty()
                val serverUri = intent.getStringExtra(EXTRA_SERVER_URI).orEmpty()
                if (serverId.isNotBlank() && serverUri.isNotBlank()) {
                    handlePingRequest(serverId, serverName, serverUri)
                }
                return START_NOT_STICKY
            }

            ACTION_START -> {
                val serverName = intent.getStringExtra(EXTRA_SERVER_NAME).orEmpty().ifBlank { "Galaxy Node" }
                val serverUri = intent.getStringExtra(EXTRA_SERVER_URI).orEmpty().trim()
                val settingsJson = intent.getStringExtra(EXTRA_SETTINGS_JSON)
                if (serverUri.isBlank()) {
                    emitLog(LogLevel.ERR, LogCategory.VPN, "Cannot start tunnel: empty config URI.")
                    stopSelf()
                    return START_NOT_STICKY
                }
                startTunnel(serverName, serverUri, settingsJson)
                return START_STICKY
            }

            else -> {
                return START_NOT_STICKY
            }
        }
    }

    private fun handleCoreInitRequest() {
        serviceScope.launch {
            val geoInit = GeoAssetManager.ensureAssetsAndInitCore(applicationContext)
            val infoIntent = Intent(VpnIpc.ACTION_CORE_INFO).apply {
                setPackage(packageName)
                putExtra(VpnIpc.EXTRA_CORE_VERSION, geoInit.coreVersion)
                putExtra(VpnIpc.EXTRA_GEO_READY, geoInit.geoReady)
            }
            sendBroadcast(infoIntent)
            // Re-sync current VPN snapshot in case UI reopened while VPN was already active
            broadcastState(currentSnapshot)
        }
    }

    private fun handlePingRequest(serverId: String, serverName: String, serverUri: String) {
        serviceScope.launch {
            val delayMs = try {
                GeoAssetManager.ensureAssetsAndInitCore(applicationContext)
                val testConfig = XrayConfigGenerator.generateDelayTestConfig(serverUri).getOrNull()
                if (testConfig != null) {
                    withTimeoutOrNull(6500L) {
                        Libv2ray.measureOutboundDelay(testConfig, "https://www.gstatic.com/generate_204")
                    } ?: -1L
                } else {
                    -2L
                }
            } catch (_: Throwable) {
                -2L
            }

            val resultIntent = Intent(VpnIpc.ACTION_PING_RESULT).apply {
                setPackage(packageName)
                putExtra(VpnIpc.EXTRA_SERVER_ID, serverId)
                putExtra(VpnIpc.EXTRA_SERVER_NAME, serverName)
                putExtra(VpnIpc.EXTRA_PING_MS, delayMs)
            }
            sendBroadcast(resultIntent)
        }
    }

    private fun startTunnel(serverName: String, serverUri: String, settingsJson: String?) {
        pauseJob?.cancel()
        pauseJob = null
        pauseResumeAtMs = 0L
        startStopJob?.cancel()
        startStopJob = serviceScope.launch {
            try {
                teardownCoreAndTun()

                val settings = VpnIpc.decodeCoreSettings(settingsJson)
                    ?: GalaxyPreferences(applicationContext).getCoreSettings()
                currentServerName = serverName
                currentServerUri = serverUri
                currentSettingsJson = settingsJson
                currentModeLabel = if (settings.connectionMode == ConnectionMode.VPN) {
                    "VPN"
                } else {
                    "Proxy 127.0.0.1:${XrayConfigGenerator.LOCAL_SOCKS_PORT}"
                }

                updateAndBroadcastState(
                    VpnRuntimeSnapshot(
                        state = VpnConnectionState.CONNECTING,
                        activeServerName = serverName,
                        activeServerUri = serverUri,
                        modeLabel = currentModeLabel,
                    )
                )

                startForegroundSafe(
                    buildNotification(
                        title = "Galaxy Tunnel · $serverName",
                        content = "Connecting ($currentModeLabel)...",
                    )
                )

                emitLog(
                    LogLevel.INFO,
                    LogCategory.VPN,
                    "Starting Xray Core [$serverName] in ${settings.connectionMode.key} mode...",
                )

                val geoInit = GeoAssetManager.ensureAssetsAndInitCore(applicationContext)
                emitLog(
                    LogLevel.INFO,
                    LogCategory.SYS,
                    "Xray ${geoInit.coreVersion} · Geo assets: ${if (geoInit.geoReady) "Ready" else "Fallback CIDR"}",
                )

                val configJson = XrayConfigGenerator.generateTunnelConfig(
                    rawUri = serverUri,
                    settings = settings,
                    hasGeoFiles = geoInit.geoReady,
                ).getOrElse { err ->
                    throw IllegalStateException("Config build failed: ${err.message}", err)
                }

                var tunFd = 0
                if (settings.connectionMode == ConnectionMode.VPN) {
                    val pfd = establishVpnTun(settings)
                        ?: throw IllegalStateException("Android VPN interface could not be established (permission revoked or busy).")
                    vpnInterface = pfd
                    tunFd = pfd.fd
                    emitLog(
                        LogLevel.INFO,
                        LogCategory.VPN,
                        "TUN interface established (Session: Galaxy Tunnel, MTU ${XrayConfigGenerator.TUN_MTU}).",
                    )
                }

                val callback = object : CoreCallbackHandler {
                    override fun startup(): Long = 0L

                    override fun shutdown(): Long {
                        serviceScope.launch {
                            val st = currentSnapshot.state
                            if (st == VpnConnectionState.CONNECTED || st == VpnConnectionState.CONNECTING) {
                                stopTunnel(userRequested = false)
                            }
                        }
                        return 0L
                    }

                    override fun onEmitStatus(code: Long, status: String?): Long {
                        val msg = status?.trim().orEmpty()
                        if (msg.isNotEmpty()) {
                            emitLog(LogLevel.INFO, LogCategory.VPN, "Core: $msg")
                        }
                        return 0L
                    }
                }

                val controller = Libv2ray.newCoreController(callback)
                coreController = controller
                controller.startLoop(configJson, tunFd)

                if (!controller.isRunning) {
                    throw IllegalStateException("Xray Core failed to enter running state.")
                }

                updateAndBroadcastState(
                    VpnRuntimeSnapshot(
                        state = VpnConnectionState.CONNECTED,
                        activeServerName = serverName,
                        activeServerUri = serverUri,
                        modeLabel = currentModeLabel,
                        durationSeconds = 0L,
                        downBytesPerSec = 0L,
                        upBytesPerSec = 0L,
                        lastError = null,
                    )
                )

                emitLog(
                    LogLevel.OK,
                    LogCategory.VPN,
                    "Connected to $serverName ($currentModeLabel).",
                )

                updateNotification(
                    title = "Galaxy Tunnel · $serverName",
                    content = "$currentModeLabel · ⬇ 0.0 KB/s · ⬆ 0.0 KB/s",
                    isConnected = true,
                )

                startTelemetryLoop(controller)
            } catch (t: Throwable) {
                val errMsg = t.message?.take(180) ?: "Failed to start Xray Core"
                emitLog(LogLevel.ERR, LogCategory.VPN, "Tunnel error: $errMsg")
                teardownCoreAndTun()
                updateAndBroadcastState(
                    VpnRuntimeSnapshot(
                        state = VpnConnectionState.DISCONNECTED,
                        lastError = errMsg,
                    )
                )
                stopForegroundClean()
                stopSelf()
            }
        }
    }

    private fun establishVpnTun(settings: CoreSettings): ParcelFileDescriptor? {
        val builder = Builder()
            .setSession("Galaxy Tunnel")
            .setMtu(XrayConfigGenerator.TUN_MTU)
            .addAddress("10.10.14.1", 30)
            .addRoute("0.0.0.0", 0)

        val dnsIps = XrayConfigGenerator.parseDirectDnsIps(settings.directDns)
            .ifEmpty { listOf("1.1.1.1", "8.8.8.8") }
        dnsIps.take(2).forEach { ip ->
            try {
                builder.addDnsServer(ip)
            } catch (_: Exception) {
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            builder.setMetered(false)
        }

        val selected = settings.selectedAppPackages
        if (settings.splitTunnelMode == SplitTunnelMode.PROXY_ONLY_SELECTED && selected.isNotEmpty()) {
            var addedAllowed = 0
            selected.forEach { pkg ->
                if (pkg != packageName) {
                    try {
                        builder.addAllowedApplication(pkg)
                        addedAllowed++
                    } catch (_: Exception) {
                    }
                }
            }
            if (addedAllowed == 0) {
                try {
                    builder.addDisallowedApplication(packageName)
                } catch (_: Exception) {
                }
            }
        } else {
            try {
                builder.addDisallowedApplication(packageName)
            } catch (_: Exception) {
            }
            selected.forEach { pkg ->
                try {
                    builder.addDisallowedApplication(pkg)
                } catch (_: Exception) {
                }
            }
        }

        return builder.establish()
    }

    private fun startTelemetryLoop(controller: CoreController) {
        telemetryJob?.cancel()
        telemetryJob = serviceScope.launch {
            val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
            val startedAtMs = System.currentTimeMillis()
            sessionStartedAtMs = startedAtMs
            var lastPollMs = startedAtMs
            var lastNotifContent = ""
            var notifCounter = 0

            while (isActive && controller.isRunning) {
                val screenOn = try {
                    powerManager?.isInteractive != false
                } catch (_: Exception) {
                    true
                }

                // 1. Screen OFF: zero stats polling, zero broadcasts, zero notification churn
                if (!screenOn) {
                    delay(15_000L)
                    lastPollMs = System.currentTimeMillis()
                    continue
                }

                val isPowerSave = try {
                    powerManager?.isPowerSaveMode == true
                } catch (_: Exception) {
                    false
                }

                // 2. Adaptive polling cadence respecting foreground visibility and system Power Saver
                val pollDelayMs = when {
                    !isUiVisible && isPowerSave -> 15_000L
                    !isUiVisible -> 8_000L
                    isPowerSave -> 3_000L
                    else -> 2_000L
                }
                delay(pollDelayMs)
                if (!isActive || !controller.isRunning) break

                val nowMs = System.currentTimeMillis()
                val deltaSec = ((nowMs - lastPollMs).coerceAtLeast(500L)) / 1000.0
                lastPollMs = nowMs

                val statsRaw = try {
                    controller.queryAllOutboundTrafficStats().orEmpty()
                } catch (_: Throwable) {
                    ""
                }

                val (upDelta, downDelta) = parseTrafficStats(statsRaw)
                val upRate = (upDelta / deltaSec).toLong().coerceAtLeast(0L)
                val downRate = (downDelta / deltaSec).toLong().coerceAtLeast(0L)
                val durationSec = ((nowMs - startedAtMs) / 1000L).coerceAtLeast(0L)

                val updated = currentSnapshot.copy(
                    state = VpnConnectionState.CONNECTED,
                    durationSeconds = durationSec,
                    downBytesPerSec = downRate,
                    upBytesPerSec = upRate,
                    totalDownBytes = currentSnapshot.totalDownBytes + downDelta,
                    totalUpBytes = currentSnapshot.totalUpBytes + upDelta,
                )
                currentSnapshot = updated

                // Only wake UI process with IPC broadcast when UI is actually visible on screen
                if (isUiVisible) {
                    broadcastState(updated)
                }

                // Update status bar notification sparingly & skip identical text to avoid SystemUI CPU churn
                notifCounter++
                val shouldUpdateNotif = !isUiVisible || notifCounter % 2 == 0
                if (shouldUpdateNotif) {
                    val content = "$currentModeLabel · ⬇ ${formatSpeed(downRate)} · ⬆ ${formatSpeed(upRate)}"
                    if (content != lastNotifContent) {
                        lastNotifContent = content
                        updateNotification(
                            title = "Galaxy Tunnel · $currentServerName",
                            content = content,
                        )
                    }
                }
            }
        }
    }

    private fun parseTrafficStats(raw: String): Pair<Long, Long> {
        if (raw.isBlank()) return 0L to 0L
        var upBytes = 0L
        var downBytes = 0L

        raw.split(';').forEach { entry ->
            val parts = entry.trim().split(',')
            if (parts.size >= 3) {
                val tag = parts[0].trim().lowercase()
                val direction = parts[1].trim().lowercase()
                val value = parts[2].trim().toLongOrNull() ?: 0L
                if (tag != "block" && value > 0L) {
                    when (direction) {
                        "uplink" -> upBytes += value
                        "downlink" -> downBytes += value
                    }
                }
            }
        }
        return upBytes to downBytes
    }

    private fun pauseTunnel(durationSec: Long) {
        val savedName = currentServerName.ifBlank { currentSnapshot.activeServerName }
        val savedUri = currentServerUri.ifBlank { currentSnapshot.activeServerUri }
        if (savedUri.isBlank()) {
            stopTunnel(userRequested = true)
            return
        }
        startStopJob?.cancel()
        pauseJob?.cancel()
        pauseResumeAtMs = if (durationSec > 0L) System.currentTimeMillis() + durationSec * 1000L else 0L

        startForegroundSafe(
            buildNotification(
                title = "Galaxy Tunnel · Paused",
                content = if (durationSec > 0L) {
                    "Auto-resume in ${formatShortCountdown(durationSec)} · $savedName"
                } else {
                    "Direct internet active · $savedName"
                },
                isPaused = true,
            )
        )

        startStopJob = serviceScope.launch {
            // Update state BEFORE tearing down core so shutdown callback knows we are PAUSED
            updateAndBroadcastState(
                VpnRuntimeSnapshot(
                    state = VpnConnectionState.PAUSED,
                    activeServerName = savedName,
                    activeServerUri = savedUri,
                    modeLabel = currentModeLabel,
                    durationSeconds = 0L,
                    downBytesPerSec = 0L,
                    upBytesPerSec = 0L,
                    pauseRemainingSeconds = durationSec,
                )
            )
            teardownCoreAndTun()
            emitLog(
                LogLevel.INFO,
                LogCategory.VPN,
                if (durationSec > 0L) {
                    "VPN paused for ${durationSec / 60L}m (direct internet active)."
                } else {
                    "VPN paused until resumed (direct internet active)."
                },
            )

            if (durationSec > 0L) {
                pauseJob = serviceScope.launch {
                    while (isActive && currentSnapshot.state == VpnConnectionState.PAUSED) {
                        val remMs = pauseResumeAtMs - System.currentTimeMillis()
                        if (remMs <= 0L) {
                            emitLog(LogLevel.INFO, LogCategory.VPN, "Pause timer finished — resuming $savedName.")
                            resumeTunnel()
                            break
                        }
                        val remSec = (remMs + 999L) / 1000L
                        val updated = currentSnapshot.copy(pauseRemainingSeconds = remSec)
                        updateAndBroadcastState(updated)
                        updateNotification(
                            title = "Galaxy Tunnel · Paused",
                            content = "Auto-resume in ${formatShortCountdown(remSec)} · $savedName",
                            isPaused = true,
                        )
                        delay(1000L)
                    }
                }
            }
        }
    }

    private fun resumeTunnel() {
        val savedName = currentServerName.ifBlank { currentSnapshot.activeServerName }
        val savedUri = currentServerUri.ifBlank { currentSnapshot.activeServerUri }
        if (savedUri.isBlank()) {
            stopTunnel(userRequested = true)
            return
        }
        pauseJob?.cancel()
        pauseJob = null
        pauseResumeAtMs = 0L
        emitLog(LogLevel.INFO, LogCategory.VPN, "Resuming VPN [$savedName]...")
        startTunnel(savedName, savedUri, currentSettingsJson)
    }

    private fun formatShortCountdown(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val m = safe / 60L
        val s = safe % 60L
        return String.format(java.util.Locale.US, "%02d:%02d", m, s)
    }

    private fun stopTunnel(userRequested: Boolean) {
        pauseJob?.cancel()
        pauseJob = null
        pauseResumeAtMs = 0L
        startStopJob?.cancel()
        startStopJob = serviceScope.launch {
            val totalUsed = currentSnapshot.totalDownBytes + currentSnapshot.totalUpBytes
            val usedSuffix = if (totalUsed > 0L) " (Used ${formatBytes(totalUsed)})" else ""
            teardownCoreAndTun()
            updateAndBroadcastState(VpnRuntimeSnapshot(state = VpnConnectionState.DISCONNECTED))
            emitLog(
                LogLevel.INFO,
                LogCategory.VPN,
                (if (userRequested) "VPN disconnected by user" else "VPN session stopped") + "$usedSuffix.",
            )
            stopForegroundClean()
            stopSelf()
        }
    }

    private fun teardownCoreAndTun() {
        telemetryJob?.cancel()
        telemetryJob = null

        val controller = coreController
        coreController = null
        if (controller != null) {
            try {
                if (controller.isRunning) {
                    controller.stopLoop()
                }
            } catch (_: Throwable) {
            }
        }

        val pfd = vpnInterface
        vpnInterface = null
        if (pfd != null) {
            try {
                pfd.close()
            } catch (_: Exception) {
            }
        }
    }

    private fun updateAndBroadcastState(snapshot: VpnRuntimeSnapshot) {
        currentSnapshot = snapshot
        broadcastState(snapshot)
    }

    private fun broadcastState(snapshot: VpnRuntimeSnapshot) {
        val intent = Intent(VpnIpc.ACTION_STATE_UPDATE).apply {
            setPackage(packageName)
            putExtra(VpnIpc.EXTRA_STATE, snapshot.state.name)
            putExtra(VpnIpc.EXTRA_SERVER_NAME, snapshot.activeServerName)
            putExtra(VpnIpc.EXTRA_SERVER_URI, snapshot.activeServerUri)
            putExtra(VpnIpc.EXTRA_MODE_LABEL, snapshot.modeLabel)
            putExtra(VpnIpc.EXTRA_DURATION_SEC, snapshot.durationSeconds)
            putExtra(VpnIpc.EXTRA_DOWN_BPS, snapshot.downBytesPerSec)
            putExtra(VpnIpc.EXTRA_UP_BPS, snapshot.upBytesPerSec)
            putExtra(VpnIpc.EXTRA_TOTAL_DOWN_BYTES, snapshot.totalDownBytes)
            putExtra(VpnIpc.EXTRA_TOTAL_UP_BYTES, snapshot.totalUpBytes)
            putExtra(VpnIpc.EXTRA_PAUSE_REMAINING_SEC, snapshot.pauseRemainingSeconds)
            if (snapshot.lastError != null) {
                putExtra(VpnIpc.EXTRA_ERROR, snapshot.lastError)
            }
        }
        sendBroadcast(intent)
    }

    private fun emitLog(level: LogLevel, category: LogCategory, message: String) {
        val intent = Intent(VpnIpc.ACTION_LOG_EVENT).apply {
            setPackage(packageName)
            putExtra(VpnIpc.EXTRA_LOG_LEVEL, level.name)
            putExtra(VpnIpc.EXTRA_LOG_CATEGORY, category.name)
            putExtra(VpnIpc.EXTRA_LOG_MESSAGE, message)
        }
        sendBroadcast(intent)
    }

    override fun onRevoke() {
        emitLog(LogLevel.WARN, LogCategory.VPN, "VPN permission revoked by system.")
        stopTunnel(userRequested = false)
        super.onRevoke()
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(uiVisibilityReceiver)
        } catch (_: Exception) {
        }
        sessionStartedAtMs = 0L
        teardownCoreAndTun()
        updateAndBroadcastState(VpnRuntimeSnapshot(state = VpnConnectionState.DISCONNECTED))
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Galaxy Tunnel VPN",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Active Galaxy Tunnel VPN connection status and live speed"
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(
        title: String,
        content: String,
        isConnected: Boolean = false,
        isPaused: Boolean = false,
    ): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(this, GalaxyTunnelVpnService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_vpn_notification)
            .setContentTitle(title)
            .setContentText(content)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(openPending)

        if (isPaused) {
            val resumeIntent = Intent(this, GalaxyTunnelVpnService::class.java).apply {
                action = ACTION_RESUME
            }
            val resumePending = PendingIntent.getService(
                this,
                2,
                resumeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, "Resume", resumePending)
        } else if (isConnected) {
            val pauseIntent = Intent(this, GalaxyTunnelVpnService::class.java).apply {
                action = ACTION_PAUSE
                putExtra(EXTRA_PAUSE_DURATION_SEC, 300L)
            }
            val pausePending = PendingIntent.getService(
                this,
                3,
                pauseIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, "Pause 5m", pausePending)
        }

        return builder
            .addAction(0, "Disconnect", stopPending)
            .build()
    }

    private fun startForegroundSafe(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(
        title: String,
        content: String,
        isConnected: Boolean = currentSnapshot.state == VpnConnectionState.CONNECTED,
        isPaused: Boolean = currentSnapshot.state == VpnConnectionState.PAUSED,
    ) {
        try {
            val nm = getSystemService(NotificationManager::class.java)
            nm?.notify(NOTIFICATION_ID, buildNotification(title, content, isConnected = isConnected, isPaused = isPaused))
        } catch (_: Exception) {
        }
    }

    private fun stopForegroundClean() {
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
        }
    }

    companion object {
        const val ACTION_START = "com.galaxytunnel.vpn.ACTION_START"
        const val ACTION_STOP = "com.galaxytunnel.vpn.ACTION_STOP"
        const val ACTION_PAUSE = "com.galaxytunnel.vpn.ACTION_PAUSE"
        const val ACTION_RESUME = "com.galaxytunnel.vpn.ACTION_RESUME"
        const val ACTION_INIT_CORE = "com.galaxytunnel.vpn.ACTION_INIT_CORE"
        const val ACTION_PING_SERVER = "com.galaxytunnel.vpn.ACTION_PING_SERVER"

        const val EXTRA_SERVER_ID = "extra_server_id"
        const val EXTRA_SERVER_NAME = "extra_server_name"
        const val EXTRA_SERVER_URI = "extra_server_uri"
        const val EXTRA_SETTINGS_JSON = "extra_settings_json"
        const val EXTRA_PAUSE_DURATION_SEC = "extra_pause_duration_sec"

        private const val CHANNEL_ID = "galaxy_tunnel_vpn_channel"
        private const val NOTIFICATION_ID = 1001

        fun start(context: Context, serverName: String, serverUri: String, settings: CoreSettings) {
            val intent = Intent(context, GalaxyTunnelVpnService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_SERVER_NAME, serverName)
                putExtra(EXTRA_SERVER_URI, serverUri)
                putExtra(EXTRA_SETTINGS_JSON, VpnIpc.encodeCoreSettings(settings))
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun pause(context: Context, durationSeconds: Long) {
            val intent = Intent(context, GalaxyTunnelVpnService::class.java).apply {
                action = ACTION_PAUSE
                putExtra(EXTRA_PAUSE_DURATION_SEC, durationSeconds)
            }
            try {
                context.startService(intent)
            } catch (_: Exception) {
            }
        }

        fun resume(context: Context) {
            val intent = Intent(context, GalaxyTunnelVpnService::class.java).apply {
                action = ACTION_RESUME
            }
            try {
                context.startService(intent)
            } catch (_: Exception) {
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, GalaxyTunnelVpnService::class.java).apply {
                action = ACTION_STOP
            }
            try {
                context.startService(intent)
            } catch (_: Exception) {
            }
        }

        fun requestCoreInit(context: Context) {
            val intent = Intent(context, GalaxyTunnelVpnService::class.java).apply {
                action = ACTION_INIT_CORE
            }
            try {
                context.startService(intent)
            } catch (_: Exception) {
            }
        }

        fun requestServerPing(context: Context, serverId: String, serverName: String, serverUri: String) {
            val intent = Intent(context, GalaxyTunnelVpnService::class.java).apply {
                action = ACTION_PING_SERVER
                putExtra(EXTRA_SERVER_ID, serverId)
                putExtra(EXTRA_SERVER_NAME, serverName)
                putExtra(EXTRA_SERVER_URI, serverUri)
            }
            try {
                context.startService(intent)
            } catch (_: Exception) {
            }
        }
    }
}
