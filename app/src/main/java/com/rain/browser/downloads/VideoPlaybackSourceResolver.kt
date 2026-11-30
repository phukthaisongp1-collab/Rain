package com.rain.browser.downloads

import java.net.URI
import java.util.Locale

enum class VideoPlaybackFormat {
    MP4,
    WEBM,
    HLS
}

data class ResolvedVideoPlaybackSource(
    val url: String,
    val mimeType: String,
    val format: VideoPlaybackFormat
)

/**
 * Resolves only public, credential-free media sources that RAIN can hand to
 * its native player. This is playback capability validation, not permission
 * to download the source.
 */
object VideoPlaybackSourceResolver {
    fun resolve(
        rawSource: String,
        hlsCandidates: List<String> = emptyList()
    ): ResolvedVideoPlaybackSource {
        val source = rawSource.trim()
        if (source.isNotBlank() && HlsPlaylistUrlPolicy.isCandidate(source)) {
            return resolveHls(source)
        }

        if (source.startsWith("http://", true) || source.startsWith("https://", true)) {
            return resolveDirect(source)
        }

        val isOpaqueMediaUrl = source.startsWith("blob:", true)
        require(source.isBlank() || isOpaqueMediaUrl) {
            "Video source is not a supported public HTTP(S) media URL."
        }
        val candidates = hlsCandidates.distinct()
        require(candidates.size == 1) {
            if (candidates.isEmpty()) {
                "RAIN could not resolve a public media source for this video."
            } else {
                "More than one HLS source was observed; RAIN cannot safely identify which one belongs to this video."
            }
        }
        return resolveHls(candidates.single())
    }

    private fun resolveDirect(source: String): ResolvedVideoPlaybackSource {
        val validated = VideoSourceValidator.validate(source)
        val format = when (validated.mimeType.lowercase(Locale.ROOT)) {
            "video/mp4" -> VideoPlaybackFormat.MP4
            "video/webm" -> VideoPlaybackFormat.WEBM
            else -> throw IllegalArgumentException("Only public MP4 and WebM sources are supported.")
        }
        return ResolvedVideoPlaybackSource(
            url = validated.finalUrl,
            mimeType = validated.mimeType,
            format = format
        )
    }

    private fun validateHlsPlaybackPlaylist(baseUrl: String, content: String) {
        val lines = content.removePrefix("\\uFEFF")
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
                    line.startsWith("#EXT-X-STREAM-INF:", true) -> awaitingVariantUri = true
                    line.startsWith("#EXT-X-MEDIA:", true) ||
                        line.startsWith("#EXT-X-I-FRAME-STREAM-INF:", true) -> {
                        validateUriAttribute(baseUrl, line)
                    }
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
                line.startsWith("#EXTINF:", true) -> awaitingSegmentUri = true
                line.startsWith("#EXT-X-KEY:", true) -> validateKey(baseUrl, line)
                line.startsWith("#EXT-X-MAP:", true) -> validateUriAttribute(baseUrl, line)
                line.startsWith("#EXT-X-DEFINE:", true) ->
                    throw IllegalArgumentException("HLS variable substitution is not supported.")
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

    private fun validateUriAttribute(baseUrl: String, line: String) {
        val reference = URI_ATTRIBUTE.find(line)?.groupValues?.get(1)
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
                validateUriAttribute(baseUrl, line)
            }
            else -> throw IllegalArgumentException("HLS encryption method is not supported.")
        }
    }

    private fun resolveHls(source: String): ResolvedVideoPlaybackSource {
        val fetched = HlsPlaylistFetcher.fetch(source)
        validateHlsPlaybackPlaylist(fetched.finalUrl, fetched.content)
        val uri = URI(fetched.finalUrl)
        require(uri.scheme.equals("https", true) || uri.scheme.equals("http", true)) {
            "HLS source must use HTTP(S)."
        }
        return ResolvedVideoPlaybackSource(
            url = fetched.finalUrl,
            mimeType = "application/x-mpegURL",
            format = VideoPlaybackFormat.HLS
        )
    }

    private val URI_ATTRIBUTE = Regex("""URI="([^"]+)"""")
    private val KEY_METHOD_ATTRIBUTE = Regex("""METHOD=([^,]+)""", RegexOption.IGNORE_CASE)
    private val KEY_FORMAT_ATTRIBUTE = Regex("""KEYFORMAT="([^"]+)"""", RegexOption.IGNORE_CASE)
}
