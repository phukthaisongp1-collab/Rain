package com.rain.browser.downloads

import java.io.File

/**
 * Performs a bounded container preflight only.
 *
 * Media3 playback through the shared RAIN Player is the authoritative decoder
 * validation step before a downloaded file can become READY.
 */
object VideoMediaInspector {
    data class Metadata(
        val durationMs: Long,
        val container: VideoContainerValidator.Container
    )

    fun inspect(file: File): Metadata {
        require(file.isFile && file.length() > 0L) { "Video file is missing or empty." }
        val prefix = file.inputStream().use { it.readNBytes(CONTAINER_PREFIX_BYTES) }
        val container = VideoContainerValidator.detect(prefix)
        require(container != VideoContainerValidator.Container.UNKNOWN) {
            "Video container signature is not recognized."
        }
        return Metadata(durationMs = 0L, container = container)
    }

    private const val CONTAINER_PREFIX_BYTES = 376
}
