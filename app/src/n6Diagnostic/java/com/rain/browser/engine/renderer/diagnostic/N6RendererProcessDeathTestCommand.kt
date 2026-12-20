package com.rain.browser.engine.renderer.diagnostic

import android.os.Process
import android.util.Log
import com.rain.browser.engine.renderer.RendererEnvelope
import com.rain.browser.engine.renderer.RendererMessageType
import com.rain.browser.engine.renderer.RendererSupervisor
import java.util.UUID

/**
 * Diagnostic-only control for exercising the isolated Renderer process lifecycle.
 * This source is included only in debug and n6Diagnostic variants, never release.
 */
object N6RendererProcessDeathTestCommand {
    const val PAYLOAD = "RAIN_N6_TEST_PROCESS_DEATH_V1"
    const val CRASH_PAYLOAD = "RAIN_N6_TEST_UNCAUGHT_CRASH_V1"

    @JvmStatic
    fun send(
        supervisor: RendererSupervisor,
        payload: String = PAYLOAD
    ): Boolean {
        val sendMethod = RendererSupervisor::class.java.getDeclaredMethod(
            "send",
            RendererMessageType::class.java,
            String::class.java,
            ByteArray::class.java
        )
        sendMethod.isAccessible = true
        return sendMethod.invoke(
            supervisor,
            RendererMessageType.PING,
            "n6-process-death-${UUID.randomUUID()}",
            payload.toByteArray(Charsets.UTF_8)
        ) as? Boolean ?: false
    }

    @JvmStatic
    fun handle(envelope: RendererEnvelope): Boolean {
        return when (envelope.payload.toString(Charsets.UTF_8)) {
            PAYLOAD -> {
                Log.w(DIAGNOSTIC_TAG, "n6_test_process_death_self_terminate pid=${Process.myPid()}")
                Process.killProcess(Process.myPid())
                true
            }
            CRASH_PAYLOAD -> {
                Log.e(DIAGNOSTIC_TAG, "n6_test_uncaught_renderer_crash pid=${Process.myPid()}")
                throw IllegalStateException("N6 diagnostic uncaught Renderer crash")
            }
            else -> false
        }
    }

    private const val DIAGNOSTIC_TAG = "RainIpcDiag"
}
