package com.rain.browser.downloads

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DashPackageValidatorTest {
    @Test
    fun validatesContainedPackageFilesAndChecksums() {
        val root = createPackage()
        try {
            val result = DashPackageValidator().validate(root)
            assertEquals(3, result.files.size)
            assertEquals(root.walkTopDown().filter { it.isFile && it.name != DashPackageValidator.PACKAGE_METADATA_FILE }.sumOf { it.length() }, result.totalBytes)
            assertEquals("record-1", result.packageMetadata.getString("recordId"))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun rejectsTamperedSegmentAndPathTraversal() {
        val root = createPackage()
        try {
            File(root, "video/segment-000001.m4s").writeBytes(byteArrayOf(9, 9, 9))
            assertThrows(IllegalArgumentException::class.java) {
                DashPackageValidator().validate(root)
            }
            writeMetadata(root, "../outside.bin")
            assertThrows(IllegalArgumentException::class.java) {
                DashPackageValidator().validate(root)
            }
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun rejectsRemoteUrlsAndQueryStringsInLocalManifest() {
        val root = createPackage()
        try {
            File(root, DashPackageValidator.MANIFEST_FILE).writeText(
                """<MPD><SegmentURL media="https://media.example/segment.m4s?token=secret"/></MPD>"""
            )
            writeMetadata(root, null)
            assertThrows(IllegalArgumentException::class.java) {
                DashPackageValidator().validate(root)
            }
        } finally {
            root.deleteRecursively()
        }
    }

    private fun createPackage(): File {
        val root = kotlin.io.path.createTempDirectory("rain-dash-package").toFile()
        File(root, "video").mkdirs()
        File(root, "video/init.mp4").writeBytes(byteArrayOf(1, 2, 3, 4))
        File(root, "video/segment-000001.m4s").writeBytes(byteArrayOf(5, 6, 7, 8))
        File(root, DashPackageValidator.MANIFEST_FILE).writeText(
            """<MPD><Period><AdaptationSet><SegmentList><Initialization sourceURL="video/init.mp4"/><SegmentURL media="video/segment-000001.m4s"/></SegmentList></AdaptationSet></Period></MPD>"""
        )
        writeMetadata(root, null)
        return root
    }

    private fun writeMetadata(root: File, overridePath: String?) {
        val entries = JSONArray()
        val paths = listOf(
            DashPackageValidator.MANIFEST_FILE,
            "video/init.mp4",
            overridePath ?: "video/segment-000001.m4s"
        )
        var total = 0L
        paths.forEach { path ->
            if (overridePath == null || path != overridePath) {
                val file = File(root, path)
                val bytes = file.readBytes()
                total += bytes.size
                entries.put(JSONObject().apply {
                    put("path", path)
                    put("bytes", bytes.size)
                    put("sha256", sha256(bytes))
                })
            } else {
                entries.put(JSONObject().apply {
                    put("path", path)
                    put("bytes", 3)
                    put("sha256", "0".repeat(64))
                })
                total += 3
            }
        }
        File(root, DashPackageValidator.PACKAGE_METADATA_FILE).writeText(
            JSONObject().apply {
                put("schemaVersion", DashPackageValidator.PACKAGE_SCHEMA_VERSION)
                put("recordId", "record-1")
                put("manifest", DashPackageValidator.MANIFEST_FILE)
                put("files", entries)
                put("totalBytes", total)
            }.toString()
        )
    }

    private fun sha256(bytes: ByteArray) = MessageDigest.getInstance("SHA-256")
        .digest(bytes).joinToString("") { "%02x".format(it) }
}
