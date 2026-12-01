package com.rain.browser.downloads

import java.util.Locale

/** Bounded signature checks for the video containers supported by Media3 extractors. */
object VideoContainerValidator {
    enum class Container { MP4, EBML, AVI, FLV, MPEG_TS, MPEG_PS, ASF, UNKNOWN }

    fun detect(prefix: ByteArray): Container = when {
        hasMp4FtypBox(prefix) -> Container.MP4
        hasEbmlSignature(prefix) -> Container.EBML
        hasAviSignature(prefix) -> Container.AVI
        hasFlvSignature(prefix) -> Container.FLV
        hasTransportStreamSignature(prefix) -> Container.MPEG_TS
        hasProgramStreamSignature(prefix) -> Container.MPEG_PS
        hasAsfSignature(prefix) -> Container.ASF
        else -> Container.UNKNOWN
    }

    fun matchesMime(mimeType: String, container: Container): Boolean {
        val mime = normalizeMimeType(mimeType) ?: return false
        return when (container) {
            Container.MP4 -> mime in MP4_MIME_TYPES
            Container.EBML -> mime in EBML_MIME_TYPES
            Container.AVI -> mime in AVI_MIME_TYPES
            Container.FLV -> mime == "video/x-flv"
            Container.MPEG_TS -> mime in MPEG_TS_MIME_TYPES
            Container.MPEG_PS -> mime in MPEG_PS_MIME_TYPES
            Container.ASF -> mime in ASF_MIME_TYPES
            Container.UNKNOWN -> false
        }
    }

    fun normalizeMimeType(rawMimeType: String): String? {
        val mime = rawMimeType.substringBefore(';').trim().lowercase(Locale.ROOT)
        return when (mime) {
            "application/mp4" -> "video/mp4"
            "video/matroska" -> "video/x-matroska"
            "video/avi" -> "video/x-msvideo"
            "application/mp2t" -> "video/mp2t"
            "application/mpeg" -> "video/mpeg"
            else -> mime.takeIf { it in ALL_VIDEO_MIME_TYPES }
        }
    }

    fun mimeTypeForPath(path: String): String? {
        val extension = path.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return when (extension) {
            "mp4", "m4v", "m4a" -> "video/mp4"
            "mov", "qt" -> "video/quicktime"
            "3gp" -> "video/3gpp"
            "3g2" -> "video/3gpp2"
            "webm" -> "video/webm"
            "mkv", "mka" -> "video/x-matroska"
            "avi" -> "video/x-msvideo"
            "flv" -> "video/x-flv"
            "ts", "mts", "m2ts", "m2t" -> "video/mp2t"
            "mpg", "mpeg", "mpe", "vob" -> "video/mpeg"
            "asf" -> "video/x-ms-asf"
            "wmv" -> "video/x-ms-wmv"
            else -> null
        }
    }

    fun mimeTypeForContainer(container: Container): String? = when (container) {
        Container.MP4 -> "video/mp4"
        Container.EBML -> "video/x-matroska"
        Container.AVI -> "video/x-msvideo"
        Container.FLV -> "video/x-flv"
        Container.MPEG_TS -> "video/mp2t"
        Container.MPEG_PS -> "video/mpeg"
        Container.ASF -> "video/x-ms-asf"
        Container.UNKNOWN -> null
    }

    fun extensionForMime(rawMimeType: String): String? = when (normalizeMimeType(rawMimeType)) {
        "video/mp4", "application/mp4" -> "mp4"
        "video/x-m4v" -> "m4v"
        "video/quicktime" -> "mov"
        "video/3gpp" -> "3gp"
        "video/3gpp2" -> "3g2"
        "video/webm" -> "webm"
        "video/x-matroska" -> "mkv"
        "video/x-msvideo" -> "avi"
        "video/x-flv" -> "flv"
        "video/mp2t" -> "ts"
        "video/mpeg", "video/mp2p" -> "mpg"
        "video/x-ms-asf" -> "asf"
        "video/x-ms-wmv" -> "wmv"
        else -> null
    }

    private fun hasEbmlSignature(bytes: ByteArray): Boolean =
        bytes.startsWith(byteArrayOf(0x1A, 0x45, 0xDF.toByte(), 0xA3.toByte()))

    private fun hasMp4FtypBox(bytes: ByteArray): Boolean =
        bytes.size >= 8 &&
            bytes[4] == 'f'.code.toByte() &&
            bytes[5] == 't'.code.toByte() &&
            bytes[6] == 'y'.code.toByte() &&
            bytes[7] == 'p'.code.toByte()

    private fun hasAviSignature(bytes: ByteArray): Boolean =
        bytes.size >= 12 &&
            bytes.matchesAscii(0, "RIFF") &&
            bytes.matchesAscii(8, "AVI ")

    private fun hasFlvSignature(bytes: ByteArray): Boolean =
        bytes.size >= 9 && bytes.matchesAscii(0, "FLV") && bytes[3] == 1.toByte()

    private fun hasTransportStreamSignature(bytes: ByteArray): Boolean =
        (0..4).any { offset ->
            val packetSize = if (offset == 4) 192 else 188
            bytes.size > offset + packetSize &&
                bytes[offset] == 0x47.toByte() &&
                bytes[offset + packetSize] == 0x47.toByte()
        }

    private fun hasProgramStreamSignature(bytes: ByteArray): Boolean =
        bytes.size >= 4 &&
            bytes[0] == 0x00.toByte() &&
            bytes[1] == 0x00.toByte() &&
            bytes[2] == 0x01.toByte() &&
            bytes[3] == 0xBA.toByte()

    private fun hasAsfSignature(bytes: ByteArray): Boolean {
        val signature = byteArrayOf(
            0x30, 0x26, 0xB2.toByte(), 0x75, 0x8E.toByte(), 0x66, 0xCF.toByte(), 0x11,
            0xA6.toByte(), 0xD9.toByte(), 0x00, 0xAA.toByte(), 0x00, 0x62, 0xCE.toByte(), 0x6C
        )
        return bytes.startsWith(signature)
    }

    private fun ByteArray.startsWith(signature: ByteArray): Boolean =
        size >= signature.size && signature.indices.all { this[it] == signature[it] }

    private fun ByteArray.matchesAscii(offset: Int, value: String): Boolean =
        size >= offset + value.length &&
            value.indices.all { this[offset + it] == value[it].code.toByte() }

    private val MP4_MIME_TYPES = setOf(
        "video/mp4", "video/quicktime", "video/3gpp", "video/3gpp2", "video/x-m4v"
    )
    private val EBML_MIME_TYPES = setOf("video/webm", "video/x-matroska")
    private val AVI_MIME_TYPES = setOf("video/x-msvideo")
    private val MPEG_TS_MIME_TYPES = setOf("video/mp2t")
    private val MPEG_PS_MIME_TYPES = setOf("video/mpeg", "video/mp2p")
    private val ASF_MIME_TYPES = setOf("video/x-ms-asf", "video/x-ms-wmv")
    private val ALL_VIDEO_MIME_TYPES = MP4_MIME_TYPES + EBML_MIME_TYPES + AVI_MIME_TYPES +
        setOf("video/x-flv") + MPEG_TS_MIME_TYPES + MPEG_PS_MIME_TYPES + ASF_MIME_TYPES
}
