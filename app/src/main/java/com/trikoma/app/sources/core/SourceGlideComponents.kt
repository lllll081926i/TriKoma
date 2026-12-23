package com.trikoma.app.sources.core

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.util.LruCache
import com.bumptech.glide.Priority
import com.bumptech.glide.Registry
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.Options
import com.bumptech.glide.load.data.DataFetcher
import com.bumptech.glide.load.model.ModelLoader
import com.bumptech.glide.load.model.ModelLoaderFactory
import com.bumptech.glide.load.model.MultiModelLoaderFactory
import com.bumptech.glide.signature.ObjectKey
import com.bumptech.glide.util.ContentLengthInputStream
import com.trikoma.app.sources.eh.EhApiClient
import com.trikoma.app.sources.eh.EhNetwork
import com.trikoma.app.sources.eh.EhParsers
import com.trikoma.app.sources.eh.EhQuota509Exception
import com.trikoma.app.sources.jm.JmCrypto
import com.trikoma.app.sources.jm.JmNetwork
import kotlinx.coroutines.runBlocking
import okhttp3.Call
import okhttp3.Request
import okhttp3.ResponseBody
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.PriorityQueue
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.locks.Condition
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/**
 * JM 解码/解扰优先级流水线：
 * 1. 将“网络下载并发”与“CPU 解码/解扰并发”彻底解耦：CPU 解扰槽位限制为 2（低端机 1），并严格按 Glide Priority 优先调度可见页；
 * 2. 自建已解扰磁盘缓存（`cacheDir/jm_descrambled/`）+ 分段单飞锁，杜绝同页重复下载/重复解扰；
 * 3. 前台显示直出已解扰 Bitmap 免去同步 JPEG 软编码与二次解码，压缩落盘拆到后台单线程低优先级异步执行。
 */
object JmDecodePipeline {
    private const val CACHE_DIR_NAME = "jm_descrambled"
    private const val MAX_PENDING_DISK_SAVES = 3
    private val keyLocks = Array(64) { Any() }
    private val saveSlots = java.util.concurrent.Semaphore(MAX_PENDING_DISK_SAVES)
    private val queuedDiskKeys = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val diskWriter = Executors.newSingleThreadExecutor { r ->
        Thread(r, "jm-descramble-disk").apply { priority = Thread.MIN_PRIORITY + 1 }
    }

    @Volatile
    private var maxCpuPermits: Int = 0
    private val schedulerLock = ReentrantLock()
    private val waitSeq = AtomicLong(0L)
    private var activePermits = 0

    private class Waiter(
        val rank: Int, // 越小优先级越高：IMMEDIATE=0, HIGH=1, NORMAL=2, LOW=3
        val seq: Long,
        val cond: Condition,
        var granted: Boolean = false
    ) : Comparable<Waiter> {
        override fun compareTo(other: Waiter): Int {
            val c = rank.compareTo(other.rank)
            return if (c != 0) c else seq.compareTo(other.seq)
        }
    }

    private val waitQueue = PriorityQueue<Waiter>()

    private fun priorityRank(priority: Priority): Int = when (priority) {
        Priority.IMMEDIATE -> 0
        Priority.HIGH -> 1
        Priority.NORMAL -> 2
        Priority.LOW -> 3
    }

    private fun permitsLimit(context: Context): Int {
        val cached = maxCpuPermits
        if (cached > 0) return cached
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val isLowRam = am != null && am.isLowRamDevice()
        val limit = if (isLowRam) 1 else 2
        maxCpuPermits = limit
        return limit
    }

    fun <T> withCpuPermit(
        context: Context,
        priority: Priority,
        cancelled: AtomicBoolean,
        block: () -> T
    ): T {
        val limit = permitsLimit(context)
        schedulerLock.withLock {
            if (activePermits < limit && waitQueue.isEmpty()) {
                activePermits++
            } else {
                val waiter = Waiter(
                    rank = priorityRank(priority),
                    seq = waitSeq.incrementAndGet(),
                    cond = schedulerLock.newCondition()
                )
                waitQueue.add(waiter)
                try {
                    while (!waiter.granted) {
                        if (cancelled.get()) {
                            waitQueue.remove(waiter)
                            throw IOException("JM decode cancelled")
                        }
                        waiter.cond.awaitNanos(120_000_000L)
                    }
                } catch (e: InterruptedException) {
                    waitQueue.remove(waiter)
                    if (waiter.granted) releasePermitLocked()
                    Thread.currentThread().interrupt()
                    throw IOException("JM decode interrupted", e)
                }
            }
        }
        try {
            if (cancelled.get()) throw IOException("JM decode cancelled")
            return block()
        } finally {
            schedulerLock.withLock {
                releasePermitLocked()
            }
        }
    }

    private fun releasePermitLocked() {
        val next = waitQueue.poll()
        if (next != null) {
            next.granted = true
            next.cond.signal()
        } else {
            activePermits = (activePermits - 1).coerceAtLeast(0)
        }
    }

    fun lockForKey(cacheKey: String): Any = keyLocks[(cacheKey.hashCode() and 0x7fffffff) % keyLocks.size]

    fun cacheFileFor(context: Context, cacheKey: String): File {
        val dir = File(context.applicationContext.cacheDir, CACHE_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "${JmCrypto.md5Hex(cacheKey)}.img")
    }

    fun writeBitmapSync(targetFile: File, bitmap: Bitmap) {
        val parent = targetFile.parentFile ?: return
        if (!parent.exists()) parent.mkdirs()
        val tmp = File(parent, "${targetFile.name}.${System.nanoTime()}.tmp")
        try {
            val fmt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                Bitmap.CompressFormat.JPEG
            }
            FileOutputStream(tmp).use { out ->
                bitmap.compress(fmt, 88, out)
            }
            if (tmp.length() > 0L) {
                tmp.renameTo(targetFile)
            }
        } catch (_: Throwable) {
        } finally {
            if (tmp.exists()) tmp.delete()
        }
    }

    fun enqueueAsyncDiskSave(targetFile: File, sourceBitmap: Bitmap) {
        if (targetFile.exists() && targetFile.length() > 0L) return
        val key = targetFile.name
        if (!queuedDiskKeys.add(key)) return
        if (!saveSlots.tryAcquire()) {
            queuedDiskKeys.remove(key)
            return
        }
        // 位图由加载器创建，Glide 的 UnitBitmapDecoder 不回收它。后台只读压缩，避免再复制整页。
        try {
            diskWriter.execute {
                try {
                    if (targetFile.length() == 0L) writeBitmapSync(targetFile, sourceBitmap)
                } finally {
                    queuedDiskKeys.remove(key)
                    saveSlots.release()
                }
            }
        } catch (_: java.util.concurrent.RejectedExecutionException) {
            queuedDiskKeys.remove(key)
            saveSlots.release()
        }
    }

    @JvmStatic
    fun clearDiskCache(context: Context) {
        runCatching {
            val dir = File(context.applicationContext.cacheDir, CACHE_DIR_NAME)
            if (dir.exists()) dir.deleteRecursively()
        }
    }
}

/**
 * 注册 TriKoma 多源自定义 Glide 5 管线：
 * 1. JM 切片页：优先直出已解扰 Bitmap（免同步 JPEG 软编码与二次解码 + 后台异步落盘），保留 InputStream 通道兼容 GIF/预载/分块子采样；
 * 2. EH 延迟页：showKey / showpage / MPV 两步解图 + 403 自动带 nl 重试 + 509 拦截；
 * 3. EH 雪碧缩略图：整张雪碧图内存 LRU 复用 + 零重复下载裁剪；
 * 4. EH/JM 封面直连：各自走独立限速/鉴权 OkHttpClient 与稳定缓存键。
 */
object SourceGlideRegistrar {
    @JvmStatic
    fun register(context: Context, registry: Registry) {
        val appCtx = context.applicationContext
        registry.prepend(
            JmStripImage::class.java,
            Bitmap::class.java,
            JmScrambledBitmapLoaderFactory(appCtx)
        )
        registry.prepend(
            UnifiedPageRequest.JmScrambled::class.java,
            InputStream::class.java,
            JmScrambledLoaderFactory(appCtx)
        )
        registry.prepend(
            UnifiedPageRequest.EhLazy::class.java,
            InputStream::class.java,
            EhLazyPageLoaderFactory(appCtx)
        )
        registry.prepend(
            EhSpriteThumbModel::class.java,
            Bitmap::class.java,
            EhSpriteThumbLoaderFactory(appCtx)
        )
        registry.prepend(
            EhDirectImageModel::class.java,
            InputStream::class.java,
            EhDirectImageLoaderFactory(appCtx)
        )
        registry.prepend(
            JmDirectImageModel::class.java,
            InputStream::class.java,
            JmDirectImageLoaderFactory(appCtx)
        )
    }
}

// 将条漫显示与 downloadOnly、Telephoto 文件请求分开，避免两个加载器按注册顺序抢占。
internal data class JmStripImage(val page: UnifiedPageRequest.JmScrambled)

internal fun stripImageModel(model: Any): Any {
    if (model !is UnifiedPageRequest.JmScrambled) return model
    val chapter = model.chapterId.toIntOrNull() ?: return model
    return if (JmCrypto.shouldDescramble(chapter, model.scrambleId, model.pageName, model.speed)) {
        JmStripImage(model)
    } else model
}

// 条漫按屏宽保留文字清晰度，超长页额外限制单张纹理的高度。
internal fun stripSampleSize(width: Int, height: Int, targetWidth: Int, targetHeight: Int): Int {
    if (targetWidth <= 0 || targetHeight <= 0 || width <= 0 || height <= 0) return 1
    var sample = Integer.highestOneBit((width / targetWidth).coerceAtLeast(1))
    val heightLimit = (targetHeight.toLong() * 2).coerceIn(4096L, 8192L)
    while (height / sample > heightLimit) sample *= 2
    return sample
}

private class JmScrambledBitmapLoaderFactory(private val appContext: Context) :
    ModelLoaderFactory<JmStripImage, Bitmap> {
    override fun build(multiFactory: MultiModelLoaderFactory) = JmScrambledBitmapModelLoader(appContext)
    override fun teardown() = Unit
}

private class JmScrambledBitmapModelLoader(private val appContext: Context) :
    ModelLoader<JmStripImage, Bitmap> {
    override fun buildLoadData(model: JmStripImage, width: Int, height: Int, options: Options) =
        ModelLoader.LoadData(ObjectKey(model.page.cacheKey), JmScrambledBitmapFetcher(appContext, model.page, width, height))

    override fun handles(model: JmStripImage): Boolean = model.page.url.isNotBlank()
}

/**
 * 直出已解扰 Bitmap 通道：
 * 1. 命中 `jm_descrambled/` 磁盘文件 -> 直接解码返回，零网络零解扰；
 * 2. 未命中 -> 网络下载 + 优先级受控 CPU 解扰（最多 2 路，IMMEDIATE 优先）-> 直接交付 Bitmap 立即上屏，
 *    同步消除 JPEG 软编码与二次解码开销，由后台低优先级单线程异步落盘。
 */
private class JmScrambledBitmapFetcher(
    private val appContext: Context,
    private val model: UnifiedPageRequest.JmScrambled,
    private val targetWidth: Int,
    private val targetHeight: Int
) : DataFetcher<Bitmap> {
    @Volatile
    private var activeCall: Call? = null
    private val cancelled = AtomicBoolean(false)

    override fun loadData(priority: Priority, callback: DataFetcher.DataCallback<in Bitmap>) {
        try {
            if (cancelled.get()) {
                callback.onLoadFailed(IOException("Cancelled"))
                return
            }
            val cacheFile = JmDecodePipeline.cacheFileFor(appContext, model.cacheKey)
            // 与 InputStream 预加载通道共用同一把 key 分段单飞锁，杜绝同页并发重复下载与双重全尺寸解扰
            val readyBitmap = synchronized(JmDecodePipeline.lockForKey(model.cacheKey)) {
                if (cancelled.get()) throw IOException("Cancelled")
                // 锁内检查：若预加载刚写盘完成，直接解码返回，零网络零解扰
                if (cacheFile.exists() && cacheFile.length() > 0L) {
                    val cachedBmp = JmDecodePipeline.withCpuPermit(appContext, priority, cancelled) {
                        val opts = BitmapFactory.Options().apply {
                            inScaled = false
                            inPreferredConfig = Bitmap.Config.RGB_565
                        }
                        opts.inJustDecodeBounds = true
                        BitmapFactory.decodeFile(cacheFile.absolutePath, opts)
                        opts.inSampleSize = stripSampleSize(opts.outWidth, opts.outHeight, targetWidth, targetHeight)
                        opts.inJustDecodeBounds = false
                        BitmapFactory.decodeFile(cacheFile.absolutePath, opts)
                    }
                    if (cachedBmp != null) {
                        return@synchronized cachedBmp
                    }
                    runCatching { cacheFile.delete() }
                }

                // 未命中磁盘缓存：网络下载原图字节 -> 进入优先级受控 CPU 槽位解扰
                val req = Request.Builder().url(model.url).get().build()
                val call = JmNetwork.getImageClient(appContext).newCall(req)
                activeCall = call
                val rawBytes = call.execute().use { resp ->
                    if (!resp.isSuccessful) throw IOException("JM image HTTP ${resp.code}")
                    resp.body.bytes()
                }
                if (cancelled.get()) throw IOException("Cancelled")
                if (rawBytes.isEmpty()) throw IOException("Empty JM image")

                val chapterInt = model.chapterId.toIntOrNull() ?: 0
                val descrambledBmp = JmDecodePipeline.withCpuPermit(appContext, priority, cancelled) {
                    val opts = BitmapFactory.Options().apply {
                        inScaled = false
                        inPreferredConfig = Bitmap.Config.RGB_565
                    }
                    val raw = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, opts)
                        ?: throw IOException("Failed to decode JM image")
                    val descrambled = try {
                        JmCrypto.descrambleBitmap(
                            source = raw,
                            chapterId = chapterInt,
                            pageName = model.pageName,
                            scrambleId = model.scrambleId,
                            speed = model.speed
                        )
                    } catch (e: Throwable) {
                        raw.recycle()
                        throw e
                    }
                    if (descrambled !== raw) {
                        raw.recycle()
                    }
                    descrambled
                }
                // 后台低优先级有界异步落盘
                JmDecodePipeline.enqueueAsyncDiskSave(cacheFile, descrambledBmp)
                // 先还原原始切片边界，再缩小显示副本。磁盘缓存仍保留原始尺寸。
                val sample = stripSampleSize(descrambledBmp.width, descrambledBmp.height, targetWidth, targetHeight)
                if (sample == 1) descrambledBmp else Bitmap.createScaledBitmap(
                    descrambledBmp,
                    (descrambledBmp.width / sample).coerceAtLeast(1),
                    (descrambledBmp.height / sample).coerceAtLeast(1),
                    true
                )
            }
            callback.onDataReady(readyBitmap)
        } catch (e: Exception) {
            callback.onLoadFailed(e)
        }
    }

    override fun cleanup() = Unit

    override fun cancel() {
        cancelled.set(true)
        activeCall?.cancel()
    }

    override fun getDataClass(): Class<Bitmap> = Bitmap::class.java
    override fun getDataSource(): DataSource = DataSource.REMOTE
}

private class JmScrambledLoaderFactory(private val appContext: Context) :
    ModelLoaderFactory<UnifiedPageRequest.JmScrambled, InputStream> {
    override fun build(multiFactory: MultiModelLoaderFactory): ModelLoader<UnifiedPageRequest.JmScrambled, InputStream> =
        JmScrambledModelLoader(appContext)

    override fun teardown() = Unit
}

private class JmScrambledModelLoader(private val appContext: Context) :
    ModelLoader<UnifiedPageRequest.JmScrambled, InputStream> {
    override fun buildLoadData(
        model: UnifiedPageRequest.JmScrambled,
        width: Int,
        height: Int,
        options: Options
    ): ModelLoader.LoadData<InputStream> {
        return ModelLoader.LoadData(ObjectKey(model.cacheKey), JmScrambledFetcher(appContext, model))
    }

    override fun handles(model: UnifiedPageRequest.JmScrambled): Boolean = model.url.isNotBlank()
}

/**
 * InputStream 通道（供 `downloadOnly()` 后台预加载、GIF 动图及 Telephoto 子采样使用）：
 * 复用 `jm_descrambled/` 磁盘缓存 + 同页分段单飞锁 + 优先级受控 CPU 信号量，避免与前台显示重复解扰。
 */
private class JmScrambledFetcher(
    private val appContext: Context,
    private val model: UnifiedPageRequest.JmScrambled
) : DataFetcher<InputStream> {
    @Volatile
    private var activeCall: Call? = null
    private val cancelled = AtomicBoolean(false)
    private var responseBody: ResponseBody? = null
    private var stream: InputStream? = null

    override fun loadData(priority: Priority, callback: DataFetcher.DataCallback<in InputStream>) {
        try {
            if (cancelled.get()) {
                callback.onLoadFailed(IOException("Cancelled"))
                return
            }
            val chapterInt = model.chapterId.toIntOrNull() ?: 0
            val needDescramble = JmCrypto.shouldDescramble(chapterInt, model.scrambleId, model.pageName, model.speed)
            val cacheFile = JmDecodePipeline.cacheFileFor(appContext, model.cacheKey)
            if (!needDescramble) {
                if (!cacheFile.exists() || cacheFile.length() == 0L) {
                    synchronized(JmDecodePipeline.lockForKey(model.cacheKey)) {
                        if (!cacheFile.exists() || cacheFile.length() == 0L) {
                            val req = Request.Builder().url(model.url).get().build()
                            val call = JmNetwork.getImageClient(appContext).newCall(req)
                            activeCall = call
                            call.execute().use { resp ->
                                if (!resp.isSuccessful) throw IOException("JM image HTTP ${resp.code}")
                                val tmp = File(cacheFile.parentFile, "${cacheFile.name}.${System.nanoTime()}.tmp")
                                try {
                                    FileOutputStream(tmp).use { out -> resp.body.byteStream().copyTo(out) }
                                    if (tmp.length() <= 0L || !tmp.renameTo(cacheFile)) {
                                        throw IOException("Empty JM image")
                                    }
                                } finally {
                                    if (tmp.exists()) tmp.delete()
                                }
                            }
                        }
                    }
                }
                if (!cacheFile.exists() || cacheFile.length() == 0L) {
                    callback.onLoadFailed(IOException("JM cached image missing"))
                    return
                }
                val fis = FileInputStream(cacheFile)
                stream = fis
                callback.onDataReady(fis)
                return
            }

            if (!cacheFile.exists() || cacheFile.length() == 0L) {
                synchronized(JmDecodePipeline.lockForKey(model.cacheKey)) {
                    if (!cacheFile.exists() || cacheFile.length() == 0L) {
                        val req = Request.Builder().url(model.url).get().build()
                        val call = JmNetwork.getImageClient(appContext).newCall(req)
                        activeCall = call
                        val rawBytes = call.execute().use { resp ->
                            if (!resp.isSuccessful) throw IOException("JM image HTTP ${resp.code}")
                            resp.body.bytes()
                        }
                        if (rawBytes.isEmpty()) throw IOException("Empty JM image")
                        JmDecodePipeline.withCpuPermit(appContext, priority, cancelled) {
                            val opts = BitmapFactory.Options().apply {
                                inScaled = false
                                inPreferredConfig = Bitmap.Config.RGB_565
                            }
                            val raw = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, opts)
                                ?: throw IOException("Failed to decode JM image")
                            var descrambled: Bitmap? = null
                            try {
                                descrambled = JmCrypto.descrambleBitmap(
                                    source = raw,
                                    chapterId = chapterInt,
                                    pageName = model.pageName,
                                    scrambleId = model.scrambleId,
                                    speed = model.speed
                                )
                                JmDecodePipeline.writeBitmapSync(cacheFile, descrambled)
                            } finally {
                                if (descrambled != null && descrambled !== raw) descrambled.recycle()
                                raw.recycle()
                            }
                        }
                    }
                }
            }
            if (!cacheFile.exists() || cacheFile.length() == 0L) {
                callback.onLoadFailed(IOException("JM descrambled cache missing"))
                return
            }
            val fis = FileInputStream(cacheFile)
            stream = fis
            callback.onDataReady(fis)
        } catch (e: Exception) {
            callback.onLoadFailed(e)
        }
    }

    override fun cleanup() {
        runCatching { stream?.close() }
        runCatching { responseBody?.close() }
        stream = null
        responseBody = null
    }
    override fun cancel() {
        cancelled.set(true)
        activeCall?.cancel()
    }
    override fun getDataClass(): Class<InputStream> = InputStream::class.java
    override fun getDataSource(): DataSource = DataSource.REMOTE
}

private class EhLazyPageLoaderFactory(private val appContext: Context) :
    ModelLoaderFactory<UnifiedPageRequest.EhLazy, InputStream> {
    override fun build(multiFactory: MultiModelLoaderFactory): ModelLoader<UnifiedPageRequest.EhLazy, InputStream> =
        EhLazyPageModelLoader(appContext)

    override fun teardown() = Unit
}

private class EhLazyPageModelLoader(private val appContext: Context) :
    ModelLoader<UnifiedPageRequest.EhLazy, InputStream> {
    override fun buildLoadData(
        model: UnifiedPageRequest.EhLazy,
        width: Int,
        height: Int,
        options: Options
    ): ModelLoader.LoadData<InputStream> =
        ModelLoader.LoadData(ObjectKey(model.cacheKey), EhLazyPageFetcher(appContext, model))

    override fun handles(model: UnifiedPageRequest.EhLazy): Boolean = model.gid.isNotBlank()
}

private class EhLazyPageFetcher(
    private val appContext: Context,
    private val model: UnifiedPageRequest.EhLazy
) : DataFetcher<InputStream> {
    @Volatile
    private var activeCall: Call? = null
    private var responseBody: ResponseBody? = null
    private var stream: InputStream? = null

    override fun loadData(priority: Priority, callback: DataFetcher.DataCallback<in InputStream>) {
        try {
            val pageOneBased = model.pageIndex + 1
            var resolved = runBlocking {
                EhApiClient.resolvePageImage(
                    context = appContext,
                    gid = model.gid,
                    token = model.token,
                    pageOneBased = pageOneBased,
                    pageHref = model.pageHref,
                    imgKey = model.imgKey,
                    isEx = model.isEx,
                    reloadNl = model.reloadNl
                )
            }
            var targetUrl = if (model.preferOriginal && resolved.originImageUrl.isNotBlank()) {
                resolved.originImageUrl
            } else {
                resolved.imageUrl
            }
            if (targetUrl.isBlank()) {
                callback.onLoadFailed(IOException("未能解析 E-Hentai 图片地址"))
                return
            }
            if (EhParsers.is509Url(targetUrl)) {
                callback.onLoadFailed(EhQuota509Exception())
                return
            }

            var body = openImageBody(targetUrl)
            // 如果 H@H 临时链接 403/过期，自动带 nl 切换节点重试一次
            if (body == null && resolved.reloadNl.isNotBlank()) {
                EhApiClient.invalidateResolvedPage(model.gid, pageOneBased)
                resolved = runBlocking {
                    EhApiClient.resolvePageImage(
                        context = appContext,
                        gid = model.gid,
                        token = model.token,
                        pageOneBased = pageOneBased,
                        pageHref = model.pageHref,
                        imgKey = model.imgKey,
                        isEx = model.isEx,
                        reloadNl = resolved.reloadNl
                    )
                }
                targetUrl = if (model.preferOriginal && resolved.originImageUrl.isNotBlank()) {
                    resolved.originImageUrl
                } else {
                    resolved.imageUrl
                }
                if (EhParsers.is509Url(targetUrl)) {
                    callback.onLoadFailed(EhQuota509Exception())
                    return
                }
                body = openImageBody(targetUrl)
            }

            if (body == null) {
                callback.onLoadFailed(IOException("E-Hentai 图片下载失败"))
                return
            }
            // 零堆 byte[] 拷贝：直接流式传输原图给 Glide，高清大图立省 5~15MB 瞬时堆内存
            responseBody = body
            val s = ContentLengthInputStream.obtain(body.byteStream(), body.contentLength())
            stream = s
            callback.onDataReady(s)
        } catch (e: Exception) {
            callback.onLoadFailed(e)
        }
    }

    private fun openImageBody(url: String): ResponseBody? {
        val req = Request.Builder().url(url).get().build()
        val call = EhNetwork.getImageClient(appContext).newCall(req)
        activeCall = call
        val resp = call.execute()
        if (!resp.isSuccessful) {
            resp.close()
            return null
        }
        return resp.body
    }

    override fun cleanup() {
        runCatching { stream?.close() }
        runCatching { responseBody?.close() }
        stream = null
        responseBody = null
    }

    override fun cancel() { activeCall?.cancel() }
    override fun getDataClass(): Class<InputStream> = InputStream::class.java
    override fun getDataSource(): DataSource = DataSource.REMOTE
}

private class EhSpriteThumbLoaderFactory(private val appContext: Context) :
    ModelLoaderFactory<EhSpriteThumbModel, Bitmap> {
    override fun build(multiFactory: MultiModelLoaderFactory): ModelLoader<EhSpriteThumbModel, Bitmap> =
        EhSpriteThumbModelLoader(appContext)

    override fun teardown() = Unit
}

private class EhSpriteThumbModelLoader(private val appContext: Context) :
    ModelLoader<EhSpriteThumbModel, Bitmap> {
    override fun buildLoadData(
        model: EhSpriteThumbModel,
        width: Int,
        height: Int,
        options: Options
    ): ModelLoader.LoadData<Bitmap> {
        val key = ObjectKey("eh_sprite_v2:${model.url}:${model.offsetX}:${model.width}:${model.height}")
        return ModelLoader.LoadData(key, EhSpriteThumbFetcher(appContext, model))
    }

    override fun handles(model: EhSpriteThumbModel): Boolean =
        model.url.isNotBlank() && model.width > 0 && model.height > 0
}

object EhSpriteSheetCache {
    // 按真实像素字节数限制雪碧图总内存上限为 4MB，使用固定 32 槽分段锁彻底避免并发清理竞态
    private const val MAX_CACHE_BYTES = 4 * 1024 * 1024
    private val cache = object : LruCache<String, Bitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount.coerceAtLeast(1)
    }
    private val lockStripes = Array(32) { Any() }

    fun lockFor(url: String): Any = lockStripes[(url.hashCode() and 0x7fffffff) % lockStripes.size]

    fun get(url: String): Bitmap? = synchronized(cache) {
        cache.get(url)?.takeIf { !it.isRecycled }
    }

    fun put(url: String, bmp: Bitmap) = synchronized(cache) {
        cache.put(url, bmp)
    }

    @JvmStatic
    fun evictAll() {
        synchronized(cache) { cache.evictAll() }
    }
}

private class EhSpriteThumbFetcher(
    private val appContext: Context,
    private val model: EhSpriteThumbModel
) : DataFetcher<Bitmap> {
    @Volatile
    private var activeCall: Call? = null
    private val cancelled = AtomicBoolean(false)

    override fun loadData(priority: Priority, callback: DataFetcher.DataCallback<in Bitmap>) {
        try {
            var sheet = EhSpriteSheetCache.get(model.url)
            if (sheet == null) {
                // 单 URL 请求合并锁：同张雪碧图 4 线程并发裁剪时只下载并解码 1 次，彻底消灭 4x 重复下载与令牌浪费
                synchronized(EhSpriteSheetCache.lockFor(model.url)) {
                    if (cancelled.get()) throw IOException("Cancelled")
                    sheet = EhSpriteSheetCache.get(model.url)
                    if (sheet == null) {
                        val req = Request.Builder().url(model.url).get().build()
                        val call = EhNetwork.getImageClient(appContext).newCall(req)
                        activeCall = call
                        if (cancelled.get()) throw IOException("Cancelled")
                        val bytes = call.execute().use { resp ->
                            if (!resp.isSuccessful) {
                                callback.onLoadFailed(IOException("EH sprite HTTP ${resp.code}"))
                                return
                            }
                            resp.body.bytes()
                        }
                        if (bytes.isEmpty()) {
                            callback.onLoadFailed(IOException("Empty sprite sheet"))
                            return
                        }
                        val opts = BitmapFactory.Options().apply {
                            inScaled = false
                            inPreferredConfig = Bitmap.Config.RGB_565
                        }
                        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                        if (decoded == null) {
                            callback.onLoadFailed(IOException("Failed to decode sprite sheet"))
                            return
                        }
                        EhSpriteSheetCache.put(model.url, decoded)
                        sheet = decoded
                    }
                }
            }
            val readySheet = sheet ?: run {
                callback.onLoadFailed(IOException("Sprite sheet unavailable"))
                return
            }
            val x = model.offsetX.coerceIn(0, (readySheet.width - 1).coerceAtLeast(0))
            val w = model.width.coerceAtMost(readySheet.width - x).coerceAtLeast(1)
            val h = model.height.coerceAtMost(readySheet.height).coerceAtLeast(1)
            if (cancelled.get()) throw IOException("Cancelled")
            // 整图裁剪可能返回源位图，由缓存和 Glide 共享只读引用。
            callback.onDataReady(Bitmap.createBitmap(readySheet, x, 0, w, h))
        } catch (e: Exception) {
            callback.onLoadFailed(e)
        }
    }

    override fun cleanup() = Unit
    override fun cancel() {
        cancelled.set(true)
        activeCall?.cancel()
    }
    override fun getDataClass(): Class<Bitmap> = Bitmap::class.java
    override fun getDataSource(): DataSource = DataSource.REMOTE
}

private class EhDirectImageLoaderFactory(private val appContext: Context) :
    ModelLoaderFactory<EhDirectImageModel, InputStream> {
    override fun build(multiFactory: MultiModelLoaderFactory): ModelLoader<EhDirectImageModel, InputStream> =
        EhDirectImageModelLoader(appContext)

    override fun teardown() = Unit
}

private class EhDirectImageModelLoader(private val appContext: Context) :
    ModelLoader<EhDirectImageModel, InputStream> {
    override fun buildLoadData(
        model: EhDirectImageModel,
        width: Int,
        height: Int,
        options: Options
    ): ModelLoader.LoadData<InputStream> =
        ModelLoader.LoadData(ObjectKey("eh_img:${model.url}"), OkHttpBytesFetcher(appContext, model.url, isEh = true))

    override fun handles(model: EhDirectImageModel): Boolean = model.url.isNotBlank()
}

private class JmDirectImageLoaderFactory(private val appContext: Context) :
    ModelLoaderFactory<JmDirectImageModel, InputStream> {
    override fun build(multiFactory: MultiModelLoaderFactory): ModelLoader<JmDirectImageModel, InputStream> =
        JmDirectImageModelLoader(appContext)

    override fun teardown() = Unit
}

private class JmDirectImageModelLoader(private val appContext: Context) :
    ModelLoader<JmDirectImageModel, InputStream> {
    override fun buildLoadData(
        model: JmDirectImageModel,
        width: Int,
        height: Int,
        options: Options
    ): ModelLoader.LoadData<InputStream> =
        ModelLoader.LoadData(ObjectKey("jm_img:${model.stableKey}"), OkHttpBytesFetcher(appContext, model.url, isEh = false))

    override fun handles(model: JmDirectImageModel): Boolean = model.url.isNotBlank()
}

private class OkHttpBytesFetcher(
    private val appContext: Context,
    private val url: String,
    private val isEh: Boolean
) : DataFetcher<InputStream> {
    @Volatile
    private var activeCall: Call? = null
    private var responseBody: ResponseBody? = null
    private var stream: InputStream? = null

    override fun loadData(priority: Priority, callback: DataFetcher.DataCallback<in InputStream>) {
        try {
            val client = if (isEh) EhNetwork.getImageClient(appContext) else JmNetwork.getImageClient(appContext)
            val req = Request.Builder().url(url).get().build()
            val call = client.newCall(req)
            activeCall = call
            val resp = call.execute()
            if (!resp.isSuccessful) {
                resp.close()
                callback.onLoadFailed(IOException("Image HTTP ${resp.code}"))
                return
            }
            val body = resp.body
            responseBody = body
            // 零堆 byte[] 缓冲：直接流式传输给 Glide 解码/写盘，大幅降低封面流与多图并发 GC 压力
            val s = ContentLengthInputStream.obtain(body.byteStream(), body.contentLength())
            stream = s
            callback.onDataReady(s)
        } catch (e: Exception) {
            callback.onLoadFailed(e)
        }
    }

    override fun cleanup() {
        runCatching { stream?.close() }
        runCatching { responseBody?.close() }
        stream = null
        responseBody = null
    }

    override fun cancel() { activeCall?.cancel() }
    override fun getDataClass(): Class<InputStream> = InputStream::class.java
    override fun getDataSource(): DataSource = DataSource.REMOTE
}
