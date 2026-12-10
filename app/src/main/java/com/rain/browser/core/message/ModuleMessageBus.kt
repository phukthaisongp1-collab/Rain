package com.rain.browser.core.message

import com.rain.browser.core.module.ModuleMessage
import com.rain.browser.core.module.ModuleRegistry
import com.rain.browser.core.module.ModuleLifecycleState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.reflect.KClass
import java.util.concurrent.atomic.AtomicLong

/**
 * Result of validating and publishing a message against the sender's module contract.
 */
sealed interface MessagePublishResult {
    data object Published : MessagePublishResult
    data object SenderNotRegistered : MessagePublishResult
    data object MessageTypeNotDeclared : MessagePublishResult
    data object QueueFull : MessagePublishResult
}

/**
 * Broadcasts declared module messages without exposing receiver identities to senders.
 *
 * Messages are queued in memory for every enabled registered module that declares the
 * matching incoming type. Each receiver consumes its own pending copy when it subscribes.
 * A pending message is removed after every eligible receiver has consumed it.
 *
 * The queue is process-local and intentionally is not persisted. The envelope carries only
 * the sender module ID and typed payload; payloads must not contain credentials or request
 * headers such as Cookie, Authorization, Token, or Referer.
 */
@Singleton
class ModuleMessageBus @Inject constructor(
    private val moduleRegistry: ModuleRegistry,
) {
    private val pendingMessages = MutableStateFlow<List<PendingMessage>>(emptyList())
    private val pendingLock = Mutex()
    private val nextMessageId = AtomicLong(0L)

    private companion object {
        const val MAX_PENDING_MESSAGES = 512
    }

    /**
     * Publishes a message only when its runtime type is declared by the sender.
     * Every enabled receiver that declared the matching input type gets a pending copy.
     */
    suspend fun publish(
        senderModuleId: String,
        message: ModuleMessage,
    ): MessagePublishResult {
        val sender = moduleRegistry.get(senderModuleId)
            ?: return MessagePublishResult.SenderNotRegistered

        if (message::class !in sender.module.outgoingMessageTypes) {
            return MessagePublishResult.MessageTypeNotDeclared
        }

        val receiverIds = moduleRegistry.all()
            .asSequence()
            .filter { registration ->
                registration.isEnabled &&
                    registration.state != ModuleLifecycleState.DISABLED &&
                    registration.state != ModuleLifecycleState.FAILED &&
                    message::class in registration.module.incomingMessageTypes
            }
            .map { registration -> registration.module.id }
            .toSet()

        if (receiverIds.isNotEmpty()) {
            val queued = pendingLock.withLock {
                val current = pendingMessages.value
                if (current.size >= MAX_PENDING_MESSAGES) {
                    false
                } else {
                    pendingMessages.value = current + PendingMessage(
                        id = nextMessageId.incrementAndGet(),
                        envelope = MessageEnvelope(
                            senderModuleId = senderModuleId,
                            message = message,
                        ),
                        awaitingReceiverIds = receiverIds,
                    )
                    true
                }
            }
            if (!queued) return MessagePublishResult.QueueFull
        }

        return MessagePublishResult.Published
    }

    /**
     * Returns a cold Flow for a registered receiver that declares [messageType].
     * Pending messages remain queued until this receiver collects them.
     */
    fun <T : ModuleMessage> subscribe(
        receiverModuleId: String,
        messageType: KClass<T>,
    ): Flow<T> {
        val registration = moduleRegistry.get(receiverModuleId)
            ?: throw IllegalArgumentException("Receiver module is not registered: $receiverModuleId")

        require(messageType in registration.module.incomingMessageTypes) {
            "Receiver module '$receiverModuleId' has not declared ${messageType.qualifiedName}"
        }

        return flow {
            val deliveredMessageIds = mutableSetOf<Long>()
            pendingMessages.collect { pending ->
                val pendingIds = pending.asSequence().map { it.id }.toSet()
                deliveredMessageIds.retainAll(pendingIds)
                pending.forEach { item ->
                    val matchesReceiver = receiverModuleId in item.awaitingReceiverIds
                    val matchesType = item.envelope.message::class == messageType
                    if (matchesReceiver && matchesType && deliveredMessageIds.add(item.id)) {
                        try {
                            emit(messageType.java.cast(item.envelope.message))
                        } finally {
                            // Terminal Flow operators may cancel upstream immediately after
                            // receiving a value. Complete the acknowledgement before leaving.
                            withContext(NonCancellable) {
                                acknowledge(item.id, receiverModuleId)
                            }
                        }
                    }
                }
            }
        }
    }

    private suspend fun acknowledge(
        messageId: Long,
        receiverModuleId: String,
    ) {
        pendingLock.withLock {
            pendingMessages.value = pendingMessages.value.mapNotNull { item ->
                if (item.id != messageId) {
                    item
                } else {
                    val remainingReceivers = item.awaitingReceiverIds - receiverModuleId
                    if (remainingReceivers.isEmpty()) {
                        null
                    } else {
                        item.copy(awaitingReceiverIds = remainingReceivers)
                    }
                }
            }
        }
    }

    private data class PendingMessage(
        val id: Long,
        val envelope: MessageEnvelope,
        val awaitingReceiverIds: Set<String>,
    )

    private data class MessageEnvelope(
        val senderModuleId: String,
        val message: ModuleMessage,
    )
}
