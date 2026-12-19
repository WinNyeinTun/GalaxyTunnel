package com.example.data

import android.util.Base64
import com.example.model.ExitIpInfo
import com.example.model.ServerGeoInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.vpn.XrayConfigGenerator
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.URI
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

object GeoIpResolver {

    private val client: OkHttpClient get() = GalaxyHttpClient.base
    private val proxiedClient: OkHttpClient by lazy {
        GalaxyHttpClient.base.newBuilder()
            .proxy(Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", XrayConfigGenerator.LOCAL_HTTP_PORT)))
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .build()
    }

    private val ipv4Regex = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")
    private val cdnRegex = Regex(
        """cloudflare|fastly|cloudfront|akamai|bunny|cdn77|gcore|anycast|edgecast""",
        RegexOption.IGNORE_CASE,
    )

    fun countryCodeToFlag(countryCode: String?): String {
        val code = countryCode?.trim()?.uppercase().orEmpty()
        if (code.length != 2 || code.any { it !in 'A'..'Z' }) return ""
        return buildString {
            code.forEach { ch ->
                append(String(Character.toChars(127397 + ch.code)))
            }
        }
    }

    fun extractHostFromUri(config: String): String? {
        val trimmed = config.trim()
        if (trimmed.isEmpty()) return null
        return try {
            if (trimmed.lowercase().startsWith("vmess://")) {
                val decoded = decodeBase64Safe(trimmed.substring(8).trim()) ?: return null
                val json = JSONObject(decoded)
                val host = json.optString("add")
                    .ifBlank { json.optString("host") }
                    .ifBlank { json.optString("sni") }
                    .trim()
                host.takeIf { it.isNotEmpty() }
            } else {
                val parsed = URI(trimmed)
                val host = parsed.host?.trim()?.trim('[', ']')
                if (!host.isNullOrEmpty()) return host
                val match = Regex("""@(\[[^\]]+]|[^:/?#]+):(\d+)""").find(trimmed)
                match?.groupValues?.getOrNull(1)?.trim('[', ']')?.takeIf { it.isNotEmpty() }
            }
        } catch (_: Exception) {
            val match = Regex("""@(\[[^\]]+]|[^:/?#]+):(\d+)""").find(trimmed)
            match?.groupValues?.getOrNull(1)?.trim('[', ']')?.takeIf { it.isNotEmpty() }
        }
    }

    fun isPrivateOrLocalHost(host: String): Boolean {
        val h = host.trim().lowercase()
        if (h.isEmpty() || h == "localhost" || h.endsWith(".local")) return true
        if (h.startsWith("10.") || h.startsWith("127.") || h.startsWith("192.168.") ||
            h.startsWith("169.254.") || h.startsWith("0.")
        ) {
            return true
        }
        val m172 = Regex("""^172\.(\d{1,3})\.""").find(h)
        if (m172 != null) {
            val second = m172.groupValues[1].toIntOrNull() ?: return false
            if (second in 16..31) return true
        }
        return false
    }

    suspend fun resolveHostToIpv4(host: String): String? = withContext(Dispatchers.IO) {
        val cleaned = host.trim().trim('[', ']')
        if (cleaned.isEmpty() || isPrivateOrLocalHost(cleaned)) return@withContext null
        if (ipv4Regex.matches(cleaned)) return@withContext cleaned

        val dohEndpoints = listOf(
            "https://cloudflare-dns.com/dns-query?name=${encodeQuery(cleaned)}&type=A",
            "https://dns.google/resolve?name=${encodeQuery(cleaned)}&type=A",
        )
        for (url in dohEndpoints) {
            try {
                val req = Request.Builder()
                    .url(url)
                    .header("Accept", "application/dns-json")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) continue
                    val body = resp.body?.string().orEmpty()
                    if (body.isBlank()) continue
                    val json = JSONObject(body)
                    val answers = json.optJSONArray("Answer") ?: continue
                    for (i in 0 until answers.length()) {
                        val item = answers.optJSONObject(i) ?: continue
                        if (item.optInt("type") == 1) {
                            val ip = item.optString("data").trim()
                            if (ipv4Regex.matches(ip) && !isPrivateOrLocalHost(ip)) {
                                return@withContext ip
                            }
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }
        null
    }

    suspend fun lookupServerGeo(config: String): ServerGeoInfo? = withContext(Dispatchers.IO) {
        val host = extractHostFromUri(config) ?: return@withContext null
        if (isPrivateOrLocalHost(host)) return@withContext null
        val ip = resolveHostToIpv4(host) ?: return@withContext null
        lookupIpGeo(ip)
    }

    private fun lookupIpGeo(ip: String): ServerGeoInfo? {
        return try {
            val req = Request.Builder()
                .url("https://ipwho.is/$ip")
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return null
                val json = JSONObject(body)
                if (json.has("success") && !json.optBoolean("success", true)) return null
                val cc = json.optString("country_code").trim().uppercase()
                val country = json.optString("country").trim()
                val city = json.optString("city").trim()
                val conn = json.optJSONObject("connection")
                val org = conn?.optString("org").orEmpty()
                    .ifBlank { conn?.optString("isp").orEmpty() }
                    .ifBlank { json.optString("isp").orEmpty() }
                    .trim()
                ServerGeoInfo(
                    ip = json.optString("ip").ifBlank { ip },
                    countryCode = cc,
                    country = country,
                    city = city,
                    org = org,
                    isCdn = cdnRegex.containsMatchIn(org),
                    timestamp = System.currentTimeMillis(),
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchRealExitIp(): ExitIpInfo? = withContext(Dispatchers.IO) {
        val endpoints = listOf(
            "https://ipwho.is/",
            "https://ipapi.co/json/",
        )
        for (url in endpoints) {
            try {
                val req = Request.Builder()
                    .url("$url?t=${System.currentTimeMillis()}")
                    .header("Accept", "application/json")
                    .header("Cache-Control", "no-store")
                    .build()
                proxiedClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) continue
                    val body = resp.body?.string().orEmpty()
                    if (body.isBlank()) continue
                    val json = JSONObject(body)
                    if (json.has("success") && !json.optBoolean("success", true)) continue
                    val ip = json.optString("ip").trim()
                    if (ip.isEmpty()) continue
                    val cc = json.optString("country_code").trim().uppercase()
                    val country = json.optString("country_name").ifBlank { json.optString("country") }.trim()
                    val city = json.optString("city").trim()
                    val conn = json.optJSONObject("connection")
                    val rawOrg = conn?.optString("org").orEmpty()
                        .ifBlank { conn?.optString("isp").orEmpty() }
                        .ifBlank { json.optString("org").orEmpty() }
                        .ifBlank { json.optString("isp").orEmpty() }
                        .trim()
                    val cleanOrg = rawOrg.replace(Regex("""^AS\d+\s+""", RegexOption.IGNORE_CASE), "").trim()
                    val flag = countryCodeToFlag(cc)
                    val place = when {
                        city.isNotEmpty() && country.isNotEmpty() && city.equals(country, ignoreCase = true) -> city
                        city.isNotEmpty() && cc.isNotEmpty() -> "$city, $cc"
                        country.isNotEmpty() -> country
                        cc.isNotEmpty() -> cc
                        else -> ""
                    }
                    return@withContext ExitIpInfo(
                        ip = ip,
                        countryCode = cc,
                        flag = flag,
                        place = place,
                        org = cleanOrg,
                    )
                }
            } catch (_: Exception) {
            }
        }
        null
    }

    private fun encodeQuery(value: String): String =
        java.net.URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    private fun decodeBase64Safe(raw: String): String? {
        val cleaned = raw.trim().replace("\n", "").replace("\r", "")
        if (cleaned.isEmpty()) return null
        return try {
            val standard = cleaned.replace('-', '+').replace('_', '/')
            val padded = standard + "=".repeat((4 - standard.length % 4) % 4)
            String(Base64.decode(padded, Base64.DEFAULT), StandardCharsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }
}
