package com.rain.browser.engine.renderer

import android.app.Service
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.RemoteException
import android.os.SystemClock
import android.util.Log
import com.rain.browser.BuildConfig
import com.rain.browser.engine.renderer.singto.CpuSoftwareRasterizer
import com.rain.browser.engine.renderer.singto.DisplayList
import com.rain.browser.engine.renderer.singto.NativeSingtoRasterizer
import java.io.IOException
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Isolated B3 Renderer process endpoint.
 *
 * The control plane carries only bounded commands and frame metadata. Rendered pixel bytes travel
 * out-of-band through an independently owned PFD pipe.
 */
class RendererService : Service() {
    private val sessionGuard = RendererSessionGuard()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val renderExecutor = java.util.concurrent.Executors.newSingleThreadExecutor { task ->
        Thread(task, "rain-singto-renderer").apply { isDaemon = true }
    }
    private val frameTransport = RasterFramePfdTransport()
    private val nativeRasterizer by lazy(LazyThreadSafetyMode.NONE) { NativeSingtoRasterizer() }
    private val renderInFlight = AtomicBoolean(false)
    private val cancelledRenderRequests = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val pendingCancellationAcks = java.util.concurrent.ConcurrentHashMap<String, PendingCancellationAck>()

    @Volatile
    private var activeRenderCorrelationId: String? = null

    private var replyMessenger: Messenger? = null
    private var outboundSequence = 0L

    private val incomingMessenger by lazy {
        Messenger(Handler(Looper.getMainLooper(), ::handleMessage))
    }

    override fun onBind(intent: Intent?): IBinder = incomingMessenger.binder

    override fun onDestroy() {
        renderExecutor.shutdownNow()
        frameTransport.close()
        super.onDestroy()
    }

    private fun handleMessage(message: Message): Boolean {
        val envelope = message.data
            .apply { classLoader = RendererEnvelope::class.java.classLoader }
            .getParcelable(RendererProtocol.ENVELOPE_KEY, RendererEnvelope::class.java)
            ?: return true

        val type = RendererMessageType.fromWireValue(envelope.messageType)
        val structuralError = RendererProtocol.validate(envelope)
        if (structuralError != null || type == null) {
            reply(message, envelope, RendererMessageType.ERROR, structuralError?.name ?: "UNKNOWN_TYPE")
            return true
        }

        if (type == RendererMessageType.RENDER_FRAME) {
            diag("service_receive requestId=${envelope.correlationId} sequence=${envelope.sequence} generation=${envelope.rendererGeneration} renderInFlight=${renderInFlight.get()}")
        }

        when (type) {
            RendererMessageType.HELLO -> {
                if (envelope.sequence != 1L ||
                    !sessionGuard.begin(envelope.sessionId, envelope.rendererGeneration)
                ) {
                    reply(message, envelope, RendererMessageType.ERROR, "INVALID_HANDSHAKE")
                    return true
                }
                replyMessenger = message.replyTo
                outboundSequence = 0L

                if (BuildConfig.RAIN_SINGTO_NATIVE_ENABLED) {
                    val target = message.replyTo ?: replyMessenger
                    try {
                        renderExecutor.execute {
                            val warmupStartedAt = SystemClock.elapsedRealtimeNanos()
                            try {
                                // Resolve the JNI entry point before advertising the renderer as ready.
                                nativeRasterizer.rasterize(
                                    width = 1,
                                    height = 1,
                                    displayList = DisplayList.Builder().build()
                                )
                                val warmupElapsedNanos =
                                    SystemClock.elapsedRealtimeNanos() - warmupStartedAt
                                mainHandler.post {
                                    diag("service_native_warmup_complete elapsed_ns=$warmupElapsedNanos")
                                    replyTo(target, envelope, RendererMessageType.HELLO_ACK, "1.0")
                                }
                            } catch (error: Exception) {
                                mainHandler.post {
                                    diag("service_native_warmup_failed type=${error.javaClass.simpleName}")
                                    sessionGuard.reset()
                                    replyMessenger = null
                                    replyTo(
                                        target,
                                        envelope,
                                        RendererMessageType.ERROR,
                                        "NATIVE_RUNTIME_UNAVAILABLE"
                                    )
                                }
                            }
                        }
                    } catch (_: RejectedExecutionException) {
                        sessionGuard.reset()
                        replyMessenger = null
                        reply(message, envelope, RendererMessageType.ERROR, "RENDER_EXECUTOR_UNAVAILABLE")
                    }
                } else {
                    reply(message, envelope, RendererMessageType.HELLO_ACK, "1.0")
                }
            }

            RendererMessageType.PING -> {
                val error = sessionGuard.validate(envelope)
                if (error != null) {
                    reply(message, envelope, RendererMessageType.ERROR, error.name)
                } else if (dispatchN6DiagnosticCommand(envelope)) {
                    return true
                } else {
                    reply(message, envelope, RendererMessageType.PONG, "OK")
                }
            }

            RendererMessageType.CANCEL -> {
                val error = sessionGuard.validate(envelope)
                if (error != null) {
                    reply(message, envelope, RendererMessageType.ERROR, error.name)
                } else {
                    if (activeRenderCorrelationId == envelope.correlationId) {
                        cancelledRenderRequests.add(envelope.correlationId)
                        pendingCancellationAcks[envelope.correlationId] = PendingCancellationAck(
                            target = message.replyTo ?: replyMessenger,
                            source = envelope
                        )
                    } else {
                        reply(message, envelope, RendererMessageType.CANCEL_ACK, "CANCELLED")
                    }
                }
            }

            RendererMessageType.RENDER_FRAME -> handleRenderFrame(message, envelope)

            RendererMessageType.SHUTDOWN -> {
                val error = sessionGuard.validate(envelope)
                if (error != null) {
                    reply(message, envelope, RendererMessageType.ERROR, error.name)
                } else {
                    reply(message, envelope, RendererMessageType.SHUTDOWN_ACK, "CLOSED")
                    sessionGuard.reset()
                    replyMessenger = null
                    stopSelf()
                }
            }

            else -> reply(message, envelope, RendererMessageType.ERROR, "UNSUPPORTED_DIRECTION")
        }
        return true
    }

    /**
     * Loads test-only process controls only in an explicitly diagnostic debug build.
     * The command implementation is supplied by the n6Diagnostic source set and is absent
     * from ordinary debug and release variants.
     */
    private fun dispatchN6DiagnosticCommand(envelope: RendererEnvelope): Boolean {
        if (!BuildConfig.DEBUG || !BuildConfig.RAIN_IPC_DIAGNOSTICS) return false

        return try {
            val commandClass = Class.forName(
                "com.rain.browser.engine.renderer.diagnostic.N6RendererProcessDeathTestCommand"
            )
            val handler = commandClass.getMethod("handle", RendererEnvelope::class.java)
            handler.invoke(null, envelope) as? Boolean ?: false
        } catch (_: ClassNotFoundException) {
            false
        } catch (error: java.lang.reflect.InvocationTargetException) {
            val cause = error.targetException
            diag("n6_diagnostic_command_failed type=${cause.javaClass.simpleName}")
            when (cause) {
                is RuntimeException -> throw cause
                is Error -> throw cause
                else -> throw IllegalStateException("N6 diagnostic command failed", cause)
            }
        } catch (error: ReflectiveOperationException) {
            diag("n6_diagnostic_command_dispatch_failed type=${error.javaClass.simpleName}")
            false
        }
    }

    private fun handleRenderFrame(request: Message, source: RendererEnvelope) {
        val sessionError = sessionGuard.validate(source)
        if (sessionError != null) {
            reply(request, source, RendererMessageType.ERROR, sessionError.name)
            return
        }
        if (!renderInFlight.compareAndSet(false, true)) {
            reply(request, source, RendererMessageType.ERROR, "FRAME_BUSY")
            return
        }

        val renderRequest = try {
            RendererDisplayListCodec.decode(source.payload)
        } catch (_: IllegalArgumentException) {
            releaseRenderInFlight(source, "invalid_render_request")
            reply(request, source, RendererMessageType.ERROR, "INVALID_RENDER_REQUEST")
            return
        }

        activeRenderCorrelationId = source.correlationId
        val target = request.replyTo ?: replyMessenger
        if (target == null) {
            releaseRenderInFlight(source, "missing_reply_target")
            return
        }

        try {
            renderExecutor.execute {
                try {
                    val frame = if (BuildConfig.RAIN_SINGTO_NATIVE_ENABLED) {
                        nativeRasterizer.rasterize(
                            width = renderRequest.width,
                            height = renderRequest.height,
                            displayList = renderRequest.displayList
                        )
                    } else {
                        // Release remains on the explicitly non-production B5 reference backend
                        // until native packaging receives its separate Owner approval.
                        CpuSoftwareRasterizer().rasterize(
                            width = renderRequest.width,
                            height = renderRequest.height,
                            displayList = renderRequest.displayList
                        )
                    }
                    mainHandler.post {
                        if (cancelledRenderRequests.remove(source.correlationId)) {
                            releaseRenderInFlight(source, "render_cancelled") {
                                acknowledgeCancellation(source.correlationId)
                            }
                        } else {
                            sendFrame(target, source, frame)
                        }
                    }
                } catch (_: Exception) {
                    mainHandler.post {
                        if (cancelledRenderRequests.remove(source.correlationId)) {
                            releaseRenderInFlight(source, "render_cancelled_after_failure") {
                                acknowledgeCancellation(source.correlationId)
                            }
                        } else {
                            releaseRenderInFlight(source, "render_failed")
                            replyTo(target, source, RendererMessageType.ERROR, "RENDER_FAILED")
                        }
                    }
                }
            }
        } catch (_: RejectedExecutionException) {
            releaseRenderInFlight(source, "render_executor_unavailable")
            reply(request, source, RendererMessageType.ERROR, "RENDER_EXECUTOR_UNAVAILABLE")
        }
    }

    private fun sendFrame(
        target: Messenger,
        source: RendererEnvelope,
        frame: com.rain.browser.engine.renderer.singto.RasterFrame
    ) {
        val responseSequence = ++outboundSequence
        val transfer = try {
            frameTransport.createTransfer(
                frame = frame,
                sequence = responseSequence,
                rendererGeneration = source.rendererGeneration,
                requestId = source.correlationId,
                onWriterFinishing = {
                    releaseRenderInFlight(source, "writer_finishing") {
                        mainHandler.post {
                            acknowledgeCancellation(source.correlationId)
                        }
                    }
                }
            )
        } catch (_: Exception) {
            releaseRenderInFlight(source, "frame_transport_unavailable")
            replyTo(target, source, RendererMessageType.ERROR, "FRAME_TRANSPORT_UNAVAILABLE")
            return
        }

        val transferredEnvelope = try {
            transfer.envelope.duplicateForTransfer()
        } catch (_: Exception) {
            transfer.close()
            releaseRenderInFlight(source, "frame_descriptor_unavailable")
            replyTo(target, source, RendererMessageType.ERROR, "FRAME_DESCRIPTOR_UNAVAILABLE")
            return
        }

        val response = RendererProtocol.create(
            type = RendererMessageType.FRAME_READY,
            sessionId = source.sessionId,
            generation = source.rendererGeneration,
            correlationId = source.correlationId,
            sequence = responseSequence
        )
        val data = Bundle().apply {
            putParcelable(RendererProtocol.ENVELOPE_KEY, response)
            putParcelable(FRAME_KEY, transferredEnvelope)
        }

        diag("service_reply type=FRAME_READY requestId=${source.correlationId} requestSequence=${source.sequence} replySequence=$responseSequence generation=${source.rendererGeneration}")
        try {
            target.send(Message.obtain(null, 0).apply { this.data = data })
        } catch (_: RemoteException) {
            transferredEnvelope.close()
            transfer.close()
            releaseRenderInFlight(source, "frame_reply_remote_exception")
            return
        } finally {
            transferredEnvelope.close()
        }

        try {
            renderExecutor.execute {
                try {
                    transfer.awaitWrite(FRAME_WRITE_TIMEOUT_MS, TimeUnit.MILLISECONDS)
                } catch (_: IOException) {
                    // The receiver closed early or the pipe failed; release both owned endpoints.
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                } finally {
                    transfer.close()
                }
            }
        } catch (_: RejectedExecutionException) {
            transfer.close()
            releaseRenderInFlight(source, "writer_executor_unavailable")
        }
    }

    private fun releaseRenderInFlight(
        source: RendererEnvelope,
        reason: String,
        afterRelease: (() -> Unit)? = null
    ) {
        val delayMs = BuildConfig.RAIN_IPC_RELEASE_DELAY_MS
        val release = Runnable {
            val released = renderInFlight.compareAndSet(true, false)
            if (activeRenderCorrelationId == source.correlationId) {
                activeRenderCorrelationId = null
            }
            cancelledRenderRequests.remove(source.correlationId)
            diag("service_release requestId=${source.correlationId} requestSequence=${source.sequence} generation=${source.rendererGeneration} released=$released reason=$reason")
            afterRelease?.invoke()
        }
        if (delayMs > 0L) {
            diag("service_release_scheduled requestId=${source.correlationId} requestSequence=${source.sequence} generation=${source.rendererGeneration} delayMs=$delayMs reason=$reason")
            mainHandler.postDelayed(release, delayMs)
        } else {
            release.run()
        }
    }

    private fun acknowledgeCancellation(correlationId: String) {
        val pending = pendingCancellationAcks.remove(correlationId) ?: return
        replyTo(pending.target, pending.source, RendererMessageType.CANCEL_ACK, "CANCELLED")
    }

    private data class PendingCancellationAck(
        val target: Messenger?,
        val source: RendererEnvelope
    )

    private fun diag(message: String) {
        if (BuildConfig.RAIN_IPC_DIAGNOSTICS) Log.d(DIAGNOSTIC_TAG, message)
    }

    private fun reply(
        request: Message,
        source: RendererEnvelope,
        type: RendererMessageType,
        result: String
    ) {
        replyTo(request.replyTo ?: replyMessenger, source, type, result)
    }

    private fun replyTo(
        target: Messenger?,
        source: RendererEnvelope,
        type: RendererMessageType,
        result: String
    ) {
        val destination = target ?: return
        val response = RendererProtocol.create(
            type = type,
            sessionId = source.sessionId,
            generation = source.rendererGeneration,
            correlationId = source.correlationId,
            sequence = ++outboundSequence,
            payload = result.toByteArray(Charsets.UTF_8)
        )
        val data = Bundle().apply {
            putParcelable(RendererProtocol.ENVELOPE_KEY, response)
        }
        diag("service_reply type=$type requestId=${source.correlationId} requestSequence=${source.sequence} replySequence=${response.sequence} generation=${source.rendererGeneration} result=$result")
        try {
            destination.send(Message.obtain(null, 0).apply { this.data = data })
        } catch (_: RemoteException) {
            sessionGuard.reset()
            replyMessenger = null
        }
    }

    companion object {
        const val FRAME_KEY = "com.rain.browser.renderer.FRAME"
        private const val FRAME_WRITE_TIMEOUT_MS = 10_000L
        private const val DIAGNOSTIC_TAG = "RainIpcDiag"
    }
}
