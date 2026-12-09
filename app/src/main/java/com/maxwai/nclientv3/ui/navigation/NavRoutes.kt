package com.maxwai.nclientv3.ui.navigation

import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.maxwai.nclientv3.api.InspectorV3
import com.maxwai.nclientv3.api.components.GenericGallery
import com.maxwai.nclientv3.api.components.Ranges
import com.maxwai.nclientv3.api.components.Tag
import com.maxwai.nclientv3.files.GalleryFolder
import kotlinx.serialization.Serializable

/**
 * Type-safe Navigation 3 keys for NClientV3's adaptive single-shell experience.
 */
@Serializable
sealed interface NClientRoute : NavKey {
    @Serializable
    data class BrowseRoute(val transferKey: String? = null) : NClientRoute

    @Serializable
    data object FavoritesRoute : NClientRoute

    @Serializable
    data object DownloadsRoute : NClientRoute

    @Serializable
    data object ExploreRoute : NClientRoute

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
    data class CommentsRoute(val galleryId: Int) : NClientRoute

    @Serializable
    data object SearchRoute : NClientRoute

    @Serializable
    data class TagFilterRoute(val initialTab: Int = 0) : NClientRoute

    @Serializable
    data object RandomRoute : NClientRoute

    @Serializable
    data object StatusViewerRoute : NClientRoute

    @Serializable
    data object StatusManagerRoute : NClientRoute

    @Serializable
    data object BookmarksRoute : NClientRoute

    @Serializable
    data object HistoryRoute : NClientRoute

    @Serializable
    data object RecordsRoute : NClientRoute

    @Serializable
    data class SettingsSubRoute(val section: Int) : NClientRoute

    @Serializable
    data class ApiKeyRoute(val autoReturnOnSuccess: Boolean = false) : NClientRoute

    @Serializable
    data class ReaderRoute(
        val galleryId: Int,
        val initialPageOneBased: Int = 1,
        val isLocal: Boolean = false,
        val localFolderPath: String? = null,
        val transferKey: String? = null,
        val folderKey: String? = null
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
    private var counter = 0L

    fun trim(aggressive: Boolean) {
        if (aggressive) {
            galleries.trimToSize(6)
            folders.trimToSize(4)
            inspectors.trimToSize(4)
            tags.trimToSize(4)
            searchPayloads.trimToSize(4)
        } else {
            galleries.trimToSize(12)
            folders.trimToSize(6)
            inspectors.trimToSize(6)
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
}

/**
 * Creates a multi-back-stack Navigation 3 state holder that survives configuration changes and process death.
 */
@Composable
fun rememberNavigationState(
    startRoute: NavKey,
    topLevelRoutes: Set<NavKey>
): NavigationState {
    val topLevelRoute = rememberSerializable(
        startRoute, topLevelRoutes,
        serializer = MutableStateSerializer(NavKeySerializer())
    ) {
        mutableStateOf(startRoute)
    }

    val backStacks = topLevelRoutes.associateWith { key -> rememberNavBackStack(key) }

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

    val stacksInUse: List<NavKey>
        get() = if (topLevelRoute == startRoute) {
            listOf(startRoute)
        } else {
            listOf(startRoute, topLevelRoute)
        }

    val currentStack: NavBackStack<NavKey>
        get() = backStacks[topLevelRoute] ?: backStacks.getValue(startRoute)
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

    fun goBack() {
        val currentStack = state.backStacks[state.topLevelRoute] ?: return
        val currentRoute = currentStack.lastOrNull()
        if (currentRoute == state.topLevelRoute) {
            if (state.topLevelRoute != state.startRoute) {
                state.topLevelRoute = state.startRoute
            }
        } else {
            currentStack.removeLastOrNull()
        }
    }
}
