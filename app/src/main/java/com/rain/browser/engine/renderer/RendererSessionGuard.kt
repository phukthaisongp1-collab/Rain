package com.rain.browser.engine.renderer

/**
 * Validates one direction of a Renderer session. Each peer maintains its own sequence guard.
 */
class RendererSessionGuard {
    private var activeSessionId: String? = null
    private var activeGeneration: Long = 0L
    private var lastSequence: Long = 0L

    fun begin(sessionId: String, generation: Long): Boolean {
        if (sessionId.isBlank() ||
            sessionId.length > RendererProtocol.MAX_IDENTIFIER_LENGTH ||
            generation <= 0L
        ) return false

        activeSessionId = sessionId
        activeGeneration = generation
        lastSequence = 0L
        return true
    }

    fun validate(envelope: RendererEnvelope): RendererProtocolError? {
        RendererProtocol.validate(envelope)?.let { return it }
        if (activeSessionId != envelope.sessionId) {
            return RendererProtocolError.SESSION_MISMATCH
        }
        if (activeGeneration != envelope.rendererGeneration) {
            return RendererProtocolError.GENERATION_MISMATCH
        }
        if (envelope.sequence <= lastSequence) {
            return RendererProtocolError.REPLAYED_OR_OUT_OF_ORDER
        }
        lastSequence = envelope.sequence
        return null
    }

    fun reset() {
        activeSessionId = null
        activeGeneration = 0L
        lastSequence = 0L
    }
}
