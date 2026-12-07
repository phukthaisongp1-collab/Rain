package com.rain.browser.browser

import android.util.Log
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WebViewProviderSmokeTest {

    @Test
    fun providerLoadsAboutBlankAndCanBeDestroyedOnMainThread() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val providerRef = AtomicReference<android.content.pm.PackageInfo?>()
        instrumentation.runOnMainSync {
            providerRef.set(WebView.getCurrentWebViewPackage())
        }
        val provider = providerRef.get()
        assertNotNull("An active Android WebView provider must be installed", provider)
        Log.i(
            TAG,
            "package=${provider!!.packageName}, versionName=${provider.versionName}, " +
                "longVersionCode=${provider.longVersionCode}"
        )

        val pageLoaded = CountDownLatch(1)
        val webViewRef = AtomicReference<WebView>()

        instrumentation.runOnMainSync {
            val webView = WebView(instrumentation.targetContext)
            webView.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String) {
                    if (url == ABOUT_BLANK_URL) {
                        pageLoaded.countDown()
                    }
                }
            }
            webViewRef.set(webView)
            webView.loadUrl(ABOUT_BLANK_URL)
        }

        try {
            assertTrue(
                "WebView did not finish loading about:blank",
                pageLoaded.await(5, TimeUnit.SECONDS)
            )
            val loadedUrl = AtomicReference<String?>()
            instrumentation.runOnMainSync {
                loadedUrl.set(webViewRef.get()?.url)
            }
            assertEquals(ABOUT_BLANK_URL, loadedUrl.get())
        } finally {
            instrumentation.runOnMainSync {
                webViewRef.getAndSet(null)?.apply {
                    stopLoading()
                    webChromeClient = null
                    destroy()
                }
            }
        }
    }

    private companion object {
        const val TAG = "RAIN_WEBVIEW_SMOKE"
        const val ABOUT_BLANK_URL = "about:blank"
    }
}
