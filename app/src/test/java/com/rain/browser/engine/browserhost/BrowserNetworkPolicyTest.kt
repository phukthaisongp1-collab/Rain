package com.rain.browser.engine.browserhost

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress

class BrowserNetworkPolicyTest {
    @Test
    fun acceptsHttpAndHttpsWithoutCredentials() {
        assertNull(BrowserNetworkPolicy.validateUrl("http://example.com".toHttpUrl()))
        assertNull(BrowserNetworkPolicy.validateUrl("https://example.com/path".toHttpUrl()))
    }

    @Test
    fun rejectsPrivateIpLiteralsBeforeAnyDnsLookup() {
        val blockedUrls = listOf(
            "http://127.0.0.1/",
            "http://10.0.0.5/",
            "http://192.168.1.1/",
            "http://[::1]/",
            "http://[fc00::1]/",
            "http://[fe80::1]/"
        )
        blockedUrls.forEach { value ->
            val result = BrowserNetworkPolicy.parseAndValidateUrl(value)
            assertTrue("$value must be rejected", result.isFailure)
            assertEquals(
                BrowserUrlError.LOCAL_HOST_FORBIDDEN,
                (result.exceptionOrNull() as PolicyException).policyError
            )
        }
        assertTrue(BrowserNetworkPolicy.parseAndValidateUrl("http://8.8.8.8/").isSuccess)
    }

    @Test
    fun rejectsEmbeddedCredentialsAndLocalHostnames() {
        assertEquals(
            BrowserUrlError.CREDENTIALS_FORBIDDEN,
            BrowserNetworkPolicy.validateUrl("https://user:secret@example.com".toHttpUrl())
        )
        assertEquals(
            BrowserUrlError.LOCAL_HOST_FORBIDDEN,
            BrowserNetworkPolicy.validateUrl("http://printer.local".toHttpUrl())
        )
        assertEquals(
            BrowserUrlError.LOCAL_HOST_FORBIDDEN,
            BrowserNetworkPolicy.validateUrl("http://service.internal".toHttpUrl())
        )
    }

    @Test
    fun enforcesSameOriginForRedirectsAndSubresources() {
        val document = "https://example.com/page".toHttpUrl()
        val sameOrigin = "https://example.com/image.png".toHttpUrl()
        val otherOrigin = "https://cdn.example.net/image.png".toHttpUrl()

        assertNull(BrowserNetworkPolicy.validateRedirect(document, sameOrigin))
        assertEquals(
            BrowserUrlError.CROSS_ORIGIN_RESOURCE,
            BrowserNetworkPolicy.validateRedirect(document, otherOrigin)
        )
        assertNull(
            BrowserNetworkPolicy.validateSubresource(
                document,
                sameOrigin,
                BrowserResourceKind.IMAGE
            )
        )
        assertEquals(
            BrowserUrlError.CROSS_ORIGIN_RESOURCE,
            BrowserNetworkPolicy.validateSubresource(
                document,
                otherOrigin,
                BrowserResourceKind.STYLESHEET
            )
        )
    }

    @Test
    fun blocksScriptAndUnknownResourceKindsInNonScriptedProfile() {
        val document = "https://example.com".toHttpUrl()
        val script = "https://example.com/app.js".toHttpUrl()
        assertEquals(
            BrowserUrlError.UNSUPPORTED_RESOURCE,
            BrowserNetworkPolicy.validateSubresource(
                document,
                script,
                BrowserResourceKind.SCRIPT
            )
        )
        assertEquals(
            BrowserUrlError.UNSUPPORTED_RESOURCE,
            BrowserNetworkPolicy.validateSubresource(
                document,
                script,
                BrowserResourceKind.OTHER
            )
        )
    }

    @Test
    fun rejectsPrivateReservedAndSpecialIpv4Addresses() {
        val blocked = listOf(
            "0.0.0.1",
            "10.0.0.1",
            "100.64.0.1",
            "127.0.0.1",
            "169.254.1.1",
            "172.16.0.1",
            "192.0.0.8",
            "192.0.2.1",
            "192.168.1.1",
            "198.18.0.1",
            "198.51.100.1",
            "203.0.113.1",
            "224.0.0.1",
            "240.0.0.1"
        )
        blocked.forEach { value ->
            assertFalse("$value must be blocked", BrowserNetworkPolicy.isPubliclyRoutable(ip(value)))
        }
        assertTrue(BrowserNetworkPolicy.isPubliclyRoutable(ip("8.8.8.8")))
        assertTrue(BrowserNetworkPolicy.isPubliclyRoutable(ip("1.1.1.1")))
    }

    @Test
    fun rejectsNonGlobalIpv6AndMappedPrivateIpv4() {
        val blocked = listOf(
            "::",
            "::1",
            "fc00::1",
            "fe80::1",
            "2001:db8::1",
            "2001:0::1",
            "2001:1::1",
            "2001:100::1",
            "2002::1",
            "::ffff:192.168.1.1"
        )
        blocked.forEach { value ->
            assertFalse("$value must be blocked", BrowserNetworkPolicy.isPubliclyRoutable(ip(value)))
        }
        assertTrue(
            BrowserNetworkPolicy.isPubliclyRoutable(ip("2001:4860:4860::8888"))
        )
    }

    @Test
    fun parseAndValidateUrlRejectsOversizedInput() {
        val result = BrowserNetworkPolicy.parseAndValidateUrl("https://example.com/" + "a".repeat(4_100))
        assertTrue(result.isFailure)
        assertEquals(
            BrowserUrlError.INVALID_URL,
            (result.exceptionOrNull() as PolicyException).policyError
        )
    }

    @Test
    fun rejectsOversizedRedirectTargets() {
        val document = "https://example.com/page".toHttpUrl()
        val oversizedTarget = ("https://example.com/" + "a".repeat(4_100)).toHttpUrl()

        assertEquals(
            BrowserUrlError.INVALID_URL,
            BrowserNetworkPolicy.validateRedirect(document, oversizedTarget)
        )
    }

    private fun ip(value: String): InetAddress = InetAddress.getByName(value)
}
