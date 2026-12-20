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
import android.os.SystemClock
import android.util.Log
import com.rain.browser.BuildConfig
import com.rain.browser.engine.renderer.singto.DisplayList
import java.io.Closeable
import java.util.UUID

internal interface RendererServiceBinding {
    fun bind(context: Context, intent: Intent, connection: ServiceConnection): Boolean
    fun unbind(context: Context, connection: ServiceConnection)
}

private object AndroidRendererServiceBinding : RendererServiceBinding {
    override fun bind(context: Context, intent: Intent, connection: ServiceConnection): Boolean =
        context.bindService(intent, connection, Context.BIND_AUTO_CREATE)

    override fun unbind(context: Context, connection: ServiceConnection) {
        context.unbindService(connection)
    }
}

interface RendererListener {
    fun onReady(generation: Long)
    fun onPong(generation: Long)
    fun onUnavailable(generation: Long, reason: String)
    fun onCancelAcknowledged(correlationId: String) = Unit

    /** Ownership of the frame envelope transfers to the listener, which must close it. */
    fun onFrame(frame: RendererFrameEnvelope) {
        frame.close()
    }

    /** Correlation-aware callback; the default preserves existing listener implementations. */
    fun onFrame(requestId: String, frame: RendererFrameEnvelope) {
        onFrame(frame)
    }
}

/**
 * Browser Host supervisor for the isolated Renderer process.
 * All public methods and callbacks are confined to the main thread in this B3 implementation.
 */
class RendererSupervisor(
    context: Context,
    private val listener: RendererListener
) : Closeable {
    internal constructor(
        context: Context,
        listener: RendererListener,
        serviceBinding: RendererServiceBinding
    ) : this(context, listener) {
        this.serviceBinding = serviceBinding
    }

    private var serviceBinding: RendererServiceBinding = AndroidRendererServiceBinding
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val inboundGuard = RendererSessionGuard()
    private val requestWindow = RendererRequestWindow()
    private val requestTimeouts = LinkedHashMap<String, Runnable>()
    private val cancelledRequestTimeouts = LinkedHashMap<String, Runnable>()

    private var serviceMessenger: Messenger? = null
    private var isBound = false
    private var isReady = false
    private var isClosed = false
    private var sessionId = ""
    private var generation = 0L
    private var outboundSequence = 0L
    private var restartAttempts = 0
    private var activeRenderCorrelationId: String? = null

    private val hostMessenger = Messenger(
        Handler(Looper.getMainLooper()) { message -> handleReply(message) }
    )

    private var connection: ServiceConnection? = null
    private var handledConnectionLossGeneration: Long = -1L

    private fun createServiceConnection(bindingGeneration: Long): ServiceConnection =
        object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                if (!isCurrentConnection(this, bindingGeneration) ||
                    handledConnectionLossGeneration == bindingGeneration
                ) {
                    lifecycleDiag(
                        "stale_onServiceConnected_ignored",
                        "callbackGeneration=$bindingGeneration component=$name"
                    )
                    return
                }
                lifecycleDiag(
                    "onServiceConnected",
                    "callbackGeneration=$bindingGeneration component=$name binderPresent=${binder != null}"
                )
                serviceMessenger = binder?.let(::Messenger)
                if (serviceMessenger == null) {
                    fail("INVALID_RENDERER_BINDER")
                    return
                }
                send(RendererMessageType.HELLO, "handshake")
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                handleConnectionLoss(this, bindingGeneration, "RENDERER_PROCESS_DIED", name)
            }

            override fun onBindingDied(name: ComponentName?) {
                lifecycleDiag(
                    "onBindingDied",
                    "callbackGeneration=$bindingGeneration component=$name apiLevel=${android.os.Build.VERSION.SDK_INT}"
                )
                handleConnectionLoss(this, bindingGeneration, "RENDERER_BINDING_DIED", name)
            }

            override fun onNullBinding(name: ComponentName?) {
                if (!isCurrentConnection(this, bindingGeneration) ||
                    handledConnectionLossGeneration == bindingGeneration
                ) {
                    lifecycleDiag(
                        "stale_onNullBinding_ignored",
                        "callbackGeneration=$bindingGeneration component=$name"
                    )
                    return
                }
                lifecycleDiag("onNullBinding", "callbackGeneration=$bindingGeneration component=$name")
                fail("RENDERER_NULL_BINDING")
            }
        }

    private fun isCurrentConnection(
        callbackConnection: ServiceConnection,
        callbackGeneration: Long
    ): Boolean = !isClosed &&
        callbackGeneration == generation &&
        connection === callbackConnection

    private fun handleConnectionLoss(
        callbackConnection: ServiceConnection,
        callbackGeneration: Long,
        reason: String,
        component: ComponentName?
    ) {
        if (!isCurrentConnection(callbackConnection, callbackGeneration)) {
            lifecycleDiag(
                "stale_connection_callback_ignored",
                "callbackGeneration=$callbackGeneration currentGeneration=$generation reason=$reason component=$component"
            )
            return
        }
        if (handledConnectionLossGeneration == callbackGeneration) {
            lifecycleDiag(
                "duplicate_connection_loss_ignored",
                "callbackGeneration=$callbackGeneration reason=$reason component=$component"
            )
            return
        }

        handledConnectionLossGeneration = callbackGeneration
        lifecycleDiag(
            "connection_lost",
            "callbackGeneration=$callbackGeneration reason=$reason component=$component"
        )
        serviceMessenger = null
        isReady = false
        clearPendingRequests()
        listener.onUnavailable(callbackGeneration, reason)
        restartWithinLimit()
    }

    fun bind(): Boolean {
        checkMainThread()
        lifecycleDiag("bind_requested")
        if (isClosed || isBound) {
            lifecycleDiag("bind_skipped", "reason=closed_or_already_bound")
            return false
        }
        generation += 1L
        val bindingGeneration = generation
        sessionId = UUID.randomUUID().toString()
        outboundSequence = 0L
        inboundGuard.reset()
        isReady = false
        handledConnectionLossGeneration = -1L

        val intent = Intent(appContext, RendererService::class.java)
        val newConnection = createServiceConnection(bindingGeneration)
        connection = newConnection
        return try {
            isBound = serviceBinding.bind(appContext, intent, newConnection)
            if (!isBound && connection === newConnection) {
                connection = null
            }
            lifecycleDiag("bindService_return", "result=$isBound")
            isBound
        } catch (error: SecurityException) {
            if (connection === newConnection) connection = null
            isBound = false
            lifecycleDiag("bindService_security_exception", "error=${error.javaClass.simpleName}:${error.message}")
            fail("RENDERER_BIND_DENIED")
            false
        }
    }

    fun ping(): Boolean {
        checkMainThread()
        if (!isReady) return false
        val correlationId = UUID.randomUUID().toString()
        if (!requestWindow.register(
                correlationId,
                SystemClock.elapsedRealtime() + REQUEST_TIMEOUT_MS
            )
        ) return false
        if (!send(RendererMessageType.PING, correlationId)) {
            requestWindow.cancel(correlationId)
            return false
        }
        scheduleRequestTimeout(correlationId)
        return true
    }

    /** Sends a bounded Display List and asynchronously receives a PFD-backed frame. */
    fun renderFrame(width: Int, height: Int, displayList: DisplayList): Boolean {
        checkMainThread()
        if (!isReady || activeRenderCorrelationId != null) return false
        val payload = RendererDisplayListCodec.encode(width, height, displayList)
        val correlationId = UUID.randomUUID().toString()
        if (!requestWindow.register(
                correlationId,
                SystemClock.elapsedRealtime() + REQUEST_TIMEOUT_MS
            )
        ) return false
        if (!send(RendererMessageType.RENDER_FRAME, correlationId, payload)) {
            requestWindow.cancel(correlationId)
            return false
        }
        activeRenderCorrelationId = correlationId
        scheduleRequestTimeout(correlationId)
        return true
    }

    /**
     * Cancels one outstanding request. Repeated cancellation is a no-op and returns false.
     * A late frame response is closed and rejected by the request window.
     */
    fun cancelRequest(correlationId: String): Boolean {
        checkMainThread()
        if (!requestWindow.cancel(correlationId)) return false
        rememberCancelledRequest(correlationId)
        cancelRequestTimeout(correlationId)
        if (isReady) send(RendererMessageType.CANCEL, correlationId)
        return true
    }

    /** Cancels the current render request, if one is outstanding. */
    fun cancelActiveRender(): Boolean {
        checkMainThread()
        val correlationId = activeRenderCorrelationId ?: return false
        return cancelRequest(correlationId)
    }

    /** At most one explicit automatic recovery attempt is permitted for this supervisor instance. */
    fun restartWithinLimit(): Boolean {
        checkMainThread()
        lifecycleDiag("restart_requested", "attempts=$restartAttempts max=${RendererProtocol.MAX_RESTART_ATTEMPTS}")
        if (isClosed) return false

        val restartGeneration = generation
        val connectionToUnbind = connection
        handledConnectionLossGeneration = restartGeneration
        serviceMessenger = null
        isReady = false
        clearPendingRequests()

        if (restartAttempts >= RendererProtocol.MAX_RESTART_ATTEMPTS) {
            lifecycleDiag("restart_limit_reached", "attempts=$restartAttempts")
            listener.onUnavailable(restartGeneration, "RESTART_LIMIT_REACHED")
            mainHandler.post {
                if (generation != restartGeneration || connection !== connectionToUnbind) {
                    lifecycleDiag(
                        "restart_limit_unbind_skipped",
                        "callbackGeneration=$restartGeneration currentGeneration=$generation"
                    )
                    return@post
                }
                unbindInternal()
                inboundGuard.reset()
            }
            return false
        }

        restartAttempts += 1
        lifecycleDiag("restart_attempt_scheduled", "attempts=$restartAttempts callbackGeneration=$restartGeneration")
        mainHandler.post {
            if (isClosed || generation != restartGeneration || connection !== connectionToUnbind) {
                lifecycleDiag(
                    "restart_skipped_stale",
                    "callbackGeneration=$restartGeneration currentGeneration=$generation"
                )
                return@post
            }
            unbindInternal()
            val rebound = bind()
            lifecycleDiag("restart_bind_result", "result=$rebound attempts=$restartAttempts")
        }
        return true
    }

    override fun close() {
        checkMainThread()
        if (isClosed) return
        isClosed = true
        if (isReady && send(RendererMessageType.SHUTDOWN, "shutdown")) {
            mainHandler.postDelayed({
                unbindInternal()
                inboundGuard.reset()
            }, SHUTDOWN_ACK_TIMEOUT_MS)
        } else {
            unbindInternal()
            inboundGuard.reset()
        }
    }

    private fun send(
        type: RendererMessageType,
        correlationId: String,
        payload: ByteArray = byteArrayOf()
    ): Boolean {
        val target = serviceMessenger ?: return false
        val envelope = RendererProtocol.create(
            type = type,
            sessionId = sessionId,
            generation = generation,
            correlationId = correlationId,
            sequence = ++outboundSequence,
            payload = payload
        )
        if (type == RendererMessageType.RENDER_FRAME) {
            diag("client_send requestId=$correlationId sequence=${envelope.sequence} generation=$generation")
        }
        val data = Bundle().apply {
            putParcelable(RendererProtocol.ENVELOPE_KEY, envelope)
        }
        return try {
            target.send(Message.obtain(null, 0).apply {
                this.data = data
                replyTo = hostMessenger
            })
            true
        } catch (_: RemoteException) {
            fail("RENDERER_TRANSACTION_FAILED")
            false
        }
    }

    private fun handleReply(message: Message): Boolean {
        val envelope = message.data
            .apply { classLoader = RendererEnvelope::class.java.classLoader }
            .getParcelable(RendererProtocol.ENVELOPE_KEY, RendererEnvelope::class.java)
            ?: return true

        if (envelope.rendererGeneration < generation) {
            closeFrameFrom(message)
            lifecycleDiag(
                "stale_renderer_response_ignored",
                "replyGeneration=${envelope.rendererGeneration} currentGeneration=$generation"
            )
            return true
        }
        val type = RendererMessageType.fromWireValue(envelope.messageType)
        if (type == null || envelope.sessionId != sessionId ||
            envelope.rendererGeneration != generation
        ) {
            closeFrameFrom(message)
            fail("INVALID_RENDERER_RESPONSE")
            return true
        }

        if (type == RendererMessageType.HELLO_ACK) {
            if (envelope.correlationId != "handshake" ||
                envelope.sequence != 1L ||
                !inboundGuard.begin(sessionId, generation) ||
                inboundGuard.validate(envelope) != null
            ) {
                fail("INVALID_RENDERER_HANDSHAKE")
                return true
            }
            isReady = true
            listener.onReady(generation)
            return true
        }

        val error = inboundGuard.validate(envelope)
        if (error != null) {
            closeFrameFrom(message)
            fail(error.name)
            return true
        }

        when (type) {
            RendererMessageType.PONG -> {
                if (!requestWindow.complete(envelope.correlationId)) {
                    if (!consumeCancelledRequest(envelope.correlationId)) {
                        fail("UNMATCHED_RENDERER_RESPONSE")
                    }
                } else {
                    cancelRequestTimeout(envelope.correlationId)
                    listener.onPong(generation)
                }
            }
            RendererMessageType.FRAME_READY -> {
                diag("client_frame_reply requestId=${envelope.correlationId} replySequence=${envelope.sequence} generation=${envelope.rendererGeneration}")
                val frame = message.data
                    .apply { classLoader = RendererFrameEnvelope::class.java.classLoader }
                    .getParcelable(RendererService.FRAME_KEY, RendererFrameEnvelope::class.java)
                if (frame == null) {
                    fail("MISSING_RENDERER_FRAME")
                } else if (!requestWindow.complete(envelope.correlationId)) {
                    frame.close()
                    if (envelope.correlationId in cancelledRequestTimeouts) {
                        diag("client_cancelled_late_frame_dropped requestId=${envelope.correlationId}")
                    } else {
                        fail("UNMATCHED_RENDERER_FRAME")
                    }
                } else if (frame.validate() != null ||
                    frame.sequence != envelope.sequence ||
                    frame.rendererGeneration != generation
                ) {
                    frame.close()
                    cancelRequestTimeout(envelope.correlationId)
                    fail("INVALID_RENDERER_FRAME")
                } else {
                    diag("client_frame_received requestId=${envelope.correlationId} frameSequence=${frame.sequence} generation=${frame.rendererGeneration} byteLength=${frame.byteLength}")
                    if (activeRenderCorrelationId == envelope.correlationId) {
                        activeRenderCorrelationId = null
                    }
                    cancelRequestTimeout(envelope.correlationId)
                    try {
                        listener.onFrame(envelope.correlationId, frame)
                    } catch (_: Exception) {
                        frame.close()
                        fail("RENDERER_FRAME_LISTENER_FAILED")
                    }
                }
            }
            RendererMessageType.ERROR -> {
                val errorCode = envelope.payload.toString(Charsets.UTF_8)
                diag("client_error requestId=${envelope.correlationId} replySequence=${envelope.sequence} generation=${envelope.rendererGeneration} error=$errorCode")
                val completed = requestWindow.complete(envelope.correlationId)
                if (activeRenderCorrelationId == envelope.correlationId) {
                    activeRenderCorrelationId = null
                }
                cancelRequestTimeout(envelope.correlationId)
                if (!completed && consumeCancelledRequest(envelope.correlationId)) {
                    if (activeRenderCorrelationId == envelope.correlationId) {
                        activeRenderCorrelationId = null
                    }
                    diag("client_cancelled_error_ignored requestId=${envelope.correlationId} error=$errorCode")
                } else {
                    fail(errorCode)
                }
            }
            RendererMessageType.CANCEL_ACK -> {
                if (envelope.correlationId in cancelledRequestTimeouts) {
                    if (activeRenderCorrelationId == envelope.correlationId) {
                        activeRenderCorrelationId = null
                    }
                    listener.onCancelAcknowledged(envelope.correlationId)
                }
            }
            RendererMessageType.SHUTDOWN_ACK -> {
                requestWindow.complete(envelope.correlationId)
                isReady = false
                unbindInternal()
                inboundGuard.reset()
            }
            else -> {
                closeFrameFrom(message)
                fail("UNEXPECTED_RENDERER_RESPONSE")
            }
        }
        return true
    }

    private fun lifecycleDiag(event: String, detail: String = "") {
        diag(
            "supervisor_event=$event timestamp_ms=${SystemClock.elapsedRealtime()} " +
                "thread=${Thread.currentThread().name} generation=$generation bound=$isBound " +
                "ready=$isReady closed=$isClosed $detail"
        )
    }

    private fun diag(message: String) {
        if (BuildConfig.RAIN_IPC_DIAGNOSTICS) Log.d(DIAGNOSTIC_TAG, message)
    }

    private fun closeFrameFrom(message: Message) {
        val frame = message.data
            .apply { classLoader = RendererFrameEnvelope::class.java.classLoader }
            .getParcelable(RendererService.FRAME_KEY, RendererFrameEnvelope::class.java)
        frame?.close()
    }

    private fun scheduleRequestTimeout(correlationId: String) {
        val timeout = Runnable {
            if (requestWindow.expire(correlationId, SystemClock.elapsedRealtime())) {
                requestTimeouts.remove(correlationId)
                fail("RENDERER_REQUEST_TIMEOUT")
            }
        }
        requestTimeouts[correlationId] = timeout
        mainHandler.postDelayed(timeout, REQUEST_TIMEOUT_MS)
    }

    private fun fail(reason: String) {
        isReady = false
        clearPendingRequests()
        listener.onUnavailable(generation, reason)
    }

    private fun cancelRequestTimeout(correlationId: String) {
        requestTimeouts.remove(correlationId)?.let(mainHandler::removeCallbacks)
    }

    private fun rememberCancelledRequest(correlationId: String) {
        cancelledRequestTimeouts.remove(correlationId)?.let(mainHandler::removeCallbacks)
        val timeout = Runnable {
            cancelledRequestTimeouts.remove(correlationId)
            if (activeRenderCorrelationId == correlationId) {
                activeRenderCorrelationId = null
                fail("RENDERER_CANCEL_TIMEOUT")
            }
        }
        cancelledRequestTimeouts[correlationId] = timeout
        mainHandler.postDelayed(timeout, REQUEST_TIMEOUT_MS)
    }

    private fun consumeCancelledRequest(correlationId: String): Boolean {
        val timeout = cancelledRequestTimeouts.remove(correlationId) ?: return false
        mainHandler.removeCallbacks(timeout)
        return true
    }

    private fun clearPendingRequests() {
        requestTimeouts.values.forEach(mainHandler::removeCallbacks)
        requestTimeouts.clear()
        cancelledRequestTimeouts.values.forEach(mainHandler::removeCallbacks)
        cancelledRequestTimeouts.clear()
        requestWindow.clear()
        activeRenderCorrelationId = null
    }

    private fun unbindInternal() {
        lifecycleDiag("unbind_requested")
        serviceMessenger = null
        isReady = false
        clearPendingRequests()
        val activeConnection = connection
        if (isBound && activeConnection != null) {
            try {
                serviceBinding.unbind(appContext, activeConnection)
            } catch (_: IllegalArgumentException) {
                // Android may already have removed the connection after process death.
            }
        }
        connection = null
        isBound = false
        lifecycleDiag("unbind_complete")
    }

    companion object {
        private const val SHUTDOWN_ACK_TIMEOUT_MS = 2_000L
        private const val REQUEST_TIMEOUT_MS = 10_000L
        private const val DIAGNOSTIC_TAG = "RainIpcDiag"
    }

    private fun checkMainThread() {
        check(Looper.myLooper() == Looper.getMainLooper()) {
            "RendererSupervisor must be called from the main thread"
        }
    }
}
