package com.optnow.app

import android.app.Application
import android.media.MediaScannerConnection
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.optnow.app.data.AppCacheInfo
import com.optnow.app.data.AppCacheRepository
import com.optnow.app.data.CategoryStat
import com.optnow.app.data.CleanResult
import com.optnow.app.data.DiskScanner
import com.optnow.app.data.FileCategory
import com.optnow.app.data.FileFilter
import com.optnow.app.data.FileItem
import com.optnow.app.data.JunkCleaner
import com.optnow.app.data.JunkGroup
import com.optnow.app.data.JunkScanner
import com.optnow.app.data.JunkType
import com.optnow.app.data.ScanProgress
import com.optnow.app.data.SortMode
import com.optnow.app.data.StorageVolumeInfo
import com.optnow.app.data.StorageVolumes
import com.optnow.app.util.countOf
import com.optnow.app.util.formatSize
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class UiState(
    val volumes: List<StorageVolumeInfo> = emptyList(),
    // Disk scan
    val scanning: Boolean = false,
    val progress: ScanProgress? = null,
    val files: List<FileItem> = emptyList(),
    val categoryStats: Map<FileCategory, CategoryStat> = emptyMap(),
    val lastScanAt: Long? = null,
    val filter: FileFilter = FileFilter(),
    // Cleaner
    val junkScanning: Boolean = false,
    val junkProgressPath: String = "",
    val junkScanned: Boolean = false,
    val junkGroups: List<JunkGroup> = emptyList(),
    val selectedJunk: Set<String> = emptySet(),
    val cleaning: Boolean = false,
    val lastClean: CleanResult? = null,
    val appCache: AppCacheInfo? = null,
    val appCacheLoading: Boolean = false,
) {
    val totalScannedBytes: Long get() = categoryStats.values.sumOf { it.size }
    val totalJunkBytes: Long get() = junkGroups.sumOf { it.totalSize }
    val selectedJunkBytes: Long
        get() = junkGroups.sumOf { g -> g.items.filter { it.path in selectedJunk }.sumOf { it.size } }
}

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val diskScanner = DiskScanner()
    private val junkScanner = JunkScanner(app)
    private var scanJob: Job? = null
    private var junkJob: Job? = null

    /** Filtered and sorted files, computed in the background. */
    val visibleFiles: StateFlow<List<FileItem>> = _state
        .map { it.files to it.filter }
        .distinctUntilChanged { a, b -> a.first === b.first && a.second == b.second }
        .map { (files, filter) -> applyFilter(files, filter) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        refreshVolumes()
    }

    fun refreshVolumes() {
        viewModelScope.launch {
            val vols = withContext(Dispatchers.IO) { StorageVolumes.detect(getApplication()) }
            _state.update { it.copy(volumes = vols) }
        }
    }

    // ---------------- Disk scan ----------------

    fun startScan() {
        if (_state.value.scanning) return
        scanJob = viewModelScope.launch {
            _state.update { it.copy(scanning = true, progress = null) }
            try {
                val vols = withContext(Dispatchers.IO) { StorageVolumes.detect(getApplication()) }
                _state.update { it.copy(volumes = vols) }
                val files = diskScanner.scan(vols) { p -> _state.update { it.copy(progress = p) } }
                val stats = withContext(Dispatchers.Default) { computeStats(files) }
                _state.update {
                    it.copy(
                        scanning = false,
                        files = files,
                        categoryStats = stats,
                        lastScanAt = System.currentTimeMillis(),
                    )
                }
            } catch (e: CancellationException) {
                _state.update { it.copy(scanning = false) }
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(scanning = false) }
                _messages.tryEmit("Scan failed: ${e.message}")
            }
        }
    }

    fun cancelScan() {
        scanJob?.cancel()
        _state.update { it.copy(scanning = false) }
    }

    fun setCategoryFilter(category: FileCategory?) =
        _state.update { it.copy(filter = it.filter.copy(category = category)) }

    fun setVolumeFilter(volumeId: String?) =
        _state.update { it.copy(filter = it.filter.copy(volumeId = volumeId)) }

    fun setSort(sort: SortMode) =
        _state.update { it.copy(filter = it.filter.copy(sort = sort)) }

    fun setQuery(query: String) =
        _state.update { it.copy(filter = it.filter.copy(query = query)) }

    fun deleteFiles(paths: Set<String>) {
        if (paths.isEmpty()) return
        viewModelScope.launch {
            val (freed, deleted, failed) = withContext(Dispatchers.IO) {
                var freedBytes = 0L
                val deletedPaths = mutableListOf<String>()
                var failedCount = 0
                for (p in paths) {
                    val f = File(p)
                    val size = f.length()
                    if (f.delete() || !f.exists()) {
                        freedBytes += size
                        deletedPaths += p
                    } else failedCount++
                }
                Triple(freedBytes, deletedPaths, failedCount)
            }
            if (deleted.isNotEmpty()) {
                MediaScannerConnection.scanFile(getApplication(), deleted.toTypedArray(), null, null)
            }
            val removed = deleted.toHashSet()
            val newFiles = withContext(Dispatchers.Default) { _state.value.files.filterNot { it.path in removed } }
            val stats = withContext(Dispatchers.Default) { computeStats(newFiles) }
            _state.update { it.copy(files = newFiles, categoryStats = stats) }
            refreshVolumes()
            val msg = buildString {
                append("${countOf(deleted.size, "file")} deleted, ${formatSize(freed)} freed")
                if (failed > 0) append(" • $failed failed")
            }
            _messages.tryEmit(msg)
        }
    }

    // ---------------- Junk cleaner ----------------

    fun startJunkScan() {
        if (_state.value.junkScanning) return
        junkJob = viewModelScope.launch {
            _state.update { it.copy(junkScanning = true, junkProgressPath = "", lastClean = null) }
            try {
                val vols = withContext(Dispatchers.IO) { StorageVolumes.detect(getApplication()) }
                val groups = junkScanner.scan(vols) { p -> _state.update { it.copy(junkProgressPath = p) } }
                val selected = groups
                    .filter { it.type.selectedByDefault }
                    .flatMap { g -> g.items.map { it.path } }
                    .toSet()
                _state.update {
                    it.copy(
                        junkScanning = false,
                        junkScanned = true,
                        junkGroups = groups,
                        selectedJunk = selected,
                    )
                }
            } catch (e: CancellationException) {
                _state.update { it.copy(junkScanning = false) }
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(junkScanning = false) }
                _messages.tryEmit("Junk scan failed: ${e.message}")
            }
        }
        loadAppCache()
    }

    fun cancelJunkScan() {
        junkJob?.cancel()
        _state.update { it.copy(junkScanning = false) }
    }

    fun toggleJunkItem(path: String) = _state.update {
        val sel = it.selectedJunk.toMutableSet()
        if (!sel.add(path)) sel.remove(path)
        it.copy(selectedJunk = sel)
    }

    fun toggleJunkGroup(type: JunkType) = _state.update { s ->
        val group = s.junkGroups.firstOrNull { it.type == type } ?: return@update s
        val paths = group.items.map { it.path }
        val allSelected = paths.all { it in s.selectedJunk }
        val sel = s.selectedJunk.toMutableSet()
        if (allSelected) sel.removeAll(paths.toSet()) else sel.addAll(paths)
        s.copy(selectedJunk = sel)
    }

    fun cleanSelected() {
        val s = _state.value
        if (s.cleaning || s.selectedJunk.isEmpty()) return
        val toClean = s.junkGroups.flatMap { g -> g.items.filter { it.path in s.selectedJunk } }
        viewModelScope.launch {
            _state.update { it.copy(cleaning = true) }
            val result = junkScanner.clean(toClean)
            val remaining = JunkCleaner.remainingGroups(_state.value.junkGroups, toClean, result)
            // Cleaned files must not linger in the Home and Files tabs.
            val newFiles = withContext(Dispatchers.IO) { JunkCleaner.withoutCleaned(_state.value.files, toClean) }
            val stats = withContext(Dispatchers.Default) { computeStats(newFiles) }
            _state.update {
                it.copy(
                    files = newFiles,
                    categoryStats = if (it.lastScanAt == null) it.categoryStats else stats,
                    cleaning = false,
                    junkGroups = remaining,
                    selectedJunk = emptySet(),
                    lastClean = result,
                )
            }
            refreshVolumes()
            val failed = result.failedItems.size
            _messages.tryEmit(
                if (failed == 0) "Done! ${formatSize(result.freedBytes)} freed"
                else "${formatSize(result.freedBytes)} freed • ${countOf(failed, "item")} couldn't be deleted"
            )
        }
    }

    fun loadAppCache() {
        viewModelScope.launch {
            _state.update { it.copy(appCacheLoading = true) }
            val info = AppCacheRepository.load(getApplication())
            _state.update { it.copy(appCache = info, appCacheLoading = false) }
        }
    }

    // ---------------- Helpers ----------------

    private fun computeStats(files: List<FileItem>): Map<FileCategory, CategoryStat> {
        val n = FileCategory.entries.size
        val counts = IntArray(n)
        val sizes = LongArray(n)
        for (f in files) {
            counts[f.category.ordinal]++
            sizes[f.category.ordinal] += f.size
        }
        return FileCategory.entries.associateWith { CategoryStat(counts[it.ordinal], sizes[it.ordinal]) }
    }

    private fun applyFilter(files: List<FileItem>, filter: FileFilter): List<FileItem> {
        val q = filter.query.trim().lowercase()
        val filtered = files.filter { f ->
            (filter.category == null || f.category == filter.category) &&
                (filter.volumeId == null || f.volumeId == filter.volumeId) &&
                (q.isEmpty() || f.name.lowercase().contains(q))
        }
        return when (filter.sort) {
            SortMode.SIZE_DESC -> filtered.sortedByDescending { it.size }
            SortMode.SIZE_ASC -> filtered.sortedBy { it.size }
            SortMode.NAME -> filtered.sortedBy { it.name.lowercase() }
            SortMode.NEWEST -> filtered.sortedByDescending { it.lastModified }
            SortMode.OLDEST -> filtered.sortedBy { it.lastModified }
        }
    }
}
