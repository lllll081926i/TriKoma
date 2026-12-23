package com.trikoma.app.ui.browse

import android.content.Context
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.trikoma.app.ui.components.sharedGalleryCover
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.TextButton
import com.trikoma.app.ui.multisource.BrowseDensityMode
import com.trikoma.app.ui.multisource.BrowseDensityStore
import com.trikoma.app.ui.multisource.DensityCycleIconButton
import com.trikoma.app.ui.reader.ReaderStatusBanner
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
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.trikoma.app.ui.components.LiquidGlassIconButton
import com.trikoma.app.ui.components.LiquidGlassSearchCapsule
import com.trikoma.app.ui.theme.ExpressiveWavyProgressBar
import com.trikoma.app.ui.theme.LocalDismissOverlaysTick
import com.trikoma.app.ui.theme.LocalLiquidGlassBackdrop
import com.trikoma.app.ui.theme.appHeaderSurface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.trikoma.app.R
import com.trikoma.app.api.SimpleGallery
import com.trikoma.app.api.components.Gallery
import com.trikoma.app.api.components.Tag
import com.trikoma.app.api.enums.Language
import com.trikoma.app.api.enums.SortType
import com.trikoma.app.api.enums.TagStatus
import com.trikoma.app.async.database.Queries
import com.trikoma.app.settings.Global
import com.trikoma.app.ui.components.EmptyStateView
import com.trikoma.app.ui.components.GalleryCard
import com.trikoma.app.ui.components.GallerySkeletonGrid
import com.trikoma.app.ui.components.Md3ChoiceBottomSheet
import com.trikoma.app.ui.components.Md3SheetChoice
import com.trikoma.app.ui.components.RichListGalleryCard
import com.trikoma.app.ui.components.ScrollToTopFab
import com.trikoma.app.ui.components.TrackScrollDirection
import com.trikoma.app.ui.components.WaterfallGalleryCard
import com.trikoma.app.ui.components.WithTooltip
import com.trikoma.app.ui.components.computeAdaptiveColumns
import com.trikoma.app.ui.theme.MdSpacing
import com.trikoma.app.ui.theme.NClientMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private sealed interface QuickSuggestion {
    data class HistoryItem(val query: String) : QuickSuggestion
    data class TagItem(val tag: Tag) : QuickSuggestion
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BrowseScreen(
    viewModel: BrowseViewModel,
    showBackButton: Boolean,
    showDrawerButton: Boolean = false,
    onOpenDrawer: () -> Unit = {},
    onBack: () -> Unit,
    onOpenSearch: (String) -> Unit,
    onSubmitDirectSearch: ((String) -> Unit)? = null,
    onOpenTagSuggestion: ((Tag) -> Unit)? = null,
    onOpenGallery: (Gallery) -> Unit,
    onOpenSimpleGallery: ((SimpleGallery) -> Unit)? = null,
    onOpenLocalFolder: (File) -> Unit,
    onOpenOnlineFavorites: () -> Unit,
    onScrollDirectionChanged: (Boolean) -> Unit = {},
    scrollToTopTrigger: Int = 0,
    bottomOverlayPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val resources = LocalResources.current
    val windowWidth = LocalWindowInfo.current.containerDpSize.width
    val focusManager = LocalFocusManager.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val gridState = rememberLazyGridState()
    val staggeredState = rememberLazyStaggeredGridState()
    val filterResetKey = Triple(state.mode, state.sortType, state.quickSearchQuery)
    var lastFilterResetKey by remember { mutableStateOf(filterResetKey) }
    LaunchedEffect(filterResetKey) {
        if (lastFilterResetKey != filterResetKey) {
            lastFilterResetKey = filterResetKey
            gridState.scrollToItem(0)
            staggeredState.scrollToItem(0)
        }
    }
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    val globalDensity by remember { BrowseDensityStore.flowFor(context, com.trikoma.app.sources.core.SourceId.NHENTAI) }.collectAsState()
    val effectiveLayoutMode = when (globalDensity) {
        BrowseDensityMode.INFO_LIST -> HomeLayoutMode.RICH_LIST
        BrowseDensityMode.GRID_2 -> HomeLayoutMode.WATERFALL
        BrowseDensityMode.GRID_3, BrowseDensityMode.GRID_4 -> HomeLayoutMode.COMPACT_GRID
    }
    var layoutToastText by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(layoutToastText) {
        if (layoutToastText != null) {
            delay(950)
            layoutToastText = null
        }
    }

    var showFilterSheet by remember { mutableStateOf(false) }

    // Direct inline editable search state inside TopAppBar (root home does NOT save stale search text across process death)
    var searchText by if (showBackButton) {
        rememberSaveable { mutableStateOf(state.quickSearchQuery) }
    } else {
        remember { mutableStateOf("") }
    }
    var searchFocused by remember { mutableStateOf(false) }
    val fuzzySuggestions = remember { mutableStateListOf<QuickSuggestion>() }

    var showFavoriteSearchBar by rememberSaveable { mutableStateOf(false) }
    var favoriteSearchText by rememberSaveable { mutableStateOf(state.favoriteQuery) }
    var isOpeningGallery by remember { mutableStateOf(false) }

    // 聚焦搜索建议面板时按返回键先收起建议并失焦；若处于原地非推荐态且无独立路由栈，按返回恢复原推荐页
    BackHandler(enabled = searchFocused) {
        searchFocused = false
        focusManager.clearFocus()
    }
    BackHandler(enabled = !searchFocused && !showBackButton && state.mode != BrowseMode.NORMAL) {
        searchText = ""
        viewModel.switchToNormalHome()
    }

    // 与 ViewModel 的当前查询词保持双向同步（子搜索页回显当前关键词，首页回到推荐时清空输入框）
    LaunchedEffect(state.mode, state.quickSearchQuery) {
        if (!searchFocused) {
            when {
                state.mode == BrowseMode.NORMAL && state.quickSearchQuery.isEmpty() -> searchText = ""
                state.mode == BrowseMode.SEARCH && state.quickSearchQuery.isNotBlank() && searchText.isBlank() -> {
                    searchText = state.quickSearchQuery
                }
            }
        }
    }

    // 底部当前 Tab 二次点击：一键平滑滚回顶部
    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            if (effectiveLayoutMode == HomeLayoutMode.WATERFALL) {
                staggeredState.animateScrollToItem(0)
            } else {
                gridState.animateScrollToItem(0)
            }
        }
    }

    // 仅在搜索框聚焦时执行模糊联想查询，避免空闲或非聚焦状态做无谓的 SQLite/SharedPreferences 读取
    LaunchedEffect(searchText, searchFocused) {
        if (!searchFocused) return@LaunchedEffect
        val q = searchText.trim()
        if (q.isEmpty()) {
            val hist = withContext(Dispatchers.IO) {
                Queries.SearchHistoryTable.getAll(context.applicationContext, 6)
                    .map { QuickSuggestion.HistoryItem(it) }
            }
            fuzzySuggestions.clear()
            fuzzySuggestions.addAll(hist)
            return@LaunchedEffect
        }

        // Instant fuzzy suggestion query (220ms debounce)
        delay(220)
        val matched = withContext(Dispatchers.IO) {
            val results = ArrayList<QuickSuggestion>()
            val lower = q.lowercase(Locale.US)

            Queries.SearchHistoryTable.search(context.applicationContext, lower, 3)
                .forEach { results.add(QuickSuggestion.HistoryItem(it)) }

            Queries.TagTable.getFilterCursor(lower, null, false, false, 8)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    do {
                        val tag = Queries.TagTable.cursorToTag(cursor)
                        if (tag != null) {
                            results.add(QuickSuggestion.TagItem(tag))
                        }
                    } while (cursor.moveToNext())
                }
            }
            results
        }
        fuzzySuggestions.clear()
        fuzzySuggestions.addAll(matched)
    }

    // 同步状态颜色与屏蔽标签（从详情/标签页返回时自动生效）
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner, viewModel) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                viewModel.refreshStatusesAndSettings()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 切换瀑布流 / 网格 / 列表布局时保持大致滚动位置连贯
    var prevLayoutMode by remember { mutableStateOf(effectiveLayoutMode) }
    LaunchedEffect(effectiveLayoutMode) {
        if (prevLayoutMode != effectiveLayoutMode) {
            val fromWaterfall = prevLayoutMode == HomeLayoutMode.WATERFALL
            val toWaterfall = effectiveLayoutMode == HomeLayoutMode.WATERFALL
            if (fromWaterfall && !toWaterfall) {
                gridState.scrollToItem(staggeredState.firstVisibleItemIndex)
            } else if (!fromWaterfall && toWaterfall) {
                staggeredState.scrollToItem(gridState.firstVisibleItemIndex)
            }
            prevLayoutMode = effectiveLayoutMode
        }
    }

    fun submitDirectSearch(raw: String) {
        val trimmed = raw.trim()
        searchFocused = false
        focusManager.clearFocus()
        if (trimmed.isEmpty()) {
            searchText = ""
            if (!showBackButton && state.mode != BrowseMode.NORMAL) {
                viewModel.switchToNormalHome()
            }
            return
        }
        if (Global.isKeepHistory()) {
            val appCtx = context.applicationContext
            scope.launch(Dispatchers.IO) {
                Queries.SearchHistoryTable.add(appCtx, trimmed)
            }
        }
        // 在首页推荐页直接搜索时，通过导航压入独立搜索结果路由，确保原推荐列表与滚动位置原封不动保留；
        // 返回时瞬间回到最初推荐页原位置。已处于子搜索页时则原地刷新结果，避免堆叠多层搜索栈。
        if (!showBackButton && onSubmitDirectSearch != null) {
            searchText = ""
            onSubmitDirectSearch(trimmed)
        } else {
            searchText = trimmed
            viewModel.quickSearch(trimmed)
        }
    }

    if (effectiveLayoutMode == HomeLayoutMode.WATERFALL) {
        TrackScrollDirection(staggeredState, onScrollDirectionChanged)
    } else {
        TrackScrollDirection(gridState, onScrollDirectionChanged)
    }

    LaunchedEffect(state.pendingOpenGallery) {
        val pending = state.pendingOpenGallery
        if (pending != null) {
            viewModel.consumePendingOpenGallery()
            onOpenGallery(pending)
        }
    }

    val shouldLoadMore by remember(effectiveLayoutMode) {
        derivedStateOf {
            if (effectiveLayoutMode == HomeLayoutMode.WATERFALL) {
                val info = staggeredState.layoutInfo
                val total = info.totalItemsCount
                val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                total > 0 && lastVisible >= total - 4
            } else {
                val info = gridState.layoutInfo
                val total = info.totalItemsCount
                val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                total > 0 && lastVisible >= total - 4
            }
        }
    }

    LaunchedEffect(shouldLoadMore, state.galleries.size, state.isLoading, state.isLoadingMore) {
        if (shouldLoadMore && state.errorMessage == null) {
            viewModel.loadNextPageIfNeeded()
        }
    }

    val showScrollToTop by remember(effectiveLayoutMode) {
        derivedStateOf {
            if (effectiveLayoutMode == HomeLayoutMode.WATERFALL) {
                staggeredState.firstVisibleItemIndex > 2
            } else {
                gridState.firstVisibleItemIndex > 2
            }
        }
    }

    LaunchedEffect(state.errorMessage, state.galleries.isEmpty()) {
        val err = state.errorMessage
        if (err != null && !state.isEmptyResult && state.galleries.isNotEmpty()) {
            val res = snackbarHostState.showSnackbar(
                message = err,
                actionLabel = resources.getString(R.string.retry)
            )
            if (res == SnackbarResult.ActionPerformed) {
                if (state.currentPage < state.totalPages) {
                    viewModel.loadNextPageIfNeeded()
                } else {
                    viewModel.refresh()
                }
            }
        }
    }

    val columns = globalDensity.columnsFor(windowWidth)

    val isFiltered = if (showBackButton) {
        state.sortType != SortType.RECENT_ALL_TIME
    } else {
        state.sortType != SortType.RECENT_ALL_TIME ||
            state.language != Language.ALL ||
            state.mode != BrowseMode.NORMAL
    }

    fun openGalleryItem(item: SimpleGallery) {
        if (onOpenSimpleGallery != null) {
            onOpenSimpleGallery(item)
            return
        }
        isOpeningGallery = true
        viewModel.openGalleryById(
            simple = item,
            onLoaded = { loaded ->
                isOpeningGallery = false
                onOpenGallery(loaded)
            },
            onOfflineFallback = { folder ->
                isOpeningGallery = false
                onOpenLocalFolder(folder)
            },
            onError = { msg ->
                isOpeningGallery = false
                scope.launch { snackbarHostState.showSnackbar(msg) }
            }
        )
    }

    val dismissOverlaysTick = LocalDismissOverlaysTick.current
    LaunchedEffect(dismissOverlaysTick) {
        if (dismissOverlaysTick > 0) {
            searchFocused = false
            showFavoriteSearchBar = false
            showFilterSheet = false
            focusManager.clearFocus(force = true)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = bottomOverlayPadding)
            )
        }
    ) { innerPadding ->
        val layoutDir = androidx.compose.ui.platform.LocalLayoutDirection.current
        val statusTopPad = innerPadding.calculateTopPadding()
        val density = LocalDensity.current
        var headerHeight by remember(density, statusTopPad) { mutableStateOf(statusTopPad + 52.dp) }
        val listTopPad = headerHeight + 4.dp
        val bottomPad = innerPadding.calculateBottomPadding() + bottomOverlayPadding + MdSpacing.md
        val startPad = innerPadding.calculateStartPadding(layoutDir) + 6.dp
        val endPad = innerPadding.calculateEndPadding(layoutDir) + 6.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            val pullRefreshState = rememberPullToRefreshState()
            PullToRefreshBox(
                isRefreshing = state.isLoading && state.galleries.isNotEmpty(),
                onRefresh = { viewModel.refresh() },
                state = pullRefreshState,
                indicator = {
                    PullToRefreshDefaults.Indicator(
                        state = pullRefreshState,
                        isRefreshing = state.isLoading && state.galleries.isNotEmpty(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = listTopPad)
                    )
                },
                modifier = Modifier.fillMaxSize()
            ) {
                val contentKey = when {
                    state.galleries.isEmpty() && state.isLoading -> "skeleton"
                    state.galleries.isEmpty() && state.isEmptyResult -> "empty"
                    state.galleries.isEmpty() && state.errorMessage != null -> "error"
                    else -> "${effectiveLayoutMode.name}_${globalDensity.name}"
                }

                // 切换布局/排序/语言/加载态时平滑淡入微上浮
                val contentAlpha = remember { Animatable(1f) }
                val contentOffsetY = remember { Animatable(0f) }
                var hasAnimatedOnce by remember { mutableStateOf(false) }
                LaunchedEffect(contentKey, state.sortType, state.language) {
                    if (!hasAnimatedOnce) {
                        hasAnimatedOnce = true
                        return@LaunchedEffect
                    }
                    contentAlpha.snapTo(0.25f)
                    contentOffsetY.snapTo(18f)
                    launch { contentAlpha.animateTo(1f, tween(durationMillis = 220, easing = NClientMotion.EmphasizedDecelerate)) }
                    launch { contentOffsetY.animateTo(0f, tween(durationMillis = 250, easing = NClientMotion.EmphasizedDecelerate)) }
                }

                // 屏蔽标签命中集合已在 ViewModel 后台 IO 线程增量计算，主线程零开销直接读取
                val ignoredGalleryIds = state.ignoredGalleryIds
                val showLangBadge = state.language == Language.ALL
                val waterfallCoverShape = remember { RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp) }

                val listContentPadding = PaddingValues(
                    start = startPad,
                    end = endPad,
                    top = listTopPad,
                    bottom = bottomPad
                )

                val isContentTransitioning = contentAlpha.isRunning || contentOffsetY.isRunning
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (isContentTransitioning) {
                                Modifier.graphicsLayer {
                                    alpha = contentAlpha.value
                                    translationY = contentOffsetY.value
                                }
                            } else Modifier
                        )
                ) {
                    when {
                        contentKey == "skeleton" -> {
                            GallerySkeletonGrid(
                                columns = columns,
                                contentPadding = listContentPadding,
                                isListMode = effectiveLayoutMode == HomeLayoutMode.RICH_LIST,
                                isStaggered = effectiveLayoutMode == HomeLayoutMode.WATERFALL
                            )
                        }
                        contentKey == "empty" -> {
                            EmptyStateView(
                                title = stringResource(R.string.no_entry_found),
                                actionLabel = stringResource(R.string.retry),
                                onAction = { viewModel.refresh() }
                            )
                        }
                        contentKey == "error" -> {
                            EmptyStateView(
                                title = state.errorMessage ?: stringResource(R.string.unable_to_connect_to_the_site),
                                actionLabel = stringResource(R.string.retry),
                                onAction = { viewModel.refresh() }
                            )
                        }
                        effectiveLayoutMode == HomeLayoutMode.WATERFALL -> {
                            LazyVerticalStaggeredGrid(
                                columns = StaggeredGridCells.Fixed(columns),
                                state = staggeredState,
                                contentPadding = listContentPadding,
                                horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
                                verticalItemSpacing = MdSpacing.xs,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(
                                    items = state.galleries,
                                    key = { it.id },
                                    contentType = { "wf_card" }
                                ) { item ->
                                    WaterfallGalleryCard(
                                        title = item.title,
                                        thumbnailModel = item.thumbnail,
                                        language = item.language,
                                        tagList = item.tagList,
                                        statusColorInt = state.statusColors[item.id] ?: 0,
                                        hasIgnoredTags = item.id in ignoredGalleryIds,
                                        showLanguageBadge = showLangBadge,
                                        sharedCoverModifier = Modifier.sharedGalleryCover(
                                            galleryId = item.id,
                                            clipShape = waterfallCoverShape
                                        ),
                                        onClick = { openGalleryItem(item) }
                                    )
                                }
                                if (state.isLoadingMore) {
                                    item(
                                        key = "wf_loading_footer",
                                        span = StaggeredGridItemSpan.FullLine,
                                        contentType = "loading_footer"
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(MdSpacing.md),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                        }
                                    }
                                }
                            }
                        }
                        effectiveLayoutMode == HomeLayoutMode.RICH_LIST -> {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(columns),
                                state = gridState,
                                contentPadding = listContentPadding,
                                horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm),
                                verticalArrangement = Arrangement.spacedBy(MdSpacing.xs),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(
                                    items = state.galleries,
                                    key = { it.id },
                                    contentType = { "rich_card" }
                                ) { item ->
                                    RichListGalleryCard(
                                        id = item.id,
                                        title = item.title,
                                        thumbnailModel = item.thumbnail,
                                        language = item.language,
                                        tagList = item.tagList,
                                        statusColorInt = state.statusColors[item.id] ?: 0,
                                        hasIgnoredTags = item.id in ignoredGalleryIds,
                                        sharedCoverModifier = Modifier.sharedGalleryCover(
                                            galleryId = item.id,
                                            clipShape = MaterialTheme.shapes.medium
                                        ),
                                        onClick = { openGalleryItem(item) }
                                    )
                                }
                                if (state.isLoadingMore) {
                                    item(key = "rich_loading_footer", span = { GridItemSpan(maxLineSpan) }, contentType = "loading_footer") {
                                        Box(
                                            modifier = Modifier.fillMaxWidth().padding(MdSpacing.md),
                                            contentAlignment = Alignment.Center
                                        ) { CircularProgressIndicator(modifier = Modifier.size(28.dp)) }
                                    }
                                }
                            }
                        }
                        else -> {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(columns),
                                state = gridState,
                                contentPadding = listContentPadding,
                                horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
                                verticalArrangement = Arrangement.spacedBy(MdSpacing.xs),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(
                                    items = state.galleries,
                                    key = { it.id },
                                    contentType = { "gallery_card" }
                                ) { item ->
                                    GalleryCard(
                                        title = item.title,
                                        thumbnailModel = item.thumbnail,
                                        language = item.language,
                                        pageCount = item.pageCount,
                                        statusColorInt = state.statusColors[item.id] ?: 0,
                                        hasIgnoredTags = item.id in ignoredGalleryIds,
                                        showLanguageBadge = showLangBadge,
                                        sharedCoverModifier = Modifier.sharedGalleryCover(
                                            galleryId = item.id,
                                            clipShape = MaterialTheme.shapes.large
                                        ),
                                        onClick = { openGalleryItem(item) }
                                    )
                                }
                                if (state.isLoadingMore) {
                                    item(key = "grid_loading_footer", span = { GridItemSpan(maxLineSpan) }, contentType = "loading_footer") {
                                        Box(
                                            modifier = Modifier.fillMaxWidth().padding(MdSpacing.md),
                                            contentAlignment = Alignment.Center
                                        ) { CircularProgressIndicator(modifier = Modifier.size(28.dp)) }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 点击空白遮罩收起搜索建议面板与键盘（全屏拦截点击）
            AnimatedVisibility(
                visible = searchFocused,
                enter = fadeIn(NClientMotion.quickTween()),
                exit = fadeOut(NClientMotion.quickTween()),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.36f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            searchFocused = false
                            focusManager.clearFocus(force = true)
                        }
                )
            }

            // Fuzzy & Instant Search Suggestions Overlay directly anchored below TopBar
            AnimatedVisibility(
                visible = searchFocused && (fuzzySuggestions.isNotEmpty() || searchText.isNotBlank()),
                enter = expandVertically(NClientMotion.expressiveSpring()) + fadeIn(NClientMotion.quickTween()),
                exit = shrinkVertically(NClientMotion.snappySpring()) + fadeOut(NClientMotion.quickTween()),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = listTopPad + 4.dp, start = MdSpacing.md, end = MdSpacing.md)
            ) {
                ElevatedCard(
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 320.dp),
                        contentPadding = PaddingValues(vertical = MdSpacing.xs)
                    ) {
                        if (searchText.isNotBlank()) {
                            item(key = "direct_submit") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { submitDirectSearch(searchText) }
                                        .padding(horizontal = MdSpacing.md, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm)
                                ) {
                                    Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(
                                        text = "${stringResource(R.string.search)}: ${searchText.trim()}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                            }
                        }
                        items(fuzzySuggestions) { item ->
                            when (item) {
                                is QuickSuggestion.HistoryItem -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { submitDirectSearch(item.query) }
                                            .padding(start = MdSpacing.md, end = MdSpacing.xs, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm)
                                    ) {
                                        Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = item.query,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                fuzzySuggestions.remove(item)
                                                scope.launch(Dispatchers.IO) {
                                                    Queries.SearchHistoryTable.delete(item.query)
                                                }
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = stringResource(R.string.delete),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                                is QuickSuggestion.TagItem -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                searchFocused = false
                                                focusManager.clearFocus()
                                                if (!showBackButton && onOpenTagSuggestion != null) {
                                                    searchText = ""
                                                    onOpenTagSuggestion(item.tag)
                                                } else {
                                                    searchText = item.tag.name
                                                    submitDirectSearch(item.tag.name)
                                                }
                                            }
                                            .padding(horizontal = MdSpacing.md, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm)
                                    ) {
                                        Icon(Icons.Rounded.Tag, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = item.tag.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (item.tag.count > 0) {
                                            Text(
                                                text = item.tag.count.toString(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 不透明顶栏覆盖滚动内容。
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .onSizeChanged { size ->
                            headerHeight = with(density) { size.height.toDp() }
                        }
                        .appHeaderSurface()
                        .padding(top = statusTopPad, bottom = 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                    ) {
                        if (showBackButton || state.mode != BrowseMode.NORMAL) {
                            LiquidGlassIconButton(
                                onClick = {
                                    searchFocused = false
                                    focusManager.clearFocus()
                                    if (showBackButton) onBack() else {
                                        searchText = ""
                                        viewModel.switchToNormalHome()
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.prev),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else if (showDrawerButton) {
                            WithTooltip(stringResource(R.string.navigation_drawer_open)) {
                                LiquidGlassIconButton(
                                    onClick = {
                                        searchFocused = false
                                        showFavoriteSearchBar = false
                                        showFilterSheet = false
                                        focusManager.clearFocus(force = true)
                                        onOpenDrawer()
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Menu,
                                        contentDescription = stringResource(R.string.navigation_drawer_open),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        if (state.mode == BrowseMode.NORMAL || state.mode == BrowseMode.SEARCH) {
                            LiquidGlassSearchCapsule(
                                value = searchText,
                                onValueChange = { searchText = it },
                                placeholder = stringResource(R.string.quick_search_hint),
                                onSearch = { submitDirectSearch(searchText) },
                                onClear = {
                                    searchText = ""
                                    if (!showBackButton && state.mode == BrowseMode.SEARCH) {
                                        viewModel.switchToNormalHome()
                                    }
                                },
                                onFocusChanged = { searchFocused = it },
                                trailingContent = {
                                    IconButton(
                                        onClick = {
                                            val currentQuery = searchText.trim()
                                            searchFocused = false
                                            focusManager.clearFocus()
                                            onOpenSearch(currentQuery)
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Tune,
                                            contentDescription = stringResource(R.string.search_settings),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        } else if (showFavoriteSearchBar && state.mode == BrowseMode.FAVORITE) {
                            LiquidGlassSearchCapsule(
                                value = favoriteSearchText,
                                onValueChange = { favoriteSearchText = it },
                                placeholder = stringResource(R.string.search),
                                onSearch = {
                                    viewModel.searchOnlineFavorites(favoriteSearchText)
                                    showFavoriteSearchBar = false
                                },
                                onClear = { favoriteSearchText = "" },
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Box(
                                contentAlignment = Alignment.CenterStart,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .padding(horizontal = 4.dp)
                            ) {
                                Text(
                                    text = state.title.ifBlank { stringResource(R.string.app_name) },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (state.mode != BrowseMode.ID) {
                            LiquidGlassIconButton(
                                onClick = { showFilterSheet = true },
                                highlighted = isFiltered
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FilterList,
                                    contentDescription = stringResource(R.string.sort_select_type),
                                    tint = if (isFiltered) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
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

                        if (state.mode == BrowseMode.FAVORITE) {
                            LiquidGlassIconButton(onClick = { showFavoriteSearchBar = !showFavoriteSearchBar }) {
                                Icon(
                                    imageVector = if (showFavoriteSearchBar) Icons.Rounded.Close else Icons.Rounded.Search,
                                    contentDescription = stringResource(R.string.search),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            LiquidGlassIconButton(onClick = { viewModel.openRandomOnlineFavorite() }) {
                                Icon(
                                    Icons.Rounded.Shuffle,
                                    contentDescription = stringResource(R.string.random_manga),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        if (state.mode == BrowseMode.TAG && state.canManageTag) {
                            val statusIcon = when (state.tagStatus) {
                                TagStatus.ACCEPTED -> Icons.Rounded.Check
                                TagStatus.AVOIDED -> Icons.Rounded.Close
                                else -> Icons.AutoMirrored.Rounded.HelpOutline
                            }
                            LiquidGlassIconButton(onClick = { viewModel.toggleTagStatus() }) {
                                Icon(
                                    statusIcon,
                                    contentDescription = stringResource(R.string.update_tag_status),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }

                // 仅在点击跳转解析画廊元数据时悬浮展示进度条（不撑高顶栏、不与下拉刷新/骨架屏叠加双加载动画）
                AnimatedVisibility(
                    visible = isOpeningGallery,
                    enter = fadeIn(NClientMotion.quickTween()),
                    exit = fadeOut(NClientMotion.quickTween()),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = listTopPad)
                ) {
                    ExpressiveWavyProgressBar(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 2.dp)
                    )
                }

                ReaderStatusBanner(
                    text = layoutToastText,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = listTopPad + MdSpacing.xs)
                )

                ScrollToTopFab(
                    visible = showScrollToTop,
                    onClick = {
                        scope.launch {
                            if (effectiveLayoutMode == HomeLayoutMode.WATERFALL) staggeredState.animateScrollToItem(0)
                            else gridState.animateScrollToItem(0)
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(
                            end = 12.dp,
                            bottom = innerPadding.calculateBottomPadding() + bottomOverlayPadding + 12.dp
                        )
                )
            }
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = MdSpacing.md)
                    .padding(bottom = MdSpacing.lg)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.sort_select_type),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    if (isFiltered) {
                        TextButton(onClick = {
                            showFilterSheet = false
                            searchFocused = false
                            focusManager.clearFocus()
                            if (showBackButton) viewModel.resetSortOnly() else {
                                searchText = ""
                                viewModel.resetFilters()
                            }
                        }) { Text(stringResource(R.string.reset)) }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SortType.entries.forEach { sort ->
                        FilterChip(
                            selected = state.sortType == sort,
                            onClick = {
                                viewModel.updateSortType(sort)
                                scope.launch {
                                    if (effectiveLayoutMode == HomeLayoutMode.WATERFALL) staggeredState.animateScrollToItem(0)
                                    else gridState.animateScrollToItem(0)
                                }
                            },
                            label = { Text(stringResource(sort.nameId)) }
                        )
                    }
                }

                if (state.mode == BrowseMode.NORMAL) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                    Text(
                        text = stringResource(R.string.change_language),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Language.getFilteredValuesArray().forEach { lang ->
                            val flag = Global.getLanguageFlag(lang)
                            val label = if (flag.isNotEmpty()) "$flag ${stringResource(lang.nameResId)}" else stringResource(lang.nameResId)
                            FilterChip(
                                selected = state.language == lang,
                                onClick = {
                                    viewModel.updateLanguage(lang)
                                    scope.launch {
                                        if (effectiveLayoutMode == HomeLayoutMode.WATERFALL) staggeredState.animateScrollToItem(0)
                                        else gridState.animateScrollToItem(0)
                                    }
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }
    }
}
