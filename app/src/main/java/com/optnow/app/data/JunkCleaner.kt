package com.optnow.app.data

import java.io.File

/** Deletes the selected junk items. Free of Android dependencies so it can be tested on the JVM. */
object JunkCleaner {

    fun clean(items: List<JunkItem>): CleanResult {
        var freed = 0L
        var deleted = 0
        val failed = mutableListOf<JunkItem>()
        // Delete the deepest paths first.
        for (item in items.sortedByDescending { it.path.length }) {
            val f = File(item.path)
            if (!f.exists()) continue
            if (item.type == JunkType.EMPTY_FOLDERS) {
                when (FileOps.deleteIfEmpty(f)) {
                    true -> deleted++
                    false -> failed += item
                    null -> Unit // filled since the scan, so no longer junk
                }
                continue
            }
            val (fr, fa) = if (item.contentsOnly) FileOps.deleteContents(f) else FileOps.deleteRecursively(f)
            freed += fr
            if (fa == 0) deleted++ else failed += item.copy(size = FileOps.dirSize(f))
        }
        return CleanResult(freed, deleted, failed)
    }

    /** The junk list after cleaning. Items that couldn't be deleted stay visible. */
    fun remainingGroups(groups: List<JunkGroup>, cleaned: List<JunkItem>, result: CleanResult): List<JunkGroup> {
        val paths = cleaned.mapTo(HashSet()) { it.path }
        val failed = result.failedItems.associateBy { it.path }
        return groups
            .map { g -> JunkGroup(g.type, g.items.mapNotNull { if (it.path in paths) failed[it.path] else it }) }
            .filter { it.items.isNotEmpty() }
    }

    /** Drops scanned files that were deleted as part of [cleaned] (directly or inside a cleaned folder). */
    fun withoutCleaned(files: List<FileItem>, cleaned: List<JunkItem>): List<FileItem> {
        val paths = cleaned.mapTo(HashSet()) { it.path }
        return files.filterNot { f ->
            generateSequence(f.path) { p -> p.substringBeforeLast('/', "").ifEmpty { null } }.any { it in paths } &&
                !File(f.path).exists()
        }
    }
}
