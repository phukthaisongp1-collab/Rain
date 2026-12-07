package com.rain.browser.downloads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioContainerValidatorTest {
    @Test
    fun detectsMp3FrameAndNormalizesMimeType() {
        val bytes = byteArrayOf(0xff.toByte(), 0xfb.toByte(), 0x90.toByte(), 0x64)
        assertEquals(AudioContainerValidator.Container.MP3, AudioContainerValidator.detect(bytes))
        assertEquals("audio/mpeg", AudioContainerValidator.normalizeMimeType("audio/mp3; charset=binary"))
        assertTrue(AudioContainerValidator.matchesMime("audio/mpeg", AudioContainerValidator.Container.MP3))
    }

    @Test
    fun detectsAacAdtsFrame() {
        val bytes = byteArrayOf(
            0xff.toByte(), 0xf1.toByte(), 0x50, 0x80.toByte(),
            0x01, 0x7f, 0xfc.toByte()
        )
        assertEquals(AudioContainerValidator.Container.AAC_ADTS, AudioContainerValidator.detect(bytes))
        assertTrue(AudioContainerValidator.matchesMime("audio/aac", AudioContainerValidator.Container.AAC_ADTS))
    }

    @Test
    fun detectsIsoBmffM4aFtypBox() {
        val bytes = ByteArray(24)
        "ftyp".toByteArray().copyInto(bytes, 4)
        assertEquals(AudioContainerValidator.Container.M4A, AudioContainerValidator.detect(bytes))
        assertEquals("audio/mp4", AudioContainerValidator.normalizeMimeType("audio/x-m4a"))
        assertEquals(null, AudioContainerValidator.normalizeMimeType("audio/aacp"))
        assertTrue(AudioContainerValidator.matchesMime("audio/mp4", AudioContainerValidator.Container.M4A))
    }

    @Test
    fun rejectsUnknownAndMismatchedContainers() {
        assertEquals(AudioContainerValidator.Container.UNKNOWN, AudioContainerValidator.detect(byteArrayOf(1, 2, 3, 4)))
        assertFalse(AudioContainerValidator.matchesMime("audio/mpeg", AudioContainerValidator.Container.AAC_ADTS))
        assertFalse(AudioContainerValidator.matchesMime("audio/ogg", AudioContainerValidator.Container.MP3))
        assertEquals(null, AudioContainerValidator.extensionForMime("audio/ogg"))
    }
}
