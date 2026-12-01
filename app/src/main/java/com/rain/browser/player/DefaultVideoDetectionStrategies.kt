package com.rain.browser.player

import com.rain.browser.downloads.HlsPlaylistUrlPolicy
import com.rain.browser.downloads.VideoPlaybackFormat
import com.rain.browser.downloads.VideoPlaybackSourceResolver
import java.util.concurrent.Executor

/**
 * Safe Android/WebView adapters for the ordered pipeline.
 *
 * Strategies 3–4 and 6–8 deliberately fail closed until the project has a
 * deterministic source-attribution or approved security design for them.
 */
internal object DefaultVideoDetectionStrategies {

    fun create(validationExecutor: Executor): List<VideoDetectionPipeline.Strategy> =
        listOf(
            ResolverStrategy(
                method = VideoDetectionPipeline.Method.HTML5_VIDEO,
                validationExecutor = validationExecutor,
                acceptsSource = { source ->
                    (source.startsWith("http://", true) ||
                        source.startsWith("https://", true)) &&
                        !HlsPlaylistUrlPolicy.isCandidate(source)
                },
                acceptsFormat = { it != VideoPlaybackFormat.HLS }
            ),
            ResolverStrategy(
                method = VideoDetectionPipeline.Method.HLS_STREAMING,
                validationExecutor = validationExecutor,
                acceptsSource = HlsPlaylistUrlPolicy::isCandidate,
                acceptsFormat = { it == VideoPlaybackFormat.HLS }
            ),
            ImmediateStrategy(VideoDetectionPipeline.Method.NETWORK_VIDEO) {
                // Passive page-wide requests are not proof of active-video ownership.
                VideoDetectionPipeline.Result.NoMatch
            },
            ImmediateStrategy(VideoDetectionPipeline.Method.REQUEST_HEADERS) {
                // WebView cookies, Authorization and signed credentials are never forwarded.
                VideoDetectionPipeline.Result.Unsupported
            },
            ImmediateStrategy(VideoDetectionPipeline.Method.EXTERNAL_PLAYER) {
                // The coordinator supplies the last validated candidate to the consent UI.
                VideoDetectionPipeline.Result.UserActionRequired
            },
            ImmediateStrategy(VideoDetectionPipeline.Method.IFRAME_VIDEO) {
                // No safe frame-scoped bridge exists in the current origin policy.
                VideoDetectionPipeline.Result.Unsupported
            },
            ImmediateStrategy(VideoDetectionPipeline.Method.IN_APP_SCRIPT) {
                // No reviewed, origin-scoped RAIN-owned adapter is enabled.
                VideoDetectionPipeline.Result.Unsupported
            },
            ImmediateStrategy(VideoDetectionPipeline.Method.BLOB_MSE) {
                // Opaque Blob/MSE sources remain unsupported without exact source proof.
                VideoDetectionPipeline.Result.Unsupported
            }
        )

    private class ResolverStrategy(
        override val method: VideoDetectionPipeline.Method,
        private val validationExecutor: Executor,
        private val acceptsSource: (String) -> Boolean,
        private val acceptsFormat: (VideoPlaybackFormat) -> Boolean
    ) : VideoDetectionPipeline.Strategy {
        override fun attempt(
            session: VideoDetectionPipeline.Session,
            callback: (VideoDetectionPipeline.Result) -> Unit
        ): VideoDetectionPipeline.Cancellation {
            val cancelled = java.util.concurrent.atomic.AtomicBoolean(false)
            validationExecutor.execute {
                val result = runCatching {
                    val source = session.rawSource.trim()
                    if (source.isBlank() || !acceptsSource(source)) {
                        return@runCatching VideoDetectionPipeline.Result.NoMatch
                    }
                    val resolved = VideoPlaybackSourceResolver.resolve(source)
                    if (!acceptsFormat(resolved.format)) {
                        VideoDetectionPipeline.Result.NoMatch
                    } else {
                        VideoDetectionPipeline.Result.PlayableSource(
                            VideoDetectionPipeline.Candidate(
                                url = resolved.url,
                                mimeType = resolved.mimeType
                            )
                        )
                    }
                }.getOrElse {
                    // Resolver policy failures are terminal for this candidate; do not
                    // turn a rejected credentialed source into an external-app bypass.
                    VideoDetectionPipeline.Result.Unsupported
                }
                if (!cancelled.get()) callback(result)
            }
            return VideoDetectionPipeline.Cancellation { cancelled.set(true) }
        }
    }

    private class ImmediateStrategy(
        override val method: VideoDetectionPipeline.Method,
        private val result: () -> VideoDetectionPipeline.Result
    ) : VideoDetectionPipeline.Strategy {
        override fun attempt(
            session: VideoDetectionPipeline.Session,
            callback: (VideoDetectionPipeline.Result) -> Unit
        ): VideoDetectionPipeline.Cancellation {
            callback(result())
            return VideoDetectionPipeline.Cancellation { }
        }
    }
}
