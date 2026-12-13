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

/**
 * Isolated B3 Renderer process endpoint. It accepts only bounded synthetic control messages;
 * no page content, network access, credentials, storage or native rendering is implemented here.
 */
class RendererService : Service() {
    private val sessionGuard = RendererSessionGuard()
    private var replyMessenger: Messenger? = null
    private var outboundSequence = 0L

    private val incomingMessenger by lazy {
        Messenger(Handler(Looper.getMainLooper(), ::handleMessage))
    }

    override fun onBind(intent: Intent?): IBinder = incomingMessenger.binder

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
                reply(message, envelope, RendererMessageType.HELLO_ACK, "1.0")
            }

            RendererMessageType.PING -> {
                val error = sessionGuard.validate(envelope)
                if (error != null) {
                    reply(message, envelope, RendererMessageType.ERROR, error.name)
                } else {
                    reply(message, envelope, RendererMessageType.PONG, "OK")
                }
            }

            RendererMessageType.CANCEL -> {
                val error = sessionGuard.validate(envelope)
                if (error != null) {
                    reply(message, envelope, RendererMessageType.ERROR, error.name)
                } else {
                    // The B3 skeleton has no asynchronous page work to interrupt yet.
                    // Acknowledge cancellation so the protocol is ready for later work units.
                    reply(message, envelope, RendererMessageType.CANCEL_ACK, "CANCELLED")
                }
            }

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

    private fun reply(
        request: Message,
        source: RendererEnvelope,
        type: RendererMessageType,
        result: String
    ) {
        val target = request.replyTo ?: replyMessenger ?: return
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
        try {
            target.send(Message.obtain(null, 0).apply { this.data = data })
        } catch (_: RemoteException) {
            sessionGuard.reset()
            replyMessenger = null
        }
    }
}
