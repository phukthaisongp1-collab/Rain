package com.rain.browser.engine.browserhost

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserHostTest {
    @Test
    fun loadsDocumentAndSameOriginStylesheetWithoutRequestingScripts() = runBlocking {
        val requestedPaths = mutableListOf<String>()
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request()
                requestedPaths += request.url.encodedPath
                when (request.url.encodedPath) {
                    "/index.html" -> response(
                        request,
                        200,
                        "text/html; charset=utf-8",
                        """
                            <!doctype html>
                            <html>
                              <head>
                                <link rel="stylesheet" href="/site.css">
                                <script src="/app.js"></script>
                              </head>
                              <body><h1>RAIN B7</h1></body>
                            </html>
                        """.trimIndent()
                    )
                    "/site.css" -> response(
                        request,
                        200,
                        "text/css; charset=utf-8",
                        "body { color: #123456; }"
                    )
                    else -> response(request, 404, "text/plain", "not found")
                }
            }
            .build()
        val network = BrowserNetworkClient(client, allowTestTransport = true)
        val host = BrowserHost(networkClient = network)
        host.createTab("b7-host-test")

        try {
            val result = host.navigate("b7-host-test", "https://example.com/index.html")

            assertTrue("Expected loaded document, got $result", result is BrowserHostNavigationResult.Loaded)
            val loaded = result as BrowserHostNavigationResult.Loaded
            assertEquals(BrowserNavigationPhase.COMMITTED, loaded.snapshot.phase)
            assertTrue(loaded.document.getElementsByTagName("h1").isNotEmpty())
            assertEquals(listOf("/index.html", "/site.css"), requestedPaths)
        } finally {
            host.close()
        }
    }

    @Test
    fun rejectsCrossOriginStylesheetAndKeepsDocumentCommitted() = runBlocking {
        val requestedUrls = mutableListOf<String>()
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request()
                requestedUrls += request.url.toString()
                response(
                    request,
                    200,
                    if (request.url.encodedPath.endsWith(".css")) "text/css" else "text/html",
                    if (request.url.encodedPath.endsWith(".css")) "body { color: red; }"
                    else """<html><head><link rel="stylesheet" href="https://cdn.example.net/site.css"></head><body><p>safe</p></body></html>"""
                )
            }
            .build()
        val host = BrowserHost(
            networkClient = BrowserNetworkClient(client, allowTestTransport = true)
        )
        host.createTab("b7-origin-test")

        try {
            val result = host.navigate("b7-origin-test", "https://example.com/page")
            assertTrue(result is BrowserHostNavigationResult.Loaded)
            assertEquals(BrowserNavigationPhase.COMMITTED, host.navigationState("b7-origin-test")?.phase)
            assertEquals(1, requestedUrls.size)
            assertEquals("https://example.com/page", requestedUrls.single())
        } finally {
            host.close()
        }
    }

    @Test
    fun stopCommittedDocumentReturnsTrueAndPreventsNewSubresources() = runBlocking {
        val requestedPaths = mutableListOf<String>()
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                requestedPaths += chain.request().url.encodedPath
                response(
                    chain.request(),
                    200,
                    "text/html; charset=utf-8",
                    "<html><body><h1>RAIN</h1></body></html>"
                )
            }
            .build()
        val host = BrowserHost(
            networkClient = BrowserNetworkClient(client, allowTestTransport = true)
        )
        host.createTab("b7-stop-test")

        try {
            val result = host.navigate("b7-stop-test", "https://example.com/page")
            assertTrue(result is BrowserHostNavigationResult.Loaded)
            val loaded = result as BrowserHostNavigationResult.Loaded

            assertTrue("Stopping a committed page must report success", host.stop("b7-stop-test"))
            val failure = runCatching {
                host.loadSubresource(
                    tabId = "b7-stop-test",
                    requestId = "after-stop",
                    url = "https://example.com/image.png",
                    kind = BrowserResourceKind.IMAGE,
                    expectedGeneration = loaded.snapshot.documentGeneration
                )
            }.exceptionOrNull()

            assertTrue(failure is BrowserNetworkException)
            assertEquals(BrowserNetworkFailure.CANCELLED, (failure as BrowserNetworkException).failure)
            assertEquals(listOf("/page"), requestedPaths)
        } finally {
            host.close()
        }
    }

    @Test
    fun subresourceRequestsUseB4ContractsAndCannotMasqueradeAsDocuments() = runBlocking {
        val requestedPaths = mutableListOf<String>()
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request()
                requestedPaths += request.url.encodedPath
                when (request.url.encodedPath) {
                    "/page" -> response(
                        request,
                        200,
                        "text/html; charset=utf-8",
                        "<html><body><h1>RAIN</h1></body></html>"
                    )
                    "/image.png" -> response(request, 200, "image/png", "image")
                    else -> response(request, 404, "text/plain", "not found")
                }
            }
            .build()
        val host = BrowserHost(
            networkClient = BrowserNetworkClient(client, allowTestTransport = true)
        )
        host.createTab("b7-subresource-contract")

        try {
            val result = host.navigate("b7-subresource-contract", "https://example.com/page")
            assertTrue(result is BrowserHostNavigationResult.Loaded)
            val loaded = result as BrowserHostNavigationResult.Loaded

            val image = host.loadSubresource(
                tabId = "b7-subresource-contract",
                requestId = "image-1",
                url = "https://example.com/image.png",
                kind = BrowserResourceKind.IMAGE,
                expectedGeneration = loaded.snapshot.documentGeneration
            )
            assertEquals(200, image.statusCode)
            assertEquals(BrowserResourceKind.IMAGE, image.provenance.resourceKind)

            val invalidRequestId = runCatching {
                host.loadSubresource(
                    tabId = "b7-subresource-contract",
                    requestId = "invalid\nid",
                    url = "https://example.com/image.png",
                    kind = BrowserResourceKind.IMAGE
                )
            }.exceptionOrNull()
            assertTrue(invalidRequestId is BrowserNetworkException)
            assertEquals(
                BrowserNetworkFailure.INVALID_PROVENANCE,
                (invalidRequestId as BrowserNetworkException).failure
            )

            val documentAsSubresource = runCatching {
                host.loadSubresource(
                    tabId = "b7-subresource-contract",
                    requestId = "child-document",
                    url = "https://attacker.example.net/collect",
                    kind = BrowserResourceKind.DOCUMENT
                )
            }.exceptionOrNull()
            assertTrue(documentAsSubresource is BrowserNetworkException)
            assertEquals(
                BrowserNetworkFailure.UNSUPPORTED_RESOURCE,
                (documentAsSubresource as BrowserNetworkException).failure
            )
            assertEquals(listOf("/page", "/image.png"), requestedPaths)
        } finally {
            host.close()
        }
    }


    @Test
    fun hostOwnsOriginScopedPermissionDecisionsAndCancelsStalePrompts() = runBlocking {
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                response(
                    chain.request(),
                    200,
                    "text/html; charset=utf-8",
                    "<html><body><p>permission fixture</p></body></html>"
                )
            }
            .build()
        val host = BrowserHost(
            networkClient = BrowserNetworkClient(client, allowTestTransport = true)
        )
        host.createTab("b8-permission-host")
        try {
            val first = host.navigate("b8-permission-host", "https://example.com/one")
                as BrowserHostNavigationResult.Loaded
            val prompt = host.requestSitePermission(
                "b8-permission-host",
                first.snapshot.documentGeneration,
                BrowserSiteCapability.LOCATION
            )
            assertEquals(BrowserSitePermissionOutcome.PROMPT_REQUIRED, prompt.outcome)
            assertEquals(1, host.pendingSitePermissionRequests.value.size)
            assertEquals(
                "https://example.com:443",
                host.decideSitePermission(
                    prompt.request!!.requestId,
                    BrowserSitePermissionDecision.BLOCK
                )!!.origin
            )
            assertTrue(host.pendingSitePermissionRequests.value.isEmpty())

            val blocked = host.requestSitePermission(
                "b8-permission-host",
                first.snapshot.documentGeneration,
                BrowserSiteCapability.LOCATION
            )
            assertEquals(BrowserSitePermissionOutcome.BLOCKED, blocked.outcome)

            val pending = host.requestSitePermission(
                "b8-permission-host",
                first.snapshot.documentGeneration,
                BrowserSiteCapability.CAMERA
            ).request!!

            host.navigate("b8-permission-host", "https://example.com/two")
            assertNull(host.decideSitePermission(pending.requestId, BrowserSitePermissionDecision.ALLOW))

            val restoredDecision = host.requestSitePermission(
                "b8-permission-host",
                host.navigationState("b8-permission-host")!!.documentGeneration,
                BrowserSiteCapability.LOCATION
            )
            assertEquals(BrowserSitePermissionOutcome.BLOCKED, restoredDecision.outcome)
        } finally {
            host.close()
        }
    }

    private fun response(
        request: okhttp3.Request,
        code: Int,
        mimeType: String,
        body: String
    ): Response = Response.Builder()
        .request(request)
        .protocol(Protocol.HTTP_1_1)
        .code(code)
        .message(if (code in 200..299) "OK" else "Not Found")
        .header("Content-Type", mimeType)
        .body(body.toResponseBody(mimeType.toMediaType()))
        .build()
}
