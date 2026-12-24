package com.rain.browser.services.storage.database

import com.rain.browser.core.module.ModuleCapabilityEndpoint
import com.rain.browser.core.module.ModuleRegistry
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

interface ModuleDataStore {
    suspend fun get(key: String): String?

    fun observe(key: String): Flow<String?>

    suspend fun put(key: String, value: String)

    suspend fun remove(key: String)
}

@Singleton
class ModuleDataService @Inject constructor(
    private val database: RainDatabase,
    private val moduleRegistry: ModuleRegistry,
) {
    internal fun forModule(endpoint: ModuleCapabilityEndpoint): ModuleDataStore {
        val moduleId = moduleRegistry.requireCurrentModuleId(endpoint)
        return ScopedModuleDataStore(moduleId, database.moduleDataDao())
    }

    private class ScopedModuleDataStore(
        private val moduleId: String,
        private val dao: ModuleDataDao,
    ) : ModuleDataStore {
        override suspend fun get(key: String): String? {
            require(key.isNotBlank()) { "Record key must not be blank." }
            return dao.getValue(moduleId, key)
        }

        override fun observe(key: String): Flow<String?> {
            require(key.isNotBlank()) { "Record key must not be blank." }
            return dao.observeValue(moduleId, key)
        }

        override suspend fun put(key: String, value: String) {
            require(key.isNotBlank()) { "Record key must not be blank." }
            dao.upsert(
                ModuleDataEntity(
                    moduleId = moduleId,
                    recordKey = key,
                    value = value,
                    updatedAtMillis = System.currentTimeMillis(),
                ),
            )
        }

        override suspend fun remove(key: String) {
            require(key.isNotBlank()) { "Record key must not be blank." }
            dao.delete(moduleId, key)
        }
    }
}
