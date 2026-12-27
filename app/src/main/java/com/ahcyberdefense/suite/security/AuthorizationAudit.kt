package com.ahcyberdefense.suite.security

import com.ahcyberdefense.suite.domain.repository.AuditRepository

/**
 * Writes persistent authorization audit records. Every authorization
 * decision and every scan/monitoring start goes through here so the
 * user can later see exactly what was authorized and when.
 */
class AuthorizationAudit(private val auditRepository: AuditRepository) {

    suspend fun record(action: String, target: String) {
        val cleanTarget = TargetScopeManager.normalizeUrl(target) ?: target.trim()
        auditRepository.record(action, cleanTarget)
    }

    suspend fun recordDecision(decision: TargetScopeManager.ScopeDecision, rawTarget: String) {
        val action = TargetScopeManager.auditActionFor(decision)
        record(action, rawTarget)
    }

    companion object {
        const val ACTION_TARGET_AUTHORIZED = "TARGET_AUTHORIZED"
        const val ACTION_TARGET_AUTHORIZATION_DENIED = "TARGET_AUTHORIZATION_DENIED"
        const val ACTION_TARGET_REVOKED = "TARGET_REVOKED"
        const val ACTION_MONITORING_STARTED = "MONITORING_STARTED"
        const val ACTION_MONITORING_STARTED_UNAUTHORIZED = "MONITORING_STARTED_UNAUTHORIZED"
        const val ACTION_MONITORING_STOPPED = "MONITORING_STOPPED"
        const val ACTION_SCAN_STARTED = "SCAN_STARTED"
        const val ACTION_SAFE_MODE_DISABLED = "SAFE_MODE_DISABLED"
    }
}
