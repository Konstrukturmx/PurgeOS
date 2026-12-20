package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FilterListOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.DevicePackage
import com.example.domain.model.PackageCategory
import com.example.domain.model.PackageOriginFilter
import com.example.domain.model.PackageSortOption
import com.example.domain.model.SafetyTier
import com.example.domain.model.SlowdownGrade
import com.example.ui.PackageFilterState
import com.example.ui.components.PackageIconBox
import com.example.ui.components.SafetyTierBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.tvFocusRing
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPurgeColors
import com.example.ui.util.FormatUtils

@Composable
fun PackagesScreen(
    packages: List<DevicePackage>,
    filterState: PackageFilterState,
    selectedPackages: Set<String>,
    safetyLockEnabled: Boolean,
    loadIcon: suspend (String) -> ImageBitmap?,
    onSearchChange: (String) -> Unit,
    onTierSelect: (SafetyTier?) -> Unit,
    onCategorySelect: (PackageCategory?) -> Unit,
    onOriginSelect: (PackageOriginFilter) -> Unit,
    onSortSelect: (PackageSortOption) -> Unit,
    onClearFilters: () -> Unit,
    onToggleSelect: (DevicePackage) -> Unit,
    onSelectAllFiltered: () -> Unit,
    onClearSelection: () -> Unit,
    onPackageClick: (DevicePackage) -> Unit,
    onLaunchGuidedQueue: () -> Unit,
    onSendToAdbStudio: () -> Unit,
    onSaveAsPresetClick: () -> Unit,
    activeDetailPackageName: String? = null,
    modifier: Modifier = Modifier
) {
    val purgeColors = LocalPurgeColors.current
    var sortMenuExpanded by remember { mutableStateOf(false) }

    val selectedList = remember(packages, selectedPackages) {
        packages.filter { it.packageName in selectedPackages }
    }
    val selectedBytes = remember(selectedList) {
        selectedList.sumOf { it.apkSizeBytes }
    }
    val selectedWithDependenciesCount = remember(selectedList) {
        selectedList.count { it.intel.neededBy.isNotEmpty() }
    }
    val hasActiveFilter = filterState.query.isNotBlank() ||
        filterState.selectedTier != null ||
        filterState.selectedCategory != null ||
        filterState.originFilter != PackageOriginFilter.ALL

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
        ) {
            // Sticky Search + Sort Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = filterState.query,
                        onValueChange = onSearchChange,
                        placeholder = {
                            Text(
                                text = "Search apps, package IDs, categories…",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (filterState.query.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchChange("") },
                                    modifier = Modifier.testTag("clear_search_button")
                                ) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("package_search_input")
                    )

                    Box {
                        FilledTonalIconButton(
                            onClick = { sortMenuExpanded = true },
                            modifier = Modifier.testTag("sort_packages_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Sort,
                                contentDescription = "Sort packages"
                            )
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false }
                        ) {
                            PackageSortOption.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = option.label,
                                            fontWeight = if (filterState.sortOption == option) {
                                                FontWeight.Bold
                                            } else {
                                                FontWeight.Normal
                                            },
                                            color = if (filterState.sortOption == option) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    },
                                    onClick = {
                                        onSortSelect(option)
                                        sortMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Safety Tier Chips Row
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(SafetyTier.entries) { tier ->
                        val selected = filterState.selectedTier == tier
                        val tint = purgeColors.colorForTier(tier)
                        FilterChip(
                            selected = selected,
                            onClick = { onTierSelect(tier) },
                            label = { Text(tier.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = tint.copy(alpha = 0.2f),
                                selectedLabelColor = tint
                            ),
                            modifier = Modifier.testTag("filter_tier_${tier.name.lowercase()}")
                        )
                    }
                }

                // Origin & Status Chips Row
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(PackageOriginFilter.entries) { origin ->
                        FilterChip(
                            selected = filterState.originFilter == origin,
                            onClick = { onOriginSelect(origin) },
                            label = { Text(origin.label) },
                            modifier = Modifier.testTag("filter_origin_${origin.name.lowercase()}")
                        )
                    }
                }

                // Category Chips Row
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(PackageCategory.entries) { category ->
                        FilterChip(
                            selected = filterState.selectedCategory == category,
                            onClick = { onCategorySelect(category) },
                            label = { Text(category.displayName) },
                            modifier = Modifier.testTag("filter_cat_${category.name.lowercase()}")
                        )
                    }
                }

                // Results Metadata Bar with Select All & Reset
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${packages.size} pkgs • ${filterState.sortOption.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (packages.isNotEmpty()) {
                            TextButton(
                                onClick = onSelectAllFiltered,
                                modifier = Modifier.testTag("select_all_filtered_button")
                            ) {
                                Text("Select All")
                            }
                        }
                        if (hasActiveFilter) {
                            TextButton(
                                onClick = onClearFilters,
                                modifier = Modifier.testTag("clear_filters_button")
                            ) {
                                Icon(
                                    Icons.Default.FilterListOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Reset")
                            }
                        }
                    }
                }
            }

            // Package List
            if (packages.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "No matching packages",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Try clearing active filters or switching origin tags.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (hasActiveFilter) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(onClick = onClearFilters) {
                            Text("Reset Filters")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(packages, key = { it.packageName }) { pkg ->
                        val isSelected = pkg.packageName in selectedPackages
                        val isLocked = pkg.intel.safetyTier == SafetyTier.UNSAFE && safetyLockEnabled
                        PackageRowCard(
                            pkg = pkg,
                            isSelected = isSelected,
                            isActiveDetail = activeDetailPackageName == pkg.packageName,
                            isLocked = isLocked,
                            loadIcon = loadIcon,
                            onCardClick = { onPackageClick(pkg) },
                            onCheckboxToggle = { onToggleSelect(pkg) }
                        )
                    }
                }
            }

            // Contextual Batch Action Dock — anchored below list so it never blocks card taps
            AnimatedVisibility(
                visible = selectedPackages.isNotEmpty(),
                enter = slideInVertically { it },
                exit = slideOutVertically { it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 8.dp,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "${selectedPackages.size} packages selected",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${FormatUtils.formatBytes(selectedBytes)} combined APK footprint",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row {
                            IconButton(
                                onClick = onSaveAsPresetClick,
                                modifier = Modifier.testTag("batch_save_preset_button")
                            ) {
                                Icon(
                                    Icons.Default.BookmarkAdd,
                                    contentDescription = "Save selection as preset",
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                            IconButton(
                                onClick = onClearSelection,
                                modifier = Modifier.testTag("batch_clear_selection_button")
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Clear selection"
                                )
                            }
                        }
                    }

                    if (selectedWithDependenciesCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = purgeColors.expert.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, purgeColors.expert.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("batch_dependency_warning_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.WarningAmber,
                                    contentDescription = "Dependency warning",
                                    tint = purgeColors.expert,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "$selectedWithDependenciesCount selected app(s) are required by other packages — review before removing.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = purgeColors.expert,
                                    maxLines = 2
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onLaunchGuidedQueue,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("batch_guided_remove_button")
                        ) {
                            Icon(
                                Icons.Default.DeleteSweep,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Guided Queue")
                        }
                        Button(
                            onClick = onSendToAdbStudio,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("batch_adb_script_button")
                        ) {
                            Icon(
                                Icons.Default.Terminal,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ADB Script")
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun PackageRowCard(
    pkg: DevicePackage,
    isSelected: Boolean,
    isActiveDetail: Boolean,
    isLocked: Boolean,
    loadIcon: suspend (String) -> ImageBitmap?,
    onCardClick: () -> Unit,
    onCheckboxToggle: () -> Unit
) {
    val purgeColors = LocalPurgeColors.current

    Surface(
        onClick = onCardClick,
        shape = RoundedCornerShape(16.dp),
        color = when {
            isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
            isActiveDetail -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.28f)
            else -> MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            width = if (isSelected || isActiveDetail) 1.5.dp else 1.dp,
            color = when {
                isSelected -> MaterialTheme.colorScheme.primary
                isActiveDetail -> MaterialTheme.colorScheme.secondary
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusRing(RoundedCornerShape(16.dp))
            .testTag("package_card_${pkg.packageName}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PackageIconBox(
                packageName = pkg.packageName,
                appName = pkg.appName,
                loadIcon = loadIcon,
                size = 44.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = pkg.appName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    SafetyTierBadge(pkg.intel.safetyTier)
                }

                Text(
                    text = pkg.packageName,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    val slowdownColor = when (pkg.slowdown.grade) {
                        SlowdownGrade.CRITICAL_LAG -> purgeColors.unsafe
                        SlowdownGrade.HEAVY -> purgeColors.expert
                        SlowdownGrade.MODERATE -> purgeColors.advanced
                        SlowdownGrade.LIGHT -> purgeColors.safe
                    }
                    StatusPill(
                        label = "${pkg.slowdown.grade.shortBadge} ${pkg.slowdown.compositeScore}",
                        tint = slowdownColor
                    )
                    StatusPill(
                        label = pkg.partition.mountPath,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    StatusPill(
                        label = FormatUtils.formatBytes(pkg.apkSizeBytes),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (pkg.intel.neededBy.isNotEmpty()) {
                        StatusPill(label = "DEP!", tint = purgeColors.expert)
                    } else if (!pkg.isEnabled) {
                        StatusPill(label = "OFF", tint = purgeColors.unlisted)
                    } else if (pkg.risk.detectedTrackers.isNotEmpty()) {
                        StatusPill(label = "${pkg.risk.detectedTrackers.size} TRK", tint = purgeColors.unsafe)
                    }
                }
            }

            if (isLocked) {
                IconButton(
                    onClick = onCheckboxToggle,
                    modifier = Modifier.testTag("locked_pkg_${pkg.packageName}")
                ) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = "Protected critical system package",
                        tint = purgeColors.unsafe,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onCheckboxToggle() },
                    colors = CheckboxDefaults.colors(
                        checkedColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("select_pkg_${pkg.packageName}")
                )
            }
        }
    }
}
