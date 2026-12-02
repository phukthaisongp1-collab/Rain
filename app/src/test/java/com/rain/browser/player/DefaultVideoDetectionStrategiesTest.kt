package com.rain.browser.player

import com.rain.browser.downloads.HlsPlaylistUrlPolicy
import com.rain.browser.downloads.MediaRequestCancellation
import com.rain.browser.downloads.MediaSourceSecurityException
import com.rain.browser.downloads.ResolvedVideoPlaybackSource
import com.rain.browser.downloads.VideoPlaybackFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class DefaultVideoDetectionStrategiesTest {
    @Test
    fun methodOneRejectsCredentialBearingHtml5Source() {
        assertTrue(attempt(0, session(rawSource = "https://media.example/video.mp4?token=private"))
            is VideoDetectionPipeline.Result.SecurityRejected)
    }

    @Test
    fun methodOnePropagatesDnsOrRedirectSecurityRejectionFromTheResolver() {
        val result = attempt(
            0,
            session(rawSource = "https://media.example/video.mp4"),
            sourceResolver = { _, _, _, _ ->
                throw MediaSourceSecurityException("blocked private redirect")
            }
        )
        assertTrue(result is VideoDetectionPipeline.Result.SecurityRejected)
    }

    @Test
    fun methodTwoRejectsCredentialBearingHlsSource() {
        val source = "https://media.example/master.m3u8?token=private"
        assertTrue(HlsPlaylistUrlPolicy.isCandidate(source))
        assertTrue(runCatching { HlsPlaylistUrlPolicy.validateHttpUrl(source) }.isFailure)
        val result = attempt(1, session(rawSource = source))
        assertTrue("Method 2 returned $result", result is VideoDetectionPipeline.Result.SecurityRejected)
    }

    @Test
    fun methodThreeRequiresExactNetworkAttributionForMainAndIframeVideo() {
        val url = "https://media.example/video.mp4?token=private"
        val exact = attempt(2, session(), FakeProvider(setOf(url), observation(url, "html5")))
        val iframeExact = attempt(
            2,
            session(isIframe = true),
            FakeProvider(setOf(url), observation(url, "same-origin-iframe"))
        )
        val unrelated = attempt(
            2,
            session(),
            FakeProvider(setOf("https://media.example/other.mp4"), observation(url, "html5"))
        )
        assertTrue(exact is VideoDetectionPipeline.Result.SecurityRejected)
        assertTrue(iframeExact is VideoDetectionPipeline.Result.SecurityRejected)
        assertEquals(VideoDetectionPipeline.Result.NoMatch, unrelated)
    }

    @Test
    fun methodFourUsesOnlySameOriginSafeRefererIncludingSameOriginIframeSessions() {
        val sameOrigin = attempt(
            3,
            session(
                rawSource = "https://media.example/video.mp4?token=private",
                pageUrl = "https://media.example/watch?session=private"
            )
        )
        val crossOrigin = attempt(
            3,
            session(rawSource = "https://cdn.example/video.mp4", pageUrl = "https://media.example/watch")
        )
        val iframe = attempt(
            3,
            session(
                rawSource = "https://media.example/iframe.mp4",
                pageUrl = "https://media.example/embed/watch",
                isIframe = true
            )
        )
        val crossOriginIframe = attempt(
            3,
            session(
                rawSource = "https://cdn.example/iframe.mp4",
                pageUrl = "https://media.example/embed/watch",
                isIframe = true
            )
        )
        assertTrue(sameOrigin is VideoDetectionPipeline.Result.SecurityRejected)
        assertEquals(VideoDetectionPipeline.Result.Unsupported, crossOrigin)
        assertTrue(iframe is VideoDetectionPipeline.Result.PlayableSource)
        assertEquals(VideoDetectionPipeline.Result.Unsupported, crossOriginIframe)
    }

    @Test
    fun methodFourUsesOriginRootRefererForSameOriginIframeSource() {
        var capturedHeaders = emptyMap<String, String>()
        val result = attempt(
            3,
            session(
                rawSource = "https://media.example/iframe.mp4",
                pageUrl = "https://media.example/embed/watch?private=path",
                isIframe = true
            ),
            sourceResolver = { url, headers, _, _ ->
                capturedHeaders = headers
                ResolvedVideoPlaybackSource(url, "video/mp4", VideoPlaybackFormat.MP4)
            }
        )

        assertTrue(result is VideoDetectionPipeline.Result.PlayableSource)
        assertEquals(mapOf("Referer" to "https://media.example/"), capturedHeaders)
    }

    @Test
    fun methodFiveRequestsUserAction() {
        val result = attempt(
            4,
            session(rawSource = "https://media.example/unsupported-container"),
            externalSourceValidator = { source, _ -> source }
        )
        assertTrue(result is VideoDetectionPipeline.Result.UserActionRequired)
        assertEquals(
            "https://media.example/unsupported-container",
            (result as VideoDetectionPipeline.Result.UserActionRequired).candidate.url
        )
    }

    @Test
    fun methodFiveQueriesTheActiveVideoWhenFullscreenPayloadHasNoSource() {
        val source = "https://media.example/unsupported-container"
        val result = attempt(
            4,
            session(),
            FakeProvider(observation = observation(source, "html5", mimeType = "video/x-matroska")),
            externalSourceValidator = { source, _ -> source }
        )

        assertTrue(result is VideoDetectionPipeline.Result.UserActionRequired)
        val candidate = (result as VideoDetectionPipeline.Result.UserActionRequired).candidate
        assertEquals(source, candidate.url)
        assertEquals("video/x-matroska", candidate.mimeType)
        assertEquals("video-1", candidate.elementId)
    }

    @Test
    fun methodFiveDoesNotOfferHlsManifestToExternalAppsWithoutResourceGraphValidation() {
        val extensionBased = attempt(
            4,
            session(rawSource = "https://media.example/master.m3u8"),
            externalSourceValidator = { source, _ -> source }
        )
        val mimeBased = attempt(
            4,
            session(
                rawSource = "https://media.example/live/stream",
                mimeType = "application/vnd.apple.mpegurl"
            ),
            externalSourceValidator = { source, _ -> source }
        )

        assertEquals(VideoDetectionPipeline.Result.Unsupported, extensionBased)
        assertEquals(VideoDetectionPipeline.Result.Unsupported, mimeBased)
    }

    @Test
    fun methodFiveRejectsCredentialBearingExternalSourcesBeforeConsent() {
        val result = attempt(
            4,
            session(rawSource = "https://media.example/video.mp4?token=private"),
            externalSourceValidator = { _, _ -> throw MediaSourceSecurityException("blocked") }
        )
        assertTrue(result is VideoDetectionPipeline.Result.SecurityRejected)
    }

    @Test
    fun methodSixUsesSameOriginIframeAndReportsCrossOriginBoundary() {
        val url = "https://media.example/iframe-video.mp4?token=private"
        val found = attempt(
            5,
            session(isIframe = true),
            FakeProvider(observation = observation(url, "same-origin-iframe"))
        )
        val missing = attempt(5, session(isIframe = true), FakeProvider())
        val crossOrigin = attempt(
            5,
            session(),
            FakeProvider(
                observation = VideoDetectionSourceProvider.Observation(
                    sourceUrl = "",
                    elementSource = "",
                    sourceKind = "cross-origin-blocked"
                )
            )
        )
        assertTrue(found is VideoDetectionPipeline.Result.SecurityRejected)
        assertEquals(VideoDetectionPipeline.Result.NoMatch, missing)
        assertEquals(VideoDetectionPipeline.Result.Unsupported, crossOrigin)
    }

    @Test
    fun methodSixRejectsObservationFromAnotherVideoElement() {
        val source = "https://media.example/other-video.mp4"
        val result = attempt(
            5,
            session(isIframe = true),
            FakeProvider(observation = observation(source, "same-origin-iframe").copy(elementId = "video-2"))
        )

        assertEquals(VideoDetectionPipeline.Result.NoMatch, result)
    }

    @Test
    fun methodSevenRejectsAnObservationFromAnOlderSourceRevision() {
        val source = "https://media.example/adapter-video.mp4"
        val result = attempt(
            6,
            session(),
            FakeProvider(observation = observation(source, "player-api", "videojs").copy(sourceRevision = "2"))
        )

        assertEquals(VideoDetectionPipeline.Result.NoMatch, result)
    }

    @Test
    fun methodFiveDoesNotOfferAnExternalSourceOwnedByAnotherVideoElement() {
        var validatorCalled = false
        val result = attempt(
            4,
            session(),
            FakeProvider(observation = observation(
                "https://media.example/other-video.mkv",
                "html5",
                mimeType = "video/x-matroska"
            ).copy(elementId = "video-2")),
            externalSourceValidator = { source, _ ->
                validatorCalled = true
                source
            }
        )

        assertEquals(VideoDetectionPipeline.Result.NoMatch, result)
        assertTrue(!validatorCalled)
    }

    @Test
    fun methodSevenUsesOnlyReviewedVideoJsJwHlsJsOrShakaAdapters() {
        val url = "https://media.example/adapter-video.mp4?token=private"
        val supported = attempt(
            6,
            session(),
            FakeProvider(observation = observation(url, "player-api", "videojs"))
        )
        val unknown = attempt(
            6,
            session(),
            FakeProvider(observation = observation(url, "player-api", "unknown-player"))
        )
        assertTrue(supported is VideoDetectionPipeline.Result.SecurityRejected)
        assertEquals(VideoDetectionPipeline.Result.Unsupported, unknown)
    }

    @Test
    fun methodSevenUsesHlsMimeHintForExtensionlessHlsJsSource() {
        val source = "https://media.example/live/stream"
        val result = attempt(
            6,
            session(),
            FakeProvider(
                observation = observation(
                    source,
                    "player-api",
                    "hlsjs",
                    "application/vnd.apple.mpegurl"
                )
            )
        )

        assertTrue(result is VideoDetectionPipeline.Result.PlayableSource)
        assertEquals(
            "application/x-mpegURL",
            (result as VideoDetectionPipeline.Result.PlayableSource).candidate.mimeType
        )
    }

    @Test
    fun methodEightUsesExactBlobFetchMappingAndFailsClosedForMse() {
        val url = "https://media.example/blob-video.mp4?token=private"
        val blob = attempt(7, session(), FakeProvider(observation = observation(url, "blob-fetch")))
        val mse = attempt(
            7,
            session(),
            FakeProvider(
                observation = VideoDetectionSourceProvider.Observation(
                    sourceUrl = "",
                    elementSource = "blob:https://media.example/opaque",
                    sourceKind = "mse"
                )
            )
        )
        assertTrue(blob is VideoDetectionPipeline.Result.SecurityRejected)
        assertEquals(VideoDetectionPipeline.Result.Unsupported, mse)
    }

    @Test
    fun eachNativeStrategyCanReturnAResolvedPlayableCandidate() {
        val directUrl = "https://media.example/video.mp4"
        val hlsUrl = "https://media.example/master.m3u8"
        val refererPage = "https://media.example/watch?private=session"
        val cases = listOf(
            Triple(0, session(rawSource = directUrl), FakeProvider()),
            Triple(1, session(rawSource = hlsUrl), FakeProvider()),
            Triple(2, session(), FakeProvider(setOf(directUrl), observation(directUrl, "html5"))),
            Triple(3, session(rawSource = directUrl, pageUrl = refererPage), FakeProvider()),
            Triple(5, session(isIframe = true), FakeProvider(observation = observation(directUrl, "same-origin-iframe"))),
            Triple(6, session(), FakeProvider(observation = observation(hlsUrl, "player-api", "hlsjs"))),
            Triple(6, session(), FakeProvider(observation = observation(hlsUrl, "player-api", "shaka"))),
            Triple(7, session(), FakeProvider(observation = observation(directUrl, "blob-fetch")))
        )

        cases.forEach { (index, playbackSession, provider) ->
            val result = attempt(index, playbackSession, provider)
            assertTrue(
                "Method ${index + 1} did not produce a playable candidate: $result",
                result is VideoDetectionPipeline.Result.PlayableSource
            )
            val candidate = (result as VideoDetectionPipeline.Result.PlayableSource).candidate
            val expectedMime = if (index == 1 || index == 6) "application/x-mpegURL" else "video/mp4"
            assertEquals(expectedMime, candidate.mimeType)
        }
    }

    @Test
    fun iframeScriptAndBlobStrategiesNeverForwardPageHeaders() {
        val source = "https://media.example/video.mp4"
        val cases = listOf(
            Triple(2, session(), FakeProvider(setOf(source), observation(source, "html5"))),
            Triple(5, session(isIframe = true), FakeProvider(observation = observation(source, "same-origin-iframe"))),
            Triple(6, session(), FakeProvider(observation = observation(source, "player-api", "videojs"))),
            Triple(7, session(), FakeProvider(observation = observation(source, "blob-fetch")))
        )

        cases.forEach { (index, playbackSession, provider) ->
            var capturedHeaders: Map<String, String>? = null
            val result = attempt(
                index,
                playbackSession,
                provider,
                sourceResolver = { url, headers, _, _ ->
                    capturedHeaders = headers
                    ResolvedVideoPlaybackSource(url, "video/mp4", VideoPlaybackFormat.MP4)
                }
            )
            assertTrue("Method ${index + 1} did not resolve: $result",
                result is VideoDetectionPipeline.Result.PlayableSource)
            assertEquals(emptyMap<String, String>(), capturedHeaders)
        }
    }

    @Test
    fun html5AndHlsStrategiesQueryTheActiveVideoWhenFullscreenPayloadHasNoSource() {
        val directSource = "https://media.example/video.mp4"
        val hlsSource = "https://media.example/live/stream"
        val html5 = attempt(
            0,
            session(),
            FakeProvider(observation = observation(directSource, "html5", mimeType = "video/mp4"))
        )
        val hls = attempt(
            1,
            session(),
            FakeProvider(
                observation = observation(
                    hlsSource,
                    "html5",
                    mimeType = "application/vnd.apple.mpegurl"
                )
            )
        )

        assertTrue(html5 is VideoDetectionPipeline.Result.PlayableSource)
        assertEquals(
            "video/mp4",
            (html5 as VideoDetectionPipeline.Result.PlayableSource).candidate.mimeType
        )
        assertTrue(hls is VideoDetectionPipeline.Result.PlayableSource)
        assertEquals(
            "application/x-mpegURL",
            (hls as VideoDetectionPipeline.Result.PlayableSource).candidate.mimeType
        )
    }

    @Test
    fun methodTwoRecognizesExtensionlessHlsUsingTheDeclaredMimeType() {
        val source = "https://media.example/live/stream"
        val session = session(
            rawSource = source,
            mimeType = "application/vnd.apple.mpegurl"
        )

        val html5 = attempt(0, session)
        val hls = attempt(1, session)

        assertEquals(VideoDetectionPipeline.Result.NoMatch, html5)
        assertTrue(hls is VideoDetectionPipeline.Result.PlayableSource)
        assertEquals("application/x-mpegURL",
            (hls as VideoDetectionPipeline.Result.PlayableSource).candidate.mimeType)
    }

    @Test
    fun methodFourPassesOnlyTheOriginReducedRefererToTheResolver() {
        val source = "https://media.example/video.mp4"
        var capturedHeaders = emptyMap<String, String>()
        val result = attempt(
            3,
            session(rawSource = source, pageUrl = "https://media.example/watch/private?token=hidden"),
            FakeProvider(),
            sourceResolver = { url, headers, _, _ ->
                capturedHeaders = headers
                ResolvedVideoPlaybackSource(url, "video/mp4", VideoPlaybackFormat.MP4)
            }
        )

        assertTrue(result is VideoDetectionPipeline.Result.PlayableSource)
        assertEquals(mapOf("Referer" to "https://media.example/"), capturedHeaders)
    }

    @Test
    fun ignoresDuplicateWebViewObservationCallbacks() {
        val url = "https://media.example/iframe-video.mp4"
        val result = attempt(
            5,
            session(isIframe = true),
            DuplicateObservationProvider(observation(url, "same-origin-iframe"))
        )

        assertTrue(
            "Duplicate bridge callback replaced the first result: $result",
            result is VideoDetectionPipeline.Result.PlayableSource
        )
    }

    private fun attempt(
        methodIndex: Int,
        session: VideoDetectionPipeline.Session,
        provider: VideoDetectionSourceProvider = FakeProvider(),
        sourceResolver: (String, Map<String, String>, MediaRequestCancellation, String?) -> ResolvedVideoPlaybackSource =
            { url, _, _, mimeType ->
                val format = if (HlsPlaylistUrlPolicy.isCandidate(url, mimeType)) VideoPlaybackFormat.HLS
                    else VideoPlaybackFormat.MP4
                ResolvedVideoPlaybackSource(
                    url,
                    if (format == VideoPlaybackFormat.HLS) "application/x-mpegURL" else "video/mp4",
                    format
                )
            },
        externalSourceValidator: (String, MediaRequestCancellation) -> String = { source, _ -> source }
    ): VideoDetectionPipeline.Result {
        val executor = Executors.newSingleThreadExecutor()
        try {
            val strategy = DefaultVideoDetectionStrategies.create(
                executor,
                provider,
                sourceResolver,
                externalSourceValidator
            )[methodIndex]
            val completed = CountDownLatch(1)
            var result: VideoDetectionPipeline.Result? = null
            strategy.attempt(session) {
                result = it
                completed.countDown()
            }
            assertTrue("Strategy callback timed out", completed.await(2, TimeUnit.SECONDS))
            return result ?: throw AssertionError("Strategy returned no result.")
        } finally {
            executor.shutdownNow()
        }
    }

    private fun session(
        rawSource: String = "",
        pageUrl: String = "https://media.example/watch",
        isIframe: Boolean = false,
        mimeType: String = ""
    ) = VideoDetectionPipeline.Session(
        id = "strategy-test",
        generation = 1L,
        rawSource = rawSource,
        elementId = "video-1",
        pageUrl = pageUrl,
        sourceRevision = "1",
        isIframe = isIframe,
        mimeType = mimeType
    )

    private fun observation(
        source: String,
        kind: String,
        framework: String? = null,
        mimeType: String? = null
    ) = VideoDetectionSourceProvider.Observation(
            sourceUrl = source,
            elementSource = "blob:https://media.example/element",
            mimeType = mimeType,
            framework = framework,
            sourceKind = kind,
            elementId = "video-1",
            sourceRevision = "1"
        )

    private class DuplicateObservationProvider(
        private val value: VideoDetectionSourceProvider.Observation
    ) : VideoDetectionSourceProvider {
        override fun observedNetworkCandidates(session: VideoDetectionPipeline.Session): Set<String> =
            emptySet()

        override fun query(
            session: VideoDetectionPipeline.Session,
            query: VideoDetectionSourceProvider.Query,
            callback: (VideoDetectionSourceProvider.Observation?) -> Unit
        ): VideoDetectionPipeline.Cancellation {
            callback(value)
            callback(null)
            return VideoDetectionPipeline.Cancellation { }
        }
    }

    private class FakeProvider(
        private val networkCandidates: Set<String> = emptySet(),
        private val observation: VideoDetectionSourceProvider.Observation? = null
    ) : VideoDetectionSourceProvider {
        override fun observedNetworkCandidates(session: VideoDetectionPipeline.Session) = networkCandidates

        override fun query(
            session: VideoDetectionPipeline.Session,
            query: VideoDetectionSourceProvider.Query,
            callback: (VideoDetectionSourceProvider.Observation?) -> Unit
        ): VideoDetectionPipeline.Cancellation {
            callback(observation)
            return VideoDetectionPipeline.Cancellation { }
        }
    }
}
