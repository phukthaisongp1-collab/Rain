package com.rain.browser.downloads

import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class DashSegmentDownloaderTest {
    private val downloader = DashSegmentDownloader()

    @Test
    fun acceptsOnlyHttpUrlsWithoutUserInfoOrFragments() {
        assertEquals("https://media.example/manifest.mpd", downloader.validateUrl("https://media.example/manifest.mpd"))
        assertThrows(IllegalArgumentException::class.java) {
            downloader.validateUrl("file:///tmp/manifest.mpd")
        }
        assertThrows(IllegalArgumentException::class.java) {
            downloader.validateUrl("https://user:password@media.example/manifest.mpd")
        }
        assertThrows(IllegalArgumentException::class.java) {
            downloader.validateUrl("https://media.example/manifest.mpd#fragment")
        }
    }

    @Test
    fun rejectsLoopbackLiteralAddressesBeforeNetworkAccess() {
        assertThrows(IllegalArgumentException::class.java) {
            downloader.validateUrl("http://127.0.0.1/manifest.mpd")
        }
        assertThrows(IllegalArgumentException::class.java) {
            downloader.validateUrl("http://[::1]/manifest.mpd")
        }
    }

    @Test
    fun sameOriginRedirectRetainsOriginCredentialEligibility() {
        val target = downloader.resolveRedirectTarget(
            "https://media.example/path/manifest.mpd",
            "../segments/video.m4s"
        )

        assertEquals("https://media.example/segments/video.m4s", target.url)
        assertTrue(target.allowOriginCredentials)
    }

    @Test
    fun crossOriginRedirectDisablesOriginCredentialForwarding() {
        val target = downloader.resolveRedirectTarget(
            "https://media.example/manifest.mpd",
            "https://cdn.example/video.m4s"
        )

        assertEquals("https://cdn.example/video.m4s", target.url)
        assertFalse(target.allowOriginCredentials)
        val context = AuthorizedMediaRequestContext.create(
            pageUrl = "https://media.example/watch",
            mediaUrl = "https://media.example/manifest.mpd",
            candidateFingerprint = "dash-test",
            tabId = "dash-tab",
            cookieHeader = "session=must-not-leak",
            observedRequestUrl = "https://media.example/manifest.mpd",
            observedAuthorization = "Bearer must-not-leak",
            userConfirmed = true
        )
        val headers = context.headersFor(target.url, allowOriginBoundHeaders = target.allowOriginCredentials)
        assertFalse(headers.containsKey("Cookie"))
        assertFalse(headers.containsKey("Authorization"))
        assertFalse(headers.containsKey("Referer"))
    }

    @Test
    fun redirectRejectsHttpsDowngradeAndInvalidDestination() {
        assertThrows(IOException::class.java) {
            downloader.resolveRedirectTarget("https://media.example/manifest.mpd", "http://cdn.example/video.m4s")
        }
        assertThrows(IllegalArgumentException::class.java) {
            downloader.resolveRedirectTarget("https://media.example/manifest.mpd", "file:///tmp/video.m4s")
        }
    }

    @Test
    fun acceptsOnlyExactHttpPartialContentRange() {
        assertEquals(
            101L,
            downloader.validateByteRangeResponse(206, "bytes 100-200/1000", DashByteRange(100L, 200L))
        )
    }

    @Test
    fun rejectsIgnoredMalformedAndMismatchedByteRanges() {
        assertThrows(IllegalArgumentException::class.java) {
            downloader.validateByteRangeResponse(200, "bytes 100-200/1000", DashByteRange(100L, 200L))
        }
        assertThrows(IOException::class.java) {
            downloader.validateByteRangeResponse(206, "not-a-range", DashByteRange(100L, 200L))
        }
        assertThrows(IOException::class.java) {
            downloader.validateByteRangeResponse(206, "bytes 100-200/200", DashByteRange(100L, 200L))
        }
        assertThrows(IOException::class.java) {
            downloader.validateByteRangeResponse(
                206,
                "bytes 0-9223372036854775807/*",
                DashByteRange(0L, Long.MAX_VALUE)
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            downloader.validateByteRangeResponse(206, "bytes 99-200/1000", DashByteRange(100L, 200L))
        }
    }
}
