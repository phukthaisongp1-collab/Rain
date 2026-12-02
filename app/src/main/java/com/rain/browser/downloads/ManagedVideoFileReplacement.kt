package com.rain.browser.downloads

import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Promotes a fully validated temporary video into its final managed path.
 * The existing file is never removed before the replacement has been validated.
 */
object ManagedVideoFileReplacement {
    fun stagingFile(finalFile: File): File =
        File(finalFile.parentFile, "${finalFile.name}.part")

    fun promote(stagingFile: File, finalFile: File, managedDirectory: File): File {
        require(ManagedVideoPathPolicy.isManagedFile(managedDirectory, stagingFile)) {
            "Staging video path is outside RAIN-managed storage."
        }
        require(ManagedVideoPathPolicy.isManagedFile(managedDirectory, finalFile)) {
            "Final video path is outside RAIN-managed storage."
        }
        require(stagingFile.isFile && stagingFile.length() > 0L) {
            "Validated staging video is missing or empty."
        }
        require(stagingFile.canonicalFile.parentFile == finalFile.canonicalFile.parentFile) {
            "Staging and final video files must be on the same filesystem directory."
        }

        restoreBackupIfNeeded(finalFile, managedDirectory)
        try {
            Files.move(
                stagingFile.toPath(),
                finalFile.toPath(),
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING
            )
        } catch (_: AtomicMoveNotSupportedException) {
            promoteWithBackup(stagingFile, finalFile, managedDirectory)
        }

        check(finalFile.isFile && finalFile.length() > 0L && !stagingFile.exists()) {
            "Unable to finalize the validated video replacement."
        }
        return finalFile
    }

    fun deleteStagingFile(finalFile: File, managedDirectory: File): Boolean {
        val staging = stagingFile(finalFile)
        if (!staging.exists()) return true
        if (!ManagedVideoPathPolicy.isManagedFile(managedDirectory, staging)) return false
        return staging.delete()
    }

    fun backupFile(finalFile: File): File =
        File(finalFile.parentFile, "${finalFile.name}.backup")

    fun restoreBackupIfNeeded(finalFile: File, managedDirectory: File): Boolean {
        val backup = backupFile(finalFile)
        if (!backup.exists()) return true
        if (!ManagedVideoPathPolicy.isManagedFile(managedDirectory, backup) ||
            !ManagedVideoPathPolicy.isManagedFile(managedDirectory, finalFile)
        ) return false

        return if (finalFile.exists()) {
            backup.delete()
        } else {
            runCatching {
                Files.move(backup.toPath(), finalFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
                finalFile.isFile
            }.getOrDefault(false)
        }
    }

    private fun promoteWithBackup(
        stagingFile: File,
        finalFile: File,
        managedDirectory: File
    ) {
        val backup = backupFile(finalFile)
        check(!backup.exists()) { "A previous video replacement backup needs recovery." }
        val hadPreviousFile = finalFile.exists()
        if (hadPreviousFile) {
            check(ManagedVideoPathPolicy.isManagedFile(managedDirectory, finalFile)) {
                "Previous video file is outside RAIN-managed storage."
            }
            Files.move(finalFile.toPath(), backup.toPath())
        }

        try {
            Files.move(stagingFile.toPath(), finalFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
        } catch (error: Exception) {
            if (hadPreviousFile && backup.exists()) {
                runCatching {
                    Files.move(backup.toPath(), finalFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
                }.onFailure { restoreError -> error.addSuppressed(restoreError) }
            }
            throw error
        }

        if (backup.exists()) runCatching { backup.delete() }
    }
}
