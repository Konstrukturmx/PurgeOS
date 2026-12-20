// SPDX-License-Identifier: MIT
// Copyright (c) 2026 https://github.com/Konstrukturmx
package com.example.data.catalog

import com.example.domain.model.BloatIntel
import com.example.domain.model.DeviceFormFactor
import com.example.domain.model.PackageCategory
import com.example.domain.model.SafetyTier

/**
 * Modular OEM & Multi-Form-Factor bloat signature packs covering:
 * - Android TV / Google TV (Leanback ads, recommendation rows, vendor promos)
 * - Amazon Fire OS (ads, metrics, Silk/Alexa/Store background services)
 * - Wear OS smartwatches (safe vendor bloat + critical watchface/sync guards)
 * - Android Auto / Automotive head units (critical projection guards + demo bloat)
 * - Extra OEM packs (Samsung One UI, Xiaomi HyperOS/MIUI, BBK/ColorOS/OnePlus, Vivo, Motorola, Sony)
 */
object FormFactorBloatPacks {

    private data class PackRule(
        val tier: SafetyTier,
        val category: PackageCategory,
        val summary: String,
        val impactNote: String,
        val sourceTag: String,
        val neededBy: List<String> = emptyList()
    )

    private val exactRules: Map<String, PackRule> = mapOf(
        // --- Android TV / Google TV ---
        "com.google.android.tvlauncher" to PackRule(
            SafetyTier.EXPERT, PackageCategory.TV_LEANBACK,
            "Stock Google TV / Android TV Leanback home screen containing ad/recommendation rows.",
            "Install a replacement launcher (Projectivy/FLauncher) BEFORE disabling, or TV loses home screen.",
            "TV Pack",
            neededBy = listOf("Android TV Home UX")
        ),
        "com.google.android.apps.tv.launcherx" to PackRule(
            SafetyTier.EXPERT, PackageCategory.TV_LEANBACK,
            "Google TV LauncherX home experience with sponsored discovery rows.",
            "Install an alternative TV launcher first before disabling.",
            "TV Pack"
        ),
        "com.google.android.tvrecommendations" to PackRule(
            SafetyTier.RECOMMENDED, PackageCategory.TV_LEANBACK,
            "Android TV sponsored recommendation & channel feed daemon.",
            "Safe to disable for a faster, clutter-free TV launcher experience.",
            "TV Pack"
        ),
        "com.google.android.leanbacklauncher.recommendations" to PackRule(
            SafetyTier.RECOMMENDED, PackageCategory.TV_LEANBACK,
            "Legacy Leanback home recommendation row provider.",
            "Safe to disable; lowers idle RAM & network polling on TV boxes.",
            "TV Pack"
        ),
        "com.google.android.feedback" to PackRule(
            SafetyTier.RECOMMENDED, PackageCategory.TELEMETRY,
            "Google crash & feedback reporting service across phones, tablets & TVs.",
            "Safe to disable to stop diagnostic upload hooks.",
            "TV/OEM Pack"
        ),
        "com.android.tv.settings" to PackRule(
            SafetyTier.UNSAFE, PackageCategory.AOSP_CORE,
            "Primary Android TV system settings application.",
            "Critical — removing locks all TV network and display configuration.",
            "TV Guard"
        ),
        "com.sony.dtv.promotions" to PackRule(
            SafetyTier.RECOMMENDED, PackageCategory.TV_LEANBACK,
            "Sony Bravia promotional content carousel and marketing banner service.",
            "Safe to remove/disable on Bravia Google TV sets.",
            "Sony TV Pack"
        ),
        "com.sony.dtv.smarthelp" to PackRule(
            SafetyTier.RECOMMENDED, PackageCategory.TV_LEANBACK,
            "Sony Bravia help guide preload.",
            "Safe to disable if unused.",
            "Sony TV Pack"
        ),
        "com.xiaomi.mitv.tvmanager" to PackRule(
            SafetyTier.RECOMMENDED, PackageCategory.TV_LEANBACK,
            "Xiaomi Mi TV cleaner & background promo manager.",
            "Safe to disable on Mi Box / Mi TV sticks.",
            "Xiaomi TV Pack"
        ),
        "com.mitv.tvhome.atv" to PackRule(
            SafetyTier.ADVANCED, PackageCategory.TV_LEANBACK,
            "Xiaomi PatchWall recommendation channel launcher overlay.",
            "Safe if you use the standard Android TV or third-party launcher.",
            "Xiaomi TV Pack"
        ),
        "com.netflix.ninja" to PackRule(
            SafetyTier.ADVANCED, PackageCategory.SOCIAL_PRELOAD,
            "Preloaded Android TV Netflix client.",
            "Safe to disable if you do not subscribe; frees TV RAM & updates.",
            "TV Pack"
        ),
        "com.amazon.amazonvideo.livingroom" to PackRule(
            SafetyTier.ADVANCED, PackageCategory.SOCIAL_PRELOAD,
            "Preloaded Prime Video TV client.",
            "Safe to disable if unused.",
            "TV Pack"
        ),

        // --- Amazon Fire OS ---
        "com.amazon.kindle.kso" to PackRule(
            SafetyTier.RECOMMENDED, PackageCategory.FIRE_OS_BLOAT,
            "Amazon Special Offers / lockscreen ad delivery daemon.",
            "Try Soft-Freeze or AppOps Throttle if Fire OS blocks uninstall.",
            "Fire OS Pack"
        ),
        "com.amazon.device.metrics" to PackRule(
            SafetyTier.RECOMMENDED, PackageCategory.FIRE_OS_BLOAT,
            "Amazon device telemetry & metric upload service.",
            "High-impact privacy & background CPU win on Fire tablets/sticks.",
            "Fire OS Pack"
        ),
        "com.amazon.device.software.ota" to PackRule(
            SafetyTier.EXPERT, PackageCategory.FIRE_OS_BLOAT,
            "Fire OS over-the-air firmware updater.",
            "Disabling pauses security patches; verify before changing.",
            "Fire OS Pack"
        ),
        "com.amazon.client.metrics" to PackRule(
            SafetyTier.RECOMMENDED, PackageCategory.FIRE_OS_BLOAT,
            "Amazon background client telemetry collector.",
            "Safe to disable or suspend to cut Fire OS idle drain.",
            "Fire OS Pack"
        ),
        "com.amazon.advertisingidsettings" to PackRule(
            SafetyTier.RECOMMENDED, PackageCategory.FIRE_OS_BLOAT,
            "Amazon advertising ID tracking configuration service.",
            "Safe to disable or restrict via DNS Shield.",
            "Fire OS Pack"
        ),
        "com.amazon.firelauncher" to PackRule(
            SafetyTier.UNSAFE, PackageCategory.FIRE_OS_BLOAT,
            "Amazon Fire OS home screen launcher.",
            "Locked by Fire OS; disabling without a tested custom launcher breaks Home.",
            "Fire OS Guard"
        ),
        "com.amazon.windowshop" to PackRule(
            SafetyTier.RECOMMENDED, PackageCategory.FIRE_OS_BLOAT,
            "Preloaded Amazon Shopping tablet app.",
            "Safe to disable if you do not shop on this Fire tablet.",
            "Fire OS Pack"
        ),
        "com.amazon.kindle" to PackRule(
            SafetyTier.ADVANCED, PackageCategory.FIRE_OS_BLOAT,
            "Amazon Kindle e-reader preload.",
            "Safe to suspend/disable on gaming or TV-mounted Fire tablets.",
            "Fire OS Pack"
        ),

        // --- Wear OS Smartwatches ---
        "com.google.android.wearable.app" to PackRule(
            SafetyTier.UNSAFE, PackageCategory.WEAR_COMPANION,
            "Core Wear OS companion bridge linking watch and phone.",
            "Critical — removing disconnects watch notifications and syncing.",
            "Wear Guard"
        ),
        "com.google.android.wearable.sysui" to PackRule(
            SafetyTier.UNSAFE, PackageCategory.WEAR_COMPANION,
            "Core Wear OS system UI & watchface host.",
            "Critical — removing causes watch UI crash.",
            "Wear Guard"
        ),
        "com.google.android.apps.wearable.retailattractloop" to PackRule(
            SafetyTier.RECOMMENDED, PackageCategory.WEAR_COMPANION,
            "Store demo attract-loop video package on Wear OS.",
            "Safe to remove to reclaim scarce smartwatch storage.",
            "Wear Pack"
        ),
        "com.samsung.android.watch.watchface.basic" to PackRule(
            SafetyTier.ADVANCED, PackageCategory.WEAR_COMPANION,
            "Optional preinstalled Galaxy Watch face.",
            "Safe to remove only if another watchface is active.",
            "Wear Pack"
        ),

        // --- Android Auto / Automotive Head Units ---
        "com.google.android.projection.gearhead" to PackRule(
            SafetyTier.EXPERT, PackageCategory.AUTO_HEADUNIT,
            "Android Auto projection service for car head units.",
            "Do NOT remove on phones/head units used for Android Auto navigation.",
            "Auto Guard"
        ),
        "com.android.car.settings" to PackRule(
            SafetyTier.UNSAFE, PackageCategory.AOSP_CORE,
            "Android Automotive OS vehicle settings interface.",
            "Critical — blocks climate, audio, and connectivity settings.",
            "Auto Guard"
        ),
        "com.android.car.developeroptions" to PackRule(
            SafetyTier.UNSAFE, PackageCategory.AOSP_CORE,
            "Android Automotive developer options panel.",
            "Keep enabled for Wireless ADB & recovery diagnostics.",
            "Auto Guard"
        ),

        // --- Extra Phone/Tablet OEM Packs ---
        "com.samsung.android.rubin.app" to PackRule(
            SafetyTier.RECOMMENDED, PackageCategory.TELEMETRY,
            "Samsung Customization Service behavioral analytics & targeted suggestions.",
            "Safe to disable; noticeably reduces background wakeups on One UI.",
            "Samsung Pack"
        ),
        "com.samsung.android.game.gos" to PackRule(
            SafetyTier.ADVANCED, PackageCategory.OEM_BLOAT,
            "Samsung Game Optimizing Service (background throttle daemon).",
            "Often throttled/disabled by gamers for steadier frame pacing.",
            "Samsung Gamer Pack"
        ),
        "com.samsung.android.bixby.agent" to PackRule(
            SafetyTier.ADVANCED, PackageCategory.OEM_BLOAT,
            "Samsung Bixby Voice assistant daemon.",
            "Safe to remove if you use Google Assistant or no voice assistant.",
            "Samsung Pack"
        ),
        "com.miui.msa.global" to PackRule(
            SafetyTier.RECOMMENDED, PackageCategory.TELEMETRY,
            "MIUI System Ads (MSA) ad delivery & promo daemon.",
            "Top-priority bloat removal on Xiaomi / Redmi / Poco devices.",
            "Xiaomi Pack"
        ),
        "com.miui.daemon" to PackRule(
            SafetyTier.RECOMMENDED, PackageCategory.TELEMETRY,
            "MIUI background diagnostic & usage telemetry daemon.",
            "Safe to remove; cuts idle CPU and network usage.",
            "Xiaomi Pack"
        ),
        "com.xiaomi.joyose" to PackRule(
            SafetyTier.ADVANCED, PackageCategory.OEM_BLOAT,
            "Xiaomi cloud game/SMS helper often tied to thermal/FPS throttling.",
            "Verify SMS/VoLTE if using Chinese HyperOS builds.",
            "Xiaomi Gamer Pack"
        ),
        "com.heytap.market" to PackRule(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "Oppo / Realme / OnePlus HeyTap promotional App Market.",
            "Safe to disable if you use Google Play or F-Droid.",
            "BBK Pack"
        ),
        "com.oplus.crashbox" to PackRule(
            SafetyTier.RECOMMENDED, PackageCategory.TELEMETRY,
            "ColorOS / OxygenOS background crash telemetry uploader.",
            "Safe to disable.",
            "BBK Pack"
        ),
        "com.vivo.appstore" to PackRule(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "Vivo / iQOO preinstalled promotional V-Appstore.",
            "Safe to disable if unused.",
            "Vivo Pack"
        ),
        "com.motorola.ccc.notification" to PackRule(
            SafetyTier.RECOMMENDED, PackageCategory.TELEMETRY,
            "Motorola customer care & promotional notification service.",
            "Safe to disable.",
            "Motorola Pack"
        ),
        "com.motorola.demo" to PackRule(
            SafetyTier.RECOMMENDED, PackageCategory.OEM_BLOAT,
            "Motorola retail demo showcase app.",
            "Safe to remove.",
            "Motorola Pack"
        )
    )

    fun lookup(packageName: String, formFactor: DeviceFormFactor): BloatIntel? {
        val rule = exactRules[packageName] ?: return null
        // Extra safety lock when running on the matching specialized form factor
        val adjustedTier = when {
            formFactor == DeviceFormFactor.TV && packageName == "com.google.android.tvlauncher" -> SafetyTier.EXPERT
            formFactor == DeviceFormFactor.AUTO && packageName == "com.google.android.projection.gearhead" -> SafetyTier.UNSAFE
            else -> rule.tier
        }
        return BloatIntel(
            safetyTier = adjustedTier,
            category = rule.category,
            summary = rule.summary,
            impactNote = rule.impactNote,
            isCurated = true,
            sourceTag = rule.sourceTag,
            neededBy = rule.neededBy
        )
    }

    fun heuristicMatch(packageName: String): BloatIntel? {
        val lower = packageName.lowercase()
        return when {
            lower.startsWith("com.amazon.device.") && (lower.contains("metric") || lower.contains("ad") || lower.contains("telemetry")) ->
                BloatIntel(
                    SafetyTier.RECOMMENDED, PackageCategory.FIRE_OS_BLOAT,
                    "Amazon Fire OS telemetry or advertising background component.",
                    "Safe to suspend, throttle, or disable.",
                    isCurated = false,
                    sourceTag = "Fire OS Heuristic"
                )
            lower.contains("leanbacklauncher") && lower.contains("recommend") ->
                BloatIntel(
                    SafetyTier.RECOMMENDED, PackageCategory.TV_LEANBACK,
                    "Android TV recommendation/ad row feed service.",
                    "Safe to disable for faster TV navigation.",
                    isCurated = false,
                    sourceTag = "TV Heuristic"
                )
            lower.startsWith("com.android.tv.") && lower.contains("input") ->
                BloatIntel(
                    SafetyTier.UNSAFE, PackageCategory.AOSP_CORE,
                    "Android TV live input / HDMI source bridge.",
                    "Critical on TVs — do not remove.",
                    isCurated = false,
                    sourceTag = "TV Guard"
                )
            else -> null
        }
    }
}
