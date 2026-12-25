package com.optnow.app.data

import com.optnow.app.util.countOf
import com.optnow.app.util.formatSize
import org.junit.Assert.assertEquals
import org.junit.Test

class FileCategoryTest {

    @Test
    fun categoryComesFromExtension() {
        assertEquals(FileCategory.DOCUMENT, FileCategory.fromName("Report.PDF"))
        assertEquals(FileCategory.IMAGE, FileCategory.fromName("a.b.jpg"))
        assertEquals(FileCategory.VIDEO, FileCategory.fromName("clip.mp4"))
        assertEquals(FileCategory.MUSIC, FileCategory.fromName("song.mp3"))
        assertEquals(FileCategory.ARCHIVE, FileCategory.fromName("app.apk"))
        assertEquals(FileCategory.OTHER, FileCategory.fromName("noextension"))
    }

    @Test
    fun textIsEnglishFormatted() {
        assertEquals("512 B", formatSize(512))
        assertEquals("1.5 KB", formatSize(1536))
        assertEquals("150 MB", formatSize(150L * 1024 * 1024))
        assertEquals("1 file", countOf(1, "file"))
        assertEquals("1,234 files", countOf(1234, "file"))
    }
}
