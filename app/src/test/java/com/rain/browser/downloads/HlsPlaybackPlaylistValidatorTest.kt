package com.rain.browser.downloads

import org.junit.Assert.assertThrows
import org.junit.Test

class HlsPlaybackPlaylistValidatorTest {

    @Test
    fun validatesMasterPlaylistWithRelativeVariantUris() {
        HlsPlaybackPlaylistValidator.validate(
            "https://media.example/master.m3u8",
            """
                #EXTM3U
                #EXT-X-STREAM-INF:BANDWIDTH=1280000,RESOLUTION=1280x720
                variants/720p.m3u8
                #EXT-X-STREAM-INF:BANDWIDTH=2560000,RESOLUTION=1920x1080
                variants/1080p.m3u8
            """.trimIndent()
        )
    }

    @Test
    fun validatesMediaPlaylistAndIdentityAes128Key() {
        HlsPlaybackPlaylistValidator.validate(
            "https://media.example/live/index.m3u8",
            """
                #EXTM3U
                #EXT-X-TARGETDURATION:6
                #EXT-X-KEY:METHOD=AES-128,URI="keys/session.key"
                #EXTINF:6.0,
                segments/00001.ts
                #EXTINF:6.0,
                segments/00002.ts
                #EXT-X-ENDLIST
            """.trimIndent()
        )
    }

    @Test
    fun rejectsDrmSessionKeysAndUnsupportedLowLatencyTags() {
        val drmSessionKey = """
            #EXTM3U
            #EXT-X-SESSION-KEY:METHOD=SAMPLE-AES,URI="skd://license"
            #EXT-X-STREAM-INF:BANDWIDTH=1280000
            variant.m3u8
        """.trimIndent()
        val lowLatency = """
            #EXTM3U
            #EXT-X-TARGETDURATION:6
            #EXT-X-PART:DURATION=0.5,URI="part0.m4s"
            #EXTINF:6.0,
            segment.ts
        """.trimIndent()

        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaybackPlaylistValidator.validate("https://media.example/master.m3u8", drmSessionKey)
        }
        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaybackPlaylistValidator.validate("https://media.example/live.m3u8", lowLatency)
        }
    }

    @Test
    fun rejectsPrivateAndCredentialBearingPlaylistResources() {
        val privateSegment = """
            #EXTM3U
            #EXTINF:6.0,
            http://127.0.0.1/segment.ts
        """.trimIndent()
        val tokenizedSegment = """
            #EXTM3U
            #EXTINF:6.0,
            https://media.example/segment.ts?access_token=secret
        """.trimIndent()

        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaybackPlaylistValidator.validate("https://media.example/live.m3u8", privateSegment)
        }
        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaybackPlaylistValidator.validate("https://media.example/live.m3u8", tokenizedSegment)
        }
    }
}
