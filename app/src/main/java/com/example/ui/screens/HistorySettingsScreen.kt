// SPDX-License-Identifier: MIT
// Copyright (c) 2026 https://github.com/Konstrukturmx
package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Shop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DebloatActionEntity
import com.example.data.local.DeviceSnapshotEntity
import com.example.domain.model.AdbScriptMode
import com.example.domain.model.AppThemeMode
import com.example.domain.model.ExecutionMethod
import com.example.domain.model.UserPreferences
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPurgeColors
import com.example.ui.util.FormatUtils

@Composable
fun HistorySettingsScreen(
    actions: List<DebloatActionEntity>,
    snapshots: List<DeviceSnapshotEntity>,
    preferences: UserPreferences,
    hasUsageStatsAccess: Boolean,
    isSyncingUad: Boolean,
    onCopyRollback: (String) -> Unit,
    onOpenPlayStore: (String) -> Unit,
    onDeleteAction: (Long) -> Unit,
    onClearActions: () -> Unit,
    onExportAuditReport: () -> Unit,
    onTakeSnapshot: () -> Unit,
    onCompareSnapshotLive: (DeviceSnapshotEntity) -> Unit,
    onCompareLatestTwo: (DeviceSnapshotEntity, DeviceSnapshotEntity) -> Unit,
    onOpenSnapshotComparePicker: () -> Unit,
    onDeleteSnapshot: (Long) -> Unit,
    onSafetyLockChange: (Boolean) -> Unit,
    onExpertModeChange: (Boolean) -> Unit,
    onDefaultExecutionMethodChange: (ExecutionMethod) -> Unit,
    onDefaultAdbModeChange: (AdbScriptMode) -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onSyncUadCatalog: () -> Unit,
    onImportUadJson: () -> Unit,
    onClearUadCache: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenAboutLicense: () -> Unit,
    modifier: Modifier = Modifier
) {
    val purgeColors = LocalPurgeColors.current
    var sectionIndex by remember { mutableIntStateOf(0) }
    val sections = listOf("Audit Log", "Snapshots", "Safety")

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(text = "History & Safety", style = MaterialTheme.typography.headlineLarge)

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                sections.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = sectionIndex == idx,
                        onClick = { sectionIndex = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = sections.size),
                        modifier = Modifier.testTag("history_segment_$idx")
                    ) {
                        Text(label)
                    }
                }
            }

            when (sectionIndex) {
                // --- Audit & Rollback Log ---
                0 -> {
                    if (actions.isEmpty()) {
                        EmptyShieldCard(
                            title = "Clean Audit Slate",
                            description = "Uninstall prompts, disabled packages, and generated ADB/Shizuku/Root scripts are logged here with 1-tap rollback commands."
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${actions.size} logged ops",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilledTonalButton(
                                    onClick = onExportAuditReport,
                                    modifier = Modifier.testTag("export_audit_report_button")
                                ) {
                                    Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Export .md")
                                }
                                OutlinedButton(
                                    onClick = onClearActions,
                                    modifier = Modifier.testTag("clear_audit_log_button")
                                ) {
                                    Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Clear")
                                }
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 18.dp)
                        ) {
                            items(actions, key = { it.id }) { action ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = action.appName,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = action.packageName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            StatusPill(
                                                label = action.actionType.replace("_", " "),
                                                tint = MaterialTheme.colorScheme.secondary
                                            )
                                        }

                                        Text(
                                            text = "${action.notes} • ${FormatUtils.formatDateTime(action.timestamp)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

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
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("ROLLBACK COMMAND", style = MaterialTheme.typography.labelSmall, color = purgeColors.terminalMuted)
                                                    Text(
                                                        text = action.adbRollbackCommand,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                                        color = purgeColors.terminalText,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { onCopyRollback(action.adbRollbackCommand) },
                                                    modifier = Modifier.testTag("copy_rollback_${action.id}")
                                                ) {
                                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy rollback command", tint = purgeColors.safe)
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (action.packageName.contains(".")) {
                                                FilledTonalButton(
                                                    onClick = { onOpenPlayStore(action.packageName) },
                                                    modifier = Modifier.testTag("play_restore_${action.id}")
                                                ) {
                                                    Icon(Icons.Default.Shop, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("Play Store")
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.width(1.dp))
                                            }
                                            IconButton(
                                                onClick = { onDeleteAction(action.id) },
                                                modifier = Modifier.testTag("delete_action_${action.id}")
                                            ) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Remove log entry", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // --- ROM Snapshots & Diff Comparator ---
                1 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onTakeSnapshot,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("history_take_snapshot_button")
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Capture Snapshot")
                        }
                        if (snapshots.size >= 2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { onCompareLatestTwo(snapshots[1], snapshots[0]) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("compare_latest_two_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Diff Last 2")
                                }
                                OutlinedButton(
                                    onClick = onOpenSnapshotComparePicker,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("compare_any_two_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Compare Any 2")
                                }
                            }
                        }
                    }

                    if (snapshots.isEmpty()) {
                        EmptyShieldCard(
                            title = "No Snapshots Yet",
                            description = "Capture a baseline ROM snapshot before debloating so PurgeOS can diff removed, disabled, and newly added apps."
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 18.dp)
                        ) {
                            items(snapshots, key = { it.id }) { snap ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(text = snap.label, style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    text = "Score ${snap.cleanlinessScore}/100 • ${snap.totalPackages} pkgs (${snap.disabledPackages} disabled)",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = "APK: ${FormatUtils.formatBytes(snap.totalApkBytes)} • Safe Bloat: ${snap.recommendedBloatCount}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(
                                                onClick = { onDeleteSnapshot(snap.id) },
                                                modifier = Modifier.testTag("delete_snapshot_${snap.id}")
                                            ) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete snapshot", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { onCompareSnapshotLive(snap) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("diff_snapshot_live_${snap.id}")
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Compare vs Live Device")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // --- Safety, Catalog & About Settings ---
                2 -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        item {
                            SettingToggleCard(
                                title = "Critical System Safety Lock",
                                subtitle = "Blocks UNSAFE core Android packages from accidental batch selection.",
                                checked = preferences.safetyLockEnabled,
                                onCheckedChange = onSafetyLockChange,
                                testTag = "setting_safety_lock_switch"
                            )
                        }

                        item {
                            SettingToggleCard(
                                title = "Expert Partition Mode",
                                subtitle = "Expose low-level /apex Mainline modules in the Package Explorer.",
                                checked = preferences.expertModeEnabled,
                                onCheckedChange = onExpertModeChange,
                                testTag = "setting_expert_mode_switch"
                            )
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("UAD-ng Community Catalog", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        if (preferences.uadRuleCount > 0) "${preferences.uadRuleCount} rules cached locally." else "Using embedded offline rules.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilledTonalButton(
                                            onClick = onSyncUadCatalog,
                                            enabled = !isSyncingUad,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("setting_sync_uad_button")
                                        ) {
                                            Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(if (isSyncingUad) "Syncing…" else "Sync Online")
                                        }
                                        OutlinedButton(
                                            onClick = onImportUadJson,
                                            enabled = !isSyncingUad,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("setting_import_uad_button")
                                        ) {
                                            Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Import JSON")
                                        }
                                    }
                                    if (preferences.uadRuleCount > 0) {
                                        OutlinedButton(
                                            onClick = onClearUadCache,
                                            enabled = !isSyncingUad,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("setting_revert_uad_button")
                                        ) {
                                            Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Revert to Built-in Catalog")
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("Default Script Method", style = MaterialTheme.typography.titleMedium)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(ExecutionMethod.entries) { m ->
                                            FilterChip(
                                                selected = preferences.defaultExecutionMethod == m,
                                                onClick = { onDefaultExecutionMethodChange(m) },
                                                label = { Text(m.shortLabel) },
                                                modifier = Modifier.testTag("pref_exec_${m.name.lowercase()}")
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("Default ADB Action", style = MaterialTheme.typography.titleMedium)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(
                                            listOf(
                                                AdbScriptMode.UNINSTALL_USER_0,
                                                AdbScriptMode.DISABLE_USER_0,
                                                AdbScriptMode.SUSPEND_USER_0,
                                                AdbScriptMode.APPOPS_THROTTLE
                                            )
                                        ) { mode ->
                                            FilterChip(
                                                selected = preferences.defaultAdbMode == mode,
                                                onClick = { onDefaultAdbModeChange(mode) },
                                                label = { Text(mode.label) },
                                                modifier = Modifier.testTag("pref_adb_${mode.name.lowercase()}")
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("Interface Appearance", style = MaterialTheme.typography.titleMedium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        AppThemeMode.entries.forEach { mode ->
                                            FilterChip(
                                                selected = preferences.themeMode == mode,
                                                onClick = { onThemeModeChange(mode) },
                                                label = { Text(mode.label) },
                                                modifier = Modifier.testTag("pref_theme_${mode.name.lowercase()}")
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Usage Access Permission", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = if (hasUsageStatsAccess) "Granted — 30-day dormancy scoring active" else "Enable in Settings for dormancy risk analysis",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    FilledTonalButton(
                                        onClick = onOpenUsageAccess,
                                        modifier = Modifier.testTag("setting_usage_access_button")
                                    ) {
                                        Text(if (hasUsageStatsAccess) "Manage" else "Grant")
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                onClick = onOpenAboutLicense,
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                modifier = Modifier.testTag("setting_about_license_card")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("About PurgeOS & MIT License", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "Open-source license, UAD-ng credits & github.com/Konstrukturmx",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill("MIT", purgeColors.safe)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = Modifier.testTag(testTag))
        }
    }
}

@Composable
private fun EmptyShieldCard(title: String, description: String) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_shield_clean_1797662085680),
                contentDescription = "Protected clean system shield",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(160.dp, 120.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Text(text = title, style = MaterialTheme.typography.titleLarge)
            Text(text = description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
