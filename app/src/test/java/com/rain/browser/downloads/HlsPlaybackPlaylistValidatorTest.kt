package com.rain.browser.downloads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HlsPlaybackPlaylistValidatorTest {

    @Test
    fun resolvesRelativePlaybackRedirectsWithoutChangingThePublicOriginPolicy() {
        assertEquals(
            "https://cdn.example/video/playlist.m3u8",
            HlsPlaybackRedirectPolicy.resolve(
                "https://media.example/video/master.m3u8",
                "https://cdn.example/video/playlist.m3u8"
            )
        )
        assertEquals(
            "https://media.example/video/variant.m3u8",
            HlsPlaybackRedirectPolicy.resolve(
                "https://media.example/video/master.m3u8",
                "variant.m3u8"
            )
        )
    }

    @Test
    fun rejectsHttpsDowngradeAndUnsafePlaybackRedirectDestinations() {
        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaybackRedirectPolicy.resolve(
                "https://media.example/master.m3u8",
                "http://cdn.example/master.m3u8"
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaybackRedirectPolicy.resolve(
                "https://media.example/master.m3u8",
                "http://127.0.0.1/private.m3u8"
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaybackRedirectPolicy.resolve(
                "https://media.example/master.m3u8",
                "https://cdn.example/master.m3u8?access_token=secret"
            )
        }
    }

    @Test
    fun acceptsMasterPlaylistWithSeparateAudioAndSubtitleRenditions() {
        val content = """
            #EXTM3U
            #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="audio",NAME="Thai",URI="audio/thai.m3u8"
            #EXT-X-MEDIA:TYPE=SUBTITLES,GROUP-ID="subs",NAME="Thai",URI="subs/thai.m3u8"
            #EXT-X-STREAM-INF:BANDWIDTH=1800000,RESOLUTION=1280x720,AUDIO="audio",SUBTITLES="subs"
            video/720/index.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=800000,RESOLUTION=640x360
            video/360/index.m3u8
        """.trimIndent()

        HlsPlaybackPlaylistValidator.validate("https://media.example/master.m3u8", content)
    }

    @Test
    fun acceptsVodMediaPlaylistWithIdentityAes128() {
        val content = """
            #EXTM3U
            #EXT-X-KEY:METHOD=AES-128,URI="../keys/key.bin",IV=0x00000000000000000000000000000001
            #EXTINF:4.0,
            segments/1.ts
            #EXTINF:4.0,
            segments/2.ts
            #EXT-X-ENDLIST
        """.trimIndent()

        HlsPlaybackPlaylistValidator.validate("https://media.example/hls/index.m3u8", content)
    }

    @Test
    fun acceptsLiveMediaPlaylistWithoutEndList() {
        val content = """
            #EXTM3U
            #EXT-X-MEDIA-SEQUENCE:100
            #EXTINF:4.0,
            segments/100.ts
            #EXTINF:4.0,
            segments/101.ts
        """.trimIndent()

        HlsPlaybackPlaylistValidator.validate("https://media.example/live/index.m3u8", content)
    }

    @Test
    fun rejectsAes128KeyWithoutUri() {
        val content = """
            #EXTM3U
            #EXT-X-KEY:METHOD=AES-128
            #EXTINF:4.0,
            segment.ts
        """.trimIndent()

        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaybackPlaylistValidator.validate("https://media.example/list.m3u8", content)
        }
    }

    @Test
    fun rejectsDrmSessionKeysSampleAesAndNonIdentityKeyFormats() {
        val rejected = listOf(
            """
                #EXTM3U
                #EXT-X-SESSION-KEY:METHOD=SAMPLE-AES,URI="key.bin"
                #EXT-X-STREAM-INF:BANDWIDTH=1000000
                video.m3u8
            """.trimIndent(),
            """
                #EXTM3U
                #EXT-X-KEY:METHOD=SAMPLE-AES,URI="key.bin"
                #EXTINF:4,
                segment.ts
            """.trimIndent(),
            """
                #EXTM3U
                #EXT-X-KEY:METHOD=AES-128,KEYFORMAT="com.example.drm",URI="key.bin"
                #EXTINF:4,
                segment.ts
            """.trimIndent()
        )

        rejected.forEach { content ->
            assertThrows(IllegalArgumentException::class.java) {
                HlsPlaybackPlaylistValidator.validate("https://media.example/list.m3u8", content)
            }
        }
    }

    @Test
    fun rejectsTokenizedAndNonPublicPlaylistReferences() {
        val tokenized = """
            #EXTM3U
            #EXTINF:4,
            segment.ts?access_token=secret
        """.trimIndent()
        val localHost = """
            #EXTM3U
            #EXTINF:4,
            http://localhost/private.ts
        """.trimIndent()

        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaybackPlaylistValidator.validate("https://media.example/list.m3u8", tokenized)
        }
        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaybackPlaylistValidator.validate("https://media.example/list.m3u8", localHost)
        }
    }

    @Test
    fun rejectsMediaSegmentMissingItsUri() {
        val content = """
            #EXTM3U
            #EXTINF:4.0,
            #EXTINF:4.0,
            segment.ts
        """.trimIndent()

        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaybackPlaylistValidator.validate("https://media.example/list.m3u8", content)
        }
    }

    @Test
    fun rejectsHlsVariableSubstitution() {
        val content = """
            #EXTM3U
            #EXT-X-DEFINE:NAME="path",VALUE="segments"
            #EXTINF:4.0,
            segment.ts
        """.trimIndent()

        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaybackPlaylistValidator.validate("https://media.example/list.m3u8", content)
        }
    }

    @Test
    fun rejectsLowLatencyDeltaAndMalformedPlaylists() {
        val lowLatency = """
            #EXTM3U
            #EXT-X-PART:DURATION=0.2,URI="part.m4s"
            #EXTINF:4,
            segment.m4s
        """.trimIndent()
        val malformedMaster = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=1000000
        """.trimIndent()

        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaybackPlaylistValidator.validate("https://media.example/live.m3u8", lowLatency)
        }
        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaybackPlaylistValidator.validate("https://media.example/master.m3u8", malformedMaster)
        }
    }
}
