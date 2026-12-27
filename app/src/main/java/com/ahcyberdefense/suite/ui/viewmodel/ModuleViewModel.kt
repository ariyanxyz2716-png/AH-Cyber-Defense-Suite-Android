package com.ahcyberdefense.suite.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ahcyberdefense.suite.AHCyberDefenseApp
import com.ahcyberdefense.suite.domain.model.AppSettings
import com.ahcyberdefense.suite.domain.model.AuditEntry
import com.ahcyberdefense.suite.domain.model.PlatformReport
import com.ahcyberdefense.suite.domain.model.ScanReport
import com.ahcyberdefense.suite.domain.model.ScopeTarget
import com.ahcyberdefense.suite.security.AuthorizationAudit
import com.ahcyberdefense.suite.security.TargetScopeManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Base ViewModel for platform modules (Increment 0).
 * Shares settings, scope targets, audit log, reports and history flows,
 * plus the authorization actions every module uses. [SuiteViewModel]
 * extends this so the existing screens keep working unchanged.
 */
open class ModuleViewModel(protected val app: AHCyberDefenseApp) : ViewModel() {

    val settings: StateFlow<AppSettings> = app.settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppSettings()
    )

    val scopeTargets: StateFlow<List<ScopeTarget>> = app.targetRepository.observeTargets().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val auditLog: StateFlow<List<AuditEntry>> = app.auditRepository.observeAudit().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val platformReports: StateFlow<List<PlatformReport>> = app.reportRepository.observeReports().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val scanHistory: StateFlow<List<ScanReport>> = app.scanRepository.observeScanHistory().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    protected val audit = AuthorizationAudit(app.auditRepository)

    /**
     * Authorize a target. Returns true only when the user confirmed and
     * the URL normalized cleanly. The decision is written to the audit log.
     */
    suspend fun authorizeTarget(name: String, rawUrl: String, confirmed: Boolean): Boolean {
        val decision = TargetScopeManager.authorize(rawUrl, confirmed)
        return when (decision) {
            is TargetScopeManager.ScopeDecision.Allowed -> {
                app.targetRepository.authorizeTarget(
                    name = name.trim().ifBlank { TargetScopeManager.hostOf(decision.normalizedUrl) ?: decision.normalizedUrl },
                    normalizedUrl = decision.normalizedUrl,
                    type = "website"
                )
                audit.record(AuthorizationAudit.ACTION_TARGET_AUTHORIZED, decision.normalizedUrl)
                true
            }
            is TargetScopeManager.ScopeDecision.Denied -> {
                audit.record(AuthorizationAudit.ACTION_TARGET_AUTHORIZATION_DENIED, rawUrl)
                false
            }
        }
    }

    fun revokeTarget(id: Long, normalizedUrl: String) {
        viewModelScope.launch {
            app.targetRepository.revokeTarget(id)
            audit.record(AuthorizationAudit.ACTION_TARGET_REVOKED, normalizedUrl)
        }
    }

    fun deletePlatformReport(id: Long) {
        viewModelScope.launch { app.reportRepository.deleteReport(id) }
    }
}
