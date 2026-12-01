package com.rain.browser.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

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
                        VideoDetectionPipeline.Method.EXTERNAL_PLAYER -> VideoDetectionPipeline.Result.UserActionRequired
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
                        VideoDetectionPipeline.Method.EXTERNAL_PLAYER -> VideoDetectionPipeline.Result.UserActionRequired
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

    private fun pipeline(
        onAttempt: (VideoDetectionPipeline.Method, (VideoDetectionPipeline.Result) -> Unit) -> Unit,
        onPlayable: (
            VideoDetectionPipeline.Session,
            VideoDetectionPipeline.Method,
            VideoDetectionPipeline.Candidate,
            (Boolean) -> Unit
        ) -> Unit = { _, _, _, complete -> complete(false) },
        onUserAction: (
            VideoDetectionPipeline.Session,
            VideoDetectionPipeline.Method,
            VideoDetectionPipeline.Candidate,
            (VideoDetectionPipeline.UserActionDecision) -> Unit
        ) -> Unit = { _, _, _, complete ->
            complete(VideoDetectionPipeline.UserActionDecision.CONTINUE_PIPELINE)
        },
        onExhausted: (VideoDetectionPipeline.Session) -> Unit = {}
    ): VideoDetectionPipeline {
        val strategies = VideoDetectionPipeline.Method.entries.map { method ->
            object : VideoDetectionPipeline.Strategy {
                override val method = method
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
            isSessionCurrent = { true },
            listener = object : VideoDetectionPipeline.Listener {
                override fun onPlayableSource(
                    session: VideoDetectionPipeline.Session,
                    method: VideoDetectionPipeline.Method,
                    candidate: VideoDetectionPipeline.Candidate,
                    complete: (Boolean) -> Unit
                ) = onPlayable(session, method, candidate, complete)

                override fun onUserActionRequired(
                    session: VideoDetectionPipeline.Session,
                    method: VideoDetectionPipeline.Method,
                    candidate: VideoDetectionPipeline.Candidate,
                    complete: (VideoDetectionPipeline.UserActionDecision) -> Unit
                ) = onUserAction(session, method, candidate, complete)

                override fun onExhausted(session: VideoDetectionPipeline.Session) = onExhausted(session)
            }
        )
    }
}
