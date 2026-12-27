package com.ahcyberdefense.suite.ui.navigation

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ahcyberdefense.suite.domain.model.ModuleInfo
import com.ahcyberdefense.suite.domain.model.ModuleStatus
import com.ahcyberdefense.suite.domain.model.ModulesCatalog
import com.ahcyberdefense.suite.ui.components.CyberCard
import com.ahcyberdefense.suite.ui.i18n.tr
import com.ahcyberdefense.suite.ui.theme.CyberColors
import com.ahcyberdefense.suite.ui.viewmodel.SuiteViewModel

/**
 * Modules hub (Increment 0): the 14-module catalog with honest status,
 * the authorization scope overview, the audit log and the reports list.
 * Tapping a module always does something real: ready modules navigate,
 * planned ones open a detail dialog explaining what comes next.
 */
@Composable
fun ModuleHubScreen(viewModel: SuiteViewModel, onNavigate: (String) -> Unit) {
    val targets by viewModel.scopeTargets.collectAsState()
    val audit by viewModel.auditLog.collectAsState()
    val reports by viewModel.platformReports.collectAsState()
    val history by viewModel.scanHistory.collectAsState()
    var selected by remember { mutableStateOf<ModuleInfo?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(text = tr("All Modules"), style = MaterialTheme.typography.headlineMedium)
            Text(
                text = tr("14 modules — one shared core"),
                style = MaterialTheme.typography.bodyMedium
            )
        }

        item {
            CyberCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = tr("Target Scope"), style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${targets.size} ${tr("Authorized")} • ${audit.size} ${tr("Audit Log")}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CyberColors.TextSecondary
                    )
                    Text(
                        text = tr("Only authorized targets can enter a scanning workflow."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CyberColors.TextSecondary
                    )
                    TextButton(onClick = { onNavigate("authorize") }) {
                        Text(tr("Authorize Target"))
                    }
                }
            }
        }

        item {
            CyberCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = tr("Reports"), style = MaterialTheme.typography.titleMedium)
                    if (reports.isEmpty()) {
                        Text(
                            text = tr("No reports yet."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = CyberColors.TextSecondary
                        )
                    } else {
                        reports.take(5).forEach { report ->
                            Text(
                                text = "• ${report.title} (${report.severity.label})",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    TextButton(
                        onClick = { viewModel.buildReportFromLatestScan() },
                        enabled = history.isNotEmpty()
                    ) {
                        Text(tr("Build report from latest scan"))
                    }
                }
            }
        }

        item {
            Text(text = tr("Security Modules"), style = MaterialTheme.typography.titleMedium)
        }

        items(ModulesCatalog.modules) { module ->
            CyberCard(modifier = Modifier.clickable { selected = module }) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = module.titleEn, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = tr(module.status.label),
                            style = MaterialTheme.typography.labelMedium,
                            color = when (module.status) {
                                ModuleStatus.READY -> CyberColors.SecurityGreen
                                ModuleStatus.IN_PROGRESS -> CyberColors.CyberBlue
                                ModuleStatus.PLANNED -> CyberColors.TextSecondary
                            }
                        )
                    }
                    Text(text = module.titleBn, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = module.descriptionBn,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CyberColors.TextSecondary
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    selected?.let { module ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(module.titleEn) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(module.titleBn)
                    Text(module.descriptionBn, color = CyberColors.TextSecondary)
                    Text(
                        text = if (module.status == ModuleStatus.READY) {
                            tr("Ready — open it from here.")
                        } else {
                            tr("Coming in a later increment.")
                        },
                        color = CyberColors.TextSecondary
                    )
                }
            },
            confirmButton = {
                if (module.route != null) {
                    TextButton(onClick = {
                        selected = null
                        onNavigate(module.route)
                    }) { Text(tr("Open")) }
                }
            },
            dismissButton = {
                TextButton(onClick = { selected = null }) { Text(tr("Close")) }
            }
        )
    }
}
