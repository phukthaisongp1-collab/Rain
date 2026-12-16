package com.rain.browser.services.storage.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ModuleDataServiceTest {
    private lateinit var database: RainDatabase
    private lateinit var service: ModuleDataService

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, RainDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        service = ModuleDataService(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun recordsAreIsolatedByModuleId() = runBlocking {
        val browser = service.forModule("browser")
        val downloads = service.forModule("downloads")

        browser.put("theme", "dark")

        assertEquals("dark", browser.get("theme"))
        assertNull(downloads.get("theme"))
    }

    @Test
    fun removingRecordOnlyAffectsOwningModule() = runBlocking {
        val browser = service.forModule("browser")
        val downloads = service.forModule("downloads")
        browser.put("state", "active")
        downloads.put("state", "queued")

        browser.remove("state")

        assertNull(browser.get("state"))
        assertEquals("queued", downloads.get("state"))
    }
}
