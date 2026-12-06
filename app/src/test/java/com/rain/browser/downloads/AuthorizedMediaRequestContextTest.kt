package com.rain.browser.downloads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthorizedMediaRequestContextTest {

    @Test
    fun sendsCredentialsOnlyToTheExactMediaOrigin() {
        val context = createContext()
        val headers = context.headersFor("https://media.example/video.mp4?sig=private")

        assertEquals("session=secret", headers["Cookie"])
        assertEquals("Bearer observed-secret", headers["Authorization"])
        assertEquals("RAIN Test Agent", headers["User-Agent"])
        assertEquals("https://media.example/", headers["Referer"])
    }

    @Test
    fun doesNotSendAuthorizationToAnotherPathOnTheSameOrigin() {
        val context = createContext()
        val headers = context.headersFor("https://media.example/other-video.mp4?sig=private")

        assertFalse(headers.containsKey("Authorization"))
        assertEquals("session=secret", headers["Cookie"])
    }

    @Test
    fun doesNotSendAuthorizationWithAnotherQueryOnTheSamePath() {
        val context = createContext()
        val headers = context.headersFor("https://media.example/video.mp4?sig=other")

        assertFalse(headers.containsKey("Authorization"))
        assertEquals("session=secret", headers["Cookie"])
    }

    @Test
    fun stripsCredentialsAndRefererOnCrossOriginRedirect() {
        val context = createContext()
        val headers = context.headersFor("https://cdn.example/video.mp4")

        assertEquals(mapOf("User-Agent" to "RAIN Test Agent"), headers)
        assertFalse(headers.containsKey("Cookie"))
        assertFalse(headers.containsKey("Authorization"))
        assertFalse(headers.containsKey("Referer"))
    }

    @Test
    fun doesNotAcceptAuthorizationObservedForAnotherOrigin() {
        val context = createContext(observedRequestUrl = "https://auth.example/video.mp4")
        val headers = context.headersFor("https://media.example/video.mp4")

        assertFalse(headers.containsKey("Authorization"))
        assertEquals("session=secret", headers["Cookie"])
    }

    @Test
    fun doesNotAcceptAuthorizationObservedForDifferentPathOnSameOrigin() {
        val context = createContext(observedRequestUrl = "https://media.example/other-video.mp4?sig=private")
        val headers = context.headersFor("https://media.example/video.mp4?sig=private")

        assertFalse(headers.containsKey("Authorization"))
        assertEquals("session=secret", headers["Cookie"])
    }

    @Test
    fun doesNotAcceptAuthorizationObservedForDifferentQueryOnSamePath() {
        val context = createContext(observedRequestUrl = "https://media.example/video.mp4?sig=old")
        val headers = context.headersFor("https://media.example/video.mp4?sig=private")

        assertFalse(headers.containsKey("Authorization"))
    }

    @Test
    fun rejectsContextWithoutExplicitUserConfirmation() {
        assertThrows(IllegalArgumentException::class.java) {
            createContext(userConfirmed = false)
        }
    }

    @Test
    fun expiresContextAndNeverPrintsCredentialValues() {
        val context = createContext(nowMillis = 100L, ttlMillis = 500L)
        assertTrue(context.headersFor("https://media.example/video.mp4", nowMillis = 600L).isEmpty())
        assertFalse(context.toString().contains("session=secret"))
        assertFalse(context.toString().contains("observed-secret"))
    }

    @Test
    fun rejectsUnsafeHeaderValuesAndInvalidOrigins() {
        val context = AuthorizedMediaRequestContext.create(
            pageUrl = "https://page.example/watch",
            mediaUrl = "https://media.example/video.mp4",
            candidateFingerprint = "fingerprint",
            tabId = "tab-1",
            cookieHeader = "session=secret\r\nX-Injected: yes",
            observedRequestUrl = "https://media.example/video.mp4",
            observedAuthorization = "Bearer secret\nInjected: yes",
            userAgent = "RAIN\r\nInjected: yes",
            nowMillis = 100L
        )
        val headers = context.headersFor("https://media.example/video.mp4", nowMillis = 101L)
        assertFalse(headers.containsKey("Cookie"))
        assertFalse(headers.containsKey("Authorization"))
        assertFalse(headers.containsKey("User-Agent"))
        assertTrue(context.headersFor("file:///etc/passwd", nowMillis = 101L).isEmpty())
    }

    private fun createContext(
        observedRequestUrl: String = "https://media.example/video.mp4?sig=private",
        userConfirmed: Boolean = true,
        nowMillis: Long = System.currentTimeMillis(),
        ttlMillis: Long = 60_000L
    ) = AuthorizedMediaRequestContext.create(
        pageUrl = "https://media.example/watch/episode",
        mediaUrl = "https://media.example/video.mp4?sig=private",
        candidateFingerprint = "fingerprint-1",
        tabId = "tab-1",
        cookieHeader = "session=secret",
        observedRequestUrl = observedRequestUrl,
        observedAuthorization = "Bearer observed-secret",
        userAgent = "RAIN Test Agent",
        userConfirmed = userConfirmed,
        nowMillis = nowMillis,
        ttlMillis = ttlMillis
    )
}
