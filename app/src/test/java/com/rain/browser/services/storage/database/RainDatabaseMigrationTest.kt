package com.rain.browser.services.storage.database

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RainDatabaseMigrationTest {
    @Test
    fun migrationAddsTimestampAndPreservesExistingModuleData() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "rain-migration-test.db"
        context.deleteDatabase(databaseName)

        val callback = object : SupportSQLiteOpenHelper.Callback(1) {
            override fun onCreate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE module_data (
                        moduleId TEXT NOT NULL,
                        recordKey TEXT NOT NULL,
                        value TEXT NOT NULL,
                        PRIMARY KEY(moduleId, recordKey)
                    )
                    """.trimIndent(),
                )
                database.execSQL(
                    "INSERT INTO module_data (moduleId, recordKey, value) VALUES ('browser', 'theme', 'dark')",
                )
            }

            override fun onUpgrade(
                database: SupportSQLiteDatabase,
                oldVersion: Int,
                newVersion: Int,
            ) = Unit
        }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(databaseName)
                .callback(callback)
                .build(),
        )

        try {
            val database = helper.writableDatabase
            MIGRATION_1_2.migrate(database)

            database.query(
                "SELECT moduleId, recordKey, value, updatedAtMillis FROM module_data",
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("browser", cursor.getString(0))
                assertEquals("theme", cursor.getString(1))
                assertEquals("dark", cursor.getString(2))
                assertEquals(0L, cursor.getLong(3))
            }
        } finally {
            helper.close()
            context.deleteDatabase(databaseName)
        }
    }
}
