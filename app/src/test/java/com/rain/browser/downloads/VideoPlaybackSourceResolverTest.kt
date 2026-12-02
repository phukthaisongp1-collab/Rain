package com.rain.browser.downloads

import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VideoPlaybackSourceResolverTest {

    @Test
    fun rejectsUnsupportedOpaqueAndLocalSources() {
        listOf(
            "",
            "data:video/mp4;base64,AAAA",
            "mediastream:123",
            "file:///sdcard/video.mp4",
            "content://com.example.provider/video",
            "blob:https://media.example/opaque-id"
        ).forEach { source ->
            assertThrows(IllegalArgumentException::class.java) {
                VideoPlaybackSourceResolver.resolve(source)
            }
        }
    }

    @Test
    fun rejectsCredentialAndTokenizedHlsSourcesBeforeNetworkAccess() {
        assertThrows(IllegalArgumentException::class.java) {
            VideoPlaybackSourceResolver.resolve(
                "https://media.example/master.m3u8?access_token=private"
            )
        }
    }
}
