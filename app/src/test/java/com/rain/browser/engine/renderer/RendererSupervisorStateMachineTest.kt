package com.rain.browser.engine.renderer

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.os.Messenger
import androidx.test.core.app.ApplicationProvider
import java.util.concurrent.CopyOnWriteArrayList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@LooperMode(LooperMode.Mode.PAUSED)
class RendererSupervisorStateMachineTest {
    @Test
    fun processDeathRebindsOnceAndHonorsRestartLimitWithFakeConnection() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val binding = FakeRendererServiceBinding(context)
        val readyGenerations = CopyOnWriteArrayList<Long>()
        val unavailableReasons = CopyOnWriteArrayList<String>()
        val pongGenerations = CopyOnWriteArrayList<Long>()
        val supervisor = RendererSupervisor(
            context,
            object : RendererListener {
                override fun onReady(generation: Long) {
                    readyGenerations += generation
                }

                override fun onPong(generation: Long) {
                    pongGenerations += generation
                }

                override fun onUnavailable(generation: Long, reason: String) {
                    unavailableReasons += reason
                }
            },
            binding
        )

        try {
            assertTrue(supervisor.bind())
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(listOf(1L), readyGenerations)

            assertTrue(supervisor.ping())
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(listOf(1L), pongGenerations)

            binding.simulateProcessDeath()
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(listOf(1L, 2L), readyGenerations)
            assertEquals(2, binding.bindCount)

            assertTrue(supervisor.ping())
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(listOf(1L, 2L), pongGenerations)

            binding.simulateProcessDeath()
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(2, binding.bindCount)
            assertEquals(listOf(1L, 2L), readyGenerations)
            assertTrue(unavailableReasons.contains("RESTART_LIMIT_REACHED"))
        } finally {
            supervisor.close()
            shadowOf(Looper.getMainLooper()).idle()
        }
    }
}

private class FakeRendererServiceBinding(
    private val context: Context
) : RendererServiceBinding {
    var bindCount: Int = 0
        private set

    private var activeConnection: ServiceConnection? = null

    override fun bind(
        context: Context,
        intent: Intent,
        connection: ServiceConnection
    ): Boolean {
        bindCount += 1
        activeConnection = connection
        var outboundSequence = 0L
        val rendererMessenger = Messenger(
            Handler(Looper.getMainLooper()) { request ->
                val envelope = request.data
                    .apply { classLoader = RendererEnvelope::class.java.classLoader }
                    .getParcelable(RendererProtocol.ENVELOPE_KEY, RendererEnvelope::class.java)
                    ?: return@Handler true
                val requestType = RendererMessageType.fromWireValue(envelope.messageType)
                    ?: return@Handler true
                val responseType = when (requestType) {
                    RendererMessageType.HELLO -> {
                        outboundSequence = 1L
                        RendererMessageType.HELLO_ACK
                    }
                    RendererMessageType.PING -> {
                        outboundSequence += 1L
                        RendererMessageType.PONG
                    }
                    RendererMessageType.SHUTDOWN -> {
                        outboundSequence += 1L
                        RendererMessageType.SHUTDOWN_ACK
                    }
                    else -> return@Handler true
                }
                val response = RendererProtocol.create(
                    type = responseType,
                    sessionId = envelope.sessionId,
                    generation = envelope.rendererGeneration,
                    correlationId = envelope.correlationId,
                    sequence = outboundSequence,
                    payload = if (responseType == RendererMessageType.HELLO_ACK) {
                        "1.0".toByteArray(Charsets.UTF_8)
                    } else {
                        "OK".toByteArray(Charsets.UTF_8)
                    }
                )
                val data = Bundle().apply {
                    putParcelable(RendererProtocol.ENVELOPE_KEY, response)
                }
                request.replyTo?.send(Message.obtain(null, 0).apply { this.data = data })
                true
            }
        )
        Handler(Looper.getMainLooper()).post {
            connection.onServiceConnected(
                ComponentName(context, RendererService::class.java),
                rendererMessenger.binder
            )
        }
        return true
    }

    override fun unbind(context: Context, connection: ServiceConnection) {
        if (activeConnection === connection) activeConnection = null
    }

    fun simulateProcessDeath() {
        val connection = checkNotNull(activeConnection) {
            "No active fake Renderer connection to disconnect"
        }
        connection.onServiceDisconnected(
            ComponentName(context, RendererService::class.java)
        )
    }
}
