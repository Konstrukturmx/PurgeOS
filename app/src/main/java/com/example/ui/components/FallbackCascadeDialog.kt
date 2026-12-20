// SPDX-License-Identifier: MIT
// Copyright (c) 2026 https://github.com/Konstrukturmx
package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.script.FallbackCascadeEngine
import com.example.domain.model.CapabilityReport
import com.example.domain.model.DevicePackage
import com.example.domain.model.ExecutionMethod
import com.example.domain.model.FallbackStep
import com.example.domain.model.FallbackStepStatus
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPurgeColors

/**
 * Adds a high-contrast electric-teal focus ring when focused via D-pad / TV remote / keyboard.
 */
fun Modifier.tvFocusRing(
    shape: Shape = RoundedCornerShape(16.dp),
    borderColor: Color? = null,
    addFocusable: Boolean = false
): Modifier = composed {
    var focused by remember { mutableStateOf(false) }
    val ringColor = borderColor ?: MaterialTheme.colorScheme.primary
    this
        .onFocusChanged { focused = it.isFocused || it.hasFocus }
        .then(
            if (focused) {
                Modifier.border(width = 2.5.dp, color = ringColor, shape = shape)
            } else {
                Modifier
            }
        )
        .then(if (addFocusable) Modifier.focusable() else Modifier)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FallbackCascadeDialog(
    pkg: DevicePackage,
    capabilities: CapabilityReport,
    failedMethods: Set<String>,
    appliedMethods: Set<String>,
    onCopyCommand: (label: String, command: String) -> Unit,
    onMarkOutcome: (method: ExecutionMethod, worked: Boolean, errorNote: String) -> Unit,
    onResetHistory: () -> Unit,
    onLaunchCanta: () -> Unit,
    onLaunchShizuku: () -> Unit,
    onExportModuleZip: () -> Unit,
    onExportDnsList: () -> Unit,
    onLaunchGuided: () -> Unit,
    onDismiss: () -> Unit
) {
    val purgeColors = LocalPurgeColors.current
    val steps = remember(pkg, capabilities, failedMethods, appliedMethods) {
        FallbackCascadeEngine.buildCascade(
            pkg = pkg,
            capabilities = capabilities,
            failedMethods = failedMethods,
            appliedMethods = appliedMethods
        )
    }
    val nextRecommended = remember(steps) { FallbackCascadeEngine.nextRecommendedMethod(steps) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Default.Layers,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Column {
                            Text(
                                text = "Fallback Cascade (9 Methods)",
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${pkg.appName} • ${capabilities.detectedFormFactor.shortLabel} (${capabilities.detectedOem.displayName})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("fallback_dialog_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close fallback cascade")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Active recommendation summary
                if (nextRecommended != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Next best: ${nextRecommended.label}" +
                                    if (failedMethods.isNotEmpty()) " (${failedMethods.size} stepped down)" else "",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(steps, key = { it.method.name }) { step ->
                        FallbackStepCard(
                            step = step,
                            onCopyCommand = onCopyCommand,
                            onMarkOutcome = onMarkOutcome,
                            onLaunchCanta = onLaunchCanta,
                            onLaunchShizuku = onLaunchShizuku,
                            onExportModuleZip = onExportModuleZip,
                            onExportDnsList = onExportDnsList,
                            onLaunchGuided = onLaunchGuided
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (failedMethods.isNotEmpty() || appliedMethods.isNotEmpty()) {
                        TextButton(
                            onClick = onResetHistory,
                            modifier = Modifier.testTag("fallback_reset_history_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reset Attempts")
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("fallback_dialog_done_button")
                    ) {
                        Text("Done")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FallbackStepCard(
    step: FallbackStep,
    onCopyCommand: (label: String, command: String) -> Unit,
    onMarkOutcome: (method: ExecutionMethod, worked: Boolean, errorNote: String) -> Unit,
    onLaunchCanta: () -> Unit,
    onLaunchShizuku: () -> Unit,
    onExportModuleZip: () -> Unit,
    onExportDnsList: () -> Unit,
    onLaunchGuided: () -> Unit
) {
    val purgeColors = LocalPurgeColors.current
    val accent = when (step.status) {
        FallbackStepStatus.RECOMMENDED -> MaterialTheme.colorScheme.primary
        FallbackStepStatus.APPLIED -> purgeColors.safe
        FallbackStepStatus.FAILED -> purgeColors.unsafe
        FallbackStepStatus.BLOCKED -> purgeColors.unlisted
        FallbackStepStatus.AVAILABLE -> MaterialTheme.colorScheme.secondary
        FallbackStepStatus.SKIPPED -> purgeColors.unlisted
    }
    val borderWidth = if (step.status == FallbackStepStatus.RECOMMENDED) 1.5.dp else 1.dp

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = when (step.status) {
            FallbackStepStatus.RECOMMENDED -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
            FallbackStepStatus.APPLIED -> purgeColors.safe.copy(alpha = 0.08f)
            FallbackStepStatus.FAILED -> purgeColors.unsafe.copy(alpha = 0.06f)
            else -> MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(borderWidth, accent.copy(alpha = if (step.status == FallbackStepStatus.RECOMMENDED) 0.7f else 0.3f)),
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusRing(RoundedCornerShape(14.dp), accent, addFocusable = true)
            .testTag("fallback_step_${step.method.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "#${step.method.ladderOrder}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = accent
                    )
                    Text(
                        text = step.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (step.isContainment) {
                        StatusPill(label = "SAFE CONTAIN", tint = purgeColors.advanced)
                    }
                    StatusPill(label = step.status.label.uppercase(), tint = accent)
                }
            }

            Text(
                text = step.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Command preview terminal row
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = purgeColors.terminalBg,
                border = BorderStroke(1.dp, purgeColors.terminalBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = step.commandPreview,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = purgeColors.terminalText
                        )
                    }
                    IconButton(
                        onClick = { onCopyCommand(step.title, step.commandPreview) },
                        modifier = Modifier.testTag("fallback_copy_${step.method.name.lowercase()}")
                    ) {
                        Icon(
                            Icons.Default.ContentCopy,
                            contentDescription = "Copy ${step.title} command",
                            tint = purgeColors.safe,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Diagnosis hint when blocked or failed
            if (step.status == FallbackStepStatus.FAILED || step.status == FallbackStepStatus.BLOCKED) {
                Text(
                    text = "Tip: ${step.diagnosisHint}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (step.status == FallbackStepStatus.FAILED) purgeColors.unsafe else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Action buttons row
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                when (step.method) {
                    ExecutionMethod.CANTA_HANDOFF -> {
                        FilledTonalButton(
                            onClick = onLaunchCanta,
                            modifier = Modifier.testTag("fallback_launch_canta")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Canta")
                        }
                    }
                    ExecutionMethod.SHIZUKU -> {
                        FilledTonalButton(
                            onClick = onLaunchShizuku,
                            modifier = Modifier.testTag("fallback_launch_shizuku")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Shizuku")
                        }
                    }
                    ExecutionMethod.MAGISK_MODULE -> {
                        FilledTonalButton(
                            onClick = onExportModuleZip,
                            modifier = Modifier.testTag("fallback_export_module")
                        ) {
                            Icon(Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export .zip")
                        }
                    }
                    ExecutionMethod.DNS_SHIELD -> {
                        FilledTonalButton(
                            onClick = onExportDnsList,
                            modifier = Modifier.testTag("fallback_export_dns")
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export DNS List")
                        }
                    }
                    ExecutionMethod.GUIDED -> {
                        FilledTonalButton(
                            onClick = onLaunchGuided,
                            modifier = Modifier.testTag("fallback_launch_guided")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Launch Guided")
                        }
                    }
                    else -> Unit
                }

                OutlinedButton(
                    onClick = { onCopyCommand("${step.title} Rollback", step.rollbackCommand) },
                    modifier = Modifier.testTag("fallback_rollback_${step.method.name.lowercase()}")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Undo Cmd")
                }

                if (step.status != FallbackStepStatus.APPLIED) {
                    Button(
                        onClick = { onMarkOutcome(step.method, true, "") },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = purgeColors.safe,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("fallback_worked_${step.method.name.lowercase()}")
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Worked")
                    }
                }

                if (step.status != FallbackStepStatus.FAILED && step.status != FallbackStepStatus.APPLIED) {
                    OutlinedButton(
                        onClick = { onMarkOutcome(step.method, false, step.diagnosisHint) },
                        border = BorderStroke(1.dp, purgeColors.unsafe.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = purgeColors.unsafe),
                        modifier = Modifier.testTag("fallback_stepdown_${step.method.name.lowercase()}")
                    ) {
                        Icon(Icons.Default.ErrorOutline, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Blocked — Step Down")
                    }
                }
            }
        }
    }
}
