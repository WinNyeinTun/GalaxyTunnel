package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Base64
import com.example.model.ServerHealth
import com.example.model.ServerNode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

data class PingResult(
    val health: ServerHealth,
    val pingMs: Int,
)

data class EndpointHostPort(
    val host: String,
    val port: Int,
)

class ServerFeedRepository(private val context: Context) {

    private val startupClient: OkHttpClient get() = GalaxyHttpClient.startup
    private val manualClient: OkHttpClient get() = GalaxyHttpClient.manual

    fun isNetworkConnected(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun checkInternetReachable(): Boolean = withContext(Dispatchers.IO) {
        if (!isNetworkConnected()) return@withContext false
        try {
            val req = Request.Builder()
                .url("https://clients3.google.com/generate_204?t=${System.currentTimeMillis()}")
                .header("Cache-Control", "no-store")
                .build()
            startupClient.newCall(req).execute().use { resp ->
                resp.code in 200..399
            }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun fetchRemoteServers(
        isStartup: Boolean,
        onProgress: (Float) -> Unit = {},
    ): Result<List<ServerNode>> = withContext(Dispatchers.IO) {
        val client = if (isStartup) startupClient else manualClient
        var lastError: Exception? = null

        for (feedUrl in SERVER_FEED_URLS) {
            try {
                val request = Request.Builder()
                    .url("$feedUrl?t=${System.currentTimeMillis()}")
                    .header("Cache-Control", "no-cache")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code}")
                    }
                    val body = response.body
                        ?: throw IllegalStateException("Empty server feed")

                    val totalBytes = body.contentLength()
                    val inputStream = body.byteStream()
                    val output = ByteArrayOutputStream()
                    val buffer = ByteArray(2048)
                    var received = 0L

                    while (true) {
                        val count = inputStream.read(buffer)
                        if (count == -1) break
                        received += count
                        if (received > MAX_FEED_BYTES) {
                            throw IllegalStateException("Server feed too large")
                        }
                        output.write(buffer, 0, count)
                        val ratio = if (totalBytes > 0L) {
                            (received.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                        } else {
                            (received.toFloat() / 4096f).coerceIn(0f, 0.9f)
                        }
                        onProgress(ratio)
                    }

                    val rawText = output.toString(StandardCharsets.UTF_8.name())
                    val parsed = parseServerFeedText(rawText)
                    if (parsed.isEmpty()) {
                        throw IllegalStateException("No servers found in feed")
                    }
                    onProgress(1f)
                    return@withContext Result.success(parsed)
                }
            } catch (e: Exception) {
                lastError = e
            }
        }

        Result.failure(lastError ?: IllegalStateException("Unable to fetch server feed"))
    }

    suspend fun fetchSubscriptionText(url: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val cleanedUrl = url.trim()
            val parsed = URI(cleanedUrl)
            val scheme = parsed.scheme?.lowercase()
            if ((scheme != "http" && scheme != "https") || parsed.host.isNullOrBlank()) {
                return@withContext Result.failure(IllegalArgumentException("INVALID_URL"))
            }

            val request = Request.Builder()
                .url(cleanedUrl)
                .header("Cache-Control", "no-cache")
                .header("Accept", "text/plain, */*")
                .header("User-Agent", "GalaxyTunnel/1.1 (Xray)")
                .build()

            manualClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("HTTP ${response.code}"))
                }
                val body = response.body
                    ?: return@withContext Result.failure(IllegalStateException("EMPTY_BODY"))

                val maxBytes = 2 * 1024 * 1024L
                val inputStream = body.byteStream()
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(4096)
                var total = 0L

                while (true) {
                    val count = inputStream.read(buffer)
                    if (count == -1) break
                    total += count
                    if (total > maxBytes) {
                        return@withContext Result.failure(IllegalStateException("TOO_LARGE"))
                    }
                    output.write(buffer, 0, count)
                }

                val rawText = output.toString(StandardCharsets.UTF_8.name()).trim()
                val resolved = if (rawText.contains("://")) {
                    rawText
                } else {
                    decodeBase64Safe(rawText) ?: rawText
                }
                Result.success(resolved)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun parseServerFeedText(rawText: String): List<ServerNode> {
        val candidateText = if (rawText.contains("://")) {
            rawText
        } else {
            decodeBase64Safe(rawText) ?: rawText
        }

        val lines = candidateText
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && it.contains("://") }
            .toList()

        return lines.mapIndexed { index, uri ->
            val protocol = detectProtocol(uri)
            val name = extractRemark(uri, protocol, index)
            ServerNode(
                id = "remote-$index-${uri.hashCode()}",
                name = name,
                description = "Galaxy Node",
                location = "Global",
                protocol = protocol,
                config = uri,
                pingMs = 0,
                health = ServerHealth.UNKNOWN,
                isCustom = false,
            )
        }
    }

    fun detectProtocol(config: String): String {
        val lower = config.lowercase()
        return when {
            lower.startsWith("vless://") -> "VLESS"
            lower.startsWith("trojan://") -> "Trojan"
            lower.startsWith("vmess://") -> "VMESS"
            lower.startsWith("ss://") -> "SS"
            else -> "V2RAY"
        }
    }

    fun extractRemark(config: String, protocol: String, index: Int): String {
        val hashIndex = config.lastIndexOf('#')
        if (hashIndex != -1 && hashIndex < config.lastIndex) {
            val rawRemark = config.substring(hashIndex + 1).trim()
            if (rawRemark.isNotEmpty()) {
                return try {
                    URLDecoder.decode(rawRemark, StandardCharsets.UTF_8.name())
                } catch (_: Exception) {
                    rawRemark
                }
            }
        }
        if (protocol == "VMESS") {
            val decoded = decodeBase64Safe(config.removePrefix("vmess://"))
            if (!decoded.isNullOrBlank()) {
                try {
                    val ps = JSONObject(decoded).optString("ps").trim()
                    if (ps.isNotEmpty()) return ps
                } catch (_: Exception) {
                }
            }
        }
        return "Server ${index + 1}"
    }

    fun extractHostAndPort(config: String): EndpointHostPort? {
        return try {
            if (config.lowercase().startsWith("vmess://")) {
                val decoded = decodeBase64Safe(config.substring(8).trim()) ?: return null
                val json = JSONObject(decoded)
                val host = json.optString("add").ifBlank { json.optString("host") }
                val port = json.optInt("port", json.optString("port").toIntOrNull() ?: 443)
                if (host.isNotBlank() && port in 1..65535) EndpointHostPort(host, port) else null
            } else {
                val parsed = URI(config)
                val host = parsed.host
                val port = if (parsed.port > 0) parsed.port else 443
                if (!host.isNullOrBlank() && port in 1..65535) {
                    EndpointHostPort(host, port)
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            val regex = Regex("""@(\[[^\]]+]|[^:/?#]+):(\d+)""")
            val match = regex.find(config)
            if (match != null) {
                val host = match.groupValues[1].trim('[', ']')
                val port = match.groupValues[2].toIntOrNull() ?: 443
                EndpointHostPort(host, port)
            } else {
                null
            }
        }
    }

    suspend fun measureTcpLatency(server: ServerNode, timeoutMs: Int = 3000): PingResult =
        withContext(Dispatchers.IO) {
            val endpoint = extractHostAndPort(server.config)
                ?: return@withContext PingResult(ServerHealth.OFFLINE, 0)

            val startNs = System.nanoTime()
            try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(endpoint.host, endpoint.port), timeoutMs)
                }
                val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
                val health = if (elapsedMs > 450) ServerHealth.SLOW else ServerHealth.ONLINE
                PingResult(health = health, pingMs = elapsedMs)
            } catch (_: Exception) {
                PingResult(health = ServerHealth.OFFLINE, pingMs = 0)
            }
        }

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

    companion object {
        const val SERVER_FEED_URL =
            "https://galaxy-tunnel.github.io/app/servers.txt"
        const val SERVER_FEED_FALLBACK_URL =
            "https://raw.githubusercontent.com/Galaxy-Tunnel/app/refs/heads/main/servers.txt"
        val SERVER_FEED_URLS = listOf(SERVER_FEED_URL, SERVER_FEED_FALLBACK_URL)
        private const val MAX_FEED_BYTES = 2 * 1024 * 1024L
    }
}
