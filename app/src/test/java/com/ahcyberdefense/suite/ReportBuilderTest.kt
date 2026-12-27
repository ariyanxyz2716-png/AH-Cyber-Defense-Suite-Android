package com.ahcyberdefense.suite

import com.ahcyberdefense.suite.domain.model.ExecutionStatus
import com.ahcyberdefense.suite.domain.model.ScanReport
import com.ahcyberdefense.suite.domain.model.ScanType
import com.ahcyberdefense.suite.domain.model.SecurityFinding
import com.ahcyberdefense.suite.domain.model.Severity
import com.ahcyberdefense.suite.domain.report.FindingSignature
import com.ahcyberdefense.suite.domain.report.ReportBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportBuilderTest {

    private fun sampleReport() = ScanReport(
        scanType = ScanType.WEBSITE,
        target = "https://example.com",
        status = ExecutionStatus.COMPLETED,
        summary = "HTTP 200 from example.com — 2 finding(s) recorded.",
        timestampEpochMs = 1_700_000_000_000L,
        durationMs = 120L,
        findings = listOf(
            SecurityFinding(
                title = "Missing Content-Security-Policy (CSP)",
                severity = Severity.MEDIUM,
                description = "No CSP header found.",
                evidence = "Header 'Content-Security-Policy' not present",
                remediation = "Define a least-privilege Content-Security-Policy header.",
                category = "Security Headers"
            ),
            SecurityFinding(
                title = "Missing Strict-Transport-Security (HSTS)",
                severity = Severity.MEDIUM,
                description = "HSTS header is absent.",
                evidence = "Header 'Strict-Transport-Security' not present",
                remediation = "Add HSTS header.",
                category = "Security Headers"
            )
        )
    )

    @Test
    fun buildFromScan_usesTopFinding() {
        val report = ReportBuilder.buildFromScan(sampleReport())
        assertEquals("Missing Content-Security-Policy (CSP)", report.title)
        assertEquals(Severity.MEDIUM, report.severity)
        assertEquals("https://example.com", report.endpoint)
        assertEquals("Not retested", report.retestStatus)
        assertTrue(report.steps.contains("example.com"))
    }

    @Test
    fun buildFromScan_emptyFindings_hasFallback() {
        val report = ReportBuilder.buildFromScan(sampleReport().copy(findings = emptyList()))
        assertEquals("No findings recorded", report.title)
        assertEquals(Severity.INFO, report.severity)
    }

    @Test
    fun formatText_containsAllFields() {
        val text = ReportBuilder.formatText(ReportBuilder.buildFromScan(sampleReport()))
        assertTrue(text.contains("Missing Content-Security-Policy (CSP)"))
        assertTrue(text.contains("Medium"))
        assertTrue(text.contains("https://example.com"))
        assertTrue(text.contains("Recommended fix"))
        assertTrue(text.contains("Retest status: Not retested"))
    }

    @Test
    fun findingsSignature_isOrderIndependent() {
        val a = sampleReport().findings
        val b = a.reversed()
        assertEquals(FindingSignature.of(a), FindingSignature.of(b))
    }

    @Test
    fun findingsSignature_changesWhenFindingsChange() {
        val a = sampleReport().findings
        val changed = a + SecurityFinding(
            title = "New finding",
            severity = Severity.HIGH,
            description = "d",
            evidence = "e",
            remediation = "r",
            category = "c"
        )
        assertTrue(FindingSignature.of(a) != FindingSignature.of(changed))
        assertEquals("", FindingSignature.of(emptyList()))
    }
}
