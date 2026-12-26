package com.ahcyberdefense.suite.security

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.ahcyberdefense.suite.domain.model.ExecutionStatus
import com.ahcyberdefense.suite.domain.model.ScanReport
import com.ahcyberdefense.suite.domain.model.ScanType
import com.ahcyberdefense.suite.domain.model.SecurityFinding
import com.ahcyberdefense.suite.domain.model.Severity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipFile

/**
 * Local defensive APK inspector using Android PackageManager archive APIs.
 * Copies the user-selected APK temporarily into app-private storage and deletes
 * it immediately after analysis to protect privacy.
 */
class ApkAnalyzer(private val context: Context) {

    private val highRiskPermissions = mapOf(
        "android.permission.READ_SMS" to "Allows reading incoming SMS messages including OTP codes.",
        "android.permission.SEND_SMS" to "Allows sending SMS messages without user interaction.",
        "android.permission.RECEIVE_SMS" to "Allows intercepting incoming SMS broadcasts.",
        "android.permission.READ_CALL_LOG" to "Grants access to the device's call history.",
        "android.permission.RECORD_AUDIO" to "Allows recording audio via the microphone.",
        "android.permission.ACCESS_FINE_LOCATION" to "Grants precise GPS location access.",
        "android.permission.READ_CONTACTS" to "Allows reading stored contact entries.",
        "android.permission.REQUEST_INSTALL_PACKAGES" to "Allows requesting installation of additional APKs.",
        "android.permission.SYSTEM_ALERT_WINDOW" to "Allows drawing overlays over other apps.",
        "android.permission.MANAGE_EXTERNAL_STORAGE" to "Grants broad read/write access to shared storage.",
        "android.permission.BIND_ACCESSIBILITY_SERVICE" to "Grants deep screen reading and UI interaction capability."
    )

    suspend fun analyzeFromUri(uri: Uri, displayName: String): ScanReport = withContext(Dispatchers.IO) {
        val startedMs = System.currentTimeMillis()
        val privateDir = File(context.filesDir, "imported_apks").apply { mkdirs() }
        val tempFile = File(privateDir, "inspect_${System.currentTimeMillis()}.apk")

        try {
            val stream = context.contentResolver.openInputStream(uri)
                ?: return@withContext errorReport(displayName, "Unable to open selected APK file.", startedMs)

            stream.use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            if (tempFile.length() == 0L) {
                return@withContext errorReport(displayName, "Selected file is empty.", startedMs)
            }

            val flags = PackageManager.GET_PERMISSIONS or
                PackageManager.GET_ACTIVITIES or
                PackageManager.GET_SERVICES or
                PackageManager.GET_RECEIVERS or
                PackageManager.GET_PROVIDERS

            @Suppress("DEPRECATION")
            val pkgInfo: PackageInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageArchiveInfo(
                    tempFile.absolutePath,
                    PackageManager.PackageInfoFlags.of(flags.toLong())
                )
            } else {
                context.packageManager.getPackageArchiveInfo(tempFile.absolutePath, flags)
            }

            if (pkgInfo == null) {
                return@withContext errorReport(
                    displayName,
                    "File could not be parsed as a valid Android APK archive.",
                    startedMs
                )
            }

            val findings = mutableListOf<SecurityFinding>()
            val appInfo = pkgInfo.applicationInfo
            val versionName = pkgInfo.versionName ?: "unknown"
            val minSdk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) appInfo?.minSdkVersion ?: -1 else -1
            val targetSdk = appInfo?.targetSdkVersion ?: -1

            findings += SecurityFinding(
                title = "APK Package Metadata",
                severity = Severity.INFO,
                description = "Package ${pkgInfo.packageName} version $versionName parsed locally.",
                evidence = "minSdk=$minSdk, targetSdk=$targetSdk, size=${tempFile.length() / 1024} KB",
                remediation = "Confirm package name, version, and target SDK match your intended build.",
                category = "Package Info"
            )

            // Manifest flag checks
            val appFlags = appInfo?.flags ?: 0
            if ((appFlags and ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
                findings += SecurityFinding(
                    title = "Application Is Debuggable",
                    severity = Severity.HIGH,
                    description = "android:debuggable=\"true\" allows runtime debugger attachment.",
                    evidence = "FLAG_DEBUGGABLE set in AndroidManifest.xml",
                    remediation = "Disable debuggable builds for production releases.",
                    category = "Manifest Configuration"
                )
            }

            if ((appFlags and ApplicationInfo.FLAG_ALLOW_BACKUP) != 0) {
                findings += SecurityFinding(
                    title = "Auto Backup Enabled (allowBackup=true)",
                    severity = Severity.MEDIUM,
                    description = "Application data may be eligible for ADB or cloud backup.",
                    evidence = "FLAG_ALLOW_BACKUP set in AndroidManifest.xml",
                    remediation = "Set android:allowBackup=\"false\" or define strict backup_rules.xml.",
                    category = "Manifest Configuration"
                )
            }

            if ((appFlags and ApplicationInfo.FLAG_USES_CLEARTEXT_TRAFFIC) != 0) {
                findings += SecurityFinding(
                    title = "Cleartext HTTP Traffic Permitted",
                    severity = Severity.HIGH,
                    description = "android:usesCleartextTraffic=\"true\" permits unencrypted HTTP traffic.",
                    evidence = "FLAG_USES_CLEARTEXT_TRAFFIC set",
                    remediation = "Disable cleartext traffic and enforce HTTPS via Network Security Config.",
                    category = "Network Security"
                )
            }

            // Permissions inspection
            val requestedPerms = pkgInfo.requestedPermissions?.toList().orEmpty()
            val riskyFound = requestedPerms.filter { highRiskPermissions.containsKey(it) }
            riskyFound.forEach { perm ->
                findings += SecurityFinding(
                    title = "High-Risk Permission: ${perm.substringAfterLast('.')}",
                    severity = Severity.MEDIUM,
                    description = highRiskPermissions.getValue(perm),
                    evidence = perm,
                    remediation = "Verify this permission is strictly required and follow least privilege.",
                    category = "Permissions"
                )
            }

            if (requestedPerms.isNotEmpty() && riskyFound.isEmpty()) {
                findings += SecurityFinding(
                    title = "Permissions Review (${requestedPerms.size} declared)",
                    severity = Severity.INFO,
                    description = "No permissions from the local high-risk watch list were detected.",
                    evidence = requestedPerms.take(8).joinToString(", "),
                    remediation = "Periodically review all manifest permissions.",
                    category = "Permissions"
                )
            }

            // Exported component counts
            val exportedActivities = pkgInfo.activities?.count { it.exported } ?: 0
            val exportedServices = pkgInfo.services?.count { it.exported } ?: 0
            val exportedReceivers = pkgInfo.receivers?.count { it.exported } ?: 0
            if (exportedServices > 0 || exportedReceivers > 0 || exportedActivities > 1) {
                findings += SecurityFinding(
                    title = "Exported Android Components Detected",
                    severity = Severity.LOW,
                    description = "Components marked exported=true can be invoked by external apps.",
                    evidence = "Activities=$exportedActivities, Services=$exportedServices, Receivers=$exportedReceivers",
                    remediation = "Set android:exported=\"false\" on internal components or protect with permissions.",
                    category = "Attack Surface"
                )
            }

            // Basic archive structure check (DEX count, native libs)
            runCatching {
                ZipFile(tempFile).use { zip ->
                    val entries = zip.entries().toList()
                    val dexCount = entries.count { it.name.endsWith(".dex") }
                    val nativeLibs = entries.count { it.name.startsWith("lib/") && it.name.endsWith(".so") }
                    findings += SecurityFinding(
                        title = "Archive Composition",
                        severity = Severity.INFO,
                        description = "Local archive structure inspected without unpacking untrusted code.",
                        evidence = "DEX files: $dexCount, Native libraries (.so): $nativeLibs",
                        remediation = "Run MobSF on an authorized host for full decompilation and binary hardening checks.",
                        category = "Archive Structure"
                    )
                }
            }

            ScanReport(
                scanType = ScanType.APK,
                target = "${pkgInfo.packageName} ($displayName)",
                status = ExecutionStatus.COMPLETED,
                summary = "Analyzed ${pkgInfo.packageName} — ${requestedPerms.size} permission(s), ${findings.size} finding(s).",
                timestampEpochMs = startedMs,
                durationMs = (System.currentTimeMillis() - startedMs).coerceAtLeast(0L),
                findings = findings
            )
        } catch (ex: Exception) {
            errorReport(displayName, "APK analysis error: ${ex.message ?: ex::class.java.simpleName}", startedMs)
        } finally {
            // Immediately remove private temporary copy after inspection
            if (tempFile.exists()) {
                tempFile.delete()
            }
        }
    }

    private fun errorReport(target: String, message: String, startedMs: Long): ScanReport =
        ScanReport(
            scanType = ScanType.APK,
            target = target,
            status = ExecutionStatus.ERROR,
            summary = message,
            timestampEpochMs = startedMs,
            durationMs = (System.currentTimeMillis() - startedMs).coerceAtLeast(0L),
            findings = listOf(
                SecurityFinding(
                    title = "APK Analysis Failed",
                    severity = Severity.INFO,
                    description = message,
                    evidence = target,
                    remediation = "Ensure the selected file is a valid, readable APK file.",
                    category = "Error"
                )
            )
        )
}
