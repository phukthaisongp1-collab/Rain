package com.rain.browser.modules.browser

import android.view.accessibility.AccessibilityNodeInfo
import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextClearance
import com.rain.browser.R
import com.rain.browser.MainActivity
import com.rain.browser.core.module.ModuleLifecycleState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rain.browser.engine.browserhost.BrowserHost
import com.rain.browser.engine.browserhost.BrowserNetworkClient
import com.rain.browser.engine.browserhost.BrowserRendererBridge
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Before
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.CopyOnWriteArrayList

@RunWith(AndroidJUnit4::class)
class BrowserProductUiAcceptanceTest {
    private val hermeticFactoryInvocations = AtomicInteger(0)
    private val hermeticTransportRequests = AtomicInteger(0)
    private val navigationDiagnostics = CopyOnWriteArrayList<String>()
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun installHermeticBrowserHost() {
        navigationDiagnostics.clear()
        BrowserFeatureModule.navigationDiagnosticForTests = { navigationDiagnostics.add(it) }
        BrowserFeatureModule.clearPersistedDataForNextTest = true
        BrowserFeatureModule.hostFactoryForTests = { context ->
            hermeticFactoryInvocations.incrementAndGet()
            createHermeticBrowserHost(context)
        }
        assertTrue(
            "Browser module must stop before installing the test transport",
            composeRule.activity.moduleRegistry.stop(BrowserFeatureModule.MODULE_ID),
        )
        composeRule.activityRule.scenario.recreate()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithTag("browser-tab").fetchSemanticsNodes().isNotEmpty() &&
                runCatching {
                    composeRule.onNodeWithTag("browser-new-tab").assertIsEnabled()
                }.isSuccess
        }
        val registration = composeRule.activity.moduleRegistry.get(BrowserFeatureModule.MODULE_ID)
        assertEquals(
            "Browser module must be RUNNING after activity recreation; state=${registration?.state}, failure=${registration?.failureType}",
            ModuleLifecycleState.RUNNING,
            registration?.state,
        )
        assertTrue(
            "Hermetic BrowserHost factory was not used after module restart; invocations=${hermeticFactoryInvocations.get()}",
            hermeticFactoryInvocations.get() > 0,
        )
    }

    @After
    fun removeHermeticBrowserHost() {
        BrowserFeatureModule.navigationDiagnosticForTests = null
        BrowserFeatureModule.clearPersistedDataForNextTest = false
        BrowserFeatureModule.hostFactoryForTests = null
    }

    private fun createHermeticBrowserHost(context: Context): BrowserHost {
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                hermeticTransportRequests.incrementAndGet()
                val html = """
                    <!doctype html>
                    <html>
                      <head><title>RAIN B8 Acceptance Fixture</title></head>
                      <body>
                        <main>
                          <h1>RAIN B8 Acceptance Fixture</h1>
                          <p>Deterministic local test response.</p>
                        </main>
                      </body>
                    </html>
                """.trimIndent()
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .header("Content-Type", "text/html; charset=utf-8")
                    .body(html.toResponseBody("text/html; charset=utf-8".toMediaType()))
                    .build()
            }
            .build()
        return BrowserHost(
            networkClient = BrowserNetworkClient(client, allowTestTransport = true),
            rendererClient = BrowserRendererBridge(context),
        )
    }


    @Test
    fun androidAccessibilityTreeExposesBrowserTextAndInteractiveControls() {
        composeRule.waitForIdle()
        val uiAutomation = InstrumentationRegistry.getInstrumentation().uiAutomation
        composeRule.waitUntil(5_000) {
            uiAutomation.rootInActiveWindow != null ||
                uiAutomation.windows.any { window -> window.root != null }
        }
        val root = uiAutomation.rootInActiveWindow
            ?: uiAutomation.windows.firstNotNullOfOrNull { window -> window.root }
            ?: throw AssertionError("Accessibility root is unavailable in every active window")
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
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithTag("browser-tab").fetchSemanticsNodes().size == expectedTabCount
        }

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
        composeRule.onNodeWithTag("browser-tab-0").assertIsDisplayed().assertIsSelected()
        composeRule.onNodeWithTag("browser-tab-1").assertIsDisplayed()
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
    fun browserSessionRestoresCommittedPageAfterActivityRecreation() {
        navigateToExamplePage()
        composeRule.onNodeWithTag("browser-address").assertTextContains("https://example.com/")

        composeRule.activityRule.scenario.recreate()
        composeRule.waitUntil(30_000) {
            runCatching {
                composeRule.onNodeWithTag("browser-address")
                    .assertTextContains("https://example.com/")
            }.isSuccess
        }
        composeRule.onNodeWithTag("browser-origin-indicator").assertTextContains("example.com")
        assertRenderedPage()
    }

    @Test
    fun bookmarksCanBeAddedEditedAndRemovedThroughBrowserUi() {
        composeRule.onNodeWithTag("browser-menu").performClick()
        composeRule.onNodeWithTag("browser-menu-bookmarks").performClick()
        while (composeRule.onAllNodesWithTag("browser-item-remove-0")
                .fetchSemanticsNodes().isNotEmpty()
        ) {
            composeRule.onNodeWithTag("browser-item-remove-0").performClick()
        }
        composeRule.onNodeWithTag("browser-close").performClick()

        navigateToExamplePage()
        composeRule.onNodeWithTag("browser-bookmark").performClick()
        composeRule.onNodeWithTag("browser-menu").performClick()
        composeRule.onNodeWithTag("browser-menu-bookmarks").performClick()
        composeRule.onNodeWithTag("browser-item-open-0").assertTextContains("example.com")

        composeRule.onNodeWithTag("browser-item-edit-0").performClick()
        composeRule.onNodeWithTag("browser-bookmark-edit-address").performTextClearance()
        composeRule.onNodeWithTag("browser-bookmark-edit-address")
            .performTextInput("https://example.org/")
        composeRule.onNodeWithTag("browser-bookmark-edit-save").performClick()
        composeRule.onNodeWithTag("browser-item-open-0").assertTextContains("example.org")

        composeRule.onNodeWithTag("browser-item-remove-0").performClick()
        composeRule.onNodeWithTag("browser-no-bookmarks").assertIsDisplayed()
    }

    @Test
    fun historyCanBeSearchedOpenedAndClearedThroughBrowserUi() {
        composeRule.onNodeWithTag("browser-menu").performClick()
        composeRule.onNodeWithTag("browser-menu-history").performClick()
        composeRule.onNodeWithTag("browser-history-clear").performClick()

        navigateToExamplePage()
        composeRule.onNodeWithTag("browser-menu").performClick()
        composeRule.onNodeWithTag("browser-menu-history").performClick()
        composeRule.onNodeWithTag("browser-history-search").performTextInput("example.com")
        composeRule.onNodeWithTag("browser-item-open-0").assertTextContains("example.com")
        composeRule.onNodeWithTag("browser-item-open-0").performClick()
        composeRule.waitUntil(30_000) {
            runCatching {
                composeRule.onNodeWithTag("browser-origin-indicator").assertTextContains("example.com")
            }.isSuccess
        }
        assertRenderedPage()

        composeRule.onNodeWithTag("browser-menu").performClick()
        composeRule.onNodeWithTag("browser-menu-history").performClick()
        composeRule.onNodeWithTag("browser-history-clear").performClick()
        composeRule.onNodeWithTag("browser-menu").performClick()
        composeRule.onNodeWithTag("browser-menu-history").performClick()
        composeRule.onNodeWithTag("browser-no-history").assertIsDisplayed()
    }

    @Test
    fun sitePermissionPreferenceSurvivesActivityRecreation() {
        navigateToExamplePage()
        composeRule.onNodeWithTag("browser-menu").performClick()
        composeRule.onNodeWithTag("browser-menu-permissions").performClick()
        composeRule.onNodeWithTag("browser-permission-allow-0").performClick()
        val allowLabel = composeRule.activity.getString(R.string.browser_permission_decision_allow)
        composeRule.onNodeWithTag("browser-permission-capability-0").assertTextContains(allowLabel)

        composeRule.activityRule.scenario.recreate()
        composeRule.waitUntil(30_000) {
            runCatching {
                composeRule.onNodeWithTag("browser-address").assertTextContains("https://example.com/")
            }.isSuccess
        }
        composeRule.onNodeWithTag("browser-menu").performClick()
        composeRule.onNodeWithTag("browser-menu-permissions").performClick()
        composeRule.onNodeWithTag("browser-permission-capability-0").assertTextContains(allowLabel)
        composeRule.onNodeWithTag("browser-close").performClick()
        assertRenderedPage()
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
        composeRule.onNodeWithTag("browser-settings-google")
            .assertTextEquals("Google (default) ✓")
        composeRule.onNodeWithTag("browser-settings-duckduckgo").performClick()

        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("browser-menu").performClick()
        composeRule.onNodeWithTag("browser-menu-settings").performClick()
        composeRule.onNodeWithTag("browser-settings-duckduckgo")
            .assertTextEquals("DuckDuckGo ✓")
    }
    private fun assertRenderedPage() {
        val description = composeRule.activity.getString(R.string.browser_page_content_description)
        composeRule.waitUntil(30_000) {
            runCatching {
                composeRule.onNodeWithContentDescription(description).assertIsDisplayed()
            }.isSuccess || composeRule.onAllNodesWithTag("browser-render-error")
                .fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(
            "BrowserRendererBridge must render a page image instead of showing a render error",
            composeRule.onAllNodesWithTag("browser-render-error").fetchSemanticsNodes().isEmpty(),
        )
        composeRule.onNodeWithContentDescription(description).assertIsDisplayed()
    }

    private fun navigateToExamplePage() {
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithTag("browser-tab").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("browser-address").performTextClearance()
        composeRule.onNodeWithTag("browser-address").performTextInput("https://example.com/")
        composeRule.onNodeWithTag("browser-address")
            .assertTextContains("https://example.com/")
        composeRule.onNodeWithTag("browser-go").assertHasClickAction()
        composeRule.onNodeWithTag("browser-go").assertIsEnabled()
        composeRule.onNodeWithTag("browser-go").performClick()
        try {
            composeRule.waitUntil(30_000) {
                runCatching {
                    composeRule.onNodeWithTag("browser-origin-indicator").assertTextContains("example.com")
                }.isSuccess || composeRule.onAllNodesWithTag("browser-status")
                    .fetchSemanticsNodes().isNotEmpty()
            }
        } catch (timeout: androidx.compose.ui.test.ComposeTimeoutException) {
            val loading = composeRule.onAllNodesWithTag("browser-loading")
                .fetchSemanticsNodes().isNotEmpty()
            val status = runCatching {
                composeRule.onNodeWithTag("browser-status")
                    .fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Text]
                    .joinToString(" ") { it.text }
            }.getOrDefault("<absent>")
            throw AssertionError(
                "Navigation diagnostic: factoryInvocations=${hermeticFactoryInvocations.get()}, " +
                    "transportRequests=${hermeticTransportRequests.get()}, loading=$loading, status=$status, " +
                    "events=${navigationDiagnostics.joinToString()}",
                timeout,
            )
        }
        val committed = runCatching {
            composeRule.onNodeWithTag("browser-origin-indicator").assertTextContains("example.com")
        }.isSuccess
        if (!committed) {
            val failure = composeRule.onNodeWithTag("browser-status")
                .fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Text]
                .joinToString(" ") { it.text }
            throw AssertionError("Navigation did not commit. Browser Host reported: $failure")
        }
        assertRenderedPage()
    }

}