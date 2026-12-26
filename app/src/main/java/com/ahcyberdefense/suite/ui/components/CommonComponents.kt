package com.ahcyberdefense.suite.ui.components

import com.ahcyberdefense.suite.ui.i18n.tr
import com.ahcyberdefense.suite.ui.i18n.Lang
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ahcyberdefense.suite.domain.model.ExecutionEngineState
import com.ahcyberdefense.suite.domain.model.ExecutionStatus
import com.ahcyberdefense.suite.domain.model.ExternalToolStatus
import com.ahcyberdefense.suite.domain.model.SecurityFinding
import com.ahcyberdefense.suite.domain.model.Severity
import com.ahcyberdefense.suite.ui.theme.CyberColors

@Composable
fun CyberCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CyberColors.SurfaceDark),
        border = BorderStroke(1.dp, CyberColors.BorderSubtle)
    ) {
        Box(modifier = Modifier.padding(14.dp)) {
            content()
        }
    }
}

@Composable
fun StatusPill(status: ExecutionStatus) {
    val dotColor by animateColorAsState(
        targetValue = when (status) {
            ExecutionStatus.RUNNING -> CyberColors.SecurityGreen
            ExecutionStatus.PAUSED -> CyberColors.SeverityMedium
            ExecutionStatus.ERROR -> CyberColors.SeverityCritical
            ExecutionStatus.STARTING, ExecutionStatus.STOPPING -> CyberColors.CyberBlue
            ExecutionStatus.COMPLETED -> CyberColors.CyberBlue
            ExecutionStatus.IDLE -> CyberColors.TextSecondary
        },
        label = "status_color"
    )
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = dotColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = tr(status.label).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = dotColor
            )
        }
    }
}

@Composable
fun ToolStatusBadge(status: ExternalToolStatus) {
    val color = when (status) {
        ExternalToolStatus.CONNECTED -> CyberColors.SecurityGreen
        ExternalToolStatus.READY -> CyberColors.CyberBlue
        ExternalToolStatus.ERROR -> CyberColors.SeverityCritical
        ExternalToolStatus.NOT_CONFIGURED -> CyberColors.TextSecondary
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.15f)
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun SeverityChip(severity: Severity) {
    val color = when (severity) {
        Severity.CRITICAL -> CyberColors.SeverityCritical
        Severity.HIGH -> CyberColors.SeverityHigh
        Severity.MEDIUM -> CyberColors.SeverityMedium
        Severity.LOW -> CyberColors.SeverityLow
        Severity.INFO -> CyberColors.SeverityInfo
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.16f)
    ) {
        Text(
            text = severity.label.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = color,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun EngineControlButtons(
    state: ExecutionEngineState,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = onStart,
            enabled = !state.isActive && !state.isOperationInFlight,
            modifier = Modifier.weight(1.3f),
            contentPadding = PaddingValues(vertical = 10.dp, horizontal = 8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = CyberColors.SecurityGreen,
                contentColor = Color(0xFF04140B)
            )
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(tr("START SCAN"), maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
        }

        if (state.isPaused) {
            Button(
                onClick = onResume,
                enabled = !state.isOperationInFlight,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 10.dp, horizontal = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberColors.CyberBlue,
                    contentColor = Color(0xFF041521)
                )
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(tr("RESUME"), maxLines = 1)
            }
        } else {
            OutlinedButton(
                onClick = onPause,
                enabled = state.isRunning && !state.isOperationInFlight,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 10.dp, horizontal = 8.dp)
            ) {
                Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(tr("PAUSE"), maxLines = 1)
            }
        }

        OutlinedButton(
            onClick = onStop,
            enabled = state.isActive && !state.isOperationInFlight,
            modifier = Modifier.weight(0.9f),
            contentPadding = PaddingValues(vertical = 10.dp, horizontal = 8.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberColors.SeverityCritical)
        ) {
            Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(tr("STOP"), maxLines = 1)
        }
    }
}

@Composable
fun FindingItemCard(finding: SecurityFinding) {
    CyberCard {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SeverityChip(finding.severity)
                Text(
                    text = finding.category,
                    style = MaterialTheme.typography.labelMedium,
                    color = CyberColors.TextSecondary
                )
            }
            Text(
                text = finding.title,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = finding.description,
                style = MaterialTheme.typography.bodyMedium
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = CyberColors.ObsidianBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = finding.evidence,
                    style = MaterialTheme.typography.labelMedium,
                    color = CyberColors.CyberBlue,
                    modifier = Modifier.padding(8.dp)
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${if (Lang.bangla) "সমাধান" else "Remediation"}: ${finding.remediation}",
                style = MaterialTheme.typography.bodyMedium,
                color = CyberColors.SecurityGreen
            )
        }
    }
}
