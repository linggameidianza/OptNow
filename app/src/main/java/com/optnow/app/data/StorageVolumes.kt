package com.optnow.app.data

import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import java.io.File

/** Detects internal storage and SD cards (including USB OTG when connected). */
object StorageVolumes {

    fun detect(context: Context): List<StorageVolumeInfo> {
        val roots = LinkedHashMap<String, Pair<File, Boolean>>() // path -> (root, removable)

        // 1) API 30+: StorageManager gives each volume's directory directly.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val sm = context.getSystemService(StorageManager::class.java)
            sm?.storageVolumes?.forEach { v ->
                val dir = v.directory ?: return@forEach
                val state = v.state
                if (state == Environment.MEDIA_MOUNTED || state == Environment.MEDIA_MOUNTED_READ_ONLY) {
                    roots.putIfAbsent(dir.absolutePath, dir to v.isRemovable)
                }
            }
        }

        // 2) Fallback for all versions: getExternalFilesDirs -> strip "/Android/data/..."
        context.getExternalFilesDirs(null).filterNotNull().forEach { f ->
            val path = f.absolutePath
            val idx = path.indexOf("/Android/data/")
            if (idx > 0) {
                val root = File(path.substring(0, idx))
                val removable = try {
                    Environment.isExternalStorageRemovable(f)
                } catch (e: IllegalArgumentException) {
                    root.absolutePath != Environment.getExternalStorageDirectory().absolutePath
                }
                roots.putIfAbsent(root.absolutePath, root to removable)
            }
        }

        // 3) Make sure internal storage is always present.
        val primary = Environment.getExternalStorageDirectory()
        if (roots.isEmpty()) roots[primary.absolutePath] = primary to false

        var sdIndex = 0
        val sdCount = roots.values.count { it.second }
        return roots.values
            .sortedBy { if (it.second) 1 else 0 }
            .mapNotNull { (root, removable) ->
                val (total, free) = try {
                    val st = StatFs(root.absolutePath)
                    st.totalBytes to st.availableBytes
                } catch (e: Exception) {
                    return@mapNotNull null
                }
                val label = if (removable) {
                    sdIndex++
                    if (sdCount > 1) "SD Card $sdIndex" else "SD Card"
                } else "Internal Storage"
                StorageVolumeInfo(
                    id = root.absolutePath,
                    label = label,
                    root = root,
                    isRemovable = removable,
                    totalBytes = total,
                    freeBytes = free,
                )
            }
    }
}
