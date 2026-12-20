// SPDX-License-Identifier: MIT
// Copyright (c) 2026 https://github.com/Konstrukturmx
package com.example.data.script

import com.example.domain.model.AdbScriptMode
import com.example.domain.model.CapabilityReport
import com.example.domain.model.DevicePackage
import com.example.domain.model.ExecutionMethod
import com.example.domain.model.FallbackStep
import com.example.domain.model.FallbackStepStatus

/**
 * Generates an ordered 9-step debloating & containment fallback ladder
 * tailored to detected device capabilities and previously failed attempts.
 */
object FallbackCascadeEngine {

    val canonicalLadder: List<ExecutionMethod> = listOf(
        ExecutionMethod.ROOT,
        ExecutionMethod.MAGISK_MODULE,
        ExecutionMethod.SHIZUKU,
        ExecutionMethod.CANTA_HANDOFF,
        ExecutionMethod.ADB,
        ExecutionMethod.SOFT_FREEZE,
        ExecutionMethod.APPOPS_THROTTLE,
        ExecutionMethod.DNS_SHIELD,
        ExecutionMethod.GUIDED
    )

    fun buildCascade(
        pkg: DevicePackage,
        capabilities: CapabilityReport,
        failedMethods: Set<String> = emptySet(),
        appliedMethods: Set<String> = emptySet()
    ): List<FallbackStep> {
        val pkgName = pkg.packageName
        val primary = capabilities.recommendedPrimaryMethod
        val domainCount = DnsBlocklistExporter.domainsForTrackers(pkg.risk.detectedTrackers).size

        var assignedFallback = false

        return canonicalLadder.map { method ->
            val cmd = commandForMethod(pkgName, method, pkg.isSystemApp)
            val rollback = rollbackForMethod(pkgName, method, pkg.isSystemApp)
            val isAvailable = isMethodAvailable(method, capabilities, pkg)
            val isFailed = method.name in failedMethods
            val isApplied = method.name in appliedMethods

            val status = when {
                isApplied -> FallbackStepStatus.APPLIED
                isFailed -> FallbackStepStatus.FAILED
                !isAvailable && method == ExecutionMethod.ROOT -> FallbackStepStatus.BLOCKED
                !isAvailable && method == ExecutionMethod.MAGISK_MODULE -> FallbackStepStatus.BLOCKED
                !assignedFallback && isAvailable && (method == primary || method.ladderOrder >= primary.ladderOrder) -> {
                    assignedFallback = true
                    FallbackStepStatus.RECOMMENDED
                }
                isAvailable -> FallbackStepStatus.AVAILABLE
                else -> FallbackStepStatus.BLOCKED
            }

            val subtitle = when (method) {
                ExecutionMethod.ROOT -> if (capabilities.hasRootBinary) "Root hint detected — direct removal." else "Requires Magisk, KernelSU, or APatch root."
                ExecutionMethod.MAGISK_MODULE -> if (pkg.isSystemApp) "Generates flashable REPLACE= zip from ${pkg.partition.mountPath}." else "Only needed for system apps on read-only partitions."
                ExecutionMethod.SHIZUKU -> if (capabilities.hasShizukuInstalled) "Shizuku app detected — run via Termux rish." else "Install Shizuku to run privileged shell without PC."
                ExecutionMethod.CANTA_HANDOFF -> if (capabilities.hasCantaInstalled) "Canta detected — 1-tap handoff ready." else "Open-source companion debloater powered by Shizuku."
                ExecutionMethod.ADB -> "Works over USB or Wireless Debugging (${capabilities.wifiIp})."
                ExecutionMethod.SOFT_FREEZE -> "Safe on locked ROMs — blocks launches, alarms & widgets."
                ExecutionMethod.APPOPS_THROTTLE -> "Neutralizes background lag & drain without uninstalling."
                ExecutionMethod.DNS_SHIELD -> if (domainCount > 0) "Blocks $domainCount detected tracker/ad domain(s)." else "Apply Private DNS / firewall rule to silence telemetry."
                ExecutionMethod.GUIDED -> "Universal last resort — works with no PC, root, or Shizuku."
            }

            FallbackStep(
                method = method,
                title = method.label,
                subtitle = subtitle,
                commandPreview = cmd,
                rollbackCommand = rollback,
                status = status,
                diagnosisHint = diagnosisForFailure(method),
                isContainment = method.isContainment
            )
        }.let { steps ->
            // Ensure at least one non-failed, non-applied step is promoted to RECOMMENDED
            if (steps.none { it.status == FallbackStepStatus.RECOMMENDED }) {
                val firstReadyIdx = steps.indexOfFirst { it.status == FallbackStepStatus.AVAILABLE }
                if (firstReadyIdx >= 0) {
                    steps.mapIndexed { idx, step ->
                        if (idx == firstReadyIdx) step.copy(status = FallbackStepStatus.RECOMMENDED) else step
                    }
                } else steps
            } else {
                steps
            }
        }
    }

    fun nextRecommendedMethod(steps: List<FallbackStep>): ExecutionMethod? {
        return steps.firstOrNull { it.status == FallbackStepStatus.RECOMMENDED }?.method
            ?: steps.firstOrNull { it.status == FallbackStepStatus.AVAILABLE }?.method
    }

    fun isMethodAvailable(method: ExecutionMethod, cap: CapabilityReport, pkg: DevicePackage): Boolean {
        return when (method) {
            ExecutionMethod.ROOT -> cap.hasRootBinary
            ExecutionMethod.MAGISK_MODULE -> pkg.isSystemApp && pkg.sourceDir.isNotBlank()
            ExecutionMethod.SHIZUKU -> cap.hasShizukuInstalled
            ExecutionMethod.CANTA_HANDOFF -> cap.hasCantaInstalled
            ExecutionMethod.ADB -> true
            ExecutionMethod.SOFT_FREEZE -> true
            ExecutionMethod.APPOPS_THROTTLE -> true
            ExecutionMethod.DNS_SHIELD -> true
            ExecutionMethod.GUIDED -> true
        }
    }

    fun commandForMethod(rawPkgName: String, method: ExecutionMethod, isSystemApp: Boolean): String {
        val pkgName = AdbScriptGenerator.sanitizePackageName(rawPkgName)
            .ifBlank { return "# Invalid package identifier" }
        return when (method) {
            ExecutionMethod.ROOT -> "su -c \"pm uninstall -k --user 0 $pkgName\""
            ExecutionMethod.MAGISK_MODULE -> "# Export Magisk/KernelSU module .zip targeting $pkgName"
            ExecutionMethod.SHIZUKU -> "rish -c \"pm uninstall -k --user 0 $pkgName\""
            ExecutionMethod.CANTA_HANDOFF -> "# Open Canta → search \"$pkgName\" → Uninstall"
            ExecutionMethod.ADB -> if (isSystemApp) {
                "adb shell pm uninstall -k --user 0 $pkgName"
            } else {
                "adb shell pm uninstall $pkgName"
            }
            ExecutionMethod.SOFT_FREEZE -> "adb shell pm suspend --user 0 $pkgName"
            ExecutionMethod.APPOPS_THROTTLE ->
                "adb shell cmd appops set $pkgName RUN_ANY_IN_BACKGROUND ignore && " +
                    "adb shell cmd appops set $pkgName WAKE_LOCK ignore && " +
                    "adb shell am set-standby-bucket $pkgName restricted"
            ExecutionMethod.DNS_SHIELD -> "# Export DNS blocklist for $pkgName tracker domains"
            ExecutionMethod.GUIDED -> "# Open App Info → Force Stop → Disable / Restrict Battery"
        }
    }

    fun rollbackForMethod(rawPkgName: String, method: ExecutionMethod, isSystemApp: Boolean): String {
        val pkgName = AdbScriptGenerator.sanitizePackageName(rawPkgName)
            .ifBlank { return "# Invalid package identifier" }
        return when (method) {
            ExecutionMethod.ROOT -> "su -c \"cmd package install-existing $pkgName\""
            ExecutionMethod.MAGISK_MODULE -> "# Disable or remove the PurgeOS module in Magisk / KernelSU & reboot"
            ExecutionMethod.SHIZUKU -> "rish -c \"cmd package install-existing $pkgName\""
            ExecutionMethod.CANTA_HANDOFF -> "# Open Canta → Disabled/Uninstalled tab → Restore $pkgName"
            ExecutionMethod.ADB -> if (isSystemApp) {
                "adb shell cmd package install-existing $pkgName"
            } else {
                "adb shell pm enable $pkgName"
            }
            ExecutionMethod.SOFT_FREEZE -> "adb shell pm unsuspend --user 0 $pkgName"
            ExecutionMethod.APPOPS_THROTTLE ->
                "adb shell cmd appops reset $pkgName && adb shell am set-standby-bucket $pkgName active"
            ExecutionMethod.DNS_SHIELD -> "# Remove domain rules from AdGuard / Pi-hole / RethinkDNS"
            ExecutionMethod.GUIDED -> "adb shell pm enable $pkgName"
        }
    }

    fun diagnosisForFailure(method: ExecutionMethod): String {
        return when (method) {
            ExecutionMethod.ROOT -> "No su access or prompt denied. Try Magisk Module export or Shizuku."
            ExecutionMethod.MAGISK_MODULE -> "Module requires unlocked bootloader + Magisk/KernelSU/APatch. Step down to Shizuku/ADB."
            ExecutionMethod.SHIZUKU -> "If rish prints permission denied, re-pair Shizuku via Wireless Debugging."
            ExecutionMethod.CANTA_HANDOFF -> "Install Canta from F-Droid/GitHub and grant it Shizuku permission."
            ExecutionMethod.ADB -> "DELETE_FAILED_INTERNAL_ERROR or SecurityException means the OEM locked removal — step down to Soft-Freeze."
            ExecutionMethod.SOFT_FREEZE -> "Older OEM skins block pm suspend on protected packages — step down to AppOps + Standby Throttle."
            ExecutionMethod.APPOPS_THROTTLE -> "If shell resets appops on reboot, use DNS Shield + Guided Battery Restriction."
            ExecutionMethod.DNS_SHIELD -> "VPN/DNS blocks ads & telemetry even when apps cannot be uninstalled."
            ExecutionMethod.GUIDED -> "If Disable is greyed out in App Info, restrict background battery & revoke notifications."
        }
    }

    fun defaultModeForMethod(method: ExecutionMethod): AdbScriptMode {
        return when (method) {
            ExecutionMethod.SOFT_FREEZE -> AdbScriptMode.SUSPEND_USER_0
            ExecutionMethod.APPOPS_THROTTLE -> AdbScriptMode.APPOPS_THROTTLE
            else -> AdbScriptMode.UNINSTALL_USER_0
        }
    }
}
