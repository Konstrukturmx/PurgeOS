// SPDX-License-Identifier: MIT
// Copyright (c) 2026 https://github.com/Konstrukturmx
package com.example.data.scanner

import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import com.example.domain.model.CapabilityReport
import com.example.domain.model.DeviceFormFactor
import com.example.domain.model.ExecutionMethod
import com.example.domain.model.OemFamily
import com.example.ui.util.DeviceIntents
import java.io.File

/**
 * Probes the current Android device form factor, OEM skin, and available
 * debloating control bridges without requesting any sensitive permissions.
 */
object DeviceCapabilityProber {

    const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
    const val CANTA_PACKAGE = "io.github.samolego.canta"

    private val commonSuPaths = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/system/app/Superuser.apk",
        "/data/adb/magisk",
        "/data/adb/ksu",
        "/data/adb/ap"
    )

    fun probe(context: Context, hasUsageAccess: Boolean): CapabilityReport {
        val pm = context.packageManager
        val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        val isTvMode = uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
            pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
        val isWatch = pm.hasSystemFeature(PackageManager.FEATURE_WATCH)
        val isAuto = pm.hasSystemFeature(PackageManager.FEATURE_AUTOMOTIVE)
        val isHinge = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            pm.hasSystemFeature(PackageManager.FEATURE_SENSOR_HINGE_ANGLE)
        } else {
            false
        }

        val manufacturer = Build.MANUFACTURER.orEmpty().lowercase()
        val model = Build.MODEL.orEmpty().lowercase()
        val smallestWidthDp = context.resources.configuration.smallestScreenWidthDp

        val oem = detectOem(manufacturer, model, isTvMode)
        val formFactor = detectFormFactor(
            isTv = isTvMode,
            isWatch = isWatch,
            isAuto = isAuto,
            isHinge = isHinge,
            smallestWidthDp = smallestWidthDp,
            oem = oem
        )

        val hasRoot = checkRootHint()
        val hasShizuku = isPackageInstalled(pm, SHIZUKU_PACKAGE)
        val hasCanta = isPackageInstalled(pm, CANTA_PACKAGE)
        val wifiIp = DeviceIntents.getLocalWifiIpAddress()
        val hasWifiIp = wifiIp != "192.168.1.x" && wifiIp.isNotBlank()

        val recommended = pickPrimaryMethod(
            hasRoot = hasRoot,
            hasShizuku = hasShizuku,
            hasCanta = hasCanta,
            hasWifiIp = hasWifiIp,
            formFactor = formFactor
        )

        val notes = buildList {
            add("Detected ${formFactor.displayName} running ${oem.displayName}.")
            if (hasRoot) add("Root binary hint found — Root & Systemless Module export available.")
            if (hasShizuku) add("Shizuku installed — privileged non-root shell ready.")
            if (hasCanta) add("Canta installed — direct handoff enabled.")
            if (!hasRoot && !hasShizuku && hasWifiIp) {
                add("Wireless ADB ready on local Wi-Fi ($wifiIp).")
            }
            if (oem == OemFamily.AMAZON_FIRE) {
                add("Fire OS often blocks pm uninstall; Soft-Freeze or AppOps Throttle auto-prioritized.")
            }
            if (formFactor == DeviceFormFactor.TV) {
                add("10-ft D-pad navigation & Leanback Launcher safety guards active.")
            }
            if (!hasUsageAccess) {
                add("Grant Usage Access to unlock live Standby Bucket & dormancy scoring.")
            }
        }

        return CapabilityReport(
            detectedFormFactor = formFactor,
            detectedOem = oem,
            hasRootBinary = hasRoot,
            hasShizukuInstalled = hasShizuku,
            hasCantaInstalled = hasCanta,
            hasUsageAccess = hasUsageAccess,
            hasWifiIp = hasWifiIp,
            wifiIp = wifiIp,
            recommendedPrimaryMethod = recommended,
            notes = notes
        )
    }

    fun detectOem(manufacturerLower: String, modelLower: String, isTv: Boolean): OemFamily {
        return when {
            manufacturerLower.contains("amazon") || modelLower.startsWith("aft") || modelLower.contains("kindle") ->
                OemFamily.AMAZON_FIRE
            manufacturerLower.contains("samsung") -> OemFamily.SAMSUNG
            manufacturerLower.contains("xiaomi") || manufacturerLower.contains("redmi") || manufacturerLower.contains("poco") ->
                OemFamily.XIAOMI
            manufacturerLower.contains("oneplus") || manufacturerLower.contains("oppo") || manufacturerLower.contains("realme") ->
                OemFamily.BBK_OPPO_ONEPLUS
            manufacturerLower.contains("vivo") || manufacturerLower.contains("iqoo") -> OemFamily.VIVO
            manufacturerLower.contains("google") -> OemFamily.GOOGLE_PIXEL
            manufacturerLower.contains("sony") -> OemFamily.SONY
            manufacturerLower.contains("motorola") || manufacturerLower.contains("moto") -> OemFamily.MOTOROLA
            isTv -> OemFamily.GENERIC_TV
            else -> OemFamily.AOSP
        }
    }

    fun detectFormFactor(
        isTv: Boolean,
        isWatch: Boolean,
        isAuto: Boolean,
        isHinge: Boolean,
        smallestWidthDp: Int,
        oem: OemFamily
    ): DeviceFormFactor {
        return when {
            isTv -> DeviceFormFactor.TV
            isWatch -> DeviceFormFactor.WEAR
            isAuto -> DeviceFormFactor.AUTO
            oem == OemFamily.AMAZON_FIRE -> DeviceFormFactor.HANDHELD_FIREOS
            isHinge -> DeviceFormFactor.FOLDABLE
            smallestWidthDp >= 600 -> DeviceFormFactor.TABLET
            else -> DeviceFormFactor.PHONE
        }
    }

    fun pickPrimaryMethod(
        hasRoot: Boolean,
        hasShizuku: Boolean,
        hasCanta: Boolean,
        hasWifiIp: Boolean,
        formFactor: DeviceFormFactor
    ): ExecutionMethod {
        return when {
            hasRoot -> ExecutionMethod.ROOT
            hasCanta && hasShizuku -> ExecutionMethod.CANTA_HANDOFF
            hasShizuku -> ExecutionMethod.SHIZUKU
            formFactor == DeviceFormFactor.TV || formFactor == DeviceFormFactor.WEAR || formFactor == DeviceFormFactor.AUTO ->
                ExecutionMethod.ADB
            formFactor == DeviceFormFactor.HANDHELD_FIREOS && !hasWifiIp ->
                ExecutionMethod.SOFT_FREEZE
            hasWifiIp -> ExecutionMethod.ADB
            else -> ExecutionMethod.GUIDED
        }
    }

    private fun checkRootHint(): Boolean {
        return commonSuPaths.any { path ->
            runCatching { File(path).exists() }.getOrDefault(false)
        }
    }

    private fun isPackageInstalled(pm: PackageManager, packageName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}
