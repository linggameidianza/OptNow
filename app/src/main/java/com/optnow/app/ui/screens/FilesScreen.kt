package com.optnow.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.SdCard
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.optnow.app.UiState
import com.optnow.app.data.FileCategory
import com.optnow.app.data.FileItem
import com.optnow.app.data.SortMode
import com.optnow.app.ui.components.IconBadge
import com.optnow.app.ui.components.ThinBar
import com.optnow.app.ui.components.icon
import com.optnow.app.ui.components.uiColor
import com.optnow.app.ui.theme.DangerRed
import com.optnow.app.util.countOf
import com.optnow.app.util.formatCount
import com.optnow.app.util.formatDate
import com.optnow.app.util.formatSize
import com.optnow.app.util.openFile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilesScreen(
    state: UiState,
    files: List<FileItem>,
    onCategory: (FileCategory?) -> Unit,
    onVolume: (String?) -> Unit,
    onSort: (SortMode) -> Unit,
    onQuery: (String) -> Unit,
    onDelete: (Set<String>) -> Unit,
    onGoScan: () -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val filter = state.filter
    var selected by remember { mutableStateOf(setOf<String>()) }
    var sortMenu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    // Files hidden by a filter or search leave the selection, so Delete never removes unseen files.
    LaunchedEffect(files) {
        if (selected.isNotEmpty()) {
            val visible = files.mapTo(HashSet()) { it.path }
            selected = selected.filterTo(HashSet()) { it in visible }
        }
    }
    // A new sort, filter or search starts at the top; deleting files keeps the scroll position.
    val listState = rememberLazyListState()
    var shownFilter by remember { mutableStateOf(filter) }
    LaunchedEffect(files) {
        if (shownFilter != filter) {
            shownFilter = filter
            listState.scrollToItem(0)
        }
    }
    val selectionMode = selected.isNotEmpty()
    BackHandler(enabled = selectionMode) { selected = emptySet() }
    val maxSize = files.firstOrNull()?.size?.takeIf { filter.sort == SortMode.SIZE_DESC }
        ?: files.maxOfOrNull { it.size } ?: 1L
    val totalSize = remember(files) { files.sumOf { it.size } }
    val volumeLabels = state.volumes.associate { it.id to it.label }

    Column(Modifier.fillMaxSize()) {
        CenterAlignedTopAppBar(
            title = {
                Text(if (selectionMode) "${selected.size} selected" else "All Files")
            },
            navigationIcon = {
                if (selectionMode) {
                    IconButton(onClick = { selected = emptySet() }) { Icon(Icons.Rounded.Close, "Clear selection") }
                }
            },
            actions = {
                if (selectionMode) {
                    IconButton(onClick = { selected = files.map { it.path }.toSet() }) {
                        Icon(Icons.Rounded.SelectAll, "Select all")
                    }
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Rounded.Delete, "Delete", tint = DangerRed)
                    }
                } else {
                    Box {
                        IconButton(onClick = { sortMenu = true }) { Icon(Icons.Rounded.SwapVert, "Sort") }
                        DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                            SortMode.entries.forEach { mode ->
                                DropdownMenuItem(
                                    text = { Text(mode.label) },
                                    trailingIcon = {
                                        if (mode == filter.sort) Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                                    },
                                    onClick = {
                                        onSort(mode)
                                        sortMenu = false
                                    },
                                )
                            }
                        }
                    }
                }
            },
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
            ),
        )

        if (state.files.isEmpty()) {
            EmptyState(
                scanning = state.scanning,
                onGoScan = onGoScan,
                modifier = Modifier.padding(bottom = contentPadding.calculateBottomPadding()),
            )
            return@Column
        }

        OutlinedTextField(
            value = filter.query,
            onValueChange = onQuery,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            placeholder = { Text("Search file names…") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            trailingIcon = {
                if (filter.query.isNotEmpty()) {
                    IconButton(onClick = { onQuery("") }) { Icon(Icons.Rounded.Close, "Clear search") }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.large,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        )
        Spacer(Modifier.height(10.dp))

        // Category filter
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChip(
                    selected = filter.category == null,
                    onClick = { onCategory(null) },
                    label = { Text("All") },
                )
            }
            items(FileCategory.entries) { cat ->
                FilterChip(
                    selected = filter.category == cat,
                    onClick = { onCategory(if (filter.category == cat) null else cat) },
                    label = { Text(cat.label) },
                    leadingIcon = { Icon(cat.icon(), null, tint = cat.uiColor, modifier = Modifier.size(18.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = cat.uiColor.copy(alpha = 0.18f),
                    ),
                )
            }
        }

        // Volume filter (internal / SD)
        if (state.volumes.size > 1) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = filter.volumeId == null,
                        onClick = { onVolume(null) },
                        label = { Text("All storage") },
                    )
                }
                items(state.volumes) { v ->
                    FilterChip(
                        selected = filter.volumeId == v.id,
                        onClick = { onVolume(if (filter.volumeId == v.id) null else v.id) },
                        label = { Text(v.label) },
                        leadingIcon = {
                            Icon(
                                if (v.isRemovable) Icons.Rounded.SdCard else Icons.Rounded.PhoneAndroid,
                                null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "${countOf(files.size, "file")} • ${formatSize(totalSize)}",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.weight(1f),
            )
            Text(
                "Sort: ${filter.sort.label}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(files, key = { it.path }) { f ->
                FileRow(
                    file = f,
                    volumeLabel = volumeLabels[f.volumeId] ?: "",
                    fraction = f.size.toFloat() / maxSize.coerceAtLeast(1L),
                    selected = f.path in selected,
                    onClick = {
                        if (selectionMode) {
                            selected = if (f.path in selected) selected - f.path else selected + f.path
                        } else {
                            openFile(context, f.path)
                        }
                    },
                    onLongClick = {
                        selected = if (f.path in selected) selected - f.path else selected + f.path
                    },
                )
            }
        }
    }

    if (confirmDelete) {
        val bytes = files.filter { it.path in selected }.sumOf { it.size }
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            icon = { Icon(Icons.Rounded.Delete, null, tint = DangerRed) },
            title = { Text("Delete ${countOf(selected.size, "file")}?") },
            text = { Text("${formatSize(bytes)} will be permanently deleted. This can't be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(selected)
                        selected = emptySet()
                        confirmDelete = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileRow(
    file: FileItem,
    volumeLabel: String,
    fraction: Float,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(bg)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) {
            IconBadge(Icons.Rounded.CheckCircle, MaterialTheme.colorScheme.primary, 42.dp)
        } else {
            IconBadge(file.category.icon(), file.category.uiColor, 42.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    file.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(formatSize(file.size), style = MaterialTheme.typography.labelLarge)
            }
            Text(
                "${formatDate(file.lastModified)} • $volumeLabel • ${file.parentPath.substringAfterLast('/')}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            ThinBar(fraction, file.category.uiColor)
        }
    }
}

@Composable
private fun EmptyState(scanning: Boolean, onGoScan: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        IconBadge(Icons.Rounded.FolderOpen, MaterialTheme.colorScheme.primary, 84.dp)
        Spacer(Modifier.height(16.dp))
        Text(
            if (scanning) "Scan in progress…" else "No files yet",
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Scan your storage to see every file, largest first.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (!scanning) {
            Spacer(Modifier.height(20.dp))
            Button(onClick = onGoScan) { Text("Scan Now") }
        }
    }
}
