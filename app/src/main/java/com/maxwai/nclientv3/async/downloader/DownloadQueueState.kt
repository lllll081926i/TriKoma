package com.maxwai.nclientv3.async.downloader

import android.net.Uri
import android.os.SystemClock
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong

@Immutable
data class DownloadTaskUi(
    val id: Int,
    val title: String,
    val thumbnail: Uri?,
    val percentage: Int,
    val status: GalleryDownloaderV2.Status,
    val key: String = "dl:$id:$title"
)

/**
 * Single immutable reactive StateFlow bridge for active downloads.
 * Replaces legacy mutable-field polling & `clear() + addAll()` list rebuilds in DownloadsScreen.
 */
object DownloadQueueState {
    private val lastProgressEmitMs = AtomicLong(0L)

    private val _tasks = MutableStateFlow<List<DownloadTaskUi>>(emptyList())
    val tasks: StateFlow<List<DownloadTaskUi>> = _tasks.asStateFlow()

    private val _completionVersion = MutableStateFlow(0)
    val completionVersion: StateFlow<Int> = _completionVersion.asStateFlow()

    @JvmStatic
    fun publishSnapshot(downloaders: List<GalleryDownloaderV2>, force: Boolean) {
        if (!force) {
            val now = SystemClock.uptimeMillis()
            val prev = lastProgressEmitMs.get()
            if (now - prev < 120L) return
            if (!lastProgressEmitMs.compareAndSet(prev, now)) return
        } else {
            lastProgressEmitMs.set(SystemClock.uptimeMillis())
        }
        val snapshot = downloaders.map { d ->
            DownloadTaskUi(
                id = d.id,
                title = d.pathTitle,
                thumbnail = d.thumbnail,
                percentage = d.percentage,
                status = d.status
            )
        }
        _tasks.value = snapshot
    }

    @JvmStatic
    fun notifyLibraryChanged() {
        _completionVersion.update { it + 1 }
    }
}
