package com.ahcyberdefense.suite.domain.external

import com.ahcyberdefense.suite.domain.model.ExternalToolDescriptor
import com.ahcyberdefense.suite.domain.model.ExternalToolStatus
import com.ahcyberdefense.suite.domain.model.ExternalToolType

/**
 * Modular contract for external defensive security tools that run on an
 * authorized computer or server (NOT locally inside Android).
 */
interface ExternalToolConnector {
    val toolType: ExternalToolType
    suspend fun validateConfiguration(endpointUrl: String): ExternalToolDescriptor
    suspend fun probeHealth(endpointUrl: String): ExternalToolDescriptor
}

/**
 * Safe placeholder connector for MobSF, OWASP ZAP, Nuclei, Semgrep, Trivy, and Gitleaks.
 * Validates URL format without pretending to run these engines locally on-device.
 */
class RemoteToolAdapterStub(
    override val toolType: ExternalToolType
) : ExternalToolConnector {

    override suspend fun validateConfiguration(endpointUrl: String): ExternalToolDescriptor {
        val trimmed = endpointUrl.trim()
        if (trimmed.isEmpty()) {
            return ExternalToolDescriptor(
                type = toolType,
                status = ExternalToolStatus.NOT_CONFIGURED,
                endpointUrl = "",
                lastCheckedEpochMs = System.currentTimeMillis(),
                statusMessage = "Not configured. Enter an authorized HTTPS endpoint hosted separately."
            )
        }
        val validScheme = trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        return if (validScheme) {
            ExternalToolDescriptor(
                type = toolType,
                status = ExternalToolStatus.READY,
                endpointUrl = trimmed,
                lastCheckedEpochMs = System.currentTimeMillis(),
                statusMessage = "Endpoint syntax verified (adapter placeholder — live API sync not yet bound)."
            )
        } else {
            ExternalToolDescriptor(
                type = toolType,
                status = ExternalToolStatus.ERROR,
                endpointUrl = trimmed,
                lastCheckedEpochMs = System.currentTimeMillis(),
                statusMessage = "Invalid URL format. Include http:// or https://."
            )
        }
    }

    override suspend fun probeHealth(endpointUrl: String): ExternalToolDescriptor =
        validateConfiguration(endpointUrl)
}
