package com.rain.browser.downloads

import okhttp3.Call
import java.io.InterruptedIOException
import java.net.HttpURLConnection
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/** Cancels the currently active validation request when a detection attempt expires. */
internal class MediaRequestCancellation {
    private val gate = Any()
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
        synchronized(gate) {
            if (cancelled.get()) {
                call.cancel()
            } else {
                activeCall.set(call)
            }
        }
    }

    fun clear(call: Call) {
        synchronized(gate) {
            activeCall.compareAndSet(call, null)
        }
    }

    fun register(connection: HttpURLConnection) {
        synchronized(gate) {
            if (cancelled.get()) {
                connection.disconnect()
            } else {
                activeConnection.set(connection)
            }
        }
    }

    fun clear(connection: HttpURLConnection) {
        synchronized(gate) {
            activeConnection.compareAndSet(connection, null)
        }
    }

    /**
     * Serializes each file write with cancellation. Once cancel() returns,
     * no later write action can pass this gate.
     */
    fun runIfActive(action: () -> Unit) {
        synchronized(gate) {
            throwIfCancelled()
            action()
        }
    }

    fun cancel() {
        synchronized(gate) {
            if (!cancelled.compareAndSet(false, true)) return
            activeCall.getAndSet(null)?.cancel()
            activeConnection.getAndSet(null)?.disconnect()
        }
    }
}
