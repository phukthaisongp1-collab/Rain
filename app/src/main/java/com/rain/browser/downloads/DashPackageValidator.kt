package com.rain.browser.downloads

import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

class DashPackageValidator(
    private val maxFiles: Int = MAX_FILES,
    private val maxTotalBytes: Long = MAX_TOTAL_BYTES
) {
    data class ValidatedPackage(
        val directory: File,
        val manifest: File,
        val totalBytes: Long,
        val files: List<File>,
        val packageMetadata: JSONObject
    )

    fun validate(directory: File): ValidatedPackage {
        require(directory.isDirectory) { "DASH package directory is missing." }
        val root = directory.canonicalFile
        val metadataFile = File(root, PACKAGE_METADATA_FILE)
        val manifest = File(root, MANIFEST_FILE)
        require(isContained(root, metadataFile) && metadataFile.isFile) {
            "DASH package metadata is missing."
        }
        require(isContained(root, manifest) && manifest.isFile) { "DASH local manifest is missing." }
        val metadata = JSONObject(metadataFile.readText(Charsets.UTF_8))
        require(metadata.optInt("schemaVersion", -1) == PACKAGE_SCHEMA_VERSION)
        require(metadata.optString("manifest") == MANIFEST_FILE)
        require(metadata.optString("recordId").isNotBlank())
        val entries = metadata.optJSONArray("files") ?: throw IllegalArgumentException("DASH package file list is missing.")
        require(entries.length() in 1..maxFiles)
        val seen = linkedSetOf<String>()
        val validated = mutableListOf<File>()
        var totalBytes = 0L
        repeat(entries.length()) { index ->
            val item = entries.getJSONObject(index)
            val relative = item.optString("path")
            val expectedBytes = item.optLong("bytes", -1L)
            val expectedHash = item.optString("sha256")
            require(isSafeRelativePath(relative) && seen.add(relative)) {
                "DASH package contains an unsafe or duplicate path."
            }
            require(expectedBytes > 0L && expectedHash.matches(SHA256_PATTERN)) {
                "DASH package file metadata is invalid."
            }
            val file = File(root, relative).canonicalFile
            require(isContained(root, file) && file.isFile && file.length() == expectedBytes) {
                "DASH package file is missing or has an unexpected size."
            }
            totalBytes = Math.addExact(totalBytes, file.length())
            require(totalBytes <= maxTotalBytes) { "DASH package exceeds the size limit." }
            val actualHash = sha256(file)
            require(actualHash.equals(expectedHash, true)) { "DASH package file checksum does not match." }
            validated += file
        }
        require(seen.contains(MANIFEST_FILE)) { "DASH package manifest is not listed in metadata." }
        require(metadata.optLong("totalBytes", -1L) == totalBytes) {
            "DASH package total size does not match its file list."
        }
        val manifestText = manifest.readText(Charsets.UTF_8)
        require(manifestText.isNotBlank() && manifestText.length <= MAX_MANIFEST_TEXT)
        require(!REMOTE_URL_PATTERN.containsMatchIn(manifestText) &&
            !SECRET_QUERY_PATTERN.containsMatchIn(manifestText)) {
            "DASH local manifest contains a remote URL or query string."
        }
        validateLocalReferences(manifestText, root)
        val actualFiles = root.walkTopDown().filter { it.isFile && it.name != PACKAGE_METADATA_FILE }.toList()
        require(actualFiles.size == validated.size && actualFiles.all { candidate ->
            validated.any { it.canonicalFile == candidate.canonicalFile }
        }) { "DASH package contains unexpected files." }
        return ValidatedPackage(root, manifest, totalBytes, validated, metadata)
    }

    private fun validateLocalReferences(manifestText: String, root: File) {
        val attributePattern = Regex("""(?:sourceURL|initialization|media|href|src)\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        attributePattern.findAll(manifestText).forEach { match ->
            val reference = match.groupValues[1]
            require(isSafeRelativePath(reference)) { "DASH local manifest contains an unsafe reference." }
            val resolved = File(root, reference).canonicalFile
            require(isContained(root, resolved)) { "DASH local manifest escapes the package directory." }
        }
        require(!manifestText.contains("BaseURL", ignoreCase = true) ||
            !Regex("""<BaseURL[^>]*>\s*(?:[a-z][a-z0-9+.-]*:|/)""", RegexOption.IGNORE_CASE).containsMatchIn(manifestText)) {
            "DASH local BaseURL must be relative."
        }
    }

    private fun isSafeRelativePath(path: String): Boolean {
        if (path.isBlank() || path.length > MAX_PATH_LENGTH || path.startsWith("/") ||
            path.startsWith("\\") || path.contains('\\') || path.contains('\u0000')
        ) return false
        val segments = path.split('/')
        return segments.all { it.isNotBlank() && it != "." && it != ".." } &&
            !path.contains("://") && !path.contains('?') && !path.contains('#')
    }

    private fun isContained(root: File, candidate: File): Boolean {
        val rootPath = root.canonicalPath.trimEnd(File.separatorChar) + File.separator
        return candidate.canonicalPath.startsWith(rootPath)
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

    companion object {
        const val PACKAGE_METADATA_FILE = "package.json"
        const val MANIFEST_FILE = "manifest.mpd"
        const val PACKAGE_SCHEMA_VERSION = 1
        const val MAX_FILES = 20_002
        const val MAX_TOTAL_BYTES = 4L * 1024L * 1024L * 1024L
        const val MAX_MANIFEST_TEXT = 2 * 1024 * 1024
        const val MAX_PATH_LENGTH = 512
        private val SHA256_PATTERN = Regex("[a-fA-F0-9]{64}")
        private val REMOTE_URL_PATTERN = Regex("""https?://""", RegexOption.IGNORE_CASE)
        private val SECRET_QUERY_PATTERN = Regex("""(?:\?|&)[^"'\s=]+=""")
    }
}
