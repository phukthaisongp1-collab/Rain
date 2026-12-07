package com.rain.browser.downloads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class HlsStreamSelectionTest {

    @Test
    fun persistsOnlyOpaqueSelectionIdsAndReloadsThemForRecovery() {
        val managedRoot = java.nio.file.Files.createTempDirectory("rain-hls-selection").toFile()
        try {
            val selection = HlsStreamSelection(
                variantId = "0123456789abcdef0123456789abcdef",
                audioRenditionId = "abcdef0123456789abcdef0123456789",
                subtitleRenditionId = null
            )
            val downloader = HlsPackageDownloader(managedRoot)
            downloader.persistSelection("record-1", selection)

            assertEquals(selection, downloader.loadPersistedSelection("record-1"))
            val saved = java.io.File(managedRoot, "rain-hls-record-1/selection.properties").readText()
            assertTrue(saved.contains(selection.variantId))
            assertTrue(saved.contains(selection.audioRenditionId!!))
            assertTrue(!saved.contains("https://"))
            assertTrue(!saved.contains("token="))
        } finally {
            managedRoot.deleteRecursively()
        }
    }

    @Test
    fun refusesToReplacePersistedSelectionWithDifferentTracks() {
        val managedRoot = java.nio.file.Files.createTempDirectory("rain-hls-selection-mismatch").toFile()
        try {
            val downloader = HlsPackageDownloader(managedRoot)
            downloader.persistSelection(
                "record-2",
                HlsStreamSelection("0123456789abcdef0123456789abcdef")
            )
            assertThrows(IllegalArgumentException::class.java) {
                downloader.persistSelection(
                    "record-2",
                    HlsStreamSelection("abcdef0123456789abcdef0123456789")
                )
            }
        } finally {
            managedRoot.deleteRecursively()
        }
    }

    @Test
    fun rejectsInterruptedSelectionMetadataDuringRecovery() {
        val managedRoot = java.nio.file.Files.createTempDirectory("rain-hls-selection-part").toFile()
        try {
            val packageDirectory = java.io.File(managedRoot, "rain-hls-record-3")
            assertTrue(packageDirectory.mkdirs())
            java.io.File(packageDirectory, "selection.properties.part").writeText("partial")
            assertThrows(IllegalArgumentException::class.java) {
                HlsPackageDownloader(managedRoot).loadPersistedSelection("record-3")
            }
        } finally {
            managedRoot.deleteRecursively()
        }
    }

    @Test
    fun variantIdentityIsStableAndChangesWhenManifestEntryChanges() {
        val first = HlsVariant(
            url = "https://media.example/720.m3u8?sig=one",
            bandwidth = 2_000_000L,
            averageBandwidth = 1_800_000L,
            width = 1280,
            height = 720,
            codecs = "avc1.4d401f,mp4a.40.2",
            audioGroup = "audio-main"
        )
        val same = first.copy()
        val changed = first.copy(bandwidth = 2_100_000L)

        assertEquals(first.stableId, same.stableId)
        assertNotEquals(first.stableId, changed.stableId)
        assertEquals(32, first.stableId.length)
    }

    @Test
    fun renditionIdentityDoesNotExposeItsSourceUrl() {
        val rendition = HlsRendition(
            type = "AUDIO",
            groupId = "audio-main",
            name = "English",
            url = "https://media.example/audio.m3u8?token=private-value",
            language = "en",
            isDefault = true,
            autoselect = true,
            forced = false,
            characteristics = null,
            channels = "2"
        )

        assertTrue(!rendition.stableId.contains("private-value"))
        assertEquals(32, rendition.stableId.length)
    }

    @Test
    fun resolvesOnlyAudioAndSubtitleRenditionsLinkedToSelectedVariant() {
        val audio = HlsRendition(
            "AUDIO", "audio-en", "English", "https://media.example/en.m3u8",
            "en", true, true, false, null, "2"
        )
        val unrelatedAudio = audio.copy(
            groupId = "audio-fr",
            name = "French",
            url = "https://media.example/fr.m3u8",
            language = "fr"
        )
        val subtitle = HlsRendition(
            "SUBTITLES", "subs", "English subtitles", "https://media.example/subs.m3u8",
            "en", false, true, false, null, null
        )
        val variant = HlsVariant(
            "https://media.example/video.m3u8", 1_000_000L, null,
            1280, 720, "avc1", "audio-en", "subs"
        )
        val master = HlsParsedPlaylist.Master(
            listOf(variant),
            listOf(audio, unrelatedAudio, subtitle)
        )

        val selected = resolveHlsStreamSelection(
            master,
            HlsStreamSelection(variant.stableId, audio.stableId, subtitle.stableId)
        )

        assertEquals(variant, selected.variant)
        assertEquals(audio, selected.audio)
        assertEquals(subtitle, selected.subtitles)
    }

    @Test
    fun choosesSingleManifestDefaultAudioWhenNoExplicitChoiceIsProvided() {
        val defaultAudio = HlsRendition(
            "AUDIO", "audio", "English", "https://media.example/audio.m3u8",
            "en", true, true, false, null, null
        )
        val variant = HlsVariant(
            "https://media.example/video.m3u8", 1_000_000L, null,
            null, null, "avc1", "audio"
        )
        val selected = resolveHlsStreamSelection(
            HlsParsedPlaylist.Master(listOf(variant), listOf(defaultAudio)),
            HlsStreamSelection(variant.stableId)
        )

        assertEquals(defaultAudio, selected.audio)
        assertNull(selected.subtitles)
    }

    @Test
    fun rejectsAmbiguousAudioGroupWithoutAnExplicitSelection() {
        val first = HlsRendition(
            "AUDIO", "audio", "English", "https://media.example/en.m3u8",
            "en", false, true, false, null, null
        )
        val second = first.copy(name = "Commentary", url = "https://media.example/commentary.m3u8")
        val variant = HlsVariant(
            "https://media.example/video.m3u8", 1_000_000L, null,
            null, null, "avc1", "audio"
        )

        assertThrows(IllegalArgumentException::class.java) {
            resolveHlsStreamSelection(
                HlsParsedPlaylist.Master(listOf(variant), listOf(first, second)),
                HlsStreamSelection(variant.stableId)
            )
        }
    }

    @Test
    fun rejectsRenditionSelectionFromAnotherGroup() {
        val audio = HlsRendition(
            "AUDIO", "audio-other", "Other", "https://media.example/other.m3u8",
            "en", true, true, false, null, null
        )
        val variant = HlsVariant(
            "https://media.example/video.m3u8", 1_000_000L, null,
            null, null, "avc1", "audio-selected"
        )

        assertThrows(IllegalArgumentException::class.java) {
            resolveHlsStreamSelection(
                HlsParsedPlaylist.Master(listOf(variant), listOf(audio)),
                HlsStreamSelection(variant.stableId, audio.stableId)
            )
        }
    }

    @Test
    fun treatsVariantWithoutExternalAudioAsMuxedAndRejectsFabricatedAudio() {
        val variant = HlsVariant(
            "https://media.example/video.m3u8", 1_000_000L, null,
            null, null, "avc1,mp4a"
        )
        val master = HlsParsedPlaylist.Master(listOf(variant))

        val selected = resolveHlsStreamSelection(master, HlsStreamSelection(variant.stableId))
        assertNull(selected.audio)

        assertThrows(IllegalArgumentException::class.java) {
            resolveHlsStreamSelection(
                master,
                HlsStreamSelection(variant.stableId, "not-linked")
            )
        }
    }

    @Test
    fun packageValidatorAcceptsOnlyWellFormedOpaqueSelectionMetadata() {
        val root = java.nio.file.Files.createTempDirectory("rain-hls-selected-package").toFile()
        try {
            val videoDirectory = java.io.File(root, "video-v0")
            assertTrue(videoDirectory.mkdirs())
            java.io.File(videoDirectory, "segment-000000.ts").writeBytes(byteArrayOf(1, 2, 3))
            java.io.File(root, "master.m3u8").writeText(
                """
                #EXTM3U
                #EXT-X-VERSION:7
                #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="audio",NAME="English"
                #EXT-X-STREAM-INF:BANDWIDTH=1000000,AUDIO="audio"
                video-v0/index.m3u8
                """.trimIndent()
            )
            java.io.File(videoDirectory, "index.m3u8").writeText(
                """
                #EXTM3U
                #EXT-X-VERSION:7
                #EXT-X-TARGETDURATION:4
                #EXT-X-MEDIA-SEQUENCE:0
                #EXT-X-PLAYLIST-TYPE:VOD
                #EXTINF:4,
                segment-000000.ts
                #EXT-X-ENDLIST
                """.trimIndent()
            )
            java.io.File(root, "selection.properties").writeText(
                """
                schemaVersion=1
                variantId=0123456789abcdef0123456789abcdef
                audioRenditionId=abcdef0123456789abcdef0123456789
                """.trimIndent()
            )

            HlsPackageValidator.validate(root)

            java.io.File(root, "selection.properties").appendText("\\nsourceUrl=https://media.example/master.m3u8")
            assertThrows(IllegalArgumentException::class.java) {
                HlsPackageValidator.validate(root)
            }
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun rejectsDuplicateManifestVariantsWithTheSameStableIdentity() {
        val variant = HlsVariant(
            "https://media.example/video.m3u8?token=secret",
            1_000_000L,
            null,
            1280,
            720,
            "avc1"
        )
        val duplicate = variant.copy()
        assertEquals(variant.stableId, duplicate.stableId)

        assertThrows(IllegalArgumentException::class.java) {
            resolveHlsStreamSelection(
                HlsParsedPlaylist.Master(listOf(variant, duplicate)),
                HlsStreamSelection(variant.stableId)
            )
        }
    }

    @Test
    fun packageValidatorRejectsMultipleVariantsAndUnselectedRenditions() {
        val root = java.nio.file.Files.createTempDirectory("rain-hls-selected-graph").toFile()
        try {
            val videoDirectory = java.io.File(root, "video-v0")
            assertTrue(videoDirectory.mkdirs())
            java.io.File(videoDirectory, "segment-000000.ts").writeBytes(byteArrayOf(1, 2, 3))
            java.io.File(videoDirectory, "index.m3u8").writeText(
                "#EXTM3U\n#EXT-X-TARGETDURATION:4\n#EXT-X-MEDIA-SEQUENCE:0\n#EXTINF:4,\nsegment-000000.ts\n#EXT-X-ENDLIST\n"
            )
            java.io.File(root, "selection.properties").writeText(
                "schemaVersion=1\nvariantId=0123456789abcdef0123456789abcdef\n"
            )
            val master = java.io.File(root, "master.m3u8")
            master.writeText(
                "#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=1000000\nvideo-v0/index.m3u8\n" +
                    "#EXT-X-STREAM-INF:BANDWIDTH=2000000\nvideo-v0/index.m3u8\n"
            )
            assertThrows(IllegalArgumentException::class.java) {
                HlsPackageValidator.validate(root)
            }

            master.writeText(
                """
                #EXTM3U
                #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="other",NAME="English"
                #EXT-X-STREAM-INF:BANDWIDTH=1000000,AUDIO="audio"
                video-v0/index.m3u8
                """.trimIndent()
            )
            assertThrows(IllegalArgumentException::class.java) {
                HlsPackageValidator.validate(root)
            }
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun packageValidatorUsesDefaultSequenceAndRejectsGapsAndDiscontinuities() {
        val root = java.nio.file.Files.createTempDirectory("rain-hls-sequence-validation").toFile()
        try {
            val videoDirectory = java.io.File(root, "video-v0")
            assertTrue(videoDirectory.mkdirs())
            java.io.File(videoDirectory, "segment-000000.ts").writeBytes(byteArrayOf(1, 2, 3))
            val media = java.io.File(videoDirectory, "index.m3u8")
            java.io.File(root, "master.m3u8").writeText(
                "#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=1000000\nvideo-v0/index.m3u8\n"
            )
            val valid = "#EXTM3U\n#EXT-X-TARGETDURATION:4\n#EXT-X-MEDIA-SEQUENCE:0\n" +
                "#EXTINF:4,\nsegment-000000.ts\n#EXT-X-ENDLIST\n"
            media.writeText(valid)
            HlsPackageValidator.validate(root)

            media.writeText(valid.replace("#EXT-X-MEDIA-SEQUENCE:0\n", ""))
            HlsPackageValidator.validate(root)

            media.writeText(valid.replace("#EXT-X-MEDIA-SEQUENCE:0\n", "#EXT-X-MEDIA-SEQUENCE:-1\n"))
            assertThrows(IllegalArgumentException::class.java) {
                HlsPackageValidator.validate(root)
            }

            media.writeText(valid.replace("#EXTINF:4,\n", "#EXTINF:4,\n#EXT-X-GAP\n"))
            assertThrows(IllegalArgumentException::class.java) {
                HlsPackageValidator.validate(root)
            }

            media.writeText(valid.replace("#EXTINF:4,\n", "#EXTINF:4,\n#EXT-X-DISCONTINUITY\n"))
            assertThrows(IllegalArgumentException::class.java) {
                HlsPackageValidator.validate(root)
            }

            media.writeText(valid.replace("#EXTINF:4,\n", "#EXTINF:4,\n#EXT-X-BYTERANGE:100@0\n"))
            assertThrows(IllegalArgumentException::class.java) {
                HlsPackageValidator.validate(root)
            }
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun persistsSelectionAfterLiveCaptureIntentWithoutOverwritingCaptureState() {
        val root = java.nio.file.Files.createTempDirectory("rain-hls-live-selection").toFile()
        try {
            val downloader = HlsPackageDownloader(root)
            downloader.markLiveCaptureIntent("live-record")
            val selection = HlsStreamSelection(
                "0123456789abcdef0123456789abcdef",
                "abcdef0123456789abcdef0123456789"
            )

            downloader.persistSelection("live-record", selection)

            assertEquals(selection, downloader.loadPersistedSelection("live-record"))
            val captureState = java.util.Properties()
            root.resolve("rain-hls-live-record/capture.properties").inputStream().use(captureState::load)
            assertEquals("live", captureState.getProperty("mode"))
        } finally {
            root.deleteRecursively()
        }
    }
}
