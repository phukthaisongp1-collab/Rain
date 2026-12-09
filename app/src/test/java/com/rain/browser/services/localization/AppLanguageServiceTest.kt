package com.rain.browser.services.localization

import android.app.LocaleManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppLanguageServiceTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val service = AppLanguageService(context)

    @Test
    fun switchesToEnglishPerAppLocale() {
        service.setLanguage("en")

        assertEquals("en", service.currentLanguageTags())
    }

    @Test
    fun switchesToThaiPerAppLocale() {
        service.setLanguage("th")

        assertEquals("th", service.currentLanguageTags())
    }

    @Test
    fun followSystemClearsPerAppOverride() {
        service.setLanguage("en")
        service.followSystemLanguage()

        assertEquals("", service.currentLanguageTags())
    }

    @Test
    fun rejectsUnsupportedLanguage() {
        assertThrows(IllegalArgumentException::class.java) {
            service.setLanguage("fr")
        }
    }
}
