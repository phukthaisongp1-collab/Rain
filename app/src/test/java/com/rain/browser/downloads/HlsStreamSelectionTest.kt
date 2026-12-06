package com.rain.browser.downloads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class HlsStreamSelectionTest {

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
}
