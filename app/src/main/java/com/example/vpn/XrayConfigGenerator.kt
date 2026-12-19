package com.example.vpn

import android.util.Base64
import com.example.model.BypassMode
import com.example.model.ConnectionMode
import com.example.model.CoreSettings
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

object XrayConfigGenerator {

    const val LOCAL_SOCKS_PORT = 10808
    const val LOCAL_HTTP_PORT = 10809
    // 1420 avoids cellular/LTE IP fragmentation & reassembly CPU overhead
    const val TUN_MTU = 1420

    /**
     * Generates a complete Xray-core JSON configuration for live VPN or local Proxy tunneling.
     */
    fun generateTunnelConfig(
        rawUri: String,
        settings: CoreSettings,
        hasGeoFiles: Boolean,
    ): Result<String> {
        return runCatching {
            val proxyOutbound = buildProxyOutbound(rawUri.trim(), settings.enableMux)

            val root = JSONObject()
            root.put(
                "log",
                JSONObject().apply {
                    put("loglevel", "error")
                },
            )
            root.put("stats", JSONObject())
            root.put("policy", buildPolicyObject())
            root.put("dns", buildDnsObject(settings, hasGeoFiles))
            root.put("inbounds", buildInboundsArray(settings))
            root.put(
                "outbounds",
                JSONArray().apply {
                    put(proxyOutbound)
                    put(
                        JSONObject().apply {
                            put("tag", "direct")
                            put("protocol", "freedom")
                            put(
                                "settings",
                                JSONObject().apply {
                                    put("domainStrategy", "UseIP")
                                },
                            )
                        },
                    )
                    put(
                        JSONObject().apply {
                            put("tag", "block")
                            put("protocol", "blackhole")
                            put(
                                "settings",
                                JSONObject().apply {
                                    put("response", JSONObject().apply { put("type", "http") })
                                },
                            )
                        },
                    )
                },
            )
            root.put("routing", buildRoutingObject(settings, hasGeoFiles))
            root.toString()
        }
    }

    /**
     * Generates a lightweight outbound-only Xray config for Libv2ray.measureOutboundDelay
     * without binding local ports or TUN descriptors.
     */
    fun generateDelayTestConfig(rawUri: String): Result<String> {
        return runCatching {
            val proxyOutbound = buildProxyOutbound(rawUri.trim(), enableMux = false)
            JSONObject().apply {
                put("log", JSONObject().apply { put("loglevel", "none") })
                put("inbounds", JSONArray())
                put(
                    "outbounds",
                    JSONArray().apply {
                        put(proxyOutbound)
                        put(
                            JSONObject().apply {
                                put("tag", "direct")
                                put("protocol", "freedom")
                            },
                        )
                    },
                )
            }.toString()
        }
    }

    private fun buildPolicyObject(): JSONObject {
        return JSONObject().apply {
            put(
                "levels",
                JSONObject().apply {
                    put(
                        "8",
                        JSONObject().apply {
                            put("connIdle", 120)
                            put("downlinkOnly", 1)
                            put("handshake", 4)
                            put("uplinkOnly", 1)
                            put("bufferSize", 4)
                            put("statsUserUplink", false)
                            put("statsUserDownlink", false)
                        },
                    )
                },
            )
            put(
                "system",
                JSONObject().apply {
                    put("statsOutboundUplink", true)
                    put("statsOutboundDownlink", true)
                },
            )
        }
    }

    private fun buildInboundsArray(settings: CoreSettings): JSONArray {
        val sniffingObj = JSONObject().apply {
            put("enabled", settings.enableSniffing)
            put("destOverride", JSONArray().apply {
                put("http")
                put("tls")
            })
            put("routeOnly", true)
        }

        return JSONArray().apply {
            if (settings.connectionMode == ConnectionMode.VPN) {
                put(
                    JSONObject().apply {
                        put("tag", "tun")
                        put("protocol", "tun")
                        put(
                            "settings",
                            JSONObject().apply {
                                put("name", "tun0")
                                put("MTU", TUN_MTU)
                                put("userLevel", 8)
                            },
                        )
                        put("sniffing", JSONObject(sniffingObj.toString()))
                    },
                )
                // Loopback-only HTTP inbound used strictly by the UI process for accurate Exit IP verification
                put(
                    JSONObject().apply {
                        put("tag", "http-local-check")
                        put("listen", "127.0.0.1")
                        put("port", LOCAL_HTTP_PORT)
                        put("protocol", "http")
                        put(
                            "settings",
                            JSONObject().apply {
                                put("userLevel", 8)
                            },
                        )
                        put("sniffing", JSONObject(sniffingObj.toString()))
                    },
                )
            } else {
                put(
                    JSONObject().apply {
                        put("tag", "socks")
                        put("listen", "127.0.0.1")
                        put("port", LOCAL_SOCKS_PORT)
                        put("protocol", "socks")
                        put(
                            "settings",
                            JSONObject().apply {
                                put("auth", "noauth")
                                put("udp", true)
                                put("userLevel", 8)
                            },
                        )
                        put("sniffing", JSONObject(sniffingObj.toString()))
                    },
                )

                put(
                    JSONObject().apply {
                        put("tag", "http")
                        put("listen", "127.0.0.1")
                        put("port", LOCAL_HTTP_PORT)
                        put("protocol", "http")
                        put(
                            "settings",
                            JSONObject().apply {
                                put("userLevel", 8)
                            },
                        )
                        put("sniffing", JSONObject(sniffingObj.toString()))
                    },
                )
            }
        }
    }

    private fun buildDnsObject(settings: CoreSettings, hasGeoFiles: Boolean): JSONObject {
        val servers = JSONArray()
        val remoteDns = settings.remoteDns.trim().ifEmpty { "https://cloudflare-dns.com/dns-query" }
        val directIps = parseDirectDnsIps(settings.directDns)

        servers.put(remoteDns)
        if (directIps.isNotEmpty() && settings.bypassMode != BypassMode.GLOBAL) {
            val directServer = JSONObject().apply {
                put("address", directIps.first())
                put("port", 53)
                val domains = JSONArray().apply {
                    put("domain:ntp.org")
                }
                if (hasGeoFiles && settings.bypassMode == BypassMode.LAN_CHINA) {
                    domains.put("geosite:cn")
                }
                put("domains", domains)
            }
            servers.put(directServer)
        }
        servers.put("1.1.1.1")
        servers.put("8.8.8.8")

        return JSONObject().apply {
            put("hosts", JSONObject().apply {
                put("dns.google", JSONArray().apply {
                    put("8.8.8.8")
                    put("8.8.4.4")
                })
                put("cloudflare-dns.com", JSONArray().apply {
                    put("1.1.1.1")
                    put("1.0.0.1")
                })
                put("dns.quad9.net", JSONArray().apply {
                    put("9.9.9.9")
                    put("149.112.112.112")
                })
                put("dns.adguard.com", JSONArray().apply {
                    put("94.140.14.14")
                    put("94.140.15.15")
                })
                put("dns.alidns.com", JSONArray().apply {
                    put("223.5.5.5")
                    put("223.6.6.6")
                })
            })
            put("servers", servers)
            put("queryStrategy", "UseIPv4")
            put("disableCache", false)
            put("disableFallbackIfMatch", true)
        }
    }

    private fun buildRoutingObject(settings: CoreSettings, hasGeoFiles: Boolean): JSONObject {
        val rules = JSONArray()

        if (settings.bypassMode == BypassMode.LAN || settings.bypassMode == BypassMode.LAN_CHINA) {
            val privateCidrs = JSONArray().apply {
                if (hasGeoFiles) {
                    put("geoip:private")
                } else {
                    put("10.0.0.0/8")
                    put("127.0.0.0/8")
                    put("172.16.0.0/12")
                    put("192.168.0.0/16")
                    put("169.254.0.0/16")
                    put("224.0.0.0/4")
                }
            }
            rules.put(
                JSONObject().apply {
                    put("type", "field")
                    put("ip", privateCidrs)
                    put("outboundTag", "direct")
                },
            )
            if (hasGeoFiles) {
                rules.put(
                    JSONObject().apply {
                        put("type", "field")
                        put("domain", JSONArray().apply { put("geosite:private") })
                        put("outboundTag", "direct")
                    },
                )
            }
        }

        if (settings.bypassMode == BypassMode.LAN_CHINA && hasGeoFiles) {
            rules.put(
                JSONObject().apply {
                    put("type", "field")
                    put("domain", JSONArray().apply { put("geosite:cn") })
                    put("outboundTag", "direct")
                },
            )
            rules.put(
                JSONObject().apply {
                    put("type", "field")
                    put("ip", JSONArray().apply { put("geoip:cn") })
                    put("outboundTag", "direct")
                },
            )
        }

        // Default catch-all route to proxy
        rules.put(
            JSONObject().apply {
                put("type", "field")
                put("port", "0-65535")
                put("outboundTag", "proxy")
            },
        )

        return JSONObject().apply {
            put("domainStrategy", settings.domainStrategy.key)
            put("rules", rules)
        }
    }

    private fun buildProxyOutbound(rawUri: String, enableMux: Boolean): JSONObject {
        val lower = rawUri.lowercase()
        return when {
            lower.startsWith("vless://") -> buildVlessOutbound(rawUri, enableMux)
            lower.startsWith("vmess://") -> buildVmessOutbound(rawUri, enableMux)
            lower.startsWith("trojan://") -> buildTrojanOutbound(rawUri, enableMux)
            lower.startsWith("ss://") -> buildShadowsocksOutbound(rawUri, enableMux)
            else -> error("Unsupported config protocol: ${rawUri.take(24)}")
        }
    }

    private fun buildVlessOutbound(rawUri: String, enableMux: Boolean): JSONObject {
        val uri = URI(rawUri)
        val host = stripBrackets(uri.host ?: error("Missing VLESS host"))
        val port = if (uri.port > 0) uri.port else 443
        val uuid = decodeUrl(uri.rawUserInfo.orEmpty())
        require(uuid.isNotBlank()) { "Missing VLESS UUID" }
        val q = parseQuery(uri.rawQuery)

        val encryption = q["encryption"].orEmpty().ifBlank { "none" }
        val flow = q["flow"].orEmpty()
        val hasVisionFlow = flow.contains("vision", ignoreCase = true)

        val userObj = JSONObject().apply {
            put("id", uuid)
            put("encryption", encryption)
            put("level", 8)
            if (flow.isNotBlank()) put("flow", flow)
        }

        val vnextObj = JSONObject().apply {
            put("address", host)
            put("port", port)
            put("users", JSONArray().apply { put(userObj) })
        }

        return JSONObject().apply {
            put("tag", "proxy")
            put("protocol", "vless")
            put("settings", JSONObject().apply { put("vnext", JSONArray().apply { put(vnextObj) }) })
            put("streamSettings", buildStreamSettings(host, q, defaultSecurity = "none"))
            put("mux", buildMuxObject(enableMux && !hasVisionFlow))
        }
    }

    private fun buildTrojanOutbound(rawUri: String, enableMux: Boolean): JSONObject {
        val uri = URI(rawUri)
        val host = stripBrackets(uri.host ?: error("Missing Trojan host"))
        val port = if (uri.port > 0) uri.port else 443
        val password = decodeUrl(uri.rawUserInfo.orEmpty())
        require(password.isNotBlank()) { "Missing Trojan password" }
        val q = parseQuery(uri.rawQuery)

        val serverObj = JSONObject().apply {
            put("address", host)
            put("port", port)
            put("password", password)
            put("level", 8)
            val flow = q["flow"].orEmpty()
            if (flow.isNotBlank()) put("flow", flow)
        }

        return JSONObject().apply {
            put("tag", "proxy")
            put("protocol", "trojan")
            put("settings", JSONObject().apply { put("servers", JSONArray().apply { put(serverObj) }) })
            put("streamSettings", buildStreamSettings(host, q, defaultSecurity = "tls"))
            put("mux", buildMuxObject(enableMux))
        }
    }

    private fun buildVmessOutbound(rawUri: String, enableMux: Boolean): JSONObject {
        val body = rawUri.substring(8).substringBefore('#').trim()
        // Standard v2rayN Base64 JSON format
        val decoded = decodeBase64Flexible(body)
        if (decoded != null && decoded.trimStart().startsWith("{")) {
            val json = JSONObject(decoded)
            val host = json.optString("add").trim()
            val port = json.optString("port").toIntOrNull() ?: json.optInt("port", 443)
            val uuid = json.optString("id").trim()
            val aid = json.optString("aid").toIntOrNull() ?: json.optInt("aid", 0)
            val scy = json.optString("scy").ifBlank { "auto" }
            require(host.isNotBlank() && uuid.isNotBlank()) { "Invalid VMess config" }

            val q = mutableMapOf<String, String>()
            q["type"] = json.optString("net").ifBlank { "tcp" }
            q["security"] = json.optString("tls").ifBlank { "none" }
            q["sni"] = json.optString("sni").ifBlank { json.optString("host") }
            q["fp"] = json.optString("fp")
            q["alpn"] = json.optString("alpn")
            q["host"] = json.optString("host")
            q["path"] = json.optString("path")
            q["headerType"] = json.optString("type").ifBlank { "none" }
            if (q["type"].equals("grpc", ignoreCase = true)) {
                q["serviceName"] = json.optString("path")
                q["mode"] = json.optString("type").ifBlank { "gun" }
            }

            val userObj = JSONObject().apply {
                put("id", uuid)
                put("alterId", aid)
                put("security", scy)
                put("level", 8)
            }
            val vnextObj = JSONObject().apply {
                put("address", host)
                put("port", port)
                put("users", JSONArray().apply { put(userObj) })
            }

            return JSONObject().apply {
                put("tag", "proxy")
                put("protocol", "vmess")
                put("settings", JSONObject().apply { put("vnext", JSONArray().apply { put(vnextObj) }) })
                put("streamSettings", buildStreamSettings(host, q, defaultSecurity = "none"))
                put("mux", buildMuxObject(enableMux))
            }
        }

        // Fallback URI-style vmess://uuid@host:port?query
        val uri = URI(rawUri)
        val host = stripBrackets(uri.host ?: error("Missing VMess host"))
        val port = if (uri.port > 0) uri.port else 443
        val uuid = decodeUrl(uri.rawUserInfo.orEmpty())
        require(uuid.isNotBlank()) { "Missing VMess UUID" }
        val q = parseQuery(uri.rawQuery)

        val userObj = JSONObject().apply {
            put("id", uuid)
            put("alterId", q["aid"]?.toIntOrNull() ?: 0)
            put("security", q["encryption"].orEmpty().ifBlank { "auto" })
            put("level", 8)
        }
        val vnextObj = JSONObject().apply {
            put("address", host)
            put("port", port)
            put("users", JSONArray().apply { put(userObj) })
        }

        return JSONObject().apply {
            put("tag", "proxy")
            put("protocol", "vmess")
            put("settings", JSONObject().apply { put("vnext", JSONArray().apply { put(vnextObj) }) })
            put("streamSettings", buildStreamSettings(host, q, defaultSecurity = "none"))
            put("mux", buildMuxObject(enableMux))
        }
    }

    private fun buildShadowsocksOutbound(rawUri: String, enableMux: Boolean): JSONObject {
        val withoutScheme = rawUri.substring(5).substringBefore('#')
        val mainPart = withoutScheme.substringBefore('?')
        val method: String
        val password: String
        val host: String
        val port: Int

        if (mainPart.contains('@')) {
            val userInfoRaw = mainPart.substringBefore('@')
            val hostPort = mainPart.substringAfter('@')
            val decodedUser = decodeBase64Flexible(userInfoRaw)?.takeIf { it.contains(':') }
                ?: decodeUrl(userInfoRaw)
            method = decodedUser.substringBefore(':')
            password = decodedUser.substringAfter(':')
            val (h, p) = splitHostPort(hostPort)
            host = h
            port = p
        } else {
            val decoded = decodeBase64Flexible(mainPart) ?: error("Invalid Shadowsocks URI")
            val userPart = decoded.substringBefore('@')
            val hostPort = decoded.substringAfter('@')
            method = userPart.substringBefore(':')
            password = userPart.substringAfter(':')
            val (h, p) = splitHostPort(hostPort)
            host = h
            port = p
        }

        require(method.isNotBlank() && host.isNotBlank() && port in 1..65535) {
            "Invalid Shadowsocks parameters"
        }

        val serverObj = JSONObject().apply {
            put("address", host)
            put("port", port)
            put("method", method)
            put("password", password)
            put("level", 8)
        }

        return JSONObject().apply {
            put("tag", "proxy")
            put("protocol", "shadowsocks")
            put("settings", JSONObject().apply { put("servers", JSONArray().apply { put(serverObj) }) })
            put("streamSettings", JSONObject().apply { put("network", "tcp") })
            put("mux", buildMuxObject(enableMux))
        }
    }

    private fun buildStreamSettings(
        fallbackHost: String,
        q: Map<String, String>,
        defaultSecurity: String,
    ): JSONObject {
        val rawNet = q["type"].orEmpty().lowercase().ifBlank { "tcp" }
        val network = when (rawNet) {
            "h2" -> "http"
            "splithttp" -> "xhttp"
            else -> rawNet
        }
        val security = q["security"].orEmpty().lowercase().ifBlank { defaultSecurity }
        val sni = q["sni"].orEmpty().ifBlank { q["host"].orEmpty() }.ifBlank { fallbackHost }
        val fp = q["fp"].orEmpty().ifBlank { "chrome" }
        val alpnRaw = q["alpn"].orEmpty()
        val allowInsecure = q["allowInsecure"].orEmpty().let { it == "1" || it.equals("true", true) }
        val hostHeader = q["host"].orEmpty()
        val path = q["path"].orEmpty().ifBlank { "/" }

        val stream = JSONObject()
        stream.put("network", network)

        when (security) {
            "tls" -> {
                stream.put("security", "tls")
                stream.put(
                    "tlsSettings",
                    JSONObject().apply {
                        if (sni.isNotBlank()) put("serverName", sni)
                        put("allowInsecure", allowInsecure)
                        if (fp.isNotBlank()) put("fingerprint", fp)
                        if (alpnRaw.isNotBlank()) {
                            val arr = JSONArray()
                            alpnRaw.split(',').map { it.trim() }.filter { it.isNotEmpty() }.forEach { arr.put(it) }
                            if (arr.length() > 0) put("alpn", arr)
                        }
                    },
                )
            }

            "reality" -> {
                stream.put("security", "reality")
                stream.put(
                    "realitySettings",
                    JSONObject().apply {
                        if (sni.isNotBlank()) put("serverName", sni)
                        put("fingerprint", fp.ifBlank { "chrome" })
                        put("publicKey", q["pbk"].orEmpty())
                        put("shortId", q["sid"].orEmpty())
                        put("spiderX", q["spx"].orEmpty().ifBlank { "/" })
                        put("show", false)
                    },
                )
            }

            else -> stream.put("security", "none")
        }

        when (network) {
            "ws" -> {
                stream.put(
                    "wsSettings",
                    JSONObject().apply {
                        put("path", path)
                        if (hostHeader.isNotBlank()) {
                            put("headers", JSONObject().apply { put("Host", hostHeader) })
                            put("host", hostHeader)
                        }
                    },
                )
            }

            "grpc" -> {
                stream.put(
                    "grpcSettings",
                    JSONObject().apply {
                        val svc = q["serviceName"].orEmpty().ifBlank { q["path"].orEmpty().trimStart('/') }
                        put("serviceName", svc)
                        put("multiMode", q["mode"].equals("multi", ignoreCase = true))
                        val authority = q["authority"].orEmpty()
                        if (authority.isNotBlank()) put("authority", authority)
                    },
                )
            }

            "xhttp" -> {
                stream.put(
                    "xhttpSettings",
                    JSONObject().apply {
                        put("path", path)
                        if (hostHeader.isNotBlank()) put("host", hostHeader)
                        put("mode", q["mode"].orEmpty().ifBlank { "auto" })
                    },
                )
            }

            "httpupgrade" -> {
                stream.put(
                    "httpupgradeSettings",
                    JSONObject().apply {
                        put("path", path)
                        if (hostHeader.isNotBlank()) put("host", hostHeader)
                    },
                )
            }

            "http" -> {
                stream.put(
                    "httpSettings",
                    JSONObject().apply {
                        put("path", path)
                        if (hostHeader.isNotBlank()) {
                            put("host", JSONArray().apply {
                                hostHeader.split(',').map { it.trim() }.filter { it.isNotEmpty() }.forEach { put(it) }
                            })
                        }
                    },
                )
            }

            "kcp" -> {
                val headerType = q["headerType"].orEmpty().ifBlank { "none" }
                stream.put(
                    "kcpSettings",
                    JSONObject().apply {
                        put("mtu", 1350)
                        put("tti", 50)
                        put("uplinkCapacity", 12)
                        put("downlinkCapacity", 100)
                        put("congestion", false)
                        put("readBufferSize", 1)
                        put("writeBufferSize", 1)
                        put("header", JSONObject().apply { put("type", headerType) })
                        val seed = q["seed"].orEmpty()
                        if (seed.isNotBlank()) put("seed", seed)
                    },
                )
            }

            "tcp" -> {
                val headerType = q["headerType"].orEmpty().ifBlank { "none" }
                if (headerType.equals("http", ignoreCase = true)) {
                    val hosts = hostHeader.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                    stream.put(
                        "tcpSettings",
                        JSONObject().apply {
                            put(
                                "header",
                                JSONObject().apply {
                                    put("type", "http")
                                    put(
                                        "request",
                                        JSONObject().apply {
                                            put("version", "1.1")
                                            put("method", "GET")
                                            put("path", JSONArray().apply { put(path) })
                                            if (hosts.isNotEmpty()) {
                                                put(
                                                    "headers",
                                                    JSONObject().apply {
                                                        put("Host", JSONArray().apply { hosts.forEach { put(it) } })
                                                    },
                                                )
                                            }
                                        },
                                    )
                                },
                            )
                        },
                    )
                }
            }
        }

        return stream
    }

    private fun buildMuxObject(enabled: Boolean): JSONObject {
        return JSONObject().apply {
            put("enabled", enabled)
            put("concurrency", if (enabled) 8 else -1)
        }
    }

    fun parseDirectDnsIps(raw: String): List<String> {
        return raw.split(',', ';', ' ')
            .map { it.trim() }
            .filter { token ->
                token.matches(Regex("^\\d{1,3}(\\.\\d{1,3}){3}$"))
            }
    }

    private fun parseQuery(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrBlank()) return emptyMap()
        val result = mutableMapOf<String, String>()
        rawQuery.split('&').forEach { pair ->
            if (pair.isBlank()) return@forEach
            val idx = pair.indexOf('=')
            if (idx == -1) {
                result[decodeUrl(pair)] = ""
            } else {
                result[decodeUrl(pair.substring(0, idx))] = decodeUrl(pair.substring(idx + 1))
            }
        }
        return result
    }

    private fun decodeUrl(value: String): String {
        return try {
            URLDecoder.decode(value, StandardCharsets.UTF_8.name())
        } catch (_: Exception) {
            value
        }
    }

    private fun decodeBase64Flexible(raw: String): String? {
        return try {
            val cleaned = raw.trim().replace('-', '+').replace('_', '/')
            val pad = (4 - cleaned.length % 4) % 4
            val bytes = Base64.decode(cleaned + "=".repeat(pad), Base64.DEFAULT)
            String(bytes, StandardCharsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    private fun stripBrackets(host: String): String =
        host.removePrefix("[").removeSuffix("]")

    private fun splitHostPort(hostPort: String): Pair<String, Int> {
        val trimmed = hostPort.trim()
        return if (trimmed.startsWith("[")) {
            val closeIdx = trimmed.indexOf(']')
            val h = trimmed.substring(1, closeIdx)
            val p = trimmed.substring(closeIdx + 1).removePrefix(":").toIntOrNull() ?: 443
            h to p
        } else {
            val lastColon = trimmed.lastIndexOf(':')
            if (lastColon == -1) trimmed to 443
            else trimmed.substring(0, lastColon) to (trimmed.substring(lastColon + 1).toIntOrNull() ?: 443)
        }
    }
}
