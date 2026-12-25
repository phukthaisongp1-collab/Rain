package com.rain.browser.engine.browserhost

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.rain.browser.engine.renderer.RendererFrameEnvelope
import com.rain.browser.engine.renderer.RendererListener
import com.rain.browser.engine.renderer.RendererSupervisor
import com.rain.browser.engine.renderer.singto.CpuSoftwareRasterizer
import com.rain.browser.engine.renderer.singto.DisplayList
import com.rain.browser.engine.renderer.singto.RasterFrame
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class BrowserRendererException(message: String) : IOException(message)

/**
 * Suspend adapter for the existing B3 RendererSupervisor.
 *
 * Process binding, protocol sequencing, cancellation, PFD ownership, and bounded restart remain
 * exclusively owned by RendererSupervisor. This adapter only bridges its listener callbacks.
 */
class BrowserRendererBridge(context: Context) : AutoCloseable {
    companion object {
        private const val CONNECT_TIMEOUT_MS = 10_000L
        private const val FRAME_RESPONSE_TIMEOUT_MS = 20_000L
        private const val FRAME_READ_TIMEOUT_MS = 15_000L
        private const val CANCEL_ACK_TIMEOUT_MS = 10_000L
    }

    private val lock = Any()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val renderMutex = Mutex()

    private var ready = false
    private var bindRequested = false
    private var closed = false
    private var terminalFailure: String? = null
    private var readyContinuation: CancellableContinuation<Unit>? = null
    private var frameContinuation: CancellableContinuation<RendererFrameEnvelope>? = null
    private var pendingCancellation: CompletableDeferred<Unit>? = null

    private val supervisor = RendererSupervisor(
        context.applicationContext,
        object : RendererListener {
            override fun onReady(generation: Long) {
                val continuation = synchronized(lock) {
                    if (closed) return@synchronized null
                    ready = true
                    bindRequested = true
                    terminalFailure = null
                    readyContinuation.also { readyContinuation = null }
                }
                if (continuation?.isActive == true) continuation.resume(Unit)
            }

            override fun onPong(generation: Long) = Unit

            override fun onUnavailable(generation: Long, reason: String) {
                val pending = synchronized(lock) {
                    ready = false
                    terminalFailure = reason
                    val readyWaiter = readyContinuation
                    val frameWaiter = frameContinuation
                    val cancelWaiter = pendingCancellation
                    readyContinuation = null
                    frameContinuation = null
                    pendingCancellation = null
                    Triple(readyWaiter, frameWaiter, cancelWaiter)
                }
                val failure = BrowserRendererException("Renderer unavailable: " + reason.take(128))
                pending.first?.let {
                    if (it.isActive) it.resumeWithException(failure)
                }
                pending.second?.let {
                    if (it.isActive) it.resumeWithException(failure)
                }
                pending.third?.completeExceptionally(failure)
            }

            override fun onCancelAcknowledged(correlationId: String) {
                val pending = synchronized(lock) {
                    pendingCancellation.also { pendingCancellation = null }
                }
                pending?.complete(Unit)
            }

            override fun onFrame(requestId: String, frame: RendererFrameEnvelope) {
                val continuation = synchronized(lock) {
                    frameContinuation.also { frameContinuation = null }
                }
                if (continuation?.isActive == true) {
                    continuation.resume(frame) { _, value, _ -> value.close() }
                } else {
                    frame.close()
                }
            }
        }
    )

    suspend fun render(width: Int, height: Int, displayList: DisplayList): RasterFrame =
        renderMutex.withLock {
            try {
                withTimeout(CONNECT_TIMEOUT_MS) { ensureReady() }
                awaitPendingCancellation()
                val frame = withTimeout(FRAME_RESPONSE_TIMEOUT_MS) {
                    requestFrame(width, height, displayList)
                }
                try {
                    if (frame.width != width || frame.height != height) {
                        throw BrowserRendererException("Renderer frame dimensions do not match the request")
                    }
                    withTimeout(FRAME_READ_TIMEOUT_MS) {
                        withContext(Dispatchers.IO) { readFrame(frame) }
                    }
                } finally {
                    frame.close()
                }
            } catch (_: TimeoutCancellationException) {
                throw BrowserRendererException("Renderer operation timed out")
            }
        }

    private suspend fun ensureReady() {
        val state = synchronized(lock) {
            when {
                closed -> return@synchronized "CLOSED"
                ready -> return@synchronized "READY"
                terminalFailure != null -> return@synchronized "FAILED:" + terminalFailure
                else -> "WAIT"
            }
        }
        if (state == "READY") return
        if (state == "CLOSED") throw BrowserRendererException("Renderer bridge is closed")
        if (state.startsWith("FAILED:")) {
            throw BrowserRendererException("Renderer unavailable: " + state.removePrefix("FAILED:"))
        }

        val shouldBind = synchronized(lock) {
            if (bindRequested) false else {
                bindRequested = true
                true
            }
        }
        if (shouldBind) {
            val accepted = withContext(Dispatchers.Main.immediate) {
                if (synchronized(lock) { closed }) false else supervisor.bind()
            }
            if (!accepted) {
                synchronized(lock) { bindRequested = false }
                throw BrowserRendererException("Renderer binding could not be started")
            }
        }

        suspendCancellableCoroutine<Unit> { continuation ->
            val immediateFailure = synchronized(lock) {
                when {
                    closed -> "CLOSED"
                    ready -> "READY"
                    terminalFailure != null -> terminalFailure
                    else -> {
                        readyContinuation = continuation
                        null
                    }
                }
            }
            when {
                immediateFailure == "READY" -> continuation.resume(Unit)
                immediateFailure == "CLOSED" -> continuation.resumeWithException(
                    BrowserRendererException("Renderer bridge is closed")
                )
                immediateFailure != null -> continuation.resumeWithException(
                    BrowserRendererException("Renderer unavailable: " + immediateFailure.take(128))
                )
            }
            continuation.invokeOnCancellation {
                synchronized(lock) {
                    if (readyContinuation === continuation) readyContinuation = null
                }
            }
        }
    }

    private suspend fun requestFrame(
        width: Int,
        height: Int,
        displayList: DisplayList
    ): RendererFrameEnvelope = suspendCancellableCoroutine { continuation ->
        val failure = synchronized(lock) {
            when {
                closed -> "CLOSED"
                !ready -> terminalFailure ?: "NOT_READY"
                frameContinuation != null -> "FRAME_BUSY"
                else -> {
                    frameContinuation = continuation
                    null
                }
            }
        }
        if (failure != null) {
            continuation.resumeWithException(BrowserRendererException("Renderer request rejected: " + failure))
            return@suspendCancellableCoroutine
        }

        continuation.invokeOnCancellation {
            val acknowledgement = CompletableDeferred<Unit>()
            val shouldCancel = synchronized(lock) {
                if (frameContinuation === continuation) {
                    frameContinuation = null
                    pendingCancellation = acknowledgement
                    true
                } else {
                    false
                }
            }
            if (shouldCancel) {
                mainHandler.post {
                    if (!supervisor.cancelActiveRender()) {
                        synchronized(lock) {
                            if (pendingCancellation === acknowledgement) pendingCancellation = null
                        }
                        acknowledgement.complete(Unit)
                    }
                }
            }
        }

        mainHandler.post {
            if (!continuation.isActive) return@post
            try {
                if (!supervisor.renderFrame(width, height, displayList)) {
                    synchronized(lock) {
                        if (frameContinuation === continuation) frameContinuation = null
                    }
                    if (continuation.isActive) {
                        continuation.resumeWithException(
                            BrowserRendererException("Renderer rejected the frame request")
                        )
                    }
                }
            } catch (_: Exception) {
                synchronized(lock) {
                    if (frameContinuation === continuation) frameContinuation = null
                }
                if (continuation.isActive) {
                    continuation.resumeWithException(
                        BrowserRendererException("Renderer frame request failed")
                    )
                }
            }
        }
    }

    private suspend fun awaitPendingCancellation() {
        val pending = synchronized(lock) { pendingCancellation } ?: return
        try {
            withTimeout(CANCEL_ACK_TIMEOUT_MS) { pending.await() }
            synchronized(lock) {
                if (pendingCancellation === pending) pendingCancellation = null
            }
        } catch (_: TimeoutCancellationException) {
            synchronized(lock) {
                if (pendingCancellation === pending) pendingCancellation = null
            }
            throw BrowserRendererException("Renderer cancellation acknowledgement timed out")
        }
    }

    private fun readFrame(frame: RendererFrameEnvelope): RasterFrame {
        val validationError = frame.validate()
        if (validationError != null) {
            throw BrowserRendererException("Invalid Renderer frame: " + validationError.name)
        }
        val pixels = ByteArray(frame.byteLength.toInt())
        frame.openInputStream().use { input ->
            var offset = 0
            while (offset < pixels.size) {
                val count = input.read(pixels, offset, pixels.size - offset)
                if (count < 0) throw IOException("Renderer frame ended before its declared length")
                if (count > 0) offset += count
            }
            if (input.read() != -1) throw IOException("Renderer frame exceeded its declared length")
        }
        return RasterFrame(
            width = frame.width,
            height = frame.height,
            strideBytes = frame.strideBytes,
            pixelFormat = CpuSoftwareRasterizer.PIXEL_FORMAT_RGBA_8888_PREMULTIPLIED_SRGB,
            pixels = pixels,
            copyPixelData = false
        )
    }

    override fun close() {
        val pending = synchronized(lock) {
            if (closed) return
            closed = true
            ready = false
            val readyWaiter = readyContinuation
            val frameWaiter = frameContinuation
            val cancelWaiter = pendingCancellation
            readyContinuation = null
            frameContinuation = null
            pendingCancellation = null
            Triple(readyWaiter, frameWaiter, cancelWaiter)
        }
        val failure = BrowserRendererException("Renderer bridge closed")
        pending.first?.let { if (it.isActive) it.resumeWithException(failure) }
        pending.second?.let { if (it.isActive) it.resumeWithException(failure) }
        pending.third?.completeExceptionally(failure)
        mainHandler.post { supervisor.close() }
    }
}
