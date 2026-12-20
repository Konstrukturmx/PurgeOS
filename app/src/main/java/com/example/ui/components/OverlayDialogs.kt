// SPDX-License-Identifier: MIT
// Copyright (c) 2026 https://github.com/Konstrukturmx
package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.DeviceSnapshotEntity
import com.example.data.script.AdbScriptGenerator
import com.example.domain.model.AdbScriptMode
import com.example.domain.model.RestoreItemStatus
import com.example.domain.model.SnapshotDiffItem
import com.example.domain.model.SnapshotDiffResult
import com.example.domain.model.StateRestorePlan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPurgeColors
import com.example.ui.util.FormatUtils

@Composable
fun SnapshotDiffDialog(
    diff: SnapshotDiffResult,
    onCopyRollback: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val purgeColors = LocalPurgeColors.current
    var selectedTab by remember { mutableIntStateOf(0) }

    val tabs = listOf(
        "Removed (${diff.removed.size})",
        "Disabled (${diff.disabled.size})",
        "Enabled (${diff.reEnabled.size})",
        "Added (${diff.added.size})"
    )

    val activeItems: List<SnapshotDiffItem> = when (selectedTab) {
        0 -> diff.removed
        1 -> diff.disabled
        2 -> diff.reEnabled
        else -> diff.added
    }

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
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Snapshot Diff", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${diff.baseLabel}  →  ${diff.targetLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("diff_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close diff")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Delta Summary Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DeltaStatBox(
                        label = "PACKAGES",
                        value = if (diff.packageDelta > 0) "+${diff.packageDelta}" else "${diff.packageDelta}",
                        accent = if (diff.packageDelta <= 0) purgeColors.safe else purgeColors.advanced,
                        modifier = Modifier.weight(1f)
                    )
                    DeltaStatBox(
                        label = "SIZE DELTA",
                        value = FormatUtils.formatBytes(diff.bytesDelta),
                        accent = if (diff.bytesDelta <= 0) purgeColors.safe else purgeColors.advanced,
                        modifier = Modifier.weight(1f)
                    )
                    DeltaStatBox(
                        label = "SCORE",
                        value = if (diff.cleanlinessDelta >= 0) "+${diff.cleanlinessDelta}" else "${diff.cleanlinessDelta}",
                        accent = if (diff.cleanlinessDelta >= 0) purgeColors.safe else purgeColors.unsafe,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                PrimaryTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent
                ) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("diff_tab_$idx")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (activeItems.isEmpty()) {
                    Text(
                        text = "No package changes in this category.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(activeItems, key = { it.packageName }) { item ->
                            val rollback = when (selectedTab) {
                                0 -> AdbScriptGenerator.singlePackageCommand(item.packageName, AdbScriptMode.RESTORE_INSTALL)
                                1 -> AdbScriptGenerator.singlePackageCommand(item.packageName, AdbScriptMode.RESTORE_ENABLE)
                                else -> null
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.appName,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.packageName,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${item.detailNote} • ${FormatUtils.formatBytes(item.apkSizeBytes)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (rollback != null) {
                                        IconButton(
                                            onClick = { onCopyRollback(rollback) },
                                            modifier = Modifier.testTag("diff_copy_rollback_${item.packageName}")
                                        ) {
                                            Icon(
                                                Icons.Default.ContentCopy,
                                                contentDescription = "Copy rollback command",
                                                tint = purgeColors.safe,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("diff_done_button")
                ) {
                    Text("Close Comparison")
                }
            }
        }
    }
}

@Composable
fun StateRestoreDialog(
    plan: StateRestorePlan,
    onLaunchGuidedQueue: () -> Unit,
    onLoadInStudio: () -> Unit,
    onDismiss: () -> Unit
) {
    val purgeColors = LocalPurgeColors.current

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
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Restore Disabled State", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "From ${plan.sourceDevice} • ${plan.sourceAndroid}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("restore_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close restore dialog")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DeltaStatBox("TO DISABLE", "${plan.needsDisableCount}", purgeColors.advanced, Modifier.weight(1f))
                    DeltaStatBox("MATCHED", "${plan.alreadyDisabledCount}", purgeColors.safe, Modifier.weight(1f))
                    DeltaStatBox("MISSING", "${plan.missingCount}", purgeColors.unlisted, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(plan.items, key = { it.packageName }) { item ->
                        val tint = when (item.status) {
                            RestoreItemStatus.NEEDS_DISABLE -> purgeColors.advanced
                            RestoreItemStatus.ALREADY_DISABLED -> purgeColors.safe
                            RestoreItemStatus.NOT_INSTALLED -> purgeColors.unlisted
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.appName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.packageName,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                StatusPill(label = item.status.label, tint = tint)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onLoadInStudio,
                        enabled = plan.needsDisableCount > 0,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("restore_load_studio_button")
                    ) {
                        Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Script Studio")
                    }
                    Button(
                        onClick = onLaunchGuidedQueue,
                        enabled = plan.needsDisableCount > 0,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("restore_guided_queue_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Guided Queue")
                    }
                }
            }
        }
    }
}

@Composable
private fun DeltaStatBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SaveSnapshotDialog(
    defaultLabel: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var label by remember(defaultLabel) { mutableStateOf(defaultLabel) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Capture Snapshot", style = MaterialTheme.typography.titleLarge)
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("save_snapshot_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close snapshot dialog")
                    }
                }
                Text(
                    "Name this ROM baseline so you can easily compare before and after updates or debloating.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Snapshot Label") },
                    placeholder = { Text("e.g., Before OS Update") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_snapshot_label_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_snapshot_cancel_button")
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            onSave(label.trim().ifBlank { defaultLabel })
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_snapshot_confirm_button")
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}

@Composable
fun SnapshotComparePickerDialog(
    snapshots: List<DeviceSnapshotEntity>,
    onCompare: (base: DeviceSnapshotEntity, target: DeviceSnapshotEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var baseId by remember(snapshots) {
        mutableStateOf(snapshots.getOrNull(1)?.id ?: snapshots.firstOrNull()?.id)
    }
    var targetId by remember(snapshots) {
        mutableStateOf(snapshots.firstOrNull()?.id)
    }
    var pickingBase by remember { mutableStateOf(true) }

    val baseSnap = snapshots.find { it.id == baseId }
    val targetSnap = snapshots.find { it.id == targetId }
    val canCompare = baseSnap != null && targetSnap != null && baseSnap.id != targetSnap.id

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
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Compare Any 2 Snapshots", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Select a baseline (Before) and target (After) snapshot.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("compare_picker_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close compare picker")
                    }
                }

                PrimaryTabRow(
                    selectedTabIndex = if (pickingBase) 0 else 1,
                    containerColor = Color.Transparent
                ) {
                    Tab(
                        selected = pickingBase,
                        onClick = { pickingBase = true },
                        text = {
                            Text(
                                "Before: ${baseSnap?.label ?: "Select"}",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        modifier = Modifier.testTag("compare_picker_tab_base")
                    )
                    Tab(
                        selected = !pickingBase,
                        onClick = { pickingBase = false },
                        text = {
                            Text(
                                "After: ${targetSnap?.label ?: "Select"}",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        modifier = Modifier.testTag("compare_picker_tab_target")
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(snapshots, key = { it.id }) { snap ->
                        val isSelected = if (pickingBase) snap.id == baseId else snap.id == targetId
                        Surface(
                            onClick = {
                                if (pickingBase) {
                                    baseId = snap.id
                                } else {
                                    targetId = snap.id
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.testTag("compare_picker_item_${snap.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = {
                                        if (pickingBase) baseId = snap.id else targetId = snap.id
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = snap.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Score ${snap.cleanlinessScore}/100 • ${snap.totalPackages} pkgs • ${FormatUtils.formatDateTime(snap.timestamp)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                if (baseId == targetId) {
                    Text(
                        "Choose two different snapshots to compute a diff.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("compare_picker_cancel_button")
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            if (baseSnap != null && targetSnap != null) {
                                onCompare(baseSnap, targetSnap)
                                onDismiss()
                            }
                        },
                        enabled = canCompare,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("compare_picker_confirm_button")
                    ) {
                        Text("Compare")
                    }
                }
            }
        }
    }
}
