package com.trikoma.app.sources

import com.trikoma.app.files.DownloadFiles
import com.trikoma.app.files.GalleryFolder
import com.trikoma.app.sources.core.GalleryKey
import com.trikoma.app.sources.core.MultiSourceDownloader
import com.trikoma.app.sources.core.OfflinePages
import com.trikoma.app.sources.core.SourceId
import com.trikoma.app.sources.core.UnifiedDownloadRecord
import com.trikoma.app.sources.core.UnifiedDownloadStatus
import com.trikoma.app.sources.core.UnifiedPageRequest
import com.trikoma.app.sources.core.canRun
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DownloadRegressionTest {
    @get:Rule val temp = TemporaryFolder()

    @Test
    fun mixedFolderOnlyIncludesTrackedFilesInsideRoot() {
        val root = temp.newFolder("library")
        val dir = File(root, "book").apply { mkdir() }
        val page = File(dir, "0001.png").apply { writeText("page") }
        val notes = File(dir, "notes.txt").apply { writeText("notes") }
        val other = temp.newFolder("other", "book")
        File(other, page.name).writeText("other")
        assertTrue(GalleryFolder(dir).id <= 0)
        assertTrue(DownloadFiles.filesToRemove(root, dir) { false }.isEmpty())
        assertEquals(listOf(page), DownloadFiles.filesToRemove(root, dir) { it == page })
        assertTrue(DownloadFiles.filesToRemove(root, other) { true }.isEmpty())
        assertTrue(DownloadFiles.filesToRemove(root, root) { true }.isEmpty())
        assertEquals("notes", notes.readText())
    }

    @Test
    fun sparseDownloadKeepsOriginalIndices() {
        val dir = temp.newFolder("partial")
        for (name in listOf("0001.jpg", "0003.jpg", "cover.jpg", "0002.jpg.tmp", "notes.jpg")) {
            File(dir, name).writeText(name)
        }
        val local = OfflinePages(MultiSourceDownloader.listDownloadedPages(dir.path), 4)
        assertFalse(local.complete)
        val pages = local.merge()
        assertEquals(4, pages.size)
        assertEquals(UnifiedPageRequest.Missing(1), pages[1])
        assertEquals(File(dir, "0003.jpg").path, (pages[2] as UnifiedPageRequest.LocalFile).filePath)
        assertEquals(UnifiedPageRequest.Missing(3), pages[3])
        val remote = List(4) { UnifiedPageRequest.DirectUrl(it, SourceId.EHENTAI, "https://example.org/$it") }
        assertEquals(listOf(pages[0], remote[1], pages[2], remote[3]), local.merge(remote))
        assertEquals(UnifiedPageRequest.Missing(3), local.merge(remote.take(2)).last())
    }

    @Test
    fun selectedRangeUsesOrderedKeysAndResumesAtOriginalPage() {
        val dir = temp.newFolder("range")
        for (n in 20 downTo 11) File(dir, "0$n.jpg").writeText(n.toString())
        val gallery = GalleryFolder(dir)
        assertEquals(10, gallery.pageCount)
        for (i in 0 until gallery.pageCount) {
            assertEquals(i + 11, gallery.originalPageAt(i))
            assertEquals(i, gallery.positionOfPage(i + 11))
            assertEquals((i + 11).toString(), gallery.getPageAt(i).readText())
        }
    }

    @Test
    fun completionRequiresTheExactKnownPageSet() {
        assertFalse(OfflinePages.covers(60, (0 until 20).toSet()))
        assertFalse(OfflinePages.covers(60, (1..60).toSet()))
        assertFalse(OfflinePages.covers(0, emptySet()))
        assertTrue(OfflinePages.covers(60, (0 until 60).toSet()))
    }

    @Test
    fun pausedAndSupersededWorkersCannotRun() {
        val task = UnifiedDownloadRecord(GalleryKey(SourceId.EHENTAI, "12"), "", "title", "",
            "/dir", 4, 2, UnifiedDownloadStatus.QUEUED, 0L, "new")
        assertTrue(task.canRun("new"))
        assertTrue(task.copy(status = UnifiedDownloadStatus.DOWNLOADING).canRun("new"))
        assertFalse(task.canRun("old"))
        for (status in listOf(UnifiedDownloadStatus.COMPLETED, UnifiedDownloadStatus.PAUSED,
            UnifiedDownloadStatus.FAILED, UnifiedDownloadStatus.PAUSED_QUOTA_509)) {
            assertFalse(task.copy(status = status).canRun("new"))
        }
    }
}
