package com.rain.browser.downloads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotEquals
import org.junit.Test

class MediaCandidateAggregatorTest {
    @Test
    fun classifiesDirectVideoAndAudioFromMimeOrExtension() {
        val aggregator = MediaCandidateAggregator()
        val video = aggregator.upsert(observation("https://cdn.example/movie.mp4", mimeType = "application/octet-stream"))
        val audio = aggregator.upsert(observation("https://cdn.example/track", mimeType = "audio/aac"))
        assertEquals(MediaCandidateAggregator.MediaKind.DIRECT_VIDEO, video?.mediaKind)
        assertEquals(MediaCandidateAggregator.MediaKind.DIRECT_AUDIO, audio?.mediaKind)
    }

    @Test
    fun onlyExistingMp4AndWebmDirectVideoFormatsAreMarkedDownloadable() {
        val aggregator = MediaCandidateAggregator()
        assertEquals(
            MediaCandidateAggregator.MediaKind.DIRECT_VIDEO,
            aggregator.upsert(observation("https://cdn.example/movie.mp4"))?.mediaKind
        )
        assertEquals(
            MediaCandidateAggregator.MediaKind.DIRECT_VIDEO,
            aggregator.upsert(observation("https://cdn.example/movie.webm"))?.mediaKind
        )
        assertEquals(
            MediaCandidateAggregator.MediaKind.UNSUPPORTED,
            aggregator.upsert(observation("https://cdn.example/movie.mkv"))?.mediaKind
        )
        assertEquals(
            MediaCandidateAggregator.MediaKind.UNSUPPORTED,
            aggregator.upsert(observation("https://cdn.example/movie.mov", mimeType = "video/quicktime"))?.mediaKind
        )
    }

    @Test
    fun newPageInSameTabInvalidatesPreviousPageCandidates() {
        val aggregator = MediaCandidateAggregator()
        val previous = aggregator.upsert(
            MediaCandidateAggregator.Observation(
                url = "https://cdn.example/old.mp4",
                tabId = "tab-1",
                pageUrl = "https://site.example/old",
                method = "manual"
            )
        )
        val current = aggregator.upsert(
            MediaCandidateAggregator.Observation(
                url = "https://cdn.example/new.mp4",
                tabId = "tab-1",
                pageUrl = "https://site.example/new",
                method = "manual"
            )
        )

        assertNotNull(previous)
        assertNotNull(current)
        assertNull(aggregator.find(previous!!.id))
        assertNotNull(aggregator.find(current!!.id))
        assertEquals(1, aggregator.snapshot("tab-1").size)
    }

    @Test
    fun classifiesHlsAndDashWithoutGuessingPlaylistType() {
        val aggregator = MediaCandidateAggregator()
        val hls = aggregator.upsert(observation("https://cdn.example/master.m3u8"))
        val dash = aggregator.upsert(observation("https://cdn.example/manifest.mpd"))
        assertEquals(MediaCandidateAggregator.MediaKind.HLS_UNKNOWN, hls?.mediaKind)
        assertEquals(MediaCandidateAggregator.MediaKind.DASH_MANIFEST, dash?.mediaKind)
    }

    @Test
    fun repeatedObservationUpdatesOneCandidateAndMergesDetectionMethods() {
        var now = 100L
        val aggregator = MediaCandidateAggregator { now }
        val first = aggregator.upsert(observation("https://cdn.example/video.mp4", method = "html5", title = "Video"))
        now = 200L
        val second = aggregator.upsert(observation("https://cdn.example/video.mp4", method = "network", title = "Updated"))
        assertEquals(first?.id, second?.id)
        assertEquals(1, aggregator.snapshot("tab-1").size)
        assertEquals("Updated", second?.title)
        assertEquals(100L, second?.observedAt)
        assertEquals(200L, second?.lastSeenAt)
        assertEquals(setOf("html5", "network"), second?.detectionMethods)
    }

    @Test
    fun signedQueryChangesFingerprintButIsNotShown() {
        val aggregator = MediaCandidateAggregator()
        val first = aggregator.upsert(observation("https://cdn.example/video.mp4?token=secret-one"))
        val second = aggregator.upsert(observation("https://cdn.example/video.mp4?token=secret-two"))
        assertNotEquals(first?.sourceFingerprint, second?.sourceFingerprint)
        assertNotNull(first)
        assertEquals(false, first!!.safeSourceLabel.contains("secret-one"))
        assertEquals(false, second!!.safeSourceLabel.contains("secret-two"))
    }

    @Test
    fun rejectsNonHttpUrlsCredentialsFragmentsAndMissingHosts() {
        val aggregator = MediaCandidateAggregator()
        assertNull(aggregator.upsert(observation("blob:https://site.example/id")))
        assertNull(aggregator.upsert(observation("https://user:pass@cdn.example/video.mp4")))
        assertNull(aggregator.upsert(observation("https://cdn.example/video.mp4#fragment")))
        assertNull(aggregator.upsert(observation("https:///video.mp4")))
    }

    @Test
    fun protectedAndUnsupportedCandidatesAreNotAvailable() {
        val aggregator = MediaCandidateAggregator()
        val protected = aggregator.upsert(observation("https://cdn.example/protected.mp4", protected = true))
        val unsupported = aggregator.upsert(observation("https://cdn.example/page.html"))
        assertEquals(MediaCandidateAggregator.CapabilityStatus.PROTECTED, protected?.capabilityStatus)
        assertEquals(MediaCandidateAggregator.CapabilityStatus.UNSUPPORTED, unsupported?.capabilityStatus)
    }

    @Test
    fun changedElementRevisionInvalidatesItsOlderCandidates() {
        val aggregator = MediaCandidateAggregator()
        val oldCandidate = aggregator.upsert(
            MediaCandidateAggregator.Observation(
                url = "https://cdn.example/old.mp4",
                tabId = "tab-1",
                pageUrl = "https://site.example/watch",
                method = "html5",
                elementId = "video-1",
                sourceRevision = "revision-1"
            )
        )
        val newCandidate = aggregator.upsert(
            MediaCandidateAggregator.Observation(
                url = "https://cdn.example/new.mp4",
                tabId = "tab-1",
                pageUrl = "https://site.example/watch",
                method = "html5",
                elementId = "video-1",
                sourceRevision = "revision-2"
            )
        )

        assertNotNull(oldCandidate)
        assertNotNull(newCandidate)
        assertNull(aggregator.find(oldCandidate!!.id))
        assertNotNull(aggregator.find(newCandidate!!.id))
        assertEquals(1, aggregator.snapshot("tab-1").size)
    }

    @Test
    fun multipleVariantsFromTheSameElementRevisionRemainAvailable() {
        val aggregator = MediaCandidateAggregator()
        listOf("low.mp4", "high.mp4").forEach { file ->
            aggregator.upsert(
                MediaCandidateAggregator.Observation(
                    url = "https://cdn.example/" + file,
                    tabId = "tab-1",
                    pageUrl = "https://site.example/watch",
                    method = "html5",
                    elementId = "video-1",
                    sourceRevision = "revision-1"
                )
            )
        }

        assertEquals(2, aggregator.snapshot("tab-1").size)
    }

    @Test
    fun candidatesAreScopedToTabAndCanBeRemoved() {
        val aggregator = MediaCandidateAggregator()
        aggregator.upsert(observation("https://cdn.example/a.mp4", tabId = "tab-1"))
        aggregator.upsert(observation("https://cdn.example/b.mp4", tabId = "tab-2"))
        assertEquals(1, aggregator.snapshot("tab-1").size)
        aggregator.removeTab("tab-1")
        assertEquals(0, aggregator.snapshot("tab-1").size)
        assertEquals(1, aggregator.snapshot("tab-2").size)
    }

    private fun observation(
        url: String,
        tabId: String = "tab-1",
        method: String = "manual",
        mimeType: String? = null,
        title: String? = null,
        protected: Boolean = false
    ) = MediaCandidateAggregator.Observation(
        url = url,
        tabId = tabId,
        pageUrl = "https://site.example/watch",
        method = method,
        mimeType = mimeType,
        title = title,
        protected = protected
    )
}
