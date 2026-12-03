package com.rain.browser.downloads

import java.net.URI

enum class VideoPlaybackFormat {
    MP4,
    WEBM,
    MATROSKA,
    AVI,
    FLV,
    MPEG_TS,
    MPEG_PS,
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
    internal fun resolve(
        rawSource: String,
        requestHeaders: Map<String, String> = emptyMap(),
        cancellation: MediaRequestCancellation? = null,
        declaredMimeType: String? = null
    ): ResolvedVideoPlaybackSource {
        val source = rawSource.trim()
        if (source.isNotBlank() && HlsPlaylistUrlPolicy.isCandidate(source, declaredMimeType)) {
            return resolveHls(source, requestHeaders, cancellation)
        }

        if (source.startsWith("http://", true) || source.startsWith("https://", true)) {
            return resolveDirect(HlsPlaylistUrlPolicy.validateHttpUrl(source), requestHeaders, cancellation)
        }

        require(!source.startsWith("blob:", true)) {
            "Opaque Blob media cannot be safely associated with a complete public source."
        }
        throw IllegalArgumentException(
            "Video source is not a supported public HTTP(S) media URL."
        )
    }

    private fun resolveDirect(
        source: String,
        requestHeaders: Map<String, String>,
        cancellation: MediaRequestCancellation?
    ): ResolvedVideoPlaybackSource {
        val validated = VideoSourceValidator.validate(
            source,
            requestHeaders = requestHeaders,
            cancellation = cancellation
        )
        val format = when (validated.container) {
            VideoContainerValidator.Container.MP4 -> VideoPlaybackFormat.MP4
            VideoContainerValidator.Container.EBML -> {
                if (validated.mimeType == "video/webm") VideoPlaybackFormat.WEBM
                else VideoPlaybackFormat.MATROSKA
            }
            VideoContainerValidator.Container.AVI -> VideoPlaybackFormat.AVI
            VideoContainerValidator.Container.FLV -> VideoPlaybackFormat.FLV
            VideoContainerValidator.Container.MPEG_TS -> VideoPlaybackFormat.MPEG_TS
            VideoContainerValidator.Container.MPEG_PS -> VideoPlaybackFormat.MPEG_PS
            VideoContainerValidator.Container.UNKNOWN ->
                throw IllegalArgumentException("Video container is not supported.")
        }
        return ResolvedVideoPlaybackSource(
            url = validated.finalUrl,
            mimeType = validated.mimeType,
            format = format
        )
    }

    private fun resolveHls(
        source: String,
        requestHeaders: Map<String, String>,
        cancellation: MediaRequestCancellation?
    ): ResolvedVideoPlaybackSource {
        val fetched = HlsPlaylistFetcher.fetch(source, requestHeaders, cancellation)
        HlsPlaybackPlaylistValidator.validate(fetched.finalUrl, fetched.content)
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
