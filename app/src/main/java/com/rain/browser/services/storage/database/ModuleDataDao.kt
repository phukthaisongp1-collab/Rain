package com.rain.browser.services.storage.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
internal interface ModuleDataDao {
    @Query(
        """
        SELECT value
        FROM module_data
        WHERE moduleId = :moduleId AND recordKey = :recordKey
        LIMIT 1
        """,
    )
    suspend fun getValue(moduleId: String, recordKey: String): String?

    @Query(
        """
        SELECT value
        FROM module_data
        WHERE moduleId = :moduleId AND recordKey = :recordKey
        LIMIT 1
        """,
    )
    fun observeValue(moduleId: String, recordKey: String): Flow<String?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ModuleDataEntity)

    @Query(
        """
        DELETE FROM module_data
        WHERE moduleId = :moduleId AND recordKey = :recordKey
        """,
    )
    suspend fun delete(moduleId: String, recordKey: String)
}
