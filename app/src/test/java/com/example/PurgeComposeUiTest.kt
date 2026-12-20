// SPDX-License-Identifier: MIT
// Copyright (c) 2026 https://github.com/Konstrukturmx
package com.example

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.scanner.RiskTelemetryEngine
import com.example.data.scanner.SlowdownImpactEngine
import com.example.domain.model.AdbScriptMode
import com.example.domain.model.AppThemeMode
import com.example.domain.model.BloatIntel
import com.example.domain.model.CapabilityReport
import com.example.domain.model.DeviceFormFactor
import com.example.domain.model.DeviceHardwareInfo
import com.example.domain.model.DevicePackage
import com.example.domain.model.DeviceTelemetrySummary
import com.example.domain.model.ExecutionMethod
import com.example.domain.model.OemFamily
import com.example.domain.model.PackageCategory
import com.example.domain.model.PartitionType
import com.example.domain.model.SafetyTier
import com.example.domain.model.SnapshotDiffItem
import com.example.domain.model.SnapshotDiffResult
import com.example.domain.model.UserPreferences
import com.example.ui.DebloatViewModel
import com.example.ui.PackageFilterState
import com.example.ui.ScanUiState
import com.example.ui.components.FallbackCascadeDialog
import com.example.ui.components.SnapshotDiffDialog
import com.example.ui.screens.AboutLicenseScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.PackageDetailScreen
import com.example.ui.screens.PackagesScreen
import com.example.ui.theme.PurgeOSTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class PurgeComposeUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun samplePackage(
        pkgName: String = "com.vendor.tvpromo",
        appName: String = "TV Promo",
        tier: SafetyTier = SafetyTier.RECOMMENDED,
        deps: List<String> = listOf("com.vendor.base"),
        neededBy: List<String> = listOf("Android TV Home UX", "com.vendor.launcher")
    ): DevicePackage {
        val risk = RiskTelemetryEngine.assessPackageRisk(
            packageName = pkgName,
            requestedPermissions = listOf("android.permission.WAKE_LOCK", "android.permission.RECEIVE_BOOT_COMPLETED"),
            componentNames = listOf("com.appsflyer.Receiver"),
            category = PackageCategory.TV_LEANBACK,
            isPersistent = false,
            isSystemApp = true,
            lastUsedTimeMs = 0L,
            foregroundTime30dMs = 0L
        )
        val intel = BloatIntel(
            safetyTier = tier,
            category = PackageCategory.TV_LEANBACK,
            summary = "Vendor promo row daemon.",
            impactNote = "Safe to disable.",
            isCurated = true,
            sourceTag = "Built-in UAD",
            dependencies = deps,
            neededBy = neededBy
        )
        val slowdown = SlowdownImpactEngine.assess(
            packageName = pkgName,
            apkSizeBytes = 24_000_000L,
            splitCount = 2,
            isEnabled = true,
            isPersistent = false,
            isSystemApp = true,
            hasBootReceiver = true,
            intel = intel,
            risk = risk,
            lastUsedTimeMs = 0L,
            foregroundTime30dMs = 0L,
            standbyBucket = SlowdownImpactEngine.BUCKET_ACTIVE,
            targetFormFactor = DeviceFormFactor.TV
        )
        return DevicePackage(
            packageName = pkgName,
            appName = appName,
            versionName = "2.1",
            versionCode = 21L,
            apkSizeBytes = 24_000_000L,
            splitCount = 2,
            partition = PartitionType.PRODUCT,
            sourceDir = "/product/app/TvPromo/TvPromo.apk",
            isSystemApp = true,
            isUpdatedSystemApp = false,
            isEnabled = true,
            isStopped = false,
            isPersistent = false,
            isDebuggable = false,
            hasLauncherIntent = false,
            hasBootReceiver = true,
            targetSdk = 35,
            minSdk = 24,
            uid = 10200,
            firstInstallTime = 10L,
            lastUpdateTime = 20L,
            lastUsedTimeMs = 0L,
            foregroundTime30dMs = 0L,
            requestedPermissionsCount = 2,
            dangerousPermissionsCount = 0,
            intel = intel,
            risk = risk,
            slowdown = slowdown,
            standbyBucket = SlowdownImpactEngine.BUCKET_ACTIVE
        )
    }

    private fun sampleTelemetry(): DeviceTelemetrySummary {
        return DeviceTelemetrySummary(
            hardware = DeviceHardwareInfo("Google", "Pixel 9", "15", 35, "2025-12-01", "BP1A"),
            totalPackages = 142,
            systemPackages = 98,
            userPackages = 44,
            disabledPackages = 6,
            recommendedBloatCount = 12,
            advancedBloatCount = 18,
            telemetryPackageCount = 5,
            highRiskCount = 4,
            slowingAppsCount = 7,
            trackerPackageCount = 3,
            dormantPackageCount = 9,
            bootStartCount = 14,
            reclaimableBytes = 128_000_000L,
            totalApkFootprintBytes = 2_400_000_000L,
            tierCounts = SafetyTier.entries.associateWith { 10 },
            partitionCounts = PartitionType.entries.associateWith { 5 },
            cleanlinessScore = 74,
            avgSlowdownScore = 33,
            capabilityReport = CapabilityReport(
                detectedFormFactor = DeviceFormFactor.PHONE,
                detectedOem = OemFamily.GOOGLE_PIXEL,
                recommendedPrimaryMethod = ExecutionMethod.ADB
            )
        )
    }

    @Test
    fun packageDetailScreenShowsExactAxisCapsAndDistinguishesPackageVsLabelDependencies() {
        val pkg = samplePackage()
        var openedDep: String? = null
        var fallbackClicked = false

        composeRule.setContent {
            PurgeOSTheme(themeMode = AppThemeMode.DARK) {
                PackageDetailScreen(
                    pkg = pkg,
                    deepInspection = null,
                    isInspecting = false,
                    loadIcon = { null },
                    onBack = {},
                    onOpenDependencyPackage = { openedDep = it },
                    onRequestDeepInspect = {},
                    onCopyText = { _, _ -> },
                    onUninstall = {},
                    onOpenSettings = {},
                    onLaunchApp = {},
                    onSendToAdbStudio = {},
                    onOpenFallbackCascade = { fallbackClicked = true }
                )
            }
        }
        composeRule.waitForIdle()

        // Verify exact axis max denominators match SlowdownImpactEngine (25, 20, 20, 15, 20)
        val scroller = composeRule.onAllNodes(hasScrollToNodeAction()).onFirst()
        composeRule.onNodeWithText("${pkg.slowdown.backgroundScore}/25").assertIsDisplayed()
        composeRule.onNodeWithText("${pkg.slowdown.powerRadioScore}/20").assertIsDisplayed()
        composeRule.onNodeWithText("${pkg.slowdown.trackerScore}/20").assertIsDisplayed()
        scroller.performScrollToNode(hasText("${pkg.slowdown.footprintScore}/15"))
        composeRule.onNodeWithText("${pkg.slowdown.footprintScore}/15").assertIsDisplayed()
        scroller.performScrollToNode(hasText("${pkg.slowdown.dormancyScore}/20"))
        composeRule.onNodeWithText("${pkg.slowdown.dormancyScore}/20").assertIsDisplayed()

        // Clickable package ID chip works; human-readable label is rendered without broken chip tag
        scroller.performScrollToNode(hasTestTag("dep_chip_com.vendor.base"))
        composeRule.onNodeWithTag("dep_chip_com.vendor.base").performClick()
        composeRule.waitForIdle()
        assertEquals("com.vendor.base", openedDep)

        scroller.performScrollToNode(hasText("Android TV Home UX"))
        composeRule.onNodeWithText("Android TV Home UX").assertExists()
        composeRule.onNodeWithTag("needed_by_chip_Android TV Home UX").assertDoesNotExist()
        scroller.performScrollToNode(hasTestTag("needed_by_chip_com.vendor.launcher"))
        composeRule.onNodeWithTag("needed_by_chip_com.vendor.launcher").performClick()
        assertEquals("com.vendor.launcher", openedDep)

        scroller.performScrollToNode(hasTestTag("detail_fallback_cascade_button"))
        composeRule.onNodeWithTag("detail_fallback_cascade_button").performClick()
        assertTrue(fallbackClicked)
    }

    @Test
    fun fallbackCascadeDialogRendersInLightThemeAndHandlesWorkedAndStepDown() {
        val pkg = samplePackage()
        var markedWorked: ExecutionMethod? = null
        var markedFailed: ExecutionMethod? = null
        var copiedLabel: String? = null

        composeRule.setContent {
            PurgeOSTheme(themeMode = AppThemeMode.LIGHT) {
                FallbackCascadeDialog(
                    pkg = pkg,
                    capabilities = CapabilityReport(recommendedPrimaryMethod = ExecutionMethod.ADB),
                    failedMethods = emptySet(),
                    appliedMethods = emptySet(),
                    onCopyCommand = { label, _ -> copiedLabel = label },
                    onMarkOutcome = { method, worked, _ ->
                        if (worked) markedWorked = method else markedFailed = method
                    },
                    onResetHistory = {},
                    onLaunchCanta = {},
                    onLaunchShizuku = {},
                    onExportModuleZip = {},
                    onExportDnsList = {},
                    onLaunchGuided = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        val dialogList = composeRule.onAllNodes(hasScrollToNodeAction()).onFirst()
        dialogList.performScrollToNode(hasTestTag("fallback_stepdown_adb"))
        composeRule.onNodeWithTag("fallback_stepdown_adb").performClick()
        composeRule.waitForIdle()
        assertEquals(ExecutionMethod.ADB, markedFailed)

        dialogList.performScrollToNode(hasTestTag("fallback_worked_soft_freeze"))
        composeRule.onNodeWithTag("fallback_worked_soft_freeze").performClick()
        composeRule.waitForIdle()
        assertEquals(ExecutionMethod.SOFT_FREEZE, markedWorked)

        dialogList.performScrollToNode(hasTestTag("fallback_rollback_adb"))
        composeRule.onNodeWithTag("fallback_rollback_adb").performClick()
        composeRule.waitForIdle()
        assertTrue(copiedLabel?.contains("Rollback") == true)
    }

    @Test
    fun aboutLicenseScreenDisplaysV3AndCopiesMitLicense() {
        var copiedText = ""
        var openedUrl = ""

        composeRule.setContent {
            PurgeOSTheme(themeMode = AppThemeMode.DARK) {
                AboutLicenseScreen(
                    uadRuleCount = 1234,
                    onBack = {},
                    onOpenUrl = { openedUrl = it },
                    onCopyLicense = { copiedText = it }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("PurgeOS v3.0.0").assertIsDisplayed()
        composeRule.onNodeWithText("1234 UAD RULES").assertIsDisplayed()

        composeRule.onNodeWithTag("about_open_github_button").performClick()
        assertEquals("https://github.com/Konstrukturmx", openedUrl)

        composeRule.onAllNodes(hasScrollToNodeAction()).onFirst()
            .performScrollToNode(hasTestTag("about_copy_license_button"))
        composeRule.onNodeWithTag("about_copy_license_button").performClick()
        assertTrue(copiedText.contains("MIT License"))
        assertTrue(copiedText.contains("https://github.com/Konstrukturmx"))
    }

    @Test
    fun packagesScreenSearchAndSelectionCallbacksFire() {
        val list = listOf(
            samplePackage("com.vendor.one", "Alpha Bloat"),
            samplePackage("com.vendor.two", "Beta Bloat")
        )
        var lastQuery = ""
        var clickedPkg: String? = null

        composeRule.setContent {
            PurgeOSTheme(themeMode = AppThemeMode.DARK) {
                PackagesScreen(
                    packages = list,
                    filterState = PackageFilterState(),
                    selectedPackages = setOf("com.vendor.one"),
                    safetyLockEnabled = true,
                    loadIcon = { null },
                    onSearchChange = { lastQuery = it },
                    onTierSelect = {},
                    onCategorySelect = {},
                    onOriginSelect = {},
                    onSortSelect = {},
                    onClearFilters = {},
                    onToggleSelect = {},
                    onSelectAllFiltered = {},
                    onClearSelection = {},
                    onPackageClick = { clickedPkg = it.packageName },
                    onLaunchGuidedQueue = {},
                    onSendToAdbStudio = {},
                    onSaveAsPresetClick = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("package_search_input").performTextInput("beta")
        composeRule.waitForIdle()
        assertTrue(lastQuery.contains("beta", ignoreCase = true))

        composeRule.onNodeWithTag("package_card_com.vendor.one").performClick()
        composeRule.waitForIdle()
        assertEquals("com.vendor.one", clickedPkg)
    }

    @Test
    fun snapshotDiffDialogSwitchesTabsAndCopiesSanitizedRollback() {
        val diff = SnapshotDiffResult(
            baseLabel = "Before",
            targetLabel = "After",
            packageDelta = -1,
            bytesDelta = -1000L,
            cleanlinessDelta = 5,
            removed = listOf(SnapshotDiffItem("com.rm.app", "Removed App", true, 1000L, "Removed")),
            disabled = listOf(SnapshotDiffItem("com.dis.app", "Disabled App", true, 500L, "Disabled")),
            reEnabled = emptyList(),
            added = emptyList()
        )
        var copiedRollback = ""
        var dismissed = false

        composeRule.setContent {
            PurgeOSTheme(themeMode = AppThemeMode.DARK) {
                SnapshotDiffDialog(
                    diff = diff,
                    onCopyRollback = { copiedRollback = it },
                    onDismiss = { dismissed = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("diff_copy_rollback_com.rm.app").performClick()
        assertEquals("adb shell cmd package install-existing com.rm.app", copiedRollback)

        composeRule.onNodeWithTag("diff_tab_1").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("diff_copy_rollback_com.dis.app").performClick()
        assertEquals("adb shell pm enable com.dis.app", copiedRollback)

        composeRule.onNodeWithTag("diff_done_button").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun overviewScreenHandlesReadyAndErrorStatesCleanly() {
        var retried = false
        composeRule.setContent {
            PurgeOSTheme(themeMode = AppThemeMode.DARK) {
                OverviewScreen(
                    scanState = ScanUiState.Error("Simulated scan error"),
                    preferences = UserPreferences(),
                    isSyncingUad = false,
                    latestSnapshot = null,
                    onRescan = { retried = true },
                    onSyncUadCatalog = {},
                    onImportUadJson = {},
                    onOpenAboutLicense = {},
                    onQueueRecommendedBloat = {},
                    onOpenSlowingAppsFilter = {},
                    onOpenFormFactorPackFilter = {},
                    onSelectTargetFormFactor = {},
                    onOpenHighRiskFilter = {},
                    onOpenTelemetryFilter = {},
                    onOpenDormantFilter = {},
                    onOpenAdbStudio = {},
                    onTakeSnapshot = {},
                    onCompareSnapshot = {},
                    onRequestUsageAccess = {},
                    onOpenTier = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Simulated scan error").assertIsDisplayed()
        composeRule.onNodeWithTag("retry_scan_button").performClick()
        assertTrue(retried)
    }

    @Test
    fun viewModelPairedRollbackScriptRegressionTestForSoftFreezeAndAppOps() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DebloatViewModel(app)

        vm.loadPackagesIntoStudio(
            title = "Freeze Test",
            packageNames = listOf("com.vendor.stub"),
            mode = AdbScriptMode.UNINSTALL_USER_0,
            method = ExecutionMethod.SOFT_FREEZE
        )
        val freezeUndo = vm.buildPairedRollbackScript()
        assertTrue("Expected pm unsuspend, got:\n$freezeUndo", freezeUndo.contains("pm unsuspend --user 0 com.vendor.stub"))
        assertFalse("Must NOT re-suspend on undo!\n$freezeUndo", freezeUndo.contains("pm suspend --user 0"))

        vm.loadPackagesIntoStudio(
            title = "AppOps Test",
            packageNames = listOf("com.vendor.stub"),
            mode = AdbScriptMode.UNINSTALL_USER_0,
            method = ExecutionMethod.APPOPS_THROTTLE
        )
        val appOpsUndo = vm.buildPairedRollbackScript()
        assertTrue("Expected appops reset, got:\n$appOpsUndo", appOpsUndo.contains("cmd appops reset com.vendor.stub"))
        assertFalse("Must NOT re-throttle on undo!\n$appOpsUndo", appOpsUndo.contains("RUN_ANY_IN_BACKGROUND ignore"))
    }
}
