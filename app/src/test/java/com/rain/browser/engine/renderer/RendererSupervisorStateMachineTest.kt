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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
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

            binding.simulateProcessDeath(connectionIndex = 0)
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(listOf(1L, 2L), readyGenerations)
            assertEquals(2, binding.bindCount)
            assertNotSame(binding.connectionAt(0), binding.connectionAt(1))

            binding.simulateStaleReconnect(connectionIndex = 0)
            binding.simulateBindingDied(connectionIndex = 0)
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(2, binding.bindCount)
            assertEquals(1, binding.helloCount(0))
            assertEquals(1, binding.helloCount(1))
            assertFalse(unavailableReasons.contains("RESTART_LIMIT_REACHED"))

            assertTrue(supervisor.ping())
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(listOf(1L, 2L), pongGenerations)

            binding.simulateProcessDeath(connectionIndex = 1)
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(2, binding.bindCount)
            assertEquals(2, binding.unbindCount)
            assertEquals(listOf(1L, 2L), readyGenerations)
            assertTrue(unavailableReasons.contains("RESTART_LIMIT_REACHED"))

            binding.simulateStaleReconnect(connectionIndex = 1)
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(2, binding.bindCount)
            assertEquals(1, binding.helloCount(1))
            assertEquals(listOf(1L, 2L), readyGenerations)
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
    var unbindCount: Int = 0
        private set

    private val connections = mutableListOf<ServiceConnection>()
    private val binders = mutableListOf<android.os.IBinder>()
    private val helloCounts = mutableListOf<Int>()

    override fun bind(
        context: Context,
        intent: Intent,
        connection: ServiceConnection
    ): Boolean {
        val bindingIndex = connections.size
        bindCount += 1
        connections += connection
        helloCounts += 0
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
                        helloCounts[bindingIndex] += 1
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
        binders += rendererMessenger.binder
        Handler(Looper.getMainLooper()).post {
            connection.onServiceConnected(
                ComponentName(context, RendererService::class.java),
                rendererMessenger.binder
            )
        }
        return true
    }

    override fun unbind(context: Context, connection: ServiceConnection) {
        unbindCount += 1
    }

    fun connectionAt(index: Int): ServiceConnection = connections[index]

    fun helloCount(index: Int): Int = helloCounts[index]

    fun simulateProcessDeath(connectionIndex: Int) {
        connections[connectionIndex].onServiceDisconnected(
            ComponentName(context, RendererService::class.java)
        )
    }

    fun simulateStaleReconnect(connectionIndex: Int) {
        connections[connectionIndex].onServiceConnected(
            ComponentName(context, RendererService::class.java),
            binders[connectionIndex]
        )
    }

    fun simulateBindingDied(connectionIndex: Int) {
        connections[connectionIndex].onBindingDied(
            ComponentName(context, RendererService::class.java)
        )
    }
}
