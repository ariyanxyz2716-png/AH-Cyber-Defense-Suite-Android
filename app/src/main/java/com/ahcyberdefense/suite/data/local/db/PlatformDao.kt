package com.ahcyberdefense.suite.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PlatformDao {

    // Scope targets
    @Query("SELECT * FROM scope_targets ORDER BY authorizedAtEpochMs DESC")
    fun observeTargets(): Flow<List<TargetEntity>>

    @Query("SELECT * FROM scope_targets WHERE normalizedUrl = :normalizedUrl LIMIT 1")
    suspend fun getTargetByUrl(normalizedUrl: String): TargetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTarget(target: TargetEntity): Long

    @Query("DELETE FROM scope_targets WHERE id = :id")
    suspend fun deleteTargetById(id: Long)

    @Query("SELECT normalizedUrl FROM scope_targets WHERE authorized = 1")
    suspend fun authorizedUrls(): List<String>

    // Audit log
    @Query("SELECT * FROM audit_log ORDER BY timestampEpochMs DESC LIMIT 200")
    fun observeAudit(): Flow<List<AuditLogEntity>>

    @Insert
    suspend fun insertAudit(entry: AuditLogEntity): Long

    @Query("DELETE FROM audit_log")
    suspend fun clearAudit()

    // Reports
    @Query("SELECT * FROM platform_reports ORDER BY timestampEpochMs DESC")
    fun observeReports(): Flow<List<ReportEntity>>

    @Query("SELECT * FROM platform_reports WHERE id = :id LIMIT 1")
    suspend fun getReportById(id: Long): ReportEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: ReportEntity): Long

    @Query("DELETE FROM platform_reports WHERE id = :id")
    suspend fun deleteReportById(id: Long)

    @Query("DELETE FROM platform_reports")
    suspend fun clearReports()

    // Device posture
    @Query("SELECT * FROM device_posture ORDER BY timestampEpochMs DESC")
    fun observePosture(): Flow<List<DevicePostureEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPosture(entry: DevicePostureEntity): Long

    @Query("DELETE FROM device_posture")
    suspend fun clearPosture()

    // Academy progress
    @Query("SELECT * FROM academy_progress ORDER BY timestampEpochMs DESC")
    fun observeAcademyProgress(): Flow<List<AcademyProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAcademyProgress(entry: AcademyProgressEntity)
}
