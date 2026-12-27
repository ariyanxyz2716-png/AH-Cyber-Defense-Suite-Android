package com.ahcyberdefense.suite.domain.repository

import com.ahcyberdefense.suite.domain.model.AppSettings
import com.ahcyberdefense.suite.domain.model.AuditEntry
import com.ahcyberdefense.suite.domain.model.ExternalToolDescriptor
import com.ahcyberdefense.suite.domain.model.ExternalToolType
import com.ahcyberdefense.suite.domain.model.PlatformReport
import com.ahcyberdefense.suite.domain.model.ScanReport
import com.ahcyberdefense.suite.domain.model.ScopeTarget
import kotlinx.coroutines.flow.Flow

interface ScanRepository {
    fun observeScanHistory(): Flow<List<ScanReport>>
    suspend fun getScanById(id: Long): ScanReport?
    suspend fun saveScanReport(report: ScanReport): Long
    suspend fun deleteScan(id: Long)
    suspend fun clearHistory()
}

interface SettingsRepository {
    val settingsFlow: Flow<AppSettings>
    suspend fun getCurrentSettings(): AppSettings
    suspend fun updateInterval(seconds: Int, isCustom: Boolean)
    suspend fun updateLastTargetUrl(url: String)
    suspend fun updateForegroundNotificationEnabled(enabled: Boolean)
    suspend fun updateAiConfig(endpointUrl: String, modelName: String)
    suspend fun updateSafeAuthorizedMode(enabled: Boolean)
}

interface ExternalToolRepository {
    fun observeTools(): Flow<List<ExternalToolDescriptor>>
    suspend fun saveToolEndpoint(type: ExternalToolType, endpointUrl: String)
    suspend fun checkToolConnectivity(type: ExternalToolType): ExternalToolDescriptor
}

/** Increment 0: authorized scope targets. URLs stored here are normalized (no query params). */
interface TargetRepository {
    fun observeTargets(): Flow<List<ScopeTarget>>
    suspend fun authorizeTarget(name: String, normalizedUrl: String, type: String): Long
    suspend fun revokeTarget(id: Long)
    suspend fun isAuthorized(normalizedUrl: String): Boolean
    suspend fun authorizedUrls(): Set<String>
}

/** Increment 0: persistent authorization audit log. */
interface AuditRepository {
    fun observeAudit(): Flow<List<AuditEntry>>
    suspend fun record(action: String, target: String)
    suspend fun clearAudit()
}

/** Increment 0: reports built from real findings. */
interface ReportRepository {
    fun observeReports(): Flow<List<PlatformReport>>
    suspend fun saveReport(report: PlatformReport): Long
    suspend fun getReport(id: Long): PlatformReport?
    suspend fun deleteReport(id: Long)
    suspend fun clearReports()
}
