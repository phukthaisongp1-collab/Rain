package com.rain.browser.browser.engine.renderer

import android.app.Service
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.IBinder
import android.os.ParcelFileDescriptor
import android.os.Process
import android.graphics.Bitmap
import com.rain.browser.browser.engine.ipc.IRainRendererService
import com.rain.browser.browser.engine.ipc.IRendererFrameCallback
import com.rain.browser.browser.engine.ipc.IRendererStreamCallback
import com.rain.browser.browser.engine.ipc.RendererMessageType
import com.rain.browser.browser.engine.ipc.RendererProtocolEnvelope
import com.rain.browser.browser.engine.ipc.RendererProtocolInfo
import com.rain.browser.browser.engine.ipc.RendererStreamStatus
import java.io.IOException
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executor
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Minimal isolated-process endpoint for the RAIN-owned Renderer.
 *
 * This bootstrap exposes protocol and bounded stream lifecycle operations only.
 * It does not load pages, access the network, access app storage, or use Core.
 */
class RendererService : Service() {

    private val protocolLock = Any()
    private var activeSessionId: String? = null
    private var activePageId: String? = null
    private var activeGeneration: Long = 0L
    private var lastAcceptedSequence: Long = 0L

    @Volatile
    private var frameCallback: IRendererFrameCallback? = null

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
                require(
                    message.messageType == RendererMessageType.LOAD_DOCUMENT ||
                        message.messageType == RendererMessageType.DELIVER_RESOURCE_RESPONSE
                ) {
                    "Message type cannot carry a stream."
                }
                require(maxBytes in 1..RendererStreamStatus.MAX_STREAM_BYTES) {
                    "Stream byte budget is outside the allowed range."
                }
                require(timeoutMillis in 1L..RendererStreamStatus.MAX_STREAM_TIMEOUT_MILLIS) {
                    "Stream timeout is outside the allowed range."
                }

                val acceptedTask = StreamTask(message.requestId, stream, callback)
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
        super.onDestroy()
    }

    internal fun publishFrame(
        bitmap: Bitmap,
        generation: Long,
        writerExecutor: Executor,
    ): CompletableFuture<Unit> {
        requireIsolatedProcess()
        val callback = synchronized(protocolLock) {
            check(activeSessionId != null) { "Renderer session has not been initialized." }
            require(generation == activeGeneration) { "Frame belongs to a stale document generation." }
            checkNotNull(frameCallback) { "Browser Host has not registered a frame callback." }
        }
        return RendererFrameTransport.dispatchFrame(bitmap, generation, callback, writerExecutor)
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
        } finally {
            task.cancelTimeout()
            task.closeDescriptor()
            activeStreams.remove(task.requestId, task)
            if (task.cancelled.get()) status = RendererStreamStatus.CANCELLED
            if (task.timedOut.get()) status = RendererStreamStatus.TIMEOUT
            task.complete(bytesRead, status)
        }
    }

    private fun requireIsolatedProcess() {
        check(Process.isIsolated()) {
            "RendererService must run inside an Android isolated process."
        }
    }

    private class StreamTask(
        val requestId: String,
        val descriptor: ParcelFileDescriptor,
        private val callback: IRendererStreamCallback,
    ) {
        val cancelled = AtomicBoolean(false)
        val timedOut = AtomicBoolean(false)
        private val descriptorClosed = AtomicBoolean(false)
        private val completed = AtomicBoolean(false)
        @Volatile
        var timeoutFuture: ScheduledFuture<*>? = null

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

        fun timeout() {
            timedOut.set(true)
            closeDescriptor()
        }

        fun cancel() {
            cancelled.set(true)
            closeDescriptor()
        }

        fun complete(bytesRead: Long, status: Int) {
            if (completed.compareAndSet(false, true)) {
                runCatching {
                    callback.onStreamComplete(requestId, bytesRead, status)
                }
            }
        }
    }
}
