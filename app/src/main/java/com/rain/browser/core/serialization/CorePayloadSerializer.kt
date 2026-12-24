package com.rain.browser.core.serialization

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.reflect.KClass

/**
 * A feature-owned codec for one payload type.
 *
 * Core owns the bounded serialization lifecycle; the feature owns the payload format and schema.
 */
interface ModulePayloadCodec<T : Any> {
    val payloadType: KClass<T>

    fun encode(value: T, output: OutputStream)

    fun decode(input: ByteArrayInputStream): T
}

enum class PayloadSerializationError {
    INVALID_CONTRACT,
    TYPE_MISMATCH,
    PAYLOAD_TOO_LARGE,
    ENCODING_FAILED,
    CONTRACT_MISMATCH,
    INVALID_ENCODED_PAYLOAD,
    DECODING_FAILED,
}

sealed interface PayloadSerializationResult<out T : Any> {
    data class Success<T : Any>(val value: T) : PayloadSerializationResult<T>
    data class Failure(val error: PayloadSerializationError) : PayloadSerializationResult<Nothing>
}

/**
 * Immutable serialized contract payload. Byte arrays are copied at the boundary.
 */
class SerializedModulePayload internal constructor(
    val contractId: String,
    val contractVersion: Int,
    bytes: ByteArray,
) {
    private val content = bytes.copyOf()

    val sizeBytes: Int
        get() = content.size

    fun bytes(): ByteArray = content.copyOf()
}

/**
 * Generic Core serializer. It validates contract identity, runtime type and encoded size while
 * leaving payload schemas and wire-format choices to feature-owned codecs.
 */
@Singleton
class CorePayloadSerializer @Inject constructor() {

    fun <T : Any> serialize(
        contractId: String,
        contractVersion: Int,
        value: Any,
        codec: ModulePayloadCodec<T>,
        maxPayloadBytes: Int,
    ): PayloadSerializationResult<SerializedModulePayload> {
        if (contractId.isBlank() || contractVersion <= 0 || maxPayloadBytes <= 0) {
            return PayloadSerializationResult.Failure(PayloadSerializationError.INVALID_CONTRACT)
        }
        if (!codec.payloadType.isInstance(value)) {
            return PayloadSerializationResult.Failure(PayloadSerializationError.TYPE_MISMATCH)
        }

        return try {
            val output = BoundedPayloadOutputStream(maxPayloadBytes)
            @Suppress("UNCHECKED_CAST")
            codec.encode(value as T, output)
            PayloadSerializationResult.Success(
                SerializedModulePayload(contractId, contractVersion, output.toByteArray()),
            )
        } catch (_: PayloadLimitExceededException) {
            PayloadSerializationResult.Failure(PayloadSerializationError.PAYLOAD_TOO_LARGE)
        } catch (_: Exception) {
            PayloadSerializationResult.Failure(PayloadSerializationError.ENCODING_FAILED)
        }
    }

    fun <T : Any> deserialize(
        payload: SerializedModulePayload,
        expectedContractId: String,
        expectedContractVersion: Int,
        codec: ModulePayloadCodec<T>,
        maxPayloadBytes: Int,
    ): PayloadSerializationResult<T> {
        if (
            expectedContractId.isBlank() ||
            expectedContractVersion <= 0 ||
            maxPayloadBytes <= 0
        ) {
            return PayloadSerializationResult.Failure(PayloadSerializationError.INVALID_CONTRACT)
        }
        if (
            payload.contractId != expectedContractId ||
            payload.contractVersion != expectedContractVersion
        ) {
            return PayloadSerializationResult.Failure(PayloadSerializationError.CONTRACT_MISMATCH)
        }
        if (payload.sizeBytes > maxPayloadBytes) {
            return PayloadSerializationResult.Failure(PayloadSerializationError.PAYLOAD_TOO_LARGE)
        }

        return try {
            val input = ByteArrayInputStream(payload.bytes())
            val decoded = codec.decode(input)
            if (!codec.payloadType.isInstance(decoded) || input.available() != 0) {
                PayloadSerializationResult.Failure(PayloadSerializationError.INVALID_ENCODED_PAYLOAD)
            } else {
                PayloadSerializationResult.Success(decoded)
            }
        } catch (_: Exception) {
            PayloadSerializationResult.Failure(PayloadSerializationError.DECODING_FAILED)
        }
    }
}

private class BoundedPayloadOutputStream(
    private val maxBytes: Int,
) : OutputStream() {
    private val buffer = ByteArrayOutputStream(minOf(maxBytes, DEFAULT_INITIAL_CAPACITY))

    override fun write(value: Int) {
        ensureCapacity(1)
        buffer.write(value)
    }

    override fun write(bytes: ByteArray, offset: Int, length: Int) {
        if (offset < 0 || length < 0 || offset > bytes.size - length) {
            throw IndexOutOfBoundsException("Invalid payload write range.")
        }
        ensureCapacity(length)
        buffer.write(bytes, offset, length)
    }

    fun toByteArray(): ByteArray = buffer.toByteArray()

    private fun ensureCapacity(additionalBytes: Int) {
        if (additionalBytes > maxBytes - buffer.size()) {
            throw PayloadLimitExceededException()
        }
    }

    private companion object {
        const val DEFAULT_INITIAL_CAPACITY = 256
    }
}

private class PayloadLimitExceededException : RuntimeException()
