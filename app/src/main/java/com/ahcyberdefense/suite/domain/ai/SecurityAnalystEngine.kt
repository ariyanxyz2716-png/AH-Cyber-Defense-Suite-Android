package com.ahcyberdefense.suite.domain.ai

import com.ahcyberdefense.suite.domain.model.AiAnalysisResult
import com.ahcyberdefense.suite.domain.model.ScanReport
import com.ahcyberdefense.suite.domain.model.Severity

/**
 * AI-ready contract. Local fallback performs deterministic rule-based
 * summarization with zero hardcoded fake AI answers or API keys.
 */
interface SecurityAnalystEngine {
    suspend fun analyzeReport(report: ScanReport): AiAnalysisResult
}

class LocalRuleBasedAnalystEngine : SecurityAnalystEngine {
    override suspend fun analyzeReport(report: ScanReport): AiAnalysisResult {
        val findings = report.findings.sortedByDescending { it.severity.weight }
        val overview = if (findings.isEmpty()) {
            "No findings were flagged by the local defensive checks on ${report.target}. " +
                "Because local checks cover baseline hygiene only, this does not guarantee zero vulnerabilities."
        } else {
            val highest = findings.first().severity.label
            "Local inspection of ${report.target} recorded ${findings.size} finding(s) " +
                "(Critical: ${report.criticalCount}, High: ${report.highCount}, " +
                "Medium: ${report.mediumCount}, Low: ${report.lowCount}, Info: ${report.infoCount}). " +
                "Highest severity observed: $highest."
        }

        val actions = if (findings.isEmpty()) {
            listOf(
                "Maintain regular authorized configuration audits.",
                "Connect an external tool (e.g., OWASP ZAP, MobSF, or Semgrep) on an authorized host for deeper analysis."
            )
        } else {
            findings.take(5).map { finding ->
                "[${finding.severity.label}] ${finding.title}: ${finding.remediation}"
            }
        }

        val markdown = buildString {
            appendLine("# Security Report — ${report.scanType.displayName}")
            appendLine("- **Target:** ${report.target}")
            appendLine("- **Status:** ${report.status.label}")
            appendLine("- **Duration:** ${report.durationMs} ms")
            appendLine("- **Engine:** Local Rule-Based Summarizer (No AI API key configured)")
            appendLine()
            appendLine("## Risk Overview")
            appendLine(overview)
            appendLine()
            appendLine("## Findings (${findings.size})")
            if (findings.isEmpty()) {
                appendLine("No local findings recorded.")
            } else {
                findings.forEachIndexed { idx, f ->
                    appendLine("${idx + 1}. **[${f.severity.label}] ${f.title}** (${f.category})")
                    appendLine("   - Description: ${f.description}")
                    appendLine("   - Evidence: `${f.evidence}`")
                    appendLine("   - Remediation: ${f.remediation}")
                }
            }
        }

        return AiAnalysisResult(
            isLocalRuleBased = true,
            providerLabel = "Local Rule-Based Summary (Offline)",
            riskOverview = overview,
            prioritizedActions = actions,
            markdownReport = markdown,
            generatedAtEpochMs = System.currentTimeMillis()
        )
    }
}
