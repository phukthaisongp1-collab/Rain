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

    private fun resolveHls(source: String): ResolvedVideoPlaybackSource {
        val fetched = HlsPlaylistFetcher.fetch(source)
        val parsed = HlsPlaylistParser.parse(fetched.finalUrl, fetched.content)
        when (parsed) {
            is HlsParsedPlaylist.Master -> require(parsed.variants.isNotEmpty()) {
                "HLS master playlist does not contain a supported variant."
            }
            is HlsParsedPlaylist.Media -> require(parsed.endList && parsed.segments.isNotEmpty()) {
                "RAIN supports HLS VOD playlists only."
            }
        }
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
}
