package com.rain.browser.modules.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserAddressResolverTest {
    @Test
    fun preservesHttpAndHttpsAddressesIncludingExplicitPorts() {
        assertEquals(
            "https://example.com/",
            BrowserAddressResolver.resolve("https://example.com", BrowserSearchProvider.GOOGLE)
        )
        assertEquals(
            "http://example.com:8080/path",
            BrowserAddressResolver.resolve("http://example.com:8080/path", BrowserSearchProvider.GOOGLE)
        )
        assertEquals(
            "https://example.com:8080/",
            BrowserAddressResolver.resolve("example.com:8080", BrowserSearchProvider.GOOGLE)
        )
    }

    @Test
    fun resolvesInternationalizedDomainsThroughHttpUrlCanonicalization() {
        val resolved = BrowserAddressResolver.resolve(
            "ตัวอย่าง.ไทย",
            BrowserSearchProvider.GOOGLE
        )
        assertTrue(resolved.startsWith("https://"))
        assertTrue(resolved.contains("xn--"))
    }

    @Test
    fun routesQueriesToTheSelectedSearchProvider() {
        val google = BrowserAddressResolver.resolve(
            "rain browser search",
            BrowserSearchProvider.GOOGLE
        )
        val duckDuckGo = BrowserAddressResolver.resolve(
            "rain browser search",
            BrowserSearchProvider.DUCKDUCKGO
        )
        assertTrue(google.startsWith("https://www.google.com/search?"))
        assertTrue(google.contains("q=rain%20browser%20search"))
        assertTrue(duckDuckGo.startsWith("https://duckduckgo.com/?"))
        assertTrue(duckDuckGo.contains("q=rain%20browser%20search"))
    }

    @Test
    fun rejectsUnsupportedSchemesAndEmptyInput() {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            BrowserAddressResolver.resolve("javascript:alert(1)", BrowserSearchProvider.GOOGLE)
        }
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            BrowserAddressResolver.resolve("   ", BrowserSearchProvider.GOOGLE)
        }
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            BrowserAddressResolver.resolve("ftp://example.com/file", BrowserSearchProvider.GOOGLE)
        }
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            BrowserAddressResolver.resolve("about:blank", BrowserSearchProvider.GOOGLE)
        }
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            BrowserAddressResolver.resolve("example.com:bad-port", BrowserSearchProvider.GOOGLE)
        }
    }
}
