package com.ahcyberdefense.suite.domain.report

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.ahcyberdefense.suite.domain.model.PlatformReport
import com.ahcyberdefense.suite.domain.model.ScanReport
import com.ahcyberdefense.suite.domain.model.SecurityFinding
import com.ahcyberdefense.suite.domain.model.Severity
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Builds platform reports from real findings. Nothing is invented:
 * every field comes from an actual scan report. The text format is pure
 * Kotlin (unit-tested); the PDF export uses Android's PdfDocument API.
 */
object ReportBuilder {

    fun buildFromScan(
        report: ScanReport,
        module: String = "Web & API Security",
        generatedAtEpochMs: Long = System.currentTimeMillis()
    ): PlatformReport {
        val top = report.findings.maxByOrNull { it.severity.weight }
        val steps = buildString {
            append("1. Open the authorized target: ${report.target}\n")
            append("2. Run the ${report.scanType.displayName} check from the app.\n")
            append("3. Open the saved scan report in History and review the findings.\n")
            append("4. Apply the recommended fix, then re-run the same check to verify.")
        }
        return PlatformReport(
            module = module,
            title = top?.title ?: "No findings recorded",
            severity = top?.severity ?: Severity.INFO,
            evidence = top?.evidence ?: report.summary,
            endpoint = report.target,
            steps = steps,
            risk = top?.description ?: "No risk information recorded for this scan.",
            fix = top?.remediation ?: "No remediation recorded for this scan.",
            retestStatus = "Not retested",
            timestampEpochMs = generatedAtEpochMs
        )
    }

    /** Plain-text rendering of a report. Pure function — unit-tested. */
    fun formatText(report: PlatformReport): String {
        val date = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(report.timestampEpochMs))
        return buildString {
            appendLine("AH Cyber Defense Suite — Security Report")
            appendLine("Module: ${report.module}")
            appendLine("Date: $date")
            appendLine("Vulnerability: ${report.title}")
            appendLine("Severity: ${report.severity.label}")
            appendLine("Affected endpoint: ${report.endpoint}")
            appendLine("Evidence: ${report.evidence}")
            appendLine("Risk: ${report.risk}")
            appendLine("Reproduction steps (lab / own system only):")
            appendLine(report.steps)
            appendLine("Recommended fix: ${report.fix}")
            appendLine("Retest status: ${report.retestStatus}")
        }.trimEnd()
    }

    /** Minimal one-page PDF rendering of a report. Returns the PDF bytes. */
    fun buildPdf(report: PlatformReport): ByteArray {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        val canvas: Canvas = page.canvas
        val titlePaint = Paint().apply {
            color = Color.BLACK
            textSize = 18f
            isFakeBoldText = true
        }
        val bodyPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 12f
        }
        var y = 60f
        fun line(text: String, paint: Paint = bodyPaint, gap: Float = 20f) {
            val clean = text.replace("\n", " ")
            var rest = clean
            while (rest.isNotEmpty()) {
                val take = minOf(rest.length, 85)
                canvas.drawText(rest.substring(0, take), 40f, y, paint)
                rest = rest.substring(take)
                y += gap
            }
        }
        line("AH Cyber Defense Suite — Security Report", titlePaint, 30f)
        line("Module: ${report.module}")
        line("Vulnerability: ${report.title}")
        line("Severity: ${report.severity.label}")
        line("Affected endpoint: ${report.endpoint}")
        line("Evidence: ${report.evidence}")
        line("Risk: ${report.risk}")
        line("Recommended fix: ${report.fix}")
        line("Retest status: ${report.retestStatus}")
        document.finishPage(page)
        val out = ByteArrayOutputStream()
        document.writeTo(out)
        document.close()
        return out.toByteArray()
    }
}

/** Pure helper for finding de-duplication (unit-tested). */
object FindingSignature {
    /** Order-independent signature of a findings list. */
    fun of(findings: List<SecurityFinding>): String =
        findings
            .map { "${it.title}|${it.severity.name}" }
            .sorted()
            .joinToString(separator = ";")
}
