package com.rain.browser.engine.browserhost

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserSitePermissionControllerTest {
    @Test
    fun unknownPermissionRequiresPromptAndGrantIsOriginScoped() {
        val controller = BrowserSitePermissionController()
        val request = controller.request(
            tabId = "tab-1",
            documentGeneration = 1L,
            documentUrl = "https://example.com/page",
            capability = BrowserSiteCapability.CAMERA
        )
        assertEquals(BrowserSitePermissionOutcome.PROMPT_REQUIRED, request.outcome)
        val pending = request.request!!
        assertEquals("https://example.com:443", pending.origin)

        assertNotNull(controller.decide(pending.requestId, BrowserSitePermissionDecision.ALLOW))
        assertEquals(
            BrowserSitePermissionOutcome.ALLOWED,
            controller.request(
                "tab-2", 4L, "https://example.com/another-page", BrowserSiteCapability.CAMERA
            ).outcome
        )
        assertEquals(
            BrowserSitePermissionOutcome.PROMPT_REQUIRED,
            controller.request(
                "tab-2", 4L, "https://sub.example.com/", BrowserSiteCapability.CAMERA
            ).outcome
        )
    }

    @Test
    fun blockAndRevokeReturnPermissionToPromptState() {
        val controller = BrowserSitePermissionController()
        controller.setDecision(
            "https://example.com/path",
            BrowserSiteCapability.LOCATION,
            BrowserSitePermissionDecision.BLOCK
        )
        assertEquals(
            BrowserSitePermissionOutcome.BLOCKED,
            controller.request(
                "tab-1", 1L, "https://example.com/other", BrowserSiteCapability.LOCATION
            ).outcome
        )

        assertTrue(controller.revoke("https://example.com/", BrowserSiteCapability.LOCATION))
        assertEquals(
            BrowserSitePermissionOutcome.PROMPT_REQUIRED,
            controller.request(
                "tab-1", 2L, "https://example.com/", BrowserSiteCapability.LOCATION
            ).outcome
        )
    }

    @Test
    fun navigationAndTabCloseCancelPendingPermissionPrompts() {
        val controller = BrowserSitePermissionController()
        val request = controller.request(
            "tab-1", 7L, "https://example.com/", BrowserSiteCapability.MICROPHONE
        ).request!!

        controller.cancelStaleRequests("tab-1", activeGeneration = 8L)
        assertNull(controller.decide(request.requestId, BrowserSitePermissionDecision.ALLOW))

        val next = controller.request(
            "tab-1", 8L, "https://example.com/", BrowserSiteCapability.MICROPHONE
        ).request!!
        controller.cancelPendingForTab("tab-1")
        assertNull(controller.decide(next.requestId, BrowserSitePermissionDecision.BLOCK))
    }


    @Test
    fun repeatedRequestsSharePromptAndSavedDecisionInvalidatesPendingPrompt() {
        val controller = BrowserSitePermissionController()
        val first = controller.request(
            "tab-1", 3L, "https://example.com/", BrowserSiteCapability.NOTIFICATIONS
        ).request!!
        val duplicate = controller.request(
            "tab-1", 3L, "https://example.com/other", BrowserSiteCapability.NOTIFICATIONS
        ).request!!
        assertEquals(first.requestId, duplicate.requestId)
        assertEquals(1, controller.pending.value.size)

        controller.setDecision(
            "https://example.com/",
            BrowserSiteCapability.NOTIFICATIONS,
            BrowserSitePermissionDecision.BLOCK
        )
        assertTrue(controller.pending.value.isEmpty())
        assertNull(controller.decide(first.requestId, BrowserSitePermissionDecision.ALLOW))
    }

    @Test
    fun rejectsUnsafeOrigins() {
        val controller = BrowserSitePermissionController()
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            controller.setDecision(
                "http://127.0.0.1/",
                BrowserSiteCapability.LOCATION,
                BrowserSitePermissionDecision.ALLOW
            )
        }
    }
}
