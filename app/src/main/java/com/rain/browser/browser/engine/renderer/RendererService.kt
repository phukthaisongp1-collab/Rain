package com.rain.browser.browser.engine.renderer

import android.app.Service
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.IBinder
import android.os.ParcelFileDescriptor
import android.os.Process
import android.util.Log
import android.graphics.Bitmap
import com.rain.browser.browser.engine.ipc.IRainRendererService
import com.rain.browser.browser.engine.ipc.IRendererFrameCallback
import com.rain.browser.browser.engine.ipc.IRendererStreamCallback
import com.rain.browser.browser.engine.ipc.RendererMessageType
import com.rain.browser.browser.engine.ipc.RendererProtocolEnvelope
import com.rain.browser.browser.engine.ipc.RendererProtocolInfo
import com.rain.browser.browser.engine.ipc.RendererStreamStatus
import com.rain.browser.browser.engine.html.HtmlElement
import com.rain.browser.browser.engine.html.HtmlNode
import com.rain.browser.browser.engine.html.HtmlParser
import com.rain.browser.browser.engine.css.CssParser
import com.rain.browser.browser.engine.css.CssStyleEngine
import com.rain.browser.browser.engine.layout.LayoutEngine
import com.rain.browser.browser.engine.layout.LayoutViewport
import com.rain.browser.browser.engine.layout.SoftwareRasterizer
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.Executor
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Isolated-process endpoint for the initial RAIN static-document Renderer.
 *
 * It parses bounded HTML/CSS, computes the approved initial layout profile,
 * rasterizes software frames and returns pixels through a bounded PFD callback.
 * It has no direct network, app-storage or Core access.
 */
class RendererService : Service() {

    private val protocolLock = Any()
    private var activeSessionId: String? = null
    private var activePageId: String? = null
    private var activeGeneration: Long = 0L
    private var lastAcceptedSequence: Long = 0L
    private var activeViewportRevision: Long = 0L
    private var lastFrameSequence: Long = 0L

    @Volatile
    private var frameCallback: IRendererFrameCallback? = null
    @Volatile
    private var activeViewport: LayoutViewport? = null

    private val activeStreams = ConcurrentHashMap<String, StreamTask>()
    private val streamExecutor = ThreadPoolExecutor(
        1,
        2,
        30L,
        TimeUnit.SECONDS,
        ArrayBlockingQueue(8),
        ThreadPoolExecutor.AbortPolicy(),
    )
    private val streamTimeouts = ScheduledThreadPoolExecutor(1)
    private val frameWriterExecutor = ThreadPoolExecutor(
        1, 2, 30L, TimeUnit.SECONDS, ArrayBlockingQueue(2), ThreadPoolExecutor.AbortPolicy(),
    )

    private val binder = object : IRainRendererService.Stub() {
        override fun negotiateSession(
            hello: RendererProtocolEnvelope,
        ): RendererProtocolInfo {
            requireIsolatedProcess()
            synchronized(protocolLock) {
                check(activeSessionId == null) {
                    "Renderer session has already been initialized."
                }
                require(hello.messageType == RendererMessageType.HELLO) {
                    "First Renderer message must be HELLO."
                }
                require(hello.sequenceNumber == 1L) {
                    "HELLO must start at sequence one."
                }

                activeSessionId = hello.sessionId
                activePageId = hello.pageId
                activeGeneration = hello.documentGeneration
                lastAcceptedSequence = hello.sequenceNumber
            }

            return RendererProtocolInfo(
                protocolMajor = RendererProtocolInfo.PROTOCOL_MAJOR,
                protocolMinor = RendererProtocolInfo.PROTOCOL_MINOR,
                supportedFeatureBits = 0L,
            )
        }

        override fun validateEnvelope(message: RendererProtocolEnvelope) {
            requireIsolatedProcess()
            validateHostMessage(message)
        }

        override fun getProcessId(): Int {
            requireIsolatedProcess()
            return Process.myPid()
        }

        override fun updateViewport(
            message: RendererProtocolEnvelope,
            widthPx: Int,
            heightPx: Int,
            deviceScale: Float,
        ) {
            requireIsolatedProcess()
            synchronized(protocolLock) {
                validateHostMessage(message)
                require(message.messageType == RendererMessageType.UPDATE_VIEWPORT) {
                    "Viewport update requires UPDATE_VIEWPORT."
                }
                val viewport = LayoutViewport(widthPx, heightPx, deviceScale)
                activeViewportRevision = Math.addExact(activeViewportRevision, 1L)
                activeViewport = viewport
            }
        }

        override fun setFrameCallback(callback: IRendererFrameCallback) {
            requireIsolatedProcess()
            frameCallback = callback
        }

        override fun terminateForTesting() {
            requireIsolatedProcess()
            check(applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
                "Renderer termination hook is available only in debug builds."
            }
            Process.killProcess(Process.myPid())
        }

        override fun receiveStream(
            message: RendererProtocolEnvelope,
            stream: ParcelFileDescriptor,
            maxBytes: Int,
            timeoutMillis: Long,
            callback: IRendererStreamCallback,
        ) {
            requireIsolatedProcess()
            var task: StreamTask? = null
            try {
                validateHostMessage(message)
                require(message.messageType == RendererMessageType.LOAD_DOCUMENT) {
                    "Only LOAD_DOCUMENT streams are supported by this Renderer profile."
                }
                require(maxBytes in 1..RendererStreamStatus.MAX_STREAM_BYTES) {
                    "Stream byte budget is outside the allowed range."
                }
                require(timeoutMillis in 1L..RendererStreamStatus.MAX_STREAM_TIMEOUT_MILLIS) {
                    "Stream timeout is outside the allowed range."
                }

                val acceptedTask = StreamTask(message, stream, callback, timeoutMillis)
                task = acceptedTask
                check(activeStreams.putIfAbsent(message.requestId, acceptedTask) == null) {
                    "A stream with this request ID is already active."
                }
                acceptedTask.timeoutFuture = streamTimeouts.schedule(
                    { acceptedTask.timeout() },
                    timeoutMillis,
                    TimeUnit.MILLISECONDS,
                )
                streamExecutor.execute { consumeStream(acceptedTask, maxBytes) }
            } catch (failure: Exception) {
                val status = if (failure is RejectedExecutionException) {
                    RendererStreamStatus.BUSY
                } else {
                    RendererStreamStatus.INVALID_REQUEST
                }
                if (task != null) {
                    activeStreams.remove(task.requestId, task)
                    task.cancelTimeout()
                    task.closeDescriptor()
                    task.complete(0L, status)
                } else {
                    runCatching { stream.close() }
                    runCatching {
                        callback.onStreamComplete(message.requestId, 0L, status)
                    }
                }
            }
        }

        override fun cancelStream(message: RendererProtocolEnvelope) {
            requireIsolatedProcess()
            try {
                validateHostMessage(message)
                require(message.messageType == RendererMessageType.CANCEL_REQUEST) {
                    "Cancellation requires CANCEL_REQUEST."
                }
                activeStreams.remove(message.requestId)?.cancel()
            } catch (_: RuntimeException) {
                // Invalid cancellation cannot alter active stream state.
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        requireIsolatedProcess()
    }

    override fun onBind(intent: Intent?): IBinder {
        requireIsolatedProcess()
        return binder
    }

    override fun onDestroy() {
        activeStreams.values.toList().forEach { it.cancel() }
        activeStreams.clear()
        streamExecutor.shutdownNow()
        streamTimeouts.shutdownNow()
        frameWriterExecutor.shutdownNow()
        super.onDestroy()
    }

    internal fun publishFrame(
        bitmap: Bitmap,
        generation: Long,
        viewportRevision: Long,
        writerExecutor: Executor,
    ): RendererFrameTransfer {
        requireIsolatedProcess()
        val dispatch = synchronized(protocolLock) {
            check(activeSessionId != null) { "Renderer session has not been initialized." }
            require(generation == activeGeneration) { "Frame belongs to a stale document generation." }
            require(viewportRevision == activeViewportRevision) {
                "Frame belongs to a stale viewport revision."
            }
            val sequence = Math.addExact(lastFrameSequence, 1L)
            lastFrameSequence = sequence
            sequence to checkNotNull(frameCallback) {
                "Browser Host has not registered a frame callback."
            }
        }
        return RendererFrameTransport.dispatchFrame(
            bitmap,
            generation,
            dispatch.first,
            viewportRevision,
            dispatch.second,
            writerExecutor,
        )
    }

    private fun validateHostMessage(message: RendererProtocolEnvelope) {
        synchronized(protocolLock) {
            val sessionId = checkNotNull(activeSessionId) {
                "Renderer session has not been initialized."
            }
            val pageId = checkNotNull(activePageId) {
                "Renderer page has not been initialized."
            }
            message.validateForSession(
                expectedSessionId = sessionId,
                expectedPageId = pageId,
                expectedGeneration = activeGeneration,
                lastAcceptedSequence = lastAcceptedSequence,
            )
            require(message.messageType.isHostToRenderer) {
                "Renderer received a message type that is not valid in the host-to-renderer direction."
            }
            lastAcceptedSequence = message.sequenceNumber
        }
    }

    private fun consumeStream(task: StreamTask, maxBytes: Int) {
        var bytesRead = 0L
        var status = RendererStreamStatus.COMPLETE
        val documentBuffer = if (task.message.messageType == RendererMessageType.LOAD_DOCUMENT) ByteArrayOutputStream() else null
        task.notifyStarted()
        try {
            ParcelFileDescriptor.AutoCloseInputStream(task.descriptor).use { input ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    bytesRead += count
                    if (bytesRead > maxBytes) {
                        status = RendererStreamStatus.TOO_LARGE
                        break
                    }
                    documentBuffer?.write(buffer, 0, count)
                }
            }
        } catch (_: IOException) {
            status = when {
                task.timedOut.get() -> RendererStreamStatus.TIMEOUT
                task.cancelled.get() -> RendererStreamStatus.CANCELLED
                else -> RendererStreamStatus.IO_ERROR
            }
        } catch (_: RuntimeException) {
            status = RendererStreamStatus.IO_ERROR
        }
        if (status == RendererStreamStatus.COMPLETE && !task.cancelled.get() &&
            !task.timedOut.get() && documentBuffer != null
        ) {
            try {
                renderDocument(documentBuffer.toByteArray(), task.message.documentGeneration, task)
            } catch (failure: Exception) {
                // Log only exception diagnostics; never include document or browsing data.
                Log.e(
                    RENDERER_LOG_TAG,
                    "Static document rendering failed: ${failure.javaClass.simpleName}: ${failure.message}",
                    failure,
                )
                status = RendererStreamStatus.RENDER_ERROR
            }
        }
        task.cancelTimeout()
        task.closeDescriptor()
        activeStreams.remove(task.requestId, task)
        task.complete(bytesRead, status)
    }

    private fun renderDocument(bytes: ByteArray, generation: Long, task: StreamTask) {
        check(!task.cancelled.get() && !task.timedOut.get()) { "Document rendering was cancelled." }
        val viewportSnapshot = synchronized(protocolLock) {
            checkNotNull(activeViewport) {
                "Renderer viewport must be configured before rendering."
            } to activeViewportRevision
        }
        val viewport = viewportSnapshot.first
        val viewportRevision = viewportSnapshot.second
        checkNotNull(frameCallback) {
            "Browser Host must register a frame callback before rendering."
        }
        val document = HtmlParser().parse(bytes)
        check(!task.cancelled.get() && !task.timedOut.get()) { "Document rendering was cancelled or timed out." }
        val stylesheets = mutableListOf<com.rain.browser.browser.engine.css.CssStylesheet>()
        fun collectStyles(node: HtmlNode) {
            if (node is HtmlElement && node.tagName.equals("style", ignoreCase = true)) {
                val css = node.textContent
                if (css.isNotBlank()) stylesheets += CssParser().parseStylesheet(css)
            }
            node.children.forEach(::collectStyles)
        }
        collectStyles(document)
        check(!task.cancelled.get() && !task.timedOut.get()) { "Document rendering was cancelled or timed out." }
        val layout = LayoutEngine(CssStyleEngine(stylesheets)).layout(document, viewport)
        check(!task.cancelled.get() && !task.timedOut.get()) { "Document rendering was cancelled or timed out." }
        val bitmap = SoftwareRasterizer().rasterize(layout)
        try {
            check(!task.cancelled.get() && !task.timedOut.get()) { "Document rendering was cancelled or timed out." }
            synchronized(frameTransferLock) {
                val transfer = publishFrame(bitmap, generation, viewportRevision, frameWriterExecutor)
                task.frameTransfer = transfer
                if (task.cancelled.get() || task.timedOut.get()) transfer.cancel()
                try {
                    transfer.completion.get(task.remainingTimeoutMillis(), TimeUnit.MILLISECONDS)
                } catch (timeout: java.util.concurrent.TimeoutException) {
                    task.timedOut.set(true)
                    transfer.cancel()
                    throw timeout
                } finally {
                    task.frameTransfer = null
                }
            }
        } finally {
            bitmap.recycle()
        }
    }

    companion object {
        private const val RENDERER_LOG_TAG = "RainRenderer"
    }

    private val frameTransferLock = Any()

    private fun requireIsolatedProcess() {
        check(Process.isIsolated()) {
            "RendererService must run inside an Android isolated process."
        }
    }

    private class StreamTask(
        val message: RendererProtocolEnvelope,
        val descriptor: ParcelFileDescriptor,
        private val callback: IRendererStreamCallback,
        timeoutMillis: Long,
    ) {
        private val deadlineNanos = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMillis)
        val requestId: String get() = message.requestId
        val cancelled = AtomicBoolean(false)
        val timedOut = AtomicBoolean(false)
        private val descriptorClosed = AtomicBoolean(false)
        private val completed = AtomicBoolean(false)
        @Volatile
        var timeoutFuture: ScheduledFuture<*>? = null
        @Volatile
        var frameTransfer: RendererFrameTransfer? = null

        fun notifyStarted() {
            runCatching { callback.onStreamStarted(requestId) }
        }

        fun closeDescriptor() {
            if (descriptorClosed.compareAndSet(false, true)) {
                runCatching { descriptor.close() }
            }
        }

        fun cancelTimeout() {
            timeoutFuture?.cancel(false)
        }

        fun remainingTimeoutMillis(): Long {
            val remainingNanos = deadlineNanos - System.nanoTime()
            if (remainingNanos <= 0L) {
                throw java.util.concurrent.TimeoutException("Renderer stream deadline expired.")
            }
            return maxOf(1L, TimeUnit.NANOSECONDS.toMillis(remainingNanos))
        }

        fun timeout() {
            val shouldTimeout = synchronized(this) {
                if (completed.get() || cancelled.get()) {
                    false
                } else {
                    timedOut.set(true)
                    true
                }
            }
            if (!shouldTimeout) return
            closeDescriptor()
            frameTransfer?.cancel()
        }

        fun cancel() {
            val shouldCancel = synchronized(this) {
                if (completed.get()) {
                    false
                } else {
                    cancelled.set(true)
                    true
                }
            }
            if (!shouldCancel) return
            closeDescriptor()
            frameTransfer?.cancel()
        }

        fun complete(bytesRead: Long, status: Int) {
            val finalStatus = synchronized(this) {
                if (!completed.compareAndSet(false, true)) return
                when {
                    cancelled.get() -> RendererStreamStatus.CANCELLED
                    timedOut.get() -> RendererStreamStatus.TIMEOUT
                    else -> status
                }
            }
            cancelTimeout()
            runCatching {
                callback.onStreamComplete(requestId, bytesRead, finalStatus)
            }
        }
    }
}
