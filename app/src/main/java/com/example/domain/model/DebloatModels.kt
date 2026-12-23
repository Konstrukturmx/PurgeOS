// SPDX-License-Identifier: MIT
// Copyright (c) 2026 https://github.com/Konstrukturmx
package com.example.domain.model

enum class DeviceFormFactor(
    val displayName: String,
    val shortLabel: String,
    val guidanceHint: String
) {
    PHONE("Phone", "Phone", "Balanced mobile profile protecting telephony, SMS, and launcher."),
    TABLET("Tablet", "Tablet", "Large-screen profile with split-pane navigation & productivity guards."),
    FOLDABLE("Foldable", "Foldable", "Protects hinge/continuity services while trimming OEM companion bloat."),
    TV("Android TV / Google TV", "TV", "10-foot D-pad mode protecting Leanback Launcher & HDMI/input stacks."),
    WEAR("Wear OS", "Wear OS", "Watch companion profile protecting watchfaces, Bluetooth & health sync."),
    AUTO("Android Auto / Head Unit", "Auto", "Car projection profile protecting navigation, audio & vehicle services."),
    HANDHELD_FIREOS("Handheld / Fire OS", "Fire OS", "Aggressive gamer & Fire OS tablet profile for locked/ad-supported ROMs.")
}

enum class OemFamily(val displayName: String) {
    SAMSUNG("Samsung One UI"),
    XIAOMI("Xiaomi HyperOS / MIUI"),
    BBK_OPPO_ONEPLUS("OnePlus / Oppo / Realme"),
    VIVO("Vivo / iQOO"),
    GOOGLE_PIXEL("Google Pixel"),
    AMAZON_FIRE("Amazon Fire OS"),
    SONY("Sony Xperia / Bravia"),
    MOTOROLA("Motorola"),
    GENERIC_TV("Android TV / Box"),
    AOSP("Generic Android / AOSP")
}

data class CapabilityReport(
    val detectedFormFactor: DeviceFormFactor = DeviceFormFactor.PHONE,
    val detectedOem: OemFamily = OemFamily.AOSP,
    val hasRootBinary: Boolean = false,
    val hasShizukuInstalled: Boolean = false,
    val hasCantaInstalled: Boolean = false,
    val hasUsageAccess: Boolean = false,
    val hasWifiIp: Boolean = false,
    val wifiIp: String = "192.168.1.x",
    val recommendedPrimaryMethod: ExecutionMethod = ExecutionMethod.ADB,
    val notes: List<String> = emptyList()
)

enum class SafetyTier(
    val displayName: String,
    val shortBadge: String,
    val riskRank: Int,
    val guidance: String
) {
    RECOMMENDED(
        displayName = "Recommended",
        shortBadge = "SAFE",
        riskRank = 1,
        guidance = "Safe to remove or disable. Removing this package has no negative effect on core Android functionality."
    ),
    ADVANCED(
        displayName = "Advanced",
        shortBadge = "ADV",
        riskRank = 2,
        guidance = "Generally safe if you do not rely on this specific feature or companion service."
    ),
    EXPERT(
        displayName = "Expert",
        shortBadge = "EXPERT",
        riskRank = 3,
        guidance = "Removal may break dependent OEM features, syncing, or system workflows. Verify before disabling."
    ),
    UNSAFE(
        displayName = "Critical / Unsafe",
        shortBadge = "CRITICAL",
        riskRank = 4,
        guidance = "Core OS component. Removing or disabling this package can cause bootloops, crashes, or loss of device usability."
    ),
    UNLISTED(
        displayName = "Unlisted",
        shortBadge = "REVIEW",
        riskRank = 5,
        guidance = "Not in the curated catalog; assessed automatically from partition, flags, and permission signals."
    )
}

enum class RiskLevel(val label: String, val shortLabel: String) {
    LOW("Low Risk", "LOW"),
    MODERATE("Moderate", "MOD"),
    ELEVATED("Elevated", "ELEV"),
    HIGH("High Risk", "HIGH")
}

data class RiskAssessment(
    val score: Int,
    val level: RiskLevel,
    val wakeLockDetected: Boolean,
    val bootStartDetected: Boolean,
    val batteryExemptionDetected: Boolean,
    val backgroundLocationDetected: Boolean,
    val foregroundServiceDetected: Boolean,
    val detectedTrackers: List<String>,
    val signals: List<String>
)

enum class SlowdownGrade(val label: String, val shortBadge: String) {
    LIGHT("Light", "LIGHT"),
    MODERATE("Moderate", "MOD"),
    HEAVY("Heavy", "HEAVY"),
    CRITICAL_LAG("Severe Lag", "LAG")
}

data class SlowdownAssessment(
    val compositeScore: Int = 0,
    val grade: SlowdownGrade = SlowdownGrade.LIGHT,
    val backgroundScore: Int = 0,
    val powerRadioScore: Int = 0,
    val trackerScore: Int = 0,
    val footprintScore: Int = 0,
    val dormancyScore: Int = 0,
    val dependencyRiskScore: Int = 0,
    val standbyBucketLabel: String = "Unknown",
    val estimatedRamPressureMb: Int = 0,
    val formFactorSafetyNote: String = "",
    val highlights: List<String> = emptyList()
)

enum class PackageCategory(val displayName: String) {
    OEM_BLOAT("OEM Bloat"),
    CARRIER("Carrier"),
    TELEMETRY("Telemetry"),
    GOOGLE_SUITE("Google"),
    SOCIAL_PRELOAD("Preloads"),
    TV_LEANBACK("TV / Ads"),
    FIRE_OS_BLOAT("Fire OS"),
    WEAR_COMPANION("Wear OS"),
    AUTO_HEADUNIT("Auto"),
    AOSP_CORE("AOSP System"),
    MEDIA_UTILITY("Utilities"),
    USER_APP("User App"),
    MISC_SYSTEM("System Misc")
}

enum class PartitionType(val mountPath: String, val label: String) {
    SYSTEM("/system", "system"),
    SYSTEM_EXT("/system_ext", "system_ext"),
    PRODUCT("/product", "product"),
    VENDOR("/vendor", "vendor"),
    APEX("/apex", "apex"),
    DATA_USER("/data/app", "user"),
    OTHER("/other", "other")
}

data class BloatIntel(
    val safetyTier: SafetyTier,
    val category: PackageCategory,
    val summary: String,
    val impactNote: String,
    val isCurated: Boolean,
    val sourceTag: String = if (isCurated) "Built-in UAD" else "Heuristic",
    val dependencies: List<String> = emptyList(),
    val neededBy: List<String> = emptyList()
)

data class DevicePackage(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val versionCode: Long,
    val apkSizeBytes: Long,
    val splitCount: Int,
    val partition: PartitionType,
    val sourceDir: String,
    val isSystemApp: Boolean,
    val isUpdatedSystemApp: Boolean,
    val isEnabled: Boolean,
    val isStopped: Boolean,
    val isPersistent: Boolean,
    val isDebuggable: Boolean,
    val hasLauncherIntent: Boolean,
    val hasBootReceiver: Boolean,
    val targetSdk: Int,
    val minSdk: Int,
    val uid: Int,
    val firstInstallTime: Long,
    val lastUpdateTime: Long,
    val lastUsedTimeMs: Long?,
    val foregroundTime30dMs: Long?,
    val requestedPermissionsCount: Int,
    val dangerousPermissionsCount: Int,
    val intel: BloatIntel,
    val risk: RiskAssessment,
    val slowdown: SlowdownAssessment = SlowdownAssessment(),
    val standbyBucket: Int? = null,
    val serviceCount: Int = 0,
    val receiverCount: Int = 0,
    val exportedServiceCount: Int = 0,
    val backgroundServiceHints: List<String> = emptyList()
) {
    val canDirectUninstall: Boolean
        get() = !isSystemApp || isUpdatedSystemApp

    val isDormant: Boolean
        get() {
            val last = lastUsedTimeMs ?: return false
            val thirtyDaysAgo = System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000
            return last == 0L || last < thirtyDaysAgo
        }
}

enum class PermissionRisk {
    DANGEROUS,
    AUTOSTART,
    NORMAL
}

data class InspectedPermission(
    val name: String,
    val shortName: String,
    val risk: PermissionRisk,
    val isGranted: Boolean
)

data class PackageDeepInspection(
    val packageName: String,
    val permissions: List<InspectedPermission>,
    val activities: List<String>,
    val services: List<String>,
    val receivers: List<String>,
    val providers: List<String>,
    val signingSha256: String,
    val splitPaths: List<String>,
    val dataDir: String,
    val deepDetectedTrackers: List<String> = emptyList()
)

data class DeviceHardwareInfo(
    val manufacturer: String,
    val model: String,
    val androidVersion: String,
    val sdkInt: Int,
    val securityPatch: String,
    val buildId: String
)

data class DeviceTelemetrySummary(
    val hardware: DeviceHardwareInfo,
    val totalPackages: Int,
    val systemPackages: Int,
    val userPackages: Int,
    val disabledPackages: Int,
    val recommendedBloatCount: Int,
    val advancedBloatCount: Int,
    val telemetryPackageCount: Int,
    val highRiskCount: Int,
    val slowingAppsCount: Int = 0,
    val trackerPackageCount: Int,
    val dormantPackageCount: Int,
    val bootStartCount: Int,
    val reclaimableBytes: Long,
    val totalApkFootprintBytes: Long,
    val tierCounts: Map<SafetyTier, Int>,
    val partitionCounts: Map<PartitionType, Int>,
    val cleanlinessScore: Int,
    val avgSlowdownScore: Int = 0,
    val capabilityReport: CapabilityReport = CapabilityReport()
)

enum class PackageSortOption(val label: String) {
    SLOWDOWN_DESC("Slowdown Impact (Highest)"),
    BLOAT_PRIORITY("Bloat Priority"),
    RISK_DESC("Risk Score (Highest)"),
    SIZE_DESC("APK Size (Largest)"),
    NAME_ASC("Name (A–Z)"),
    UPDATED_DESC("Recently Updated"),
    PERMISSIONS_DESC("Most Permissions"),
    LEAST_USED("Dormant / Least Used")
}

enum class PackageOriginFilter(val label: String) {
    ALL("All"),
    SLOWING_APPS("Slowing Apps"),
    HIGH_RISK("High Risk"),
    OEM_PACK("OEM Pack"),
    FORM_FACTOR_PACK("Device Pack"),
    DEPENDENCY_SAFE("Dep-Safe"),
    ENABLED("Enabled"),
    DISABLED("Disabled"),
    SYSTEM("System"),
    USER("User"),
    BOOT_START("Boot-Start"),
    DORMANT("Dormant")
}

enum class ExecutionMethod(
    val label: String,
    val shortLabel: String,
    val description: String,
    val isContainment: Boolean = false,
    val ladderOrder: Int = 0
) {
    ROOT(
        label = "Root (su -c)",
        shortLabel = "Root",
        description = "Direct superuser shell script for Magisk, KernelSU, or APatch devices.",
        isContainment = false,
        ladderOrder = 1
    ),
    MAGISK_MODULE(
        label = "Systemless Module (.zip)",
        shortLabel = "Module",
        description = "Export a flashable Magisk / KernelSU / APatch REPLACE= module zip.",
        isContainment = false,
        ladderOrder = 2
    ),
    SHIZUKU(
        label = "Shizuku (rish)",
        shortLabel = "Shizuku",
        description = "Non-root privileged shell scripts compatible with Termux + Shizuku rish.",
        isContainment = false,
        ladderOrder = 3
    ),
    CANTA_HANDOFF(
        label = "Canta Handoff",
        shortLabel = "Canta",
        description = "Hand off package targets to the open-source Canta + Shizuku debloater.",
        isContainment = false,
        ladderOrder = 4
    ),
    ADB(
        label = "USB / Wireless ADB",
        shortLabel = "ADB",
        description = "Standard adb shell commands for PC, TV, Watch, Auto, or Wireless Debugging.",
        isContainment = false,
        ladderOrder = 5
    ),
    SOFT_FREEZE(
        label = "Soft-Freeze (pm suspend)",
        shortLabel = "Suspend",
        description = "Non-destructive freeze blocking launches, alarms & background jobs.",
        isContainment = true,
        ladderOrder = 6
    ),
    APPOPS_THROTTLE(
        label = "AppOps + Standby Throttle",
        shortLabel = "Throttle",
        description = "Blocks background wake-locks/execution and forces Restricted standby bucket.",
        isContainment = true,
        ladderOrder = 7
    ),
    DNS_SHIELD(
        label = "DNS / Firewall Shield",
        shortLabel = "DNS",
        description = "Blocks ad, analytics & telemetry domains via AdGuard, Pi-hole, NextDNS or RethinkDNS.",
        isContainment = true,
        ladderOrder = 8
    ),
    GUIDED(
        label = "On-Device Guided",
        shortLabel = "Guided",
        description = "Universal zero-PC queue using Android's standard Uninstall & App Info dialogs.",
        isContainment = true,
        ladderOrder = 9
    )
}

enum class AdbScriptMode(val label: String, val commandPrefix: String, val description: String) {
    UNINSTALL_USER_0(
        label = "Uninstall (User 0)",
        commandPrefix = "pm uninstall -k --user 0",
        description = "Removes package for user 0 without root. Reversible via install-existing."
    ),
    DISABLE_USER_0(
        label = "Disable (User 0)",
        commandPrefix = "pm disable-user --user 0",
        description = "Freezes package while keeping APK intact. Instantly reversible via pm enable."
    ),
    SUSPEND_USER_0(
        label = "Soft-Freeze (Suspend)",
        commandPrefix = "pm suspend --user 0",
        description = "Suspends app launches & alarms while keeping data intact. Safe on locked ROMs."
    ),
    APPOPS_THROTTLE(
        label = "Throttle Background",
        commandPrefix = "cmd appops set",
        description = "Denies background execution & wake-locks and sets Restricted standby bucket."
    ),
    STANDBY_RESTRICTED(
        label = "Standby Restricted",
        commandPrefix = "am set-standby-bucket",
        description = "Pins package to the lowest Android standby bucket (restricted) to curb drain."
    ),
    RESTORE_INSTALL(
        label = "Restore Uninstalled",
        commandPrefix = "cmd package install-existing",
        description = "Restores previously uninstalled system packages for user 0."
    ),
    RESTORE_ENABLE(
        label = "Re-enable Disabled",
        commandPrefix = "pm enable",
        description = "Re-enables previously frozen/disabled packages."
    ),
    UNSUSPEND_USER_0(
        label = "Unsuspend",
        commandPrefix = "pm unsuspend --user 0",
        description = "Lifts pm suspend soft-freeze immediately."
    ),
    APPOPS_RESET(
        label = "Reset AppOps",
        commandPrefix = "cmd appops reset",
        description = "Restores default background execution and standby bucket permissions."
    )
}

enum class AdbScriptFormat(val label: String, val extension: String, val mimeType: String) {
    RAW_COMMANDS("Raw Commands", "txt", "text/plain"),
    BASH_SH("macOS / Linux / Termux (.sh)", "sh", "text/x-shellscript"),
    WINDOWS_BAT("Windows (.bat)", "bat", "text/plain"),
    POWERSHELL_PS1("PowerShell (.ps1)", "ps1", "text/plain")
}

enum class DnsExportFormat(val label: String, val extension: String) {
    ADGUARD_NEXTDNS("AdGuard / NextDNS", "txt"),
    PIHOLE_DOMAINS("Pi-hole Exact", "txt"),
    HOSTS_FILE("hosts file", "hosts"),
    RETHINK_DOMAINS("Plain Domain List", "txt")
}

enum class FallbackStepStatus(val label: String) {
    RECOMMENDED("Recommended"),
    AVAILABLE("Ready"),
    BLOCKED("Blocked"),
    APPLIED("Applied"),
    FAILED("Failed"),
    SKIPPED("Skipped")
}

data class FallbackStep(
    val method: ExecutionMethod,
    val title: String,
    val subtitle: String,
    val commandPreview: String,
    val rollbackCommand: String,
    val status: FallbackStepStatus,
    val diagnosisHint: String,
    val isContainment: Boolean
)

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Obsidian Dark"),
    LIGHT("Surgical Light")
}

data class UserPreferences(
    val safetyLockEnabled: Boolean = true,
    val expertModeEnabled: Boolean = false,
    val defaultExecutionMethod: ExecutionMethod = ExecutionMethod.ADB,
    val defaultAdbMode: AdbScriptMode = AdbScriptMode.UNINSTALL_USER_0,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val lastUadSyncTimeMs: Long = 0L,
    val uadRuleCount: Int = 0,
    val targetFormFactorOverride: DeviceFormFactor? = null,
    val ignoredAdvisorPackages: Set<String> = emptySet(),
    val autoSnapshotBeforeWorkflow: Boolean = true
)

data class GuidedQueueItem(
    val pkg: DevicePackage,
    val completed: Boolean = false,
    val skipped: Boolean = false,
    val actionNote: String = ""
)

data class SnapshotPackageEntry(
    val packageName: String,
    val appName: String,
    val isEnabled: Boolean,
    val isSystemApp: Boolean,
    val apkSizeBytes: Long
)

data class SnapshotDiffItem(
    val packageName: String,
    val appName: String,
    val isSystemApp: Boolean,
    val apkSizeBytes: Long,
    val detailNote: String
)

data class SnapshotDiffResult(
    val baseLabel: String,
    val targetLabel: String,
    val packageDelta: Int,
    val bytesDelta: Long,
    val cleanlinessDelta: Int,
    val removed: List<SnapshotDiffItem>,
    val disabled: List<SnapshotDiffItem>,
    val reEnabled: List<SnapshotDiffItem>,
    val added: List<SnapshotDiffItem>
)

data class StateBackupPackage(
    val packageName: String,
    val appName: String,
    val isSystemApp: Boolean
)

data class StateBackupBundle(
    val deviceModel: String,
    val androidVersion: String,
    val exportedAt: Long,
    val disabledPackages: List<StateBackupPackage>
)

data class StateRestoreItem(
    val packageName: String,
    val appName: String,
    val isSystemApp: Boolean,
    val status: RestoreItemStatus
)

enum class RestoreItemStatus(val label: String) {
    NEEDS_DISABLE("Currently Enabled"),
    ALREADY_DISABLED("Already Disabled"),
    NOT_INSTALLED("Not Installed")
}

data class StateRestorePlan(
    val sourceDevice: String,
    val sourceAndroid: String,
    val exportedAt: Long,
    val items: List<StateRestoreItem>
) {
    val needsDisableCount: Int get() = items.count { it.status == RestoreItemStatus.NEEDS_DISABLE }
    val alreadyDisabledCount: Int get() = items.count { it.status == RestoreItemStatus.ALREADY_DISABLED }
    val missingCount: Int get() = items.count { it.status == RestoreItemStatus.NOT_INSTALLED }
}
