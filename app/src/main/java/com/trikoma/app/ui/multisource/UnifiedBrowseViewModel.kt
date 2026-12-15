package com.trikoma.app.ui.multisource

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.trikoma.app.sources.core.SourceId
import com.trikoma.app.sources.core.UnifiedGallerySummary
import com.trikoma.app.sources.core.UnifiedPromoteSection
import com.trikoma.app.sources.eh.EhAdvSearchParams
import com.trikoma.app.sources.jm.JmCategoryOption
import com.trikoma.app.sources.jm.JmWeekPeriod

/**
 * 按站点隔离的发现页状态缓存（Activity 级 ViewModel）：
 * 侧边栏在 nHentai / E-Hentai / JMComic 之间反复切换时，保留各源已加载的列表、楼层、Tab、筛选与游标，
 * 实现零重载秒切。
 */
@Stable
class SourceFeedCacheState {
    val items = mutableStateListOf<UnifiedGallerySummary>()
    var promoteSections by mutableStateOf<List<UnifiedPromoteSection>>(emptyList())
    var selectedTabIndex by mutableIntStateOf(0)
    var hasLoadedOnce by mutableStateOf(false)
    var hasNextPage by mutableStateOf(false)
    var nextPageNumber by mutableIntStateOf(1)
    var nextCursor by mutableStateOf<String?>(null)
    var lastLoadSignature by mutableStateOf("")

    // JM 专属状态
    var jmCategories by mutableStateOf<List<JmCategoryOption>>(emptyList())
    var jmSelectedCategory by mutableStateOf("0")
    var jmRankSort by mutableStateOf("mv")
    var jmSearchSort by mutableStateOf("mr")
    var jmWeekPeriods by mutableStateOf<List<JmWeekPeriod>>(emptyList())
    var jmSelectedWeekId by mutableStateOf("")
    var jmWeekType by mutableStateOf("hanman")

    // EH 专属状态
    var ehFCatsMask by mutableIntStateOf(0)
    var ehAdvParams by mutableStateOf(EhAdvSearchParams())
    var ehToplistType by mutableStateOf("15")

    /**
     * 限制单源发现页内存列表上限（最多保留 600 条），防止长会话无限滚动堆积数千个对象。
     */
    fun trimToWindow(maxItems: Int = 600) {
        if (items.size > maxItems) {
            items.removeRange(0, items.size - maxItems)
        }
    }
}

class UnifiedBrowseViewModel : ViewModel() {
    private val caches = HashMap<SourceId, SourceFeedCacheState>()

    fun stateFor(sourceId: SourceId): SourceFeedCacheState =
        caches.getOrPut(sourceId) { SourceFeedCacheState() }

    /**
     * 切源或低内存时裁剪非活跃站点的超长列表缓存，保留首屏 40 条以兼顾秒切与低内存占用。
     */
    fun trimInactiveSources(activeSource: SourceId) {
        caches.forEach { (sid, st) ->
            if (sid != activeSource && st.items.size > 40) {
                st.items.removeRange(40, st.items.size)
            }
        }
    }
}
