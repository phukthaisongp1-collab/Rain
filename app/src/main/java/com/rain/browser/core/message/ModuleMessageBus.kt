package com.rain.browser.core.message

import com.rain.browser.core.capability.ModuleCapabilityEndpoint
import com.rain.browser.core.module.ModuleLifecycleState
import com.rain.browser.core.module.ModuleMessage
import com.rain.browser.core.module.ModuleRegistry
import com.rain.browser.core.serialization.CorePayloadSerializer
import com.rain.browser.core.serialization.ModulePayloadCodec
import com.rain.browser.core.serialization.PayloadSerializationError
import com.rain.browser.core.serialization.PayloadSerializationResult
import com.rain.browser.core.serialization.SerializedModulePayload
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton
import java.util.concurrent.atomic.AtomicLong
import kotlin.reflect.KClass

sealed interface MessagePublishResult {
    data object Published : MessagePublishResult
    data object SenderNotRegistered : MessagePublishResult
    data object SenderUnavailable : MessagePublishResult
    data object MessageTypeNotDeclared : MessagePublishResult
    data object PayloadTooLarge : MessagePublishResult
    data object PolicyMismatch : MessagePublishResult
    data object Backpressure : MessagePublishResult
    data object InvalidContract : MessagePublishResult
    data object ContractConflict : MessagePublishResult
}

/**
 * Broadcasts declared messages with per-type queue, payload, expiry and overflow policies.
 *
 * Reliable messages remain pending until acknowledged or expired. Latest-only messages replace
 * older pending state for the same receivers. Full reliable queues wait only for the configured
 * timeout and then return BACKPRESSURE rather than silently dropping an event.
 *
 * The queue is process-local and intentionally not persisted. A module owning durable work must
 * persist its authoritative state before publishing a notification and reconcile that state
 * when it starts. Core messages must not contain credentials, request headers or large payloads.
 */
@Singleton
class ModuleMessageBus @Inject constructor(
    private val moduleRegistry: ModuleRegistry,
    private val serializer: CorePayloadSerializer,
) {
    constructor(moduleRegistry: ModuleRegistry) : this(moduleRegistry, CorePayloadSerializer())

    private val pendingMessages = MutableStateFlow<List<PendingMessage>>(emptyList())
    private val pendingRevision = MutableStateFlow(0L)
    private val pendingLock = Mutex()
    private val activeSubscriptions = mutableSetOf<SubscriptionKey>()
    private val deliveryPoliciesByType = mutableMapOf<KClass<out ModuleMessage>, MessageDeliveryPolicy>()
    private val nextMessageId = AtomicLong(0L)

    /** Monotonic time source; internal visibility permits deterministic expiry tests. */
    internal var clockMillis: () -> Long = { System.nanoTime() / 1_000_000L }

    init {
        moduleRegistry.addModuleStopListener { moduleId ->
            val cutoffMessageId = nextMessageId.get()
            runBlocking(Dispatchers.Default) {
                onModuleStopped(moduleId, cutoffMessageId)
            }
        }
    }

    /** Creates a message endpoint from the module's active Core-issued runtime capability. */
    internal fun forModule(endpoint: ModuleCapabilityEndpoint): ModuleMessageEndpoint {
        val moduleId = moduleRegistry.requireCurrentModuleId(endpoint)
        return ModuleMessageEndpoint(this, endpoint)
    }

    internal suspend fun publish(
        endpoint: ModuleCapabilityEndpoint,
        message: ModuleMessage,
    ): MessagePublishResult {
        val senderModuleId = runCatching {
            moduleRegistry.requireCurrentModuleId(endpoint)
        }.getOrElse { return MessagePublishResult.SenderUnavailable }
        return publish(senderModuleId, message, endpoint)
    }

    internal suspend fun publish(
        senderModuleId: String,
        message: ModuleMessage,
        expectedEndpoint: ModuleCapabilityEndpoint? = null,
    ): MessagePublishResult {
        if (expectedEndpoint != null && !isCurrentEndpoint(expectedEndpoint)) {
            return MessagePublishResult.SenderUnavailable
        }
        val sender = moduleRegistry.get(senderModuleId)
            ?: return MessagePublishResult.SenderNotRegistered
        if (!isAvailable(sender.isEnabled, sender.state)) {
            return MessagePublishResult.SenderUnavailable
        }
        if (message::class !in sender.outgoingMessageTypes) {
            return MessagePublishResult.MessageTypeNotDeclared
        }

        val messageId = nextMessageId.incrementAndGet()

        val declaredContract = sender.messageContracts[message::class]
            ?: return MessagePublishResult.InvalidContract
        if (
            declaredContract.contractId != message.contractId ||
            declaredContract.contractVersion != message.contractVersion ||
            message.contractId.isBlank() ||
            message.contractVersion <= 0
        ) {
            return MessagePublishResult.InvalidContract
        }
        val codec = sender.messageCodecs[message::class]
            ?: return MessagePublishResult.InvalidContract
        if (codec.payloadType != message::class) return MessagePublishResult.InvalidContract

        val policy = message.deliveryPolicy
        @Suppress("UNCHECKED_CAST")
        val typedCodec = codec as ModulePayloadCodec<ModuleMessage>
        val serialization = serializer.serialize(
            contractId = declaredContract.contractId,
            contractVersion = declaredContract.contractVersion,
            value = message,
            codec = typedCodec,
            maxPayloadBytes = policy.maxPayloadBytes,
        )
        val serializedPayload = when (serialization) {
            is PayloadSerializationResult.Success -> serialization.value
            is PayloadSerializationResult.Failure ->
                return if (serialization.error == PayloadSerializationError.PAYLOAD_TOO_LARGE) {
                    MessagePublishResult.PayloadTooLarge
                } else {
                    MessagePublishResult.InvalidContract
                }
        }
        val policyMatchesType = pendingLock.withLock {
            val registeredPolicy = deliveryPoliciesByType[message::class]
            if (registeredPolicy == null) {
                deliveryPoliciesByType[message::class] = policy
                true
            } else {
                registeredPolicy == policy
            }
        }
        if (!policyMatchesType) return MessagePublishResult.PolicyMismatch

        val receiverIds = moduleRegistry.all()
            .asSequence()
            .filter { registration ->
                isAvailable(registration.isEnabled, registration.state) &&
                    message::class in registration.incomingMessageTypes &&
                    registration.messageContracts[message::class]?.let { contract ->
                        contract.contractId == message.contractId &&
                            contract.contractVersion == message.contractVersion
                    } == true
            }
            .map { registration -> registration.moduleId }
            .toSet()

        if (receiverIds.isEmpty()) {
            if (expectedEndpoint != null && !isCurrentEndpoint(expectedEndpoint)) {
                return MessagePublishResult.SenderUnavailable
            }
            pendingLock.withLock { pruneExpiredAndUnavailableReceivers(clockMillis()) }
            return MessagePublishResult.Published
        }

        if (policy.mode == MessageDeliveryMode.LATEST_ONLY) {
            return when (
                attemptLatestPublish(
                    senderModuleId,
                    message::class,
                    serializedPayload,
                    policy,
                    receiverIds,
                    messageId,
                    expectedEndpoint,
                )
            ) {
                PublishAttempt.PUBLISHED,
                PublishAttempt.NO_RECEIVERS -> MessagePublishResult.Published
                PublishAttempt.SENDER_NOT_REGISTERED -> MessagePublishResult.SenderNotRegistered
                PublishAttempt.SENDER_UNAVAILABLE -> MessagePublishResult.SenderUnavailable
                PublishAttempt.QUEUE_FULL -> MessagePublishResult.Backpressure
            }
        }

        val deadline = safeAdd(clockMillis(), policy.publishTimeoutMillis)
        while (true) {
            val observedRevision = pendingRevision.value
            val attempt = attemptReliablePublish(
                senderModuleId,
                message::class,
                serializedPayload,
                receiverIds,
                policy,
                messageId,
                expectedEndpoint,
            )

            when (attempt) {
                PublishAttempt.PUBLISHED,
                PublishAttempt.NO_RECEIVERS -> return MessagePublishResult.Published
                PublishAttempt.SENDER_NOT_REGISTERED -> return MessagePublishResult.SenderNotRegistered
                PublishAttempt.SENDER_UNAVAILABLE -> return MessagePublishResult.SenderUnavailable
                PublishAttempt.QUEUE_FULL -> Unit
            }

            val now = clockMillis()
            val remaining = deadline - now
            if (remaining <= 0L) return MessagePublishResult.Backpressure

            val nextExpiry = pendingMessages.value
                .asSequence()
                .filter { item ->
                    item.envelope.messageType == message::class &&
                        item.awaitingReceiverIds.any(receiverIds::contains)
                }
                .minOfOrNull { item -> item.expiresAtMillis }
            val expiryWait = nextExpiry?.let { (it - now).coerceAtLeast(1L) } ?: remaining
            val waitMillis = minOf(remaining, expiryWait)
            val changed = withTimeoutOrNull(waitMillis) {
                pendingRevision.first { revision -> revision != observedRevision }
            }
            if (changed == null && waitMillis >= remaining) {
                return when (
                    attemptReliablePublish(
                        senderModuleId,
                        message::class,
                        serializedPayload,
                        receiverIds,
                        policy,
                        messageId,
                        expectedEndpoint,
                    )
                ) {
                    PublishAttempt.PUBLISHED,
                    PublishAttempt.NO_RECEIVERS -> MessagePublishResult.Published
                    PublishAttempt.SENDER_NOT_REGISTERED -> MessagePublishResult.SenderNotRegistered
                    PublishAttempt.SENDER_UNAVAILABLE -> MessagePublishResult.SenderUnavailable
                    PublishAttempt.QUEUE_FULL -> MessagePublishResult.Backpressure
                }
            }
        }
    }

    internal fun <T : ModuleMessage> subscribe(
        endpoint: ModuleCapabilityEndpoint,
        messageType: KClass<T>,
    ): Flow<T> {
        val receiverModuleId = moduleRegistry.requireCurrentModuleId(endpoint)
        val registration = moduleRegistry.get(receiverModuleId)
            ?: throw IllegalArgumentException("Receiver module is not registered: " + receiverModuleId)
        require(messageType in registration.incomingMessageTypes) {
            "Receiver module '" + receiverModuleId + "' has not declared " + messageType.qualifiedName
        }

        return flow {
            val key = SubscriptionKey(endpoint, messageType)
            pendingLock.withLock {
                val current = moduleRegistry.get(receiverModuleId)
                    ?: throw IllegalArgumentException("Receiver module is not registered: " + receiverModuleId)
                check(isAvailable(current.isEnabled, current.state)) {
                    "Receiver module is not enabled: " + receiverModuleId
                }
                check(activeSubscriptions.add(key)) {
                    "A subscription is already active for receiver/type: " + receiverModuleId
                }
                pruneExpiredAndUnavailableReceivers(clockMillis())
            }

            var lastDeliveredId = 0L
            try {
                pendingMessages.collect { pending ->
                    if (!isCurrentEndpoint(endpoint) || !isReceiverAvailable(receiverModuleId)) return@collect
                    pending.forEach { item ->
                        if (item.expiresAtMillis <= clockMillis()) {
                            withContext(NonCancellable) {
                                pendingLock.withLock { pruneExpiredAndUnavailableReceivers(clockMillis()) }
                            }
                        } else if (
                            item.id > lastDeliveredId &&
                            receiverModuleId in item.awaitingReceiverIds &&
                            item.envelope.messageType == messageType
                        ) {
                            var shouldAcknowledge = false
                            try {
                                val receiver = moduleRegistry.get(receiverModuleId)
                                    ?: return@collect
                                val codec = receiver.messageCodecs[messageType]
                                    ?: throw IllegalStateException("Receiver message codec is unavailable.")
                                @Suppress("UNCHECKED_CAST")
                                val receiverCodec = codec as ModulePayloadCodec<ModuleMessage>
                                val decoded = serializer.deserialize(
                                    payload = item.envelope.payload,
                                    expectedContractId = item.envelope.contractId,
                                    expectedContractVersion = item.envelope.contractVersion,
                                    codec = receiverCodec,
                                    maxPayloadBytes = item.maxPayloadBytes,
                                )
                                val decodedMessage = when (decoded) {
                                    is PayloadSerializationResult.Success -> messageType.java.cast(decoded.value)
                                    is PayloadSerializationResult.Failure ->
                                        throw IllegalStateException("Message payload decoding failed.")
                                }
                                currentCoroutineContext().ensureActive()
                                if (!isCurrentEndpoint(endpoint) || !isReceiverAvailable(receiverModuleId)) return@collect
                                if (item.expiresAtMillis <= clockMillis()) {
                                    withContext(NonCancellable) {
                                        pendingLock.withLock { pruneExpiredAndUnavailableReceivers(clockMillis()) }
                                    }
                                } else {
                                    emit(decodedMessage)
                                    shouldAcknowledge = true
                                }
                            } catch (cancellation: CancellationException) {
                                // first()/take() use an internal cancellation after receiving the item.
                                // A real collector cancellation leaves the message pending for retry.
                                shouldAcknowledge = currentCoroutineContext().isActive
                                throw cancellation
                            } finally {
                                if (shouldAcknowledge) {
                                    lastDeliveredId = item.id
                                    withContext(NonCancellable) {
                                        acknowledge(item.id, receiverModuleId)
                                    }
                                }
                            }
                        }
                    }
                }
            } finally {
                withContext(NonCancellable) {
                    pendingLock.withLock {
                        activeSubscriptions.remove(key)
                        pruneExpiredAndUnavailableReceivers(clockMillis())
                    }
                }
            }
        }
    }

    private suspend fun attemptLatestPublish(
        senderModuleId: String,
        messageType: KClass<out ModuleMessage>,
        payload: SerializedModulePayload,
        policy: MessageDeliveryPolicy,
        receiverIds: Set<String>,
        messageId: Long,
        expectedEndpoint: ModuleCapabilityEndpoint?,
    ): PublishAttempt = pendingLock.withLock {
        if (expectedEndpoint != null && !isCurrentEndpoint(expectedEndpoint)) {
            return@withLock PublishAttempt.SENDER_UNAVAILABLE
        }
        val sender = moduleRegistry.get(senderModuleId)
        when {
            sender == null -> PublishAttempt.SENDER_NOT_REGISTERED
            !isAvailable(sender.isEnabled, sender.state) -> PublishAttempt.SENDER_UNAVAILABLE
            else -> {
                val now = clockMillis()
                pruneExpiredAndUnavailableReceivers(now)
                val eligible = receiverIds.filter(::isReceiverAvailable).toSet()
                if (eligible.isEmpty()) {
                    PublishAttempt.NO_RECEIVERS
                } else {
                    replacePendingForReceivers(messageType, eligible, messageId)
                    if (hasCapacity(messageType, eligible, payload.sizeBytes, policy)) {
                        enqueue(messageId, messageType, payload, senderModuleId, eligible, policy, now)
                        PublishAttempt.PUBLISHED
                    } else {
                        PublishAttempt.QUEUE_FULL
                    }
                }
            }
        }
    }

    private suspend fun attemptReliablePublish(
        senderModuleId: String,
        messageType: KClass<out ModuleMessage>,
        payload: SerializedModulePayload,
        receiverIds: Set<String>,
        policy: MessageDeliveryPolicy,
        messageId: Long,
        expectedEndpoint: ModuleCapabilityEndpoint?,
    ): PublishAttempt = pendingLock.withLock {
        if (expectedEndpoint != null && !isCurrentEndpoint(expectedEndpoint)) {
            return@withLock PublishAttempt.SENDER_UNAVAILABLE
        }
        val sender = moduleRegistry.get(senderModuleId)
        when {
            sender == null -> PublishAttempt.SENDER_NOT_REGISTERED
            !isAvailable(sender.isEnabled, sender.state) -> PublishAttempt.SENDER_UNAVAILABLE
            else -> {
                val now = clockMillis()
                pruneExpiredAndUnavailableReceivers(now)
                val eligible = receiverIds.filter(::isReceiverAvailable).toSet()
                when {
                    eligible.isEmpty() -> PublishAttempt.NO_RECEIVERS
                    hasCapacity(messageType, eligible, payload.sizeBytes, policy) -> {
                        enqueue(messageId, messageType, payload, senderModuleId, eligible, policy, now)
                        PublishAttempt.PUBLISHED
                    }
                    else -> PublishAttempt.QUEUE_FULL
                }
            }
        }
    }

    private fun hasCapacity(
        messageType: KClass<out ModuleMessage>,
        receiverIds: Set<String>,
        payloadSizeBytes: Int,
        policy: MessageDeliveryPolicy,
    ): Boolean {
        val receiverCapacity = receiverIds.all { receiverId ->
            var count = 0
            var bytes = 0L
            pendingMessages.value.forEach { item ->
                if (item.envelope.messageType == messageType && receiverId in item.awaitingReceiverIds) {
                    count += 1
                    bytes += item.payloadSizeBytes.toLong()
                }
            }
            count < policy.maxPendingMessagesPerReceiver &&
                bytes + payloadSizeBytes <= policy.maxPendingBytesPerReceiver.toLong()
        }
        if (!receiverCapacity) return false

        // Derive aggregate limits from the declared per-type/per-receiver contracts.
        // This prevents queue growth from scaling without a corresponding declared bound.
        val activeRegistrations = moduleRegistry.all().filter { registration ->
            isAvailable(registration.isEnabled, registration.state)
        }
        val globalMessageLimit = activeRegistrations.sumOf { registration ->
            registration.incomingMessageTypes.sumOf { type ->
                (if (type == messageType) policy else deliveryPoliciesByType[type])
                    ?.maxPendingMessagesPerReceiver?.toLong() ?: 0L
            }
        }
        val globalByteLimit = activeRegistrations.sumOf { registration ->
            registration.incomingMessageTypes.sumOf { type ->
                (if (type == messageType) policy else deliveryPoliciesByType[type])
                    ?.maxPendingBytesPerReceiver?.toLong() ?: 0L
            }
        }
        val pendingSlots = pendingMessages.value.sumOf { it.awaitingReceiverIds.size.toLong() }
        val pendingBytes = pendingMessages.value.sumOf { item ->
            item.payloadSizeBytes.toLong() * item.awaitingReceiverIds.size.toLong()
        }
        val addedSlots = receiverIds.size.toLong()
        val addedBytes = payloadSizeBytes.toLong() * receiverIds.size.toLong()
        return pendingSlots + addedSlots <= globalMessageLimit &&
            pendingBytes + addedBytes <= globalByteLimit
    }

    private fun enqueue(
        messageId: Long,
        messageType: KClass<out ModuleMessage>,
        payload: SerializedModulePayload,
        senderModuleId: String,
        receiverIds: Set<String>,
        policy: MessageDeliveryPolicy,
        nowMillis: Long,
    ) {
        val pendingMessage = PendingMessage(
            id = messageId,
            envelope = MessageEnvelope(
                originModuleId = senderModuleId,
                contractId = payload.contractId,
                contractVersion = payload.contractVersion,
                messageType = messageType,
                payload = payload,
            ),
            awaitingReceiverIds = receiverIds,
            payloadSizeBytes = payload.sizeBytes,
            maxPayloadBytes = policy.maxPayloadBytes,
            expiresAtMillis = safeAdd(nowMillis, policy.ttlMillis),
        )
        pendingMessages.value = (pendingMessages.value + pendingMessage).sortedBy(PendingMessage::id)
        signalPendingChange()
    }

    private fun replacePendingForReceivers(
        messageType: KClass<out ModuleMessage>,
        receiverIds: Set<String>,
        messageId: Long,
    ) {
        val current = pendingMessages.value
        val updated = current.mapNotNull { item ->
            if (item.envelope.messageType != messageType || item.id >= messageId) item
            else {
                val remaining = item.awaitingReceiverIds - receiverIds
                if (remaining.isEmpty()) null else item.copy(awaitingReceiverIds = remaining)
            }
        }
        if (updated != current) {
            pendingMessages.value = updated
            signalPendingChange()
        }
    }

    internal suspend fun onModuleStopped(moduleId: String, cutoffMessageId: Long) {
        pendingLock.withLock {
            val updated = pendingMessages.value.mapNotNull { item ->
                if (item.id > cutoffMessageId) {
                    item
                } else if (item.envelope.originModuleId == moduleId) {
                    null
                } else {
                    val remaining = item.awaitingReceiverIds - moduleId
                    if (remaining.isEmpty()) null
                    else if (remaining == item.awaitingReceiverIds) item
                    else item.copy(awaitingReceiverIds = remaining)
                }
            }
            if (updated != pendingMessages.value) {
                pendingMessages.value = updated
                signalPendingChange()
            }
        }
    }

    private suspend fun acknowledge(messageId: Long, receiverModuleId: String) {
        pendingLock.withLock {
            val current = pendingMessages.value
            val updated = current.mapNotNull { item ->
                if (item.id != messageId) item
                else {
                    val remaining = item.awaitingReceiverIds - receiverModuleId
                    if (remaining.isEmpty()) null else item.copy(awaitingReceiverIds = remaining)
                }
            }
            if (updated != current) {
                pendingMessages.value = updated
                signalPendingChange()
            }
        }
    }

    /** Must be called while pendingLock is held. */
    private fun pruneExpiredAndUnavailableReceivers(nowMillis: Long) {
        val current = pendingMessages.value
        val updated = current.mapNotNull { item ->
            if (item.expiresAtMillis <= nowMillis) null
            else {
                val remaining = item.awaitingReceiverIds.filter(::isReceiverAvailable).toSet()
                when {
                    remaining.isEmpty() -> null
                    remaining == item.awaitingReceiverIds -> item
                    else -> item.copy(awaitingReceiverIds = remaining)
                }
            }
        }
        if (updated != current) {
            pendingMessages.value = updated
            signalPendingChange()
        }
    }

    private fun isCurrentEndpoint(endpoint: ModuleCapabilityEndpoint): Boolean =
        runCatching { moduleRegistry.requireCurrentModuleId(endpoint) }.isSuccess

    private fun isReceiverAvailable(receiverModuleId: String): Boolean {
        val registration = moduleRegistry.get(receiverModuleId) ?: return false
        return isAvailable(registration.isEnabled, registration.state)
    }

    private fun isAvailable(isEnabled: Boolean, state: ModuleLifecycleState): Boolean =
        isEnabled &&
            state != ModuleLifecycleState.STOPPING &&
            state != ModuleLifecycleState.DISABLED &&
            state != ModuleLifecycleState.FAILED

    private fun signalPendingChange() {
        pendingRevision.value += 1L
    }

    private fun safeAdd(value: Long, increment: Long): Long {
        val result = value + increment
        return if (increment > 0L && result < value) Long.MAX_VALUE else result
    }

    private enum class PublishAttempt { PUBLISHED, NO_RECEIVERS, SENDER_NOT_REGISTERED, SENDER_UNAVAILABLE, QUEUE_FULL }

    private data class SubscriptionKey(
        val endpoint: ModuleCapabilityEndpoint,
        val messageType: KClass<out ModuleMessage>,
    )

    private data class PendingMessage(
        val id: Long,
        val envelope: MessageEnvelope,
        val awaitingReceiverIds: Set<String>,
        val payloadSizeBytes: Int,
        val maxPayloadBytes: Int,
        val expiresAtMillis: Long,
    )

    private data class MessageEnvelope(
        val originModuleId: String,
        val contractId: String,
        val contractVersion: Int,
        val messageType: KClass<out ModuleMessage>,
        val payload: SerializedModulePayload,
    )
}


/**
 * Module-facing message API. Sender and receiver identities are captured by Core and
 * cannot be supplied or overridden by the calling module.
 */
class ModuleMessageEndpoint internal constructor(
    private val bus: ModuleMessageBus,
    private val runtimeEndpoint: ModuleCapabilityEndpoint,
) {
    private val lifecycleJob: Job
        get() = runtimeEndpoint.ownerJob

    suspend fun publish(message: ModuleMessage): MessagePublishResult {
        if (!lifecycleJob.isActive) return MessagePublishResult.SenderUnavailable
        return bus.publish(runtimeEndpoint, message)
    }

    fun <T : ModuleMessage> subscribe(messageType: KClass<T>): Flow<T> {
        // Validate the receiver contract at subscription creation, not only when collected.
        val source = bus.subscribe(runtimeEndpoint, messageType)
        return flow {
            if (!lifecycleJob.isActive) return@flow
            coroutineScope {
                val lifecycleWatcher = launch {
                    lifecycleJob.join()
                    this@coroutineScope.cancel()
                }
                try {
                    source.collect { message -> emit(message) }
                } finally {
                    lifecycleWatcher.cancel()
                }
            }
        }
    }
}
