package com.ahcyberdefense.suite.data.local.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Authorized scope targets. normalizedUrl is unique and has no query params. */
@Entity(
    tableName = "scope_targets",
    indices = [Index(value = ["normalizedUrl"], unique = true)]
)
data class TargetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val normalizedUrl: String,
    val type: String,
    val authorized: Boolean,
    val authorizedAtEpochMs: Long
)

/** Immutable authorization audit log. */
@Entity(tableName = "audit_log")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val action: String,
    val target: String,
    val timestampEpochMs: Long
)

/** Reports built from real findings. */
@Entity(tableName = "platform_reports")
data class ReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val module: String,
    val title: String,
    val severity: String,
    val evidence: String,
    val endpoint: String,
    val steps: String,
    val risk: String,
    val fix: String,
    val retestStatus: String,
    val timestampEpochMs: Long
)

/** Device posture snapshot rows. */
@Entity(tableName = "device_posture")
data class DevicePostureEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val label: String,
    val status: String,
    val detail: String,
    val timestampEpochMs: Long
)

/** Academy lesson progress (study content only). */
@Entity(tableName = "academy_progress")
data class AcademyProgressEntity(
    @PrimaryKey val lessonId: String,
    val done: Boolean,
    val quizScore: Int?,
    val timestampEpochMs: Long
)
