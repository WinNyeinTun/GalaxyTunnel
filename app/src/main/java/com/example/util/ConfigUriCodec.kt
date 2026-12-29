package com.example.util

import android.util.Base64
import com.example.model.BuilderProtocol
import com.example.model.BuilderTransport
import com.example.model.ProtocolBuilderDraft
import org.json.JSONObject
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object ConfigUriCodec {

    private val URI_PATTERN = Regex("""(?:vless|vmess|trojan|ss)://[^\s"'<>]+""", RegexOption.IGNORE_CASE)
    private val SUB_URL_PATTERN = Regex("""https?://[^\s"'<>]+""", RegexOption.IGNORE_CASE)

    fun extractConfigUris(rawText: String): List<String> {
        val source = rawText.trim()
        if (source.isEmpty()) return emptyList()

        var matches = URI_PATTERN.findAll(source).map { it.value }.toList()
        if (matches.isEmpty()) {
            val decoded = tryDecodeBase64(source)
            if (!decoded.isNullOrBlank()) {
                matches = URI_PATTERN.findAll(decoded).map { it.value }.toList()
            }
        }
        return matches
            .map { it.trimEnd(')', ',', ';').trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    fun extractSubscriptionUrls(rawText: String): List<String> {
        val source = rawText.trim()
        if (source.isEmpty()) return emptyList()
        val withoutConfigUris = URI_PATTERN.replace(source, " ")
        return SUB_URL_PATTERN.findAll(withoutConfigUris)
            .map { it.value.trimEnd(')', ',', ';', '.').trim() }
            .filter { candidate ->
                try {
                    val uri = URI(candidate)
                    val scheme = uri.scheme?.lowercase()
                    (scheme == "http" || scheme == "https") && !uri.host.isNullOrBlank()
                } catch (_: Exception) {
                    false
                }
            }
            .distinct()
            .toList()
    }

    fun buildUri(draft: ProtocolBuilderDraft): Result<String> {
        val address = draft.address.trim()
        val port = draft.port.trim().toIntOrNull()
        if (address.isEmpty() || port == null || port !in 1..65535) {
            return Result.failure(IllegalArgumentException("INVALID_HOST_PORT"))
        }

        val remarks = draft.remarks.trim().ifEmpty { "Galaxy-${draft.protocol.name}" }
        val secret = draft.uuidOrPassword.trim()

        return when (draft.protocol) {
            BuilderProtocol.VLESS -> {
                if (secret.isEmpty()) return Result.failure(IllegalArgumentException("MISSING_UUID"))
                val params = linkedMapOf("encryption" to "none")
                addTransportParams(params, draft)
                if (draft.flow.isNotBlank()) params["flow"] = draft.flow.trim()
                val query = encodeQuery(params)
                Result.success("vless://${urlEncode(secret)}@$address:$port?$query#${urlEncode(remarks)}")
            }

            BuilderProtocol.TROJAN -> {
                if (secret.isEmpty()) return Result.failure(IllegalArgumentException("MISSING_PASSWORD"))
                val params = linkedMapOf<String, String>()
                addTransportParams(params, draft)
                val query = encodeQuery(params)
                val queryPart = if (query.isNotEmpty()) "?$query" else ""
                Result.success("trojan://${urlEncode(secret)}@$address:$port$queryPart#${urlEncode(remarks)}")
            }

            BuilderProtocol.VMESS -> {
                if (secret.isEmpty()) return Result.failure(IllegalArgumentException("MISSING_UUID"))
                val json = JSONObject().apply {
                    put("v", "2")
                    put("ps", remarks)
                    put("add", address)
                    put("port", port.toString())
                    put("id", secret)
                    put("aid", "0")
                    put("scy", "auto")
                    put("net", draft.transport.key)
                    put("type", if (draft.transport == BuilderTransport.TCP || draft.transport == BuilderTransport.KCP) draft.headerType else "none")
                    put("host", draft.host.trim())
                    put("path", if (draft.transport == BuilderTransport.GRPC) draft.serviceName.trim() else draft.path.trim().ifEmpty { "/" })
                    put("tls", if (draft.security == "tls") "tls" else "")
                    put("sni", draft.sni.trim())
                    put("fp", draft.fingerprint.trim())
                }
                val encoded = Base64.encodeToString(
                    json.toString().toByteArray(StandardCharsets.UTF_8),
                    Base64.NO_WRAP,
                )
                Result.success("vmess://$encoded")
            }

            BuilderProtocol.SS -> {
                val method = draft.ssMethod.trim()
                if (method.isEmpty() || secret.isEmpty()) {
                    return Result.failure(IllegalArgumentException("MISSING_SS_CREDS"))
                }
                val userInfo = Base64.encodeToString(
                    "$method:$secret".toByteArray(StandardCharsets.UTF_8),
                    Base64.NO_WRAP,
                )
                Result.success("ss://$userInfo@$address:$port#${urlEncode(remarks)}")
            }
        }
    }

    fun parseUriToDraft(rawInput: String): Result<ProtocolBuilderDraft> {
        val raw = extractConfigUris(rawInput).firstOrNull()
            ?: return Result.failure(IllegalArgumentException("NO_URI"))

        return try {
            val lower = raw.lowercase()
            when {
                lower.startsWith("vmess://") -> {
                    val decoded = tryDecodeBase64(raw.substring(8))
                        ?: return Result.failure(IllegalArgumentException("BAD_VMESS"))
                    val obj = JSONObject(decoded)
                    val transport = BuilderTransport.fromKey(obj.optString("net", "ws"))
                    val rawPath = obj.optString("path", "/")
                    Result.success(
                        ProtocolBuilderDraft(
                            protocol = BuilderProtocol.VMESS,
                            transport = transport,
                            remarks = obj.optString("ps", "Galaxy-VMess"),
                            address = obj.optString("add"),
                            port = obj.optString("port", "443"),
                            uuidOrPassword = obj.optString("id"),
                            security = if (obj.optString("tls").equals("tls", ignoreCase = true)) "tls" else "none",
                            sni = obj.optString("sni"),
                            fingerprint = obj.optString("fp", "chrome"),
                            host = obj.optString("host"),
                            path = if (transport == BuilderTransport.GRPC) "/" else rawPath,
                            serviceName = if (transport == BuilderTransport.GRPC) rawPath else "",
                            headerType = obj.optString("type", "none"),
                        )
                    )
                }

                lower.startsWith("vless://") || lower.startsWith("trojan://") || lower.startsWith("ss://") -> {
                    val uri = URI(raw)
                    val protocol = when {
                        lower.startsWith("trojan://") -> BuilderProtocol.TROJAN
                        lower.startsWith("ss://") -> BuilderProtocol.SS
                        else -> BuilderProtocol.VLESS
                    }
                    val query = parseQuery(uri.rawQuery.orEmpty())
                    val transport = BuilderTransport.fromKey(query["type"] ?: "ws")
                    val remark = uri.rawFragment?.let { urlDecode(it) }.orEmpty().ifEmpty { "Galaxy-${protocol.name}" }
                    val rawUser = uri.rawUserInfo.orEmpty()

                    var ssMethod = "aes-128-gcm"
                    val credential = if (protocol == BuilderProtocol.SS) {
                        val decoded = if (rawUser.contains(":")) urlDecode(rawUser) else (tryDecodeBase64(rawUser) ?: rawUser)
                        val colon = decoded.indexOf(':')
                        if (colon > 0) {
                            ssMethod = decoded.substring(0, colon)
                            decoded.substring(colon + 1)
                        } else {
                            decoded
                        }
                    } else {
                        urlDecode(rawUser)
                    }

                    Result.success(
                        ProtocolBuilderDraft(
                            protocol = protocol,
                            transport = transport,
                            remarks = remark,
                            address = uri.host.orEmpty(),
                            port = if (uri.port > 0) uri.port.toString() else "443",
                            uuidOrPassword = credential,
                            ssMethod = ssMethod,
                            flow = query["flow"].orEmpty(),
                            security = query["security"] ?: "none",
                            sni = query["sni"].orEmpty(),
                            fingerprint = query["fp"].orEmpty().ifEmpty { "chrome" },
                            realityPublicKey = query["pbk"].orEmpty(),
                            realityShortId = query["sid"].orEmpty(),
                            host = query["host"].orEmpty(),
                            path = query["path"].orEmpty().ifEmpty { "/" },
                            serviceName = query["serviceName"].orEmpty(),
                            xhttpMode = query["mode"].orEmpty().ifEmpty { "auto" },
                            headerType = query["headerType"].orEmpty().ifEmpty { "none" },
                        )
                    )
                }

                else -> Result.failure(IllegalArgumentException("UNSUPPORTED"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun addTransportParams(params: MutableMap<String, String>, draft: ProtocolBuilderDraft) {
        params["type"] = draft.transport.key
        if (draft.security.isNotBlank() && draft.security != "none") {
            params["security"] = draft.security
        }
        if (draft.sni.isNotBlank()) params["sni"] = draft.sni.trim()
        if (draft.fingerprint.isNotBlank()) params["fp"] = draft.fingerprint.trim()
        if (draft.security == "reality") {
            if (draft.realityPublicKey.isNotBlank()) params["pbk"] = draft.realityPublicKey.trim()
            if (draft.realityShortId.isNotBlank()) params["sid"] = draft.realityShortId.trim()
        }
        when (draft.transport) {
            BuilderTransport.WS,
            BuilderTransport.XHTTP,
            BuilderTransport.HTTPUPGRADE,
            BuilderTransport.H2,
            -> {
                if (draft.host.isNotBlank()) params["host"] = draft.host.trim()
                if (draft.path.isNotBlank()) params["path"] = draft.path.trim()
                if (draft.transport == BuilderTransport.XHTTP && draft.xhttpMode.isNotBlank()) {
                    params["mode"] = draft.xhttpMode.trim()
                }
            }

            BuilderTransport.GRPC -> {
                if (draft.serviceName.isNotBlank()) params["serviceName"] = draft.serviceName.trim()
            }

            BuilderTransport.TCP,
            BuilderTransport.KCP,
            -> {
                if (draft.headerType.isNotBlank() && draft.headerType != "none") {
                    params["headerType"] = draft.headerType.trim()
                }
            }
        }
    }

    private fun encodeQuery(params: Map<String, String>): String =
        params.entries.joinToString("&") { (k, v) -> "${urlEncode(k)}=${urlEncode(v)}" }

    private fun parseQuery(rawQuery: String): Map<String, String> {
        if (rawQuery.isBlank()) return emptyMap()
        return rawQuery.split('&').mapNotNull { pair ->
            val idx = pair.indexOf('=')
            if (idx <= 0) null else urlDecode(pair.substring(0, idx)) to urlDecode(pair.substring(idx + 1))
        }.toMap()
    }

    private fun urlEncode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")

    private fun urlDecode(value: String): String = try {
        URLDecoder.decode(value, StandardCharsets.UTF_8.name())
    } catch (_: Exception) {
        value
    }

    private fun tryDecodeBase64(text: String): String? {
        val cleaned = text.trim().replace(Regex("\\s+"), "")
        if (cleaned.length < 12) return null
        return try {
            val std = cleaned.replace('-', '+').replace('_', '/')
            val padded = std + "=".repeat((4 - std.length % 4) % 4)
            String(Base64.decode(padded, Base64.DEFAULT), StandardCharsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }
}
