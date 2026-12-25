package com.optnow.app.data

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.file.Files

class JunkCleanerTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val locked = mutableListOf<File>()

    @After
    fun unlock() = locked.forEach { it.setWritable(true) }

    private fun emptyFolder(f: File) = JunkItem(f.absolutePath, 0, JunkType.EMPTY_FOLDERS, true)

    /** Read-only folder: files inside it can't be deleted. */
    private fun lockedDir(parent: File, name: String, bytes: Int): File {
        val dir = File(parent, name).apply { mkdirs() }
        File(dir, "stuck.bin").writeBytes(ByteArray(bytes))
        assertTrue(dir.setWritable(false))
        locked += dir
        return dir
    }

    @Test
    fun emptyFolderIsDeleted() {
        val dir = tmp.newFolder("empty")
        val result = JunkCleaner.clean(listOf(emptyFolder(dir)))
        assertFalse(dir.exists())
        assertEquals(1, result.deletedCount)
        assertTrue(result.failedItems.isEmpty())
    }

    @Test
    fun folderFilledAfterScanIsKept() {
        val dir = tmp.newFolder("empty")
        val item = emptyFolder(dir)
        val photo = File(dir, "photo.jpg").apply { writeText("important") }

        val result = JunkCleaner.clean(listOf(item))

        assertTrue("the new file must survive", photo.exists())
        assertEquals("important", photo.readText())
        assertEquals(0, result.deletedCount)
        assertEquals(0L, result.freedBytes)
        assertTrue("not a failure: the folder is no longer junk", result.failedItems.isEmpty())
    }

    @Test
    fun pathReplacedByFileIsKept() {
        val f = File(tmp.root, "empty").apply { writeText("important") }
        JunkCleaner.clean(listOf(emptyFolder(f)))
        assertTrue(f.exists())
    }

    @Test
    fun failedItemIsReportedWithRemainingSize() {
        val cache = tmp.newFolder("cache")
        File(cache, "ok.bin").writeBytes(ByteArray(100))
        lockedDir(cache, "locked", 40)
        val item = JunkItem(cache.absolutePath, 140, JunkType.APP_CACHE, true, contentsOnly = true)

        val result = JunkCleaner.clean(listOf(item))

        assertEquals(100L, result.freedBytes)
        assertEquals(0, result.deletedCount)
        assertEquals(listOf(item.copy(size = 40)), result.failedItems)
    }

    @Test
    fun remainingGroupsKeepFailedAndUnselectedItems() {
        val gone = JunkItem("/a.tmp", 10, JunkType.TEMP_LOGS, false)
        val failed = JunkItem("/b.tmp", 20, JunkType.TEMP_LOGS, false)
        val unselected = JunkItem("/c.apk", 30, JunkType.OBSOLETE_APK, false)
        val groups = listOf(
            JunkGroup(JunkType.TEMP_LOGS, listOf(failed, gone)),
            JunkGroup(JunkType.OBSOLETE_APK, listOf(unselected)),
        )

        val left = JunkCleaner.remainingGroups(
            groups, listOf(gone, failed), CleanResult(10, 1, listOf(failed.copy(size = 5)))
        )

        assertEquals(
            listOf(
                JunkGroup(JunkType.TEMP_LOGS, listOf(failed.copy(size = 5))),
                JunkGroup(JunkType.OBSOLETE_APK, listOf(unselected)),
            ),
            left
        )
    }

    @Test
    fun fullyCleanedGroupDisappears() {
        val item = JunkItem("/a.tmp", 10, JunkType.TEMP_LOGS, false)
        val left = JunkCleaner.remainingGroups(
            listOf(JunkGroup(JunkType.TEMP_LOGS, listOf(item))), listOf(item), CleanResult(10, 1)
        )
        assertTrue(left.isEmpty())
    }

    @Test
    fun symlinkTargetIsNeverTouched() {
        val target = tmp.newFolder("original")
        val keep = File(target, "keep.txt").apply { writeText("x") }
        val cache = tmp.newFolder("cache")
        Files.createSymbolicLink(File(cache, "link").toPath(), target.toPath())

        JunkCleaner.clean(listOf(JunkItem(cache.absolutePath, 0, JunkType.APP_CACHE, true, contentsOnly = true)))

        assertTrue(keep.exists())
        assertEquals(0, cache.list()!!.size)
    }

    @Test
    fun cleanedFilesLeaveTheFileList() {
        val cache = tmp.newFolder("cache")
        val inCache = File(cache, "a.bin").apply { writeText("x") }
        val other = File(tmp.root, "b.txt").apply { writeText("x") }
        val stuck = File(lockedDir(cache, "locked", 4), "stuck.bin")
        fun item(f: File) = FileItem(f.absolutePath, f.name, f.length(), 0, FileCategory.OTHER, "v")
        val files = listOf(item(inCache), item(other), item(stuck))
        val junk = listOf(JunkItem(cache.absolutePath, 5, JunkType.APP_CACHE, true, contentsOnly = true))

        JunkCleaner.clean(junk)

        assertEquals(listOf(item(other), item(stuck)), JunkCleaner.withoutCleaned(files, junk))
    }
}
