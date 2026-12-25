package com.rain.browser.engine.browserhost

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.rain.browser.engine.renderer.singto.B5Viewport
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BrowserHostNetworkAcceptanceTest {

    @Test
    fun opensPlainHttpDocumentWithHostNetworkPolicy() = runBlocking {
        val host = BrowserHost()
        host.createTab("b7-http-acceptance")
        try {
            val result = host.navigate(
                "b7-http-acceptance",
                "http://http.badssl.com/"
            )
            assertTrue(
                "Expected an HTTP document, received $result",
                result is BrowserHostNavigationResult.Loaded
            )
            val loaded = result as BrowserHostNavigationResult.Loaded
            assertEquals(BrowserNavigationPhase.COMMITTED, loaded.snapshot.phase)
            assertTrue(loaded.response.statusCode in 200..299)
        } finally {
            host.close()
        }
    }

    @Test
    fun rejectsInvalidTlsCertificateUsingPlatformTrustValidation() = runBlocking {
        val host = BrowserHost()
        host.createTab("b7-invalid-tls")
        try {
            val result = host.navigate(
                "b7-invalid-tls",
                "https://self-signed.badssl.com/"
            )
            assertTrue(
                "An untrusted TLS certificate must not load: $result",
                result is BrowserHostNavigationResult.Failed
            )
            val failed = result as BrowserHostNavigationResult.Failed
            assertEquals(BrowserNetworkFailure.TLS_FAILURE, failed.failure)
        } finally {
            host.close()
        }
    }

    @Test
    fun opensHttpsDocumentAndBuildsB5LayoutWithoutJavaScript() = runBlocking {
        val host = BrowserHost(InstrumentationRegistry.getInstrumentation().targetContext)
        host.createTab("b7-emulator-acceptance")
        try {
            val result = host.navigate(
                "b7-emulator-acceptance",
                "https://example.com/"
            )

            assertTrue(
                "Expected a loaded document, received $result",
                result is BrowserHostNavigationResult.Loaded
            )
            val loaded = result as BrowserHostNavigationResult.Loaded
            assertEquals(BrowserNavigationPhase.COMMITTED, loaded.snapshot.phase)
            assertTrue(loaded.response.statusCode in 200..299)
            assertTrue(
                "Expected parsed HTML body text from the HTTPS site",
                loaded.document.body?.textContent?.isNotBlank() == true
            )

            val layout = host.layoutDocument(
                "b7-emulator-acceptance",
                B5Viewport(width = 360, height = 640)
            )
            assertTrue(layout.root.rect.right > layout.root.rect.left)
            assertTrue(layout.textLines.isNotEmpty())

            val frame = host.renderDocument(
                "b7-emulator-acceptance",
                B5Viewport(width = 360, height = 640)
            )
            assertEquals(360, frame.width)
            assertEquals(640, frame.height)
            assertEquals(360L * 640L * 4L, frame.byteLength)
        } finally {
            host.close()
        }
    }
}
