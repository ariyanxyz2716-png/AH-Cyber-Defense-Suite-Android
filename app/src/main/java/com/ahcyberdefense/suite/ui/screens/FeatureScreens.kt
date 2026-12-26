package com.ahcyberdefense.suite.ui.screens

import com.ahcyberdefense.suite.ui.i18n.tr
import com.ahcyberdefense.suite.ui.i18n.Lang
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ahcyberdefense.suite.domain.model.IntervalPreset
import com.ahcyberdefense.suite.ui.components.CyberCard
import com.ahcyberdefense.suite.ui.components.FindingItemCard
import com.ahcyberdefense.suite.ui.components.StatusPill
import com.ahcyberdefense.suite.ui.components.ToolStatusBadge
import com.ahcyberdefense.suite.ui.theme.CyberColors
import com.ahcyberdefense.suite.ui.viewmodel.SuiteViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun resolveDisplayName(context: android.content.Context, uri: Uri, fallback: String): String {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
    }.getOrNull() ?: fallback
}

@Composable
fun WebsiteSecurityScreen(viewModel: SuiteViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val report = uiState.latestWebsiteReport

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(tr("Website Security"), style = MaterialTheme.typography.headlineMedium)
            Text(
                tr("Authorized defensive checks: URL validation, HTTPS, TLS certificate metadata, and security headers."),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        item {
            CyberCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = uiState.websiteInput,
                        onValueChange = viewModel::updateWebsiteInput,
                        label = { Text(tr("Authorized URL")) },
                        placeholder = { Text("https://example.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = viewModel::runSingleWebsiteScan,
                        enabled = !uiState.websiteScanning,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (uiState.websiteScanning) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.padding(end = 8.dp))
                        }
                        Text(if (uiState.websiteScanning) tr("Scanning...") else tr("Run Authorized Check"))
                    }
                }
            }
        }
        if (report != null) {
            item {
                CyberCard {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(report.target, style = MaterialTheme.typography.titleMedium)
                            StatusPill(report.status)
                        }
                        Text(report.summary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            items(report.findings) { finding ->
                FindingItemCard(finding)
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
fun ApkAnalyzerScreen(viewModel: SuiteViewModel) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val report = uiState.latestApkReport

    val apkPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = resolveDisplayName(context, uri, "selected.apk")
            viewModel.analyzeApkUri(uri, name)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(tr("APK Analyzer"), style = MaterialTheme.typography.headlineMedium)
            Text(
                tr("Imports an APK privately, inspects manifest flags, permissions, and exported components, then deletes the temporary copy."),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        item {
            CyberCard {
                Button(
                    onClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*")) },
                    enabled = !uiState.apkScanning,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null)
                    Text(if (uiState.apkScanning) tr("  Analyzing APK...") else tr("  Import APK from Storage"))
                }
            }
        }
        if (report != null) {
            item {
                CyberCard {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(report.target, style = MaterialTheme.typography.titleMedium)
                        Text(report.summary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            items(report.findings) { finding -> FindingItemCard(finding) }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
fun SourceCodeAnalyzerScreen(viewModel: SuiteViewModel) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val report = uiState.latestSourceReport
    var snippet by remember { mutableStateOf("") }
    var fileName by remember { mutableStateOf("sample.kt") }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = resolveDisplayName(context, uri, "source_file.txt")
            viewModel.analyzeSourceUri(context, uri, name)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(tr("Source Code Analyzer"), style = MaterialTheme.typography.headlineMedium)
            Text(
                tr("Local pattern matching for hardcoded secrets, weak crypto, TLS bypasses, and SQL concatenation."),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        item {
            CyberCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { filePicker.launch(arrayOf("text/*", "*/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null)
                        Text(tr("  Import Source File"))
                    }
                    OutlinedTextField(
                        value = fileName,
                        onValueChange = { fileName = it },
                        label = { Text(tr("Snippet File Name")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = snippet,
                        onValueChange = { snippet = it },
                        label = { Text(tr("Or paste code snippet")) },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { viewModel.analyzeSourceSnippet(fileName, snippet) },
                        enabled = !uiState.sourceScanning,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (uiState.sourceScanning) tr("Scanning...") else tr("Analyze Code Locally"))
                    }
                }
            }
        }
        if (report != null) {
            item {
                CyberCard {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(report.target, style = MaterialTheme.typography.titleMedium)
                        Text(report.summary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            items(report.findings) { finding -> FindingItemCard(finding) }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
fun ScanHistoryScreen(viewModel: SuiteViewModel, onOpenAi: () -> Unit) {
    val history by viewModel.scanHistory.collectAsState()
    val fmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${tr("Scan History")} (${history.size})", style = MaterialTheme.typography.headlineMedium)
                if (history.isNotEmpty()) {
                    OutlinedButton(onClick = viewModel::clearHistory) { Text(tr("Clear")) }
                }
            }
        }
        if (history.isEmpty()) {
            item {
                CyberCard {
                    Text(tr("No scan reports stored yet."), style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            items(history, key = { it.id }) { report ->
                CyberCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(report.scanType.displayName, style = MaterialTheme.typography.labelMedium, color = CyberColors.CyberBlue)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(report.status)
                                IconButton(onClick = { viewModel.deleteScan(report.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = tr("Delete"), tint = CyberColors.SeverityCritical)
                                }
                            }
                        }
                        Text(report.target, style = MaterialTheme.typography.titleMedium)
                        Text(report.summary, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${fmt.format(Date(report.timestampEpochMs))} • ${report.durationMs}ms • ${report.findings.size} ${if (Lang.bangla) "টি সমস্যা" else "finding(s)"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyberColors.TextSecondary
                        )
                        OutlinedButton(onClick = {
                            viewModel.runAiSummary(report)
                            onOpenAi()
                        }) {
                            Text(tr("Summarize in AI Analyst"))
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
fun AiAnalystScreen(viewModel: SuiteViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val history by viewModel.scanHistory.collectAsState()
    val analysis = uiState.latestAiAnalysis

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(tr("AI Security Analyst"), style = MaterialTheme.typography.headlineMedium)
            Text(
                tr("AI-ready architecture. Works offline without an API key using a deterministic local rule-based summarizer (no fake AI replies)."),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        item {
            CyberCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Provider Mode: Local Rule-Based Summarizer"), style = MaterialTheme.typography.titleMedium, color = CyberColors.SecurityGreen)
                    Button(
                        onClick = {
                            val target = uiState.selectedAiReport ?: history.firstOrNull()
                            if (target != null) viewModel.runAiSummary(target)
                        },
                        enabled = history.isNotEmpty() || uiState.selectedAiReport != null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(tr("Summarize Latest Report"))
                    }
                }
            }
        }
        if (analysis != null) {
            item {
                CyberCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(analysis.providerLabel, style = MaterialTheme.typography.labelMedium, color = CyberColors.CyberBlue)
                        Text(tr("Risk Overview"), style = MaterialTheme.typography.titleMedium)
                        Text(analysis.riskOverview, style = MaterialTheme.typography.bodyMedium)
                        Text(tr("Prioritized Actions"), style = MaterialTheme.typography.titleMedium)
                        analysis.prioritizedActions.forEach { action ->
                            Text("• $action", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
fun SettingsScreen(viewModel: SuiteViewModel) {
    val settings by viewModel.settings.collectAsState()
    val tools by viewModel.externalTools.collectAsState()
    var customInput by remember(settings.intervalSeconds) { mutableStateOf(settings.intervalSeconds.toString()) }
    var aiEndpoint by remember(settings.aiEndpointUrl) { mutableStateOf(settings.aiEndpointUrl) }
    var aiModel by remember(settings.aiModelName) { mutableStateOf(settings.aiModelName) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(tr("Settings & Integrations"), style = MaterialTheme.typography.headlineMedium)
        }
        item {
            CyberCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("Execution Interval"), style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IntervalPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = settings.intervalSeconds == preset.seconds && !settings.isCustomInterval,
                                onClick = { viewModel.updateInterval(preset.seconds, false) },
                                label = { Text(preset.label) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = customInput,
                            onValueChange = { customInput = it.filter(Char::isDigit) },
                            label = { Text(tr("Custom (seconds)")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            val sec = customInput.toIntOrNull() ?: return@Button
                            viewModel.updateInterval(sec, true)
                        }) { Text(tr("Apply")) }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(tr("Foreground Notification"), style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.foregroundNotificationEnabled,
                            onCheckedChange = viewModel::updateForegroundNotification
                        )
                    }
                }
            }
        }
        item {
            CyberCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("AI Analyst Endpoint (Optional)"), style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = aiEndpoint,
                        onValueChange = { aiEndpoint = it },
                        label = { Text(tr("Authorized HTTPS API Endpoint")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = aiModel,
                        onValueChange = { aiModel = it },
                        label = { Text(tr("Model Name")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(onClick = { viewModel.updateAiConfig(aiEndpoint, aiModel) }) {
                        Text(tr("Save AI Config"))
                    }
                }
            }
        }
        item {
            Text(tr("External Security Tools (Authorized Host Required)"), style = MaterialTheme.typography.titleMedium)
        }
        items(tools, key = { it.type.name }) { tool ->
            var endpoint by remember(tool.endpointUrl) { mutableStateOf(tool.endpointUrl) }
            CyberCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(tool.type.displayName, style = MaterialTheme.typography.titleMedium)
                        ToolStatusBadge(tool.status)
                    }
                    Text(tool.type.description, style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = endpoint,
                        onValueChange = { endpoint = it },
                        label = { Text(tr("Remote Endpoint URL")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(tool.statusMessage, style = MaterialTheme.typography.labelMedium, color = CyberColors.TextSecondary, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { viewModel.saveExternalToolEndpoint(tool.type, endpoint) }) {
                            Text(tr("Save"))
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
fun AboutScreen() {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(tr("About"), style = MaterialTheme.typography.headlineMedium)
        }
        item {
            CyberCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("AH Cyber Defense Suite", style = MaterialTheme.typography.titleMedium, color = CyberColors.SecurityGreen)
                    Text("Version 1.0.0 • Native Android (Kotlin + Jetpack Compose)", style = MaterialTheme.typography.bodyMedium)
                    Text("Architecture: MVVM + Clean Architecture, Room, DataStore, Coroutines Execution Engine, Foreground Service.", style = MaterialTheme.typography.bodyMedium)
                    Text("Primary Target Device: Redmi Note 14 Pro Plus", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        item {
            CyberCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(tr("Security & Responsible Use"), style = MaterialTheme.typography.titleMedium)
                    Text(tr("• Only scan targets and files you own or are explicitly authorized to assess."), style = MaterialTheme.typography.bodyMedium)
                    Text(tr("• No destructive testing, credential harvesting, or hidden monitoring."), style = MaterialTheme.typography.bodyMedium)
                    Text(tr("• Imported APKs are inspected inside private storage and deleted immediately afterward."), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
