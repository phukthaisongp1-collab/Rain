package com.rain.browser.downloads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoContainerValidatorTest {

    @Test
    fun recognizesCommonMedia3ContainerSignatures() {
        assertEquals(
            VideoContainerValidator.Container.MP4,
            VideoContainerValidator.detect(bytesWithAscii(32, 4, "ftyp"))
        )
        assertEquals(
            VideoContainerValidator.Container.EBML,
            VideoContainerValidator.detect(byteArrayOf(0x1A, 0x45, 0xDF.toByte(), 0xA3.toByte()))
        )
        assertEquals(
            VideoContainerValidator.Container.AVI,
            VideoContainerValidator.detect(bytesWithAscii(12, 0, "RIFF").also {
                "AVI ".toByteArray().copyInto(it, 8)
            })
        )
        assertEquals(
            VideoContainerValidator.Container.FLV,
            VideoContainerValidator.detect(byteArrayOf(
                'F'.code.toByte(), 'L'.code.toByte(), 'V'.code.toByte(), 1, 0, 0, 0, 9, 0
            ))
        )
        assertEquals(
            VideoContainerValidator.Container.MPEG_TS,
            VideoContainerValidator.detect(ByteArray(376).also {
                it[0] = 0x47
                it[188] = 0x47
            })
        )
        assertEquals(
            VideoContainerValidator.Container.MPEG_PS,
            VideoContainerValidator.detect(byteArrayOf(0, 0, 1, 0xBA.toByte()))
        )
        assertEquals(
            VideoContainerValidator.Container.ASF,
            VideoContainerValidator.detect(byteArrayOf(
                0x30, 0x26, 0xB2.toByte(), 0x75, 0x8E.toByte(), 0x66, 0xCF.toByte(), 0x11,
                0xA6.toByte(), 0xD9.toByte(), 0, 0xAA.toByte(), 0, 0x62, 0xCE.toByte(), 0x6C
            ))
        )
    }

    @Test
    fun requiresMimeAndContainerToAgree() {
        assertTrue(VideoContainerValidator.matchesMime(
            "video/x-matroska",
            VideoContainerValidator.Container.EBML
        ))
        assertTrue(VideoContainerValidator.matchesMime(
            "video/webm",
            VideoContainerValidator.Container.EBML
        ))
        assertTrue(VideoContainerValidator.matchesMime(
            "video/x-msvideo",
            VideoContainerValidator.Container.AVI
        ))
        assertFalse(VideoContainerValidator.matchesMime(
            "video/mp4",
            VideoContainerValidator.Container.AVI
        ))
        assertFalse(VideoContainerValidator.matchesMime(
            "video/mp4",
            VideoContainerValidator.Container.UNKNOWN
        ))
    }

    @Test
    fun infersOnlyKnownVideoExtensions() {
        assertEquals("video/x-matroska", VideoContainerValidator.mimeTypeForPath("/media/movie.mkv"))
        assertEquals("video/mp2t", VideoContainerValidator.mimeTypeForPath("/media/movie.ts"))
        assertEquals("video/mp4", VideoContainerValidator.mimeTypeForPath("/media/movie.mp4"))
        assertEquals(null, VideoContainerValidator.mimeTypeForPath("/media/file.exe"))
    }

    private fun bytesWithAscii(size: Int, offset: Int, value: String): ByteArray =
        ByteArray(size).also { value.toByteArray().copyInto(it, offset) }
}
