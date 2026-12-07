package com.rain.browser.downloads

import com.rain.browser.data.VideoRecord
import com.rain.browser.data.VideoRepository
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale

internal class DashDownloadEngine(
    private val repository: VideoRepository,
    private val managedDirectory: File,
    private val parser: DashManifestParser = DashManifestParser(),
    private val downloader: DashSegmentDownloader = DashSegmentDownloader(),
    private val packageValidator: DashPackageValidator = DashPackageValidator()
) {
    data class Progress(
        val bytesDownloaded: Long,
        val totalSegments: Long,
        val completedSegments: Long
    )

    data class Result(val record: VideoRecord, val directory: File, val bytes: Long)

    fun execute(
        recordId: String,
        sourceUrl: String,
        userAgent: String,
        selection: DashRepresentationSelection,
        requestContext: AuthorizedMediaRequestContext?,
        cancellation: MediaRequestCancellation,
        onProgress: (Progress) -> Unit = {}
    ): Result {
        val record = repository.get(recordId)
            ?: throw IllegalArgumentException("DASH library record does not exist.")
        require(record.authorizationConfirmed && record.mimeType == com.rain.browser.data.DASH_MEDIA_MIME_TYPE)
        require(record.url == repository.redactedSourceReference(sourceUrl))
        require(managedDirectory.exists() || managedDirectory.mkdirs())
        require(managedDirectory.isDirectory)
        val finalDirectory = File(managedDirectory, "rain-dash-" + recordId)
        val stagingDirectory = File(managedDirectory, "rain-dash-" + recordId + ".staging")
        require(ManagedVideoPathPolicy.isManagedFile(managedDirectory, finalDirectory) &&
            ManagedVideoPathPolicy.isManagedFile(managedDirectory, stagingDirectory))
        repository.startDashTransfer(recordId, finalDirectory)
            ?: throw IllegalStateException("DASH record could not enter the shared queue.")
        require(stagingDirectory.exists() || stagingDirectory.mkdirs())
        require(stagingDirectory.isDirectory && ManagedVideoPathPolicy.isManagedFile(managedDirectory, stagingDirectory))

        try {
            val manifestResponse = downloader.fetchManifest(sourceUrl, userAgent, requestContext, cancellation)
            val manifest = parser.parse(manifestResponse.bytes, manifestResponse.finalUrl)
            val (video, audio) = selection.resolve(manifest)
            require(video.mimeType.equals("video/mp4", true) && audio.mimeType.equals("audio/mp4", true))
            val totalSegments = video.segments.size.toLong() + audio.segments.size + 2L
            val progressFile = File(stagingDirectory, PROGRESS_FILE)
            val completed = readVerifiedProgress(stagingDirectory, progressFile)
            var completedCount = completed.size.toLong()
            var downloadedBytes = completed.values.sumOf { it.bytes }
            onProgress(Progress(downloadedBytes, totalSegments, completedCount))

            val packageFiles = mutableListOf<JSONObject>()
            val videoFiles = downloadRepresentation(
                video, "video", stagingDirectory, completed, progressFile,
                manifestResponse.finalUrl, userAgent, requestContext, cancellation
            ) { bytes ->
                downloadedBytes = completed.values.sumOf { it.bytes }
                completedCount = completed.size.toLong()
                onProgress(Progress(downloadedBytes, totalSegments, completedCount))
            }
            val audioFiles = downloadRepresentation(
                audio, "audio", stagingDirectory, completed, progressFile,
                manifestResponse.finalUrl, userAgent, requestContext, cancellation
            ) {
                downloadedBytes = completed.values.sumOf { it.bytes }
                completedCount = completed.size.toLong()
                onProgress(Progress(downloadedBytes, totalSegments, completedCount))
            }

            cancellation.throwIfCancelled()
            val localManifest = buildLocalManifest(manifest, video, audio, videoFiles, audioFiles)
            writeSynced(File(stagingDirectory, DashPackageValidator.MANIFEST_FILE), localManifest.toByteArray(Charsets.UTF_8))
            val fileEntries = JSONArray()
            val includedFiles = (videoFiles + audioFiles + File(stagingDirectory, DashPackageValidator.MANIFEST_FILE))
            includedFiles.forEach { file ->
                require(ManagedVideoPathPolicy.isManagedFile(stagingDirectory, file) && file.isFile && file.length() > 0L)
                fileEntries.put(JSONObject().apply {
                    put("path", stagingDirectory.toPath().relativize(file.toPath()).toString().replace(File.separatorChar, '/'))
                    put("bytes", file.length())
                    put("sha256", sha256(file))
                })
            }
            val packageMetadata = JSONObject().apply {
                put("schemaVersion", DashPackageValidator.PACKAGE_SCHEMA_VERSION)
                put("recordId", recordId)
                put("videoRepresentationId", video.id)
                put("audioRepresentationId", audio.id)
                put("videoCodec", video.codecs)
                put("audioCodec", audio.codecs)
                put("videoMimeType", video.mimeType)
                put("audioMimeType", audio.mimeType)
                put("manifest", DashPackageValidator.MANIFEST_FILE)
                put("files", fileEntries)
                put("totalBytes", includedFiles.sumOf { it.length() })
                put("createdAt", System.currentTimeMillis())
            }
            writeSynced(
                File(stagingDirectory, DashPackageValidator.PACKAGE_METADATA_FILE),
                packageMetadata.toString().toByteArray(Charsets.UTF_8)
            )
            if (progressFile.exists()) require(progressFile.delete()) { "Unable to remove DASH resume metadata." }
            packageValidator.validate(stagingDirectory)
            cancellation.throwIfCancelled()
            if (finalDirectory.exists()) {
                require(ManagedVideoPathPolicy.isManagedFile(managedDirectory, finalDirectory) &&
                    finalDirectory.deleteRecursively()) { "Unable to replace the previous DASH package." }
            }
            require(stagingDirectory.renameTo(finalDirectory)) { "Unable to promote the verified DASH package." }
            val pending = repository.markDashPackagePendingPlaybackValidation(recordId, finalDirectory)
                ?: throw IllegalStateException("DASH package could not enter Player validation.")
            onProgress(Progress(pending.sizeBytes, totalSegments, totalSegments))
            return Result(pending, finalDirectory, pending.sizeBytes)
        } catch (error: Exception) {
            when (error) {
                is AuthorizationRequiredException -> repository.markNeedsAuthorization(recordId)
                is SourceExpiredException -> repository.markSourceExpired(recordId)
                is InterruptedException, is java.io.InterruptedIOException -> repository.markQueuePaused(recordId)
                is RetryableDirectTransferException -> repository.markFailed(recordId, "Temporary DASH network failure.")
                else -> repository.markFailed(recordId, sanitizeError(error))
            }
            throw error
        }
    }

    private fun downloadRepresentation(
        representation: DashRepresentation,
        folder: String,
        stagingRoot: File,
        completed: MutableMap<String, CompletedFile>,
        progressFile: File,
        manifestUrl: String,
        userAgent: String,
        requestContext: AuthorizedMediaRequestContext?,
        cancellation: MediaRequestCancellation,
        onSegment: (Long) -> Unit
    ): List<File> {
        val directory = File(stagingRoot, folder)
        require(directory.exists() || directory.mkdirs())
        require(ManagedVideoPathPolicy.isManagedFile(stagingRoot, directory))
        val output = mutableListOf<File>()
        val items = listOf(
            DashSegment(representation.initializationUrl, representation.initializationRange, 0L, 0L, 0L)
        ) + representation.segments
        items.forEachIndexed { index, segment ->
            cancellation.throwIfCancelled()
            val name = if (index == 0) "init.mp4" else "segment-" + index.toString().padStart(6, '0') + ".m4s"
            val destination = File(directory, name)
            val relative = folder + "/" + name
            val existing = completed[relative]
            val validExisting = existing != null && destination.isFile &&
                destination.length() == existing.bytes && sha256(destination).equals(existing.sha256, true)
            if (!validExisting) {
                completed.remove(relative)
                if (destination.exists()) require(destination.delete())
                val downloaded = downloader.download(
                    segment = segment,
                    destination = destination,
                    managedRoot = stagingRoot,
                    manifestUrl = manifestUrl,
                    userAgent = userAgent,
                    requestContext = requestContext,
                    cancellation = cancellation
                )
                completed[relative] = CompletedFile(downloaded.bytes, downloaded.sha256)
                writeProgress(progressFile, completed)
            }
            output += destination
            onSegment(completed.values.sumOf { it.bytes })
        }
        return output
    }

    private data class CompletedFile(val bytes: Long, val sha256: String)

    private fun readVerifiedProgress(root: File, progressFile: File): MutableMap<String, CompletedFile> {
        if (!progressFile.isFile || !ManagedVideoPathPolicy.isManagedFile(root, progressFile)) return mutableMapOf()
        val parsed = runCatching { JSONObject(progressFile.readText(Charsets.UTF_8)) }.getOrNull()
            ?: return mutableMapOf()
        val entries = parsed.optJSONArray("files") ?: return mutableMapOf()
        val verified = mutableMapOf<String, CompletedFile>()
        repeat(entries.length()) { index ->
            val item = entries.optJSONObject(index) ?: return@repeat
            val path = item.optString("path")
            val bytes = item.optLong("bytes", -1L)
            val hash = item.optString("sha256")
            if (!isSafeRelativePath(path) || bytes <= 0L || !hash.matches(SHA256_PATTERN)) return@repeat
            val file = File(root, path).canonicalFile
            if (ManagedVideoPathPolicy.isManagedFile(root, file) && file.isFile &&
                file.length() == bytes && runCatching { sha256(file).equals(hash, true) }.getOrDefault(false)
            ) verified[path] = CompletedFile(bytes, hash)
        }
        return verified
    }

    private fun writeProgress(file: File, completed: Map<String, CompletedFile>) {
        val entries = JSONArray()
        completed.toSortedMap().forEach { (path, value) ->
            entries.put(JSONObject().apply {
                put("path", path)
                put("bytes", value.bytes)
                put("sha256", value.sha256)
            })
        }
        writeSynced(file, JSONObject().put("files", entries).toString().toByteArray(Charsets.UTF_8))
    }

    internal fun buildLocalManifest(
        manifest: DashManifest,
        video: DashRepresentation,
        audio: DashRepresentation,
        videoFiles: List<File>,
        audioFiles: List<File>
    ): String {
        fun escape(value: String) = value.replace("&", "&amp;").replace("\"", "&quot;")
            .replace("<", "&lt;").replace(">", "&gt;")
        fun adaptation(item: DashRepresentation, files: List<File>, content: String): String {
            require(files.size == item.segments.size + 1) {
                "DASH local package segment count does not match the selected Representation."
            }
            val init = content + "/" + files.first().name
            val dimensions = if (content == "video") {
                " width=\"" + item.width + "\" height=\"" + item.height + "\""
            } else {
                ""
            }
            val timeline = item.segments.joinToString("") { segment ->
                "<S t=\"" + segment.time + "\" d=\"" + segment.duration + "\"/>"
            }
            val segments = files.drop(1).map { file ->
                "<SegmentURL media=\"" + content + "/" + escape(file.name) + "\"/>"
            }.joinToString("")
            return "<AdaptationSet contentType=\"" + content + "\" mimeType=\"" + escape(item.mimeType) +
                "\" lang=\"" + escape(item.language) + "\"><Representation id=\"" + escape(item.id) +
                "\" bandwidth=\"" + item.bandwidth + "\"" + dimensions + " codecs=\"" + escape(item.codecs) +
                "\" mimeType=\"" + escape(item.mimeType) + "\"><SegmentList timescale=\"" + item.timescale +
                "\"><Initialization sourceURL=\"" + init + "\"/><SegmentTimeline>" + timeline +
                "</SegmentTimeline>" + segments +
                "</SegmentList></Representation></AdaptationSet>"
        }
        val durationSeconds = manifest.durationMs / 1000L
        val durationRemainder = manifest.durationMs % 1000L
        val duration = "PT" + durationSeconds + "." + durationRemainder.toString().padStart(3, '0') + "S"
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>" +
            "<MPD xmlns=\"urn:mpeg:dash:schema:mpd:2011\" type=\"static\" mediaPresentationDuration=\"" +
            duration + "\" minBufferTime=\"PT1S\"><Period duration=\"" + duration + "\">" +
            adaptation(video, videoFiles, "video") + adaptation(audio, audioFiles, "audio") +
            "</Period></MPD>"
    }

    private fun writeSynced(file: File, bytes: ByteArray) {
        require(file.parentFile?.exists() == true || file.parentFile?.mkdirs() == true)
        FileOutputStream(file).use { output ->
            output.write(bytes)
            output.fd.sync()
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count > 0) digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun isSafeRelativePath(value: String) =
        value.isNotBlank() && value.length <= 512 && !value.startsWith("/") &&
            !value.contains('\\') && !value.contains("..") && !value.contains("://")

    private fun sanitizeError(error: Throwable): String = when (error) {
        is AuthorizationRequiredException -> "DASH authorization is required."
        is SourceExpiredException -> "DASH source expired."
        is RetryableDirectTransferException -> "Temporary DASH network failure."
        else -> error.message.orEmpty().take(256).replace(Regex("https?://\\S+"), "[source]")
            .ifBlank { "DASH transfer failed." }
    }

    private companion object {
        const val PROGRESS_FILE = ".progress.json"
        val SHA256_PATTERN = Regex("[a-fA-F0-9]{64}")
    }
}
