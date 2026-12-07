package com.rain.browser.downloads

import java.net.URI
import java.util.Locale

/** Builds the only page-derived request header permitted for native playback. */
internal object SafeMediaRequestHeaders {
    private const val REFERER = "Referer"

    fun forPageAndMedia(pageUrl: String, mediaUrl: String): Map<String, String> {
        val page = parseHttpsOrigin(pageUrl) ?: return emptyMap()
        val media = parseHttpsOrigin(mediaUrl) ?: return emptyMap()
        return if (sameOrigin(page, media)) mapOf(REFERER to originHeader(page)) else emptyMap()
    }

    fun sanitize(headers: Map<String, String>): Map<String, String> {
        val value = headers.entries.firstOrNull { it.key.equals(REFERER, true) }
            ?.value?.trim()?.takeIf { it.isNotEmpty() } ?: return emptyMap()
        val uri = runCatching { URI(value) }.getOrNull() ?: return emptyMap()
        if (!uri.scheme.equals("https", true) || uri.host.isNullOrBlank() ||
            uri.rawUserInfo != null || uri.rawQuery != null || uri.rawFragment != null ||
            (uri.rawPath.isNotBlank() && uri.rawPath != "/")
        ) return emptyMap()
        return mapOf(REFERER to originHeader(uri))
    }

    fun forTarget(headers: Map<String, String>, targetUrl: String): Map<String, String> {
        val safe = sanitize(headers)
        val referer = safe[REFERER] ?: return emptyMap()
        val sourceOrigin = parseHttpsOrigin(referer) ?: return emptyMap()
        val targetOrigin = parseHttpsOrigin(targetUrl) ?: return emptyMap()
        return if (sameOrigin(sourceOrigin, targetOrigin)) safe else emptyMap()
    }

    private fun parseHttpsOrigin(rawUrl: String): URI? {
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", true) || uri.host.isNullOrBlank() || uri.rawUserInfo != null) {
            return null
        }
        return runCatching {
            URI("https", null, uri.host.lowercase(Locale.ROOT), uri.port, "/", null, null)
        }.getOrNull()
    }

    private fun sameOrigin(first: URI, second: URI): Boolean =
        first.scheme.equals(second.scheme, true) &&
            first.host.equals(second.host, true) &&
            effectivePort(first) == effectivePort(second)

    private fun effectivePort(uri: URI): Int = if (uri.port >= 0) uri.port else 443

    private fun originHeader(uri: URI): String {
        val authority = if (uri.port >= 0) "${uri.host}:${uri.port}" else uri.host
        return "https://$authority/"
    }
}


/**
 * Sanitizes headers supplied by AuthorizedMediaRequestContext for HLS requests.
 * Origin and expiry decisions are made by the context for each target URL.
 */
internal object HlsAuthorizedRequestHeaders {
    private val limits = mapOf(
        "user-agent" to 512,
        "cookie" to 8_192,
        "authorization" to 4_096,
        "referer" to 2_048
    )

    fun forTarget(
        headers: Map<String, String>,
        initialUrl: String,
        targetUrl: String
    ): Map<String, String> {
        val sanitized = sanitize(headers)
        val initial = parseOrigin(initialUrl) ?: return sanitized.filterKeys { it.equals("User-Agent", true) }
        val target = parseOrigin(targetUrl) ?: return sanitized.filterKeys { it.equals("User-Agent", true) }
        return if (initial == target) sanitized
        else sanitized.filterKeys { it.equals("User-Agent", true) }
    }

    private fun parseOrigin(rawUrl: String): String? {
        val uri = runCatching { URI(rawUrl) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
        val host = uri.host?.lowercase(Locale.ROOT) ?: return null
        if (scheme !in setOf("http", "https") || uri.rawUserInfo != null) return null
        val port = when {
            uri.port >= 0 -> uri.port
            scheme == "https" -> 443
            else -> 80
        }
        return "$scheme://$host:$port"
    }

    fun sanitize(headers: Map<String, String>): Map<String, String> {
        val result = linkedMapOf<String, String>()
        headers.forEach { (rawName, rawValue) ->
            val name = rawName.lowercase(Locale.ROOT)
            val canonical = when (name) {
                "user-agent" -> "User-Agent"
                "cookie" -> "Cookie"
                "authorization" -> "Authorization"
                "referer" -> "Referer"
                else -> return@forEach
            }
            if (canonical in result) return@forEach
            val value = rawValue.trim()
            if (value.isBlank() || value.length > (limits[name] ?: 0) ||
                value.any { it == '\\r' || it == '\\n' || it == '\\u0000' }
            ) return@forEach
            if (name == "referer" && !isSafeReferer(value)) return@forEach
            result[canonical] = value
        }
        return result
    }

    private fun isSafeReferer(value: String): Boolean {
        val uri = runCatching { URI(value) }.getOrNull() ?: return false
        return uri.scheme?.lowercase(Locale.ROOT) in setOf("http", "https") &&
            !uri.host.isNullOrBlank() && uri.rawUserInfo == null &&
            uri.rawQuery == null && uri.rawFragment == null &&
            (uri.rawPath.isNullOrBlank() || uri.rawPath == "/")
    }
}
