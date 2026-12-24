package com.rain.browser.services.storage.database

import androidx.room.RoomDatabase
import dagger.hilt.android.scopes.ViewModelScoped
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
internal class ModuleDataService @Inject constructor(
    private val database: RainDatabase,
) {
    internal fun forModule(moduleId: String): ModuleDataStore {
        require(moduleId.isNotBlank()) { "Module ID must not be blank." }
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
