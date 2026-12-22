package com.trikoma.app.ui.navigation

import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.serialization.NavKeySerializer
import androidx.savedstate.compose.serialization.serializers.MutableStateSerializer
import com.trikoma.app.api.InspectorV3
import com.trikoma.app.api.components.GenericGallery
import com.trikoma.app.api.components.Ranges
import com.trikoma.app.api.components.Tag
import com.trikoma.app.files.GalleryFolder
import com.trikoma.app.sources.core.SourceId
import com.trikoma.app.sources.core.UnifiedGalleryDetail
import com.trikoma.app.sources.core.UnifiedGallerySummary
import kotlinx.serialization.Serializable

/**
 * Type-safe Navigation 3 keys for NClientV3's adaptive single-shell experience.
 */
@Serializable
sealed interface NClientRoute : NavKey {
    @Serializable
    data class BrowseRoute(
        val transferKey: String? = null,
        val query: String? = null
    ) : NClientRoute

    @Serializable
    data object FavoritesRoute : NClientRoute

    @Serializable
    data object DownloadsRoute : NClientRoute

    @Serializable
    data object SettingsRoute : NClientRoute

    @Serializable
    data class GalleryDetailRoute(
        val galleryId: Int,
        val isLocal: Boolean = false,
        val localFolderPath: String? = null,
        val initialZoomPage: Int = 0,
        val isUnknown: Boolean = false,
        val transferKey: String? = null
    ) : NClientRoute

    @Serializable
    data class SearchRoute(val initialQuery: String = "") : NClientRoute

    @Serializable
    data class TagFilterRoute(val initialTab: Int = 0) : NClientRoute

    @Serializable
    data object RandomRoute : NClientRoute

    @Serializable
    data object HistoryRoute : NClientRoute

    @Serializable
    data class SettingsSubRoute(val section: Int) : NClientRoute

    @Serializable
    data class ReaderRoute(
        val galleryId: Int,
        val initialPageOneBased: Int = 1,
        val isLocal: Boolean = false,
        val localFolderPath: String? = null,
        val transferKey: String? = null,
        val folderKey: String? = null
    ) : NClientRoute

    // --- TriKoma 统一多源路由（JMComic / E-Hentai / ExHentai & 跨源账号中心）---
    @Serializable
    data class UnifiedAccountHubRoute(val focusSource: String = "") : NClientRoute

    @Serializable
    data class UnifiedSearchBrowseRoute(
        val sourceId: String,
        val query: String = "",
        val title: String = ""
    ) : NClientRoute

    @Serializable
    data class UnifiedDetailRoute(
        val sourceId: String,
        val galleryId: String,
        val token: String = "",
        val isLocal: Boolean = false,
        val localFolderPath: String? = null,
        val transferKey: String? = null,
        val ehForceEx: Boolean? = null,
        val jmIsPhotoLink: Boolean = false
    ) : NClientRoute

    @Serializable
    data class UnifiedReaderRoute(
        val sourceId: String,
        val galleryId: String,
        val token: String = "",
        val chapterId: String = "",
        val initialPageZeroBased: Int = 0,
        val isLocal: Boolean = false,
        val localFolderPath: String? = null,
        val transferKey: String? = null,
        val ehForceEx: Boolean? = null
    ) : NClientRoute

    @Serializable
    data class UnifiedCommentsRoute(
        val sourceId: String,
        val galleryId: String,
        val token: String = "",
        val title: String = "",
        val ehForceEx: Boolean? = null
    ) : NClientRoute
}

data class SearchNavPayload(
    val query: String,
    val advanced: Boolean,
    val tags: ArrayList<Tag>,
    val ranges: Ranges?
)

/**
 * In-memory LRU transfer cache for non-serializable Java Parcelable models
 * so Navigation 3 keys stay lightweight and @Serializable.
 */
object NavTransferCache {
    private val galleries = LruCache<String, GenericGallery>(24)
    private val folders = LruCache<String, GalleryFolder>(12)
    private val inspectors = LruCache<String, InspectorV3>(10)
    private val tags = LruCache<String, Tag>(12)
    private val searchPayloads = LruCache<String, SearchNavPayload>(10)
    private val unifiedSummaries = LruCache<String, UnifiedGallerySummary>(24)
    private val unifiedDetails = LruCache<String, UnifiedGalleryDetail>(12)
    private var counter = 0L

    fun trim(aggressive: Boolean) {
        if (aggressive) {
            galleries.trimToSize(6)
            folders.trimToSize(4)
            inspectors.trimToSize(4)
            tags.trimToSize(4)
            searchPayloads.trimToSize(4)
            unifiedSummaries.trimToSize(6)
            unifiedDetails.trimToSize(4)
        } else {
            galleries.trimToSize(12)
            folders.trimToSize(6)
            inspectors.trimToSize(6)
            unifiedSummaries.trimToSize(12)
            unifiedDetails.trimToSize(6)
        }
    }

    @Synchronized
    private fun nextKey(prefix: String): String = "${prefix}_${++counter}"

    fun putGallery(gallery: GenericGallery): String {
        val key = nextKey("gal")
        galleries.put(key, gallery)
        return key
    }

    fun getGallery(key: String?): GenericGallery? = key?.let { galleries.get(it) }

    fun putFolder(folder: GalleryFolder): String {
        val key = nextKey("dir")
        folders.put(key, folder)
        return key
    }

    fun getFolder(key: String?): GalleryFolder? = key?.let { folders.get(it) }

    fun putInspector(inspector: InspectorV3): String {
        val key = nextKey("insp")
        inspectors.put(key, inspector)
        return key
    }

    fun getInspector(key: String?): InspectorV3? = key?.let { inspectors.get(it) }

    fun putTag(tag: Tag): String {
        val key = nextKey("tag")
        tags.put(key, tag)
        return key
    }

    fun getTag(key: String?): Tag? = key?.let { tags.get(it) }

    fun putSearch(payload: SearchNavPayload): String {
        val key = nextKey("search")
        searchPayloads.put(key, payload)
        return key
    }

    fun getSearch(key: String?): SearchNavPayload? = key?.let { searchPayloads.get(it) }

    fun putUnifiedSummary(summary: UnifiedGallerySummary): String {
        val key = nextKey("usum")
        unifiedSummaries.put(key, summary)
        return key
    }

    fun getUnifiedSummary(key: String?): UnifiedGallerySummary? = key?.let { unifiedSummaries.get(it) }

    fun putUnifiedDetail(detail: UnifiedGalleryDetail): String {
        val key = nextKey("udet")
        unifiedDetails.put(key, detail)
        return key
    }

    fun getUnifiedDetail(key: String?): UnifiedGalleryDetail? = key?.let { unifiedDetails.get(it) }

    fun hasKey(key: String?): Boolean {
        if (key.isNullOrBlank()) return false
        return galleries.get(key) != null ||
            folders.get(key) != null ||
            inspectors.get(key) != null ||
            tags.get(key) != null ||
            searchPayloads.get(key) != null ||
            unifiedSummaries.get(key) != null ||
            unifiedDetails.get(key) != null
    }
}

private val CURRENT_PROCESS_SESSION_ID: String = java.util.UUID.randomUUID().toString()

/**
 * Creates a multi-back-stack Navigation 3 state holder that survives configuration changes
 * (rotation / theme / split screen) while resetting cleanly to root after process death so
 * transient search routes with expired in-memory transfer keys can never hijack the home screen.
 */
@Composable
fun rememberNavigationState(
    startRoute: NavKey,
    topLevelRoutes: Set<NavKey>
): NavigationState {
    var savedProcessSessionId by rememberSaveable { mutableStateOf(CURRENT_PROCESS_SESSION_ID) }
    val topLevelRoute = rememberSerializable(
        startRoute, topLevelRoutes,
        serializer = MutableStateSerializer(NavKeySerializer())
    ) {
        mutableStateOf(startRoute)
    }

    val backStacks = topLevelRoutes.associateWith { key -> rememberNavBackStack(key) }

    // 进程被系统回收/用户清理后台后若系统恢复了 SavedInstanceState：
    // 自动把导航栈重置回干净的首页根路由，杜绝旧搜索子页残留变成主页面
    if (savedProcessSessionId != CURRENT_PROCESS_SESSION_ID) {
        topLevelRoute.value = startRoute
        backStacks.forEach { (rootKey, stack) ->
            while (stack.size > 1) {
                stack.removeLastOrNull()
            }
            if (stack.isEmpty() || stack.firstOrNull() != rootKey) {
                stack.clear()
                stack.add(rootKey)
            }
        }
        savedProcessSessionId = CURRENT_PROCESS_SESSION_ID
    }

    return remember(startRoute, topLevelRoutes) {
        NavigationState(
            startRoute = startRoute,
            topLevelRoute = topLevelRoute,
            backStacks = backStacks
        )
    }
}

class NavigationState(
    val startRoute: NavKey,
    topLevelRoute: MutableState<NavKey>,
    val backStacks: Map<NavKey, NavBackStack<NavKey>>
) {
    var topLevelRoute: NavKey by topLevelRoute

    /** 记录用户跨一级频道的访问顺序，确保按返回键逐层回退而不是误退出 App */
    val tabHistory: SnapshotStateList<NavKey> = SnapshotStateList<NavKey>().apply {
        add(startRoute)
    }

    val stacksInUse: List<NavKey>
        get() = if (topLevelRoute == startRoute) {
            listOf(startRoute)
        } else {
            listOf(startRoute, topLevelRoute)
        }

    val currentStack: NavBackStack<NavKey>
        get() = backStacks[topLevelRoute] ?: backStacks.getValue(startRoute)

    val isAtTrueRoot: Boolean
        get() = topLevelRoute == startRoute && currentStack.size <= 1
}

@Composable
fun NavigationState.toEntries(
    entryProvider: (NavKey) -> NavEntry<NavKey>
): SnapshotStateList<NavEntry<NavKey>> {
    val decoratedEntries = backStacks.mapValues { (_, stack) ->
        val saveableDecorator = rememberSaveableStateHolderNavEntryDecorator<NavKey>()
        val viewModelDecorator = rememberViewModelStoreNavEntryDecorator<NavKey>()
        val decorators = remember(saveableDecorator, viewModelDecorator) {
            listOf(saveableDecorator, viewModelDecorator)
        }
        rememberDecoratedNavEntries(
            backStack = stack,
            entryDecorators = decorators,
            entryProvider = entryProvider
        )
    }

    val activeStacks = stacksInUse
    return remember(activeStacks, decoratedEntries) {
        val list = SnapshotStateList<NavEntry<NavKey>>()
        for (stackKey in activeStacks) {
            decoratedEntries[stackKey]?.let { list.addAll(it) }
        }
        list
    }
}

class Navigator(val state: NavigationState) {
    fun navigate(route: NavKey) {
        if (route in state.backStacks.keys) {
            if (state.topLevelRoute == route) {
                // Re-tapping active tab pops nested detail/search screens back to tab root
                val stack = state.backStacks[route] ?: return
                while (stack.size > 1) {
                    stack.removeLastOrNull()
                }
            } else {
                state.topLevelRoute = route
                state.tabHistory.remove(route)
                state.tabHistory.add(route)
            }
        } else {
            val stack = state.backStacks[state.topLevelRoute] ?: return
            if (stack.lastOrNull() == route) return
            stack.add(route)
        }
    }

    fun replaceTop(route: NavKey) {
        val stack = state.backStacks[state.topLevelRoute] ?: return
        if (stack.size > 1) {
            stack.removeLastOrNull()
        }
        stack.add(route)
    }

    /**
     * 侧边栏一级工具页导航：允许从设置进入账号中心等合理子级保留返回层级，仅在同一组独立工具页之间平级切换时去重。
     */
    fun navigateDrawerDestination(route: NavKey) {
        if (route in state.backStacks.keys) {
            navigate(route)
            return
        }
        val stack = state.backStacks[state.topLevelRoute] ?: return
        val top = stack.lastOrNull()
        if (top == route) return
        if (stack.size > 1 && isDrawerToolRoute(top) && top != NClientRoute.SettingsRoute) {
            stack.removeLastOrNull()
        }
        stack.add(route)
    }

    private fun isDrawerToolRoute(route: NavKey?): Boolean = when (route) {
        is NClientRoute.SettingsRoute,
        is NClientRoute.SettingsSubRoute,
        is NClientRoute.RandomRoute,
        is NClientRoute.TagFilterRoute,
        is NClientRoute.HistoryRoute,
        is NClientRoute.UnifiedAccountHubRoute -> true
        else -> false
    }

    /**
     * 逐层安全返回：
     * 1. 先弹出当前频道内的子页；
     * 2. 若已在非首频道根部，沿 tabHistory 回退到上一个频道（最终回到发现页）；
     * 3. 仅当已处于发现页最顶层时返回 false，由 Activity 触发“再按一次退出”保护。
     */
    fun goBack(): Boolean {
        val currentStack = state.backStacks[state.topLevelRoute] ?: return false
        if (currentStack.size > 1) {
            currentStack.removeLastOrNull()
            return true
        }
        if (state.topLevelRoute != state.startRoute) {
            state.tabHistory.remove(state.topLevelRoute)
            val prevTab = state.tabHistory.lastOrNull()?.takeIf { it in state.backStacks.keys } ?: state.startRoute
            state.topLevelRoute = prevTab
            return true
        }
        return false
    }
}
