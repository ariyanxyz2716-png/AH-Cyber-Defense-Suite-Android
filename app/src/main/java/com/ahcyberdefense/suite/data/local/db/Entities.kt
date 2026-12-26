package com.ahcyberdefense.suite.data.local.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "scan_records")
data class ScanRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val scanType: String,
    val target: String,
    val status: String,
    val summary: String,
    val timestampEpochMs: Long,
    val durationMs: Long
)

@Entity(
    tableName = "security_findings",
    foreignKeys = [
        ForeignKey(
            entity = ScanRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["scanId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("scanId")]
)
data class SecurityFindingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val scanId: Long,
    val title: String,
    val severity: String,
    val description: String,
    val evidence: String,
    val remediation: String,
    val category: String,
    val timestampEpochMs: Long
)

@Entity(tableName = "external_tool_configs")
data class ToolConfigEntity(
    @PrimaryKey val toolKey: String,
    val status: String,
    val endpointUrl: String,
    val lastCheckedEpochMs: Long?,
    val statusMessage: String
)
