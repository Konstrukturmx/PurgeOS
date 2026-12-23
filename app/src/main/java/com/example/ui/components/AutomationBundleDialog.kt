// SPDX-License-Identifier: MIT
// Copyright (c) 2026 https://github.com/Konstrukturmx
package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.model.AdbScriptFormat
import com.example.domain.model.AutomationBundle
import com.example.domain.model.ExecutionMethod
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPurgeColors

@Composable
fun AutomationBundleDialog(
    bundle: AutomationBundle,
    selectedMethod: ExecutionMethod,
    selectedFormat: AdbScriptFormat,
    onMethodChange: (ExecutionMethod) -> Unit,
    onFormatChange: (AdbScriptFormat) -> Unit,
    onCopyScript: (label: String, content: String) -> Unit,
    onShareScript: (title: String, content: String) -> Unit,
    onExportScript: (fileName: String, content: String) -> Unit,
    onDismiss: () -> Unit
) {
    val purgeColors = LocalPurgeColors.current
    var scriptTab by remember { mutableIntStateOf(0) } // 0 = Apply, 1 = Rollback
    val activeScript = if (scriptTab == 0) bundle.applyScript else bundle.rollbackScript
    val activeLabel = if (scriptTab == 0) "Apply Workflow" else "Undo / Rollback"
    val fileSuffix = if (scriptTab == 0) "tuneup" else "tuneup_undo"
    val methods = remember { listOf(ExecutionMethod.ADB, ExecutionMethod.SHIZUKU, ExecutionMethod.ROOT) }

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
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Automated Tune-Up Bundle",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "${bundle.totalTargets} staged actions • ~${bundle.estimatedRamSavedMb} MB est. RAM",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("bundle_dialog_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close automation bundle")
                    }
                }

                // Stage Summary Pills
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { StatusPill("${bundle.removeCount} REMOVE", purgeColors.safe) }
                    item { StatusPill("${bundle.disableCount} DISABLE", purgeColors.advanced) }
                    item { StatusPill("${bundle.serviceFreezeCount} FREEZE", MaterialTheme.colorScheme.secondary) }
                    item { StatusPill("${bundle.healthThrottleCount} THROTTLE", purgeColors.expert) }
                }

                // Execution Method Selector
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(methods) { method ->
                        FilterChip(
                            selected = selectedMethod == method,
                            onClick = { onMethodChange(method) },
                            label = { Text(method.shortLabel) },
                            modifier = Modifier.testTag("bundle_method_${method.name.lowercase()}")
                        )
                    }
                }

                // Format Selector
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(AdbScriptFormat.entries) { fmt ->
                        FilterChip(
                            selected = selectedFormat == fmt,
                            onClick = { onFormatChange(fmt) },
                            label = { Text(".${fmt.extension}") },
                            modifier = Modifier.testTag("bundle_format_${fmt.name.lowercase()}")
                        )
                    }
                }

                // Apply vs Rollback Segmented Toggle
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = scriptTab == 0,
                        onClick = { scriptTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("bundle_tab_apply")
                    ) {
                        Text("Apply Script")
                    }
                    SegmentedButton(
                        selected = scriptTab == 1,
                        onClick = { scriptTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("bundle_tab_rollback")
                    ) {
                        Text("Rollback Script")
                    }
                }

                // Terminal Preview
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = purgeColors.terminalBg,
                    border = BorderStroke(1.dp, purgeColors.terminalBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 300.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState())
                            .padding(12.dp)
                    ) {
                        Text(
                            text = activeScript,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = purgeColors.terminalText
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onCopyScript(activeLabel, activeScript) },
                        enabled = bundle.totalTargets > 0,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bundle_copy_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy")
                    }
                    FilledTonalButton(
                        onClick = {
                            onExportScript("purgeos_${fileSuffix}.${selectedFormat.extension}", activeScript)
                        },
                        enabled = bundle.totalTargets > 0,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("bundle_export_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(".${selectedFormat.extension}")
                    }
                    IconButton(
                        onClick = {
                            onShareScript("PurgeOS $activeLabel", activeScript)
                        },
                        enabled = bundle.totalTargets > 0,
                        modifier = Modifier.testTag("bundle_share_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share $activeLabel script")
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
            }
        }
    }
}
