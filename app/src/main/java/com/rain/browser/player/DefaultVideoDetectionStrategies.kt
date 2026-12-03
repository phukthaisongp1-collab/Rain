package com.rain.browser.player

import com.rain.browser.downloads.HlsPlaylistUrlPolicy
import com.rain.browser.downloads.MediaRequestCancellation
import com.rain.browser.downloads.MediaSourceSecurityException
import com.rain.browser.downloads.SafeMediaRequestHeaders
import com.rain.browser.downloads.VideoPlaybackFormat
import com.rain.browser.downloads.ResolvedVideoPlaybackSource
import com.rain.browser.downloads.VideoPlaybackSourceResolver
import com.rain.browser.downloads.VideoSourceValidator
import java.io.IOException
import java.net.URI
import java.util.concurrent.ExecutorService
import java.util.concurrent.Future
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

internal typealias SourceResolver = (
    String,
    Map<String, String>,
    MediaRequestCancellation,
    String?
) -> ResolvedVideoPlaybackSource

internal typealias ExternalSourceValidator = (String, MediaRequestCancellation) -> String

private fun observationBelongsToSession(
    session: VideoDetectionPipeline.Session,
    observation: VideoDetectionSourceProvider.Observation
): Boolean =
    observation.elementId.isNotBlank() &&
        observation.elementId == session.elementId &&
        observation.sourceRevision.isNotBlank() &&
        observation.sourceRevision == session.sourceRevision &&
        (session.rawSource.isBlank() || observation.elementSource == session.rawSource)

/** Safe, ordered adapters for the eight owner-approved detection methods. */
internal object DefaultVideoDetectionStrategies {

    fun create(
        validationExecutor: ExecutorService,
        sourceProvider: VideoDetectionSourceProvider,
        sourceResolver: SourceResolver = { source, headers, cancellation, mimeType ->
            VideoPlaybackSourceResolver.resolve(source, headers, cancellation, mimeType)
        },
        externalSourceValidator: ExternalSourceValidator = { source, cancellation ->
            VideoSourceValidator.validateExternalSourceUrl(source, cancellation)
        }
    ): List<VideoDetectionPipeline.Strategy> = listOf(
        ResolverStrategy(
            method = VideoDetectionPipeline.Method.HTML5_VIDEO,
            timeoutMs = HTML5_TIMEOUT_MS,
            validationExecutor = validationExecutor,
            source = { it.rawSource },
            elementSource = { it.rawSource },
            sourceProvider = sourceProvider,
            acceptsSource = { session, source ->
                (source.startsWith("http://", true) || source.startsWith("https://", true)) &&
                    !HlsPlaylistUrlPolicy.isCandidate(source, session.mimeType)
            },
            acceptsFormat = { it != VideoPlaybackFormat.HLS },
            sourceResolver = sourceResolver
        ),
        ResolverStrategy(
            method = VideoDetectionPipeline.Method.HLS_STREAMING,
            timeoutMs = HLS_TIMEOUT_MS,
            validationExecutor = validationExecutor,
            source = { it.rawSource },
            elementSource = { it.rawSource },
            sourceProvider = sourceProvider,
            acceptsSource = { session, source -> HlsPlaylistUrlPolicy.isCandidate(source, session.mimeType) },
            acceptsFormat = { it == VideoPlaybackFormat.HLS },
            sourceResolver = sourceResolver
        ),
        NetworkVideoStrategy(validationExecutor, sourceProvider, sourceResolver),
        RequestHeadersStrategy(validationExecutor, sourceProvider, sourceResolver),
        ExternalPlayerStrategy(
            validationExecutor = validationExecutor,
            sourceProvider = sourceProvider,
            sourceValidator = externalSourceValidator
        ),
        ObservedSourceStrategy(
            method = VideoDetectionPipeline.Method.IFRAME_VIDEO,
            query = VideoDetectionSourceProvider.Query.SAME_ORIGIN_IFRAME,
            timeoutMs = IFRAME_TIMEOUT_MS,
            validationExecutor = validationExecutor,
            sourceProvider = sourceProvider,
            allowedSourceKinds = setOf("same-origin-iframe"),
            sourceResolver = sourceResolver
        ),
        ObservedSourceStrategy(
            method = VideoDetectionPipeline.Method.IN_APP_SCRIPT,
            query = VideoDetectionSourceProvider.Query.PLAYER_ADAPTER,
            timeoutMs = SCRIPT_ADAPTER_TIMEOUT_MS,
            validationExecutor = validationExecutor,
            sourceProvider = sourceProvider,
            allowedSourceKinds = setOf("player-api"),
            allowedFrameworks = setOf("videojs", "jwplayer", "hlsjs", "shaka"),
            sourceResolver = sourceResolver
        ),
        ObservedSourceStrategy(
            method = VideoDetectionPipeline.Method.BLOB_MSE,
            query = VideoDetectionSourceProvider.Query.BLOB_SOURCE,
            timeoutMs = BLOB_MSE_TIMEOUT_MS,
            validationExecutor = validationExecutor,
            sourceProvider = sourceProvider,
            allowedSourceKinds = setOf("blob-fetch"),
            sourceResolver = sourceResolver
        )
    )

    private class ResolverStrategy(
        override val method: VideoDetectionPipeline.Method,
        override val timeoutMs: Long,
        private val validationExecutor: ExecutorService,
        private val source: (VideoDetectionPipeline.Session) -> String,
        private val elementSource: (VideoDetectionPipeline.Session) -> String,
        private val sourceProvider: VideoDetectionSourceProvider,
        private val acceptsSource: (VideoDetectionPipeline.Session, String) -> Boolean,
        private val acceptsFormat: (VideoPlaybackFormat) -> Boolean,
        private val sourceResolver: SourceResolver
    ) : VideoDetectionPipeline.Strategy {
        override fun attempt(
            session: VideoDetectionPipeline.Session,
            callback: (VideoDetectionPipeline.Result) -> Unit
        ): VideoDetectionPipeline.Cancellation {
            val rawSource = source(session).trim()
            if (rawSource.isBlank()) {
                return queryAndResolve(
                    session = session,
                    query = VideoDetectionSourceProvider.Query.ACTIVE_VIDEO,
                    validationExecutor = validationExecutor,
                    sourceProvider = sourceProvider,
                    sourceResolver = sourceResolver,
                    includeSafeHeaders = false,
                    callback = callback
                ) { observation ->
                    val observedSource = observation.sourceUrl.trim()
                    val observedMimeType = observation.mimeType.orEmpty().ifBlank { session.mimeType }
                    if (observedSource.isBlank() ||
                        !acceptsSource(session.copy(mimeType = observedMimeType), observedSource)
                    ) {
                        VideoDetectionPipeline.Result.NoMatch
                    } else {
                        null
                    }
                }
            }
            if (!acceptsSource(session, rawSource)) {
                callback(VideoDetectionPipeline.Result.NoMatch)
                return VideoDetectionPipeline.Cancellation { }
            }
            return resolveCandidate(
                validationExecutor = validationExecutor,
                source = rawSource,
                elementSource = elementSource(session).ifBlank { rawSource },
                requestHeaders = emptyMap(),
                sourceKind = if (method == VideoDetectionPipeline.Method.HLS_STREAMING) "hls" else "html5",
                elementId = session.elementId,
                elementRevision = session.sourceRevision,
                acceptsFormat = acceptsFormat,
                sourceResolver = sourceResolver,
                mimeType = session.mimeType,
                callback = callback
            )
        }
    }

    private class NetworkVideoStrategy(
        private val validationExecutor: ExecutorService,
        private val sourceProvider: VideoDetectionSourceProvider,
        private val sourceResolver: SourceResolver
    ) : VideoDetectionPipeline.Strategy {
        override val method = VideoDetectionPipeline.Method.NETWORK_VIDEO
        override val timeoutMs = NETWORK_TIMEOUT_MS

        override fun attempt(
            session: VideoDetectionPipeline.Session,
            callback: (VideoDetectionPipeline.Result) -> Unit
        ): VideoDetectionPipeline.Cancellation {
            return queryAndResolve(
                session = session,
                query = VideoDetectionSourceProvider.Query.ACTIVE_VIDEO,
                validationExecutor = validationExecutor,
                sourceProvider = sourceProvider,
                sourceResolver = sourceResolver,
                includeSafeHeaders = false,
                callback = callback
            ) { observation ->
                val source = observation.sourceUrl.trim()
                val observed = sourceProvider.observedNetworkCandidates(session)
                if (source.isBlank() || source !in observed) {
                    VideoDetectionPipeline.Result.NoMatch
                } else {
                    null
                }
            }
        }
    }

    private class RequestHeadersStrategy(
        private val validationExecutor: ExecutorService,
        private val sourceProvider: VideoDetectionSourceProvider,
        private val sourceResolver: SourceResolver
    ) : VideoDetectionPipeline.Strategy {
        override val method = VideoDetectionPipeline.Method.REQUEST_HEADERS
        override val timeoutMs = REQUEST_HEADERS_TIMEOUT_MS

        override fun attempt(
            session: VideoDetectionPipeline.Session,
            callback: (VideoDetectionPipeline.Result) -> Unit
        ): VideoDetectionPipeline.Cancellation {
            val source = session.rawSource.trim()
            if (source.isNotBlank()) {
                return resolveWithSafeReferer(session, source, source, callback)
            }
            return queryAndResolve(
                session = session,
                query = VideoDetectionSourceProvider.Query.ACTIVE_VIDEO,
                validationExecutor = validationExecutor,
                sourceProvider = sourceProvider,
                sourceResolver = sourceResolver,
                includeSafeHeaders = true,
                callback = callback
            ) { observation ->
                val sourceUrl = observation.sourceUrl.trim()
                when {
                    sourceUrl.isBlank() -> VideoDetectionPipeline.Result.NoMatch
                    SafeMediaRequestHeaders.forPageAndMedia(session.pageUrl, sourceUrl).isEmpty() ->
                        VideoDetectionPipeline.Result.Unsupported
                    else -> null
                }
            }
        }

        private fun resolveWithSafeReferer(
            session: VideoDetectionPipeline.Session,
            source: String,
            elementSource: String,
            callback: (VideoDetectionPipeline.Result) -> Unit
        ): VideoDetectionPipeline.Cancellation {
            val headers = SafeMediaRequestHeaders.forPageAndMedia(session.pageUrl, source)
            if (headers.isEmpty()) {
                callback(VideoDetectionPipeline.Result.Unsupported)
                return VideoDetectionPipeline.Cancellation { }
            }
            return resolveCandidate(
                validationExecutor = validationExecutor,
                source = source,
                elementSource = elementSource,
                requestHeaders = headers,
                sourceKind = "safe-origin-referer",
                elementId = session.elementId,
                elementRevision = session.sourceRevision,
                acceptsFormat = { true },
                sourceResolver = sourceResolver,
                mimeType = session.mimeType,
                callback = callback
            )
        }
    }

    private class ObservedSourceStrategy(
        override val method: VideoDetectionPipeline.Method,
        private val query: VideoDetectionSourceProvider.Query,
        override val timeoutMs: Long,
        private val validationExecutor: ExecutorService,
        private val sourceProvider: VideoDetectionSourceProvider,
        private val allowedSourceKinds: Set<String>,
        private val allowedFrameworks: Set<String> = emptySet(),
        private val sourceResolver: SourceResolver
    ) : VideoDetectionPipeline.Strategy {
        override fun attempt(
            session: VideoDetectionPipeline.Session,
            callback: (VideoDetectionPipeline.Result) -> Unit
        ): VideoDetectionPipeline.Cancellation {
            return queryAndResolve(
                session = session,
                query = query,
                validationExecutor = validationExecutor,
                sourceProvider = sourceProvider,
                sourceResolver = sourceResolver,
                includeSafeHeaders = false,
                callback = callback
            ) { observation ->
                when {
                    method == VideoDetectionPipeline.Method.IFRAME_VIDEO &&
                        observation.sourceKind == "cross-origin-blocked" ->
                        VideoDetectionPipeline.Result.Unsupported

                    observation.sourceKind !in allowedSourceKinds ->
                        if (method == VideoDetectionPipeline.Method.BLOB_MSE &&
                            observation.sourceKind in setOf("mse", "opaque-blob")
                        ) VideoDetectionPipeline.Result.Unsupported
                        else VideoDetectionPipeline.Result.NoMatch

                    allowedFrameworks.isNotEmpty() &&
                        observation.framework !in allowedFrameworks ->
                        VideoDetectionPipeline.Result.Unsupported

                    observation.sourceUrl.isBlank() ->
                        VideoDetectionPipeline.Result.Unsupported

                    else -> null
                }
            }.let { cancellation ->
                cancellation
            }
        }
    }

    /**
     * Offers the active video's exact public URL to an external player even when
     * its container or codec is outside Media3's supported native path.
     */
    private class ExternalPlayerStrategy(
        private val validationExecutor: ExecutorService,
        private val sourceProvider: VideoDetectionSourceProvider,
        private val sourceValidator: ExternalSourceValidator
    ) : VideoDetectionPipeline.Strategy {
        override val method = VideoDetectionPipeline.Method.EXTERNAL_PLAYER
        override val timeoutMs = EXTERNAL_PLAYER_TIMEOUT_MS

        override fun attempt(
            session: VideoDetectionPipeline.Session,
            callback: (VideoDetectionPipeline.Result) -> Unit
        ): VideoDetectionPipeline.Cancellation {
            val cancelled = AtomicBoolean(false)
            val resultDelivered = AtomicBoolean(false)
            val queryCancellation = AtomicReference<VideoDetectionPipeline.Cancellation?>(null)
            val validationFuture = AtomicReference<Future<*>?>(null)
            val requestCancellation = MediaRequestCancellation()

            fun validateExternalSource(
                rawSource: String,
                elementSource: String,
                mimeType: String?,
                elementId: String,
                sourceRevision: String
            ) {
                val source = rawSource.trim()
                if (source.isBlank()) {
                    if (resultDelivered.compareAndSet(false, true)) {
                        callback(VideoDetectionPipeline.Result.NoMatch)
                    }
                    return
                }
                if (!source.startsWith("http://", true) && !source.startsWith("https://", true)) {
                    if (resultDelivered.compareAndSet(false, true)) {
                        callback(VideoDetectionPipeline.Result.Unsupported)
                    }
                    return
                }
                if (HlsPlaylistUrlPolicy.isCandidate(source, mimeType)) {
                    if (resultDelivered.compareAndSet(false, true)) {
                        callback(VideoDetectionPipeline.Result.Unsupported)
                    }
                    return
                }
                val future = try {
                    validationExecutor.submit {
                        val result = runCatching {
                            val safeUrl = sourceValidator(source, requestCancellation)
                            VideoDetectionPipeline.Result.UserActionRequired(
                                VideoDetectionPipeline.Candidate(
                                    url = safeUrl,
                                    mimeType = mimeType?.takeIf { it.isNotBlank() },
                                    requestHeaders = emptyMap(),
                                    elementSource = elementSource.ifBlank { source },
                                    sourceKind = "external-only",
                                    elementId = elementId.ifBlank { session.elementId },
                                    elementRevision = sourceRevision.ifBlank { session.sourceRevision }
                                )
                            )
                        }.getOrElse { error ->
                            classifyFailure(source, error)
                        }
                        if (!cancelled.get() && resultDelivered.compareAndSet(false, true)) {
                            callback(result)
                        }
                    }
                } catch (error: RejectedExecutionException) {
                    if (resultDelivered.compareAndSet(false, true)) {
                        callback(VideoDetectionPipeline.Result.RetryableFailure("validation_executor_unavailable"))
                    }
                    return
                }
                validationFuture.set(future)
                if (cancelled.get()) future.cancel(true)
            }

            if (session.rawSource.isNotBlank()) {
                validateExternalSource(
                    rawSource = session.rawSource,
                    elementSource = session.rawSource,
                    mimeType = session.mimeType,
                    elementId = session.elementId,
                    sourceRevision = session.sourceRevision
                )
            } else {
                val queryHandle = runCatching {
                    sourceProvider.query(session, VideoDetectionSourceProvider.Query.ACTIVE_VIDEO) { observation ->
                        if (cancelled.get() || resultDelivered.get()) return@query
                        if (observation == null || !observationBelongsToSession(session, observation)) {
                            if (resultDelivered.compareAndSet(false, true)) {
                                callback(VideoDetectionPipeline.Result.NoMatch)
                            }
                        } else {
                            validateExternalSource(
                                rawSource = observation.sourceUrl,
                                elementSource = observation.elementSource,
                                mimeType = observation.mimeType ?: session.mimeType,
                                elementId = observation.elementId,
                                sourceRevision = observation.sourceRevision
                            )
                        }
                    }
                }.getOrElse {
                    if (resultDelivered.compareAndSet(false, true)) {
                        callback(VideoDetectionPipeline.Result.RetryableFailure("source_query_failed"))
                    }
                    VideoDetectionPipeline.Cancellation { }
                }
                queryCancellation.set(queryHandle)
                if (cancelled.get()) queryHandle.cancel()
            }

            return VideoDetectionPipeline.Cancellation {
                cancelled.set(true)
                queryCancellation.getAndSet(null)?.cancel()
                requestCancellation.cancel()
                validationFuture.getAndSet(null)?.cancel(true)
            }
        }
    }

    /**
     * Queries a read-only WebView bridge, then resolves only the exact returned
     * source. The validator never receives WebView cookies or authorization data.
     */
    private fun queryAndResolve(
        session: VideoDetectionPipeline.Session,
        query: VideoDetectionSourceProvider.Query,
        validationExecutor: ExecutorService,
        sourceProvider: VideoDetectionSourceProvider,
        sourceResolver: SourceResolver,
        includeSafeHeaders: Boolean,
        callback: (VideoDetectionPipeline.Result) -> Unit,
        precondition: (VideoDetectionSourceProvider.Observation) -> VideoDetectionPipeline.Result?
    ): VideoDetectionPipeline.Cancellation {
        val cancelled = AtomicBoolean(false)
        val queryResultDelivered = AtomicBoolean(false)
        val queryCancellation = AtomicReference<VideoDetectionPipeline.Cancellation?>(null)
        val resolverCancellation = AtomicReference<VideoDetectionPipeline.Cancellation?>(null)

        val queryHandle = runCatching {
            sourceProvider.query(session, query) { observation ->
            if (cancelled.get() || !queryResultDelivered.compareAndSet(false, true)) return@query
            if (observation == null) {
                callback(VideoDetectionPipeline.Result.NoMatch)
                return@query
            }
            val earlyResult = runCatching { precondition(observation) }
                .getOrElse { VideoDetectionPipeline.Result.Unsupported }
            if (earlyResult != null) {
                callback(earlyResult)
                return@query
            }
            if (!observationBelongsToSession(session, observation)) {
                callback(VideoDetectionPipeline.Result.NoMatch)
                return@query
            }
            val source = observation.sourceUrl.trim()
            val headers = SafeMediaRequestHeaders.forPageAndMedia(session.pageUrl, source)
            val resolved = resolveCandidate(
                validationExecutor = validationExecutor,
                source = source,
                elementSource = observation.elementSource.ifBlank { source },
                requestHeaders = if (includeSafeHeaders) headers else emptyMap(),
                sourceKind = observation.sourceKind,
                elementId = observation.elementId.ifBlank { session.elementId },
                elementRevision = observation.sourceRevision.ifBlank { session.sourceRevision },
                acceptsFormat = { true },
                sourceResolver = sourceResolver,
                mimeType = observation.mimeType.orEmpty().ifBlank { session.mimeType },
                callback = callback
            )
            resolverCancellation.set(resolved)
            if (cancelled.get()) resolved.cancel()
            }
        }.getOrElse {
            if (queryResultDelivered.compareAndSet(false, true)) {
                callback(VideoDetectionPipeline.Result.RetryableFailure("source_query_failed"))
            }
            VideoDetectionPipeline.Cancellation { }
        }
        queryCancellation.set(queryHandle)
        if (cancelled.get()) queryHandle.cancel()

        return VideoDetectionPipeline.Cancellation {
            cancelled.set(true)
            queryCancellation.getAndSet(null)?.cancel()
            resolverCancellation.getAndSet(null)?.cancel()
        }
    }

    private fun resolveCandidate(
        validationExecutor: ExecutorService,
        source: String,
        elementSource: String,
        requestHeaders: Map<String, String>,
        sourceKind: String?,
        elementId: String,
        elementRevision: String,
        acceptsFormat: (VideoPlaybackFormat) -> Boolean,
        sourceResolver: SourceResolver,
        mimeType: String?,
        callback: (VideoDetectionPipeline.Result) -> Unit
    ): VideoDetectionPipeline.Cancellation {
        val cancelled = AtomicBoolean(false)
        val requestCancellation = MediaRequestCancellation()
        val future: Future<*> = try {
            validationExecutor.submit {
                val result = runCatching {
                    if (isSecurityRejectedUrl(source)) {
                        return@runCatching VideoDetectionPipeline.Result.SecurityRejected(
                            VideoDetectionPipeline.sourceIdentity(source)
                        )
                    }
                    val resolved = sourceResolver(source, requestHeaders, requestCancellation, mimeType)
                    if (!acceptsFormat(resolved.format)) {
                        VideoDetectionPipeline.Result.NoMatch
                    } else {
                        VideoDetectionPipeline.Result.PlayableSource(
                            VideoDetectionPipeline.Candidate(
                                url = resolved.url,
                                mimeType = resolved.mimeType,
                                requestHeaders = SafeMediaRequestHeaders.sanitize(requestHeaders),
                                elementSource = elementSource,
                                sourceKind = sourceKind,
                                elementId = elementId,
                                elementRevision = elementRevision
                            )
                        )
                    }
                }.getOrElse { error ->
                    classifyFailure(source, error)
                }
                if (!cancelled.get()) callback(result)
            }
        } catch (error: RejectedExecutionException) {
            callback(VideoDetectionPipeline.Result.RetryableFailure("validation_executor_unavailable"))
            return VideoDetectionPipeline.Cancellation { }
        }
        return VideoDetectionPipeline.Cancellation {
            cancelled.set(true)
            requestCancellation.cancel()
            future.cancel(true)
        }
    }

    private fun classifyFailure(
        source: String,
        error: Throwable
    ): VideoDetectionPipeline.Result {
        if (errorChainContainsSecurityRejection(error) || isSecurityRejectedUrl(source)) {
            return VideoDetectionPipeline.Result.SecurityRejected(
                VideoDetectionPipeline.sourceIdentity(source)
            )
        }
        if (error is IOException || error.cause is IOException) {
            return VideoDetectionPipeline.Result.RetryableFailure("source_network_failure")
        }
        return VideoDetectionPipeline.Result.Unsupported
    }

    private fun errorChainContainsSecurityRejection(error: Throwable): Boolean {
        var current: Throwable? = error
        val visited = mutableSetOf<Throwable>()
        while (current != null && visited.add(current)) {
            if (current is MediaSourceSecurityException) return true
            current = current.cause
        }
        return false
    }

    private fun isSecurityRejectedUrl(source: String): Boolean {
        if (!source.startsWith("http://", true) && !source.startsWith("https://", true)) {
            return false
        }
        return runCatching { HlsPlaylistUrlPolicy.validateHttpUrl(source) }.isFailure
    }

    private const val HTML5_TIMEOUT_MS = 8_000L
    private const val HLS_TIMEOUT_MS = 12_000L
    private const val NETWORK_TIMEOUT_MS = 8_000L
    private const val REQUEST_HEADERS_TIMEOUT_MS = 8_000L
    private const val EXTERNAL_PLAYER_TIMEOUT_MS = 8_000L
    private const val IFRAME_TIMEOUT_MS = 8_000L
    private const val SCRIPT_ADAPTER_TIMEOUT_MS = 8_000L
    private const val BLOB_MSE_TIMEOUT_MS = 8_000L
}
