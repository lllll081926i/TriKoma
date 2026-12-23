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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * WorkManager 前台保活下载 Worker（`FOREGROUND_SERVICE_TYPE_DATA_SYNC`）：
 * 切后台或锁屏后系统不会杀掉下载任务，通知栏实时展示进度并支持断点续传。
 */
class MultiSourceDownloadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val sourceKey = inputData.getString(KEY_SOURCE_ID) ?: return Result.failure()
        val galleryId = inputData.getString(KEY_GALLERY_ID) ?: return Result.failure()
        val token = inputData.getString(KEY_TOKEN).orEmpty()
        val chapterId = inputData.getString(KEY_CHAPTER_ID).orEmpty()
        val title = inputData.getString(KEY_TITLE).orEmpty().ifBlank { "$sourceKey#$galleryId" }

        val taskKey = GalleryKey(SourceId.fromKey(sourceKey), galleryId, token, chapterId)
        val notificationId = 31000 + (taskKey.compositeId.hashCode() and 0x3FFF)

        runCatching { setForeground(buildForegroundInfo(notificationId, title, 0, 0)) }

        var lastNotifyMs = 0L
        val onProgress: suspend (Int, Int) -> Unit = { done, total ->
            val now = System.currentTimeMillis()
            if (done >= total || now - lastNotifyMs >= 450L) {
                lastNotifyMs = now
                runCatching { setForeground(buildForegroundInfo(notificationId, title, done, total)) }
            }
        }

        return try {
            MultiSourceDownloader.executeTask(
                context = applicationContext,
                taskKey = taskKey,
                onProgress = onProgress
            )
            Result.success()
        } catch (_: CancellationException) {
            val cur = MultiSourceStore.findDownload(taskKey)
            if (cur != null && cur.status != UnifiedDownloadStatus.COMPLETED) {
                MultiSourceStore.updateDownloadProgress(
                    taskKey,
                    cur.downloadedCount,
                    cur.pageCount,
                    UnifiedDownloadStatus.PAUSED
                )
            }
            Result.success()
        } catch (_: EhQuota509Exception) {
            MultiSourceDownloader.pauseAllEhTasks(applicationContext, UnifiedDownloadStatus.PAUSED_QUOTA_509)
            Result.failure()
        } catch (_: EhRateLimit429Exception) {
            MultiSourceDownloader.pauseAllEhTasks(applicationContext, UnifiedDownloadStatus.PAUSED)
            Result.failure()
        } catch (_: Exception) {
            val cur = MultiSourceStore.findDownload(taskKey)
            MultiSourceStore.updateDownloadProgress(
                taskKey,
                cur?.downloadedCount ?: 0,
                cur?.pageCount ?: 0,
                UnifiedDownloadStatus.FAILED
            )
            Result.failure()
        }
    }

    private fun buildForegroundInfo(notificationId: Int, title: String, done: Int, total: Int): ForegroundInfo {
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
        const val KEY_TITLE = "title"

        fun uniqueWorkName(key: GalleryKey): String = "ms_dl_${key.compositeId}"
    }
}

/**
 * TriKoma 统一离线下载引擎（面向 JMComic & E-Hentai/ExHentai）：
 * - 存储规范：<DownloadRoot>/<source_id>/<gallery_id>/[<chapter_id>/]0001.webp|jpg + cover.jpg
 * - WorkManager 前台服务保活（切后台/锁屏不断线 + 通知栏实时进度）；
 * - 零堆拷贝流式写盘 + 高并发专用图片客户端；
 * - JMComic：后台下载时一次性原尺寸解扰为 WebP，后续离线阅读零 CPU 消耗；
 * - E-Hentai：两步 showKey 协调 + 受控并发（2）+ 403 nl 重试 + 509/429 全局自动暂停；
 * - 断点续传：重跑自动跳过已存在且非空页文件。
 */
object MultiSourceDownloader {
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val detailCache = ConcurrentHashMap<String, UnifiedGalleryDetail>()
    // 全局下载并发令牌桶（默认 3 路），防止多个后台下载任务同时打满带宽与解扰 CPU 拖慢前台阅读
    private val globalDownloadSemaphore = Semaphore(3)

    @Volatile
    private var appContextRef: Context? = null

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

    fun enqueueDownload(
        context: Context,
        detail: UnifiedGalleryDetail,
        chapter: UnifiedChapter? = null
    ) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        // EH 等整本源及评论解析出的虚拟页码章节一律归一化为空 chapterId，保证下载目录、完成状态与离线查找一致
        val realChapter = chapter?.takeUnless { it.isPageJumpChapter }
        val chapterId = if (detail.key.sourceId == SourceId.JMCOMIC) {
            realChapter?.chapterId
                ?: detail.chapters.firstOrNull { !it.isPageJumpChapter }?.chapterId
                ?: detail.key.galleryId
        } else {
            ""
        }
        val chapterTitle = if (detail.key.sourceId == SourceId.JMCOMIC) {
            realChapter?.title.orEmpty()
        } else {
            ""
        }
        val taskKey = detail.key.copy(chapterId = chapterId)
        val dir = resolveChapterDir(appCtx, taskKey)

        detailCache[taskKey.compositeId] = detail
        val existing = MultiSourceStore.findDownload(taskKey)
        val initialRecord = UnifiedDownloadRecord(
            key = taskKey,
            chapterTitle = chapterTitle,
            title = detail.title,
            coverUrl = detail.coverUrl,
            dirPath = dir.absolutePath,
            pageCount = detail.pageCount.coerceAtLeast(existing?.pageCount ?: 0),
            downloadedCount = existing?.downloadedCount ?: 0,
            status = UnifiedDownloadStatus.QUEUED,
            updatedAt = System.currentTimeMillis()
        )
        MultiSourceStore.upsertDownload(initialRecord)
        enqueueWork(appCtx, taskKey, detail.title)
    }

    fun resumeDownload(context: Context, record: UnifiedDownloadRecord) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        MultiSourceStore.updateDownloadProgress(
            record.key,
            record.downloadedCount,
            record.pageCount,
            UnifiedDownloadStatus.QUEUED
        )
        enqueueWork(appCtx, record.key, record.title)
    }

    private fun enqueueWork(appCtx: Context, key: GalleryKey, title: String) {
        val data = Data.Builder()
            .putString(MultiSourceDownloadWorker.KEY_SOURCE_ID, key.sourceId.dbKey)
            .putString(MultiSourceDownloadWorker.KEY_GALLERY_ID, key.galleryId)
            .putString(MultiSourceDownloadWorker.KEY_TOKEN, key.token)
            .putString(MultiSourceDownloadWorker.KEY_CHAPTER_ID, key.chapterId)
            .putString(MultiSourceDownloadWorker.KEY_TITLE, title)
            .build()

        val req = OneTimeWorkRequestBuilder<MultiSourceDownloadWorker>()
            .setInputData(data)
            .addTag("trikoma_ms_download")
            .addTag("source_${key.sourceId.dbKey}")
            .build()

        WorkManager.getInstance(appCtx).enqueueUniqueWork(
            MultiSourceDownloadWorker.uniqueWorkName(key),
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            req
        )
    }

    fun pauseDownload(key: GalleryKey) {
        appContextRef?.let { ctx ->
            WorkManager.getInstance(ctx).cancelUniqueWork(MultiSourceDownloadWorker.uniqueWorkName(key))
        }
        val cur = MultiSourceStore.findDownload(key)
        if (cur != null && cur.status != UnifiedDownloadStatus.COMPLETED) {
            MultiSourceStore.updateDownloadProgress(key, cur.downloadedCount, cur.pageCount, UnifiedDownloadStatus.PAUSED)
        }
    }

    fun deleteDownload(record: UnifiedDownloadRecord) {
        appContextRef?.let { ctx ->
            WorkManager.getInstance(ctx).cancelUniqueWork(MultiSourceDownloadWorker.uniqueWorkName(record.key))
        }
        detailCache.remove(record.key.compositeId)
        MultiSourceStore.deleteDownload(record.key)
        ioScope.launch {
            runCatching { File(record.dirPath).deleteRecursively() }
        }
    }

    internal fun pauseAllEhTasks(context: Context, status: Int) {
        val wm = WorkManager.getInstance(context.applicationContext)
        val ehTasks = MultiSourceStore.getDownloads(SourceId.EHENTAI)
        ehTasks.forEach { rec ->
            if (rec.status == UnifiedDownloadStatus.DOWNLOADING || rec.status == UnifiedDownloadStatus.QUEUED) {
                wm.cancelUniqueWork(MultiSourceDownloadWorker.uniqueWorkName(rec.key))
                MultiSourceStore.updateDownloadProgress(rec.key, rec.downloadedCount, rec.pageCount, status)
            }
        }
    }

    internal suspend fun executeTask(
        context: Context,
        taskKey: GalleryKey,
        onProgress: suspend (Int, Int) -> Unit
    ) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        val record = MultiSourceStore.findDownload(taskKey)
        val dir = record?.dirPath?.takeIf { it.isNotBlank() }?.let { File(it) } ?: resolveChapterDir(appCtx, taskKey)
        dir.mkdirs()

        val coverUrl = detailCache[taskKey.compositeId]?.coverUrl ?: record?.coverUrl.orEmpty()
        downloadCoverIfNeeded(appCtx, taskKey.sourceId, coverUrl, File(dir, "cover.jpg"))

        try {
            when (taskKey.sourceId) {
                SourceId.JMCOMIC -> runJmDownload(appCtx, taskKey, dir, onProgress)
                SourceId.EHENTAI -> {
                    val detail = detailCache[taskKey.compositeId]
                        ?: EhApiClient.fetchGalleryDetail(appCtx, taskKey.galleryId, taskKey.token).getOrThrow()
                    runEhDownload(appCtx, detail, taskKey, dir, onProgress)
                }
                SourceId.NHENTAI -> Unit
            }
        } finally {
            detailCache.remove(taskKey.compositeId)
        }
    }

    private fun downloadCoverIfNeeded(context: Context, sourceId: SourceId, url: String, target: File) {
        if (url.isBlank() || (target.exists() && target.length() > 0)) return
        runCatching {
            val client = if (sourceId == SourceId.EHENTAI) EhNetwork.getImageClient(context) else JmNetwork.getImageClient(context)
            client.newCall(Request.Builder().url(url).get().build()).execute().use { resp ->
                if (!resp.isSuccessful) return@use
                val tmp = File(target.parentFile, "${target.name}.tmp")
                try {
                    FileOutputStream(tmp).use { out ->
                        resp.body.byteStream().copyTo(out)
                    }
                    if (tmp.length() > 0) tmp.renameTo(target)
                } finally {
                    if (tmp.exists()) tmp.delete()
                }
            }
        }
    }

    /**
     * 线程安全的单调递增节流进度发布器：
     * 防止并发下载时后完成的较小计数覆盖较大进度导致进度倒退，并将 SQLite 写入节流至每 500ms 或每 5 页一次。
     */
    private class MonotonicProgressReporter(
        private val key: GalleryKey,
        private val total: Int,
        private val onProgress: suspend (Int, Int) -> Unit
    ) {
        private val lock = Any()
        private var done = 0
        private var lastDbDone = 0
        private var lastDbWriteMs = 0L

        suspend fun onPageCompleted() {
            var shouldPersist = false
            val current: Int
            synchronized(lock) {
                done++
                current = done
                val now = System.currentTimeMillis()
                if (current >= total || (current - lastDbDone) >= 5 || (now - lastDbWriteMs) >= 500L) {
                    lastDbDone = current
                    lastDbWriteMs = now
                    shouldPersist = true
                }
            }
            if (shouldPersist) {
                MultiSourceStore.updateDownloadProgress(key, current, total, UnifiedDownloadStatus.DOWNLOADING)
            }
            onProgress(current, total)
        }

        fun currentDone(): Int = synchronized(lock) { done }
    }

    private suspend fun runJmDownload(
        context: Context,
        key: GalleryKey,
        dir: File,
        onProgress: suspend (Int, Int) -> Unit
    ) {
        val chapterId = key.chapterId.ifBlank { key.galleryId }
        val pages = JmApiClient.fetchChapterPages(context, chapterId).getOrThrow()
        val total = pages.size
        if (total == 0) {
            MultiSourceStore.updateDownloadProgress(key, 0, 0, UnifiedDownloadStatus.FAILED)
            return
        }
        val reporter = MonotonicProgressReporter(key, total, onProgress)
        MultiSourceStore.updateDownloadProgress(key, 0, total, UnifiedDownloadStatus.DOWNLOADING)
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
                            reporter.onPageCompleted()
                            return@withPermit
                        }
                        var ok = false
                        repeat(3) {
                            if (ok) return@repeat
                            ok = runCatching {
                                client.newCall(Request.Builder().url(page.url).get().build()).execute().use { resp ->
                                    if (!resp.isSuccessful) return@use false
                                    if (!JmCrypto.shouldDescramble(chapterInt, page.scrambleId, page.pageName, page.speed)) {
                                        val tmp = File(dir, "${outFile.name}.tmp")
                                        return@use try {
                                            FileOutputStream(tmp).use { out -> resp.body.byteStream().copyTo(out) }
                                            tmp.length() > 0 && tmp.renameTo(outFile)
                                        } finally {
                                            if (tmp.exists()) tmp.delete()
                                        }
                                    }
                                    val bytes = resp.body.bytes()
                                    if (bytes.isEmpty()) return@use false
                                    JmCrypto.descrambleAndSaveOffline(
                                        rawBytes = bytes,
                                        chapterId = chapterInt,
                                        pageName = page.pageName,
                                        scrambleId = page.scrambleId,
                                        speed = page.speed,
                                        targetFile = outFile
                                    )
                                }
                            }.getOrDefault(false)
                        }
                        if (ok) {
                            reporter.onPageCompleted()
                        }
                        }
                    }
                }
            }.awaitAll()
        }

        val finalCount = reporter.currentDone()
        val finalStatus = if (finalCount >= total) UnifiedDownloadStatus.COMPLETED else UnifiedDownloadStatus.FAILED
        MultiSourceStore.updateDownloadProgress(key, finalCount, total, finalStatus)
        onProgress(finalCount, total)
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
        key: GalleryKey,
        dir: File,
        onProgress: suspend (Int, Int) -> Unit
    ) {
        val thumbs = EhApiClient.ensureAllThumbnails(context, detail)
        val total = thumbs.size
        if (total == 0) {
            MultiSourceStore.updateDownloadProgress(key, 0, 0, UnifiedDownloadStatus.FAILED)
            return
        }
        val reporter = MonotonicProgressReporter(key, total, onProgress)
        MultiSourceStore.updateDownloadProgress(key, 0, total, UnifiedDownloadStatus.DOWNLOADING)
        onProgress(0, total)

        // 先顺序解析第 1 页获取 showKey，之后并发 2 路流式拉取（走专用高速图床客户端）
        val semaphore = Semaphore(2)
        val imageClient = EhNetwork.getImageClient(context)

        suspend fun downloadOneEhPage(thumb: UnifiedThumbItem) {
            val pageOneBased = thumb.pageIndex + 1
            if (findExistingEhPageFile(dir, pageOneBased) != null) {
                reporter.onPageCompleted()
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
                    imageClient.newCall(Request.Builder().url(resolved.imageUrl).get().build()).execute().use { resp ->
                        if (resp.code == 429) throw EhRateLimit429Exception()
                        if (!resp.isSuccessful) return@use false
                        val tmp = File(dir, String.format(java.util.Locale.ROOT, "%04d.tmp", pageOneBased))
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
                            if (tmp.length() <= 0L) return@use false
                            val ext = detectImageExtension(header, headerLen, resp.header("Content-Type"), resolved.imageUrl)
                            val outFile = File(dir, String.format(java.util.Locale.ROOT, "%04d.%s", pageOneBased, ext))
                            if (outFile.exists()) outFile.delete()
                            tmp.renameTo(outFile)
                        } finally {
                            if (tmp.exists()) tmp.delete()
                        }
                    }
                }.onFailure { err ->
                    if (err is EhRateLimit429Exception || err is EhQuota509Exception) throw err
                }.getOrDefault(false)

                if (streamSaved) {
                    saved = true
                    break
                }
                lastNl = resolved.reloadNl
                EhApiClient.invalidateResolvedPage(detail.key.galleryId, pageOneBased)
            }
            if (saved) {
                reporter.onPageCompleted()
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

        val finalCount = reporter.currentDone()
        val finalStatus = if (finalCount >= total) UnifiedDownloadStatus.COMPLETED else UnifiedDownloadStatus.FAILED
        MultiSourceStore.updateDownloadProgress(key, finalCount, total, finalStatus)
        onProgress(finalCount, total)
    }
}
