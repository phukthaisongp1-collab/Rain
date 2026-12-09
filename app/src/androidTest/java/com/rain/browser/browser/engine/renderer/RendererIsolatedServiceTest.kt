package com.rain.browser.browser.engine.renderer

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.rain.browser.browser.engine.ipc.IRainRendererService
import com.rain.browser.browser.engine.ipc.RendererMessageType
import com.rain.browser.browser.engine.ipc.RendererProtocolEnvelope
import com.rain.browser.browser.engine.ipc.RendererProtocolInfo
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RendererIsolatedServiceTest {

    @Test
    fun rejectsReplayedAndCrossPageEnvelopesOverBinder() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val connected = CountDownLatch(1)
        val binderReference = AtomicReference<IBinder?>()
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                binderReference.set(service)
                connected.countDown()
            }

            override fun onServiceDisconnected(name: ComponentName?) = Unit
        }
        val instanceName = "renderer_test_" + UUID.randomUUID().toString().replace("-", "")
        assertTrue(
            context.bindIsolatedService(
                Intent(context, RendererService::class.java),
                Context.BIND_AUTO_CREATE,
                instanceName,
                context.mainExecutor,
                connection,
            )
        )

        try {
            assertTrue(connected.await(10, TimeUnit.SECONDS))
            val renderer = IRainRendererService.Stub.asInterface(
                requireNotNull(binderReference.get())
            )
            renderer.negotiateSession(createHelloEnvelope())

            val validMessage = createControlEnvelope(
                page = "abcdef0123456789abcdef0123456789",
                sequence = 2L,
            )
            renderer.validateEnvelope(validMessage)

            assertThrows(IllegalArgumentException::class.java) {
                renderer.validateEnvelope(validMessage)
            }
            assertThrows(IllegalArgumentException::class.java) {
                renderer.validateEnvelope(
                    createControlEnvelope(
                        page = "ffffffffffffffffffffffffffffffff",
                        sequence = 3L,
                    )
                )
            }
            assertThrows(IllegalArgumentException::class.java) {
                renderer.validateEnvelope(
                    createControlEnvelope(
                        page = "abcdef0123456789abcdef0123456789",
                        generation = 1L,
                        sequence = 3L,
                    )
                )
            }
            assertThrows(IllegalArgumentException::class.java) {
                renderer.validateEnvelope(
                    createControlEnvelope(
                        page = "abcdef0123456789abcdef0123456789",
                        sequence = 3L,
                        type = RendererMessageType.PAGE_TITLE,
                    )
                )
            }

            renderer.validateEnvelope(
                createControlEnvelope(
                    page = "abcdef0123456789abcdef0123456789",
                    sequence = 3L,
                )
            )
        } finally {
            context.unbindService(connection)
        }
    }

    private fun createHelloEnvelope() = RendererProtocolEnvelope(
        protocolMajor = RendererProtocolEnvelope.PROTOCOL_MAJOR,
        protocolMinor = RendererProtocolEnvelope.PROTOCOL_MINOR,
        sessionId = "0123456789abcdef0123456789abcdef",
        pageId = "abcdef0123456789abcdef0123456789",
        documentGeneration = 0L,
        sequenceNumber = 1L,
        requestId = "11111111111111111111111111111111",
        messageType = RendererMessageType.HELLO,
    )

    private fun createControlEnvelope(
        page: String,
        generation: Long = 0L,
        sequence: Long,
        type: RendererMessageType = RendererMessageType.UPDATE_VIEWPORT,
    ) = RendererProtocolEnvelope(
        protocolMajor = RendererProtocolEnvelope.PROTOCOL_MAJOR,
        protocolMinor = RendererProtocolEnvelope.PROTOCOL_MINOR,
        sessionId = "0123456789abcdef0123456789abcdef",
        pageId = page,
        documentGeneration = generation,
        sequenceNumber = sequence,
        requestId = sequence.toString().padStart(32, '0'),
        messageType = type,
    )

    @Test
    fun bindsUniqueIsolatedInstanceAndNegotiatesProtocolV1() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val connected = CountDownLatch(1)
        val binderReference = AtomicReference<IBinder?>()
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                binderReference.set(service)
                connected.countDown()
            }

            override fun onServiceDisconnected(name: ComponentName?) = Unit
        }
        val instanceName = "renderer_test_" + UUID.randomUUID().toString().replace("-", "")
        val bound = context.bindIsolatedService(
            Intent(context, RendererService::class.java),
            Context.BIND_AUTO_CREATE,
            instanceName,
            context.mainExecutor,
            connection,
        )

        assertTrue("Android rejected isolated Renderer binding.", bound)

        try {
            assertTrue(
                "Isolated Renderer did not connect within the test deadline.",
                connected.await(10, TimeUnit.SECONDS),
            )
            val remoteBinder = binderReference.get()
            assertNotNull("Renderer connected without an AIDL Binder.", remoteBinder)

            val renderer = IRainRendererService.Stub.asInterface(requireNotNull(remoteBinder))
            val protocolInfo = renderer.negotiateSession(createHelloEnvelope())

            // RendererService checks Process.isIsolated() before returning this response.
            assertEquals(RendererProtocolInfo.PROTOCOL_MAJOR, protocolInfo.protocolMajor)
            assertEquals(RendererProtocolInfo.PROTOCOL_MINOR, protocolInfo.protocolMinor)
            assertEquals(0L, protocolInfo.supportedFeatureBits)
        } finally {
            context.unbindService(connection)
        }
    }
}
