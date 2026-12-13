package com.rain.browser.engine.renderer

enum class RendererMessageType(val wireValue: Int) {
    HELLO(1),
    HELLO_ACK(2),
    PING(3),
    PONG(4),
    SHUTDOWN(5),
    SHUTDOWN_ACK(6),
    ERROR(7),
    CANCEL(8),
    CANCEL_ACK(9),
    RENDER_FRAME(10),
    FRAME_READY(11);

    companion object {
        fun fromWireValue(value: Int): RendererMessageType? =
            entries.firstOrNull { it.wireValue == value }
    }
}

enum class RendererProtocolError {
    INVALID_VERSION,
    UNKNOWN_MESSAGE_TYPE,
    INVALID_SESSION_ID,
    INVALID_GENERATION,
    INVALID_CORRELATION_ID,
    INVALID_SEQUENCE,
    PAYLOAD_TOO_LARGE,
    SESSION_MISMATCH,
    GENERATION_MISMATCH,
    REPLAYED_OR_OUT_OF_ORDER
}

object RendererProtocol {
    const val CURRENT_MAJOR = 1
    const val CURRENT_MINOR = 0
    const val MAX_IDENTIFIER_LENGTH = 128
    const val MAX_PAYLOAD_BYTES = 64 * 1024
    const val MAX_RESTART_ATTEMPTS = 1
    const val ENVELOPE_KEY = "com.rain.browser.renderer.ENVELOPE"

    fun validate(envelope: RendererEnvelope): RendererProtocolError? {
        if (envelope.protocolMajor != CURRENT_MAJOR ||
            envelope.protocolMinor !in 0..CURRENT_MINOR
        ) return RendererProtocolError.INVALID_VERSION

        if (RendererMessageType.fromWireValue(envelope.messageType) == null) {
            return RendererProtocolError.UNKNOWN_MESSAGE_TYPE
        }
        if (envelope.sessionId.isBlank() ||
            envelope.sessionId.length > MAX_IDENTIFIER_LENGTH
        ) return RendererProtocolError.INVALID_SESSION_ID
        if (envelope.rendererGeneration <= 0L) {
            return RendererProtocolError.INVALID_GENERATION
        }
        if (envelope.correlationId.isBlank() ||
            envelope.correlationId.length > MAX_IDENTIFIER_LENGTH
        ) return RendererProtocolError.INVALID_CORRELATION_ID
        if (envelope.sequence <= 0L) {
            return RendererProtocolError.INVALID_SEQUENCE
        }
        if (envelope.payload.size > MAX_PAYLOAD_BYTES) {
            return RendererProtocolError.PAYLOAD_TOO_LARGE
        }
        return null
    }

    fun create(
        type: RendererMessageType,
        sessionId: String,
        generation: Long,
        correlationId: String,
        sequence: Long,
        payload: ByteArray = byteArrayOf()
    ): RendererEnvelope {
        require(sessionId.isNotBlank() &&
            sessionId.length <= MAX_IDENTIFIER_LENGTH &&
            correlationId.isNotBlank() &&
            correlationId.length <= MAX_IDENTIFIER_LENGTH
        ) {
            "Renderer identifiers exceed the protocol limit"
        }
        require(payload.size <= MAX_PAYLOAD_BYTES) {
            "Renderer payload exceeds the protocol limit"
        }
        return RendererEnvelope(
            protocolMajor = CURRENT_MAJOR,
            protocolMinor = CURRENT_MINOR,
            messageType = type.wireValue,
            sessionId = sessionId,
            rendererGeneration = generation,
            correlationId = correlationId,
            sequence = sequence,
            payload = payload.copyOf()
        )
    }
}
