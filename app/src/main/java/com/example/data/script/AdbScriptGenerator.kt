// SPDX-License-Identifier: MIT
// Copyright (c) 2026 https://github.com/Konstrukturmx
package com.example.data.script

import android.os.Build
import com.example.data.local.DebloatActionEntity
import com.example.domain.model.AdbScriptFormat
import com.example.domain.model.AdbScriptMode
import com.example.domain.model.DevicePackage
import com.example.domain.model.ExecutionMethod
import com.example.domain.model.RestoreItemStatus
import com.example.domain.model.SnapshotDiffItem
import com.example.domain.model.SnapshotDiffResult
import com.example.domain.model.SnapshotPackageEntry
import com.example.domain.model.StateBackupBundle
import com.example.domain.model.StateBackupPackage
import com.example.domain.model.StateRestoreItem
import com.example.domain.model.StateRestorePlan
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AdbScriptGenerator {

    private val SAFE_PKG_REGEX = Regex("^[a-zA-Z0-9_.-]+$")
    private val SAFE_HOST_REGEX = Regex("^[a-zA-Z0-9.:\\[\\]-]+$")
    private val DIGITS_ONLY_REGEX = Regex("[^0-9]")

    fun sanitizePackageName(raw: String): String =
        raw.trim().takeIf { it.isNotEmpty() && SAFE_PKG_REGEX.matches(it) }.orEmpty()

    fun effectiveModeFor(mode: AdbScriptMode, method: ExecutionMethod): AdbScriptMode = when (method) {
        ExecutionMethod.SOFT_FREEZE ->
            if (mode == AdbScriptMode.UNSUSPEND_USER_0) mode else AdbScriptMode.SUSPEND_USER_0
        ExecutionMethod.APPOPS_THROTTLE ->
            if (mode == AdbScriptMode.APPOPS_RESET) mode else AdbScriptMode.APPOPS_THROTTLE
        else -> mode
    }

    fun singlePackageCommand(
        packageName: String,
        mode: AdbScriptMode,
        method: ExecutionMethod = ExecutionMethod.ADB
    ): String {
        val pkg = sanitizePackageName(packageName).ifBlank { return "# Invalid package identifier" }
        val resolvedMode = effectiveModeFor(mode, method)
        val inner = when (resolvedMode) {
            AdbScriptMode.APPOPS_THROTTLE ->
                "cmd appops set $pkg RUN_ANY_IN_BACKGROUND ignore && cmd appops set $pkg WAKE_LOCK ignore && am set-standby-bucket $pkg restricted"
            AdbScriptMode.APPOPS_RESET ->
                "cmd appops reset $pkg && am set-standby-bucket $pkg active"
            AdbScriptMode.STANDBY_RESTRICTED ->
                "am set-standby-bucket $pkg restricted"
            else -> "${resolvedMode.commandPrefix} $pkg"
        }
        return when (method) {
            ExecutionMethod.ROOT -> "su -c \"$inner\""
            ExecutionMethod.SHIZUKU -> "rish -c \"$inner\""
            ExecutionMethod.SOFT_FREEZE -> "adb shell $inner"
            ExecutionMethod.APPOPS_THROTTLE -> "adb shell \"$inner\""
            ExecutionMethod.MAGISK_MODULE -> "# Systemless REPLACE= target: $pkg (export .zip module)"
            ExecutionMethod.CANTA_HANDOFF -> "# Canta target: $pkg (open Canta with Shizuku)"
            ExecutionMethod.DNS_SHIELD -> "# DNS Shield target: $pkg (export blocklist)"
            ExecutionMethod.ADB, ExecutionMethod.GUIDED -> if (inner.contains("&&")) "adb shell \"$inner\"" else "adb shell $inner"
        }
    }

    fun wirelessPairCommand(ip: String, pairPort: String, code: String): String {
        val rawHost = ip.trim()
        val host = rawHost.takeIf { it.isNotEmpty() && SAFE_HOST_REGEX.matches(it) } ?: "192.168.x.x"
        val port = pairPort.replace(DIGITS_ONLY_REGEX, "").ifBlank { "PAIR_PORT" }
        val pin = code.replace(DIGITS_ONLY_REGEX, "").ifBlank { "000000" }
        return "adb pair $host:$port $pin"
    }

    fun wirelessConnectCommand(ip: String, connectPort: String): String {
        val rawHost = ip.trim()
        val host = rawHost.takeIf { it.isNotEmpty() && SAFE_HOST_REGEX.matches(it) } ?: "192.168.x.x"
        val port = connectPort.replace(DIGITS_ONLY_REGEX, "").ifBlank { "CONNECT_PORT" }
        return "adb connect $host:$port"
    }

    fun inverseModeFor(mode: AdbScriptMode): AdbScriptMode = when (mode) {
        AdbScriptMode.UNINSTALL_USER_0 -> AdbScriptMode.RESTORE_INSTALL
        AdbScriptMode.DISABLE_USER_0 -> AdbScriptMode.RESTORE_ENABLE
        AdbScriptMode.SUSPEND_USER_0 -> AdbScriptMode.UNSUSPEND_USER_0
        AdbScriptMode.APPOPS_THROTTLE, AdbScriptMode.STANDBY_RESTRICTED -> AdbScriptMode.APPOPS_RESET
        else -> mode
    }

    fun generateScript(
        packages: List<String>,
        mode: AdbScriptMode,
        format: AdbScriptFormat,
        profileName: String = "Custom Selection",
        method: ExecutionMethod = ExecutionMethod.ADB
    ): String {
        val cleanPackages = packages.mapNotNull { sanitizePackageName(it).takeIf(String::isNotBlank) }.distinct()
        if (cleanPackages.isEmpty()) {
            return "# Select at least one package or preset to generate verified commands."
        }
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        val effectiveMethod = if (method == ExecutionMethod.GUIDED) ExecutionMethod.ADB else method
        val effectiveMode = effectiveModeFor(mode, effectiveMethod)

        if (effectiveMethod == ExecutionMethod.MAGISK_MODULE ||
            effectiveMethod == ExecutionMethod.CANTA_HANDOFF ||
            effectiveMethod == ExecutionMethod.DNS_SHIELD
        ) {
            return buildString {
                appendLine("# PurgeOS ${effectiveMethod.label} — $profileName (${cleanPackages.size} packages)")
                appendLine("# Generated: $timestamp")
                appendLine("# ${effectiveMethod.description}")
                appendLine()
                cleanPackages.forEach { pkg ->
                    appendLine(singlePackageCommand(pkg, effectiveMode, effectiveMethod))
                }
            }.trimEnd()
        }

        return when (format) {
            AdbScriptFormat.RAW_COMMANDS -> buildString {
                appendLine("# PurgeOS ${effectiveMethod.label} Queue — $profileName (${cleanPackages.size} packages)")
                appendLine("# Mode: ${effectiveMode.label} | Generated: $timestamp")
                appendLine()
                cleanPackages.forEach { pkg ->
                    appendLine(singlePackageCommand(pkg, effectiveMode, effectiveMethod))
                }
            }.trimEnd()

            AdbScriptFormat.BASH_SH -> buildString {
                appendLine("#!/usr/bin/env bash")
                appendLine("# PurgeOS ${effectiveMethod.label} Script — $profileName")
                appendLine("# Mode: ${effectiveMode.label} | Packages: ${cleanPackages.size} | Generated: $timestamp")
                appendLine("set -u")
                appendLine()
                when (effectiveMethod) {
                    ExecutionMethod.SHIZUKU -> {
                        appendLine("if ! command -v rish >/dev/null 2>&1; then")
                        appendLine("  echo 'Error: Shizuku rish helper not found in PATH.'")
                        appendLine("  exit 1")
                        appendLine("fi")
                    }
                    ExecutionMethod.ROOT -> {
                        appendLine("if ! command -v su >/dev/null 2>&1; then")
                        appendLine("  echo 'Error: su binary not found. Root access required.'")
                        appendLine("  exit 1")
                        appendLine("fi")
                    }
                    else -> {
                        appendLine("if ! command -v adb >/dev/null 2>&1; then")
                        appendLine("  echo 'Error: adb not found in PATH. Install Android Platform-Tools.'")
                        appendLine("  exit 1")
                        appendLine("fi")
                        appendLine("echo 'Waiting for connected ADB device...'")
                        appendLine("adb wait-for-device")
                    }
                }
                appendLine()
                cleanPackages.forEachIndexed { idx, pkg ->
                    appendLine("echo \"[${idx + 1}/${cleanPackages.size}] ${effectiveMode.label}: $pkg\"")
                    appendLine("${singlePackageCommand(pkg, effectiveMode, effectiveMethod)} || echo \"  -> Blocked/Failed: $pkg (use PurgeOS fallback step)\"")
                }
                appendLine("echo 'PurgeOS batch complete.'")
            }.trimEnd()

            AdbScriptFormat.WINDOWS_BAT -> buildString {
                appendLine("@echo off")
                appendLine("REM PurgeOS ${effectiveMethod.label} Script - $profileName")
                appendLine("REM Mode: ${effectiveMode.label} | Packages: ${cleanPackages.size} | Generated: $timestamp")
                if (effectiveMethod == ExecutionMethod.ADB || effectiveMethod == ExecutionMethod.SOFT_FREEZE || effectiveMethod == ExecutionMethod.APPOPS_THROTTLE) {
                    appendLine("echo Checking ADB connection...")
                    appendLine("adb wait-for-device")
                }
                appendLine()
                cleanPackages.forEachIndexed { i, pkg ->
                    appendLine("echo [${i + 1}/${cleanPackages.size}] ${effectiveMode.label} $pkg")
                    appendLine(singlePackageCommand(pkg, effectiveMode, effectiveMethod))
                }
                appendLine()
                appendLine("echo PurgeOS batch complete.")
                appendLine("pause")
            }.trimEnd()

            AdbScriptFormat.POWERSHELL_PS1 -> buildString {
                appendLine("# PurgeOS ${effectiveMethod.label} PowerShell Script — $profileName")
                appendLine("# Mode: ${effectiveMode.label} | Packages: ${cleanPackages.size} | Generated: $timestamp")
                appendLine("\$ErrorActionPreference = 'Continue'")
                if (effectiveMethod == ExecutionMethod.ADB || effectiveMethod == ExecutionMethod.SOFT_FREEZE || effectiveMethod == ExecutionMethod.APPOPS_THROTTLE) {
                    appendLine("adb wait-for-device")
                }
                cleanPackages.forEachIndexed { idx, pkg ->
                    appendLine("Write-Host \"[${idx + 1}/${cleanPackages.size}] ${effectiveMode.label} $pkg\" -ForegroundColor Cyan")
                    appendLine(singlePackageCommand(pkg, effectiveMode, effectiveMethod))
                }
                appendLine("Write-Host 'PurgeOS batch complete.' -ForegroundColor Green")
            }.trimEnd()
        }
    }

    fun exportProfileJson(name: String, description: String, packages: List<String>): String {
        val root = JSONObject()
        root.put("schema", "purgeos-profile-v1")
        root.put("name", name)
        root.put("description", description)
        root.put("exportedAt", System.currentTimeMillis())
        val array = JSONArray()
        packages.mapNotNull { sanitizePackageName(it).takeIf(String::isNotBlank) }.distinct().forEach { array.put(it) }
        root.put("packages", array)
        return root.toString(2)
    }

    fun parseProfileJson(rawJson: String): Triple<String, String, List<String>>? {
        return try {
            val trimmed = rawJson.trim()
            if (trimmed.startsWith("[")) {
                val arr = JSONArray(trimmed)
                val list = (0 until arr.length()).mapNotNull { sanitizePackageName(arr.optString(it)).takeIf(String::isNotBlank) }
                return Triple("Imported List", "Imported JSON package array", list.distinct())
            }
            val obj = JSONObject(trimmed)
            val name = obj.optString("name", "Imported Preset").ifBlank { "Imported Preset" }
            val desc = obj.optString("description", "Imported debloat profile")
            val arr = obj.optJSONArray("packages") ?: return null
            val list = (0 until arr.length()).mapNotNull { sanitizePackageName(arr.optString(it)).takeIf(String::isNotBlank) }
            Triple(name, desc, list.distinct())
        } catch (_: Exception) {
            null
        }
    }

    // --- Snapshot Manifest Serialization & Diffing ---
    fun encodeSnapshotManifest(packages: List<DevicePackage>): String {
        val arr = JSONArray()
        for (pkg in packages) {
            val obj = JSONObject()
            obj.put("p", pkg.packageName)
            obj.put("n", pkg.appName)
            obj.put("e", pkg.isEnabled)
            obj.put("s", pkg.isSystemApp)
            obj.put("b", pkg.apkSizeBytes)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeSnapshotManifest(manifestJson: String): List<SnapshotPackageEntry> {
        if (manifestJson.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(manifestJson)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val pkg = obj.optString("p").takeIf(String::isNotBlank) ?: return@mapNotNull null
                SnapshotPackageEntry(
                    packageName = pkg,
                    appName = obj.optString("n", pkg),
                    isEnabled = obj.optBoolean("e", true),
                    isSystemApp = obj.optBoolean("s", false),
                    apkSizeBytes = obj.optLong("b", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun computeSnapshotDiff(
        baseLabel: String,
        baseScore: Int,
        baseEntries: List<SnapshotPackageEntry>,
        targetLabel: String,
        targetScore: Int,
        targetEntries: List<SnapshotPackageEntry>
    ): SnapshotDiffResult {
        val baseMap = baseEntries.associateBy { it.packageName }
        val targetMap = targetEntries.associateBy { it.packageName }

        val removed = mutableListOf<SnapshotDiffItem>()
        val disabled = mutableListOf<SnapshotDiffItem>()
        val reEnabled = mutableListOf<SnapshotDiffItem>()
        val added = mutableListOf<SnapshotDiffItem>()

        for ((pkgName, base) in baseMap) {
            val target = targetMap[pkgName]
            if (target == null) {
                removed += SnapshotDiffItem(
                    packageName = pkgName,
                    appName = base.appName,
                    isSystemApp = base.isSystemApp,
                    apkSizeBytes = base.apkSizeBytes,
                    detailNote = if (base.isSystemApp) "Removed for user 0" else "Uninstalled"
                )
            } else if (base.isEnabled && !target.isEnabled) {
                disabled += SnapshotDiffItem(
                    packageName = pkgName,
                    appName = target.appName,
                    isSystemApp = target.isSystemApp,
                    apkSizeBytes = target.apkSizeBytes,
                    detailNote = "Disabled / frozen"
                )
            } else if (!base.isEnabled && target.isEnabled) {
                reEnabled += SnapshotDiffItem(
                    packageName = pkgName,
                    appName = target.appName,
                    isSystemApp = target.isSystemApp,
                    apkSizeBytes = target.apkSizeBytes,
                    detailNote = "Re-enabled"
                )
            }
        }

        for ((pkgName, target) in targetMap) {
            if (pkgName !in baseMap) {
                added += SnapshotDiffItem(
                    packageName = pkgName,
                    appName = target.appName,
                    isSystemApp = target.isSystemApp,
                    apkSizeBytes = target.apkSizeBytes,
                    detailNote = if (target.isEnabled) "Newly installed" else "Installed (disabled)"
                )
            }
        }

        val baseBytes = baseEntries.sumOf { it.apkSizeBytes }
        val targetBytes = targetEntries.sumOf { it.apkSizeBytes }

        return SnapshotDiffResult(
            baseLabel = baseLabel,
            targetLabel = targetLabel,
            packageDelta = targetEntries.size - baseEntries.size,
            bytesDelta = targetBytes - baseBytes,
            cleanlinessDelta = targetScore - baseScore,
            removed = removed.sortedBy { it.appName.lowercase() },
            disabled = disabled.sortedBy { it.appName.lowercase() },
            reEnabled = reEnabled.sortedBy { it.appName.lowercase() },
            added = added.sortedBy { it.appName.lowercase() }
        )
    }

    // --- Full Disabled-State Backup & Restore ---
    fun exportStateBackupJson(packages: List<DevicePackage>): String {
        val disabled = packages.filter { !it.isEnabled }
        val root = JSONObject()
        root.put("schema", "purgeos-state-backup-v1")
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        val release = Build.VERSION.RELEASE.orEmpty().ifBlank { "?" }
        root.put("deviceModel", "$manufacturer $model".trim().ifBlank { "Android Device" })
        root.put("androidVersion", "Android $release (API ${Build.VERSION.SDK_INT})")
        root.put("exportedAt", System.currentTimeMillis())

        val arr = JSONArray()
        disabled.sortedBy { it.packageName }.forEach { pkg ->
            val obj = JSONObject()
            obj.put("packageName", pkg.packageName)
            obj.put("appName", pkg.appName)
            obj.put("isSystemApp", pkg.isSystemApp)
            arr.put(obj)
        }
        root.put("disabledPackages", arr)
        return root.toString(2)
    }

    fun parseStateBackupJson(rawJson: String): StateBackupBundle? {
        return try {
            val obj = JSONObject(rawJson.trim())
            val arr = obj.optJSONArray("disabledPackages") ?: return null
            val list = (0 until arr.length()).mapNotNull { i ->
                val item = arr.optJSONObject(i) ?: return@mapNotNull null
                val pkg = sanitizePackageName(item.optString("packageName")).takeIf(String::isNotBlank)
                    ?: return@mapNotNull null
                StateBackupPackage(
                    packageName = pkg,
                    appName = item.optString("appName", pkg),
                    isSystemApp = item.optBoolean("isSystemApp", false)
                )
            }.distinctBy { it.packageName }

            StateBackupBundle(
                deviceModel = obj.optString("deviceModel", "Unknown Device"),
                androidVersion = obj.optString("androidVersion", "Android"),
                exportedAt = obj.optLong("exportedAt", 0L),
                disabledPackages = list
            )
        } catch (_: Exception) {
            null
        }
    }

    fun buildStateRestorePlan(
        bundle: StateBackupBundle,
        livePackages: List<DevicePackage>
    ): StateRestorePlan {
        val liveMap = livePackages.associateBy { it.packageName }
        val items = bundle.disabledPackages.map { entry ->
            val live = liveMap[entry.packageName]
            val status = when {
                live == null -> RestoreItemStatus.NOT_INSTALLED
                live.isEnabled -> RestoreItemStatus.NEEDS_DISABLE
                else -> RestoreItemStatus.ALREADY_DISABLED
            }
            StateRestoreItem(
                packageName = entry.packageName,
                appName = live?.appName ?: entry.appName,
                isSystemApp = live?.isSystemApp ?: entry.isSystemApp,
                status = status
            )
        }.sortedBy { it.status.ordinal }

        return StateRestorePlan(
            sourceDevice = bundle.deviceModel,
            sourceAndroid = bundle.androidVersion,
            exportedAt = bundle.exportedAt,
            items = items
        )
    }

    private fun escapeMarkdownCell(raw: String): String =
        raw.replace("\r", " ")
            .replace("\n", " ")
            .replace("|", "\\|")
            .replace("`", "'")
            .trim()

    fun exportAuditReportMarkdown(
        actions: List<DebloatActionEntity>,
        deviceLabel: String = "${Build.MANUFACTURER.orEmpty()} ${Build.MODEL.orEmpty()} (Android ${Build.VERSION.RELEASE.orEmpty().ifBlank { "?" }})".trim()
    ): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val generated = formatter.format(Date())
        return buildString {
            appendLine("# PurgeOS Debloat Audit Report")
            appendLine()
            appendLine("- **Device**: ${escapeMarkdownCell(deviceLabel)}")
            appendLine("- **Generated**: $generated")
            appendLine("- **Total Actions**: ${actions.size}")
            appendLine("- **License**: MIT — https://github.com/Konstrukturmx")
            appendLine()
            if (actions.isEmpty()) {
                appendLine("_No debloat operations logged yet._")
            } else {
                appendLine("| Time | App / Profile | Package | Action | Rollback Command |")
                appendLine("| :--- | :--- | :--- | :--- | :--- |")
                actions.forEach { action ->
                    val ts = formatter.format(Date(action.timestamp))
                    val type = escapeMarkdownCell(action.actionType.replace("_", " "))
                    val app = escapeMarkdownCell(action.appName)
                    val pkg = escapeMarkdownCell(action.packageName)
                    val rollback = escapeMarkdownCell(action.adbRollbackCommand)
                    appendLine("| $ts | $app | `$pkg` | $type | `$rollback` |")
                }
            }
        }.trimEnd()
    }

    fun shizukuSetupSnippet(): String = buildString {
        appendLine("# 1. Start Shizuku (Wireless ADB or Root)")
        appendLine("# 2. Export rish + rish_shizuku.dex from Shizuku app into Termux")
        appendLine("chmod +x rish && mv rish /data/data/com.termux/files/usr/bin/")
        appendLine("# 3. Execute any PurgeOS Shizuku (.sh) script:")
        appendLine("sh purgeos_shizuku.sh")
    }.trimEnd()
}
