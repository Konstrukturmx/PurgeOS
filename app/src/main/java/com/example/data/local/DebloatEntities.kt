package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "debloat_actions")
data class DebloatActionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val appName: String,
    val actionType: String, // UNINSTALL_PROMPT, DISABLE_SETTINGS, ADB_SCRIPT, SHIZUKU_SCRIPT, ROOT_SCRIPT, RESTORE_PROMPT
    val safetyTier: String,
    val apkSizeBytes: Long,
    val adbRollbackCommand: String,
    val notes: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "debloat_presets")
data class DebloatPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val packageNamesCsv: String,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun packageList(): List<String> =
        packageNamesCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.distinct()
}

@Entity(tableName = "device_snapshots")
data class DeviceSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val totalPackages: Int,
    val systemPackages: Int,
    val disabledPackages: Int,
    val recommendedBloatCount: Int,
    val totalApkBytes: Long,
    val cleanlinessScore: Int,
    val manifestJson: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "uad_catalog_entries")
data class UadCatalogEntryEntity(
    @PrimaryKey val packageName: String,
    val listCategory: String,
    val removalTier: String,
    val description: String,
    val dependenciesCsv: String,
    val neededByCsv: String,
    val sourceTag: String
) {
    fun dependencies(): List<String> =
        dependenciesCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.distinct()

    fun neededBy(): List<String> =
        neededByCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.distinct()
}

@Entity(tableName = "method_attempt_logs")
data class MethodAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val method: String, // ExecutionMethod.name
    val outcome: String, // APPLIED, FAILED, SKIPPED
    val errorNote: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
