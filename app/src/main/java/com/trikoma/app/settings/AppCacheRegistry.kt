package com.trikoma.app.settings

import android.content.ComponentCallbacks2
import android.content.Context
import android.util.LruCache
import com.bumptech.glide.Glide
import com.trikoma.app.sources.core.EhSpriteSheetCache
import com.trikoma.app.sources.core.JmDecodePipeline
import com.trikoma.app.sources.core.SourceId
import com.trikoma.app.sources.core.UnifiedGalleryDetail
import com.trikoma.app.sources.eh.EhApiClient
import com.trikoma.app.ui.components.CoverAspectRatioCache
import com.trikoma.app.ui.components.CoverBitmapL1Cache
import com.trikoma.app.ui.navigation.NavTransferCache

/**
 * 统一详情页内存 LRU 缓存（上限 30 条，TTL 10 分钟），
 * 从阅读器返回或二次进入同一画廊时直接秒开，支持收藏/点赞等本地乐观更新。
 */
object UnifiedDetailCache {
    private const val MAX_ENTRIES = 30
    private const val TTL_MS = 10L * 60L * 1000L

    private data class Entry(
        val detail: UnifiedGalleryDetail,
        val cachedAtMs: Long
    )

    private val cache = LruCache<String, Entry>(MAX_ENTRIES)

    private fun keyOf(sourceId: SourceId, galleryId: String, ehIsEx: Boolean): String =
        if (sourceId == SourceId.EHENTAI) "${sourceId.dbKey}:$galleryId:${if (ehIsEx) "ex" else "eh"}"
        else "${sourceId.dbKey}:$galleryId"

    @Synchronized
    fun get(sourceId: SourceId, galleryId: String, ehIsEx: Boolean = false): UnifiedGalleryDetail? {
        val k = keyOf(sourceId, galleryId, ehIsEx)
        val entry = cache.get(k) ?: return null
        if (System.currentTimeMillis() - entry.cachedAtMs > TTL_MS) {
            cache.remove(k)
            return null
        }
        return entry.detail
    }

    @Synchronized
    fun put(detail: UnifiedGalleryDetail) {
        val k = keyOf(detail.key.sourceId, detail.key.galleryId, detail.ehIsEx)
        cache.put(k, Entry(detail, System.currentTimeMillis()))
    }

    @Synchronized
    fun update(
        sourceId: SourceId,
        galleryId: String,
        ehIsEx: Boolean = false,
        transform: (UnifiedGalleryDetail) -> UnifiedGalleryDetail
    ) {
        val k = keyOf(sourceId, galleryId, ehIsEx)
        val existing = cache.get(k) ?: return
        cache.put(k, Entry(transform(existing.detail), System.currentTimeMillis()))
    }

    @Synchronized
    fun invalidate(sourceId: SourceId, galleryId: String) {
        if (sourceId == SourceId.EHENTAI) {
            cache.remove(keyOf(sourceId, galleryId, false))
            cache.remove(keyOf(sourceId, galleryId, true))
        } else {
            cache.remove(keyOf(sourceId, galleryId, false))
        }
    }

    @JvmStatic
    @Synchronized
    fun clear() {
        cache.evictAll()
    }
}

/**
 * 全仓缓存注册表：统一管理所有内存缓存与磁盘缓存的回收，
 * 供「设置 -> 清理缓存」与 `CrashApplication.onTrimMemory` / `onLowMemory` 一致调用，杜绝漏清。
 */
object AppCacheRegistry {
    private val memoryClearHooks = java.util.concurrent.CopyOnWriteArrayList<() -> Unit>()

    fun registerMemoryClearHook(hook: () -> Unit) {
        if (!memoryClearHooks.contains(hook)) {
            memoryClearHooks.add(hook)
        }
    }

    @JvmStatic
    fun clearMemoryCaches(context: Context) {
        runCatching { Glide.get(context.applicationContext).clearMemory() }
        runCatching { CoverBitmapL1Cache.evictAll() }
        runCatching { CoverAspectRatioCache.clear() }
        runCatching { EhSpriteSheetCache.evictAll() }
        runCatching { EhApiClient.clearCaches() }
        runCatching { UnifiedDetailCache.clear() }
        memoryClearHooks.forEach { hook -> runCatching { hook() } }
    }

    @JvmStatic
    fun clearDiskCaches(context: Context) {
        val appCtx = context.applicationContext
        // Glide 与 OkHttp 各自的 DiskLruCache 通过官方 API 安全清空，不再手动递归删除其目录以免破坏 journal 状态
        runCatching { Glide.get(appCtx).clearDiskCache() }
        runCatching { Global.evictHttpCache(appCtx) }
        runCatching { JmDecodePipeline.clearDiskCache(appCtx) }
        runCatching {
            // 与 NClientGlideModule 指定的磁盘缓存目录名 "image_cache" 保持一致，避免越过 DiskLruCache 强删
            val skipDirs = setOf("updates", "http_cache", "image_cache")
            appCtx.cacheDir.listFiles()?.forEach { child ->
                if (child.name !in skipDirs) {
                    Global.recursiveDelete(child)
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    @JvmStatic
    fun onTrimMemory(context: Context, level: Int) {
        runCatching { Glide.get(context.applicationContext).trimMemory(level) }
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            runCatching { NavTransferCache.trim(level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE) }
            runCatching { EhSpriteSheetCache.evictAll() }
            runCatching { CoverBitmapL1Cache.evictAll() }
            if (level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE) {
                runCatching { CoverAspectRatioCache.clear() }
                runCatching { EhApiClient.clearCaches() }
                runCatching { UnifiedDetailCache.clear() }
            }
        }
    }

    @JvmStatic
    fun onLowMemory(context: Context) {
        clearMemoryCaches(context)
        runCatching { NavTransferCache.trim(true) }
    }
}
