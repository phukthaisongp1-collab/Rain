package com.rain.browser.player

/** Safe read-only information sources used by later pipeline strategies. */
internal interface VideoDetectionSourceProvider {
    enum class Query {
        ACTIVE_VIDEO,
        SAME_ORIGIN_IFRAME,
        PLAYER_ADAPTER,
        BLOB_SOURCE
    }

    data class Observation(
        val sourceUrl: String,
        val elementSource: String,
        val mimeType: String? = null,
        val framework: String? = null,
        val sourceKind: String? = null,
        val elementId: String = "",
        val sourceRevision: String = ""
    )

    fun observedNetworkCandidates(session: VideoDetectionPipeline.Session): Set<String>

    fun query(
        session: VideoDetectionPipeline.Session,
        query: Query,
        callback: (Observation?) -> Unit
    ): VideoDetectionPipeline.Cancellation
}
