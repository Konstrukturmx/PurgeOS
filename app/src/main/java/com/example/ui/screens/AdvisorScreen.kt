// SPDX-License-Identifier: MIT
// Copyright (c) 2026 https://github.com/Konstrukturmx
package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SettingsApplications
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AutomationPlaybook
import com.example.domain.model.DeviceHealthReport
import com.example.domain.model.DevicePackage
import com.example.domain.model.RecommendedAction
import com.example.domain.model.SmartRecommendation
import com.example.ui.components.CleanlinessArcGauge
import com.example.ui.components.PackageIconBox
import com.example.ui.components.StatusPill
import com.example.ui.components.tvFocusRing
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPurgeColors
import java.util.Locale

@Composable
fun AdvisorScreen(
    report: DeviceHealthReport,
    autoSnapshotEnabled: Boolean,
    loadIcon: suspend (String) -> ImageBitmap?,
    onRescanHealth: () -> Unit,
    onToggleAutoSnapshot: (Boolean) -> Unit,
    onOpenAutomationBundle: () -> Unit,
    onRunPlaybookQueue: (AutomationPlaybook) -> Unit,
    onLoadPlaybookInStudio: (AutomationPlaybook) -> Unit,
    onUninstall: (DevicePackage) -> Unit,
    onOpenSettings: (DevicePackage) -> Unit,
    onCopyCommand: (label: String, command: String) -> Unit,
    onOpenFallbackCascade: (DevicePackage) -> Unit,
    onInspectPackage: (DevicePackage) -> Unit,
    onIgnorePackage: (DevicePackage) -> Unit,
    onResetIgnored: () -> Unit,
    modifier: Modifier = Modifier
) {
    val purgeColors = LocalPurgeColors.current
    var activeTab by remember { mutableIntStateOf(0) } // 0=All, 1=Remove, 2=Disable, 3=Services, 4=Health

    val visibleRecommendations = remember(report, activeTab) {
        when (activeTab) {
            1 -> report.removeSuggestions
            2 -> report.disableSuggestions
            3 -> report.serviceSuggestions
            4 -> report.healthDrainerSuggestions
            else -> report.recommendations
        }
    }

    val tabOptions = remember(report) {
        listOf(
            "All (${report.recommendations.size})",
            "Remove (${report.removeSuggestions.size})",
            "Disable (${report.disableSuggestions.size})",
            "Services (${report.serviceSuggestions.size})",
            "Health (${report.healthDrainerSuggestions.size})"
        )
    }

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
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Smart Advisor",
                            style = MaterialTheme.typography.headlineLarge
                        )
                        Text(
                            text = "Background services, battery drainers & workflow automation",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onRescanHealth,
                        modifier = Modifier.testTag("advisor_rescan_button")
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Rescan device health and services",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Live Device Health & Services Hero Card
            item {
                HealthOverviewCard(
                    report = report,
                    onOpenAutomationBundle = onOpenAutomationBundle,
                    onRescanHealth = onRescanHealth
                )
            }

            // Automation Settings Strip
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Auto-Snapshot Before Workflows",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Saves a rollback manifest before launching any playbook.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoSnapshotEnabled,
                            onCheckedChange = onToggleAutoSnapshot,
                            modifier = Modifier.testTag("advisor_auto_snapshot_switch")
                        )
                    }
                }
            }

            // Automated Workflow Playbooks Carousel
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Automated Playbooks",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        TextButton(
                            onClick = onOpenAutomationBundle,
                            modifier = Modifier.testTag("advisor_open_bundle_button")
                        ) {
                            Text("Export Full Bundle")
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(report.playbooks, key = { it.id }) { playbook ->
                            PlaybookCard(
                                playbook = playbook,
                                onRunQueue = { onRunPlaybookQueue(playbook) },
                                onLoadStudio = { onLoadPlaybookInStudio(playbook) }
                            )
                        }
                    }
                }
            }

            // Category Filter Tabs
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Action Recommendations",
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (report.ignoredCount > 0) {
                            TextButton(
                                onClick = onResetIgnored,
                                modifier = Modifier.testTag("advisor_reset_ignored_button")
                            ) {
                                Icon(
                                    Icons.Default.RestartAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Reset Kept (${report.ignoredCount})")
                            }
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(tabOptions.indices.toList()) { index ->
                            FilterChip(
                                selected = activeTab == index,
                                onClick = { activeTab = index },
                                label = { Text(tabOptions[index]) },
                                modifier = Modifier.testTag("advisor_tab_$index")
                            )
                        }
                    }
                }
            }

            // Empty State or Recommendation Cards
            if (visibleRecommendations.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, purgeColors.safe.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = purgeColors.safe,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Looking Clean Here",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "No active suggestions in this category right now. Enable Usage Access on Overview for deeper 30-day dormancy checks.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(
                    items = visibleRecommendations,
                    key = { "${it.action.name}_${it.pkg.packageName}" }
                ) { rec ->
                    RecommendationCard(
                        rec = rec,
                        loadIcon = loadIcon,
                        onUninstall = { onUninstall(rec.pkg) },
                        onOpenSettings = { onOpenSettings(rec.pkg) },
                        onCopyCmd = {
                            onCopyCommand("${rec.action.label} ${rec.pkg.appName}", rec.suggestedCommand)
                        },
                        onOpenFallback = { onOpenFallbackCascade(rec.pkg) },
                        onInspect = { onInspectPackage(rec.pkg) },
                        onKeep = { onIgnorePackage(rec.pkg) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun HealthOverviewCard(
    report: DeviceHealthReport,
    onOpenAutomationBundle: () -> Unit,
    onRescanHealth: () -> Unit
) {
    val purgeColors = LocalPurgeColors.current
    val snap = report.healthSnapshot

    Card(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF0A1118),
                            Color(0xFF101E2B),
                            Color(0xFF0B161E)
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CleanlinessArcGauge(score = report.overallHealthScore, size = 94.dp)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.HealthAndSafety,
                                contentDescription = null,
                                tint = purgeColors.safe,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "HEALTH & SERVICES AUDIT",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = purgeColors.safe
                            )
                        }
                        Text(
                            text = "${report.recommendations.size} Actionable Targets",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "${report.totalBackgroundServices} bg services • ~${report.totalEstimatedRamSavingsMb} MB est. RAM • up to ~${report.totalEstimatedDrainReductionPct}% less drain",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFB5C7D8)
                        )
                    }
                }

                // Live Hardware Telemetry Pills
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (snap.totalRamMb > 0) {
                        item {
                            StatusPill(
                                label = "RAM ${(snap.ramUsedFraction * 100).toInt()}% (${snap.availableRamMb} MB free)",
                                tint = if (snap.isRamTight) purgeColors.unsafe else Color(0xFF38BDF8)
                            )
                        }
                    }
                    snap.batteryPercent?.let { pct ->
                        item {
                            StatusPill(
                                label = "${if (snap.isCharging) "CHG " else "BAT "}$pct%",
                                tint = if (pct <= 20) purgeColors.unsafe else purgeColors.safe
                            )
                        }
                    }
                    snap.batteryTempCelsius?.let { temp ->
                        item {
                            StatusPill(
                                label = String.format(Locale.US, "%.1f°C • %s", temp, snap.batteryHealth.label),
                                tint = if (snap.isThermalElevated) purgeColors.unsafe else purgeColors.safe
                            )
                        }
                    }
                    if (snap.powerSaveMode) {
                        item {
                            StatusPill("POWER SAVE ON", purgeColors.advanced)
                        }
                    }
                }

                if (snap.totalRamMb > 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.Memory,
                                    contentDescription = null,
                                    tint = Color(0xFF94A3B8),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Live Memory Pressure",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                            Text(
                                text = "${snap.usedRamMb} / ${snap.totalRamMb} MB",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = Color(0xFFE2E8F0)
                            )
                        }
                        LinearProgressIndicator(
                            progress = { snap.ramUsedFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = if (snap.isRamTight) purgeColors.unsafe else purgeColors.safe,
                            trackColor = Color.White.copy(alpha = 0.14f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOpenAutomationBundle,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("advisor_hero_bundle_button")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Build Auto-Fix Bundle")
                    }
                    OutlinedButton(
                        onClick = onRescanHealth,
                        border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.6f)),
                        modifier = Modifier.testTag("advisor_hero_rescan_button")
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Deep rescan",
                            tint = Color(0xFFE0F2FE),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Scan", color = Color(0xFFE0F2FE))
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaybookCard(
    playbook: AutomationPlaybook,
    onRunQueue: () -> Unit,
    onLoadStudio: () -> Unit
) {
    val purgeColors = LocalPurgeColors.current
    val accent = when (playbook.kind.shortBadge) {
        "AUTO ALL" -> MaterialTheme.colorScheme.primary
        "BATTERY" -> purgeColors.expert
        "SERVICES" -> MaterialTheme.colorScheme.secondary
        "BOOT" -> purgeColors.advanced
        else -> purgeColors.safe
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier
            .width(280.dp)
            .tvFocusRing(RoundedCornerShape(16.dp), accent)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatusPill(playbook.kind.shortBadge, accent)
                Text(
                    text = "${playbook.targetPackageNames.size} pkgs",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = accent
                )
            }
            Text(
                text = playbook.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = playbook.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "~${playbook.estimatedRamSavedMb} MB est. RAM • ~${playbook.estimatedDrainReductionPct}% drain trim",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onRunQueue,
                    enabled = playbook.targetPackageNames.isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("playbook_run_${playbook.id}")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Run")
                }
                FilledTonalButton(
                    onClick = onLoadStudio,
                    enabled = playbook.targetPackageNames.isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("playbook_studio_${playbook.id}")
                ) {
                    Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Script")
                }
            }
        }
    }
}

@Composable
private fun RecommendationCard(
    rec: SmartRecommendation,
    loadIcon: suspend (String) -> ImageBitmap?,
    onUninstall: () -> Unit,
    onOpenSettings: () -> Unit,
    onCopyCmd: () -> Unit,
    onOpenFallback: () -> Unit,
    onInspect: () -> Unit,
    onKeep: () -> Unit
) {
    val purgeColors = LocalPurgeColors.current
    val actionTint = when (rec.action) {
        RecommendedAction.REMOVE -> purgeColors.safe
        RecommendedAction.DISABLE -> purgeColors.advanced
        RecommendedAction.RESTRICT_SERVICE -> MaterialTheme.colorScheme.secondary
        RecommendedAction.HEALTH_DRAINER -> purgeColors.unsafe
    }

    Card(
        onClick = onInspect,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, actionTint.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusRing(RoundedCornerShape(16.dp), actionTint)
            .testTag("advisor_card_${rec.pkg.packageName}")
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
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PackageIconBox(
                    packageName = rec.pkg.packageName,
                    appName = rec.pkg.appName,
                    loadIcon = loadIcon,
                    size = 42.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = rec.pkg.appName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = rec.pkg.packageName,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(rec.action.shortBadge, actionTint)
            }

            // Impact Pills
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item { StatusPill("PRIO ${rec.priorityScore}", actionTint) }
                item { StatusPill("~${rec.estimatedRamSavedMb} MB RAM", MaterialTheme.colorScheme.primary) }
                item { StatusPill("-${rec.estimatedDrainReductionPct}% est. drain", purgeColors.expert) }
                if (rec.pkg.serviceCount > 0) {
                    item { StatusPill("${rec.pkg.serviceCount} svc", MaterialTheme.colorScheme.secondary) }
                }
                item { StatusPill(rec.recommendedMethod.shortLabel, MaterialTheme.colorScheme.onSurfaceVariant) }
            }

            // Reasons
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                rec.reasons.forEach { reason ->
                    Text(
                        text = "• $reason",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (rec.action == RecommendedAction.REMOVE && rec.pkg.canDirectUninstall) {
                    Button(
                        onClick = onUninstall,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("advisor_uninstall_${rec.pkg.packageName}")
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Uninstall")
                    }
                } else {
                    FilledTonalButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("advisor_restrict_${rec.pkg.packageName}")
                    ) {
                        Icon(
                            if (rec.action == RecommendedAction.HEALTH_DRAINER) Icons.Default.BatteryStd
                            else if (rec.action == RecommendedAction.RESTRICT_SERVICE) Icons.Default.Block
                            else Icons.Default.SettingsApplications,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            when (rec.action) {
                                RecommendedAction.HEALTH_DRAINER -> "Restrict"
                                RecommendedAction.RESTRICT_SERVICE -> "Force Stop"
                                else -> "Disable"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                OutlinedButton(
                    onClick = onOpenFallback,
                    modifier = Modifier.testTag("advisor_fallback_${rec.pkg.packageName}")
                ) {
                    Text("Cascade")
                }
                IconButton(
                    onClick = onCopyCmd,
                    modifier = Modifier.testTag("advisor_copy_${rec.pkg.packageName}")
                ) {
                    Icon(
                        Icons.Default.ContentCopy,
                        contentDescription = "Copy recommended command for ${rec.pkg.appName}",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onKeep,
                    modifier = Modifier.testTag("advisor_keep_${rec.pkg.packageName}")
                ) {
                    Icon(
                        Icons.Default.VisibilityOff,
                        contentDescription = "Keep ${rec.pkg.appName} and hide suggestion",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
