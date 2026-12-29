package com.example.vpn

import com.example.model.BypassMode
import com.example.model.ConnectionMode
import com.example.model.CoreSettings
import com.example.model.DnsPreset
import com.example.model.DomainStrategy
import com.example.model.SplitTunnelMode
import com.example.model.VpnConnectionState
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class VpnRuntimeSnapshot(
    val state: VpnConnectionState = VpnConnectionState.DISCONNECTED,
    val activeServerName: String = "",
    val activeServerUri: String = "",
    val modeLabel: String = "VPN",
    val durationSeconds: Long = 0L,
    val downBytesPerSec: Long = 0L,
    val upBytesPerSec: Long = 0L,
    val totalDownBytes: Long = 0L,
    val totalUpBytes: Long = 0L,
    val lastError: String? = null,
    val pauseRemainingSeconds: Long = 0L,
) {
    val formattedDuration: String
        get() = formatDuration(durationSeconds)

    val formattedDownSpeed: String
        get() = formatSpeed(downBytesPerSec)

    val formattedUpSpeed: String
        get() = formatSpeed(upBytesPerSec)
}

object VpnIpc {
    // Broadcasts sent from :xray service process -> UI process (package-scoped, RECEIVER_NOT_EXPORTED)
    const val ACTION_STATE_UPDATE = "com.galaxytunnel.vpn.IPC_STATE_UPDATE"
    const val ACTION_LOG_EVENT = "com.galaxytunnel.vpn.IPC_LOG_EVENT"
    const val ACTION_CORE_INFO = "com.galaxytunnel.vpn.IPC_CORE_INFO"
    const val ACTION_PING_RESULT = "com.galaxytunnel.vpn.IPC_PING_RESULT"
    const val ACTION_UI_VISIBILITY = "com.galaxytunnel.vpn.IPC_UI_VISIBILITY"
    const val EXTRA_UI_VISIBLE = "ui_visible"

    // State update extras
    const val EXTRA_STATE = "state"
    const val EXTRA_SERVER_NAME = "server_name"
    const val EXTRA_SERVER_URI = "server_uri"
    const val EXTRA_MODE_LABEL = "mode_label"
    const val EXTRA_DURATION_SEC = "duration_sec"
    const val EXTRA_DOWN_BPS = "down_bps"
    const val EXTRA_UP_BPS = "up_bps"
    const val EXTRA_TOTAL_DOWN_BYTES = "total_down_bytes"
    const val EXTRA_TOTAL_UP_BYTES = "total_up_bytes"
    const val EXTRA_ERROR = "error"
    const val EXTRA_PAUSE_REMAINING_SEC = "pause_remaining_sec"

    // Log event extras
    const val EXTRA_LOG_LEVEL = "log_level"
    const val EXTRA_LOG_CATEGORY = "log_category"
    const val EXTRA_LOG_MESSAGE = "log_message"

    // Core info extras
    const val EXTRA_CORE_VERSION = "core_version"
    const val EXTRA_GEO_READY = "geo_ready"

    // Ping result extras
    const val EXTRA_SERVER_ID = "server_id"
    const val EXTRA_PING_MS = "ping_ms"

    fun encodeCoreSettings(settings: CoreSettings): String {
        return JSONObject().apply {
            put("connectionMode", settings.connectionMode.key)
            put("bypassMode", settings.bypassMode.key)
            put("remoteDns", settings.remoteDns)
            put("directDns", settings.directDns)
            put("domainStrategy", settings.domainStrategy.key)
            put("enableSniffing", settings.enableSniffing)
            put("enableMux", settings.enableMux)
            put("splitTunnelMode", settings.splitTunnelMode.key)
            put("vibrationEnabled", settings.vibrationEnabled)
            put("selectedApps", JSONArray().apply { settings.selectedAppPackages.forEach { put(it) } })
        }.toString()
    }

    fun decodeCoreSettings(rawJson: String?): CoreSettings? {
        if (rawJson.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(rawJson)
            val appsArr = obj.optJSONArray("selectedApps")
            val apps = mutableSetOf<String>()
            if (appsArr != null) {
                for (i in 0 until appsArr.length()) {
                    val pkg = appsArr.optString(i).trim()
                    if (pkg.isNotEmpty()) apps.add(pkg)
                }
            }
            CoreSettings(
                connectionMode = ConnectionMode.fromKey(obj.optString("connectionMode")),
                bypassMode = BypassMode.fromKey(obj.optString("bypassMode")),
                remoteDns = obj.optString("remoteDns", DnsPreset.CLOUDFLARE.remoteDoh),
                directDns = obj.optString("directDns", DnsPreset.CLOUDFLARE.directDns),
                domainStrategy = DomainStrategy.fromKey(obj.optString("domainStrategy")),
                enableSniffing = obj.optBoolean("enableSniffing", true),
                enableMux = obj.optBoolean("enableMux", false),
                splitTunnelMode = SplitTunnelMode.fromKey(obj.optString("splitTunnelMode")),
                selectedAppPackages = apps,
                vibrationEnabled = obj.optBoolean("vibrationEnabled", true),
            )
        } catch (_: Exception) {
            null
        }
    }
}

fun formatDuration(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val hours = safe / 3600
    val minutes = (safe % 3600) / 60
    val seconds = safe % 60
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
}

fun formatSpeed(bytesPerSec: Long): String {
    val b = bytesPerSec.coerceAtLeast(0L).toDouble()
    return when {
        b >= 1_048_576.0 -> String.format(Locale.US, "%.2f MB/s", b / 1_048_576.0)
        b >= 1024.0 -> String.format(Locale.US, "%.1f KB/s", b / 1024.0)
        b > 0.0 -> String.format(Locale.US, "%.1f KB/s", b / 1024.0)
        else -> "0.0 KB/s"
    }
}

fun formatBytes(bytes: Long): String {
    val b = bytes.coerceAtLeast(0L).toDouble()
    return when {
        b >= 1_073_741_824.0 -> String.format(Locale.US, "%.2f GB", b / 1_073_741_824.0)
        b >= 1_048_576.0 -> String.format(Locale.US, "%.2f MB", b / 1_048_576.0)
        b >= 1024.0 -> String.format(Locale.US, "%.1f KB", b / 1024.0)
        else -> "${b.toLong()} B"
    }
}
