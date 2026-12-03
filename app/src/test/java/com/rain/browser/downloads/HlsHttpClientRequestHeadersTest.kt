package com.rain.browser.downloads

import android.net.Uri
import androidx.media3.datasource.DataSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@RunWith(RobolectricTestRunner::class)
class HlsHttpClientRequestHeadersTest {
    @Test
    fun appliesRefererOnlyToSameOriginMediaRequests() {
        val referer = mapOf("Referer" to "https://media.example/")
        val sameOrigin = DataSpec(Uri.parse("https://media.example/master.m3u8"))
        val crossOrigin = DataSpec(Uri.parse("https://cdn.example/segment.ts"))

        val sameOriginRequest = HlsHttpClient.applyPlaybackRequestHeaders(sameOrigin, referer)
        val crossOriginRequest = HlsHttpClient.applyPlaybackRequestHeaders(crossOrigin, referer)

        assertEquals("https://media.example/", sameOriginRequest.httpRequestHeaders["Referer"])
        assertFalse(crossOriginRequest.httpRequestHeaders.keys.any { it.equals("Referer", true) })
    }

    @Test
    fun removesSensitiveHeadersAlreadyPresentInDataSpec() {
        val request = DataSpec(Uri.parse("https://media.example/video.mp4"))
            .withAdditionalHeaders(
                mapOf(
                    "Accept" to "video/*",
                    "Cookie" to "session=private",
                    "Authorization" to "Bearer private",
                    "X-Api-Key" to "private",
                    "X-Custom-Auth" to "private"
                )
            )

        val resolved = HlsHttpClient.applyPlaybackRequestHeaders(request, emptyMap())

        assertEquals("video/*", resolved.httpRequestHeaders["Accept"])
        assertTrue(resolved.httpRequestHeaders.keys.none {
            it.equals("Cookie", true) ||
                it.equals("Authorization", true) ||
                it.equals("X-Api-Key", true) ||
                it.equals("X-Custom-Auth", true)
        })
    }
}
