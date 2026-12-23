// SPDX-License-Identifier: MIT
// Copyright (c) 2026 https://github.com/Konstrukturmx
package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AdbScriptMode
import com.example.domain.model.AppThemeMode
import com.example.domain.model.DeviceFormFactor
import com.example.domain.model.ExecutionMethod
import com.example.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.purgeDataStore: DataStore<Preferences> by preferencesDataStore(name = "purgeos_prefs")

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val SAFETY_LOCK = booleanPreferencesKey("safety_lock_enabled")
        val EXPERT_MODE = booleanPreferencesKey("expert_mode_enabled")
        val DEFAULT_EXECUTION_METHOD = stringPreferencesKey("default_execution_method")
        val DEFAULT_ADB_MODE = stringPreferencesKey("default_adb_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LAST_UAD_SYNC_MS = longPreferencesKey("last_uad_sync_ms")
        val UAD_RULE_COUNT = intPreferencesKey("uad_rule_count")
        val TARGET_FORM_FACTOR = stringPreferencesKey("target_form_factor_override")
        val IGNORED_ADVISOR_PACKAGES = stringSetPreferencesKey("ignored_advisor_packages")
        val AUTO_SNAPSHOT_WORKFLOW = booleanPreferencesKey("auto_snapshot_before_workflow")
    }

    val preferencesFlow: Flow<UserPreferences> = context.purgeDataStore.data.map { prefs ->
        val execMethod = prefs[Keys.DEFAULT_EXECUTION_METHOD]?.let { raw ->
            runCatching { ExecutionMethod.valueOf(raw) }.getOrNull()
        } ?: ExecutionMethod.ADB

        val adbMode = prefs[Keys.DEFAULT_ADB_MODE]?.let { raw ->
            runCatching { AdbScriptMode.valueOf(raw) }.getOrNull()
        } ?: AdbScriptMode.UNINSTALL_USER_0

        val themeMode = prefs[Keys.THEME_MODE]?.let { raw ->
            runCatching { AppThemeMode.valueOf(raw) }.getOrNull()
        } ?: AppThemeMode.DARK

        val formFactorOverride = prefs[Keys.TARGET_FORM_FACTOR]?.let { raw ->
            runCatching { DeviceFormFactor.valueOf(raw) }.getOrNull()
        }

        UserPreferences(
            safetyLockEnabled = prefs[Keys.SAFETY_LOCK] ?: true,
            expertModeEnabled = prefs[Keys.EXPERT_MODE] ?: false,
            defaultExecutionMethod = execMethod,
            defaultAdbMode = adbMode,
            themeMode = themeMode,
            lastUadSyncTimeMs = prefs[Keys.LAST_UAD_SYNC_MS] ?: 0L,
            uadRuleCount = prefs[Keys.UAD_RULE_COUNT] ?: 0,
            targetFormFactorOverride = formFactorOverride,
            ignoredAdvisorPackages = prefs[Keys.IGNORED_ADVISOR_PACKAGES] ?: emptySet(),
            autoSnapshotBeforeWorkflow = prefs[Keys.AUTO_SNAPSHOT_WORKFLOW] ?: true
        )
    }

    suspend fun setSafetyLock(enabled: Boolean) {
        context.purgeDataStore.edit { it[Keys.SAFETY_LOCK] = enabled }
    }

    suspend fun setExpertMode(enabled: Boolean) {
        context.purgeDataStore.edit { it[Keys.EXPERT_MODE] = enabled }
    }

    suspend fun setDefaultExecutionMethod(method: ExecutionMethod) {
        context.purgeDataStore.edit { it[Keys.DEFAULT_EXECUTION_METHOD] = method.name }
    }

    suspend fun setDefaultAdbMode(mode: AdbScriptMode) {
        context.purgeDataStore.edit { it[Keys.DEFAULT_ADB_MODE] = mode.name }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.purgeDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setUadSyncStats(timestampMs: Long, ruleCount: Int) {
        context.purgeDataStore.edit {
            it[Keys.LAST_UAD_SYNC_MS] = timestampMs
            it[Keys.UAD_RULE_COUNT] = ruleCount
        }
    }

    suspend fun setTargetFormFactorOverride(formFactor: DeviceFormFactor?) {
        context.purgeDataStore.edit { prefs ->
            if (formFactor == null) {
                prefs.remove(Keys.TARGET_FORM_FACTOR)
            } else {
                prefs[Keys.TARGET_FORM_FACTOR] = formFactor.name
            }
        }
    }

    suspend fun addIgnoredAdvisorPackage(packageName: String) {
        context.purgeDataStore.edit { prefs ->
            val current = prefs[Keys.IGNORED_ADVISOR_PACKAGES] ?: emptySet()
            prefs[Keys.IGNORED_ADVISOR_PACKAGES] = current + packageName
        }
    }

    suspend fun removeIgnoredAdvisorPackage(packageName: String) {
        context.purgeDataStore.edit { prefs ->
            val current = prefs[Keys.IGNORED_ADVISOR_PACKAGES] ?: emptySet()
            prefs[Keys.IGNORED_ADVISOR_PACKAGES] = current - packageName
        }
    }

    suspend fun clearIgnoredAdvisorPackages() {
        context.purgeDataStore.edit { prefs ->
            prefs.remove(Keys.IGNORED_ADVISOR_PACKAGES)
        }
    }

    suspend fun setAutoSnapshotBeforeWorkflow(enabled: Boolean) {
        context.purgeDataStore.edit { it[Keys.AUTO_SNAPSHOT_WORKFLOW] = enabled }
    }
}
