package com.optnow.app.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.os.storage.StorageManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.optnow.app.UiState
import com.optnow.app.data.AppCacheInfo
import com.optnow.app.data.JunkGroup
import com.optnow.app.data.JunkType
import com.optnow.app.ui.components.GradientHeader
import com.optnow.app.ui.components.IconBadge
import com.optnow.app.ui.components.SectionCard
import com.optnow.app.ui.components.StorageRing
import com.optnow.app.ui.components.icon
import com.optnow.app.ui.components.uiColor
import com.optnow.app.ui.theme.BrandBlue
import com.optnow.app.ui.theme.BrandTeal
import com.optnow.app.util.Permissions
import com.optnow.app.util.countOf
import com.optnow.app.util.formatCount
import com.optnow.app.util.formatSize

private const val MAX_ITEMS_SHOWN = 150

@Composable
fun CleanerScreen(
    state: UiState,
    onScan: () -> Unit,
    onCancel: () -> Unit,
    onToggleItem: (String) -> Unit,
    onToggleGroup: (JunkType) -> Unit,
    onClean: () -> Unit,
    onReloadAppCache: () -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(setOf<JunkType>()) }
    var confirmClean by remember { mutableStateOf(false) }

    val clearCacheLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { onReloadAppCache() }

    val onClearAllAppCache: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                clearCacheLauncher.launch(Intent(StorageManager.ACTION_CLEAR_APP_CACHE))
            } catch (e: Exception) {
                openStorageSettings(context)
            }
        } else {
            openStorageSettings(context)
        }
    }

    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item { CleanerHeader(state, onScan, onCancel) }

            item {
                AppCacheCard(
                    info = state.appCache,
                    loading = state.appCacheLoading,
                    onGrantUsage = { context.startActivity(Permissions.usageAccessIntent()) },
                    onClearAll = onClearAllAppCache,
                    onOpenApp = { pkg -> context.startActivity(Permissions.appDetailsIntent(pkg)) },
                    onReload = onReloadAppCache,
                )
            }

            if (state.junkScanned && state.junkGroups.isEmpty() && !state.junkScanning) {
                item {
                    SectionCard(Modifier.padding(horizontal = 16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(Icons.Rounded.CheckCircle, BrandTeal)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Your storage is clean!", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "No junk files left to remove.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            items(state.junkGroups, key = { it.type.name }) { group ->
                JunkGroupCard(
                    group = group,
                    selected = state.selectedJunk,
                    expanded = group.type in expanded,
                    onExpand = {
                        expanded = if (group.type in expanded) expanded - group.type else expanded + group.type
                    },
                    onToggleGroup = { onToggleGroup(group.type) },
                    onToggleItem = onToggleItem,
                )
            }

            item {
                Row(
                    Modifier.padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(Icons.Rounded.Shield, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "OptNow only preselects files that are generally safe to delete. Old APKs, trash and app leftovers " +
                            "are never preselected, so review them before cleaning. " +
                            "On Android 11+, the system locks the Android/data folder, so other apps' cache " +
                            "is cleared with the \"Clear shared cache\" button.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Clean button pinned to the bottom
        AnimatedVisibility(visible = state.junkGroups.isNotEmpty()) {
            Surface(
                tonalElevation = 3.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Selected", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatSize(state.selectedJunkBytes), style = MaterialTheme.typography.titleLarge)
                    }
                    Button(
                        onClick = { confirmClean = true },
                        enabled = state.selectedJunk.isNotEmpty() && !state.cleaning,
                        modifier = Modifier.height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        if (state.cleaning) {
                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
                            Spacer(Modifier.width(10.dp))
                            Text("Cleaning…")
                        } else {
                            Icon(Icons.Rounded.CleaningServices, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Clean")
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(contentPadding.calculateBottomPadding()))
    }

    if (confirmClean) {
        AlertDialog(
            onDismissRequest = { confirmClean = false },
            icon = { Icon(Icons.Rounded.CleaningServices, null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Clean ${formatSize(state.selectedJunkBytes)}?") },
            text = { Text("${countOf(state.selectedJunk.size, "selected item")} will be permanently deleted.") },
            confirmButton = {
                Button(onClick = {
                    confirmClean = false
                    onClean()
                }) { Text("Clean") }
            },
            dismissButton = { TextButton(onClick = { confirmClean = false }) { Text("Cancel") } },
        )
    }
}

private fun openStorageSettings(context: android.content.Context) {
    try {
        context.startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "Storage settings aren't available", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun CleanerHeader(state: UiState, onScan: () -> Unit, onCancel: () -> Unit) {
    GradientHeader {
        Text("Cleaner", style = MaterialTheme.typography.headlineSmall, color = Color.White)
        Text(
            "Safely remove cache & junk files",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.8f),
        )
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(contentAlignment = Alignment.Center) {
                if (state.junkScanning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(120.dp),
                        color = Color.White,
                        strokeWidth = 10.dp,
                        trackColor = Color.White.copy(alpha = 0.22f),
                    )
                    Icon(Icons.Rounded.CleaningServices, null, tint = Color.White, modifier = Modifier.size(40.dp))
                } else {
                    val frac = if (state.totalJunkBytes > 0) state.selectedJunkBytes.toFloat() / state.totalJunkBytes else 0f
                    StorageRing(fraction = frac, size = 120.dp, stroke = 10.dp) {
                        Icon(
                            if (state.lastClean != null && state.junkGroups.isEmpty()) Icons.Rounded.CheckCircle else Icons.Rounded.CleaningServices,
                            null,
                            tint = Color.White,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.width(20.dp))
            Column {
                when {
                    state.junkScanning -> {
                        Text("Looking for junk…", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            state.junkProgressPath,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.75f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    state.lastClean != null && state.junkGroups.isEmpty() -> {
                        Text(formatSize(state.lastClean.freedBytes), style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Text("freed up", color = Color.White.copy(alpha = 0.85f))
                    }
                    state.junkScanned -> {
                        Text(formatSize(state.totalJunkBytes), style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Text("junk found", color = Color.White.copy(alpha = 0.85f))
                        Text(
                            "${formatSize(state.selectedJunkBytes)} selected",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.75f),
                        )
                    }
                    else -> {
                        Text("Ready to scan", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text(
                            "Find cache, thumbnails, temporary files, old APKs & empty folders",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        if (state.junkScanning) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
            ) { Text("Cancel") }
        } else {
            Button(
                onClick = onScan,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = BrandBlue),
            ) {
                Icon(if (state.junkScanned) Icons.Rounded.Refresh else Icons.Rounded.CleaningServices, null)
                Spacer(Modifier.width(8.dp))
                Text(if (state.junkScanned) "Scan Again" else "Scan for Junk")
            }
        }
    }
}

@Composable
private fun AppCacheCard(
    info: AppCacheInfo?,
    loading: Boolean,
    onGrantUsage: () -> Unit,
    onClearAll: () -> Unit,
    onOpenApp: (String) -> Unit,
    onReload: () -> Unit,
) {
    var showApps by remember { mutableStateOf(false) }
    SectionCard(
        Modifier.padding(horizontal = 16.dp),
        title = "App Cache",
        trailing = {
            if (loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            else if (info?.hasUsageAccess == true) {
                TextButton(onClick = onReload) { Text("Refresh") }
            }
        },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Rounded.Apps, BrandBlue)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                if (info?.hasUsageAccess == true) {
                    Text(formatSize(info.totalCache), style = MaterialTheme.typography.titleLarge)
                    Text(
                        "cache from ${countOf(info.appCount, "app")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text("Cache size unknown", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Grant \"Usage access\" so OptNow can measure each app's cache.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (info?.hasUsageAccess != true) {
                OutlinedButton(onClick = onGrantUsage, modifier = Modifier.weight(1f)) { Text("Grant Access") }
            }
            FilledTonalButton(onClick = onClearAll, modifier = Modifier.weight(1f)) {
                Text(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) "Clear shared cache" else "Open settings",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // ACTION_CLEAR_APP_CACHE only clears caches in shared storage, never /data/data.
            Spacer(Modifier.height(8.dp))
            Text(
                "Clears app caches in shared storage. Android keeps each app's private cache locked, " +
                    "so clear that from the app's info page.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (info?.hasUsageAccess == true && info.topApps.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = { showApps = !showApps }) {
                Text(if (showApps) "Hide details" else "Show apps with the most cache")
                Icon(if (showApps) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
            }
            AnimatedVisibility(showApps) {
                Column {
                    info.topApps.forEach { app ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .clickable { onOpenApp(app.packageName) }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(app.label, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    app.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(formatSize(app.cacheBytes), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Info, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Tap an app to open its info page and clear its cache individually.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JunkGroupCard(
    group: JunkGroup,
    selected: Set<String>,
    expanded: Boolean,
    onExpand: () -> Unit,
    onToggleGroup: () -> Unit,
    onToggleItem: (String) -> Unit,
) {
    val selCount = group.items.count { it.path in selected }
    val tri = when (selCount) {
        0 -> ToggleableState.Off
        group.items.size -> ToggleableState.On
        else -> ToggleableState.Indeterminate
    }
    val isEmptyFolders = group.type == JunkType.EMPTY_FOLDERS

    SectionCard(Modifier.padding(horizontal = 16.dp).animateContentSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .clickable(onClick = onExpand),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBadge(group.type.icon(), group.type.uiColor)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(group.type.label, style = MaterialTheme.typography.titleSmall)
                Text(
                    if (isEmptyFolders) countOf(group.items.size, "folder")
                    else "${countOf(group.items.size, "item")} • ${formatSize(group.totalSize)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TriStateCheckbox(state = tri, onClick = onToggleGroup)
        }

        if (expanded) {
            Spacer(Modifier.height(6.dp))
            Text(
                group.type.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(10.dp),
            )
            Spacer(Modifier.height(6.dp))
            group.items.take(MAX_ITEMS_SHOWN).forEach { item ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .clickable { onToggleItem(item.path) }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = item.path in selected, onCheckedChange = { onToggleItem(item.path) })
                    Column(Modifier.weight(1f)) {
                        Text(
                            item.note ?: item.name,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            item.path,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!isEmptyFolders) {
                        Spacer(Modifier.width(8.dp))
                        Text(formatSize(item.size), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            if (group.items.size > MAX_ITEMS_SHOWN) {
                Text(
                    "+${formatCount(group.items.size - MAX_ITEMS_SHOWN)} more",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 12.dp, top = 6.dp),
                )
            }
        }
    }
}
