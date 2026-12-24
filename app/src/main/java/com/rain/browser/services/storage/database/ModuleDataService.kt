package com.rain.browser.services.storage.database

import com.rain.browser.core.module.ModuleCapabilityEndpoint
import com.rain.browser.core.module.ModuleRegistry
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch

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
        return ScopedModuleDataStore(endpoint, database.moduleDataDao())
    }

    private inner class ScopedModuleDataStore(
        private val endpoint: ModuleCapabilityEndpoint,
        private val dao: ModuleDataDao,
    ) : ModuleDataStore {
        override suspend fun get(key: String): String? {
            require(key.isNotBlank()) { "Record key must not be blank." }
            return withModuleAccess(endpoint) { moduleId -> dao.getValue(moduleId, key) }
        }

        override fun observe(key: String): Flow<String?> {
            require(key.isNotBlank()) { "Record key must not be blank." }
            return flow {
                withModuleAccess(endpoint) { moduleId ->
                    dao.observeValue(moduleId, key).collect { emit(it) }
                }
            }
        }

        override suspend fun put(key: String, value: String) {
            require(key.isNotBlank()) { "Record key must not be blank." }
            withModuleAccess(endpoint) { moduleId ->
                dao.upsert(
                    ModuleDataEntity(
                        moduleId = moduleId,
                        recordKey = key,
                        value = value,
                        updatedAtMillis = System.currentTimeMillis(),
                    ),
                )
            }
        }

        override suspend fun remove(key: String) {
            require(key.isNotBlank()) { "Record key must not be blank." }
            withModuleAccess(endpoint) { moduleId -> dao.delete(moduleId, key) }
        }
    }

    private suspend fun <T> withModuleAccess(
        endpoint: ModuleCapabilityEndpoint,
        block: suspend (String) -> T,
    ): T = coroutineScope {
        val moduleId = moduleRegistry.requireCurrentModuleId(endpoint)
        val lifecycleWatcher = launch {
            endpoint.ownerJob.join()
            this@coroutineScope.cancel()
        }
        endpoint.ownerJob.ensureActive()
        try {
            block(moduleId)
        } finally {
            lifecycleWatcher.cancel()
        }
    }
}
