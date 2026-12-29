package com.trikoma.app.ui.favorites

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.trikoma.app.R
import com.trikoma.app.api.InspectorV3
import com.trikoma.app.api.SimpleGallery
import com.trikoma.app.api.components.Gallery
import com.trikoma.app.api.components.GenericGallery
import com.trikoma.app.api.enums.Language
import com.trikoma.app.async.database.Queries
import com.trikoma.app.settings.AuthStateStore
import com.trikoma.app.settings.AuthStore
import com.trikoma.app.settings.CloudFavoritesStore
import com.trikoma.app.settings.Global
import com.trikoma.app.ui.components.EmptyStateView
import com.trikoma.app.ui.components.GalleryCard
import com.trikoma.app.ui.components.GallerySkeletonGrid
import com.trikoma.app.ui.components.RichListGalleryCard
import com.trikoma.app.ui.components.ScrollToTopFab
import com.trikoma.app.ui.multisource.BrowseDensityStore
import com.trikoma.app.ui.multisource.DensityCycleIconButton
import com.trikoma.app.ui.reader.ReaderStatusBanner
import com.trikoma.app.ui.components.TrackScrollDirection
import com.trikoma.app.ui.components.WithTooltip
import com.trikoma.app.ui.components.computeAdaptiveColumns
import com.trikoma.app.ui.components.sharedGalleryCover
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import com.trikoma.app.ui.components.LocalPaneWidth
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.trikoma.app.ui.components.LiquidGlassIconButton
import com.trikoma.app.ui.components.LiquidGlassSearchCapsule
import com.trikoma.app.ui.theme.ExpressiveLoadingIndicator
import com.trikoma.app.ui.theme.LocalDismissOverlaysTick
import com.trikoma.app.ui.theme.LocalLiquidGlassBackdrop
import com.trikoma.app.ui.theme.MdSpacing
import com.trikoma.app.ui.theme.NClientMotion
import com.trikoma.app.ui.theme.appHeaderSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val FILTER_ALL = -1L
private const val FILTER_UNCATEGORIZED = -2L

private enum class CloudFavSortOption(val labelRes: Int) {
    CLOUD_DEFAULT(R.string.fav_cloud_sort_default),
    TITLE_ASC(R.string.sort_by_title),
    GALLERY_ID_DESC(R.string.sort_by_gallery_id),
    RANDOM(R.string.random)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    showBackButton: Boolean,
    onBack: () -> Unit,
    favoritesViewModel: com.trikoma.app.ui.multisource.UnifiedFavoritesViewModel? = null,
    showDrawerButton: Boolean = false,
    onOpenDrawer: () -> Unit = {},
    onOpenGallery: (Gallery) -> Unit,
    onOpenSimpleGallery: ((SimpleGallery) -> Unit)? = null,
    onOpenGalleryById: ((Int) -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") onOpenOnlineFavorites: () -> Unit = {},
    onOpenApiKey: () -> Unit = {},
    onScrollDirectionChanged: (Boolean) -> Unit = {},
    bottomOverlayPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val paneWidth = LocalPaneWidth.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val gridState = rememberLazyGridState()
    val keyboard = LocalSoftwareKeyboardController.current
    var subBarVisible by remember { mutableStateOf(true) }
    TrackScrollDirection(gridState) { scrollingUp ->
        subBarVisible = scrollingUp
        onScrollDirectionChanged(scrollingUp)
    }

    val prefs = remember { context.getSharedPreferences("Settings", android.content.Context.MODE_PRIVATE) }
    val syncVersion by CloudFavoritesStore.syncVersion.collectAsState()
    val folderSyncVersion by CloudFavoritesStore.folderSyncVersion.collectAsState()
    val stateOverrides by CloudFavoritesStore.stateOverrides.collectAsState()

    var selectedFolderId by rememberSaveable { mutableLongStateOf(FILTER_ALL) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showSearchBar by rememberSaveable { mutableStateOf(false) }
    var sortOption by remember {
        val saved = prefs.getString("cloud_fav_sort", CloudFavSortOption.CLOUD_DEFAULT.name)
            ?.let { runCatching { CloudFavSortOption.valueOf(it) }.getOrNull() }
            ?: CloudFavSortOption.CLOUD_DEFAULT
        mutableStateOf(saved)
    }
    var randomSeed by remember { mutableIntStateOf(0) }
    var showSortSheet by remember { mutableStateOf(false) }
    var showManageFoldersSheet by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var pickerTarget by remember { mutableStateOf<SimpleGallery?>(null) }

    // 仅在“全部/未归类”视图下变更搜索词才请求云端接口，本地收藏夹内搜索完全走本地内存过滤
    val authVersion by AuthStateStore.authVersion.collectAsState()
    val effectiveCloudSearch = if (selectedFolderId <= 0L) searchQuery.trim() else ""
    BackHandler(enabled = showSearchBar) {
        showSearchBar = false
        subBarVisible = true
        keyboard?.hide()
    }
    val nhFavBucket = remember(favoritesViewModel, effectiveCloudSearch, authVersion, syncVersion) {
        favoritesViewModel?.getNhBucket(effectiveCloudSearch)
    }

    var reloadNonce by remember { mutableIntStateOf(0) }
    var resumeNonce by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var cloudError by remember { mutableStateOf<String?>(null) }
    var cloudPage by remember(nhFavBucket) { mutableIntStateOf(nhFavBucket?.currentPage ?: 1) }
    var cloudPageCount by remember(nhFavBucket) { mutableIntStateOf(nhFavBucket?.totalPages ?: 1) }
    var activeInspector by remember { mutableStateOf<InspectorV3?>(null) }
    var requestGeneration by remember { mutableLongStateOf(0L) }

    DisposableEffect(Unit) {
        onDispose {
            requestGeneration++
            activeInspector?.cancel()
            activeInspector = null
        }
    }

    val cloudGalleries = remember(nhFavBucket) { nhFavBucket?.galleries ?: mutableStateListOf<SimpleGallery>() }
    val statusColors = remember(nhFavBucket) { nhFavBucket?.statusColors ?: mutableStateMapOf<Int, Int>() }
    var folders by remember { mutableStateOf<List<Queries.FavoriteFolderTable.FolderRecord>>(emptyList()) }
    var galleryFolderMap by remember { mutableStateOf<Map<Int, Set<Long>>>(emptyMap()) }
    var folderSnapshotGalleries by remember(selectedFolderId, authVersion) { mutableStateOf<List<SimpleGallery>>(emptyList()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resumeNonce++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val hasValidKey = remember(reloadNonce, resumeNonce, syncVersion, authVersion) {
        AuthStore.hasValidApiKey(context)
    }

    // 同步自定义收藏夹列表、归属映射以及当前选中的文件夹内容（独立监听 folderSyncVersion，不触发云端翻页重置！）
    LaunchedEffect(folderSyncVersion, syncVersion, resumeNonce, selectedFolderId, authVersion) {
        val loadedFolders = CloudFavoritesStore.getAllFolders()
        val loadedMap = CloudFavoritesStore.getAllGalleryFolderMap()
        folders = loadedFolders
        galleryFolderMap = loadedMap
        if (selectedFolderId > 0L && loadedFolders.none { it.id == selectedFolderId }) {
            selectedFolderId = FILTER_ALL
        }
        if (selectedFolderId > 0L) {
            val folderItems = CloudFavoritesStore.getFolderGalleries(selectedFolderId)
            val colorMap = withContext(Dispatchers.IO) {
                Queries.StatusMangaTable.getStatusesForIds(folderItems.map { it.id })
                    .mapValues { (_, st) -> st.color }
            }
            folderSnapshotGalleries = folderItems
            statusColors.putAll(colorMap)
        } else {
            folderSnapshotGalleries = emptyList()
        }
    }

    fun loadCloudPage(page: Int, reset: Boolean) {
        if (!AuthStore.hasValidApiKey(context)) {
            cloudGalleries.clear()
            statusColors.clear()
            cloudError = resources.getString(R.string.login_required_online_fav)
            isLoading = false
            isLoadingMore = false
            return
        }
        if (reset) {
            isLoading = true
        } else {
            if (isLoading || isLoadingMore || page > cloudPageCount) return
            isLoadingMore = true
        }
        cloudError = null
        val gen = ++requestGeneration
        val requestedVersion = CloudFavoritesStore.syncVersion.value
        val requestedAuthVersion = AuthStateStore.authVersion.value
        activeInspector?.cancel()
        var createdInspector: InspectorV3? = null
        val inspector = InspectorV3.favoriteInspector(
            context,
            effectiveCloudSearch.ifBlank { null },
            page,
            object : InspectorV3.DefaultInspectorResponse() {
                override fun onSuccess(galleries: MutableList<GenericGallery>) {
                    val items = galleries.filterIsInstance<SimpleGallery>().distinctBy { it.id }
                    val statusMap = Queries.StatusMangaTable.getStatusesForIds(items.map { it.id })
                    val colorMap = HashMap<Int, Int>(statusMap.size)
                    statusMap.forEach { (id, st) -> colorMap[id] = st.color }
                    val realPageCount = (createdInspector?.pageCount ?: 1).coerceAtLeast(1)
                    scope.launch(Dispatchers.Main) {
                        if (gen != requestGeneration || requestedVersion != CloudFavoritesStore.syncVersion.value ||
                            requestedAuthVersion != AuthStateStore.authVersion.value) return@launch
                        CloudFavoritesStore.recordKnownStates(items.map { it.id }, true)
                        launch(Dispatchers.IO) { CloudFavoritesStore.refreshFolderSnapshots(items) }
                        if (reset) {
                            cloudGalleries.clear()
                            statusColors.clear()
                            cloudGalleries.addAll(items)
                        } else {
                            val existing = cloudGalleries.mapTo(HashSet()) { it.id }
                            cloudGalleries.addAll(items.filter { it.id !in existing })
                        }
                        statusColors.putAll(colorMap)
                        cloudPage = page
                        cloudPageCount = realPageCount
                        nhFavBucket?.let { b ->
                            b.currentPage = page
                            b.totalPages = realPageCount
                            b.hasLoadedOnce = true
                            b.loadedAtMs = System.currentTimeMillis()
                        }
                        isLoading = false
                        isLoadingMore = false
                    }
                }

                override fun onFailure(e: Exception) {
                    scope.launch(Dispatchers.Main) {
                        if (gen != requestGeneration) return@launch
                        val errMsg = resources.getString(R.string.unable_to_connect_to_the_site)
                        cloudError = errMsg
                        isLoading = false
                        isLoadingMore = false
                        if (cloudGalleries.isNotEmpty()) {
                            val result = snackbarHostState.showSnackbar(errMsg, actionLabel = resources.getString(R.string.retry))
                            if (result == androidx.compose.material3.SnackbarResult.ActionPerformed && gen == requestGeneration) {
                                loadCloudPage(page, reset)
                            }
                        }
                    }
                }
            }
        )
        createdInspector = inspector
        activeInspector = inspector
        inspector.start()
    }

    var lastObservedSyncVersion by remember { mutableIntStateOf(syncVersion) }
    var lastObservedReloadNonce by remember { mutableIntStateOf(reloadNonce) }
    LaunchedEffect(effectiveCloudSearch, authVersion, reloadNonce, syncVersion, hasValidKey) {
        requestGeneration++
        activeInspector?.cancel()
        activeInspector = null
        isLoadingMore = false
        cloudError = null
        if (!hasValidKey) {
            cloudGalleries.clear()
            statusColors.clear()
            nhFavBucket?.hasLoadedOnce = false
            isLoading = false
            isLoadingMore = false
            return@LaunchedEffect
        }
        val forceRefresh = reloadNonce != lastObservedReloadNonce || syncVersion != lastObservedSyncVersion
        lastObservedReloadNonce = reloadNonce
        lastObservedSyncVersion = syncVersion
        if (!forceRefresh && nhFavBucket != null && favoritesViewModel != null && favoritesViewModel.isNhBucketFresh(nhFavBucket)) {
            cloudPage = nhFavBucket.currentPage
            cloudPageCount = nhFavBucket.totalPages
            isLoading = false
            isLoadingMore = false
            cloudError = null
            return@LaunchedEffect
        }
        isLoading = true
        if (effectiveCloudSearch.isNotBlank()) {
            kotlinx.coroutines.delay(240)
        }
        loadCloudPage(1, reset = true)
    }

    var displayedGalleries by remember(authVersion, selectedFolderId, effectiveCloudSearch) { mutableStateOf<List<SimpleGallery>>(emptyList()) }
    val cloudSnapshot = cloudGalleries.toList()
    LaunchedEffect(
        authVersion,
        cloudSnapshot,
        folderSnapshotGalleries,
        galleryFolderMap,
        stateOverrides,
        sortOption,
        randomSeed,
        selectedFolderId,
        searchQuery
    ) {
        val cloudCopy = cloudSnapshot
        val folderCopy = folderSnapshotGalleries
        val mapCopy = galleryFolderMap
        val overridesCopy = stateOverrides
        displayedGalleries = withContext(Dispatchers.Default) {
            val baseList: List<SimpleGallery> = when (selectedFolderId) {
                FILTER_ALL -> cloudCopy.filter { overridesCopy[it.id] != false }
                FILTER_UNCATEGORIZED -> cloudCopy.filter {
                    overridesCopy[it.id] != false && mapCopy[it.id].isNullOrEmpty()
                }
                else -> {
                    val liveById = cloudCopy.associateBy { it.id }
                    val merged = folderCopy.map { snap -> liveById[snap.id] ?: snap }
                    val q = searchQuery.trim().removePrefix("#")
                    merged.filter { sg ->
                        overridesCopy[sg.id] != false &&
                            (q.isEmpty() || sg.title.contains(q, ignoreCase = true) || sg.id.toString().contains(q))
                    }
                }
            }
            when (sortOption) {
                CloudFavSortOption.CLOUD_DEFAULT -> baseList
                CloudFavSortOption.TITLE_ASC -> baseList.sortedBy { it.title.lowercase() }
                CloudFavSortOption.GALLERY_ID_DESC -> baseList.sortedByDescending { it.id }
                CloudFavSortOption.RANDOM -> baseList.sortedBy { (it.id * 2654435761L) xor randomSeed.toLong() }
            }
        }
    }

    // 失败后等待用户重试，避免滚动位置不变时连续请求同一页。
    val nearEnd by remember(gridState) {
        derivedStateOf {
            val info = gridState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            last >= 0 && last >= info.totalItemsCount - 6
        }
    }
    val needsNextPage = hasValidKey && selectedFolderId <= 0L && cloudError == null &&
        !isLoading && !isLoadingMore && cloudPage < cloudPageCount &&
        (nearEnd || (selectedFolderId == FILTER_UNCATEGORIZED && displayedGalleries.isEmpty()))
    LaunchedEffect(needsNextPage, nhFavBucket, cloudPage) {
        if (needsNextPage && cloudError == null && !isLoading) loadCloudPage(cloudPage + 1, reset = false)
    }

    val showScrollToTop by remember {
        derivedStateOf { gridState.firstVisibleItemIndex > 2 }
    }

    val globalDensity by remember { BrowseDensityStore.flowFor(context, com.trikoma.app.sources.core.SourceId.NHENTAI) }.collectAsState()
    var layoutToastText by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(layoutToastText) {
        if (layoutToastText != null) {
            kotlinx.coroutines.delay(950)
            layoutToastText = null
        }
    }
    val colCount = globalDensity.columnsFor(paneWidth)

    val activeFolderName = remember(selectedFolderId, folders) {
        when (selectedFolderId) {
            FILTER_ALL -> resources.getString(R.string.fav_folder_all)
            FILTER_UNCATEGORIZED -> resources.getString(R.string.fav_folder_uncategorized)
            else -> folders.firstOrNull { it.id == selectedFolderId }?.name
                ?: resources.getString(R.string.fav_folder_all)
        }
    }

    fun openGalleryItem(sg: SimpleGallery) {
        if (onOpenSimpleGallery != null) {
            onOpenSimpleGallery(sg)
        } else {
            InspectorV3.galleryInspector(
                context,
                sg.id,
                object : InspectorV3.DefaultInspectorResponse() {
                    override fun onSuccess(galleries: MutableList<GenericGallery>) {
                        val loaded = galleries.firstOrNull() as? Gallery ?: return
                        scope.launch(Dispatchers.Main) { onOpenGallery(loaded) }
                    }
                }
            ).start()
        }
    }

    fun openRandomFavorite() {
        if (!hasValidKey) {
            onOpenApiKey()
            return
        }
        if (selectedFolderId > 0L && displayedGalleries.isNotEmpty()) {
            openGalleryItem(displayedGalleries.random())
            return
        }
        scope.launch {
            val randomId = CloudFavoritesStore.fetchRandomCloudFavoriteId(context)
            if (randomId != null) {
                if (onOpenGalleryById != null) {
                    onOpenGalleryById(randomId)
                } else {
                    InspectorV3.galleryInspector(
                        context,
                        randomId,
                        object : InspectorV3.DefaultInspectorResponse() {
                            override fun onSuccess(galleries: MutableList<GenericGallery>) {
                                val loaded = galleries.firstOrNull() as? Gallery ?: return
                                scope.launch(Dispatchers.Main) { onOpenGallery(loaded) }
                            }
                        }
                    ).start()
                }
            } else if (displayedGalleries.isNotEmpty()) {
                openGalleryItem(displayedGalleries.random())
            } else {
                snackbarHostState.showSnackbar(resources.getString(R.string.no_entry_found))
            }
        }
    }

    var previousFilter by remember { mutableStateOf(selectedFolderId to searchQuery) }
    LaunchedEffect(selectedFolderId, searchQuery) {
        val filter = selectedFolderId to searchQuery
        if (filter != previousFilter) {
            previousFilter = filter
            gridState.scrollToItem(0)
        }
    }

    val pullRefreshState = rememberPullToRefreshState()
    val dismissOverlaysTick = LocalDismissOverlaysTick.current
    LaunchedEffect(dismissOverlaysTick) {
        if (dismissOverlaysTick > 0) {
            showSearchBar = false
            showSortSheet = false
            showManageFoldersSheet = false
        }
    }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = bottomOverlayPadding)
            )
        }
    ) { innerPadding ->
        val statusTopPad = innerPadding.calculateTopPadding()
        val density = LocalDensity.current
        var headerHeight by remember(density, statusTopPad, hasValidKey) { mutableStateOf(statusTopPad + if (hasValidKey) 94.dp else 52.dp) }
        val listTopPad = headerHeight + 4.dp
        val gridBottomPad by animateDpAsState(
            targetValue = innerPadding.calculateBottomPadding() + bottomOverlayPadding + MdSpacing.xl,
            animationSpec = NClientMotion.snappySpring(),
            label = "favBottomPad"
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            PullToRefreshBox(
                isRefreshing = isLoading && displayedGalleries.isNotEmpty(),
                onRefresh = { reloadNonce++ },
                state = pullRefreshState,
                indicator = {
                    PullToRefreshDefaults.Indicator(
                        state = pullRefreshState,
                        isRefreshing = isLoading && displayedGalleries.isNotEmpty(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = listTopPad)
                    )
                },
                modifier = Modifier.fillMaxSize()
            ) {
                val targetState = when {
                    !hasValidKey -> "need_login"
                    isLoading && displayedGalleries.isEmpty() && selectedFolderId <= 0L -> "skeleton"
                    displayedGalleries.isEmpty() -> "empty_${selectedFolderId}"
                    else -> "list"
                }
                AnimatedContent(
                    targetState = targetState,
                    transitionSpec = {
                        (fadeIn(NClientMotion.enterTween()) + scaleIn(initialScale = 0.98f)) togetherWith
                            fadeOut(NClientMotion.exitTween())
                    },
                    label = "cloudFavContent",
                    modifier = Modifier.fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                ) { st ->
                    val pad = PaddingValues(
                        start = MdSpacing.sm,
                        end = MdSpacing.sm,
                        top = listTopPad,
                        bottom = gridBottomPad
                    )
                    when {
                        st == "need_login" -> EmptyStateView(
                            icon = Icons.Rounded.Favorite,
                            title = stringResource(R.string.login_required_online_fav),
                            actionLabel = stringResource(R.string.sign_in_now),
                            onAction = onOpenApiKey,
                            modifier = Modifier.padding(top = listTopPad, bottom = gridBottomPad)
                        )
                        st == "skeleton" -> GallerySkeletonGrid(
                            columns = colCount,
                            contentPadding = pad,
                            isListMode = globalDensity.isListStyle
                        )
                        st.startsWith("empty_") -> EmptyStateView(
                            icon = if (selectedFolderId > 0L) Icons.Rounded.Folder else Icons.Rounded.Favorite,
                            title = cloudError ?: stringResource(R.string.no_entry_found),
                            subtitle = if (selectedFolderId > 0L && cloudError == null) {
                                stringResource(R.string.fav_folder_empty_hint)
                            } else null,
                            actionLabel = if (selectedFolderId > 0L) null else stringResource(R.string.retry),
                            onAction = if (selectedFolderId > 0L) null else ({ reloadNonce++ }),
                            modifier = Modifier.padding(top = listTopPad, bottom = gridBottomPad)
                        )
                        else -> LazyVerticalGrid(
                            columns = GridCells.Fixed(colCount),
                            state = gridState,
                            contentPadding = pad,
                            horizontalArrangement = Arrangement.spacedBy(if (colCount >= 4) 4.dp else 6.dp),
                            verticalArrangement = Arrangement.spacedBy(if (colCount >= 4) 4.dp else 6.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(
                                items = displayedGalleries,
                                key = { "cfav_${selectedFolderId}_${it.id}" },
                                contentType = { if (globalDensity.isListStyle) "cloud_fav_rich" else "cloud_fav_card" }
                            ) { sg ->
                                val statusColor = statusColors[sg.id] ?: 0
                                if (globalDensity.isListStyle) {
                                    RichListGalleryCard(
                                        id = sg.id,
                                        title = sg.title,
                                        thumbnailModel = sg.thumbnail,
                                        language = sg.language,
                                        tagList = sg.tagList,
                                        statusColorInt = statusColor,
                                        hasIgnoredTags = false,
                                        sharedCoverModifier = Modifier.sharedGalleryCover(
                                            galleryId = sg.id,
                                            clipShape = MaterialTheme.shapes.medium
                                        ),
                                        onClick = { openGalleryItem(sg) },
                                        onLongClick = { pickerTarget = sg },
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = NClientMotion.quickTween(),
                                            fadeOutSpec = NClientMotion.exitTween(),
                                            placementSpec = NClientMotion.snappySpring()
                                        )
                                    )
                                } else {
                                    GalleryCard(
                                        title = sg.title,
                                        thumbnailModel = sg.thumbnail,
                                        language = sg.language,
                                        statusColorInt = statusColor,
                                        hasIgnoredTags = false,
                                        showLanguageBadge = Global.getOnlyLanguage() == Language.ALL,
                                        sharedCoverModifier = Modifier.sharedGalleryCover(
                                            galleryId = sg.id,
                                            clipShape = MaterialTheme.shapes.large
                                        ),
                                        onClick = { openGalleryItem(sg) },
                                        onLongClick = { pickerTarget = sg },
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = NClientMotion.quickTween(),
                                            fadeOutSpec = NClientMotion.exitTween(),
                                            placementSpec = NClientMotion.snappySpring()
                                        )
                                    )
                                }
                            }
                            if (isLoadingMore) {
                                item(
                                    key = "fav_loading_footer",
                                    span = { GridItemSpan(maxLineSpan) },
                                    contentType = "loading_footer"
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(MdSpacing.md),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        ExpressiveLoadingIndicator(size = 34.dp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .onSizeChanged { size ->
                            if (subBarVisible || showSearchBar || !hasValidKey) headerHeight = with(density) { size.height.toDp() }
                        }
                        .appHeaderSurface()
                        .padding(top = statusTopPad, bottom = 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp)
                    ) {
                        if (showBackButton) {
                            LiquidGlassIconButton(onClick = onBack) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.prev),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else if (showDrawerButton) {
                            LiquidGlassIconButton(onClick = onOpenDrawer) {
                                Icon(
                                    Icons.Rounded.Menu,
                                    contentDescription = stringResource(R.string.navigation_drawer_open),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.cloud_favorites),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (hasValidKey) {
                                Text(
                                    text = "$activeFolderName · " + stringResource(
                                        R.string.fav_loaded_count_format,
                                        displayedGalleries.size
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (hasValidKey) {
                            LiquidGlassIconButton(
                                onClick = { subBarVisible = true; showSearchBar = !showSearchBar },
                                highlighted = showSearchBar || searchQuery.isNotBlank()
                            ) {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = stringResource(R.string.search),
                                    tint = if (showSearchBar || searchQuery.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Box {
                                var showMore by remember { mutableStateOf(false) }
                                LiquidGlassIconButton(onClick = { showMore = true }) {
                                    Icon(
                                        Icons.Rounded.MoreVert,
                                        contentDescription = stringResource(R.string.more_actions),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = showMore,
                                    onDismissRequest = { showMore = false },
                                    shape = RoundedCornerShape(18.dp)
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.sort_select_type)) },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Sort, null) },
                                        onClick = {
                                            showMore = false
                                            showSortSheet = true
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.fav_folder_manage_title)) },
                                        leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, null) },
                                        onClick = {
                                            showMore = false
                                            showManageFoldersSheet = true
                                        }
                                    )
                                }
                            }
                        }
                        DensityCycleIconButton(
                            densityMode = globalDensity,
                            glass = true,
                            onCycle = { next ->
                                BrowseDensityStore.setMode(context, com.trikoma.app.sources.core.SourceId.NHENTAI, next)
                                layoutToastText = resources.getString(next.labelRes)
                            }
                        )
                    }

                    AnimatedVisibility(
                        visible = hasValidKey && (subBarVisible || showSearchBar),
                        enter = expandVertically(NClientMotion.snappySpring()) + fadeIn(NClientMotion.quickTween()),
                        exit = shrinkVertically(NClientMotion.snappySpring()) + fadeOut(NClientMotion.quickTween())
                    ) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = MdSpacing.md, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            item(key = "folder_all") {
                                FilterChip(
                                    selected = selectedFolderId == FILTER_ALL,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedFolderId = FILTER_ALL
                                    },
                                    label = { Text(stringResource(R.string.fav_folder_all), maxLines = 1) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Favorite,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                            if (folders.isNotEmpty()) {
                                item(key = "folder_uncat") {
                                    FilterChip(
                                        selected = selectedFolderId == FILTER_UNCATEGORIZED,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectedFolderId = FILTER_UNCATEGORIZED
                                        },
                                        label = { Text(stringResource(R.string.fav_folder_uncategorized), maxLines = 1) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.FolderOpen,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    )
                                }
                            }
                            items(folders, key = { "fc_${it.id}" }) { folder ->
                                FilterChip(
                                    selected = selectedFolderId == folder.id,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedFolderId = folder.id
                                    },
                                    label = {
                                        Text(
                                            text = "${folder.name} (${folder.count})",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(Color(folder.color))
                                        )
                                    }
                                )
                            }
                            item(key = "folder_add") {
                                AssistChip(
                                    onClick = { showCreateFolderDialog = true },
                                    label = { Text(stringResource(R.string.fav_folder_new), maxLines = 1) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = hasValidKey && showSearchBar,
                        enter = expandVertically(NClientMotion.expressiveSpring()) + fadeIn(),
                        exit = shrinkVertically(NClientMotion.snappySpring()) + fadeOut()
                    ) {
                        LiquidGlassSearchCapsule(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = stringResource(R.string.search),
                            onSearch = { keyboard?.hide() },
                            onClear = { searchQuery = "" },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = MdSpacing.md, vertical = 4.dp)
                        )
                    }
                }

                ReaderStatusBanner(
                    text = layoutToastText,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = listTopPad + MdSpacing.xs)
                )

                ScrollToTopFab(
                    visible = showScrollToTop,
                    onClick = { scope.launch { gridState.animateScrollToItem(0) } },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 12.dp, bottom = innerPadding.calculateBottomPadding() + bottomOverlayPadding + 12.dp)
                )
            }
        }
    }

    if (showSortSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSortSheet = false },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MdSpacing.md)
                    .padding(bottom = MdSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(MdSpacing.sm)
            ) {
                Text(
                    text = stringResource(R.string.sort_select_type),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.padding(horizontal = MdSpacing.xs)
                )
                LazyColumn(
                    modifier = Modifier.heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(CloudFavSortOption.entries, key = { it.name }) { opt ->
                        val selected = sortOption == opt
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                sortOption = opt
                                if (opt == CloudFavSortOption.RANDOM) randomSeed++
                                prefs.edit().putString("cloud_fav_sort", opt.name).apply()
                                showSortSheet = false
                                scope.launch { gridState.animateScrollToItem(0) }
                            },
                            shape = MaterialTheme.shapes.large,
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = MdSpacing.md, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(opt.labelRes),
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showManageFoldersSheet) {
        FavoriteFolderManageSheet(
            onMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            onDismiss = { showManageFoldersSheet = false }
        )
    }

    if (showCreateFolderDialog) {
        FavoriteFolderEditorDialog(
            onConfirm = { newName, color ->
                scope.launch {
                    val createdId = CloudFavoritesStore.createFolder(newName, color)
                    if (createdId <= 0) {
                        snackbarHostState.showSnackbar(resources.getString(R.string.duplicated_name))
                    } else {
                        selectedFolderId = createdId
                    }
                    showCreateFolderDialog = false
                }
            },
            onDismiss = { showCreateFolderDialog = false }
        )
    }

    pickerTarget?.let { target ->
        FavoriteFolderPickerSheet(
            gallery = target,
            isCloudFavorited = CloudFavoritesStore.resolvedFavoriteState(target.id, true),
            showRemoveCloudFavorite = true,
            onCloudFavorited = { },
            onRequireLogin = onOpenApiKey,
            onMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            onDismiss = { pickerTarget = null }
        )
    }
}
