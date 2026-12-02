package com.rain.browser.downloads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaNetworkObservationRegistryTest {
    @Test
    fun recordsOnlySafeGetMediaRequests() {
        val registry = MediaNetworkObservationRegistry()
        val direct = "https://media.example/video.mp4"
        val hls = "https://media.example/master.m3u8"
        registry.observe(direct, "GET", false)
        registry.observe(hls, "GET", true)
        registry.observe(direct, "POST", false)
        registry.observe("https://media.example/page.html", "GET", true)
        registry.observe("https://media.example/video.mp4?token=private", "GET", false)
        assertTrue(registry.containsExact(direct))
        assertTrue(registry.containsExact(hls))
        assertEquals(2, registry.snapshot().size)
    }

    @Test
    fun attributesOnlyAnExactActiveUrl() {
        val registry = MediaNetworkObservationRegistry()
        registry.observe("https://media.example/one/video.mp4", "GET", false)
        assertTrue(registry.containsExact("https://media.example/one/video.mp4"))
        assertFalse(registry.containsExact("https://media.example/two/video.mp4"))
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
