package com.rain.browser.services.localization

import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Controls the Android per-app language override.
 *
 * An empty locale list means the app follows the system language.
 */
@Singleton
class AppLanguageService @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val localeManager = checkNotNull(context.getSystemService(LocaleManager::class.java)) {
        "Android LocaleManager is unavailable."
    }

    fun currentLanguageTags(): String = localeManager.applicationLocales.toLanguageTags()

    fun setLanguage(languageTag: String) {
        require(languageTag in SUPPORTED_LANGUAGE_TAGS) {
            "Unsupported app language: $languageTag"
        }
        localeManager.applicationLocales = LocaleList.forLanguageTags(languageTag)
    }

    fun followSystemLanguage() {
        localeManager.applicationLocales = LocaleList.getEmptyLocaleList()
    }

    companion object {
        val SUPPORTED_LANGUAGE_TAGS: Set<String> = setOf("th", "en")
    }
}
