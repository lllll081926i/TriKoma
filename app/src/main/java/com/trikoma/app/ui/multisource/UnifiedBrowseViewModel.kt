package com.trikoma.app.ui.multisource

import android.content.Context
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trikoma.app.settings.AppCacheRegistry
import com.trikoma.app.sources.core.SourceId
import com.trikoma.app.sources.core.SourceManager
import com.trikoma.app.sources.core.UnifiedGallerySummary
import com.trikoma.app.sources.core.UnifiedPromoteSection
import com.trikoma.app.sources.eh.EhAdvSearchParams
import com.trikoma.app.sources.eh.EhApiClient
import com.trikoma.app.sources.eh.EhCookieStore
import com.trikoma.app.sources.eh.EhFeedType
import com.trikoma.app.sources.jm.JmApiClient
import com.trikoma.app.sources.jm.JmCategoryOption
import com.trikoma.app.sources.jm.JmNetwork
import com.trikoma.app.sources.jm.JmWeekPeriod
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * 单个 Tab 或单个子搜索的分页缓存状态（包含首屏游标快照，供后台裁剪后安全回退分页游标）。
 */
@Stable
class FeedTabCache {
    val items = mutableStateListOf<UnifiedGallerySummary>()
    var promoteSections by mutableStateOf<List<UnifiedPromoteSection>>(emptyList())
    var hasLoadedOnce by mutableStateOf(false)
    var hasNextPage by mutableStateOf(false)
    var nextPageNumber by mutableIntStateOf(1)
    var nextCursor by mutableStateOf<String?>(null)
    var lastLoadSignature by mutableStateOf("")
    var loadedAtMs by mutableStateOf(0L)

    // 首屏第 1 页游标快照：后台裁剪列表后同步回退到此游标，彻底杜绝切回后加载更多出现分页断层
    var firstPageSize: Int = 0
    var firstPageHasNextPage: Boolean = false
    var firstPageNextPageNumber: Int = 1
    var firstPageNextCursor: String? = null

    fun recordFirstPageSnapshot() {
        firstPageSize = items.size
        firstPageHasNextPage = hasNextPage
        firstPageNextPageNumber = nextPageNumber
        firstPageNextCursor = nextCursor
        loadedAtMs = System.currentTimeMillis()
    }

    /**
     * 限制单 Tab 内存列表上限（最多保留 300 条），防止长会话无限滚动堆积数千个对象。
     */
    fun trimToWindow(maxItems: Int = 300) {
        if (items.size > maxItems) {
            items.removeRange(0, items.size - maxItems)
        }
    }

    /**
     * 后台裁剪：缩回首屏大小并同步回退分页游标，切回后向下翻页无缝衔接第 2 页。
     */
    fun trimBackToFirstPage(fallbackKeep: Int = 40) {
        val targetKeep = if (firstPageSize in 1..fallbackKeep) firstPageSize else fallbackKeep
        if (items.size > targetKeep) {
            items.removeRange(targetKeep, items.size)
            if (firstPageSize > 0 && targetKeep == firstPageSize) {
                hasNextPage = firstPageHasNextPage
                nextPageNumber = firstPageNextPageNumber
                nextCursor = firstPageNextCursor
            } else {
                // 无法精确对齐首屏时标记需要刷新游标而非跳页断层
                hasNextPage = firstPageHasNextPage
                nextPageNumber = firstPageNextPageNumber
                nextCursor = firstPageNextCursor
            }
        }
    }
}

/**
 * 按站点隔离的发现页状态缓存（Activity 级 ViewModel）：
 * 1. 站内每个 Tab 拥有独立 `FeedTabCache`，站内切 Tab 与跨站切源全部实现零重载秒切；
 * 2. 持久化各站点上次停留的 `selectedTabIndex`。
 */
@Stable
class SourceFeedCacheState(initialTabIndex: Int = 0) {
    private val tabCaches = HashMap<Int, FeedTabCache>()

    var selectedTabIndex by mutableIntStateOf(initialTabIndex)

    fun tabCache(tabIndex: Int): FeedTabCache =
        tabCaches.getOrPut(tabIndex) { FeedTabCache() }

    fun allTabCaches(): Collection<FeedTabCache> = tabCaches.values

    // JM 专属筛选状态
    var jmCategories by mutableStateOf<List<JmCategoryOption>>(emptyList())
    var jmSelectedCategory by mutableStateOf("0")
    var jmRankSort by mutableStateOf("mv")
    var jmSearchSort by mutableStateOf("mr")
    var jmWeekPeriods by mutableStateOf<List<JmWeekPeriod>>(emptyList())
    var jmSelectedWeekId by mutableStateOf("")
    var jmWeekType by mutableStateOf("hanman")

    // EH 专属筛选状态
    var ehFCatsMask by mutableIntStateOf(0)
    var ehAdvParams by mutableStateOf(EhAdvSearchParams())
    var ehToplistType by mutableStateOf("15")

    fun clearAllTabs() {
        tabCaches.clear()
    }
}

class UnifiedBrowseViewModel : ViewModel() {
    companion object {
        private const val MAX_SEARCH_CACHE_ENTRIES = 8
        private const val CACHE_TTL_MS = 15L * 60L * 1000L
    }

    private val caches = HashMap<SourceId, SourceFeedCacheState>()

    // EH / JM 子搜索页 LRU 缓存（上限 8 条）：点开详情再返回直接命中已有列表，零刷新抖动
    private val searchCaches = object : LinkedHashMap<String, SourceFeedCacheState>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, SourceFeedCacheState>?): Boolean {
            return size > MAX_SEARCH_CACHE_ENTRIES
        }
    }

    // Request Coalescing：防止后台异步预热与用户手动切入并发重复发包
    private val inFlightPrewarms = ConcurrentHashMap<String, Deferred<Unit>>()

    private val _primaryFirstLoadReady = MutableStateFlow(false)
    val primaryFirstLoadReady: StateFlow<Boolean> = _primaryFirstLoadReady.asStateFlow()

    init {
        AppCacheRegistry.registerMemoryClearHook {
            synchronized(searchCaches) { searchCaches.clear() }
        }
    }

    fun markPrimaryFirstLoadReady() {
        if (!_primaryFirstLoadReady.value) {
            _primaryFirstLoadReady.value = true
        }
    }

    fun stateFor(sourceId: SourceId, context: Context? = null): SourceFeedCacheState =
        caches.getOrPut(sourceId) {
            val savedTab = context?.let { SourceManager.getLastTabIndex(it, sourceId) } ?: 0
            SourceFeedCacheState(initialTabIndex = savedTab)
        }

    fun searchStateFor(sourceId: SourceId, initialQuery: String): SourceFeedCacheState {
        val key = "${sourceId.dbKey}|${initialQuery.trim()}"
        return synchronized(searchCaches) {
            searchCaches.getOrPut(key) { SourceFeedCacheState(initialTabIndex = 0) }
        }
    }

    fun isTabExpired(tab: FeedTabCache): Boolean {
        if (!tab.hasLoadedOnce || tab.loadedAtMs <= 0L) return false
        return System.currentTimeMillis() - tab.loadedAtMs > CACHE_TTL_MS
    }

    /**
     * 切源或低内存时裁剪非活跃站点的超长列表缓存，保留首屏并同步回退分页游标。
     */
    fun trimInactiveSources(activeSource: SourceId) {
        caches.forEach { (sid, st) ->
            if (sid != activeSource) {
                st.allTabCaches().forEach { tab ->
                    tab.trimBackToFirstPage(fallbackKeep = 40)
                }
            }
        }
    }

    /**
     * 两段式冷启动后台静默预热（带 Request Coalescing）：
     * 预拉非活跃站点（EH / JM）上次停留 Tab 的第 1 页并写入 ViewModel 缓存，失败静默吞掉不弹提示。
     */
    fun prewarmSourceIfNeeded(context: Context, sourceId: SourceId) {
        if (sourceId == SourceId.NHENTAI) return
        val appCtx = context.applicationContext
        val state = stateFor(sourceId, appCtx)
        val tabIdx = state.selectedTabIndex.coerceIn(0, 3)
        val tab = state.tabCache(tabIdx)
        if (tab.hasLoadedOnce && (tab.items.isNotEmpty() || tab.promoteSections.isNotEmpty())) return

        val key = "prewarm_${sourceId.dbKey}_$tabIdx"
        val existing = inFlightPrewarms[key]
        if (existing != null && existing.isActive) return

        val deferred = viewModelScope.async(Dispatchers.IO) {
            runCatching {
                when (sourceId) {
                    SourceId.JMCOMIC -> {
                        JmNetwork.ensureInit(appCtx)
                        val sig = buildDefaultSignature(appCtx, sourceId, state, tabIdx)
                        if (tabIdx == 0) {
                            val secs = JmApiClient.fetchPromoteSections(appCtx).getOrNull().orEmpty()
                            if (secs.isNotEmpty()) {
                                withContext(Dispatchers.Main) {
                                    if (!tab.hasLoadedOnce) {
                                        tab.promoteSections = secs
                                        tab.items.clear()
                                        val seen = HashSet<String>()
                                        secs.forEach { s -> s.items.forEach { if (seen.add(it.key.compositeId)) tab.items.add(it) } }
                                        tab.hasNextPage = false
                                        tab.hasLoadedOnce = true
                                        tab.lastLoadSignature = sig
                                        tab.recordFirstPageSnapshot()
                                    }
                                }
                            }
                        } else {
                            val page = when (tabIdx) {
                                1 -> JmApiClient.fetchCategoryFilter(appCtx, 1, state.jmSelectedCategory, "").getOrNull()
                                2 -> JmApiClient.fetchCategoryFilter(appCtx, 1, state.jmSelectedCategory, state.jmRankSort).getOrNull()
                                else -> {
                                    val periods = JmApiClient.fetchWeekPeriods(appCtx).getOrNull().orEmpty()
                                    val pid = state.jmSelectedWeekId.ifBlank { periods.firstOrNull()?.id.orEmpty() }
                                    if (pid.isNotBlank()) {
                                        withContext(Dispatchers.Main) {
                                            if (state.jmWeekPeriods.isEmpty()) state.jmWeekPeriods = periods
                                            if (state.jmSelectedWeekId.isBlank()) state.jmSelectedWeekId = pid
                                        }
                                        JmApiClient.fetchWeekFilter(appCtx, pid, state.jmWeekType, 1).getOrNull()
                                    } else null
                                }
                            }
                            if (page != null && page.items.isNotEmpty()) {
                                val updatedSig = buildDefaultSignature(appCtx, sourceId, state, tabIdx)
                                withContext(Dispatchers.Main) {
                                    if (!tab.hasLoadedOnce) {
                                        tab.items.clear()
                                        val seen = HashSet<String>()
                                        page.items.forEach { if (seen.add(it.key.compositeId)) tab.items.add(it) }
                                        tab.hasNextPage = page.hasNextPage
                                        tab.nextPageNumber = page.nextPageNumber
                                        tab.nextCursor = page.nextCursor
                                        tab.hasLoadedOnce = true
                                        tab.lastLoadSignature = updatedSig
                                        tab.recordFirstPageSnapshot()
                                    }
                                }
                            }
                        }
                    }
                    SourceId.EHENTAI -> {
                        EhCookieStore.ensureInit(appCtx)
                        val feedType = when (tabIdx) {
                            0 -> EhFeedType.FRONT
                            1 -> EhFeedType.POPULAR
                            2 -> EhFeedType.TOPLIST
                            else -> EhFeedType.WATCHED
                        }
                        if (feedType == EhFeedType.WATCHED && !EhCookieStore.isLoggedIn(appCtx)) return@runCatching
                        val sig = buildDefaultSignature(appCtx, sourceId, state, tabIdx)
                        val page = EhApiClient.fetchFeed(
                            context = appCtx,
                            feedType = feedType,
                            query = "",
                            fCatsExclusionMask = state.ehFCatsMask,
                            advParams = state.ehAdvParams,
                            nextCursor = null,
                            toplistType = state.ehToplistType,
                            toplistPageZeroBased = 0
                        ).getOrNull()
                        if (page != null && page.items.isNotEmpty()) {
                            withContext(Dispatchers.Main) {
                                if (!tab.hasLoadedOnce) {
                                    tab.items.clear()
                                    val seen = HashSet<String>()
                                    page.items.forEach { if (seen.add(it.key.compositeId)) tab.items.add(it) }
                                    tab.hasNextPage = page.hasNextPage
                                    tab.nextPageNumber = page.nextPageNumber
                                    tab.nextCursor = page.nextCursor
                                    tab.hasLoadedOnce = true
                                    tab.lastLoadSignature = sig
                                    tab.recordFirstPageSnapshot()
                                }
                            }
                        }
                    }
                    SourceId.NHENTAI -> Unit
                }
            }
            Unit
        }
        inFlightPrewarms[key] = deferred
        deferred.invokeOnCompletion { inFlightPrewarms.remove(key, deferred) }
    }

    private fun buildDefaultSignature(
        context: Context,
        sourceId: SourceId,
        state: SourceFeedCacheState,
        tabIdx: Int
    ): String {
        val ehUseEx = EhCookieStore.session.value.useExHentai
        val jmHost = if (sourceId == SourceId.JMCOMIC) JmNetwork.activeApiHost else ""
        return "${sourceId.dbKey}||$tabIdx|${state.jmSelectedCategory}|" +
            "${state.jmRankSort}|${state.jmSearchSort}|${state.jmSelectedWeekId}|${state.jmWeekType}|" +
            "${state.ehFCatsMask}|${state.ehAdvParams}|${state.ehToplistType}|$ehUseEx|$jmHost"
    }
}
