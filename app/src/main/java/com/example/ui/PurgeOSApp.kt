// SPDX-License-Identifier: MIT
// Copyright (c) 2026 https://github.com/Konstrukturmx
package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.script.AdbScriptGenerator
import com.example.domain.model.AdbScriptFormat
import com.example.domain.model.CapabilityReport
import com.example.domain.model.DeviceFormFactor
import com.example.domain.model.DevicePackage
import com.example.domain.model.DnsExportFormat
import com.example.domain.model.ExecutionMethod
import com.example.ui.components.AutomationBundleDialog
import com.example.ui.components.FallbackCascadeDialog
import com.example.ui.components.GuidedRemovalDialog
import com.example.ui.components.SavePresetDialog
import com.example.ui.components.SaveSnapshotDialog
import com.example.ui.components.SnapshotComparePickerDialog
import com.example.ui.components.SnapshotDiffDialog
import com.example.ui.components.StateRestoreDialog
import com.example.ui.screens.AboutLicenseScreen
import com.example.ui.screens.AdvisorScreen
import com.example.ui.screens.HistorySettingsScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.PackageDetailScreen
import com.example.ui.screens.PackagesScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.util.DeviceIntents
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val PKG_SHIZUKU = "moe.shizuku.privileged.api"
private const val PKG_CANTA = "io.github.samolego.canta"

const val ROUTE_OVERVIEW = "overview"
const val ROUTE_ADVISOR = "advisor"
const val ROUTE_PACKAGES = "packages"
const val ROUTE_STUDIO = "studio"
const val ROUTE_HISTORY = "history"
const val ROUTE_PACKAGE_DETAIL = "package_detail/{packageName}"
const val ROUTE_ABOUT_LICENSE = "about_license"

private data class NavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TopLevelDestinations = listOf(
    NavDestination(ROUTE_OVERVIEW, "Overview", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    NavDestination(ROUTE_ADVISOR, "Advisor", Icons.Filled.HealthAndSafety, Icons.Outlined.HealthAndSafety),
    NavDestination(ROUTE_PACKAGES, "Apps", Icons.Filled.Apps, Icons.Outlined.Apps),
    NavDestination(ROUTE_STUDIO, "Studio", Icons.Filled.Terminal, Icons.Outlined.Terminal),
    NavDestination(ROUTE_HISTORY, "History", Icons.Filled.History, Icons.Outlined.History)
)

@Composable
fun PurgeOSApp(viewModel: DebloatViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val scanState by viewModel.scanState.collectAsStateWithLifecycle()
    val filteredPackages by viewModel.filteredPackages.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val selectedPackages by viewModel.selectedPackages.collectAsStateWithLifecycle()
    val guidedQueue by viewModel.guidedQueue.collectAsStateWithLifecycle()
    val studioState by viewModel.studioState.collectAsStateWithLifecycle()
    val builtInPresets by viewModel.builtInPresets.collectAsStateWithLifecycle()
    val customPresets by viewModel.customPresets.collectAsStateWithLifecycle()
    val auditActions by viewModel.auditActions.collectAsStateWithLifecycle()
    val snapshots by viewModel.snapshots.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val deepInspection by viewModel.deepInspection.collectAsStateWithLifecycle()
    val isInspecting by viewModel.isInspecting.collectAsStateWithLifecycle()
    val isSyncingUad by viewModel.isSyncingUad.collectAsStateWithLifecycle()
    val snapshotDiff by viewModel.snapshotDiff.collectAsStateWithLifecycle()
    val restorePlan by viewModel.restorePlan.collectAsStateWithLifecycle()
    val methodAttempts by viewModel.methodAttempts.collectAsStateWithLifecycle()
    val activeFallbackPackage by viewModel.activeFallbackPackage.collectAsStateWithLifecycle()
    val advisorReport by viewModel.advisorReport.collectAsStateWithLifecycle()

    var showSavePresetDialog by remember { mutableStateOf(false) }
    var showSaveSnapshotDialog by remember { mutableStateOf(false) }
    var showSnapshotComparePicker by remember { mutableStateOf(false) }
    var showAutomationBundleDialog by remember { mutableStateOf(false) }
    var bundleMethod by remember { mutableStateOf(ExecutionMethod.ADB) }
    var bundleFormat by remember { mutableStateOf(AdbScriptFormat.BASH_SH) }
    var pendingExportPayload by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingZipBytes by remember { mutableStateOf<Pair<String, ByteArray>?>(null) }
    var splitDetailPackageName by remember { mutableStateOf<String?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.rescanDevice(silent = true)
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val exportDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val payload = pendingExportPayload
        if (uri != null && payload != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(payload.second.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                viewModel.emitMessage("Exported ${payload.first}")
            }.onFailure {
                viewModel.emitMessage("Failed to write file: ${it.message}")
            }
        }
        pendingExportPayload = null
    }

    val exportZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val payload = pendingZipBytes
        if (uri != null && payload != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(payload.second)
                }
            }.onSuccess {
                viewModel.emitMessage("Exported module: ${payload.first}")
            }.onFailure {
                viewModel.emitMessage("Failed to write zip: ${it.message}")
            }
        }
        pendingZipBytes = null
    }

    val importJsonPresetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.onSuccess { text ->
                if (!text.isNullOrBlank()) viewModel.importPresetFromJson(text)
            }.onFailure {
                viewModel.emitMessage("Could not read JSON file.")
            }
        }
    }

    val importUadJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.onSuccess { text ->
                if (!text.isNullOrBlank()) viewModel.importUadCatalogJson(text)
            }.onFailure {
                viewModel.emitMessage("Could not read uad_lists.json file.")
            }
        }
    }

    val importStateBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.onSuccess { text ->
                if (!text.isNullOrBlank()) viewModel.importStateBackupJson(text)
            }.onFailure {
                viewModel.emitMessage("Could not read backup JSON file.")
            }
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showTopLevelNav = currentRoute in TopLevelDestinations.map { it.route }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun triggerUninstall(pkg: DevicePackage) {
        val ok = DeviceIntents.requestUninstall(context, pkg.packageName)
        if (ok) {
            viewModel.logPackageAction(
                pkg = pkg,
                actionType = "UNINSTALL_PROMPT",
                notes = if (pkg.isUpdatedSystemApp) "Launched system update uninstall" else "Launched uninstall dialog"
            )
        } else {
            viewModel.emitMessage("Unable to open system uninstaller for ${pkg.appName}.")
        }
    }

    fun triggerOpenSettings(pkg: DevicePackage) {
        val ok = DeviceIntents.openAppDetailsSettings(context, pkg.packageName)
        if (ok) {
            viewModel.logPackageAction(
                pkg = pkg,
                actionType = "DISABLE_SETTINGS",
                notes = "Opened App Info to Disable / Force Stop"
            )
        } else {
            viewModel.emitMessage("Unable to open App Info for ${pkg.appName}.")
        }
    }

    fun triggerLaunchExternal(pkgName: String, label: String) {
        if (!DeviceIntents.launchApp(context, pkgName)) {
            viewModel.emitMessage("$label ($pkgName) is not installed on this device.")
        }
    }

    fun triggerExportModuleZip(fileName: String = "purgeos_systemless_debloat.zip") {
        val bytes = viewModel.buildSystemlessModuleZipBytes()
        pendingZipBytes = fileName to bytes
        exportZipLauncher.launch(fileName)
        viewModel.logScriptExport(
            title = "${studioState.profileTitle} (Systemless ZIP)",
            count = studioState.targetPackages.size,
            mode = studioState.mode,
            method = ExecutionMethod.MAGISK_MODULE,
            firstPkg = studioState.targetPackages.firstOrNull().orEmpty()
        )
    }

    fun triggerExportDns(format: DnsExportFormat) {
        val text = viewModel.buildDnsBlocklist(format)
        val fileName = "purgeos_dns_${format.name.lowercase()}.${format.extension}"
        pendingExportPayload = fileName to text
        exportDocumentLauncher.launch(fileName)
        viewModel.logScriptExport(
            title = "${studioState.profileTitle} (${format.label})",
            count = studioState.targetPackages.size,
            mode = studioState.mode,
            method = ExecutionMethod.DNS_SHIELD,
            firstPkg = studioState.targetPackages.firstOrNull().orEmpty()
        )
    }

    val capabilityReport = (scanState as? ScanUiState.Ready)?.telemetry?.capabilityReport ?: CapabilityReport()
    val isTvMode = capabilityReport.detectedFormFactor == DeviceFormFactor.TV

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 640.dp || isTvMode
        val useSplitPane = maxWidth >= 840.dp
        val tvOverscanHorizontal = if (isTvMode) maxWidth * 0.04f else 0.dp
        val tvOverscanVertical = if (isTvMode) maxHeight * 0.03f else 0.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showTopLevelNav && !useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        TopLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = tvOverscanHorizontal, vertical = tvOverscanVertical)
            ) {
                if (showTopLevelNav && useNavRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        TopLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("rail_${dest.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_OVERVIEW,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_OVERVIEW) {
                        OverviewScreen(
                            scanState = scanState,
                            preferences = preferences,
                            isSyncingUad = isSyncingUad,
                            latestSnapshot = snapshots.firstOrNull(),
                            onRescan = { viewModel.rescanDevice(silent = false) },
                            onSyncUadCatalog = viewModel::syncUadCatalogFromUpstream,
                            onImportUadJson = {
                                importUadJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            onOpenAboutLicense = {
                                navController.navigate(ROUTE_ABOUT_LICENSE)
                            },
                            onQueueRecommendedBloat = {
                                viewModel.selectRecommendedBloat()
                                navigateTopLevel(ROUTE_PACKAGES)
                            },
                            onOpenSlowingAppsFilter = {
                                viewModel.filterToSlowingApps()
                                navigateTopLevel(ROUTE_PACKAGES)
                            },
                            onOpenFormFactorPackFilter = {
                                viewModel.filterToFormFactorPack()
                                navigateTopLevel(ROUTE_PACKAGES)
                            },
                            onSelectTargetFormFactor = viewModel::setTargetFormFactorOverride,
                            onOpenHighRiskFilter = {
                                viewModel.filterToHighRisk()
                                navigateTopLevel(ROUTE_PACKAGES)
                            },
                            onOpenTelemetryFilter = {
                                viewModel.filterToTelemetryApps()
                                navigateTopLevel(ROUTE_PACKAGES)
                            },
                            onOpenDormantFilter = {
                                viewModel.filterToDormantApps()
                                navigateTopLevel(ROUTE_PACKAGES)
                            },
                            onOpenAdbStudio = {
                                navigateTopLevel(ROUTE_STUDIO)
                            },
                            onTakeSnapshot = { showSaveSnapshotDialog = true },
                            onCompareSnapshot = { snap ->
                                viewModel.compareSnapshotWithLive(snap)
                            },
                            onRequestUsageAccess = {
                                DeviceIntents.openUsageAccessSettings(context)
                            },
                            onOpenTier = { tier ->
                                viewModel.clearAllFilters()
                                viewModel.selectTierFilter(tier)
                                navigateTopLevel(ROUTE_PACKAGES)
                            },
                            advisorReport = advisorReport,
                            onOpenAdvisor = {
                                navigateTopLevel(ROUTE_ADVISOR)
                            }
                        )
                    }

                    composable(ROUTE_ADVISOR) {
                        AdvisorScreen(
                            report = advisorReport,
                            autoSnapshotEnabled = preferences.autoSnapshotBeforeWorkflow,
                            loadIcon = { viewModel.loadIcon(it) },
                            onRescanHealth = { viewModel.rescanDevice(silent = false) },
                            onToggleAutoSnapshot = viewModel::setAutoSnapshotBeforeWorkflow,
                            onOpenAutomationBundle = {
                                bundleMethod = when (preferences.defaultExecutionMethod) {
                                    ExecutionMethod.ROOT, ExecutionMethod.SHIZUKU -> preferences.defaultExecutionMethod
                                    else -> ExecutionMethod.ADB
                                }
                                showAutomationBundleDialog = true
                            },
                            onRunPlaybookQueue = viewModel::runPlaybookGuidedQueue,
                            onLoadPlaybookInStudio = { playbook ->
                                viewModel.loadPlaybookIntoStudio(playbook)
                                navigateTopLevel(ROUTE_STUDIO)
                            },
                            onUninstall = ::triggerUninstall,
                            onOpenSettings = ::triggerOpenSettings,
                            onCopyCommand = { label, cmd ->
                                DeviceIntents.copyToClipboard(context, label, cmd)
                                viewModel.emitMessage("Copied $label.")
                            },
                            onOpenFallbackCascade = viewModel::openFallbackCascade,
                            onInspectPackage = { pkg ->
                                navController.navigate("package_detail/${Uri.encode(pkg.packageName)}")
                            },
                            onIgnorePackage = viewModel::ignoreAdvisorPackage,
                            onResetIgnored = viewModel::resetIgnoredAdvisorPackages
                        )
                    }

                    composable(ROUTE_PACKAGES) {
                        if (useSplitPane) {
                            val activePkg = splitDetailPackageName?.let { id ->
                                filteredPackages.find { it.packageName == id } ?: viewModel.getPackageByName(id)
                            } ?: filteredPackages.firstOrNull()
                            Row(modifier = Modifier.fillMaxSize()) {
                                PackagesScreen(
                                    packages = filteredPackages,
                                    filterState = filterState,
                                    selectedPackages = selectedPackages,
                                    safetyLockEnabled = preferences.safetyLockEnabled,
                                    loadIcon = { viewModel.loadIcon(it) },
                                    onSearchChange = viewModel::updateSearchQuery,
                                    onTierSelect = viewModel::selectTierFilter,
                                    onCategorySelect = viewModel::selectCategoryFilter,
                                    onOriginSelect = viewModel::selectOriginFilter,
                                    onSortSelect = viewModel::selectSortOption,
                                    onClearFilters = viewModel::clearAllFilters,
                                    onToggleSelect = viewModel::togglePackageSelection,
                                    onSelectAllFiltered = viewModel::selectAllFiltered,
                                    onClearSelection = viewModel::clearSelection,
                                    onPackageClick = { pkg ->
                                        splitDetailPackageName = pkg.packageName
                                    },
                                    onLaunchGuidedQueue = viewModel::startGuidedQueueFromSelection,
                                    onSendToAdbStudio = {
                                        viewModel.loadSelectionIntoStudio()
                                        navigateTopLevel(ROUTE_STUDIO)
                                    },
                                    onSaveAsPresetClick = { showSavePresetDialog = true },
                                    activeDetailPackageName = activePkg?.packageName,
                                    modifier = Modifier.weight(0.46f)
                                )
                                VerticalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    modifier = Modifier.fillMaxHeight()
                                )
                                if (activePkg != null) {
                                    PackageDetailScreen(
                                        pkg = activePkg,
                                        deepInspection = deepInspection?.takeIf { it.packageName == activePkg.packageName },
                                        isInspecting = isInspecting,
                                        loadIcon = { viewModel.loadIcon(it) },
                                        onBack = { splitDetailPackageName = null },
                                        onOpenDependencyPackage = { depPkg ->
                                            if (viewModel.getPackageByName(depPkg) != null) {
                                                splitDetailPackageName = depPkg
                                            } else {
                                                viewModel.emitMessage("$depPkg is not installed on this device.")
                                            }
                                        },
                                        onRequestDeepInspect = viewModel::inspectPackage,
                                        onCopyText = { label, text ->
                                            DeviceIntents.copyToClipboard(context, label, text)
                                            viewModel.emitMessage("Copied $label to clipboard.")
                                        },
                                        onUninstall = ::triggerUninstall,
                                        onOpenSettings = ::triggerOpenSettings,
                                        onLaunchApp = { target ->
                                            if (!DeviceIntents.launchApp(context, target.packageName)) {
                                                viewModel.emitMessage("No launchable activity for ${target.appName}.")
                                            }
                                        },
                                        onSendToAdbStudio = { target ->
                                            viewModel.loadPackagesIntoStudio(target.appName, listOf(target.packageName))
                                            navigateTopLevel(ROUTE_STUDIO)
                                        },
                                        onOpenFallbackCascade = viewModel::openFallbackCascade,
                                        showBackButton = false,
                                        modifier = Modifier.weight(0.54f)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .weight(0.54f)
                                            .fillMaxHeight(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Select a package to inspect",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            PackagesScreen(
                                packages = filteredPackages,
                                filterState = filterState,
                                selectedPackages = selectedPackages,
                                safetyLockEnabled = preferences.safetyLockEnabled,
                                loadIcon = { viewModel.loadIcon(it) },
                                onSearchChange = viewModel::updateSearchQuery,
                                onTierSelect = viewModel::selectTierFilter,
                                onCategorySelect = viewModel::selectCategoryFilter,
                                onOriginSelect = viewModel::selectOriginFilter,
                                onSortSelect = viewModel::selectSortOption,
                                onClearFilters = viewModel::clearAllFilters,
                                onToggleSelect = viewModel::togglePackageSelection,
                                onSelectAllFiltered = viewModel::selectAllFiltered,
                                onClearSelection = viewModel::clearSelection,
                                onPackageClick = { pkg ->
                                    navController.navigate("package_detail/${Uri.encode(pkg.packageName)}")
                                },
                                onLaunchGuidedQueue = viewModel::startGuidedQueueFromSelection,
                                onSendToAdbStudio = {
                                    viewModel.loadSelectionIntoStudio()
                                    navigateTopLevel(ROUTE_STUDIO)
                                },
                                onSaveAsPresetClick = { showSavePresetDialog = true }
                            )
                        }
                    }

                    composable(
                        route = ROUTE_PACKAGE_DETAIL,
                        arguments = listOf(navArgument("packageName") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val encoded = backStackEntry.arguments?.getString("packageName").orEmpty()
                        val packageName = Uri.decode(encoded)
                        val pkg = viewModel.getPackageByName(packageName)

                        PackageDetailScreen(
                            pkg = pkg,
                            deepInspection = deepInspection?.takeIf { it.packageName == packageName },
                            isInspecting = isInspecting,
                            loadIcon = { viewModel.loadIcon(it) },
                            onBack = { navController.popBackStack() },
                            onOpenDependencyPackage = { depPkg ->
                                if (viewModel.getPackageByName(depPkg) != null) {
                                    navController.navigate("package_detail/${Uri.encode(depPkg)}")
                                } else {
                                    viewModel.emitMessage("$depPkg is not installed on this device.")
                                }
                            },
                            onRequestDeepInspect = viewModel::inspectPackage,
                            onCopyText = { label, text ->
                                DeviceIntents.copyToClipboard(context, label, text)
                                viewModel.emitMessage("Copied $label to clipboard.")
                            },
                            onUninstall = ::triggerUninstall,
                            onOpenSettings = ::triggerOpenSettings,
                            onLaunchApp = { target ->
                                if (!DeviceIntents.launchApp(context, target.packageName)) {
                                    viewModel.emitMessage("No launchable activity for ${target.appName}.")
                                }
                            },
                            onSendToAdbStudio = { target ->
                                viewModel.loadPackagesIntoStudio(target.appName, listOf(target.packageName))
                                navController.navigate(ROUTE_STUDIO)
                            },
                            onOpenFallbackCascade = viewModel::openFallbackCascade
                        )
                    }

                    composable(ROUTE_STUDIO) {
                        StudioScreen(
                            builtInPresets = builtInPresets,
                            customPresets = customPresets,
                            studioState = studioState,
                            onApplyBuiltInToStudio = { preset ->
                                viewModel.loadPackagesIntoStudio(
                                    title = preset.name,
                                    packageNames = preset.matchedPackages.map { it.packageName }
                                )
                                viewModel.emitMessage("Loaded ${preset.matchedPackages.size} packages into Studio.")
                            },
                            onQueueBuiltIn = { preset ->
                                viewModel.clearSelection()
                                preset.matchedPackages.forEach { viewModel.togglePackageSelection(it) }
                                viewModel.startGuidedQueueFromSelection()
                            },
                            onApplyCustomPreset = { custom ->
                                val list = custom.packageList()
                                viewModel.loadPackagesIntoStudio(custom.name, list)
                                viewModel.emitMessage("Loaded \"${custom.name}\" (${list.size} packages).")
                            },
                            onDeleteCustomPreset = viewModel::deletePreset,
                            onMethodChange = viewModel::setStudioMethod,
                            onModeChange = viewModel::setStudioMode,
                            onFormatChange = viewModel::setStudioFormat,
                            onCopyCommand = { label, cmd ->
                                DeviceIntents.copyToClipboard(context, label, cmd)
                                viewModel.emitMessage("Copied $label command.")
                            },
                            onCopyScript = {
                                val script = studioState.generatedScript
                                DeviceIntents.copyToClipboard(context, "PurgeOS Script", script)
                                viewModel.logScriptExport(
                                    title = studioState.profileTitle,
                                    count = studioState.targetPackages.size,
                                    mode = studioState.mode,
                                    method = studioState.method,
                                    firstPkg = studioState.targetPackages.firstOrNull().orEmpty()
                                )
                                viewModel.emitMessage("Copied ${studioState.method.shortLabel} script (${studioState.targetPackages.size} packages).")
                            },
                            onShareScript = {
                                DeviceIntents.shareText(
                                    context = context,
                                    title = "PurgeOS Script — ${studioState.profileTitle}",
                                    content = studioState.generatedScript
                                )
                                viewModel.logScriptExport(
                                    title = studioState.profileTitle,
                                    count = studioState.targetPackages.size,
                                    mode = studioState.mode,
                                    method = studioState.method,
                                    firstPkg = studioState.targetPackages.firstOrNull().orEmpty()
                                )
                            },
                            onExportScriptFile = {
                                val fileName = "purgeos_${studioState.method.name.lowercase()}.${studioState.format.extension}"
                                pendingExportPayload = fileName to studioState.generatedScript
                                exportDocumentLauncher.launch(fileName)
                                viewModel.logScriptExport(
                                    title = studioState.profileTitle,
                                    count = studioState.targetPackages.size,
                                    mode = studioState.mode,
                                    method = studioState.method,
                                    firstPkg = studioState.targetPackages.firstOrNull().orEmpty()
                                )
                            },
                            onExportJsonProfile = {
                                val json = AdbScriptGenerator.exportProfileJson(
                                    name = studioState.profileTitle,
                                    description = "Exported from PurgeOS (${studioState.method.label} / ${studioState.mode.label})",
                                    packages = studioState.targetPackages
                                )
                                val fileName = "purgeos_profile.json"
                                pendingExportPayload = fileName to json
                                exportDocumentLauncher.launch(fileName)
                            },
                            onImportJsonProfile = {
                                importJsonPresetLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            onBackupDisabledState = {
                                val json = viewModel.buildDisabledStateBackupJson()
                                if (json != null) {
                                    val fileName = "purgeos_disabled_backup.json"
                                    pendingExportPayload = fileName to json
                                    exportDocumentLauncher.launch(fileName)
                                } else {
                                    viewModel.emitMessage("Wait for device scan before exporting backup.")
                                }
                            },
                            onRestoreDisabledState = {
                                importStateBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            onOpenDeveloperOptions = {
                                DeviceIntents.openDeveloperOptionsSettings(context)
                            },
                            onLaunchStudioTargetsInGuided = viewModel::startGuidedQueueFromStudio,
                            onExportModuleZip = { triggerExportModuleZip() },
                            onLaunchCanta = { triggerLaunchExternal(PKG_CANTA, "Canta") },
                            onLaunchShizuku = { triggerLaunchExternal(PKG_SHIZUKU, "Shizuku") },
                            onExportDnsBlocklist = ::triggerExportDns,
                            onCopyRollbackScript = {
                                val undo = viewModel.buildPairedRollbackScript()
                                DeviceIntents.copyToClipboard(context, "PurgeOS Undo Script", undo)
                                viewModel.emitMessage("Copied paired Undo/Rollback script.")
                            },
                            onOpenAutomationBundle = {
                                bundleMethod = when (studioState.method) {
                                    ExecutionMethod.ROOT, ExecutionMethod.SHIZUKU -> studioState.method
                                    else -> ExecutionMethod.ADB
                                }
                                bundleFormat = studioState.format
                                showAutomationBundleDialog = true
                            }
                        )
                    }

                    composable(ROUTE_HISTORY) {
                        val hasUsage = (scanState as? ScanUiState.Ready)?.hasUsageStatsAccess == true
                        HistorySettingsScreen(
                            actions = auditActions,
                            snapshots = snapshots,
                            preferences = preferences,
                            hasUsageStatsAccess = hasUsage,
                            isSyncingUad = isSyncingUad,
                            onCopyRollback = { cmd ->
                                DeviceIntents.copyToClipboard(context, "Rollback Command", cmd)
                                viewModel.emitMessage("Copied rollback command.")
                            },
                            onOpenPlayStore = { pkgName ->
                                DeviceIntents.openPlayStoreListing(context, pkgName)
                            },
                            onDeleteAction = viewModel::deleteAuditAction,
                            onClearActions = viewModel::clearAuditHistory,
                            onExportAuditReport = {
                                val report = viewModel.buildAuditReportMarkdown()
                                val fileName = "purgeos_audit_report.md"
                                pendingExportPayload = fileName to report
                                exportDocumentLauncher.launch(fileName)
                            },
                            onTakeSnapshot = { showSaveSnapshotDialog = true },
                            onCompareSnapshotLive = { snap ->
                                viewModel.compareSnapshotWithLive(snap)
                            },
                            onCompareLatestTwo = { older, newer ->
                                viewModel.compareTwoSnapshots(older, newer)
                            },
                            onOpenSnapshotComparePicker = { showSnapshotComparePicker = true },
                            onDeleteSnapshot = viewModel::deleteSnapshot,
                            onSafetyLockChange = viewModel::setSafetyLock,
                            onExpertModeChange = viewModel::setExpertMode,
                            onDefaultExecutionMethodChange = viewModel::setDefaultExecutionMethod,
                            onDefaultAdbModeChange = viewModel::setDefaultAdbMode,
                            onThemeModeChange = viewModel::setThemeMode,
                            onSyncUadCatalog = viewModel::syncUadCatalogFromUpstream,
                            onImportUadJson = {
                                importUadJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            onClearUadCache = viewModel::clearUadCatalogCache,
                            onOpenUsageAccess = {
                                DeviceIntents.openUsageAccessSettings(context)
                            },
                            onOpenAboutLicense = {
                                navController.navigate(ROUTE_ABOUT_LICENSE)
                            }
                        )
                    }

                    composable(ROUTE_ABOUT_LICENSE) {
                        AboutLicenseScreen(
                            uadRuleCount = preferences.uadRuleCount,
                            onBack = { navController.popBackStack() },
                            onOpenUrl = { url ->
                                DeviceIntents.openExternalUrl(context, url)
                            },
                            onCopyLicense = { text ->
                                DeviceIntents.copyToClipboard(context, "PurgeOS MIT License", text)
                                viewModel.emitMessage("Copied MIT License text.")
                            }
                        )
                    }
                }
            }
        }
    }

    if (guidedQueue.isNotEmpty()) {
        GuidedRemovalDialog(
            queue = guidedQueue,
            loadIcon = { viewModel.loadIcon(it) },
            onUninstall = ::triggerUninstall,
            onOpenSettings = ::triggerOpenSettings,
            onCopyAdb = { pkg ->
                val cmd = AdbScriptGenerator.singlePackageCommand(
                    pkg.packageName,
                    preferences.defaultAdbMode,
                    preferences.defaultExecutionMethod
                )
                DeviceIntents.copyToClipboard(context, "Command", cmd)
                viewModel.emitMessage("Copied: $cmd")
            },
            onSkip = viewModel::markQueueItemSkipped,
            onRefreshStatus = { viewModel.rescanDevice(silent = true) },
            onDismiss = viewModel::dismissGuidedQueue,
            onMarkDone = { pkgName -> viewModel.markQueueItemCompleted(pkgName) }
        )
    }

    if (showSavePresetDialog) {
        val ready = scanState as? ScanUiState.Ready
        val totalBytes = ready?.packages
            ?.filter { it.packageName in selectedPackages }
            ?.sumOf { it.apkSizeBytes } ?: 0L
        SavePresetDialog(
            selectedCount = selectedPackages.size,
            totalBytes = totalBytes,
            onSave = viewModel::saveSelectionAsPreset,
            onDismiss = { showSavePresetDialog = false }
        )
    }

    snapshotDiff?.let { diff ->
        SnapshotDiffDialog(
            diff = diff,
            onCopyRollback = { cmd ->
                DeviceIntents.copyToClipboard(context, "Rollback Command", cmd)
                viewModel.emitMessage("Copied rollback command.")
            },
            onDismiss = viewModel::dismissSnapshotDiff
        )
    }

    restorePlan?.let { plan ->
        StateRestoreDialog(
            plan = plan,
            onLaunchGuidedQueue = viewModel::queueRestoreNeedsDisable,
            onLoadInStudio = {
                viewModel.loadRestoreIntoStudio()
                navigateTopLevel(ROUTE_STUDIO)
            },
            onDismiss = viewModel::dismissRestorePlan
        )
    }

    if (showSaveSnapshotDialog) {
        val defaultStamp = remember(showSaveSnapshotDialog) {
            "ROM Snapshot • ${SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date())}"
        }
        SaveSnapshotDialog(
            defaultLabel = defaultStamp,
            onSave = { label -> viewModel.takeDeviceSnapshot(label) },
            onDismiss = { showSaveSnapshotDialog = false }
        )
    }

    activeFallbackPackage?.let { fallbackPkg ->
        val pkgAttempts = methodAttempts.filter { it.packageName == fallbackPkg.packageName }
        val failedMethods = pkgAttempts.filter { it.outcome == "FAILED" }.map { it.method }.toSet()
        val appliedMethods = pkgAttempts.filter { it.outcome == "APPLIED" }.map { it.method }.toSet()

        FallbackCascadeDialog(
            pkg = fallbackPkg,
            capabilities = capabilityReport,
            failedMethods = failedMethods,
            appliedMethods = appliedMethods,
            onCopyCommand = { label, cmd ->
                DeviceIntents.copyToClipboard(context, label, cmd)
                viewModel.emitMessage("Copied $label.")
            },
            onMarkOutcome = { method, worked, errorNote ->
                viewModel.recordFallbackOutcome(fallbackPkg, method, worked, errorNote)
            },
            onResetHistory = {
                viewModel.resetFallbackHistory(fallbackPkg.packageName)
            },
            onLaunchCanta = { triggerLaunchExternal(PKG_CANTA, "Canta") },
            onLaunchShizuku = { triggerLaunchExternal(PKG_SHIZUKU, "Shizuku") },
            onExportModuleZip = {
                viewModel.loadPackagesIntoStudio(fallbackPkg.appName, listOf(fallbackPkg.packageName))
                triggerExportModuleZip("purgeos_${fallbackPkg.packageName.substringAfterLast('.')}.zip")
            },
            onExportDnsList = {
                viewModel.loadPackagesIntoStudio(fallbackPkg.appName, listOf(fallbackPkg.packageName))
                triggerExportDns(DnsExportFormat.ADGUARD_NEXTDNS)
            },
            onLaunchGuided = {
                viewModel.dismissFallbackCascade()
                viewModel.clearSelection()
                viewModel.togglePackageSelection(fallbackPkg)
                viewModel.startGuidedQueueFromSelection()
            },
            onDismiss = viewModel::dismissFallbackCascade
        )
    }

    if (showSnapshotComparePicker && snapshots.size >= 2) {
        SnapshotComparePickerDialog(
            snapshots = snapshots,
            onCompare = { base, target -> viewModel.compareTwoSnapshots(base, target) },
            onDismiss = { showSnapshotComparePicker = false }
        )
    }

    if (showAutomationBundleDialog) {
        val bundle = remember(advisorReport, bundleMethod, bundleFormat) {
            viewModel.buildAutomationBundle(format = bundleFormat, method = bundleMethod)
        }
        AutomationBundleDialog(
            bundle = bundle,
            selectedMethod = bundleMethod,
            selectedFormat = bundleFormat,
            onMethodChange = { bundleMethod = it },
            onFormatChange = { bundleFormat = it },
            onCopyScript = { label, script ->
                DeviceIntents.copyToClipboard(context, label, script)
                viewModel.emitMessage("Copied $label (${bundle.totalTargets} actions).")
            },
            onShareScript = { title, script ->
                DeviceIntents.shareText(context, title, script)
            },
            onExportScript = { fileName, script ->
                pendingExportPayload = fileName to script
                exportDocumentLauncher.launch(fileName)
            },
            onDismiss = { showAutomationBundleDialog = false }
        )
    }
}
