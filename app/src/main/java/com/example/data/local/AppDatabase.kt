package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        MenuItemEntity::class,
        EmployeeEntity::class,
        SalesOrderEntity::class,
        ExpenseEntryEntity::class,
        PendingSyncOpEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao

    companion object {
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS pending_sync_ops (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        opType TEXT NOT NULL,
                        entityId TEXT NOT NULL,
                        monthKey TEXT NOT NULL DEFAULT '',
                        payload TEXT NOT NULL DEFAULT '',
                        createdAtMs INTEGER NOT NULL,
                        attempts INTEGER NOT NULL DEFAULT 0,
                        lastError TEXT NOT NULL DEFAULT ''
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var LIVE_INSTANCE: AppDatabase? = null

        @Volatile
        private var TESTING_INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase = getLiveInstance(context)

        fun getLiveInstance(context: Context): AppDatabase {
            return LIVE_INSTANCE ?: synchronized(this) {
                LIVE_INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "smashing_burgers_ops.db"
                )
                    .addMigrations(MIGRATION_4_5)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { LIVE_INSTANCE = it }
            }
        }

        /**
         * Completely isolated sandbox database for Testing mode.
         * Never touches live records or Google Sheets.
         */
        fun getTestingInstance(context: Context): AppDatabase {
            return TESTING_INSTANCE ?: synchronized(this) {
                TESTING_INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "smashing_burgers_testing.db"
                )
                    .addMigrations(MIGRATION_4_5)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { TESTING_INSTANCE = it }
            }
        }
    }
}
