package com.rain.browser.services.storage.settings

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ModuleSettingsServiceTest {
    @Test
    fun preferencesAreStoredInSeparateModuleFiles() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val service = ModuleSettingsService(context)
        val browser = service.forModule("browser-settings-test")
        val downloads = service.forModule("downloads-settings-test")

        browser.putString("homepage", "rain://home")
        browser.putBoolean("privateMode", true)
        downloads.putString("homepage", "https://example.com")

        assertEquals("rain://home", browser.getString("homepage"))
        assertEquals(true, browser.getBoolean("privateMode"))
        assertNull(downloads.getBoolean("privateMode"))
        assertEquals("https://example.com", downloads.getString("homepage"))
    }

    @Test
    fun removingSettingDoesNotChangeAnotherModule() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val service = ModuleSettingsService(context)
        val browser = service.forModule("browser-remove-test")
        val downloads = service.forModule("downloads-remove-test")

        browser.putLong("lastVisit", 123L)
        downloads.putLong("lastVisit", 456L)
        browser.remove("lastVisit")

        assertNull(browser.getLong("lastVisit"))
        assertEquals(456L, downloads.getLong("lastVisit"))
    }
}
