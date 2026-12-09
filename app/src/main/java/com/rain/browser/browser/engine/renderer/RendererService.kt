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

    private val binder = object : IRainRendererService.Stub() {
        override fun getProtocolInfo(): RendererProtocolInfo {
            requireIsolatedProcess()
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
