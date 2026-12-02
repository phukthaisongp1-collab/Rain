package com.rain.browser.downloads

import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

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
            "{\\"error\\":\\"unauthorized\\"}".toByteArray(),
            "[{\\"error\\":true}]".toByteArray()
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
    fun rejectsSensitiveAndSignedQueryParametersBeforeOpeningTheConnection() {
        val blockedUrls = listOf(
            "http://localhost/video.mp4?hdnea=secret",
            "http://localhost/video.mp4?hdnts=secret",
            "http://localhost/video.mp4?jwt=secret",
            "http://localhost/video.mp4?x-amz-signature=secret",
            "http://localhost/video.mp4?custom_token=secret",
            "http://localhost/video.mp4?access%5Ftoken=secret",
            "http://localhost/video.mp4?customSignature=secret"
        )

        blockedUrls.forEach { url ->
            assertThrows(IllegalArgumentException::class.java) {
                VideoSourceValidator.validate(url, allowLoopbackForTests = true)
            }
        }
    }

}
