package com.trikoma.app.sources.core

import android.content.Context
import com.trikoma.app.files.DownloadFiles
import java.io.File

internal class OfflinePages(files: List<File>, val expected: Int) {
    private val local = files.mapNotNull { file ->
        val page = file.nameWithoutExtension.toIntOrNull()?.takeIf { it in 1..MAX_PAGES }
        page?.let { it - 1 to file }
    }.toMap()

    val available get() = local.isNotEmpty()
    val complete get() = covers(expected, local.keys)

    fun merge(remote: List<UnifiedPageRequest> = emptyList()): List<UnifiedPageRequest> {
        val urls = remote.associateBy { it.pageIndex }
        val count = maxOf(
            expected.coerceIn(0, MAX_PAGES),
            (local.keys.maxOrNull() ?: -1) + 1,
            (urls.keys.maxOrNull() ?: -1) + 1
        )
        return List(count) { idx ->
            local[idx]?.let { UnifiedPageRequest.LocalFile(idx, it.absolutePath) }
                ?: urls[idx] ?: UnifiedPageRequest.Missing(idx)
        }
    }

    companion object {
        private const val MAX_PAGES = 100_000

        fun covers(total: Int, indices: Set<Int>): Boolean =
            total in 1..MAX_PAGES && total == indices.size && indices.all { it in 0 until total }

        fun load(context: Context, key: GalleryKey, explicit: String? = null): OfflinePages {
            val record = MultiSourceStore.findDownload(key)
            val path = explicit?.takeIf { it.isNotBlank() } ?: record?.dirPath
            val files = if (path.isNullOrBlank()) emptyList() else {
                if (path == record?.dirPath && record.status == UnifiedDownloadStatus.COMPLETED) {
                    DownloadFiles.restore(context, key.compositeId, File(path))
                }
                MultiSourceDownloader.listDownloadedPages(path)
            }
            return OfflinePages(files, record?.pageCount ?: 0)
        }
    }
}
