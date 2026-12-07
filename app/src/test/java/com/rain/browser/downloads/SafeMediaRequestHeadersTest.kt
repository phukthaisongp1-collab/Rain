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
    fun sanitizesAuthorizedHlsHeadersAndRejectsHeaderInjection() {
        val sanitized = HlsAuthorizedRequestHeaders.sanitize(
            mapOf(
                "User-Agent" to "RAIN Test Agent",
                "Cookie" to "session=authorized",
                "Authorization" to "Bearer authorized",
                "Referer" to "https://media.example/",
                "X-Api-Key" to "must-not-pass",
                "X-Injected" to "safe\\r\\nAuthorization: Bearer forged"
            )
        )

        assertEquals("RAIN Test Agent", sanitized["User-Agent"])
        assertEquals("session=authorized", sanitized["Cookie"])
        assertEquals("Bearer authorized", sanitized["Authorization"])
        assertEquals("https://media.example/", sanitized["Referer"])
        assertTrue(sanitized.keys.none { it.equals("X-Api-Key", true) || it.equals("X-Injected", true) })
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

    @Test
    fun bindsAuthorizedHlsCredentialsToTheOriginalRequestOrigin() {
        val headers = mapOf(
            "User-Agent" to "RAIN Test Agent",
            "Cookie" to "session=private",
            "Authorization" to "Bearer private",
            "Referer" to "https://media.example/"
        )

        assertEquals(
            headers,
            HlsAuthorizedRequestHeaders.forTarget(
                headers,
                "https://media.example/master.m3u8",
                "https://media.example/segments/1.ts"
            )
        )
        assertEquals(
            mapOf("User-Agent" to "RAIN Test Agent"),
            HlsAuthorizedRequestHeaders.forTarget(
                headers,
                "https://media.example/master.m3u8",
                "https://cdn.example/segments/1.ts"
            )
        )
        assertEquals(
            mapOf("User-Agent" to "RAIN Test Agent"),
            HlsAuthorizedRequestHeaders.forTarget(
                headers,
                "https://media.example:443/master.m3u8",
                "https://media.example:8443/segments/1.ts"
            )
        )
    }
}
