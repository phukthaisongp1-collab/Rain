package com.rain.browser.browser.engine.renderer

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.Process
import com.rain.browser.browser.engine.ipc.IRainRendererService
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

    private val binder = object : IRainRendererService.Stub() {
        override fun negotiateSession(
            hello: com.rain.browser.browser.engine.ipc.RendererProtocolEnvelope,
        ): RendererProtocolInfo {
            requireIsolatedProcess()
            check(activeSessionId == null) {
                "Renderer session has already been initialized."
            }
            require(hello.messageType ==
                com.rain.browser.browser.engine.ipc.RendererMessageType.HELLO
            ) {
                "First Renderer message must be HELLO."
            }
            require(hello.documentGeneration == 0L && hello.sequenceNumber == 1L) {
                "HELLO must start at generation zero and sequence one."
            }

            activeSessionId = hello.sessionId
            activePageId = hello.pageId

            return RendererProtocolInfo(
                protocolMajor = RendererProtocolInfo.PROTOCOL_MAJOR,
                protocolMinor = RendererProtocolInfo.PROTOCOL_MINOR,
                supportedFeatureBits = 0L,
            )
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
