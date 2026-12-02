package com.rain.browser.downloads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SafeMediaRequestHeadersTest {
    @Test
    fun reducesSameOriginRefererToHttpsOriginOnly() {
        assertEquals(
            mapOf("Referer" to "https://media.example/"),
            SafeMediaRequestHeaders.forPageAndMedia(
                "https://media.example/watch/episode?session=private",
                "https://media.example/video.mp4"
            )
        )
    }

    @Test
    fun rejectsCrossOriginAndHttpReferers() {
        assertTrue(SafeMediaRequestHeaders.forPageAndMedia(
            "https://page.example/watch", "https://cdn.example/video.mp4"
        ).isEmpty())
        assertTrue(SafeMediaRequestHeaders.forPageAndMedia(
            "http://media.example/watch", "http://media.example/video.mp4"
        ).isEmpty())
    }

    @Test
    fun stripsCookiesAuthorizationAndArbitraryHeaders() {
        assertEquals(
            mapOf("Referer" to "https://media.example/"),
            SafeMediaRequestHeaders.sanitize(
                mapOf(
                    "Referer" to "https://media.example/",
                    "Cookie" to "session=secret",
                    "Authorization" to "Bearer secret",
                    "X-Custom-Auth" to "secret"
                )
            )
        )
    }

    @Test
    fun rejectsRefererWithPathQueryCredentialsOrFragment() {
        listOf(
            "https://user:pass@media.example/",
            "https://media.example/watch?token=secret",
            "https://media.example/#fragment"
        ).forEach { referer ->
            assertTrue(SafeMediaRequestHeaders.sanitize(mapOf("Referer" to referer)).isEmpty())
        }
    }

    @Test
    fun stripsRefererAfterCrossOriginRedirect() {
        val headers = mapOf("Referer" to "https://media.example/")
        assertTrue(SafeMediaRequestHeaders.forTarget(
            headers, "https://cdn.example/video.mp4"
        ).isEmpty())
        assertEquals(headers, SafeMediaRequestHeaders.forTarget(
            headers, "https://media.example/video.mp4"
        ))
    }
}
