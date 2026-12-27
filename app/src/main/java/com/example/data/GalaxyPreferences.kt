package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.AppFontSize
import com.example.model.AppLanguage
import com.example.model.AppThemeMode
import com.example.model.BypassMode
import com.example.model.ConnectionMode
import com.example.model.CoreSettings
import com.example.model.CUSTOM_GROUP_ID
import com.example.model.DnsAutoCache
import com.example.model.DnsMode
import com.example.model.DnsPreset
import com.example.model.DnsResolverResult
import com.example.model.DnsTestCacheEntry
import com.example.model.DnsTestGrade
import com.example.model.DnsTestPhase
import com.example.model.DomainStrategy
import com.example.model.OFFICIAL_GROUP_ID
import com.example.model.PingCacheEntry
import com.example.model.ServerGeoInfo
import com.example.model.ServerGroup
import com.example.model.ServerHealth
import com.example.model.ServerNode
import com.example.model.SplitTunnelMode
import org.json.JSONArray
import org.json.JSONObject

class GalaxyPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getLanguage(): AppLanguage =
        AppLanguage.fromCode(prefs.getString(KEY_LANG, AppLanguage.MY.code))

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANG, language.code).apply()
    }

    fun getThemeMode(): AppThemeMode =
        AppThemeMode.fromKey(prefs.getString(KEY_THEME, AppThemeMode.DARK.key))

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.key).apply()
    }

    fun getFontSize(): AppFontSize =
        AppFontSize.fromKey(prefs.getString(KEY_FONT_SIZE, AppFontSize.MEDIUM.key))

    fun setFontSize(size: AppFontSize) {
        prefs.edit().putString(KEY_FONT_SIZE, size.key).apply()
    }

    fun getSelectedConfig(): String =
        prefs.getString(KEY_SELECTED_CONFIG, "").orEmpty()

    fun setSelectedConfig(config: String) {
        prefs.edit().putString(KEY_SELECTED_CONFIG, config).apply()
    }

    fun getCoreSettings(): CoreSettings {
        val appsJson = prefs.getString(KEY_SELECTED_APPS, null)
        val selectedApps = if (appsJson.isNullOrBlank()) {
            emptySet()
        } else {
            try {
                val arr = JSONArray(appsJson)
                buildSet {
                    for (i in 0 until arr.length()) {
                        val pkg = arr.optString(i)
                        if (pkg.isNotBlank()) add(pkg)
                    }
                }
            } catch (_: Exception) {
                emptySet()
            }
        }

        val rawRemoteDns = prefs.getString(KEY_REMOTE_DNS, DnsPreset.CLOUDFLARE.remoteDoh)
            ?: DnsPreset.CLOUDFLARE.remoteDoh
        val normalizedRemoteDns = DnsPreset.normalizeLegacyRemoteDoh(rawRemoteDns)
        if (normalizedRemoteDns != rawRemoteDns) {
            prefs.edit().putString(KEY_REMOTE_DNS, normalizedRemoteDns).apply()
        }

        return CoreSettings(
            connectionMode = ConnectionMode.fromKey(prefs.getString(KEY_CONN_MODE, ConnectionMode.VPN.key)),
            bypassMode = BypassMode.fromKey(prefs.getString(KEY_BYPASS_MODE, BypassMode.GLOBAL.key)),
            remoteDns = normalizedRemoteDns,
            directDns = prefs.getString(KEY_DIRECT_DNS, DnsPreset.CLOUDFLARE.directDns)
                ?: DnsPreset.CLOUDFLARE.directDns,
            domainStrategy = DomainStrategy.fromKey(
                prefs.getString(KEY_DOMAIN_STRATEGY, DomainStrategy.IP_IF_NON_MATCH.key)
            ),
            enableSniffing = prefs.getBoolean(KEY_SNIFFING, true),
            enableMux = prefs.getBoolean(KEY_MUX, false),
            splitTunnelMode = SplitTunnelMode.fromKey(
                prefs.getString(KEY_SPLIT_TUNNEL_MODE, SplitTunnelMode.BYPASS_SELECTED.key)
            ),
            selectedAppPackages = selectedApps,
            vibrationEnabled = prefs.getBoolean(KEY_VIBRATION, true),
        )
    }

    fun saveCoreSettings(settings: CoreSettings) {
        val appsArr = JSONArray()
        settings.selectedAppPackages.forEach { appsArr.put(it) }

        prefs.edit()
            .putString(KEY_CONN_MODE, settings.connectionMode.key)
            .putString(KEY_BYPASS_MODE, settings.bypassMode.key)
            .putString(KEY_REMOTE_DNS, settings.remoteDns)
            .putString(KEY_DIRECT_DNS, settings.directDns)
            .putString(KEY_DOMAIN_STRATEGY, settings.domainStrategy.key)
            .putBoolean(KEY_SNIFFING, settings.enableSniffing)
            .putBoolean(KEY_MUX, settings.enableMux)
            .putString(KEY_SPLIT_TUNNEL_MODE, settings.splitTunnelMode.key)
            .putString(KEY_SELECTED_APPS, appsArr.toString())
            .putBoolean(KEY_VIBRATION, settings.vibrationEnabled)
            .apply()
    }

    fun getCachedRemoteServers(): List<ServerNode> {
        val raw = prefs.getString(KEY_CACHED_SERVERS, null) ?: return emptyList()
        return parseServerJsonArray(raw, isCustom = false)
    }

    fun saveCachedRemoteServers(nodes: List<ServerNode>) {
        prefs.edit().putString(KEY_CACHED_SERVERS, serializeServerList(nodes)).apply()
    }

    fun getImportedConfigs(): List<ServerNode> {
        val raw = prefs.getString(KEY_IMPORTED_CONFIGS, null) ?: return emptyList()
        return parseServerJsonArray(raw, isCustom = true)
    }

    fun saveImportedConfigs(nodes: List<ServerNode>) {
        prefs.edit().putString(KEY_IMPORTED_CONFIGS, serializeServerList(nodes)).apply()
    }

    fun getGeoCache(): Map<String, ServerGeoInfo> {
        val raw = prefs.getString(KEY_GEO_CACHE, null) ?: return emptyMap()
        return try {
            val root = JSONObject(raw)
            val now = System.currentTimeMillis()
            val ttl = 24L * 60L * 60L * 1000L
            buildMap {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = root.optJSONObject(key) ?: continue
                    val ts = obj.optLong("timestamp", 0L)
                    if (ts > 0L && now - ts > ttl) continue
                    put(
                        key,
                        ServerGeoInfo(
                            ip = obj.optString("ip"),
                            countryCode = obj.optString("countryCode"),
                            country = obj.optString("country"),
                            city = obj.optString("city"),
                            org = obj.optString("org"),
                            isCdn = obj.optBoolean("isCdn", false),
                            timestamp = ts,
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun saveGeoCache(cache: Map<String, ServerGeoInfo>) {
        val root = JSONObject()
        cache.forEach { (key, info) ->
            root.put(
                key,
                JSONObject().apply {
                    put("ip", info.ip)
                    put("countryCode", info.countryCode)
                    put("country", info.country)
                    put("city", info.city)
                    put("org", info.org)
                    put("isCdn", info.isCdn)
                    put("timestamp", info.timestamp)
                },
            )
        }
        prefs.edit().putString(KEY_GEO_CACHE, root.toString()).apply()
    }

    fun getServerGroups(): List<ServerGroup> {
        val raw = prefs.getString(KEY_SERVER_GROUPS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val name = obj.optString("name")
                    if (id.isNotBlank() && name.isNotBlank()) {
                        add(ServerGroup(id = id, name = name))
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveServerGroups(groups: List<ServerGroup>) {
        val arr = JSONArray()
        groups.forEach { g ->
            arr.put(
                JSONObject().apply {
                    put("id", g.id)
                    put("name", g.name)
                },
            )
        }
        prefs.edit().putString(KEY_SERVER_GROUPS, arr.toString()).apply()
    }

    fun getActiveGroupId(): String =
        prefs.getString(KEY_ACTIVE_GROUP, OFFICIAL_GROUP_ID) ?: OFFICIAL_GROUP_ID

    fun setActiveGroupId(groupId: String) {
        prefs.edit().putString(KEY_ACTIVE_GROUP, groupId.ifBlank { OFFICIAL_GROUP_ID }).apply()
    }

    fun getPingCache(): Map<String, PingCacheEntry> {
        val raw = prefs.getString(KEY_PING_CACHE, null) ?: return emptyMap()
        return try {
            val root = JSONObject(raw)
            val now = System.currentTimeMillis()
            buildMap {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val obj = root.optJSONObject(key) ?: continue
                    val testedAt = obj.optLong("testedAt", 0L)
                    if (testedAt <= 0L || now - testedAt >= PING_CACHE_TTL_MS) continue
                    val healthStr = obj.optString("health", ServerHealth.UNKNOWN.name)
                    val health = ServerHealth.entries.firstOrNull {
                        it.name.equals(healthStr, ignoreCase = true)
                    } ?: ServerHealth.UNKNOWN
                    put(
                        key,
                        PingCacheEntry(
                            pingMs = obj.optInt("ping", 0),
                            health = health,
                            testedAt = testedAt,
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun savePingCache(cache: Map<String, PingCacheEntry>) {
        val now = System.currentTimeMillis()
        val trimmed = cache.entries
            .filter { it.value.testedAt > 0L && now - it.value.testedAt < PING_CACHE_TTL_MS }
            .sortedByDescending { it.value.testedAt }
            .take(PING_CACHE_MAX_ENTRIES)
        val root = JSONObject()
        trimmed.forEach { (key, entry) ->
            root.put(
                key,
                JSONObject().apply {
                    put("ping", entry.pingMs)
                    put("health", entry.health.name)
                    put("testedAt", entry.testedAt)
                },
            )
        }
        prefs.edit().putString(KEY_PING_CACHE, root.toString()).apply()
    }

    fun getDnsMode(): DnsMode =
        DnsMode.fromKey(prefs.getString(KEY_DNS_MODE, DnsMode.MANUAL.key))

    fun setDnsMode(mode: DnsMode) {
        prefs.edit().putString(KEY_DNS_MODE, mode.key).apply()
    }

    fun getDnsAutoCache(): DnsAutoCache {
        val raw = prefs.getString(KEY_DNS_AUTO_CACHE, null) ?: return DnsAutoCache()
        return try {
            val root = JSONObject(raw)
            DnsAutoCache(
                direct = parseDnsTestEntry(root.optJSONObject("direct"), DnsTestPhase.DIRECT),
                tunnel = parseDnsTestEntry(root.optJSONObject("tunnel"), DnsTestPhase.TUNNEL),
            )
        } catch (_: Exception) {
            DnsAutoCache()
        }
    }

    fun saveDnsAutoCache(cache: DnsAutoCache) {
        val root = JSONObject()
        cache.direct?.let { root.put("direct", serializeDnsTestEntry(it)) }
        cache.tunnel?.let { root.put("tunnel", serializeDnsTestEntry(it)) }
        prefs.edit().putString(KEY_DNS_AUTO_CACHE, root.toString()).apply()
    }

    private fun serializeDnsTestEntry(entry: DnsTestCacheEntry): JSONObject {
        val arr = JSONArray()
        entry.results.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("key", r.presetKey)
                    put("label", r.label)
                    put("okCount", r.okCount)
                    put("total", r.total)
                    put("avgMs", r.avgMs)
                    put("jitterMs", r.jitterMs)
                    put("score", r.score)
                    put("grade", r.grade.key)
                },
            )
        }
        return JSONObject().apply {
            put("phase", entry.phase.key)
            put("timestamp", entry.timestamp)
            put("winnerKey", entry.winnerPresetKey ?: JSONObject.NULL)
            put("results", arr)
        }
    }

    private fun parseDnsTestEntry(obj: JSONObject?, fallbackPhase: DnsTestPhase): DnsTestCacheEntry? {
        obj ?: return null
        val arr = obj.optJSONArray("results") ?: return null
        val results = buildList {
            for (i in 0 until arr.length()) {
                val r = arr.optJSONObject(i) ?: continue
                val key = r.optString("key")
                if (key.isBlank()) continue
                add(
                    DnsResolverResult(
                        presetKey = key,
                        label = r.optString("label", key),
                        okCount = r.optInt("okCount", 0),
                        total = r.optInt("total", 3),
                        avgMs = r.optInt("avgMs", 0),
                        jitterMs = r.optInt("jitterMs", 0),
                        score = r.optInt("score", Int.MAX_VALUE),
                        grade = DnsTestGrade.fromKey(r.optString("grade")),
                    ),
                )
            }
        }
        if (results.isEmpty()) return null
        val winner = if (obj.isNull("winnerKey")) null else obj.optString("winnerKey").ifBlank { null }
        return DnsTestCacheEntry(
            phase = DnsTestPhase.fromKey(obj.optString("phase", fallbackPhase.key)),
            timestamp = obj.optLong("timestamp", 0L),
            winnerPresetKey = winner,
            results = results,
        )
    }

    private fun serializeServerList(nodes: List<ServerNode>): String {
        val array = JSONArray()
        nodes.forEach { node ->
            val obj = JSONObject()
            obj.put("id", node.id)
            obj.put("name", node.name)
            obj.put("description", node.description)
            obj.put("location", node.location)
            obj.put("protocol", node.protocol)
            obj.put("config", node.config)
            obj.put("groupId", node.groupId)
            array.put(obj)
        }
        return array.toString()
    }

    private fun parseServerJsonArray(raw: String, isCustom: Boolean): List<ServerNode> {
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val config = obj.optString("config")
                    if (config.isBlank()) continue
                    val defaultGroup = if (isCustom) CUSTOM_GROUP_ID else OFFICIAL_GROUP_ID
                    add(
                        ServerNode(
                            id = obj.optString("id", "cached-$i"),
                            name = obj.optString("name", "Server ${i + 1}"),
                            description = obj.optString("description", if (isCustom) "Custom" else "Galaxy Node"),
                            location = obj.optString("location", if (isCustom) "Custom" else "Global"),
                            protocol = obj.optString("protocol", "V2RAY"),
                            config = config,
                            isCustom = isCustom,
                            groupId = obj.optString("groupId").ifBlank { defaultGroup },
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        const val PING_CACHE_TTL_MS = 24L * 60L * 60L * 1000L
        const val PING_CACHE_MAX_ENTRIES = 200
        private const val PREFS_NAME = "galaxy_tunnel_prefs"
        private const val KEY_LANG = "galaxy_lang"
        private const val KEY_THEME = "galaxy_theme"
        private const val KEY_FONT_SIZE = "galaxy_font"
        private const val KEY_SELECTED_CONFIG = "galaxy_selected_config"
        private const val KEY_CACHED_SERVERS = "galaxy_cached_servers"
        private const val KEY_IMPORTED_CONFIGS = "galaxy_imports"
        private const val KEY_SERVER_GROUPS = "galaxy_server_groups"
        private const val KEY_ACTIVE_GROUP = "galaxy_active_group"
        private const val KEY_PING_CACHE = "galaxy_ping_cache"
        private const val KEY_CONN_MODE = "galaxy_conn_mode"
        private const val KEY_BYPASS_MODE = "galaxy_bypass_mode"
        private const val KEY_REMOTE_DNS = "galaxy_remote_dns"
        private const val KEY_DIRECT_DNS = "galaxy_direct_dns"
        private const val KEY_DNS_MODE = "galaxy_dns_mode"
        private const val KEY_DNS_AUTO_CACHE = "galaxy_dns_auto_cache"
        private const val KEY_DOMAIN_STRATEGY = "galaxy_domain_strategy"
        private const val KEY_SNIFFING = "galaxy_sniffing"
        private const val KEY_MUX = "galaxy_mux"
        private const val KEY_SPLIT_TUNNEL_MODE = "galaxy_split_tunnel_mode"
        private const val KEY_SELECTED_APPS = "galaxy_selected_apps"
        private const val KEY_VIBRATION = "galaxy_vibration_enabled"
        private const val KEY_GEO_CACHE = "galaxy_geo_cache"
    }
}
