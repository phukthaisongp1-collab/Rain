package com.rain.browser.downloads

import java.nio.charset.StandardCharsets
import java.security.MessageDigest

/**
 * Stable, non-reversible identifiers for HLS manifest entries.
 * Raw source URLs are never written into selection metadata or UI state.
 */
internal object HlsManifestIdentity {
    fun fingerprint(vararg values: String?): String {
        val digest = MessageDigest.getInstance("SHA-256")
        values.forEach { value ->
            digest.update((value.orEmpty()).toByteArray(StandardCharsets.UTF_8))
            digest.update(0)
        }
        return digest.digest().take(16).joinToString("") { "%02x".format(it) }
    }
}

data class HlsStreamSelection(
    val variantId: String,
    val audioRenditionId: String? = null,
    val subtitleRenditionId: String? = null
)

data class HlsSelectedStreams(
    val variant: HlsVariant,
    val audio: HlsRendition?,
    val subtitles: HlsRendition?
)

internal fun resolveHlsStreamSelection(
    master: HlsParsedPlaylist.Master,
    selection: HlsStreamSelection
): HlsSelectedStreams {
    val variants = master.variants.filter { it.stableId == selection.variantId }
    require(variants.size == 1) {
        "Selected HLS video variant is missing or ambiguous. Please detect the source again."
    }
    val variant = variants.single()

    val audioCandidates = variant.audioGroup?.let { group ->
        master.renditions.filter { it.type == "AUDIO" && it.groupId == group }
    }.orEmpty()
    require(variant.audioGroup == null || audioCandidates.isNotEmpty()) {
        "The selected video variant references a missing or unsupported audio group."
    }
    val audio = when {
        variant.audioGroup == null -> {
            require(selection.audioRenditionId == null) {
                "Selected audio track does not belong to the chosen video variant."
            }
            null
        }
        selection.audioRenditionId != null -> audioCandidates.singleOrNull {
            it.stableId == selection.audioRenditionId
        } ?: throw IllegalArgumentException(
            "Selected audio rendition is missing or does not belong to the chosen video variant."
        )
        else -> {
            val defaults = audioCandidates.filter { it.isDefault }
            when {
                defaults.size == 1 -> defaults.single()
                audioCandidates.size == 1 -> audioCandidates.single()
                else -> throw IllegalArgumentException(
                    "The selected video variant has multiple audio tracks; an explicit audio selection is required."
                )
            }
        }
    }

    val subtitleCandidates = variant.subtitleGroup?.let { group ->
        master.renditions.filter { it.type == "SUBTITLES" && it.groupId == group }
    }.orEmpty()
    require(variant.subtitleGroup == null || subtitleCandidates.isNotEmpty()) {
        "The selected video variant references a missing or unsupported subtitle group."
    }
    val subtitles = if (selection.subtitleRenditionId == null) {
        null
    } else {
        subtitleCandidates.singleOrNull { it.stableId == selection.subtitleRenditionId }
            ?: throw IllegalArgumentException(
                "Selected subtitle rendition is missing or does not belong to the chosen video variant."
            )
    }

    return HlsSelectedStreams(variant, audio, subtitles)
}
