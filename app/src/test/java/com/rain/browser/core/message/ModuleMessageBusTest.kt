package com.rain.browser.core.message

import com.rain.browser.core.module.FeatureModule
import com.rain.browser.core.module.ModuleEntryPoint
import com.rain.browser.core.module.ModuleMessage
import com.rain.browser.core.module.ModuleRegistry
import com.rain.browser.core.module.ModuleRequirements
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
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
    }

    @Test
    fun publishingWithoutSubscribersDoesNotFail() = runBlocking {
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
