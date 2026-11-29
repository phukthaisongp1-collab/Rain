package com.rain.browser.browser

import android.webkit.WebView
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.webkit.WebMessageCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.rain.browser.MainActivity
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityWebViewListenerSmokeTest {
    @Test
    fun mainActivityRemainsResumedAndWebMessageListenerRegisters() {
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
                val webView = WebView(activity)
                try {
                    WebViewCompat.addWebMessageListener(
                        webView,
                        "RainInstrumentationProbe",
                        WebMessageOriginPolicy.ALLOWED_ORIGIN_RULES
                    ) { _: WebView, _: WebMessageCompat, _, _, _ -> }
                    assertNotNull(webView)
                } finally {
                    webView.destroy()
                }
            }

            Thread.sleep(10_000L)
            assertTrue(
                "MainActivity must remain RESUMED after 10 seconds",
                scenario.state.isAtLeast(Lifecycle.State.RESUMED)
            )
        }
    }
}
