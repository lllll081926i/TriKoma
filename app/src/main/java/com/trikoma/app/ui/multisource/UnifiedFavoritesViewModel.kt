package com.trikoma.app.ui.multisource

import android.content.Context
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trikoma.app.api.InspectorV3
import com.trikoma.app.api.SimpleGallery
import com.trikoma.app.api.components.GenericGallery
import com.trikoma.app.async.database.Queries
import com.trikoma.app.settings.AppCacheRegistry
import com.trikoma.app.settings.AuthStore
import com.trikoma.app.settings.AuthStateStore
import com.trikoma.app.settings.CloudFavoritesStore
import com.trikoma.app.sources.core.SourceId
import com.trikoma.app.sources.core.UnifiedFavoriteSlot
import com.trikoma.app.sources.core.UnifiedGallerySummary
import com.trikoma.app.sources.eh.EhApiClient
import com.trikoma.app.sources.eh.EhCookieStore
import com.trikoma.app.sources.jm.JmApiClient
import com.trikoma.app.sources.jm.JmNetwork
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

@Stable
class UnifiedFavBucketState {
    val items = mutableStateListOf<UnifiedGallerySummary>()
    var hasLoadedOnce by mutableStateOf(false)
    var hasNextPage by mutableStateOf(false)
    var nextPage by mutableIntStateOf(1)
    var nextCursor by mutableStateOf<String?>(null)
    var loadedAtMs: Long = 0L
}

@Stable
class NhCloudFavBucketState {
    val galleries = mutableStateListOf<SimpleGallery>()
    val statusColors = mutableStateMapOf<Int, Int>()
    var hasLoadedOnce by mutableStateOf(false)
    var currentPage by mutableIntStateOf(1)
    var totalPages by mutableIntStateOf(1)
    var loadedAtMs: Long = 0L
}

/**
 * 三站统一收藏缓存与后台预热 ViewModel（Activity 级）：
 * - 按 `(sourceId, signature)` 分桶缓存 EH / JM / nHentai 云端收藏列表与收藏夹分组；
 * - TTL 10 分钟，收藏增删改操作时精准失效对应站点分桶；
 * - 切 Tab / 点进详情返回实现零重载秒开，支持登录后后台低优先级预热默认收藏夹首页。
 */
class UnifiedFavoritesViewModel : ViewModel() {
    companion object {
        private const val TTL_MS = 10L * 60L * 1000L
        private const val MAX_BUCKETS = 12
    }

    private val unifiedBuckets = object : LinkedHashMap<String, UnifiedFavBucketState>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, UnifiedFavBucketState>?): Boolean {
            return size > MAX_BUCKETS
        }
    }
    private val slotsBySource = HashMap<String, MutableList<UnifiedFavoriteSlot>>()
    private val nhBuckets = object : LinkedHashMap<String, NhCloudFavBucketState>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, NhCloudFavBucketState>?): Boolean {
            return size > MAX_BUCKETS
        }
    }
    private val prewarmingKeys = ConcurrentHashMap.newKeySet<String>()

    init {
        addCloseable(AppCacheRegistry.registerMemoryClearHook {
            clearAll()
        })
    }

    fun clearAll() {
        synchronized(unifiedBuckets) { unifiedBuckets.clear() }
        synchronized(slotsBySource) { slotsBySource.clear() }
        synchronized(nhBuckets) { nhBuckets.clear() }
    }

    private fun accountKey(sourceId: SourceId): String = when (sourceId) {
        SourceId.EHENTAI -> EhCookieStore.session.value.memberId
        SourceId.JMCOMIC -> JmNetwork.userProfile.value.uid
        SourceId.NHENTAI -> AuthStateStore.authVersion.value.toString()
    }

    fun getUnifiedBucket(sourceId: SourceId, signature: String): UnifiedFavBucketState {
        val key = "${sourceId.dbKey}|${accountKey(sourceId)}|$signature"
        return synchronized(unifiedBuckets) {
            unifiedBuckets.getOrPut(key) { UnifiedFavBucketState() }
        }
    }

    fun isBucketFresh(bucket: UnifiedFavBucketState): Boolean =
        bucket.hasLoadedOnce && (System.currentTimeMillis() - bucket.loadedAtMs) <= TTL_MS

    fun getCachedSlots(sourceId: SourceId): List<UnifiedFavoriteSlot> =
        synchronized(slotsBySource) { slotsBySource["${sourceId.dbKey}|${accountKey(sourceId)}"]?.toList().orEmpty() }

    fun updateSlots(sourceId: SourceId, slots: List<UnifiedFavoriteSlot>) {
        if (slots.isEmpty()) return
        synchronized(slotsBySource) {
            slotsBySource["${sourceId.dbKey}|${accountKey(sourceId)}"] = slots.toMutableList()
        }
    }

    fun invalidateSource(sourceId: SourceId) {
        synchronized(slotsBySource) { slotsBySource.keys.removeAll { it.startsWith("${sourceId.dbKey}|") } }
        if (sourceId == SourceId.NHENTAI) {
            synchronized(nhBuckets) { nhBuckets.clear() }
        } else {
            val prefix = "${sourceId.dbKey}|"
            synchronized(unifiedBuckets) {
                val it = unifiedBuckets.entries.iterator()
                while (it.hasNext()) {
                    if (it.next().key.startsWith(prefix)) it.remove()
                }
            }
        }
    }

    fun getNhBucket(query: String): NhCloudFavBucketState {
        val key = "${accountKey(SourceId.NHENTAI)}|${query.trim()}"
        return synchronized(nhBuckets) {
            nhBuckets.getOrPut(key) { NhCloudFavBucketState() }
        }
    }

    fun isNhBucketFresh(bucket: NhCloudFavBucketState): Boolean =
        bucket.hasLoadedOnce && (System.currentTimeMillis() - bucket.loadedAtMs) <= TTL_MS

    /**
     * 后台静默预热指定已登录站点的默认收藏夹首页（失败静默忽略，不打扰用户）。
     */
    fun prewarmFavoritesIfLoggedIn(context: Context, sourceId: SourceId) {
        val appCtx = context.applicationContext
        val identity = accountKey(sourceId)
        val key = "fav_${sourceId.dbKey}_$identity"
        if (!prewarmingKeys.add(key)) return

        viewModelScope.launch(Dispatchers.IO) {
            try {
                when (sourceId) {
                    SourceId.EHENTAI -> {
                        EhCookieStore.ensureInit(appCtx)
                        if (!EhCookieStore.isLoggedIn(appCtx)) return@launch
                        val useEx = EhCookieStore.session.value.useExHentai
                        val sig = buildUnifiedSignature(
                            mode = "cloud",
                            slotId = "a",
                            sortKey = "fs_f",
                            ehQuery = "",
                            ehSearchName = true,
                            ehSearchTags = true,
                            ehSearchNote = true,
                            useEx = useEx
                        )
                        val bucket = getUnifiedBucket(SourceId.EHENTAI, sig)
                        if (isBucketFresh(bucket)) return@launch
                        EhApiClient.fetchFavorites(
                            context = appCtx,
                            favCat = "a",
                            query = "",
                            nextCursor = null,
                            sortOrder = "fs_f"
                        ).onSuccess { (page, parsedSlots) ->
                            withContext(Dispatchers.Main) {
                                if (identity != accountKey(sourceId) || bucket.hasLoadedOnce || getUnifiedBucket(sourceId, sig) !== bucket) return@withContext
                                if (parsedSlots.isNotEmpty()) updateSlots(SourceId.EHENTAI, parsedSlots)
                                bucket.items.clear()
                                bucket.items.addAll(page.items.distinctBy { it.key.compositeId })
                                bucket.hasNextPage = page.hasNextPage
                                bucket.nextCursor = page.nextCursor
                                bucket.hasLoadedOnce = true
                                bucket.loadedAtMs = System.currentTimeMillis()
                            }
                        }
                    }
                    SourceId.JMCOMIC -> {
                        JmNetwork.ensureInit(appCtx)
                        if (!JmNetwork.userProfile.value.isLoggedIn) return@launch
                        val sig = buildUnifiedSignature(
                            mode = "cloud",
                            slotId = "0",
                            sortKey = "mr",
                            ehQuery = "",
                            ehSearchName = true,
                            ehSearchTags = true,
                            ehSearchNote = true,
                            useEx = false
                        )
                        val bucket = getUnifiedBucket(SourceId.JMCOMIC, sig)
                        if (isBucketFresh(bucket)) return@launch
                        JmApiClient.fetchFavorites(appCtx, 1, "mr", "0").onSuccess { favRes ->
                            withContext(Dispatchers.Main) {
                                if (identity != accountKey(sourceId) || bucket.hasLoadedOnce || getUnifiedBucket(sourceId, sig) !== bucket) return@withContext
                                if (favRes.folders.isNotEmpty()) updateSlots(SourceId.JMCOMIC, favRes.folders)
                                bucket.items.clear()
                                bucket.items.addAll(favRes.items.distinctBy { it.key.compositeId })
                                bucket.hasNextPage = favRes.hasNextPage
                                bucket.nextPage = 2
                                bucket.hasLoadedOnce = true
                                bucket.loadedAtMs = System.currentTimeMillis()
                            }
                        }
                    }
                    SourceId.NHENTAI -> {
                        if (!AuthStore.hasValidApiKey(appCtx)) return@launch
                        val bucket = getNhBucket("")
                        if (isNhBucketFresh(bucket)) return@launch
                        var created: InspectorV3? = null
                        val inspector = InspectorV3.favoriteInspector(
                            appCtx,
                            null,
                            1,
                            object : InspectorV3.DefaultInspectorResponse() {
                                override fun onSuccess(galleries: MutableList<GenericGallery>) {
                                    if (identity != accountKey(sourceId) || bucket.hasLoadedOnce) return
                                    val items = galleries.filterIsInstance<SimpleGallery>().distinctBy { it.id }
                                    val statusMap = Queries.StatusMangaTable.getStatusesForIds(items.map { it.id })
                                    val colorMap = HashMap<Int, Int>(statusMap.size)
                                    statusMap.forEach { (id, st) -> colorMap[id] = st.color }
                                    CloudFavoritesStore.recordKnownStates(items.map { it.id }, true)
                                    val totalPages = (created?.pageCount ?: 1).coerceAtLeast(1)
                                    viewModelScope.launch(Dispatchers.IO) {
                                        CloudFavoritesStore.refreshFolderSnapshots(items)
                                    }
                                    viewModelScope.launch(Dispatchers.Main) {
                                        if (identity != accountKey(sourceId) || bucket.hasLoadedOnce || getNhBucket("") !== bucket) return@launch
                                        bucket.galleries.clear()
                                        bucket.statusColors.clear()
                                        bucket.galleries.addAll(items)
                                        bucket.statusColors.putAll(colorMap)
                                        bucket.currentPage = 1
                                        bucket.totalPages = totalPages
                                        bucket.hasLoadedOnce = true
                                        bucket.loadedAtMs = System.currentTimeMillis()
                                    }
                                }
                            }
                        )
                        created = inspector
                        inspector.start()
                    }
                }
            } catch (_: Throwable) {
            } finally {
                prewarmingKeys.remove(key)
            }
        }
    }

    fun buildUnifiedSignature(
        mode: String,
        slotId: String,
        sortKey: String,
        ehQuery: String,
        ehSearchName: Boolean,
        ehSearchTags: Boolean,
        ehSearchNote: Boolean,
        useEx: Boolean
    ): String = "$mode|$slotId|$sortKey|$ehQuery|$ehSearchName|$ehSearchTags|$ehSearchNote|$useEx"
}
