package com.rain.browser.downloads

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ManagedVideoPathPolicyTest {
    @Test
    fun acceptsFilesInsideManagedDirectory() {
        val directory = Files.createTempDirectory("rain-managed-path").toFile()
        try {
            assertTrue(ManagedVideoPathPolicy.isManagedFile(directory, File(directory, "video.mp4")))
            assertTrue(
                ManagedVideoPathPolicy.isManagedFile(
                    directory,
                    File(directory, "nested/video.mp4")
                )
            )
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun rejectsRootDirectoryAndPathTraversalOutsideManagedDirectory() {
        val directory = Files.createTempDirectory("rain-managed-path-traversal").toFile()
        try {
            assertFalse(ManagedVideoPathPolicy.isManagedFile(directory, directory))
            assertFalse(
                ManagedVideoPathPolicy.isManagedFile(
                    directory,
                    File(directory, "../outside.mp4")
                )
            )
            assertFalse(
                ManagedVideoPathPolicy.isManagedFile(
                    directory,
                    File(directory, "nested/../../outside.mp4")
                )
            )
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun rejectsSymlinkThatResolvesOutsideManagedDirectory() {
        val parent = Files.createTempDirectory("rain-managed-symlink").toFile()
        val directory = File(parent, "managed").apply { mkdirs() }
        val outside = File(parent, "outside.mp4").apply { writeBytes(byteArrayOf(1)) }
        val link = File(directory, "linked.mp4")
        try {
            Files.createSymbolicLink(link.toPath(), outside.toPath())
            assertFalse(ManagedVideoPathPolicy.isManagedFile(directory, link))
        } catch (_: UnsupportedOperationException) {
            // The current filesystem does not support symbolic links.
        } catch (_: SecurityException) {
            // The current runtime does not grant symbolic-link creation.
        } finally {
            parent.deleteRecursively()
        }
    }
}
