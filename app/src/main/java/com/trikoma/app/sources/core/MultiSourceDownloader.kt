package com.trikoma.app.sources.core

import android.app.Notification
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.trikoma.app.R
import com.trikoma.app.settings.Global
import com.trikoma.app.sources.eh.EhApiClient
import com.trikoma.app.sources.eh.EhNetwork
import com.trikoma.app.sources.eh.EhParsers
import com.trikoma.app.sources.eh.EhQuota509Exception
import com.trikoma.app.sources.eh.EhRateLimit429Exception
import com.trikoma.app.sources.jm.JmApiClient
import com.trikoma.app.sources.jm.JmCrypto
import com.trikoma.app.sources.jm.JmNetwork
import kotlinx.coroutines.CancellationException
import androidx.work.Constraints
import androidx.work.NetworkType
import com.trikoma.app.files.DownloadFiles
import java.io.IOException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

/** 前台下载可能因系统配额停止。每次重启均从持久记录和已完成页恢复。 */
class MultiSourceDownloadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val sourceKey = inputData.getString(KEY_SOURCE_ID) ?: return Result.failure()
        val galleryId = inputData.getString(KEY_GALLERY_ID) ?: return Result.failure()
        val token = inputData.getString(KEY_TOKEN).orEmpty()
        val chapterId = inputData.getString(KEY_CHAPTER_ID).orEmpty()

        val taskKey = GalleryKey(SourceId.fromKey(sourceKey), galleryId, token, chapterId)
        val notificationId = 31000 + (taskKey.compositeId.hashCode() and 0x3FFF)

        val generation = inputData.getString(KEY_GENERATION).orEmpty()
        val ctx = applicationContext
        return withContext(Dispatchers.IO) {
            MultiSourceDownloader.withTaskLock(taskKey) {
                val task = MultiSourceStore.findDownload(taskKey)
                if (task == null || !task.canRun(generation)) return@withTaskLock Result.failure()
                try {
                    check(DownloadFiles.available(ctx))
                    setForeground(buildForegroundInfo(notificationId, 0, 0))
                    var lastNotifyMs = 0L
                    MultiSourceDownloader.executeTask(ctx, task) { done, total ->
                        val now = android.os.SystemClock.elapsedRealtime()
                        if (done >= total || now - lastNotifyMs >= 450L) {
                            lastNotifyMs = now
                            setForeground(buildForegroundInfo(notificationId, done, total))
                        }
                    }
                    Result.success()
                } catch (e: CancellationException) {
                    MultiSourceDownloader.finishAttempt(task, UnifiedDownloadStatus.QUEUED)
                    throw e
                } catch (_: EhQuota509Exception) {
                    MultiSourceDownloader.pauseAllEhTasks(ctx, UnifiedDownloadStatus.PAUSED_QUOTA_509, taskKey)
                    Result.failure()
                } catch (_: EhRateLimit429Exception) {
                    MultiSourceDownloader.pauseAllEhTasks(ctx, UnifiedDownloadStatus.PAUSED, taskKey)
                    Result.failure()
                } catch (e: Exception) {
                    val retry = e is IOException && runAttemptCount < 3
                    val status = if (retry) UnifiedDownloadStatus.QUEUED else UnifiedDownloadStatus.FAILED
                    if (MultiSourceDownloader.finishAttempt(task, status) && retry) Result.retry() else Result.failure()
                }
            }
        }
    }

    private fun buildForegroundInfo(notificationId: Int, done: Int, total: Int): ForegroundInfo {
        val contentText = if (total > 0) "$done / $total" else applicationContext.getString(R.string.dl_status_downloading)
        // 隐私保护：通知栏与锁屏不暴露具体漫画标题，统一使用中性文案 + VISIBILITY_SECRET
        val safeTitle = applicationContext.getString(R.string.download_notification_title)
        val notification: Notification = NotificationCompat.Builder(applicationContext, Global.CHANNEL_ID1)
            .setSmallIcon(R.drawable.ic_file)
            .setContentTitle(safeTitle)
            .setContentText(contentText)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setProgress(total.coerceAtLeast(1), done.coerceIn(0, total.coerceAtLeast(1)), total <= 0)
            .build()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(notificationId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(notificationId, notification)
        }
    }

    companion object {
        const val KEY_SOURCE_ID = "source_id"
        const val KEY_GALLERY_ID = "gallery_id"
        const val KEY_TOKEN = "token"
        const val KEY_CHAPTER_ID = "chapter_id"
        const val KEY_GENERATION = "generation"

        fun uniqueWorkName(key: GalleryKey): String = "ms_dl_${key.compositeId}"
    }
}

internal fun UnifiedDownloadRecord.canRun(requestGeneration: String) =
    generation == requestGeneration &&
        (status == UnifiedDownloadStatus.QUEUED || status == UnifiedDownloadStatus.DOWNLOADING)

object MultiSourceDownloader {
    private val detailCache = ConcurrentHashMap<String, UnifiedGalleryDetail>()
    private val globalDownloadSemaphore = Semaphore(3)
    private val taskLocks = Array(64) { Mutex() }

    internal suspend fun <T> withTaskLock(key: GalleryKey, block: suspend () -> T): T =
        taskLocks[key.compositeId.hashCode() and 63].withLock { block() }

    internal fun finishAttempt(task: UnifiedDownloadRecord, status: Int): Boolean {
        val record = MultiSourceStore.findDownload(task.key) ?: return false
        if (!record.canRun(task.generation)) return false
        return MultiSourceStore.updateDownloadProgress(task.key, record.downloadedCount,
            record.pageCount, status, task.generation)
    }

    private fun checkActive(task: UnifiedDownloadRecord) {
        check(MultiSourceStore.findDownload(task.key)?.canRun(task.generation) == true)
    }

    private suspend fun <T> okhttp3.Call.readResponse(block: (okhttp3.Response) -> T): T = coroutineScope {
        val job = async(Dispatchers.IO) { this@readResponse.execute().use(block) }
        try {
            job.await()
        } finally {
            this@readResponse.cancel()
        }
    }

    fun resolveChapterDir(context: Context, key: GalleryKey): File {
        val base = Global.DOWNLOADFOLDER ?: File(context.getExternalFilesDir(null), "Download")
        val sourceDir = File(base, key.sourceId.dbKey)
        val galleryDir = File(sourceDir, key.galleryId)
        return if (key.chapterId.isNotBlank()) File(galleryDir, key.chapterId) else galleryDir
    }

    fun listDownloadedPages(dirPath: String): List<File> {
        val dir = File(dirPath)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return dir.listFiles()
            ?.filter { f ->
                f.isFile && f.length() > 0 && !f.name.startsWith("cover") && !f.name.endsWith(".tmp") &&
                    (f.name.endsWith(".jpg", true) || f.name.endsWith(".jpeg", true) ||
                        f.name.endsWith(".png", true) || f.name.endsWith(".webp", true) ||
                        f.name.endsWith(".gif", true))
            }
            ?.sortedBy { it.name }
            .orEmpty()
    }

    fun enqueueDownload(context: Context, detail: UnifiedGalleryDetail, chapter: UnifiedChapter? = null): Boolean =
        enqueueDownloads(context, detail, listOf(chapter)) == 1

    @Synchronized
    fun enqueueDownloads(context: Context, detail: UnifiedGalleryDetail, chapters: List<UnifiedChapter?>): Int {
        val app = context.applicationContext
        if (chapters.isEmpty() || !DownloadFiles.available(app)) return 0
        val existing = MultiSourceStore.getDownloadsForGallery(detail.key.sourceId, detail.key.galleryId)
            .associateBy { it.key.chapterId }
        val records = chapters.mapNotNull { selected ->
            val jm = detail.key.sourceId == SourceId.JMCOMIC
            val chapter = if (jm) selected?.takeUnless { it.isPageJumpChapter }
                ?: detail.chapters.firstOrNull { !it.isPageJumpChapter } else null
            val key = detail.key.copy(chapterId = if (jm) chapter?.chapterId ?: detail.key.galleryId else "")
            val previous = existing[key.chapterId]
            if (previous != null && previous.canRun(previous.generation)) return@mapNotNull null
            UnifiedDownloadRecord(
                key = key,
                chapterTitle = chapter?.title.orEmpty(),
                title = detail.title,
                coverUrl = detail.coverUrl,
                dirPath = resolveChapterDir(app, key).absolutePath,
                pageCount = if (jm) previous?.pageCount ?: 0 else detail.pageCount,
                downloadedCount = previous?.downloadedCount ?: 0,
                status = UnifiedDownloadStatus.QUEUED,
                updatedAt = System.currentTimeMillis(),
                generation = java.util.UUID.randomUUID().toString()
            )
        }.distinctBy { it.key.compositeId }
        if (records.isEmpty() || !MultiSourceStore.queueDownloads(records)) return 0
        return records.count { task ->
            if (task.key.sourceId == SourceId.EHENTAI) detailCache[task.generation] = detail
            enqueueWork(app, task)
        }
    }

    @JvmStatic
    @Synchronized
    fun reconcileWork(context: Context) {
        val manager = WorkManager.getInstance(context)
        val pending = MultiSourceStore.getDownloads().filter { it.key.sourceId != SourceId.NHENTAI && it.canRun(it.generation) }
        for (task in pending) {
            val name = MultiSourceDownloadWorker.uniqueWorkName(task.key)
            runCatching {
                if (manager.getWorkInfosForUniqueWork(name).get().none { !it.state.isFinished }) {
                    enqueueWork(context.applicationContext, task)
                }
            }
        }
    }

    @Synchronized
    fun resumeDownload(context: Context, record: UnifiedDownloadRecord): Boolean {
        val current = MultiSourceStore.findDownload(record.key) ?: return false
        if (current.status == UnifiedDownloadStatus.COMPLETED || current.canRun(current.generation)) return false
        if (!DownloadFiles.available(context)) return false
        val target = resolveChapterDir(context, current.key).absolutePath
        val task = current.copy(status = UnifiedDownloadStatus.QUEUED, generation = java.util.UUID.randomUUID().toString(),
            dirPath = target, downloadedCount = if (target == current.dirPath) current.downloadedCount else 0)
        return MultiSourceStore.queueDownloads(listOf(task)) && enqueueWork(context.applicationContext, task)
    }

    private fun enqueueWork(appCtx: Context, task: UnifiedDownloadRecord): Boolean {
        val key = task.key
        return try {
            val data = Data.Builder()
                .putString(MultiSourceDownloadWorker.KEY_SOURCE_ID, key.sourceId.dbKey)
                .putString(MultiSourceDownloadWorker.KEY_GALLERY_ID, key.galleryId)
                .putString(MultiSourceDownloadWorker.KEY_TOKEN, key.token)
                .putString(MultiSourceDownloadWorker.KEY_CHAPTER_ID, key.chapterId)
                .putString(MultiSourceDownloadWorker.KEY_GENERATION, task.generation)
                .build()
            val req = OneTimeWorkRequestBuilder<MultiSourceDownloadWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setInputData(data)
                .addTag("trikoma_ms_download")
                .addTag("source_${key.sourceId.dbKey}")
                .build()
            WorkManager.getInstance(appCtx).enqueueUniqueWork(
                MultiSourceDownloadWorker.uniqueWorkName(key), ExistingWorkPolicy.REPLACE, req
            ).result.get()
            true
        } catch (_: Exception) {
            detailCache.remove(task.generation)
            finishAttempt(task, UnifiedDownloadStatus.FAILED)
            false
        }
    }

    @Synchronized
    fun pauseDownload(context: Context, key: GalleryKey, status: Int = UnifiedDownloadStatus.PAUSED, cancel: Boolean = true) {
        val task = MultiSourceStore.findDownload(key) ?: return
        if (!finishAttempt(task, status)) return
        detailCache.remove(task.generation)
        if (cancel) runCatching {
            WorkManager.getInstance(context.applicationContext)
                .cancelUniqueWork(MultiSourceDownloadWorker.uniqueWorkName(key)).result.get()
        }
    }

    suspend fun deleteDownload(context: Context, record: UnifiedDownloadRecord) {
        synchronized(this) {
            pauseDownload(context, record.key)
            MultiSourceStore.deleteDownload(record.key)
        }
        withTaskLock(record.key) {
            synchronized(this) {
                if (MultiSourceStore.findDownload(record.key) == null) {
                    DownloadFiles.removeOwned(context, record.key.compositeId, File(record.dirPath))
                }
            }
        }
    }

    internal fun pauseAllEhTasks(context: Context, status: Int, current: GalleryKey) {
        MultiSourceStore.getDownloads(SourceId.EHENTAI).forEach {
            pauseDownload(context, it.key, status, it.key.compositeId != current.compositeId)
        }
    }

    internal suspend fun executeTask(
        context: Context,
        task: UnifiedDownloadRecord,
        onProgress: suspend (Int, Int) -> Unit
    ) {
        val key = task.key
        val dir = File(task.dirPath)
        check(dir.absoluteFile == resolveChapterDir(context, key).absoluteFile)
        checkActive(task)
        check(dir.isDirectory || dir.mkdirs())
        check(dir.isDirectory && dir.canWrite() && dir.canonicalFile == dir.absoluteFile)
        try {
            downloadCoverIfNeeded(context, task, task.coverUrl, File(dir, "cover.jpg"))
            when (key.sourceId) {
                SourceId.JMCOMIC -> runJmDownload(context, task, dir, onProgress)
                SourceId.EHENTAI -> {
                    val detail = detailCache[task.generation]
                        ?: EhApiClient.fetchGalleryDetail(context, key.galleryId, key.token).getOrThrow()
                    runEhDownload(context, detail, task, dir, onProgress)
                }
                SourceId.NHENTAI -> error("下载来源不匹配")
            }
        } finally {
            detailCache.remove(task.generation)
        }
    }

    private suspend fun downloadCoverIfNeeded(context: Context, task: UnifiedDownloadRecord, url: String, target: File) {
        val sourceId = task.key.sourceId
        if (url.isBlank() || target.exists()) return
        runCatching {
            val client = if (sourceId == SourceId.EHENTAI) EhNetwork.getImageClient(context) else JmNetwork.getImageClient(context)
            client.newCall(Request.Builder().url(url).get().build()).readResponse { resp ->
                if (!resp.isSuccessful) return@readResponse
                val tmp = File.createTempFile("cover-", ".tmp", target.parentFile)
                try {
                    FileOutputStream(tmp).use { out ->
                        resp.body.byteStream().copyTo(out)
                    }
                    checkActive(task)
                    if (tmp.length() > 0 && !target.exists() && tmp.renameTo(target)) DownloadFiles.track(context, task.key.compositeId, target)
                } finally {
                    if (tmp.exists()) tmp.delete()
                }
            }
        }.onFailure { if (it is CancellationException) throw it }
    }

    private class MonotonicProgressReporter(
        private val context: Context,
        private val task: UnifiedDownloadRecord,
        private val total: Int,
        private val onProgress: suspend (Int, Int) -> Unit
    ) {
        private val lock = Mutex()
        private val completed = mutableMapOf<Int, File>()
        private var lastDbWriteMs = 0L

        suspend fun onPageCompleted(file: File, created: Boolean) {
            currentCoroutineContext().ensureActive()
            checkActive(task)
            if (created) DownloadFiles.track(context, task.key.compositeId, file)
            DownloadFiles.export(context, task.key.compositeId, file)
            lock.withLock {
                val idx = file.nameWithoutExtension.toInt() - 1
                completed[idx] = file
                val now = android.os.SystemClock.elapsedRealtime()
                if (completed.size % 5 == 0 || now - lastDbWriteMs >= 500L) {
                    check(MultiSourceStore.updateDownloadProgress(task.key, completed.size, total,
                        UnifiedDownloadStatus.DOWNLOADING, task.generation))
                    lastDbWriteMs = now
                }
                onProgress(completed.size, total)
            }
        }

        suspend fun finish() {
            currentCoroutineContext().ensureActive()
            if (!OfflinePages.covers(total, completed.keys) || completed.values.any { !it.isFile || it.length() == 0L }) {
                throw IOException("下载页不完整")
            }
            check(MultiSourceStore.updateDownloadProgress(task.key, total, total, UnifiedDownloadStatus.COMPLETED,
                task.generation))
        }
    }

    private suspend fun runJmDownload(
        context: Context,
        task: UnifiedDownloadRecord,
        dir: File,
        onProgress: suspend (Int, Int) -> Unit
    ) {
        val key = task.key
        val chapterId = key.chapterId.ifBlank { key.galleryId }
        val pages = JmApiClient.fetchChapterPages(context, chapterId).getOrThrow()
        val total = pages.size
        if (total <= 0) throw IOException("缺少预期页数")
        val reporter = MonotonicProgressReporter(context, task, total, onProgress)
        check(MultiSourceStore.updateDownloadProgress(key, 0, total, UnifiedDownloadStatus.DOWNLOADING, task.generation))
        onProgress(0, total)

        val semaphore = Semaphore(3)
        val chapterInt = chapterId.toIntOrNull() ?: 0
        val client = JmNetwork.getImageClient(context)

        coroutineScope {
            pages.map { page ->
                async {
                    globalDownloadSemaphore.withPermit {
                        semaphore.withPermit {
                        val isGif = page.pageName.substringBefore('?').endsWith(".gif", true)
                        val ext = if (isGif) "gif" else "webp"
                        val outFile = File(dir, String.format(java.util.Locale.ROOT, "%04d.%s", page.pageIndex + 1, ext))
                        if (outFile.exists() && outFile.length() > 0) {
                            reporter.onPageCompleted(outFile, false)
                            return@withPermit
                        }
                        var ok = false
                        repeat(3) {
                            if (ok) return@repeat
                            currentCoroutineContext().ensureActive()
                            checkActive(task)
                            ok = runCatching {
                                client.newCall(Request.Builder().url(page.url).get().build()).readResponse { resp ->
                                    if (!resp.isSuccessful) return@readResponse false
                                    if (!JmCrypto.shouldDescramble(chapterInt, page.scrambleId, page.pageName, page.speed)) {
                                        val tmp = File.createTempFile("jm-", ".tmp", dir)
                                        return@readResponse try {
                                            FileOutputStream(tmp).use { out -> resp.body.byteStream().copyTo(out) }
                                            checkActive(task)
                                            tmp.length() > 0 && !outFile.exists() && tmp.renameTo(outFile)
                                        } finally {
                                            if (tmp.exists()) tmp.delete()
                                        }
                                    }
                                    val bytes = resp.body.bytes()
                                    if (bytes.isEmpty()) return@readResponse false
                                    checkActive(task)
                                    if (outFile.exists()) return@readResponse false
                                    JmCrypto.descrambleAndSaveOffline(
                                        rawBytes = bytes,
                                        chapterId = chapterInt,
                                        pageName = page.pageName,
                                        scrambleId = page.scrambleId,
                                        speed = page.speed,
                                        targetFile = outFile
                                    )
                                }
                            }.onFailure { if (it is CancellationException) throw it }.getOrDefault(false)
                        }
                        if (ok) {
                            reporter.onPageCompleted(outFile, true)
                        }
                        }
                    }
                }
            }.awaitAll()
        }

        reporter.finish()
    }

    internal fun detectImageExtension(header: ByteArray, readLen: Int, contentType: String?, url: String): String {
        if (readLen >= 4) {
            // PNG: 89 50 4E 47
            if (header[0] == 0x89.toByte() && header[1] == 0x50.toByte() &&
                header[2] == 0x4E.toByte() && header[3] == 0x47.toByte()
            ) return "png"
            // GIF: 47 49 46 38
            if (header[0] == 0x47.toByte() && header[1] == 0x49.toByte() &&
                header[2] == 0x46.toByte() && header[3] == 0x38.toByte()
            ) return "gif"
            // WEBP: RIFF....WEBP
            if (readLen >= 12 &&
                header[0] == 0x52.toByte() && header[1] == 0x49.toByte() &&
                header[2] == 0x46.toByte() && header[3] == 0x46.toByte() &&
                header[8] == 0x57.toByte() && header[9] == 0x45.toByte() &&
                header[10] == 0x42.toByte() && header[11] == 0x50.toByte()
            ) return "webp"
            // JPEG: FF D8 FF
            if (header[0] == 0xFF.toByte() && header[1] == 0xD8.toByte() && header[2] == 0xFF.toByte()) {
                return "jpg"
            }
        }
        val ct = contentType?.lowercase().orEmpty()
        when {
            ct.contains("image/gif") -> return "gif"
            ct.contains("image/png") -> return "png"
            ct.contains("image/webp") -> return "webp"
            ct.contains("image/jpeg") || ct.contains("image/jpg") -> return "jpg"
        }
        val cleanUrl = url.substringBefore('?').lowercase()
        return when {
            cleanUrl.endsWith(".gif") -> "gif"
            cleanUrl.endsWith(".png") -> "png"
            cleanUrl.endsWith(".webp") -> "webp"
            else -> "jpg"
        }
    }

    private fun findExistingEhPageFile(dir: File, pageOneBased: Int): File? {
        val stem = String.format(java.util.Locale.ROOT, "%04d", pageOneBased)
        for (ext in arrayOf("jpg", "png", "webp", "gif", "jpeg")) {
            val f = File(dir, "$stem.$ext")
            if (f.exists() && f.length() > 0L) return f
        }
        return null
    }

    private suspend fun runEhDownload(
        context: Context,
        detail: UnifiedGalleryDetail,
        task: UnifiedDownloadRecord,
        dir: File,
        onProgress: suspend (Int, Int) -> Unit
    ) {
        val key = task.key
        val total = maxOf(task.pageCount, detail.pageCount)
        val thumbs = EhApiClient.ensureAllThumbnails(context, detail.copy(pageCount = total))
        if (!OfflinePages.covers(total, thumbs.map { it.pageIndex }.toSet())) throw IOException("缩略图分页不完整")
        val reporter = MonotonicProgressReporter(context, task, total, onProgress)
        check(MultiSourceStore.updateDownloadProgress(key, 0, total, UnifiedDownloadStatus.DOWNLOADING, task.generation))
        onProgress(0, total)

        // 先顺序解析第 1 页获取 showKey，之后并发 2 路流式拉取（走专用高速图床客户端）
        val semaphore = Semaphore(2)
        val imageClient = EhNetwork.getImageClient(context)

        suspend fun downloadOneEhPage(thumb: UnifiedThumbItem) {
            val pageOneBased = thumb.pageIndex + 1
            currentCoroutineContext().ensureActive()
            checkActive(task)
            findExistingEhPageFile(dir, pageOneBased)?.let {
                reporter.onPageCompleted(it, false)
                return
            }
            var lastNl = ""
            var saved = false
            for (attempt in 0 until 3) {
                val resolved = EhApiClient.resolvePageImage(
                    context = context,
                    gid = detail.key.galleryId,
                    token = detail.key.token,
                    pageOneBased = pageOneBased,
                    pageHref = thumb.pageHref,
                    imgKey = "",
                    isEx = detail.ehIsEx,
                    reloadNl = lastNl
                )
                if (EhParsers.is509Url(resolved.imageUrl)) {
                    throw EhQuota509Exception()
                }
                val streamSaved = runCatching {
                    imageClient.newCall(Request.Builder().url(resolved.imageUrl).get().build()).readResponse { resp ->
                        if (resp.code == 429) throw EhRateLimit429Exception()
                        if (!resp.isSuccessful) return@readResponse false
                        val tmp = File.createTempFile("eh-", ".tmp", dir)
                        try {
                            val header = ByteArray(16)
                            var headerLen = 0
                            resp.body.byteStream().use { input ->
                                FileOutputStream(tmp).use { out ->
                                    val buf = ByteArray(16 * 1024)
                                    while (true) {
                                        val n = input.read(buf)
                                        if (n <= 0) break
                                        if (headerLen < header.size) {
                                            val copyLen = minOf(n, header.size - headerLen)
                                            System.arraycopy(buf, 0, header, headerLen, copyLen)
                                            headerLen += copyLen
                                        }
                                        out.write(buf, 0, n)
                                    }
                                }
                            }
                            if (tmp.length() <= 0L) return@readResponse false
                            val ext = detectImageExtension(header, headerLen, resp.header("Content-Type"), resolved.imageUrl)
                            val outFile = File(dir, String.format(java.util.Locale.ROOT, "%04d.%s", pageOneBased, ext))
                            checkActive(task)
                            !outFile.exists() && tmp.renameTo(outFile)
                        } finally {
                            if (tmp.exists()) tmp.delete()
                        }
                    }
                }.onFailure { err ->
                    if (err is CancellationException || err is EhRateLimit429Exception || err is EhQuota509Exception) throw err
                }.getOrDefault(false)

                if (streamSaved) {
                    saved = true
                    break
                }
                lastNl = resolved.reloadNl
                EhApiClient.invalidateResolvedPage(detail.key.galleryId, pageOneBased)
            }
            if (saved) {
                reporter.onPageCompleted(checkNotNull(findExistingEhPageFile(dir, pageOneBased)), true)
            }
        }

        // Page 0 primes showKey
        downloadOneEhPage(thumbs.first())
        if (thumbs.size > 1) {
            coroutineScope {
                thumbs.drop(1).map { thumb ->
                    async {
                        globalDownloadSemaphore.withPermit {
                            semaphore.withPermit {
                                downloadOneEhPage(thumb)
                            }
                        }
                    }
                }.awaitAll()
            }
        }

        reporter.finish()
    }
}
