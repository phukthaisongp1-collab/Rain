package com.rain.browser.downloads

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.URI
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.util.LinkedHashMap
import java.util.Locale
import java.util.Properties
import java.util.concurrent.CancellationException

internal data class RecoveredHlsLiveSegment(
    val sequence: Long,
    val durationSeconds: Double,
    val fileName: String,
    val mapFileName: String?
)

internal fun validateHlsLiveInitializationState(
    initialized: String?,
    hasPartialInitialization: Boolean
) {
    require(initialized == null || initialized == "true") {
        "HLS Live capture initialization state is corrupt."
    }
    require(initialized == "true" || !hasPartialInitialization) {
        "HLS Live capture was interrupted during baseline initialization."
    }
}

internal fun recoverHlsLiveSegments(
    localDirectory: File,
    packageRoot: File,
    playlistContent: String
): List<RecoveredHlsLiveSegment> {
    require(localDirectory.isDirectory &&
        ManagedVideoPathPolicy.isManagedFile(packageRoot, localDirectory)
    ) { "HLS Live recovery directory is missing or unsafe." }
    val lines = playlistContent.lineSequence().map(String::trim).filter { it.isNotEmpty() }.toList()
    val endListIndex = lines.indexOfFirst { it.equals("#EXT-X-ENDLIST", true) }
    require(endListIndex < 0 || endListIndex == lines.lastIndex) {
        "HLS Live recovery playlist has entries after ENDLIST."
    }
    require(lines.firstOrNull() == "#EXTM3U") {
        "HLS Live recovery playlist has an invalid header."
    }

    var expectedSequence: Long? = null
    var pendingDuration: Double? = null
    var mapFileName: String? = null
    val recovered = mutableListOf<RecoveredHlsLiveSegment>()
    val segmentNamePattern = Regex("""segment-([0-9]+)\.([A-Za-z0-9]{1,8})""")
    val mapPattern = Regex("""URI="([^"]+)"""")

    lines.drop(1).forEach { line ->
        when {
            line.startsWith("#EXT-X-MEDIA-SEQUENCE:", true) -> {
                require(expectedSequence == null && recovered.isEmpty()) {
                    "HLS Live recovery playlist has a misplaced media sequence."
                }
                val sequence = line.substringAfter(':').toLongOrNull()
                require(sequence != null && sequence >= 0L) {
                    "HLS Live recovery playlist has an invalid media sequence."
                }
                expectedSequence = sequence
            }
            line.startsWith("#EXT-X-MAP:", true) -> {
                val reference = mapPattern.find(line)?.groupValues?.get(1)
                require(!reference.isNullOrBlank() && !reference.contains('?') &&
                    !reference.contains('#') && !reference.contains('\\') &&
                    !reference.startsWith("/") && !reference.startsWith("http", true)
                ) { "HLS Live recovery playlist has an unsafe initialization map." }
                val mapFile = File(localDirectory, reference).canonicalFile
                require(ManagedVideoPathPolicy.isManagedFile(packageRoot, mapFile) &&
                    mapFile.isFile && mapFile.length() > 0L
                ) { "HLS Live recovery initialization map is missing." }
                mapFileName = reference
            }
            line.startsWith("#EXTINF:", true) -> {
                require(pendingDuration == null) {
                    "HLS Live recovery playlist has overlapping segment durations."
                }
                val duration = line.substringAfter(':').substringBefore(',').toDoubleOrNull()
                require(duration != null && duration > 0.0 && duration.isFinite()) {
                    "HLS Live recovery playlist has an invalid segment duration."
                }
                pendingDuration = duration
            }
            line.equals("#EXT-X-ENDLIST", true) -> Unit
            line.startsWith("#") -> Unit
            else -> {
                val duration = pendingDuration
                    ?: throw IllegalArgumentException("HLS Live recovery segment has no EXTINF.")
                val expected = expectedSequence
                    ?: throw IllegalArgumentException("HLS Live recovery playlist has no media sequence.")
                val match = segmentNamePattern.matchEntire(line)
                    ?: throw IllegalArgumentException("HLS Live recovery segment filename is invalid.")
                val savedSequence = match.groupValues[1].toLongOrNull()
                    ?: throw IllegalArgumentException("HLS Live recovery segment sequence is invalid.")
                require(savedSequence == expected) {
                    "HLS Live recovery playlist has a missing or out-of-order segment."
                }
                val segmentFile = File(localDirectory, line).canonicalFile
                require(ManagedVideoPathPolicy.isManagedFile(packageRoot, segmentFile) &&
                    segmentFile.isFile && segmentFile.length() > 0L
                ) { "HLS Live recovery segment file is missing or unsafe." }
                recovered += RecoveredHlsLiveSegment(savedSequence, duration, line, mapFileName)
                expectedSequence = Math.addExact(expected, 1L)
                pendingDuration = null
            }
        }
    }
    require(pendingDuration == null && recovered.isNotEmpty()) {
        "HLS Live recovery playlist is incomplete or empty."
    }
    return recovered
}

/**
 * Builds self-contained, RAIN-managed HLS packages. Network requests always use
 * HlsPlaylistFetcher/HlsHttpClient. Optional request headers are resolved per target
 * from an ephemeral AuthorizedMediaRequestContext and are never persisted.
 */
class HlsPackageDownloader(private val managedDirectory: File) {
    data class Progress(
        val bytesDownloaded: Long,
        val completedSegments: Int,
        val totalSegments: Int,
        val live: Boolean
    )

    data class Result(
        val directory: File,
        val masterPlaylist: File,
        val sizeBytes: Long,
        val durationMs: Long,
        val checksumSha256: String,
        val completedSegments: Int,
        val totalSegments: Int
    )

    private data class Stream(
        val key: String,
        val name: String,
        val type: String,
        val sourceUrl: String,
        val bandwidth: Long = 0L,
        val averageBandwidth: Long? = null,
        val width: Int? = null,
        val height: Int? = null,
        val codecs: String = "",
        val audioGroup: String? = null,
        val subtitleGroup: String? = null,
        val renditionGroupId: String? = null,
        val language: String? = null,
        val isDefault: Boolean = false,
        val autoselect: Boolean = false,
        val forced: Boolean = false,
        val characteristics: String? = null,
        val channels: String? = null
    )

    private data class LocalSegment(
        val sequence: Long,
        val durationSeconds: Double,
        val fileName: String,
        val mapFileName: String?
    )

    fun downloadVod(
        recordId: String,
        sourceUrl: String,
        cancellation: HlsDownloadCancellation,
        selection: HlsStreamSelection? = null,
        requestHeadersFor: (String) -> Map<String, String> = { emptyMap() },
        onProgress: (Progress) -> Unit = {}
    ): Result {
        val (directory, streams, master) = prepare(
            recordId, sourceUrl, cancellation, preserveExisting = true,
            selection = selection, requestHeadersFor = requestHeadersFor
        )
        markVodCaptureIntent(recordId)
        require(master == null || master.variants.isNotEmpty()) { "HLS master playlist has no supported variants." }
        var bytes = 0L
        var completed = 0
        var total = 0
        streams.forEach { stream ->
            cancellation.throwIfCancelled()
            val fetched = retryHlsNetworkOperation(cancellation) {
                HlsPlaylistFetcher.fetch(stream.sourceUrl, requestHeadersFor = requestHeadersFor)
            }
            val parsed = HlsPlaylistParser.parse(fetched.finalUrl, fetched.content)
            require(parsed is HlsParsedPlaylist.Media && parsed.endList) {
                "HLS VOD rendition must be a finite media playlist."
            }
            total = Math.addExact(total, parsed.segments.size)
            val syntheticId = syntheticId(recordId, stream.key)
            val result = HlsSegmentDownloader(managedDirectory).download(
                syntheticId, parsed, cancellation, requestHeadersFor
            ) { progress ->
                onProgress(Progress(safeAdd(bytes, progress.bytesDownloaded), completed + progress.completedSegments, total, false))
            }
            val local = writeMediaPlaylist(directory, stream.key, parsed, result)
            bytes = safeAdd(bytes, result.bytesDownloaded)
            completed += parsed.segments.size
            check(local.isFile) { "Unable to create local HLS rendition playlist." }
            onProgress(Progress(bytes, completed, total, false))
        }
        cancellation.throwIfCancelled()
        writeMasterPlaylist(directory, streams, master)
        val validation = HlsPackageValidator.validate(directory)
        streams.forEach { HlsSegmentDownloader(managedDirectory).deleteTemporaryFiles(syntheticId(recordId, it.key)) }
        return Result(directory, validation.masterPlaylist, validation.sizeBytes,
            validation.durationMs, validation.checksumSha256, completed, total)
    }

    fun hasPersistedLiveCapture(recordId: String): Boolean {
        require(recordId.matches(RECORD_ID_PATTERN)) { "Invalid HLS video record ID." }
        val directory = File(managedDirectory, "rain-hls-$recordId").canonicalFile
        if (!directory.exists()) return false
        require(directory.isDirectory && ManagedVideoPathPolicy.isManagedFile(managedDirectory, directory)) {
            "Existing HLS capture directory is unsafe."
        }
        val stateFile = File(directory, "capture.properties")
        val temporaryFile = File(directory, "capture.properties.part")
        val committedMode = readCaptureMode(directory, stateFile)
        val temporaryMode = readCaptureMode(directory, temporaryFile)
        require(committedMode == null || temporaryMode == null || committedMode == temporaryMode) {
            "HLS capture mode metadata conflicts; RAIN will not guess the task type."
        }
        // Before explicit mode markers existed, capture.properties was only
        // written by Live capture. Preserve that identity during upgrades.
        if (stateFile.exists() && committedMode == null) return true
        if (committedMode == "live" || temporaryMode == "live") return true
        if (committedMode == "vod" || temporaryMode == "vod") return false
        // A pre-mode capture.properties file is a legacy Live capture marker.
        // An interrupted temporary state is treated conservatively as Live.
        return stateFile.exists() || temporaryFile.exists()
    }

    /**
     * Persist only opaque manifest entry IDs. Source URLs and authorization data
     * are deliberately excluded so a process restart can revalidate the choice.
     */
    fun persistSelection(recordId: String, selection: HlsStreamSelection) {
        require(recordId.matches(RECORD_ID_PATTERN)) { "Invalid HLS video record ID." }
        require(selection.variantId.matches(Regex("[0-9a-f]{32}"))) {
            "HLS video variant selection is invalid."
        }
        require(selection.audioRenditionId == null ||
            selection.audioRenditionId.matches(Regex("[0-9a-f]{32}"))) {
            "HLS audio rendition selection is invalid."
        }
        require(selection.subtitleRenditionId == null ||
            selection.subtitleRenditionId.matches(Regex("[0-9a-f]{32}"))) {
            "HLS subtitle rendition selection is invalid."
        }
        require(managedDirectory.isDirectory || managedDirectory.mkdirs()) {
            "RAIN video storage is not writable."
        }
        val directory = File(managedDirectory, "rain-hls-$recordId")
        ensurePackageDirectory(managedDirectory, directory)
        val destination = File(directory, "selection.properties")
        require(ManagedVideoPathPolicy.isManagedFile(directory, destination)) {
            "HLS selection metadata path is unsafe."
        }
        if (destination.exists()) {
            val existing = loadPersistedSelection(recordId)
            require(existing == selection) {
                "The selected HLS streams differ from the existing package. RAIN will not mix tracks."
            }
        } else {
            val preexistingAssets = directory.listFiles().orEmpty().filter {
                it.name != "capture.properties"
            }
            require(preexistingAssets.isEmpty()) {
                "An existing HLS package has no trusted stream selection; reset the task before retrying."
            }
        }
        val temporary = File(directory, "selection.properties.part")
        val properties = Properties().apply {
            setProperty("schemaVersion", "1")
            setProperty("variantId", selection.variantId)
            selection.audioRenditionId?.let { setProperty("audioRenditionId", it) }
            selection.subtitleRenditionId?.let { setProperty("subtitleRenditionId", it) }
        }
        FileOutputStream(temporary, false).use { output ->
            properties.store(output, "RAIN HLS selection IDs; no source URLs or credentials")
            output.fd.sync()
        }
        check(temporary.renameTo(destination)) { "Unable to persist HLS stream selection." }
    }

    fun loadPersistedSelection(recordId: String): HlsStreamSelection? {
        require(recordId.matches(RECORD_ID_PATTERN)) { "Invalid HLS video record ID." }
        val directory = File(managedDirectory, "rain-hls-$recordId").canonicalFile
        if (!directory.exists()) return null
        require(directory.isDirectory && ManagedVideoPathPolicy.isManagedFile(managedDirectory, directory)) {
            "Existing HLS selection directory is unsafe."
        }
        val destination = File(directory, "selection.properties")
        val temporary = File(directory, "selection.properties.part")
        require(!temporary.exists()) {
            "HLS stream selection was interrupted while being saved; select the streams again."
        }
        if (!destination.exists()) return null
        require(destination.isFile && ManagedVideoPathPolicy.isManagedFile(directory, destination)) {
            "HLS stream selection metadata is missing or unsafe."
        }
        val properties = Properties()
        FileInputStream(destination).use(properties::load)
        require(properties.getProperty("schemaVersion") == "1") {
            "HLS stream selection metadata version is unsupported."
        }
        val variantId = properties.getProperty("variantId").orEmpty()
        val audioId = properties.getProperty("audioRenditionId")
        val subtitleId = properties.getProperty("subtitleRenditionId")
        require(variantId.matches(Regex("[0-9a-f]{32}")) &&
            (audioId == null || audioId.matches(Regex("[0-9a-f]{32}"))) &&
            (subtitleId == null || subtitleId.matches(Regex("[0-9a-f]{32}")))) {
            "HLS stream selection metadata is corrupt."
        }
        return HlsStreamSelection(variantId, audioId, subtitleId)
    }

    fun markLiveCaptureIntent(recordId: String) {
        markCaptureIntent(recordId, "live")
    }

    fun markVodCaptureIntent(recordId: String) {
        markCaptureIntent(recordId, "vod")
    }

    private fun markCaptureIntent(recordId: String, expectedMode: String) {
        require(recordId.matches(RECORD_ID_PATTERN)) { "Invalid HLS video record ID." }
        require(managedDirectory.isDirectory || managedDirectory.mkdirs()) {
            "RAIN video storage is not writable."
        }
        val directory = File(managedDirectory, "rain-hls-$recordId")
        ensurePackageDirectory(managedDirectory, directory)
        val stateFile = File(directory, "capture.properties")
        val temporaryFile = File(directory, "capture.properties.part")
        val committedMode = readCaptureMode(directory, stateFile)
        val temporaryMode = readCaptureMode(directory, temporaryFile)
        require(!(stateFile.exists() && committedMode == null && expectedMode == "vod")) {
            "Legacy HLS capture state is treated as Live; RAIN will not reclassify it as VOD."
        }
        val hasLegacyLiveState =
            (stateFile.exists() && committedMode == null) ||
                (temporaryFile.exists() && temporaryMode == null)
        require(!hasLegacyLiveState || expectedMode == "live") {
            "Legacy HLS capture state is treated as Live; RAIN will not reclassify it as VOD."
        }
        require(committedMode == null || committedMode == expectedMode) {
            "HLS package capture mode changed; RAIN will not switch an existing task."
        }
        require(temporaryMode == null || temporaryMode == expectedMode) {
            "HLS package temporary capture mode conflicts; RAIN will not switch an existing task."
        }
        require(committedMode == null || temporaryMode == null || committedMode == temporaryMode) {
            "HLS package capture mode metadata conflicts; RAIN will not guess the task type."
        }
        val state = Properties()
        if (stateFile.exists()) FileInputStream(stateFile).use(state::load)
        state.setProperty("mode", expectedMode)
        saveCaptureState(directory, stateFile, state)
    }

    private fun readCaptureMode(directory: File, file: File): String? {
        if (!file.exists()) return null
        require(file.isFile && ManagedVideoPathPolicy.isManagedFile(directory, file)) {
            "HLS capture mode metadata is missing or outside the managed package."
        }
        val state = Properties()
        FileInputStream(file).use(state::load)
        val mode = state.getProperty("mode")
        require(mode == null || mode == "live" || mode == "vod") {
            "HLS capture mode metadata is corrupt."
        }
        return mode
    }

    fun captureLive(
        recordId: String,
        sourceUrl: String,
        cancellation: HlsDownloadCancellation,
        selection: HlsStreamSelection? = null,
        requestHeadersFor: (String) -> Map<String, String> = { emptyMap() },
        onProgress: (Progress) -> Unit = {}
    ): Result {
        markLiveCaptureIntent(recordId)
        val (directory, streams, master) = prepare(
            recordId, sourceUrl, cancellation, preserveExisting = true,
            selection = selection, requestHeadersFor = requestHeadersFor
        )
        val captured = streams.associate { it.key to LinkedHashMap<Long, LocalSegment>() }.toMutableMap()
        val ended = mutableSetOf<String>()
        val captureStateFile = File(directory, "capture.properties")
        val captureState = Properties()
        if (captureStateFile.exists()) {
            require(ManagedVideoPathPolicy.isManagedFile(directory, captureStateFile)) {
                "HLS live capture state is outside the managed package."
            }
            FileInputStream(captureStateFile).use(captureState::load)
        }
        require(captureState.getProperty("mode") == "live") {
            "HLS Live capture mode is missing or invalid."
        }
        val initializationState = captureState.getProperty("initialized")
        val hasPartialInitialization = streams.any { stream ->
            captureState.containsKey("source.${stream.key}") ||
                captureState.containsKey("baseline.${stream.key}") ||
                File(directory, "${stream.key}/index.m3u8").exists()
        }
        validateHlsLiveInitializationState(initializationState, hasPartialInitialization)
        if (initializationState != "true") {
            streams.forEach { stream ->
                cancellation.throwIfCancelled()
                val fetched = retryHlsNetworkOperation(cancellation) {
                    HlsPlaylistFetcher.fetch(stream.sourceUrl, requestHeadersFor = requestHeadersFor)
                }
                val parsed = HlsPlaylistParser.parse(fetched.finalUrl, fetched.content, allowLive = true)
                require(parsed is HlsParsedPlaylist.Media) {
                    "Nested HLS master playlists are not supported."
                }
                captureState.setProperty(
                    "source.${stream.key}",
                    sha256(stream.sourceUrl.toByteArray(Charsets.UTF_8))
                )
                captureState.setProperty(
                    "baseline.${stream.key}",
                    parsed.segments.maxOf { it.sequence }.toString()
                )
            }
            captureState.setProperty("initialized", "true")
            saveCaptureState(directory, captureStateFile, captureState)
        }
        streams.forEach { stream ->
            val sourceStateKey = "source.${stream.key}"
            val sourceFingerprint = sha256(stream.sourceUrl.toByteArray(Charsets.UTF_8))
            val savedSourceFingerprint = captureState.getProperty(sourceStateKey)
            val existingPlaylist = File(directory, "${stream.key}/index.m3u8")
            require(savedSourceFingerprint == sourceFingerprint) {
                "HLS Live source rendition changed; RAIN will not mix segments from different sources."
            }
            val savedBaselineValue = captureState.getProperty("baseline.${stream.key}")
            require(savedBaselineValue?.toLongOrNull()?.let { it >= 0L } == true) {
                "HLS Live rendition baseline is missing or corrupt."
            }
            if (existingPlaylist.exists()) {
                require(existingPlaylist.isFile &&
                    ManagedVideoPathPolicy.isManagedFile(directory, existingPlaylist)
                ) { "HLS Live recovery playlist is missing or unsafe." }
                val recovered = recoverHlsLiveSegments(
                    existingPlaylist.parentFile!!,
                    directory,
                    existingPlaylist.readText()
                )
                recovered.forEach { segment ->
                    captured.getValue(stream.key)[segment.sequence] = LocalSegment(
                        segment.sequence,
                        segment.durationSeconds,
                        segment.fileName,
                        segment.mapFileName
                    )
                }
            }
        }
        var completed = captured.values.sumOf { it.size }
        var totalObserved = completed
        var totalBytes = directory.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        var pollMillis = 2_000L

        while (true) {
            cancellation.throwIfCancelled()
            var activeStreams = 0
            streams.forEach { stream ->
                if (stream.key in ended) return@forEach
                activeStreams++
                val fetched = retryHlsNetworkOperation(cancellation) { HlsPlaylistFetcher.fetch(stream.sourceUrl) }
                val parsed = HlsPlaylistParser.parse(fetched.finalUrl, fetched.content, allowLive = true)
                require(parsed is HlsParsedPlaylist.Media) { "Nested HLS master playlists are not supported." }
                pollMillis = (parsed.targetDurationSeconds * 500.0).toLong().coerceIn(1_000L, 10_000L)
                val known = captured.getValue(stream.key)
                val existingPlaylist = File(directory, "${stream.key}/index.m3u8")
                val savedBaseline = captureState.getProperty("baseline.${stream.key}")?.toLongOrNull()
                    ?: throw IllegalArgumentException("HLS Live rendition baseline is missing or corrupt.")
                require(savedBaseline >= 0L) {
                    "HLS Live capture baseline is invalid."
                }
                val baseline = savedBaseline
                val lastCapturedSequence = known.keys.maxOrNull() ?: baseline
                require(parsed.segments.maxOf { it.sequence } >= lastCapturedSequence) {
                    "HLS Live media sequence regressed; RAIN will not mix restarted stream segments."
                }
                val newSegments = parsed.segments.filter {
                    it.sequence > lastCapturedSequence && it.sequence !in known
                }
                if (newSegments.isNotEmpty()) {
                    val nextExpectedSequence = Math.addExact(lastCapturedSequence, 1L)
                    require(newSegments.first().sequence <= nextExpectedSequence) {
                        "HLS Live playlist window skipped uncaptured media; RAIN will not finalize an incomplete capture."
                    }
                }
                totalObserved = safeIntAdd(totalObserved, newSegments.size)
                if (newSegments.isNotEmpty()) {
                    val finiteBatch = parsed.copy(
                        mediaSequence = newSegments.first().sequence,
                        segments = newSegments,
                        endList = true
                    )
                    val syntheticId = syntheticId(recordId, stream.key)
                    val result = HlsSegmentDownloader(managedDirectory).download(
                        syntheticId, finiteBatch, cancellation, requestHeadersFor
                    ) { progress ->
                        onProgress(Progress(safeAdd(totalBytes, progress.bytesDownloaded),
                            completed + progress.completedSegments, totalObserved, true))
                    }
                    val localDir = File(directory, stream.key)
                    ensurePackageDirectory(directory, localDir)
                    val mapNames = copyMaps(localDir, finiteBatch, result)
                    result.segmentFiles.forEachIndexed { index, file ->
                        cancellation.throwIfCancelled()
                        val segment = newSegments[index]
                        val extension = safeExtension(segment.url)
                        val name = "segment-${segment.sequence}.$extension"
                        copyManaged(file, File(localDir, name), directory)
                        known[segment.sequence] = LocalSegment(
                            segment.sequence, segment.durationSeconds, name,
                            segment.initializationMap?.let { mapNames[resourceKey(it.url, it.key)] }
                        )
                    }
                    totalBytes = safeAdd(totalBytes, result.bytesDownloaded)
                    completed = safeIntAdd(completed, newSegments.size)
                    HlsSegmentDownloader(managedDirectory).deleteTemporaryFiles(syntheticId)
                    writeLocalMediaPlaylist(localDir, known.values.toList(), parsed.targetDurationSeconds, false)
                    onProgress(Progress(totalBytes, completed, totalObserved, true))
                }
                if (parsed.endList) ended += stream.key
            }
            if (ended.size == streams.size || cancellation.isStopRequested()) break
            if (activeStreams == 0) break
            sleepCancellable(pollMillis, cancellation)
        }

        cancellation.throwIfCancelled()
        require(captured.values.any { it.isNotEmpty() }) {
            "ไม่พบ HLS segment ที่เก็บได้หลังจากเริ่มจับ Live"
        }
        streams.forEach { stream ->
            val segments = captured.getValue(stream.key).values.toList()
            require(segments.isNotEmpty()) { "HLS rendition ไม่มี segment ที่เก็บได้" }
            val target = segments.maxOf { it.durationSeconds }.coerceAtLeast(1.0)
            writeLocalMediaPlaylist(File(directory, stream.key), segments, target, true)
        }
        writeMasterPlaylist(directory, streams, master)
        val validation = HlsPackageValidator.validate(directory)
        return Result(directory, validation.masterPlaylist, validation.sizeBytes,
            validation.durationMs, validation.checksumSha256, completed, totalObserved)
    }

    private fun prepare(
        recordId: String,
        sourceUrl: String,
        cancellation: HlsDownloadCancellation,
        preserveExisting: Boolean = false,
        selection: HlsStreamSelection? = null,
        requestHeadersFor: (String) -> Map<String, String> = { emptyMap() }
    ): Triple<File, List<Stream>, HlsParsedPlaylist.Master?> {
        require(recordId.matches(RECORD_ID_PATTERN)) { "Invalid HLS video record ID." }
        require(managedDirectory.isDirectory || managedDirectory.mkdirs()) {
            "RAIN video storage is not writable."
        }
        require(ManagedVideoPathPolicy.isManagedFile(managedDirectory, managedDirectory.resolve("probe"))) {
            "RAIN package root is outside managed storage."
        }
        cancellation.throwIfCancelled()
        val fetched = retryHlsNetworkOperation(cancellation) {
            HlsPlaylistFetcher.fetch(sourceUrl, requestHeadersFor = requestHeadersFor)
        }
        val parsed = HlsPlaylistParser.parse(fetched.finalUrl, fetched.content, allowLive = true)
        val master = parsed as? HlsParsedPlaylist.Master
        val selectedMaster = if (master == null) {
            require(selection == null) { "A stream selection cannot be applied to a media playlist." }
            null
        } else {
            val requested = selection
                ?: throw IllegalArgumentException("Select a video quality and supported tracks before downloading.")
            val resolved = resolveHlsStreamSelection(master, requested)
            val selectedRenditions = listOfNotNull(resolved.audio, resolved.subtitles)
            HlsParsedPlaylist.Master(
                variants = listOf(
                    resolved.variant.copy(
                        subtitleGroup = resolved.subtitles?.let { resolved.variant.subtitleGroup }
                    )
                ),
                renditions = selectedRenditions
            )
        }
        val streams = if (master == null) {
            require(parsed is HlsParsedPlaylist.Media) { "Unsupported HLS playlist." }
            listOf(Stream("video-v0", "Video", "VIDEO", fetched.finalUrl))
        } else {
            val selected = selectedMaster!!
            val variant = selected.variants.single()
            val result = mutableListOf(
                Stream(
                    key = "video-v0", name = variant.label, type = "VIDEO",
                    sourceUrl = variant.url, bandwidth = variant.bandwidth,
                    averageBandwidth = variant.averageBandwidth, width = variant.width,
                    height = variant.height, codecs = variant.codecs,
                    audioGroup = variant.audioGroup, subtitleGroup = variant.subtitleGroup
                )
            )
            selected.renditions.forEach { rendition ->
                val renditionUrl = rendition.url ?: return@forEach
                result += Stream(
                    key = if (rendition.type == "AUDIO") "audio-a0" else "subtitle-s0",
                    name = rendition.name, type = rendition.type, sourceUrl = renditionUrl,
                    renditionGroupId = rendition.groupId,
                    language = rendition.language, isDefault = rendition.isDefault,
                    autoselect = rendition.autoselect, forced = rendition.forced,
                    characteristics = rendition.characteristics, channels = rendition.channels
                )
            }
            result
        }
        require(streams.isNotEmpty()) { "HLS playlist has no downloadable media streams." }
        val directory = File(managedDirectory, "rain-hls-$recordId")
        if (directory.exists()) {
            require(directory.isDirectory && ManagedVideoPathPolicy.isManagedFile(managedDirectory, directory)) {
                "Existing HLS package path is unsafe."
            }
            if (!preserveExisting) {
                require(directory.deleteRecursively()) { "Unable to replace incomplete HLS package." }
            }
        }
        ensurePackageDirectory(managedDirectory, directory)
        if (selection != null) persistSelection(recordId, selection)
        if (preserveExisting) {
            directory.walkTopDown().filter {
                it.isFile && (it.name.endsWith(".part", true) || it.name.endsWith(".tmp", true))
            }.forEach { temporary ->
                require(ManagedVideoPathPolicy.isManagedFile(directory, temporary) && temporary.delete()) {
                    "Unable to remove an interrupted HLS package temporary file."
                }
            }
        }
        return Triple(directory, streams, selectedMaster)
    }

    private fun writeMediaPlaylist(
        packageDirectory: File,
        streamKey: String,
        playlist: HlsParsedPlaylist.Media,
        download: HlsSegmentDownloader.DownloadResult
    ): File {
        val directory = File(packageDirectory, streamKey)
        ensurePackageDirectory(packageDirectory, directory)
        val mapNames = copyMaps(directory, playlist, download)
        val segments = playlist.segments.mapIndexed { index, segment ->
            val name = "segment-%06d.%s".format(Locale.ROOT, index, safeExtension(segment.url))
            copyManaged(download.segmentFiles[index], File(directory, name), packageDirectory)
            LocalSegment(
                segment.sequence, segment.durationSeconds, name,
                segment.initializationMap?.let { mapNames[resourceKey(it.url, it.key)] }
            )
        }
        writeLocalMediaPlaylist(directory, segments, playlist.targetDurationSeconds, true)
        return File(directory, "index.m3u8")
    }

    private fun copyMaps(
        destination: File,
        playlist: HlsParsedPlaylist.Media,
        download: HlsSegmentDownloader.DownloadResult
    ): Map<String, String> {
        val maps = playlist.segments.mapNotNull { it.initializationMap }
            .distinctBy { resourceKey(it.url, it.key) }
        require(maps.size == download.initializationMapFiles.size) {
            "HLS initialization map package is incomplete."
        }
        return maps.mapIndexed { index, map ->
            val name = "init-map-${resourceKey(map.url, map.key).take(20)}.bin"
            copyManaged(download.initializationMapFiles[index], File(destination, name), destination.parentFile!!)
            resourceKey(map.url, map.key) to name
        }.toMap()
    }

    private fun writeLocalMediaPlaylist(
        directory: File,
        segments: List<LocalSegment>,
        targetDuration: Double,
        endList: Boolean
    ) {
        require(segments.isNotEmpty()) { "Cannot finalize an empty HLS rendition." }
        val output = buildString {
            appendLine("#EXTM3U")
            appendLine("#EXT-X-VERSION:7")
            appendLine("#EXT-X-TARGETDURATION:${kotlin.math.ceil(maxOf(targetDuration, segments.maxOf { it.durationSeconds })).toInt()}")
            appendLine("#EXT-X-MEDIA-SEQUENCE:${segments.first().sequence}")
            appendLine("#EXT-X-PLAYLIST-TYPE:VOD")
            var previousMap: String? = null
            segments.forEach { segment ->
                if (segment.mapFileName != previousMap && segment.mapFileName != null) {
                    appendLine("#EXT-X-MAP:URI=\"${segment.mapFileName}\"")
                }
                previousMap = segment.mapFileName
                appendLine("#EXTINF:${"%.3f".format(Locale.ROOT, segment.durationSeconds)},")
                appendLine(segment.fileName)
            }
            if (endList) appendLine("#EXT-X-ENDLIST")
        }
        atomicWrite(File(directory, "index.m3u8"), output, directory.parentFile ?: directory)
    }

    private fun writeMasterPlaylist(
        directory: File,
        streams: List<Stream>,
        master: HlsParsedPlaylist.Master?
    ) {
        if (master == null) {
            val root = File(directory, "master.m3u8")
            atomicWrite(
                root,
                "#EXTM3U\n#EXT-X-VERSION:7\n#EXT-X-STREAM-INF:BANDWIDTH=1\nvideo-v0/index.m3u8\n",
                directory
            )
            return
        }
        val output = buildString {
            appendLine("#EXTM3U")
            appendLine("#EXT-X-VERSION:7")
            master.renditions.forEachIndexed { index, rendition ->
                val stream = streams.firstOrNull {
                    it.type == rendition.type &&
                        it.renditionGroupId == rendition.groupId &&
                        it.sourceUrl == rendition.url
                }
                val uri = stream?.let { "${it.key}/index.m3u8" }
                append("#EXT-X-MEDIA:TYPE=${rendition.type},GROUP-ID=\"${escapeAttribute(rendition.groupId)}\",")
                append("NAME=\"${escapeAttribute(rendition.name)}\"")
                rendition.language?.let { append(",LANGUAGE=\"${escapeAttribute(it)}\"") }
                if (rendition.isDefault) append(",DEFAULT=YES")
                if (rendition.autoselect) append(",AUTOSELECT=YES")
                if (rendition.forced) append(",FORCED=YES")
                rendition.characteristics?.let { append(",CHARACTERISTICS=\"${escapeAttribute(it)}\"") }
                rendition.channels?.let { append(",CHANNELS=\"${escapeAttribute(it)}\"") }
                if (uri != null) append(",URI=\"$uri\"")
                appendLine()
            }
            streams.filter { it.type == "VIDEO" }.forEach { stream ->
                append("#EXT-X-STREAM-INF:BANDWIDTH=${stream.bandwidth}")
                stream.averageBandwidth?.let { append(",AVERAGE-BANDWIDTH=$it") }
                if (stream.width != null && stream.height != null) {
                    append(",RESOLUTION=${stream.width}x${stream.height}")
                }
                if (stream.codecs.isNotBlank()) append(",CODECS=\"${escapeAttribute(stream.codecs)}\"")
                stream.audioGroup?.let { append(",AUDIO=\"${escapeAttribute(it)}\"") }
                stream.subtitleGroup?.let { append(",SUBTITLES=\"${escapeAttribute(it)}\"") }
                appendLine()
                appendLine("${stream.key}/index.m3u8")
            }
        }
        atomicWrite(File(directory, "master.m3u8"), output, directory)
    }

    private fun saveCaptureState(directory: File, file: File, properties: Properties) {
        require(ManagedVideoPathPolicy.isManagedFile(directory, file)) {
            "HLS live capture state path is unsafe."
        }
        val temporary = File(directory, "capture.properties.part")
        FileOutputStream(temporary, false).use { output ->
            properties.store(output, "RAIN HLS Live sequence baseline; no source URLs or credentials")
            output.fd.sync()
        }
        // Same-directory rename replaces the previous file atomically on Android/Linux.
        check(temporary.renameTo(file)) { "Unable to persist HLS Live capture state." }
    }

    private fun ensurePackageDirectory(root: File, directory: File) {
        require(directory == root || ManagedVideoPathPolicy.isManagedFile(root, directory)) {
            "HLS package directory escaped managed storage."
        }
        require(directory.isDirectory || directory.mkdirs()) {
            "Unable to create HLS package directory."
        }
    }

    private fun copyManaged(source: File, destination: File, packageRoot: File) {
        require(source.isFile && source.length() > 0L &&
            ManagedVideoPathPolicy.isManagedFile(managedDirectory, source)
        ) { "HLS source chunk is missing or outside managed storage." }
        require(ManagedVideoPathPolicy.isManagedFile(packageRoot, destination)) {
            "HLS package asset path is unsafe."
        }
        destination.parentFile?.let { ensurePackageDirectory(packageRoot, it) }
        val temporary = File(destination.parentFile, destination.name + ".part")
        require(ManagedVideoPathPolicy.isManagedFile(packageRoot, temporary)) {
            "HLS package temporary asset path is unsafe."
        }
        try {
            FileInputStream(source).use { input ->
                FileOutputStream(temporary, false).use { output ->
                    input.copyTo(output)
                    output.fd.sync()
                }
            }
            require(temporary.isFile && temporary.length() == source.length()) {
                "HLS package asset copy is incomplete."
            }
            // Same-directory rename preserves any previously committed asset until the copy is complete.
            check(temporary.renameTo(destination)) {
                "Unable to atomically finalize HLS package asset."
            }
            require(destination.isFile && destination.length() == source.length()) {
                "HLS package asset copy is incomplete."
            }
        } catch (error: Exception) {
            runCatching { temporary.delete() }
            throw error
        }
    }

    private fun atomicWrite(destination: File, content: String, root: File) {
        require(ManagedVideoPathPolicy.isManagedFile(root, destination)) { "Unsafe HLS playlist path." }
        val temporary = File(destination.parentFile, destination.name + ".part")
        FileOutputStream(temporary, false).use { output ->
            output.write(content.toByteArray(Charsets.UTF_8))
            output.fd.sync()
        }
        // Keep the old playlist until the complete temporary file is atomically renamed over it.
        check(temporary.renameTo(destination)) { "Unable to finalize HLS playlist." }
    }

    private fun sleepCancellable(durationMs: Long, cancellation: HlsDownloadCancellation) {
        var remaining = durationMs
        while (remaining > 0L) {
            cancellation.throwIfCancelled()
            if (cancellation.isStopRequested()) return
            val slice = minOf(remaining, 500L)
            try {
                Thread.sleep(slice)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                throw CancellationException("HLS Live capture interrupted.")
            }
            remaining -= slice
        }
    }

    private fun syntheticId(recordId: String, streamKey: String): String =
        (recordId + "_" + streamKey).take(79)

    private fun resourceKey(url: String, key: HlsEncryptionKey?): String {
        val keyText = key?.let { "${it.method}|${it.url.orEmpty()}|${it.iv?.joinToString("") { b -> "%02x".format(b) }.orEmpty()}" } ?: "none"
        return sha256("$url|$keyText".toByteArray(Charsets.UTF_8))
    }

    companion object {
        private val RECORD_ID_PATTERN = Regex("[A-Za-z0-9_-]{1,80}")
        private val MAP_URI_PATTERN = Regex("""URI="([^"]+)"""")

        fun deleteManagedPackageArtifacts(managedDirectory: File, recordId: String): Boolean {
            if (!recordId.matches(Regex("[A-Za-z0-9_-]{1,80}"))) return false
            val candidates = managedDirectory.listFiles()?.filter {
                it.name == "rain-hls-$recordId" ||
                    it.name == "rain-video-$recordId.mp4" ||
                    it.name == "hls-$recordId" ||
                    it.name.startsWith("hls-${recordId}_")
            }.orEmpty()
            return candidates.all { candidate ->
                if (!ManagedVideoPathPolicy.isManagedFile(managedDirectory, candidate)) {
                    false
                } else {
                    val safeTree = candidate.walkTopDown().all {
                        ManagedVideoPathPolicy.isManagedFile(managedDirectory, it)
                    }
                    safeTree && candidate.deleteRecursively()
                }
            }
        }
    }

    private fun safeExtension(url: String): String {
        val extension = runCatching { URI(url).path.substringAfterLast('.', "") }.getOrDefault("")
        return extension.takeIf { it.matches(Regex("[A-Za-z0-9]{1,8}")) }?.lowercase(Locale.ROOT) ?: "bin"
    }

    private fun escapeAttribute(value: String): String = value.replace("\\", "").replace("\"", "'").take(256)
    private fun safeAdd(left: Long, right: Long): Long = Math.addExact(left, right)
    private fun safeIntAdd(left: Int, right: Int): Int = Math.addExact(left, right)

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

}

object HlsPackageValidator {
    data class Validation(
        val masterPlaylist: File,
        val sizeBytes: Long,
        val durationMs: Long,
        val checksumSha256: String
    )

    fun validate(directory: File): Validation {
        require(directory.isDirectory) { "HLS package directory is missing." }
        val root = directory.canonicalFile
        val master = File(root, "master.m3u8")
        require(master.isFile && ManagedVideoPathPolicy.isManagedFile(root, master)) {
            "HLS package master playlist is missing or unsafe."
        }
        val files = root.walkTopDown().filter { it.isFile }.toList()
        require(files.isNotEmpty() && files.size <= MAX_PACKAGE_FILES) {
            "HLS package file count is invalid."
        }
        val selectionState = File(root, "selection.properties").canonicalFile
        if (selectionState.exists()) {
            require(selectionState.isFile && ManagedVideoPathPolicy.isManagedFile(root, selectionState)) {
                "HLS stream selection metadata is missing or unsafe."
            }
            val selection = Properties()
            FileInputStream(selectionState).use(selection::load)
            val keys = selection.stringPropertyNames()
            require(
                keys.all { it in setOf("schemaVersion", "variantId", "audioRenditionId", "subtitleRenditionId") } &&
                    selection.getProperty("schemaVersion") == "1" &&
                    selection.getProperty("variantId").orEmpty().matches(Regex("[0-9a-f]{32}")) &&
                    (selection.getProperty("audioRenditionId") == null ||
                        selection.getProperty("audioRenditionId").matches(Regex("[0-9a-f]{32}"))) &&
                    (selection.getProperty("subtitleRenditionId") == null ||
                        selection.getProperty("subtitleRenditionId").matches(Regex("[0-9a-f]{32}")))
            ) { "HLS stream selection metadata is corrupt or contains unsupported fields." }
        }
        var totalBytes = 0L
        var durationMs = 0L
        val digest = MessageDigest.getInstance("SHA-256")
        val referencedFiles = mutableSetOf<File>()
        files.sortedBy { it.relativeTo(root).invariantSeparatorsPath }.forEach { file ->
            require(ManagedVideoPathPolicy.isManagedFile(root, file) && file.length() > 0L) {
                "HLS package contains a missing, empty, or unsafe file."
            }
            totalBytes = Math.addExact(totalBytes, file.length())
            val relative = file.relativeTo(root).invariantSeparatorsPath
            val relativeBytes = relative.toByteArray(Charsets.UTF_8)
            digest.update(ByteBuffer.allocate(java.lang.Long.BYTES).putLong(relativeBytes.size.toLong()).array())
            digest.update(relativeBytes)
            digest.update(ByteBuffer.allocate(java.lang.Long.BYTES).putLong(file.length()).array())
            FileInputStream(file).use { input ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    digest.update(buffer, 0, count)
                }
            }
            require(!file.name.endsWith(".part", true) && !file.name.endsWith(".tmp", true)) {
                "HLS package contains an unfinished temporary file."
            }
            if (file.extension.equals("m3u8", true)) {
                val text = file.readText()
                val lines = text.lineSequence().map(String::trim).filter { it.isNotEmpty() }.toList()
                require(lines.firstOrNull() == "#EXTM3U") {
                    "HLS package contains a malformed playlist header."
                }
                val references = mutableListOf<String>()
                lines.forEachIndexed { index, line ->
                    if (!line.startsWith("#")) references += line
                    URI_ATTRIBUTE.findAll(line).forEach { references += it.groupValues[1] }
                    if (line.startsWith("#EXTINF:", true)) {
                        require(lines.drop(index + 1).firstOrNull { !it.startsWith("#") } != null) {
                            "HLS media playlist has an EXTINF entry without a segment."
                        }
                    }
                    if (line.startsWith("#EXT-X-STREAM-INF:", true)) {
                        require(lines.drop(index + 1).firstOrNull { !it.startsWith("#") } != null) {
                            "HLS master playlist has a variant without a media playlist."
                        }
                    }
                }
                val hasMediaSegments = lines.any { it.startsWith("#EXTINF:", true) }
                val hasMasterVariants = lines.any { it.startsWith("#EXT-X-STREAM-INF:", true) }
                if (file.canonicalFile == master.canonicalFile) {
                    val mediaLines = lines.filter { it.startsWith("#EXT-X-MEDIA:", true) }
                    mediaLines.forEach { line ->
                        val type = MEDIA_TYPE_ATTRIBUTE.find(line)?.groupValues?.get(1)
                        require(type == "AUDIO" || type == "SUBTITLES") {
                            "HLS package master contains an unsupported rendition type."
                        }
                        require(!GROUP_ID_ATTRIBUTE.find(line)?.groupValues?.get(1).isNullOrBlank()) {
                            "HLS package master rendition has no group ID."
                        }
                        if (type == "SUBTITLES") {
                            require(!URI_ATTRIBUTE.find(line)?.groupValues?.get(1).isNullOrBlank()) {
                                "HLS package subtitle rendition has no local playlist URI."
                            }
                        }
                    }
                    val variantLines = lines.filter { it.startsWith("#EXT-X-STREAM-INF:", true) }
                    val audioLines = mediaLines.filter { MEDIA_TYPE_ATTRIBUTE.find(it)?.groupValues?.get(1) == "AUDIO" }
                    val subtitleLines = mediaLines.filter { MEDIA_TYPE_ATTRIBUTE.find(it)?.groupValues?.get(1) == "SUBTITLES" }
                    if (selectionState.exists()) {
                        require(variantLines.size == 1) {
                            "A selected HLS package must contain exactly one video variant."
                        }
                        val selectedVariant = variantLines.single()
                        val audioGroup = AUDIO_GROUP_ATTRIBUTE.find(selectedVariant)?.groupValues?.get(1)
                        val subtitleGroup = SUBTITLE_GROUP_ATTRIBUTE.find(selectedVariant)?.groupValues?.get(1)
                        val selectedAudio = audioLines.filter {
                            GROUP_ID_ATTRIBUTE.find(it)?.groupValues?.get(1) == audioGroup
                        }
                        val selectedSubtitles = subtitleLines.filter {
                            GROUP_ID_ATTRIBUTE.find(it)?.groupValues?.get(1) == subtitleGroup
                        }
                        require((audioGroup == null && audioLines.isEmpty()) ||
                            (audioGroup != null && selectedAudio.size == 1 && audioLines.size == 1)) {
                            "HLS selected package must contain only its selected AUDIO rendition."
                        }
                        require((subtitleGroup == null && subtitleLines.isEmpty()) ||
                            (subtitleGroup != null && selectedSubtitles.size == 1 && subtitleLines.size == 1)) {
                            "HLS selected package must contain only its selected SUBTITLES rendition."
                        }
                    } else {
                        val audioGroups = audioLines.mapNotNull {
                            GROUP_ID_ATTRIBUTE.find(it)?.groupValues?.get(1)
                        }.toSet()
                        val subtitleGroups = subtitleLines.mapNotNull {
                            GROUP_ID_ATTRIBUTE.find(it)?.groupValues?.get(1)
                        }.toSet()
                        variantLines.forEach { line ->
                            val audioGroup = AUDIO_GROUP_ATTRIBUTE.find(line)?.groupValues?.get(1)
                            val subtitleGroup = SUBTITLE_GROUP_ATTRIBUTE.find(line)?.groupValues?.get(1)
                            require(audioGroup == null || audioGroup in audioGroups) {
                                "HLS package master references a missing AUDIO group."
                            }
                            require(subtitleGroup == null || subtitleGroup in subtitleGroups) {
                                "HLS package master references a missing SUBTITLES group."
                            }
                        }
                    }
                }
                require(hasMediaSegments || hasMasterVariants) {
                    "HLS package playlist contains no playable media entries."
                }
                if (file.canonicalFile == master.canonicalFile) {
                    require(hasMasterVariants && !hasMediaSegments) {
                        "HLS package master playlist must contain variants, not media segments."
                    }
                } else {
                    require(hasMediaSegments && !hasMasterVariants) {
                        "HLS package rendition must be a media playlist, not a nested master."
                    }
                    require(lines.lastOrNull()?.equals("#EXT-X-ENDLIST", true) == true) {
                        "HLS package media playlist is unfinished or has trailing entries."
                    }
                    val sequenceLines = lines.filter { it.startsWith("#EXT-X-MEDIA-SEQUENCE:", true) }
                    require(sequenceLines.size <= 1) {
                        "HLS package media playlist contains duplicate media sequences."
                    }
                    val mediaSequence = if (sequenceLines.isEmpty()) {
                        0L
                    } else {
                        sequenceLines.single().substringAfter(':').toLongOrNull()
                    }
                    require(mediaSequence != null && mediaSequence >= 0L) {
                        "HLS package media sequence is invalid."
                    }
                    val targetDurationLines = lines.filter { it.startsWith("#EXT-X-TARGETDURATION:", true) }
                    require(targetDurationLines.size == 1) {
                        "HLS package media playlist must contain exactly one target duration."
                    }
                    val targetDuration = targetDurationLines.single().substringAfter(':').toDoubleOrNull()
                    require(targetDuration != null && targetDuration > 0.0 && targetDuration.isFinite()) {
                        "HLS package target duration is invalid."
                    }
                    var awaitingSegmentUri = false
                    var segmentCount = 0L
                    lines.drop(1).forEach { line ->
                        when {
                            line.startsWith("#EXT-X-BYTERANGE", true) ->
                                throw IllegalArgumentException("HLS package contains an unsupported byte-range segment.")
                            line.startsWith("#EXT-X-DISCONTINUITY", true) ->
                                throw IllegalArgumentException("HLS package contains an unsupported discontinuity.")
                            line.startsWith("#EXT-X-GAP", true) ->
                                throw IllegalArgumentException("HLS package contains a segment gap.")
                            line.startsWith("#EXT-X-KEY:", true) ||
                                line.startsWith("#EXT-X-SESSION-KEY:", true) ->
                                throw IllegalArgumentException("HLS package must not retain encryption or DRM key tags.")
                            line.startsWith("#EXT-X-MAP:", true) -> {
                                require(!URI_ATTRIBUTE.find(line)?.groupValues?.get(1).isNullOrBlank()) {
                                    "HLS package initialization map has no local URI."
                                }
                                require(!MAP_BYTERANGE_ATTRIBUTE.containsMatchIn(line)) {
                                    "HLS package initialization map byte ranges are unsupported."
                                }
                            }
                            line.startsWith("#EXTINF:", true) -> {
                                require(!awaitingSegmentUri) {
                                    "HLS package contains an EXTINF entry without a segment."
                                }
                                val duration = line.substringAfter(':').substringBefore(',').toDoubleOrNull()
                                require(duration != null && duration > 0.0 && duration.isFinite()) {
                                    "HLS package contains an invalid segment duration."
                                }
                                awaitingSegmentUri = true
                            }
                            line.startsWith("#") -> Unit
                            else -> {
                                require(awaitingSegmentUri) {
                                    "HLS package segment URI has no matching EXTINF."
                                }
                                segmentCount = Math.addExact(segmentCount, 1L)
                                awaitingSegmentUri = false
                            }
                        }
                    }
                    require(!awaitingSegmentUri && segmentCount > 0L) {
                        "HLS package media playlist has a missing or incomplete segment."
                    }
                    Math.addExact(mediaSequence, segmentCount - 1L)
                    durationMs = maxOf(durationMs, playlistDuration(text))
                }
                references.forEach { reference ->
                    require(!reference.contains('?') && !reference.contains('#') &&
                        !reference.contains('\\') && !reference.startsWith("/") &&
                        !reference.startsWith("http", true)
                    ) { "HLS package playlist contains a network or unsafe reference." }
                    val target = File(file.parentFile, reference).canonicalFile
                    require(ManagedVideoPathPolicy.isManagedFile(root, target) &&
                        target.isFile && target.length() > 0L
                    ) { "HLS package playlist references a missing asset." }
                    referencedFiles += target
                }
            }
        }
        val captureState = File(root, "capture.properties").canonicalFile
        files.forEach { file ->
            val canonical = file.canonicalFile
            require(canonical == master.canonicalFile ||
                canonical == captureState ||
                canonical == selectionState ||
                canonical in referencedFiles
            ) { "HLS package contains an unreferenced asset." }
        }
        require(totalBytes > 0L) { "HLS package is empty." }
        return Validation(master, totalBytes, durationMs, digest.digest().joinToString("") { "%02x".format(it) })
    }

    private fun playlistDuration(content: String): Long =
        content.lineSequence().filter { it.startsWith("#EXTINF:", true) }
            .sumOf { it.substringAfter(':').substringBefore(',').toDoubleOrNull()?.takeIf { n -> n.isFinite() && n > 0.0 } ?: 0.0 }
            .let { (it * 1_000.0).toLong() }

    private val URI_ATTRIBUTE = Regex("""URI="([^"]+)"""")
    private val MEDIA_TYPE_ATTRIBUTE = Regex("""TYPE=([^,]+)""")
    private val GROUP_ID_ATTRIBUTE = Regex("""GROUP-ID="([^"]+)"""")
    private val AUDIO_GROUP_ATTRIBUTE = Regex("""AUDIO="([^"]+)"""")
    private val SUBTITLE_GROUP_ATTRIBUTE = Regex("""SUBTITLES="([^"]+)"""")
    private val MAP_BYTERANGE_ATTRIBUTE = Regex("""BYTERANGE="([^"]+)"""")
    private const val MAX_PACKAGE_FILES = 100_000
}
