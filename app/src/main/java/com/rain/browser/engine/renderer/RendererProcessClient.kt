package com.rain.browser.engine.renderer

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.RemoteException
import com.rain.browser.engine.renderer.singto.CpuSoftwareRasterizer
import com.rain.browser.engine.renderer.singto.DisplayList
import com.rain.browser.engine.renderer.singto.RasterFrame
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.TimeoutCancellationException
import java.io.IOException
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class RendererProcessException(message: String) : IOException(message)

/**
 * Host-side client for the isolated B3 Renderer service.
 *
 * Only bounded display-list commands cross Messenger. Pixel bytes return through the validated
 * PFD frame envelope. The Renderer receives no URL, HTML, request metadata, or network authority.
 */
class RendererProcessClient(context: Context) : AutoCloseable {
    companion object {
        private const val CANCEL_ACK_TIMEOUT_MS = 10_000L
        private const val CONNECT_TIMEOUT_MS = 10_000L
        private const val FRAME_RESPONSE_TIMEOUT_MS = 20_000L
        private const val FRAME_READ_TIMEOUT_MS = 15_000L
    }
    private val appContext = context.applicationContext
    private val lock = Any()
    private val renderMutex = Mutex()
    private val sessionId = UUID.randomUUID().toString()
    private val rendererGeneration = 1L
    private val incomingGuard = RendererSessionGuard()
    private val replyMessenger = Messenger(
        Handler(Looper.getMainLooper(), ::handleMessage)
    )

    private var serviceMessenger: Messenger? = null
    private var outboundSequence = 0L
    private var bound = false
    private var binding = false
    private var ready = false
    private var closed = false
    private var bindContinuation: CancellableContinuation<Unit>? = null
    private var frameContinuation: CancellableContinuation<RendererFrameEnvelope>? = null
    private var activeCorrelationId: String? = null
    private data class PendingCancellation(
        val correlationId: String,
        val acknowledgement: CompletableDeferred<Unit>
    )
    private var pendingCancellation: PendingCancellation? = null

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            if (binder == null) {
                failService(RendererProcessException("Renderer service returned no binder"))
                return
            }
            synchronized(lock) {
                if (closed) return
                serviceMessenger = Messenger(binder)
                binding = false
            }
            val hello = createEnvelope(
                type = RendererMessageType.HELLO,
                correlationId = "hello-" + sessionId
            )
            if (!sendEnvelope(hello)) {
                failService(RendererProcessException("Renderer handshake could not be sent"))
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            failService(RendererProcessException("Renderer service disconnected"))
        }

        override fun onBindingDied(name: ComponentName?) {
            failService(RendererProcessException("Renderer service binding died"))
        }

        override fun onNullBinding(name: ComponentName?) {
            failService(RendererProcessException("Renderer service returned a null binding"))
        }
    }

    suspend fun render(
        width: Int,
        height: Int,
        displayList: DisplayList
    ): RasterFrame = renderMutex.withLock {
        try {
            withTimeout(CONNECT_TIMEOUT_MS) { ensureConnected() }
            awaitPendingCancellation()
            val correlationId = UUID.randomUUID().toString()
            val payload = RendererDisplayListCodec.encode(width, height, displayList)
            val frame = withTimeout(FRAME_RESPONSE_TIMEOUT_MS) {
                requestFrame(correlationId, payload)
            }
            if (frame.width != width || frame.height != height) {
                frame.close()
                throw RendererProcessException("Renderer frame dimensions do not match the request")
            }
            try {
                withTimeout(FRAME_READ_TIMEOUT_MS) {
                    withContext(Dispatchers.IO) { readFrame(frame) }
                }
            } finally {
                frame.close()
            }
        } catch (_: TimeoutCancellationException) {
            throw RendererProcessException("Renderer operation timed out")
        }
    }

    private suspend fun ensureConnected() {
        if (synchronized(lock) { ready }) return

        suspendCancellableCoroutine<Unit> { continuation ->
            synchronized(lock) {
                if (ready) {
                    continuation.resume(Unit)
                    return@suspendCancellableCoroutine
                }
                if (closed) {
                    continuation.resumeWithException(RendererProcessException("Renderer client is closed"))
                    return@suspendCancellableCoroutine
                }
                if (binding || bindContinuation != null) {
                    continuation.resumeWithException(RendererProcessException("Renderer connection is already starting"))
                    return@suspendCancellableCoroutine
                }
                binding = true
                bindContinuation = continuation
            }

            continuation.invokeOnCancellation {
                val shouldUnbind = synchronized(lock) {
                    if (bindContinuation === continuation) {
                        bindContinuation = null
                        binding = false
                        true
                    } else {
                        false
                    }
                }
                if (shouldUnbind) unbindService()
            }

            val accepted = try {
                appContext.bindService(
                    Intent(appContext, RendererService::class.java),
                    serviceConnection,
                    Context.BIND_AUTO_CREATE
                )
            } catch (_: Exception) {
                false
            }

            synchronized(lock) {
                bound = accepted
            }
            if (!accepted) {
                failService(RendererProcessException("Renderer service could not be bound"))
            } else if (!continuation.isActive) {
                unbindService()
            }
        }
    }

    private suspend fun requestFrame(
        correlationId: String,
        payload: ByteArray
    ): RendererFrameEnvelope = suspendCancellableCoroutine { continuation ->
        synchronized(lock) {
            if (!ready || closed || frameContinuation != null) {
                continuation.resumeWithException(
                    RendererProcessException("Renderer session is not available")
                )
                return@suspendCancellableCoroutine
            }
            frameContinuation = continuation
            activeCorrelationId = correlationId
        }

        continuation.invokeOnCancellation {
            val shouldCancel = synchronized(lock) {
                if (frameContinuation === continuation) {
                    frameContinuation = null
                    activeCorrelationId = null
                    ready && !closed
                } else {
                    false
                }
            }
            if (shouldCancel) {
                val acknowledgement = CompletableDeferred<Unit>()
                synchronized(lock) {
                    pendingCancellation = PendingCancellation(correlationId, acknowledgement)
                }
                val cancel = createEnvelope(
                    type = RendererMessageType.CANCEL,
                    correlationId = correlationId
                )
                if (!sendEnvelope(cancel)) {
                    synchronized(lock) {
                        if (pendingCancellation?.correlationId == correlationId) {
                            pendingCancellation = null
                        }
                    }
                    acknowledgement.completeExceptionally(
                        RendererProcessException("Renderer cancellation could not be sent")
                    )
                }
            }
        }

        val request = createEnvelope(
            type = RendererMessageType.RENDER_FRAME,
            correlationId = correlationId,
            payload = payload
        )
        if (!sendEnvelope(request)) {
            synchronized(lock) {
                if (frameContinuation === continuation) {
                    frameContinuation = null
                    activeCorrelationId = null
                }
            }
            if (continuation.isActive) {
                continuation.resumeWithException(
                    RendererProcessException("Renderer request could not be sent")
                )
            }
        }
    }

    private fun handleMessage(message: Message): Boolean {
        val envelope = try {
            message.data.classLoader = RendererEnvelope::class.java.classLoader
            message.data.getParcelable(
                RendererProtocol.ENVELOPE_KEY,
                RendererEnvelope::class.java
            )
        } catch (_: Exception) {
            null
        } ?: return true

        val type = RendererMessageType.fromWireValue(envelope.messageType) ?: return true
        if (type == RendererMessageType.HELLO_ACK) {
            val valid = RendererProtocol.validate(envelope) == null &&
                envelope.sessionId == sessionId &&
                envelope.rendererGeneration == rendererGeneration &&
                envelope.correlationId == "hello-" + sessionId &&
                incomingGuard.begin(sessionId, rendererGeneration) &&
                incomingGuard.validate(envelope) == null
            if (!valid) {
                failService(RendererProcessException("Renderer handshake validation failed"))
                return true
            }
            val continuation = synchronized(lock) {
                ready = true
                binding = false
                bindContinuation.also { bindContinuation = null }
            }
            if (continuation?.isActive == true) continuation.resume(Unit)
            return true
        }

        if (type == RendererMessageType.ERROR && !synchronized(lock) { ready }) {
            failService(RendererProcessException("Renderer rejected the handshake"))
            return true
        }

        if (incomingGuard.validate(envelope) != null) {
            closeFrameFromMessage(message)
            failService(RendererProcessException("Renderer response failed protocol validation"))
            return true
        }

        when (type) {
            RendererMessageType.FRAME_READY -> {
                val frame = try {
                    message.data.classLoader = RendererFrameEnvelope::class.java.classLoader
                    message.data.getParcelable(
                        RendererService.FRAME_KEY,
                        RendererFrameEnvelope::class.java
                    )
                } catch (_: Exception) {
                    null
                }
                if (frame == null ||
                    frame.validate() != null ||
                    frame.sequence != envelope.sequence ||
                    frame.rendererGeneration != rendererGeneration
                ) {
                    frame?.close()
                    failFrame(envelope.correlationId, RendererProcessException("Renderer returned an invalid frame"))
                    return true
                }

                val continuation = synchronized(lock) {
                    if (activeCorrelationId == envelope.correlationId) {
                        activeCorrelationId = null
                        frameContinuation.also { frameContinuation = null }
                    } else {
                        null
                    }
                }
                if (continuation?.isActive == true) {
                    continuation.resume(frame)
                } else {
                    frame.close()
                }
            }

            RendererMessageType.ERROR -> {
                val continuation = synchronized(lock) {
                    if (activeCorrelationId == envelope.correlationId) {
                        activeCorrelationId = null
                        frameContinuation.also { frameContinuation = null }
                    } else {
                        null
                    }
                }
                if (continuation?.isActive == true) {
                    continuation.resumeWithException(
                        RendererProcessException("Renderer failed: " + envelope.payload.toString(Charsets.UTF_8).take(128))
                    )
                }
            }

            RendererMessageType.CANCEL_ACK -> {
                val pending = synchronized(lock) {
                    if (pendingCancellation?.correlationId == envelope.correlationId) {
                        pendingCancellation.also { pendingCancellation = null }
                    } else {
                        null
                    }
                }
                pending?.acknowledgement?.complete(Unit)
            }

            RendererMessageType.PONG,
            RendererMessageType.SHUTDOWN_ACK -> Unit

            else -> Unit
        }
        return true
    }

    private fun closeFrameFromMessage(message: Message) {
        try {
            message.data.classLoader = RendererFrameEnvelope::class.java.classLoader
            message.data.getParcelable(
                RendererService.FRAME_KEY,
                RendererFrameEnvelope::class.java
            )?.close()
        } catch (_: Exception) {
            // Malformed frame metadata cannot be trusted or reused.
        }
    }

    private fun failFrame(correlationId: String, error: Exception) {
        val continuation = synchronized(lock) {
            if (activeCorrelationId == correlationId) {
                activeCorrelationId = null
                frameContinuation.also { frameContinuation = null }
            } else {
                null
            }
        }
        if (continuation?.isActive == true) continuation.resumeWithException(error)
    }

    private suspend fun awaitPendingCancellation() {
        val pending = synchronized(lock) { pendingCancellation } ?: return
        try {
            withTimeout(CANCEL_ACK_TIMEOUT_MS) {
                pending.acknowledgement.await()
            }
        } catch (_: TimeoutCancellationException) {
            failService(RendererProcessException("Renderer cancellation acknowledgement timed out"))
            throw RendererProcessException("Renderer did not release the cancelled frame")
        }
    }

    private fun createEnvelope(
        type: RendererMessageType,
        correlationId: String,
        payload: ByteArray = byteArrayOf()
    ): RendererEnvelope = synchronized(lock) {
        outboundSequence = Math.addExact(outboundSequence, 1L)
        RendererProtocol.create(
            type = type,
            sessionId = sessionId,
            generation = rendererGeneration,
            correlationId = correlationId,
            sequence = outboundSequence,
            payload = payload
        )
    }

    private fun sendEnvelope(envelope: RendererEnvelope): Boolean {
        val target = synchronized(lock) {
            if (closed) null else serviceMessenger
        } ?: return false
        return try {
            val data = Bundle().apply {
                putParcelable(RendererProtocol.ENVELOPE_KEY, envelope)
            }
            target.send(
                Message.obtain(null, 0).apply {
                    replyTo = replyMessenger
                    this.data = data
                }
            )
            true
        } catch (_: RemoteException) {
            failService(RendererProcessException("Renderer Binder transaction failed"))
            false
        }
    }

    private fun readFrame(frame: RendererFrameEnvelope): RasterFrame {
        val validationError = frame.validate()
        if (validationError != null) {
            throw RendererProcessException("Invalid Renderer frame: " + validationError.name)
        }
        val byteCount = frame.byteLength.toInt()
        val pixels = ByteArray(byteCount)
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

    private fun failService(error: Exception) {
        val continuations = synchronized(lock) {
            ready = false
            binding = false
            serviceMessenger = null
            incomingGuard.reset()
            val pendingBind = bindContinuation
            val pendingFrame = frameContinuation
            val pendingCancel = pendingCancellation
            bindContinuation = null
            frameContinuation = null
            pendingCancellation = null
            activeCorrelationId = null
            listOfNotNull(pendingBind, pendingFrame) to pendingCancel
        }
        continuations.first.forEach { continuation ->
            if (continuation.isActive) continuation.resumeWithException(error)
        }
        continuations.second?.acknowledgement?.completeExceptionally(error)
        unbindService()
    }

    private fun unbindService() {
        val shouldUnbind = synchronized(lock) {
            if (!bound) false
            else {
                bound = false
                serviceMessenger = null
                ready = false
                true
            }
        }
        if (shouldUnbind) {
            try {
                appContext.unbindService(serviceConnection)
            } catch (_: IllegalArgumentException) {
                // The service may already have disconnected.
            }
        }
    }

    override fun close() {
        val shouldSendShutdown = synchronized(lock) { ready && !closed }
        if (shouldSendShutdown) {
            sendEnvelope(
                createEnvelope(
                    type = RendererMessageType.SHUTDOWN,
                    correlationId = "shutdown-" + sessionId
                )
            )
        }
        val continuations = synchronized(lock) {
            if (closed) return
            closed = true
            ready = false
            binding = false
            serviceMessenger = null
            incomingGuard.reset()
            val pendingBind = bindContinuation
            val pendingFrame = frameContinuation
            val pendingCancel = pendingCancellation
            bindContinuation = null
            frameContinuation = null
            pendingCancellation = null
            activeCorrelationId = null
            listOfNotNull(pendingBind, pendingFrame) to pendingCancel
        }
        val closeError = RendererProcessException("Renderer client closed")
        continuations.first.forEach { continuation ->
            if (continuation.isActive) continuation.resumeWithException(closeError)
        }
        continuations.second?.acknowledgement?.completeExceptionally(closeError)
        unbindService()
    }
}
