// SPDX-License-Identifier: MIT
// Copyright (c) 2026 https://github.com/Konstrukturmx
package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.catalog.UadCatalogSyncer
import com.example.data.local.DebloatActionEntity
import com.example.data.local.DebloatPresetEntity
import com.example.data.local.DeviceSnapshotEntity
import com.example.data.local.MethodAttemptEntity
import com.example.data.local.PurgeDatabase
import com.example.data.local.UadCatalogEntryEntity
import com.example.data.scanner.DeviceCapabilityProber
import com.example.data.scanner.RiskTelemetryEngine
import com.example.data.scanner.SlowdownImpactEngine
import com.example.data.script.AdbScriptGenerator
import com.example.data.script.DnsBlocklistExporter
import com.example.data.script.SystemlessModuleBuilder
import com.example.domain.model.AdbScriptFormat
import com.example.domain.model.AdbScriptMode
import com.example.domain.model.BloatIntel
import com.example.domain.model.DeviceFormFactor
import com.example.domain.model.DevicePackage
import com.example.domain.model.DnsExportFormat
import com.example.domain.model.ExecutionMethod
import com.example.domain.model.OemFamily
import com.example.domain.model.PackageCategory
import com.example.domain.model.PartitionType
import com.example.domain.model.RestoreItemStatus
import com.example.domain.model.SafetyTier
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PurgeDatabaseAndEdgeTest {

    private lateinit var context: Context
    private lateinit var db: PurgeDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, PurgeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun makeSamplePackage(
        pkg: String,
        appName: String = pkg.substringAfterLast('.'),
        enabled: Boolean = true,
        isSystem: Boolean = true,
        partition: PartitionType = PartitionType.PRODUCT,
        sourceDir: String = "/product/app/Sample/Sample.apk",
        category: PackageCategory = PackageCategory.TELEMETRY,
        tier: SafetyTier = SafetyTier.RECOMMENDED,
        trackers: List<String> = emptyList()
    ): DevicePackage {
        val risk = RiskTelemetryEngine.assessPackageRisk(
            packageName = pkg,
            requestedPermissions = listOf("android.permission.WAKE_LOCK"),
            componentNames = trackers,
            category = category,
            isPersistent = false,
            isSystemApp = isSystem,
            lastUsedTimeMs = 0L,
            foregroundTime30dMs = 0L
        )
        return DevicePackage(
            packageName = pkg,
            appName = appName,
            versionName = "1.0",
            versionCode = 1L,
            apkSizeBytes = 12_000_000L,
            splitCount = 1,
            partition = partition,
            sourceDir = sourceDir,
            isSystemApp = isSystem,
            isUpdatedSystemApp = false,
            isEnabled = enabled,
            isStopped = false,
            isPersistent = false,
            isDebuggable = false,
            hasLauncherIntent = !isSystem,
            hasBootReceiver = true,
            targetSdk = 35,
            minSdk = 26,
            uid = 10123,
            firstInstallTime = 100L,
            lastUpdateTime = 200L,
            lastUsedTimeMs = 0L,
            foregroundTime30dMs = 0L,
            requestedPermissionsCount = 1,
            dangerousPermissionsCount = 0,
            intel = BloatIntel(tier, category, "Summary", "Impact", true),
            risk = risk
        )
    }

    // --- Regression tests for SOFT_FREEZE / APPOPS_THROTTLE undo bug ---

    @Test
    fun softFreezeAndAppOpsUndoScriptsInvertProperlyEvenWhenBaseModeIsUninstall() {
        val pkgs = listOf("com.vendor.telemetry")

        val freezeEffective = AdbScriptGenerator.effectiveModeFor(
            AdbScriptMode.UNINSTALL_USER_0,
            ExecutionMethod.SOFT_FREEZE
        )
        assertEquals(AdbScriptMode.SUSPEND_USER_0, freezeEffective)
        val freezeUndoMode = AdbScriptGenerator.inverseModeFor(freezeEffective)
        assertEquals(AdbScriptMode.UNSUSPEND_USER_0, freezeUndoMode)
        val freezeUndoScript = AdbScriptGenerator.generateScript(
            pkgs,
            freezeUndoMode,
            AdbScriptFormat.RAW_COMMANDS,
            "Undo Freeze",
            ExecutionMethod.SOFT_FREEZE
        )
        assertTrue("Expected pm unsuspend in undo script:\n$freezeUndoScript", freezeUndoScript.contains("pm unsuspend --user 0 com.vendor.telemetry"))
        assertFalse(freezeUndoScript.contains("pm suspend --user 0"))

        val appOpsEffective = AdbScriptGenerator.effectiveModeFor(
            AdbScriptMode.UNINSTALL_USER_0,
            ExecutionMethod.APPOPS_THROTTLE
        )
        assertEquals(AdbScriptMode.APPOPS_THROTTLE, appOpsEffective)
        val appOpsUndoMode = AdbScriptGenerator.inverseModeFor(appOpsEffective)
        assertEquals(AdbScriptMode.APPOPS_RESET, appOpsUndoMode)
        val appOpsUndoScript = AdbScriptGenerator.generateScript(
            pkgs,
            appOpsUndoMode,
            AdbScriptFormat.RAW_COMMANDS,
            "Undo AppOps",
            ExecutionMethod.APPOPS_THROTTLE
        )
        assertTrue("Expected cmd appops reset in undo script:\n$appOpsUndoScript", appOpsUndoScript.contains("cmd appops reset com.vendor.telemetry"))
        assertFalse(appOpsUndoScript.contains("RUN_ANY_IN_BACKGROUND ignore"))
    }

    @Test
    fun shellInputSanitizationRejectsInjectionCharacters() {
        val badPkg = "com.evil; rm -rf /"
        assertEquals("", AdbScriptGenerator.sanitizePackageName(badPkg))
        assertEquals("# Invalid package identifier", AdbScriptGenerator.singlePackageCommand(badPkg, AdbScriptMode.DISABLE_USER_0))

        val pairCmd = AdbScriptGenerator.wirelessPairCommand("192.168.1.1;whoami", "37123abc", "12-34-56")
        assertEquals("adb pair 192.168.x.x:37123 123456", pairCmd)

        val connectCmd = AdbScriptGenerator.wirelessConnectCommand("10.0.0.5", "5555 && id")
        assertEquals("adb connect 10.0.0.5:5555", connectCmd)
    }

    @Test
    fun markdownAuditReportEscapesPipesBackticksAndNewlines() {
        val md = AdbScriptGenerator.exportAuditReportMarkdown(
            actions = listOf(
                DebloatActionEntity(
                    id = 1L,
                    packageName = "com.test.app",
                    appName = "App | One\nLine `Two`",
                    actionType = "SOFT_FREEZE_SCRIPT",
                    safetyTier = "RECOMMENDED",
                    apkSizeBytes = 100L,
                    adbRollbackCommand = "adb shell pm unsuspend --user 0 com.test.app",
                    notes = "Note | test",
                    timestamp = 1_700_000_000_000L
                )
            ),
            deviceLabel = "Test | Device"
        )
        assertTrue(md.contains("Test \\| Device"))
        assertTrue(md.contains("App \\| One Line 'Two'"))
        assertFalse(md.contains("App | One\nLine"))
    }

    @Test
    fun uadSyncerHandlesMalformedJsonAndFiltersInvalidPackageNames() {
        assertTrue(UadCatalogSyncer.parseUadListsJson("{not valid json").isEmpty())
        assertTrue(UadCatalogSyncer.parseUadListsJson("[]").isEmpty())

        val raw = """
            {
              "com.valid.pkg": {
                "list": "Misc",
                "removal": "Recommended",
                "description": "Valid entry",
                "dependencies": ["com.a", "com.a", "com.b,c"],
                "neededBy": []
              },
              "bad pkg; DROP TABLE": {
                "list": "Misc",
                "removal": "Unsafe"
              }
            }
        """.trimIndent()
        val parsed = UadCatalogSyncer.parseUadListsJson(raw)
        assertEquals(1, parsed.size)
        assertEquals("com.valid.pkg", parsed.first().packageName)
        assertEquals(listOf("com.a", "com.b c"), parsed.first().dependencies())
    }

    @Test
    fun profileAndStateBackupRoundTripAndRestorePlanClassifiesItems() {
        val exportedProfile = AdbScriptGenerator.exportProfileJson(
            name = "Pixel Clean",
            description = "Safe list",
            packages = listOf("com.a.one", "com.a.one", "bad;cmd", "com.b.two")
        )
        val parsedProfile = AdbScriptGenerator.parseProfileJson(exportedProfile)
        assertNotNull(parsedProfile)
        assertEquals("Pixel Clean", parsedProfile!!.first)
        assertEquals(listOf("com.a.one", "com.b.two"), parsedProfile.third)

        assertNull(AdbScriptGenerator.parseProfileJson("{invalid"))
        val arrayImport = AdbScriptGenerator.parseProfileJson("""["com.x.one", "com.x.two"]""")
        assertEquals(listOf("com.x.one", "com.x.two"), arrayImport?.third)

        val pkgs = listOf(
            makeSamplePackage("com.pkg.disabled", enabled = false),
            makeSamplePackage("com.pkg.missing", enabled = false),
            makeSamplePackage("com.pkg.active", enabled = true)
        )
        val backupJson = AdbScriptGenerator.exportStateBackupJson(pkgs)
        val bundle = AdbScriptGenerator.parseStateBackupJson(backupJson)
        assertNotNull(bundle)
        assertEquals(2, bundle!!.disabledPackages.size)

        val liveNow = listOf(
            makeSamplePackage("com.pkg.disabled", enabled = true),
            makeSamplePackage("com.pkg.active", enabled = false)
        )
        val plan = AdbScriptGenerator.buildStateRestorePlan(bundle, liveNow)
        assertEquals(1, plan.needsDisableCount)
        assertEquals(0, plan.alreadyDisabledCount)
        assertEquals(1, plan.missingCount)
        assertEquals(RestoreItemStatus.NEEDS_DISABLE, plan.items.first { it.packageName == "com.pkg.disabled" }.status)
        assertEquals(RestoreItemStatus.NOT_INSTALLED, plan.items.first { it.packageName == "com.pkg.missing" }.status)
    }

    @Test
    fun slowdownAxisScoresStayWithinUiBoundsAndRestrictedBucketReducesScore() {
        val risk = RiskTelemetryEngine.assessPackageRisk(
            packageName = "com.hog.app",
            requestedPermissions = listOf(
                "android.permission.WAKE_LOCK",
                "android.permission.RECEIVE_BOOT_COMPLETED",
                "android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS",
                "android.permission.ACCESS_BACKGROUND_LOCATION",
                "android.permission.FOREGROUND_SERVICE"
            ),
            componentNames = listOf("com.appsflyer.A", "com.facebook.ads.B", "com.google.firebase.analytics.C", "com.adjust.sdk.D"),
            category = PackageCategory.TELEMETRY,
            isPersistent = true,
            isSystemApp = true,
            lastUsedTimeMs = 0L,
            foregroundTime30dMs = 0L
        )
        val intel = BloatIntel(SafetyTier.RECOMMENDED, PackageCategory.TELEMETRY, "Hog", "Safe", true)

        val activeScore = SlowdownImpactEngine.assess(
            packageName = "com.hog.app",
            apkSizeBytes = 400L * 1024 * 1024,
            splitCount = 6,
            isEnabled = true,
            isPersistent = true,
            isSystemApp = true,
            hasBootReceiver = true,
            intel = intel,
            risk = risk,
            lastUsedTimeMs = 0L,
            foregroundTime30dMs = 0L,
            standbyBucket = SlowdownImpactEngine.BUCKET_ACTIVE,
            targetFormFactor = DeviceFormFactor.PHONE
        )
        val restrictedScore = SlowdownImpactEngine.assess(
            packageName = "com.hog.app",
            apkSizeBytes = 400L * 1024 * 1024,
            splitCount = 6,
            isEnabled = true,
            isPersistent = true,
            isSystemApp = true,
            hasBootReceiver = true,
            intel = intel,
            risk = risk,
            lastUsedTimeMs = 0L,
            foregroundTime30dMs = 0L,
            standbyBucket = SlowdownImpactEngine.BUCKET_RESTRICTED,
            targetFormFactor = DeviceFormFactor.PHONE
        )

        assertTrue(activeScore.backgroundScore in 0..25)
        assertTrue(activeScore.powerRadioScore in 0..20)
        assertTrue(activeScore.trackerScore in 0..20)
        assertTrue(activeScore.footprintScore in 0..15)
        assertTrue(activeScore.dormancyScore in 0..20)
        assertTrue(activeScore.compositeScore in 0..100)
        assertTrue(activeScore.dormancyScore > restrictedScore.dormancyScore)
        assertEquals("Restricted", SlowdownImpactEngine.formatStandbyBucket(SlowdownImpactEngine.BUCKET_RESTRICTED))
        assertEquals("Unknown", SlowdownImpactEngine.formatStandbyBucket(null))
    }

    @Test
    fun deviceCapabilityProberCoversAdditionalOemsAndAllFormFactors() {
        assertEquals(OemFamily.BBK_OPPO_ONEPLUS, DeviceCapabilityProber.detectOem("oneplus", "cph2581", false))
        assertEquals(OemFamily.BBK_OPPO_ONEPLUS, DeviceCapabilityProber.detectOem("realme", "rmx3851", false))
        assertEquals(OemFamily.VIVO, DeviceCapabilityProber.detectOem("vivo", "v2324", false))
        assertEquals(OemFamily.SONY, DeviceCapabilityProber.detectOem("sony", "xq-dq54", false))
        assertEquals(OemFamily.MOTOROLA, DeviceCapabilityProber.detectOem("motorola", "edge 50", false))
        assertEquals(OemFamily.GENERIC_TV, DeviceCapabilityProber.detectOem("tcl", "smart tv", true))
        assertEquals(OemFamily.AOSP, DeviceCapabilityProber.detectOem("fairphone", "fp5", false))
        assertEquals(OemFamily.AMAZON_FIRE, DeviceCapabilityProber.detectOem("generic", "aftmm", true))

        assertEquals(DeviceFormFactor.TV, DeviceCapabilityProber.detectFormFactor(true, false, false, false, 960, OemFamily.GENERIC_TV))
        assertEquals(DeviceFormFactor.WEAR, DeviceCapabilityProber.detectFormFactor(false, true, false, false, 200, OemFamily.GOOGLE_PIXEL))
        assertEquals(DeviceFormFactor.AUTO, DeviceCapabilityProber.detectFormFactor(false, false, true, false, 800, OemFamily.AOSP))
        assertEquals(DeviceFormFactor.HANDHELD_FIREOS, DeviceCapabilityProber.detectFormFactor(false, false, false, false, 600, OemFamily.AMAZON_FIRE))
        assertEquals(DeviceFormFactor.FOLDABLE, DeviceCapabilityProber.detectFormFactor(false, false, false, true, 720, OemFamily.SAMSUNG))
        assertEquals(DeviceFormFactor.TABLET, DeviceCapabilityProber.detectFormFactor(false, false, false, false, 800, OemFamily.SAMSUNG))
        assertEquals(DeviceFormFactor.PHONE, DeviceCapabilityProber.detectFormFactor(false, false, false, false, 411, OemFamily.GOOGLE_PIXEL))
    }

    @Test
    fun dnsExporterCoversRethinkAndBaselineFallback() {
        val plain = makeSamplePackage("com.plain.userapp", isSystem = false, trackers = emptyList())
        val rethink = DnsBlocklistExporter.exportBlocklist(listOf(plain), DnsExportFormat.RETHINK_DOMAINS, "Baseline")
        assertTrue(rethink.lines().any { !it.startsWith("#") && it.isNotBlank() })
    }

    @Test
    fun systemlessModuleBuilderHandlesUserAppOnlyGracefully() {
        val userPkg = makeSamplePackage(
            pkg = "com.example.user",
            isSystem = false,
            partition = PartitionType.DATA_USER,
            sourceDir = "/data/app/User/base.apk"
        )
        val zipBytes = SystemlessModuleBuilder.buildModuleZipBytes(
            moduleName = "UserOnly",
            packages = listOf(userPkg),
            fallbackPackageNames = listOf(userPkg.packageName)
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
        assertTrue(entries.containsKey("META-INF/com/google/android/updater-script"))
        assertTrue(entries.containsKey("README-ROLLBACK.txt"))
        assertTrue(entries["README-ROLLBACK.txt"].orEmpty().contains("com.example.user"))
    }

    // --- Room DAO CRUD & Transaction tests ---

    @Test
    fun roomDaoCrudAndTransactionsWorkCorrectly() = runTest {
        val dao = db.debloatDao()

        dao.insertAction(
            DebloatActionEntity(
                packageName = "com.a.bloat",
                appName = "Bloat",
                actionType = "SOFT_FREEZE_SCRIPT",
                safetyTier = "RECOMMENDED",
                apkSizeBytes = 5000L,
                adbRollbackCommand = "adb shell pm unsuspend --user 0 com.a.bloat",
                notes = "Test freeze"
            )
        )
        val actions = dao.observeActions().first()
        assertEquals(1, actions.size)
        dao.deleteAction(actions.first().id)
        assertTrue(dao.observeActions().first().isEmpty())

        val presetId = dao.insertPreset(
            DebloatPresetEntity(
                name = "Gamer",
                description = "Fast",
                packageNamesCsv = "com.a,com.b"
            )
        )
        assertEquals(listOf("com.a", "com.b"), dao.observePresets().first().first().packageList())
        dao.deletePreset(presetId)
        assertTrue(dao.observePresets().first().isEmpty())

        val snapId = dao.insertSnapshot(
            DeviceSnapshotEntity(
                label = "Baseline",
                totalPackages = 100,
                systemPackages = 70,
                disabledPackages = 5,
                recommendedBloatCount = 8,
                totalApkBytes = 1_000_000L,
                cleanlinessScore = 76,
                manifestJson = "[]"
            )
        )
        assertEquals("Baseline", dao.getSnapshotById(snapId)?.label)
        dao.deleteSnapshot(snapId)
        assertNull(dao.getSnapshotById(snapId))

        dao.replaceUadEntries(
            listOf(
                UadCatalogEntryEntity("com.one", "Misc", "Recommended", "One", "", "", "Test"),
                UadCatalogEntryEntity("com.two", "Oem", "Advanced", "Two", "com.one", "", "Test")
            )
        )
        assertEquals(2, dao.countUadEntries())
        dao.replaceUadEntries(
            listOf(UadCatalogEntryEntity("com.three", "Google", "Expert", "Three", "", "", "Test"))
        )
        assertEquals(1, dao.countUadEntries())
        assertEquals("com.three", dao.getAllUadEntries().first().packageName)

        dao.insertMethodAttempt(MethodAttemptEntity(packageName = "com.one", method = "ADB", outcome = "FAILED", errorNote = "SecurityException"))
        dao.insertMethodAttempt(MethodAttemptEntity(packageName = "com.one", method = "SOFT_FREEZE", outcome = "APPLIED", errorNote = ""))
        assertEquals(2, dao.observeMethodAttempts().first().size)
        dao.clearAttemptsForPackage("com.one")
        assertTrue(dao.observeMethodAttempts().first().isEmpty())
    }

    // --- Direct SQL Migration Verification (v1 -> v2 -> v3) ---

    @Test
    fun roomMigrations1To2To3PreserveDataAndCreateNewTables() {
        val dbName = "migration_test.db"
        context.deleteDatabase(dbName)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS device_snapshots (
                                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                label TEXT NOT NULL,
                                totalPackages INTEGER NOT NULL,
                                systemPackages INTEGER NOT NULL,
                                disabledPackages INTEGER NOT NULL,
                                recommendedBloatCount INTEGER NOT NULL,
                                totalApkBytes INTEGER NOT NULL,
                                cleanlinessScore INTEGER NOT NULL,
                                timestamp INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            "INSERT INTO device_snapshots (label, totalPackages, systemPackages, disabledPackages, recommendedBloatCount, totalApkBytes, cleanlinessScore, timestamp) VALUES ('V1Snap', 50, 30, 2, 4, 999, 80, 12345)"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val sqlite = helper.writableDatabase
        PurgeDatabase.MIGRATION_1_2.migrate(sqlite)
        PurgeDatabase.MIGRATION_2_3.migrate(sqlite)

        sqlite.query("SELECT label, manifestJson FROM device_snapshots").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("V1Snap", cursor.getString(0))
            assertEquals("", cursor.getString(1))
        }
        sqlite.execSQL(
            "INSERT INTO uad_catalog_entries VALUES ('com.pkg', 'Misc', 'Recommended', 'Desc', '', '', 'Live')"
        )
        sqlite.query("SELECT COUNT(*) FROM uad_catalog_entries").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
        }
        sqlite.execSQL(
            "INSERT INTO method_attempt_logs (packageName, method, outcome, errorNote, timestamp) VALUES ('com.pkg', 'ADB', 'FAILED', 'denied', 12345)"
        )
        sqlite.query("SELECT COUNT(*) FROM method_attempt_logs").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
        }
        sqlite.close()
        context.deleteDatabase(dbName)
    }
}
