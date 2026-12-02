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
