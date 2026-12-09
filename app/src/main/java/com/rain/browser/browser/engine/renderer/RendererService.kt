package com.rain.browser.browser.engine.renderer

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.ParcelFileDescriptor
import android.os.Process
import com.rain.browser.browser.engine.ipc.IRainRendererService
import com.rain.browser.browser.engine.ipc.IRendererStreamCallback
import com.rain.browser.browser.engine.ipc.RendererMessageType
import com.rain.browser.browser.engine.ipc.RendererProtocolEnvelope
import com.rain.browser.browser.engine.ipc.RendererProtocolInfo
import com.rain.browser.browser.engine.ipc.RendererStreamStatus
import java.io.IOException
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.RejectedExecutionException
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

    private val activeStreams = ConcurrentHashMap<String, StreamTask>()
    private val streamExecutor = ThreadPoolExecutor(
        1,
        2,
        30L,
        TimeUnit.SECONDS,
        ArrayBlockingQueue(8),
        ThreadPoolExecutor.AbortPolicy(),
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

        override fun receiveStream(
            message: RendererProtocolEnvelope,
            stream: ParcelFileDescriptor,
            maxBytes: Int,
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
                task = StreamTask(message.requestId, stream, callback)
                check(activeStreams.putIfAbsent(message.requestId, task) == null) {
                    "A stream with this request ID is already active."
                }
                streamExecutor.execute { consumeStream(task, maxBytes) }
            } catch (failure: Throwable) {
                if (task != null) {
                    activeStreams.remove(task.requestId, task)
                    task.closeDescriptor()
                    task.complete(0L, RendererStreamStatus.INVALID_REQUEST)
                } else {
                    runCatching { stream.close() }
                    runCatching {
                        callback.onStreamComplete(
                            message.requestId,
                            0L,
                            RendererStreamStatus.INVALID_REQUEST,
                        )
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
                // Invalid cancellation is rejected without changing stream state.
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
        super.onDestroy()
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
            status = if (task.cancelled.get()) {
                RendererStreamStatus.CANCELLED
            } else {
                RendererStreamStatus.IO_ERROR
            }
        } catch (_: RuntimeException) {
            status = RendererStreamStatus.IO_ERROR
        } finally {
            task.closeDescriptor()
            activeStreams.remove(task.requestId, task)
            if (task.cancelled.get()) {
                status = RendererStreamStatus.CANCELLED
            }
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
        private val descriptorClosed = AtomicBoolean(false)
        private val completed = AtomicBoolean(false)

        fun closeDescriptor() {
            if (descriptorClosed.compareAndSet(false, true)) {
                runCatching { descriptor.close() }
            }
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
