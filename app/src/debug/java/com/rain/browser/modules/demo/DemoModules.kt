package com.rain.browser.modules.demo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rain.browser.R
import com.rain.browser.core.message.MessageDeliveryMode
import com.rain.browser.core.message.MessageDeliveryPolicy
import com.rain.browser.core.message.MessagePublishResult
import com.rain.browser.core.module.FeatureModule
import com.rain.browser.core.module.ModuleEntryPoint
import com.rain.browser.core.module.ModuleMessage
import com.rain.browser.core.module.ModuleMessageContract
import com.rain.browser.core.module.ModuleRequirements
import com.rain.browser.core.module.ModuleUiContext
import com.rain.browser.core.serialization.ModulePayloadCodec
import java.io.ByteArrayInputStream
import java.io.OutputStream
import kotlinx.coroutines.launch
import kotlin.reflect.KClass

internal object DemoMessageCodec : ModulePayloadCodec<DemoMessage> {
    override val payloadType = DemoMessage::class

    override fun encode(value: DemoMessage, output: OutputStream) {
        output.write(value.text.toByteArray(Charsets.UTF_8))
    }

    override fun decode(input: ByteArrayInputStream): DemoMessage =
        DemoMessage(input.readBytes().toString(Charsets.UTF_8))
}

internal data class DemoMessage(
    val text: String,
) : ModuleMessage {
    override val contractId: String = "rain.debug.demo-message"
    override val contractVersion: Int = 1

    override val deliveryPolicy = MessageDeliveryPolicy(
        mode = MessageDeliveryMode.LATEST_ONLY,
        maxPendingMessagesPerReceiver = 1,
        maxPendingBytesPerReceiver = 1024,
        maxPayloadBytes = 512,
        ttlMillis = 30_000L,
        publishTimeoutMillis = 0L,
    )
}

internal class DemoModuleA : FeatureModule {
    override val id: String = "demo-a"
    override val nameResId: Int = R.string.demo_a_name
    override val iconResId: Int = R.drawable.core_module_test_icon
    override val entryPoints = listOf(
        ModuleEntryPoint(
            id = "send-first",
            labelResId = R.string.demo_a_entry_first,
            route = "demo-a/send/first",
        ),
        ModuleEntryPoint(
            id = "send-second",
            labelResId = R.string.demo_a_entry_second,
            route = "demo-a/send/second",
        ),
    )
    override val outgoingMessageTypes: Set<KClass<out ModuleMessage>> = setOf(DemoMessage::class)
    override val incomingMessageTypes: Set<KClass<out ModuleMessage>> = emptySet()
    override val messageContracts: Map<KClass<out ModuleMessage>, ModuleMessageContract> = mapOf(
        DemoMessage::class to ModuleMessageContract("rain.debug.demo-message", 1),
    )
    override val messageCodecs: Map<KClass<out ModuleMessage>, ModulePayloadCodec<out ModuleMessage>> =
        mapOf(DemoMessage::class to DemoMessageCodec)
    override val requirements = ModuleRequirements()

    @Composable
    override fun Content(
        entryPoint: ModuleEntryPoint,
        context: ModuleUiContext,
    ) {
        val scope = rememberCoroutineScope()
        var status by remember(entryPoint.id) { mutableStateOf("") }
        val sentStatusText = stringResource(R.string.demo_message_sent)
        val senderMissingText = stringResource(R.string.demo_sender_missing)
        val messageContractInvalidText = stringResource(R.string.demo_message_type_missing)
        val senderUnavailableText = stringResource(R.string.demo_sender_unavailable)
        val messageTooLargeText = stringResource(R.string.demo_message_too_large)
        val messageBackpressureText = stringResource(R.string.demo_message_backpressure)
        val messageText = when (entryPoint.id) {
            "send-first" -> "Message from A entry point 1"
            else -> "Message from A entry point 2"
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.demo_a_title),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(text = messageText)
            Button(
                onClick = {
                    scope.launch {
                        status = when (
                            context.messageBus.publish(
                                message = DemoMessage(messageText),
                            )
                        ) {
                            MessagePublishResult.Published -> sentStatusText
                            MessagePublishResult.SenderNotRegistered -> senderMissingText
                            MessagePublishResult.MessageTypeNotDeclared -> messageContractInvalidText
                            MessagePublishResult.PolicyMismatch -> messageContractInvalidText
                            MessagePublishResult.SenderUnavailable -> senderUnavailableText
                            MessagePublishResult.PayloadTooLarge -> messageTooLargeText
                            MessagePublishResult.Backpressure -> messageBackpressureText
                            MessagePublishResult.InvalidContract,
                            MessagePublishResult.ContractConflict -> messageContractInvalidText
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("demo-a-send"),
            ) {
                Text(text = stringResource(R.string.demo_send_button))
            }
            if (status.isNotEmpty()) {
                Text(text = status, modifier = Modifier.testTag("demo-a-status"))
            }
        }
    }
}

internal class DemoModuleB : FeatureModule {
    override val id: String = "demo-b"
    override val nameResId: Int = R.string.demo_b_name
    override val iconResId: Int = R.drawable.core_module_test_icon
    override val entryPoints = listOf(
        ModuleEntryPoint(
            id = "inbox",
            labelResId = R.string.demo_b_entry_inbox,
            route = "demo-b/inbox",
        ),
    )
    override val outgoingMessageTypes: Set<KClass<out ModuleMessage>> = emptySet()
    override val incomingMessageTypes: Set<KClass<out ModuleMessage>> = setOf(DemoMessage::class)
    override val messageContracts: Map<KClass<out ModuleMessage>, ModuleMessageContract> = mapOf(
        DemoMessage::class to ModuleMessageContract("rain.debug.demo-message", 1),
    )
    override val messageCodecs: Map<KClass<out ModuleMessage>, ModulePayloadCodec<out ModuleMessage>> =
        mapOf(DemoMessage::class to DemoMessageCodec)
    override val requirements = ModuleRequirements()

    @Composable
    override fun Content(
        entryPoint: ModuleEntryPoint,
        context: ModuleUiContext,
    ) {
        val messageFlow = remember(context.moduleId) {
            context.messageBus.subscribe(DemoMessage::class)
        }
        val message by messageFlow.collectAsState(initial = null)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("demo-b-content"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.demo_b_title),
                style = MaterialTheme.typography.titleLarge,
            )
            if (message == null) {
                Text(
                    text = stringResource(R.string.demo_waiting_message),
                    modifier = Modifier.testTag("demo-b-waiting"),
                )
            } else {
                Text(
                    text = stringResource(R.string.demo_received_message, message!!.text),
                    modifier = Modifier.testTag("demo-b-message"),
                )
            }
        }
    }
}
