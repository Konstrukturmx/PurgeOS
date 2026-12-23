// SPDX-License-Identifier: MIT
// Copyright (c) 2026 https://github.com/Konstrukturmx
package com.example.domain.model

enum class RecommendedAction(
    val label: String,
    val shortBadge: String,
    val description: String
) {
    REMOVE(
        label = "Remove",
        shortBadge = "REMOVE",
        description = "Safe to uninstall for user 0 or remove directly."
    ),
    DISABLE(
        label = "Disable",
        shortBadge = "DISABLE",
        description = "Freeze or soft-suspend system/dependent apps cleanly."
    ),
    RESTRICT_SERVICE(
        label = "Restrict Service",
        shortBadge = "SERVICE",
        description = "Throttle background services, boot hooks & keep-alive daemons."
    ),
    HEALTH_DRAINER(
        label = "Battery / Health",
        shortBadge = "DRAINER",
        description = "High wake-lock, tracker, thermal or standby-drain footprint."
    )
}

enum class BatteryHealthStatus(val label: String) {
    GOOD("Good"),
    OVERHEAT("Overheating"),
    DEAD("Degraded"),
    OVER_VOLTAGE("Over-Voltage"),
    COLD("Cold"),
    UNKNOWN("Normal")
}

data class DeviceHealthSnapshot(
    val totalRamMb: Int = 0,
    val availableRamMb: Int = 0,
    val lowMemory: Boolean = false,
    val batteryPercent: Int? = null,
    val batteryTempCelsius: Float? = null,
    val isCharging: Boolean = false,
    val batteryHealth: BatteryHealthStatus = BatteryHealthStatus.UNKNOWN,
    val powerSaveMode: Boolean = false,
    val capturedAtMs: Long = System.currentTimeMillis()
) {
    val usedRamMb: Int
        get() = (totalRamMb - availableRamMb).coerceAtLeast(0)

    val ramUsedFraction: Float
        get() = if (totalRamMb <= 0) 0f else (usedRamMb.toFloat() / totalRamMb.toFloat()).coerceIn(0f, 1f)

    val isThermalElevated: Boolean
        get() = (batteryTempCelsius ?: 0f) >= 39f || batteryHealth == BatteryHealthStatus.OVERHEAT

    val isRamTight: Boolean
        get() = lowMemory || ramUsedFraction >= 0.80f
}

data class SmartRecommendation(
    val pkg: DevicePackage,
    val action: RecommendedAction,
    val recommendedMethod: ExecutionMethod,
    val recommendedMode: AdbScriptMode,
    val priorityScore: Int,
    val confidence: Int,
    val estimatedRamSavedMb: Int,
    val estimatedDrainReductionPct: Int,
    val reasons: List<String>,
    val suggestedCommand: String,
    val rollbackCommand: String
)

enum class PlaybookKind(val shortBadge: String) {
    SAFE_CLEAN("SAFE"),
    BATTERY_SHIELD("BATTERY"),
    SERVICE_FREEZE("SERVICES"),
    BOOT_TRIM("BOOT"),
    FULL_TUNEUP("AUTO ALL")
}

data class AutomationPlaybook(
    val id: String,
    val kind: PlaybookKind,
    val title: String,
    val subtitle: String,
    val targetPackageNames: List<String>,
    val method: ExecutionMethod,
    val mode: AdbScriptMode,
    val estimatedRamSavedMb: Int,
    val estimatedDrainReductionPct: Int,
    val stepSummary: List<String>
)

data class AutomationBundle(
    val title: String,
    val format: AdbScriptFormat,
    val applyScript: String,
    val rollbackScript: String,
    val removeCount: Int,
    val disableCount: Int,
    val serviceFreezeCount: Int,
    val healthThrottleCount: Int,
    val estimatedRamSavedMb: Int
) {
    val totalTargets: Int
        get() = removeCount + disableCount + serviceFreezeCount + healthThrottleCount
}

data class DeviceHealthReport(
    val healthSnapshot: DeviceHealthSnapshot = DeviceHealthSnapshot(),
    val overallHealthScore: Int = 100,
    val totalBackgroundServices: Int = 0,
    val flaggedServiceAppsCount: Int = 0,
    val totalEstimatedRamSavingsMb: Int = 0,
    val totalEstimatedDrainReductionPct: Int = 0,
    val recommendations: List<SmartRecommendation> = emptyList(),
    val playbooks: List<AutomationPlaybook> = emptyList(),
    val ignoredCount: Int = 0
) {
    val removeSuggestions: List<SmartRecommendation>
        get() = recommendations.filter { it.action == RecommendedAction.REMOVE }

    val disableSuggestions: List<SmartRecommendation>
        get() = recommendations.filter { it.action == RecommendedAction.DISABLE }

    val serviceSuggestions: List<SmartRecommendation>
        get() = recommendations.filter { it.action == RecommendedAction.RESTRICT_SERVICE }

    val healthDrainerSuggestions: List<SmartRecommendation>
        get() = recommendations.filter { it.action == RecommendedAction.HEALTH_DRAINER }
}
