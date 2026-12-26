package com.ahcyberdefense.suite.security

import com.ahcyberdefense.suite.domain.model.ExecutionStatus
import com.ahcyberdefense.suite.domain.model.ScanReport
import com.ahcyberdefense.suite.domain.model.ScanType
import com.ahcyberdefense.suite.domain.model.SecurityFinding
import com.ahcyberdefense.suite.domain.model.Severity

/**
 * Pure JVM static pattern scanner for defensive source code inspection.
 * Detects common insecure coding patterns and hardcoded secret patterns locally.
 */
class SourceCodeAnalyzer {

    private data class Rule(
        val id: String,
        val title: String,
        val severity: Severity,
        val category: String,
        val regex: Regex,
        val description: String,
        val remediation: String
    )

    private val rules = listOf(
        Rule(
            id = "SEC-001",
            title = "Potential Hardcoded Secret / API Key",
            severity = Severity.CRITICAL,
            category = "Hardcoded Secrets",
            regex = Regex("""(?i)(api[_-]?key|secret[_-]?key|access[_-]?token|password|private[_-]?key)\s*[:=]\s*["'][A-Za-z0-9_\-./+=]{8,}["']"""),
            description = "Literal credential or API key appears directly in source code.",
            remediation = "Move secrets to secure environment variables, backend vaults, or Android Keystore."
        ),
        Rule(
            id = "SEC-002",
            title = "Potential Cloud Access Key Prefix",
            severity = Severity.CRITICAL,
            category = "Hardcoded Secrets",
            regex = Regex("""(AKIA[0-9A-Z]{16}|AIza[0-9A-Za-z\-_]{35}|ghp_[0-9A-Za-z]{30,})"""),
            description = "Known cloud or Git provider token pattern detected.",
            remediation = "Revoke and rotate the credential immediately; never commit keys to source control."
        ),
        Rule(
            id = "CRYPTO-001",
            title = "Weak Hash Algorithm (MD5 / SHA-1)",
            severity = Severity.MEDIUM,
            category = "Cryptography",
            regex = Regex("""(?i)MessageDigest\.getInstance\(\s*["'](MD5|SHA-1|SHA1)["']\s*\)"""),
            description = "MD5 and SHA-1 are vulnerable to collision attacks.",
            remediation = "Use SHA-256 or SHA-512 for digests, and Argon2/scrypt/PBKDF2 for passwords."
        ),
        Rule(
            id = "CRYPTO-002",
            title = "Insecure AES ECB Cipher Mode",
            severity = Severity.HIGH,
            category = "Cryptography",
            regex = Regex("""(?i)Cipher\.getInstance\(\s*["']AES/ECB/"""),
            description = "ECB mode leaks identical plaintext block patterns.",
            remediation = "Use AES/GCM/NoPadding with a unique random IV per encryption."
        ),
        Rule(
            id = "TLS-001",
            title = "Permissive TrustManager / TLS Bypass",
            severity = Severity.CRITICAL,
            category = "Transport Security",
            regex = Regex("""(?i)(X509TrustManager|ALLOW_ALL_HOSTNAME_VERIFIER|TrustAllCerts)"""),
            description = "Custom trust managers or hostname verifiers can disable TLS certificate validation.",
            remediation = "Use standard platform TLS validation and proper certificate pinning if needed."
        ),
        Rule(
            id = "NET-001",
            title = "Cleartext Traffic Enabled in Manifest/Config",
            severity = Severity.HIGH,
            category = "Network Security",
            regex = Regex("""usesCleartextTraffic\s*=\s*["']true["']"""),
            description = "Allows unencrypted HTTP requests which expose data in transit.",
            remediation = "Set android:usesCleartextTraffic=\"false\" and enforce HTTPS."
        ),
        Rule(
            id = "WV-001",
            title = "WebView JavaScript Enabled",
            severity = Severity.MEDIUM,
            category = "WebView Security",
            regex = Regex("""javaScriptEnabled\s*=\s*true|setJavaScriptEnabled\(\s*true\s*\)"""),
            description = "Enabling JavaScript in WebView expands XSS attack surface if untrusted content loads.",
            remediation = "Disable JavaScript when unneeded, validate allowed hosts, and avoid unsafe JS bridges."
        ),
        Rule(
            id = "SQL-001",
            title = "Potential Raw SQL String Concatenation",
            severity = Severity.HIGH,
            category = "Injection",
            regex = Regex("""(?i)(rawQuery|execSQL)\s*\([^)]*(\+|\$)"""),
            description = "String concatenation in SQL queries may allow SQL injection.",
            remediation = "Use parameterized Room queries or bound selection arguments."
        ),
        Rule(
            id = "LOG-001",
            title = "Debug Log Statement Potentially Exposing Data",
            severity = Severity.LOW,
            category = "Information Disclosure",
            regex = Regex("""Log\.(d|v|i)\s*\([^)]*(?i)(token|password|secret|key|auth)"""),
            description = "Debug logs referencing sensitive variable names may leak data in Logcat.",
            remediation = "Remove sensitive logging before release builds."
        )
    )

    fun analyzeSource(fileName: String, content: String): ScanReport {
        val startedMs = System.currentTimeMillis()
        val findings = mutableListOf<SecurityFinding>()
        val lines = content.lines()

        lines.forEachIndexed { index, rawLine ->
            val lineNumber = index + 1
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) return@forEachIndexed

            for (rule in rules) {
                if (rule.regex.containsMatchIn(rawLine)) {
                    val safeEvidence = "Line $lineNumber: ${redactPotentialSecret(trimmed).take(120)}"
                    findings += SecurityFinding(
                        title = "${rule.title} (${rule.id})",
                        severity = rule.severity,
                        description = rule.description,
                        evidence = safeEvidence,
                        remediation = rule.remediation,
                        category = rule.category
                    )
                }
            }
        }

        val durationMs = (System.currentTimeMillis() - startedMs).coerceAtLeast(0L)
        return ScanReport(
            scanType = ScanType.SOURCE_CODE,
            target = fileName,
            status = ExecutionStatus.COMPLETED,
            summary = "Scanned ${lines.size} line(s) in $fileName — ${findings.size} finding(s) flagged.",
            timestampEpochMs = startedMs,
            durationMs = durationMs,
            findings = findings
        )
    }

    private fun redactPotentialSecret(line: String): String =
        line.replace(Regex("""(["'])[A-Za-z0-9_\-./+=]{12,}(["'])""")) { match ->
            val quote = match.groupValues[1]
            "${quote}[REDACTED_PREVIEW]${quote}"
        }
}
