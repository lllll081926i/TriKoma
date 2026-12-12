package com.maxwai.nclientv3.ui.browse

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
import com.maxwai.nclientv3.ui.components.sharedGalleryCover
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maxwai.nclientv3.R
import com.maxwai.nclientv3.api.SimpleGallery
import com.maxwai.nclientv3.api.components.Gallery
import com.maxwai.nclientv3.api.components.Tag
import com.maxwai.nclientv3.api.enums.Language
import com.maxwai.nclientv3.api.enums.SortType
import com.maxwai.nclientv3.api.enums.TagStatus
import com.maxwai.nclientv3.async.database.Queries
import com.maxwai.nclientv3.settings.Global
import com.maxwai.nclientv3.ui.components.EmptyStateView
import com.maxwai.nclientv3.ui.components.GalleryCard
import com.maxwai.nclientv3.ui.components.GallerySkeletonGrid
import com.maxwai.nclientv3.ui.components.Md3ChoiceBottomSheet
import com.maxwai.nclientv3.ui.components.Md3SheetChoice
import com.maxwai.nclientv3.ui.components.RichListGalleryCard
import com.maxwai.nclientv3.ui.components.ScrollToTopFab
import com.maxwai.nclientv3.ui.components.TrackScrollDirection
import com.maxwai.nclientv3.ui.components.WaterfallGalleryCard
import com.maxwai.nclientv3.ui.components.WithTooltip
import com.maxwai.nclientv3.ui.components.computeAdaptiveColumns
import com.maxwai.nclientv3.ui.theme.MdSpacing
import com.maxwai.nclientv3.ui.theme.NClientMotion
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseScreen(
    viewModel: BrowseViewModel,
    showBackButton: Boolean,
    showDrawerButton: Boolean = false,
    onOpenDrawer: () -> Unit = {},
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenRandom: () -> Unit = {},
    onOpenGallery: (Gallery) -> Unit,
    onOpenSimpleGallery: ((SimpleGallery) -> Unit)? = null,
    onOpenLocalFolder: (File) -> Unit,
    onOpenOnlineFavorites: () -> Unit,
    onScrollDirectionChanged: (Boolean) -> Unit = {},
    bottomOverlayPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val focusManager = LocalFocusManager.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val gridState = rememberLazyGridState()
    val staggeredState = rememberLazyStaggeredGridState()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    var showSortSheet by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }

    // Direct inline editable search state inside TopAppBar (no extra popup search box!)
    var searchText by rememberSaveable { mutableStateOf(state.quickSearchQuery) }
    var searchFocused by remember { mutableStateOf(false) }
    val fuzzySuggestions = remember { mutableStateListOf<QuickSuggestion>() }

    var showFavoriteSearchBar by rememberSaveable { mutableStateOf(false) }
    var favoriteSearchText by rememberSaveable { mutableStateOf(state.favoriteQuery) }
    var isOpeningGallery by remember { mutableStateOf(false) }

    // 聚焦搜索建议面板时按返回键先收起建议并失焦，而不是直接退出页面
    BackHandler(enabled = searchFocused) {
        searchFocused = false
        focusManager.clearFocus()
    }

    // Sync clear when returning to normal home
    LaunchedEffect(state.mode, state.quickSearchQuery) {
        if (state.mode == BrowseMode.NORMAL && state.quickSearchQuery.isEmpty() && !searchFocused) {
            searchText = ""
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
    var prevLayoutMode by remember { mutableStateOf(state.layoutMode) }
    LaunchedEffect(state.layoutMode) {
        if (prevLayoutMode != state.layoutMode) {
            val fromWaterfall = prevLayoutMode == HomeLayoutMode.WATERFALL
            val toWaterfall = state.layoutMode == HomeLayoutMode.WATERFALL
            if (fromWaterfall && !toWaterfall) {
                gridState.scrollToItem(staggeredState.firstVisibleItemIndex)
            } else if (!fromWaterfall && toWaterfall) {
                staggeredState.scrollToItem(gridState.firstVisibleItemIndex)
            }
            prevLayoutMode = state.layoutMode
        }
    }

    fun submitDirectSearch(raw: String) {
        val trimmed = raw.trim()
        searchText = trimmed
        searchFocused = false
        focusManager.clearFocus()
        if (trimmed.isNotEmpty() && Global.isKeepHistory()) {
            val appCtx = context.applicationContext
            scope.launch(Dispatchers.IO) {
                Queries.SearchHistoryTable.add(appCtx, trimmed)
            }
        }
        viewModel.quickSearch(trimmed)
    }

    if (state.layoutMode == HomeLayoutMode.WATERFALL) {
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

    val shouldLoadMore by remember(state.layoutMode) {
        derivedStateOf {
            if (state.layoutMode == HomeLayoutMode.WATERFALL) {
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
        if (shouldLoadMore) {
            viewModel.loadNextPageIfNeeded()
        }
    }

    val showScrollToTop by remember(state.layoutMode) {
        derivedStateOf {
            if (state.layoutMode == HomeLayoutMode.WATERFALL) {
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
                actionLabel = context.getString(R.string.retry)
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

    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val baseCols = computeAdaptiveColumns(
        windowWidthDp = configuration.screenWidthDp,
        isLandscape = isLandscape,
        portraitPref = Global.getColPortMain(),
        landscapePref = Global.getColLandMain()
    )
    val columns = when (state.layoutMode) {
        HomeLayoutMode.WATERFALL -> baseCols
        HomeLayoutMode.COMPACT_GRID -> if (configuration.screenWidthDp >= 600) baseCols + 1 else maxOf(baseCols, 2)
        HomeLayoutMode.RICH_LIST -> when {
            configuration.screenWidthDp >= 1100 -> 3
            configuration.screenWidthDp >= 720 -> 2
            else -> 1
        }
    }

    val isFiltered = state.sortType != SortType.RECENT_ALL_TIME ||
        state.language != Language.ALL ||
        state.mode != BrowseMode.NORMAL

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

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = bottomOverlayPadding)
            )
        },
        topBar = {
            Column {
                TopAppBar(
                    scrollBehavior = scrollBehavior,
                    navigationIcon = {
                        if (showBackButton || (state.mode != BrowseMode.NORMAL && state.mode != BrowseMode.SEARCH)) {
                            IconButton(onClick = {
                                searchFocused = false
                                focusManager.clearFocus()
                                if (showBackButton) onBack() else {
                                    searchText = ""
                                    viewModel.switchToNormalHome()
                                }
                            }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.prev)
                                )
                            }
                        } else if (showDrawerButton) {
                            WithTooltip(stringResource(R.string.navigation_drawer_open)) {
                                IconButton(onClick = onOpenDrawer) {
                                    Icon(
                                        imageVector = Icons.Rounded.Menu,
                                        contentDescription = stringResource(R.string.navigation_drawer_open)
                                    )
                                }
                            }
                        }
                    },
                    title = {
                        if (state.mode == BrowseMode.NORMAL || state.mode == BrowseMode.SEARCH) {
                            // Direct editable inline search bar inside TopAppBar
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 12.dp, end = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (searchText.isEmpty()) {
                                            Text(
                                                text = stringResource(R.string.quick_search_hint),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        BasicTextField(
                                            value = searchText,
                                            onValueChange = { searchText = it },
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                color = MaterialTheme.colorScheme.onSurface
                                            ),
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                            keyboardActions = KeyboardActions(onSearch = {
                                                submitDirectSearch(searchText)
                                            }),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .onFocusChanged { focusState ->
                                                    searchFocused = focusState.isFocused
                                                }
                                        )
                                    }
                                    if (searchText.isNotEmpty()) {
                                        IconButton(
                                            onClick = {
                                                searchText = ""
                                                if (state.mode == BrowseMode.SEARCH) {
                                                    viewModel.switchToNormalHome()
                                                }
                                            },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = null,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            searchFocused = false
                                            focusManager.clearFocus()
                                            onOpenSearch()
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
                                }
                            }
                        } else if (showFavoriteSearchBar && state.mode == BrowseMode.FAVORITE) {
                            OutlinedTextField(
                                value = favoriteSearchText,
                                onValueChange = { favoriteSearchText = it },
                                placeholder = { Text(stringResource(R.string.search)) },
                                singleLine = true,
                                shape = RoundedCornerShape(50),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = {
                                    viewModel.searchOnlineFavorites(favoriteSearchText)
                                    showFavoriteSearchBar = false
                                }),
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Text(
                                text = state.title.ifBlank { stringResource(R.string.app_name) },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        // 1-tap 收藏当前列表为书签（搜索/标签/收藏模式均可用）
                        if (state.mode == BrowseMode.SEARCH || state.mode == BrowseMode.TAG) {
                            WithTooltip(stringResource(R.string.add_bookmark)) {
                                IconButton(onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val ok = viewModel.addBookmark()
                                    if (ok) {
                                        scope.launch {
                                            snackbarHostState.showSnackbar(context.getString(R.string.add_bookmark))
                                        }
                                    }
                                }) {
                                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = stringResource(R.string.add_bookmark))
                                }
                            }
                        }

                        // Direct 1-tap layout switcher (no popup menu!)
                        WithTooltip(stringResource(R.string.switch_layout)) {
                            IconButton(onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.cycleLayoutMode()
                            }) {
                                AnimatedContent(
                                    targetState = state.layoutMode,
                                    transitionSpec = {
                                        (scaleIn(NClientMotion.expressiveSpring()) + fadeIn()) togetherWith
                                            (scaleOut() + fadeOut())
                                    },
                                    label = "layoutIcon"
                                ) { mode ->
                                    Icon(
                                        imageVector = when (mode) {
                                            HomeLayoutMode.WATERFALL -> Icons.Rounded.Dashboard
                                            HomeLayoutMode.COMPACT_GRID -> Icons.Rounded.GridView
                                            HomeLayoutMode.RICH_LIST -> Icons.AutoMirrored.Rounded.ViewList
                                        },
                                        contentDescription = stringResource(R.string.switch_layout)
                                    )
                                }
                            }
                        }

                        if (state.mode == BrowseMode.FAVORITE) {
                            WithTooltip(stringResource(R.string.search)) {
                                IconButton(onClick = { showFavoriteSearchBar = !showFavoriteSearchBar }) {
                                    Icon(
                                        imageVector = if (showFavoriteSearchBar) Icons.Rounded.Close else Icons.Rounded.Search,
                                        contentDescription = stringResource(R.string.search)
                                    )
                                }
                            }
                            WithTooltip(stringResource(R.string.random_manga)) {
                                IconButton(onClick = { viewModel.openRandomOnlineFavorite() }) {
                                    Icon(Icons.Rounded.Shuffle, contentDescription = stringResource(R.string.random_manga))
                                }
                            }
                        }

                        if (state.mode == BrowseMode.TAG && state.canManageTag) {
                            val statusIcon = when (state.tagStatus) {
                                TagStatus.ACCEPTED -> Icons.Rounded.Check
                                TagStatus.AVOIDED -> Icons.Rounded.Close
                                else -> Icons.AutoMirrored.Rounded.HelpOutline
                            }
                            WithTooltip(stringResource(R.string.update_tag_status)) {
                                IconButton(onClick = { viewModel.toggleTagStatus() }) {
                                    Icon(statusIcon, contentDescription = stringResource(R.string.update_tag_status))
                                }
                            }
                        }
                    }
                )

                // Quick MD3 filter chips bar
                if (state.mode != BrowseMode.ID) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = MdSpacing.md, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs)
                    ) {
                        item {
                            FilterChip(
                                selected = state.sortType != SortType.RECENT_ALL_TIME,
                                onClick = { showSortSheet = true },
                                label = { Text(stringResource(state.sortType.nameId)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                        if (state.mode == BrowseMode.NORMAL) {
                            item {
                                FilterChip(
                                    selected = state.language != Language.ALL,
                                    onClick = { showLanguageSheet = true },
                                    label = { Text(stringResource(state.language.nameResId)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Language,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = false,
                                    onClick = onOpenRandom,
                                    label = { Text(stringResource(R.string.random)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Shuffle,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                        }
                        if (isFiltered) {
                            item {
                                FilterChip(
                                    selected = true,
                                    onClick = {
                                        searchText = ""
                                        searchFocused = false
                                        focusManager.clearFocus()
                                        viewModel.resetFilters()
                                    },
                                    label = { Text(stringResource(R.string.reset)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        val layoutDir = androidx.compose.ui.platform.LocalLayoutDirection.current
        val bottomPad = innerPadding.calculateBottomPadding() + bottomOverlayPadding + MdSpacing.md
        val startPad = innerPadding.calculateStartPadding(layoutDir) + MdSpacing.sm
        val endPad = innerPadding.calculateEndPadding(layoutDir) + MdSpacing.sm

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            val pullRefreshState = rememberPullToRefreshState()
            PullToRefreshBox(
                isRefreshing = state.isLoading && state.galleries.isNotEmpty(),
                onRefresh = { viewModel.refresh() },
                state = pullRefreshState,
                modifier = Modifier.fillMaxSize()
            ) {
                val contentKey = when {
                    state.galleries.isEmpty() && state.isLoading -> "skeleton"
                    state.galleries.isEmpty() && state.isEmptyResult -> "empty"
                    state.galleries.isEmpty() && state.errorMessage != null -> "error"
                    else -> state.layoutMode.name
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
                    top = MdSpacing.xs,
                    bottom = bottomPad
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = contentAlpha.value
                            translationY = contentOffsetY.value
                        }
                ) {
                    when (contentKey) {
                        "skeleton" -> {
                            GallerySkeletonGrid(
                                columns = columns,
                                contentPadding = listContentPadding,
                                isListMode = state.layoutMode == HomeLayoutMode.RICH_LIST,
                                isStaggered = state.layoutMode == HomeLayoutMode.WATERFALL
                            )
                        }
                        "empty" -> {
                            EmptyStateView(
                                title = stringResource(R.string.no_entry_found),
                                actionLabel = stringResource(R.string.retry),
                                onAction = { viewModel.refresh() }
                            )
                        }
                        "error" -> {
                            EmptyStateView(
                                title = state.errorMessage ?: stringResource(R.string.unable_to_connect_to_the_site),
                                actionLabel = stringResource(R.string.retry),
                                onAction = { viewModel.refresh() }
                            )
                        }
                        HomeLayoutMode.WATERFALL.name -> {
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
                                        onClick = { openGalleryItem(item) },
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = NClientMotion.quickTween(),
                                            fadeOutSpec = NClientMotion.exitTween(),
                                            placementSpec = NClientMotion.snappySpring()
                                        )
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
                        HomeLayoutMode.RICH_LIST.name -> {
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
                                        onClick = { openGalleryItem(item) },
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = NClientMotion.quickTween(),
                                            fadeOutSpec = NClientMotion.exitTween(),
                                            placementSpec = NClientMotion.snappySpring()
                                        )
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
                                        onClick = { openGalleryItem(item) },
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = NClientMotion.quickTween(),
                                            fadeOutSpec = NClientMotion.exitTween(),
                                            placementSpec = NClientMotion.snappySpring()
                                        )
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

            // 点击空白遮罩收起搜索建议面板与键盘
            AnimatedVisibility(
                visible = searchFocused && (fuzzySuggestions.isNotEmpty() || searchText.isNotBlank()),
                enter = fadeIn(NClientMotion.quickTween()),
                exit = fadeOut(NClientMotion.quickTween()),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.24f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            searchFocused = false
                            focusManager.clearFocus()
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
                    .padding(horizontal = MdSpacing.md, vertical = MdSpacing.xs)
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
                                            .padding(horizontal = MdSpacing.md, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm)
                                    ) {
                                        Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = item.query,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                is QuickSuggestion.TagItem -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                searchFocused = false
                                                focusManager.clearFocus()
                                                searchText = item.tag.name
                                                submitDirectSearch(item.tag.name)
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

            AnimatedVisibility(
                visible = isOpeningGallery,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            ScrollToTopFab(
                visible = showScrollToTop,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch {
                        if (state.layoutMode == HomeLayoutMode.WATERFALL) staggeredState.animateScrollToItem(0)
                        else gridState.animateScrollToItem(0)
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = MdSpacing.md,
                        bottom = bottomPad
                    )
            )
        }
    }

    if (showSortSheet) {
        Md3ChoiceBottomSheet(
            title = stringResource(R.string.sort_select_type),
            headerIcon = Icons.AutoMirrored.Rounded.Sort,
            selectedValue = state.sortType,
            options = SortType.entries.map { sort ->
                Md3SheetChoice(sort, stringResource(sort.nameId))
            },
            onSelect = { sort ->
                showSortSheet = false
                viewModel.updateSortType(sort)
                scope.launch {
                    if (state.layoutMode == HomeLayoutMode.WATERFALL) staggeredState.animateScrollToItem(0)
                    else gridState.animateScrollToItem(0)
                }
            },
            onDismiss = { showSortSheet = false }
        )
    }

    if (showLanguageSheet) {
        Md3ChoiceBottomSheet(
            title = stringResource(R.string.change_language),
            headerIcon = Icons.Rounded.Language,
            selectedValue = state.language,
            options = Language.getFilteredValuesArray().map { lang ->
                val flag = Global.getLanguageFlag(lang)
                val label = if (flag.isNotEmpty()) "$flag  ${stringResource(lang.nameResId)}" else stringResource(lang.nameResId)
                Md3SheetChoice(lang, label)
            },
            onSelect = { lang ->
                showLanguageSheet = false
                viewModel.updateLanguage(lang)
                scope.launch {
                    if (state.layoutMode == HomeLayoutMode.WATERFALL) staggeredState.animateScrollToItem(0)
                    else gridState.animateScrollToItem(0)
                }
            },
            onDismiss = { showLanguageSheet = false }
        )
    }
}
