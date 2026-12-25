package com.optnow.app.data

import java.io.File

/** File category, based on the extension. */
enum class FileCategory(val label: String, val color: Long) {
    DOCUMENT("Documents", 0xFF4F7CFF),
    IMAGE("Images", 0xFFFF9F43),
    VIDEO("Videos", 0xFFFF5C7A),
    MUSIC("Music", 0xFFA66CFF),
    ARCHIVE("APKs & Archives", 0xFF1FBF9F),
    OTHER("Other (System)", 0xFF8A94A6);

    companion object {
        private val documentExt = setOf(
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "odt", "ods", "odp",
            "txt", "rtf", "csv", "md", "epub", "mobi", "html", "htm", "xml", "json",
            "pages", "numbers", "key", "tex", "wps", "hwp"
        )
        private val imageExt = setOf(
            "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "svg", "tif",
            "tiff", "raw", "dng", "cr2", "nef", "arw", "ico", "avif", "psd"
        )
        private val videoExt = setOf(
            "mp4", "mkv", "avi", "mov", "wmv", "flv", "webm", "3gp", "3g2", "m4v",
            "mpg", "mpeg", "ts", "m2ts", "vob", "rmvb", "ogv"
        )
        private val musicExt = setOf(
            "mp3", "wav", "flac", "aac", "m4a", "ogg", "oga", "opus", "wma", "amr",
            "mid", "midi", "aiff", "ape", "alac", "m3u"
        )
        private val archiveExt = setOf(
            "apk", "apks", "xapk", "aab", "zip", "rar", "7z", "tar", "gz", "tgz",
            "bz2", "xz", "iso", "obb", "img"
        )

        fun fromName(name: String): FileCategory {
            val ext = name.substringAfterLast('.', "").lowercase()
            if (ext.isEmpty()) return OTHER
            return when (ext) {
                in documentExt -> DOCUMENT
                in imageExt -> IMAGE
                in videoExt -> VIDEO
                in musicExt -> MUSIC
                in archiveExt -> ARCHIVE
                else -> OTHER
            }
        }
    }
}

data class StorageVolumeInfo(
    val id: String,
    val label: String,
    val root: File,
    val isRemovable: Boolean,
    val totalBytes: Long,
    val freeBytes: Long,
) {
    val usedBytes: Long get() = (totalBytes - freeBytes).coerceAtLeast(0)
    val usedFraction: Float get() = if (totalBytes > 0) usedBytes.toFloat() / totalBytes else 0f
}

data class FileItem(
    val path: String,
    val name: String,
    val size: Long,
    val lastModified: Long,
    val category: FileCategory,
    val volumeId: String,
) {
    val parentPath: String get() = path.substringBeforeLast('/', "")
}

data class ScanProgress(
    val filesScanned: Int,
    val bytesScanned: Long,
    val currentPath: String,
    val volumeLabel: String,
)

data class CategoryStat(val count: Int, val size: Long)

enum class SortMode(val label: String) {
    SIZE_DESC("Largest"),
    SIZE_ASC("Smallest"),
    NAME("Name (A–Z)"),
    NEWEST("Newest"),
    OLDEST("Oldest"),
}

data class FileFilter(
    val category: FileCategory? = null,
    val volumeId: String? = null,
    val sort: SortMode = SortMode.SIZE_DESC,
    val query: String = "",
)

/** Types of junk that can be cleaned. */
enum class JunkType(
    val label: String,
    val description: String,
    val selectedByDefault: Boolean,
) {
    APP_CACHE(
        "App cache",
        "Cache files in Android/data/<app>/cache and OptNow's own cache. Safe to delete; apps recreate them when needed.",
        true
    ),
    THUMBNAILS(
        "Thumbnail cache",
        "Preview images (.thumbnails) made by gallery apps. Safe to delete; they are recreated automatically.",
        true
    ),
    TEMP_LOGS(
        "Temporary files & logs",
        ".tmp, .log and .dmp files, unfinished downloads (.part, .crdownload) and similar. Files changed in the last 24 hours are skipped so active downloads aren't deleted.",
        true
    ),
    RESIDUAL(
        "Leftovers from removed apps",
        "Android/data or Android/obb folders of apps that are no longer installed. Review first: you may need this data if you reinstall the app.",
        false
    ),
    EMPTY_FOLDERS(
        "Empty folders",
        "Folders with nothing in them. Standard system folders (DCIM, Download, etc.) are left alone.",
        true
    ),
    OBSOLETE_APK(
        "Old APKs",
        "APK installers for apps you already have in the same or a newer version.",
        false
    ),
    TRASH(
        "Trash & LOST.DIR",
        "Recycle bin contents (.trashed-, .Trash) and recovered file fragments in LOST.DIR. Review before deleting.",
        false
    ),
}

data class JunkItem(
    val path: String,
    val size: Long,
    val type: JunkType,
    val isDirectory: Boolean,
    val note: String? = null,
    /** true = delete only the folder's contents and keep the folder (e.g. cache folders). */
    val contentsOnly: Boolean = false,
) {
    val name: String get() = path.substringAfterLast('/')
}

data class JunkGroup(val type: JunkType, val items: List<JunkItem>) {
    val totalSize: Long = items.sumOf { it.size }
}

data class AppCacheEntry(val packageName: String, val label: String, val cacheBytes: Long)

data class AppCacheInfo(
    val hasUsageAccess: Boolean,
    val totalCache: Long = 0,
    val appCount: Int = 0,
    val topApps: List<AppCacheEntry> = emptyList(),
)

data class CleanResult(
    val freedBytes: Long,
    val deletedCount: Int,
    /** Items that couldn't be fully deleted, with the size still left on disk. */
    val failedItems: List<JunkItem> = emptyList(),
)
