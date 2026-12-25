package com.optnow.app.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Finds junk files.
 *
 * Android 11+: the system locks other apps' Android/data & Android/obb folders
 * (even with "All files access"), so other apps' cache is cleared through
 * StorageManager.ACTION_CLEAR_APP_CACHE (see CleanerScreen).
 */
class JunkScanner(private val context: Context) {

    private companion object {
        const val RECENT_WINDOW_MS = 24L * 60 * 60 * 1000
    }

    private val protectedDirNames = setOf(
        "android", "dcim", "download", "downloads", "pictures", "music", "movies",
        "documents", "alarms", "notifications", "podcasts", "ringtones", "recordings",
        "audiobooks", "screenshots", "camera"
    )
    private val thumbnailDirNames = setOf(".thumbnails", ".thumbcache", ".thumbs", ".thumb")
    private val trashDirNames = setOf("lost.dir", ".trash", ".recycle", ".recyclebin", "\$recycle.bin")
    private val tempExt = setOf("tmp", "temp", "log", "dmp", "chk", "part", "crdownload", "partial", "thumbdata")

    suspend fun scan(
        volumes: List<StorageVolumeInfo>,
        onProgress: (String) -> Unit,
    ): List<JunkGroup> = withContext(Dispatchers.IO) {
        val items = ArrayList<JunkItem>()
        val installed = installedPackages()
        // Temporary files changed in the last 24 hours may still be in use, so skip them.
        val recentCutoff = System.currentTimeMillis() - RECENT_WINDOW_MS
        var lastEmit = 0L

        // OptNow's own cache
        (listOf(context.cacheDir) + context.externalCacheDirs.filterNotNull()).forEach { dir ->
            val size = FileOps.dirSize(dir)
            if (size > 0) {
                items += JunkItem(dir.absolutePath, size, JunkType.APP_CACHE, true, "OptNow", contentsOnly = true)
            }
        }

        for (vol in volumes) {
            val androidDir = File(vol.root, "Android").absolutePath
            val stack = ArrayDeque<File>()
            stack.addLast(vol.root)

            while (stack.isNotEmpty()) {
                ensureActive()
                val dir = stack.removeLast()
                val children = try { dir.listFiles() } catch (e: SecurityException) { null } ?: continue

                val now = SystemClock.uptimeMillis()
                if (now - lastEmit > 150) {
                    lastEmit = now
                    onProgress(dir.absolutePath)
                }

                if (children.isEmpty()) {
                    if (dir != vol.root &&
                        dir.name.lowercase() !in protectedDirNames &&
                        !dir.absolutePath.startsWith("$androidDir/")
                    ) {
                        items += JunkItem(dir.absolutePath, 0, JunkType.EMPTY_FOLDERS, true)
                    }
                    continue
                }

                for (f in children) {
                    val lname = f.name.lowercase()
                    if (f.isDirectory) {
                        if (FileOps.isSymlink(f)) continue
                        val parentIsAndroid = dir.absolutePath == androidDir
                        when {
                            parentIsAndroid && (lname == "data" || lname == "obb") ->
                                scanAppDirs(f, isData = lname == "data", installed, items)

                            lname in thumbnailDirNames -> {
                                val s = FileOps.dirSize(f)
                                if (s > 0) items += JunkItem(f.absolutePath, s, JunkType.THUMBNAILS, true, contentsOnly = true)
                            }

                            lname in trashDirNames || lname.startsWith(".trash-") -> {
                                val s = FileOps.dirSize(f)
                                if (s > 0) items += JunkItem(f.absolutePath, s, JunkType.TRASH, true, contentsOnly = true)
                            }

                            else -> stack.addLast(f)
                        }
                    } else {
                        val ext = lname.substringAfterLast('.', "")
                        when {
                            lname.startsWith(".trashed-") ->
                                items += JunkItem(f.absolutePath, f.length(), JunkType.TRASH, false, "Gallery recycle bin")

                            ext in tempExt && f.lastModified() < recentCutoff ->
                                items += JunkItem(f.absolutePath, f.length(), JunkType.TEMP_LOGS, false)

                            ext == "apk" -> checkApk(f, installed)?.let { items += it }
                        }
                    }
                }
            }
        }

        items.groupBy { it.type }
            .map { (type, list) -> JunkGroup(type, list.sortedByDescending { it.size }) }
            .sortedBy { it.type.ordinal }
    }

    private fun scanAppDirs(
        root: File,
        isData: Boolean,
        installed: Map<String, Long>,
        out: MutableList<JunkItem>,
    ) {
        // Android 11+: listFiles() returns null/empty because of system restrictions.
        val pkgDirs = root.listFiles() ?: return
        val pm = context.packageManager
        for (pkgDir in pkgDirs) {
            if (!pkgDir.isDirectory) continue
            val pkg = pkgDir.name
            if (pkg.startsWith(".") || !pkg.contains('.') || pkg == context.packageName) continue

            // Safeguard: only flag leftovers if the app list was read properly.
            if (installed.size > 10 && pkg !in installed) {
                val s = FileOps.dirSize(pkgDir)
                out += JunkItem(pkgDir.absolutePath, s, JunkType.RESIDUAL, true, pkg)
            } else if (isData) {
                val cache = File(pkgDir, "cache")
                if (cache.isDirectory) {
                    val s = FileOps.dirSize(cache)
                    if (s > 0) {
                        val label = runCatching {
                            pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                        }.getOrDefault(pkg)
                        out += JunkItem(cache.absolutePath, s, JunkType.APP_CACHE, true, label, contentsOnly = true)
                    }
                }
            }
        }
    }

    private fun checkApk(f: File, installed: Map<String, Long>): JunkItem? {
        val info = runCatching {
            context.packageManager.getPackageArchiveInfo(f.absolutePath, 0)
        }.getOrNull() ?: return null
        val installedVersion = installed[info.packageName] ?: return null
        val apkVersion = PackageInfoCompat.getLongVersionCode(info)
        return if (installedVersion >= apkVersion) {
            JunkItem(f.absolutePath, f.length(), JunkType.OBSOLETE_APK, false, "Already installed (${info.packageName})")
        } else null
    }

    private fun installedPackages(): Map<String, Long> {
        val pm = context.packageManager
        val list = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getInstalledPackages(0)
        }
        return list.associate { it.packageName to PackageInfoCompat.getLongVersionCode(it) }
    }

    /** Cleans the selected items. */
    suspend fun clean(items: List<JunkItem>): CleanResult = withContext(Dispatchers.IO) {
        JunkCleaner.clean(items)
    }
}
