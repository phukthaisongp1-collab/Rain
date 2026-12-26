package com.rain.browser.modules.browser

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertHasClickAction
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
    fun browserMenuExposesHistoryBookmarksSettingsAndSitePermissions() {
        composeRule.onNodeWithTag("browser-menu").performClick()
        composeRule.onNodeWithTag("browser-menu-history").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-menu-bookmarks").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-menu-settings").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-menu-permissions").assertIsDisplayed()
        composeRule.onNodeWithTag("browser-menu-settings").performClick()
        composeRule.onNodeWithTag("browser-settings-duckduckgo").performClick()

        composeRule.activityRule.scenario.recreate()

        composeRule.onNodeWithTag("browser-menu").performClick()
        composeRule.onNodeWithTag("browser-menu-settings").performClick()
        composeRule.onNodeWithTag("browser-settings-duckduckgo").assertTextContains("✓")
    }
}
