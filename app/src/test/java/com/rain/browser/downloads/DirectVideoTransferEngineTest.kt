package com.rain.browser.downloads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicReference

class DirectVideoTransferEngineTest {



    @Test
    fun rejectsHttpsToHttpRedirectDowngrade() {
        val engine = DirectVideoTransferEngine(allowLoopbackForTests = true)

        assertThrows(RedirectRejectedException::class.java) {
            engine.resolveRedirect(
                currentUrl = "https://localhost/video.mp4",
                location = "http://localhost/video.mp4"
            )
        }
    }

    @Test
    fun metadataProbeValidatesMimeBeforeTransferDestinationIsSelected() {
        val payload = mp4Payload()
        val server = startServer(response(200, payload, "video/mp4", "ETag: \"probe-v1\"\r\n"))
        try {
            val metadata = DirectVideoTransferEngine(allowLoopbackForTests = true).probe(
                sourceUrl = server.url + "/signed-resource?sig=opaque",
                userAgent = "RAIN Probe Test",
                cancellation = MediaRequestCancellation()
            )
            assertEquals("video/mp4", metadata.mimeType)
            assertEquals(payload.size.toLong(), metadata.contentLength)
            assertEquals("\"probe-v1\"", metadata.etag)
            assertTrue(server.request.get().contains("Range: bytes=0-375"))
            assertTrue(server.request.get().contains("User-Agent: RAIN Probe Test"))
        } finally {
            server.close()
        }
    }

    @Test
    fun downloadsSignedDirectVideoToManagedStagingFile() {
        val payload = mp4Payload()
        val server = startServer(response(200, payload, "video/mp4", "ETag: \"v1\"\r\n"))
        val directory = Files.createTempDirectory("rain-direct-video").toFile()
        try {
            val staging = File(directory, "video.mp4.part")
            val result = DirectVideoTransferEngine(allowLoopbackForTests = true).transfer(
                sourceUrl = "${server.url}/video.mp4?sig=opaque&expires=123",
                stagingFile = staging,
                managedDirectory = directory,
                expectedMimeType = "video/mp4",
                cancellation = MediaRequestCancellation()
            )

            assertEquals(payload.size.toLong(), result.bytesWritten)
            assertEquals(payload.size.toLong(), result.totalBytes)
            assertEquals("video/mp4", result.mimeType)
            assertTrue(staging.isFile)
            assertEquals("v1", result.etag.trim('"'))
            assertTrue(server.request.get().contains("sig=opaque"))
        } finally {
            server.close()
            directory.deleteRecursively()
        }
    }

    @Test
    fun resumesOnlyWithMatchingRangeAndValidator() {
        val payload = mp4Payload()
        val partial = payload.copyOfRange(16, 32)
        val server = startServer(response(
            206,
            partial,
            "video/mp4",
            "Content-Range: bytes 16-31/32\r\nETag: \"v1\"\r\n"
        ))
        val directory = Files.createTempDirectory("rain-direct-resume").toFile()
        try {
            val staging = File(directory, "video.mp4.part").apply {
                writeBytes(payload.copyOfRange(0, 16))
            }
            val result = DirectVideoTransferEngine(allowLoopbackForTests = true).transfer(
                sourceUrl = server.url + "/video.mp4",
                stagingFile = staging,
                managedDirectory = directory,
                expectedMimeType = "video/mp4",
                resumeOffset = 16L,
                previousEtag = "\"v1\"",
                cancellation = MediaRequestCancellation()
            )

            assertEquals(32L, result.bytesWritten)
            assertTrue(server.request.get().contains("Range: bytes=16-"))
            assertTrue(server.request.get().contains("If-Range: \"v1\""))
            assertTrue(staging.readBytes().contentEquals(payload))
        } finally {
            server.close()
            directory.deleteRecursively()
        }
    }

    @Test
    fun restartsFromZeroWhenServerIgnoresRangeAndReturns200() {
        val payload = mp4Payload()
        val server = startServer(response(200, payload, "video/mp4", "ETag: \"v2\"\r\n"))
        val directory = Files.createTempDirectory("rain-direct-restart").toFile()
        try {
            val staging = File(directory, "video.mp4.part").apply {
                writeBytes(ByteArray(16) { 0x01 })
            }
            val result = DirectVideoTransferEngine(allowLoopbackForTests = true).transfer(
                sourceUrl = server.url + "/video.mp4",
                stagingFile = staging,
                managedDirectory = directory,
                expectedMimeType = "video/mp4",
                resumeOffset = 16L,
                previousEtag = "v1",
                cancellation = MediaRequestCancellation()
            )

            assertEquals(32L, result.bytesWritten)
            assertTrue(staging.readBytes().contentEquals(payload))
        } finally {
            server.close()
            directory.deleteRecursively()
        }
    }

    @Test
    fun stripsCookieAndAuthorizationOnCrossOriginRedirect() {
        val payload = mp4Payload()
        val destination = startServer(response(200, payload, "video/mp4"))
        val redirect = startServer(
            "HTTP/1.1 302 Found\r\nLocation: ${destination.url}/video.mp4\r\n" +
                "Content-Length: 0\r\nConnection: close\r\n\r\n"
        )
        val directory = Files.createTempDirectory("rain-direct-redirect").toFile()
        try {
            val context = AuthorizedMediaRequestContext.create(
                pageUrl = redirect.url + "/watch",
                mediaUrl = redirect.url + "/video.mp4",
                candidateFingerprint = "candidate-1",
                tabId = "tab-1",
                cookieHeader = "session=secret",
                observedRequestUrl = redirect.url + "/video.mp4",
                observedAuthorization = "Bearer secret",
                userAgent = "RAIN Test Agent"
            )
            DirectVideoTransferEngine(allowLoopbackForTests = true).transfer(
                sourceUrl = redirect.url + "/video.mp4",
                stagingFile = File(directory, "video.mp4.part"),
                managedDirectory = directory,
                expectedMimeType = "video/mp4",
                requestContext = context,
                cancellation = MediaRequestCancellation()
            )

            val sourceRequest = redirect.request.get()
            assertTrue(sourceRequest.contains("Cookie: session=secret"))
            assertTrue(sourceRequest.contains("Authorization: Bearer secret"))
            assertTrue(sourceRequest.contains("Referer: ${redirect.url}/"))
            val destinationRequest = destination.request.get()
            assertFalse(destinationRequest.contains("Cookie:"))
            assertFalse(destinationRequest.contains("Authorization:"))
            assertTrue(destinationRequest.contains("User-Agent: RAIN Test Agent"))
        } finally {
            redirect.close()
            destination.close()
            directory.deleteRecursively()
        }
    }


    @Test
    fun permanentlyStripsOriginBoundHeadersAfterCrossOriginRedirectEvenWhenRedirectReturns() {
        val payload = mp4Payload()
        lateinit var serverB: TestServer
        val serverA = startServerSequence { _ ->
            listOf(
                "HTTP/1.1 302 Found\r\nLocation: ${serverB.url}/video.mp4\r\n" +
                    "Content-Length: 0\r\nConnection: close\r\n\r\n",
                response(200, payload, "video/mp4").decodeToString()
            )
        }
        serverB = startServer(
            "HTTP/1.1 302 Found\r\nLocation: ${serverA.url}/final.mp4\r\n" +
                "Content-Length: 0\r\nConnection: close\r\n\r\n"
        )
        val directory = Files.createTempDirectory("rain-direct-redirect-return").toFile()
        try {
            val context = AuthorizedMediaRequestContext.create(
                pageUrl = serverA.url + "/watch",
                mediaUrl = serverA.url + "/video.mp4",
                candidateFingerprint = "candidate-redirect-return",
                tabId = "tab-redirect-return",
                cookieHeader = "session=secret",
                observedRequestUrl = serverA.url + "/video.mp4",
                observedAuthorization = "Bearer secret",
                userAgent = "RAIN Test Agent"
            )

            DirectVideoTransferEngine(allowLoopbackForTests = true).transfer(
                sourceUrl = serverA.url + "/video.mp4",
                stagingFile = File(directory, "video.mp4.part"),
                managedDirectory = directory,
                expectedMimeType = "video/mp4",
                requestContext = context,
                cancellation = MediaRequestCancellation()
            )

            val requestsToA = serverA.request.get().split("\\n---REQUEST---\\n")
            assertEquals(2, requestsToA.size)
            assertTrue(requestsToA[0].contains("Cookie: session=secret"))
            assertTrue(requestsToA[0].contains("Authorization: Bearer secret"))
            assertTrue(requestsToA[0].contains("Referer: ${serverA.url}/"))
            assertFalse(requestsToA[1].contains("Cookie:"))
            assertFalse(requestsToA[1].contains("Authorization:"))
            assertFalse(requestsToA[1].contains("Referer:"))
            assertFalse(serverB.request.get().contains("Cookie:"))
            assertFalse(serverB.request.get().contains("Authorization:"))
        } finally {
            serverA.close()
            serverB.close()
            directory.deleteRecursively()
        }
    }

    @Test
    fun followsSameOriginRedirectAndKeepsAuthorizedRequestContext() {
        val payload = mp4Payload()
        val server = startServerSequence { url ->
            listOf(
                "HTTP/1.1 302 Found\r\nLocation: $url/final.mp4\r\n" +
                    "Content-Length: 0\r\nConnection: close\r\n\r\n",
                response(200, payload, "video/mp4").decodeToString()
            )
        }
        val directory = Files.createTempDirectory("rain-direct-same-origin-redirect").toFile()
        try {
            val context = AuthorizedMediaRequestContext.create(
                pageUrl = server.url + "/watch",
                mediaUrl = server.url + "/video.mp4",
                candidateFingerprint = "same-origin-redirect",
                tabId = "same-origin-tab",
                cookieHeader = "session=same-origin",
                userAgent = "RAIN Test Agent"
            )
            val result = DirectVideoTransferEngine(allowLoopbackForTests = true).transfer(
                sourceUrl = server.url + "/video.mp4",
                stagingFile = File(directory, "video.mp4.part"),
                managedDirectory = directory,
                expectedMimeType = "video/mp4",
                requestContext = context,
                cancellation = MediaRequestCancellation()
            )

            assertEquals(payload.size.toLong(), result.bytesWritten)
            val requests = server.request.get().split("\\n---REQUEST---\\n")
            assertEquals(2, requests.size)
            assertTrue(requests.all { it.contains("Cookie: session=same-origin") })
        } finally {
            server.close()
            directory.deleteRecursively()
        }
    }

    @Test
    fun rejectsRedirectChainThatExceedsConfiguredLimit() {
        val server = startServerSequence { url ->
            (0..5).map { index ->
                "HTTP/1.1 302 Found\r\nLocation: $url/redirect-$index\r\n" +
                    "Content-Length: 0\r\nConnection: close\r\n\r\n"
            }
        }
        try {
            assertThrows(java.io.IOException::class.java) {
                DirectVideoTransferEngine(allowLoopbackForTests = true).probe(
                    sourceUrl = server.url + "/start.mp4",
                    cancellation = MediaRequestCancellation()
                )
            }
            assertEquals(6, server.request.get().split("\\n---REQUEST---\\n").size)
        } finally {
            server.close()
        }
    }

    @Test
    fun mapsAuthorizationAndExpiredHttpResponsesWithoutBypass() {
        listOf(401, 403).forEach { code ->
            val server = startServer("HTTP/1.1 $code Unauthorized\r\nContent-Length: 0\r\nConnection: close\r\n\r\n")
            val directory = Files.createTempDirectory("rain-direct-auth-$code").toFile()
            try {
                assertThrows(AuthorizationRequiredException::class.java) {
                    DirectVideoTransferEngine(allowLoopbackForTests = true).transfer(
                        sourceUrl = server.url + "/video.mp4",
                        stagingFile = File(directory, "video.mp4.part"),
                        managedDirectory = directory,
                        expectedMimeType = "video/mp4",
                        cancellation = MediaRequestCancellation()
                    )
                }
            } finally {
                server.close()
                directory.deleteRecursively()
            }
        }

        listOf(404, 410).forEach { code ->
            val server = startServer("HTTP/1.1 $code Gone\r\nContent-Length: 0\r\nConnection: close\r\n\r\n")
            val directory = Files.createTempDirectory("rain-direct-expired-$code").toFile()
            try {
                assertThrows(SourceExpiredException::class.java) {
                    DirectVideoTransferEngine(allowLoopbackForTests = true).transfer(
                        sourceUrl = server.url + "/video.mp4",
                        stagingFile = File(directory, "video.mp4.part"),
                        managedDirectory = directory,
                        expectedMimeType = "video/mp4",
                        cancellation = MediaRequestCancellation()
                    )
                }
            } finally {
                server.close()
                directory.deleteRecursively()
            }
        }
    }

    @Test
    fun rejects416ResumeAndNeverTreatsItAsCompleted() {
        val server = startServer(
            "HTTP/1.1 416 Range Not Satisfiable\r\nContent-Range: bytes */32\r\n" +
                "Content-Length: 0\r\nConnection: close\r\n\r\n"
        )
        val directory = Files.createTempDirectory("rain-direct-416").toFile()
        try {
            val staging = File(directory, "video.mp4.part").apply { writeBytes(ByteArray(16)) }
            assertThrows(ResumeRejectedException::class.java) {
                DirectVideoTransferEngine(allowLoopbackForTests = true).transfer(
                    sourceUrl = server.url + "/video.mp4",
                    stagingFile = staging,
                    managedDirectory = directory,
                    expectedMimeType = "video/mp4",
                    resumeOffset = 16L,
                    previousEtag = "\"v1\"",
                    cancellation = MediaRequestCancellation()
                )
            }
            assertEquals(16L, staging.length())
        } finally {
            server.close()
            directory.deleteRecursively()
        }
    }


    @Test
    fun reconciles416OnlyWhenLocalSizeAndValidatorProveTheFileIsComplete() {
        val payload = mp4Payload()
        val server = startServer(
            "HTTP/1.1 416 Range Not Satisfiable\r\n" +
                "Content-Range: bytes */\${payload.size}\r\n" +
                "Content-Type: video/mp4\r\n" +
                "ETag: \"v1\"\r\n" +
                "Content-Length: 0\r\nConnection: close\r\n\r\n"
        )
        val directory = Files.createTempDirectory("rain-direct-416-complete").toFile()
        try {
            val staging = File(directory, "video.mp4.part").apply { writeBytes(payload) }
            val result = DirectVideoTransferEngine(allowLoopbackForTests = true).transfer(
                sourceUrl = server.url + "/video.mp4",
                stagingFile = staging,
                managedDirectory = directory,
                expectedMimeType = "video/mp4",
                resumeOffset = payload.size.toLong(),
                previousEtag = "\"v1\"",
                cancellation = MediaRequestCancellation()
            )

            assertEquals(payload.size.toLong(), result.bytesWritten)
            assertEquals(payload.size.toLong(), result.totalBytes)
            assertEquals(payload.size.toLong(), staging.length())
            assertEquals("\"v1\"", result.etag)
        } finally {
            server.close()
            directory.deleteRecursively()
        }
    }

    @Test
    fun rejectsMalformedContentRangeBeforeAppendingResumeBytes() {
        val payload = mp4Payload().copyOfRange(16, 32)
        val server = startServer(response(
            206,
            payload,
            "video/mp4",
            "Content-Range: bytes malformed/32\r\nETag: \"v1\"\r\n"
        ))
        val directory = Files.createTempDirectory("rain-direct-malformed-range").toFile()
        try {
            val staging = File(directory, "video.mp4.part").apply {
                writeBytes(mp4Payload().copyOfRange(0, 16))
            }
            assertThrows(java.io.IOException::class.java) {
                DirectVideoTransferEngine(allowLoopbackForTests = true).transfer(
                    sourceUrl = server.url + "/video.mp4",
                    stagingFile = staging,
                    managedDirectory = directory,
                    expectedMimeType = "video/mp4",
                    resumeOffset = 16L,
                    previousEtag = "\"v1\"",
                    cancellation = MediaRequestCancellation()
                )
            }
            assertEquals(16L, staging.length())
        } finally {
            server.close()
            directory.deleteRecursively()
        }
    }

    @Test
    fun rejectsChangedEtagWhenResumingPartialVideo() {
        val payload = mp4Payload().copyOfRange(16, 32)
        val server = startServer(response(
            206,
            payload,
            "video/mp4",
            "Content-Range: bytes 16-31/32\r\nETag: \"v2\"\r\n"
        ))
        val directory = Files.createTempDirectory("rain-direct-changed-etag").toFile()
        try {
            val staging = File(directory, "video.mp4.part").apply {
                writeBytes(mp4Payload().copyOfRange(0, 16))
            }
            assertThrows(ResumeRejectedException::class.java) {
                DirectVideoTransferEngine(allowLoopbackForTests = true).transfer(
                    sourceUrl = server.url + "/video.mp4",
                    stagingFile = staging,
                    managedDirectory = directory,
                    expectedMimeType = "video/mp4",
                    resumeOffset = 16L,
                    previousEtag = "\"v1\"",
                    cancellation = MediaRequestCancellation()
                )
            }
            assertEquals(16L, staging.length())
        } finally {
            server.close()
            directory.deleteRecursively()
        }
    }

    @Test
    fun cancellationDuringTransferStopsFurtherFileWritesAndCannotSucceed() {
        val payload = ByteArray(32 * 1024).also {
            "ftyp".toByteArray().copyInto(it, 4)
        }
        val server = startServer(response(200, payload, "video/mp4"))
        val directory = Files.createTempDirectory("rain-direct-cancel").toFile()
        val cancellation = MediaRequestCancellation()
        try {
            val staging = File(directory, "video.mp4.part")
            var bytesAtCancellation = -1L
            assertThrows(java.io.InterruptedIOException::class.java) {
                DirectVideoTransferEngine(allowLoopbackForTests = true).transfer(
                    sourceUrl = server.url + "/video.mp4",
                    stagingFile = staging,
                    managedDirectory = directory,
                    expectedMimeType = "video/mp4",
                    cancellation = cancellation
                ) { bytes, _, _, _ ->
                    if (bytesAtCancellation < 0L) {
                        bytesAtCancellation = bytes
                        cancellation.cancel()
                    }
                }
            }

            assertTrue(bytesAtCancellation > 0L)
            assertEquals(bytesAtCancellation, staging.length())
            assertTrue(staging.length() < payload.size.toLong())
        } finally {
            server.close()
            directory.deleteRecursively()
        }
    }

    @Test
    fun interruptedResponseCannotReturnSuccessfulTransferResult() {
        val payload = mp4Payload()
        val rawResponse = (
            "HTTP/1.1 200 OK\r\n" +
                "Content-Type: video/mp4\r\n" +
                "Content-Length: ${payload.size + 16}\r\n" +
                "Connection: close\r\n\r\n"
            ).toByteArray() + payload
        val server = startServer(rawResponse)
        val directory = Files.createTempDirectory("rain-direct-interrupted").toFile()
        try {
            val staging = File(directory, "video.mp4.part")
            assertThrows(java.io.IOException::class.java) {
                DirectVideoTransferEngine(allowLoopbackForTests = true).transfer(
                    sourceUrl = server.url + "/video.mp4",
                    stagingFile = staging,
                    managedDirectory = directory,
                    expectedMimeType = "video/mp4",
                    cancellation = MediaRequestCancellation()
                )
            }
            assertTrue(staging.isFile)
            assertTrue(staging.length() < payload.size + 16L)
        } finally {
            server.close()
            directory.deleteRecursively()
        }
    }

    @Test
    fun rejectsPrivateNetworkSourceBeforeOpeningConnection() {
        val server = startServer(response(200, mp4Payload(), "video/mp4"))
        try {
            assertThrows(IllegalArgumentException::class.java) {
                DirectVideoTransferEngine().probe(
                    sourceUrl = server.url + "/video.mp4",
                    cancellation = MediaRequestCancellation()
                )
            }
            assertTrue(server.request.get().isEmpty())
        } finally {
            server.close()
        }
    }

    @Test
    fun rejectsTruncatedContentLengthDuringMetadataProbe() {
        val payload = mp4Payload()
        val rawResponse = (
            "HTTP/1.1 200 OK\r\n" +
                "Content-Type: video/mp4\r\n" +
                "Content-Length: ${payload.size + 16}\r\n" +
                "Connection: close\r\n\r\n"
            ).toByteArray() + payload
        val server = startServer(rawResponse)
        try {
            assertThrows(java.io.IOException::class.java) {
                DirectVideoTransferEngine(allowLoopbackForTests = true).probe(
                    sourceUrl = server.url + "/video.mp4",
                    cancellation = MediaRequestCancellation()
                )
            }
        } finally {
            server.close()
        }
    }

    @Test
    fun rejectsHtmlPayloadDisguisedAsGenericBinary() {
        val html = "<html><body>not a video payload</body></html>".toByteArray()
        val server = startServer(response(200, html, "application/octet-stream"))
        val directory = Files.createTempDirectory("rain-direct-html").toFile()
        try {
            assertThrows(java.io.IOException::class.java) {
                DirectVideoTransferEngine(allowLoopbackForTests = true).transfer(
                    sourceUrl = server.url + "/video.mp4",
                    stagingFile = File(directory, "video.mp4.part"),
                    managedDirectory = directory,
                    expectedMimeType = "video/mp4",
                    cancellation = MediaRequestCancellation()
                )
            }
        } finally {
            server.close()
            directory.deleteRecursively()
        }
    }

    private data class TestServer(
        val url: String,
        val request: AtomicReference<String>,
        private val socket: ServerSocket,
        private val thread: Thread
    ) {
        fun close() {
            runCatching { socket.close() }
            runCatching { thread.join(1_000L) }
        }
    }

    private fun startServer(rawResponse: String): TestServer =
        startServer(rawResponse.toByteArray())

    private fun startServerSequence(responseFactory: (String) -> List<String>): TestServer {
        val socket = ServerSocket(0, 2, InetAddress.getByName("127.0.0.1"))
        val url = "http://127.0.0.1:${socket.localPort}"
        val request = AtomicReference("")
        val thread = Thread {
            runCatching {
                val capturedRequests = mutableListOf<String>()
                val rawResponses = mutableListOf<String>()
                socket.accept().use { client ->
                    client.soTimeout = 5_000
                    val reader = client.getInputStream().bufferedReader()
                    val lines = mutableListOf<String>()
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                        lines += line
                    }
                    capturedRequests += lines.joinToString("\\n")
                    request.set(capturedRequests.joinToString("\\n---REQUEST---\\n"))
                    rawResponses += responseFactory(url)
                    require(rawResponses.isNotEmpty())
                    client.getOutputStream().apply {
                        write(rawResponses.first().toByteArray())
                        flush()
                    }
                }
                for (index in 1 until rawResponses.size) {
                    socket.accept().use { client ->
                        client.soTimeout = 5_000
                        val reader = client.getInputStream().bufferedReader()
                        val lines = mutableListOf<String>()
                        while (true) {
                            val line = reader.readLine() ?: break
                            if (line.isEmpty()) break
                            lines += line
                        }
                        capturedRequests += lines.joinToString("\\n")
                        request.set(capturedRequests.joinToString("\\n---REQUEST---\\n"))
                        client.getOutputStream().apply {
                            write(rawResponses[index].toByteArray())
                            flush()
                        }
                    }
                }
            }
        }.apply { isDaemon = true; start() }
        return TestServer(url, request, socket, thread)
    }

    private fun startServer(rawResponse: ByteArray): TestServer {
        val socket = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        val request = AtomicReference("")
        val thread = Thread {
            runCatching {
                socket.accept().use { client ->
                    client.soTimeout = 5_000
                    val reader = client.getInputStream().bufferedReader()
                    val lines = mutableListOf<String>()
                    while (true) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                        lines += line
                    }
                    request.set(lines.joinToString("\n"))
                    client.getOutputStream().apply {
                        write(rawResponse)
                        flush()
                    }
                }
            }
        }.apply { isDaemon = true; start() }
        return TestServer("http://127.0.0.1:${socket.localPort}", request, socket, thread)
    }

    private fun response(
        status: Int,
        body: ByteArray,
        mimeType: String,
        extraHeaders: String = ""
    ): ByteArray {
        val reason = if (status == 206) "Partial Content" else "OK"
        val headers = "HTTP/1.1 $status $reason\r\n" +
            "Content-Type: $mimeType\r\n" +
            "Content-Length: ${body.size}\r\n" +
            extraHeaders +
            "Connection: close\r\n\r\n"
        return headers.toByteArray() + body
    }

    private fun mp4Payload(): ByteArray =
        ByteArray(32).also { "ftyp".toByteArray().copyInto(it, 4) }
}
