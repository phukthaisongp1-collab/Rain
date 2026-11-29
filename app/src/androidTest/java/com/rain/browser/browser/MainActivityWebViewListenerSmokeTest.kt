package com.rain.browser.browser

import android.os.ParcelFileDescriptor
import android.webkit.WebView
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.webkit.WebViewFeature
import com.rain.browser.MainActivity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityWebViewListenerSmokeTest {
    @Test
    fun mainActivityRemainsResumedAndProductionListenerRegisters() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            assertTrue(
                "MainActivity must be RESUMED after launch",
                scenario.state.isAtLeast(Lifecycle.State.RESUMED)
            )

            scenario.onActivity { activity ->
                assertTrue(
                    "Web Message Listener must be supported by the active provider",
                    WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)
                )
                val webView = WebViewFactory(activity).create(activity)
                webView.destroy()
            }

            Thread.sleep(10_000L)
            assertTrue(
                "MainActivity must remain RESUMED after 10 seconds",
                scenario.state.isAtLeast(Lifecycle.State.RESUMED)
            )

            val descriptor = InstrumentationRegistry.getInstrumentation()
                .uiAutomation.executeShellCommand("logcat -d -s RAIN-WebView:W")
            val registrationLogs = ParcelFileDescriptor.AutoCloseInputStream(descriptor)
                .bufferedReader()
                .use { it.readText() }
            assertFalse(
                "Production WebViewFactory reported listener registration failure",
                registrationLogs.contains("Web Message Listener registration failed")
            )
        }
    }
}
