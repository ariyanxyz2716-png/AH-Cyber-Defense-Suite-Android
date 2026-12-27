package com.ahcyberdefense.suite.security

import java.net.URI

/**
 * Target Scope Manager — pure Kotlin, no Android imports, fully unit-testable.
 *
 * Rules:
 * - A stored target URL never contains query parameters, fragments or user info.
 * - A URL alone never authorizes anything. Authorization needs an explicit
 *   user confirmation (the checkbox on the Authorize screen).
 * - Unauthorized targets cannot enter any scanning workflow: callers must
 *   check [canEnterWorkflow] before starting a scan or monitoring loop.
 */
object TargetScopeManager {

    sealed class ScopeDecision {
        data class Allowed(val normalizedUrl: String) : ScopeDecision()
        data class Denied(val reason: String) : ScopeDecision()
    }

    /**
     * Normalize a raw URL for storage: trim, default to https, lowercase the
     * scheme and host, drop query parameters, fragments and user info.
     * Returns null when the input is not a valid http/https URL.
     */
    fun normalizeUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.any { it.isWhitespace() }) return null
        val candidate = if (trimmed.contains("://")) trimmed else "https://$trimmed"
        return try {
            val uri = URI(candidate)
            val scheme = uri.scheme?.lowercase() ?: return null
            if (scheme != "https" && scheme != "http") return null
            val host = uri.host?.lowercase() ?: return null
            if (host.isBlank()) return null
            if (host != "localhost" && !host.contains(".")) return null
            val port = if (uri.port != -1) ":${uri.port}" else ""
            val path = uri.path?.takeIf { it.isNotBlank() } ?: ""
            "$scheme://$host$port$path"
        } catch (ex: Exception) {
            null
        }
    }

    fun isValidTarget(raw: String): Boolean = normalizeUrl(raw) != null

    fun hostOf(normalizedUrl: String): String? {
        return try {
            URI(normalizedUrl).host?.lowercase()
        } catch (ex: Exception) {
            null
        }
    }

    /**
     * Authorize a target. Only an explicit user confirmation authorizes it.
     * Safe Practice Mode does not block authorization itself — it is the
     * switch that enforces the gate in [canEnterWorkflow].
     */
    fun authorize(rawUrl: String, confirmed: Boolean): ScopeDecision {
        if (!confirmed) return ScopeDecision.Denied("confirmation required")
        val normalized = normalizeUrl(rawUrl) ?: return ScopeDecision.Denied("invalid URL")
        return ScopeDecision.Allowed(normalized)
    }

    /**
     * Gate for every scanning workflow. The caller passes the set of
     * normalized URLs the user has authorized (from the repository).
     * Safe Practice Mode ON (the default) means only authorized targets
     * may be scanned. If the user explicitly turns Safe Practice Mode OFF,
     * the gate is bypassed — the caller must write an audit entry for that.
     */
    fun canEnterWorkflow(
        rawUrl: String,
        authorizedUrls: Set<String>,
        safePracticeMode: Boolean
    ): ScopeDecision {
        val normalized = normalizeUrl(rawUrl) ?: return ScopeDecision.Denied("invalid URL")
        if (!safePracticeMode) return ScopeDecision.Allowed(normalized)
        if (!authorizedUrls.contains(normalized)) {
            return ScopeDecision.Denied("target not authorized")
        }
        return ScopeDecision.Allowed(normalized)
    }

    fun auditActionFor(decision: ScopeDecision): String = when (decision) {
        is ScopeDecision.Allowed -> "TARGET_AUTHORIZED"
        is ScopeDecision.Denied -> "TARGET_AUTHORIZATION_DENIED"
    }
}
