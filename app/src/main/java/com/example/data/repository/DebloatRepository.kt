// SPDX-License-Identifier: MIT
// Copyright (c) 2026 https://github.com/Konstrukturmx
package com.example.data.repository

import androidx.compose.ui.graphics.ImageBitmap
import com.example.data.catalog.UadCatalogSyncer
import com.example.data.local.DebloatActionEntity
import com.example.data.local.DebloatDao
import com.example.data.local.DebloatPresetEntity
import com.example.data.local.DeviceSnapshotEntity
import com.example.data.local.MethodAttemptEntity
import com.example.data.local.UadCatalogEntryEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.scanner.DevicePackageScanner
import com.example.data.script.AdbScriptGenerator
import com.example.domain.model.AdbScriptMode
import com.example.domain.model.AppThemeMode
import com.example.domain.model.DeviceFormFactor
import com.example.domain.model.DevicePackage
import com.example.domain.model.DeviceTelemetrySummary
import com.example.domain.model.ExecutionMethod
import com.example.domain.model.PackageDeepInspection
import com.example.domain.model.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class DebloatRepository(
    private val scanner: DevicePackageScanner,
    private val dao: DebloatDao,
    private val prefsRepo: UserPreferencesRepository
) {
    val actionsFlow: Flow<List<DebloatActionEntity>> = dao.observeActions()
    val presetsFlow: Flow<List<DebloatPresetEntity>> = dao.observePresets()
    val snapshotsFlow: Flow<List<DeviceSnapshotEntity>> = dao.observeSnapshots()
    val methodAttemptsFlow: Flow<List<MethodAttemptEntity>> = dao.observeMethodAttempts()
    val preferencesFlow: Flow<UserPreferences> = prefsRepo.preferencesFlow

    fun hasUsageStatsPermission(): Boolean = scanner.hasUsageStatsPermission()

    suspend fun probeDeviceHealth(): com.example.domain.model.DeviceHealthSnapshot =
        withContext(Dispatchers.IO) {
            scanner.probeHealthSnapshot()
        }

    suspend fun scanDevicePackages(targetFormFactor: DeviceFormFactor? = null): List<DevicePackage> {
        val syncedMap = dao.getAllUadEntries().associateBy { it.packageName }
        return scanner.scanInstalledPackages(
            syncedUadOverrides = syncedMap,
            targetFormFactor = targetFormFactor
        )
    }

    suspend fun buildTelemetry(packages: List<DevicePackage>): DeviceTelemetrySummary =
        withContext(Dispatchers.IO) {
            scanner.buildTelemetrySummary(packages)
        }

    suspend fun inspectPackageDeep(packageName: String): PackageDeepInspection? =
        scanner.inspectPackageDeep(packageName)

    suspend fun loadAppIcon(packageName: String): ImageBitmap? =
        scanner.loadAppIcon(packageName)

    suspend fun syncUadCatalogFromUpstream(): Result<Int> {
        return UadCatalogSyncer.fetchFromUpstream().map { entries ->
            dao.replaceUadEntries(entries)
            prefsRepo.setUadSyncStats(System.currentTimeMillis(), entries.size)
            entries.size
        }
    }

    suspend fun importUadCatalogJson(rawJson: String): Result<Int> {
        return runCatching {
            val entries = UadCatalogSyncer.parseUadListsJson(rawJson, sourceTag = "UAD-ng Local")
            if (entries.isEmpty()) {
                throw IllegalArgumentException("No valid UAD-ng entries found in file.")
            }
            dao.replaceUadEntries(entries)
            prefsRepo.setUadSyncStats(System.currentTimeMillis(), entries.size)
            entries.size
        }
    }

    suspend fun clearUadCatalog() {
        dao.clearUadEntries()
        prefsRepo.setUadSyncStats(0L, 0)
    }

    suspend fun logAction(
        packageName: String,
        appName: String,
        actionType: String,
        safetyTier: String,
        apkSizeBytes: Long,
        adbRollbackCommand: String,
        notes: String
    ) {
        dao.insertAction(
            DebloatActionEntity(
                packageName = packageName,
                appName = appName,
                actionType = actionType,
                safetyTier = safetyTier,
                apkSizeBytes = apkSizeBytes,
                adbRollbackCommand = adbRollbackCommand,
                notes = notes
            )
        )
    }

    suspend fun deleteAction(id: Long) = dao.deleteAction(id)
    suspend fun clearActions() = dao.clearActions()

    suspend fun savePreset(name: String, description: String, packages: List<String>): Long {
        return dao.insertPreset(
            DebloatPresetEntity(
                name = name.trim(),
                description = description.trim(),
                packageNamesCsv = packages.distinct().joinToString(",")
            )
        )
    }

    suspend fun deletePreset(id: Long) = dao.deletePreset(id)

    suspend fun saveSnapshot(
        label: String,
        summary: DeviceTelemetrySummary,
        packages: List<DevicePackage>
    ): Long {
        val manifestJson = AdbScriptGenerator.encodeSnapshotManifest(packages)
        return dao.insertSnapshot(
            DeviceSnapshotEntity(
                label = label.trim(),
                totalPackages = summary.totalPackages,
                systemPackages = summary.systemPackages,
                disabledPackages = summary.disabledPackages,
                recommendedBloatCount = summary.recommendedBloatCount,
                totalApkBytes = summary.totalApkFootprintBytes,
                cleanlinessScore = summary.cleanlinessScore,
                manifestJson = manifestJson
            )
        )
    }

    suspend fun getSnapshotById(id: Long): DeviceSnapshotEntity? = dao.getSnapshotById(id)

    suspend fun deleteSnapshot(id: Long) = dao.deleteSnapshot(id)

    suspend fun logMethodAttempt(
        packageName: String,
        method: ExecutionMethod,
        outcome: String,
        errorNote: String = ""
    ) {
        dao.insertMethodAttempt(
            MethodAttemptEntity(
                packageName = packageName,
                method = method.name,
                outcome = outcome,
                errorNote = errorNote
            )
        )
    }

    suspend fun clearAttemptsForPackage(packageName: String) =
        dao.clearAttemptsForPackage(packageName)

    suspend fun setSafetyLock(enabled: Boolean) = prefsRepo.setSafetyLock(enabled)
    suspend fun setExpertMode(enabled: Boolean) = prefsRepo.setExpertMode(enabled)
    suspend fun setDefaultExecutionMethod(method: ExecutionMethod) = prefsRepo.setDefaultExecutionMethod(method)
    suspend fun setDefaultAdbMode(mode: AdbScriptMode) = prefsRepo.setDefaultAdbMode(mode)
    suspend fun setThemeMode(mode: AppThemeMode) = prefsRepo.setThemeMode(mode)
    suspend fun setTargetFormFactorOverride(formFactor: DeviceFormFactor?) =
        prefsRepo.setTargetFormFactorOverride(formFactor)
    suspend fun addIgnoredAdvisorPackage(packageName: String) =
        prefsRepo.addIgnoredAdvisorPackage(packageName)
    suspend fun removeIgnoredAdvisorPackage(packageName: String) =
        prefsRepo.removeIgnoredAdvisorPackage(packageName)
    suspend fun clearIgnoredAdvisorPackages() =
        prefsRepo.clearIgnoredAdvisorPackages()
    suspend fun setAutoSnapshotBeforeWorkflow(enabled: Boolean) =
        prefsRepo.setAutoSnapshotBeforeWorkflow(enabled)
}
