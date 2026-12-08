package com.rain.browser.core.message

import com.rain.browser.core.module.ModuleMessage
import com.rain.browser.core.module.ModuleRegistry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.reflect.KClass

/**
 * Result of validating and publishing a message against the sender's module contract.
 */
sealed interface MessagePublishResult {
    data object Published : MessagePublishResult
    data object SenderNotRegistered : MessagePublishResult
    data object MessageTypeNotDeclared : MessagePublishResult
}

/**
 * Broadcasts declared module messages without exposing receiver identities to senders.
 *
 * The envelope intentionally carries only the sender module ID and the typed payload.
 * Module payloads must not contain request headers or credentials such as Cookie,
 * Authorization, Token, or Referer.
 */
@Singleton
class ModuleMessageBus @Inject constructor(
    private val moduleRegistry: ModuleRegistry,
) {
    private val messages = MutableSharedFlow<MessageEnvelope>()

    /**
     * Publishes a message only when its runtime type is declared by the sender.
     * Messages are broadcast to every subscriber that declared the matching input type.
     */
    suspend fun publish(
        senderModuleId: String,
        message: ModuleMessage,
    ): MessagePublishResult {
        val registration = moduleRegistry.get(senderModuleId)
            ?: return MessagePublishResult.SenderNotRegistered

        if (message::class !in registration.module.outgoingMessageTypes) {
            return MessagePublishResult.MessageTypeNotDeclared
        }

        messages.emit(
            MessageEnvelope(
                senderModuleId = senderModuleId,
                message = message,
            ),
        )
        return MessagePublishResult.Published
    }

    /**
     * Returns a cold Flow for a registered receiver that declares [messageType].
     * The sender does not provide or select receiver IDs.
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

        return messages
            .asSharedFlow()
            .filter { envelope -> envelope.message::class == messageType }
            .map { envelope -> messageType.java.cast(envelope.message) }
    }

    private data class MessageEnvelope(
        val senderModuleId: String,
        val message: ModuleMessage,
    )
}
