package com.rain.browser.services.storage.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.rain.browser.core.capability.ModuleCapabilityEndpoint
import com.rain.browser.core.module.ModuleRegistry
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

interface ModuleSettingsStore {
    fun observeString(key: String): Flow<String?>

    suspend fun getString(key: String): String?

    suspend fun putString(key: String, value: String)

    suspend fun getBoolean(key: String): Boolean?

    suspend fun putBoolean(key: String, value: Boolean)

    suspend fun getLong(key: String): Long?

    suspend fun putLong(key: String, value: Long)

    suspend fun remove(key: String)
}

@Singleton
class ModuleSettingsService @Inject internal constructor(
    @ApplicationContext private val context: Context,
    private val moduleRegistry: ModuleRegistry,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val stores = ConcurrentHashMap<String, DataStore<Preferences>>()

    internal fun forModule(endpoint: ModuleCapabilityEndpoint): ModuleSettingsStore {
        val moduleId = moduleRegistry.requireCurrentModuleId(endpoint)
        val dataStore = stores.computeIfAbsent(moduleId, ::createDataStore)
        return PreferencesModuleSettingsStore(dataStore, endpoint)
    }

    private fun createDataStore(moduleId: String): DataStore<Preferences> {
        val directory = File(context.filesDir, "module-settings")
        check(directory.exists() || directory.mkdirs()) {
            "Unable to create module settings directory."
        }
        val fileName = sha256(moduleId) + ".preferences_pb"
        return PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { File(directory, fileName) },
        )
    }

    private fun sha256(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }
    }

    private inner class PreferencesModuleSettingsStore(
        private val dataStore: DataStore<Preferences>,
        private val endpoint: ModuleCapabilityEndpoint,
    ) : ModuleSettingsStore {
        override fun observeString(key: String): Flow<String?> {
            require(key.isNotBlank()) { "Setting key must not be blank." }
            val preferenceKey = stringPreferencesKey(key)
            return flow {
                withModuleAccess(endpoint) {
                    dataStore.data.map { preferences -> preferences[preferenceKey] }
                        .collect { emit(it) }
                }
            }
        }

        override suspend fun getString(key: String): String? {
            require(key.isNotBlank()) { "Setting key must not be blank." }
            val preferenceKey = stringPreferencesKey(key)
            return withModuleAccess(endpoint) {
                dataStore.data.map { it[preferenceKey] }.first()
            }
        }

        override suspend fun putString(key: String, value: String) {
            require(key.isNotBlank()) { "Setting key must not be blank." }
            val preferenceKey = stringPreferencesKey(key)
            withModuleAccess(endpoint) { dataStore.edit { it[preferenceKey] = value } }
        }

        override suspend fun getBoolean(key: String): Boolean? {
            require(key.isNotBlank()) { "Setting key must not be blank." }
            val preferenceKey = booleanPreferencesKey(key)
            return withModuleAccess(endpoint) {
                dataStore.data.map { it[preferenceKey] }.first()
            }
        }

        override suspend fun putBoolean(key: String, value: Boolean) {
            require(key.isNotBlank()) { "Setting key must not be blank." }
            val preferenceKey = booleanPreferencesKey(key)
            withModuleAccess(endpoint) { dataStore.edit { it[preferenceKey] = value } }
        }

        override suspend fun getLong(key: String): Long? {
            require(key.isNotBlank()) { "Setting key must not be blank." }
            val preferenceKey = longPreferencesKey(key)
            return withModuleAccess(endpoint) {
                dataStore.data.map { it[preferenceKey] }.first()
            }
        }

        override suspend fun putLong(key: String, value: Long) {
            require(key.isNotBlank()) { "Setting key must not be blank." }
            val preferenceKey = longPreferencesKey(key)
            withModuleAccess(endpoint) { dataStore.edit { it[preferenceKey] = value } }
        }

        override suspend fun remove(key: String) {
            require(key.isNotBlank()) { "Setting key must not be blank." }
            withModuleAccess(endpoint) {
                dataStore.edit { preferences ->
                    preferences.remove(stringPreferencesKey(key))
                    preferences.remove(booleanPreferencesKey(key))
                    preferences.remove(longPreferencesKey(key))
                }
            }
        }
    }

    private suspend fun <T> withModuleAccess(
        endpoint: ModuleCapabilityEndpoint,
        block: suspend () -> T,
    ): T = coroutineScope {
        moduleRegistry.requireCurrentModuleId(endpoint)
        val lifecycleWatcher = launch {
            endpoint.ownerJob.join()
            this@coroutineScope.cancel()
        }
        endpoint.ownerJob.ensureActive()
        try {
            block()
        } finally {
            lifecycleWatcher.cancel()
        }
    }
}
