package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.DevicesOther
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DeviceSnapshotEntity
import com.example.domain.model.CapabilityReport
import com.example.domain.model.DeviceFormFactor
import com.example.domain.model.DeviceHealthReport
import com.example.domain.model.DeviceTelemetrySummary
import com.example.domain.model.PartitionType
import com.example.domain.model.SafetyTier
import com.example.domain.model.UserPreferences
import com.example.ui.ScanUiState
import com.example.ui.components.CleanlinessArcGauge
import com.example.ui.components.SegmentedTelemetryBar
import com.example.ui.components.StatusPill
import com.example.ui.components.tvFocusRing
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPurgeColors
import com.example.ui.util.FormatUtils

@Composable
fun OverviewScreen(
    scanState: ScanUiState,
    preferences: UserPreferences,
    isSyncingUad: Boolean,
    latestSnapshot: DeviceSnapshotEntity?,
    onRescan: () -> Unit,
    onSyncUadCatalog: () -> Unit,
    onImportUadJson: () -> Unit,
    onOpenAboutLicense: () -> Unit,
    onQueueRecommendedBloat: () -> Unit,
    onOpenSlowingAppsFilter: () -> Unit,
    onOpenFormFactorPackFilter: () -> Unit,
    onSelectTargetFormFactor: (DeviceFormFactor?) -> Unit,
    onOpenHighRiskFilter: () -> Unit,
    onOpenTelemetryFilter: () -> Unit,
    onOpenDormantFilter: () -> Unit,
    onOpenAdbStudio: () -> Unit,
    onTakeSnapshot: () -> Unit,
    onCompareSnapshot: (DeviceSnapshotEntity) -> Unit,
    onRequestUsageAccess: () -> Unit,
    onOpenTier: (SafetyTier) -> Unit,
    advisorReport: DeviceHealthReport = DeviceHealthReport(),
    onOpenAdvisor: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val purgeColors = LocalPurgeColors.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        when (scanState) {
            is ScanUiState.Loading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 3.dp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Scanning Device Partitions…",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Analyzing packages, wake-locks, trackers & UAD-ng catalog",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            is ScanUiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Package Scan Interrupted",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = scanState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onRescan,
                        modifier = Modifier.testTag("retry_scan_button")
                    ) {
                        Text("Retry Scan")
                    }
                }
            }

            is ScanUiState.Ready -> {
                val telemetry = scanState.telemetry
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Top Brand Bar with MIT Badge & About button
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "PurgeOS",
                                        style = MaterialTheme.typography.headlineLarge
                                    )
                                    StatusPill(label = "MIT FOSS", tint = purgeColors.safe)
                                }
                                Text(
                                    text = "${telemetry.hardware.manufacturer} ${telemetry.hardware.model} • Android ${telemetry.hardware.androidVersion} (API ${telemetry.hardware.sdkInt})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = onOpenAboutLicense,
                                    modifier = Modifier.testTag("overview_about_button")
                                ) {
                                    Icon(
                                        Icons.Default.Info,
                                        contentDescription = "About and MIT license",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = onRescan,
                                    modifier = Modifier.testTag("overview_rescan_button")
                                ) {
                                    Icon(
                                        Icons.Default.Refresh,
                                        contentDescription = "Rescan device packages",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    // Hero Telemetry Card
                    item {
                        HeroTelemetryCard(
                            telemetry = telemetry,
                            onQueueRecommendedBloat = onQueueRecommendedBloat,
                            onOpenAdbStudio = onOpenAdbStudio
                        )
                    }

                    // Smart Health, Background Services & Workflow Advisor Entry Card
                    item {
                        Surface(
                            onClick = onOpenAdvisor,
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvFocusRing(RoundedCornerShape(18.dp), MaterialTheme.colorScheme.primary)
                                .testTag("overview_open_advisor_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.HealthAndSafety,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Smart Health & Service Advisor",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = if (advisorReport.recommendations.isNotEmpty()) {
                                            "${advisorReport.recommendations.size} tips • ${advisorReport.serviceSuggestions.size} service • ${advisorReport.healthDrainerSuggestions.size} drainer • ~${advisorReport.totalEstimatedRamSavingsMb} MB RAM"
                                        } else {
                                            "Scan background services, battery drainers & auto-playbooks"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Open Smart Advisor",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Device Profile, Capabilities & Multi-Form-Factor Target Switcher
                    item {
                        DeviceCapabilitiesCard(
                            report = telemetry.capabilityReport,
                            selectedOverride = preferences.targetFormFactorOverride,
                            slowingAppsCount = telemetry.slowingAppsCount,
                            avgSlowdownScore = telemetry.avgSlowdownScore,
                            onSelectOverride = onSelectTargetFormFactor,
                            onOpenFormFactorPack = onOpenFormFactorPackFilter,
                            onOpenSlowingApps = onOpenSlowingAppsFilter
                        )
                    }

                    // Live UAD-ng Community Catalog Sync Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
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
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Default.CloudSync,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (preferences.uadRuleCount > 0) {
                                                "UAD-ng Catalog Active (${preferences.uadRuleCount} rules)"
                                            } else {
                                                "UAD-ng Community Catalog"
                                            },
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = if (preferences.lastUadSyncTimeMs > 0L) {
                                                "Last synced ${FormatUtils.formatDateTime(preferences.lastUadSyncTimeMs)}"
                                            } else {
                                                "Using built-in rules • Sync for live dependency trees"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isSyncingUad) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(22.dp),
                                            strokeWidth = 2.dp
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = onSyncUadCatalog,
                                        enabled = !isSyncingUad,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("overview_sync_uad_button")
                                    ) {
                                        Icon(Icons.Default.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Sync Online")
                                    }
                                    OutlinedButton(
                                        onClick = onImportUadJson,
                                        enabled = !isSyncingUad,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("overview_import_uad_button")
                                    ) {
                                        Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Import JSON")
                                    }
                                }
                            }
                        }
                    }

                    // Key Metric Cards (Slowing Apps + Safe Bloat + High Risk + Telemetry/Boot)
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                TelemetryMetricTile(
                                    icon = Icons.Default.Speed,
                                    label = "SLOWING APPS",
                                    value = "${telemetry.slowingAppsCount}",
                                    subtext = "Avg lag score ${telemetry.avgSlowdownScore}/100",
                                    accent = purgeColors.expert,
                                    onClick = onOpenSlowingAppsFilter,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("metric_slowing_apps")
                                )
                                TelemetryMetricTile(
                                    icon = Icons.Default.Shield,
                                    label = "SAFE BLOAT",
                                    value = "${telemetry.recommendedBloatCount}",
                                    subtext = "${FormatUtils.formatBytes(telemetry.reclaimableBytes)} reclaimable",
                                    accent = purgeColors.safe,
                                    onClick = { onOpenTier(SafetyTier.RECOMMENDED) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("metric_safe_bloat")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                TelemetryMetricTile(
                                    icon = Icons.Default.WarningAmber,
                                    label = "HIGH RISK",
                                    value = "${telemetry.highRiskCount}",
                                    subtext = "${telemetry.trackerPackageCount} with trackers",
                                    accent = purgeColors.unsafe,
                                    onClick = onOpenHighRiskFilter,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("metric_high_risk")
                                )
                                TelemetryMetricTile(
                                    icon = Icons.Default.PrivacyTip,
                                    label = "TELEMETRY",
                                    value = "${telemetry.telemetryPackageCount}",
                                    subtext = "${telemetry.bootStartCount} boot-start • ${telemetry.disabledPackages} off",
                                    accent = purgeColors.advanced,
                                    onClick = onOpenTelemetryFilter,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("metric_telemetry")
                                )
                            }
                        }
                    }

                    // Usage Access Banner (or Dormant Summary Card)
                    item {
                        if (!scanState.hasUsageStatsAccess) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Insights,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Unlock 30-Day Dormancy Telemetry",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "Grant Usage Access to refine risk scores & spot unused apps.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = onRequestUsageAccess,
                                        modifier = Modifier.testTag("grant_usage_access_button")
                                    ) {
                                        Text("Enable")
                                    }
                                }
                            }
                        } else {
                            Surface(
                                onClick = onOpenDormantFilter,
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.testTag("dormant_summary_card")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        Icons.Default.HourglassEmpty,
                                        contentDescription = null,
                                        tint = purgeColors.advanced
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${telemetry.dormantPackageCount} Dormant Packages Detected",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "Not opened in the past 30 days • Tap to inspect",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Inspect dormant apps",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Safety Tier Distribution Card
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "UAD Safety Distribution",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "${telemetry.totalPackages} packages",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                val segments = SafetyTier.entries.map { tier ->
                                    purgeColors.colorForTier(tier) to (telemetry.tierCounts[tier] ?: 0)
                                }
                                SegmentedTelemetryBar(segments = segments)

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SafetyTier.entries.forEach { tier ->
                                        val count = telemetry.tierCounts[tier] ?: 0
                                        val color = purgeColors.colorForTier(tier)
                                        Surface(
                                            onClick = { onOpenTier(tier) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color.Transparent,
                                            modifier = Modifier.testTag("tier_row_${tier.name.lowercase()}")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(color)
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = tier.displayName,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = "$count",
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontFamily = JetBrainsMonoFamily
                                                    ),
                                                    color = color
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Partition & Snapshot Card with Diff action
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.DeveloperBoard,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "ROM Partitions & Snapshots",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = onTakeSnapshot,
                                        modifier = Modifier.testTag("overview_take_snapshot_button")
                                    ) {
                                        Icon(
                                            Icons.Default.CameraAlt,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Snapshot")
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        PartitionType.SYSTEM,
                                        PartitionType.PRODUCT,
                                        PartitionType.VENDOR,
                                        PartitionType.DATA_USER
                                    ).forEach { part ->
                                        val count = telemetry.partitionCounts[part] ?: 0
                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    text = "$count",
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontFamily = JetBrainsMonoFamily
                                                    )
                                                )
                                                Text(
                                                    text = part.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }

                                if (latestSnapshot != null) {
                                    val pkgDelta = telemetry.totalPackages - latestSnapshot.totalPackages
                                    val sizeDelta = telemetry.totalApkFootprintBytes - latestSnapshot.totalApkBytes
                                    val deltaText = buildString {
                                        append(if (pkgDelta <= 0) "$pkgDelta pkgs" else "+$pkgDelta pkgs")
                                        append(" • ")
                                        append(FormatUtils.formatBytes(sizeDelta))
                                        append(" vs ")
                                        append(latestSnapshot.label)
                                    }
                                    Surface(
                                        onClick = { onCompareSnapshot(latestSnapshot) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                        modifier = Modifier.testTag("overview_compare_snapshot_card")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Diff vs Live: $deltaText",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Icon(
                                                Icons.AutoMirrored.Filled.ArrowForward,
                                                contentDescription = "Open diff view",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun HeroTelemetryCard(
    telemetry: DeviceTelemetrySummary,
    onQueueRecommendedBloat: () -> Unit,
    onOpenAdbStudio: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_debloat_hero_1797662084515),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xEE090D12),
                                Color(0xCC0C121A),
                                Color(0x880B1018)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CleanlinessArcGauge(
                        score = telemetry.cleanlinessScore,
                        size = 104.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "SYSTEM HEALTH",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF00D4AA)
                        )
                        Text(
                            text = "${telemetry.recommendedBloatCount} Safe Targets",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            text = "${FormatUtils.formatBytes(telemetry.totalApkFootprintBytes)} APK footprint • Patch ${telemetry.hardware.securityPatch}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFB5C7D8)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onQueueRecommendedBloat,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("overview_queue_safe_bloat_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF00D4AA),
                            contentColor = Color(0xFF00201A)
                        )
                    ) {
                        Icon(
                            Icons.Default.AutoFixHigh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Queue Safe Bloat", fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = onOpenAdbStudio,
                        modifier = Modifier.testTag("overview_open_studio_button"),
                        border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color(0xFFE0F2FE)
                        )
                    ) {
                        Icon(
                            Icons.Default.Terminal,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Studio")
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceCapabilitiesCard(
    report: CapabilityReport,
    selectedOverride: DeviceFormFactor?,
    slowingAppsCount: Int,
    avgSlowdownScore: Int,
    onSelectOverride: (DeviceFormFactor?) -> Unit,
    onOpenFormFactorPack: () -> Unit,
    onOpenSlowingApps: () -> Unit
) {
    val purgeColors = LocalPurgeColors.current
    val activeProfile = selectedOverride ?: report.detectedFormFactor

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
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
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    Icons.Default.DevicesOther,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${activeProfile.displayName} • ${report.detectedOem.displayName}",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Primary engine: ${report.recommendedPrimaryMethod.label} • Avg lag $avgSlowdownScore/100",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Capability Status Pills
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    StatusPill(
                        label = if (report.hasRootBinary) "ROOT READY" else "NO ROOT",
                        tint = if (report.hasRootBinary) purgeColors.safe else purgeColors.unlisted
                    )
                }
                item {
                    StatusPill(
                        label = if (report.hasShizukuInstalled) "SHIZUKU" else "NO SHIZUKU",
                        tint = if (report.hasShizukuInstalled) purgeColors.safe else purgeColors.unlisted
                    )
                }
                item {
                    StatusPill(
                        label = if (report.hasCantaInstalled) "CANTA" else "NO CANTA",
                        tint = if (report.hasCantaInstalled) purgeColors.safe else purgeColors.unlisted
                    )
                }
                item {
                    StatusPill(
                        label = if (report.hasWifiIp) "WIFI ${report.wifiIp}" else "ADB USB",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            // Target Profile Switcher Chips
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "TARGET DEVICE PROFILE (AUTO OR CROSS-DEVICE SCRIPTING)",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedOverride == null,
                            onClick = { onSelectOverride(null) },
                            label = { Text("Auto (${report.detectedFormFactor.shortLabel})") },
                            modifier = Modifier.testTag("profile_chip_auto")
                        )
                    }
                    items(DeviceFormFactor.entries) { factor ->
                        FilterChip(
                            selected = selectedOverride == factor,
                            onClick = { onSelectOverride(factor) },
                            label = { Text(factor.shortLabel) },
                            modifier = Modifier.testTag("profile_chip_${factor.name.lowercase()}")
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onOpenSlowingApps,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("overview_open_slowing_button")
                ) {
                    Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Slowing ($slowingAppsCount)")
                }
                OutlinedButton(
                    onClick = onOpenFormFactorPack,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("overview_open_formfactor_pack_button")
                ) {
                    Icon(Icons.Default.DevicesOther, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("${activeProfile.shortLabel} Pack")
                }
            }
        }
    }
}

@Composable
private fun TelemetryMetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    subtext: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.tvFocusRing(RoundedCornerShape(16.dp), accent),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtext,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

