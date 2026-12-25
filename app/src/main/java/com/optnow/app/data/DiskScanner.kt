package com.optnow.app.data

import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File

/** Scans every file on all volumes (internal & SD card). */
class DiskScanner {

    suspend fun scan(
        volumes: List<StorageVolumeInfo>,
        onProgress: (ScanProgress) -> Unit,
    ): List<FileItem> = withContext(Dispatchers.IO) {
        val out = ArrayList<FileItem>(16_384)
        var files = 0
        var bytes = 0L
        var lastEmit = 0L

        for (vol in volumes) {
            val stack = ArrayDeque<File>()
            stack.addLast(vol.root)
            while (stack.isNotEmpty()) {
                ensureActive()
                val dir = stack.removeLast()
                val children = try { dir.listFiles() } catch (e: SecurityException) { null } ?: continue
                for (f in children) {
                    if (f.isDirectory) {
                        if (!FileOps.isSymlink(f)) stack.addLast(f)
                    } else {
                        val size = f.length()
                        out.add(
                            FileItem(
                                path = f.absolutePath,
                                name = f.name,
                                size = size,
                                lastModified = f.lastModified(),
                                category = FileCategory.fromName(f.name),
                                volumeId = vol.id,
                            )
                        )
                        files++
                        bytes += size
                    }
                }
                val now = SystemClock.uptimeMillis()
                if (now - lastEmit > 120) {
                    lastEmit = now
                    onProgress(ScanProgress(files, bytes, dir.absolutePath, vol.label))
                }
            }
        }
        onProgress(ScanProgress(files, bytes, "", ""))
        out
    }
}
