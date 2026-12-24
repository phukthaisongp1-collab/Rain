package com.rain.browser.core.serialization

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.OutputStream
import kotlin.reflect.KClass

class CorePayloadSerializerTest {
    private val serializer = CorePayloadSerializer()
    private val codec = Utf8StringCodec

    @Test
    fun serializesAndDeserializesWithinDeclaredContract() {
        val encoded = serializer.serialize(
            contractId = "rain.test.payload",
            contractVersion = 1,
            value = "rain",
            codec = codec,
            maxPayloadBytes = 16,
        )

        assertTrue(encoded is PayloadSerializationResult.Success)
        val payload = (encoded as PayloadSerializationResult.Success).value
        val decoded = serializer.deserialize(
            payload = payload,
            expectedContractId = "rain.test.payload",
            expectedContractVersion = 1,
            codec = codec,
            maxPayloadBytes = 16,
        )

        assertEquals(PayloadSerializationResult.Success("rain"), decoded)
    }

    @Test
    fun rejectsPayloadThatExceedsLimitDuringEncoding() {
        val result = serializer.serialize(
            contractId = "rain.test.payload",
            contractVersion = 1,
            value = "payload-too-large",
            codec = codec,
            maxPayloadBytes = 4,
        )

        assertEquals(
            PayloadSerializationResult.Failure(PayloadSerializationError.PAYLOAD_TOO_LARGE),
            result,
        )
    }

    @Test
    fun rejectsPayloadThatExceedsLimitDuringDecoding() {
        val payload = SerializedModulePayload(
            contractId = "rain.test.payload",
            contractVersion = 1,
            bytes = "larger".toByteArray(Charsets.UTF_8),
        )

        val result = serializer.deserialize(
            payload = payload,
            expectedContractId = "rain.test.payload",
            expectedContractVersion = 1,
            codec = codec,
            maxPayloadBytes = 3,
        )

        assertEquals(
            PayloadSerializationResult.Failure(PayloadSerializationError.PAYLOAD_TOO_LARGE),
            result,
        )
    }

    @Test
    fun rejectsMismatchedContractIdentityAndVersion() {
        val payload = SerializedModulePayload(
            contractId = "rain.other.payload",
            contractVersion = 2,
            bytes = "rain".toByteArray(Charsets.UTF_8),
        )

        val result = serializer.deserialize(
            payload = payload,
            expectedContractId = "rain.test.payload",
            expectedContractVersion = 1,
            codec = codec,
            maxPayloadBytes = 16,
        )

        assertEquals(
            PayloadSerializationResult.Failure(PayloadSerializationError.CONTRACT_MISMATCH),
            result,
        )
    }

    @Test
    fun rejectsRuntimeTypeMismatch() {
        val result = serializer.serialize(
            contractId = "rain.test.payload",
            contractVersion = 1,
            value = 42,
            codec = codec,
            maxPayloadBytes = 16,
        )

        assertEquals(
            PayloadSerializationResult.Failure(PayloadSerializationError.TYPE_MISMATCH),
            result,
        )
    }

    @Test
    fun rejectsTrailingBytesAfterDecode() {
        val payload = SerializedModulePayload(
            contractId = "rain.test.payload",
            contractVersion = 1,
            bytes = "rain-extra".toByteArray(Charsets.UTF_8),
        )

        val result = serializer.deserialize(
            payload = payload,
            expectedContractId = "rain.test.payload",
            expectedContractVersion = 1,
            codec = PrefixStringCodec,
            maxPayloadBytes = 32,
        )

        assertEquals(
            PayloadSerializationResult.Failure(PayloadSerializationError.INVALID_ENCODED_PAYLOAD),
            result,
        )
    }

    private object Utf8StringCodec : ModulePayloadCodec<String> {
        override val payloadType: KClass<String> = String::class

        override fun encode(value: String, output: OutputStream) {
            output.write(value.toByteArray(Charsets.UTF_8))
        }

        override fun decode(input: ByteArrayInputStream): String =
            input.readBytes().toString(Charsets.UTF_8)
    }

    private object PrefixStringCodec : ModulePayloadCodec<String> {
        override val payloadType: KClass<String> = String::class

        override fun encode(value: String, output: OutputStream) {
            output.write(value.toByteArray(Charsets.UTF_8))
        }

        override fun decode(input: ByteArrayInputStream): String {
            val bytes = ByteArray(4)
            val count = input.read(bytes)
            return if (count < 0) "" else bytes.copyOf(count).toString(Charsets.UTF_8)
        }
    }
}
