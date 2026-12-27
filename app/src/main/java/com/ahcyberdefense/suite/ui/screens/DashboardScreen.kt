package com.ahcyberdefense.suite.ui.screens

import com.ahcyberdefense.suite.ui.i18n.tr
import com.ahcyberdefense.suite.ui.i18n.Lang
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ahcyberdefense.suite.ui.components.CyberCard
import com.ahcyberdefense.suite.ui.components.EngineControlButtons
import com.ahcyberdefense.suite.ui.components.StatusPill
import com.ahcyberdefense.suite.ui.theme.CyberColors
import com.ahcyberdefense.suite.ui.viewmodel.SuiteViewModel
import java.util.Locale

@Composable
fun DashboardScreen(
    viewModel: SuiteViewModel,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val engineState by viewModel.engineState.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val history by viewModel.scanHistory.collectAsState()
    val settings by viewModel.settings.collectAsState()

    val totalFindings = history.sumOf { it.findings.size }
    val highOrCritical = history.sumOf { it.criticalCount + it.highCount }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "AH Cyber Defense",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = tr("Local Defensive Security Suite"),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                StatusPill(engineState.status)
            }
        }

        item {
            CyberCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Shield,
                                contentDescription = null,
                                tint = CyberColors.SecurityGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = tr("  Execution Engine"),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = "${if (Lang.bangla) "বিরতি" else "Interval"}: ${settings.intervalSeconds}s",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyberColors.CyberBlue
                        )
                    }

                    OutlinedTextField(
                        value = uiState.websiteInput,
                        onValueChange = viewModel::updateWebsiteInput,
                        label = { Text(tr("Authorized Target URL")) },
                        placeholder = { Text("https://example.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MetricMini(tr("Cycles"), engineState.cycleCount.toString())
                        MetricMini(
                            tr("Next Tick"),
                            if (engineState.isActive) {
                                String.format(Locale.US, "%.1fs", engineState.remainingMsToNextTick / 1000.0)
                            } else "—"
                        )
                        MetricMini(tr("Last Duration"), "${engineState.lastCycleDurationMs}ms")
                    }

                    EngineControlButtons(
                        state = engineState,
                        onStart = { viewModel.startMonitoring(context) },
                        onPause = { viewModel.pauseMonitoring() },
                        onResume = { viewModel.resumeMonitoring() },
                        onStop = { viewModel.stopMonitoring(context) }
                    )

                    engineState.lastActionFeedback?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.labelMedium,
                            color = CyberColors.TextSecondary
                        )
                    }
                    uiState.actionMessage?.let {
                        Text(
                            text = tr(it),
                            style = MaterialTheme.typography.labelMedium,
                            color = CyberColors.TextSecondary
                        )
                    }
                    uiState.actionError?.let {
                        Text(
                            text = tr(it),
                            style = MaterialTheme.typography.labelMedium,
                            color = CyberColors.SeverityCritical
                        )
                    }
                    if (uiState.needsAuthorization) {
                        TextButton(onClick = { onNavigate("authorize") }) {
                            Text(tr("Authorize Target"))
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard(tr("Scans"), history.size.toString(), Modifier.weight(1f))
                StatCard(tr("Findings"), totalFindings.toString(), Modifier.weight(1f))
                StatCard(tr("High/Crit"), highOrCritical.toString(), Modifier.weight(1f))
            }
        }

        item {
            Text(
                text = tr("Security Modules"),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModuleTile(
                    title = tr("Website Security"),
                    subtitle = tr("TLS & headers"),
                    icon = Icons.Default.Language,
                    modifier = Modifier.weight(1f)
                ) { onNavigate("website") }
                ModuleTile(
                    title = tr("APK Analyzer"),
                    subtitle = tr("Manifest & perms"),
                    icon = Icons.Default.Android,
                    modifier = Modifier.weight(1f)
                ) { onNavigate("apk") }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModuleTile(
                    title = tr("Source Analyzer"),
                    subtitle = tr("Secrets & patterns"),
                    icon = Icons.Default.Code,
                    modifier = Modifier.weight(1f)
                ) { onNavigate("source") }
                ModuleTile(
                    title = tr("Scan History"),
                    subtitle = "${history.size} ${if (Lang.bangla) "টি রিপোর্ট" else "reports"}",
                    icon = Icons.Default.History,
                    modifier = Modifier.weight(1f)
                ) { onNavigate("history") }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModuleTile(
                    title = tr("AI Analyst"),
                    subtitle = tr("Report summary"),
                    icon = Icons.Default.Psychology,
                    modifier = Modifier.weight(1f)
                ) { onNavigate("ai") }
                ModuleTile(
                    title = tr("Settings & Tools"),
                    subtitle = tr("Intervals & APIs"),
                    icon = Icons.Default.Settings,
                    modifier = Modifier.weight(1f)
                ) { onNavigate("settings") }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModuleTile(
                    title = tr("All Modules"),
                    subtitle = tr("14 modules — one shared core"),
                    icon = Icons.Default.Dashboard,
                    modifier = Modifier.weight(1f)
                ) { onNavigate("modules") }
                ModuleTile(
                    title = tr("Authorize Target"),
                    subtitle = tr("Target Scope"),
                    icon = Icons.Default.Shield,
                    modifier = Modifier.weight(1f)
                ) { onNavigate("authorize") }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun MetricMini(label: String, value: String) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = CyberColors.TextSecondary)
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = CyberColors.TextPrimary)
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    CyberCard(modifier = modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = CyberColors.SecurityGreen,
                fontWeight = FontWeight.Bold
            )
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = CyberColors.TextSecondary)
        }
    }
}

@Composable
private fun ModuleTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    CyberCard(modifier = modifier.clickable(onClick = onClick)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, contentDescription = title, tint = CyberColors.CyberBlue, modifier = Modifier.size(22.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
