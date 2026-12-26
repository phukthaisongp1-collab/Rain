package com.rain.browser.modules.browser

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.rain.browser.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class BrowserProductUiAcceptanceTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()


    @Test
    fun homepageProvidesARealSearchEntryWithoutShortcutTiles() {
        composeRule.onNodeWithTag("browser-home-search").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-home-search-submit").assertHasClickAction()
        composeRule.onNodeWithTag("browser-address").assertIsDisplayed()
    }

    @Test
    fun privateTabsAreClearedAndNeverRestoredWithRegularSession() {
        composeRule.onNodeWithTag("browser-new-private-tab").performClick()
        composeRule.onNodeWithTag("browser-private-indicator").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-tab-1").assertIsDisplayed()

        composeRule.activityRule.scenario.recreate()

        composeRule.onNodeWithTag("browser-private-indicator").assertDoesNotExist()
        composeRule.onNodeWithTag("browser-tab-0").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-tab-1").assertDoesNotExist()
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

        composeRule.onNodeWithTag("browser-new-tab").performClick()
        composeRule.onNodeWithTag("browser-tab-1").assertIsDisplayed()

        composeRule.onNodeWithTag("browser-close-tab").performClick()
        composeRule.onNodeWithTag("browser-tab-0").assertIsDisplayed()

        composeRule.onNodeWithTag("module-navigation-back").assertHasClickAction()
        composeRule.onNodeWithTag("module-navigation-back").performClick()
        composeRule.onNodeWithTag("module-card-browser").assertIsDisplayed()
        composeRule.onNodeWithTag("entry-point-browser-browser-home").performClick()
        composeRule.onNodeWithTag("browser-address").assertIsDisplayed()
    }

    @Test
    fun browserSessionRestoresTabsAfterActivityRecreation() {
        composeRule.onNodeWithTag("browser-new-tab").performClick()
        composeRule.onNodeWithTag("browser-tab-0").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-tab-1").assertIsDisplayed()

        composeRule.activityRule.scenario.recreate()

        composeRule.onNodeWithTag("browser-tab-0").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-tab-1").assertIsDisplayed()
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
        composeRule.onNodeWithTag("browser-no-bookmarks").assertIsDisplayed()
    }

    @Test
    fun tabControlsExposeAccessibleSelectionAndReordering() {
        composeRule.onNodeWithTag("browser-new-tab").performClick()
        composeRule.onNodeWithTag("browser-tab-1").assertHasClickAction()
        composeRule.onNodeWithTag("browser-tab-move-left-1").performClick()
        composeRule.onNodeWithTag("browser-tab-0").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-tab-1").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-tab-0").assertIsSelected()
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

        composeRule.onNodeWithTag("browser-menu").performClick()
        composeRule.onNodeWithTag("browser-menu-settings").performClick()
        composeRule.onNodeWithTag("browser-settings-duckduckgo").assertTextContains("✓")
    }
}
