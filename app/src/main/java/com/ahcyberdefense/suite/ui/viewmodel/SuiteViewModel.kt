package com.ahcyberdefense.suite.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ahcyberdefense.suite.AHCyberDefenseApp
import com.ahcyberdefense.suite.domain.model.AiAnalysisResult
import com.ahcyberdefense.suite.domain.model.AppSettings
import com.ahcyberdefense.suite.domain.model.ExecutionEngineState
import com.ahcyberdefense.suite.domain.model.ExternalToolDescriptor
import com.ahcyberdefense.suite.domain.model.ExternalToolType
import com.ahcyberdefense.suite.domain.model.ScanReport
import com.ahcyberdefense.suite.service.CyberDefenseForegroundService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SuiteUiState(
    val websiteInput: String = "",
    val websiteScanning: Boolean = false,
    val latestWebsiteReport: ScanReport? = null,
    val apkScanning: Boolean = false,
    val latestApkReport: ScanReport? = null,
    val sourceScanning: Boolean = false,
    val latestSourceReport: ScanReport? = null,
    val selectedAiReport: ScanReport? = null,
    val latestAiAnalysis: AiAnalysisResult? = null,
    val actionMessage: String? = null,
    val actionError: String? = null
)

class SuiteViewModel(private val app: AHCyberDefenseApp) : ViewModel() {

    val engineState: StateFlow<ExecutionEngineState> = app.executionEngine.state

    val settings: StateFlow<AppSettings> = app.settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppSettings()
    )

    val scanHistory: StateFlow<List<ScanReport>> = app.scanRepository.observeScanHistory().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val externalTools: StateFlow<List<ExternalToolDescriptor>> = app.externalToolRepository.observeTools().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExternalToolType.entries.map { ExternalToolDescriptor(type = it) }
    )

    private val _uiState = MutableStateFlow(SuiteUiState())
    val uiState: StateFlow<SuiteUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = app.settingsRepository.getCurrentSettings()
            if (saved.lastTargetUrl.isNotBlank()) {
                _uiState.update { it.copy(websiteInput = saved.lastTargetUrl) }
            }
        }
    }

    fun updateWebsiteInput(url: String) {
        _uiState.update { it.copy(websiteInput = url) }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(actionMessage = null, actionError = null) }
    }

    fun startMonitoring(context: Context) {
        val currentTarget = _uiState.value.websiteInput.trim()
        if (currentTarget.isBlank()) {
            _uiState.update { it.copy(actionError = "Enter an authorized HTTPS target URL before starting.") }
            return
        }
        viewModelScope.launch {
            val currentSettings = app.settingsRepository.getCurrentSettings()
            app.settingsRepository.updateLastTargetUrl(currentTarget)
            val result = app.executionEngine.start(currentTarget, currentSettings.intervalSeconds)
            result.onSuccess {
                if (currentSettings.foregroundNotificationEnabled) {
                    runCatching { CyberDefenseForegroundService.start(context) }
                }
                _uiState.update { it.copy(actionMessage = "Engine started (${currentSettings.intervalSeconds}s interval).", actionError = null) }
            }.onFailure { err ->
                _uiState.update { it.copy(actionError = err.message ?: "Failed to start engine.") }
            }
        }
    }

    fun pauseMonitoring() {
        viewModelScope.launch {
            app.executionEngine.pause()
                .onSuccess { _uiState.update { it.copy(actionMessage = "Engine paused.", actionError = null) } }
                .onFailure { err -> _uiState.update { it.copy(actionError = err.message) } }
        }
    }

    fun resumeMonitoring() {
        viewModelScope.launch {
            app.executionEngine.resume()
                .onSuccess { _uiState.update { it.copy(actionMessage = "Engine resumed.", actionError = null) } }
                .onFailure { err -> _uiState.update { it.copy(actionError = err.message) } }
        }
    }

    fun stopMonitoring(context: Context) {
        viewModelScope.launch {
            app.executionEngine.stop("Stopped by user")
            runCatching { CyberDefenseForegroundService.stop(context) }
            _uiState.update { it.copy(actionMessage = "Engine stopped.", actionError = null) }
        }
    }

    fun runSingleWebsiteScan() {
        val url = _uiState.value.websiteInput.trim()
        if (_uiState.value.websiteScanning) return
        viewModelScope.launch {
            _uiState.update { it.copy(websiteScanning = true, actionError = null) }
            app.settingsRepository.updateLastTargetUrl(url)
            val report = app.websiteScanner.scan(url)
            val id = app.scanRepository.saveScanReport(report)
            val saved = report.copy(id = id)
            _uiState.update {
                it.copy(
                    websiteScanning = false,
                    latestWebsiteReport = saved,
                    selectedAiReport = saved,
                    actionMessage = "Website scan saved."
                )
            }
        }
    }

    fun analyzeApkUri(uri: Uri, displayName: String) {
        if (_uiState.value.apkScanning) return
        viewModelScope.launch {
            _uiState.update { it.copy(apkScanning = true, actionError = null) }
            val report = app.apkAnalyzer.analyzeFromUri(uri, displayName)
            val id = app.scanRepository.saveScanReport(report)
            val saved = report.copy(id = id)
            _uiState.update {
                it.copy(
                    apkScanning = false,
                    latestApkReport = saved,
                    selectedAiReport = saved,
                    actionMessage = "APK analysis completed and saved."
                )
            }
        }
    }

    fun analyzeSourceUri(context: Context, uri: Uri, displayName: String) {
        if (_uiState.value.sourceScanning) return
        viewModelScope.launch {
            _uiState.update { it.copy(sourceScanning = true, actionError = null) }
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
            }
            if (text == null) {
                _uiState.update {
                    it.copy(sourceScanning = false, actionError = "Unable to read selected source file.")
                }
                return@launch
            }
            val report = withContext(Dispatchers.Default) {
                app.sourceCodeAnalyzer.analyzeSource(displayName, text)
            }
            val id = app.scanRepository.saveScanReport(report)
            val saved = report.copy(id = id)
            _uiState.update {
                it.copy(
                    sourceScanning = false,
                    latestSourceReport = saved,
                    selectedAiReport = saved,
                    actionMessage = "Source code scan completed."
                )
            }
        }
    }

    fun analyzeSourceSnippet(fileName: String, content: String) {
        if (_uiState.value.sourceScanning) return
        if (content.isBlank()) {
            _uiState.update { it.copy(actionError = "Paste source code or import a file first.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(sourceScanning = true, actionError = null) }
            val report = withContext(Dispatchers.Default) {
                app.sourceCodeAnalyzer.analyzeSource(fileName.ifBlank { "snippet.kt" }, content)
            }
            val id = app.scanRepository.saveScanReport(report)
            val saved = report.copy(id = id)
            _uiState.update {
                it.copy(
                    sourceScanning = false,
                    latestSourceReport = saved,
                    selectedAiReport = saved,
                    actionMessage = "Snippet analyzed."
                )
            }
        }
    }

    fun runAiSummary(report: ScanReport) {
        viewModelScope.launch {
            val result = app.aiAnalystEngine.analyzeReport(report)
            _uiState.update {
                it.copy(
                    selectedAiReport = report,
                    latestAiAnalysis = result,
                    actionMessage = "Local summary generated."
                )
            }
        }
    }

    fun updateInterval(seconds: Int, isCustom: Boolean) {
        if (!AppSettings.isValidInterval(seconds)) {
            _uiState.update {
                it.copy(actionError = "Interval must be ${AppSettings.MIN_INTERVAL_SECONDS}–${AppSettings.MAX_INTERVAL_SECONDS}s.")
            }
            return
        }
        viewModelScope.launch {
            app.settingsRepository.updateInterval(seconds, isCustom)
            app.executionEngine.updateInterval(seconds)
            _uiState.update { it.copy(actionMessage = "Interval updated to ${seconds}s.", actionError = null) }
        }
    }

    fun updateForegroundNotification(enabled: Boolean) {
        viewModelScope.launch {
            app.settingsRepository.updateForegroundNotificationEnabled(enabled)
        }
    }

    fun saveExternalToolEndpoint(type: ExternalToolType, endpointUrl: String) {
        viewModelScope.launch {
            app.externalToolRepository.saveToolEndpoint(type, endpointUrl)
            _uiState.update { it.copy(actionMessage = "${type.displayName} endpoint updated.") }
        }
    }

    fun updateAiConfig(endpoint: String, model: String) {
        viewModelScope.launch {
            app.settingsRepository.updateAiConfig(endpoint, model)
            _uiState.update { it.copy(actionMessage = "AI endpoint settings saved.") }
        }
    }

    fun deleteScan(id: Long) {
        viewModelScope.launch {
            app.scanRepository.deleteScan(id)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            app.scanRepository.clearHistory()
            _uiState.update { it.copy(actionMessage = "Scan history cleared.") }
        }
    }
}

class SuiteViewModelFactory(private val app: AHCyberDefenseApp) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SuiteViewModel::class.java)) {
            return SuiteViewModel(app) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
