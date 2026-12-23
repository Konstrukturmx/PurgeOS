// SPDX-License-Identifier: MIT
// Copyright (c) 2026 https://github.com/Konstrukturmx
package com.example.data.scanner

import com.example.data.script.AdbScriptGenerator
import com.example.domain.model.AdbScriptFormat
import com.example.domain.model.AdbScriptMode
import com.example.domain.model.AutomationBundle
import com.example.domain.model.AutomationPlaybook
import com.example.domain.model.CapabilityReport
import com.example.domain.model.DeviceHealthReport
import com.example.domain.model.DeviceHealthSnapshot
import com.example.domain.model.DevicePackage
import com.example.domain.model.ExecutionMethod
import com.example.domain.model.PackageCategory
import com.example.domain.model.PlaybookKind
import com.example.domain.model.RecommendedAction
import com.example.domain.model.RiskLevel
import com.example.domain.model.SafetyTier
import com.example.domain.model.SlowdownGrade
import com.example.domain.model.SmartRecommendation
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Deterministic on-device advisor that inspects installed packages, background services,
 * wake-locks, trackers, dormancy, and live RAM/battery health to suggest concrete actions
 * (REMOVE, DISABLE, RESTRICT_SERVICE, HEALTH_DRAINER) and automated multi-stage playbooks.
 */
object SmartHealthAdvisorEngine {

    private val backgroundServiceKeywords = listOf(
        "sync", "analytics", "telemetry", "metric", "beacon", "push", "daemon",
        "keepalive", "heartbeat", "location", "geofence", "tracker", "ads",
        "promo", "upload", "report", "diag", "crash", "poll", "watchdog",
        "worker", "scheduler", "overlay", "background", "wake", "update"
    )

    fun extractBackgroundServiceHints(packageName: String, rawServiceNames: List<String>): List<String> {
        if (rawServiceNames.isEmpty()) return emptyList()
        val matched = linkedSetOf<String>()
        for (raw in rawServiceNames) {
            val short = raw.removePrefix(packageName).substringAfterLast('.').trim()
            if (short.isEmpty()) continue
            val lower = short.lowercase(Locale.US)
            if (backgroundServiceKeywords.any { lower.contains(it) }) {
                matched.add(short)
            }
        }
        if (matched.isEmpty() && rawServiceNames.size >= 4) {
            rawServiceNames.take(3).forEach { raw ->
                val short = raw.removePrefix(packageName).substringAfterLast('.').trim()
                if (short.isNotEmpty()) matched.add(short)
            }
        }
        return matched.take(4)
    }

    fun analyze(
        packages: List<DevicePackage>,
        healthSnapshot: DeviceHealthSnapshot,
        capabilities: CapabilityReport,
        ignoredPackages: Set<String> = emptySet(),
        preferredMethod: ExecutionMethod = capabilities.recommendedPrimaryMethod
    ): DeviceHealthReport {
        val enabledPackages = packages.filter { it.isEnabled }
        val totalBgServices = enabledPackages.sumOf { it.serviceCount }

        val recommendations = mutableListOf<SmartRecommendation>()
        var ignoredCount = 0

        for (pkg in enabledPackages) {
            if (pkg.intel.safetyTier == SafetyTier.UNSAFE) continue
            if (pkg.packageName in ignoredPackages) {
                ignoredCount++
                continue
            }

            val rec = classifyPackage(
                pkg = pkg,
                health = healthSnapshot,
                preferredMethod = preferredMethod
            )
            if (rec != null) {
                recommendations += rec
            }
        }

        val sorted = recommendations.sortedWith(
            compareByDescending<SmartRecommendation> { it.priorityScore }
                .thenByDescending { it.estimatedRamSavedMb }
                .thenBy { it.pkg.intel.safetyTier.riskRank }
                .thenBy { it.pkg.appName.lowercase(Locale.US) }
        )

        val flaggedServiceApps = sorted.count {
            it.pkg.serviceCount >= 2 || it.pkg.backgroundServiceHints.isNotEmpty()
        }
        val totalRamSavings = sorted.sumOf { it.estimatedRamSavedMb }.coerceAtMost(2400)
        val totalDrainReduction = sorted.sumOf { it.estimatedDrainReductionPct }.coerceIn(0, 65)

        val healthPenalty = (
            sorted.count { it.action == RecommendedAction.REMOVE } * 2.2f +
                sorted.count { it.action == RecommendedAction.DISABLE } * 1.4f +
                sorted.count { it.action == RecommendedAction.HEALTH_DRAINER } * 3.0f +
                sorted.count { it.action == RecommendedAction.RESTRICT_SERVICE } * 1.8f +
                (if (healthSnapshot.isThermalElevated) 8f else 0f) +
                (if (healthSnapshot.isRamTight) 7f else 0f)
            ).roundToInt().coerceIn(0, 82)

        val overallScore = (100 - healthPenalty).coerceIn(15, 100)
        val playbooks = buildPlaybooks(sorted, preferredMethod)

        return DeviceHealthReport(
            healthSnapshot = healthSnapshot,
            overallHealthScore = overallScore,
            totalBackgroundServices = totalBgServices,
            flaggedServiceAppsCount = flaggedServiceApps,
            totalEstimatedRamSavingsMb = totalRamSavings,
            totalEstimatedDrainReductionPct = totalDrainReduction,
            recommendations = sorted,
            playbooks = playbooks,
            ignoredCount = ignoredCount
        )
    }

    private fun classifyPackage(
        pkg: DevicePackage,
        health: DeviceHealthSnapshot,
        preferredMethod: ExecutionMethod
    ): SmartRecommendation? {
        val baseMethod = when (preferredMethod) {
            ExecutionMethod.GUIDED -> ExecutionMethod.ADB
            else -> preferredMethod
        }

        val isTelemetry = pkg.intel.category == PackageCategory.TELEMETRY
        val isBloatCategory = pkg.intel.category in setOf(
            PackageCategory.OEM_BLOAT,
            PackageCategory.CARRIER,
            PackageCategory.SOCIAL_PRELOAD,
            PackageCategory.TV_LEANBACK,
            PackageCategory.FIRE_OS_BLOAT,
            PackageCategory.TELEMETRY
        )
        val hasSafeDep = pkg.intel.neededBy.isEmpty()
        val heavyServices = pkg.serviceCount >= 4 ||
            pkg.backgroundServiceHints.size >= 2 ||
            (pkg.serviceCount >= 2 && pkg.hasBootReceiver)
        val highHealthDrain = (pkg.risk.wakeLockDetected && pkg.risk.batteryExemptionDetected) ||
            (pkg.risk.backgroundLocationDetected && (pkg.risk.wakeLockDetected || pkg.risk.detectedTrackers.isNotEmpty())) ||
            (pkg.slowdown.grade == SlowdownGrade.CRITICAL_LAG && !isBloatCategory) ||
            (pkg.isDormant && (pkg.risk.wakeLockDetected || pkg.risk.detectedTrackers.isNotEmpty() || pkg.standbyBucket == SlowdownImpactEngine.BUCKET_ACTIVE)) ||
            (pkg.risk.level == RiskLevel.HIGH && !isBloatCategory)

        val action: RecommendedAction?
        val recMethod: ExecutionMethod
        val recMode: AdbScriptMode
        val confidence: Int
        val reasons = mutableListOf<String>()

        when {
            // 1. Safe bloat / dormant removable apps
            pkg.intel.safetyTier == SafetyTier.RECOMMENDED && hasSafeDep &&
                (pkg.canDirectUninstall || isBloatCategory) -> {
                action = RecommendedAction.REMOVE
                recMethod = if (pkg.canDirectUninstall && baseMethod == ExecutionMethod.ADB) {
                    ExecutionMethod.ADB
                } else {
                    baseMethod
                }
                recMode = AdbScriptMode.UNINSTALL_USER_0
                confidence = if (pkg.intel.isCurated) 95 else 78
                reasons += if (pkg.intel.isCurated) "Verified safe bloat (${pkg.intel.category.displayName})"
                else "Safe removable ${pkg.intel.category.displayName.lowercase(Locale.US)} candidate"
                if (pkg.isDormant) reasons += "Unused for 30+ days"
                if (pkg.risk.detectedTrackers.isNotEmpty()) {
                    reasons += "${pkg.risk.detectedTrackers.size} embedded tracker/ad SDK(s)"
                }
                if (pkg.hasBootReceiver) reasons += "Starts automatically at boot"
            }

            // 2. System/dependent bloat best disabled/frozen instead of uninstalled
            (pkg.intel.safetyTier == SafetyTier.RECOMMENDED && !hasSafeDep) ||
                (pkg.intel.safetyTier == SafetyTier.ADVANCED && isBloatCategory) -> {
                action = RecommendedAction.DISABLE
                recMethod = if (!hasSafeDep) ExecutionMethod.SOFT_FREEZE else baseMethod
                recMode = if (!hasSafeDep) AdbScriptMode.SUSPEND_USER_0 else AdbScriptMode.DISABLE_USER_0
                confidence = if (pkg.intel.isCurated) 86 else 70
                if (!hasSafeDep) {
                    reasons += "Referenced by ${pkg.intel.neededBy.size} component(s) — disable/suspend is safer"
                } else {
                    reasons += "System ${pkg.intel.category.displayName} — reversible freeze recommended"
                }
                if (pkg.serviceCount > 0) reasons += "${pkg.serviceCount} background service(s) declared"
                if (pkg.slowdown.compositeScore >= 35) reasons += "Slowdown score ${pkg.slowdown.compositeScore}/100"
            }

            // 3. Battery / Thermal / Device Health eaters (non-bloat or persistent drainers)
            highHealthDrain -> {
                action = RecommendedAction.HEALTH_DRAINER
                recMethod = ExecutionMethod.APPOPS_THROTTLE
                recMode = AdbScriptMode.APPOPS_THROTTLE
                confidence = when {
                    pkg.risk.score >= 60 -> 90
                    pkg.slowdown.compositeScore >= 55 -> 84
                    else -> 74
                }
                if (pkg.risk.batteryExemptionDetected) reasons += "Requests battery optimization exemption"
                if (pkg.risk.wakeLockDetected) reasons += "Holds WAKE_LOCK (blocks CPU deep sleep)"
                if (pkg.risk.backgroundLocationDetected) reasons += "Continuous background location access"
                if (pkg.risk.detectedTrackers.isNotEmpty()) {
                    reasons += "${pkg.risk.detectedTrackers.size} active ad/analytics SDK(s)"
                }
                if (pkg.isDormant && pkg.standbyBucket == SlowdownImpactEngine.BUCKET_ACTIVE) {
                    reasons += "Dormant 30d+ while stuck in Active standby bucket"
                }
                if (health.isThermalElevated && pkg.slowdown.compositeScore >= 40) {
                    reasons.add(0, "Amplifies elevated device temperature (${health.batteryTempCelsius?.let { "%.1f°C".format(it) } ?: "warm"})")
                }
                if (health.isRamTight && pkg.slowdown.estimatedRamPressureMb >= 40) {
                    reasons.add(0, "High RAM pressure (~${pkg.slowdown.estimatedRamPressureMb} MB) while memory is tight")
                }
            }

            // 4. Heavy background service / boot-daemon hosts
            heavyServices || (isTelemetry && pkg.intel.safetyTier != SafetyTier.EXPERT) -> {
                action = RecommendedAction.RESTRICT_SERVICE
                recMethod = if (pkg.intel.safetyTier == SafetyTier.EXPERT) {
                    ExecutionMethod.APPOPS_THROTTLE
                } else {
                    ExecutionMethod.SOFT_FREEZE
                }
                recMode = if (recMethod == ExecutionMethod.APPOPS_THROTTLE) {
                    AdbScriptMode.APPOPS_THROTTLE
                } else {
                    AdbScriptMode.SUSPEND_USER_0
                }
                confidence = if (pkg.backgroundServiceHints.size >= 2) 82 else 68
                if (pkg.backgroundServiceHints.isNotEmpty()) {
                    reasons += "Services: ${pkg.backgroundServiceHints.take(2).joinToString(", ")}"
                } else {
                    reasons += "${pkg.serviceCount} background services declared"
                }
                if (pkg.hasBootReceiver) reasons += "Auto-launches via BOOT_COMPLETED"
                if (pkg.exportedServiceCount > 0) reasons += "${pkg.exportedServiceCount} exported service(s)"
                if (pkg.risk.foregroundServiceDetected) reasons += "Can run persistent foreground service"
            }

            else -> {
                action = null
                recMethod = baseMethod
                recMode = AdbScriptMode.STANDBY_RESTRICTED
                confidence = 0
            }
        }

        if (action == null) return null

        val actionBonus = when (action) {
            RecommendedAction.HEALTH_DRAINER -> 20
            RecommendedAction.REMOVE -> 16
            RecommendedAction.RESTRICT_SERVICE -> 10
            RecommendedAction.DISABLE -> 8
        }
        val thermalBoost = if (health.isThermalElevated && action == RecommendedAction.HEALTH_DRAINER) 10 else 0
        val ramBoost = if (health.isRamTight && pkg.slowdown.estimatedRamPressureMb >= 50) 8 else 0
        val priority = (pkg.slowdown.compositeScore * 0.65f + pkg.risk.score * 0.35f + actionBonus + thermalBoost + ramBoost)
            .roundToInt()
            .coerceIn(1, 100)

        val ramSaved = pkg.slowdown.estimatedRamPressureMb.let { base ->
            when (action) {
                RecommendedAction.REMOVE, RecommendedAction.DISABLE -> base
                RecommendedAction.RESTRICT_SERVICE -> (base * 0.75f).roundToInt()
                RecommendedAction.HEALTH_DRAINER -> (base * 0.65f).roundToInt()
            }
        }.coerceAtLeast(if (pkg.serviceCount > 0) 8 else 4)

        val drainReduction = when (action) {
            RecommendedAction.HEALTH_DRAINER -> ((pkg.risk.score + pkg.slowdown.powerRadioScore) / 14).coerceIn(2, 12)
            RecommendedAction.RESTRICT_SERVICE -> ((pkg.slowdown.backgroundScore + pkg.serviceCount) / 10).coerceIn(1, 8)
            RecommendedAction.REMOVE -> ((pkg.risk.score + pkg.slowdown.compositeScore) / 28).coerceIn(1, 7)
            RecommendedAction.DISABLE -> ((pkg.risk.score + pkg.slowdown.compositeScore) / 34).coerceIn(1, 6)
        }

        val effectiveMode = AdbScriptGenerator.effectiveModeFor(recMode, recMethod)
        val cmd = AdbScriptGenerator.singlePackageCommand(pkg.packageName, effectiveMode, recMethod)
        val rollback = AdbScriptGenerator.singlePackageCommand(
            pkg.packageName,
            AdbScriptGenerator.inverseModeFor(effectiveMode),
            recMethod
        )

        return SmartRecommendation(
            pkg = pkg,
            action = action,
            recommendedMethod = recMethod,
            recommendedMode = effectiveMode,
            priorityScore = priority,
            confidence = confidence,
            estimatedRamSavedMb = ramSaved,
            estimatedDrainReductionPct = drainReduction,
            reasons = reasons.distinct().take(4),
            suggestedCommand = cmd,
            rollbackCommand = rollback
        )
    }

    private fun buildPlaybooks(
        recommendations: List<SmartRecommendation>,
        preferredMethod: ExecutionMethod
    ): List<AutomationPlaybook> {
        val baseMethod = if (preferredMethod == ExecutionMethod.GUIDED) ExecutionMethod.ADB else preferredMethod

        val removeRecs = recommendations.filter { it.action == RecommendedAction.REMOVE }
        val disableRecs = recommendations.filter { it.action == RecommendedAction.DISABLE }
        val serviceRecs = recommendations.filter { it.action == RecommendedAction.RESTRICT_SERVICE }
        val drainerRecs = recommendations.filter { it.action == RecommendedAction.HEALTH_DRAINER }
        val batteryTargets = (drainerRecs + serviceRecs).distinctBy { it.pkg.packageName }
        val bootTargets = recommendations.filter {
            it.pkg.hasBootReceiver && it.pkg.intel.neededBy.isEmpty() && it.pkg.intel.safetyTier != SafetyTier.EXPERT
        }

        return listOf(
            AutomationPlaybook(
                id = "full_tuneup",
                kind = PlaybookKind.FULL_TUNEUP,
                title = "Full Automated Tune-Up",
                subtitle = "Runs staged Remove → Disable → Service Freeze → Battery Throttle with a single rollback script.",
                targetPackageNames = recommendations.map { it.pkg.packageName }.distinct(),
                method = baseMethod,
                mode = AdbScriptMode.UNINSTALL_USER_0,
                estimatedRamSavedMb = recommendations.sumOf { it.estimatedRamSavedMb }.coerceAtMost(2400),
                estimatedDrainReductionPct = recommendations.sumOf { it.estimatedDrainReductionPct }.coerceIn(0, 65),
                stepSummary = listOf(
                    "Snapshot baseline before changes",
                    "Uninstall ${removeRecs.size} safe bloat app(s)",
                    "Disable/suspend ${disableRecs.size} system app(s)",
                    "Freeze ${serviceRecs.size} service host(s) & throttle ${drainerRecs.size} drainer(s)"
                )
            ),
            AutomationPlaybook(
                id = "safe_auto_clean",
                kind = PlaybookKind.SAFE_CLEAN,
                title = "Safe Auto-Clean Sweep",
                subtitle = "Targets only UAD-verified removable bloat with zero dependency warnings.",
                targetPackageNames = removeRecs.map { it.pkg.packageName },
                method = baseMethod,
                mode = AdbScriptMode.UNINSTALL_USER_0,
                estimatedRamSavedMb = removeRecs.sumOf { it.estimatedRamSavedMb },
                estimatedDrainReductionPct = removeRecs.sumOf { it.estimatedDrainReductionPct }.coerceIn(0, 35),
                stepSummary = listOf(
                    "Auto-snapshot current ROM state",
                    "Remove ${removeRecs.size} safe package(s)",
                    "Keep paired install-existing undo script"
                )
            ),
            AutomationPlaybook(
                id = "battery_health_shield",
                kind = PlaybookKind.BATTERY_SHIELD,
                title = "Battery & Health Shield",
                subtitle = "Throttles wake-locks, background location & standby buckets without deleting apps.",
                targetPackageNames = batteryTargets.map { it.pkg.packageName },
                method = ExecutionMethod.APPOPS_THROTTLE,
                mode = AdbScriptMode.APPOPS_THROTTLE,
                estimatedRamSavedMb = batteryTargets.sumOf { it.estimatedRamSavedMb },
                estimatedDrainReductionPct = batteryTargets.sumOf { it.estimatedDrainReductionPct }.coerceIn(0, 50),
                stepSummary = listOf(
                    "Deny RUN_ANY_IN_BACKGROUND & WAKE_LOCK",
                    "Pin ${batteryTargets.size} app(s) to Restricted standby",
                    "Non-destructive & instant AppOps reset undo"
                )
            ),
            AutomationPlaybook(
                id = "service_soft_freeze",
                kind = PlaybookKind.SERVICE_FREEZE,
                title = "Background Service Freeze",
                subtitle = "Soft-suspends apps running heavy telemetry, sync & keep-alive services.",
                targetPackageNames = serviceRecs.map { it.pkg.packageName },
                method = ExecutionMethod.SOFT_FREEZE,
                mode = AdbScriptMode.SUSPEND_USER_0,
                estimatedRamSavedMb = serviceRecs.sumOf { it.estimatedRamSavedMb },
                estimatedDrainReductionPct = serviceRecs.sumOf { it.estimatedDrainReductionPct }.coerceIn(0, 30),
                stepSummary = listOf(
                    "Suspend ${serviceRecs.size} background-heavy app(s)",
                    "Preserve user data & instant unsuspend",
                    "Ideal for locked OEM / Fire OS / TV ROMs"
                )
            ),
            AutomationPlaybook(
                id = "boot_chain_trim",
                kind = PlaybookKind.BOOT_TRIM,
                title = "Boot-Chain Lag Trim",
                subtitle = "Reins in dependency-safe auto-start apps that slow boot & eat idle RAM.",
                targetPackageNames = bootTargets.map { it.pkg.packageName },
                method = ExecutionMethod.APPOPS_THROTTLE,
                mode = AdbScriptMode.APPOPS_THROTTLE,
                estimatedRamSavedMb = bootTargets.sumOf { it.estimatedRamSavedMb },
                estimatedDrainReductionPct = bootTargets.sumOf { it.estimatedDrainReductionPct }.coerceIn(0, 40),
                stepSummary = listOf(
                    "Restrict ${bootTargets.size} boot-start package(s)",
                    "Skips every app with active system dependents",
                    "Improves cold-boot & post-reboot responsiveness"
                )
            )
        )
    }

    /**
     * Generates a complete, staged, self-verifying automated script bundle (Apply + Undo)
     * combining safe removal, disable, service soft-freeze, and AppOps health throttling.
     */
    fun buildAutomationBundle(
        report: DeviceHealthReport,
        format: AdbScriptFormat = AdbScriptFormat.BASH_SH,
        method: ExecutionMethod = ExecutionMethod.ADB,
        title: String = "PurgeOS Full Automated Tune-Up"
    ): AutomationBundle {
        val cleanMethod = when (method) {
            ExecutionMethod.ROOT, ExecutionMethod.SHIZUKU -> method
            else -> ExecutionMethod.ADB
        }
        val removePkgs = report.removeSuggestions.mapNotNull { AdbScriptGenerator.sanitizePackageName(it.pkg.packageName).takeIf(String::isNotBlank) }.distinct()
        val disablePkgs = report.disableSuggestions.mapNotNull { AdbScriptGenerator.sanitizePackageName(it.pkg.packageName).takeIf(String::isNotBlank) }.distinct()
        val freezePkgs = report.serviceSuggestions.mapNotNull { AdbScriptGenerator.sanitizePackageName(it.pkg.packageName).takeIf(String::isNotBlank) }.distinct()
        val throttlePkgs = report.healthDrainerSuggestions.mapNotNull { AdbScriptGenerator.sanitizePackageName(it.pkg.packageName).takeIf(String::isNotBlank) }.distinct()

        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        val isEmpty = removePkgs.isEmpty() && disablePkgs.isEmpty() && freezePkgs.isEmpty() && throttlePkgs.isEmpty()

        val applyScript = if (isEmpty) {
            "# Device is already clean — no staged automation actions needed."
        } else {
            renderStagedScript(
                title = title,
                stamp = stamp,
                format = format,
                method = cleanMethod,
                stages = listOf(
                    Triple("Stage 1: Remove Safe Bloat", removePkgs, AdbScriptMode.UNINSTALL_USER_0),
                    Triple("Stage 2: Disable System/Dependent Bloat", disablePkgs, AdbScriptMode.DISABLE_USER_0),
                    Triple("Stage 3: Soft-Freeze Heavy Background Services", freezePkgs, AdbScriptMode.SUSPEND_USER_0),
                    Triple("Stage 4: Throttle Battery & Health Drainers", throttlePkgs, AdbScriptMode.APPOPS_THROTTLE)
                ),
                isRollback = false
            )
        }

        val rollbackScript = if (isEmpty) {
            "# Nothing to roll back — no staged automation actions generated."
        } else {
            renderStagedScript(
                title = "UNDO — $title",
                stamp = stamp,
                format = format,
                method = cleanMethod,
                stages = listOf(
                    Triple("Undo Stage 4: Reset Battery & Health AppOps", throttlePkgs, AdbScriptMode.APPOPS_RESET),
                    Triple("Undo Stage 3: Unsuspend Frozen Services", freezePkgs, AdbScriptMode.UNSUSPEND_USER_0),
                    Triple("Undo Stage 2: Re-Enable Disabled Bloat", disablePkgs, AdbScriptMode.RESTORE_ENABLE),
                    Triple("Undo Stage 1: Restore Uninstalled System Packages", removePkgs, AdbScriptMode.RESTORE_INSTALL)
                ),
                isRollback = true
            )
        }

        return AutomationBundle(
            title = title,
            format = format,
            applyScript = applyScript,
            rollbackScript = rollbackScript,
            removeCount = removePkgs.size,
            disableCount = disablePkgs.size,
            serviceFreezeCount = freezePkgs.size,
            healthThrottleCount = throttlePkgs.size,
            estimatedRamSavedMb = report.totalEstimatedRamSavingsMb
        )
    }

    private fun renderStagedScript(
        title: String,
        stamp: String,
        format: AdbScriptFormat,
        method: ExecutionMethod,
        stages: List<Triple<String, List<String>, AdbScriptMode>>,
        isRollback: Boolean
    ): String = buildString {
        val commentPrefix = if (format == AdbScriptFormat.WINDOWS_BAT) "REM" else "#"
        when (format) {
            AdbScriptFormat.BASH_SH -> {
                appendLine("#!/usr/bin/env bash")
                appendLine("set -u")
            }
            AdbScriptFormat.WINDOWS_BAT -> appendLine("@echo off")
            AdbScriptFormat.POWERSHELL_PS1 -> appendLine("\$ErrorActionPreference = 'Continue'")
            AdbScriptFormat.RAW_COMMANDS -> Unit
        }
        appendLine("$commentPrefix $title (${method.label})")
        appendLine("$commentPrefix Generated: $stamp | Reversible: YES")

        if (format != AdbScriptFormat.RAW_COMMANDS && method == ExecutionMethod.ADB) {
            if (format == AdbScriptFormat.BASH_SH) {
                appendLine("command -v adb >/dev/null 2>&1 || { echo 'Error: adb not found in PATH'; exit 1; }")
            }
            appendLine("adb wait-for-device")
        } else if (format == AdbScriptFormat.BASH_SH && method == ExecutionMethod.SHIZUKU) {
            appendLine("command -v rish >/dev/null 2>&1 || { echo 'Error: rish not found in PATH'; exit 1; }")
        } else if (format == AdbScriptFormat.BASH_SH && method == ExecutionMethod.ROOT) {
            appendLine("command -v su >/dev/null 2>&1 || { echo 'Error: su not found'; exit 1; }")
        }
        appendLine()

        var step = 0
        for ((stageLabel, pkgs, mode) in stages) {
            if (pkgs.isEmpty()) continue
            appendLine("$commentPrefix === $stageLabel (${pkgs.size} pkg) ===")
            if (format == AdbScriptFormat.BASH_SH || format == AdbScriptFormat.WINDOWS_BAT) {
                appendLine("echo \"--- $stageLabel ---\"")
            } else if (format == AdbScriptFormat.POWERSHELL_PS1) {
                appendLine("Write-Host '--- $stageLabel ---' -ForegroundColor Cyan")
            }
            for (pkg in pkgs) {
                step++
                val cmd = AdbScriptGenerator.singlePackageCommand(pkg, mode, method)
                if (format == AdbScriptFormat.BASH_SH) {
                    appendLine("$cmd || echo \"  -> Skipped/failed ($pkg) — try next fallback step\"")
                } else {
                    appendLine(cmd)
                }
            }
            appendLine()
        }

        if (!isRollback && format != AdbScriptFormat.RAW_COMMANDS) {
            appendLine("$commentPrefix Verification snapshot:")
            when (method) {
                ExecutionMethod.ROOT -> appendLine("su -c \"pm list packages -d\" | wc -l")
                ExecutionMethod.SHIZUKU -> appendLine("rish -c \"pm list packages -d\" | wc -l")
                else -> appendLine("adb shell pm list packages -d")
            }
        }
        when (format) {
            AdbScriptFormat.BASH_SH -> appendLine("echo 'PurgeOS automated workflow finished ($step operations).'")
            AdbScriptFormat.WINDOWS_BAT -> {
                appendLine("echo PurgeOS automated workflow finished ($step operations).")
                appendLine("pause")
            }
            AdbScriptFormat.POWERSHELL_PS1 -> appendLine("Write-Host 'PurgeOS automated workflow finished ($step operations).' -ForegroundColor Green")
            AdbScriptFormat.RAW_COMMANDS -> Unit
        }
    }.trimEnd()
}
