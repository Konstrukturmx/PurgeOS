// SPDX-License-Identifier: MIT
// Copyright (c) 2026 https://github.com/Konstrukturmx
package com.example

import com.example.data.catalog.BloatCatalog
import com.example.data.catalog.FormFactorBloatPacks
import com.example.data.catalog.UadCatalogSyncer
import com.example.data.local.DebloatActionEntity
import com.example.data.scanner.DeviceCapabilityProber
import com.example.data.scanner.RiskTelemetryEngine
import com.example.data.scanner.SlowdownImpactEngine
import com.example.data.script.AdbScriptGenerator
import com.example.data.script.DnsBlocklistExporter
import com.example.data.script.FallbackCascadeEngine
import com.example.data.script.SystemlessModuleBuilder
import com.example.domain.model.AdbScriptFormat
import com.example.domain.model.AdbScriptMode
import com.example.domain.model.BloatIntel
import com.example.domain.model.CapabilityReport
import com.example.domain.model.DeviceFormFactor
import com.example.domain.model.DevicePackage
import com.example.domain.model.DnsExportFormat
import com.example.domain.model.ExecutionMethod
import com.example.domain.model.FallbackStepStatus
import com.example.domain.model.OemFamily
import com.example.domain.model.PackageCategory
import com.example.domain.model.PartitionType
import com.example.domain.model.RiskLevel
import com.example.domain.model.SafetyTier
import com.example.domain.model.SlowdownGrade
import com.example.domain.model.SnapshotPackageEntry
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PurgeCoreTest {

    @Test
    fun riskEngineFlagsWakeLockBootAndTrackers() {
        val risk = RiskTelemetryEngine.assessPackageRisk(
            packageName = "com.example.trackerapp",
            requestedPermissions = listOf(
                "android.permission.WAKE_LOCK",
                "android.permission.RECEIVE_BOOT_COMPLETED",
                "android.permission.ACCESS_BACKGROUND_LOCATION",
                "com.google.android.gms.permission.AD_ID"
            ),
            componentNames = listOf(
                "com.appsflyer.MultipleInstallBroadcastReceiver",
                "com.google.firebase.analytics.connector.AnalyticsService"
            ),
            category = PackageCategory.TELEMETRY,
            isPersistent = false,
            isSystemApp = false,
            lastUsedTimeMs = null,
            foregroundTime30dMs = null
        )
        assertTrue(risk.wakeLockDetected)
        assertTrue(risk.bootStartDetected)
        assertTrue(risk.backgroundLocationDetected)
        assertTrue(risk.detectedTrackers.contains("AppsFlyer"))
        assertTrue(risk.detectedTrackers.contains("Firebase Analytics"))
        assertEquals(RiskLevel.HIGH, risk.level)
        assertTrue(risk.score >= 60)
    }

    @Test
    fun uadSyncerParsesDependenciesAndOverridesCatalog() {
        val raw = """
            {
              "com.oem.telemetry": {
                "list": "Oem",
                "description": "OEM usage tracker daemon",
                "dependencies": ["com.oem.base"],
                "neededBy": ["com.oem.analytics"],
                "removal": "Recommended"
              }
            }
        """.trimIndent()
        val parsed = UadCatalogSyncer.parseUadListsJson(raw, sourceTag = "UAD-ng Test")
        assertEquals(1, parsed.size)
        val entry = parsed.first()
        assertEquals(listOf("com.oem.base"), entry.dependencies())
        assertEquals(listOf("com.oem.analytics"), entry.neededBy())

        val intel = BloatCatalog.classifyPackage(
            packageName = "com.oem.telemetry",
            isSystemApp = true,
            isPersistent = false,
            partition = PartitionType.PRODUCT,
            hasBootReceiver = false,
            syncedOverrides = mapOf(entry.packageName to entry)
        )
        assertEquals(SafetyTier.RECOMMENDED, intel.safetyTier)
        assertEquals("UAD-ng Test", intel.sourceTag)
        assertEquals(listOf("com.oem.base"), intel.dependencies)
        assertEquals(listOf("com.oem.analytics"), intel.neededBy)
    }

    @Test
    fun multiMethodScriptsFormatAdbShizukuAndRoot() {
        val pkgs = listOf("com.miui.analytics", "com.facebook.services")
        val adb = AdbScriptGenerator.generateScript(pkgs, AdbScriptMode.UNINSTALL_USER_0, AdbScriptFormat.RAW_COMMANDS, "Test", ExecutionMethod.ADB)
        val shizuku = AdbScriptGenerator.generateScript(pkgs, AdbScriptMode.DISABLE_USER_0, AdbScriptFormat.RAW_COMMANDS, "Test", ExecutionMethod.SHIZUKU)
        val root = AdbScriptGenerator.generateScript(pkgs, AdbScriptMode.UNINSTALL_USER_0, AdbScriptFormat.BASH_SH, "Test", ExecutionMethod.ROOT)

        assertTrue(adb.contains("adb shell pm uninstall -k --user 0 com.miui.analytics"))
        assertTrue(shizuku.contains("rish -c \"pm disable-user --user 0 com.miui.analytics\""))
        assertTrue(root.contains("su -c \"pm uninstall -k --user 0 com.miui.analytics\""))
    }

    @Test
    fun snapshotDiffDetectsRemovedDisabledReEnabledAndAdded() {
        val base = listOf(
            SnapshotPackageEntry("com.pkg.removed", "Removed", true, true, 1000),
            SnapshotPackageEntry("com.pkg.disabled", "Disabled", true, true, 2000),
            SnapshotPackageEntry("com.pkg.reenabled", "ReEnabled", false, false, 3000)
        )
        val target = listOf(
            SnapshotPackageEntry("com.pkg.disabled", "Disabled", false, true, 2000),
            SnapshotPackageEntry("com.pkg.reenabled", "ReEnabled", true, false, 3000),
            SnapshotPackageEntry("com.pkg.added", "Added", true, false, 4000)
        )
        val diff = AdbScriptGenerator.computeSnapshotDiff("Before", 50, base, "After", 72, target)
        assertEquals(1, diff.removed.size)
        assertEquals(1, diff.disabled.size)
        assertEquals(1, diff.reEnabled.size)
        assertEquals(1, diff.added.size)
        assertEquals(22, diff.cleanlinessDelta)
        assertEquals(3000L, diff.bytesDelta)
    }

    @Test
    fun wirelessCommandsFormatProperly() {
        assertEquals(
            "adb pair 192.168.1.42:37123 654321",
            AdbScriptGenerator.wirelessPairCommand("192.168.1.42", "37123", "654321")
        )
        assertEquals(
            "adb connect 192.168.1.42:41234",
            AdbScriptGenerator.wirelessConnectCommand("192.168.1.42", "41234")
        )
    }

    @Test
    fun auditReportMarkdownFormatsEmptyAndPopulatedLogs() {
        val emptyReport = AdbScriptGenerator.exportAuditReportMarkdown(
            actions = emptyList(),
            deviceLabel = "Pixel 9 (Android 15)"
        )
        assertTrue(emptyReport.contains("# PurgeOS Debloat Audit Report"))
        assertTrue(emptyReport.contains("Pixel 9 (Android 15)"))
        assertTrue(emptyReport.contains("No debloat operations logged yet."))

        val populatedReport = AdbScriptGenerator.exportAuditReportMarkdown(
            actions = listOf(
                DebloatActionEntity(
                    id = 1L,
                    packageName = "com.miui.analytics",
                    appName = "Analytics",
                    actionType = "UNINSTALL_PROMPT",
                    safetyTier = "RECOMMENDED",
                    apkSizeBytes = 1024L,
                    adbRollbackCommand = "adb shell cmd package install-existing com.miui.analytics",
                    notes = "Launched uninstall dialog",
                    timestamp = 1_700_000_000_000L
                )
            ),
            deviceLabel = "Pixel 9 (Android 15)"
        )
        assertTrue(populatedReport.contains("| Time | App / Profile | Package | Action | Rollback Command |"))
        assertTrue(populatedReport.contains("`com.miui.analytics`"))
        assertTrue(populatedReport.contains("UNINSTALL PROMPT"))
        assertTrue(populatedReport.contains("adb shell cmd package install-existing com.miui.analytics"))
    }

    @Test
    fun shizukuSetupSnippetContainsRishInstructions() {
        val snippet = AdbScriptGenerator.shizukuSetupSnippet()
        assertTrue(snippet.contains("rish"))
        assertTrue(snippet.contains("chmod +x rish"))
        assertTrue(snippet.contains("purgeos_shizuku.sh"))
    }

    @Test
    fun slowdownEngineScoresEnabledHeavyAppHigherThanDisabledAndAddsTvNote() {
        val highRisk = RiskTelemetryEngine.assessPackageRisk(
            packageName = "com.vendor.tvpromo",
            requestedPermissions = listOf(
                "android.permission.WAKE_LOCK",
                "android.permission.RECEIVE_BOOT_COMPLETED",
                "android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS",
                "android.permission.ACCESS_BACKGROUND_LOCATION",
                "android.permission.FOREGROUND_SERVICE"
            ),
            componentNames = listOf("com.appsflyer.Receiver", "com.facebook.ads.AdService"),
            category = PackageCategory.TV_LEANBACK,
            isPersistent = true,
            isSystemApp = true,
            lastUsedTimeMs = 0L,
            foregroundTime30dMs = 0L
        )
        val tvIntel = BloatIntel(
            safetyTier = SafetyTier.RECOMMENDED,
            category = PackageCategory.TV_LEANBACK,
            summary = "TV promo row",
            impactNote = "Safe to remove",
            isCurated = true
        )
        val enabled = SlowdownImpactEngine.assess(
            packageName = "com.vendor.tvpromo",
            apkSizeBytes = 120L * 1024L * 1024L,
            splitCount = 3,
            isEnabled = true,
            isPersistent = true,
            isSystemApp = true,
            hasBootReceiver = true,
            intel = tvIntel,
            risk = highRisk,
            lastUsedTimeMs = 0L,
            foregroundTime30dMs = 0L,
            standbyBucket = 40,
            targetFormFactor = DeviceFormFactor.TV
        )
        val disabled = SlowdownImpactEngine.assess(
            packageName = "com.vendor.tvpromo",
            apkSizeBytes = 120L * 1024L * 1024L,
            splitCount = 3,
            isEnabled = false,
            isPersistent = true,
            isSystemApp = true,
            hasBootReceiver = true,
            intel = tvIntel,
            risk = highRisk,
            lastUsedTimeMs = 0L,
            foregroundTime30dMs = 0L,
            standbyBucket = 40,
            targetFormFactor = DeviceFormFactor.TV
        )
        assertTrue(enabled.compositeScore >= 60)
        assertTrue(enabled.grade == SlowdownGrade.HEAVY || enabled.grade == SlowdownGrade.CRITICAL_LAG)
        assertTrue(enabled.compositeScore > disabled.compositeScore)
        assertTrue(enabled.formFactorSafetyNote.contains("TV", ignoreCase = true) || enabled.highlights.isNotEmpty())
    }

    @Test
    fun deviceCapabilityProberDetectsOemAndRecommendsPrimaryMethod() {
        assertEquals(OemFamily.SAMSUNG, DeviceCapabilityProber.detectOem("samsung", "sm-s928b", false))
        assertEquals(OemFamily.XIAOMI, DeviceCapabilityProber.detectOem("xiaomi", "23127pn0cg", false))
        assertEquals(OemFamily.AMAZON_FIRE, DeviceCapabilityProber.detectOem("amazon", "kftrwi", false))
        assertEquals(OemFamily.GOOGLE_PIXEL, DeviceCapabilityProber.detectOem("google", "pixel 9", false))
        assertEquals(
            ExecutionMethod.ROOT,
            DeviceCapabilityProber.pickPrimaryMethod(
                hasRoot = true,
                hasShizuku = false,
                hasCanta = false,
                hasWifiIp = false,
                formFactor = DeviceFormFactor.PHONE
            )
        )
        assertEquals(
            ExecutionMethod.CANTA_HANDOFF,
            DeviceCapabilityProber.pickPrimaryMethod(
                hasRoot = false,
                hasShizuku = true,
                hasCanta = true,
                hasWifiIp = true,
                formFactor = DeviceFormFactor.PHONE
            )
        )
        assertEquals(
            ExecutionMethod.SHIZUKU,
            DeviceCapabilityProber.pickPrimaryMethod(
                hasRoot = false,
                hasShizuku = true,
                hasCanta = false,
                hasWifiIp = true,
                formFactor = DeviceFormFactor.PHONE
            )
        )
        assertEquals(
            ExecutionMethod.ADB,
            DeviceCapabilityProber.pickPrimaryMethod(
                hasRoot = false,
                hasShizuku = false,
                hasCanta = true,
                hasWifiIp = true,
                formFactor = DeviceFormFactor.PHONE
            )
        )
        assertEquals(
            ExecutionMethod.ADB,
            DeviceCapabilityProber.pickPrimaryMethod(
                hasRoot = false,
                hasShizuku = false,
                hasCanta = false,
                hasWifiIp = true,
                formFactor = DeviceFormFactor.PHONE
            )
        )
    }

    @Test
    fun formFactorBloatPacksCoverTvFireOsAndAutoGuards() {
        val tvMatch = FormFactorBloatPacks.lookup("com.google.android.tvrecommendations", DeviceFormFactor.TV)
        assertNotNull(tvMatch)
        assertEquals(PackageCategory.TV_LEANBACK, tvMatch?.category)

        val fireMatch = FormFactorBloatPacks.lookup("com.amazon.client.metrics", DeviceFormFactor.HANDHELD_FIREOS)
        assertNotNull(fireMatch)
        assertEquals(PackageCategory.FIRE_OS_BLOAT, fireMatch?.category)

        val autoGuard = FormFactorBloatPacks.lookup("com.google.android.projection.gearhead", DeviceFormFactor.AUTO)
        assertNotNull(autoGuard)
        assertEquals(SafetyTier.UNSAFE, autoGuard?.safetyTier)
    }

    @Test
    fun fallbackCascadeStepsDownOnFailureAndHasSymmetricRollback() {
        val sampleRisk = RiskTelemetryEngine.assessPackageRisk(
            packageName = "com.miui.analytics",
            requestedPermissions = emptyList(),
            componentNames = emptyList(),
            category = PackageCategory.TELEMETRY,
            isPersistent = false,
            isSystemApp = true,
            lastUsedTimeMs = null,
            foregroundTime30dMs = null
        )
        val pkg = DevicePackage(
            packageName = "com.miui.analytics",
            appName = "Analytics",
            versionName = "1.0",
            versionCode = 1L,
            apkSizeBytes = 10_000_000L,
            splitCount = 0,
            partition = PartitionType.PRODUCT,
            sourceDir = "/product/app/Analytics/Analytics.apk",
            isSystemApp = true,
            isUpdatedSystemApp = false,
            isEnabled = true,
            isStopped = false,
            isPersistent = false,
            isDebuggable = false,
            hasLauncherIntent = false,
            hasBootReceiver = false,
            targetSdk = 34,
            minSdk = 24,
            uid = 10100,
            firstInstallTime = 0L,
            lastUpdateTime = 0L,
            lastUsedTimeMs = null,
            foregroundTime30dMs = null,
            requestedPermissionsCount = 2,
            dangerousPermissionsCount = 0,
            intel = BloatIntel(SafetyTier.RECOMMENDED, PackageCategory.TELEMETRY, "Telemetry", "Safe", true),
            risk = sampleRisk
        )
        val cap = CapabilityReport(
            detectedFormFactor = DeviceFormFactor.PHONE,
            detectedOem = OemFamily.XIAOMI,
            hasRootBinary = false,
            hasShizukuInstalled = false,
            hasCantaInstalled = false,
            recommendedPrimaryMethod = ExecutionMethod.ADB
        )

        val initial = FallbackCascadeEngine.buildCascade(pkg, cap)
        assertEquals(9, initial.size)
        assertEquals(ExecutionMethod.ADB, FallbackCascadeEngine.nextRecommendedMethod(initial))

        val afterAdbFail = FallbackCascadeEngine.buildCascade(
            pkg = pkg,
            capabilities = cap,
            failedMethods = setOf(ExecutionMethod.ADB.name)
        )
        assertEquals(FallbackStepStatus.FAILED, afterAdbFail.first { it.method == ExecutionMethod.ADB }.status)
        assertEquals(ExecutionMethod.SOFT_FREEZE, FallbackCascadeEngine.nextRecommendedMethod(afterAdbFail))

        assertTrue(
            FallbackCascadeEngine.rollbackForMethod("com.miui.analytics", ExecutionMethod.SOFT_FREEZE, true)
                .contains("pm unsuspend")
        )
        assertTrue(
            FallbackCascadeEngine.rollbackForMethod("com.miui.analytics", ExecutionMethod.APPOPS_THROTTLE, true)
                .contains("appops reset")
        )
    }

    @Test
    fun systemlessModuleBuilderCreatesValidZipWithReplaceMarkers() {
        val sampleRisk = RiskTelemetryEngine.assessPackageRisk(
            packageName = "com.vendor.bloat",
            requestedPermissions = emptyList(),
            componentNames = emptyList(),
            category = PackageCategory.OEM_BLOAT,
            isPersistent = false,
            isSystemApp = true,
            lastUsedTimeMs = null,
            foregroundTime30dMs = null
        )
        val pkg = DevicePackage(
            packageName = "com.vendor.bloat",
            appName = "Vendor Bloat",
            versionName = "1.0",
            versionCode = 1L,
            apkSizeBytes = 2_000_000L,
            splitCount = 0,
            partition = PartitionType.PRODUCT,
            sourceDir = "/product/priv-app/VendorBloat/VendorBloat.apk",
            isSystemApp = true,
            isUpdatedSystemApp = false,
            isEnabled = true,
            isStopped = false,
            isPersistent = false,
            isDebuggable = false,
            hasLauncherIntent = false,
            hasBootReceiver = false,
            targetSdk = 34,
            minSdk = 24,
            uid = 10200,
            firstInstallTime = 0L,
            lastUpdateTime = 0L,
            lastUsedTimeMs = null,
            foregroundTime30dMs = null,
            requestedPermissionsCount = 0,
            dangerousPermissionsCount = 0,
            intel = BloatIntel(SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT, "Bloat", "Safe", true),
            risk = sampleRisk
        )

        val zipBytes = SystemlessModuleBuilder.buildModuleZipBytes(
            moduleName = "Test Debloat",
            packages = listOf(pkg)
        )
        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                entry = zis.nextEntry
            }
        }
        assertTrue(entries.containsKey("module.prop"))
        assertTrue(entries.containsKey("customize.sh"))
        assertTrue(entries["customize.sh"].orEmpty().contains("REPLACE="))
        assertTrue(entries["customize.sh"].orEmpty().contains("/product/priv-app/VendorBloat"))
        assertTrue(entries.keys.any { it.endsWith(".replace") })
    }

    @Test
    fun dnsBlocklistExporterFormatsAdGuardPiholeAndHosts() {
        val sampleRisk = RiskTelemetryEngine.assessPackageRisk(
            packageName = "com.example.adapp",
            requestedPermissions = emptyList(),
            componentNames = listOf("com.appsflyer.Receiver", "com.google.firebase.analytics.Analytics"),
            category = PackageCategory.SOCIAL_PRELOAD,
            isPersistent = false,
            isSystemApp = false,
            lastUsedTimeMs = null,
            foregroundTime30dMs = null
        )
        val pkg = DevicePackage(
            packageName = "com.example.adapp",
            appName = "AdApp",
            versionName = "1.0",
            versionCode = 1L,
            apkSizeBytes = 1000L,
            splitCount = 0,
            partition = PartitionType.DATA_USER,
            sourceDir = "/data/app/AdApp/base.apk",
            isSystemApp = false,
            isUpdatedSystemApp = false,
            isEnabled = true,
            isStopped = false,
            isPersistent = false,
            isDebuggable = false,
            hasLauncherIntent = true,
            hasBootReceiver = false,
            targetSdk = 34,
            minSdk = 24,
            uid = 10300,
            firstInstallTime = 0L,
            lastUpdateTime = 0L,
            lastUsedTimeMs = null,
            foregroundTime30dMs = null,
            requestedPermissionsCount = 0,
            dangerousPermissionsCount = 0,
            intel = BloatIntel(SafetyTier.RECOMMENDED, PackageCategory.SOCIAL_PRELOAD, "Preload", "Safe", true),
            risk = sampleRisk
        )

        val adguard = DnsBlocklistExporter.exportBlocklist(listOf(pkg), DnsExportFormat.ADGUARD_NEXTDNS, "Test")
        val pihole = DnsBlocklistExporter.exportBlocklist(listOf(pkg), DnsExportFormat.PIHOLE_DOMAINS, "Test")
        val hosts = DnsBlocklistExporter.exportBlocklist(listOf(pkg), DnsExportFormat.HOSTS_FILE, "Test")

        assertTrue(adguard.contains("||") && adguard.contains("^"))
        assertTrue(pihole.contains("appsflyer") || pihole.contains("firebase"))
        assertTrue(hosts.contains("0.0.0.0 "))
    }
}
