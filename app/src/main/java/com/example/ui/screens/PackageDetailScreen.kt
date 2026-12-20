package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.SettingsApplications
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.script.AdbScriptGenerator
import com.example.domain.model.AdbScriptMode
import com.example.domain.model.DevicePackage
import com.example.domain.model.ExecutionMethod
import com.example.domain.model.PackageDeepInspection
import com.example.domain.model.PermissionRisk
import com.example.domain.model.RiskLevel
import com.example.domain.model.SafetyTier
import com.example.domain.model.SlowdownGrade
import com.example.ui.components.PackageIconBox
import com.example.ui.components.SafetyTierBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPurgeColors
import com.example.ui.util.FormatUtils

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PackageDetailScreen(
    pkg: DevicePackage?,
    deepInspection: PackageDeepInspection?,
    isInspecting: Boolean,
    loadIcon: suspend (String) -> ImageBitmap?,
    onBack: () -> Unit,
    onOpenDependencyPackage: (String) -> Unit,
    onRequestDeepInspect: (String) -> Unit,
    onCopyText: (label: String, text: String) -> Unit,
    onUninstall: (DevicePackage) -> Unit,
    onOpenSettings: (DevicePackage) -> Unit,
    onLaunchApp: (DevicePackage) -> Unit,
    onSendToAdbStudio: (DevicePackage) -> Unit,
    onOpenFallbackCascade: (DevicePackage) -> Unit,
    showBackButton: Boolean = true,
    modifier: Modifier = Modifier
) {
    val purgeColors = LocalPurgeColors.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var cmdMethod by remember { mutableStateOf(ExecutionMethod.ADB) }

    LaunchedEffect(pkg?.packageName) {
        pkg?.let { onRequestDeepInspect(it.packageName) }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = pkg?.appName ?: "Package Inspector",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                if (showBackButton) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Navigate back")
                    }
                }
            },
            actions = {
                if (pkg != null) {
                    IconButton(
                        onClick = { onSendToAdbStudio(pkg) },
                        modifier = Modifier.testTag("detail_open_studio_button")
                    ) {
                        Icon(
                            Icons.Default.Terminal,
                            contentDescription = "Open in Script Studio",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        if (pkg == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Package is not installed on this device.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return
        }

        val tierColor = purgeColors.colorForTier(pkg.intel.safetyTier)
        val riskColor = when (pkg.risk.level) {
            RiskLevel.HIGH -> purgeColors.unsafe
            RiskLevel.ELEVATED -> purgeColors.expert
            RiskLevel.MODERATE -> purgeColors.advanced
            RiskLevel.LOW -> purgeColors.safe
        }
        val combinedTrackers = (pkg.risk.detectedTrackers + deepInspection?.deepDetectedTrackers.orEmpty()).distinct().sorted()

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // App Identity Card
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                PackageIconBox(
                                    packageName = pkg.packageName,
                                    appName = pkg.appName,
                                    loadIcon = loadIcon,
                                    size = 60.dp
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(text = pkg.appName, style = MaterialTheme.typography.titleLarge)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clickable { onCopyText("Package ID", pkg.packageName) }
                                            .testTag("copy_package_id_row")
                                    ) {
                                        Text(
                                            text = pkg.packageName,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            Icons.Default.ContentCopy,
                                            contentDescription = "Copy package name",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = "v${pkg.versionName} (${pkg.versionCode}) • ${pkg.intel.category.displayName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SafetyTierBadge(pkg.intel.safetyTier, showFullLabel = true)
                                StatusPill(
                                    label = if (pkg.isEnabled) "ENABLED" else "DISABLED",
                                    tint = if (pkg.isEnabled) purgeColors.safe else purgeColors.unlisted
                                )
                                StatusPill(
                                    label = if (pkg.isSystemApp) "SYSTEM" else "USER",
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                StatusPill(label = pkg.intel.sourceTag.uppercase(), tint = tierColor)
                                if (pkg.isPersistent) {
                                    StatusPill(label = "PERSISTENT", tint = purgeColors.unsafe)
                                }
                            }
                        }
                    }
                }

                // Composite Slowdown Impact Breakdown Card
                item {
                    val slowdown = pkg.slowdown
                    val slowdownColor = when (slowdown.grade) {
                        SlowdownGrade.CRITICAL_LAG -> purgeColors.unsafe
                        SlowdownGrade.HEAVY -> purgeColors.expert
                        SlowdownGrade.MODERATE -> purgeColors.advanced
                        SlowdownGrade.LIGHT -> purgeColors.safe
                    }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, slowdownColor.copy(alpha = 0.45f))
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
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Speed, contentDescription = null, tint = slowdownColor, modifier = Modifier.size(18.dp))
                                    Text("Slowdown Impact Score", style = MaterialTheme.typography.titleSmall, color = slowdownColor)
                                }
                                StatusPill(
                                    label = "${slowdown.compositeScore}/100 • ${slowdown.grade.label.uppercase()}",
                                    tint = slowdownColor
                                )
                            }

                            LinearProgressIndicator(
                                progress = { (slowdown.compositeScore / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = slowdownColor,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            )

                            // 5 axis progress bars
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                SlowdownAxisRow("Background / Boot", slowdown.backgroundScore, 25, slowdownColor)
                                SlowdownAxisRow("Power / Radio", slowdown.powerRadioScore, 20, purgeColors.advanced)
                                SlowdownAxisRow("Trackers / Ads", slowdown.trackerScore, 20, purgeColors.unsafe)
                                SlowdownAxisRow("Footprint / RAM", slowdown.footprintScore, 15, MaterialTheme.colorScheme.secondary)
                                SlowdownAxisRow("Standby / Dormancy", slowdown.dormancyScore, 20, purgeColors.safe)
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StatusPill("Standby: ${slowdown.standbyBucketLabel}", MaterialTheme.colorScheme.secondary)
                                StatusPill("Est RAM: ~${slowdown.estimatedRamPressureMb} MB", MaterialTheme.colorScheme.onSurfaceVariant)
                                if (slowdown.dependencyRiskScore > 0) {
                                    StatusPill("Dep Risk ${slowdown.dependencyRiskScore}", purgeColors.expert)
                                }
                            }

                            if (slowdown.formFactorSafetyNote.isNotBlank()) {
                                Text(
                                    text = slowdown.formFactorSafetyNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = purgeColors.expert
                                )
                            }

                            slowdown.highlights.forEach { hl ->
                                Text(
                                    text = "• $hl",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Battery, Wake-Lock & Tracker Risk Breakdown Card
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, riskColor.copy(alpha = 0.4f))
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
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.BatteryAlert, contentDescription = null, tint = riskColor, modifier = Modifier.size(18.dp))
                                    Text("Battery, Wake-Lock & Tracker Risk", style = MaterialTheme.typography.titleSmall, color = riskColor)
                                }
                                Text(
                                    text = "${pkg.risk.score}/100 • ${pkg.risk.level.shortLabel}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                    color = riskColor
                                )
                            }

                            LinearProgressIndicator(
                                progress = { (pkg.risk.score / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = riskColor,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (pkg.risk.wakeLockDetected) StatusPill("WAKE_LOCK", purgeColors.advanced)
                                if (pkg.risk.bootStartDetected) StatusPill("BOOT-START", purgeColors.advanced)
                                if (pkg.risk.batteryExemptionDetected) StatusPill("NO-DOZE", purgeColors.expert)
                                if (pkg.risk.backgroundLocationDetected) StatusPill("BG-LOCATION", purgeColors.unsafe)
                                if (pkg.risk.foregroundServiceDetected) StatusPill("FG-SERVICE", MaterialTheme.colorScheme.secondary)
                            }

                            if (combinedTrackers.isNotEmpty()) {
                                Text(
                                    text = "Detected Trackers / Ad SDKs (${combinedTrackers.size}): ${combinedTrackers.joinToString(", ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = purgeColors.unsafe
                                )
                            }

                            pkg.risk.signals.forEach { sig ->
                                Text(
                                    text = "• $sig",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // UAD Intelligence Brief + Interactive Dependency Chips
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = tierColor.copy(alpha = 0.09f),
                        border = BorderStroke(1.dp, tierColor.copy(alpha = 0.42f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (pkg.intel.safetyTier == SafetyTier.UNSAFE) Icons.Default.WarningAmber else Icons.Default.Info,
                                    contentDescription = null,
                                    tint = tierColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (pkg.intel.isCurated) "${pkg.intel.sourceTag} Intelligence" else "Heuristic Risk Assessment",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tierColor
                                )
                            }
                            Text(text = pkg.intel.summary, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "Impact: ${pkg.intel.impactNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (pkg.intel.dependencies.isNotEmpty()) {
                                Text("Depends On:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    pkg.intel.dependencies.forEach { dep ->
                                        val isPkgId = dep.contains('.') && !dep.contains(' ')
                                        if (isPkgId) {
                                            AssistChip(
                                                onClick = { onOpenDependencyPackage(dep) },
                                                label = { Text(dep.substringAfterLast('.'), style = MaterialTheme.typography.labelSmall) },
                                                leadingIcon = { Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                                modifier = Modifier.testTag("dep_chip_$dep")
                                            )
                                        } else {
                                            StatusPill(label = dep, tint = MaterialTheme.colorScheme.secondary)
                                        }
                                    }
                                }
                            }
                            if (pkg.intel.neededBy.isNotEmpty()) {
                                Text("Needed By (removing may affect):", style = MaterialTheme.typography.labelSmall, color = purgeColors.expert)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    pkg.intel.neededBy.forEach { dep ->
                                        val isPkgId = dep.contains('.') && !dep.contains(' ')
                                        if (isPkgId) {
                                            AssistChip(
                                                onClick = { onOpenDependencyPackage(dep) },
                                                label = { Text(dep.substringAfterLast('.'), style = MaterialTheme.typography.labelSmall) },
                                                leadingIcon = { Icon(Icons.Default.WarningAmber, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                                modifier = Modifier.testTag("needed_by_chip_$dep")
                                            )
                                        } else {
                                            StatusPill(label = dep, tint = purgeColors.expert)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Primary Device Action Row + Fallback Cascade Launcher
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onOpenFallbackCascade(pkg) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("detail_fallback_cascade_button")
                        ) {
                            Icon(Icons.Default.Layers, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Fallback Cascade (9 Removal & Freeze Methods)")
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (pkg.canDirectUninstall) {
                                Button(
                                    onClick = { onUninstall(pkg) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = MaterialTheme.colorScheme.onError
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("detail_uninstall_button")
                                ) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (pkg.isUpdatedSystemApp) "Uninstall Updates" else "Uninstall")
                                }
                            }
                            FilledTonalButton(
                                onClick = { onOpenSettings(pkg) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("detail_settings_button")
                            ) {
                                Icon(Icons.Default.SettingsApplications, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Disable / Info")
                            }
                            if (pkg.hasLauncherIntent && pkg.isEnabled) {
                                OutlinedButton(
                                    onClick = { onLaunchApp(pkg) },
                                    modifier = Modifier.testTag("detail_launch_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Launch app", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                // Technical Telemetry Grid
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
                            Text(text = "Package Telemetry", style = MaterialTheme.typography.titleSmall)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                KeyValueCell("APK Footprint", "${FormatUtils.formatBytes(pkg.apkSizeBytes)} (${pkg.splitCount} splits)", Modifier.weight(1f))
                                KeyValueCell("Partition", pkg.partition.mountPath, Modifier.weight(1f))
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                KeyValueCell("SDK Targets", "target ${pkg.targetSdk} • min ${pkg.minSdk}", Modifier.weight(1f))
                                KeyValueCell("Linux UID", "${pkg.uid}", Modifier.weight(1f))
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                KeyValueCell("Last Used", FormatUtils.formatRelativeUsage(pkg.lastUsedTimeMs), Modifier.weight(1f))
                                KeyValueCell("30d Active", FormatUtils.formatDuration(pkg.foregroundTime30dMs), Modifier.weight(1f))
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                KeyValueCell("Installed", FormatUtils.formatDate(pkg.firstInstallTime), Modifier.weight(1f))
                                KeyValueCell("Updated", FormatUtils.formatDate(pkg.lastUpdateTime), Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Inspector Tabs
                item {
                    val permCount = deepInspection?.permissions?.size ?: pkg.requestedPermissionsCount
                    val compCount = deepInspection?.let {
                        it.activities.size + it.services.size + it.receivers.size + it.providers.size
                    } ?: 0

                    val tabs = listOf(
                        "Permissions ($permCount)",
                        "Components ($compCount)",
                        "Commands",
                        "Signature & Paths"
                    )
                    PrimaryScrollableTabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = Color.Transparent,
                        edgePadding = 0.dp
                    ) {
                        tabs.forEachIndexed { index, title ->
                            Tab(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                text = { Text(title, maxLines = 1) },
                                modifier = Modifier.testTag("inspector_tab_$index")
                            )
                        }
                    }
                }

                if (isInspecting && deepInspection == null && selectedTab != 2) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(strokeWidth = 2.5.dp)
                        }
                    }
                } else {
                    when (selectedTab) {
                        0 -> {
                            val perms = deepInspection?.permissions.orEmpty()
                            if (perms.isEmpty()) {
                                item {
                                    Text(
                                        text = "No permissions declared in manifest.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                items(perms, key = { it.name }) { perm ->
                                    val permColor = when (perm.risk) {
                                        PermissionRisk.DANGEROUS -> purgeColors.unsafe
                                        PermissionRisk.AUTOSTART -> purgeColors.advanced
                                        PermissionRisk.NORMAL -> purgeColors.unlisted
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
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = perm.shortName,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = perm.name,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (perm.risk != PermissionRisk.NORMAL) {
                                                StatusPill(label = perm.risk.name, tint = permColor)
                                            }
                                            StatusPill(
                                                label = if (perm.isGranted) "GRANTED" else "DENIED",
                                                tint = if (perm.isGranted) purgeColors.safe else purgeColors.unlisted
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            val insp = deepInspection
                            if (insp != null) {
                                item { ComponentSectionCard("Activities (${insp.activities.size})", insp.activities) }
                                item { ComponentSectionCard("Services (${insp.services.size})", insp.services) }
                                item { ComponentSectionCard("Broadcast Receivers (${insp.receivers.size})", insp.receivers) }
                                item { ComponentSectionCard("Content Providers (${insp.providers.size})", insp.providers) }
                            }
                        }

                        2 -> {
                            item {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(
                                        listOf(
                                            ExecutionMethod.ADB,
                                            ExecutionMethod.SHIZUKU,
                                            ExecutionMethod.ROOT,
                                            ExecutionMethod.SOFT_FREEZE,
                                            ExecutionMethod.APPOPS_THROTTLE
                                        )
                                    ) { m ->
                                        FilterChip(
                                            selected = cmdMethod == m,
                                            onClick = { cmdMethod = m },
                                            label = { Text(m.shortLabel) },
                                            modifier = Modifier.testTag("detail_cmd_method_${m.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                            val clearPrefix = when (cmdMethod) {
                                ExecutionMethod.SHIZUKU -> "rish -c \"pm clear ${pkg.packageName}\""
                                ExecutionMethod.ROOT -> "su -c \"pm clear ${pkg.packageName}\""
                                else -> "adb shell pm clear ${pkg.packageName}"
                            }
                            val commands = listOf(
                                "Uninstall for User 0 (Reversible)" to AdbScriptGenerator.singlePackageCommand(pkg.packageName, AdbScriptMode.UNINSTALL_USER_0, cmdMethod),
                                "Disable / Freeze Package" to AdbScriptGenerator.singlePackageCommand(pkg.packageName, AdbScriptMode.DISABLE_USER_0, cmdMethod),
                                "Soft-Freeze (pm suspend)" to AdbScriptGenerator.singlePackageCommand(pkg.packageName, AdbScriptMode.SUSPEND_USER_0, cmdMethod),
                                "Throttle Background + Standby" to AdbScriptGenerator.singlePackageCommand(pkg.packageName, AdbScriptMode.APPOPS_THROTTLE, cmdMethod),
                                "Re-enable Disabled Package" to AdbScriptGenerator.singlePackageCommand(pkg.packageName, AdbScriptMode.RESTORE_ENABLE, cmdMethod),
                                "Restore Uninstalled System Package" to AdbScriptGenerator.singlePackageCommand(pkg.packageName, AdbScriptMode.RESTORE_INSTALL, cmdMethod),
                                "Clear App Cache & Data" to clearPrefix
                            )
                            items(commands) { (title, cmd) ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = purgeColors.terminalBg,
                                    border = BorderStroke(1.dp, purgeColors.terminalBorder)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(text = title, style = MaterialTheme.typography.labelSmall, color = purgeColors.terminalMuted)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = cmd,
                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                                color = purgeColors.terminalText
                                            )
                                        }
                                        IconButton(
                                            onClick = { onCopyText(title, cmd) },
                                            modifier = Modifier.testTag("copy_adb_cmd_button")
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy command", tint = purgeColors.safe)
                                        }
                                    }
                                }
                            }
                        }

                        3 -> {
                            val insp = deepInspection
                            item {
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        KeyValueCell("Base APK Path", pkg.sourceDir.ifBlank { "Unavailable" })
                                        KeyValueCell("Data Directory", insp?.dataDir ?: "—")
                                        KeyValueCell("Signing SHA-256", insp?.signingSha256 ?: "Loading…")
                                        if (!insp?.splitPaths.isNullOrEmpty()) {
                                            KeyValueCell("Split APKs", insp.splitPaths.joinToString("\n"))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun SlowdownAxisRow(label: String, value: Int, maxVal: Int, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(118.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        LinearProgressIndicator(
            progress = { (value.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f) },
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
        Text(
            text = "$value/$maxVal",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
            color = color,
            modifier = Modifier.width(38.dp)
        )
    }
}

@Composable
private fun KeyValueCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun ComponentSectionCard(title: String, items: List<String>) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            if (items.isEmpty()) {
                Text(text = "None declared", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                items.take(25).forEach { comp ->
                    Text(
                        text = "• $comp",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (items.size > 25) {
                    Text(text = "+ ${items.size - 25} more components", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
