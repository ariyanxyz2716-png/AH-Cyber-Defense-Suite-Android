package com.ahcyberdefense.suite.domain.model

enum class ScanType(val displayName: String) {
    WEBSITE("Website Security"),
    APK("APK Analyzer"),
    SOURCE_CODE("Source Code Analyzer")
}

enum class Severity(val label: String, val weight: Int) {
    CRITICAL("Critical", 4),
    HIGH("High", 3),
    MEDIUM("Medium", 2),
    LOW("Low", 1),
    INFO("Info", 0)
}

enum class ExecutionStatus(val label: String) {
    IDLE("Idle"),
    STARTING("Starting"),
    RUNNING("Running"),
    PAUSED("Paused"),
    STOPPING("Stopping"),
    COMPLETED("Completed"),
    ERROR("Error")
}

enum class ExternalToolType(
    val displayName: String,
    val category: String,
    val requiresHostServer: Boolean,
    val description: String
) {
    MOBSF(
        displayName = "MobSF",
        category = "Mobile Security",
        requiresHostServer = true,
        description = "Mobile Security Framework for automated static/dynamic APK analysis on an authorized host."
    ),
    OWASP_ZAP(
        displayName = "OWASP ZAP",
        category = "Web DAST",
        requiresHostServer = true,
        description = "Authorized web application security proxy/scanner running on a remote machine."
    ),
    NUCLEI(
        displayName = "Nuclei",
        category = "Template Scanner",
        requiresHostServer = true,
        description = "Fast template-based vulnerability scanner executed on an authorized server."
    ),
    SEMGREP(
        displayName = "Semgrep",
        category = "SAST",
        requiresHostServer = true,
        description = "Semantic static code analysis engine for deep rule-based scanning."
    ),
    TRIVY(
        displayName = "Trivy",
        category = "SCA / Supply Chain",
        requiresHostServer = true,
        description = "Dependency, container, and configuration vulnerability scanner."
    ),
    GITLEAKS(
        displayName = "Gitleaks",
        category = "Secret Scanning",
        requiresHostServer = true,
        description = "Git repository secret-detection engine for CI/host environments."
    )
}

enum class ExternalToolStatus(val label: String) {
    NOT_CONFIGURED("Not Configured"),
    CONNECTED("Connected"),
    READY("Ready"),
    ERROR("Error")
}

enum class IntervalPreset(val seconds: Int, val label: String) {
    SEC_15(15, "15s"),
    SEC_30(30, "30s"),
    SEC_60(60, "60s")
}

data class SecurityFinding(
    val id: Long = 0L,
    val scanId: Long = 0L,
    val title: String,
    val severity: Severity,
    val description: String,
    val evidence: String,
    val remediation: String,
    val category: String,
    val timestampEpochMs: Long = System.currentTimeMillis()
)

data class ScanReport(
    val id: Long = 0L,
    val scanType: ScanType,
    val target: String,
    val status: ExecutionStatus,
    val summary: String,
    val timestampEpochMs: Long,
    val durationMs: Long,
    val findings: List<SecurityFinding> = emptyList()
) {
    val criticalCount: Int get() = findings.count { it.severity == Severity.CRITICAL }
    val highCount: Int get() = findings.count { it.severity == Severity.HIGH }
    val mediumCount: Int get() = findings.count { it.severity == Severity.MEDIUM }
    val lowCount: Int get() = findings.count { it.severity == Severity.LOW }
    val infoCount: Int get() = findings.count { it.severity == Severity.INFO }

    val highestSeverity: Severity
        get() = findings.maxByOrNull { it.severity.weight }?.severity ?: Severity.INFO
}

data class ExternalToolDescriptor(
    val type: ExternalToolType,
    val status: ExternalToolStatus = ExternalToolStatus.NOT_CONFIGURED,
    val endpointUrl: String = "",
    val lastCheckedEpochMs: Long? = null,
    val statusMessage: String = "Configure an authorized remote server endpoint to enable."
)

data class AppSettings(
    val intervalSeconds: Int = 15,
    val isCustomInterval: Boolean = false,
    val lastTargetUrl: String = "",
    val foregroundNotificationEnabled: Boolean = true,
    val aiEndpointUrl: String = "",
    val aiModelName: String = "",
    val safeAuthorizedModeOnly: Boolean = true
) {
    companion object {
        // Minimum monitoring interval: 15s. Shorter intervals would hammer
        // the target with repeated requests, so the engine refuses them.
        const val MIN_INTERVAL_SECONDS = 15
        const val MAX_INTERVAL_SECONDS = 3600

        fun isValidInterval(seconds: Int): Boolean =
            seconds in MIN_INTERVAL_SECONDS..MAX_INTERVAL_SECONDS
    }
}

data class ExecutionEngineState(
    val status: ExecutionStatus = ExecutionStatus.IDLE,
    val intervalSeconds: Int = 15,
    val cycleCount: Long = 0L,
    val activeTarget: String = "",
    val remainingMsToNextTick: Long = 0L,
    val lastExecutionEpochMs: Long? = null,
    val lastCycleDurationMs: Long = 0L,
    val lastErrorMessage: String? = null,
    val isOperationInFlight: Boolean = false,
    val lastActionFeedback: String? = null
) {
    val isRunning: Boolean get() = status == ExecutionStatus.RUNNING
    val isPaused: Boolean get() = status == ExecutionStatus.PAUSED
    val isActive: Boolean get() = isRunning || isPaused || status == ExecutionStatus.STARTING
}

data class AiAnalysisResult(
    val isLocalRuleBased: Boolean,
    val providerLabel: String,
    val riskOverview: String,
    val prioritizedActions: List<String>,
    val markdownReport: String,
    val generatedAtEpochMs: Long
)
