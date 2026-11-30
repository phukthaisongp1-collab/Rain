package com.rain.browser.data

import org.junit.Assert.*
import org.junit.Test

class RepositoryTest {
    private class MemoryStorage : Storage {
        private val tables = mutableMapOf<String, LinkedHashMap<String, Map<String, String>>>()
        override fun get(table: String, id: String): Map<String, String>? = tables[table]?.get(id)?.plus("id" to id)
        override fun set(table: String, id: String, values: Map<String, String>) {
            tables.getOrPut(table) { linkedMapOf() }[id] = values
        }
        override fun query(table: String, selection: String?, selectionArgs: Array<String>, orderBy: String?, limit: Int?): List<Map<String, String>> {
            val rows = tables[table].orEmpty().map { (id, values) -> values + ("id" to id) }
            val sorted = when (orderBy) {
                "created_at DESC" -> rows.sortedByDescending { it["created_at"]?.toLongOrNull() }
                "visited_at DESC" -> rows.sortedByDescending { it["visited_at"]?.toLongOrNull() }
                "updated_at DESC" -> rows.sortedByDescending { it["updated_at"]?.toLongOrNull() }
                else -> rows
            }
            return sorted.take(limit ?: sorted.size)
        }
        override fun delete(table: String, id: String?): Int {
            val values = tables[table] ?: return 0
            if (id == null) { val count = values.size; values.clear(); return count }
            return if (values.remove(id) != null) 1 else 0
        }
    }

    @Test fun bookmarkRejectsUnsafeUrlAndPersistsValidEntry() {
        val repository = BookmarkRepository(MemoryStorage())
        assertThrows(IllegalArgumentException::class.java) { repository.add("javascript:alert(1)", "bad") }
        val item = repository.add("https://example.com", "Example", "Work", 100L)
        assertEquals(item, repository.get(item.id))
    }

    @Test fun bookmarkSearchIsCaseInsensitiveAndFolderScoped() {
        val repository = BookmarkRepository(MemoryStorage())
        repository.add("https://example.com", "Example Site", "Work", 1L)
        repository.add("https://news.example", "News", "Read", 2L)
        assertEquals(1, repository.search("EXAMPLE", "Work").size)
        assertEquals(1, repository.search(folder = "Read").size)
    }

    @Test fun bookmarkDeleteAndClearWork() {
        val repository = BookmarkRepository(MemoryStorage())
        val item = repository.add("https://example.com", "Example")
        assertTrue(repository.delete(item.id))
        repository.add("https://one.example", "One")
        repository.add("https://two.example", "Two")
        assertEquals(2, repository.deleteAll())
    }

    @Test fun bookmarkFoldersCanBeCreatedAndRenamedWithoutLosingBookmarks() {
        val repository = BookmarkRepository(MemoryStorage())
        val bookmark = repository.add("https://example.com", "Example", "Work", 10L)
        repository.createFolder("Archive")

        assertEquals(listOf("Bookmarks", "Archive", "Work"), repository.folders())
        assertTrue(repository.renameFolder("Work", "Projects"))
        assertEquals("Projects", repository.get(bookmark.id)?.folder)
        assertTrue(repository.folders().contains("Projects"))
        assertFalse(repository.folders().contains("Work"))
    }

    @Test fun bookmarkFolderCreationRejectsDuplicatesAndReservedDefaultName() {
        val repository = BookmarkRepository(MemoryStorage())
        repository.createFolder("Work")
        assertThrows(IllegalArgumentException::class.java) { repository.createFolder("work") }
        assertThrows(IllegalArgumentException::class.java) { repository.createFolder("Bookmarks") }
        assertThrows(IllegalArgumentException::class.java) { repository.renameFolder("Bookmarks", "Saved") }
    }

    @Test fun bookmarkCanBeEditedAndMovedToAnotherFolder() {
        val repository = BookmarkRepository(MemoryStorage())
        val bookmark = repository.add("https://example.com", "Old title", "Work", 10L)
        repository.createFolder("Archive")

        val updated = repository.update(bookmark.id, "https://example.org/new", "New title", "Archive")

        assertNotNull(updated)
        assertEquals("https://example.org/new", updated?.url)
        assertEquals("New title", updated?.title)
        assertEquals("Archive", updated?.folder)
        assertTrue(repository.search(folder = "Work").isEmpty())
        assertEquals("New title", repository.search(folder = "Archive").single().title)
    }

    @Test fun historyRejectsNonWebUrl() {
        val repository = HistoryRepository(MemoryStorage())
        assertNull(repository.record("file:///secret", "Secret"))
    }

    @Test fun historySearchAndDeleteWork() {
        val repository = HistoryRepository(MemoryStorage())
        val first = repository.record("https://example.com", "Example", 1L)!!
        repository.record("https://news.example", "News", 2L)
        assertEquals(2, repository.search("EXAMPLE").size)
        assertTrue(repository.delete(first.id))
        assertEquals(1, repository.search().size)
    }

    @Test fun historyClearRemovesAllEntries() {
        val repository = HistoryRepository(MemoryStorage())
        repository.record("https://one.example", "One", 1L)
        repository.record("https://two.example", "Two", 2L)
        assertEquals(2, repository.clear())
    }

    @Test fun historyRetentionRemovesOlderEntries() {
        val repository = HistoryRepository(MemoryStorage())
        repository.record("https://old.example", "Old", 10L)
        repository.record("https://new.example", "New", 20L)
        assertEquals(1, repository.clearOlderThan(15L))
        assertEquals("New", repository.search().single().title)
    }

    @Test fun resumeRejectsUnsafeUrlAndNegativePosition() {
        val repository = ResumeRepository(MemoryStorage())
        assertNull(repository.save("https://example.com", "Example", -1))
        assertNull(repository.save("data:text/html,hi", "Bad", 1))
    }

    @Test fun resumeStoresPositionWithoutFormOrCredentialFields() {
        val repository = ResumeRepository(MemoryStorage())
        val item = repository.save("https://video.example/watch", "Video", 12000L, 50L)!!
        assertEquals(12000L, repository.list().single().positionMs)
        assertFalse(repository.list().single().url.contains("password", true))
        assertEquals(item, repository.list().single())
    }

    @Test fun resumeKeepsOnlyTenMostRecentEntries() {
        val repository = ResumeRepository(MemoryStorage())
        for (index in 1..12) {
            repository.save("https://example.com/page$index", "Page $index", 0L, index.toLong())
        }
        val entries = repository.list()
        assertEquals(10, entries.size)
        assertEquals("Page 12", entries.first().title)
        assertFalse(entries.any { it.title == "Page 1" || it.title == "Page 2" })
    }

    @Test fun resumeCleanupRemovesEntriesOlderThanThirtyDays() {
        val repository = ResumeRepository(MemoryStorage())
        val now = 40L * 24 * 60 * 60 * 1000
        repository.save("https://video.example/old", "Old", 100L, now - 31L * 24 * 60 * 60 * 1000)
        repository.save("https://video.example/new", "New", 200L, now)
        assertEquals(1, repository.clearExpired(now))
        assertEquals("New", repository.list().single().title)
    }

    @Test fun videoLookupMatchesExactSourceUrlAndKeepsSeparateRecords() {
        val directory = java.nio.file.Files.createTempDirectory("rain-video-url-lookup").toFile()
        try {
            val repository = VideoRepository(MemoryStorage(), directory)
            val sourceUrl = "https://video.example/movie.mp4?quality=720"
            val first = repository.enqueue(
                url = sourceUrl,
                title = "First",
                mimeType = "video/mp4",
                userConfirmedPermission = true,
                now = 100L
            )
            val second = repository.enqueue(
                url = sourceUrl,
                title = "Second",
                mimeType = "video/mp4",
                userConfirmedPermission = true,
                now = 200L
            )
            repository.enqueue(
                url = "https://video.example/movie.mp4?quality=1080",
                title = "Different URL",
                mimeType = "video/mp4",
                userConfirmedPermission = true,
                now = 300L
            )

            assertEquals(listOf(second.id, first.id), repository.findByUrl(sourceUrl).map { it.id })
            assertTrue(repository.findByUrl("https://video.example/movie.mp4").isEmpty())
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test fun offlineVideoDisplayTitleIsSanitizedAndNeverFallsBackToSourceUrl() {
        val directory = java.nio.file.Files.createTempDirectory("rain-video-title").toFile()
        try {
            val repository = VideoRepository(MemoryStorage(), directory)
            val sourceUrl = "https://cdn.example/private/video.mp4?token=secret"
            val urlTitle = repository.enqueue(
                url = sourceUrl,
                title = sourceUrl,
                mimeType = "video/mp4",
                userConfirmedPermission = true
            )
            val sanitizedTitle = repository.enqueue(
                url = "https://cdn.example/movie.mp4",
                title = "  My / Movie:\u0000 Final?  ",
                mimeType = "video/mp4",
                userConfirmedPermission = true
            )
            val sameName = repository.enqueue(
                url = "https://cdn.example/another-movie.mp4",
                title = "My Movie Final",
                mimeType = "video/mp4",
                userConfirmedPermission = true
            )
            val blankTitle = repository.enqueue(
                url = "https://cdn.example/untitled.mp4",
                title = "   ",
                mimeType = "video/mp4",
                userConfirmedPermission = true
            )

            assertEquals("วิดีโอออนไลน์", urlTitle.title)
            assertFalse(urlTitle.title.contains("cdn.example"))
            assertFalse(urlTitle.title.contains("secret"))
            assertEquals("My Movie Final", sanitizedTitle.title)
            assertEquals(sanitizedTitle.title, sameName.title)
            assertNotEquals(sanitizedTitle.id, sameName.id)
            assertEquals("วิดีโอออนไลน์", blankTitle.title)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test fun settingsUseSafeDefaultsAndPersistChanges() {
        val repository = SettingsRepository(MemoryStorage())
        assertEquals(SettingsRepository.Language.SYSTEM, repository.language)
        assertEquals("GOOGLE", repository.searchEngine)
        assertEquals(SettingsRepository.DefaultDisplayMode.MOBILE, repository.defaultDisplayMode)
        assertEquals(0, repository.autoClearHistoryDays)
        repository.language = SettingsRepository.Language.THAI
        repository.searchEngine = "DUCKDUCKGO"
        assertEquals("DUCKDUCKGO", repository.searchEngine)
        repository.searchEngine = "GOOGLE"
        repository.defaultDisplayMode = SettingsRepository.DefaultDisplayMode.DESKTOP
        repository.autoClearHistoryDays = 7
        repository.blockGamblingSites = true
        assertEquals(SettingsRepository.Language.THAI, repository.language)
        assertEquals("GOOGLE", repository.searchEngine)
        assertEquals(SettingsRepository.DefaultDisplayMode.DESKTOP, repository.defaultDisplayMode)
        assertEquals(7, repository.autoClearHistoryDays)
        assertTrue(repository.blockGamblingSites)
    }

    @Test fun settingsRejectUnsupportedValues() {
        val repository = SettingsRepository(MemoryStorage())
        assertThrows(IllegalArgumentException::class.java) { repository.searchEngine = "UNKNOWN" }
        assertThrows(IllegalArgumentException::class.java) { repository.autoClearHistoryDays = 14 }
    }
    @Test fun offlineVideoRetentionStartsSevenDaysAfterVerifiedCompletion() {
        val directory = java.nio.file.Files.createTempDirectory("rain-video-retention").toFile()
        try {
            val repository = VideoRepository(MemoryStorage(), directory)
            val record = repository.enqueue(
                url = "https://video.example/movie.mp4",
                title = "Movie",
                mimeType = "video/mp4",
                userConfirmedPermission = true,
                now = 100L
            )
            assertNotNull(repository.updateTransfer(record.id, 1L, 0L, -1L, now = 100L))
            val file = java.io.File(directory, "movie.mp4")
            val header = ByteArray(32)
            header[4] = 'f'.code.toByte()
            header[5] = 't'.code.toByte()
            header[6] = 'y'.code.toByte()
            header[7] = 'p'.code.toByte()
            file.writeBytes(header)

            val completedAt = 500L
            val ready = repository.markReady(record.id, file, now = completedAt)
            assertNotNull(ready)
            assertEquals(completedAt + 7L * 24L * 60L * 60L * 1000L, ready!!.expiresAt)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test fun likedOfflineVideoDoesNotExpireAndUnlikeStartsSevenDayRetentionAgain() {
        val directory = java.nio.file.Files.createTempDirectory("rain-video-like").toFile()
        try {
            val repository = VideoRepository(MemoryStorage(), directory)
            val record = repository.enqueue(
                url = "https://video.example/liked.mp4",
                title = "Liked",
                mimeType = "video/mp4",
                userConfirmedPermission = true,
                now = 100L
            )
            repository.updateTransfer(record.id, 2L, 0L, -1L, now = 100L)
            val file = java.io.File(directory, "liked.mp4")
            val header = ByteArray(32)
            header[4] = 'f'.code.toByte()
            header[5] = 't'.code.toByte()
            header[6] = 'y'.code.toByte()
            header[7] = 'p'.code.toByte()
            file.writeBytes(header)
            assertNotNull(repository.markReady(record.id, file, now = 200L))

            val liked = repository.like(record.id, now = 300L)
            assertNotNull(liked)
            assertNull(liked!!.expiresAt)

            val unlikedAt = 900L
            val unliked = repository.unlike(record.id, now = unlikedAt)
            assertNotNull(unliked)
            assertEquals(unlikedAt + 7L * 24L * 60L * 60L * 1000L, unliked!!.expiresAt)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test fun hlsProgressAcceptsSizesAboveFourGigabytes() {
        val directory = java.nio.file.Files.createTempDirectory("rain-video-large-hls").toFile()
        try {
            val repository = VideoRepository(MemoryStorage(), directory)
            val record = repository.enqueue(
                url = "https://video.example/playlist.m3u8",
                title = "Large HLS",
                mimeType = HLS_MEDIA_MIME_TYPE,
                userConfirmedPermission = true,
                now = 100L
            )
            assertNotNull(repository.startHlsTransfer(record.id, now = 101L))

            val bytesAboveFourGiB = 4L * 1024L * 1024L * 1024L + 123L
            val updated = repository.updateHlsProgress(record.id, bytesAboveFourGiB, now = 102L)
            assertNotNull(updated)
            assertEquals(bytesAboveFourGiB, updated!!.bytesDownloaded)
        } finally {
            directory.deleteRecursively()
        }
    }


    @Test
    fun retryKeepsExistingManagedFileUntilReplacementIsReady() {
        val directory = java.nio.file.Files.createTempDirectory("rain-video-safe-retry").toFile()
        try {
            val repository = VideoRepository(MemoryStorage(), directory)
            val queued = repository.enqueue(
                url = "https://video.example/movie.mp4",
                title = "Movie",
                mimeType = "video/mp4",
                userConfirmedPermission = true,
                now = 100L
            )
            repository.updateTransfer(queued.id, 7L, 32L, 32L, now = 101L)
            val previousFile = java.io.File(directory, "rain-video-${queued.id}.mp4")
            val previousBytes = ByteArray(32).also {
                it[4] = 'f'.code.toByte()
                it[5] = 't'.code.toByte()
                it[6] = 'y'.code.toByte()
                it[7] = 'p'.code.toByte()
            }
            previousFile.writeBytes(previousBytes)
            assertEquals(VideoStatus.READY, repository.markReady(queued.id, previousFile, now = 102L)!!.status)
            assertNotNull(repository.markReadyCorrupted(queued.id, "Corrupt media", now = 103L))

            val retry = repository.resetForRetry(queued.id, now = 104L)

            assertNotNull(retry)
            assertEquals(VideoStatus.QUEUED, retry!!.status)
            assertEquals(previousFile.canonicalPath, retry.filePath)
            assertTrue(previousFile.isFile)
            assertTrue(previousFile.readBytes().contentEquals(previousBytes))
        } finally {
            directory.deleteRecursively()
        }
    }


    @Test
    fun lowStoragePausePreservesManagedFileAndCanBeRetried() {
        val directory = java.nio.file.Files.createTempDirectory("rain-video-storage-pause").toFile()
        try {
            val repository = VideoRepository(MemoryStorage(), directory)
            val queued = repository.enqueue(
                url = "https://video.example/low-space.mp4",
                title = "Low space",
                mimeType = "video/mp4",
                userConfirmedPermission = true,
                now = 200L
            )
            val previousFile = java.io.File(directory, "rain-video-${queued.id}.mp4")
            val previousBytes = byteArrayOf(1, 2, 3, 4)
            previousFile.writeBytes(previousBytes)
            repository.setDestination(queued.id, previousFile, now = 201L)

            val paused = repository.markPausedForStorage(
                queued.id,
                "Insufficient free storage",
                now = 202L
            )
            assertEquals(VideoStatus.PAUSED_STORAGE, paused!!.status)

            val retry = repository.resetForRetry(queued.id, now = 203L)

            assertEquals(VideoStatus.QUEUED, retry!!.status)
            assertEquals(previousFile.canonicalPath, retry.filePath)
            assertTrue(previousFile.readBytes().contentEquals(previousBytes))
        } finally {
            directory.deleteRecursively()
        }
    }

}
