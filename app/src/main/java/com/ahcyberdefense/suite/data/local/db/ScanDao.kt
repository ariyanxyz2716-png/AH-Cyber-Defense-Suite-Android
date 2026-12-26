package com.ahcyberdefense.suite.data.local.db

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class ScanWithFindings(
    @Embedded val scan: ScanRecordEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "scanId"
    )
    val findings: List<SecurityFindingEntity>
)

@Dao
interface ScanDao {
    @Transaction
    @Query("SELECT * FROM scan_records ORDER BY timestampEpochMs DESC")
    fun observeAllScansWithFindings(): Flow<List<ScanWithFindings>>

    @Transaction
    @Query("SELECT * FROM scan_records WHERE id = :scanId LIMIT 1")
    suspend fun getScanWithFindings(scanId: Long): ScanWithFindings?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScan(record: ScanRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFindings(findings: List<SecurityFindingEntity>)

    @Transaction
    suspend fun insertScanWithFindings(
        record: ScanRecordEntity,
        findings: List<SecurityFindingEntity>
    ): Long {
        val scanId = insertScan(record)
        if (findings.isNotEmpty()) {
            insertFindings(findings.map { it.copy(scanId = scanId) })
        }
        return scanId
    }

    @Query("DELETE FROM scan_records WHERE id = :scanId")
    suspend fun deleteScanById(scanId: Long)

    @Query("DELETE FROM scan_records")
    suspend fun clearAllScans()

    @Query("SELECT * FROM external_tool_configs")
    fun observeToolConfigs(): Flow<List<ToolConfigEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertToolConfig(config: ToolConfigEntity)

    @Query("SELECT * FROM external_tool_configs WHERE toolKey = :toolKey LIMIT 1")
    suspend fun getToolConfig(toolKey: String): ToolConfigEntity?
}
