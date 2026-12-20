package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        MenuItemEntity::class,
        EmployeeEntity::class,
        SalesOrderEntity::class,
        ExpenseEntryEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao

    companion object {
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
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { TESTING_INSTANCE = it }
            }
        }
    }
}
