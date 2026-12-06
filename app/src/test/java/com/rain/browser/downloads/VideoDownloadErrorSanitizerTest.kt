package com.rain.browser.downloads

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoDownloadErrorSanitizerTest {
    @Test
    fun redactsSignedUrlsAndAuthorizationSecretsFromPersistableErrors() {
        val raw = "Transfer failed at https://media.example/video.mp4?token=top-secret&expires=123 Bearer bearer-secret"
        val sanitized = VideoDownloadErrorSanitizer.sanitize(raw)

        assertTrue(sanitized.contains("[source]"))
        assertFalse(sanitized.contains("top-secret"))
        assertFalse(sanitized.contains("expires=123"))
        assertFalse(sanitized.contains("bearer-secret"))
    }
}
