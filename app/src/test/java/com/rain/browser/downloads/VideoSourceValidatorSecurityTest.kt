package com.rain.browser.downloads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress
import java.net.ServerSocket

class VideoSourceValidatorSecurityTest {

    @Test
    fun onlineValidationRejectsPrivateAddressBeforeOpeningTheConnection() {
        assertThrows(IllegalArgumentException::class.java) {
            VideoSourceValidator.validate(
                "http://127.0.0.1/video.mp4",
                cancellation = MediaRequestCancellation()
            )
        }
    }

    @Test
    fun externalPlayerUrlValidationUsesTheSameCredentialAndPrivateAddressPolicy() {
        listOf(
            "https://media.example/video.mp4?token=private",
            "http://127.0.0.1/video.mp4"
        ).forEach { url ->
            org.junit.Assert.assertThrows(MediaSourceSecurityException::class.java) {
                VideoSourceValidator.validateExternalSourceUrl(url)
            }
        }
    }

    @Test
    fun externalPlayerPreflightRejectsWebPagesAndDashResponses() {
        listOf(
            "text/html; charset=utf-8",
            "application/xhtml+xml",
            "application/dash+xml",
            "application/json"
        ).forEach { contentType ->
            org.junit.Assert.assertFalse(
                VideoSourceValidator.isExternalContentTypeAllowed(contentType)
            )
        }
        org.junit.Assert.assertTrue(
            VideoSourceValidator.isExternalContentTypeAllowed("video/mp4")
        )
        org.junit.Assert.assertTrue(
            VideoSourceValidator.isExternalContentTypeAllowed("application/octet-stream")
        )
        org.junit.Assert.assertFalse(
            VideoSourceValidator.isExternalContentTypeAllowed("text/plain; charset=utf-8")
        )
        org.junit.Assert.assertFalse(
            VideoSourceValidator.isExternalContentTypeAllowed("application/vnd.apple.mpegurl")
        )
        org.junit.Assert.assertFalse(
            VideoSourceValidator.isExternalPlaylistPrefixAllowed("#EXTM3U\\n#EXT-X-VERSION:3".toByteArray())
        )
        org.junit.Assert.assertTrue(
            VideoSourceValidator.isExternalPlaylistPrefixAllowed("ftyp".toByteArray())
        )
        listOf(
            "<!doctype html><html>".toByteArray(),
            "<?xml version='1.0'?>".toByteArray(),
            "{\"error\":\"unauthorized\"}".toByteArray(),
            "[{\"error\":true}]".toByteArray()
        ).forEach { prefix ->
            org.junit.Assert.assertFalse(
                VideoSourceValidator.isExternalResponsePrefixAllowed(prefix)
            )
        }
        org.junit.Assert.assertTrue(
            VideoSourceValidator.isExternalResponsePrefixAllowed("ftyp".toByteArray())
        )
        org.junit.Assert.assertFalse(
            VideoSourceValidator.isExternalResponsePrefixAllowed(byteArrayOf())
        )
    }

    @Test
    fun acceptsSignedMediaQueryWhenTheResolvedHostIsOtherwiseAllowed() {
        val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))
        val payload = ByteArray(32).also { "ftyp".toByteArray().copyInto(it, 4) }
        val serverThread = Thread {
            server.accept().use { socket ->
                socket.soTimeout = 5_000
                val reader = socket.getInputStream().bufferedReader()
                while (reader.readLine().isNotEmpty()) Unit
                val headers = "HTTP/1.1 206 Partial Content\\r\\n" +
                    "Content-Type: video/mp4\\r\\n" +
                    "Content-Range: bytes 0-31/32\\r\\n" +
                    "Content-Length: 32\\r\\n" +
                    "Connection: close\\r\\n\\r\\n"
                socket.getOutputStream().apply {
                    write(headers.toByteArray())
                    write(payload)
                    flush()
                }
            }
        }.apply { isDaemon = true; start() }

        try {
            val signedUrl = "http://127.0.0.1:${server.localPort}/video.mp4?hdnea=opaque-signature&expires=123"
            val result = VideoSourceValidator.validate(
                signedUrl,
                allowLoopbackForTests = true
            )
            assertTrue(result.finalUrl.contains("hdnea=opaque-signature"))
            assertEquals("video/mp4", result.mimeType)
        } finally {
            server.close()
            serverThread.join(1_000)
        }
    }

}
