package com.ahcyberdefense.suite.data.repository

import com.ahcyberdefense.suite.data.local.db.ScanDao
import com.ahcyberdefense.suite.data.local.db.ScanRecordEntity
import com.ahcyberdefense.suite.data.local.db.ScanWithFindings
import com.ahcyberdefense.suite.data.local.db.SecurityFindingEntity
import com.ahcyberdefense.suite.data.local.db.ToolConfigEntity
import com.ahcyberdefense.suite.data.local.preferences.SettingsDataStore
import com.ahcyberdefense.suite.domain.external.RemoteToolAdapterStub
import com.ahcyberdefense.suite.domain.model.AppSettings
import com.ahcyberdefense.suite.domain.model.ExecutionStatus
import com.ahcyberdefense.suite.domain.model.ExternalToolDescriptor
import com.ahcyberdefense.suite.domain.model.ExternalToolStatus
import com.ahcyberdefense.suite.domain.model.ExternalToolType
import com.ahcyberdefense.suite.domain.model.ScanReport
import com.ahcyberdefense.suite.domain.model.ScanType
import com.ahcyberdefense.suite.domain.model.SecurityFinding
import com.ahcyberdefense.suite.domain.model.Severity
import com.ahcyberdefense.suite.domain.repository.ExternalToolRepository
import com.ahcyberdefense.suite.domain.repository.ScanRepository
import com.ahcyberdefense.suite.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ScanRepositoryImpl(private val dao: ScanDao) : ScanRepository {
    override fun observeScanHistory(): Flow<List<ScanReport>> =
        dao.observeAllScansWithFindings().map { rows -> rows.map { it.toDomain() } }

    override suspend fun getScanById(id: Long): ScanReport? =
        dao.getScanWithFindings(id)?.toDomain()

    override suspend fun saveScanReport(report: ScanReport): Long {
        val record = ScanRecordEntity(
            scanType = report.scanType.name,
            target = report.target,
            status = report.status.name,
            summary = report.summary,
            timestampEpochMs = report.timestampEpochMs,
            durationMs = report.durationMs
        )
        val findingEntities = report.findings.map {
            SecurityFindingEntity(
                scanId = 0L,
                title = it.title,
                severity = it.severity.name,
                description = it.description,
                evidence = it.evidence,
                remediation = it.remediation,
                category = it.category,
                timestampEpochMs = it.timestampEpochMs
            )
        }
        return dao.insertScanWithFindings(record, findingEntities)
    }

    override suspend fun deleteScan(id: Long) = dao.deleteScanById(id)
    override suspend fun clearHistory() = dao.clearAllScans()

    private fun ScanWithFindings.toDomain(): ScanReport = ScanReport(
        id = scan.id,
        scanType = runCatching { ScanType.valueOf(scan.scanType) }.getOrDefault(ScanType.WEBSITE),
        target = scan.target,
        status = runCatching { ExecutionStatus.valueOf(scan.status) }.getOrDefault(ExecutionStatus.COMPLETED),
        summary = scan.summary,
        timestampEpochMs = scan.timestampEpochMs,
        durationMs = scan.durationMs,
        findings = findings.map {
            SecurityFinding(
                id = it.id,
                scanId = it.scanId,
                title = it.title,
                severity = runCatching { Severity.valueOf(it.severity) }.getOrDefault(Severity.INFO),
                description = it.description,
                evidence = it.evidence,
                remediation = it.remediation,
                category = it.category,
                timestampEpochMs = it.timestampEpochMs
            )
        }
    )
}

class SettingsRepositoryImpl(private val store: SettingsDataStore) : SettingsRepository {
    override val settingsFlow: Flow<AppSettings> = store.settingsFlow
    override suspend fun getCurrentSettings(): AppSettings = store.getCurrent()
    override suspend fun updateInterval(seconds: Int, isCustom: Boolean) = store.updateInterval(seconds, isCustom)
    override suspend fun updateLastTargetUrl(url: String) = store.updateLastTargetUrl(url)
    override suspend fun updateForegroundNotificationEnabled(enabled: Boolean) = store.updateForegroundNotification(enabled)
    override suspend fun updateAiConfig(endpointUrl: String, modelName: String) = store.updateAiConfig(endpointUrl, modelName)
    override suspend fun updateSafeAuthorizedMode(enabled: Boolean) = store.updateSafeAuthorizedMode(enabled)
}

class ExternalToolRepositoryImpl(private val dao: ScanDao) : ExternalToolRepository {
    private val adapters = ExternalToolType.entries.associateWith { RemoteToolAdapterStub(it) }

    override fun observeTools(): Flow<List<ExternalToolDescriptor>> =
        dao.observeToolConfigs().map { saved ->
            val byKey = saved.associateBy { it.toolKey }
            ExternalToolType.entries.map { type ->
                val entity = byKey[type.name]
                if (entity == null) {
                    ExternalToolDescriptor(type = type)
                } else {
                    ExternalToolDescriptor(
                        type = type,
                        status = runCatching { ExternalToolStatus.valueOf(entity.status) }
                            .getOrDefault(ExternalToolStatus.NOT_CONFIGURED),
                        endpointUrl = entity.endpointUrl,
                        lastCheckedEpochMs = entity.lastCheckedEpochMs,
                        statusMessage = entity.statusMessage
                    )
                }
            }
        }

    override suspend fun saveToolEndpoint(type: ExternalToolType, endpointUrl: String) {
        val checked = checkToolConnectivity(type, endpointUrl)
        dao.upsertToolConfig(
            ToolConfigEntity(
                toolKey = type.name,
                status = checked.status.name,
                endpointUrl = checked.endpointUrl,
                lastCheckedEpochMs = checked.lastCheckedEpochMs,
                statusMessage = checked.statusMessage
            )
        )
    }

    override suspend fun checkToolConnectivity(type: ExternalToolType): ExternalToolDescriptor {
        val saved = dao.getToolConfig(type.name)
        val result = checkToolConnectivity(type, saved?.endpointUrl.orEmpty())
        dao.upsertToolConfig(
            ToolConfigEntity(
                toolKey = type.name,
                status = result.status.name,
                endpointUrl = result.endpointUrl,
                lastCheckedEpochMs = result.lastCheckedEpochMs,
                statusMessage = result.statusMessage
            )
        )
        return result
    }

    private suspend fun checkToolConnectivity(type: ExternalToolType, endpointUrl: String): ExternalToolDescriptor {
        val adapter = adapters.getValue(type)
        return adapter.probeHealth(endpointUrl)
    }
}
