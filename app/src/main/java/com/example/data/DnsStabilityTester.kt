package com.example.data

import com.example.model.DnsPreset
import com.example.model.DnsResolverResult
import com.example.model.DnsTestCacheEntry
import com.example.model.DnsTestGrade
import com.example.model.DnsTestPhase
import com.example.vpn.XrayConfigGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetSocketAddress
import java.net.Proxy
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Probes the 5 built-in DoH resolvers for 3 rounds directly (pre-VPN) or through
 * Xray's loopback HTTP proxy (127.0.0.1:10809, in-tunnel) and ranks them by latency + jitter + reliability.
 */
object DnsStabilityTester {

    private const val PROBE_ROUNDS = 3
    private const val TIMEOUT_MS = 2500L

    private data class DohProbeTarget(
        val preset: DnsPreset,
        val url: String,
        val isJsonGet: Boolean,
    )

    private val targets = listOf(
        DohProbeTarget(
            preset = DnsPreset.CLOUDFLARE,
            url = "https://cloudflare-dns.com/dns-query?name=example.com&type=A",
            isJsonGet = true,
        ),
        DohProbeTarget(
            preset = DnsPreset.GOOGLE,
            url = "https://dns.google/resolve?name=example.com&type=A",
            isJsonGet = true,
        ),
        DohProbeTarget(
            preset = DnsPreset.QUAD9,
            url = "https://dns.quad9.net/dns-query",
            isJsonGet = false,
        ),
        DohProbeTarget(
            preset = DnsPreset.ADGUARD,
            url = "https://dns.adguard-dns.com/dns-query",
            isJsonGet = false,
        ),
        DohProbeTarget(
            preset = DnsPreset.ALIDNS,
            url = "https://dns.alidns.com/resolve?name=example.com&type=A",
            isJsonGet = true,
        ),
    )

    private val directClient: OkHttpClient by lazy {
        GalaxyHttpClient.base.newBuilder()
            .connectTimeout(TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .readTimeout(TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .callTimeout(TIMEOUT_MS + 400L, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(false)
            .build()
    }

    private val tunnelClient: OkHttpClient by lazy {
        GalaxyHttpClient.base.newBuilder()
            .proxy(Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", XrayConfigGenerator.LOCAL_HTTP_PORT)))
            .connectTimeout(TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .readTimeout(TIMEOUT_MS, TimeUnit.MILLISECONDS)
            .callTimeout(TIMEOUT_MS + 400L, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(false)
            .build()
    }

    suspend fun runTest(inTunnel: Boolean): DnsTestCacheEntry = withContext(Dispatchers.IO) {
        val phase = if (inTunnel) DnsTestPhase.TUNNEL else DnsTestPhase.DIRECT
        val client = if (inTunnel) tunnelClient else directClient
        val samplesMap = LinkedHashMap<DnsPreset, MutableList<Int?>>()
        targets.forEach { samplesMap[it.preset] = mutableListOf() }

        repeat(PROBE_ROUNDS) { round ->
            val roundResults = coroutineScope {
                targets.map { target ->
                    async(Dispatchers.IO) {
                        target.preset to probeOnce(client, target, round)
                    }
                }.awaitAll()
            }
            roundResults.forEach { (preset, ms) ->
                samplesMap[preset]?.add(ms)
            }
        }

        val ranked = targets.map { target ->
            scoreSamples(target.preset, samplesMap[target.preset].orEmpty())
        }.sortedBy { it.score }

        val winner = ranked.firstOrNull { it.okCount > 0 }
        DnsTestCacheEntry(
            phase = phase,
            timestamp = System.currentTimeMillis(),
            winnerPresetKey = winner?.presetKey,
            results = ranked,
        )
    }

    private fun probeOnce(client: OkHttpClient, target: DohProbeTarget, round: Int): Int? {
        val sep = if (target.url.contains("?")) "&" else "?"
        val url = "${target.url}${sep}_t=${System.nanoTime()}_$round"
        val reqBuilder = Request.Builder()
            .url(url)
            .header("Cache-Control", "no-store")
        if (target.isJsonGet) {
            reqBuilder.get().header("Accept", "application/dns-json")
        } else {
            reqBuilder.head()
        }
        val startedNs = System.nanoTime()
        return try {
            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (target.isJsonGet && !resp.isSuccessful) return null
                // Drain quietly for clean connection reuse
                if (target.isJsonGet) {
                    resp.body?.string()
                }
                val elapsedMs = ((System.nanoTime() - startedNs) / 1_000_000L).toInt()
                max(1, elapsedMs)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun scoreSamples(preset: DnsPreset, samples: List<Int?>): DnsResolverResult {
        val ok = samples.filterNotNull().filter { it > 0 }
        val total = samples.size
        if (ok.isEmpty()) {
            return DnsResolverResult(
                presetKey = preset.key,
                label = preset.label,
                okCount = 0,
                total = total,
                avgMs = 0,
                jitterMs = 0,
                score = Int.MAX_VALUE,
                grade = DnsTestGrade.TIMEOUT,
            )
        }
        val avgMs = (ok.sum().toDouble() / ok.size.toDouble()).roundToInt()
        val jitterMs = max(0, ok.max() - ok.min())
        // Favor reliability (okCount) and low jitter over a single spiky fast ping.
        val score = (avgMs + jitterMs * 0.7 + (total - ok.size) * 450.0).roundToInt()
        val grade = when {
            ok.size == total && jitterMs <= 35 && avgMs <= 220 -> DnsTestGrade.SMOOTH
            ok.size == 1 || avgMs > 480 || jitterMs > 90 -> DnsTestGrade.UNSTABLE
            else -> DnsTestGrade.STABLE
        }
        return DnsResolverResult(
            presetKey = preset.key,
            label = preset.label,
            okCount = ok.size,
            total = total,
            avgMs = avgMs,
            jitterMs = jitterMs,
            score = score,
            grade = grade,
        )
    }
}
