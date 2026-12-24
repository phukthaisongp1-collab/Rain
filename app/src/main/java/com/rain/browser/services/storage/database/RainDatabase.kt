package com.rain.browser.services.storage.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ModuleDataEntity::class],
    version = 2,
    exportSchema = true,
)
internal abstract class RainDatabase : RoomDatabase() {
    abstract fun moduleDataDao(): ModuleDataDao
}

/**
 * Adds the update timestamp without dropping or rewriting existing module records.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            "ALTER TABLE module_data ADD COLUMN updatedAtMillis INTEGER NOT NULL DEFAULT 0",
        )
    }
}
