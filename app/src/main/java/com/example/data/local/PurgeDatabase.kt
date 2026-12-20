// SPDX-License-Identifier: MIT
// Copyright (c) 2026 https://github.com/Konstrukturmx
package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface DebloatDao {

    @Query("SELECT * FROM debloat_actions ORDER BY timestamp DESC")
    fun observeActions(): Flow<List<DebloatActionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAction(action: DebloatActionEntity)

    @Query("DELETE FROM debloat_actions WHERE id = :id")
    suspend fun deleteAction(id: Long)

    @Query("DELETE FROM debloat_actions")
    suspend fun clearActions()

    @Query("SELECT * FROM debloat_presets ORDER BY createdAt DESC")
    fun observePresets(): Flow<List<DebloatPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreset(preset: DebloatPresetEntity): Long

    @Query("DELETE FROM debloat_presets WHERE id = :id")
    suspend fun deletePreset(id: Long)

    @Query("SELECT * FROM device_snapshots ORDER BY timestamp DESC")
    fun observeSnapshots(): Flow<List<DeviceSnapshotEntity>>

    @Query("SELECT * FROM device_snapshots WHERE id = :id LIMIT 1")
    suspend fun getSnapshotById(id: Long): DeviceSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnapshot(snapshot: DeviceSnapshotEntity): Long

    @Query("DELETE FROM device_snapshots WHERE id = :id")
    suspend fun deleteSnapshot(id: Long)

    // --- UAD-ng Synced Catalog ---
    @Query("SELECT * FROM uad_catalog_entries")
    suspend fun getAllUadEntries(): List<UadCatalogEntryEntity>

    @Query("SELECT COUNT(*) FROM uad_catalog_entries")
    suspend fun countUadEntries(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUadEntries(entries: List<UadCatalogEntryEntity>)

    @Query("DELETE FROM uad_catalog_entries")
    suspend fun clearUadEntries()

    @Transaction
    suspend fun replaceUadEntries(entries: List<UadCatalogEntryEntity>) {
        clearUadEntries()
        insertUadEntries(entries)
    }

    // --- Fallback Cascade Method Attempts ---
    @Query("SELECT * FROM method_attempt_logs ORDER BY timestamp DESC")
    fun observeMethodAttempts(): Flow<List<MethodAttemptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMethodAttempt(attempt: MethodAttemptEntity)

    @Query("DELETE FROM method_attempt_logs WHERE packageName = :packageName")
    suspend fun clearAttemptsForPackage(packageName: String)

    @Query("DELETE FROM method_attempt_logs")
    suspend fun clearAllMethodAttempts()
}

@Database(
    entities = [
        DebloatActionEntity::class,
        DebloatPresetEntity::class,
        DeviceSnapshotEntity::class,
        UadCatalogEntryEntity::class,
        MethodAttemptEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class PurgeDatabase : RoomDatabase() {
    abstract fun debloatDao(): DebloatDao

    companion object {
        @Volatile
        private var INSTANCE: PurgeDatabase? = null

        internal val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE device_snapshots ADD COLUMN manifestJson TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS uad_catalog_entries (
                        packageName TEXT NOT NULL PRIMARY KEY,
                        listCategory TEXT NOT NULL,
                        removalTier TEXT NOT NULL,
                        description TEXT NOT NULL,
                        dependenciesCsv TEXT NOT NULL,
                        neededByCsv TEXT NOT NULL,
                        sourceTag TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        internal val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS method_attempt_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        packageName TEXT NOT NULL,
                        method TEXT NOT NULL,
                        outcome TEXT NOT NULL,
                        errorNote TEXT NOT NULL,
                        timestamp INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): PurgeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PurgeDatabase::class.java,
                    "purgeos_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigrationOnDowngrade(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
