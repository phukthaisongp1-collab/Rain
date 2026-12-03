package com.rain.browser.downloads

import okhttp3.Call
import java.io.InterruptedIOException
import java.net.HttpURLConnection
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/** Cancels the currently active validation request when a detection attempt expires. */
internal class MediaRequestCancellation {
    private val cancelled = AtomicBoolean(false)
    private val activeCall = AtomicReference<Call?>(null)
    private val activeConnection = AtomicReference<HttpURLConnection?>(null)

    val isCancelled: Boolean
        get() = cancelled.get()

    fun throwIfCancelled() {
        if (cancelled.get() || Thread.currentThread().isInterrupted) {
            throw InterruptedIOException("Media request was cancelled.")
        }
    }

    fun register(call: Call) {
        activeCall.set(call)
        if (cancelled.get()) call.cancel()
    }

    fun clear(call: Call) {
        activeCall.compareAndSet(call, null)
    }

    fun register(connection: HttpURLConnection) {
        activeConnection.set(connection)
        if (cancelled.get()) connection.disconnect()
    }

    fun clear(connection: HttpURLConnection) {
        activeConnection.compareAndSet(connection, null)
    }

    fun cancel() {
        if (!cancelled.compareAndSet(false, true)) return
        activeCall.getAndSet(null)?.cancel()
        activeConnection.getAndSet(null)?.disconnect()
    }
}
