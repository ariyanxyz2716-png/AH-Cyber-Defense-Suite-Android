package com.ahcyberdefense.suite.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2: Migration = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `scope_targets` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, `normalizedUrl` TEXT NOT NULL, " +
                "`type` TEXT NOT NULL, `authorized` INTEGER NOT NULL, " +
                "`authorizedAtEpochMs` INTEGER NOT NULL)"
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_scope_targets_normalizedUrl` ON `scope_targets` (`normalizedUrl`)")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `audit_log` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`action` TEXT NOT NULL, `target` TEXT NOT NULL, " +
                "`timestampEpochMs` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `platform_reports` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`module` TEXT NOT NULL, `title` TEXT NOT NULL, " +
                "`severity` TEXT NOT NULL, `evidence` TEXT NOT NULL, " +
                "`endpoint` TEXT NOT NULL, `steps` TEXT NOT NULL, " +
                "`risk` TEXT NOT NULL, `fix` TEXT NOT NULL, " +
                "`retestStatus` TEXT NOT NULL, `timestampEpochMs` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `device_posture` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`label` TEXT NOT NULL, `status` TEXT NOT NULL, " +
                "`detail` TEXT NOT NULL, `timestampEpochMs` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `academy_progress` (" +
                "`lessonId` TEXT NOT NULL PRIMARY KEY, `done` INTEGER NOT NULL, " +
                "`quizScore` INTEGER, `timestampEpochMs` INTEGER NOT NULL)"
        )
    }
}

@Database(
    entities = [
        ScanRecordEntity::class,
        SecurityFindingEntity::class,
        ToolConfigEntity::class,
        TargetEntity::class,
        AuditLogEntity::class,
        ReportEntity::class,
        DevicePostureEntity::class,
        AcademyProgressEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class AHCyberDatabase : RoomDatabase() {
    abstract fun scanDao(): ScanDao
    abstract fun platformDao(): PlatformDao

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
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
