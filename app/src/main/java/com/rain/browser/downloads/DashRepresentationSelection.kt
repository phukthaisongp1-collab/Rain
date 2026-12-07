package com.rain.browser.downloads

data class DashRepresentationSelection(
    val videoRepresentationId: String,
    val audioRepresentationId: String
) {
    init {
        require(videoRepresentationId.isNotBlank() && videoRepresentationId.length <= MAX_ID_LENGTH)
        require(audioRepresentationId.isNotBlank() && audioRepresentationId.length <= MAX_ID_LENGTH)
    }

    fun resolve(manifest: DashManifest): Pair<DashRepresentation, DashRepresentation> {
        val video = manifest.videoRepresentations.singleOrNull { it.id == videoRepresentationId }
            ?: throw IllegalArgumentException("Selected DASH video Representation is no longer available.")
        val audio = manifest.audioRepresentations.singleOrNull { it.id == audioRepresentationId }
            ?: throw IllegalArgumentException("Selected DASH audio Representation is no longer available.")
        require(video.contentType == "video" && audio.contentType == "audio")
        return video to audio
    }

    fun encode(): String = listOf(videoRepresentationId, audioRepresentationId)
        .joinToString("\n") { android.util.Base64.encodeToString(
            it.toByteArray(Charsets.UTF_8),
            android.util.Base64.NO_WRAP or android.util.Base64.URL_SAFE
        ) }

    companion object {
        private const val MAX_ID_LENGTH = 256

        fun decode(value: String): DashRepresentationSelection {
            require(value.length <= MAX_ENCODED_LENGTH)
            val fields = value.split('\n')
            require(fields.size == 2)
            val decoded = fields.map {
                String(android.util.Base64.decode(
                    it,
                    android.util.Base64.NO_WRAP or android.util.Base64.URL_SAFE
                ), Charsets.UTF_8)
            }
            return DashRepresentationSelection(decoded[0], decoded[1])
        }

        const val MAX_ENCODED_LENGTH = 2048
    }
}
