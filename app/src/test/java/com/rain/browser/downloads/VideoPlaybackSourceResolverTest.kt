package com.rain.browser.downloads

import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VideoPlaybackSourceResolverTest {

    @Test
    fun rejectsUnsupportedOpaqueAndLocalSourcesWithoutHlsCandidate() {
        listOf(
            "data:video/mp4;base64,AAAA",
            "mediastream:123",
            "file:///sdcard/video.mp4",
            "content://com.example.provider/video"
        ).forEach { source ->
            assertThrows(IllegalArgumentException::class.java) {
                VideoPlaybackSourceResolver.resolve(source)
            }
        }
    }

    @Test
    fun rejectsBlankCurrentSourceEvenWhenUnrelatedMediaResourcesExist() {
        assertThrows(IllegalArgumentException::class.java) {
            VideoPlaybackSourceResolver.resolve(
                "",
                hlsCandidates = listOf("https://media.example/master.m3u8")
            )
        }
    }

    @Test
    fun rejectsBlobSourceWhenNoUnderlyingPlaylistWasObserved() {
        assertThrows(IllegalArgumentException::class.java) {
            VideoPlaybackSourceResolver.resolve("blob:https://media.example/opaque-id")
        }
    }

    @Test
    fun rejectsSinglePageWideBlobCandidateBecauseItIsNotAssociatedWithTheVideoElement() {
        assertThrows(IllegalArgumentException::class.java) {
            VideoPlaybackSourceResolver.resolve(
                "blob:https://media.example/opaque-id",
                hlsCandidates = listOf("https://media.example/master.m3u8")
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            VideoPlaybackSourceResolver.resolve(
                "blob:https://media.example/opaque-id",
                directCandidates = listOf("https://media.example/video.mp4")
            )
        }
    }

    @Test
    fun rejectsAmbiguousBlobSourcesInsteadOfSelectingAnUnrelatedStream() {
        assertThrows(IllegalArgumentException::class.java) {
            VideoPlaybackSourceResolver.resolve(
                "blob:https://media.example/opaque-id",
                listOf(
                    "https://media.example/one/master.m3u8",
                    "https://media.example/two/master.m3u8"
                )
            )
        }
    }

    @Test
    fun rejectsAmbiguousDirectMediaCandidatesInsteadOfChoosingAnUnrelatedResource() {
        assertThrows(IllegalArgumentException::class.java) {
            VideoPlaybackSourceResolver.resolve(
                "blob:https://media.example/opaque-id",
                directCandidates = listOf(
                    "https://media.example/one/video.mp4",
                    "https://media.example/two/video.webm"
                )
            )
        }
    }

    @Test
    fun ignoresNonDirectSegmentsAndRejectsPrivateNetworkCandidates() {
        assertThrows(IllegalArgumentException::class.java) {
            VideoPlaybackSourceResolver.resolve(
                "blob:https://media.example/opaque-id",
                directCandidates = listOf("https://media.example/segments/001.m4s")
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            VideoPlaybackSourceResolver.resolve(
                "blob:https://media.example/opaque-id",
                directCandidates = listOf("http://127.0.0.1/video.mp4")
            )
        }
    }

    @Test
    fun rejectsCredentialAndTokenizedHlsSourcesBeforeNetworkAccess() {
        assertThrows(IllegalArgumentException::class.java) {
            VideoPlaybackSourceResolver.resolve(
                "https://media.example/master.m3u8?access_token=private"
            )
        }
    }

    @Test
    fun rejectsBlobHlsCandidatePointingToLocalNetworkBeforeNetworkAccess() {
        assertThrows(IllegalArgumentException::class.java) {
            VideoPlaybackSourceResolver.resolve(
                "blob:https://media.example/opaque-id",
                listOf("http://127.0.0.1/private/master.m3u8")
            )
        }
    }
}
