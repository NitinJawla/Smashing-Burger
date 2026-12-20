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
        InventoryItemEntity::class,
        EmployeeEntity::class,
        RecipeLineEntity::class,
        SalesOrderEntity::class,
        ExpenseEntryEntity::class,
        MonthlyHistoryEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao

    companion object {
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE menu_items ADD COLUMN imageUri TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE inventory_items ADD COLUMN imageUri TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS employees (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        role TEXT NOT NULL,
                        phone TEXT NOT NULL,
                        monthlySalary REAL NOT NULL,
                        joiningDate TEXT NOT NULL,
                        status TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        imageUri TEXT NOT NULL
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
                    .addMigrations(MIGRATION_2_3)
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
                    .addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { TESTING_INSTANCE = it }
            }
        }
    }
}
