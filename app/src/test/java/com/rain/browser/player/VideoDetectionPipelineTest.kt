package com.rain.browser.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.CopyOnWriteArrayList

class VideoDetectionPipelineTest {

    @Test
    fun executesAllStrategiesInApprovedOrderWhenEachFallsThrough() {
        val attempted = mutableListOf<VideoDetectionPipeline.Method>()
        val exhausted = mutableListOf<VideoDetectionPipeline.Session>()
        val pipeline = pipeline(
            onAttempt = { method, callback ->
                attempted += method
                callback(VideoDetectionPipeline.Result.Unsupported)
            },
            onExhausted = { exhausted += it }
        )

        val session = VideoDetectionPipeline.Session("tab-video-1", 1L)
        pipeline.start(session)

        assertEquals(VideoDetectionPipeline.Method.entries, attempted)
        assertEquals(listOf(session), exhausted)
    }

    @Test
    fun stopsImmediatelyAfterSharedPlayerConfirmsPlayback() {
        val attempted = mutableListOf<VideoDetectionPipeline.Method>()
        val started = mutableListOf<VideoDetectionPipeline.Method>()
        val exhausted = mutableListOf<VideoDetectionPipeline.Session>()
        val pipeline = pipeline(
            onAttempt = { method, callback ->
                attempted += method
                callback(
                    if (method == VideoDetectionPipeline.Method.HLS_STREAMING) {
                        VideoDetectionPipeline.Result.PlayableSource(
                            VideoDetectionPipeline.Candidate("https://media.example/video.m3u8")
                        )
                    } else {
                        VideoDetectionPipeline.Result.NoMatch
                    }
                )
            },
            onPlayable = { _, method, _, complete ->
                started += method
                complete(true)
            },
            onExhausted = { exhausted += it }
        )

        pipeline.start(VideoDetectionPipeline.Session("tab-video-2", 2L))

        assertEquals(
            listOf(
                VideoDetectionPipeline.Method.HTML5_VIDEO,
                VideoDetectionPipeline.Method.HLS_STREAMING
            ),
            attempted
        )
        assertEquals(listOf(VideoDetectionPipeline.Method.HLS_STREAMING), started)
        assertTrue(exhausted.isEmpty())
    }

    @Test
    fun failedNativeStartContinuesToNextStrategy() {
        val attempted = mutableListOf<VideoDetectionPipeline.Method>()
        val pipeline = pipeline(
            onAttempt = { method, callback ->
                attempted += method
                callback(
                    if (method == VideoDetectionPipeline.Method.HTML5_VIDEO) {
                        VideoDetectionPipeline.Result.PlayableSource(
                            VideoDetectionPipeline.Candidate("https://media.example/first.mp4")
                        )
                    } else {
                        VideoDetectionPipeline.Result.NoMatch
                    }
                )
            },
            onPlayable = { _, _, _, complete -> complete(false) }
        )

        pipeline.start(VideoDetectionPipeline.Session("tab-video-3", 3L))

        assertEquals(
            VideoDetectionPipeline.Method.entries,
            attempted
        )
    }

    @Test
    fun externalPlayerCanSuspendAndResumeAtNextStrategy() {
        val attempted = mutableListOf<VideoDetectionPipeline.Method>()
        lateinit var resumePipeline: VideoDetectionPipeline
        val pipeline = pipeline(
            onAttempt = { method, callback ->
                attempted += method
                callback(
                    when (method) {
                        VideoDetectionPipeline.Method.HTML5_VIDEO -> VideoDetectionPipeline.Result.PlayableSource(
                            VideoDetectionPipeline.Candidate("https://media.example/consented.mp4")
                        )
                        VideoDetectionPipeline.Method.EXTERNAL_PLAYER -> VideoDetectionPipeline.Result.UserActionRequired(
                            VideoDetectionPipeline.Candidate("https://media.example/external.mp4")
                        )
                        else -> VideoDetectionPipeline.Result.NoMatch
                    }
                )
            },
            onUserAction = { _, _, _, complete ->
                complete(VideoDetectionPipeline.UserActionDecision.SUSPEND_PIPELINE)
            }
        )
        resumePipeline = pipeline

        resumePipeline.start(VideoDetectionPipeline.Session("tab-video-4", 4L))
        assertEquals(
            VideoDetectionPipeline.Method.entries.take(5),
            attempted
        )

        resumePipeline.resume("tab-video-4")
        assertEquals(VideoDetectionPipeline.Method.entries, attempted)
    }

    @Test
    fun cancellingExternalPlayerPromptContinuesAtMethodSix() {
        val attempted = mutableListOf<VideoDetectionPipeline.Method>()
        val pipeline = pipeline(
            onAttempt = { method, callback ->
                attempted += method
                callback(
                    when (method) {
                        VideoDetectionPipeline.Method.HTML5_VIDEO -> VideoDetectionPipeline.Result.PlayableSource(
                            VideoDetectionPipeline.Candidate("https://media.example/consented.mp4")
                        )
                        VideoDetectionPipeline.Method.EXTERNAL_PLAYER -> VideoDetectionPipeline.Result.UserActionRequired(
                            VideoDetectionPipeline.Candidate("https://media.example/external.mp4")
                        )
                        else -> VideoDetectionPipeline.Result.NoMatch
                    }
                )
            },
            onUserAction = { _, _, _, complete ->
                complete(VideoDetectionPipeline.UserActionDecision.CONTINUE_PIPELINE)
            }
        )

        pipeline.start(VideoDetectionPipeline.Session("tab-video-6", 6L))

        assertEquals(VideoDetectionPipeline.Method.entries, attempted)
    }

    @Test
    fun ignoresLateCallbacksAfterSessionCancellation() {
        lateinit var lateCallback: (VideoDetectionPipeline.Result) -> Unit
        val attempted = mutableListOf<VideoDetectionPipeline.Method>()
        val pipeline = pipeline(
            onAttempt = { method, callback ->
                attempted += method
                if (method == VideoDetectionPipeline.Method.HTML5_VIDEO) {
                    lateCallback = callback
                } else {
                    callback(VideoDetectionPipeline.Result.NoMatch)
                }
            }
        )

        pipeline.start(VideoDetectionPipeline.Session("tab-video-5", 5L))
        pipeline.cancel("tab-video-5")
        lateCallback(VideoDetectionPipeline.Result.NoMatch)

        assertEquals(listOf(VideoDetectionPipeline.Method.HTML5_VIDEO), attempted)
    }

    @Test
    fun strategyTimeoutAdvancesToTheNextMethod() {
        val attempted = CopyOnWriteArrayList<VideoDetectionPipeline.Method>()
        val exhausted = CountDownLatch(1)
        val pipeline = pipeline(
            onAttempt = { method, callback ->
                attempted += method
                if (method != VideoDetectionPipeline.Method.HTML5_VIDEO) {
                    callback(VideoDetectionPipeline.Result.NoMatch)
                }
            },
            onExhausted = { exhausted.countDown() },
            firstStrategyTimeoutMs = 25L
        )

        pipeline.start(VideoDetectionPipeline.Session("timeout-session", 7L))

        assertTrue(exhausted.await(2, TimeUnit.SECONDS))
        assertEquals(VideoDetectionPipeline.Method.entries, attempted)
    }

    @Test
    fun playbackEvidenceTimeoutAdvancesWithoutStartingAnotherPlayer() {
        val attempted = CopyOnWriteArrayList<VideoDetectionPipeline.Method>()
        val exhausted = CountDownLatch(1)
        val pipeline = pipeline(
            onAttempt = { method, callback ->
                attempted += method
                callback(
                    if (method == VideoDetectionPipeline.Method.HTML5_VIDEO) {
                        VideoDetectionPipeline.Result.PlayableSource(
                            VideoDetectionPipeline.Candidate("https://media.example/slow.mp4")
                        )
                    } else {
                        VideoDetectionPipeline.Result.NoMatch
                    }
                )
            },
            onPlayable = { _, _, _, _ -> },
            onExhausted = { exhausted.countDown() },
            playbackHandoffTimeoutMs = 25L
        )

        pipeline.start(VideoDetectionPipeline.Session("handoff-timeout", 8L))

        assertTrue(exhausted.await(2, TimeUnit.SECONDS))
        assertEquals(VideoDetectionPipeline.Method.entries, attempted)
    }

    @Test
    fun securityRejectedSourceCannotBeRetriedByAnotherMethod() {
        val source = "https://media.example/rejected.mp4"
        val attempted = mutableListOf<VideoDetectionPipeline.Method>()
        var playableCallbacks = 0
        val exhausted = mutableListOf<VideoDetectionPipeline.Session>()
        val pipeline = pipeline(
            onAttempt = { method, callback ->
                attempted += method
                callback(
                    when (method) {
                        VideoDetectionPipeline.Method.HTML5_VIDEO ->
                            VideoDetectionPipeline.Result.SecurityRejected(
                                VideoDetectionPipeline.sourceIdentity(source)
                            )
                        VideoDetectionPipeline.Method.HLS_STREAMING ->
                            VideoDetectionPipeline.Result.PlayableSource(
                                VideoDetectionPipeline.Candidate(source)
                            )
                        else -> VideoDetectionPipeline.Result.NoMatch
                    }
                )
            },
            onPlayable = { _, _, _, complete ->
                playableCallbacks += 1
                complete(true)
            },
            onExhausted = { exhausted += it }
        )

        val session = VideoDetectionPipeline.Session("security-rejected", 9L)
        pipeline.start(session)

        assertEquals(0, playableCallbacks)
        assertEquals(VideoDetectionPipeline.Method.entries, attempted)
        assertEquals(listOf(session), exhausted)
    }

    @Test
    fun externalPlayerCannotReuseASourceRejectedByTheSecurityPolicy() {
        val source = "https://media.example/rejected.mp4"
        var userPrompts = 0
        val pipeline = pipeline(
            onAttempt = { method, callback ->
                callback(
                    when (method) {
                        VideoDetectionPipeline.Method.HTML5_VIDEO ->
                            VideoDetectionPipeline.Result.SecurityRejected(
                                VideoDetectionPipeline.sourceIdentity(source)
                            )
                        VideoDetectionPipeline.Method.EXTERNAL_PLAYER ->
                            VideoDetectionPipeline.Result.UserActionRequired(
                                VideoDetectionPipeline.Candidate(
                                    url = "https://cdn.example/final.mp4",
                                    elementSource = source
                                )
                            )
                        else -> VideoDetectionPipeline.Result.NoMatch
                    }
                )
            },
            onUserAction = { _, _, _, complete ->
                userPrompts += 1
                complete(VideoDetectionPipeline.UserActionDecision.CONTINUE_PIPELINE)
            }
        )

        pipeline.start(VideoDetectionPipeline.Session("external-security", 14L))

        assertEquals(0, userPrompts)
    }

    @Test
    fun differentMimeInterpretationCanRetryTheSameExactSource() {
        val source = "https://media.example/live/stream"
        val handoffs = mutableListOf<VideoDetectionPipeline.Method>()
        val pipeline = pipeline(
            onAttempt = { method, callback ->
                callback(
                    when (method) {
                        VideoDetectionPipeline.Method.HTML5_VIDEO ->
                            VideoDetectionPipeline.Result.PlayableSource(
                                VideoDetectionPipeline.Candidate(source, mimeType = "video/mp4")
                            )
                        VideoDetectionPipeline.Method.HLS_STREAMING ->
                            VideoDetectionPipeline.Result.PlayableSource(
                                VideoDetectionPipeline.Candidate(source, mimeType = "application/x-mpegURL")
                            )
                        else -> VideoDetectionPipeline.Result.NoMatch
                    }
                )
            },
            onPlayable = { _, method, _, complete ->
                handoffs += method
                complete(false)
            }
        )

        pipeline.start(VideoDetectionPipeline.Session("mime-variant", 15L))

        assertEquals(
            listOf(VideoDetectionPipeline.Method.HTML5_VIDEO, VideoDetectionPipeline.Method.HLS_STREAMING),
            handoffs
        )
    }

    @Test
    fun ignoresDuplicateResultFromOneStrategy() {
        val attempted = mutableListOf<VideoDetectionPipeline.Method>()
        var playableCallbacks = 0
        val pipeline = pipeline(
            onAttempt = { method, callback ->
                attempted += method
                if (method == VideoDetectionPipeline.Method.HTML5_VIDEO) {
                    callback(VideoDetectionPipeline.Result.NoMatch)
                    callback(
                        VideoDetectionPipeline.Result.PlayableSource(
                            VideoDetectionPipeline.Candidate("https://media.example/late.mp4")
                        )
                    )
                } else {
                    callback(VideoDetectionPipeline.Result.NoMatch)
                }
            },
            onPlayable = { _, _, _, complete ->
                playableCallbacks += 1
                complete(true)
            }
        )

        pipeline.start(VideoDetectionPipeline.Session("duplicate-callback", 10L))

        assertEquals(0, playableCallbacks)
        assertEquals(VideoDetectionPipeline.Method.entries, attempted)
    }

    @Test
    fun staleSessionDoesNotAdvanceAfterCallback() {
        var current = true
        val attempted = mutableListOf<VideoDetectionPipeline.Method>()
        val pipeline = pipeline(
            onAttempt = { method, callback ->
                attempted += method
                current = false
                callback(VideoDetectionPipeline.Result.NoMatch)
            },
            isSessionCurrent = { current }
        )

        pipeline.start(VideoDetectionPipeline.Session("stale-session", 11L))

        assertEquals(listOf(VideoDetectionPipeline.Method.HTML5_VIDEO), attempted)
    }

    @Test
    fun retryableFailureAdvancesToTheNextStrategy() {
        val attempted = mutableListOf<VideoDetectionPipeline.Method>()
        val pipeline = pipeline(
            onAttempt = { method, callback ->
                attempted += method
                callback(
                    if (method == VideoDetectionPipeline.Method.HTML5_VIDEO) {
                        VideoDetectionPipeline.Result.RetryableFailure("temporary_network_error")
                    } else {
                        VideoDetectionPipeline.Result.NoMatch
                    }
                )
            }
        )

        pipeline.start(VideoDetectionPipeline.Session("retryable-failure", 12L))

        assertEquals(VideoDetectionPipeline.Method.entries, attempted)
    }

    @Test
    fun duplicateCandidateIsSkippedButSafeRefererVariantCanRetry() {
        val attempted = mutableListOf<VideoDetectionPipeline.Method>()
        val handoffs = mutableListOf<VideoDetectionPipeline.Method>()
        val url = "https://media.example/video.mp4"
        val pipeline = pipeline(
            onAttempt = { method, callback ->
                attempted += method
                callback(
                    when (method) {
                        VideoDetectionPipeline.Method.HTML5_VIDEO,
                        VideoDetectionPipeline.Method.HLS_STREAMING ->
                            VideoDetectionPipeline.Result.PlayableSource(
                                VideoDetectionPipeline.Candidate(url)
                            )
                        VideoDetectionPipeline.Method.REQUEST_HEADERS ->
                            VideoDetectionPipeline.Result.PlayableSource(
                                VideoDetectionPipeline.Candidate(
                                    url,
                                    requestHeaders = mapOf("Referer" to "https://media.example/")
                                )
                            )
                        else -> VideoDetectionPipeline.Result.NoMatch
                    }
                )
            },
            onPlayable = { _, method, _, complete ->
                handoffs += method
                complete(false)
            }
        )

        pipeline.start(VideoDetectionPipeline.Session("candidate-dedupe", 13L))

        assertEquals(
            listOf(VideoDetectionPipeline.Method.HTML5_VIDEO, VideoDetectionPipeline.Method.REQUEST_HEADERS),
            handoffs
        )
        assertEquals(VideoDetectionPipeline.Method.entries, attempted)
    }

    @Test
    fun playbackHandoffTimeoutCancelsNativeStartupBeforeNextMethod() {
        val attempted = CopyOnWriteArrayList<VideoDetectionPipeline.Method>()
        val exhausted = CountDownLatch(1)
        val nativeStartupCancelled = java.util.concurrent.atomic.AtomicBoolean(false)
        val pipeline = pipeline(
            onAttempt = { method, callback ->
                attempted += method
                if (method == VideoDetectionPipeline.Method.HTML5_VIDEO) {
                    callback(
                        VideoDetectionPipeline.Result.PlayableSource(
                            VideoDetectionPipeline.Candidate("https://media.example/slow-start.mp4")
                        )
                    )
                } else {
                    assertTrue("Native startup must be cancelled before the next method", nativeStartupCancelled.get())
                    callback(VideoDetectionPipeline.Result.NoMatch)
                }
            },
            onPlayable = { _, _, _, _ -> },
            onPlayableCancellation = {
                VideoDetectionPipeline.Cancellation { nativeStartupCancelled.set(true) }
            },
            onExhausted = { exhausted.countDown() },
            playbackHandoffTimeoutMs = 25L
        )

        pipeline.start(VideoDetectionPipeline.Session("cancel-startup-on-timeout", 16L))

        assertTrue(exhausted.await(2, TimeUnit.SECONDS))
        assertTrue(nativeStartupCancelled.get())
        assertEquals(VideoDetectionPipeline.Method.entries, attempted)
    }

    @Test
    fun cancellingSessionCancelsPendingNativeStartupAndIgnoresLateCompletion() {
        val nativeStartupCancelled = java.util.concurrent.atomic.AtomicBoolean(false)
        val nativeCancellationCompleted = CountDownLatch(1)
        val handoffStarted = CountDownLatch(1)
        var lateCompletion: ((Boolean) -> Unit)? = null
        val attempted = CopyOnWriteArrayList<VideoDetectionPipeline.Method>()
        val pipeline = pipeline(
            onAttempt = { method, callback ->
                attempted += method
                callback(
                    VideoDetectionPipeline.Result.PlayableSource(
                        VideoDetectionPipeline.Candidate("https://media.example/pending.mp4")
                    )
                )
            },
            onPlayable = { _, _, _, complete ->
                lateCompletion = complete
                handoffStarted.countDown()
            },
            onPlayableCancellation = {
                VideoDetectionPipeline.Cancellation {
                    nativeStartupCancelled.set(true)
                    nativeCancellationCompleted.countDown()
                }
            }
        )
        val session = VideoDetectionPipeline.Session("cancel-pending-startup", 17L)

        pipeline.start(session)
        assertTrue("Native handoff should start before cancellation", handoffStarted.await(2, TimeUnit.SECONDS))
        pipeline.cancel(session.id)
        assertTrue(
            "Native cancellation handle should be invoked",
            nativeCancellationCompleted.await(2, TimeUnit.SECONDS)
        )
        lateCompletion?.invoke(true)

        assertTrue(nativeStartupCancelled.get())
        assertEquals(listOf(VideoDetectionPipeline.Method.HTML5_VIDEO), attempted)
    }

    @Test
    fun timeoutWaitsForNativeCancellationRegistrationBeforeNextMethod() {
        val attempted = CopyOnWriteArrayList<VideoDetectionPipeline.Method>()
        val handoffListenerStarted = CountDownLatch(1)
        val releaseHandoffRegistration = CountDownLatch(1)
        val secondMethodStarted = CountDownLatch(1)
        val exhausted = CountDownLatch(1)
        val nativeStartupCancelled = java.util.concurrent.atomic.AtomicBoolean(false)
        val pipeline = pipeline(
            onAttempt = { method, callback ->
                attempted += method
                if (method == VideoDetectionPipeline.Method.HTML5_VIDEO) {
                    callback(
                        VideoDetectionPipeline.Result.PlayableSource(
                            VideoDetectionPipeline.Candidate("https://media.example/late-registration.mp4")
                        )
                    )
                } else {
                    secondMethodStarted.countDown()
                    callback(VideoDetectionPipeline.Result.NoMatch)
                }
            },
            onPlayable = { _, _, _, _ ->
                handoffListenerStarted.countDown()
                assertTrue(
                    "Test must release handoff registration",
                    releaseHandoffRegistration.await(2, TimeUnit.SECONDS)
                )
            },
            onPlayableCancellation = {
                VideoDetectionPipeline.Cancellation { nativeStartupCancelled.set(true) }
            },
            onExhausted = { exhausted.countDown() },
            playbackHandoffTimeoutMs = 25L
        )

        val session = VideoDetectionPipeline.Session("wait-for-cancel-registration", 18L)
        val startThread = Thread { pipeline.start(session) }.apply {
            name = "video-pipeline-registration-test"
            isDaemon = true
            start()
        }

        assertTrue(handoffListenerStarted.await(2, TimeUnit.SECONDS))
        assertTrue(
            "The next strategy must not start before native cancellation is registered",
            !secondMethodStarted.await(100, TimeUnit.MILLISECONDS)
        )

        releaseHandoffRegistration.countDown()

        assertTrue(exhausted.await(2, TimeUnit.SECONDS))
        startThread.join(2_000)
        assertTrue("Pipeline start thread should finish after registration is released", !startThread.isAlive)
        assertTrue(nativeStartupCancelled.get())
        assertEquals(VideoDetectionPipeline.Method.entries, attempted)
    }

    @Test
    fun cleanupFailureStopsPipelineWithoutStartingNextMethod() {
        val attempted = CopyOnWriteArrayList<VideoDetectionPipeline.Method>()
        val cleanupFailureReported = CountDownLatch(1)
        val pipeline = pipeline(
            onAttempt = { method, callback ->
                attempted += method
                if (method == VideoDetectionPipeline.Method.HTML5_VIDEO) {
                    callback(
                        VideoDetectionPipeline.Result.PlayableSource(
                            VideoDetectionPipeline.Candidate("https://media.example/cleanup-failure.mp4")
                        )
                    )
                } else {
                    callback(VideoDetectionPipeline.Result.NoMatch)
                }
            },
            onPlayable = { _, _, _, _ -> },
            onPlayableCancellation = {
                VideoDetectionPipeline.Cancellation {
                    throw IllegalStateException("Simulated cleanup failure")
                }
            },
            diagnosticCallback = { _, _, _, _, reasonCode ->
                if (reasonCode == "cleanup_failed") cleanupFailureReported.countDown()
            },
            playbackHandoffTimeoutMs = 25L
        )

        pipeline.start(VideoDetectionPipeline.Session("cleanup-failure-stops-pipeline", 19L))

        assertTrue(cleanupFailureReported.await(2, TimeUnit.SECONDS))
        assertEquals(listOf(VideoDetectionPipeline.Method.HTML5_VIDEO), attempted)
    }

    @Test
    fun validatedDownloadCandidateIsReportedWithoutChangingPlaybackHandoff() {
        val reported = mutableListOf<VideoDetectionPipeline.Candidate>()
        var playbackHandoffs = 0
        val candidate = VideoDetectionPipeline.Candidate(
            url = "https://media.example/video.mp4",
            mimeType = "video/mp4",
            sourceKind = "html5"
        )
        val pipeline = pipeline(
            onAttempt = { method, callback ->
                callback(
                    if (method == VideoDetectionPipeline.Method.HTML5_VIDEO) {
                        VideoDetectionPipeline.Result.PlayableSource(candidate)
                    } else {
                        VideoDetectionPipeline.Result.NoMatch
                    }
                )
            },
            onPlayable = { _, _, _, complete ->
                playbackHandoffs += 1
                complete(true)
            },
            onDownloadCandidate = { _, _, found -> reported += found }
        )

        pipeline.start(VideoDetectionPipeline.Session("download-candidate", 20L))

        assertEquals(listOf(candidate), reported)
        assertEquals(1, playbackHandoffs)
    }

    private fun pipeline(
        onAttempt: (VideoDetectionPipeline.Method, (VideoDetectionPipeline.Result) -> Unit) -> Unit,
        onPlayable: (
            VideoDetectionPipeline.Session,
            VideoDetectionPipeline.Method,
            VideoDetectionPipeline.Candidate,
            (Boolean) -> Unit
        ) -> Unit = { _, _, _, complete -> complete(false) },
        onDownloadCandidate: (
            VideoDetectionPipeline.Session,
            VideoDetectionPipeline.Method,
            VideoDetectionPipeline.Candidate
        ) -> Unit = { _, _, _ -> },
        onUserAction: (
            VideoDetectionPipeline.Session,
            VideoDetectionPipeline.Method,
            VideoDetectionPipeline.Candidate,
            (VideoDetectionPipeline.UserActionDecision) -> Unit
        ) -> Unit = { _, _, _, complete ->
            complete(VideoDetectionPipeline.UserActionDecision.CONTINUE_PIPELINE)
        },
        onExhausted: (VideoDetectionPipeline.Session) -> Unit = {},
        isSessionCurrent: (VideoDetectionPipeline.Session) -> Boolean = { true },
        firstStrategyTimeoutMs: Long? = null,
        playbackHandoffTimeoutMs: Long = VideoDetectionPipeline.PLAYBACK_HANDOFF_TIMEOUT_MS,
        onPlayableCancellation: () -> VideoDetectionPipeline.Cancellation = {
            VideoDetectionPipeline.Cancellation { }
        },
        diagnosticCallback: (
            VideoDetectionPipeline.Session,
            VideoDetectionPipeline.Method,
            String,
            Long,
            String?
        ) -> Unit = { _, _, _, _, _ -> }
    ): VideoDetectionPipeline {
        val strategies = VideoDetectionPipeline.Method.entries.map { method ->
            object : VideoDetectionPipeline.Strategy {
                override val method = method
                override val timeoutMs: Long =
                    if (method == VideoDetectionPipeline.Method.HTML5_VIDEO && firstStrategyTimeoutMs != null) {
                        firstStrategyTimeoutMs
                    } else {
                        VideoDetectionPipeline.DEFAULT_STRATEGY_TIMEOUT_MS
                    }
                override fun attempt(
                    session: VideoDetectionPipeline.Session,
                    callback: (VideoDetectionPipeline.Result) -> Unit
                ): VideoDetectionPipeline.Cancellation {
                    onAttempt(method, callback)
                    return VideoDetectionPipeline.Cancellation { }
                }
            }
        }
        return VideoDetectionPipeline(
            strategies = strategies,
            isSessionCurrent = isSessionCurrent,
            listener = object : VideoDetectionPipeline.Listener {
                override fun onPlayableSource(
                    session: VideoDetectionPipeline.Session,
                    method: VideoDetectionPipeline.Method,
                    candidate: VideoDetectionPipeline.Candidate,
                    complete: (Boolean) -> Unit
                ): VideoDetectionPipeline.Cancellation {
                    onPlayable(session, method, candidate, complete)
                    return onPlayableCancellation()
                }

                override fun onDownloadCandidate(
                    session: VideoDetectionPipeline.Session,
                    method: VideoDetectionPipeline.Method,
                    candidate: VideoDetectionPipeline.Candidate
                ) = onDownloadCandidate(session, method, candidate)

                override fun onUserActionRequired(
                    session: VideoDetectionPipeline.Session,
                    method: VideoDetectionPipeline.Method,
                    candidate: VideoDetectionPipeline.Candidate,
                    complete: (VideoDetectionPipeline.UserActionDecision) -> Unit
                ) = onUserAction(session, method, candidate, complete)

                override fun onExhausted(session: VideoDetectionPipeline.Session) = onExhausted(session)

                override fun onDiagnostic(
                    session: VideoDetectionPipeline.Session,
                    method: VideoDetectionPipeline.Method,
                    outcome: String,
                    elapsedMs: Long,
                    reasonCode: String?
                ) = diagnosticCallback(session, method, outcome, elapsedMs, reasonCode)
            },
            playbackHandoffTimeoutMs = playbackHandoffTimeoutMs
        )
    }
}
