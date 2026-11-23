package com.kana.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class AppDiagnosticHelperTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun formatBytes_formatsCorrectly() {
        assertEquals("0 KB", AppDiagnosticHelper.formatBytes(0L))
        assertEquals("500 KB", AppDiagnosticHelper.formatBytes(500 * 1024L))
        assertEquals("1.0 MB", AppDiagnosticHelper.formatBytes(1024 * 1024L))
        assertEquals("2.5 MB", AppDiagnosticHelper.formatBytes((2.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun getFolderSize_calculatesRecursiveSizeAccurately() {
        val root = tempFolder.newFolder("cacheTest")
        val file1 = File(root, "file1.txt").apply { writeText("Hello") } // 5 bytes
        val subDir = File(root, "subDir").apply { mkdir() }
        val file2 = File(subDir, "file2.txt").apply { writeText(" World!") } // 7 bytes

        val totalSize = AppDiagnosticHelper.getFolderSize(root)
        assertEquals(12L, totalSize)
    }

    @Test
    fun getFolderSize_emptyOrNonExistent_returnsZero() {
        assertEquals(0L, AppDiagnosticHelper.getFolderSize(null))
        val nonExistent = File(tempFolder.root, "does_not_exist")
        assertEquals(0L, AppDiagnosticHelper.getFolderSize(nonExistent))
    }
}
