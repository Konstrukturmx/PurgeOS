// SPDX-License-Identifier: MIT
// Copyright (c) 2026 https://github.com/Konstrukturmx
package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DebloatPresetEntity
import com.example.data.script.AdbScriptGenerator
import com.example.domain.model.AdbScriptFormat
import com.example.domain.model.AdbScriptMode
import com.example.domain.model.DnsExportFormat
import com.example.domain.model.ExecutionMethod
import com.example.ui.AdbStudioState
import com.example.ui.BuiltInPresetCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPurgeColors
import com.example.ui.util.DeviceIntents
import com.example.ui.util.FormatUtils

@Composable
fun StudioScreen(
    builtInPresets: List<BuiltInPresetCard>,
    customPresets: List<DebloatPresetEntity>,
    studioState: AdbStudioState,
    onApplyBuiltInToStudio: (BuiltInPresetCard) -> Unit,
    onQueueBuiltIn: (BuiltInPresetCard) -> Unit,
    onApplyCustomPreset: (DebloatPresetEntity) -> Unit,
    onDeleteCustomPreset: (Long) -> Unit,
    onMethodChange: (ExecutionMethod) -> Unit,
    onModeChange: (AdbScriptMode) -> Unit,
    onFormatChange: (AdbScriptFormat) -> Unit,
    onCopyCommand: (label: String, cmd: String) -> Unit,
    onCopyScript: () -> Unit,
    onShareScript: () -> Unit,
    onExportScriptFile: () -> Unit,
    onExportJsonProfile: () -> Unit,
    onImportJsonProfile: () -> Unit,
    onBackupDisabledState: () -> Unit,
    onRestoreDisabledState: () -> Unit,
    onOpenDeveloperOptions: () -> Unit,
    onLaunchStudioTargetsInGuided: () -> Unit,
    onExportModuleZip: () -> Unit,
    onLaunchCanta: () -> Unit,
    onLaunchShizuku: () -> Unit,
    onExportDnsBlocklist: (DnsExportFormat) -> Unit,
    onCopyRollbackScript: () -> Unit,
    onOpenAutomationBundle: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val purgeColors = LocalPurgeColors.current
    var wirelessExpanded by remember { mutableStateOf(false) }
    var ipAddress by remember { mutableStateOf(DeviceIntents.getLocalWifiIpAddress()) }
    var pairPort by remember { mutableStateOf("") }
    var pairCode by remember { mutableStateOf("") }
    var connectPort by remember { mutableStateOf("") }
    var dnsFormat by remember { mutableStateOf(DnsExportFormat.ADGUARD_NEXTDNS) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Studio & Execution", style = MaterialTheme.typography.headlineLarge)
                        Text(
                            text = "Guided, ADB, Wireless, Shizuku, Root & State Backup",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onImportJsonProfile,
                        modifier = Modifier.testTag("studio_import_json_button")
                    ) {
                        Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import")
                    }
                }
            }

            // Automated Multi-Stage Workflow Bundle Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Automated Tune-Up Bundle",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "One staged script for Remove, Disable, Freeze & Battery Throttle + Undo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = onOpenAutomationBundle,
                            modifier = Modifier.testTag("studio_open_bundle_button")
                        ) {
                            Text("Build")
                        }
                    }
                }
            }

            // Full Disabled-State Backup & Restore Card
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
                        Text("Disabled-State Backup & Restore", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Archive every disabled package into a portable JSON file to diff or re-apply after factory resets.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onBackupDisabledState,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("studio_backup_state_button")
                            ) {
                                Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Backup State")
                            }
                            OutlinedButton(
                                onClick = onRestoreDisabledState,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("studio_restore_state_button")
                            ) {
                                Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Restore JSON")
                            }
                        }
                    }
                }
            }

            // Expandable Wireless ADB Setup & Pairing Helper
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                Icon(Icons.Default.Wifi, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Column {
                                    Text("Wireless ADB Pairing Helper", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Local IP: $ipAddress",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { ipAddress = DeviceIntents.getLocalWifiIpAddress() },
                                    modifier = Modifier.testTag("wireless_refresh_ip_button")
                                ) {
                                    Icon(
                                        Icons.Default.Refresh,
                                        contentDescription = "Refresh local Wi-Fi IP",
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                IconButton(
                                    onClick = { wirelessExpanded = !wirelessExpanded },
                                    modifier = Modifier.testTag("wireless_adb_toggle")
                                ) {
                                    Icon(
                                        if (wirelessExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = if (wirelessExpanded) "Collapse Wireless ADB helper" else "Expand Wireless ADB helper"
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = wirelessExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    "1. Open Developer Options → enable Wireless Debugging.\n" +
                                        "2. Tap \"Pair device with pairing code\" and enter values below.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = onOpenDeveloperOptions,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("wireless_open_dev_options_button")
                                ) {
                                    Icon(Icons.Default.DeveloperMode, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open Developer Options")
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = ipAddress,
                                        onValueChange = { ipAddress = it },
                                        label = { Text("Device IP") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1.4f)
                                            .testTag("wireless_ip_input")
                                    )
                                    OutlinedTextField(
                                        value = connectPort,
                                        onValueChange = { connectPort = it },
                                        label = { Text("Connect Port") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("wireless_connect_port_input")
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = pairPort,
                                        onValueChange = { pairPort = it },
                                        label = { Text("Pairing Port") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("wireless_pair_port_input")
                                    )
                                    OutlinedTextField(
                                        value = pairCode,
                                        onValueChange = { pairCode = it },
                                        label = { Text("6-Digit Code") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("wireless_pair_code_input")
                                    )
                                }

                                val pairCmd = AdbScriptGenerator.wirelessPairCommand(ipAddress, pairPort, pairCode)
                                val connectCmd = AdbScriptGenerator.wirelessConnectCommand(ipAddress, connectPort)

                                WirelessCmdRow("PAIR COMMAND", pairCmd) { onCopyCommand("Wireless ADB Pair", pairCmd) }
                                WirelessCmdRow("CONNECT COMMAND", connectCmd) { onCopyCommand("Wireless ADB Connect", connectCmd) }
                            }
                        }
                    }
                }
            }

            // Built-in Live Device Presets
            item {
                Text(text = "Dynamic Device Presets", style = MaterialTheme.typography.titleMedium)
            }

            items(builtInPresets, key = { it.id }) { preset ->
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = preset.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                StatusPill(label = preset.badge, tint = purgeColors.safe)
                            }
                            Text(
                                text = "${preset.matchedPackages.size} pkgs • ${FormatUtils.formatBytes(preset.totalReclaimableBytes)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Text(
                            text = preset.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { onApplyBuiltInToStudio(preset) },
                                enabled = preset.matchedPackages.isNotEmpty(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("preset_load_studio_${preset.id}")
                            ) {
                                Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Load Script")
                            }
                            Button(
                                onClick = { onQueueBuiltIn(preset) },
                                enabled = preset.matchedPackages.isNotEmpty(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("preset_queue_${preset.id}")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Guided Queue")
                            }
                        }
                    }
                }
            }

            // Custom Saved Presets
            if (customPresets.isNotEmpty()) {
                item {
                    Text(text = "Saved Custom Profiles (${customPresets.size})", style = MaterialTheme.typography.titleMedium)
                }

                items(customPresets, key = { it.id }) { custom ->
                    val pkgs = custom.packageList()
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = custom.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${pkgs.size} packages • ${custom.description}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            FilledTonalButton(
                                onClick = { onApplyCustomPreset(custom) },
                                modifier = Modifier.testTag("custom_preset_load_${custom.id}")
                            ) {
                                Text("Load")
                            }
                            IconButton(
                                onClick = { onDeleteCustomPreset(custom.id) },
                                modifier = Modifier.testTag("custom_preset_delete_${custom.id}")
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete preset", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            // Multi-Method Script Generator
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = "Multi-Method Script Studio", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = "${studioState.profileTitle} • ${studioState.targetPackages.size} targets",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Icon(Icons.Default.Terminal, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }

                        // Execution Method Selector (Guided / ADB / Shizuku / Root)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ExecutionMethod.entries) { method ->
                                FilterChip(
                                    selected = studioState.method == method,
                                    onClick = { onMethodChange(method) },
                                    label = { Text(method.label) },
                                    modifier = Modifier.testTag("studio_method_${method.name.lowercase()}")
                                )
                            }
                        }

                        if (studioState.method == ExecutionMethod.GUIDED) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "On-Device Guided Queue needs no PC or ADB. It walks you through system uninstall and App Info disable dialogs one app at a time.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Button(
                                        onClick = onLaunchStudioTargetsInGuided,
                                        enabled = studioState.targetPackages.isNotEmpty(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("studio_launch_guided_button")
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Launch Guided Queue (${studioState.targetPackages.size})")
                                    }
                                }
                            }
                        }

                        if (studioState.method == ExecutionMethod.MAGISK_MODULE) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "Builds a real Magisk / KernelSU / APatch systemless debloat .zip containing module.prop, customize.sh REPLACE= entries, .replace markers, and rollback instructions. Zero root required to export.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = onExportModuleZip,
                                        enabled = studioState.targetPackages.isNotEmpty(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("studio_export_module_zip_button")
                                    ) {
                                        Icon(Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Export Systemless Module (.zip)")
                                    }
                                }
                            }
                        }

                        if (studioState.method == ExecutionMethod.CANTA_HANDOFF) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "Hand off target packages directly to Canta (open-source Shizuku debloater). Copy the list or open Canta & Shizuku below.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = onLaunchCanta,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("studio_launch_canta_button")
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Open Canta")
                                        }
                                        OutlinedButton(
                                            onClick = onLaunchShizuku,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("studio_launch_shizuku_from_canta_button")
                                        ) {
                                            Text("Open Shizuku")
                                        }
                                    }
                                }
                            }
                        }

                        if (studioState.method == ExecutionMethod.DNS_SHIELD) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "Silence ad, analytics & telemetry SDKs even on locked ROMs where packages cannot be removed.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(DnsExportFormat.entries) { fmt ->
                                            FilterChip(
                                                selected = dnsFormat == fmt,
                                                onClick = { dnsFormat = fmt },
                                                label = { Text(fmt.label) },
                                                modifier = Modifier.testTag("studio_dns_fmt_${fmt.name.lowercase()}")
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = { onExportDnsBlocklist(dnsFormat) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("studio_export_dns_button")
                                    ) {
                                        Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Export ${dnsFormat.label} Blocklist")
                                    }
                                }
                            }
                        }

                        if (studioState.method == ExecutionMethod.SHIZUKU) {
                            val shizukuSnippet = remember { AdbScriptGenerator.shizukuSetupSnippet() }
                            OutlinedButton(
                                onClick = onLaunchShizuku,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("studio_launch_shizuku_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Shizuku App")
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = purgeColors.terminalBg,
                                border = BorderStroke(1.dp, purgeColors.terminalBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            "SHIZUKU (RISH) QUICK SETUP",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = purgeColors.terminalMuted
                                        )
                                        Text(
                                            text = shizukuSnippet,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                            color = purgeColors.terminalText
                                        )
                                    }
                                    IconButton(
                                        onClick = { onCopyCommand("Shizuku Setup", shizukuSnippet) },
                                        modifier = Modifier.testTag("studio_copy_shizuku_setup_button")
                                    ) {
                                        Icon(
                                            Icons.Default.ContentCopy,
                                            contentDescription = "Copy Shizuku setup snippet",
                                            tint = purgeColors.safe
                                        )
                                    }
                                }
                            }
                        }

                        // Action Mode Selector
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AdbScriptMode.entries) { mode ->
                                FilterChip(
                                    selected = studioState.mode == mode,
                                    onClick = { onModeChange(mode) },
                                    label = { Text(mode.label) },
                                    modifier = Modifier.testTag("studio_mode_${mode.name.lowercase()}")
                                )
                            }
                        }

                        Text(
                            text = "${studioState.method.description} ${studioState.mode.description}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Format Selector
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AdbScriptFormat.entries) { format ->
                                FilterChip(
                                    selected = studioState.format == format,
                                    onClick = { onFormatChange(format) },
                                    label = { Text(format.label) },
                                    modifier = Modifier.testTag("studio_format_${format.name.lowercase()}")
                                )
                            }
                        }

                        // Monospace Terminal Output Preview
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = purgeColors.terminalBg,
                            border = BorderStroke(1.dp, purgeColors.terminalBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = studioState.generatedScript,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    color = purgeColors.terminalText
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onCopyScript,
                                enabled = studioState.targetPackages.isNotEmpty(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("studio_copy_button")
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy")
                            }
                            FilledTonalButton(
                                onClick = onExportScriptFile,
                                enabled = studioState.targetPackages.isNotEmpty(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("studio_export_script_button")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(".${studioState.format.extension}")
                            }
                            IconButton(
                                onClick = onShareScript,
                                enabled = studioState.targetPackages.isNotEmpty(),
                                modifier = Modifier.testTag("studio_share_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Share script")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onCopyRollbackScript,
                                enabled = studioState.targetPackages.isNotEmpty(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("studio_copy_rollback_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy Undo Script")
                            }
                            OutlinedButton(
                                onClick = onExportJsonProfile,
                                enabled = studioState.targetPackages.isNotEmpty(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("studio_export_json_button")
                            ) {
                                Text("Export .json")
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun WirelessCmdRow(label: String, command: String, onCopy: () -> Unit) {
    val purgeColors = LocalPurgeColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = purgeColors.terminalBg,
        border = BorderStroke(1.dp, purgeColors.terminalBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = purgeColors.terminalMuted)
                Text(
                    command,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = purgeColors.terminalText
                )
            }
            IconButton(onClick = onCopy) {
                Icon(Icons.Default.ContentCopy, contentDescription = "Copy $label", tint = purgeColors.safe)
            }
        }
    }
}
