package com.rain.browser.downloads

import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URL

class MediaRequestCancellationTest {
    @Test
    fun cancelsRegisteredOkHttpCallAndFutureCalls() {
        val cancellation = MediaRequestCancellation()
        val call = OkHttpClient().newCall(
            Request.Builder().url("https://media.example/video.mp4").build()
        )
        cancellation.register(call)
        cancellation.cancel()
        assertTrue(call.isCanceled())
        assertTrue(cancellation.isCancelled)

        val lateCall = OkHttpClient().newCall(
            Request.Builder().url("https://media.example/late.mp4").build()
        )
        cancellation.register(lateCall)
        assertTrue(lateCall.isCanceled())
    }

    @Test
    fun disconnectsRegisteredHttpUrlConnection() {
        val cancellation = MediaRequestCancellation()
        val connection = TrackingConnection(URL("https://media.example/video.mp4"))
        cancellation.register(connection)
        assertFalse(connection.disconnected)
        cancellation.cancel()
        assertTrue(connection.disconnected)
    }

    private class TrackingConnection(url: URL) : HttpURLConnection(url) {
        var disconnected = false
            private set

        override fun disconnect() {
            disconnected = true
        }

        override fun usingProxy(): Boolean = false

        override fun connect() = Unit
    }
}
