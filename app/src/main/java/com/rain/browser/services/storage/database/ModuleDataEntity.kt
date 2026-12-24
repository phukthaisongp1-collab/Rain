package com.rain.browser.services.storage.database

import androidx.room.ColumnInfo
import androidx.room.Entity

@Entity(
    tableName = "module_data",
    primaryKeys = ["moduleId", "recordKey"],
)
internal data class ModuleDataEntity(
    val moduleId: String,
    val recordKey: String,
    val value: String,
    @ColumnInfo(defaultValue = "0")
    val updatedAtMillis: Long = 0L,
)
