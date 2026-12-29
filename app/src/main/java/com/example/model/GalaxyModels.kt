package com.example.model

enum class AppLanguage(val code: String) {
    MY("my"),
    EN("en"),
    ;

    companion object {
        fun fromCode(code: String?): AppLanguage =
            if (code == "en") EN else MY
    }
}

enum class AppThemeMode(val key: String) {
    DARK("dark"),
    LIGHT("light"),
    ;

    companion object {
        fun fromKey(key: String?): AppThemeMode =
            if (key == "light") LIGHT else DARK
    }
}

enum class AppFontSize(val key: String, val scale: Float) {
    SMALL("small", 0.85f),
    MEDIUM("medium", 1.00f),
    LARGE("large", 1.15f),
    ;

    companion object {
        fun fromKey(key: String?): AppFontSize = when (key) {
            "small" -> SMALL
            "large" -> LARGE
            else -> MEDIUM
        }
    }
}

enum class AppDestination {
    SERVERS,
    IMPORT,
    SETTINGS,
    LOGS,
    PRIVACY,
    ABOUT,
    HELP,
}

enum class VpnConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    PAUSED,
}

enum class ServerHealth {
    UNKNOWN,
    CHECKING,
    ONLINE,
    SLOW,
    OFFLINE,
}

data class ServerGeoInfo(
    val ip: String = "",
    val countryCode: String = "",
    val country: String = "",
    val city: String = "",
    val org: String = "",
    val isCdn: Boolean = false,
    val timestamp: Long = 0L,
)

data class ExitIpInfo(
    val ip: String,
    val countryCode: String,
    val flag: String,
    val place: String,
    val org: String = "",
)

sealed interface ExitIpState {
    data object Idle : ExitIpState
    data object Checking : ExitIpState
    data class Verified(val info: ExitIpInfo) : ExitIpState
    data object Unavailable : ExitIpState
}

data class DnsFeedbackMessage(
    val message: String,
    val isError: Boolean = false,
    val errorField: String? = null,
)

const val OFFICIAL_GROUP_ID = "official"
const val CUSTOM_GROUP_ID = "custom"

data class ServerGroup(
    val id: String,
    val name: String,
)

data class PingCacheEntry(
    val pingMs: Int = 0,
    val health: ServerHealth = ServerHealth.UNKNOWN,
    val testedAt: Long = 0L,
)

data class ServerNode(
    val id: String,
    val name: String,
    val description: String = "Galaxy Node",
    val location: String = "Global",
    val protocol: String,
    val config: String,
    val pingMs: Int = 0,
    val health: ServerHealth = ServerHealth.UNKNOWN,
    val isCustom: Boolean = false,
    val groupId: String = OFFICIAL_GROUP_ID,
    val pingTestedAt: Long = 0L,
    val geo: ServerGeoInfo? = null,
)

enum class LogLevel {
    OK,
    INFO,
    WARN,
    ERR,
}

enum class LogCategory {
    VPN,
    NET,
    SYS,
}

enum class LogFilter {
    ALL,
    VPN,
    NET,
    SYS,
}

data class ConnectionLogEntry(
    val id: String,
    val timestamp: String,
    val level: LogLevel,
    val category: LogCategory,
    val message: String,
)

enum class SplashStepStatus {
    WAIT,
    ACTIVE,
    DONE,
    WARN,
}

data class SplashStepInfo(
    val status: SplashStepStatus = SplashStepStatus.WAIT,
    val detail: String = "Wait",
)

data class StartupPipelineState(
    val isVisible: Boolean = true,
    val isLaunching: Boolean = false,
    val progress: Float = 0f,
    val statusTextMy: String = "ချိတ်ဆက်မှု စစ်ဆေးနေသည်...",
    val statusTextEn: String = "Checking connection...",
    val coreStep: SplashStepInfo = SplashStepInfo(SplashStepStatus.ACTIVE, "Init"),
    val syncStep: SplashStepInfo = SplashStepInfo(SplashStepStatus.WAIT, "Wait"),
    val pingStep: SplashStepInfo = SplashStepInfo(SplashStepStatus.WAIT, "Wait"),
)

enum class UpdateTone {
    NORMAL,
    SUCCESS,
    ERROR,
}

enum class ConnectionMode(val key: String) {
    VPN("VPN"),
    PROXY("PROXY"),
    ;

    companion object {
        fun fromKey(key: String?): ConnectionMode =
            if (key == "PROXY") PROXY else VPN
    }
}

enum class BypassMode(val key: String) {
    GLOBAL("GLOBAL"),
    LAN_CHINA("LAN_CHINA"),
    LAN("LAN"),
    ;

    companion object {
        fun fromKey(key: String?): BypassMode = when (key) {
            "LAN_CHINA" -> LAN_CHINA
            "LAN" -> LAN
            else -> GLOBAL
        }
    }
}

enum class DomainStrategy(val key: String) {
    IP_IF_NON_MATCH("IPIfNonMatch"),
    AS_IS("AsIs"),
    IP_ON_DEMAND("IPOnDemand"),
    ;

    companion object {
        fun fromKey(key: String?): DomainStrategy = when (key) {
            "AsIs" -> AS_IS
            "IPOnDemand" -> IP_ON_DEMAND
            else -> IP_IF_NON_MATCH
        }
    }
}

enum class DnsPreset(
    val key: String,
    val label: String,
    val remoteDoh: String,
    val directDns: String,
) {
    CLOUDFLARE("CLOUDFLARE", "Cloudflare DoH", "https://cloudflare-dns.com/dns-query", "1.1.1.1, 1.0.0.1"),
    GOOGLE("GOOGLE", "Google DoH", "https://dns.google/dns-query", "8.8.8.8, 8.8.4.4"),
    QUAD9("QUAD9", "Quad9 DoH", "https://dns.quad9.net/dns-query", "9.9.9.9, 149.112.112.112"),
    ADGUARD("ADGUARD", "AdGuard DoH", "https://dns.adguard-dns.com/dns-query", "94.140.14.14, 94.140.15.15"),
    ALIDNS("ALIDNS", "AliDNS DoH", "https://dns.alidns.com/dns-query", "223.5.5.5, 223.6.6.6"),
    CUSTOM("CUSTOM", "Custom DNS Configuration", "", ""),
    ;

    companion object {
        const val LEGACY_ADGUARD_DOH = "https://dns.adguard.com/dns-query"

        fun normalizeLegacyRemoteDoh(raw: String): String {
            val r = raw.trim()
            return if (r == LEGACY_ADGUARD_DOH) ADGUARD.remoteDoh else r
        }

        fun detect(remote: String, direct: String): DnsPreset {
            val r = normalizeLegacyRemoteDoh(remote)
            val d = direct.trim()
            return entries.firstOrNull {
                it != CUSTOM && it.remoteDoh == r && it.directDns == d
            } ?: CUSTOM
        }
    }
}

enum class DnsMode(val key: String) {
    MANUAL("MANUAL"),
    AUTO("AUTO"),
    ;

    companion object {
        fun fromKey(key: String?): DnsMode =
            if (key == AUTO.key) AUTO else MANUAL
    }
}

enum class DnsTestPhase(val key: String) {
    DIRECT("direct"),
    TUNNEL("tunnel"),
    ;

    companion object {
        fun fromKey(key: String?): DnsTestPhase =
            if (key == TUNNEL.key) TUNNEL else DIRECT
    }
}

enum class DnsTestGrade(val key: String) {
    SMOOTH("smooth"),
    STABLE("stable"),
    UNSTABLE("unstable"),
    TIMEOUT("timeout"),
    ;

    companion object {
        fun fromKey(key: String?): DnsTestGrade =
            entries.firstOrNull { it.key == key } ?: STABLE
    }
}

data class DnsResolverResult(
    val presetKey: String,
    val label: String,
    val okCount: Int,
    val total: Int,
    val avgMs: Int,
    val jitterMs: Int,
    val score: Int,
    val grade: DnsTestGrade,
)

data class DnsTestCacheEntry(
    val phase: DnsTestPhase,
    val timestamp: Long,
    val winnerPresetKey: String?,
    val results: List<DnsResolverResult>,
)

data class DnsAutoCache(
    val direct: DnsTestCacheEntry? = null,
    val tunnel: DnsTestCacheEntry? = null,
)

enum class SplitTunnelMode(val key: String) {
    BYPASS_SELECTED("BYPASS_SELECTED"),
    PROXY_ONLY_SELECTED("PROXY_ONLY_SELECTED"),
    ;

    companion object {
        fun fromKey(key: String?): SplitTunnelMode =
            if (key == "PROXY_ONLY_SELECTED") PROXY_ONLY_SELECTED else BYPASS_SELECTED
    }
}

data class CoreSettings(
    val connectionMode: ConnectionMode = ConnectionMode.VPN,
    val bypassMode: BypassMode = BypassMode.GLOBAL,
    val remoteDns: String = DnsPreset.CLOUDFLARE.remoteDoh,
    val directDns: String = DnsPreset.CLOUDFLARE.directDns,
    val domainStrategy: DomainStrategy = DomainStrategy.IP_IF_NON_MATCH,
    val enableSniffing: Boolean = true,
    val enableMux: Boolean = false,
    val splitTunnelMode: SplitTunnelMode = SplitTunnelMode.BYPASS_SELECTED,
    val selectedAppPackages: Set<String> = emptySet(),
    val vibrationEnabled: Boolean = true,
)

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
)

enum class BuilderProtocol(val label: String) {
    VLESS("VLESS"),
    VMESS("VMess"),
    TROJAN("Trojan"),
    SS("Shadowsocks"),
}

enum class BuilderTransport(val key: String, val label: String) {
    TCP("tcp", "TCP"),
    WS("ws", "WS"),
    GRPC("grpc", "GRPC"),
    XHTTP("xhttp", "XHTTP"),
    HTTPUPGRADE("httpupgrade", "HTTPUPGRADE"),
    H2("h2", "H2"),
    KCP("kcp", "KCP"),
    ;

    companion object {
        fun fromKey(key: String?): BuilderTransport =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: WS
    }
}

data class ProtocolBuilderDraft(
    val protocol: BuilderProtocol = BuilderProtocol.VLESS,
    val transport: BuilderTransport = BuilderTransport.WS,
    val remarks: String = "Galaxy-VLESS",
    val address: String = "",
    val port: String = "443",
    val uuidOrPassword: String = "",
    val ssMethod: String = "aes-128-gcm",
    val flow: String = "",
    val security: String = "tls",
    val sni: String = "",
    val fingerprint: String = "chrome",
    val realityPublicKey: String = "",
    val realityShortId: String = "",
    val host: String = "",
    val path: String = "/",
    val serviceName: String = "",
    val xhttpMode: String = "auto",
    val headerType: String = "none",
)

data class ImportStatusMessage(
    val message: String,
    val isError: Boolean = false,
)
