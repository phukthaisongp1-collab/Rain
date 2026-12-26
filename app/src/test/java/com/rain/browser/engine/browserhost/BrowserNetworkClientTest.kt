package com.rain.browser.engine.browserhost

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.net.InetAddress
import java.net.UnknownHostException

class BrowserNetworkClientTest {
    @Test
    fun dnsPolicyRejectsAnyMixedPublicAndPrivateAnswerSet() {
        val dns = BrowserNetworkClient.createSafeDns {
            listOf(
                InetAddress.getByName("8.8.8.8"),
                InetAddress.getByName("192.168.1.10")
            )
        }

        val failure = try {
            dns.lookup("rebind.example")
            null
        } catch (error: UnknownHostException) {
            error
        }

        assertTrue(failure != null)
    }

    @Test
    fun dnsPolicyReturnsOnlyValidatedPublicAddresses() {
        val expected = listOf(
            InetAddress.getByName("8.8.8.8"),
            InetAddress.getByName("1.1.1.1")
        )
        val dns = BrowserNetworkClient.createSafeDns { expected }

        assertEquals(expected, dns.lookup("public.example"))
    }

    @Test
    fun dnsPolicyRejectsEmptyAndFailedResolutions() {
        val emptyDns = BrowserNetworkClient.createSafeDns { emptyList() }
        val failedDns = BrowserNetworkClient.createSafeDns {
            throw IllegalStateException("resolver failure")
        }

        assertTrue(runCatching { emptyDns.lookup("empty.example") }.exceptionOrNull() is UnknownHostException)
        assertTrue(runCatching { failedDns.lookup("failed.example") }.exceptionOrNull() is UnknownHostException)
    }

    @Test
    fun followsOnlySameOriginRedirectsAndDoesNotForwardCredentials() = runBlocking {
        val observedRequests = mutableListOf<okhttp3.Request>()
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request()
                observedRequests += request
                if (request.url.encodedPath == "/start") {
                    response(request, 302, "Found", "/final", "")
                } else {
                    response(request, 200, "OK", null, "<html>ready</html>")
                }
            }
            .build()
        val broker = BrowserNetworkClient(client, allowTestTransport = true)
        broker.activateTab("tab-1")

        val result = broker.fetch(documentRequest("https://example.com/start"))

        assertEquals(200, result.statusCode)
        assertEquals("https://example.com/final", result.finalUrl)
        assertEquals(listOf("https://example.com/start"), result.redirectChain)
        assertEquals(2, observedRequests.size)
        observedRequests.forEach { request ->
            assertNull(request.header("Cookie"))
            assertNull(request.header("Authorization"))
            assertNull(request.header("Referer"))
            assertTrue(request.header("Accept")!!.contains("text/html"))
        }
    }

    @Test
    fun blocksCrossOriginRedirectBeforeSecondRequest() = runBlocking {
        var requestCount = 0
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                requestCount++
                response(
                    chain.request(),
                    302,
                    "Found",
                    "https://attacker.example.net/collect",
                    ""
                )
            }
            .build()
        val broker = BrowserNetworkClient(client, allowTestTransport = true)
        broker.activateTab("tab-1")

        val failure = try {
            broker.fetch(documentRequest("https://example.com/start"))
            null
        } catch (error: BrowserNetworkException) {
            error.failure
        }

        assertEquals(BrowserNetworkFailure.ORIGIN_POLICY, failure)
        assertEquals(1, requestCount)
    }

    @Test
    fun rejectsDocumentRequestsThatClaimAParentDocumentProvenance() = runBlocking {
        var requestCount = 0
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                requestCount++
                response(chain.request(), 200, "OK", null, "unexpected")
            }
            .build()
        val broker = BrowserNetworkClient(client, allowTestTransport = true)
        broker.activateTab("tab-1")

        val failure = runCatching {
            broker.fetch(
                BrowserNetworkRequest(
                    provenance = BrowserRequestProvenance(
                        "tab-1",
                        1,
                        "child-document",
                        BrowserResourceKind.DOCUMENT
                    ),
                    url = "https://attacker.example.net/collect",
                    documentUrl = "https://example.com/page"
                )
            )
        }.exceptionOrNull()

        assertTrue(failure is BrowserNetworkException)
        assertEquals(BrowserNetworkFailure.INVALID_PROVENANCE, (failure as BrowserNetworkException).failure)
        assertEquals(0, requestCount)
    }

    @Test
    fun blocksCrossOriginSubresourcesAndScriptsBeforeNetwork() = runBlocking {
        var requestCount = 0
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                requestCount++
                response(chain.request(), 200, "OK", null, "unused")
            }
            .build()
        val broker = BrowserNetworkClient(client, allowTestTransport = true)
        broker.activateTab("tab-1")

        val crossOriginFailure = try {
            broker.fetch(
                BrowserNetworkRequest(
                    provenance = BrowserRequestProvenance(
                        "tab-1",
                        1,
                        "resource-1",
                        BrowserResourceKind.STYLESHEET
                    ),
                    url = "https://cdn.example.net/site.css",
                    documentUrl = "https://example.com/index.html"
                )
            )
            null
        } catch (error: BrowserNetworkException) {
            error.failure
        }

        val scriptFailure = try {
            broker.fetch(
                BrowserNetworkRequest(
                    provenance = BrowserRequestProvenance(
                        "tab-1",
                        1,
                        "resource-2",
                        BrowserResourceKind.SCRIPT
                    ),
                    url = "https://example.com/app.js",
                    documentUrl = "https://example.com/index.html"
                )
            )
            null
        } catch (error: BrowserNetworkException) {
            error.failure
        }

        assertEquals(BrowserNetworkFailure.ORIGIN_POLICY, crossOriginFailure)
        assertEquals(BrowserNetworkFailure.UNSUPPORTED_RESOURCE, scriptFailure)
        assertEquals(0, requestCount)
    }

    @Test
    fun rejectsResponsesLargerThanDeclaredResourceLimit() = runBlocking {
        val oversizedBody = "x".repeat(BrowserNetworkClient.MAX_DOCUMENT_BYTES + 1)
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                response(chain.request(), 200, "OK", null, oversizedBody)
            }
            .build()
        val broker = BrowserNetworkClient(client, allowTestTransport = true)
        broker.activateTab("tab-1")

        val failure = try {
            broker.fetch(documentRequest("https://example.com/large"))
            null
        } catch (error: BrowserNetworkException) {
            error.failure
        }

        assertEquals(BrowserNetworkFailure.RESPONSE_TOO_LARGE, failure)
    }

    @Test
    fun cancelledDocumentGenerationRejectsLateCallRegistration() = runBlocking {
        var requestCount = 0
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                requestCount++
                response(chain.request(), 200, "OK", null, "unused")
            }
            .build()
        val broker = BrowserNetworkClient(client, allowTestTransport = true)
        broker.activateTab("tab-1")
        broker.cancelDocument("tab-1", 1)

        val failure = try {
            broker.fetch(documentRequest("https://example.com/late"))
            null
        } catch (error: BrowserNetworkException) {
            error.failure
        }

        assertEquals(BrowserNetworkFailure.CANCELLED, failure)
        assertEquals(0, requestCount)

        broker.activateTab("tab-1")
        val response = broker.fetch(documentRequest("https://example.com/reopened"))
        assertEquals(200, response.statusCode)
        assertEquals(1, requestCount)
    }

    @Test
    fun cancellingInFlightDocumentCancelsTheUnderlyingNetworkCall() = runBlocking {
        val requestEntered = CountDownLatch(1)
        val releaseInterceptor = CountDownLatch(1)
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                requestEntered.countDown()
                if (!releaseInterceptor.await(3, TimeUnit.SECONDS)) {
                    throw IOException("test interceptor timed out")
                }
                if (chain.call().isCanceled()) throw IOException("call cancelled")
                response(chain.request(), 200, "OK", null, "late response")
            }
            .build()
        val broker = BrowserNetworkClient(client, allowTestTransport = true)
        broker.activateTab("tab-1")

        val pending = async(Dispatchers.IO) {
            runCatching {
                broker.fetch(documentRequest("https://example.com/in-flight"))
            }.exceptionOrNull()
        }

        assertTrue(requestEntered.await(2, TimeUnit.SECONDS))
        assertTrue(broker.cancelDocument("tab-1", 1))
        releaseInterceptor.countDown()

        val failure = withTimeout(2_000) { pending.await() }
        assertTrue(failure is BrowserNetworkException)
        assertEquals(BrowserNetworkFailure.CANCELLED, (failure as BrowserNetworkException).failure)
    }

    @Test
    fun coroutineCancellationIsPropagatedAndCancelsUnderlyingNetworkCall() = runBlocking {
        val requestEntered = CountDownLatch(1)
        val releaseInterceptor = CountDownLatch(1)
        val cancellationObserved = CountDownLatch(1)
        val underlyingCallCancelled = AtomicBoolean(false)
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                requestEntered.countDown()
                while (!releaseInterceptor.await(10, TimeUnit.MILLISECONDS)) {
                    if (chain.call().isCanceled()) {
                        underlyingCallCancelled.set(true)
                        cancellationObserved.countDown()
                        throw IOException("call cancelled")
                    }
                }
                if (chain.call().isCanceled()) {
                    underlyingCallCancelled.set(true)
                    cancellationObserved.countDown()
                    throw IOException("call cancelled")
                }
                response(chain.request(), 200, "OK", null, "unexpected response")
            }
            .build()
        val broker = BrowserNetworkClient(client, allowTestTransport = true)
        broker.activateTab("tab-1")
        val pending = async(Dispatchers.IO) {
            broker.fetch(documentRequest("https://example.com/coroutine-cancel"))
        }

        assertTrue(requestEntered.await(2, TimeUnit.SECONDS))
        pending.cancel()
        assertTrue(
            "Cancelling the coroutine must cancel the in-flight OkHttp call",
            cancellationObserved.await(2, TimeUnit.SECONDS),
        )
        releaseInterceptor.countDown()

        val failure = withTimeout(2_000) {
            runCatching { pending.await() }.exceptionOrNull()
        }
        assertTrue("Coroutine cancellation must remain cancellation", failure is CancellationException)
        assertTrue("The underlying OkHttp call must be cancelled", underlyingCallCancelled.get())
    }

    @Test
    fun responseProvenanceIsPreserved() = runBlocking {
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                response(chain.request(), 200, "OK", null, "page")
            }
            .build()
        val broker = BrowserNetworkClient(client, allowTestTransport = true)
        broker.activateTab("tab-1")
        val request = documentRequest("https://example.com/page")

        val result = broker.fetch(request)

        assertEquals(request.provenance, result.provenance)
        assertFalse(result.body.isEmpty())
    }

    private fun documentRequest(url: String) = BrowserNetworkRequest(
        provenance = BrowserRequestProvenance(
            tabId = "tab-1",
            documentGeneration = 1,
            requestId = "document-1",
            resourceKind = BrowserResourceKind.DOCUMENT
        ),
        url = url
    )

    private fun response(
        request: okhttp3.Request,
        code: Int,
        message: String,
        location: String?,
        body: String
    ): Response {
        val builder = Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(message)
            .header("Content-Type", "text/html; charset=utf-8")
            .body(body.toResponseBody("text/html; charset=utf-8".toMediaType()))
        if (location != null) builder.header("Location", location)
        return builder.build()
    }
}
