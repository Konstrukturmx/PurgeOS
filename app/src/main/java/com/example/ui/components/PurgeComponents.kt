package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.SettingsApplications
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.model.DevicePackage
import com.example.domain.model.GuidedQueueItem
import com.example.domain.model.SafetyTier
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalPurgeColors
import com.example.ui.util.FormatUtils

@Composable
fun SafetyTierBadge(
    tier: SafetyTier,
    modifier: Modifier = Modifier,
    showFullLabel: Boolean = false
) {
    val purgeColors = LocalPurgeColors.current
    val tint = purgeColors.colorForTier(tier)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.42f))
    ) {
        Text(
            text = if (showFullLabel) tier.displayName.uppercase() else tier.shortBadge,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.SemiBold
            ),
            color = tint,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun StatusPill(
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = tint.copy(alpha = 0.12f)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun PackageIconBox(
    packageName: String,
    appName: String,
    loadIcon: suspend (String) -> ImageBitmap?,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    var iconBitmap by remember(packageName) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(packageName) {
        iconBitmap = loadIcon(packageName)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(12.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        val bmp = iconBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = "$appName icon",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
                    .clip(RoundedCornerShape(9.dp))
            )
        } else {
            val initials = appName.trim().take(2).uppercase()
            Text(
                text = initials.ifBlank { "PK" },
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun CleanlinessArcGauge(
    score: Int,
    modifier: Modifier = Modifier,
    size: Dp = 112.dp
) {
    val purgeColors = LocalPurgeColors.current
    val targetFraction = (score.coerceIn(0, 100) / 100f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "cleanliness_arc"
    )
    val accent = when {
        score >= 80 -> purgeColors.safe
        score >= 55 -> purgeColors.advanced
        else -> purgeColors.unsafe
    }
    val trackColor = Color.White.copy(alpha = 0.14f)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 10.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(inset, inset)

            // Background sweep track (270 degrees)
            drawArc(
                color = trackColor,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            // Active glowing progress sweep
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(accent, Color(0xFF38BDF8), accent)
                ),
                startAngle = 135f,
                sweepAngle = 270f * animatedFraction,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$score",
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White
            )
            Text(
                text = "CLEAN",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                color = accent
            )
        }
    }
}

@Composable
fun SegmentedTelemetryBar(
    segments: List<Pair<Color, Int>>,
    modifier: Modifier = Modifier
) {
    val total = segments.sumOf { it.second }.coerceAtLeast(1)
    val fallbackBg = MaterialTheme.colorScheme.surfaceContainerHigh

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(RoundedCornerShape(6.dp))
    ) {
        drawRoundRect(
            color = fallbackBg,
            size = size,
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )
        val gapPx = 2.dp.toPx()
        var currentX = 0f
        segments.filter { it.second > 0 }.forEach { (color, count) ->
            val segWidth = (count.toFloat() / total.toFloat()) * size.width
            if (segWidth > 1f) {
                drawRect(
                    color = color,
                    topLeft = Offset(currentX, 0f),
                    size = Size((segWidth - gapPx).coerceAtLeast(2f), size.height)
                )
                currentX += segWidth
            }
        }
    }
}

@Composable
fun GuidedRemovalDialog(
    queue: List<GuidedQueueItem>,
    loadIcon: suspend (String) -> ImageBitmap?,
    onUninstall: (DevicePackage) -> Unit,
    onOpenSettings: (DevicePackage) -> Unit,
    onCopyAdb: (DevicePackage) -> Unit,
    onSkip: (String) -> Unit,
    onRefreshStatus: () -> Unit,
    onDismiss: () -> Unit,
    onMarkDone: ((String) -> Unit)? = null
) {
    val completedCount = queue.count { it.completed || it.skipped }
    val progress = if (queue.isEmpty()) 0f else completedCount.toFloat() / queue.size.toFloat()
    val purgeColors = LocalPurgeColors.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 24.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Guided Debloat Queue",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "$completedCount of ${queue.size} processed • Auto-verifies on return",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("guided_queue_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close queue")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
                Spacer(modifier = Modifier.height(14.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(queue, key = { it.pkg.packageName }) { item ->
                        val pkg = item.pkg
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (item.completed) {
                                purgeColors.safe.copy(alpha = 0.08f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = BorderStroke(
                                1.dp,
                                if (item.completed) purgeColors.safe.copy(alpha = 0.35f)
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    PackageIconBox(
                                        packageName = pkg.packageName,
                                        appName = pkg.appName,
                                        loadIcon = loadIcon,
                                        size = 40.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pkg.appName,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = pkg.packageName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (item.completed) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = "Verified",
                                            tint = purgeColors.safe,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    } else {
                                        SafetyTierBadge(pkg.intel.safetyTier)
                                    }
                                }

                                if (item.completed) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = item.actionNote.ifBlank { "Processed" },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = purgeColors.safe
                                    )
                                } else if (item.skipped) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Skipped by user",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (pkg.canDirectUninstall) {
                                            Button(
                                                onClick = { onUninstall(pkg) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("queue_uninstall_${pkg.packageName}"),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.primary
                                                )
                                            ) {
                                                Icon(
                                                    Icons.Default.DeleteOutline,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Uninstall")
                                            }
                                        } else {
                                            FilledTonalButton(
                                                onClick = { onOpenSettings(pkg) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("queue_settings_${pkg.packageName}")
                                            ) {
                                                Icon(
                                                    Icons.Default.SettingsApplications,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Disable / Info")
                                            }
                                        }
                                        IconButton(
                                            onClick = { onCopyAdb(pkg) },
                                            modifier = Modifier.testTag("queue_copy_adb_${pkg.packageName}")
                                        ) {
                                            Icon(
                                                Icons.Default.ContentCopy,
                                                contentDescription = "Copy ADB command",
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        if (onMarkDone != null) {
                                            IconButton(
                                                onClick = { onMarkDone(pkg.packageName) },
                                                modifier = Modifier.testTag("queue_done_${pkg.packageName}")
                                            ) {
                                                Icon(
                                                    Icons.Default.CheckCircle,
                                                    contentDescription = "Mark done",
                                                    tint = purgeColors.safe,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onSkip(pkg.packageName) },
                                            modifier = Modifier.testTag("queue_skip_${pkg.packageName}")
                                        ) {
                                            Icon(
                                                Icons.Default.SkipNext,
                                                contentDescription = "Skip package",
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(
                        onClick = onRefreshStatus,
                        modifier = Modifier.testTag("queue_verify_button")
                    ) {
                        Text("Verify Status")
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("queue_done_button")
                    ) {
                        Text("Done")
                    }
                }
            }
        }
    }
}

@Composable
fun SavePresetDialog(
    selectedCount: Int,
    totalBytes: Long,
    onSave: (name: String, description: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save Debloat Preset") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Store $selectedCount selected packages (${FormatUtils.formatBytes(totalBytes)}) as a reusable local profile.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Preset Name") },
                    placeholder = { Text("e.g., Pixel Lean Gaming") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preset_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Notes (Optional)") },
                    placeholder = { Text("Removes telemetry & unused media preloads") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preset_desc_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name, description)
                        onDismiss()
                    }
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("confirm_save_preset_button")
            ) {
                Text("Save Preset")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
