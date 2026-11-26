package com.maxwai.nclientv3.ui.browse

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import com.maxwai.nclientv3.R
import com.maxwai.nclientv3.api.InspectorV3
import com.maxwai.nclientv3.api.SimpleGallery
import com.maxwai.nclientv3.api.components.Gallery
import com.maxwai.nclientv3.api.components.GenericGallery
import com.maxwai.nclientv3.api.components.Ranges
import com.maxwai.nclientv3.api.components.Tag
import com.maxwai.nclientv3.api.enums.ApiRequestType
import com.maxwai.nclientv3.api.enums.Language
import com.maxwai.nclientv3.api.enums.SortType
import com.maxwai.nclientv3.api.enums.SpecialTagIds
import com.maxwai.nclientv3.api.enums.TagStatus
import com.maxwai.nclientv3.api.enums.TagType
import com.maxwai.nclientv3.async.database.Queries
import com.maxwai.nclientv3.async.downloader.DownloadGalleryV2
import com.maxwai.nclientv3.settings.AuthStore
import com.maxwai.nclientv3.settings.Global
import com.maxwai.nclientv3.settings.TagV2
import com.maxwai.nclientv3.ui.navigation.NavTransferCache
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

enum class BrowseMode {
    UNKNOWN, NORMAL, TAG, FAVORITE, SEARCH, BOOKMARK, ID
}

enum class HomeLayoutMode {
    WATERFALL, COMPACT_GRID, RICH_LIST
}

data class BrowseUiState(
    val mode: BrowseMode = BrowseMode.NORMAL,
    val title: String = "",
    val galleries: List<SimpleGallery> = emptyList(),
    val statusColors: Map<Int, Int> = emptyMap(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val currentPage: Int = 1,
    val totalPages: Int = 1,
    val sortType: SortType = Global.getSortType(),
    val language: Language = Global.getOnlyLanguage(),
    val tagStatus: TagStatus? = null,
    val canManageTag: Boolean = false,
    val errorMessage: String? = null,
    val isEmptyResult: Boolean = false,
    val favoriteQuery: String = "",
    val avoidedTagsQuery: String = TagV2.getAvoidedTags(),
    val pendingOpenGallery: Gallery? = null,
    val layoutMode: HomeLayoutMode = HomeLayoutMode.WATERFALL,
    val quickSearchQuery: String = ""
)

class BrowseViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val prefs = appContext.getSharedPreferences("Settings", android.content.Context.MODE_PRIVATE)
    private val initialLayout = prefs.getString("home_layout_mode", HomeLayoutMode.WATERFALL.name)
        ?.let { runCatching { HomeLayoutMode.valueOf(it) }.getOrNull() }
        ?: HomeLayoutMode.WATERFALL
    private val _uiState = MutableStateFlow(BrowseUiState(layoutMode = initialLayout))
    val uiState: StateFlow<BrowseUiState> = _uiState.asStateFlow()

    private var inspector: InspectorV3? = null
    private var initialized = false

    fun initializeFromIntentIfNeeded(
        intent: Intent?,
        transferKey: String?,
        forceReinit: Boolean = false
    ) {
        if (initialized && !forceReinit && transferKey == null) return
        initialized = true

        val searchPayload = NavTransferCache.getSearch(transferKey)
        val cachedTag = NavTransferCache.getTag(transferKey)
        val cachedInspector = NavTransferCache.getInspector(transferKey)

        when {
            searchPayload != null -> {
                if (!tryOpenId(searchPayload.query)) {
                    val tagSet = if (searchPayload.advanced) {
                        searchPayload.tags.filterTo(HashSet()) { it.status == TagStatus.ACCEPTED }
                    } else null
                    inspector = InspectorV3.searchInspector(
                        appContext,
                        searchPayload.query.trim(),
                        tagSet,
                        1,
                        Global.getSortType(),
                        searchPayload.ranges,
                        resetResponse
                    )
                    _uiState.update {
                        it.copy(
                            mode = BrowseMode.SEARCH,
                            title = inspector?.searchTitle ?: searchPayload.query
                        )
                    }
                    startCurrentInspector()
                }
            }
            cachedTag != null -> {
                inspector = InspectorV3.tagInspector(
                    appContext,
                    cachedTag,
                    1,
                    Global.getSortType(),
                    resetResponse
                )
                _uiState.update {
                    it.copy(
                        mode = BrowseMode.TAG,
                        title = cachedTag.name,
                        canManageTag = cachedTag.id > 0,
                        tagStatus = cachedTag.status
                    )
                }
                startCurrentInspector()
            }
            cachedInspector != null -> {
                useExistingInspector(cachedInspector)
            }
            intent != null -> {
                selectStartModeFromIntent(intent)
            }
            else -> {
                useNormalMode()
                startCurrentInspector()
            }
        }
    }

    private fun selectStartModeFromIntent(intent: Intent) {
        val pkg = appContext.packageName
        val data = intent.data
        when {
            intent.getBooleanExtra("$pkg.ISBYTAG", false) -> {
                val tag = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra("$pkg.TAG", Tag::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra("$pkg.TAG")
                }
                if (tag != null) {
                    inspector = InspectorV3.tagInspector(appContext, tag, 1, Global.getSortType(), resetResponse)
                    _uiState.update {
                        it.copy(
                            mode = BrowseMode.TAG,
                            title = tag.name,
                            canManageTag = tag.id > 0,
                            tagStatus = tag.status
                        )
                    }
                    startCurrentInspector()
                } else {
                    useNormalMode()
                    startCurrentInspector()
                }
            }
            intent.getBooleanExtra("$pkg.SEARCHMODE", false) -> {
                val query = intent.getStringExtra("$pkg.QUERY").orEmpty()
                if (!tryOpenId(query)) {
                    val advanced = intent.getBooleanExtra("$pkg.ADVANCED", false)
                    @Suppress("DEPRECATION")
                    val tagList = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableArrayListExtra("$pkg.TAGS", Tag::class.java)
                    } else {
                        intent.getParcelableArrayListExtra("$pkg.TAGS")
                    }
                    val ranges = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra("$pkg.RANGES", Ranges::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra("$pkg.RANGES")
                    }
                    val tags = if (advanced && tagList != null) HashSet(tagList) else null
                    inspector = InspectorV3.searchInspector(
                        appContext,
                        query.trim(),
                        tags,
                        1,
                        Global.getSortType(),
                        ranges,
                        resetResponse
                    )
                    _uiState.update {
                        it.copy(
                            mode = BrowseMode.SEARCH,
                            title = inspector?.searchTitle ?: query
                        )
                    }
                    startCurrentInspector()
                }
            }
            intent.getBooleanExtra("$pkg.FAVORITE", false) -> {
                useFavoriteMode(1, null)
                startCurrentInspector()
            }
            intent.getBooleanExtra("$pkg.BYBOOKMARK", false) -> {
                val bmInspector = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra("$pkg.INSPECTOR", InspectorV3::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra("$pkg.INSPECTOR")
                }
                if (bmInspector != null) {
                    useExistingInspector(bmInspector)
                } else {
                    useNormalMode()
                    startCurrentInspector()
                }
            }
            data != null -> {
                manageDataStart(data)
            }
            else -> {
                useNormalMode()
                startCurrentInspector()
            }
        }
    }

    private fun useExistingInspector(insp: InspectorV3) {
        insp.initialize(appContext, resetResponse)
        inspector = insp
        val mode = when (insp.requestType) {
            ApiRequestType.BYTAG -> BrowseMode.TAG
            ApiRequestType.BYALL -> BrowseMode.NORMAL
            ApiRequestType.BYSEARCH -> BrowseMode.SEARCH
            ApiRequestType.FAVORITE -> BrowseMode.FAVORITE
            else -> BrowseMode.BOOKMARK
        }
        val title = when (mode) {
            BrowseMode.FAVORITE -> appContext.getString(R.string.favorite_online_manga)
            BrowseMode.SEARCH -> insp.searchTitle
            BrowseMode.TAG -> insp.tag?.name ?: appContext.getString(R.string.app_name)
            else -> appContext.getString(R.string.app_name)
        }
        _uiState.update {
            it.copy(
                mode = mode,
                title = title,
                canManageTag = mode == BrowseMode.TAG && (insp.tag?.id ?: -1) > 0,
                tagStatus = insp.tag?.status
            )
        }
        startCurrentInspector()
    }

    private fun useNormalMode() {
        inspector = InspectorV3.basicInspector(appContext, 1, resetResponse)
        _uiState.update {
            it.copy(
                mode = BrowseMode.NORMAL,
                title = appContext.getString(R.string.app_name),
                canManageTag = false,
                tagStatus = null,
                sortType = Global.getSortType(),
                language = Global.getOnlyLanguage()
            )
        }
    }

    private fun useFavoriteMode(page: Int, query: String?) {
        inspector = InspectorV3.favoriteInspector(appContext, query, page, resetResponse)
        _uiState.update {
            it.copy(
                mode = BrowseMode.FAVORITE,
                title = if (query.isNullOrBlank()) appContext.getString(R.string.favorite_online_manga) else query,
                favoriteQuery = query.orEmpty(),
                canManageTag = false
            )
        }
    }

    fun switchToOnlineFavorites() {
        useFavoriteMode(1, null)
        startCurrentInspector()
    }

    fun switchToNormalHome() {
        useNormalMode()
        _uiState.update { it.copy(quickSearchQuery = "") }
        startCurrentInspector()
    }

    fun updateLayoutMode(mode: HomeLayoutMode) {
        prefs.edit().putString("home_layout_mode", mode.name).apply()
        _uiState.update { it.copy(layoutMode = mode) }
    }

    fun cycleLayoutMode() {
        val next = when (_uiState.value.layoutMode) {
            HomeLayoutMode.WATERFALL -> HomeLayoutMode.COMPACT_GRID
            HomeLayoutMode.COMPACT_GRID -> HomeLayoutMode.RICH_LIST
            HomeLayoutMode.RICH_LIST -> HomeLayoutMode.WATERFALL
        }
        updateLayoutMode(next)
    }

    fun quickSearch(rawQuery: String) {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) {
            switchToNormalHome()
            return
        }
        _uiState.update { it.copy(quickSearchQuery = trimmed) }
        val normalizedId = trimmed.removePrefix("#")
        if (tryOpenId(normalizedId)) return
        inspector = InspectorV3.searchInspector(
            appContext,
            trimmed,
            null,
            1,
            Global.getSortType(),
            null,
            resetResponse
        )
        _uiState.update {
            it.copy(
                mode = BrowseMode.SEARCH,
                title = trimmed
            )
        }
        startCurrentInspector()
    }

    fun resetFilters() {
        Global.updateSortType(appContext, SortType.RECENT_ALL_TIME)
        Global.updateOnlyLanguage(appContext, Language.ALL)
        switchToNormalHome()
    }

    private fun tryOpenId(query: String): Boolean {
        val id = query.trim().toIntOrNull() ?: return false
        inspector = InspectorV3.galleryInspector(appContext, id, singleGalleryResponse)
        _uiState.update { it.copy(mode = BrowseMode.ID, title = "#$id") }
        startCurrentInspector()
        return true
    }

    private fun manageDataStart(data: Uri) {
        val segments = data.pathSegments
        if (segments.isEmpty()) {
            useNormalMode()
            startCurrentInspector()
            return
        }
        val tagType = TagType.typeByName(segments[0])
        if (tagType != TagType.UNKNOWN && segments.size >= 2) {
            val tagName = segments[1]
            val tag = Queries.TagTable.getTagFromTagName(tagName)
                ?: Tag(tagName, -1, SpecialTagIds.INVALID_ID.toInt(), tagType, TagStatus.DEFAULT)
            val sortType = if (segments.size >= 3) SortType.findFromAddition(segments[2]) else SortType.RECENT_ALL_TIME
            inspector = InspectorV3.tagInspector(appContext, tag, 1, sortType, resetResponse)
            _uiState.update {
                it.copy(
                    mode = BrowseMode.TAG,
                    title = tag.name,
                    canManageTag = tag.id > 0,
                    tagStatus = tag.status
                )
            }
            startCurrentInspector()
        } else {
            val query = data.getQueryParameter("q")
            val page = data.getQueryParameter("page")?.toIntOrNull() ?: 1
            val favorite = segments[0] == "favorites"
            if (favorite) {
                useFavoriteMode(page, query)
            } else {
                val sort = SortType.findFromAddition(data.getQueryParameter("sort"))
                inspector = InspectorV3.searchInspector(appContext, query, null, page, sort, null, resetResponse)
                _uiState.update {
                    it.copy(
                        mode = BrowseMode.SEARCH,
                        title = inspector?.searchTitle ?: query.orEmpty()
                    )
                }
            }
            startCurrentInspector()
        }
    }

    fun refresh() {
        val current = inspector ?: run {
            useNormalMode()
            inspector
        } ?: return
        val cloned = current.cloneInspector(appContext, resetResponse)
        cloned.page = 1
        inspector = cloned
        cloned.start()
    }

    fun loadPage(page: Int) {
        val current = inspector ?: return
        val cloned = current.cloneInspector(appContext, resetResponse)
        cloned.page = page.coerceAtLeast(1)
        inspector = cloned
        cloned.start()
    }

    fun loadNextPageIfNeeded() {
        val state = _uiState.value
        if (state.mode == BrowseMode.ID) return
        if (state.isLoading || state.isLoadingMore) return
        if (state.currentPage >= state.totalPages) return
        val current = inspector ?: return
        _uiState.update { it.copy(isLoadingMore = true) }
        val cloned = current.cloneInspector(appContext, appendResponse)
        cloned.page = current.page + 1
        inspector = cloned
        cloned.start()
    }

    fun updateSortType(sortType: SortType) {
        Global.updateSortType(appContext, sortType)
        _uiState.update { it.copy(sortType = sortType, galleries = emptyList(), isLoading = true, isEmptyResult = false, errorMessage = null) }
        val current = inspector ?: return
        val cloned = current.cloneInspector(appContext, resetResponse)
        cloned.setSortType(sortType)
        inspector = cloned
        cloned.start()
    }

    fun updateLanguage(language: Language) {
        Global.updateOnlyLanguage(appContext, language)
        _uiState.update { it.copy(language = language, galleries = emptyList(), isLoading = true, isEmptyResult = false, errorMessage = null) }
        useNormalMode()
        startCurrentInspector()
    }

    fun searchOnlineFavorites(query: String) {
        useFavoriteMode(1, query)
        startCurrentInspector()
    }

    fun openRandomOnlineFavorite() {
        val randomInsp = InspectorV3.randomInspector(appContext, singleGalleryResponse, true)
        randomInsp.start()
    }

    fun toggleTagStatus() {
        val tag = inspector?.tag ?: return
        if (tag.id <= 0) return
        val newStatus = TagV2.updateStatus(tag)
        _uiState.update { it.copy(tagStatus = newStatus) }
    }

    fun addBookmark(): Boolean {
        val current = inspector ?: return false
        Queries.BookmarkTable.addBookmark(current)
        return true
    }

    fun downloadAllOnPage() {
        _uiState.value.galleries.forEach { gallery ->
            DownloadGalleryV2.downloadGallery(appContext, gallery)
        }
    }

    fun getCurrentUrl(): String? = inspector?.url

    fun refreshStatusesAndSettings() {
        val avoided = TagV2.getAvoidedTags()
        val colors = _uiState.value.galleries.associate { g ->
            g.id to Queries.StatusMangaTable.getStatus(g.id).color
        }
        _uiState.update {
            it.copy(
                avoidedTagsQuery = avoided,
                statusColors = colors,
                sortType = Global.getSortType(),
                language = Global.getOnlyLanguage()
            )
        }
    }

    fun openGalleryById(
        simple: SimpleGallery,
        onLoaded: (Gallery) -> Unit,
        onOfflineFallback: (File) -> Unit,
        onError: (String) -> Unit
    ) {
        InspectorV3.galleryInspector(appContext, simple.id, object : InspectorV3.DefaultInspectorResponse() {
            override fun onSuccess(galleries: MutableList<GenericGallery>) {
                val loaded = galleries.firstOrNull() as? Gallery
                if (loaded != null) {
                    onLoaded(loaded)
                } else {
                    onError(appContext.getString(R.string.no_entry_found))
                }
            }

            override fun onFailure(e: Exception) {
                super.onFailure(e)
                val localFolder = Global.findGalleryFolder(appContext, simple.id)
                if (localFolder != null) {
                    onOfflineFallback(localFolder)
                } else {
                    onError(appContext.getString(R.string.unable_to_connect_to_the_site))
                }
            }
        }).start()
    }

    fun consumePendingOpenGallery() {
        _uiState.update { it.copy(pendingOpenGallery = null) }
    }

    private fun startCurrentInspector() {
        inspector?.start()
    }

    private val resetResponse = object : InspectorV3.DefaultInspectorResponse() {
        override fun onStart() {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, isEmptyResult = false) }
        }

        override fun onSuccess(galleries: MutableList<GenericGallery>) {
            val simpleList = galleries.filterIsInstance<SimpleGallery>()
            val colors = simpleList.associate { g ->
                g.id to Queries.StatusMangaTable.getStatus(g.id).color
            }
            _uiState.update {
                it.copy(
                    galleries = simpleList,
                    statusColors = colors,
                    currentPage = inspector?.page ?: 1,
                    totalPages = (inspector?.pageCount ?: 1).coerceAtLeast(1),
                    isEmptyResult = simpleList.isEmpty(),
                    errorMessage = if (simpleList.isEmpty()) appContext.getString(R.string.no_entry_found) else null
                )
            }
        }

        override fun onFailure(e: Exception) {
            super.onFailure(e)
            _uiState.update {
                it.copy(errorMessage = appContext.getString(R.string.unable_to_connect_to_the_site))
            }
        }

        override fun onEnd() {
            _uiState.update { it.copy(isLoading = false, isLoadingMore = false) }
        }
    }

    private val appendResponse = object : InspectorV3.DefaultInspectorResponse() {
        override fun onSuccess(galleries: MutableList<GenericGallery>) {
            val added = galleries.filterIsInstance<SimpleGallery>()
            _uiState.update { state ->
                val existingIds = state.galleries.mapTo(HashSet()) { it.id }
                val merged = state.galleries + added.filter { it.id !in existingIds }
                val newColors = state.statusColors.toMutableMap()
                added.forEach { g -> newColors[g.id] = Queries.StatusMangaTable.getStatus(g.id).color }
                state.copy(
                    galleries = merged,
                    statusColors = newColors,
                    currentPage = inspector?.page ?: state.currentPage,
                    totalPages = (inspector?.pageCount ?: state.totalPages).coerceAtLeast(1)
                )
            }
        }

        override fun onFailure(e: Exception) {
            super.onFailure(e)
            _uiState.update {
                it.copy(errorMessage = appContext.getString(R.string.unable_to_connect_to_the_site))
            }
        }

        override fun onEnd() {
            _uiState.update { it.copy(isLoadingMore = false) }
        }
    }

    private val singleGalleryResponse = object : InspectorV3.DefaultInspectorResponse() {
        override fun onStart() {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        }

        override fun onSuccess(galleries: MutableList<GenericGallery>) {
            val g = galleries.firstOrNull() as? Gallery
            if (g != null) {
                _uiState.update { it.copy(pendingOpenGallery = g) }
            } else {
                _uiState.update { it.copy(errorMessage = appContext.getString(R.string.no_entry_found)) }
            }
        }

        override fun onFailure(e: Exception) {
            super.onFailure(e)
            _uiState.update {
                it.copy(errorMessage = appContext.getString(R.string.unable_to_connect_to_the_site))
            }
        }

        override fun onEnd() {
            _uiState.update { it.copy(isLoading = false) }
        }
    }
}
