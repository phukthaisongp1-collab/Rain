package com.rain.browser.modules.browser

import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.platform.app.InstrumentationRegistry
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.rain.browser.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class BrowserProductUiAcceptanceTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()



    @Test
    fun androidAccessibilityTreeExposesBrowserTextAndInteractiveControls() {
        composeRule.waitForIdle()
        val root = InstrumentationRegistry.getInstrumentation().uiAutomation.rootInActiveWindow
            ?: throw AssertionError("Accessibility root is unavailable")
        val pending = ArrayDeque<AccessibilityNodeInfo>()
        pending.add(root)
        var visibleTextNodes = 0
        var clickableNodes = 0
        var focusableNodes = 0

        while (pending.isNotEmpty()) {
            val node = pending.removeFirst()
            if (!node.text.isNullOrBlank() || !node.contentDescription.isNullOrBlank()) {
                visibleTextNodes++
            }
            if (node.isClickable && node.isEnabled) clickableNodes++
            if (node.isFocusable) focusableNodes++
            for (index in 0 until node.childCount) {
                node.getChild(index)?.let(pending::addLast)
            }
            node.recycle()
        }

        assertTrue("Browser text must be exposed to Android accessibility", visibleTextNodes >= 3)
        assertTrue("Browser controls must be clickable through accessibility", clickableNodes >= 3)
        assertTrue("Browser controls must participate in focus navigation", focusableNodes >= 1)
    }

    @Test
    fun homepageProvidesARealSearchEntryWithoutShortcutTiles() {
        composeRule.onNodeWithTag("browser-new-tab").performClick()
        composeRule.onNodeWithTag("browser-home-search").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-home-search-submit").assertHasClickAction()
        composeRule.onNodeWithTag("browser-address").assertIsDisplayed()
    }

    @Test
    fun privateTabsAreClearedAndNeverRestoredWithRegularSession() {
        val regularTabCount = composeRule.onAllNodesWithTag("browser-tab").fetchSemanticsNodes().size
        composeRule.onNodeWithTag("browser-new-private-tab").performClick()
        composeRule.onNodeWithTag("browser-private-indicator").assertIsDisplayed()
        assertEquals(
            regularTabCount + 1,
            composeRule.onAllNodesWithTag("browser-tab").fetchSemanticsNodes().size,
        )

        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("browser-private-indicator").assertDoesNotExist()
        assertEquals(
            regularTabCount,
            composeRule.onAllNodesWithTag("browser-tab").fetchSemanticsNodes().size,
        )
    }

    @Test
    fun privateTabEntryIsAvailableFromFullBrowserMenu() {
        composeRule.onNodeWithTag("browser-menu").performClick()
        composeRule.onNodeWithTag("browser-menu-new-private-tab").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-menu-new-private-tab").performClick()
        composeRule.onNodeWithTag("browser-private-indicator").assertIsDisplayed()
    }

    @Test
    fun browserLaunchesWithThaiAddressInputAndTabLifecycleControls() {
        composeRule.onNodeWithTag("browser-address").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-address").performTextInput("สวัสดี")
        composeRule.onNodeWithTag("browser-address").assertTextContains("สวัสดี")

        val initialTabCount = composeRule.onAllNodesWithTag("browser-tab").fetchSemanticsNodes().size
        composeRule.onNodeWithTag("browser-new-tab").performClick()
        assertEquals(
            initialTabCount + 1,
            composeRule.onAllNodesWithTag("browser-tab").fetchSemanticsNodes().size,
        )

        composeRule.onNodeWithTag("browser-close-tab").performClick()
        assertEquals(
            initialTabCount,
            composeRule.onAllNodesWithTag("browser-tab").fetchSemanticsNodes().size,
        )

        composeRule.onNodeWithTag("module-navigation-back").assertHasClickAction()
        composeRule.onNodeWithTag("module-navigation-back").performClick()
        composeRule.onNodeWithTag("module-card-browser").assertIsDisplayed()
        composeRule.onNodeWithTag("entry-point-browser-browser-home").performClick()
        composeRule.onNodeWithTag("browser-address").assertIsDisplayed()
    }

    @Test
    fun browserSessionRestoresTabsAfterActivityRecreation() {
        val initialTabCount = composeRule.onAllNodesWithTag("browser-tab").fetchSemanticsNodes().size
        composeRule.onNodeWithTag("browser-new-tab").performClick()
        val expectedTabCount = initialTabCount + 1
        assertEquals(
            expectedTabCount,
            composeRule.onAllNodesWithTag("browser-tab").fetchSemanticsNodes().size,
        )

        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()

        assertEquals(
            expectedTabCount,
            composeRule.onAllNodesWithTag("browser-tab").fetchSemanticsNodes().size,
        )
        composeRule.onNodeWithTag("browser-address").assertIsDisplayed()
    }

    @Test
    fun historyAndBookmarkDialogsExposeTheirManagementControls() {
        composeRule.onNodeWithTag("browser-menu").performClick()
        composeRule.onNodeWithTag("browser-menu-history").performClick()
        composeRule.onNodeWithTag("browser-history-search").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-history-clear").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-close").assertIsDisplayed()

        composeRule.onNodeWithTag("browser-close").performClick()
        composeRule.onNodeWithTag("browser-menu").performClick()
        composeRule.onNodeWithTag("browser-menu-bookmarks").performClick()
        composeRule.onNodeWithTag("browser-bookmarks-title").assertIsDisplayed()
    }

    @Test
    fun tabControlsExposeAccessibleSelectionAndReordering() {
        val initialTabCount = composeRule.onAllNodesWithTag("browser-tab").fetchSemanticsNodes().size
        composeRule.onNodeWithTag("browser-new-tab").performClick()
        val newTabIndex = initialTabCount
        composeRule.onNodeWithTag("browser-tab-$newTabIndex").assertHasClickAction()
        composeRule.onNodeWithTag("browser-tab-move-left-$newTabIndex").performClick()
        composeRule.onNodeWithTag("browser-tab-${newTabIndex - 1}").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-tab-$newTabIndex").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-tab-${newTabIndex - 1}").assertIsSelected()
        composeRule.onNodeWithTag("browser-origin-indicator").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-back").assertHasClickAction()
        composeRule.onNodeWithTag("browser-forward").assertHasClickAction()
        composeRule.onNodeWithTag("browser-reload").assertHasClickAction()
    }

    @Test
    fun sitePermissionsAndDownloadEntryPointShowExplicitUnavailableStates() {
        composeRule.onNodeWithTag("browser-menu").performClick()
        composeRule.onNodeWithTag("browser-menu-permissions").performClick()
        composeRule.onNodeWithTag("browser-permissions-origin").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-permissions-blocked").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-permission-capability-0").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-permission-capability-1").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-permission-capability-2").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-permission-capability-3").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-permission-allow-0").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-permission-block-0").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-permission-reset-0").assertIsDisplayed()

        composeRule.onNodeWithTag("browser-close").performClick()
        composeRule.onNodeWithTag("browser-download").performClick()
        composeRule.onNodeWithTag("browser-download-unavailable").assertIsDisplayed()
    }

    @Test
    fun browserMenuExposesHistoryBookmarksSettingsAndSitePermissions() {
        composeRule.onNodeWithTag("browser-menu").performClick()
        composeRule.onNodeWithTag("browser-menu-history").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-menu-bookmarks").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-menu-settings").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-menu-permissions").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-menu-download").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-menu-settings").performClick()
        composeRule.onNodeWithTag("browser-settings-duckduckgo").performClick()

        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("browser-menu").performClick()
        composeRule.onNodeWithTag("browser-menu-settings").performClick()
        composeRule.onNodeWithTag("browser-settings-duckduckgo").assertTextContains("✓")
    }
}
