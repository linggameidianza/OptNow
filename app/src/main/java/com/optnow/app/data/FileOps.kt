package com.optnow.app.data

import java.io.File
import java.nio.file.DirectoryNotEmptyException
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.Path
import java.nio.file.attribute.BasicFileAttributes

/** Symlink-safe file helpers (links are never followed, which prevents loops). */
object FileOps {

    fun isSymlink(f: File): Boolean =
        runCatching { Files.isSymbolicLink(f.toPath()) }.getOrDefault(false)

    private fun attrsNoFollow(p: Path): BasicFileAttributes? =
        runCatching {
            Files.readAttributes(p, BasicFileAttributes::class.java, LinkOption.NOFOLLOW_LINKS)
        }.getOrNull()

    /** Total size of a folder (iterative, doesn't follow symlinks). */
    fun dirSize(dir: File): Long {
        if (!dir.isDirectory) return dir.length()
        var total = 0L
        val stack = ArrayDeque<File>()
        stack.addLast(dir)
        while (stack.isNotEmpty()) {
            val d = stack.removeLast()
            val children = try { d.listFiles() } catch (e: SecurityException) { null } ?: continue
            for (c in children) {
                if (c.isDirectory) {
                    if (!isSymlink(c)) stack.addLast(c)
                } else {
                    total += c.length()
                }
            }
        }
        return total
    }

    /**
     * Deletes a file or folder recursively.
     * Attributes are read with NOFOLLOW_LINKS: for a symlink only the link is removed,
     * and its target is never touched.
     * @return pair of (bytes freed, number of entries that couldn't be deleted)
     */
    fun deleteRecursively(f: File): Pair<Long, Int> {
        val path = runCatching { f.toPath() }.getOrNull() ?: return 0L to 1
        val attrs = attrsNoFollow(path) ?: return 0L to 0 // already gone
        var freed = 0L
        var failed = 0

        if (attrs.isDirectory) {
            val children: List<Path> = try {
                Files.newDirectoryStream(path).use { it.toList() }
            } catch (e: Exception) {
                failed++
                emptyList()
            }
            for (child in children) {
                val (fr, fa) = deleteRecursively(child.toFile())
                freed += fr
                failed += fa
            }
        }

        val size = if (attrs.isRegularFile) attrs.size() else 0L
        try {
            Files.delete(path)
            freed += size
        } catch (e: Exception) {
            failed++
        }
        return freed to failed
    }

    /**
     * Deletes a folder only if it is still empty. The file system checks this during the
     * delete itself (rmdir), so a file that has just arrived is never deleted with it.
     * @return true = deleted, false = failed, null = skipped (no longer empty or not a folder)
     */
    fun deleteIfEmpty(dir: File): Boolean? {
        val path = runCatching { dir.toPath() }.getOrNull() ?: return false
        if (attrsNoFollow(path)?.isDirectory != true) return null
        return try {
            Files.delete(path)
            true
        } catch (e: DirectoryNotEmptyException) {
            null
        } catch (e: Exception) {
            false
        }
    }

    /** Deletes a folder's contents and keeps the folder. Refuses if the folder is a symlink. */
    fun deleteContents(dir: File): Pair<Long, Int> {
        val path = runCatching { dir.toPath() }.getOrNull() ?: return 0L to 1
        val attrs = attrsNoFollow(path) ?: return 0L to 0
        if (!attrs.isDirectory) return 0L to 1
        var freed = 0L
        var failed = 0
        val children: List<Path> = try {
            Files.newDirectoryStream(path).use { it.toList() }
        } catch (e: Exception) {
            return 0L to 1
        }
        for (child in children) {
            val (fr, fa) = deleteRecursively(child.toFile())
            freed += fr
            failed += fa
        }
        return freed to failed
    }
}
