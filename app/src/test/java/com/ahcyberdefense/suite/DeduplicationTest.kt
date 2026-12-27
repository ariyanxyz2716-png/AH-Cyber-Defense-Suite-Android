package com.ahcyberdefense.suite

import com.ahcyberdefense.suite.domain.model.SecurityFinding
import com.ahcyberdefense.suite.domain.model.Severity
import com.ahcyberdefense.suite.domain.report.FindingSignature
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** De-duplication: identical consecutive findings share one signature. */
class DeduplicationTest {

    private fun finding(title: String, severity: Severity) = SecurityFinding(
        title = title,
        severity = severity,
        description = "d",
        evidence = "e",
        remediation = "r",
        category = "c"
    )

    @Test
    fun identicalCycles_shareSignature() {
        val cycleA = listOf(finding("Missing CSP", Severity.MEDIUM), finding("Missing HSTS", Severity.MEDIUM))
        val cycleB = listOf(finding("Missing HSTS", Severity.MEDIUM), finding("Missing CSP", Severity.MEDIUM))
        assertEquals(FindingSignature.of(cycleA), FindingSignature.of(cycleB))
    }

    @Test
    fun changedFindings_changeSignature() {
        val before = listOf(finding("Missing CSP", Severity.MEDIUM))
        val after = listOf(finding("Missing CSP", Severity.MEDIUM), finding("TLS Certificate Expired", Severity.CRITICAL))
        assertNotEquals(FindingSignature.of(before), FindingSignature.of(after))
    }

    @Test
    fun emptyFindings_haveEmptySignature() {
        assertEquals("", FindingSignature.of(emptyList()))
    }
}
