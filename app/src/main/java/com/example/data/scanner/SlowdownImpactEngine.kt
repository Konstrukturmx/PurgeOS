// SPDX-License-Identifier: MIT
// Copyright (c) 2026 https://github.com/Konstrukturmx
package com.example.data.scanner

import com.example.domain.model.BloatIntel
import com.example.domain.model.DeviceFormFactor
import com.example.domain.model.PackageCategory
import com.example.domain.model.RiskAssessment
import com.example.domain.model.SafetyTier
import com.example.domain.model.SlowdownAssessment
import com.example.domain.model.SlowdownGrade
import kotlin.math.roundToInt

/**
 * Computes an explainable 0–100 Composite Slowdown Impact Score combining:
 * 1) Background Execution hooks (boot receivers, foreground services, persistent)
 * 2) Power & Radio load (wake-locks, battery exemptions, background location)
 * 3) Tracker & Ad SDK density
 * 4) APK/Split storage & estimated RAM footprint
 * 5) Live Standby Bucket & 30-day dormancy telemetry
 * 6) Dependency & boot-chain safety risk
 */
object SlowdownImpactEngine {

    // Numeric constants mirror UsageStatsManager.STANDBY_BUCKET_* without hard SDK coupling in JVM tests
    const val BUCKET_ACTIVE = 10
    const val BUCKET_WORKING_SET = 20
    const val BUCKET_FREQUENT = 30
    const val BUCKET_RARE = 40
    const val BUCKET_RESTRICTED = 45

    fun formatStandbyBucket(bucket: Int?): String = when (bucket) {
        null -> "Unknown"
        5 -> "Exempted"
        BUCKET_ACTIVE -> "Active"
        BUCKET_WORKING_SET -> "Working Set"
        BUCKET_FREQUENT -> "Frequent"
        BUCKET_RARE -> "Rare"
        BUCKET_RESTRICTED -> "Restricted"
        else -> "Bucket $bucket"
    }

    fun assess(
        packageName: String,
        apkSizeBytes: Long,
        splitCount: Int,
        isEnabled: Boolean,
        isPersistent: Boolean,
        isSystemApp: Boolean,
        hasBootReceiver: Boolean,
        intel: BloatIntel,
        risk: RiskAssessment,
        lastUsedTimeMs: Long?,
        foregroundTime30dMs: Long?,
        standbyBucket: Int?,
        targetFormFactor: DeviceFormFactor,
        nowMs: Long = System.currentTimeMillis()
    ): SlowdownAssessment {
        // 1. Background Execution axis (0–25)
        var bg = 0
        if (hasBootReceiver) bg += 10
        if (risk.foregroundServiceDetected) bg += 7
        if (isPersistent) bg += 8
        bg = bg.coerceIn(0, 25)

        // 2. Power & Radio axis (0–20)
        var power = 0
        if (risk.wakeLockDetected) power += 8
        if (risk.batteryExemptionDetected) power += 7
        if (risk.backgroundLocationDetected) power += 5
        power = power.coerceIn(0, 20)

        // 3. Tracker & Ad SDK load (0–20)
        val trackerBase = (risk.detectedTrackers.size * 5).coerceAtMost(15)
        val catBoost = when (intel.category) {
            PackageCategory.TELEMETRY -> 5
            PackageCategory.TV_LEANBACK, PackageCategory.FIRE_OS_BLOAT -> 5
            PackageCategory.CARRIER, PackageCategory.SOCIAL_PRELOAD -> 4
            else -> 0
        }
        val tracker = (trackerBase + catBoost).coerceIn(0, 20)

        // 4. Storage & RAM Footprint axis (0–15)
        val sizeMb = apkSizeBytes / (1024.0 * 1024.0)
        val footprintRaw = when {
            sizeMb >= 250 -> 12
            sizeMb >= 120 -> 9
            sizeMb >= 50 -> 6
            sizeMb >= 20 -> 3
            else -> 1
        } + (if (splitCount >= 4) 3 else if (splitCount >= 1) 1 else 0)
        val footprint = footprintRaw.coerceIn(0, 15)

        // 5. Standby Bucket & Dormancy axis (0–20)
        var dormancy = 0
        val thirtyDaysAgo = nowMs - 30L * 24 * 60 * 60 * 1000
        val isDormant = lastUsedTimeMs != null && (lastUsedTimeMs == 0L || lastUsedTimeMs < thirtyDaysAgo)
        if (isDormant && (hasBootReceiver || risk.wakeLockDetected || risk.detectedTrackers.isNotEmpty())) {
            dormancy += 12
        } else if (isDormant) {
            dormancy += 6
        } else if ((foregroundTime30dMs ?: Long.MAX_VALUE) < 5 * 60_000L && hasBootReceiver) {
            dormancy += 6
        }

        if (standbyBucket != null) {
            dormancy += when (standbyBucket) {
                5, BUCKET_ACTIVE -> if (isDormant || intel.category == PackageCategory.TELEMETRY) 8 else 2
                BUCKET_WORKING_SET -> if (isDormant) 5 else 1
                BUCKET_RESTRICTED -> -4 // Already contained
                else -> 0
            }
        }
        dormancy = dormancy.coerceIn(0, 20)

        // 6. Dependency / Boot-Chain Risk (0–100 separate guard score)
        val depRisk = when {
            intel.safetyTier == SafetyTier.UNSAFE -> 95
            intel.neededBy.size >= 3 -> 80
            intel.neededBy.isNotEmpty() -> 55
            isPersistent -> 65
            intel.safetyTier == SafetyTier.EXPERT -> 40
            intel.safetyTier == SafetyTier.ADVANCED -> 20
            else -> 5
        }

        // Disabled packages do not actively slow down the system
        val rawSum = bg + power + tracker + footprint + dormancy
        val composite = if (!isEnabled) {
            (rawSum * 0.12).roundToInt().coerceIn(0, 15)
        } else {
            rawSum.coerceIn(0, 100)
        }

        val grade = when {
            composite >= 65 -> SlowdownGrade.CRITICAL_LAG
            composite >= 45 -> SlowdownGrade.HEAVY
            composite >= 25 -> SlowdownGrade.MODERATE
            else -> SlowdownGrade.LIGHT
        }

        // Heuristic resident RAM estimate (never claimed as exact kernel PSS)
        val estRamMb = if (!isEnabled) {
            0
        } else {
            var mb = (sizeMb * 0.45).roundToInt().coerceIn(8, 180)
            if (isPersistent) mb += 48
            if (risk.foregroundServiceDetected) mb += 32
            if (risk.detectedTrackers.isNotEmpty()) mb += 18
            if (hasBootReceiver) mb += 16
            if (isSystemApp && !hasBootReceiver && !isPersistent) mb = (mb * 0.6).roundToInt()
            mb.coerceIn(8, 360)
        }

        val safetyNote = buildFormFactorSafetyNote(packageName, targetFormFactor, intel)

        val highlights = buildList {
            if (!isEnabled) {
                add("Disabled/frozen — negligible active slowdown.")
            } else {
                if (hasBootReceiver) add("Starts on boot (extends startup time)")
                if (risk.wakeLockDetected || risk.batteryExemptionDetected) add("High wake/battery keep-alive load")
                if (risk.detectedTrackers.isNotEmpty()) add("${risk.detectedTrackers.size} active tracker/ad SDK(s)")
                if (isDormant) add("Dormant 30d+ while consuming resources")
                if (standbyBucket == BUCKET_ACTIVE && isDormant) add("Active standby bucket despite low usage")
                if (intel.neededBy.isNotEmpty()) add("Needed by ${intel.neededBy.size} app(s) — verify before removing")
                if (isEmpty()) add("Low background overhead.")
            }
        }

        return SlowdownAssessment(
            compositeScore = composite,
            grade = grade,
            backgroundScore = bg,
            powerRadioScore = power,
            trackerScore = tracker,
            footprintScore = footprint,
            dormancyScore = dormancy,
            dependencyRiskScore = depRisk,
            standbyBucketLabel = formatStandbyBucket(standbyBucket),
            estimatedRamPressureMb = estRamMb,
            formFactorSafetyNote = safetyNote,
            highlights = highlights
        )
    }

    private fun buildFormFactorSafetyNote(
        packageName: String,
        formFactor: DeviceFormFactor,
        intel: BloatIntel
    ): String {
        val lower = packageName.lowercase()
        return when (formFactor) {
            DeviceFormFactor.TV -> when {
                lower == "com.google.android.tvlauncher" ->
                    "TV Guard: Install a replacement launcher (e.g., FLauncher/Projectivy) before disabling Leanback."
                lower.contains("tvinput") || lower.contains("hdmi") ->
                    "TV Guard: Protects live TV & HDMI input switching."
                intel.category == PackageCategory.TV_LEANBACK ->
                    "TV Ad/Rec Row: Safe candidate for Disable or Soft-Freeze to speed up TV UI."
                else -> ""
            }
            DeviceFormFactor.WEAR -> when {
                lower.contains("wearable") || lower.contains("watchface") ->
                    "Wear Guard: Confirm active watchface & phone companion sync before removal."
                else -> ""
            }
            DeviceFormFactor.AUTO -> when {
                lower.contains("projection.gearhead") || lower.contains("car.") ->
                    "Auto Guard: Protects head-unit projection & steering controls."
                else -> ""
            }
            DeviceFormFactor.HANDHELD_FIREOS -> when {
                lower.startsWith("com.amazon.firelauncher") ->
                    "Fire OS Guard: Often locked; use Soft-Freeze or custom launcher workaround."
                intel.category == PackageCategory.FIRE_OS_BLOAT ->
                    "Fire OS Tip: If pm uninstall fails, step down to pm suspend or AppOps Throttle."
                else -> ""
            }
            DeviceFormFactor.FOLDABLE -> when {
                lower.contains("hinge") || lower.contains("flex") || lower.contains("continuity") ->
                    "Foldable Guard: Protects posture/cover-screen continuity."
                else -> ""
            }
            else -> ""
        }
    }
}
