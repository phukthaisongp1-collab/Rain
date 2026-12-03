package com.rain.browser.downloads

import java.net.InetAddress
import java.net.URI
import java.util.LinkedHashMap
import java.util.Locale

/**
 * Keeps only candidate playlist URLs for the current WebView page.
 * No request headers, cookies, or authorization values are retained.
 */
class HlsPlaylistRegistry(
    private val maximumEntries: Int = MAX_ENTRIES
) {
    private val lock = Any()
    private val urls = LinkedHashMap<String, String>()

    init {
        require(maximumEntries in 1..MAX_ENTRIES)
    }

    fun add(rawUrl: String) {
        val normalized = rawUrl.trim()
        val safeUrl = runCatching {
            HlsPlaylistUrlPolicy.validateHttpUrl(normalized)
        }.getOrNull() ?: return
        if (!HlsPlaylistUrlPolicy.isCandidate(safeUrl)) return

        synchronized(lock) {
            if (safeUrl in urls || urls.size >= maximumEntries) return
            urls[safeUrl] = safeUrl
        }
    }

    fun snapshot(): List<String> = synchronized(lock) { urls.values.toList() }

    fun clear() {
        synchronized(lock) { urls.clear() }
    }

    companion object {
        const val MAX_ENTRIES = 200
    }
}

object HlsPlaylistUrlPolicy {
    fun resolveHttpUrl(baseUrl: String, reference: String): String {
        val resolved = URI(baseUrl).resolve(URI(reference))
        validateHttpUrl(resolved)
        return resolved.toString()
    }

    fun validateHttpUrl(rawUrl: String): String {
        val uri = URI(rawUrl.trim())
        validateHttpUrl(uri)
        return uri.toString()
    }

    private fun validateHttpUrl(uri: URI) {
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        requireMediaSourceSecurity(
            (scheme == "http" || scheme == "https") &&
                !uri.host.isNullOrBlank() &&
                uri.rawUserInfo == null &&
                uri.rawFragment == null,
            "HLS media URL must be a valid HTTP(S) URL without credentials or fragments."
        )
        requireMediaSourceSecurity(
            !containsSensitiveQueryParameter(uri),
            "ไม่รองรับ URL ที่มี Token หรือข้อมูลยืนยันตัวตน"
        )
        val host = uri.host.lowercase(Locale.ROOT)
        requireMediaSourceSecurity(
            host != "localhost" && !host.endsWith(".localhost") && !host.endsWith(".local"),
            "ไม่รองรับแหล่งสื่อจากเครือข่ายภายใน"
        )
        if (IP_LITERAL.matches(host) || host.contains(':')) {
            val address = runCatching { InetAddress.getByName(host.trim('[', ']')) }.getOrNull()
            requireMediaSourceSecurity(
                address != null && HlsHttpClient.isPublicAddress(address),
                "ไม่รองรับแหล่งสื่อจาก Private หรือ Local IP"
            )
        }
    }

    private fun containsSensitiveQueryParameter(uri: URI): Boolean {
        val blocked = setOf(
            "token", "access_token", "auth", "authorization", "key",
            "signature", "sig", "policy", "credential", "session", "cookie",
            "jwt", "api_key", "apikey", "hdnea", "hdnts", "sessionid",
            "password", "pass", "key_pair_id", "x_amz_signature",
            "x_amz_credential", "x_amz_security_token"
        )
        return uri.rawQuery.orEmpty().split('&').any { component ->
            val rawName = component.substringBefore('=')
            val decodedName = runCatching {
                java.net.URLDecoder.decode(rawName, java.nio.charset.StandardCharsets.UTF_8.name())
            }.getOrDefault(rawName)
            val normalizedName = decodedName.lowercase(Locale.ROOT).replace('-', '_')
            normalizedName in blocked || normalizedName.endsWith("_token") ||
                normalizedName.endsWith("token") || normalizedName.contains("signature")
        }
    }

    private val IP_LITERAL = Regex("[0-9]{1,3}(?:\\.[0-9]{1,3}){3}")
    private val HLS_MIME_TYPES = setOf(
        "application/vnd.apple.mpegurl",
        "application/x-mpegurl",
        "application/mpegurl",
        "audio/mpegurl",
        "audio/x-mpegurl"
    )

    fun isCandidate(rawUrl: String, declaredMimeType: String? = null): Boolean {
        if (rawUrl.isBlank()) return false
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        if (scheme != "http" && scheme != "https") return false
        if (uri.host.isNullOrBlank() || uri.rawUserInfo != null || uri.rawFragment != null) return false

        if (uri.rawPath.orEmpty().contains(".m3u8", ignoreCase = true)) return true
        val normalizedMimeType = declaredMimeType
            ?.substringBefore(';')
            ?.trim()
            ?.lowercase(Locale.ROOT)
        if (normalizedMimeType in HLS_MIME_TYPES) return true

        return uri.rawQuery.orEmpty()
            .split('&')
            .asSequence()
            .filter { it.isNotEmpty() }
            .map { component -> component.substringAfter('=', missingDelimiterValue = "") }
            .map { value ->
                runCatching {
                    java.net.URLDecoder.decode(value, java.nio.charset.StandardCharsets.UTF_8.name())
                }.getOrDefault(value)
            }
            .any { value -> value.contains(".m3u8", ignoreCase = true) }
    }
}
