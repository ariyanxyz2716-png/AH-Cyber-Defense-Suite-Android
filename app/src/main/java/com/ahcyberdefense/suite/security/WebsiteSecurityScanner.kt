package com.ahcyberdefense.suite.security

import com.ahcyberdefense.suite.domain.model.ExecutionStatus
import com.ahcyberdefense.suite.domain.model.ScanReport
import com.ahcyberdefense.suite.domain.model.ScanType
import com.ahcyberdefense.suite.domain.model.SecurityFinding
import com.ahcyberdefense.suite.domain.model.Severity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.HttpsURLConnection

/**
 * Pure JVM helper for URL validation so unit tests can execute without Android framework.
 */
object WebsiteUrlValidator {
    sealed class ValidationResult {
        data class Valid(val normalizedUrl: String, val host: String, val scheme: String) : ValidationResult()
        data class Invalid(val reason: String) : ValidationResult()
    }

    fun validate(rawInput: String): ValidationResult {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult.Invalid("Target URL cannot be empty.")
        }
        val candidate = if (trimmed.contains("://")) trimmed else "https://$trimmed"
        return try {
            val uri = URI(candidate)
            val scheme = uri.scheme?.lowercase() ?: ""
            val host = uri.host?.lowercase() ?: ""
            when {
                scheme != "https" && scheme != "http" ->
                    ValidationResult.Invalid("Only http:// and https:// URLs are supported.")
                host.isBlank() || !host.contains(".") && host != "localhost" ->
                    ValidationResult.Invalid("Enter a valid domain name (e.g., https://example.com).")
                trimmed.any { it.isWhitespace() } ->
                    ValidationResult.Invalid("URL must not contain whitespace.")
                else -> ValidationResult.Valid(uri.toString(), host, scheme)
            }
        } catch (ex: Exception) {
            ValidationResult.Invalid("Malformed URL: ${ex.message ?: "invalid syntax"}")
        }
    }
}

/**
 * Performs defensive, non-destructive configuration checks against an authorized URL:
 * - URL syntax validation
 * - HTTPS availability
 * - TLS certificate inspection (issuer, subject, expiry, protocol, cipher)
 * - Security response header inspection (HSTS, CSP, X-Content-Type-Options, X-Frame-Options,
 *   Referrer-Policy, Permissions-Policy, Server header disclosure)
 */
class WebsiteSecurityScanner {

    suspend fun scan(rawUrl: String): ScanReport = withContext(Dispatchers.IO) {
        val startedMs = System.currentTimeMillis()
        val validation = WebsiteUrlValidator.validate(rawUrl)
        if (validation is WebsiteUrlValidator.ValidationResult.Invalid) {
            return@withContext ScanReport(
                scanType = ScanType.WEBSITE,
                target = rawUrl.trim(),
                status = ExecutionStatus.ERROR,
                summary = validation.reason,
                timestampEpochMs = startedMs,
                durationMs = (System.currentTimeMillis() - startedMs).coerceAtLeast(0L),
                findings = listOf(
                    SecurityFinding(
                        title = "Invalid Target URL",
                        severity = Severity.INFO,
                        description = validation.reason,
                        evidence = rawUrl.trim(),
                        remediation = "Provide a valid authorized HTTPS URL such as https://example.com.",
                        category = "Input Validation"
                    )
                )
            )
        }

        val valid = validation as WebsiteUrlValidator.ValidationResult.Valid
        val findings = mutableListOf<SecurityFinding>()
        var status = ExecutionStatus.COMPLETED
        var summary: String

        if (valid.scheme == "http") {
            findings += SecurityFinding(
                title = "Plaintext HTTP Scheme Specified",
                severity = Severity.HIGH,
                description = "Target URL uses unencrypted HTTP instead of HTTPS.",
                evidence = valid.normalizedUrl,
                remediation = "Serve the site over HTTPS with a valid TLS certificate and redirect HTTP to HTTPS.",
                category = "Transport Security"
            )
        }

        var connection: HttpURLConnection? = null
        try {
            val url = URL(valid.normalizedUrl)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                instanceFollowRedirects = true
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("User-Agent", "AHCyberDefenseSuite/1.0 (Authorized Defensive Check)")
            }

            var code = connection.responseCode
            // Fallback to GET if HEAD is disallowed
            if (code == HttpURLConnection.HTTP_BAD_METHOD || code == HttpURLConnection.HTTP_NOT_IMPLEMENTED) {
                connection.disconnect()
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = true
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    setRequestProperty("User-Agent", "AHCyberDefenseSuite/1.0 (Authorized Defensive Check)")
                }
                code = connection.responseCode
            }

            val headers = connection.headerFields
                .filterKeys { it != null }
                .entries
                .associate { (k, v) -> k.lowercase() to v.joinToString("; ") }

            if (connection is HttpsURLConnection) {
                inspectTls(connection, findings)
            } else {
                findings += SecurityFinding(
                    title = "HTTPS Not Active on Final Connection",
                    severity = Severity.HIGH,
                    description = "The final connection did not negotiate TLS encryption.",
                    evidence = connection.url.toString(),
                    remediation = "Enable TLS 1.2/1.3 and enforce HTTPS redirects.",
                    category = "Transport Security"
                )
            }

            inspectSecurityHeaders(headers, findings)
            summary = "HTTP $code from ${valid.host} — ${findings.size} finding(s) recorded."
        } catch (ex: Exception) {
            status = ExecutionStatus.ERROR
            summary = "Connection failed for ${valid.host}: ${ex.message ?: ex::class.java.simpleName}"
            findings += SecurityFinding(
                title = "Target Connection Error",
                severity = Severity.INFO,
                description = "Could not complete authorized defensive check.",
                evidence = ex.message ?: ex::class.java.simpleName,
                remediation = "Verify internet connectivity, DNS resolution, and target reachability.",
                category = "Connectivity"
            )
        } finally {
            connection?.disconnect()
        }

        ScanReport(
            scanType = ScanType.WEBSITE,
            target = valid.normalizedUrl,
            status = status,
            summary = summary,
            timestampEpochMs = startedMs,
            durationMs = (System.currentTimeMillis() - startedMs).coerceAtLeast(0L),
            findings = findings
        )
    }

    private fun inspectTls(conn: HttpsURLConnection, findings: MutableList<SecurityFinding>) {
        val cipher = conn.cipherSuite ?: "Unknown"
        val certs = runCatching { conn.serverCertificates }.getOrNull()
        val leaf = certs?.firstOrNull() as? X509Certificate

        if (leaf == null) {
            findings += SecurityFinding(
                title = "TLS Certificate Metadata Unavailable",
                severity = Severity.INFO,
                description = "Server certificate details could not be read from the connection.",
                evidence = "Cipher: $cipher",
                remediation = "Inspect certificate chain directly using an authorized TLS audit tool.",
                category = "TLS Certificate"
            )
            return
        }

        val now = System.currentTimeMillis()
        val daysRemaining = TimeUnit.MILLISECONDS.toDays(leaf.notAfter.time - now)
        val issuer = leaf.issuerX500Principal?.name ?: "Unknown issuer"
        val subject = leaf.subjectX500Principal?.name ?: "Unknown subject"

        if (daysRemaining < 0) {
            findings += SecurityFinding(
                title = "TLS Certificate Expired",
                severity = Severity.CRITICAL,
                description = "The server certificate expired ${-daysRemaining} day(s) ago.",
                evidence = "Subject: $subject | Expired: ${leaf.notAfter}",
                remediation = "Renew and deploy a valid TLS certificate immediately.",
                category = "TLS Certificate"
            )
        } else if (daysRemaining < 30) {
            findings += SecurityFinding(
                title = "TLS Certificate Expiring Soon",
                severity = Severity.MEDIUM,
                description = "The server certificate expires in $daysRemaining day(s).",
                evidence = "Subject: $subject | Expires: ${leaf.notAfter}",
                remediation = "Renew the certificate and consider automated renewal.",
                category = "TLS Certificate"
            )
        } else {
            findings += SecurityFinding(
                title = "Valid TLS Certificate Detected",
                severity = Severity.INFO,
                description = "Certificate is valid with $daysRemaining day(s) remaining.",
                evidence = "Issuer: $issuer | Cipher: $cipher",
                remediation = "Continue monitoring certificate expiration.",
                category = "TLS Certificate"
            )
        }
    }

    private fun inspectSecurityHeaders(
        headers: Map<String, String>,
        findings: MutableList<SecurityFinding>
    ) {
        if (!headers.containsKey("strict-transport-security")) {
            findings += SecurityFinding(
                title = "Missing Strict-Transport-Security (HSTS)",
                severity = Severity.MEDIUM,
                description = "HSTS header is absent, increasing risk of protocol downgrade attacks.",
                evidence = "Header 'Strict-Transport-Security' not present",
                remediation = "Add 'Strict-Transport-Security: max-age=31536000; includeSubDomains'.",
                category = "Security Headers"
            )
        }
        if (!headers.containsKey("content-security-policy")) {
            findings += SecurityFinding(
                title = "Missing Content-Security-Policy (CSP)",
                severity = Severity.MEDIUM,
                description = "No CSP header found to restrict script, style, and resource origins.",
                evidence = "Header 'Content-Security-Policy' not present",
                remediation = "Define a least-privilege Content-Security-Policy header.",
                category = "Security Headers"
            )
        }
        if (!headers.containsKey("x-content-type-options")) {
            findings += SecurityFinding(
                title = "Missing X-Content-Type-Options",
                severity = Severity.LOW,
                description = "Browser MIME-type sniffing protection header is missing.",
                evidence = "Header 'X-Content-Type-Options' not present",
                remediation = "Add 'X-Content-Type-Options: nosniff'.",
                category = "Security Headers"
            )
        }
        if (!headers.containsKey("x-frame-options") &&
            headers["content-security-policy"]?.contains("frame-ancestors", ignoreCase = true) != true
        ) {
            findings += SecurityFinding(
                title = "Missing Clickjacking Protection",
                severity = Severity.LOW,
                description = "Neither X-Frame-Options nor CSP frame-ancestors directive was detected.",
                evidence = "Header 'X-Frame-Options' not present",
                remediation = "Add 'X-Frame-Options: DENY' (or CSP frame-ancestors).",
                category = "Security Headers"
            )
        }
        if (!headers.containsKey("referrer-policy")) {
            findings += SecurityFinding(
                title = "Missing Referrer-Policy",
                severity = Severity.LOW,
                description = "Referrer-Policy header is not set; URL paths may leak to third parties.",
                evidence = "Header 'Referrer-Policy' not present",
                remediation = "Add 'Referrer-Policy: strict-origin-when-cross-origin'.",
                category = "Security Headers"
            )
        }
        if (!headers.containsKey("permissions-policy")) {
            findings += SecurityFinding(
                title = "Missing Permissions-Policy",
                severity = Severity.INFO,
                description = "Permissions-Policy header is absent for restricting browser APIs.",
                evidence = "Header 'Permissions-Policy' not present",
                remediation = "Define a restrictive Permissions-Policy header where appropriate.",
                category = "Security Headers"
            )
        }
        val server = headers["server"]
        if (!server.isNullOrBlank()) {
            findings += SecurityFinding(
                title = "Server Header Version Disclosure",
                severity = Severity.INFO,
                description = "Server response header reveals software metadata.",
                evidence = "Server: $server",
                remediation = "Consider minimizing server banner version details.",
                category = "Information Disclosure"
            )
        }
    }
}
