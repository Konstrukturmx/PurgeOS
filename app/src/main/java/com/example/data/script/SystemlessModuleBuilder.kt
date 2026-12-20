// SPDX-License-Identifier: MIT
// Copyright (c) 2026 https://github.com/Konstrukturmx
package com.example.data.script

import com.example.domain.model.DevicePackage
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Generates a valid, zero-dependency flashable Magisk / KernelSU / APatch
 * systemless debloat module (.zip) using standard REPLACE= overlay directories.
 */
object SystemlessModuleBuilder {

    private val UNSAFE_PATH_CHARS = Regex("[\"'`\$;\r\n\\\\]")

    private fun sanitizeSingleLine(raw: String, fallback: String = "Custom"): String =
        raw.replace(Regex("[\r\n\t]+"), " ")
            .replace(Regex("[\"'`\$;]"), "")
            .trim()
            .ifBlank { fallback }

    fun extractSystemReplacePaths(packages: List<DevicePackage>): List<String> {
        val validRoots = listOf("/system/", "/system_ext/", "/product/", "/vendor/", "/odm/")
        return packages
            .filter { it.isSystemApp && it.sourceDir.isNotBlank() }
            .mapNotNull { pkg ->
                val normalized = pkg.sourceDir.replace('\\', '/')
                if (normalized.contains("..") || UNSAFE_PATH_CHARS.containsMatchIn(normalized.replace('\\', '/'))) {
                    return@mapNotNull null
                }
                val parent = File(normalized).parent?.replace('\\', '/') ?: return@mapNotNull null
                if (parent.contains("..") || UNSAFE_PATH_CHARS.containsMatchIn(parent)) return@mapNotNull null
                if (validRoots.any { parent.startsWith(it) }) parent else null
            }
            .distinct()
            .sorted()
    }

    fun buildModuleProp(moduleName: String, count: Int): String {
        val safeName = sanitizeSingleLine(moduleName, "Debloat")
        val id = "purgeos_debloat"
        val dateStamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        return buildString {
            appendLine("id=$id")
            appendLine("name=PurgeOS Systemless Debloat ($safeName)")
            appendLine("version=v3.0-$dateStamp")
            appendLine("versionCode=$dateStamp")
            appendLine("author=PurgeOS (MIT - https://github.com/Konstrukturmx)")
            appendLine("description=Systemlessly masks $count bloatware directory/directories using REPLACE=. Disable module to restore instantly.")
        }
    }

    fun buildCustomizeSh(replacePaths: List<String>, moduleName: String): String {
        val safeName = sanitizeSingleLine(moduleName, "Debloat")
        return buildString {
            appendLine("#!/system/bin/sh")
            appendLine("# PurgeOS Systemless Debloat Module — $safeName")
            appendLine("# License: MIT — https://github.com/Konstrukturmx")
            appendLine("# Compatible with Magisk, KernelSU, and APatch")
            appendLine()
            appendLine("ui_print \"***********************************\"")
            appendLine("ui_print \" PurgeOS Systemless Debloat Module\"")
            appendLine("ui_print \" Targets: ${replacePaths.size} system app folder(s)\"")
            appendLine("ui_print \"***********************************\"")
            appendLine()
            appendLine("REPLACE=\"")
            replacePaths.forEach { raw ->
                val clean = raw.replace('\\', '/')
                if (!clean.contains("..") && !UNSAFE_PATH_CHARS.containsMatchIn(clean)) {
                    appendLine(clean)
                }
            }
            appendLine("\"")
        }
    }

    fun buildModuleZipBytes(
        moduleName: String,
        packages: List<DevicePackage>,
        fallbackPackageNames: List<String> = emptyList()
    ): ByteArray {
        val replacePaths = extractSystemReplacePaths(packages)
        val safeFallbacks = fallbackPackageNames.mapNotNull {
            AdbScriptGenerator.sanitizePackageName(it).takeIf(String::isNotBlank)
        }.distinct()
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            val propBytes = buildModuleProp(moduleName, replacePaths.size.coerceAtLeast(safeFallbacks.size)).toByteArray(Charsets.UTF_8)
            zip.putNextEntry(ZipEntry("module.prop"))
            zip.write(propBytes)
            zip.closeEntry()

            val customizeBytes = buildCustomizeSh(replacePaths, moduleName).toByteArray(Charsets.UTF_8)
            zip.putNextEntry(ZipEntry("customize.sh"))
            zip.write(customizeBytes)
            zip.closeEntry()

            // Also include standard META-INF installer hook expected by Magisk/KernelSU recovery flashers
            val updaterScript = "#MAGISK\n".toByteArray(Charsets.UTF_8)
            zip.putNextEntry(ZipEntry("META-INF/com/google/android/updater-script"))
            zip.write(updaterScript)
            zip.closeEntry()

            // Place empty .replace marker files for each masked partition directory
            for (dir in replacePaths) {
                val rel = dir.removePrefix("/").trimEnd('/')
                zip.putNextEntry(ZipEntry("$rel/.replace"))
                zip.closeEntry()
            }

            val rollbackNotes = buildString {
                appendLine("PurgeOS Systemless Debloat Module — Rollback & Notes")
                appendLine("====================================================")
                appendLine("1. Flash in Magisk, KernelSU, or APatch Manager and reboot.")
                appendLine("2. To undo EVERYTHING instantly, disable or remove this module and reboot.")
                appendLine("3. Masked directories (${replacePaths.size}):")
                replacePaths.forEach { appendLine("   - $it") }
                if (replacePaths.isEmpty() && safeFallbacks.isNotEmpty()) {
                    appendLine()
                    appendLine("Note: None of the selected packages had a readable /system,/product,/vendor path.")
                    appendLine("Selected packages: ${safeFallbacks.joinToString(", ")}")
                }
            }.toByteArray(Charsets.UTF_8)
            zip.putNextEntry(ZipEntry("README-ROLLBACK.txt"))
            zip.write(rollbackNotes)
            zip.closeEntry()
        }
        return out.toByteArray()
    }
}
