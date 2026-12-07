package com.rain.browser.downloads

import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import java.io.File
import java.util.Locale

/** Strict, format-specific validation for the initial offline Audio profile. */
object AudioContainerValidator {
    enum class Container { MP3, AAC_ADTS, M4A, UNKNOWN }

    data class Validation(
        val container: Container,
        val mimeType: String,
        val codec: String,
        val durationMs: Long
    )

    fun normalizeMimeType(raw: String): String? = when (
        raw.substringBefore(';').trim().lowercase(Locale.ROOT)
    ) {
        "audio/mpeg", "audio/mp3", "audio/x-mp3" -> "audio/mpeg"
        "audio/aac", "audio/x-aac", "audio/aacp" -> "audio/aac"
        "audio/mp4", "audio/m4a", "audio/x-m4a" -> "audio/mp4"
        else -> null
    }

    fun mimeTypeForPath(path: String): String? = when (
        path.substringBefore('?').substringAfterLast('.', "").lowercase(Locale.ROOT)
    ) {
        "mp3" -> "audio/mpeg"
        "aac" -> "audio/aac"
        "m4a" -> "audio/mp4"
        else -> null
    }

    fun extensionForMime(raw: String): String? = when (normalizeMimeType(raw)) {
        "audio/mpeg" -> "mp3"
        "audio/aac" -> "aac"
        "audio/mp4" -> "m4a"
        else -> null
    }

    fun detect(prefix: ByteArray): Container = when {
        hasMp3Frame(prefix) -> Container.MP3
        hasAdtsFrame(prefix) -> Container.AAC_ADTS
        hasFtyp(prefix) -> Container.M4A
        else -> Container.UNKNOWN
    }

    fun matchesMime(rawMime: String, container: Container): Boolean {
        val mime = normalizeMimeType(rawMime) ?: return false
        return when (container) {
            Container.MP3 -> mime == "audio/mpeg"
            Container.AAC_ADTS -> mime == "audio/aac"
            Container.M4A -> mime == "audio/mp4"
            Container.UNKNOWN -> false
        }
    }

    fun validate(file: File, expectedMimeType: String): Validation {
        require(file.isFile && file.length() >= MINIMUM_AUDIO_BYTES) {
            "Audio file is missing, empty or too small."
        }
        val prefix = file.inputStream().use { it.readNBytes(MAX_PREFIX_BYTES) }
        val container = detect(prefix)
        val mime = normalizeMimeType(expectedMimeType)
            ?: throw IllegalArgumentException("Audio MIME type is not supported.")
        require(matchesMime(mime, container)) {
            "Audio container signature does not match its declared media type."
        }

        val extractor = MediaExtractor()
        val trackMime: String
        val codec: String
        try {
            extractor.setDataSource(file.absolutePath)
            val audioTrack = (0 until extractor.trackCount).firstOrNull { index ->
                extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)
                    ?.startsWith("audio/", ignoreCase = true) == true
            } ?: throw IllegalArgumentException("Audio track is missing.")
            val format = extractor.getTrackFormat(audioTrack)
            trackMime = format.getString(MediaFormat.KEY_MIME).orEmpty().lowercase(Locale.ROOT)
            codec = when (container) {
                Container.MP3 -> {
                    require(trackMime == "audio/mpeg") { "MP3 codec metadata is inconsistent." }
                    "MPEG_AUDIO_LAYER_III"
                }
                Container.AAC_ADTS, Container.M4A -> {
                    require(trackMime == "audio/mp4a-latm") { "AAC codec metadata is inconsistent." }
                    val profile = if (format.containsKey(MediaFormat.KEY_AAC_PROFILE)) {
                        format.getInteger(MediaFormat.KEY_AAC_PROFILE)
                    } else {
                        throw IllegalArgumentException("AAC profile metadata is unavailable.")
                    }
                    require(profile == MediaCodecInfo.CodecProfileLevel.AACObjectLC) {
                        "Only AAC-LC audio is supported."
                    }
                    "AAC_LC"
                }
                Container.UNKNOWN -> throw IllegalArgumentException("Audio container is unsupported.")
            }
        } finally {
            extractor.release()
        }

        val retriever = MediaMetadataRetriever()
        val duration = try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
        } finally {
            retriever.release()
        }
        return Validation(container, mime, codec, duration)
    }

    private fun hasMp3Frame(bytes: ByteArray): Boolean {
        var offset = 0
        if (bytes.size >= 10 && bytes[0] == 'I'.code.toByte() &&
            bytes[1] == 'D'.code.toByte() && bytes[2] == '3'.code.toByte()
        ) {
            val size = ((bytes[6].toInt() and 0x7f) shl 21) or
                ((bytes[7].toInt() and 0x7f) shl 14) or
                ((bytes[8].toInt() and 0x7f) shl 7) or
                (bytes[9].toInt() and 0x7f)
            if (size < 0 || size > MAX_ID3_BYTES) return false
            offset = 10 + size
        }
        val end = minOf(bytes.size - 4, offset + MAX_FRAME_SCAN_BYTES)
        for (index in offset..end) {
            val header = ((bytes[index].toInt() and 0xff) shl 24) or
                ((bytes[index + 1].toInt() and 0xff) shl 16) or
                ((bytes[index + 2].toInt() and 0xff) shl 8) or
                (bytes[index + 3].toInt() and 0xff)
            if ((header ushr 21) != 0x7ff) continue
            val version = (header ushr 19) and 0x3
            val layer = (header ushr 17) and 0x3
            val bitrate = (header ushr 12) and 0xf
            val sampleRate = (header ushr 10) and 0x3
            if (version != 1 && layer == 1 && bitrate !in setOf(0, 15) && sampleRate != 3) {
                return true
            }
        }
        return false
    }

    private fun hasAdtsFrame(bytes: ByteArray): Boolean {
        if (bytes.size < 7) return false
        for (offset in 0..minOf(bytes.size - 7, MAX_FRAME_SCAN_BYTES)) {
            val first = bytes[offset].toInt() and 0xff
            val second = bytes[offset + 1].toInt() and 0xff
            if (first != 0xff || (second and 0xf6) != 0xf0) continue
            val frequencyIndex = (bytes[offset + 2].toInt() ushr 2) and 0x0f
            val frameLength = ((bytes[offset + 3].toInt() and 0x03) shl 11) or
                ((bytes[offset + 4].toInt() and 0xff) shl 3) or
                ((bytes[offset + 5].toInt() and 0xe0) ushr 5)
            if (frequencyIndex != 0x0f && frameLength >= 7) return true
        }
        return false
    }

    private fun hasFtyp(bytes: ByteArray): Boolean =
        bytes.size >= 8 && (4..minOf(bytes.size - 4, MAX_FTYP_OFFSET)).any { offset ->
            bytes[offset] == 'f'.code.toByte() &&
                bytes[offset + 1] == 't'.code.toByte() &&
                bytes[offset + 2] == 'y'.code.toByte() &&
                bytes[offset + 3] == 'p'.code.toByte()
        }

    private const val MINIMUM_AUDIO_BYTES = 8L
    private const val MAX_PREFIX_BYTES = 64 * 1024
    private const val MAX_FRAME_SCAN_BYTES = 4096
    private const val MAX_ID3_BYTES = 16 * 1024 * 1024
    private const val MAX_FTYP_OFFSET = 64
}
