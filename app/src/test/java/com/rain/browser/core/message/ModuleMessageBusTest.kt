package com.rain.browser.core.message

import com.rain.browser.core.module.FeatureModule
import com.rain.browser.core.module.ModuleEntryPoint
import com.rain.browser.core.module.ModuleMessage
import com.rain.browser.core.module.ModuleRegistry
import com.rain.browser.core.module.ModuleRequirements
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.reflect.KClass

class ModuleMessageBusTest {
    @Test
    fun publishesToEveryReceiverThatDeclaredTheMessageType() = runBlocking {
        val registry = ModuleRegistry(emptySet())
        registry.register(
            TestFeatureModule(
                id = "sender",
                outgoing = setOf(TestMessage::class),
            ),
        )
        registry.register(
            TestFeatureModule(
                id = "receiver-a",
                incoming = setOf(TestMessage::class),
            ),
        )
        registry.register(
            TestFeatureModule(
                id = "receiver-b",
                incoming = setOf(TestMessage::class),
            ),
        )
        val bus = ModuleMessageBus(registry)
        val message = TestMessage("hello")

        val receiverA = async(start = CoroutineStart.UNDISPATCHED) {
            bus.subscribe("receiver-a", TestMessage::class).first()
        }
        val receiverB = async(start = CoroutineStart.UNDISPATCHED) {
            bus.subscribe("receiver-b", TestMessage::class).first()
        }

        assertEquals(MessagePublishResult.Published, bus.publish("sender", message))
        assertEquals(message, receiverA.await())
        assertEquals(message, receiverB.await())
        assertTrue(pendingMessages(bus).isEmpty())
    }

    @Test
    fun retainsMessageUntilReceiverSubscribesAndConsumesIt() = runBlocking {
        val registry = ModuleRegistry(emptySet())
        registry.register(
            TestFeatureModule(
                id = "sender",
                outgoing = setOf(TestMessage::class),
            ),
        )
        registry.register(
            TestFeatureModule(
                id = "receiver",
                incoming = setOf(TestMessage::class),
            ),
        )
        val bus = ModuleMessageBus(registry)
        val message = TestMessage("wait for receiver")

        assertEquals(MessagePublishResult.Published, bus.publish("sender", message))
        assertEquals(message, bus.subscribe("receiver", TestMessage::class).first())
        assertTrue(pendingMessages(bus).isEmpty())
    }

    @Test
    fun retainsBroadcastForEveryEligibleReceiverIndependently() = runBlocking {
        val registry = ModuleRegistry(emptySet())
        registry.register(TestFeatureModule("sender", outgoing = setOf(TestMessage::class)))
        registry.register(TestFeatureModule("receiver-a", incoming = setOf(TestMessage::class)))
        registry.register(TestFeatureModule("receiver-b", incoming = setOf(TestMessage::class)))
        val bus = ModuleMessageBus(registry)
        val message = TestMessage("broadcast")

        assertEquals(MessagePublishResult.Published, bus.publish("sender", message))
        assertEquals(message, bus.subscribe("receiver-a", TestMessage::class).first())
        assertEquals(1, pendingMessages(bus).size)
        assertEquals(message, bus.subscribe("receiver-b", TestMessage::class).first())
        assertTrue(pendingMessages(bus).isEmpty())
    }

    @Test
    fun queuesMultipleMessagesInOrderForLateReceiver() = runBlocking {
        val registry = ModuleRegistry(emptySet())
        registry.register(TestFeatureModule("sender", outgoing = setOf(TestMessage::class)))
        registry.register(TestFeatureModule("receiver", incoming = setOf(TestMessage::class)))
        val bus = ModuleMessageBus(registry)
        val first = TestMessage("first")
        val second = TestMessage("second")

        assertEquals(MessagePublishResult.Published, bus.publish("sender", first))
        assertEquals(MessagePublishResult.Published, bus.publish("sender", second))

        val received = bus.subscribe("receiver", TestMessage::class).take(2).toList()
        assertEquals(listOf(first, second), received)
        assertTrue(pendingMessages(bus).isEmpty())
    }

    @Test
    fun rejectsPublishWhenPendingQueueReachesItsCapacity() = runBlocking {
        val registry = ModuleRegistry(emptySet())
        registry.register(TestFeatureModule("sender", outgoing = setOf(TestMessage::class)))
        registry.register(TestFeatureModule("receiver", incoming = setOf(TestMessage::class)))
        val bus = ModuleMessageBus(registry)

        repeat(512) { index ->
            assertEquals(
                MessagePublishResult.Published,
                bus.publish("sender", TestMessage("message-$index")),
            )
        }

        assertEquals(512, pendingMessages(bus).size)
        assertEquals(
            MessagePublishResult.QueueFull,
            bus.publish("sender", TestMessage("overflow")),
        )
        assertEquals(512, pendingMessages(bus).size)
    }

    @Test
    fun publishingWithoutEligibleReceiversDoesNotFail() = runBlocking {
        val registry = ModuleRegistry(emptySet())
        registry.register(
            TestFeatureModule(
                id = "sender",
                outgoing = setOf(TestMessage::class),
            ),
        )
        val bus = ModuleMessageBus(registry)

        assertEquals(
            MessagePublishResult.Published,
            bus.publish("sender", TestMessage("no receiver")),
        )
        assertTrue(pendingMessages(bus).isEmpty())
    }

    @Test
    fun rejectsMessageTypeNotDeclaredBySender() = runBlocking {
        val registry = ModuleRegistry(emptySet())
        registry.register(TestFeatureModule(id = "sender"))
        val bus = ModuleMessageBus(registry)

        assertEquals(
            MessagePublishResult.MessageTypeNotDeclared,
            bus.publish("sender", TestMessage("not declared")),
        )
    }

    @Test
    fun rejectsUnknownSender() = runBlocking {
        val bus = ModuleMessageBus(ModuleRegistry(emptySet()))

        assertEquals(
            MessagePublishResult.SenderNotRegistered,
            bus.publish("missing", TestMessage("unknown sender")),
        )
    }

    @Test
    fun rejectsSubscriptionForUndeclaredIncomingType() {
        val registry = ModuleRegistry(emptySet())
        registry.register(TestFeatureModule(id = "receiver"))
        val bus = ModuleMessageBus(registry)

        assertThrows(IllegalArgumentException::class.java) {
            bus.subscribe("receiver", TestMessage::class)
        }
    }

    @Test
    fun messageEnvelopeContainsNoRequestHeaderFields() {
        val envelopeClass = Class.forName(
            "com.rain.browser.core.message.ModuleMessageBus\$MessageEnvelope",
        )
        val fieldNames = envelopeClass.declaredFields
            .filterNot { it.isSynthetic }
            .map { it.name }
            .toSet()

        assertEquals(setOf("senderModuleId", "message"), fieldNames)
        assertFalse(fieldNames.any { it in FORBIDDEN_HEADER_FIELDS })
        assertTrue(TestMessage::class.java.declaredFields.none {
            it.name.lowercase() in FORBIDDEN_HEADER_FIELDS
        })
    }

    private fun pendingMessages(bus: ModuleMessageBus): List<*> {
        val field = ModuleMessageBus::class.java.getDeclaredField("pendingMessages")
        field.isAccessible = true
        val state = field.get(bus) as StateFlow<*>
        return state.value as List<*>
    }

    private data class TestMessage(val value: String) : ModuleMessage

    private class TestFeatureModule(
        override val id: String,
        private val outgoing: Set<KClass<out ModuleMessage>> = emptySet(),
        private val incoming: Set<KClass<out ModuleMessage>> = emptySet(),
    ) : FeatureModule {
        override val nameResId: Int = 0
        override val iconResId: Int = 0
        override val entryPoints: List<ModuleEntryPoint> = emptyList()
        override val outgoingMessageTypes: Set<KClass<out ModuleMessage>> = outgoing
        override val incomingMessageTypes: Set<KClass<out ModuleMessage>> = incoming
        override val requirements = ModuleRequirements()
    }

    private companion object {
        val FORBIDDEN_HEADER_FIELDS = setOf(
            "cookie",
            "authorization",
            "token",
            "referer",
            "headers",
        )
    }
}
