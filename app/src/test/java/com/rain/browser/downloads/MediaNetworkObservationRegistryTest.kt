package com.rain.browser.downloads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaNetworkObservationRegistryTest {
    @Test
    fun recordsOnlySafeGetRequests() {
        val registry = MediaNetworkObservationRegistry()
        val direct = "https://media.example/video.mp4"
        val hls = "https://media.example/master.m3u8"
        registry.observe(direct, "GET", false)
        registry.observe(hls, "GET", true)
        registry.observe(direct, "POST", false)
        assertEquals(hls, HlsPlaylistUrlPolicy.validateHttpUrl(hls))
        val page = "https://media.example/page.html"
        val extensionless = "https://cdn.example/stream?id=episode-1"
        registry.observe(page, "GET", true)
        registry.observe(extensionless, "GET", false)
        val signed = "https://media.example/video.mp4?token=private"
        registry.observe(signed, "GET", false)
        assertTrue(registry.containsExact(signed))
        assertTrue(registry.containsExact(direct))
        assertTrue(registry.containsExact(hls))
        assertTrue(registry.containsExact(page))
        assertTrue(registry.containsExact(extensionless))
        assertEquals(5, registry.snapshot().size)
    }

    @Test
    fun attributesOnlyAnExactActiveUrl() {
        val registry = MediaNetworkObservationRegistry()
        registry.observe("https://media.example/one/video.mp4", "GET", false)
        assertTrue(registry.containsExact("https://media.example/one/video.mp4"))
        assertFalse(registry.containsExact("https://media.example/two/video.mp4"))
    }

    @Test
    fun mediaCandidatesExcludeMainFrameNavigations() {
        val registry = MediaNetworkObservationRegistry()
        val media = "https://media.example/video.mp4"
        val navigation = "https://site.example/watch"
        registry.observe(media, "GET", false)
        registry.observe(navigation, "GET", true)

        assertEquals(setOf(media), registry.mediaCandidateUrls())
    }

    @Test
    fun expiresOldObservations() {
        var now = 1_000_000_000L
        val registry = MediaNetworkObservationRegistry(
            maximumAgeMillis = 1_000L,
            clockNanos = { now }
        )
        val url = "https://media.example/video.webm"
        registry.observe(url, "GET", false)
        assertTrue(registry.containsExact(url))
        now += 1_001_000_000L
        assertFalse(registry.containsExact(url))
        assertTrue(registry.snapshot().isEmpty())
    }


    @Test
    fun capturesOnlyRecentExactSubresourceAuthorizationHeader() {
        val registry = MediaNetworkObservationRegistry()
        val mediaUrl = "https://cdn.example/video.mp4?asset=1"
        registry.observe(
            mediaUrl,
            "GET",
            false,
            mapOf(
                "Authorization" to "Bearer observed-secret",
                "Cookie" to "session=must-not-be-retained",
                "X-Custom" to "ignored"
            )
        )

        assertEquals("Bearer observed-secret", registry.authorizationForExact(mediaUrl))
        assertEquals(null, registry.authorizationForExact("https://cdn.example/video.mp4?asset=2"))
        assertEquals(setOf(mediaUrl), registry.mediaCandidateUrls())
        assertFalse(registry.snapshot().any { it.authorizationHeader == "session=must-not-be-retained" })
    }

    @Test
    fun neverCapturesMainFrameOrUnsafeAuthorizationHeaders() {
        val registry = MediaNetworkObservationRegistry()
        val navigationUrl = "https://site.example/watch"
        val unsafeUrl = "https://cdn.example/video.mp4"
        registry.observe(
            navigationUrl,
            "GET",
            true,
            mapOf("Authorization" to "Bearer main-frame-secret")
        )
        registry.observe(
            unsafeUrl,
            "GET",
            false,
            mapOf("Authorization" to "Bearer unsafe\r\nInjected: yes")
        )

        assertEquals(null, registry.authorizationForExact(navigationUrl))
        assertEquals(null, registry.authorizationForExact(unsafeUrl))
    }

    @Test
    fun boundsStoredObservations() {
        val registry = MediaNetworkObservationRegistry(maximumEntries = 2)
        val first = "https://media.example/one.mp4"
        registry.observe(first, "GET", false)
        registry.observe("https://media.example/two.mp4", "GET", false)
        registry.observe("https://media.example/three.mp4", "GET", false)
        assertEquals(2, registry.snapshot().size)
        assertFalse(registry.containsExact(first))
    }
}
