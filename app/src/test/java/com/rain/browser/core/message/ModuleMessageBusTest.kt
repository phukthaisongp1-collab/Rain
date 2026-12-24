package com.rain.browser.core.message

import com.rain.browser.core.module.FeatureModule
import com.rain.browser.core.module.ModuleEntryPoint
import com.rain.browser.core.module.ModuleMessage
import com.rain.browser.core.module.ModuleMessageContract
import com.rain.browser.core.module.ModuleRegistry
import com.rain.browser.core.module.ModuleRequirements
import com.rain.browser.core.serialization.ModulePayloadCodec
import java.io.ByteArrayInputStream
import java.io.OutputStream
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.reflect.KClass

class ModuleMessageBusTest {
    @Test
    fun publishesToEveryReceiverThatDeclaredTheMessageType() = runBlocking {
        val registry = registryWithReceivers()
        assertTrue(registry.start("receiver-a"))
        assertTrue(registry.start("receiver-b"))
        val bus = ModuleMessageBus(registry)
        val message = TestMessage("hello")
        val receiverA = async(start = CoroutineStart.UNDISPATCHED) {
            bus.forModule(registry.requireCurrentEndpoint("receiver-a")).subscribe(TestMessage::class).first()
        }
        val receiverB = async(start = CoroutineStart.UNDISPATCHED) {
            bus.forModule(registry.requireCurrentEndpoint("receiver-b")).subscribe(TestMessage::class).first()
        }
        assertEquals(MessagePublishResult.Published, bus.publish("sender", message))
        val receivedA = receiverA.await()
        val receivedB = receiverB.await()
        assertEquals(message, receivedA)
        assertEquals(message, receivedB)
        assertNotSame(message, receivedA)
        assertNotSame(message, receivedB)
        assertTrue(pendingMessages(bus).isEmpty())
    }

    @Test
    fun scopedEndpointsBindSenderAndReceiverIdentity() = runBlocking {
        val registry = registryWithReceivers(includeSecondReceiver = false)
        registry.start("sender")
        registry.start("receiver-a")
        val bus = ModuleMessageBus(registry)
        val sender = bus.forModule(registry.requireCurrentEndpoint("sender"))
        val receiver = bus.forModule(registry.requireCurrentEndpoint("receiver-a"))
        val message = TestMessage("scoped")

        val pending = async(start = CoroutineStart.UNDISPATCHED) {
            receiver.subscribe(TestMessage::class).first()
        }
        assertEquals(MessagePublishResult.Published, sender.publish(message))
        assertEquals(message, pending.await())
        assertTrue(pendingMessages(bus).isEmpty())
    }

    @Test
    fun staleSenderEndpointCannotPublishAfterModuleRestart() = runBlocking {
        val registry = registryWithReceivers(includeSecondReceiver = false)
        assertTrue(registry.start("sender"))
        val bus = ModuleMessageBus(registry)
        val staleEndpoint = bus.forModule(registry.requireCurrentEndpoint("sender"))

        assertTrue(registry.stop("sender"))
        assertTrue(registry.start("sender"))

        assertEquals(
            MessagePublishResult.SenderUnavailable,
            staleEndpoint.publish(TestMessage("stale")),
        )
        val currentEndpoint = bus.forModule(registry.requireCurrentEndpoint("sender"))
        assertEquals(MessagePublishResult.Published, currentEndpoint.publish(TestMessage("current")))
    }

    @Test
    fun scopedEndpointRecordsCoreBoundSenderAsMessageOrigin() = runBlocking {
        val registry = registryWithReceivers(includeSecondReceiver = false)
        registry.start("sender")
        registry.start("receiver-a")
        val bus = ModuleMessageBus(registry)
        val sender = bus.forModule(registry.requireCurrentEndpoint("sender"))

        assertEquals(MessagePublishResult.Published, sender.publish(TestMessage("origin-check")))

        val pendingMessage = requireNotNull(pendingMessages(bus).single())
        val envelopeField = pendingMessage.javaClass.getDeclaredField("envelope").apply {
            isAccessible = true
        }
        val envelope = requireNotNull(envelopeField.get(pendingMessage))
        val originField = envelope.javaClass.getDeclaredField("originModuleId").apply {
            isAccessible = true
        }
        assertEquals("sender", originField.get(envelope))
    }

    @Test
    fun stoppingReceiverCancelsItsScopedSubscriptionAndRejectsFurtherPublish() = runBlocking {
        val registry = registryWithReceivers(includeSecondReceiver = false)
        registry.start("sender")
        registry.start("receiver-a")
        val bus = ModuleMessageBus(registry)
        val sender = bus.forModule(registry.requireCurrentEndpoint("sender"))
        val receiver = bus.forModule(registry.requireCurrentEndpoint("receiver-a"))
        val collector = async(start = CoroutineStart.UNDISPATCHED) {
            receiver.subscribe(TestMessage::class).collect { }
        }

        assertTrue(collector.isActive)
        assertEquals(MessagePublishResult.Published, sender.publish(TestMessage("before-stop")))
        registry.stop("receiver-a")
        kotlinx.coroutines.withTimeout(250L) { collector.join() }
        assertTrue(collector.isCancelled)
        assertEquals(
            MessagePublishResult.SenderUnavailable,
            receiver.publish(TestMessage("after-stop")),
        )
        kotlinx.coroutines.withTimeout(1_000L) {
            while (pendingMessages(bus).isNotEmpty()) delay(5L)
        }
        assertTrue(pendingMessages(bus).isEmpty())
    }

    @Test
    fun delayedStopCleanupDoesNotDeleteMessagesFromRestartedModule() = runBlocking {
        val registry = registryWithReceivers(includeSecondReceiver = false)
        assertTrue(registry.start("receiver-a"))
        val bus = ModuleMessageBus(registry)

        assertEquals(MessagePublishResult.Published, bus.publish("sender", TestMessage("before-restart")))
        assertTrue(registry.stop("receiver-a"))
        assertTrue(registry.start("receiver-a"))
        assertEquals(MessagePublishResult.Published, bus.publish("sender", TestMessage("after-restart")))

        kotlinx.coroutines.withTimeout(1_000L) {
            while (pendingMessages(bus).size != 1) delay(5L)
        }
        val receiver = bus.forModule(registry.requireCurrentEndpoint("receiver-a"))
        assertEquals("after-restart", receiver.subscribe(TestMessage::class).first().value)
        assertTrue(pendingMessages(bus).isEmpty())
    }

    @Test
    fun stoppingSenderDiscardsItsPendingNotifications() = runBlocking {
        val registry = registryWithReceivers(includeSecondReceiver = false)
        assertTrue(registry.start("sender"))
        assertTrue(registry.start("receiver-a"))
        val bus = ModuleMessageBus(registry)

        assertEquals(MessagePublishResult.Published, bus.publish("sender", TestMessage("sender-pending")))
        assertEquals(1, pendingMessages(bus).size)

        assertTrue(registry.stop("sender"))
        kotlinx.coroutines.withTimeout(1_000L) {
            while (pendingMessages(bus).isNotEmpty()) delay(5L)
        }
        assertTrue(pendingMessages(bus).isEmpty())
    }

    @Test
    fun stoppingReceiverClearsPendingQueueWithoutAnActiveSubscription() = runBlocking {
        val registry = registryWithReceivers(includeSecondReceiver = false)
        assertTrue(registry.start("receiver-a"))
        val bus = ModuleMessageBus(registry)

        assertEquals(MessagePublishResult.Published, bus.publish("sender", TestMessage("queued")))
        assertEquals(1, pendingMessages(bus).size)

        assertTrue(registry.stop("receiver-a"))
        kotlinx.coroutines.withTimeout(1_000L) {
            while (pendingMessages(bus).isNotEmpty()) delay(5L)
        }
        assertTrue(pendingMessages(bus).isEmpty())
    }

    @Test
    fun retainsMessageUntilReceiverSubscribesAndConsumesIt() = runBlocking {
        val registry = registryWithReceivers(includeSecondReceiver = false)
        assertTrue(registry.start("receiver-a"))
        val bus = ModuleMessageBus(registry)
        val message = TestMessage("wait for receiver")
        assertEquals(MessagePublishResult.Published, bus.publish("sender", message))
        assertEquals(message, bus.forModule(registry.requireCurrentEndpoint("receiver-a")).subscribe(TestMessage::class).first())
        assertTrue(pendingMessages(bus).isEmpty())
    }


    @Test
    fun retainsReliableMessageWhenSubscriberThrowsDuringDelivery() = runBlocking {
        val registry = registryWithReceivers(includeSecondReceiver = false)
        assertTrue(registry.start("receiver-a"))
        val bus = ModuleMessageBus(registry)
        val message = TestMessage("retry-after-failure")

        assertEquals(MessagePublishResult.Published, bus.publish("sender", message))
        val failure = runCatching {
            bus.forModule(registry.requireCurrentEndpoint("receiver-a")).subscribe(TestMessage::class).collect {
                throw IllegalStateException("consumer failed")
            }
        }.exceptionOrNull()

        assertTrue(failure is IllegalStateException)
        assertEquals(1, pendingMessages(bus).size)
        assertEquals(message, bus.forModule(registry.requireCurrentEndpoint("receiver-a")).subscribe(TestMessage::class).first())
        assertTrue(pendingMessages(bus).isEmpty())
    }

    @Test
    fun retainsReliableMessageWhenSubscriberIsCancelledDuringDelivery() = runBlocking {
        val registry = registryWithReceivers(includeSecondReceiver = false)
        assertTrue(registry.start("receiver-a"))
        val bus = ModuleMessageBus(registry)
        val message = TestMessage("retry-after-cancellation")
        val received = CompletableDeferred<TestMessage>()

        assertEquals(MessagePublishResult.Published, bus.publish("sender", message))
        val collector = async(start = CoroutineStart.UNDISPATCHED) {
            bus.forModule(registry.requireCurrentEndpoint("receiver-a")).subscribe(TestMessage::class).collect { delivered ->
                received.complete(delivered)
                awaitCancellation()
            }
        }

        assertEquals(message, received.await())
        collector.cancelAndJoin()
        assertEquals(1, pendingMessages(bus).size)
        assertEquals(message, bus.forModule(registry.requireCurrentEndpoint("receiver-a")).subscribe(TestMessage::class).first())
        assertTrue(pendingMessages(bus).isEmpty())
    }

    @Test
    fun retainsBroadcastForEveryEligibleReceiverIndependently() = runBlocking {
        val registry = registryWithReceivers()
        assertTrue(registry.start("receiver-a"))
        assertTrue(registry.start("receiver-b"))
        val bus = ModuleMessageBus(registry)
        val message = TestMessage("broadcast")
        assertEquals(MessagePublishResult.Published, bus.publish("sender", message))
        assertEquals(message, bus.forModule(registry.requireCurrentEndpoint("receiver-a")).subscribe(TestMessage::class).first())
        assertEquals(1, pendingMessages(bus).size)
        assertEquals(message, bus.forModule(registry.requireCurrentEndpoint("receiver-b")).subscribe(TestMessage::class).first())
        assertTrue(pendingMessages(bus).isEmpty())
    }

    @Test
    fun queuesMultipleReliableMessagesInOrderForLateReceiver() = runBlocking {
        val registry = registryWithReceivers(includeSecondReceiver = false)
        assertTrue(registry.start("receiver-a"))
        val bus = ModuleMessageBus(registry)
        val first = TestMessage("first")
        val second = TestMessage("second")
        assertEquals(MessagePublishResult.Published, bus.publish("sender", first))
        assertEquals(MessagePublishResult.Published, bus.publish("sender", second))
        assertEquals(
            listOf(first, second),
            bus.forModule(registry.requireCurrentEndpoint("receiver-a")).subscribe(TestMessage::class).take(2).toList(),
        )
        assertTrue(pendingMessages(bus).isEmpty())
    }

    @Test
    fun returnsBackpressureWhenReliableQueueIsFull() = runBlocking {
        val registry = registryWithReceivers(includeSecondReceiver = false)
        assertTrue(registry.start("receiver-a"))
        val bus = ModuleMessageBus(registry)
        val policy = reliablePolicy(maxPendingMessages = 1, publishTimeoutMillis = 20L)
        assertEquals(MessagePublishResult.Published, bus.publish("sender", TestMessage("first", policy)))
        assertEquals(MessagePublishResult.Backpressure, bus.publish("sender", TestMessage("second", policy)))
        assertEquals(1, pendingMessages(bus).size)
    }

    @Test
    fun latestOnlyPolicyReplacesOlderPendingState() = runBlocking {
        val policy = latestPolicy()
        val registry = registryWithReceivers(includeSecondReceiver = false)
        assertTrue(registry.start("receiver-a"))
        val bus = ModuleMessageBus(registry)
        val first = TestMessage("old", policy)
        val latest = TestMessage("new", policy)
        assertEquals(MessagePublishResult.Published, bus.publish("sender", first))
        assertEquals(MessagePublishResult.Published, bus.publish("sender", latest))
        assertEquals(1, pendingMessages(bus).size)
        assertEquals(latest, bus.forModule(registry.requireCurrentEndpoint("receiver-a")).subscribe(TestMessage::class).first())
        assertTrue(pendingMessages(bus).isEmpty())
    }

    @Test
    fun expiresMessagesBeforeDelivery() = runBlocking {
        val registry = registryWithReceivers(includeSecondReceiver = false)
        assertTrue(registry.start("receiver-a"))
        val bus = ModuleMessageBus(registry)
        var now = 10L
        bus.clockMillis = { now }
        val policy = reliablePolicy(ttlMillis = 10L)
        val expired = TestMessage("expired", policy)
        val current = TestMessage("current", policy)
        assertEquals(MessagePublishResult.Published, bus.publish("sender", expired))
        now = 21L
        assertEquals(MessagePublishResult.Published, bus.publish("sender", current))
        assertEquals(current, bus.forModule(registry.requireCurrentEndpoint("receiver-a")).subscribe(TestMessage::class).first())
        assertTrue(pendingMessages(bus).isEmpty())
    }

    @Test
    fun waitsForReliableQueueSpaceUntilReceiverAcknowledges() = runBlocking {
        val policy = reliablePolicy(maxPendingMessages = 1, publishTimeoutMillis = 1_000L)
        val registry = registryWithReceivers(includeSecondReceiver = false)
        assertTrue(registry.start("receiver-a"))
        val bus = ModuleMessageBus(registry)
        val first = TestMessage("first", policy)
        val second = TestMessage("second", policy)

        assertEquals(MessagePublishResult.Published, bus.publish("sender", first))
        val secondPublish = async(start = CoroutineStart.UNDISPATCHED) {
            bus.publish("sender", second)
        }

        assertEquals(first, bus.forModule(registry.requireCurrentEndpoint("receiver-a")).subscribe(TestMessage::class).first())
        assertEquals(MessagePublishResult.Published, secondPublish.await())
        assertEquals(second, bus.forModule(registry.requireCurrentEndpoint("receiver-a")).subscribe(TestMessage::class).first())
    }

    @Test
    fun cancellationWhileWaitingForQueueSpacePreservesExistingMessages() = runBlocking {
        val policy = reliablePolicy(maxPendingMessages = 1, publishTimeoutMillis = 10_000L)
        val registry = registryWithReceivers(includeSecondReceiver = false)
        assertTrue(registry.start("receiver-a"))
        val bus = ModuleMessageBus(registry)
        assertEquals(MessagePublishResult.Published, bus.publish("sender", TestMessage("first", policy)))

        val waitingPublish = async(start = CoroutineStart.UNDISPATCHED) {
            bus.publish("sender", TestMessage("second", policy))
        }
        waitingPublish.cancelAndJoin()

        assertEquals(1, pendingMessages(bus).size)
    }

    @Test
    fun respectsPendingByteLimitWhenMessageCountHasRoom() = runBlocking {
        val policy = reliablePolicy(
            maxPendingMessages = 3,
            maxPayloadBytes = 4,
            maxPendingBytes = 4,
        )
        val registry = registryWithReceivers(includeSecondReceiver = false)
        assertTrue(registry.start("receiver-a"))
        val bus = ModuleMessageBus(registry)
        assertEquals(MessagePublishResult.Published, bus.publish("sender", TestMessage("abc", policy)))
        assertEquals(MessagePublishResult.Backpressure, bus.publish("sender", TestMessage("de", policy)))
        assertEquals(1, pendingMessages(bus).size)
    }

    @Test
    fun disabledSenderWhileBackpressuredReturnsSenderUnavailable() = runBlocking {
        val registry = registryWithReceivers(includeSecondReceiver = false)
        val bus = ModuleMessageBus(registry)
        val policy = reliablePolicy(maxPendingMessages = 1, publishTimeoutMillis = 20L)
        assertEquals(MessagePublishResult.Published, bus.publish("sender", TestMessage("first", policy)))

        val waitingPublish = async(start = CoroutineStart.UNDISPATCHED) {
            bus.publish("sender", TestMessage("second", policy))
        }
        assertTrue(registry.setEnabled("sender", false))
        assertEquals(MessagePublishResult.SenderUnavailable, waitingPublish.await())
        assertEquals(1, pendingMessages(bus).size)
    }

    @Test
    fun disabledReceiverWhileBackpressuredIsPrunedBeforeReturning() = runBlocking {
        val registry = registryWithReceivers(includeSecondReceiver = false)
        val bus = ModuleMessageBus(registry)
        val policy = reliablePolicy(maxPendingMessages = 1, publishTimeoutMillis = 20L)
        assertEquals(MessagePublishResult.Published, bus.publish("sender", TestMessage("first", policy)))

        val waitingPublish = async(start = CoroutineStart.UNDISPATCHED) {
            bus.publish("sender", TestMessage("second", policy))
        }
        assertTrue(registry.setEnabled("receiver-a", false))
        assertEquals(MessagePublishResult.Published, waitingPublish.await())
        assertTrue(pendingMessages(bus).isEmpty())
    }

    @Test
    fun rejectsDifferentDeliveryPoliciesForTheSameMessageType() = runBlocking {
        val registry = registryWithReceivers(includeSecondReceiver = false)
        assertTrue(registry.start("receiver-a"))
        val bus = ModuleMessageBus(registry)
        assertEquals(
            MessagePublishResult.Published,
            bus.publish("sender", TestMessage("first", reliablePolicy())),
        )
        assertEquals(
            MessagePublishResult.PolicyMismatch,
            bus.publish("sender", TestMessage("second", reliablePolicy(ttlMillis = 2_000L))),
        )
    }

    @Test
    fun disabledReceiverIsRemovedFromPendingBroadcast() = runBlocking {
        val registry = registryWithReceivers(includeSecondReceiver = false)
        val bus = ModuleMessageBus(registry)
        assertEquals(MessagePublishResult.Published, bus.publish("sender", TestMessage("queued")))
        assertTrue(registry.setEnabled("receiver-a", false))
        assertEquals(MessagePublishResult.Published, bus.publish("sender", TestMessage("new")))
        assertTrue(pendingMessages(bus).isEmpty())
    }

    @Test
    fun rejectsPayloadAboveMessageTypeLimit() = runBlocking {
        val policy = reliablePolicy(maxPayloadBytes = 4, maxPendingBytes = 8)
        val registry = registryWithReceivers(includeSecondReceiver = false)
        assertTrue(registry.start("receiver-a"))
        val bus = ModuleMessageBus(registry)
        assertEquals(
            MessagePublishResult.PayloadTooLarge,
            bus.publish("sender", TestMessage("too large", policy)),
        )
    }

    @Test
    fun rejectsPublishingFromDisabledSender() = runBlocking {
        val registry = registryWithReceivers(includeSecondReceiver = false)
        val bus = ModuleMessageBus(registry)
        assertTrue(registry.setEnabled("sender", false))
        assertEquals(
            MessagePublishResult.SenderUnavailable,
            bus.publish("sender", TestMessage("disabled")),
        )
    }

    @Test
    fun publishingWithoutEligibleReceiversDoesNotFail() = runBlocking {
        val registry = ModuleRegistry(emptySet())
        registry.register(TestFeatureModule("sender", outgoing = setOf(TestMessage::class)))
        val bus = ModuleMessageBus(registry)
        assertEquals(MessagePublishResult.Published, bus.publish("sender", TestMessage("no receiver")))
        assertTrue(pendingMessages(bus).isEmpty())
    }

    @Test
    fun rejectsMessageTypeNotDeclaredBySender() = runBlocking {
        val registry = ModuleRegistry(emptySet())
        registry.register(TestFeatureModule("sender"))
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
        registry.register(TestFeatureModule("receiver-a"))
        assertTrue(registry.start("receiver-a"))
        val bus = ModuleMessageBus(registry)
        assertThrows(IllegalArgumentException::class.java) {
            bus.forModule(registry.requireCurrentEndpoint("receiver-a")).subscribe(TestMessage::class)
        }
    }

    @Test
    fun rejectsBlankOrInvalidMessageContractIdentity() = runBlocking {
        val registry = registryWithReceivers(includeSecondReceiver = false)
        assertTrue(registry.start("receiver-a"))
        val bus = ModuleMessageBus(registry)
        assertEquals(
            MessagePublishResult.InvalidContract,
            bus.publish("sender", TestMessage("invalid", contractId = "")),
        )
        assertEquals(
            MessagePublishResult.InvalidContract,
            bus.publish("sender", TestMessage("invalid", contractVersion = 0)),
        )
    }

    @Test
    fun rejectsMessageInstanceWithUndeclaredContractVersion() = runBlocking {
        val registry = registryWithReceivers(includeSecondReceiver = false)
        assertTrue(registry.start("receiver-a"))
        val bus = ModuleMessageBus(registry)
        assertEquals(
            MessagePublishResult.InvalidContract,
            bus.publish("sender", TestMessage("unsupported", contractVersion = 2)),
        )
        assertTrue(pendingMessages(bus).isEmpty())
    }

    @Test
    fun rejectsModuleRegistrationWhenMessageContractDeclarationIsMissing() {
        val registry = ModuleRegistry(emptySet())
        val module = object : FeatureModule {
            override val id = "missing-contract"
            override val nameResId = 0
            override val iconResId = 0
            override val entryPoints = emptyList<ModuleEntryPoint>()
            override val outgoingMessageTypes = setOf(TestMessage::class)
            override val incomingMessageTypes = emptySet<KClass<out ModuleMessage>>()
            override val requirements = ModuleRequirements()
        }

        assertEquals(
            com.rain.browser.core.module.ModuleRegistrationResult.InvalidMessageContract,
            registry.register(module),
        )
    }

    @Test
    fun rejectsModuleRegistrationWhenMessageCodecIsMissing() {
        val registry = ModuleRegistry(emptySet())
        val module = object : FeatureModule {
            override val id = "missing-codec"
            override val nameResId = 0
            override val iconResId = 0
            override val entryPoints = emptyList<ModuleEntryPoint>()
            override val outgoingMessageTypes = setOf(TestMessage::class)
            override val incomingMessageTypes = emptySet<KClass<out ModuleMessage>>()
            override val messageContracts: Map<KClass<out ModuleMessage>, ModuleMessageContract> = mapOf(
                TestMessage::class to ModuleMessageContract("rain.test.message", 1),
            )
            override val requirements = ModuleRequirements()
        }

        assertEquals(
            com.rain.browser.core.module.ModuleRegistrationResult.InvalidMessageContract,
            registry.register(module),
        )
    }

    @Test
    fun rejectsModuleRegistrationWhenCodecTypeDoesNotMatchMessageType() {
        val registry = ModuleRegistry(emptySet())
        val module = object : FeatureModule {
            override val id = "wrong-codec"
            override val nameResId = 0
            override val iconResId = 0
            override val entryPoints = emptyList<ModuleEntryPoint>()
            override val outgoingMessageTypes = setOf(TestMessage::class)
            override val incomingMessageTypes = emptySet<KClass<out ModuleMessage>>()
            override val messageContracts: Map<KClass<out ModuleMessage>, ModuleMessageContract> = mapOf(
                TestMessage::class to ModuleMessageContract("rain.test.message", 1),
            )
            override val messageCodecs: Map<KClass<out ModuleMessage>, ModulePayloadCodec<out ModuleMessage>> =
                mapOf(TestMessage::class to AlternateTestMessageCodec)
            override val requirements = ModuleRequirements()
        }

        assertEquals(
            com.rain.browser.core.module.ModuleRegistrationResult.InvalidMessageContract,
            registry.register(module),
        )
    }

    @Test
    fun rejectsTwoMessageTypesClaimingTheSameContractIdentityAtRegistration() {
        val registry = ModuleRegistry(emptySet())
        assertEquals(
            com.rain.browser.core.module.ModuleRegistrationResult.ContractConflict,
            registry.register(
                TestFeatureModule(
                    id = "sender",
                    outgoing = setOf(TestMessage::class, AlternateTestMessage::class),
                ),
            ),
        )
        assertEquals(null, registry.get("sender"))
    }

    @Test
    fun rejectsContractIdentityCollisionAcrossModuleRegistrations() {
        val registry = ModuleRegistry(emptySet())
        assertEquals(
            com.rain.browser.core.module.ModuleRegistrationResult.Registered,
            registry.register(TestFeatureModule("first", outgoing = setOf(TestMessage::class))),
        )
        assertEquals(
            com.rain.browser.core.module.ModuleRegistrationResult.ContractConflict,
            registry.register(TestFeatureModule("second", outgoing = setOf(AlternateTestMessage::class))),
        )
        assertEquals(null, registry.get("second"))
    }

    @Test
    fun rejectsMessageTypeChangingContractIdentityAcrossModules() {
        val registry = ModuleRegistry(emptySet())
        assertEquals(
            com.rain.browser.core.module.ModuleRegistrationResult.Registered,
            registry.register(TestFeatureModule("first", outgoing = setOf(TestMessage::class))),
        )
        assertEquals(
            com.rain.browser.core.module.ModuleRegistrationResult.ContractConflict,
            registry.register(
                TestFeatureModule(
                    id = "second",
                    incoming = setOf(TestMessage::class),
                    contractId = "rain.other.message",
                ),
            ),
        )
    }

    @Test
    fun snapshotsMessageDeclarationsAndCodecsAtRegistration() = runBlocking {
        val registry = ModuleRegistry(emptySet())
        val outgoing = mutableSetOf<KClass<out ModuleMessage>>(TestMessage::class)
        val incoming = mutableSetOf<KClass<out ModuleMessage>>()
        val module = object : FeatureModule {
            override val id = "snapshot-sender"
            override val nameResId = 0
            override val iconResId = 0
            override val entryPoints = emptyList<ModuleEntryPoint>()
            override val outgoingMessageTypes get() = outgoing
            override val incomingMessageTypes get() = incoming
            override val messageContracts: Map<KClass<out ModuleMessage>, ModuleMessageContract>
                get() = mapOf(TestMessage::class to ModuleMessageContract("rain.test.message", 1))
            override val messageCodecs: Map<KClass<out ModuleMessage>, ModulePayloadCodec<out ModuleMessage>>
                get() = mapOf(TestMessage::class to TestMessageCodec)
            override val requirements = ModuleRequirements()
        }
        assertEquals(
            com.rain.browser.core.module.ModuleRegistrationResult.Registered,
            registry.register(module),
        )
        outgoing.clear()
        incoming.add(TestMessage::class)

        val bus = ModuleMessageBus(registry)
        assertEquals(MessagePublishResult.Published, bus.publish("snapshot-sender", TestMessage("snapshot")))
        assertTrue(registry.get("snapshot-sender")!!.outgoingMessageTypes.contains(TestMessage::class))
        assertFalse(registry.get("snapshot-sender")!!.incomingMessageTypes.contains(TestMessage::class))
    }

    @Test
    fun messageEnvelopeContainsNoRequestHeaderFields() {
        val envelopeClass = Class.forName(
            "com.rain.browser.core.message.ModuleMessageBus\$MessageEnvelope",
        )
        val fields = envelopeClass.declaredFields
            .filterNot { it.isSynthetic }
            .map { it.name }
            .toSet()
        assertEquals(
            setOf("originModuleId", "contractId", "contractVersion", "messageType", "payload"),
            fields,
        )
        assertFalse(fields.any { it in FORBIDDEN_HEADER_FIELDS })
        assertTrue(TestMessage::class.java.declaredFields.none {
            it.name.lowercase() in FORBIDDEN_HEADER_FIELDS
        })
    }

    private fun registryWithReceivers(
        includeSecondReceiver: Boolean = true,
    ): ModuleRegistry {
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
        if (includeSecondReceiver) {
            registry.register(TestFeatureModule("receiver-b", incoming = setOf(TestMessage::class)))
        }
        return registry
    }

    private fun pendingMessages(bus: ModuleMessageBus): List<*> {
        val field = ModuleMessageBus::class.java.getDeclaredField("pendingMessages")
        field.isAccessible = true
        return (field.get(bus) as StateFlow<*>).value as List<*>
    }

    private object TestMessageCodec : ModulePayloadCodec<TestMessage> {
        override val payloadType = TestMessage::class

        override fun encode(value: TestMessage, output: OutputStream) {
            output.write(value.value.toByteArray(Charsets.UTF_8))
        }

        override fun decode(input: ByteArrayInputStream): TestMessage =
            TestMessage(input.readBytes().toString(Charsets.UTF_8))
    }

    private object AlternateTestMessageCodec : ModulePayloadCodec<AlternateTestMessage> {
        override val payloadType = AlternateTestMessage::class

        override fun encode(value: AlternateTestMessage, output: OutputStream) {
            output.write(value.value.toByteArray(Charsets.UTF_8))
        }

        override fun decode(input: ByteArrayInputStream): AlternateTestMessage =
            AlternateTestMessage(input.readBytes().toString(Charsets.UTF_8))
    }

    private data class TestMessage(
        val value: String,
        override val deliveryPolicy: MessageDeliveryPolicy = reliablePolicy(),
        override val contractId: String = "rain.test.message",
        override val contractVersion: Int = 1,
    ) : ModuleMessage {
        override fun equals(other: Any?): Boolean =
            other is TestMessage &&
                value == other.value &&
                contractId == other.contractId &&
                contractVersion == other.contractVersion

        override fun hashCode(): Int =
            31 * (31 * value.hashCode() + contractId.hashCode()) + contractVersion
    }

    private data class AlternateTestMessage(
        val value: String,
    ) : ModuleMessage {
        override val contractId: String = "rain.test.message"
        override val contractVersion: Int = 1
        override val deliveryPolicy: MessageDeliveryPolicy = reliablePolicy()
    }

    private class TestFeatureModule(
        override val id: String,
        private val outgoing: Set<KClass<out ModuleMessage>> = emptySet(),
        private val incoming: Set<KClass<out ModuleMessage>> = emptySet(),
        private val contractId: String = "rain.test.message",
    ) : FeatureModule {
        override val nameResId: Int = 0
        override val iconResId: Int = 0
        override val entryPoints: List<ModuleEntryPoint> = emptyList()
        override val outgoingMessageTypes: Set<KClass<out ModuleMessage>> = outgoing
        override val incomingMessageTypes: Set<KClass<out ModuleMessage>> = incoming
        override val messageContracts = (outgoing + incoming).associateWith {
            ModuleMessageContract(contractId, 1)
        }
        override val messageCodecs: Map<KClass<out ModuleMessage>, ModulePayloadCodec<out ModuleMessage>> =
            buildMap {
                if (TestMessage::class in outgoing + incoming) put(TestMessage::class, TestMessageCodec)
                if (AlternateTestMessage::class in outgoing + incoming) {
                    put(AlternateTestMessage::class, AlternateTestMessageCodec)
                }
            }
        override val requirements = ModuleRequirements()
    }

    private companion object {
        val FORBIDDEN_HEADER_FIELDS = setOf("cookie", "authorization", "token", "referer", "headers")

        fun reliablePolicy(
            maxPendingMessages: Int = 2,
            maxPayloadBytes: Int = 64,
            maxPendingBytes: Int = 128,
            ttlMillis: Long = 1_000L,
            publishTimeoutMillis: Long = 0L,
        ) = MessageDeliveryPolicy(
            mode = MessageDeliveryMode.RELIABLE,
            maxPendingMessagesPerReceiver = maxPendingMessages,
            maxPendingBytesPerReceiver = maxPendingBytes,
            maxPayloadBytes = maxPayloadBytes,
            ttlMillis = ttlMillis,
            publishTimeoutMillis = publishTimeoutMillis,
        )

        fun latestPolicy() = MessageDeliveryPolicy(
            mode = MessageDeliveryMode.LATEST_ONLY,
            maxPendingMessagesPerReceiver = 1,
            maxPendingBytesPerReceiver = 128,
            maxPayloadBytes = 64,
            ttlMillis = 1_000L,
            publishTimeoutMillis = 0L,
        )
    }
}
