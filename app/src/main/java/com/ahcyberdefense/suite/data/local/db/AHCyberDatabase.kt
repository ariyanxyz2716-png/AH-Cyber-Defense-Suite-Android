package com.ahcyberdefense.suite.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ScanRecordEntity::class,
        SecurityFindingEntity::class,
        ToolConfigEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AHCyberDatabase : RoomDatabase() {
    abstract fun scanDao(): ScanDao

    companion object {
        private const val DB_NAME = "ah_cyber_defense_suite.db"

        @Volatile
        private var INSTANCE: AHCyberDatabase? = null

        fun getInstance(context: Context): AHCyberDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AHCyberDatabase::class.java,
                    DB_NAME
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
