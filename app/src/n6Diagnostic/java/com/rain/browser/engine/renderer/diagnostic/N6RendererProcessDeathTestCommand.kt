package com.rain.browser.engine.renderer.diagnostic

import android.os.Process
import android.util.Log
import com.rain.browser.engine.renderer.RendererEnvelope

/**
 * N6-only process-death trigger. This source file is compiled only into the n6Diagnostic build type.
 * It is intentionally absent from ordinary debug and release artifacts.
 */
object N6RendererProcessDeathTestCommand {
    const val PAYLOAD = "RAIN_N6_TEST_PROCESS_DEATH_V1"

    @JvmStatic
    fun handle(envelope: RendererEnvelope): Boolean {
        if (!envelope.payload.contentEquals(PAYLOAD.toByteArray(Charsets.UTF_8))) {
            return false
        }

        Log.w(DIAGNOSTIC_TAG, "n6_test_process_death_self_terminate pid=${Process.myPid()}")
        Process.killProcess(Process.myPid())
        return true
    }

    private const val DIAGNOSTIC_TAG = "RainIpcDiag"
}
