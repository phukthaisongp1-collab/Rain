package com.rain.browser.player

import androidx.media3.common.MimeTypes
import androidx.media3.decoder.ffmpeg.FfmpegLibrary
import androidx.media3.common.util.UnstableApi
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
class Media3FfmpegDecoderInstrumentedTest {

    @Test
    fun pinnedNativeLibraryLoadsAndExposesApprovedAudioDecoders() {
        assertTrue("FFmpeg native library must load for the emulator ABI.", FfmpegLibrary.isAvailable())
        assertNotNull("FFmpeg build version should be available.", FfmpegLibrary.getVersion())
        assertTrue(FfmpegLibrary.supportsFormat(MimeTypes.AUDIO_AC3))
        assertTrue(FfmpegLibrary.supportsFormat(MimeTypes.AUDIO_E_AC3))
        assertTrue(FfmpegLibrary.supportsFormat(MimeTypes.AUDIO_E_AC3_JOC))
        assertTrue(FfmpegLibrary.supportsFormat(MimeTypes.AUDIO_DTS))
        assertTrue(FfmpegLibrary.supportsFormat(MimeTypes.AUDIO_DTS_HD))
        assertTrue(FfmpegLibrary.supportsFormat(MimeTypes.AUDIO_TRUEHD))
        assertFalse("The pinned extension must not include video decoders.", FfmpegLibrary.supportsFormat(MimeTypes.VIDEO_H264))
    }
}
