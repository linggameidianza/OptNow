package com.optnow.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SdCard
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.optnow.app.R
import com.optnow.app.UiState
import com.optnow.app.data.FileCategory
import com.optnow.app.data.FileItem
import com.optnow.app.data.StorageVolumeInfo
import com.optnow.app.ui.components.GradientHeader
import com.optnow.app.ui.components.IconBadge
import com.optnow.app.ui.components.LegendDot
import com.optnow.app.ui.components.SectionCard
import com.optnow.app.ui.components.SegmentedBar
import com.optnow.app.ui.components.StorageRing
import com.optnow.app.ui.components.icon
import com.optnow.app.ui.components.uiColor
import com.optnow.app.ui.theme.BrandBlue
import com.optnow.app.ui.theme.BrandTeal
import com.optnow.app.util.countOf
import com.optnow.app.util.formatCount
import com.optnow.app.util.formatDateTime
import com.optnow.app.util.formatSize

@Composable
fun HomeScreen(
    state: UiState,
    topFiles: List<FileItem>,
    onScan: () -> Unit,
    onCancelScan: () -> Unit,
    onOpenCategory: (FileCategory?) -> Unit,
    onOpenCleaner: () -> Unit,
    contentPadding: PaddingValues,
) {
    val total = state.volumes.sumOf { it.totalBytes }
    val used = state.volumes.sumOf { it.usedBytes }
    val fraction = if (total > 0) used.toFloat() / total else 0f

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            GradientHeader {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                        Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.requiredSize(78.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("OptNow", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                        Text(
                            "Analyze & clean your storage",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.8f),
                        )
                    }
                }
                Spacer(Modifier.height(22.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StorageRing(fraction = fraction, size = 132.dp) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "${(fraction * 100).toInt()}%",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                            )
                            Text("used", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.8f))
                        }
                    }
                    Spacer(Modifier.width(20.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HeaderStat("Used", formatSize(used))
                        HeaderStat("Free", formatSize((total - used).coerceAtLeast(0)))
                        HeaderStat("Total", formatSize(total))
                    }
                }
                Spacer(Modifier.height(20.dp))
                AnimatedContent(targetState = state.scanning, label = "scan") { scanning ->
                    if (scanning) {
                        ScanningPanel(state, onCancelScan)
                    } else {
                        Column {
                            Button(
                                onClick = onScan,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = BrandBlue,
                                ),
                            ) {
                                Icon(if (state.lastScanAt == null) Icons.Rounded.Search else Icons.Rounded.Refresh, null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (state.lastScanAt == null) "Scan Storage" else "Scan Again")
                            }
                            state.lastScanAt?.let {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Last scan: ${formatDateTime(it)} • ${countOf(state.files.size, "file")}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.align(Alignment.CenterHorizontally),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Storage volumes
        item {
            SectionCard(Modifier.padding(horizontal = 16.dp), title = "Storage") {
                state.volumes.forEachIndexed { i, v ->
                    if (i > 0) Spacer(Modifier.height(16.dp))
                    VolumeRow(v)
                }
                if (state.volumes.none { it.isRemovable }) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "No SD card detected",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Categories
        item {
            SectionCard(
                Modifier.padding(horizontal = 16.dp),
                title = "File Categories",
                trailing = {
                    if (state.files.isNotEmpty()) {
                        Text(
                            formatSize(state.totalScannedBytes),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
            ) {
                if (state.categoryStats.isEmpty()) {
                    Text(
                        "Tap \"Scan Storage\" to see a breakdown of your documents, videos, music, images and other files.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    SegmentedBar(
                        FileCategory.entries.map { (state.categoryStats[it]?.size ?: 0L).toFloat() to it.uiColor }
                    )
                    Spacer(Modifier.height(12.dp))
                    FileCategory.entries
                        .sortedByDescending { state.categoryStats[it]?.size ?: 0L }
                        .forEach { cat ->
                            val st = state.categoryStats[cat]
                            CategoryRow(cat, st?.count ?: 0, st?.size ?: 0L, state.totalScannedBytes) {
                                onOpenCategory(cat)
                            }
                        }
                }
            }
        }

        // Largest files
        if (topFiles.isNotEmpty()) {
            item {
                SectionCard(
                    Modifier.padding(horizontal = 16.dp),
                    title = "Largest Files",
                    trailing = { TextButton(onClick = { onOpenCategory(null) }) { Text("See all") } },
                ) {
                    topFiles.forEach { f ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconBadge(f.category.icon(), f.category.uiColor, 38.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(f.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    f.parentPath,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(formatSize(f.size), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Cleaner shortcut
        item {
            Row(
                Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(Brush.horizontalGradient(listOf(BrandTeal, BrandBlue)))
                    .clickable(onClick = onOpenCleaner)
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.CleaningServices, null, tint = Color.White)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Clean Junk Files", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Cache, thumbnails, temporary files, old APKs & more",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Icon(Icons.Rounded.ChevronRight, null, tint = Color.White)
            }
        }
    }
}

@Composable
private fun HeaderStat(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.75f))
        Text(value, style = MaterialTheme.typography.titleMedium, color = Color.White)
    }
}

@Composable
private fun ScanningPanel(state: UiState, onCancel: () -> Unit) {
    val p = state.progress
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(Color.White.copy(alpha = 0.16f))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Scanning ${p?.volumeLabel?.ifEmpty { null } ?: "storage"}…",
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    "${countOf(p?.filesScanned ?: 0, "file")} • ${formatSize(p?.bytesScanned ?: 0)}",
                    color = Color.White.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            OutlinedButton(
                onClick = onCancel,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
            ) { Text("Cancel") }
        }
        Spacer(Modifier.height(12.dp))
        LinearProgressIndicator(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = Color.White,
            trackColor = Color.White.copy(alpha = 0.25f),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            p?.currentPath ?: "",
            color = Color.White.copy(alpha = 0.7f),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun VolumeRow(v: StorageVolumeInfo) {
    val color = if (v.isRemovable) BrandTeal else BrandBlue
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconBadge(if (v.isRemovable) Icons.Rounded.SdCard else Icons.Rounded.PhoneAndroid, color)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row {
                Text(v.label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text("${(v.usedFraction * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = color)
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { v.usedFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = color,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                drawStopIndicator = {},
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "${formatSize(v.usedBytes)} of ${formatSize(v.totalBytes)} • ${formatSize(v.freeBytes)} free",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CategoryRow(cat: FileCategory, count: Int, size: Long, total: Long, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(cat.icon(), cat.uiColor, 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LegendDot(cat.uiColor)
                Text(cat.label, style = MaterialTheme.typography.titleSmall)
            }
            Text(
                "${countOf(count, "file")} • ${if (total > 0) (size * 100 / total) else 0}%",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(formatSize(size), style = MaterialTheme.typography.labelLarge)
        Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
