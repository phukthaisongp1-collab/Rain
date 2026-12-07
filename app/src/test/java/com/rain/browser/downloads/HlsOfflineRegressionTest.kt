package com.rain.browser.downloads

import com.rain.browser.data.HLS_MEDIA_MIME_TYPE
import com.rain.browser.data.Storage
import com.rain.browser.data.VideoRepository
import com.rain.browser.data.VideoStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HlsOfflineRegressionTest {

    @Test
    fun parsesMasterVariantsAndResolvesRelativeUrls() {
        val content = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=1280000,RESOLUTION=1280x720,CODECS="avc1.4d401f,mp4a.40.2"
            video/720/index.m3u8
            #EXT-X-STREAM-INF:BANDWIDTH=640000,RESOLUTION=640x360
            video/360/index.m3u8
        """.trimIndent()

        val parsed = HlsPlaylistParser.parse(
            "https://media.example/catalog/master.m3u8",
            content
        ) as HlsParsedPlaylist.Master

        assertEquals(2, parsed.variants.size)
        assertEquals("https://media.example/catalog/video/720/index.m3u8", parsed.variants[0].url)
        assertEquals(1280000L, parsed.variants[0].bandwidth)
        assertEquals(1280, parsed.variants[0].width)
        assertEquals(720, parsed.variants[0].height)
        assertTrue(parsed.variants[0].codecs.contains("mp4a.40.2"))
        assertEquals("https://media.example/catalog/video/360/index.m3u8", parsed.variants[1].url)
    }

    @Test
    fun treatsBlankAudioUriAsInBandAndRejectsBlankSubtitleUri() {
        val master = """
            #EXTM3U
            #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="audio",NAME="Embedded",URI=""
            #EXT-X-STREAM-INF:BANDWIDTH=1280000,AUDIO="audio"
            video.m3u8
        """.trimIndent()
        val parsed = HlsPlaylistParser.parse(
            "https://media.example/master.m3u8",
            master
        ) as HlsParsedPlaylist.Master
        assertNull(parsed.renditions.single().url)
        assertEquals("audio", parsed.variants.single().audioGroup)

        val invalidSubtitles = """
            #EXTM3U
            #EXT-X-MEDIA:TYPE=SUBTITLES,GROUP-ID="subs",NAME="English",URI=""
            #EXT-X-STREAM-INF:BANDWIDTH=1280000,SUBTITLES="subs"
            video.m3u8
        """.trimIndent()
        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaylistParser.parse("https://media.example/master.m3u8", invalidSubtitles)
        }
    }

    @Test
    fun rejectsInvalidHlsRenditionAttributes() {
        val invalidForcedAudio = """
            #EXTM3U
            #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="audio",NAME="English",URI="audio.m3u8",FORCED=YES
            #EXT-X-STREAM-INF:BANDWIDTH=1000000,AUDIO="audio"
            video.m3u8
        """.trimIndent()
        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaylistParser.parse("https://media.example/master.m3u8", invalidForcedAudio)
        }

        val invalidSubtitleChannels = """
            #EXTM3U
            #EXT-X-MEDIA:TYPE=SUBTITLES,GROUP-ID="subs",NAME="English",URI="subs.m3u8",CHANNELS="2"
            #EXT-X-STREAM-INF:BANDWIDTH=1000000,SUBTITLES="subs"
            video.m3u8
        """.trimIndent()
        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaylistParser.parse("https://media.example/master.m3u8", invalidSubtitleChannels)
        }
    }

    @Test
    fun rejectsMasterVariantsWithMissingRenditionGroupsAndVariableSubstitution() {
        val missingAudio = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=1000000,AUDIO="missing"
            video.m3u8
        """.trimIndent()
        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaylistParser.parse("https://media.example/master.m3u8", missingAudio)
        }

        val missingSubtitles = """
            #EXTM3U
            #EXT-X-STREAM-INF:BANDWIDTH=1000000,SUBTITLES="missing"
            video.m3u8
        """.trimIndent()
        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaylistParser.parse("https://media.example/master.m3u8", missingSubtitles)
        }

        val variableSubstitution = """
            #EXTM3U
            #EXT-X-DEFINE:NAME="host",VALUE="media"
            #EXT-X-STREAM-INF:BANDWIDTH=1000000
            https://example.com/video.m3u8
        """.trimIndent()
        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaylistParser.parse("https://media.example/master.m3u8", variableSubstitution)
        }
    }

    @Test
    fun rejectsMediaPlaylistEntriesAfterEndListAndDiscontinuitySequence() {
        val trailingEndList = """
            #EXTM3U
            #EXTINF:4,
            segment-1.ts
            #EXT-X-ENDLIST
            #EXTINF:4,
            segment-2.ts
        """.trimIndent()
        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaylistParser.parse("https://media.example/live.m3u8", trailingEndList)
        }

        val discontinuitySequence = """
            #EXTM3U
            #EXT-X-DISCONTINUITY-SEQUENCE:2
            #EXTINF:4,
            segment-1.ts
            #EXT-X-ENDLIST
        """.trimIndent()

        val discontinuity = """
            #EXTM3U
            #EXTINF:4,
            segment-1.ts
            #EXT-X-DISCONTINUITY
            #EXTINF:4,
            segment-2.ts
            #EXT-X-ENDLIST
        """.trimIndent()
        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaylistParser.parse("https://media.example/vod.m3u8", discontinuitySequence)
        }
        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaylistParser.parse("https://media.example/vod.m3u8", discontinuity)
        }
    }

    @Test
    fun parsesMediaSequenceAes128AndInitializationMap() {
        val content = """
            #EXTM3U
            #EXT-X-VERSION:6
            #EXT-X-MEDIA-SEQUENCE:41
            #EXT-X-KEY:METHOD=AES-128,URI="../keys/key.bin",IV=0x0000000000000000000000000000002a
            #EXT-X-MAP:URI="../init/video.mp4"
            #EXTINF:4.0,
            segment-41.m4s
            #EXTINF:5.5,
            segment-42.m4s
            #EXT-X-ENDLIST
        """.trimIndent()

        val parsed = HlsPlaylistParser.parse(
            "https://media.example/hls/720/index.m3u8",
            content
        ) as HlsParsedPlaylist.Media

        assertTrue(parsed.endList)
        assertEquals(41L, parsed.mediaSequence)
        assertEquals(2, parsed.segments.size)
        assertEquals(41L, parsed.segments[0].sequence)
        assertEquals(42L, parsed.segments[1].sequence)
        assertEquals(4.0, parsed.segments[0].durationSeconds, 0.0)
        assertEquals(5.5, parsed.segments[1].durationSeconds, 0.0)

        val key = parsed.segments[0].key
        assertNotNull(key)
        assertEquals("AES-128", key!!.method)
        assertEquals("https://media.example/hls/keys/key.bin", key.url)
        assertEquals(16, key.iv!!.size)
        assertEquals(0x2a.toByte(), key.iv!!.last())

        val map = parsed.segments[0].initializationMap
        assertNotNull(map)
        assertEquals("https://media.example/hls/init/video.mp4", map!!.url)
        assertEquals("AES-128", map.key!!.method)
        assertEquals(map, parsed.segments[1].initializationMap)
    }

    @Test
    fun supportsExplicitEncryptionRemovalWithMethodNone() {
        val content = """
            #EXTM3U
            #EXT-X-KEY:METHOD=AES-128,URI="key.bin"
            #EXTINF:4,
            encrypted.ts
            #EXT-X-KEY:METHOD=NONE
            #EXTINF:4,
            clear.ts
            #EXT-X-ENDLIST
        """.trimIndent()

        val parsed = HlsPlaylistParser.parse("https://media.example/list.m3u8", content)
            as HlsParsedPlaylist.Media

        assertNotNull(parsed.segments[0].key)
        assertNull(parsed.segments[1].key)
    }

    @Test
    fun livePlaylistIsOnlyAcceptedWhenExplicitlyEnabled() {
        val content = """
            #EXTM3U
            #EXT-X-TARGETDURATION:4
            #EXT-X-MEDIA-SEQUENCE:12
            #EXTINF:4,
            segment.ts
        """.trimIndent()

        val error = assertThrows(IllegalArgumentException::class.java) {
            HlsPlaylistParser.parse("https://media.example/live.m3u8", content)
        }
        assertTrue(error.message.orEmpty().contains("EXT-X-ENDLIST"))

        val live = HlsPlaylistParser.parse(
            "https://media.example/live.m3u8",
            content,
            allowLive = true
        ) as HlsParsedPlaylist.Media
        assertFalse(live.endList)
        assertEquals(12L, live.mediaSequence)
        assertEquals(4.0, live.targetDurationSeconds, 0.0)
    }

    @Test
    fun rejectsSampleAesAndNonIdentityKeyFormats() {
        val sampleAes = """
            #EXTM3U
            #EXT-X-KEY:METHOD=SAMPLE-AES,URI="key.bin"
            #EXTINF:4,
            segment.ts
            #EXT-X-ENDLIST
        """.trimIndent()
        val drmKeyFormat = """
            #EXTM3U
            #EXT-X-KEY:METHOD=AES-128,KEYFORMAT="com.example.drm",URI="key.bin"
            #EXTINF:4,
            segment.ts
            #EXT-X-ENDLIST
        """.trimIndent()

        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaylistParser.parse("https://media.example/list.m3u8", sampleAes)
        }
        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaylistParser.parse("https://media.example/list.m3u8", drmKeyFormat)
        }
    }

    @Test
    fun rejectsNegativeAndOverflowingHlsMediaSequences() {
        val negativeSequence = """
            #EXTM3U
            #EXT-X-MEDIA-SEQUENCE:-1
            #EXTINF:4,
            segment.ts
        """.trimIndent()
        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaylistParser.parse("https://media.example/live.m3u8", negativeSequence, allowLive = true)
        }

        val overflowingSequence = """
            #EXTM3U
            #EXT-X-MEDIA-SEQUENCE:9223372036854775807
            #EXTINF:4,
            segment.ts
            #EXTINF:4,
            next.ts
        """.trimIndent()
        assertThrows(ArithmeticException::class.java) {
            HlsPlaylistParser.parse("https://media.example/live.m3u8", overflowingSequence, allowLive = true)
        }
    }

    @Test
    fun rejectsByteRangesAndInvalidAesIv() {
        val byteRange = """
            #EXTM3U
            #EXTINF:4,
            #EXT-X-BYTERANGE:100@0
            segment.ts
            #EXT-X-ENDLIST
        """.trimIndent()
        val invalidIv = """
            #EXTM3U
            #EXT-X-KEY:METHOD=AES-128,URI="key.bin",IV=0x1234
            #EXTINF:4,
            segment.ts
            #EXT-X-ENDLIST
        """.trimIndent()

        val mapByteRange = """
            #EXTM3U
            #EXT-X-MAP:URI="init.mp4",BYTERANGE="100@0"
            #EXTINF:4,
            segment.m4s
            #EXT-X-ENDLIST
        """.trimIndent()

        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaylistParser.parse("https://media.example/list.m3u8", byteRange)
        }
        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaylistParser.parse("https://media.example/list.m3u8", invalidIv)
        }
        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaylistParser.parse("https://media.example/list.m3u8", mapByteRange)
        }
    }

    @Test
    fun parsesSeparateAudioRenditionsAndRejectsLowLatencyParts() {
        val separateAudio = """
            #EXTM3U
            #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="audio",NAME="English",URI="audio.m3u8"
            #EXT-X-STREAM-INF:BANDWIDTH=1000000
            video.m3u8
        """.trimIndent()
        val lowLatency = """
            #EXTM3U
            #EXT-X-PART:DURATION=0.2,URI="part.m4s"
            #EXTINF:4,
            segment.m4s
            #EXT-X-ENDLIST
        """.trimIndent()

        val master = HlsPlaylistParser.parse(
            "https://media.example/master.m3u8",
            separateAudio
        ) as HlsParsedPlaylist.Master
        assertEquals(1, master.renditions.size)
        assertEquals("AUDIO", master.renditions.single().type)
        assertEquals("English", master.renditions.single().name)
        assertEquals("https://media.example/audio.m3u8", master.renditions.single().url)
        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaylistParser.parse("https://media.example/media.m3u8", lowLatency)
        }
    }

    @Test
    fun enforcesMaximumSegmentCount() {
        val content = buildString {
            appendLine("#EXTM3U")
            repeat(HlsPlaylistParser.MAX_SEGMENTS + 1) { index ->
                appendLine("#EXTINF:1,")
                appendLine("segment-$index.ts")
            }
            appendLine("#EXT-X-ENDLIST")
        }

        assertThrows(IllegalArgumentException::class.java) {
            HlsPlaylistParser.parse("https://media.example/list.m3u8", content)
        }
    }

    @Test
    fun rejectsCredentialTokenAndLocalNetworkPlaylistUrls() {
        val rejectedUrls = listOf(
            "https://user:pass@media.example/list.m3u8",
            "https://media.example/list.m3u8?access_token=secret",
            "https://media.example/list.m3u8?X-Amz-Signature=secret",
            "http://localhost/list.m3u8",
            "file:///sdcard/list.m3u8"
        )

        rejectedUrls.forEach { url ->
            assertThrows(IllegalArgumentException::class.java) {
                HlsPlaylistUrlPolicy.validateHttpUrl(url)
            }
        }
    }

    @Test
    fun detectsPlaylistUrlsInPathAndQueryWithoutGuessingOtherResources() {
        assertTrue(HlsPlaylistUrlPolicy.isCandidate("https://cdn.example/live/INDEX.M3U8"))
        assertTrue(
            HlsPlaylistUrlPolicy.isCandidate(
                "https://cdn.example/proxy?source=https%3A%2F%2Fmedia.example%2Fmaster.m3u8"
            )
        )
        assertFalse(HlsPlaylistUrlPolicy.isCandidate("https://cdn.example/video.mp4"))
        assertFalse(HlsPlaylistUrlPolicy.isCandidate("blob:https://cdn.example/123"))
    }

    @Test
    fun registryDeduplicatesCapsEntriesAndClearsOnPageChange() {
        val registry = HlsPlaylistRegistry(maximumEntries = 2)

        registry.add("https://cdn.example/a.m3u8")
        registry.add("https://cdn.example/a.m3u8")
        registry.add("https://cdn.example/b.m3u8")
        registry.add("https://cdn.example/c.m3u8")

        assertEquals(
            listOf("https://cdn.example/a.m3u8", "https://cdn.example/b.m3u8"),
            registry.snapshot()
        )

        registry.clear()
        assertTrue(registry.snapshot().isEmpty())
    }

    @Test
    fun containerValidationRequiresARecognizedSignature() {
        val mp4 = ByteArray(32).also {
            it[4] = 'f'.code.toByte()
            it[5] = 't'.code.toByte()
            it[6] = 'y'.code.toByte()
            it[7] = 'p'.code.toByte()
        }
        val webm = byteArrayOf(0x1A, 0x45, 0xDF.toByte(), 0xA3.toByte())

        assertEquals(VideoContainerValidator.Container.MP4, VideoContainerValidator.detect(mp4))
        assertEquals(VideoContainerValidator.Container.EBML, VideoContainerValidator.detect(webm))
        assertEquals(
            VideoContainerValidator.Container.UNKNOWN,
            VideoContainerValidator.detect(byteArrayOf(1, 2, 3))
        )
    }

    @Test
    fun managedPathPolicyRejectsRootTraversalAndExternalFiles() {
        val root = Files.createTempDirectory("rain-managed-video").toFile()
        val nested = root.resolve("hls-record/segment.ts")
        val outside = root.parentFile.resolve("outside-video.ts")
        try {
            assertTrue(ManagedVideoPathPolicy.isManagedFile(root, nested))
            assertFalse(ManagedVideoPathPolicy.isManagedFile(root, root))
            assertFalse(ManagedVideoPathPolicy.isManagedFile(root, root.resolve("../outside-video.ts")))
            assertFalse(ManagedVideoPathPolicy.isManagedFile(root, outside))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun repositoryCoversHlsProgressReadyLikeResumeAndExpiryLifecycle() {
        val root = Files.createTempDirectory("rain-hls-repository").toFile()
        val repository = VideoRepository(InMemoryStorage(), root)
        try {
            val queued = repository.enqueue(
                url = "https://media.example/master.m3u8",
                title = "Regression HLS",
                mimeType = HLS_MEDIA_MIME_TYPE,
                userConfirmedPermission = true,
                now = 1L
            )
            assertEquals(VideoStatus.QUEUED, queued.status)

            val downloading = repository.startHlsTransfer(queued.id, now = 2L)!!
            assertEquals(VideoStatus.DOWNLOADING, downloading.status)
            assertNull(downloading.downloadId)

            repository.updateHlsProgress(queued.id, 100L, now = 3L)
            val monotonic = repository.updateHlsProgress(queued.id, 50L, now = 4L)!!
            assertEquals(100L, monotonic.bytesDownloaded)

            assertEquals(VideoStatus.VERIFYING, repository.markVerifying(queued.id, now = 5L)!!.status)

            val output = root.resolve("rain-video-${queued.id}.mp4")
            output.writeBytes(ByteArray(32).also {
                it[4] = 'f'.code.toByte()
                it[5] = 't'.code.toByte()
                it[6] = 'y'.code.toByte()
                it[7] = 'p'.code.toByte()
            })
            val ready = repository.markReady(queued.id, output, durationMs = 5_000L, now = 6L)!!
            assertEquals(VideoStatus.READY, ready.status)
            assertEquals(output.canonicalPath, ready.filePath)
            assertEquals(output.length(), ready.sizeBytes)

            val checksum = "a".repeat(64)
            assertEquals(checksum, repository.updateChecksumSha256(queued.id, checksum, now = 7L)!!.checksumSha256)
            assertTrue(repository.like(queued.id, now = 8L)!!.expiresAt == null)
            val unliked = repository.unlike(queued.id, now = 9L)!!
            assertEquals(9L + 7L * 24L * 60L * 60L * 1000L, unliked.expiresAt)

            val resumed = repository.updatePlaybackState(queued.id, 4_000L, now = 10L)!!
            assertEquals(4_000L, resumed.playbackPositionMs)
            assertEquals(0L, repository.markPlaybackCompleted(queued.id, now = 11L)!!.playbackPositionMs)
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun packageValidatorChecksEveryLocalPlaylistReferenceAndRejectsNetworkUrls() {
        val root = Files.createTempDirectory("rain-hls-package").toFile()
        try {
            val stream = root.resolve("video-v0")
            assertTrue(stream.mkdirs())
            stream.resolve("segment.ts").writeBytes(byteArrayOf(1, 2, 3))
            stream.resolve("index.m3u8").writeText(
                "#EXTM3U\n#EXT-X-TARGETDURATION:4\n#EXTINF:4,\nsegment.ts\n#EXT-X-ENDLIST\n"
            )
            root.resolve("master.m3u8").writeText(
                "#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=100\nvideo-v0/index.m3u8\n"
            )
            val valid = HlsPackageValidator.validate(root)
            assertEquals(3L + stream.resolve("index.m3u8").length() +
                root.resolve("master.m3u8").length(), valid.sizeBytes)
            assertEquals(4_000L, valid.durationMs)

            val orphan = root.resolve("orphan.ts")
            orphan.writeBytes(byteArrayOf(9, 8, 7))
            assertThrows(IllegalArgumentException::class.java) {
                HlsPackageValidator.validate(root)
            }
            assertTrue(orphan.delete())

            stream.resolve("index.m3u8").writeText(
                "#EXTM3U\n#EXTINF:4,\nhttps://media.example/segment.ts\n#EXT-X-ENDLIST\n"
            )
            assertThrows(IllegalArgumentException::class.java) {
                HlsPackageValidator.validate(root)
            }
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun packageValidatorRejectsEscapedNewlinesEmptyNestedAndUnfinishedPlaylists() {
        val root = Files.createTempDirectory("rain-hls-invalid-master").toFile()
        try {
            val stream = root.resolve("video-v0")
            assertTrue(stream.mkdirs())
            val segment = stream.resolve("segment.ts")
            segment.writeBytes(byteArrayOf(1, 2, 3))
            val mediaPlaylist = stream.resolve("index.m3u8")
            val validMedia = "#EXTM3U\n#EXT-X-TARGETDURATION:4\n#EXTINF:4,\nsegment.ts\n#EXT-X-ENDLIST\n"
            mediaPlaylist.writeText(validMedia)
            val master = root.resolve("master.m3u8")
            val validMaster = "#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=100\nvideo-v0/index.m3u8\n"

            master.writeText("#EXTM3U\\n#EXT-X-STREAM-INF:BANDWIDTH=100\\nvideo-v0/index.m3u8\\n")
            assertThrows(IllegalArgumentException::class.java) {
                HlsPackageValidator.validate(root)
            }

            master.writeText("#EXTM3U\n")
            assertThrows(IllegalArgumentException::class.java) {
                HlsPackageValidator.validate(root)
            }

            master.writeText(validMaster)
            assertEquals(4_000L, HlsPackageValidator.validate(root).durationMs)

            master.writeText(
                "#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=100,AUDIO=\"missing\"\nvideo-v0/index.m3u8\n"
            )
            assertThrows(IllegalArgumentException::class.java) {
                HlsPackageValidator.validate(root)
            }

            master.writeText(validMaster)
            mediaPlaylist.writeText(
                "#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=50\nsegment.ts\n"
            )
            assertThrows(IllegalArgumentException::class.java) {
                HlsPackageValidator.validate(root)
            }

            mediaPlaylist.writeText(
                "#EXTM3U\n#EXTINF:4,\nsegment.ts\n#EXT-X-ENDLIST\n#EXTINF:4,\nsegment.ts\n"
            )
            assertThrows(IllegalArgumentException::class.java) {
                HlsPackageValidator.validate(root)
            }

            mediaPlaylist.writeText(validMedia)
            master.writeText(
                "#EXTM3U\n#EXT-X-MEDIA:TYPE=SUBTITLES,GROUP-ID=\"subs\",NAME=\"English\"\n" +
                    "#EXT-X-STREAM-INF:BANDWIDTH=100,SUBTITLES=\"subs\"\nvideo-v0/index.m3u8\n"
            )
            assertThrows(IllegalArgumentException::class.java) {
                HlsPackageValidator.validate(root)
            }
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun repositoryMarksOnlyValidatedHlsPackageReady() {
        val root = Files.createTempDirectory("rain-hls-package-repository").toFile()
        val repository = VideoRepository(InMemoryStorage(), root)
        try {
            val record = repository.enqueue(
                url = "https://media.example/master.m3u8",
                title = "HLS Package",
                mimeType = HLS_MEDIA_MIME_TYPE,
                userConfirmedPermission = true,
                now = 1L
            )
            repository.startHlsTransfer(record.id, now = 2L)
            repository.markVerifying(record.id, now = 3L)
            val packageDirectory = root.resolve("rain-hls-${record.id}")
            val stream = packageDirectory.resolve("video-v0")
            assertTrue(stream.mkdirs())
            stream.resolve("segment.ts").writeBytes(byteArrayOf(1, 2, 3, 4))
            stream.resolve("index.m3u8").writeText(
                "#EXTM3U\n#EXT-X-TARGETDURATION:4\n#EXTINF:4,\nsegment.ts\n#EXT-X-ENDLIST\n"
            )
            packageDirectory.resolve("master.m3u8").writeText(
                "#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=100\nvideo-v0/index.m3u8\n"
            )

            assertNull(repository.markReadyPackage(record.id, packageDirectory, now = 4L))

            val pending = repository.markPackagePendingPlaybackValidation(
                record.id,
                packageDirectory,
                now = 5L
            )!!
            assertEquals(VideoStatus.PENDING_PLAYER_VALIDATION, pending.status)
            assertNull(pending.expiresAt)
            assertNull(repository.like(record.id, now = 6L))

            val ready = repository.markReadyPackage(record.id, packageDirectory, now = 7L)!!
            assertEquals(VideoStatus.READY, ready.status)
            assertEquals(packageDirectory.canonicalPath, ready.filePath)
            assertEquals(HlsPackageValidator.validate(packageDirectory).sizeBytes, ready.sizeBytes)
            assertEquals(64, ready.checksumSha256.length)
            assertNotNull(ready.expiresAt)
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun liveInitializationRejectsPartialOrCorruptRenditionBaselines() {
        validateHlsLiveInitializationState(initialized = null, hasPartialInitialization = false)
        validateHlsLiveInitializationState(initialized = "true", hasPartialInitialization = true)

        assertThrows(IllegalArgumentException::class.java) {
            validateHlsLiveInitializationState(initialized = null, hasPartialInitialization = true)
        }
        assertThrows(IllegalArgumentException::class.java) {
            validateHlsLiveInitializationState(initialized = "false", hasPartialInitialization = false)
        }
        assertThrows(IllegalArgumentException::class.java) {
            validateHlsLiveInitializationState(initialized = "corrupt", hasPartialInitialization = false)
        }
    }

    @Test
    fun persistedLiveCaptureIntentSurvivesServiceRecoveryAndCannotSwitchMode() {
        val root = Files.createTempDirectory("rain-hls-live-intent").toFile()
        val downloader = HlsPackageDownloader(root)
        try {
            assertFalse(downloader.hasPersistedLiveCapture("live-record"))

            downloader.markLiveCaptureIntent("live-record")
            assertTrue(downloader.hasPersistedLiveCapture("live-record"))

            val stateFile = root.resolve("rain-hls-live-record/capture.properties")
            val state = java.util.Properties()
            stateFile.inputStream().use(state::load)
            assertEquals("live", state.getProperty("mode"))

            state.setProperty("mode", "vod")
            stateFile.outputStream().use { state.store(it, "test") }
            assertThrows(IllegalArgumentException::class.java) {
                downloader.markLiveCaptureIntent("live-record")
            }
            assertFalse(downloader.hasPersistedLiveCapture("live-record"))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun persistedVodCaptureIntentCannotSwitchToLive() {
        val root = Files.createTempDirectory("rain-hls-vod-intent").toFile()
        val downloader = HlsPackageDownloader(root)
        try {
            downloader.markVodCaptureIntent("vod-record")
            assertFalse(downloader.hasPersistedLiveCapture("vod-record"))

            val state = java.util.Properties()
            root.resolve("rain-hls-vod-record/capture.properties").inputStream().use(state::load)
            assertEquals("vod", state.getProperty("mode"))

            assertThrows(IllegalArgumentException::class.java) {
                downloader.markLiveCaptureIntent("vod-record")
            }
            assertFalse(downloader.hasPersistedLiveCapture("vod-record"))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun legacyCaptureStateRemainsLiveDuringModeMigration() {
        val root = Files.createTempDirectory("rain-hls-legacy-live").toFile()
        val downloader = HlsPackageDownloader(root)
        try {
            val directory = root.resolve("rain-hls-legacy-record")
            assertTrue(directory.mkdirs())
            val state = java.util.Properties().apply {
                setProperty("baseline.video-v0", "100")
            }
            directory.resolve("capture.properties").outputStream().use {
                state.store(it, "legacy live capture")
            }

            assertTrue(downloader.hasPersistedLiveCapture("legacy-record"))
            assertThrows(IllegalArgumentException::class.java) {
                downloader.markVodCaptureIntent("legacy-record")
            }
            downloader.markLiveCaptureIntent("legacy-record")

            val migrated = java.util.Properties()
            directory.resolve("capture.properties").inputStream().use(migrated::load)
            assertEquals("live", migrated.getProperty("mode"))
            assertEquals("100", migrated.getProperty("baseline.video-v0"))

            val temporaryDirectory = root.resolve("rain-hls-legacy-temp")
            assertTrue(temporaryDirectory.mkdirs())
            val temporaryState = java.util.Properties().apply {
                setProperty("baseline.video-v0", "200")
            }
            temporaryDirectory.resolve("capture.properties.part").outputStream().use {
                temporaryState.store(it, "interrupted legacy live state")
            }
            assertTrue(downloader.hasPersistedLiveCapture("legacy-temp"))
            assertThrows(IllegalArgumentException::class.java) {
                downloader.markVodCaptureIntent("legacy-temp")
            }
            downloader.markLiveCaptureIntent("legacy-temp")
            val recoveredTemporary = java.util.Properties()
            temporaryDirectory.resolve("capture.properties").inputStream().use(recoveredTemporary::load)
            assertEquals("live", recoveredTemporary.getProperty("mode"))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun liveRecoveryRejectsMissingOutOfOrderSegmentsAndMaps() {
        val root = Files.createTempDirectory("rain-hls-live-recovery").toFile()
        val stream = root.resolve("video-v0")
        try {
            assertTrue(stream.mkdirs())
            stream.resolve("segment-7.ts").writeBytes(byteArrayOf(1, 2, 3))
            stream.resolve("segment-8.ts").writeBytes(byteArrayOf(4, 5, 6))
            stream.resolve("init-map.bin").writeBytes(byteArrayOf(7, 8, 9))

            val valid = """
                #EXTM3U
                #EXT-X-MEDIA-SEQUENCE:7
                #EXTINF:4.0,
                segment-7.ts
                #EXT-X-MAP:URI="init-map.bin"
                #EXTINF:4.0,
                segment-8.ts
            """.trimIndent()
            val recovered = recoverHlsLiveSegments(stream, root, valid)
            assertEquals(listOf(7L, 8L), recovered.map { it.sequence })
            assertEquals("init-map.bin", recovered.last().mapFileName)

            val gap = valid.replace("segment-8.ts", "segment-9.ts")
            assertThrows(IllegalArgumentException::class.java) {
                recoverHlsLiveSegments(stream, root, gap)
            }

            assertTrue(stream.resolve("segment-8.ts").delete())
            assertThrows(IllegalArgumentException::class.java) {
                recoverHlsLiveSegments(stream, root, valid)
            }
            stream.resolve("segment-8.ts").writeBytes(byteArrayOf(4, 5, 6))

            val missingSegment = valid.replace("segment-8.ts", "segment-10.ts")
            assertThrows(IllegalArgumentException::class.java) {
                recoverHlsLiveSegments(stream, root, missingSegment)
            }

            val missingMap = valid.replace("init-map.bin", "missing-map.bin")
            assertThrows(IllegalArgumentException::class.java) {
                recoverHlsLiveSegments(stream, root, missingMap)
            }

            val trailingEndList = valid + "\n#EXT-X-ENDLIST\n#EXTINF:4.0,\nsegment-8.ts"
            assertThrows(IllegalArgumentException::class.java) {
                recoverHlsLiveSegments(stream, root, trailingEndList)
            }
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun androidForegroundServiceTimeoutIsDistinctFromUserCancellation() {
        val cancellation = HlsDownloadCancellation()
        cancellation.requestTimeout()

        assertTrue(cancellation.isTimeoutRequested())
        assertThrows(HlsServiceTimeoutException::class.java) {
            cancellation.throwIfCancelled()
        }
        assertFalse(cancellation.isCancelled())
    }

    @Test
    fun liveStopRequestDoesNotCancelTheCurrentDownloadBatch() {
        val cancellation = HlsDownloadCancellation()
        cancellation.requestStop()
        assertTrue(cancellation.isStopRequested())
        assertFalse(cancellation.isCancelled())
        cancellation.throwIfCancelled()
        cancellation.cancel()
        assertTrue(cancellation.isCancelled())
    }

    @Test
    fun repositoryAcceptsHlsProgressAboveFourGigabytes() {
        val root = Files.createTempDirectory("rain-hls-large-progress").toFile()
        val repository = VideoRepository(InMemoryStorage(), root)
        try {
            val record = repository.enqueue(
                url = "https://media.example/master.m3u8",
                title = "Large HLS progress",
                mimeType = HLS_MEDIA_MIME_TYPE,
                userConfirmedPermission = true,
                now = 1L
            )
            repository.startHlsTransfer(record.id, now = 2L)

            val progressBytes = 4L * 1024L * 1024L * 1024L + 1L
            val updated = repository.updateHlsProgress(
                record.id,
                progressBytes,
                now = 3L
            )

            assertNotNull(updated)
            assertEquals(progressBytes, updated!!.bytesDownloaded)
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun repositoryCancelsAndRetriesHlsWithoutDownloadManagerId() {
        val root = Files.createTempDirectory("rain-hls-retry").toFile()
        val repository = VideoRepository(InMemoryStorage(), root)
        try {
            val record = repository.enqueue(
                url = "https://media.example/master.m3u8",
                title = "Retry regression",
                mimeType = HLS_MEDIA_MIME_TYPE,
                userConfirmedPermission = true,
                now = 1L
            )
            repository.startHlsTransfer(record.id, now = 2L)
            val canceled = repository.markHlsCanceled(record.id, now = 3L)!!
            assertEquals(VideoStatus.CANCELED, canceled.status)
            assertNull(canceled.downloadId)

            val retry = repository.resetForRetry(record.id, now = 4L)!!
            assertEquals(VideoStatus.QUEUED, retry.status)
            assertEquals(0L, retry.bytesDownloaded)
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun missingReadyVideoCanBeRetriedFromTheLibrary() {
        val root = Files.createTempDirectory("rain-missing-video-retry").toFile()
        val repository = VideoRepository(InMemoryStorage(), root)
        try {
            val queued = repository.enqueue(
                url = "https://media.example/video.m3u8",
                title = "Missing video",
                mimeType = HLS_MEDIA_MIME_TYPE,
                userConfirmedPermission = true,
                now = 1L
            )
            repository.startHlsTransfer(queued.id, now = 2L)
            repository.markVerifying(queued.id, now = 3L)
            val output = root.resolve("rain-video-${queued.id}.mp4")
            output.writeBytes(ByteArray(32).also {
                it[4] = 'f'.code.toByte()
                it[5] = 't'.code.toByte()
                it[6] = 'y'.code.toByte()
                it[7] = 'p'.code.toByte()
            })
            assertEquals(VideoStatus.READY, repository.markReady(queued.id, output, 5_000L, 4L)!!.status)
            assertEquals(VideoStatus.MISSING, repository.markMissing(queued.id, now = 5L)!!.status)

            val retry = repository.resetForRetry(queued.id, now = 6L)!!
            assertEquals(VideoStatus.QUEUED, retry.status)
            assertEquals(output.canonicalPath, retry.filePath)
            assertNull(retry.downloadId)
        } finally {
            root.deleteRecursively()
        }
    }

    private class InMemoryStorage : Storage {
        private val tables = mutableMapOf<String, LinkedHashMap<String, Map<String, String>>>()

        override fun get(table: String, id: String): Map<String, String>? =
            tables[table]?.get(id)?.toMap()

        override fun set(table: String, id: String, values: Map<String, String>) {
            tables.getOrPut(table) { linkedMapOf() }[id] = values + ("id" to id)
        }

        override fun query(
            table: String,
            selection: String?,
            selectionArgs: Array<String>,
            orderBy: String?,
            limit: Int?
        ): List<Map<String, String>> = tables[table]?.values?.map { it.toMap() }.orEmpty()

        override fun delete(table: String, id: String?): Int {
            val rows = tables[table] ?: return 0
            return if (id == null) {
                val count = rows.size
                rows.clear()
                count
            } else {
                if (rows.remove(id) != null) 1 else 0
            }
        }
    }

    @Test
    fun validatedReplacementKeepsPreviousFileUntilAtomicPromotion() {
        val root = Files.createTempDirectory("rain-safe-replacement").toFile()
        try {
            val finalFile = root.resolve("video.mp4")
            val stagingFile = ManagedVideoFileReplacement.stagingFile(finalFile)
            val previousBytes = byteArrayOf(1, 2, 3, 4)
            val replacementBytes = byteArrayOf(5, 6, 7, 8)
            finalFile.writeBytes(previousBytes)
            stagingFile.writeBytes(replacementBytes)

            assertTrue(finalFile.readBytes().contentEquals(previousBytes))
            assertTrue(stagingFile.readBytes().contentEquals(replacementBytes))

            val promoted = ManagedVideoFileReplacement.promote(stagingFile, finalFile, root)

            assertEquals(finalFile.canonicalPath, promoted.canonicalPath)
            assertTrue(finalFile.readBytes().contentEquals(replacementBytes))
            assertFalse(stagingFile.exists())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun invalidReplacementDoesNotRemovePreviousFile() {
        val root = Files.createTempDirectory("rain-safe-replacement-invalid").toFile()
        try {
            val finalFile = root.resolve("video.mp4")
            val stagingFile = ManagedVideoFileReplacement.stagingFile(finalFile)
            val previousBytes = byteArrayOf(1, 2, 3, 4)
            finalFile.writeBytes(previousBytes)
            stagingFile.createNewFile()

            assertThrows(IllegalArgumentException::class.java) {
                ManagedVideoFileReplacement.promote(stagingFile, finalFile, root)
            }

            assertTrue(finalFile.readBytes().contentEquals(previousBytes))
            assertTrue(stagingFile.exists())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun replacementRejectsStagingFileOutsideManagedDirectory() {
        val root = Files.createTempDirectory("rain-safe-replacement-root").toFile()
        val outside = Files.createTempDirectory("rain-safe-replacement-outside").toFile()
        try {
            val finalFile = root.resolve("video.mp4")
            val outsideStage = outside.resolve("video.mp4.part")
            finalFile.writeBytes(byteArrayOf(1, 2, 3, 4))
            outsideStage.writeBytes(byteArrayOf(5, 6, 7, 8))

            assertThrows(IllegalArgumentException::class.java) {
                ManagedVideoFileReplacement.promote(outsideStage, finalFile, root)
            }
            assertTrue(finalFile.readBytes().contentEquals(byteArrayOf(1, 2, 3, 4)))
        } finally {
            root.deleteRecursively()
            outside.deleteRecursively()
        }
    }


    @Test
    fun hlsRetryPolicyRetriesOnlyTransientNetworkAndServerErrors() {
        assertTrue(isRetryableHlsFailure(RetryableHlsHttpException(503)))
        assertTrue(isRetryableHlsFailure(java.net.SocketTimeoutException("connection timed out")))
        assertFalse(isRetryableHlsFailure(IllegalArgumentException("HTTP 403")))
        assertFalse(isRetryableHlsFailure(IllegalStateException("พื้นที่จัดเก็บเหลือน้อย")))
        assertFalse(isRetryableHlsFailure(InsufficientVideoStorageException("No space left on device")))
        assertFalse(isRetryableHlsFailure(java.io.IOException("No space left on device")))
    }


    @Test
    fun downloadErrorNotificationsDoNotExposeUrlsOrCredentials() {
        val sanitized = VideoDownloadErrorSanitizer.sanitize(
            "Request failed https://media.example/video.mp4?token=secret Bearer private-token"
        )

        assertFalse(sanitized.contains("media.example"))
        assertFalse(sanitized.contains("secret"))
        assertFalse(sanitized.contains("private-token"))
        assertTrue(sanitized.contains("[source]"))
        assertTrue(sanitized.contains("[redacted]"))
    }

}
