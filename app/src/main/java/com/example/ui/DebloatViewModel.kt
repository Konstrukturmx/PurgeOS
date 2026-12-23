// SPDX-License-Identifier: MIT
// Copyright (c) 2026 https://github.com/Konstrukturmx
package com.example.ui

import android.app.Application
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.DebloatActionEntity
import com.example.data.local.DebloatPresetEntity
import com.example.data.local.DeviceSnapshotEntity
import com.example.data.local.MethodAttemptEntity
import com.example.data.local.PurgeDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.DebloatRepository
import com.example.data.scanner.DevicePackageScanner
import com.example.data.scanner.SmartHealthAdvisorEngine
import com.example.data.script.AdbScriptGenerator
import com.example.data.script.DnsBlocklistExporter
import com.example.data.script.FallbackCascadeEngine
import com.example.data.script.SystemlessModuleBuilder
import com.example.domain.model.AdbScriptFormat
import com.example.domain.model.AdbScriptMode
import com.example.domain.model.AppThemeMode
import com.example.domain.model.AutomationBundle
import com.example.domain.model.AutomationPlaybook
import com.example.domain.model.DeviceFormFactor
import com.example.domain.model.DeviceHealthReport
import com.example.domain.model.DeviceHealthSnapshot
import com.example.domain.model.DevicePackage
import com.example.domain.model.DeviceTelemetrySummary
import com.example.domain.model.DnsExportFormat
import com.example.domain.model.ExecutionMethod
import com.example.domain.model.GuidedQueueItem
import com.example.domain.model.PackageCategory
import com.example.domain.model.PackageDeepInspection
import com.example.domain.model.PackageOriginFilter
import com.example.domain.model.PackageSortOption
import com.example.domain.model.RestoreItemStatus
import com.example.domain.model.RiskLevel
import com.example.domain.model.SafetyTier
import com.example.domain.model.SlowdownGrade
import com.example.domain.model.SnapshotDiffResult
import com.example.domain.model.SnapshotPackageEntry
import com.example.domain.model.StateRestorePlan
import com.example.domain.model.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface ScanUiState {
    data object Loading : ScanUiState
    data class Ready(
        val packages: List<DevicePackage>,
        val telemetry: DeviceTelemetrySummary,
        val hasUsageStatsAccess: Boolean
    ) : ScanUiState
    data class Error(val message: String) : ScanUiState
}

data class PackageFilterState(
    val query: String = "",
    val selectedTier: SafetyTier? = null,
    val selectedCategory: PackageCategory? = null,
    val originFilter: PackageOriginFilter = PackageOriginFilter.ALL,
    val sortOption: PackageSortOption = PackageSortOption.SLOWDOWN_DESC
)

data class BuiltInPresetCard(
    val id: String,
    val name: String,
    val subtitle: String,
    val badge: String,
    val matchedPackages: List<DevicePackage>,
    val totalReclaimableBytes: Long
)

data class AdbStudioState(
    val profileTitle: String = "Recommended Safe Clean",
    val targetPackages: List<String> = emptyList(),
    val method: ExecutionMethod = ExecutionMethod.ADB,
    val mode: AdbScriptMode = AdbScriptMode.UNINSTALL_USER_0,
    val format: AdbScriptFormat = AdbScriptFormat.BASH_SH
) {
    val generatedScript: String
        get() = AdbScriptGenerator.generateScript(targetPackages, mode, format, profileTitle, method)
}

class DebloatViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: DebloatRepository = DebloatRepository(
        scanner = DevicePackageScanner(application),
        dao = PurgeDatabase.getInstance(application).debloatDao(),
        prefsRepo = UserPreferencesRepository(application)
    )

    private val _scanState = MutableStateFlow<ScanUiState>(ScanUiState.Loading)
    val scanState: StateFlow<ScanUiState> = _scanState.asStateFlow()

    private val _filterState = MutableStateFlow(PackageFilterState())
    val filterState: StateFlow<PackageFilterState> = _filterState.asStateFlow()

    private val _selectedPackages = MutableStateFlow<Set<String>>(emptySet())
    val selectedPackages: StateFlow<Set<String>> = _selectedPackages.asStateFlow()

    private val _guidedQueue = MutableStateFlow<List<GuidedQueueItem>>(emptyList())
    val guidedQueue: StateFlow<List<GuidedQueueItem>> = _guidedQueue.asStateFlow()

    private val _studioState = MutableStateFlow(AdbStudioState())
    val studioState: StateFlow<AdbStudioState> = _studioState.asStateFlow()

    private val _deepInspection = MutableStateFlow<PackageDeepInspection?>(null)
    val deepInspection: StateFlow<PackageDeepInspection?> = _deepInspection.asStateFlow()

    private val _isInspecting = MutableStateFlow(false)
    val isInspecting: StateFlow<Boolean> = _isInspecting.asStateFlow()

    private val _isSyncingUad = MutableStateFlow(false)
    val isSyncingUad: StateFlow<Boolean> = _isSyncingUad.asStateFlow()

    private val _snapshotDiff = MutableStateFlow<SnapshotDiffResult?>(null)
    val snapshotDiff: StateFlow<SnapshotDiffResult?> = _snapshotDiff.asStateFlow()

    private val _restorePlan = MutableStateFlow<StateRestorePlan?>(null)
    val restorePlan: StateFlow<StateRestorePlan?> = _restorePlan.asStateFlow()

    private val _activeFallbackPackage = MutableStateFlow<DevicePackage?>(null)
    val activeFallbackPackage: StateFlow<DevicePackage?> = _activeFallbackPackage.asStateFlow()

    private val _healthSnapshot = MutableStateFlow(DeviceHealthSnapshot())
    val healthSnapshot: StateFlow<DeviceHealthSnapshot> = _healthSnapshot.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val preferences: StateFlow<UserPreferences> = repository.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserPreferences()
    )

    val auditActions: StateFlow<List<DebloatActionEntity>> = repository.actionsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val customPresets: StateFlow<List<DebloatPresetEntity>> = repository.presetsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val snapshots: StateFlow<List<DeviceSnapshotEntity>> = repository.snapshotsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val methodAttempts: StateFlow<List<MethodAttemptEntity>> = repository.methodAttemptsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val advisorReport: StateFlow<DeviceHealthReport> = combine(
        _scanState,
        _healthSnapshot,
        preferences
    ) { scan, health, prefs ->
        val ready = scan as? ScanUiState.Ready ?: return@combine DeviceHealthReport(healthSnapshot = health)
        SmartHealthAdvisorEngine.analyze(
            packages = ready.packages,
            healthSnapshot = health,
            capabilities = ready.telemetry.capabilityReport,
            ignoredPackages = prefs.ignoredAdvisorPackages,
            preferredMethod = prefs.defaultExecutionMethod
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DeviceHealthReport()
    )

    val filteredPackages: StateFlow<List<DevicePackage>> = combine(
        _scanState,
        _filterState,
        preferences
    ) { scan, filter, prefs ->
        val all = (scan as? ScanUiState.Ready)?.packages ?: return@combine emptyList()
        val q = filter.query.trim().lowercase(Locale.getDefault())

        all.filter { pkg ->
            if (!prefs.expertModeEnabled && pkg.partition.name == "APEX") {
                return@filter false
            }
            if (filter.selectedTier != null && pkg.intel.safetyTier != filter.selectedTier) {
                return@filter false
            }
            if (filter.selectedCategory != null && pkg.intel.category != filter.selectedCategory) {
                return@filter false
            }
            val matchesOrigin = when (filter.originFilter) {
                PackageOriginFilter.ALL -> true
                PackageOriginFilter.SLOWING_APPS ->
                    pkg.isEnabled && pkg.intel.safetyTier != SafetyTier.UNSAFE &&
                        (pkg.slowdown.grade == SlowdownGrade.CRITICAL_LAG || pkg.slowdown.grade == SlowdownGrade.HEAVY)
                PackageOriginFilter.HIGH_RISK ->
                    pkg.risk.level == RiskLevel.HIGH ||
                        pkg.risk.level == RiskLevel.ELEVATED ||
                        pkg.risk.detectedTrackers.isNotEmpty()
                PackageOriginFilter.OEM_PACK ->
                    pkg.intel.category == PackageCategory.OEM_BLOAT ||
                        pkg.intel.category == PackageCategory.CARRIER ||
                        pkg.intel.category == PackageCategory.SOCIAL_PRELOAD
                PackageOriginFilter.FORM_FACTOR_PACK ->
                    pkg.intel.category == PackageCategory.TV_LEANBACK ||
                        pkg.intel.category == PackageCategory.FIRE_OS_BLOAT ||
                        pkg.intel.category == PackageCategory.WEAR_COMPANION ||
                        pkg.intel.category == PackageCategory.AUTO_HEADUNIT
                PackageOriginFilter.DEPENDENCY_SAFE ->
                    pkg.intel.safetyTier != SafetyTier.UNSAFE && pkg.intel.neededBy.isEmpty()
                PackageOriginFilter.ENABLED -> pkg.isEnabled
                PackageOriginFilter.DISABLED -> !pkg.isEnabled
                PackageOriginFilter.SYSTEM -> pkg.isSystemApp
                PackageOriginFilter.USER -> !pkg.isSystemApp
                PackageOriginFilter.BOOT_START -> pkg.hasBootReceiver
                PackageOriginFilter.DORMANT -> pkg.isDormant
            }
            if (!matchesOrigin) return@filter false

            if (q.isEmpty()) true else {
                pkg.appName.lowercase(Locale.getDefault()).contains(q) ||
                    pkg.packageName.lowercase(Locale.getDefault()).contains(q) ||
                    pkg.intel.category.displayName.lowercase(Locale.getDefault()).contains(q) ||
                    pkg.intel.summary.lowercase(Locale.getDefault()).contains(q) ||
                    pkg.risk.detectedTrackers.any { it.lowercase(Locale.getDefault()).contains(q) }
            }
        }.let { list ->
            when (filter.sortOption) {
                PackageSortOption.SLOWDOWN_DESC -> list.sortedWith(
                    compareByDescending<DevicePackage> { it.isEnabled }
                        .thenByDescending { it.slowdown.compositeScore }
                        .thenBy { it.intel.safetyTier.riskRank }
                )
                PackageSortOption.BLOAT_PRIORITY -> list.sortedWith(
                    compareBy<DevicePackage> { it.intel.safetyTier.riskRank }
                        .thenByDescending { it.isEnabled }
                        .thenByDescending { it.slowdown.compositeScore }
                        .thenByDescending { it.apkSizeBytes }
                )
                PackageSortOption.RISK_DESC -> list.sortedWith(
                    compareByDescending<DevicePackage> { it.risk.score }
                        .thenByDescending { it.risk.detectedTrackers.size }
                )
                PackageSortOption.SIZE_DESC -> list.sortedByDescending { it.apkSizeBytes }
                PackageSortOption.NAME_ASC -> list.sortedBy { it.appName.lowercase(Locale.getDefault()) }
                PackageSortOption.UPDATED_DESC -> list.sortedByDescending { it.lastUpdateTime }
                PackageSortOption.PERMISSIONS_DESC -> list.sortedWith(
                    compareByDescending<DevicePackage> { it.dangerousPermissionsCount }
                        .thenByDescending { it.requestedPermissionsCount }
                )
                PackageSortOption.LEAST_USED -> list.sortedWith(
                    compareBy<DevicePackage> { it.lastUsedTimeMs ?: Long.MAX_VALUE }
                        .thenByDescending { it.apkSizeBytes }
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val builtInPresets: StateFlow<List<BuiltInPresetCard>> = _scanState.combine(preferences) { scan, _ ->
        val packages = (scan as? ScanUiState.Ready)?.packages ?: return@combine emptyList()
        val enabled = packages.filter { it.isEnabled }

        val recommended = enabled.filter { it.intel.safetyTier == SafetyTier.RECOMMENDED }
        val highRiskTrackers = enabled.filter {
            (it.risk.level == RiskLevel.HIGH || it.risk.detectedTrackers.isNotEmpty()) &&
                it.intel.safetyTier != SafetyTier.UNSAFE
        }
        val telemetry = enabled.filter {
            it.intel.category == PackageCategory.TELEMETRY &&
                it.intel.safetyTier != SafetyTier.UNSAFE
        }
        val carrierAndPreloads = enabled.filter {
            it.intel.category == PackageCategory.CARRIER ||
                it.intel.category == PackageCategory.SOCIAL_PRELOAD ||
                (it.intel.category == PackageCategory.OEM_BLOAT && it.intel.safetyTier == SafetyTier.RECOMMENDED)
        }
        val aggressive = enabled.filter {
            it.intel.safetyTier == SafetyTier.RECOMMENDED || it.intel.safetyTier == SafetyTier.ADVANCED
        }
        val gamerLowLatency = enabled.filter {
            it.intel.safetyTier != SafetyTier.UNSAFE &&
                it.intel.neededBy.isEmpty() &&
                (it.slowdown.compositeScore >= 40 || it.hasBootReceiver && it.intel.safetyTier != SafetyTier.EXPERT)
        }
        val maxBattery = enabled.filter {
            it.intel.safetyTier != SafetyTier.UNSAFE &&
                (it.risk.wakeLockDetected || it.risk.batteryExemptionDetected || it.risk.backgroundLocationDetected)
        }
        val tvFireSweep = enabled.filter {
            it.intel.safetyTier != SafetyTier.UNSAFE &&
                (it.intel.category == PackageCategory.TV_LEANBACK || it.intel.category == PackageCategory.FIRE_OS_BLOAT)
        }

        listOf(
            BuiltInPresetCard(
                id = "recommended_safe",
                name = "Safe Essential Sweep",
                subtitle = "All UAD-verified Recommended packages with zero system breakage risk.",
                badge = "SAFE",
                matchedPackages = recommended,
                totalReclaimableBytes = recommended.sumOf { it.apkSizeBytes }
            ),
            BuiltInPresetCard(
                id = "gamer_low_latency",
                name = "Gamer Low-Latency Profile",
                subtitle = "Dependency-safe background hogs & boot-start apps slowing frame pacing & RAM.",
                badge = "GAMER",
                matchedPackages = gamerLowLatency,
                totalReclaimableBytes = gamerLowLatency.sumOf { it.apkSizeBytes }
            ),
            BuiltInPresetCard(
                id = "max_battery",
                name = "Max Battery Standby Purge",
                subtitle = "Wake-lock, background location & exemption abusers ideal for AppOps Throttle.",
                badge = "BATTERY",
                matchedPackages = maxBattery,
                totalReclaimableBytes = maxBattery.sumOf { it.apkSizeBytes }
            ),
            BuiltInPresetCard(
                id = "tv_fire_sweep",
                name = "TV Ads & Fire OS Sweep",
                subtitle = "Sponsored recommendation rows, Amazon metrics, and living-room promo daemons.",
                badge = "TV/FIRE",
                matchedPackages = tvFireSweep,
                totalReclaimableBytes = tvFireSweep.sumOf { it.apkSizeBytes }
            ),
            BuiltInPresetCard(
                id = "high_risk_trackers",
                name = "High-Risk & Trackers",
                subtitle = "Non-critical apps flagged with ad/analytics SDKs, wake-locks, or high risk scores.",
                badge = "RISK",
                matchedPackages = highRiskTrackers,
                totalReclaimableBytes = highRiskTrackers.sumOf { it.apkSizeBytes }
            ),
            BuiltInPresetCard(
                id = "privacy_telemetry",
                name = "Privacy & Telemetry Purge",
                subtitle = "Diagnostic uploaders, analytics daemons, ad services, and usage loggers.",
                badge = "PRIVACY",
                matchedPackages = telemetry,
                totalReclaimableBytes = telemetry.sumOf { it.apkSizeBytes }
            ),
            BuiltInPresetCard(
                id = "carrier_preloads",
                name = "Carrier & Preload Strip",
                subtitle = "Carrier installers, partner stubs, and preloaded OEM promotional apps.",
                badge = "OEM",
                matchedPackages = carrierAndPreloads,
                totalReclaimableBytes = carrierAndPreloads.sumOf { it.apkSizeBytes }
            ),
            BuiltInPresetCard(
                id = "aggressive_clean",
                name = "Aggressive Minimalist",
                subtitle = "Recommended + Advanced non-core suites for maximum RAM & storage gain.",
                badge = "ADV",
                matchedPackages = aggressive,
                totalReclaimableBytes = aggressive.sumOf { it.apkSizeBytes }
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    init {
        rescanDevice(silent = false)
    }

    fun rescanDevice(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) {
                _scanState.value = ScanUiState.Loading
            }
            try {
                val targetOverride = preferences.value.targetFormFactorOverride
                val packages = repository.scanDevicePackages(targetFormFactor = targetOverride)
                val telemetry = repository.buildTelemetry(packages)
                val health = repository.probeDeviceHealth()
                val hasUsage = repository.hasUsageStatsPermission()
                _healthSnapshot.value = health
                _scanState.value = ScanUiState.Ready(
                    packages = packages,
                    telemetry = telemetry,
                    hasUsageStatsAccess = hasUsage
                )

                if (_guidedQueue.value.isNotEmpty()) {
                    val pkgMap = packages.associateBy { it.packageName }
                    _guidedQueue.update { queue ->
                        queue.map { item ->
                            val current = pkgMap[item.pkg.packageName]
                            when {
                                current == null -> item.copy(
                                    completed = true,
                                    actionNote = "Verified uninstalled"
                                )
                                !current.isEnabled && item.pkg.isEnabled -> item.copy(
                                    completed = true,
                                    actionNote = "Verified disabled"
                                )
                                else -> item
                            }
                        }
                    }
                }

                val existingIds = packages.map { it.packageName }.toSet()
                _selectedPackages.update { sel -> sel.intersect(existingIds) }
                _activeFallbackPackage.value?.let { openPkg ->
                    packages.find { it.packageName == openPkg.packageName }?.let { refreshed ->
                        _activeFallbackPackage.value = refreshed
                    }
                }

                if (_studioState.value.targetPackages.isEmpty()) {
                    val safeRecommended = packages
                        .filter { it.isEnabled && it.intel.safetyTier == SafetyTier.RECOMMENDED }
                        .map { it.packageName }
                    if (safeRecommended.isNotEmpty()) {
                        _studioState.update {
                            it.copy(
                                profileTitle = "Safe Essential Sweep",
                                targetPackages = safeRecommended,
                                method = preferences.value.defaultExecutionMethod,
                                mode = preferences.value.defaultAdbMode
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                _scanState.value = ScanUiState.Error(e.message ?: "Unable to scan installed packages.")
            }
        }
    }

    fun syncUadCatalogFromUpstream() {
        if (_isSyncingUad.value) return
        viewModelScope.launch {
            _isSyncingUad.value = true
            val result = repository.syncUadCatalogFromUpstream()
            _isSyncingUad.value = false
            result.onSuccess { count ->
                emitMessage("Synced $count UAD-ng community rules. Re-scoring device…")
                rescanDevice(silent = true)
            }.onFailure { err ->
                emitMessage("UAD-ng sync failed: ${err.message ?: "Check internet connection"}")
            }
        }
    }

    fun importUadCatalogJson(rawJson: String) {
        viewModelScope.launch {
            _isSyncingUad.value = true
            val result = repository.importUadCatalogJson(rawJson)
            _isSyncingUad.value = false
            result.onSuccess { count ->
                emitMessage("Imported $count UAD-ng rules locally. Re-scoring device…")
                rescanDevice(silent = true)
            }.onFailure { err ->
                emitMessage("Import failed: ${err.message ?: "Invalid uad_lists.json"}")
            }
        }
    }

    fun clearUadCatalogCache() {
        viewModelScope.launch {
            repository.clearUadCatalog()
            emitMessage("Reverted to built-in UAD safety catalog.")
            rescanDevice(silent = true)
        }
    }

    suspend fun loadIcon(packageName: String): ImageBitmap? = repository.loadAppIcon(packageName)

    fun getPackageByName(packageName: String): DevicePackage? {
        return (_scanState.value as? ScanUiState.Ready)?.packages?.find { it.packageName == packageName }
    }

    fun inspectPackage(packageName: String) {
        viewModelScope.launch {
            _isInspecting.value = true
            _deepInspection.value = repository.inspectPackageDeep(packageName)
            _isInspecting.value = false
        }
    }

    fun updateSearchQuery(query: String) {
        _filterState.update { it.copy(query = query) }
    }

    fun selectTierFilter(tier: SafetyTier?) {
        _filterState.update { it.copy(selectedTier = if (it.selectedTier == tier) null else tier) }
    }

    fun selectCategoryFilter(category: PackageCategory?) {
        _filterState.update {
            it.copy(selectedCategory = if (it.selectedCategory == category) null else category)
        }
    }

    fun selectOriginFilter(origin: PackageOriginFilter) {
        _filterState.update { it.copy(originFilter = origin) }
    }

    fun selectSortOption(sort: PackageSortOption) {
        _filterState.update { it.copy(sortOption = sort) }
    }

    fun clearAllFilters() {
        _filterState.value = PackageFilterState()
    }

    fun togglePackageSelection(pkg: DevicePackage) {
        if (pkg.intel.safetyTier == SafetyTier.UNSAFE && preferences.value.safetyLockEnabled) {
            emitMessage("Safety Lock blocked ${pkg.appName}. Disable Safety Lock in History → Safety to select critical system packages.")
            return
        }
        _selectedPackages.update { current ->
            if (pkg.packageName in current) current - pkg.packageName else current + pkg.packageName
        }
    }

    fun clearSelection() {
        _selectedPackages.value = emptySet()
    }

    fun selectAllFiltered() {
        val visible = filteredPackages.value
        val safeLock = preferences.value.safetyLockEnabled
        val selectable = visible.filter { pkg ->
            !(pkg.intel.safetyTier == SafetyTier.UNSAFE && safeLock)
        }
        val skipped = visible.size - selectable.size
        _selectedPackages.value = selectable.map { it.packageName }.toSet()
        if (skipped > 0) {
            emitMessage("Selected ${selectable.size} packages (skipped $skipped protected critical apps).")
        } else {
            emitMessage("Selected ${selectable.size} filtered packages.")
        }
    }

    fun selectRecommendedBloat() {
        val packages = (_scanState.value as? ScanUiState.Ready)?.packages ?: return
        val recommended = packages
            .filter { it.isEnabled && it.intel.safetyTier == SafetyTier.RECOMMENDED }
            .map { it.packageName }
            .toSet()
        _filterState.value = PackageFilterState(
            selectedTier = SafetyTier.RECOMMENDED,
            originFilter = PackageOriginFilter.ENABLED
        )
        _selectedPackages.value = recommended
        if (recommended.isEmpty()) {
            emitMessage("Zero active Recommended bloat detected on this device!")
        } else {
            emitMessage("Queued ${recommended.size} safe Recommended packages.")
        }
    }

    fun filterToSlowingApps() {
        _filterState.value = PackageFilterState(
            originFilter = PackageOriginFilter.SLOWING_APPS,
            sortOption = PackageSortOption.SLOWDOWN_DESC
        )
    }

    fun filterToHighRisk() {
        _filterState.value = PackageFilterState(
            originFilter = PackageOriginFilter.HIGH_RISK,
            sortOption = PackageSortOption.RISK_DESC
        )
    }

    fun filterToDormantApps() {
        _filterState.value = PackageFilterState(
            originFilter = PackageOriginFilter.DORMANT,
            sortOption = PackageSortOption.LEAST_USED
        )
    }

    fun filterToTelemetryApps() {
        _filterState.value = PackageFilterState(
            selectedCategory = PackageCategory.TELEMETRY,
            originFilter = PackageOriginFilter.ENABLED
        )
    }

    fun filterToFormFactorPack() {
        _filterState.value = PackageFilterState(
            originFilter = PackageOriginFilter.FORM_FACTOR_PACK,
            sortOption = PackageSortOption.SLOWDOWN_DESC
        )
    }

    fun startGuidedQueueFromSelection() {
        val packages = (_scanState.value as? ScanUiState.Ready)?.packages ?: return
        val selected = _selectedPackages.value
        val items = packages
            .filter { it.packageName in selected }
            .sortedBy { it.intel.safetyTier.riskRank }
            .map { GuidedQueueItem(pkg = it) }
        _guidedQueue.value = items
    }

    fun startGuidedQueueFromStudio() {
        val packages = (_scanState.value as? ScanUiState.Ready)?.packages ?: return
        val targets = _studioState.value.targetPackages.toSet()
        val items = packages
            .filter { it.packageName in targets }
            .sortedBy { it.intel.safetyTier.riskRank }
            .map { GuidedQueueItem(pkg = it) }
        if (items.isEmpty()) {
            emitMessage("No matching installed packages in current Studio queue.")
        } else {
            _guidedQueue.value = items
        }
    }

    fun markQueueItemSkipped(packageName: String) {
        _guidedQueue.update { list ->
            list.map { if (it.pkg.packageName == packageName) it.copy(skipped = true) else it }
        }
    }

    fun markQueueItemCompleted(packageName: String, note: String = "Marked done") {
        _guidedQueue.update { list ->
            list.map { if (it.pkg.packageName == packageName) it.copy(completed = true, actionNote = note) else it }
        }
    }

    fun dismissGuidedQueue() {
        _guidedQueue.value = emptyList()
    }

    fun loadPackagesIntoStudio(
        title: String,
        packageNames: List<String>,
        mode: AdbScriptMode? = null,
        method: ExecutionMethod? = null
    ) {
        _studioState.update {
            it.copy(
                profileTitle = title,
                targetPackages = packageNames.distinct(),
                method = method ?: preferences.value.defaultExecutionMethod,
                mode = mode ?: preferences.value.defaultAdbMode
            )
        }
    }

    fun loadSelectionIntoStudio() {
        val selected = _selectedPackages.value.toList()
        if (selected.isEmpty()) {
            emitMessage("Select packages first to build a script.")
            return
        }
        loadPackagesIntoStudio(
            title = "Selected Queue (${selected.size})",
            packageNames = selected
        )
    }

    fun setStudioMethod(method: ExecutionMethod) {
        _studioState.update { it.copy(method = method) }
    }

    fun setStudioMode(mode: AdbScriptMode) {
        _studioState.update { it.copy(mode = mode) }
    }

    fun setStudioFormat(format: AdbScriptFormat) {
        _studioState.update { it.copy(format = format) }
    }

    fun logPackageAction(pkg: DevicePackage, actionType: String, notes: String) {
        viewModelScope.launch {
            val rollbackCmd = if (pkg.isSystemApp) {
                "adb shell cmd package install-existing ${pkg.packageName}"
            } else {
                "adb shell pm enable ${pkg.packageName}"
            }
            repository.logAction(
                packageName = pkg.packageName,
                appName = pkg.appName,
                actionType = actionType,
                safetyTier = pkg.intel.safetyTier.name,
                apkSizeBytes = pkg.apkSizeBytes,
                adbRollbackCommand = rollbackCmd,
                notes = notes
            )
        }
    }

    fun logScriptExport(title: String, count: Int, mode: AdbScriptMode, method: ExecutionMethod, firstPkg: String) {
        viewModelScope.launch {
            val effectiveMode = AdbScriptGenerator.effectiveModeFor(mode, method)
            val rollbackMode = AdbScriptGenerator.inverseModeFor(effectiveMode)
            val rollback = when (method) {
                ExecutionMethod.MAGISK_MODULE -> "Disable/remove module in Magisk or KernelSU Manager & reboot"
                ExecutionMethod.CANTA_HANDOFF -> "Open Canta → Restore uninstalled packages"
                ExecutionMethod.DNS_SHIELD -> "Disable/remove blocklist in RethinkDNS / NextDNS / AdAway"
                else -> if (firstPkg.isNotBlank()) {
                    AdbScriptGenerator.singlePackageCommand(firstPkg, rollbackMode, method)
                } else {
                    "adb shell pm list packages -u"
                }
            }
            val typeTag = when (method) {
                ExecutionMethod.SHIZUKU -> "SHIZUKU_SCRIPT"
                ExecutionMethod.ROOT -> "ROOT_SCRIPT"
                ExecutionMethod.SOFT_FREEZE -> "SOFT_FREEZE_SCRIPT"
                ExecutionMethod.APPOPS_THROTTLE -> "APPOPS_SCRIPT"
                ExecutionMethod.MAGISK_MODULE -> "MAGISK_MODULE"
                ExecutionMethod.CANTA_HANDOFF -> "CANTA_HANDOFF"
                ExecutionMethod.DNS_SHIELD -> "DNS_SHIELD"
                ExecutionMethod.ADB, ExecutionMethod.GUIDED -> "ADB_SCRIPT"
            }
            repository.logAction(
                packageName = if (count == 1 && firstPkg.isNotBlank()) firstPkg else "$count packages",
                appName = title,
                actionType = typeTag,
                safetyTier = SafetyTier.RECOMMENDED.name,
                apkSizeBytes = 0L,
                adbRollbackCommand = rollback,
                notes = "Generated ${method.shortLabel} (${effectiveMode.label}) output for $count package(s)."
            )
        }
    }

    fun saveSelectionAsPreset(name: String, description: String) {
        val selected = _selectedPackages.value.toList()
        if (selected.isEmpty() || name.isBlank()) return
        viewModelScope.launch {
            repository.savePreset(name, description.ifBlank { "Custom user debloat profile" }, selected)
            emitMessage("Saved preset \"$name\" (${selected.size} packages).")
        }
    }

    fun importPresetFromJson(rawJson: String) {
        val parsed = AdbScriptGenerator.parseProfileJson(rawJson)
        if (parsed == null || parsed.third.isEmpty()) {
            emitMessage("Invalid JSON profile format.")
            return
        }
        viewModelScope.launch {
            val (name, desc, pkgs) = parsed
            repository.savePreset(name, desc, pkgs)
            emitMessage("Imported preset \"$name\" (${pkgs.size} packages).")
        }
    }

    fun deletePreset(id: Long) {
        viewModelScope.launch {
            repository.deletePreset(id)
            emitMessage("Preset deleted.")
        }
    }

    fun takeDeviceSnapshot(customLabel: String? = null) {
        val ready = _scanState.value as? ScanUiState.Ready ?: return
        val label = customLabel?.takeIf { it.isNotBlank() } ?: run {
            val stamp = SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date())
            "ROM Snapshot • $stamp"
        }
        viewModelScope.launch {
            repository.saveSnapshot(label, ready.telemetry, ready.packages)
            emitMessage("Saved snapshot: $label (${ready.packages.size} packages)")
        }
    }

    fun compareSnapshotWithLive(snapshot: DeviceSnapshotEntity) {
        val ready = _scanState.value as? ScanUiState.Ready ?: run {
            emitMessage("Wait for live scan to finish before comparing.")
            return
        }
        val baseEntries = AdbScriptGenerator.decodeSnapshotManifest(snapshot.manifestJson)
        if (baseEntries.isEmpty()) {
            emitMessage("This legacy snapshot has no package manifest. Capture a new snapshot to diff.")
            return
        }
        val liveEntries = ready.packages.map {
            SnapshotPackageEntry(
                packageName = it.packageName,
                appName = it.appName,
                isEnabled = it.isEnabled,
                isSystemApp = it.isSystemApp,
                apkSizeBytes = it.apkSizeBytes
            )
        }
        _snapshotDiff.value = AdbScriptGenerator.computeSnapshotDiff(
            baseLabel = snapshot.label,
            baseScore = snapshot.cleanlinessScore,
            baseEntries = baseEntries,
            targetLabel = "Current Live Device",
            targetScore = ready.telemetry.cleanlinessScore,
            targetEntries = liveEntries
        )
    }

    fun compareTwoSnapshots(older: DeviceSnapshotEntity, newer: DeviceSnapshotEntity) {
        val baseEntries = AdbScriptGenerator.decodeSnapshotManifest(older.manifestJson)
        val targetEntries = AdbScriptGenerator.decodeSnapshotManifest(newer.manifestJson)
        if (baseEntries.isEmpty() || targetEntries.isEmpty()) {
            emitMessage("Both snapshots must contain package manifests. Capture new snapshots to compare.")
            return
        }
        _snapshotDiff.value = AdbScriptGenerator.computeSnapshotDiff(
            baseLabel = older.label,
            baseScore = older.cleanlinessScore,
            baseEntries = baseEntries,
            targetLabel = newer.label,
            targetScore = newer.cleanlinessScore,
            targetEntries = targetEntries
        )
    }

    fun dismissSnapshotDiff() {
        _snapshotDiff.value = null
    }

    fun buildDisabledStateBackupJson(): String? {
        val ready = _scanState.value as? ScanUiState.Ready ?: return null
        return AdbScriptGenerator.exportStateBackupJson(ready.packages)
    }

    fun importStateBackupJson(rawJson: String) {
        val ready = _scanState.value as? ScanUiState.Ready ?: run {
            emitMessage("Wait for device scan to finish before restoring.")
            return
        }
        val bundle = AdbScriptGenerator.parseStateBackupJson(rawJson)
        if (bundle == null) {
            emitMessage("Invalid disabled-state backup JSON file.")
            return
        }
        _restorePlan.value = AdbScriptGenerator.buildStateRestorePlan(bundle, ready.packages)
    }

    fun dismissRestorePlan() {
        _restorePlan.value = null
    }

    fun queueRestoreNeedsDisable() {
        val plan = _restorePlan.value ?: return
        val ready = _scanState.value as? ScanUiState.Ready ?: return
        val liveMap = ready.packages.associateBy { it.packageName }
        val items = plan.items
            .filter { it.status == RestoreItemStatus.NEEDS_DISABLE }
            .mapNotNull { liveMap[it.packageName] }
            .map { GuidedQueueItem(pkg = it) }
        _restorePlan.value = null
        if (items.isEmpty()) {
            emitMessage("All backed-up apps are already disabled or not installed.")
        } else {
            _guidedQueue.value = items
        }
    }

    fun loadRestoreIntoStudio() {
        val plan = _restorePlan.value ?: return
        val targets = plan.items
            .filter { it.status == RestoreItemStatus.NEEDS_DISABLE }
            .map { it.packageName }
        _restorePlan.value = null
        if (targets.isEmpty()) {
            emitMessage("Nothing to disable — device already matches this backup.")
        } else {
            loadPackagesIntoStudio(
                title = "Restore Backup (${plan.sourceDevice})",
                packageNames = targets,
                mode = AdbScriptMode.DISABLE_USER_0
            )
            emitMessage("Loaded ${targets.size} restore packages into Studio.")
        }
    }

    fun deleteSnapshot(id: Long) {
        viewModelScope.launch { repository.deleteSnapshot(id) }
    }

    fun deleteAuditAction(id: Long) {
        viewModelScope.launch { repository.deleteAction(id) }
    }

    fun clearAuditHistory() {
        viewModelScope.launch {
            repository.clearActions()
            emitMessage("Audit log cleared.")
        }
    }

    fun buildAuditReportMarkdown(): String {
        return AdbScriptGenerator.exportAuditReportMarkdown(auditActions.value)
    }

    fun setSafetyLock(enabled: Boolean) {
        viewModelScope.launch { repository.setSafetyLock(enabled) }
    }

    fun setExpertMode(enabled: Boolean) {
        viewModelScope.launch { repository.setExpertMode(enabled) }
    }

    fun setDefaultExecutionMethod(method: ExecutionMethod) {
        viewModelScope.launch {
            repository.setDefaultExecutionMethod(method)
            _studioState.update { it.copy(method = method) }
        }
    }

    fun setDefaultAdbMode(mode: AdbScriptMode) {
        viewModelScope.launch {
            repository.setDefaultAdbMode(mode)
            _studioState.update { it.copy(mode = mode) }
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setTargetFormFactorOverride(formFactor: DeviceFormFactor?) {
        viewModelScope.launch {
            repository.setTargetFormFactorOverride(formFactor)
            val label = formFactor?.displayName ?: "Auto-Detect"
            emitMessage("Target profile switched to $label. Re-scoring packages…")
            rescanDevice(silent = true)
        }
    }

    fun openFallbackCascade(pkg: DevicePackage) {
        _activeFallbackPackage.value = pkg
    }

    fun dismissFallbackCascade() {
        _activeFallbackPackage.value = null
    }

    fun recordFallbackOutcome(
        pkg: DevicePackage,
        method: ExecutionMethod,
        worked: Boolean,
        errorNote: String = ""
    ) {
        viewModelScope.launch {
            repository.logMethodAttempt(
                packageName = pkg.packageName,
                method = method,
                outcome = if (worked) "APPLIED" else "FAILED",
                errorNote = errorNote
            )
            if (worked) {
                repository.logAction(
                    packageName = pkg.packageName,
                    appName = pkg.appName,
                    actionType = method.name,
                    safetyTier = pkg.intel.safetyTier.name,
                    apkSizeBytes = pkg.apkSizeBytes,
                    adbRollbackCommand = FallbackCascadeEngine.rollbackForMethod(
                        pkg.packageName,
                        method,
                        pkg.isSystemApp
                    ),
                    notes = "Applied via Fallback Cascade (${method.shortLabel})"
                )
                emitMessage("${pkg.appName}: marked applied with ${method.shortLabel}.")
            } else {
                emitMessage("Stepped down from ${method.shortLabel} for ${pkg.appName}.")
            }
        }
    }

    fun resetFallbackHistory(packageName: String) {
        viewModelScope.launch {
            repository.clearAttemptsForPackage(packageName)
            emitMessage("Reset fallback history for $packageName.")
        }
    }

    fun buildSystemlessModuleZipBytes(): ByteArray {
        val ready = _scanState.value as? ScanUiState.Ready
        val targets = _studioState.value.targetPackages
        val matched = ready?.packages?.filter { it.packageName in targets }.orEmpty()
        return SystemlessModuleBuilder.buildModuleZipBytes(
            moduleName = _studioState.value.profileTitle,
            packages = matched,
            fallbackPackageNames = targets
        )
    }

    fun buildDnsBlocklist(format: DnsExportFormat): String {
        val ready = _scanState.value as? ScanUiState.Ready
        val targets = _studioState.value.targetPackages
        val matched = ready?.packages?.filter { it.packageName in targets }
            ?.takeIf { it.isNotEmpty() }
            ?: ready?.packages.orEmpty()
        return DnsBlocklistExporter.exportBlocklist(
            packages = matched,
            format = format,
            title = "PurgeOS DNS Shield — ${_studioState.value.profileTitle}"
        )
    }

    fun buildPairedRollbackScript(): String {
        val state = _studioState.value
        val effectiveMode = AdbScriptGenerator.effectiveModeFor(state.mode, state.method)
        val invMode = AdbScriptGenerator.inverseModeFor(effectiveMode)
        return AdbScriptGenerator.generateScript(
            packages = state.targetPackages,
            mode = invMode,
            format = state.format,
            profileName = "UNDO — ${state.profileTitle}",
            method = state.method
        )
    }

    fun runPlaybookGuidedQueue(playbook: AutomationPlaybook) {
        val ready = _scanState.value as? ScanUiState.Ready ?: return
        val targets = playbook.targetPackageNames.toSet()
        val items = ready.packages
            .filter { it.packageName in targets && it.isEnabled }
            .sortedBy { it.intel.safetyTier.riskRank }
            .map { GuidedQueueItem(pkg = it) }
        if (items.isEmpty()) {
            emitMessage("No active targets remain for ${playbook.title}.")
            return
        }
        maybeAutoSnapshot("Pre-${playbook.kind.shortBadge}")
        _guidedQueue.value = items
        emitMessage("Started ${playbook.title} (${items.size} apps).")
    }

    fun loadPlaybookIntoStudio(playbook: AutomationPlaybook) {
        if (playbook.targetPackageNames.isEmpty()) {
            emitMessage("No targets found for ${playbook.title}.")
            return
        }
        maybeAutoSnapshot("Pre-${playbook.kind.shortBadge}")
        loadPackagesIntoStudio(
            title = playbook.title,
            packageNames = playbook.targetPackageNames,
            mode = playbook.mode,
            method = playbook.method
        )
        emitMessage("Loaded ${playbook.title} (${playbook.targetPackageNames.size} targets) into Studio.")
    }

    private fun maybeAutoSnapshot(reason: String) {
        if (!preferences.value.autoSnapshotBeforeWorkflow) return
        val ready = _scanState.value as? ScanUiState.Ready ?: return
        val lastSnap = snapshots.value.firstOrNull()
        val thirtyMinutesAgo = System.currentTimeMillis() - 30L * 60_000L
        if (lastSnap != null && lastSnap.timestamp > thirtyMinutesAgo) return
        val stamp = SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date())
        viewModelScope.launch {
            repository.saveSnapshot("Auto $reason • $stamp", ready.telemetry, ready.packages)
        }
    }

    fun buildAutomationBundle(
        format: AdbScriptFormat = _studioState.value.format,
        method: ExecutionMethod = _studioState.value.method
    ): AutomationBundle {
        return SmartHealthAdvisorEngine.buildAutomationBundle(
            report = advisorReport.value,
            format = format,
            method = method
        )
    }

    fun ignoreAdvisorPackage(pkg: DevicePackage) {
        viewModelScope.launch {
            repository.addIgnoredAdvisorPackage(pkg.packageName)
            emitMessage("Kept ${pkg.appName} — hidden from Advisor suggestions.")
        }
    }

    fun resetIgnoredAdvisorPackages() {
        viewModelScope.launch {
            repository.clearIgnoredAdvisorPackages()
            emitMessage("Restored all kept apps back into Advisor analysis.")
        }
    }

    fun setAutoSnapshotBeforeWorkflow(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoSnapshotBeforeWorkflow(enabled)
        }
    }

    fun emitMessage(text: String) {
        _messages.tryEmit(text)
    }
}
