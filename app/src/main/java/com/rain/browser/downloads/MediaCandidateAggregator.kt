package com.rain.browser.downloads

import java.net.URI
import java.security.MessageDigest
import java.util.LinkedHashMap
import java.util.Locale

/** In-memory aggregation for independently detected media sources. */
internal class MediaCandidateAggregator(
    private val clock: () -> Long = System::currentTimeMillis
) {
    enum class MediaKind { DIRECT_VIDEO, DIRECT_AUDIO, HLS_MASTER, HLS_MEDIA, HLS_UNKNOWN, DASH_MANIFEST, UNSUPPORTED }
    enum class CapabilityStatus { AVAILABLE, UNSUPPORTED, EXPIRED, AUTHORIZATION_REQUIRED, PROTECTED, UNKNOWN }

    data class Observation(
        val url: String,
        val tabId: String,
        val pageUrl: String,
        val method: String,
        val mimeType: String? = null,
        val title: String? = null,
        val width: Int? = null,
        val height: Int? = null,
        val durationMs: Long? = null,
        val sizeEstimateBytes: Long? = null,
        val sourceKind: String? = null,
        val elementId: String? = null,
        val sourceRevision: String? = null,
        val protected: Boolean = false,
        val expiresAt: Long? = null
    )

    data class Candidate internal constructor(
        val id: String,
        val sourceFingerprint: String,
        val tabId: String,
        val pageUrl: String,
        val pageOrigin: String,
        val mediaKind: MediaKind,
        val mimeType: String?,
        val title: String,
        val width: Int?,
        val height: Int?,
        val durationMs: Long?,
        val sizeEstimateBytes: Long?,
        val observedAt: Long,
        val lastSeenAt: Long,
        val expiresAt: Long?,
        val capabilityStatus: CapabilityStatus,
        val safeSourceLabel: String,
        val detectionMethods: Set<String>,
        val elementId: String?,
        val sourceRevision: String?,
        internal val rawUrl: String
    )

    private val candidates = LinkedHashMap<String, Candidate>()

    @Synchronized
    fun upsert(observation: Observation): Candidate? {
        if (observation.tabId.isBlank() || observation.url.isBlank()) return null
        val uri = runCatching { URI(observation.url) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        if (scheme !in setOf("http", "https") || uri.host.isNullOrBlank() ||
            uri.rawUserInfo != null || uri.rawFragment != null
        ) return null

        candidates.entries.removeAll { entry ->
            entry.value.tabId == observation.tabId &&
                entry.value.pageUrl != observation.pageUrl
        }
        if (!observation.elementId.isNullOrBlank() && !observation.sourceRevision.isNullOrBlank()) {
            candidates.entries.removeAll { entry ->
                entry.value.tabId == observation.tabId &&
                    entry.value.elementId == observation.elementId &&
                    entry.value.sourceRevision != observation.sourceRevision
            }
        }

        val kind = classify(observation, uri)
        val fingerprint = sha256(
            listOf(observation.tabId, kind.name, observation.url).joinToString("\u0000")
        )
        val now = clock()
        val existing = candidates[fingerprint]
        val status = when {
            observation.protected -> CapabilityStatus.PROTECTED
            kind == MediaKind.UNSUPPORTED -> CapabilityStatus.UNSUPPORTED
            observation.expiresAt != null && observation.expiresAt <= now -> CapabilityStatus.EXPIRED
            else -> CapabilityStatus.AVAILABLE
        }
        val safeLabel = uri.host.lowercase(Locale.ROOT) + " · " +
            kind.name.lowercase(Locale.ROOT).replace('_', ' ')
        val candidate = Candidate(
            id = existing?.id ?: fingerprint.take(24),
            sourceFingerprint = fingerprint,
            tabId = observation.tabId,
            pageUrl = observation.pageUrl,
            pageOrigin = scheme + "://" + uri.host.lowercase(Locale.ROOT),
            mediaKind = kind,
            mimeType = observation.mimeType?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT),
            title = observation.title?.trim()?.take(160).orEmpty().ifBlank { safeLabel },
            width = observation.width?.takeIf { it > 0 } ?: existing?.width,
            height = observation.height?.takeIf { it > 0 } ?: existing?.height,
            durationMs = observation.durationMs?.takeIf { it > 0L } ?: existing?.durationMs,
            sizeEstimateBytes = observation.sizeEstimateBytes?.takeIf { it > 0L } ?: existing?.sizeEstimateBytes,
            observedAt = existing?.observedAt ?: now,
            lastSeenAt = now,
            expiresAt = observation.expiresAt ?: existing?.expiresAt,
            capabilityStatus = status,
            safeSourceLabel = safeLabel,
            detectionMethods = existing?.detectionMethods.orEmpty() + observation.method,
            elementId = observation.elementId?.takeIf { it.isNotBlank() } ?: existing?.elementId,
            sourceRevision = observation.sourceRevision?.takeIf { it.isNotBlank() } ?: existing?.sourceRevision,
            rawUrl = observation.url
        )
        candidates[fingerprint] = candidate
        return candidate
    }

    @Synchronized
    fun snapshot(tabId: String): List<Candidate> = candidates.values.filter { it.tabId == tabId }.toList()

    @Synchronized
    fun find(id: String): Candidate? = candidates.values.firstOrNull { it.id == id }

    @Synchronized
    fun removeTab(tabId: String) {
        candidates.entries.removeAll { it.value.tabId == tabId }
    }

    @Synchronized
    fun clear() {
        candidates.clear()
    }

    private fun classify(observation: Observation, uri: URI): MediaKind {
        val mime = observation.mimeType.orEmpty().substringBefore(';').trim().lowercase(Locale.ROOT)
        val path = uri.path.orEmpty().lowercase(Locale.ROOT)
        val sourceKind = observation.sourceKind.orEmpty().lowercase(Locale.ROOT)
        return when {
            observation.protected -> MediaKind.UNSUPPORTED
            path.endsWith(".mpd") || mime.contains("dash+xml") || mime.contains("mpeg-dash") -> MediaKind.DASH_MANIFEST
            path.endsWith(".m3u8") || mime.contains("mpegurl") || mime.contains("m3u") -> when {
                sourceKind.contains("master") -> MediaKind.HLS_MASTER
                sourceKind.contains("media") -> MediaKind.HLS_MEDIA
                else -> MediaKind.HLS_UNKNOWN
            }
            mime.startsWith("audio/") || path.endsWith(".mp3") || path.endsWith(".aac") ||
                path.endsWith(".m4a") || path.endsWith(".ogg") || path.endsWith(".opus") -> MediaKind.DIRECT_AUDIO
            mime == "video/mp4" || mime == "video/webm" ||
                path.endsWith(".mp4") || path.endsWith(".webm") -> MediaKind.DIRECT_VIDEO
            else -> MediaKind.UNSUPPORTED
        }
    }

    private fun sha256(value: String): String =
        MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
}
