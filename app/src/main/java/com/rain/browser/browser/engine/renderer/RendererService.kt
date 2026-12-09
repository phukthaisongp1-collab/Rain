package com.rain.browser.browser.engine.renderer

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.Process
import com.rain.browser.browser.engine.ipc.IRainRendererService
import com.rain.browser.browser.engine.ipc.RendererMessageType
import com.rain.browser.browser.engine.ipc.RendererProtocolEnvelope
import com.rain.browser.browser.engine.ipc.RendererProtocolInfo

/**
 * Minimal isolated-process endpoint for the RAIN-owned Renderer.
 *
 * This bootstrap exposes protocol metadata only. It does not load pages,
 * access the network, access app storage, or communicate with Core.
 */
class RendererService : Service() {

    private var activeSessionId: String? = null
    private var activePageId: String? = null
    private var activeGeneration: Long = 0L
    private var lastAcceptedSequence: Long = 0L

    private val binder = object : IRainRendererService.Stub() {
        @Synchronized
        override fun negotiateSession(
            hello: RendererProtocolEnvelope,
        ): RendererProtocolInfo {
            requireIsolatedProcess()
            check(activeSessionId == null) {
                "Renderer session has already been initialized."
            }
            require(hello.messageType ==
                RendererMessageType.HELLO
            ) {
                "First Renderer message must be HELLO."
            }
            require(hello.documentGeneration == 0L && hello.sequenceNumber == 1L) {
                "HELLO must start at generation zero and sequence one."
            }

            activeSessionId = hello.sessionId
            activePageId = hello.pageId
            activeGeneration = hello.documentGeneration
            lastAcceptedSequence = hello.sequenceNumber

            return RendererProtocolInfo(
                protocolMajor = RendererProtocolInfo.PROTOCOL_MAJOR,
                protocolMinor = RendererProtocolInfo.PROTOCOL_MINOR,
                supportedFeatureBits = 0L,
            )
        }

        @Synchronized
        override fun validateEnvelope(message: RendererProtocolEnvelope) {
            requireIsolatedProcess()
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

    override fun onCreate() {
        super.onCreate()
        requireIsolatedProcess()
    }

    override fun onBind(intent: Intent?): IBinder {
        requireIsolatedProcess()
        return binder
    }

    private fun requireIsolatedProcess() {
        check(Process.isIsolated()) {
            "RendererService must run inside an Android isolated process."
        }
    }
}
