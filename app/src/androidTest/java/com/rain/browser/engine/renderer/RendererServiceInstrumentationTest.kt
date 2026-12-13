package com.rain.browser.engine.renderer

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RendererServiceInstrumentationTest {
    @Test
    fun isolatedRendererCompletesHandshakePingAndShutdown() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val component = ComponentName(context, RendererService::class.java)
        val serviceInfo = context.packageManager.getServiceInfo(
            component,
            PackageManager.ComponentInfoFlags.of(0)
        )

        assertEquals("${context.packageName}:renderer", serviceInfo.processName)
        assertTrue(serviceInfo.flags and ServiceInfo.FLAG_ISOLATED_PROCESS != 0)

        val replies = LinkedBlockingQueue<RendererEnvelope>()
        val replyMessenger = Messenger(
            Handler(Looper.getMainLooper()) { message ->
                val envelope = message.data
                    .apply { classLoader = RendererEnvelope::class.java.classLoader }
                    .getParcelable(RendererProtocol.ENVELOPE_KEY, RendererEnvelope::class.java)
                if (envelope != null) replies.offer(envelope)
                true
            }
        )
        val connected = java.util.concurrent.CountDownLatch(1)
        var remote: Messenger? = null
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                remote = binder?.let(::Messenger)
                connected.countDown()
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                remote = null
            }
        }

        assertTrue(context.bindService(
            Intent(context, RendererService::class.java),
            connection,
            Context.BIND_AUTO_CREATE
        ))

        val sessionId = UUID.randomUUID().toString()
        val generation = 1L
        try {
            assertTrue(connected.await(10, TimeUnit.SECONDS))
            val renderer = requireNotNull(remote)

            send(renderer, replyMessenger, RendererProtocol.create(
                RendererMessageType.HELLO, sessionId, generation, "hello", 1L
            ))
            assertEquals(
                RendererMessageType.HELLO_ACK.wireValue,
                nextReply(replies).messageType
            )

            send(renderer, replyMessenger, RendererProtocol.create(
                RendererMessageType.PING, sessionId, generation, "ping", 2L
            ))
            assertEquals(
                RendererMessageType.PONG.wireValue,
                nextReply(replies).messageType
            )

            send(renderer, replyMessenger, RendererProtocol.create(
                RendererMessageType.SHUTDOWN, sessionId, generation, "shutdown", 3L
            ))
            assertEquals(
                RendererMessageType.SHUTDOWN_ACK.wireValue,
                nextReply(replies).messageType
            )
        } finally {
            context.unbindService(connection)
        }
    }

    @Test
    fun isolatedRendererAcknowledgesCancellationAndRejectsOldSession() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val replies = LinkedBlockingQueue<RendererEnvelope>()
        val replyMessenger = Messenger(
            Handler(Looper.getMainLooper()) { message ->
                val envelope = message.data
                    .apply { classLoader = RendererEnvelope::class.java.classLoader }
                    .getParcelable(RendererProtocol.ENVELOPE_KEY, RendererEnvelope::class.java)
                if (envelope != null) replies.offer(envelope)
                true
            }
        )
        val connected = java.util.concurrent.CountDownLatch(1)
        var remote: Messenger? = null
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                remote = binder?.let(::Messenger)
                connected.countDown()
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                remote = null
            }
        }
        assertTrue(context.bindService(
            Intent(context, RendererService::class.java),
            connection,
            Context.BIND_AUTO_CREATE
        ))
        try {
            assertTrue(connected.await(10, TimeUnit.SECONDS))
            val renderer = requireNotNull(remote)
            val sessionId = UUID.randomUUID().toString()
            send(renderer, replyMessenger, RendererProtocol.create(
                RendererMessageType.HELLO, sessionId, 2L, "hello", 1L
            ))
            assertEquals(RendererMessageType.HELLO_ACK.wireValue, nextReply(replies).messageType)

            send(renderer, replyMessenger, RendererProtocol.create(
                RendererMessageType.CANCEL, sessionId, 2L, "cancel-1", 2L
            ))
            val cancelled = nextReply(replies)
            assertEquals(RendererMessageType.CANCEL_ACK.wireValue, cancelled.messageType)
            assertEquals("cancel-1", cancelled.correlationId)

            send(renderer, replyMessenger, RendererProtocol.create(
                RendererMessageType.PING, sessionId, 1L, "stale", 3L
            ))
            val stale = nextReply(replies)
            assertEquals(RendererMessageType.ERROR.wireValue, stale.messageType)
        } finally {
            context.unbindService(connection)
        }
    }

    @Test
    fun frameDescriptorParcelTransferRetainsIndependentOwnership() {
        val pipe = android.os.ParcelFileDescriptor.createPipe()
        val frame = RendererFrameEnvelope(
            byteLength = 32L * 32L * 4L,
            width = 32,
            height = 32,
            strideBytes = 32 * 4,
            pixelFormat = RendererFrameEnvelope.PIXEL_FORMAT_RGBA_8888,
            sequence = 1L,
            rendererGeneration = 1L,
            descriptorLease = RendererDescriptorLease(pipe[0])
        )
        val parcel = android.os.Parcel.obtain()
        var received: RendererFrameEnvelope? = null
        try {
            assertEquals(null, frame.validate())
            frame.writeToParcel(parcel, 0)
            parcel.setDataPosition(0)
            val restored = RendererFrameEnvelope.CREATOR.createFromParcel(parcel)
            received = restored
            assertEquals(null, restored.validate())
            frame.close()
            assertEquals(null, restored.validate())
        } finally {
            received?.close()
            frame.close()
            parcel.recycle()
            pipe[1].close()
        }
    }

    @Test
    fun frameEnvelopeRejectsMismatchedByteLength() {
        val pipe = android.os.ParcelFileDescriptor.createPipe()
        val frame = frame(pipe[0], byteLength = 3L)
        try {
            assertEquals(RendererFrameError.INVALID_LENGTH, frame.validate())
        } finally {
            frame.close()
            pipe[1].close()
        }
    }

    @Test
    fun frameEnvelopeCloseIsIdempotent() {
        val pipe = android.os.ParcelFileDescriptor.createPipe()
        val frame = frame(pipe[0], byteLength = 4L)
        try {
            assertNull(frame.validate())
            frame.close()
            frame.close()
            assertEquals(RendererFrameError.DESCRIPTOR_CLOSED, frame.validate())
        } finally {
            frame.close()
            pipe[1].close()
        }
    }

    @Test
    fun hostSupervisorBindsPingsAndClosesRenderer() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val ready = java.util.concurrent.CountDownLatch(1)
        val pong = java.util.concurrent.CountDownLatch(1)
        val unavailable = LinkedBlockingQueue<String>()
        val supervisor = RendererSupervisor(
            context,
            object : RendererListener {
                override fun onReady(generation: Long) {
                    ready.countDown()
                }

                override fun onPong(generation: Long) {
                    pong.countDown()
                }

                override fun onUnavailable(generation: Long, reason: String) {
                    unavailable.offer(reason)
                }
            }
        )

        instrumentation.runOnMainSync {
            assertTrue(supervisor.bind())
        }
        try {
            assertTrue(ready.await(10, TimeUnit.SECONDS))
            instrumentation.runOnMainSync {
                assertTrue(supervisor.ping())
            }
            assertTrue(pong.await(10, TimeUnit.SECONDS))
            assertTrue(unavailable.isEmpty())
        } finally {
            instrumentation.runOnMainSync {
                supervisor.close()
            }
        }
    }

    @Test
    fun hostSupervisorRestartIsBoundedAndAdvancesGeneration() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val readyGenerations = LinkedBlockingQueue<Long>()
        val unavailable = LinkedBlockingQueue<String>()
        val supervisor = RendererSupervisor(
            context,
            object : RendererListener {
                override fun onReady(generation: Long) {
                    readyGenerations.offer(generation)
                }

                override fun onPong(generation: Long) = Unit

                override fun onUnavailable(generation: Long, reason: String) {
                    unavailable.offer(reason)
                }
            }
        )

        instrumentation.runOnMainSync {
            assertTrue(supervisor.bind())
        }
        try {
            val firstGeneration = readyGenerations.poll(10, TimeUnit.SECONDS)
                ?: throw AssertionError("Initial Renderer did not become ready")
            instrumentation.runOnMainSync {
                assertTrue(supervisor.restartWithinLimit())
            }
            val secondGeneration = readyGenerations.poll(10, TimeUnit.SECONDS)
                ?: throw AssertionError("Renderer did not become ready after bounded restart")
            assertTrue(secondGeneration > firstGeneration)
            instrumentation.runOnMainSync {
                assertTrue(!supervisor.restartWithinLimit())
            }
            assertTrue(unavailable.contains("RESTART_LIMIT_REACHED"))
        } finally {
            instrumentation.runOnMainSync {
                supervisor.close()
            }
        }
    }

    private fun frame(
        descriptor: android.os.ParcelFileDescriptor,
        byteLength: Long
    ): RendererFrameEnvelope = RendererFrameEnvelope(
        byteLength = byteLength,
        width = 1,
        height = 1,
        strideBytes = 4,
        pixelFormat = RendererFrameEnvelope.PIXEL_FORMAT_RGBA_8888,
        sequence = 1L,
        rendererGeneration = 1L,
        descriptorLease = RendererDescriptorLease(descriptor)
    )

    private fun send(
        target: Messenger,
        replyTo: Messenger,
        envelope: RendererEnvelope
    ) {
        val data = Bundle().apply {
            putParcelable(RendererProtocol.ENVELOPE_KEY, envelope)
        }
        target.send(Message.obtain(null, 0).apply {
            this.data = data
            this.replyTo = replyTo
        })
    }

    private fun nextReply(replies: LinkedBlockingQueue<RendererEnvelope>): RendererEnvelope =
        replies.poll(10, TimeUnit.SECONDS)
            ?: throw AssertionError("Timed out waiting for Renderer response")
}
