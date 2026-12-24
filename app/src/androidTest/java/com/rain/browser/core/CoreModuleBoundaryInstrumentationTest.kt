package com.rain.browser.core

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rain.browser.core.message.MessageDeliveryMode
import com.rain.browser.core.message.MessageDeliveryPolicy
import com.rain.browser.core.message.MessagePublishResult
import com.rain.browser.core.message.ModuleMessageBus
import com.rain.browser.core.module.FeatureModule
import com.rain.browser.core.capability.ModuleCapabilityEndpoint
import com.rain.browser.core.module.ModuleEntryPoint
import com.rain.browser.core.module.ModuleMessage
import com.rain.browser.core.module.ModuleMessageContract
import com.rain.browser.core.module.ModuleRegistry
import com.rain.browser.core.module.ModuleRequirements
import com.rain.browser.core.module.ModuleRuntimeContext
import com.rain.browser.core.serialization.ModulePayloadCodec
import com.rain.browser.services.storage.database.ModuleDataService
import com.rain.browser.services.storage.database.RainDatabase
import java.io.ByteArrayInputStream
import java.io.OutputStream
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.reflect.KClass

@RunWith(AndroidJUnit4::class)
class CoreModuleBoundaryInstrumentationTest {
    @Test
    fun messageBusUsesSerializedPayloadAndPreservesScopedDelivery() = runBlocking {
        val registry = ModuleRegistry(emptySet())
        val senderModule = MessageTestModule("instrumented-sender", outgoingMessageTypes = setOf(TestMessage::class))
        val receiverModule = MessageTestModule("instrumented-receiver", incomingMessageTypes = setOf(TestMessage::class))
        assertEquals(com.rain.browser.core.module.ModuleRegistrationResult.Registered, registry.register(senderModule))
        assertEquals(com.rain.browser.core.module.ModuleRegistrationResult.Registered, registry.register(receiverModule))
        assertTrue(registry.start(senderModule.id))
        assertTrue(registry.start(receiverModule.id))

        val bus = ModuleMessageBus(registry)
        val sender = bus.forModule(registry.requireCurrentEndpoint(senderModule.id))
        val receiver = bus.forModule(registry.requireCurrentEndpoint(receiverModule.id))
        val original = TestMessage("android-instrumentation")
        val received = async(start = CoroutineStart.UNDISPATCHED) {
            receiver.subscribe(TestMessage::class).first()
        }

        assertEquals(MessagePublishResult.Published, sender.publish(original))
        val decoded = received.await()
        assertEquals(original.value, decoded.value)
        assertNotSame(original, decoded)
    }

    @Test
    fun moduleDatabaseAccessIsIsolatedAndRevokedOnStop() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, RainDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val registry = ModuleRegistry(emptySet())
            val browserModule = RuntimeTestModule("instrumented-browser")
            val downloadModule = RuntimeTestModule("instrumented-downloads")
            assertEquals(com.rain.browser.core.module.ModuleRegistrationResult.Registered, registry.register(browserModule))
            assertEquals(com.rain.browser.core.module.ModuleRegistrationResult.Registered, registry.register(downloadModule))
            assertTrue(registry.start(browserModule.id))
            assertTrue(registry.start(downloadModule.id))

            val service = ModuleDataService(database, registry)
            val browserStore = service.forModule(requireNotNull(browserModule.endpoint))
            val downloadStore = service.forModule(requireNotNull(downloadModule.endpoint))
            browserStore.put("shared-key", "browser-value")

            assertEquals("browser-value", browserStore.get("shared-key"))
            assertNull(downloadStore.get("shared-key"))

            assertTrue(registry.stop(browserModule.id))
            assertThrows(IllegalStateException::class.java) {
                runBlocking { browserStore.get("shared-key") }
            }
            assertNull(downloadStore.get("shared-key"))
        } finally {
            database.close()
        }
    }

    private data class TestMessage(
        val value: String,
    ) : ModuleMessage {
        override val contractId = "rain.test.android-message"
        override val contractVersion = 1
        override val deliveryPolicy = MessageDeliveryPolicy(
            mode = MessageDeliveryMode.RELIABLE,
            maxPendingMessagesPerReceiver = 2,
            maxPendingBytesPerReceiver = 128,
            maxPayloadBytes = 64,
            ttlMillis = 5_000L,
            publishTimeoutMillis = 0L,
        )
    }

    private object TestMessageCodec : ModulePayloadCodec<TestMessage> {
        override val payloadType = TestMessage::class

        override fun encode(value: TestMessage, output: OutputStream) {
            output.write(value.value.toByteArray(Charsets.UTF_8))
        }

        override fun decode(input: ByteArrayInputStream): TestMessage =
            TestMessage(input.readBytes().toString(Charsets.UTF_8))
    }

    private class MessageTestModule(
        override val id: String,
        override val outgoingMessageTypes: Set<KClass<out ModuleMessage>> = emptySet(),
        override val incomingMessageTypes: Set<KClass<out ModuleMessage>> = emptySet(),
    ) : FeatureModule {
        override val nameResId = 0
        override val iconResId = 0
        override val entryPoints: List<ModuleEntryPoint> = emptyList()
        override val messageContracts = (outgoingMessageTypes + incomingMessageTypes).associateWith {
            ModuleMessageContract("rain.test.android-message", 1)
        }
        override val messageCodecs: Map<KClass<out ModuleMessage>, ModulePayloadCodec<out ModuleMessage>> =
            if (outgoingMessageTypes.isEmpty() && incomingMessageTypes.isEmpty()) emptyMap()
            else mapOf(TestMessage::class to TestMessageCodec)
        override val requirements = ModuleRequirements()
    }

    private class RuntimeTestModule(
        override val id: String,
    ) : FeatureModule {
        var endpoint: ModuleCapabilityEndpoint? = null
            private set
        override val nameResId = 0
        override val iconResId = 0
        override val entryPoints: List<ModuleEntryPoint> = emptyList()
        override val outgoingMessageTypes: Set<KClass<out ModuleMessage>> = emptySet()
        override val incomingMessageTypes: Set<KClass<out ModuleMessage>> = emptySet()
        override val requirements = ModuleRequirements()

        override fun onStart(context: ModuleRuntimeContext) {
            endpoint = context.capabilities
        }
    }
}
