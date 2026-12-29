package com.trikoma.app.ui.browse

import androidx.core.content.ContextCompat
import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.trikoma.app.R
import com.trikoma.app.api.InspectorV3
import com.trikoma.app.api.SimpleGallery
import com.trikoma.app.api.components.Gallery
import com.trikoma.app.api.components.GenericGallery
import com.trikoma.app.api.components.Ranges
import com.trikoma.app.api.components.Tag
import com.trikoma.app.api.enums.ApiRequestType
import com.trikoma.app.api.enums.Language
import com.trikoma.app.api.enums.SortType
import com.trikoma.app.api.enums.SpecialTagIds
import com.trikoma.app.api.enums.TagStatus
import com.trikoma.app.api.enums.TagType
import com.trikoma.app.async.database.Queries
import com.trikoma.app.async.downloader.DownloadGalleryV2
import com.trikoma.app.settings.AuthStore
import com.trikoma.app.settings.Global
import com.trikoma.app.settings.TagV2
import com.trikoma.app.ui.navigation.NavTransferCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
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
    val ignoredGalleryIds: Set<Int> = emptySet(),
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
    val avoidedTagsQuery: String = "",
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

    @Volatile
    private var inspector: InspectorV3? = null
    @Volatile
    private var inFlightInspector: InspectorV3? = null
    @Volatile
    private var initialized = false
    val isInitialized: Boolean get() = initialized
    private val requestSeq = java.util.concurrent.atomic.AtomicLong(0L)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val avoided = TagV2.getAvoidedTags()
            _uiState.update { it.copy(avoidedTagsQuery = avoided) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        inFlightInspector?.cancel()
        inFlightInspector?.initialize(null, null)
        inFlightInspector = null
        inspector?.cancel()
        inspector?.initialize(null, null)
        inspector = null
    }

    private fun computeIgnoredIds(items: List<SimpleGallery>, avoided: String): Set<Int> {
        if (avoided.isEmpty() || items.isEmpty()) return emptySet()
        val set = HashSet<Int>()
        for (item in items) {
            if (item.hasIgnoredTags(avoided)) set.add(item.id)
        }
        return set
    }

    private fun startInspector(target: InspectorV3, isAppend: Boolean = false, isSingle: Boolean = false) {
        val prevInFlight = inFlightInspector
        if (prevInFlight != null && prevInFlight !== target) {
            prevInFlight.cancel()
            prevInFlight.initialize(null, null)
        }
        val token = requestSeq.incrementAndGet()
        val wrapped = object : InspectorV3.DefaultInspectorResponse() {
            override fun onStart() {
                if (requestSeq.get() != token) return
                when {
                    isSingle -> _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                    isAppend -> _uiState.update { it.copy(isLoadingMore = true, errorMessage = null) }
                    else -> _uiState.update { it.copy(isLoading = true, isLoadingMore = false, errorMessage = null, isEmptyResult = false) }
                }
            }

            override fun onSuccess(galleries: MutableList<GenericGallery>) {
                if (requestSeq.get() != token) return
                when {
                    isSingle -> {
                        val g = galleries.firstOrNull() as? Gallery
                        if (g != null) {
                            _uiState.update { it.copy(pendingOpenGallery = g) }
                        } else {
                            _uiState.update { it.copy(errorMessage = ContextCompat.getString(appContext, R.string.no_entry_found)) }
                        }
                    }
                    isAppend -> {
                        inspector = target
                        val added = galleries.filterIsInstance<SimpleGallery>()
                        val statusMap = Queries.StatusMangaTable.getStatusesForIds(added.map { it.id })
                        val addedColors = HashMap<Int, Int>(statusMap.size)
                        statusMap.forEach { (id, st) -> addedColors[id] = st.color }
                        val avoided = _uiState.value.avoidedTagsQuery
                        val addedIgnored = computeIgnoredIds(added, avoided)
                        _uiState.update { state ->
                            val existingIds = state.galleries.mapTo(HashSet(state.galleries.size + added.size)) { it.id }
                            val merged = state.galleries + added.filter { existingIds.add(it.id) }
                            val newColors = state.statusColors.toMutableMap().apply { putAll(addedColors) }
                            val newIgnored = if (addedIgnored.isEmpty()) state.ignoredGalleryIds else state.ignoredGalleryIds + addedIgnored
                            state.copy(
                                galleries = merged,
                                statusColors = newColors,
                                ignoredGalleryIds = newIgnored,
                                currentPage = target.page,
                                totalPages = target.pageCount.coerceAtLeast(state.totalPages).coerceAtLeast(1)
                            )
                        }
                    }
                    else -> {
                        inspector = target
                        val simpleList = galleries.filterIsInstance<SimpleGallery>().distinctBy { it.id }
                        val statusMap = Queries.StatusMangaTable.getStatusesForIds(simpleList.map { it.id })
                        val colors = HashMap<Int, Int>(statusMap.size)
                        statusMap.forEach { (id, st) -> colors[id] = st.color }
                        val avoided = _uiState.value.avoidedTagsQuery
                        val ignored = computeIgnoredIds(simpleList, avoided)
                        _uiState.update {
                            it.copy(
                                galleries = simpleList,
                                statusColors = colors,
                                ignoredGalleryIds = ignored,
                                currentPage = target.page,
                                totalPages = target.pageCount.coerceAtLeast(1),
                                isEmptyResult = simpleList.isEmpty(),
                                errorMessage = if (simpleList.isEmpty()) ContextCompat.getString(appContext, R.string.no_entry_found) else null
                            )
                        }
                    }
                }
            }

            override fun onFailure(e: Exception) {
                super.onFailure(e)
                if (requestSeq.get() != token) return
                _uiState.update {
                    it.copy(errorMessage = ContextCompat.getString(appContext, R.string.unable_to_connect_to_the_site))
                }
            }

            override fun onEnd() {
                if (requestSeq.get() != token) return
                _uiState.update {
                    if (isAppend) it.copy(isLoadingMore = false)
                    else it.copy(isLoading = false, isLoadingMore = false)
                }
            }
        }
        target.initialize(appContext, wrapped)
        inFlightInspector = target
        if (!isAppend && !isSingle) {
            inspector = target
        }
        target.start()
    }

    fun initializeFromIntentIfNeeded(
        intent: Intent?,
        transferKey: String?,
        forceReinit: Boolean = false,
        directQuery: String? = null
    ) {
        if (initialized && !forceReinit) return
        initialized = true

        val searchPayload = NavTransferCache.getSearch(transferKey)
        val cachedTag = NavTransferCache.getTag(transferKey)
        val cachedInspector = NavTransferCache.getInspector(transferKey)

        when {
            searchPayload != null -> {
                if (!tryOpenId(searchPayload.query)) {
                    val tagSet = if (searchPayload.advanced) {
                        searchPayload.tags.filterTo(HashSet()) { it.status != TagStatus.DEFAULT }
                    } else null
                    val trimmedQuery = searchPayload.query.trim()
                    val next = InspectorV3.searchInspector(
                        appContext,
                        trimmedQuery,
                        tagSet,
                        1,
                        Global.getSortType(),
                        searchPayload.ranges,
                        resetResponse
                    )
                    val displayQuery = trimmedQuery.ifBlank { next.searchTitle ?: "" }
                    _uiState.update {
                        it.copy(
                            mode = BrowseMode.SEARCH,
                            quickSearchQuery = displayQuery,
                            title = displayQuery
                        )
                    }
                    startInspector(next)
                }
            }
            !directQuery.isNullOrBlank() -> {
                val trimmedQuery = directQuery.trim()
                if (!tryOpenId(trimmedQuery)) {
                    val next = InspectorV3.searchInspector(
                        appContext,
                        trimmedQuery,
                        null,
                        1,
                        Global.getSortType(),
                        null,
                        resetResponse
                    )
                    val displayQuery = trimmedQuery.ifBlank { next.searchTitle ?: "" }
                    _uiState.update {
                        it.copy(
                            mode = BrowseMode.SEARCH,
                            quickSearchQuery = displayQuery,
                            title = displayQuery
                        )
                    }
                    startInspector(next)
                }
            }
            cachedTag != null -> {
                val next = InspectorV3.tagInspector(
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
                startInspector(next)
            }
            cachedInspector != null -> {
                useExistingInspector(cachedInspector)
            }
            intent != null -> {
                selectStartModeFromIntent(intent)
            }
            else -> {
                startNormalMode()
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
                    val next = InspectorV3.tagInspector(appContext, tag, 1, Global.getSortType(), resetResponse)
                    _uiState.update {
                        it.copy(
                            mode = BrowseMode.TAG,
                            title = tag.name,
                            canManageTag = tag.id > 0,
                            tagStatus = tag.status
                        )
                    }
                    startInspector(next)
                } else {
                    startNormalMode()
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
                    val next = InspectorV3.searchInspector(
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
                            title = next.searchTitle ?: query
                        )
                    }
                    startInspector(next)
                }
            }
            intent.getBooleanExtra("$pkg.FAVORITE", false) -> {
                startFavoriteMode(1, null)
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
                    startNormalMode()
                }
            }
            data != null -> {
                manageDataStart(data)
            }
            else -> {
                startNormalMode()
            }
        }
    }

    private fun useExistingInspector(insp: InspectorV3) {
        // Clone so NavTransferCache never retains this ViewModel via InspectorResponse and reuse always gets a fresh task
        val cloned = insp.cloneInspector(appContext, null)
        val mode = when (cloned.requestType) {
            ApiRequestType.BYTAG -> BrowseMode.TAG
            ApiRequestType.BYALL -> BrowseMode.NORMAL
            ApiRequestType.BYSEARCH -> BrowseMode.SEARCH
            ApiRequestType.FAVORITE -> BrowseMode.FAVORITE
            else -> BrowseMode.BOOKMARK
        }
        val title = when (mode) {
            BrowseMode.FAVORITE -> ContextCompat.getString(appContext, R.string.tab_favorites)
            BrowseMode.SEARCH -> cloned.searchTitle
            BrowseMode.TAG -> cloned.tag?.name ?: ContextCompat.getString(appContext, R.string.app_name)
            else -> ContextCompat.getString(appContext, R.string.app_name)
        }
        _uiState.update {
            it.copy(
                mode = mode,
                title = title,
                canManageTag = mode == BrowseMode.TAG && (cloned.tag?.id ?: -1) > 0,
                tagStatus = cloned.tag?.status
            )
        }
        startInspector(cloned)
    }

    private fun startNormalMode() {
        _uiState.update {
            it.copy(
                mode = BrowseMode.NORMAL,
                title = ContextCompat.getString(appContext, R.string.app_name),
                canManageTag = false,
                tagStatus = null,
                sortType = Global.getSortType(),
                language = Global.getOnlyLanguage(),
                isLoading = true,
                errorMessage = null
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            val next = InspectorV3.basicInspector(appContext, 1, resetResponse)
            startInspector(next)
        }
    }

    private fun startFavoriteMode(page: Int, query: String?) {
        val next = InspectorV3.favoriteInspector(appContext, query, page, resetResponse)
        _uiState.update {
            it.copy(
                mode = BrowseMode.FAVORITE,
                title = if (query.isNullOrBlank()) ContextCompat.getString(appContext, R.string.tab_favorites) else query,
                favoriteQuery = query.orEmpty(),
                canManageTag = false
            )
        }
        startInspector(next)
    }

    fun switchToOnlineFavorites() {
        startFavoriteMode(1, null)
    }

    fun switchToNormalHome() {
        _uiState.update { it.copy(quickSearchQuery = "") }
        startNormalMode()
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
        val normalizedId = trimmed.removePrefix("#")
        if (tryOpenId(normalizedId)) return
        _uiState.update {
            it.copy(
                quickSearchQuery = trimmed,
                mode = BrowseMode.SEARCH,
                title = trimmed,
                isLoading = true,
                errorMessage = null
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            val next = InspectorV3.searchInspector(
                appContext,
                trimmed,
                null,
                1,
                Global.getSortType(),
                null,
                resetResponse
            )
            startInspector(next)
        }
    }

    fun resetFilters() {
        Global.updateSortType(appContext, SortType.RECENT_ALL_TIME)
        Global.updateOnlyLanguage(appContext, Language.ALL)
        switchToNormalHome()
    }

    fun resetSortOnly() {
        updateSortType(SortType.RECENT_ALL_TIME)
    }

    private fun tryOpenId(query: String): Boolean {
        val id = query.trim().toIntOrNull() ?: return false
        if (id <= 0) return false
        val target = InspectorV3.galleryInspector(appContext, id, null)
        startInspector(target, isSingle = true)
        return true
    }

    private fun manageDataStart(data: Uri) {
        val segments = data.pathSegments
        if (segments.isEmpty()) {
            startNormalMode()
            return
        }
        val tagType = TagType.typeByName(segments[0])
        if (tagType != TagType.UNKNOWN && segments.size >= 2) {
            val tagName = segments[1]
            val tag = Queries.TagTable.getTagFromTagName(tagName)
                ?: Tag(tagName, -1, SpecialTagIds.INVALID_ID.toInt(), tagType, TagStatus.DEFAULT)
            val sortType = if (segments.size >= 3) SortType.findFromAddition(segments[2]) else SortType.RECENT_ALL_TIME
            val next = InspectorV3.tagInspector(appContext, tag, 1, sortType, resetResponse)
            _uiState.update {
                it.copy(
                    mode = BrowseMode.TAG,
                    title = tag.name,
                    canManageTag = tag.id > 0,
                    tagStatus = tag.status
                )
            }
            startInspector(next)
        } else {
            val query = data.getQueryParameter("q")
            val page = data.getQueryParameter("page")?.toIntOrNull() ?: 1
            val favorite = segments[0] == "favorites"
            if (favorite) {
                startFavoriteMode(page, query)
            } else {
                val sort = SortType.findFromAddition(data.getQueryParameter("sort"))
                val next = InspectorV3.searchInspector(appContext, query, null, page, sort, null, resetResponse)
                _uiState.update {
                    it.copy(
                        mode = BrowseMode.SEARCH,
                        title = next.searchTitle ?: query.orEmpty()
                    )
                }
                startInspector(next)
            }
        }
    }

    fun refresh() {
        val current = inspector
        if (current == null) {
            startNormalMode()
            return
        }
        val cloned = current.cloneInspector(appContext, null)
        cloned.page = 1
        startInspector(cloned, isAppend = false)
    }

    fun loadPage(page: Int) {
        val current = inspector ?: return
        val cloned = current.cloneInspector(appContext, null)
        cloned.page = page.coerceAtLeast(1)
        startInspector(cloned, isAppend = false)
    }

    fun loadNextPageIfNeeded() {
        val state = _uiState.value
        if (state.mode == BrowseMode.ID) return
        if (state.isLoading || state.isLoadingMore) return
        if (state.currentPage >= state.totalPages) return
        val current = inspector ?: return
        _uiState.update { it.copy(isLoadingMore = true) }
        val cloned = current.cloneInspector(appContext, null)
        // Always advance from last succeeded state.currentPage so a failed retry never skips a page!
        cloned.page = state.currentPage + 1
        startInspector(cloned, isAppend = true)
    }

    fun updateSortType(sortType: SortType) {
        Global.updateSortType(appContext, sortType)
        _uiState.update { it.copy(sortType = sortType, galleries = emptyList(), currentPage = 1, isLoading = true, isLoadingMore = false, isEmptyResult = false, errorMessage = null) }
        val current = inspector
        if (current == null) {
            startNormalMode()
            return
        }
        val cloned = current.cloneInspector(appContext, null)
        cloned.page = 1
        cloned.setSortType(sortType)
        startInspector(cloned, isAppend = false)
    }

    fun updateLanguage(language: Language) {
        Global.updateOnlyLanguage(appContext, language)
        _uiState.update { it.copy(language = language, galleries = emptyList(), isLoading = true, isEmptyResult = false, errorMessage = null) }
        startNormalMode()
    }

    fun searchOnlineFavorites(query: String) {
        startFavoriteMode(1, query)
    }

    fun openRandomOnlineFavorite() {
        val randomInsp = InspectorV3.randomInspector(appContext, null, true)
        startInspector(randomInsp, isSingle = true)
    }

    fun toggleTagStatus() {
        val tag = inspector?.tag ?: return
        if (tag.id <= 0) return
        viewModelScope.launch(Dispatchers.IO) {
            val newStatus = runCatching { TagV2.updateStatus(tag) }.getOrNull() ?: return@launch
            _uiState.update { it.copy(tagStatus = newStatus) }
        }
    }

    fun addBookmark(): Boolean {
        val current = inspector ?: return false
        viewModelScope.launch(Dispatchers.IO) {
            Queries.BookmarkTable.addBookmark(current)
        }
        return true
    }

    fun downloadAllOnPage() {
        val snapshot = _uiState.value.galleries
        viewModelScope.launch(Dispatchers.IO) {
            snapshot.forEach { gallery ->
                DownloadGalleryV2.downloadGallery(appContext, gallery)
            }
        }
    }

    fun getCurrentUrl(): String? = inspector?.url

    fun refreshStatusesAndSettings() {
        val currentGalleries = _uiState.value.galleries
        viewModelScope.launch(Dispatchers.IO) {
            val avoided = TagV2.getAvoidedTags()
            val statusMap = Queries.StatusMangaTable.getStatusesForIds(currentGalleries.map { it.id })
            val colors = HashMap<Int, Int>(statusMap.size)
            statusMap.forEach { (id, st) -> colors[id] = st.color }
            val ignored = computeIgnoredIds(currentGalleries, avoided)
            _uiState.update {
                it.copy(
                    avoidedTagsQuery = avoided,
                    ignoredGalleryIds = ignored,
                    statusColors = colors,
                    sortType = Global.getSortType(),
                    language = Global.getOnlyLanguage()
                )
            }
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
                viewModelScope.launch(Dispatchers.Main) {
                    if (loaded != null) {
                        onLoaded(loaded)
                    } else {
                        onError(ContextCompat.getString(appContext, R.string.no_entry_found))
                    }
                }
            }

            override fun onFailure(e: Exception) {
                super.onFailure(e)
                val localFolder = Global.findGalleryFolder(appContext, simple.id)
                viewModelScope.launch(Dispatchers.Main) {
                    if (localFolder != null) {
                        onOfflineFallback(localFolder)
                    } else {
                        onError(ContextCompat.getString(appContext, R.string.unable_to_connect_to_the_site))
                    }
                }
            }
        }).start()
    }

    fun consumePendingOpenGallery() {
        _uiState.update { it.copy(pendingOpenGallery = null) }
    }

    // 保留占位回调仅供构造签名复用，实际执行由 startInspector 统一包装防竞态 token
    private val resetResponse = object : InspectorV3.DefaultInspectorResponse() {}
}
