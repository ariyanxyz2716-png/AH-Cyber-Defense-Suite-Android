package com.ahcyberdefense.suite.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ahcyberdefense.suite.security.TargetScopeManager
import com.ahcyberdefense.suite.ui.components.CyberCard
import com.ahcyberdefense.suite.ui.i18n.tr
import com.ahcyberdefense.suite.ui.theme.CyberColors
import com.ahcyberdefense.suite.ui.viewmodel.SuiteViewModel

/**
 * Authorize a target (Increment 0).
 * The URL is normalized live (query parameters are stripped and the
 * normalized form is shown), the confirmation checkbox is mandatory,
 * and the authorization is written to the persistent audit log.
 * The screen also shows the live authorization status of the entered URL.
 */
@Composable
fun AuthorizeScreen(viewModel: SuiteViewModel, onDone: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var confirmed by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    val normalized = TargetScopeManager.normalizeUrl(url)
    val valid = normalized != null
    val canSubmit = valid && confirmed && !busy

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = tr("Authorize Target"), style = MaterialTheme.typography.headlineMedium)
        Text(
            text = tr("Only authorized targets can enter a scanning workflow."),
            style = MaterialTheme.typography.bodyMedium
        )

        CyberCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(tr("Target name")) },
                    placeholder = { Text(tr("My website")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it; message = null },
                    label = { Text(tr("Authorized Target URL")) },
                    placeholder = { Text("https://example.com") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (url.isNotBlank()) {
                    Text(
                        text = if (valid) {
                            "${tr("Normalized URL (query removed)")}: $normalized"
                        } else {
                            tr("Invalid URL.")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (valid) CyberColors.SecurityGreen else CyberColors.SeverityCritical
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = confirmed, onCheckedChange = { confirmed = it })
                    Text(
                        text = tr("I confirm — this target is mine, or I have written permission to test it."),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                }

                Button(
                    onClick = {
                        busy = true
                        viewModel.authorizeTargetUi(name, url, confirmed) { ok ->
                            busy = false
                            if (ok) {
                                onDone()
                            } else {
                                message = tr("Target not authorized. Authorize it first.")
                            }
                        }
                    },
                    enabled = canSubmit,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(tr("Authorize Target"))
                }

                message?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CyberColors.SeverityCritical
                    )
                }

                Text(
                    text = tr("This authorization is saved in the audit log."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = CyberColors.TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}
