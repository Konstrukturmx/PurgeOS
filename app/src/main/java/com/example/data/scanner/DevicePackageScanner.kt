// SPDX-License-Identifier: MIT
// Copyright (c) 2026 https://github.com/Konstrukturmx
package com.example.data.scanner

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Process
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.data.catalog.BloatCatalog
import com.example.data.local.UadCatalogEntryEntity
import com.example.domain.model.CapabilityReport
import com.example.domain.model.DeviceFormFactor
import com.example.domain.model.DeviceHardwareInfo
import com.example.domain.model.DevicePackage
import com.example.domain.model.DeviceTelemetrySummary
import com.example.domain.model.InspectedPermission
import com.example.domain.model.PackageCategory
import com.example.domain.model.PackageDeepInspection
import com.example.domain.model.PartitionType
import com.example.domain.model.PermissionRisk
import com.example.domain.model.RiskLevel
import com.example.domain.model.SafetyTier
import com.example.domain.model.SlowdownGrade
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.Locale

class DevicePackageScanner(private val context: Context) {

    private val pm: PackageManager = context.packageManager
    private val iconCache = LruCache<String, ImageBitmap>(180)
    @Volatile
    private var lastCapabilities: CapabilityReport? = null

    private val dangerousPermissionKeywords = setOf(
        "ACCESS_FINE_LOCATION",
        "ACCESS_COARSE_LOCATION",
        "ACCESS_BACKGROUND_LOCATION",
        "CAMERA",
        "RECORD_AUDIO",
        "READ_CONTACTS",
        "WRITE_CONTACTS",
        "READ_CALL_LOG",
        "WRITE_CALL_LOG",
        "READ_SMS",
        "SEND_SMS",
        "RECEIVE_SMS",
        "READ_PHONE_STATE",
        "CALL_PHONE",
        "READ_EXTERNAL_STORAGE",
        "WRITE_EXTERNAL_STORAGE",
        "READ_MEDIA_IMAGES",
        "READ_MEDIA_VIDEO",
        "READ_CALENDAR",
        "BODY_SENSORS",
        "ACTIVITY_RECOGNITION",
        "SYSTEM_ALERT_WINDOW",
        "PACKAGE_USAGE_STATS",
        "POST_NOTIFICATIONS"
    )

    fun hasUsageStatsPermission(): Boolean {
        return try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                @Suppress("DEPRECATION")
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            }
            mode == AppOpsManager.MODE_ALLOWED
        } catch (_: Exception) {
            false
        }
    }

    fun probeCapabilities(): CapabilityReport =
        DeviceCapabilityProber.probe(context, hasUsageStatsPermission()).also { lastCapabilities = it }

    fun probeHealthSnapshot(): com.example.domain.model.DeviceHealthSnapshot =
        DeviceHealthProber.probe(context)

    suspend fun scanInstalledPackages(
        syncedUadOverrides: Map<String, UadCatalogEntryEntity> = emptyMap(),
        targetFormFactor: DeviceFormFactor? = null
    ): List<DevicePackage> = withContext(Dispatchers.IO) {
        val capabilities = probeCapabilities()
        val effectiveFormFactor = targetFormFactor ?: capabilities.detectedFormFactor
        val launcherPackages = queryLauncherPackages()
        val usageMap = queryUsageStats30Days()
        val standbyMap = queryStandbyBuckets()

        val flags = PackageManager.GET_PERMISSIONS or
            PackageManager.MATCH_DISABLED_COMPONENTS or
            PackageManager.GET_SERVICES or
            PackageManager.GET_RECEIVERS
        val rawPackages: List<PackageInfo> = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledPackages(flags)
            }
        } catch (_: Exception) {
            // Fallback without services/receivers on heavily restricted ROMs
            val minFlags = PackageManager.GET_PERMISSIONS or PackageManager.MATCH_DISABLED_COMPONENTS
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(minFlags.toLong()))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getInstalledPackages(minFlags)
                }
            } catch (_: Exception) {
                emptyList()
            }
        }

        val selfPackage = context.packageName

        rawPackages.mapNotNull { pkgInfo ->
            val appInfo = pkgInfo.applicationInfo ?: return@mapNotNull null
            if (pkgInfo.packageName == selfPackage) return@mapNotNull null

            val appName = try {
                pm.getApplicationLabel(appInfo).toString().ifBlank { pkgInfo.packageName }
            } catch (_: Exception) {
                pkgInfo.packageName
            }

            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isUpdatedSystem = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            val isStopped = (appInfo.flags and ApplicationInfo.FLAG_STOPPED) != 0
            val isPersistent = (appInfo.flags and ApplicationInfo.FLAG_PERSISTENT) != 0
            val isDebuggable = (appInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
            val isEnabled = appInfo.enabled

            val sourceDir = appInfo.sourceDir ?: ""
            val partition = resolvePartition(sourceDir, isSystem)
            val splitDirs = appInfo.splitSourceDirs?.toList().orEmpty()
            val apkSize = calculateApkFootprint(sourceDir, splitDirs)

            val requestedPerms = pkgInfo.requestedPermissions?.toList().orEmpty()
            val hasBootReceiver = requestedPerms.any { it.endsWith("RECEIVE_BOOT_COMPLETED") }
            val dangerousCount = requestedPerms.count { perm ->
                val short = perm.substringAfterLast('.')
                short in dangerousPermissionKeywords
            }

            val serviceInfos = pkgInfo.services.orEmpty()
            val receiverInfos = pkgInfo.receivers.orEmpty()
            val serviceNames = serviceInfos.map { it.name }
            val exportedServices = serviceInfos.count { it.exported }
            val serviceHints = SmartHealthAdvisorEngine.extractBackgroundServiceHints(
                pkgInfo.packageName,
                serviceNames
            )
            val componentNames = buildList {
                addAll(serviceNames)
                receiverInfos.forEach { add(it.name) }
            }

            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.versionCode.toLong()
            }

            val minSdk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                appInfo.minSdkVersion
            } else {
                24
            }

            val intel = BloatCatalog.classifyPackage(
                packageName = pkgInfo.packageName,
                isSystemApp = isSystem,
                isPersistent = isPersistent,
                partition = partition,
                hasBootReceiver = hasBootReceiver,
                syncedOverrides = syncedUadOverrides,
                targetFormFactor = effectiveFormFactor
            )

            val usage = usageMap[pkgInfo.packageName]
            val risk = RiskTelemetryEngine.assessPackageRisk(
                packageName = pkgInfo.packageName,
                requestedPermissions = requestedPerms,
                componentNames = componentNames,
                category = intel.category,
                isPersistent = isPersistent,
                isSystemApp = isSystem,
                lastUsedTimeMs = usage?.first,
                foregroundTime30dMs = usage?.second
            )
            val standbyBucket = standbyMap[pkgInfo.packageName]
            val slowdown = SlowdownImpactEngine.assess(
                packageName = pkgInfo.packageName,
                apkSizeBytes = apkSize,
                splitCount = splitDirs.size,
                isEnabled = isEnabled,
                isPersistent = isPersistent,
                isSystemApp = isSystem,
                hasBootReceiver = hasBootReceiver,
                intel = intel,
                risk = risk,
                lastUsedTimeMs = usage?.first,
                foregroundTime30dMs = usage?.second,
                standbyBucket = standbyBucket,
                targetFormFactor = effectiveFormFactor
            )

            DevicePackage(
                packageName = pkgInfo.packageName,
                appName = appName,
                versionName = pkgInfo.versionName ?: "—",
                versionCode = versionCode,
                apkSizeBytes = apkSize,
                splitCount = splitDirs.size,
                partition = partition,
                sourceDir = sourceDir,
                isSystemApp = isSystem,
                isUpdatedSystemApp = isUpdatedSystem,
                isEnabled = isEnabled,
                isStopped = isStopped,
                isPersistent = isPersistent,
                isDebuggable = isDebuggable,
                hasLauncherIntent = pkgInfo.packageName in launcherPackages,
                hasBootReceiver = hasBootReceiver,
                targetSdk = appInfo.targetSdkVersion,
                minSdk = minSdk,
                uid = appInfo.uid,
                firstInstallTime = pkgInfo.firstInstallTime,
                lastUpdateTime = pkgInfo.lastUpdateTime,
                lastUsedTimeMs = usage?.first,
                foregroundTime30dMs = usage?.second,
                requestedPermissionsCount = requestedPerms.size,
                dangerousPermissionsCount = dangerousCount,
                intel = intel,
                risk = risk,
                slowdown = slowdown,
                standbyBucket = standbyBucket,
                serviceCount = serviceInfos.size,
                receiverCount = receiverInfos.size,
                exportedServiceCount = exportedServices,
                backgroundServiceHints = serviceHints
            )
        }.sortedWith(
            compareByDescending<DevicePackage> { it.isEnabled && it.intel.safetyTier != SafetyTier.UNSAFE }
                .thenByDescending { it.slowdown.compositeScore }
                .thenBy { it.intel.safetyTier.riskRank }
                .thenByDescending { it.apkSizeBytes }
                .thenBy { it.appName.lowercase(Locale.getDefault()) }
        )
    }

    suspend fun inspectPackageDeep(packageName: String): PackageDeepInspection? = withContext(Dispatchers.IO) {
        try {
            val baseFlags = PackageManager.GET_PERMISSIONS or
                PackageManager.GET_ACTIVITIES or
                PackageManager.GET_SERVICES or
                PackageManager.GET_RECEIVERS or
                PackageManager.GET_PROVIDERS or
                PackageManager.MATCH_DISABLED_COMPONENTS or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    PackageManager.GET_SIGNING_CERTIFICATES
                } else {
                    @Suppress("DEPRECATION")
                    PackageManager.GET_SIGNATURES
                }

            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(baseFlags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, baseFlags)
            }

            val permNames = pkgInfo.requestedPermissions?.toList().orEmpty()
            val permFlags = pkgInfo.requestedPermissionsFlags ?: IntArray(0)
            val permissions = permNames.mapIndexed { idx, perm ->
                val shortName = perm.substringAfterLast('.')
                val granted = idx < permFlags.size &&
                    (permFlags[idx] and PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0
                val risk = when {
                    shortName == "RECEIVE_BOOT_COMPLETED" || shortName.contains("BOOT") -> PermissionRisk.AUTOSTART
                    shortName == "WAKE_LOCK" || shortName == "REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" -> PermissionRisk.AUTOSTART
                    shortName in dangerousPermissionKeywords -> PermissionRisk.DANGEROUS
                    else -> PermissionRisk.NORMAL
                }
                InspectedPermission(
                    name = perm,
                    shortName = shortName,
                    risk = risk,
                    isGranted = granted
                )
            }.sortedWith(compareBy<InspectedPermission> { it.risk.ordinal }.thenBy { it.shortName })

            val rawComponents = buildList {
                pkgInfo.activities?.forEach { add(it.name) }
                pkgInfo.services?.forEach { add(it.name) }
                pkgInfo.receivers?.forEach { add(it.name) }
                pkgInfo.providers?.forEach { add(it.name) }
            }
            val deepTrackers = RiskTelemetryEngine.detectTrackersInNames(packageName, rawComponents)

            val activities = pkgInfo.activities?.map { it.name.removePrefix(packageName) }.orEmpty().sorted()
            val services = pkgInfo.services?.map { it.name.removePrefix(packageName) }.orEmpty().sorted()
            val receivers = pkgInfo.receivers?.map { it.name.removePrefix(packageName) }.orEmpty().sorted()
            val providers = pkgInfo.providers?.map { it.name.removePrefix(packageName) }.orEmpty().sorted()

            val sha256 = extractSigningSha256(pkgInfo)
            val appInfo = pkgInfo.applicationInfo

            PackageDeepInspection(
                packageName = packageName,
                permissions = permissions,
                activities = activities,
                services = services,
                receivers = receivers,
                providers = providers,
                signingSha256 = sha256,
                splitPaths = appInfo?.splitSourceDirs?.toList().orEmpty(),
                dataDir = appInfo?.dataDir ?: "—",
                deepDetectedTrackers = deepTrackers
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun loadAppIcon(packageName: String): ImageBitmap? = withContext(Dispatchers.IO) {
        iconCache.get(packageName)?.let { return@withContext it }
        try {
            val drawable = pm.getApplicationIcon(packageName)
            val bitmap = drawableToBitmap(drawable, 96)
            val imageBitmap = bitmap.asImageBitmap()
            iconCache.put(packageName, imageBitmap)
            imageBitmap
        } catch (_: Exception) {
            null
        }
    }

    fun buildTelemetrySummary(
        packages: List<DevicePackage>,
        capabilityOverride: CapabilityReport? = null
    ): DeviceTelemetrySummary {
        val hardware = DeviceHardwareInfo(
            manufacturer = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercaseChar() }.ifBlank { "Android" },
            model = Build.MODEL.orEmpty().ifBlank { "Device" },
            androidVersion = Build.VERSION.RELEASE ?: "?",
            sdkInt = Build.VERSION.SDK_INT,
            securityPatch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Build.VERSION.SECURITY_PATCH
            } else {
                "N/A"
            },
            buildId = Build.DISPLAY
        )

        val enabledRecommended = packages.filter {
            it.isEnabled && it.intel.safetyTier == SafetyTier.RECOMMENDED
        }
        val enabledAdvanced = packages.filter {
            it.isEnabled && it.intel.safetyTier == SafetyTier.ADVANCED
        }
        val telemetryCount = packages.count {
            it.isEnabled && it.intel.category == PackageCategory.TELEMETRY
        }
        val highRiskCount = packages.count {
            it.isEnabled && (it.risk.level == RiskLevel.HIGH || it.risk.level == RiskLevel.ELEVATED)
        }
        val slowingAppsCount = packages.count {
            it.isEnabled && it.intel.safetyTier != SafetyTier.UNSAFE &&
                (it.slowdown.grade == SlowdownGrade.CRITICAL_LAG || it.slowdown.grade == SlowdownGrade.HEAVY)
        }
        val avgSlowdown = packages.filter { it.isEnabled }.let { enabled ->
            if (enabled.isEmpty()) 0 else enabled.sumOf { it.slowdown.compositeScore } / enabled.size
        }
        val capabilityReport = capabilityOverride ?: lastCapabilities ?: probeCapabilities()
        val trackerPackageCount = packages.count {
            it.isEnabled && it.risk.detectedTrackers.isNotEmpty()
        }
        val disabledCount = packages.count { !it.isEnabled }
        val dormantCount = packages.count { it.isEnabled && it.isDormant }
        val bootStartCount = packages.count { it.isEnabled && it.hasBootReceiver }

        val reclaimableBytes = enabledRecommended.sumOf { it.apkSizeBytes }
        val totalApkBytes = packages.sumOf { it.apkSizeBytes }

        val tierCounts = SafetyTier.entries.associateWith { tier ->
            packages.count { it.intel.safetyTier == tier }
        }
        val partitionCounts = PartitionType.entries.associateWith { part ->
            packages.count { it.partition == part }
        }

        val penalty = (enabledRecommended.size * 2.5f + telemetryCount * 2.0f + enabledAdvanced.size * 0.4f + highRiskCount * 0.5f + slowingAppsCount * 0.8f)
            .toInt()
            .coerceIn(0, 78)
        val bonus = (disabledCount * 1.5f).toInt().coerceAtMost(14)
        val cleanlinessScore = (100 - penalty + bonus).coerceIn(16, 100)

        return DeviceTelemetrySummary(
            hardware = hardware,
            totalPackages = packages.size,
            systemPackages = packages.count { it.isSystemApp },
            userPackages = packages.count { !it.isSystemApp },
            disabledPackages = disabledCount,
            recommendedBloatCount = enabledRecommended.size,
            advancedBloatCount = enabledAdvanced.size,
            telemetryPackageCount = telemetryCount,
            highRiskCount = highRiskCount,
            slowingAppsCount = slowingAppsCount,
            trackerPackageCount = trackerPackageCount,
            dormantPackageCount = dormantCount,
            bootStartCount = bootStartCount,
            reclaimableBytes = reclaimableBytes,
            totalApkFootprintBytes = totalApkBytes,
            tierCounts = tierCounts,
            partitionCounts = partitionCounts,
            cleanlinessScore = cleanlinessScore,
            avgSlowdownScore = avgSlowdown,
            capabilityReport = capabilityReport
        )
    }

    private fun queryLauncherPackages(): Set<String> {
        return try {
            val packages = mutableSetOf<String>()
            val standardIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val leanbackIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
            listOf(standardIntent, leanbackIntent).forEach { intent ->
                val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.queryIntentActivities(intent, 0)
                }
                packages += resolved.mapNotNull { it.activityInfo?.packageName }
            }
            packages
        } catch (_: Exception) {
            emptySet()
        }
    }

    private fun queryStandbyBuckets(): Map<String, Int> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P || !hasUsageStatsPermission()) {
            return emptyMap()
        }
        return try {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return emptyMap()
            val getBucketMethod = runCatching {
                usm.javaClass.getMethod("getAppStandbyBucket", String::class.java)
            }.getOrNull() ?: return emptyMap()

            val stats = usm.queryUsageStats(
                UsageStatsManager.INTERVAL_WEEKLY,
                System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000,
                System.currentTimeMillis()
            ).orEmpty()

            val result = mutableMapOf<String, Int>()
            stats.map { it.packageName }.distinct().forEach { pkg ->
                val bucket = runCatching { getBucketMethod.invoke(usm, pkg) as? Int }.getOrNull()
                if (bucket != null) {
                    result[pkg] = bucket
                }
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun queryUsageStats30Days(): Map<String, Pair<Long, Long>> {
        if (!hasUsageStatsPermission()) return emptyMap()
        return try {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return emptyMap()
            val now = System.currentTimeMillis()
            val start = now - 30L * 24 * 60 * 60 * 1000
            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_MONTHLY, start, now)
                ?: return emptyMap()
            val map = mutableMapOf<String, Pair<Long, Long>>()
            for (stat in stats) {
                val existing = map[stat.packageName]
                val lastUsed = maxOf(existing?.first ?: 0L, stat.lastTimeUsed)
                val fgTime = (existing?.second ?: 0L) + stat.totalTimeInForeground
                map[stat.packageName] = lastUsed to fgTime
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun resolvePartition(sourceDir: String, isSystem: Boolean): PartitionType {
        return when {
            sourceDir.startsWith("/apex/") -> PartitionType.APEX
            sourceDir.startsWith("/system_ext/") || sourceDir.startsWith("/system/system_ext/") -> PartitionType.SYSTEM_EXT
            sourceDir.startsWith("/product/") || sourceDir.startsWith("/system/product/") -> PartitionType.PRODUCT
            sourceDir.startsWith("/vendor/") || sourceDir.startsWith("/odm/") -> PartitionType.VENDOR
            sourceDir.startsWith("/system/") -> PartitionType.SYSTEM
            sourceDir.startsWith("/data/") && !isSystem -> PartitionType.DATA_USER
            isSystem -> PartitionType.SYSTEM
            else -> PartitionType.OTHER
        }
    }

    private fun calculateApkFootprint(sourceDir: String, splitDirs: List<String>): Long {
        var total = 0L
        if (sourceDir.isNotBlank()) {
            total += runCatching { File(sourceDir).length() }.getOrDefault(0L)
        }
        for (split in splitDirs) {
            total += runCatching { File(split).length() }.getOrDefault(0L)
        }
        return total
    }

    private fun extractSigningSha256(pkgInfo: PackageInfo): String {
        return try {
            val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val signingInfo = pkgInfo.signingInfo
                val sigs = if (signingInfo?.hasMultipleSigners() == true) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo?.signingCertificateHistory
                }
                sigs?.firstOrNull()?.toByteArray()
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.signatures?.firstOrNull()?.toByteArray()
            }
            if (certBytes == null) return "Unavailable"
            val digest = MessageDigest.getInstance("SHA-256").digest(certBytes)
            digest.joinToString(":") { "%02X".format(it) }
        } catch (_: Exception) {
            "Unavailable"
        }
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true)
        }
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
