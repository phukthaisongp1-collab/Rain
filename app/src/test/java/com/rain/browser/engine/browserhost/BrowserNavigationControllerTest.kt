package com.rain.browser.engine.browserhost

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserNavigationControllerTest {
    @Test
    fun commitsNavigationAndMaintainsBackForwardHistory() {
        val controller = BrowserNavigationController()
        controller.createTab("tab-1")

        val first = controller.beginNavigation("tab-1", "https://example.com/one")
        assertTrue(controller.commit("tab-1", first.documentGeneration, "https://example.com/one"))

        val second = controller.beginNavigation("tab-1", "https://example.com/two")
        assertTrue(controller.commit("tab-1", second.documentGeneration, "https://example.com/two"))
        assertEquals(2, controller.get("tab-1")?.history?.size)
        assertTrue(controller.get("tab-1")!!.canGoBack)

        val back = controller.beginBack("tab-1")!!
        assertEquals("https://example.com/one", back.url)
        assertTrue(controller.commit("tab-1", back.documentGeneration, back.url))
        assertEquals(0, controller.get("tab-1")?.historyIndex)
        assertTrue(controller.get("tab-1")!!.canGoForward)

        val forward = controller.beginForward("tab-1")!!
        assertTrue(controller.commit("tab-1", forward.documentGeneration, forward.url))
        assertEquals(1, controller.get("tab-1")?.historyIndex)
        assertFalse(controller.get("tab-1")!!.canGoForward)
    }

    @Test
    fun newNavigationAfterBackTruncatesForwardHistory() {
        val controller = BrowserNavigationController()
        controller.createTab("tab-1")
        listOf("one", "two", "three").forEach { page ->
            val command = controller.beginNavigation("tab-1", "https://example.com/$page")
            assertTrue(controller.commit("tab-1", command.documentGeneration, command.url))
        }

        val back = controller.beginBack("tab-1")!!
        assertTrue(controller.commit("tab-1", back.documentGeneration, back.url))
        val replacement = controller.beginNavigation("tab-1", "https://example.com/replacement")
        assertTrue(controller.commit("tab-1", replacement.documentGeneration, replacement.url))

        val snapshot = controller.get("tab-1")!!
        assertEquals(
            listOf(
                "https://example.com/one",
                "https://example.com/two",
                "https://example.com/replacement"
            ),
            snapshot.history
        )
        assertFalse(snapshot.canGoForward)
    }

    @Test
    fun staleGenerationCannotCommitOrFailCurrentNavigation() {
        val controller = BrowserNavigationController()
        controller.createTab("tab-1")
        val stale = controller.beginNavigation("tab-1", "https://example.com/old")
        val current = controller.beginNavigation("tab-1", "https://example.com/new")

        assertFalse(controller.commit("tab-1", stale.documentGeneration, stale.url))
        assertFalse(
            controller.fail(
                "tab-1",
                stale.documentGeneration,
                BrowserNetworkFailure.NETWORK_FAILURE
            )
        )
        assertTrue(controller.commit("tab-1", current.documentGeneration, current.url))
        assertEquals(current.url, controller.get("tab-1")?.currentUrl)
    }

    @Test
    fun stopInvalidatesInFlightGeneration() {
        val controller = BrowserNavigationController()
        controller.createTab("tab-1")
        val command = controller.beginNavigation("tab-1", "https://example.com")
        val cancelledGeneration = controller.stop("tab-1")

        assertEquals(command.documentGeneration, cancelledGeneration)
        assertFalse(controller.commit("tab-1", command.documentGeneration, command.url))
        val snapshot = controller.get("tab-1")!!
        assertEquals(BrowserNavigationPhase.STOPPED, snapshot.phase)
        assertEquals(command.documentGeneration + 1, snapshot.documentGeneration)
        assertNull(snapshot.pendingUrl)
    }

    @Test
    fun reloadReplacesCurrentHistoryEntry() {
        val controller = BrowserNavigationController()
        controller.createTab("tab-1")
        val first = controller.beginNavigation("tab-1", "https://example.com/one")
        controller.commit("tab-1", first.documentGeneration, first.url)
        val second = controller.beginNavigation("tab-1", "https://example.com/two")
        controller.commit("tab-1", second.documentGeneration, second.url)

        val reload = controller.beginReload("tab-1")!!
        assertTrue(
            controller.commit(
                "tab-1",
                reload.documentGeneration,
                "https://example.com/two?refreshed=1"
            )
        )
        val snapshot = controller.get("tab-1")!!
        assertEquals(2, snapshot.history.size)
        assertEquals("https://example.com/two?refreshed=1", snapshot.currentUrl)
        assertEquals(snapshot.currentUrl, snapshot.history[snapshot.historyIndex])
    }


    @Test
    fun restoresPerTabHistoryAndPreservesBackForwardNavigation() {
        val controller = BrowserNavigationController()
        controller.createTab("restored-tab")

        val restored = controller.restoreHistory(
            "restored-tab",
            listOf(
                "https://example.com/one",
                "https://example.com/two",
                "https://example.com/three"
            ),
            historyIndex = 1
        )

        assertEquals("https://example.com/two", restored.currentUrl)
        assertEquals(3, restored.history.size)
        assertTrue(restored.canGoBack)
        assertTrue(restored.canGoForward)

        val back = controller.beginBack("restored-tab")!!
        assertEquals("https://example.com/one", back.url)
        assertTrue(controller.commit("restored-tab", back.documentGeneration, back.url))
        assertFalse(controller.get("restored-tab")!!.canGoBack)
        assertTrue(controller.get("restored-tab")!!.canGoForward)
    }

    @Test
    fun rejectsUnsafeOrInvalidRestoredHistory() {
        val controller = BrowserNavigationController()
        controller.createTab("restored-tab")

        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            controller.restoreHistory("restored-tab", listOf("file:///etc/passwd"), 0)
        }
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            controller.restoreHistory("restored-tab", listOf("https://example.com"), 1)
        }
    }


    @Test
    fun navigationHistoryIsBoundedWithoutLosingTheCurrentEntry() {
        val controller = BrowserNavigationController()
        controller.createTab("bounded-tab")

        repeat(BrowserNavigationController.MAX_HISTORY_ENTRIES + 5) { index ->
            val url = "https://example.com/page-$index"
            val command = controller.beginNavigation("bounded-tab", url)
            assertTrue(controller.commit("bounded-tab", command.documentGeneration, url))
        }

        val snapshot = controller.get("bounded-tab")!!
        assertEquals(BrowserNavigationController.MAX_HISTORY_ENTRIES, snapshot.history.size)
        assertEquals("https://example.com/page-104", snapshot.currentUrl)
        assertEquals(snapshot.history.lastIndex, snapshot.historyIndex)
        assertTrue(snapshot.canGoBack)
    }

    @Test
    fun closeTabRemovesItsNavigationState() {
        val controller = BrowserNavigationController()
        controller.createTab("tab-1")
        assertTrue(controller.closeTab("tab-1"))
        assertNull(controller.get("tab-1"))
        assertFalse(controller.closeTab("tab-1"))
    }
}
