package com.rain.browser.browser.engine.ipc

/**
 * Terminal status codes returned by the bounded PFD stream fixture.
 */
object RendererStreamStatus {
    const val COMPLETE = 0
    const val TOO_LARGE = 1
    const val IO_ERROR = 2
    const val CANCELLED = 3
    const val BUSY = 4
    const val INVALID_REQUEST = 5
    const val TIMEOUT = 6
    const val RENDER_ERROR = 7

    const val MAX_STREAM_BYTES = 1 * 1024 * 1024
    const val MAX_STREAM_TIMEOUT_MILLIS = 60_000L
}
