package com.trikoma.app.sources.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

/**
 * 注册 TriKoma 多源自定义 Glide 5 管线：
 * 1. JM 切片页：强制原尺寸解码后垂直条带还原，Host 无关缓存键，立即可回收原始乱序位图；
 * 2. EH 延迟页：showKey / showpage / MPV 两步解图 + 403 自动带 nl 重试 + 509 拦截；
 * 3. EH 雪碧缩略图：整张雪碧图内存 LRU 复用 + 零重复下载裁剪；
 * 4. EH/JM 封面直连：各自走独立限速/鉴权 OkHttpClient 与稳定缓存键。
 */
object SourceGlideRegistrar {
    @JvmStatic
    fun register(context: Context, registry: Registry) {
        val appCtx = context.applicationContext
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
            InputStream::class.java,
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
 * 返回已解扰的 InputStream（高质量 WebP/JPEG 字节流），使：
 * 1. Glide DiskCacheStrategy.DATA 直接把“已还原图像”落盘，二次阅读/回滑零 CPU 解扰；
 * 2. Telephoto ZoomableGlideImage 完整支持分块子采样 8x 高清放大。
 */
private class JmScrambledFetcher(
    private val appContext: Context,
    private val model: UnifiedPageRequest.JmScrambled
) : DataFetcher<InputStream> {
    @Volatile
    private var activeCall: Call? = null
    private var responseBody: ResponseBody? = null
    private var stream: InputStream? = null

    override fun loadData(priority: Priority, callback: DataFetcher.DataCallback<in InputStream>) {
        try {
            val chapterInt = model.chapterId.toIntOrNull() ?: 0
            val needDescramble = JmCrypto.shouldDescramble(chapterInt, model.scrambleId, model.pageName, model.speed)
            val req = Request.Builder().url(model.url).get().build()
            val call = JmNetwork.getImageClient(appContext).newCall(req)
            activeCall = call
            val resp = call.execute()
            if (!resp.isSuccessful) {
                resp.close()
                callback.onLoadFailed(IOException("JM image HTTP ${resp.code}"))
                return
            }
            val body = resp.body
            if (!needDescramble) {
                // 无需解扰的页（如 GIF / 老章节）：直接零拷贝流式交给 Glide，0 堆 byte[] 缓冲
                responseBody = body
                val contentLength = body.contentLength()
                val s = ContentLengthInputStream.obtain(body.byteStream(), contentLength)
                stream = s
                callback.onDataReady(s)
                return
            }

            // 需要解扰的页：在独立作用域内读取并立即释放原压缩字节，避免与解码 Bitmap 同驻堆内存
            val raw: Bitmap? = body.use { b ->
                val opts = BitmapFactory.Options().apply {
                    inScaled = false
                    // JM 漫画页无透明通道，使用 RGB_565 解码 + RGB_565 解扰输出，峰值位图内存减半（~50% RAM 下降）
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                BitmapFactory.decodeStream(b.byteStream(), null, opts)
            }
            if (raw == null) {
                callback.onLoadFailed(IOException("Failed to decode JM image"))
                return
            }
            var descrambled: Bitmap? = null
            val outBytes = try {
                descrambled = JmCrypto.descrambleBitmap(
                    source = raw,
                    chapterId = chapterInt,
                    pageName = model.pageName,
                    scrambleId = model.scrambleId,
                    speed = model.speed
                )
                val baos = ByteArrayOutputStream(64 * 1024)
                descrambled.compress(Bitmap.CompressFormat.JPEG, 88, baos)
                baos.toByteArray()
            } finally {
                if (descrambled != null && descrambled !== raw) descrambled.recycle()
                raw.recycle()
            }
            val bais = ByteArrayInputStream(outBytes)
            stream = bais
            callback.onDataReady(bais)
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
    ModelLoaderFactory<EhSpriteThumbModel, InputStream> {
    override fun build(multiFactory: MultiModelLoaderFactory): ModelLoader<EhSpriteThumbModel, InputStream> =
        EhSpriteThumbModelLoader(appContext)

    override fun teardown() = Unit
}

private class EhSpriteThumbModelLoader(private val appContext: Context) :
    ModelLoader<EhSpriteThumbModel, InputStream> {
    override fun buildLoadData(
        model: EhSpriteThumbModel,
        width: Int,
        height: Int,
        options: Options
    ): ModelLoader.LoadData<InputStream> {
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
) : DataFetcher<InputStream> {
    @Volatile
    private var activeCall: Call? = null
    private var stream: InputStream? = null

    override fun loadData(priority: Priority, callback: DataFetcher.DataCallback<in InputStream>) {
        try {
            var sheet = EhSpriteSheetCache.get(model.url)
            if (sheet == null) {
                // 单 URL 请求合并锁：同张雪碧图 4 线程并发裁剪时只下载并解码 1 次，彻底消灭 4x 重复下载与令牌浪费
                synchronized(EhSpriteSheetCache.lockFor(model.url)) {
                    sheet = EhSpriteSheetCache.get(model.url)
                    if (sheet == null) {
                        val req = Request.Builder().url(model.url).get().build()
                        val call = EhNetwork.getImageClient(appContext).newCall(req)
                        activeCall = call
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
            val cropped = Bitmap.createBitmap(readySheet, x, 0, w, h)
            val outBytes = try {
                val baos = ByteArrayOutputStream(16 * 1024)
                cropped.compress(Bitmap.CompressFormat.JPEG, 88, baos)
                baos.toByteArray()
            } finally {
                cropped.recycle()
            }
            val bais = ByteArrayInputStream(outBytes)
            stream = bais
            callback.onDataReady(bais)
        } catch (e: Exception) {
            callback.onLoadFailed(e)
        }
    }

    override fun cleanup() {
        runCatching { stream?.close() }
        stream = null
    }
    override fun cancel() { activeCall?.cancel() }
    override fun getDataClass(): Class<InputStream> = InputStream::class.java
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
