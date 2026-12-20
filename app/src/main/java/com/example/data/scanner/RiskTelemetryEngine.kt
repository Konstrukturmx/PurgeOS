package com.example.data.scanner

import com.example.domain.model.PackageCategory
import com.example.domain.model.RiskAssessment
import com.example.domain.model.RiskLevel

/**
 * Deterministic, fully local manifest & component analyzer that computes
 * an explainable 0–100 Battery, Wake-Lock, and Tracker Risk Score.
 */
object RiskTelemetryEngine {

    private val trackerSignatures: List<Pair<String, String>> = listOf(
        "com.google.firebase.analytics" to "Firebase Analytics",
        "com.google.android.gms.measurement" to "Google Measurement",
        "com.google.firebase.crashlytics" to "Crashlytics",
        "com.google.android.gms.ads" to "Google AdMob",
        "com.google.ads." to "Google Ads",
        "com.facebook.ads" to "Meta Audience Network",
        "com.facebook.appevents" to "Meta App Events",
        "com.facebook.analytics" to "Meta Analytics",
        "com.appsflyer." to "AppsFlyer",
        "com.adjust.sdk" to "Adjust",
        "com.applovin." to "AppLovin",
        "com.ironsource." to "ironSource",
        "com.unity3d.ads" to "Unity Ads",
        "com.unity3d.services" to "Unity Services",
        "com.bytedance.sdk.openadsdk" to "Pangle / ByteDance Ads",
        "com.vungle." to "Vungle / Liftoff",
        "com.inmobi." to "InMobi",
        "com.chartboost." to "Chartboost",
        "com.mbridge." to "Mintegral",
        "com.mopub." to "MoPub",
        "com.tapjoy." to "Tapjoy",
        "com.bugsnag." to "Bugsnag",
        "io.sentry." to "Sentry",
        "com.mixpanel." to "Mixpanel",
        "com.amplitude." to "Amplitude",
        "com.flurry." to "Flurry Analytics",
        "com.segment.analytics" to "Segment",
        "com.braze." to "Braze",
        "com.appboy." to "Braze / Appboy",
        "com.onesignal." to "OneSignal",
        "io.branch." to "Branch Metrics",
        "com.kochava." to "Kochava",
        "com.singular." to "Singular",
        "com.tenjin." to "Tenjin",
        "com.clevertap." to "CleverTap",
        "com.moengage." to "MoEngage",
        "com.yandex.metrica" to "AppMetrica",
        "com.huawei.hms.analytics" to "Huawei HMS Analytics",
        "com.miui.analytics" to "MIUI Analytics",
        "com.miui.msa" to "MIUI System Ads",
        "com.samsung.android.rubin" to "Samsung Rubin",
        "com.samsung.android.diagmonagent" to "Samsung DiagMon",
        "com.dti." to "Digital Turbine",
        "com.aura.oobe" to "ironSource Aura",
        "com.amazon.device.ads" to "Amazon Ads",
        "com.criteo." to "Criteo",
        "com.datadog." to "Datadog",
        "com.newrelic." to "New Relic",
        "com.dynatrace." to "Dynatrace"
    )

    fun detectTrackersInNames(packageName: String, componentNames: List<String>): List<String> {
        val found = linkedSetOf<String>()
        val pkgLower = packageName.lowercase()
        for ((sig, label) in trackerSignatures) {
            if (pkgLower.contains(sig)) {
                found.add(label)
            }
        }
        for (raw in componentNames) {
            val lower = raw.lowercase()
            for ((sig, label) in trackerSignatures) {
                if (lower.contains(sig)) {
                    found.add(label)
                }
            }
        }
        return found.toList().sorted()
    }

    fun assessPackageRisk(
        packageName: String,
        requestedPermissions: List<String>,
        componentNames: List<String>,
        category: PackageCategory,
        isPersistent: Boolean,
        isSystemApp: Boolean,
        lastUsedTimeMs: Long?,
        foregroundTime30dMs: Long?
    ): RiskAssessment {
        val shortPerms = requestedPermissions.map { it.substringAfterLast('.') }.toSet()

        val wakeLock = "WAKE_LOCK" in shortPerms
        val bootStart = "RECEIVE_BOOT_COMPLETED" in shortPerms
        val batteryExemption = "REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" in shortPerms
        val backgroundLoc = "ACCESS_BACKGROUND_LOCATION" in shortPerms
        val fgService = "FOREGROUND_SERVICE" in shortPerms ||
            shortPerms.any { it.startsWith("FOREGROUND_SERVICE_") }
        val usageStats = "PACKAGE_USAGE_STATS" in shortPerms
        val adId = "AD_ID" in shortPerms || "ACCESS_ADSERVICES_AD_ID" in shortPerms
        val overlay = "SYSTEM_ALERT_WINDOW" in shortPerms
        val trackers = detectTrackersInNames(packageName, componentNames)

        var score = 0
        val signals = mutableListOf<String>()

        if (trackers.isNotEmpty()) {
            val trackerPoints = (trackers.size * 10).coerceAtMost(35)
            score += trackerPoints
            signals += "${trackers.size} tracker/ad signature(s): ${trackers.take(3).joinToString(", ")}"
        }

        if (category == PackageCategory.TELEMETRY) {
            score += 20
            signals += "Classified as telemetry / diagnostic uploader"
        } else if (category == PackageCategory.CARRIER || category == PackageCategory.SOCIAL_PRELOAD) {
            score += 12
            signals += "Partner preload or carrier promotional package"
        }

        if (wakeLock) {
            score += 12
            signals += "Holds WAKE_LOCK (can prevent CPU deep sleep)"
        }
        if (bootStart) {
            score += 10
            signals += "Auto-starts on device boot (RECEIVE_BOOT_COMPLETED)"
        }
        if (batteryExemption) {
            score += 14
            signals += "Can request battery optimization exemption"
        }
        if (backgroundLoc) {
            score += 16
            signals += "Declares continuous background location access"
        }
        if (fgService) {
            score += 6
            signals += "Declares persistent foreground service capability"
        }
        if (adId) {
            score += 10
            signals += "Accesses Advertising ID / AdServices API"
        }
        if (usageStats && !isSystemApp) {
            score += 8
            signals += "Requests usage stats monitoring across apps"
        }
        if (overlay) {
            score += 6
            signals += "Can draw overlays over other apps"
        }

        // Factor in 30-day dormancy telemetry when Usage Access is granted
        if (lastUsedTimeMs != null) {
            val thirtyDaysAgo = System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000
            val dormant = lastUsedTimeMs == 0L || lastUsedTimeMs < thirtyDaysAgo
            if (dormant && (wakeLock || bootStart || trackers.isNotEmpty())) {
                score += 10
                signals += "Dormant 30d+ while keeping background hooks"
            } else if (foregroundTime30dMs != null && foregroundTime30dMs < 5 * 60_000L && wakeLock && bootStart) {
                score += 5
                signals += "Low usage with boot & wake-lock privileges"
            }
        }

        if (isPersistent) {
            signals += "ROM marks process persistent in RAM"
        }

        val clamped = score.coerceIn(0, 100)
        val level = when {
            clamped >= 60 -> RiskLevel.HIGH
            clamped >= 40 -> RiskLevel.ELEVATED
            clamped >= 20 -> RiskLevel.MODERATE
            else -> RiskLevel.LOW
        }

        if (signals.isEmpty()) {
            signals += "Minimal background permissions and no known tracker signatures."
        }

        return RiskAssessment(
            score = clamped,
            level = level,
            wakeLockDetected = wakeLock,
            bootStartDetected = bootStart,
            batteryExemptionDetected = batteryExemption,
            backgroundLocationDetected = backgroundLoc,
            foregroundServiceDetected = fgService,
            detectedTrackers = trackers,
            signals = signals
        )
    }
}
