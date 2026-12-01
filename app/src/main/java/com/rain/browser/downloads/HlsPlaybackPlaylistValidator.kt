package com.rain.browser.downloads

import java.util.Locale

/**
 * Validates public HLS playback playlists without applying the stricter
 * Offline-download parser restrictions (for example separate audio tracks).
 */
object HlsPlaybackPlaylistValidator {
    fun validate(baseUrl: String, content: String) {
        val lines = content.removePrefix("\uFEFF")
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()
        require(lines.firstOrNull() == "#EXTM3U") {
            "HLS playlist is not valid."
        }
        require(lines.none { it.startsWith("#EXT-X-SESSION-KEY:", true) }) {
            "HLS session keys and DRM are not supported."
        }
        require(lines.none { it.startsWith("#EXT-X-CONTENT-STEERING:", true) }) {
            "HLS content steering is not supported."
        }
        require(lines.none { it.startsWith("#EXT-X-DEFINE:", true) }) {
            "HLS variable substitution is not supported."
        }
        require(lines.none {
            it.startsWith("#EXT-X-PART:", true) ||
                it.startsWith("#EXT-X-PRELOAD-HINT:", true) ||
                it.startsWith("#EXT-X-SKIP:", true) ||
                it.startsWith("#EXT-X-RENDITION-REPORT:", true)
        }) { "HLS Low-Latency and delta playlists are not supported." }

        val isMaster = lines.any { it.startsWith("#EXT-X-STREAM-INF:", true) }
        if (isMaster) {
            var awaitingVariantUri = false
            var variantCount = 0
            lines.drop(1).forEach { line ->
                when {
                    line.startsWith("#EXT-X-STREAM-INF:", true) -> {
                        require(!awaitingVariantUri) { "HLS master variant is missing its URI." }
                        awaitingVariantUri = true
                    }
                    line.startsWith("#EXT-X-MEDIA:", true) -> validateUriAttribute(baseUrl, line)
                    line.startsWith("#EXT-X-I-FRAME-STREAM-INF:", true) ->
                        validateUriAttribute(baseUrl, line, required = true)
                    line.startsWith("#EXT-X-KEY:", true) -> validateKey(baseUrl, line)
                    awaitingVariantUri && !line.startsWith("#") -> {
                        HlsPlaylistUrlPolicy.resolveHttpUrl(baseUrl, line)
                        variantCount += 1
                        awaitingVariantUri = false
                    }
                }
            }
            require(!awaitingVariantUri && variantCount > 0) {
                "HLS master playlist has no valid variant URI."
            }
            return
        }

        var awaitingSegmentUri = false
        var segmentCount = 0
        lines.drop(1).forEach { line ->
            when {
                line.startsWith("#EXTINF:", true) -> {
                    require(!awaitingSegmentUri) { "HLS media segment is missing its URI." }
                    awaitingSegmentUri = true
                }
                line.startsWith("#EXT-X-KEY:", true) -> validateKey(baseUrl, line)
                line.startsWith("#EXT-X-MAP:", true) -> validateUriAttribute(baseUrl, line, required = true)
                line.startsWith("#EXT-X-GAP", true) ->
                    throw IllegalArgumentException("HLS segment gaps are not supported.")
                awaitingSegmentUri && !line.startsWith("#") -> {
                    HlsPlaylistUrlPolicy.resolveHttpUrl(baseUrl, line)
                    segmentCount += 1
                    awaitingSegmentUri = false
                }
            }
        }
        require(!awaitingSegmentUri && segmentCount > 0) {
            "HLS media playlist has no valid media segments."
        }
    }

    private fun validateUriAttribute(
        baseUrl: String,
        line: String,
        required: Boolean = false
    ) {
        val reference = URI_ATTRIBUTE.find(line)?.groupValues?.get(1)
        if (required) require(!reference.isNullOrBlank()) {
            "HLS media reference is missing its URI."
        }
        if (!reference.isNullOrBlank()) {
            HlsPlaylistUrlPolicy.resolveHttpUrl(baseUrl, reference)
        }
    }

    private fun validateKey(baseUrl: String, line: String) {
        val method = KEY_METHOD_ATTRIBUTE.find(line)?.groupValues?.get(1)
            ?.trim('"')
            ?.uppercase(Locale.ROOT)
            ?: throw IllegalArgumentException("HLS encryption key has no method.")
        when (method) {
            "NONE" -> Unit
            "AES-128" -> {
                val keyFormat = KEY_FORMAT_ATTRIBUTE.find(line)?.groupValues?.get(1) ?: "identity"
                require(keyFormat.equals("identity", true)) {
                    "HLS DRM key formats are not supported."
                }
                validateUriAttribute(baseUrl, line, required = true)
            }
            else -> throw IllegalArgumentException("HLS encryption method is not supported.")
        }
    }

    private val URI_ATTRIBUTE = Regex("""URI="([^"]+)"""")
    private val KEY_METHOD_ATTRIBUTE = Regex("""METHOD=([^,]+)""", RegexOption.IGNORE_CASE)
    private val KEY_FORMAT_ATTRIBUTE = Regex("""KEYFORMAT="([^"]+)"""", RegexOption.IGNORE_CASE)
}
