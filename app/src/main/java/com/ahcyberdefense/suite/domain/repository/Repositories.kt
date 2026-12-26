package com.ahcyberdefense.suite.domain.repository

import com.ahcyberdefense.suite.domain.model.AppSettings
import com.ahcyberdefense.suite.domain.model.ExternalToolDescriptor
import com.ahcyberdefense.suite.domain.model.ExternalToolType
import com.ahcyberdefense.suite.domain.model.ScanReport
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
