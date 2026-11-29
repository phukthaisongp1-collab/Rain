package com.rain.browser.browser

import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WebMessageOriginPolicyTest {
    @Test
    fun listenerUsesSupportedWildcardRuleInsteadOfInvalidSchemeWildcard() {
        assertEquals(setOf("*"), WebMessageOriginPolicy.ALLOWED_ORIGIN_RULES)
        assertFalse("https://*" in WebMessageOriginPolicy.ALLOWED_ORIGIN_RULES)
        assertFalse("http://*" in WebMessageOriginPolicy.ALLOWED_ORIGIN_RULES)
    }

    @Test
    fun acceptsOnlyHttpsTopLevelOriginsWithAHost() {
        assertTrue(
            WebMessageOriginPolicy.isAllowed(
                Uri.parse("https://example.com"),
                isMainFrame = true
            )
        )
        assertTrue(
            WebMessageOriginPolicy.isAllowed(
                Uri.parse("https://sub.example.com:8443"),
                isMainFrame = true
            )
        )
    }

    @Test
    fun rejectsTheSavedPagesAssetOriginFromNativeBridge() {
        assertFalse(
            WebMessageOriginPolicy.isAllowed(
                Uri.parse("https://appassets.androidplatform.net"),
                isMainFrame = true
            )
        )
    }

    @Test
    fun rejectsHttpSubframesAndOpaqueOrigins() {
        assertFalse(
            WebMessageOriginPolicy.isAllowed(
                Uri.parse("http://example.com"),
                isMainFrame = true
            )
        )
        assertFalse(
            WebMessageOriginPolicy.isAllowed(
                Uri.parse("https://example.com"),
                isMainFrame = false
            )
        )
        assertFalse(
            WebMessageOriginPolicy.isAllowed(
                Uri.parse("null"),
                isMainFrame = true
            )
        )
    }
}
