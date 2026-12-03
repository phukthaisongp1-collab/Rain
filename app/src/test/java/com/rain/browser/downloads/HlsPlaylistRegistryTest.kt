package com.rain.browser.downloads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HlsPlaylistRegistryTest {

    @Test
    fun recognizesExtensionlessHlsFromDeclaredMimeType() {
        val url = "https://media.example/live/stream"
        assertTrue(HlsPlaylistUrlPolicy.isCandidate(url, "application/vnd.apple.mpegurl"))
        assertTrue(HlsPlaylistUrlPolicy.isCandidate(url, "application/x-mpegURL; codecs=avc1"))
        assertTrue(!HlsPlaylistUrlPolicy.isCandidate(url, "video/mp4"))
    }

    @Test
    fun storesOnlySafePublicHlsCandidates() {
        val registry = HlsPlaylistRegistry()

        registry.add("https://media.example/master.m3u8")
        registry.add("https://media.example/master.m3u8?access_token=secret")
        registry.add("https://user:pass@media.example/master.m3u8")
        registry.add("http://localhost/master.m3u8")
        registry.add("http://127.0.0.1/master.m3u8")

        assertEquals(listOf("https://media.example/master.m3u8"), registry.snapshot())
    }

    @Test
    fun ignoresDuplicatesAndEnforcesEntryLimit() {
        val registry = HlsPlaylistRegistry(maximumEntries = 2)

        registry.add("https://media.example/one.m3u8")
        registry.add("https://media.example/one.m3u8")
        registry.add("https://media.example/two.m3u8")
        registry.add("https://media.example/three.m3u8")

        assertEquals(
            listOf(
                "https://media.example/one.m3u8",
                "https://media.example/two.m3u8"
            ),
            registry.snapshot()
        )
    }

    @Test
    fun clearRemovesAllRetainedPlaylistUrls() {
        val registry = HlsPlaylistRegistry()
        registry.add("https://media.example/master.m3u8")

        registry.clear()

        assertTrue(registry.snapshot().isEmpty())
    }
}
