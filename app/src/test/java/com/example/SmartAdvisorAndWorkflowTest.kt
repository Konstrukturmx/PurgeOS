// SPDX-License-Identifier: MIT
// Copyright (c) 2026 https://github.com/Konstrukturmx
package com.example

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.scanner.DeviceHealthProber
import com.example.data.scanner.RiskTelemetryEngine
import com.example.data.scanner.SlowdownImpactEngine
import com.example.data.scanner.SmartHealthAdvisorEngine
import com.example.domain.model.AdbScriptFormat
import com.example.domain.model.AppThemeMode
import com.example.domain.model.BatteryHealthStatus
import com.example.domain.model.BloatIntel
import com.example.domain.model.CapabilityReport
import com.example.domain.model.DeviceFormFactor
import com.example.domain.model.DeviceHealthSnapshot
import com.example.domain.model.DevicePackage
import com.example.domain.model.ExecutionMethod
import com.example.domain.model.PackageCategory
import com.example.domain.model.PartitionType
import com.example.domain.model.RecommendedAction
import com.example.domain.model.SafetyTier
import com.example.ui.components.AutomationBundleDialog
import com.example.ui.screens.AdvisorScreen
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
class SmartAdvisorAndWorkflowTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun makePkg(
        pkgName: String,
        appName: String,
        tier: SafetyTier = SafetyTier.RECOMMENDED,
        category: PackageCategory = PackageCategory.OEM_BLOAT,
        isSystem: Boolean = true,
        neededBy: List<String> = emptyList(),
        permissions: List<String> = emptyList(),
        components: List<String> = emptyList(),
        serviceCount: Int = 0,
        exportedServiceCount: Int = 0,
        serviceHints: List<String> = emptyList(),
        lastUsedMs: Long? = null,
        standbyBucket: Int? = null,
        hasBoot: Boolean = false
    ): DevicePackage {
        val risk = RiskTelemetryEngine.assessPackageRisk(
            packageName = pkgName,
            requestedPermissions = permissions,
            componentNames = components,
            category = category,
            isPersistent = false,
            isSystemApp = isSystem,
            lastUsedTimeMs = lastUsedMs,
            foregroundTime30dMs = if (lastUsedMs == 0L) 0L else null
        )
        val intel = BloatIntel(
            safetyTier = tier,
            category = category,
            summary = "Test package",
            impactNote = "Safe note",
            isCurated = true,
            neededBy = neededBy
        )
        val slowdown = SlowdownImpactEngine.assess(
            packageName = pkgName,
            apkSizeBytes = 64_000_000L,
            splitCount = 2,
            isEnabled = true,
            isPersistent = false,
            isSystemApp = isSystem,
            hasBootReceiver = hasBoot,
            intel = intel,
            risk = risk,
            lastUsedTimeMs = lastUsedMs,
            foregroundTime30dMs = if (lastUsedMs == 0L) 0L else null,
            standbyBucket = standbyBucket,
            targetFormFactor = DeviceFormFactor.PHONE
        )
        return DevicePackage(
            packageName = pkgName,
            appName = appName,
            versionName = "1.0",
            versionCode = 1L,
            apkSizeBytes = 64_000_000L,
            splitCount = 2,
            partition = if (isSystem) PartitionType.PRODUCT else PartitionType.DATA_USER,
            sourceDir = if (isSystem) "/product/app/$appName/$appName.apk" else "/data/app/$pkgName/base.apk",
            isSystemApp = isSystem,
            isUpdatedSystemApp = false,
            isEnabled = true,
            isStopped = false,
            isPersistent = false,
            isDebuggable = false,
            hasLauncherIntent = true,
            hasBootReceiver = hasBoot,
            targetSdk = 35,
            minSdk = 24,
            uid = 10300,
            firstInstallTime = 1L,
            lastUpdateTime = 2L,
            lastUsedTimeMs = lastUsedMs,
            foregroundTime30dMs = if (lastUsedMs == 0L) 0L else null,
            requestedPermissionsCount = permissions.size,
            dangerousPermissionsCount = 0,
            intel = intel,
            risk = risk,
            slowdown = slowdown,
            standbyBucket = standbyBucket,
            serviceCount = serviceCount,
            receiverCount = if (hasBoot) 1 else 0,
            exportedServiceCount = exportedServiceCount,
            backgroundServiceHints = serviceHints
        )
    }

    private fun samplePackages(): List<DevicePackage> = listOf(
        // Safe bloat -> REMOVE
        makePkg(
            pkgName = "com.vendor.promoapp",
            appName = "Promo Bloat",
            tier = SafetyTier.RECOMMENDED,
            category = PackageCategory.OEM_BLOAT,
            isSystem = false,
            permissions = listOf("android.permission.RECEIVE_BOOT_COMPLETED"),
            hasBoot = true,
            lastUsedMs = 0L
        ),
        // Dependent recommended bloat -> DISABLE (safer soft-freeze)
        makePkg(
            pkgName = "com.vendor.hub",
            appName = "Vendor Hub",
            tier = SafetyTier.RECOMMENDED,
            category = PackageCategory.OEM_BLOAT,
            isSystem = true,
            neededBy = listOf("com.vendor.store"),
            serviceCount = 2
        ),
        // Heavy background service app -> RESTRICT_SERVICE
        makePkg(
            pkgName = "com.thirdparty.syncdaemon",
            appName = "Sync Daemon",
            tier = SafetyTier.UNLISTED,
            category = PackageCategory.USER_APP,
            isSystem = false,
            permissions = listOf("android.permission.RECEIVE_BOOT_COMPLETED", "android.permission.FOREGROUND_SERVICE"),
            serviceCount = 5,
            exportedServiceCount = 2,
            serviceHints = listOf("HeartbeatService", "AnalyticsSyncService"),
            hasBoot = true
        ),
        // Battery & health drainer -> HEALTH_DRAINER
        makePkg(
            pkgName = "com.social.heavyapp",
            appName = "Heavy Social",
            tier = SafetyTier.UNLISTED,
            category = PackageCategory.USER_APP,
            isSystem = false,
            permissions = listOf(
                "android.permission.WAKE_LOCK",
                "android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS",
                "android.permission.ACCESS_BACKGROUND_LOCATION"
            ),
            components = listOf("com.appsflyer.Receiver", "com.facebook.ads.AdService"),
            serviceCount = 3,
            lastUsedMs = 0L,
            standbyBucket = SlowdownImpactEngine.BUCKET_ACTIVE,
            hasBoot = true
        ),
        // Critical system OS -> MUST NEVER be suggested
        makePkg(
            pkgName = "com.android.systemui",
            appName = "System UI",
            tier = SafetyTier.UNSAFE,
            category = PackageCategory.AOSP_CORE,
            isSystem = true,
            permissions = listOf("android.permission.WAKE_LOCK", "android.permission.RECEIVE_BOOT_COMPLETED"),
            serviceCount = 12,
            hasBoot = true
        )
    )

    @Test
    fun extractBackgroundServiceHintsMatchesKeywordsAndCapsList() {
        val hints = SmartHealthAdvisorEngine.extractBackgroundServiceHints(
            "com.acme.app",
            listOf(
                "com.acme.app.TelemetryUploadService",
                "com.acme.app.MainActivity",
                "com.acme.app.GeofenceBeaconService",
                "com.acme.app.PushKeepAliveService",
                "com.acme.app.AnalyticsWorker",
                "com.acme.app.CrashReportService"
            )
        )
        assertEquals(4, hints.size)
        assertTrue(hints.contains("TelemetryUploadService"))
        assertTrue(hints.contains("GeofenceBeaconService"))
        assertFalse(hints.contains("MainActivity"))
    }

    @Test
    fun analyzeClassifiesAllFourBucketsProtectsUnsafeAndRespectsIgnoreList() {
        val hotHealth = DeviceHealthSnapshot(
            totalRamMb = 8192,
            availableRamMb = 900,
            lowMemory = true,
            batteryPercent = 18,
            batteryTempCelsius = 41.5f,
            batteryHealth = BatteryHealthStatus.OVERHEAT
        )
        val report = SmartHealthAdvisorEngine.analyze(
            packages = samplePackages(),
            healthSnapshot = hotHealth,
            capabilities = CapabilityReport(recommendedPrimaryMethod = ExecutionMethod.ADB),
            ignoredPackages = setOf("com.vendor.promoapp")
        )

        assertEquals(1, report.ignoredCount)
        assertTrue(report.recommendations.none { it.pkg.packageName == "com.vendor.promoapp" })
        assertTrue(report.recommendations.none { it.pkg.packageName == "com.android.systemui" })

        assertTrue(report.disableSuggestions.any { it.pkg.packageName == "com.vendor.hub" })
        assertTrue(report.serviceSuggestions.any { it.pkg.packageName == "com.thirdparty.syncdaemon" })
        val drainer = report.healthDrainerSuggestions.firstOrNull { it.pkg.packageName == "com.social.heavyapp" }
        assertTrue("Expected com.social.heavyapp in HEALTH_DRAINER", drainer != null)
        assertTrue(drainer!!.reasons.any { it.contains("temperature", ignoreCase = true) })
        assertEquals(5, report.playbooks.size)
        assertTrue(report.totalBackgroundServices >= 10)
    }

    @Test
    fun buildAutomationBundleProducesPairedApplyAndRollbackAndSanitizesShell() {
        val pkgList = samplePackages() + makePkg(
            pkgName = "com.evil;rm -rf /",
            appName = "Injected",
            tier = SafetyTier.RECOMMENDED,
            isSystem = false
        )
        val report = SmartHealthAdvisorEngine.analyze(
            packages = pkgList,
            healthSnapshot = DeviceHealthSnapshot(totalRamMb = 6144, availableRamMb = 3072),
            capabilities = CapabilityReport(recommendedPrimaryMethod = ExecutionMethod.ADB)
        )
        val bundle = SmartHealthAdvisorEngine.buildAutomationBundle(
            report = report,
            format = AdbScriptFormat.BASH_SH,
            method = ExecutionMethod.ADB
        )

        assertEquals(4, bundle.totalTargets) // evil pkg dropped by sanitizer
        assertTrue(bundle.applyScript.contains("pm uninstall -k --user 0 com.vendor.promoapp"))
        assertTrue(bundle.applyScript.contains("pm disable-user --user 0 com.vendor.hub"))
        assertTrue(bundle.applyScript.contains("pm suspend --user 0 com.thirdparty.syncdaemon"))
        assertTrue(bundle.applyScript.contains("cmd appops set com.social.heavyapp RUN_ANY_IN_BACKGROUND ignore"))
        assertFalse(bundle.applyScript.contains("rm -rf"))

        assertTrue(bundle.rollbackScript.contains("cmd package install-existing com.vendor.promoapp"))
        assertTrue(bundle.rollbackScript.contains("pm enable com.vendor.hub"))
        assertTrue(bundle.rollbackScript.contains("pm unsuspend --user 0 com.thirdparty.syncdaemon"))
        assertTrue(bundle.rollbackScript.contains("cmd appops reset com.social.heavyapp"))
    }

    @Test
    fun deviceHealthProberExecutesSafelyUnderRobolectric() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val snap = DeviceHealthProber.probe(app)
        assertTrue(snap.capturedAtMs > 0L)
        assertTrue(snap.ramUsedFraction in 0f..1f)
    }

    @Test
    fun advisorScreenDisplaysHealthTabsPlaybooksAndFiresCallbacks() {
        val report = SmartHealthAdvisorEngine.analyze(
            packages = samplePackages(),
            healthSnapshot = DeviceHealthSnapshot(
                totalRamMb = 8192,
                availableRamMb = 2048,
                batteryPercent = 72,
                batteryTempCelsius = 33.4f,
                batteryHealth = BatteryHealthStatus.GOOD
            ),
            capabilities = CapabilityReport(recommendedPrimaryMethod = ExecutionMethod.ADB)
        )
        var bundleOpened = false
        var playbookRunId = ""
        var keptPkg = ""

        composeRule.setContent {
            PurgeOSTheme(themeMode = AppThemeMode.DARK) {
                AdvisorScreen(
                    report = report,
                    autoSnapshotEnabled = true,
                    loadIcon = { null },
                    onRescanHealth = {},
                    onToggleAutoSnapshot = {},
                    onOpenAutomationBundle = { bundleOpened = true },
                    onRunPlaybookQueue = { playbookRunId = it.id },
                    onLoadPlaybookInStudio = {},
                    onUninstall = {},
                    onOpenSettings = {},
                    onCopyCommand = { _, _ -> },
                    onOpenFallbackCascade = {},
                    onInspectPackage = {},
                    onIgnorePackage = { keptPkg = it.packageName },
                    onResetIgnored = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Smart Advisor").assertIsDisplayed()
        composeRule.onNodeWithTag("advisor_hero_bundle_button").performClick()
        assertTrue(bundleOpened)

        val scroller = composeRule.onAllNodes(hasScrollToNodeAction()).onFirst()
        scroller.performScrollToNode(hasTestTag("playbook_run_full_tuneup"))
        composeRule.onNodeWithTag("playbook_run_full_tuneup").performClick()
        assertEquals("full_tuneup", playbookRunId)

        scroller.performScrollToNode(hasTestTag("advisor_tab_4"))
        composeRule.onNodeWithTag("advisor_tab_4").performClick()
        composeRule.waitForIdle()

        scroller.performScrollToNode(hasTestTag("advisor_keep_com.social.heavyapp"))
        composeRule.onNodeWithTag("advisor_keep_com.social.heavyapp").performClick()
        assertEquals("com.social.heavyapp", keptPkg)
    }

    @Test
    fun automationBundleDialogSwitchesTabsAndExportsScript() {
        val report = SmartHealthAdvisorEngine.analyze(
            packages = samplePackages(),
            healthSnapshot = DeviceHealthSnapshot(totalRamMb = 6144, availableRamMb = 2048),
            capabilities = CapabilityReport(recommendedPrimaryMethod = ExecutionMethod.ADB)
        )
        val bundle = SmartHealthAdvisorEngine.buildAutomationBundle(
            report = report,
            format = AdbScriptFormat.BASH_SH,
            method = ExecutionMethod.ADB
        )
        var copiedLabel = ""
        var exportedFile = ""

        composeRule.setContent {
            PurgeOSTheme(themeMode = AppThemeMode.LIGHT) {
                AutomationBundleDialog(
                    bundle = bundle,
                    selectedMethod = ExecutionMethod.ADB,
                    selectedFormat = AdbScriptFormat.BASH_SH,
                    onMethodChange = {},
                    onFormatChange = {},
                    onCopyScript = { label, _ -> copiedLabel = label },
                    onShareScript = { _, _ -> },
                    onExportScript = { file, _ -> exportedFile = file },
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("bundle_tab_rollback").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bundle_copy_button").performClick()
        assertEquals("Undo / Rollback", copiedLabel)
        composeRule.onNodeWithTag("bundle_export_button").performClick()
        assertEquals("purgeos_tuneup_undo.sh", exportedFile)
    }
}
