package com.ahcyberdefense.suite

import com.ahcyberdefense.suite.domain.model.Severity
import com.ahcyberdefense.suite.security.SourceCodeAnalyzer
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceCodeAnalyzerTest {

    private val analyzer = SourceCodeAnalyzer()

    @Test
    fun detectsHardcodedSecretAndWeakCrypto() {
        val sample = """
            val apiKey = "super_secret_demo_key_123456"
            val digest = MessageDigest.getInstance("MD5")
            val query = db.rawQuery("SELECT * FROM users WHERE name = " + userInput, null)
        """.trimIndent()

        val report = analyzer.analyzeSource("Demo.kt", sample)
        assertTrue(report.findings.any { it.severity == Severity.CRITICAL })
        assertTrue(report.findings.any { it.category == "Cryptography" })
        assertTrue(report.findings.any { it.category == "Injection" })
    }

    @Test
    fun cleanCode_reportsZeroFindings() {
        val sample = """
            fun greet(name: String): String = "Hello, " + name
        """.trimIndent()

        val report = analyzer.analyzeSource("Clean.kt", sample)
        assertTrue(report.findings.isEmpty())
    }
}
