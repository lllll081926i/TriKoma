package com.trikoma.app.ui.multisource

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.layout.onSizeChanged
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.trikoma.app.ui.components.LiquidGlassIconButton
import com.trikoma.app.ui.components.LiquidGlassSearchCapsule
import com.trikoma.app.ui.components.LiquidSegmentedTabBar
import com.trikoma.app.ui.theme.LocalDismissOverlaysTick
import com.trikoma.app.ui.theme.LocalLiquidGlassBackdrop
import com.trikoma.app.ui.theme.appHeaderSurface
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalDensity
import com.trikoma.app.ui.components.LocalPaneWidth
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.trikoma.app.R
import com.trikoma.app.settings.Global
import com.trikoma.app.sources.core.GalleryKey
import com.trikoma.app.sources.core.MultiSourceStore
import com.trikoma.app.sources.core.SourceId
import com.trikoma.app.sources.core.SourceManager
import com.trikoma.app.sources.core.SourceQuickAction
import com.trikoma.app.sources.core.UnifiedGallerySummary
import com.trikoma.app.sources.eh.EhAdvSearchParams
import com.trikoma.app.sources.eh.EhApiClient
import com.trikoma.app.sources.eh.EhCookieStore
import com.trikoma.app.sources.eh.EhFeedType
import com.trikoma.app.sources.eh.EhParsers
import com.trikoma.app.sources.jm.JmApiClient
import com.trikoma.app.sources.jm.JmNetwork
import com.trikoma.app.ui.components.EmptyStateView
import com.trikoma.app.ui.components.ScrollToTopFab
import com.trikoma.app.ui.components.TrackScrollDirection
import com.trikoma.app.ui.components.WithTooltip
import com.trikoma.app.ui.reader.ReaderStatusBanner
import com.trikoma.app.ui.theme.ExpressiveLoadingIndicator
import com.trikoma.app.ui.theme.ExpressiveWavyProgressBar
import com.trikoma.app.ui.theme.MdSpacing
import com.trikoma.app.ui.theme.NClientMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * JMComic & E-Hentai/ExHentai 统一发现与搜索页面：
 * - 极简纯粹顶栏（去站点徽标、去多余外部搜索键，左侧菜单+纯净搜索框+右侧 5 档密度切换/筛选）；
 * - 支持 5 种通用信息密度（信息流 / 单列大图 / 双列 / 三列紧凑 / 四列极密）；
 * - JM 推荐页按原生分区楼层横向滑块展示；排行榜带 #1/#2/#3 名次徽标；
 * - 接入 Activity 级 UnifiedBrowseViewModel，切源秒切零重载。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UnifiedBrowseScreen(
    sourceId: SourceId,
    browseViewModel: UnifiedBrowseViewModel,
    initialQuery: String = "",
    isChildSearchPage: Boolean = false,
    showDrawerButton: Boolean = true,
    onOpenDrawer: () -> Unit = {},
    onBack: () -> Unit = {},
    onSubmitChildSearch: (String) -> Unit = {},
    onOpenDetail: (UnifiedGallerySummary) -> Unit,
    onOpenDetailByKey: (GalleryKey) -> Unit,
    onScrollDirectionChanged: (Boolean) -> Unit = {},
    scrollToTopTrigger: Int = 0,
    bottomOverlayPadding: Dp = 0.dp
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val paneWidth = LocalPaneWidth.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val haptics = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val ehSession by EhCookieStore.session.collectAsStateWithLifecycle()
    val jmActiveHost by JmNetwork.activeApiHostFlow.collectAsStateWithLifecycle()

    // 主发现页复用 Activity 级按站点/按 Tab 缓存，子搜索页复用 ViewModel 内 LRU 搜索缓存（详情返回零刷新）
    val cacheState = remember(sourceId, isChildSearchPage, initialQuery) {
        if (isChildSearchPage) browseViewModel.searchStateFor(sourceId, initialQuery)
        else browseViewModel.stateFor(sourceId, context)
    }

    val densityFlow = remember(sourceId) { BrowseDensityStore.flowFor(context, sourceId) }
    val densityMode by densityFlow.collectAsStateWithLifecycle()
    var layoutToastText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(layoutToastText) {
        if (layoutToastText != null) {
            delay(1000)
            layoutToastText = null
        }
    }

    // 统一右上角筛选抽屉（零底部悬垂遮挡行）
    var showFilterSheet by remember { mutableStateOf(false) }

    var searchInput by rememberSaveable(sourceId, initialQuery) { mutableStateOf(initialQuery) }
    var activeQuery by rememberSaveable(sourceId, initialQuery) { mutableStateOf(initialQuery) }
    var showSearchHistory by remember { mutableStateOf(false) }
    var searchHistory by remember { mutableStateOf<List<String>>(emptyList()) }

    val dismissOverlaysTick = LocalDismissOverlaysTick.current
    LaunchedEffect(dismissOverlaysTick) {
        if (dismissOverlaysTick > 0) {
            showSearchHistory = false
            showFilterSheet = false
            keyboard?.hide()
            focusManager.clearFocus(force = true)
        }
    }

    val activeTabKey = if (activeQuery.isNotBlank()) -1 else cacheState.selectedTabIndex
    val activeTabCache = remember(cacheState, activeTabKey) { cacheState.tabCache(activeTabKey) }

    // 持久化各站点上次停留的子 Tab（仅主发现页）
    LaunchedEffect(sourceId, isChildSearchPage, cacheState.selectedTabIndex) {
        if (!isChildSearchPage) {
            SourceManager.setLastTabIndex(context, sourceId, cacheState.selectedTabIndex)
        }
    }

    // 聚焦搜索框/展开搜索历史时按返回键先收起输入与历史，再响应子标签回退或页面返回
    BackHandler(enabled = showSearchHistory) {
        showSearchHistory = false
        keyboard?.hide()
        focusManager.clearFocus()
    }
    BackHandler(enabled = !showSearchHistory && !isChildSearchPage && activeQuery.isBlank() && cacheState.selectedTabIndex > 0) {
        cacheState.selectedTabIndex = 0
    }

    var isLoading by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var subBarVisible by remember(sourceId) { mutableStateOf(true) }

    val gridState = androidx.compose.runtime.key(sourceId) { rememberLazyGridState() }
    val promoteListState = androidx.compose.runtime.key(sourceId) { rememberLazyListState() }
    val isPromoteTab = sourceId == SourceId.JMCOMIC && activeQuery.isBlank() && cacheState.selectedTabIndex == 0
    val showScrollToTop by remember(gridState, promoteListState, isPromoteTab) {
        derivedStateOf {
            if (isPromoteTab) promoteListState.firstVisibleItemIndex > 1
            else gridState.firstVisibleItemIndex > 2
        }
    }
    LaunchedEffect(sourceId, cacheState.selectedTabIndex, activeQuery) {
        subBarVisible = true
    }
    val onBrowseScrollDir: (Boolean) -> Unit = { scrollingUp ->
        subBarVisible = scrollingUp
        onScrollDirectionChanged(scrollingUp)
    }
    if (isPromoteTab) {
        TrackScrollDirection(promoteListState, onBrowseScrollDir)
    } else {
        TrackScrollDirection(gridState, onBrowseScrollDir)
    }
    val effectiveColumns = densityMode.columnsFor(paneWidth)

    val tabs = when (sourceId) {
        SourceId.JMCOMIC -> listOf(
            stringResource(R.string.tab_jm_recommend),
            stringResource(R.string.tab_jm_latest),
            stringResource(R.string.tab_jm_ranking),
            stringResource(R.string.tab_jm_weekly)
        )
        SourceId.EHENTAI -> listOf(
            stringResource(R.string.tab_eh_latest),
            stringResource(R.string.tab_eh_popular),
            stringResource(R.string.tab_eh_toplist),
            stringResource(R.string.tab_eh_watched)
        )
        SourceId.NHENTAI -> emptyList()
    }

    fun loadHistory() {
        scope.launch {
            searchHistory = withContext(Dispatchers.IO) { MultiSourceStore.getSearchHistory(sourceId) }
        }
    }

    val currentSignature = remember(
        sourceId,
        activeQuery,
        cacheState.selectedTabIndex,
        cacheState.jmSelectedCategory,
        cacheState.jmRankSort,
        cacheState.jmSearchSort,
        cacheState.jmSelectedWeekId,
        cacheState.jmWeekType,
        cacheState.ehFCatsMask,
        cacheState.ehAdvParams,
        cacheState.ehToplistType,
        ehSession.useExHentai,
        if (sourceId == SourceId.JMCOMIC) jmActiveHost else ""
    ) {
        "${sourceId.dbKey}|$activeQuery|${cacheState.selectedTabIndex}|${cacheState.jmSelectedCategory}|" +
            "${cacheState.jmRankSort}|${cacheState.jmSearchSort}|${cacheState.jmSelectedWeekId}|${cacheState.jmWeekType}|" +
            "${cacheState.ehFCatsMask}|${cacheState.ehAdvParams}|${cacheState.ehToplistType}|${ehSession.useExHentai}|" +
            if (sourceId == SourceId.JMCOMIC) jmActiveHost else ""
    }

    var activeLoadJob by remember { mutableStateOf<Job?>(null) }
    var loadSeq by remember { mutableIntStateOf(0) }
    DisposableEffect(Unit) {
        onDispose {
            loadSeq++
            activeLoadJob?.cancel()
        }
    }

    fun loadPage(reset: Boolean, clearOldOnSwitch: Boolean = false) {
        val targetTabKey = activeTabKey
        val tabCache = cacheState.tabCache(targetTabKey)
        if (reset) {
            if (clearOldOnSwitch) {
                tabCache.items.clear()
                if (!(sourceId == SourceId.JMCOMIC && activeQuery.isBlank() && cacheState.selectedTabIndex == 0)) {
                    tabCache.hasNextPage = false
                }
            }
            val isPromoteEmpty = sourceId == SourceId.JMCOMIC && activeQuery.isBlank() && cacheState.selectedTabIndex == 0 && tabCache.promoteSections.isEmpty()
            isLoading = clearOldOnSwitch || (tabCache.items.isEmpty() && (isPromoteEmpty || cacheState.selectedTabIndex != 0 || sourceId != SourceId.JMCOMIC))
            isRefreshing = !isLoading
            isLoadingMore = false
            errorMsg = null
        } else {
            if (isRefreshing || isLoadingMore || isLoading || !tabCache.hasNextPage) return
            isLoadingMore = true
        }

        val mySeq = ++loadSeq
        if (reset) activeLoadJob?.cancel()
        val sigSnapshot = currentSignature
        activeLoadJob = scope.launch {
            // JM 推荐页走楼层化接口
            if (sourceId == SourceId.JMCOMIC && activeQuery.isBlank() && cacheState.selectedTabIndex == 0 && reset) {
                JmApiClient.fetchPromoteSections(context).onSuccess { secs ->
                    if (mySeq != loadSeq) return@launch
                    tabCache.promoteSections = secs
                    tabCache.items.clear()
                    val seen = HashSet<String>()
                    secs.forEach { sec ->
                        sec.items.forEach { item ->
                            if (seen.add(item.key.compositeId)) tabCache.items.add(item)
                        }
                    }
                    tabCache.hasNextPage = false
                    tabCache.hasLoadedOnce = true
                    tabCache.lastLoadSignature = sigSnapshot
                    tabCache.recordFirstPageSnapshot()
                    errorMsg = null
                    browseViewModel.markPrimaryFirstLoadReady()
                }.onFailure { err ->
                    if (mySeq != loadSeq) return@launch
                    browseViewModel.markPrimaryFirstLoadReady()
                    val msg = err.message ?: resources.getString(R.string.failed)
                    if (tabCache.promoteSections.isEmpty()) {
                        errorMsg = msg
                    } else {
                        scope.launch {
                            val res = snackbarHostState.showSnackbar(msg, actionLabel = resources.getString(R.string.retry))
                            if (res == SnackbarResult.ActionPerformed && mySeq == loadSeq) loadPage(reset = true)
                        }
                    }
                }
                if (mySeq == loadSeq) {
                    isLoading = false
                    isRefreshing = false
                    isLoadingMore = false
                }
                return@launch
            }

            val result = when (sourceId) {
                SourceId.JMCOMIC -> {
                    val pageNum = if (reset) 1 else tabCache.nextPageNumber
                    when {
                        activeQuery.isNotBlank() -> JmApiClient.search(context, activeQuery, pageNum, cacheState.jmSearchSort)
                        cacheState.selectedTabIndex == 1 -> JmApiClient.fetchCategoryFilter(context, pageNum, cacheState.jmSelectedCategory, "")
                        cacheState.selectedTabIndex == 2 -> JmApiClient.fetchCategoryFilter(context, pageNum, cacheState.jmSelectedCategory, cacheState.jmRankSort)
                        else -> {
                            var pid = cacheState.jmSelectedWeekId
                            if (pid.isBlank()) {
                                val periods = JmApiClient.fetchWeekPeriods(context).getOrNull().orEmpty()
                                if (periods.isNotEmpty()) {
                                    cacheState.jmWeekPeriods = periods
                                    pid = periods.first().id
                                    cacheState.jmSelectedWeekId = pid
                                }
                            }
                            if (pid.isBlank()) Result.failure(IllegalStateException(resources.getString(R.string.no_entry_found)))
                            else JmApiClient.fetchWeekFilter(context, pid, cacheState.jmWeekType, pageNum)
                        }
                    }
                }
                SourceId.EHENTAI -> {
                    val cursor = if (reset) null else tabCache.nextCursor
                    val topPage = if (reset) 0 else tabCache.nextPageNumber
                    val feedType = when {
                        activeQuery.isNotBlank() -> EhFeedType.FRONT
                        cacheState.selectedTabIndex == 0 -> EhFeedType.FRONT
                        cacheState.selectedTabIndex == 1 -> EhFeedType.POPULAR
                        cacheState.selectedTabIndex == 2 -> EhFeedType.TOPLIST
                        else -> EhFeedType.WATCHED
                    }
                    EhApiClient.fetchFeed(
                        context = context,
                        feedType = feedType,
                        query = activeQuery,
                        fCatsExclusionMask = cacheState.ehFCatsMask,
                        advParams = cacheState.ehAdvParams,
                        nextCursor = cursor,
                        toplistType = cacheState.ehToplistType,
                        toplistPageZeroBased = topPage
                    )
                }
                SourceId.NHENTAI -> Result.failure(IllegalStateException("Unsupported"))
            }

            if (mySeq != loadSeq) return@launch
            result.onSuccess { page ->
                if (page.redirectGalleryKey != null) {
                    onOpenDetailByKey(page.redirectGalleryKey)
                    isLoading = false
                    isRefreshing = false
                    isLoadingMore = false
                    return@onSuccess
                }
                if (reset) {
                    tabCache.items.clear()
                    val seen = HashSet<String>(page.items.size)
                    page.items.forEach { if (seen.add(it.key.compositeId)) tabCache.items.add(it) }
                } else {
                    val existing = tabCache.items.mapTo(HashSet()) { it.key.compositeId }
                    page.items.forEach { if (existing.add(it.key.compositeId)) tabCache.items.add(it) }
                    tabCache.trimToWindow()
                }
                tabCache.hasNextPage = page.hasNextPage
                tabCache.nextPageNumber = page.nextPageNumber
                tabCache.nextCursor = page.nextCursor
                tabCache.hasLoadedOnce = true
                tabCache.lastLoadSignature = sigSnapshot
                if (reset) tabCache.recordFirstPageSnapshot()
                errorMsg = null
                browseViewModel.markPrimaryFirstLoadReady()
            }.onFailure { err ->
                browseViewModel.markPrimaryFirstLoadReady()
                val msg = err.message ?: resources.getString(R.string.failed)
                if (reset && tabCache.items.isEmpty()) {
                    errorMsg = msg
                } else {
                    scope.launch {
                        val res = snackbarHostState.showSnackbar(msg, actionLabel = resources.getString(R.string.retry))
                        if (res == SnackbarResult.ActionPerformed && mySeq == loadSeq) loadPage(reset)
                    }
                }
            }
            if (mySeq == loadSeq) {
                isLoading = false
                isRefreshing = false
                isLoadingMore = false
            }
        }
    }

    // 按 Tab 独立缓存：切到已加载的 Tab 零重载秒切，仅在首次进入、筛选签名变化或缓存超过 TTL 时请求网络
    var lastObservedSig by remember(sourceId) { mutableStateOf<String?>(null) }
    LaunchedEffect(currentSignature) {
        // 命中缓存也要使旧请求和重试回调失效。
        loadSeq++
        activeLoadJob?.cancel()
        isLoadingMore = false
        isRefreshing = false
        isLoading = false
        val sigChanged = lastObservedSig != null && lastObservedSig != currentSignature
        lastObservedSig = currentSignature
        if (sigChanged) {
            if (isPromoteTab) promoteListState.requestScrollToItem(0) else gridState.requestScrollToItem(0)
        }
        if (sourceId == SourceId.JMCOMIC && cacheState.jmCategories.isEmpty()) {
            launch { JmApiClient.fetchCategories(context).onSuccess { cacheState.jmCategories = it } }
        }
        val tabCache = cacheState.tabCache(activeTabKey)
        val signatureMismatch = tabCache.lastLoadSignature != currentSignature
        val expired = browseViewModel.isTabExpired(tabCache)
        if (!tabCache.hasLoadedOnce || signatureMismatch || expired) {
            val isFilterChangedOnLoadedTab = tabCache.hasLoadedOnce && signatureMismatch
            loadPage(reset = true, clearOldOnSwitch = isFilterChangedOnLoadedTab)
        } else {
            isLoading = false
            isRefreshing = false
            errorMsg = null
            browseViewModel.markPrimaryFirstLoadReady()
        }
    }

    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            if (isPromoteTab) promoteListState.animateScrollToItem(0) else gridState.animateScrollToItem(0)
        }
    }

    LaunchedEffect(sourceId, isChildSearchPage) {
        if (!isChildSearchPage) {
            SourceManager.quickActions.collect { action ->
                when (action) {
                    is SourceQuickAction.SelectBrowseTab -> {
                        if (action.source == sourceId) {
                            activeQuery = ""
                            searchInput = ""
                            cacheState.selectedTabIndex = action.tabIndex.coerceIn(0, (tabs.size - 1).coerceAtLeast(0))
                        }
                    }
                    is SourceQuickAction.OpenEhFilter -> {
                        if (sourceId == SourceId.EHENTAI) showFilterSheet = true
                    }
                    else -> Unit
                }
            }
        }
    }

    val shouldLoadMore by remember(gridState, effectiveColumns) {
        derivedStateOf {
            val total = gridState.layoutInfo.totalItemsCount
            val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - (effectiveColumns * 2)
        }
    }
    LaunchedEffect(activeTabCache, shouldLoadMore, activeTabCache.hasNextPage, activeTabCache.nextPageNumber, activeTabCache.nextCursor) {
        if (shouldLoadMore && activeTabCache.hasNextPage) loadPage(reset = false)
    }

    fun submitQuery(raw: String) {
        val q = raw.trim()
        keyboard?.hide()
        focusManager.clearFocus()
        showSearchHistory = false
        if (q.isEmpty()) {
            if (isChildSearchPage) activeQuery = ""
            return
        }
        if (Global.isKeepHistory()) {
            scope.launch(Dispatchers.IO) { MultiSourceStore.addSearchHistory(sourceId, q) }
        }

        val numeric = q.removePrefix("JM").removePrefix("jm").removePrefix("#")
        if (sourceId == SourceId.JMCOMIC && numeric.length >= 4 && numeric.all { it.isDigit() }) {
            onOpenDetailByKey(GalleryKey(SourceId.JMCOMIC, numeric))
            return
        }
        val ehMatch = Regex("""e[-x]hentai\.org/g/(\d+)/([0-9a-f]+)""").find(q)
        if (sourceId == SourceId.EHENTAI && ehMatch != null) {
            onOpenDetailByKey(GalleryKey(SourceId.EHENTAI, ehMatch.groupValues[1], ehMatch.groupValues[2]))
            return
        }
        if (!isChildSearchPage) {
            searchInput = ""
            onSubmitChildSearch(q)
        } else {
            activeQuery = q
        }
    }

    val isRankTab = (sourceId == SourceId.JMCOMIC && activeQuery.isBlank() && cacheState.selectedTabIndex == 2) ||
        (sourceId == SourceId.EHENTAI && activeQuery.isBlank() && cacheState.selectedTabIndex == 2)

    val showSegBar = !isChildSearchPage && activeQuery.isBlank() && tabs.isNotEmpty()
    val pullRefreshState = rememberPullToRefreshState()

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = bottomOverlayPadding)
            )
        }
    ) { scaffoldPadding ->
    val statusTopPad = scaffoldPadding.calculateTopPadding()
    val density = LocalDensity.current
    var headerHeight by remember(density, statusTopPad, sourceId, showSegBar) { mutableStateOf(statusTopPad + if (showSegBar) 98.dp else 52.dp) }
    val listTopPad = headerHeight + 4.dp
    val listBottomPad = scaffoldPadding.calculateBottomPadding() + bottomOverlayPadding + MdSpacing.md

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // 底层：全幅 120Hz 直通滚动内容流（零全屏离屏 FBO 拷贝，滑动全程单次绘制）
        AnimatedContent(
            targetState = Pair(sourceId, activeTabKey),
            transitionSpec = {
                val forward = targetState.second >= initialState.second
                (slideInHorizontally(tween(260, easing = NClientMotion.EmphasizedDecelerate)) { if (forward) it / 2 else -it / 2 } +
                    fadeIn(tween(200, easing = NClientMotion.EmphasizedDecelerate))) togetherWith
                    (slideOutHorizontally(tween(220, easing = NClientMotion.EmphasizedAccelerate)) { if (forward) -it / 3 else it / 3 } +
                        fadeOut(tween(160, easing = NClientMotion.EmphasizedAccelerate)))
            },
            label = "browseTabAnim",
            modifier = Modifier.fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
        ) { (curSource, curTab) ->
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { loadPage(reset = true) },
                state = pullRefreshState,
                indicator = {
                    PullToRefreshDefaults.Indicator(
                        state = pullRefreshState,
                        isRefreshing = isRefreshing,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = listTopPad)
                    )
                },
                modifier = Modifier.fillMaxSize()
            ) {
                val renderedTab = cacheState.tabCache(curTab)
                val showPromoteFloors = curSource == SourceId.JMCOMIC && curTab == 0 && renderedTab.promoteSections.isNotEmpty()
                val isPromoteSkeleton = curSource == SourceId.JMCOMIC && curTab == 0 && activeQuery.isBlank()
                val bodyState = when {
                    isLoading && !showPromoteFloors && renderedTab.items.isEmpty() -> "skeleton"
                    errorMsg != null && !showPromoteFloors && renderedTab.items.isEmpty() -> "error"
                    showPromoteFloors -> "promote"
                    renderedTab.items.isEmpty() -> "empty"
                    else -> "grid"
                }
                AnimatedContent(
                    targetState = bodyState,
                    transitionSpec = { fadeIn(NClientMotion.quickTween()) togetherWith fadeOut(NClientMotion.quickTween()) },
                    label = "browseBodyState",
                    modifier = Modifier.fillMaxSize()
                ) { bState ->
                when (bState) {
                    "skeleton" -> {
                        UnifiedFeedSkeleton(
                            densityMode = densityMode,
                            isPromoteFloors = isPromoteSkeleton,
                            contentPadding = PaddingValues(
                                start = 6.dp,
                                end = 6.dp,
                                top = listTopPad,
                                bottom = listBottomPad
                            )
                        )
                    }
                    "error" -> {
                        EmptyStateView(
                            icon = Icons.Rounded.WifiOff,
                            title = errorMsg ?: stringResource(R.string.failed),
                            actionLabel = stringResource(R.string.retry),
                            onAction = { loadPage(reset = true) },
                            modifier = Modifier.padding(top = listTopPad, bottom = listBottomPad)
                        )
                    }
                    "promote" -> {
                        val promoteCardWidth by animateDpAsState(
                            targetValue = when (densityMode) {
                                BrowseDensityMode.INFO_LIST -> 284.dp
                                BrowseDensityMode.GRID_2 -> 148.dp
                                BrowseDensityMode.GRID_3 -> 114.dp
                                BrowseDensityMode.GRID_4 -> 88.dp
                            },
                            animationSpec = NClientMotion.expressiveSpring(),
                            label = "promoteCardWidth"
                        )
                        LazyColumn(
                            state = promoteListState,
                            contentPadding = PaddingValues(
                                top = listTopPad + 2.dp,
                                bottom = listBottomPad
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(renderedTab.promoteSections, key = { it.id }, contentType = { "promote_section" }) { sec ->
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp)
                                    ) {
                                        Text(
                                            text = sec.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (sec.slug.isNotBlank()) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .clickable {
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        cacheState.jmSelectedCategory = sec.slug
                                                        cacheState.selectedTabIndex = 1
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                            ) {
                                                Text(
                                                    stringResource(R.string.action_more),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Icon(
                                                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(if (densityMode == BrowseDensityMode.GRID_4) 5.dp else 7.dp)
                                    ) {
                                        items(sec.items, key = { it.key.compositeId }, contentType = { densityMode.ordinal }) { item ->
                                            UnifiedDensityGalleryItem(
                                                summary = item,
                                                densityMode = densityMode,
                                                onClick = { onOpenDetail(item) },
                                                modifier = Modifier.width(promoteCardWidth)
                                            )
                                        }
                                    }
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.20f),
                                        modifier = Modifier.padding(top = 4.dp, start = 12.dp, end = 12.dp)
                                    )
                                }
                            }
                        }
                    }
                    "empty" -> {
                        EmptyStateView(
                            icon = Icons.Rounded.Search,
                            title = stringResource(R.string.no_entry_found),
                            actionLabel = stringResource(R.string.action_refresh),
                            onAction = { loadPage(reset = true) },
                            modifier = Modifier.padding(top = listTopPad, bottom = listBottomPad)
                        )
                    }
                    else -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(effectiveColumns),
                            state = gridState,
                            contentPadding = PaddingValues(
                                start = 6.dp,
                                end = 6.dp,
                                top = listTopPad,
                                bottom = listBottomPad
                            ),
                            horizontalArrangement = Arrangement.spacedBy(if (effectiveColumns >= 4) 4.dp else 6.dp),
                            verticalArrangement = Arrangement.spacedBy(if (densityMode.isListStyle) 7.dp else if (effectiveColumns >= 4) 4.dp else 6.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(
                                items = renderedTab.items,
                                key = { _, it -> it.key.compositeId },
                                contentType = { _, _ -> densityMode.ordinal }
                            ) { idx, summary ->
                                UnifiedDensityGalleryItem(
                                    summary = summary,
                                    densityMode = densityMode,
                                    rankNumber = if (isRankTab) idx + 1 else 0,
                                    onClick = { onOpenDetail(summary) }
                                )
                            }
                            if (isLoadingMore) {
                                item(key = "browse_loading_more", span = { GridItemSpan(maxLineSpan) }) {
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
            }
        }

        // 顶层：轻量化通透玻璃悬浮操控层（固定 listTopPad 彻底消除滚动折叠时的布局抖动）
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .onSizeChanged { size ->
                        if (subBarVisible || showSearchHistory || !showSegBar) headerHeight = with(density) { size.height.toDp() }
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
                    if (isChildSearchPage) {
                        LiquidGlassIconButton(
                            onClick = {
                                showSearchHistory = false
                                keyboard?.hide()
                                focusManager.clearFocus()
                                onBack()
                            }
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.prev),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else if (showDrawerButton) {
                        WithTooltip(stringResource(R.string.navigation_drawer_open)) {
                            LiquidGlassIconButton(
                                onClick = {
                                    showSearchHistory = false
                                    showFilterSheet = false
                                    keyboard?.hide()
                                    focusManager.clearFocus(force = true)
                                    onOpenDrawer()
                                }
                            ) {
                                Icon(
                                    Icons.Rounded.Menu,
                                    contentDescription = stringResource(R.string.navigation_drawer_open),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    LiquidGlassSearchCapsule(
                        value = searchInput,
                        onValueChange = { searchInput = it },
                        placeholder = stringResource(if (sourceId == SourceId.JMCOMIC) R.string.search_jm_hint else R.string.search),
                        onSearch = { submitQuery(searchInput) },
                        onClear = { searchInput = "" },
                        onFocusChanged = { focused ->
                            if (focused) {
                                loadHistory()
                                showSearchHistory = true
                            } else {
                                showSearchHistory = false
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )

                    val hasFilterOptions = sourceId == SourceId.EHENTAI ||
                        (sourceId == SourceId.JMCOMIC && (activeQuery.isNotBlank() || cacheState.selectedTabIndex in 1..3))
                    val isFilterActive = when (sourceId) {
                        SourceId.EHENTAI -> cacheState.ehFCatsMask > 0 || cacheState.ehAdvParams.isActive ||
                            (activeQuery.isBlank() && cacheState.selectedTabIndex == 2 && cacheState.ehToplistType != "15")
                        SourceId.JMCOMIC -> when {
                            activeQuery.isNotBlank() -> cacheState.jmSearchSort != "mr"
                            cacheState.selectedTabIndex == 1 -> cacheState.jmSelectedCategory != "0"
                            cacheState.selectedTabIndex == 2 -> cacheState.jmRankSort != "mv" || cacheState.jmSelectedCategory != "0"
                            cacheState.selectedTabIndex == 3 -> cacheState.jmWeekType != "hanman"
                            else -> false
                        }
                        SourceId.NHENTAI -> false
                    }

                    if (hasFilterOptions) {
                        LiquidGlassIconButton(
                            onClick = {
                                showSearchHistory = false
                                keyboard?.hide()
                                focusManager.clearFocus(force = true)
                                showFilterSheet = true
                            },
                            highlighted = isFilterActive
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FilterList,
                                contentDescription = stringResource(R.string.filter_category),
                                tint = if (isFilterActive) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    DensityCycleIconButton(
                        densityMode = densityMode,
                        glass = true,
                        onCycle = { nextMode ->
                            BrowseDensityStore.setMode(context, sourceId, nextMode)
                            layoutToastText = resources.getString(nextMode.labelRes)
                        }
                    )
                }

                // 可单条删除 / 清空的搜索历史条
                AnimatedVisibility(
                    visible = showSearchHistory && searchHistory.isNotEmpty(),
                    enter = expandVertically(NClientMotion.snappySpring()) + fadeIn(NClientMotion.quickTween()),
                    exit = shrinkVertically(NClientMotion.snappySpring()) + fadeOut(NClientMotion.quickTween())
                ) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = MdSpacing.md, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(searchHistory.take(10), key = { it }) { q ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    searchInput = q
                                    submitQuery(q)
                                },
                                leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                trailingIcon = {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.delete),
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clickable {
                                                scope.launch(Dispatchers.IO) {
                                                    MultiSourceStore.removeSearchHistory(sourceId, q)
                                                    loadHistory()
                                                }
                                            }
                                    )
                                },
                                label = { Text(q, maxLines = 1) }
                            )
                        }
                        item(key = "clear_all_hist") {
                            IconButton(
                                onClick = {
                                    scope.launch(Dispatchers.IO) {
                                        MultiSourceStore.clearSearchHistory(sourceId)
                                        loadHistory()
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = stringResource(R.string.action_clear_history), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // JM 作品 ID 即时直达胶囊
                val detectedJmId = remember(sourceId, searchInput) {
                    if (sourceId != SourceId.JMCOMIC) null else {
                        val cleaned = searchInput.trim().removePrefix("JM").removePrefix("jm").removePrefix("#")
                        cleaned.takeIf { it.length >= 4 && it.all(Char::isDigit) }
                    }
                }
                AnimatedVisibility(
                    visible = detectedJmId != null,
                    enter = expandVertically(NClientMotion.snappySpring()) + fadeIn(NClientMotion.quickTween()),
                    exit = shrinkVertically(NClientMotion.snappySpring()) + fadeOut(NClientMotion.quickTween())
                ) {
                    detectedJmId?.let { jmId ->
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                keyboard?.hide()
                                focusManager.clearFocus()
                                showSearchHistory = false
                                onOpenDetailByKey(GalleryKey(SourceId.JMCOMIC, jmId))
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tag,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "JM$jmId",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // 可拖动液态玻璃分段胶囊切换条（跟随页面上下滚动自动向上折叠 / 向下弹出）
                AnimatedVisibility(
                    visible = showSegBar && (subBarVisible || showSearchHistory),
                    enter = expandVertically(NClientMotion.snappySpring()) + fadeIn(NClientMotion.quickTween()),
                    exit = shrinkVertically(NClientMotion.snappySpring()) + fadeOut(NClientMotion.quickTween())
                ) {
                    val tabIcons = when (sourceId) {
                        SourceId.JMCOMIC -> listOf(
                            Icons.Rounded.AutoAwesome,
                            Icons.Rounded.Schedule,
                            Icons.Rounded.LocalFireDepartment,
                            Icons.AutoMirrored.Rounded.EventNote
                        )
                        SourceId.EHENTAI -> listOf(
                            Icons.Rounded.Explore,
                            Icons.Rounded.LocalFireDepartment,
                            Icons.Rounded.Leaderboard,
                            Icons.Rounded.Visibility
                        )
                        SourceId.NHENTAI -> emptyList()
                    }
                    LiquidSegmentedTabBar(
                        labels = tabs,
                        icons = tabIcons,
                        selectedIndex = cacheState.selectedTabIndex.coerceIn(0, (tabs.size - 1).coerceAtLeast(0)),
                        onSelect = { idx ->
                            if (cacheState.selectedTabIndex != idx) {
                                cacheState.selectedTabIndex = idx
                            } else {
                                scope.launch {
                                    if (sourceId == SourceId.JMCOMIC && idx == 0) promoteListState.animateScrollToItem(0)
                                    else gridState.animateScrollToItem(0)
                                }
                            }
                        },
                        modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 6.dp)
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
                onClick = {
                    scope.launch {
                        if (isPromoteTab) promoteListState.animateScrollToItem(0)
                        else gridState.animateScrollToItem(0)
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = scaffoldPadding.calculateBottomPadding() + bottomOverlayPadding + 12.dp)
            )
        }
    }
    }

    // 统一右上角筛选抽屉（详细修改当前站点的分类、排序、榜单周期、每周必看期数与高级筛选）
    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            if (sourceId == SourceId.EHENTAI) {
                var tempMask by remember(cacheState.ehFCatsMask) { mutableIntStateOf(cacheState.ehFCatsMask) }
                var tempRating by remember(cacheState.ehAdvParams) { mutableIntStateOf(cacheState.ehAdvParams.minRating) }
                var tempMinP by remember(cacheState.ehAdvParams) { mutableStateOf(cacheState.ehAdvParams.minPages) }
                var tempMaxP by remember(cacheState.ehAdvParams) { mutableStateOf(cacheState.ehAdvParams.maxPages) }
                var tempExpunged by remember(cacheState.ehAdvParams) { mutableStateOf(cacheState.ehAdvParams.includeExpunged) }
                var tempTorrent by remember(cacheState.ehAdvParams) { mutableStateOf(cacheState.ehAdvParams.hasTorrent) }
                var tempJump by remember(cacheState.ehAdvParams) { mutableStateOf(cacheState.ehAdvParams.jump) }
                var tempSeek by remember(cacheState.ehAdvParams) { mutableStateOf(cacheState.ehAdvParams.seek) }
                var tempTop by remember(cacheState.ehToplistType) { mutableStateOf(cacheState.ehToplistType) }

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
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
                            text = stringResource(R.string.filter_category),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        TextButton(onClick = {
                            cacheState.ehFCatsMask = 0
                            cacheState.ehAdvParams = EhAdvSearchParams()
                            cacheState.ehToplistType = "15"
                            showFilterSheet = false
                        }) { Text(stringResource(R.string.reset)) }
                    }

                    if (activeQuery.isBlank() && cacheState.selectedTabIndex == 2) {
                        Text(
                            text = stringResource(R.string.filter_period),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(
                                "15" to stringResource(R.string.eh_top_yesterday),
                                "13" to stringResource(R.string.eh_top_month),
                                "12" to stringResource(R.string.eh_top_year),
                                "11" to stringResource(R.string.eh_top_all)
                            ).forEach { (code, label) ->
                                FilterChip(selected = tempTop == code, onClick = { tempTop = code }, label = { Text(label) })
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        EhParsers.CATEGORY_BITMASKS.forEach { (catName, bit) ->
                            val included = (tempMask and bit) == 0
                            FilterChip(
                                selected = included,
                                onClick = { tempMask = if (included) tempMask or bit else tempMask and bit.inv() },
                                label = { Text(catName) }
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(0 to stringResource(R.string.fav_folder_all), 2 to "2★+", 3 to "3★+", 4 to "4★+", 5 to "5★").forEach { (r, label) ->
                            FilterChip(selected = tempRating == r, onClick = { tempRating = r }, label = { Text(label) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = tempMinP,
                            onValueChange = { tempMinP = it.filter(Char::isDigit) },
                            label = { Text("Min P") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = tempMaxP,
                            onValueChange = { tempMaxP = it.filter(Char::isDigit) },
                            label = { Text("Max P") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = tempTorrent, onClick = { tempTorrent = !tempTorrent }, label = { Text(stringResource(R.string.detail_torrents)) })
                        FilterChip(selected = tempExpunged, onClick = { tempExpunged = !tempExpunged }, label = { Text("Expunged") })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = tempJump,
                            onValueChange = { tempJump = it },
                            label = { Text("1w / 1m") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = tempSeek,
                            onValueChange = { tempSeek = it },
                            label = { Text("YYYY-MM") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            cacheState.ehToplistType = tempTop
                            cacheState.ehFCatsMask = tempMask
                            cacheState.ehAdvParams = EhAdvSearchParams(
                                minRating = tempRating,
                                minPages = tempMinP,
                                maxPages = tempMaxP,
                                includeExpunged = tempExpunged,
                                hasTorrent = tempTorrent,
                                jump = tempJump.trim(),
                                seek = tempSeek.trim()
                            )
                            showFilterSheet = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.ok)) }
                }
            } else if (sourceId == SourceId.JMCOMIC) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = MdSpacing.md)
                        .padding(bottom = MdSpacing.lg)
                ) {
                    Text(
                        text = stringResource(R.string.filter_category),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )

                    when {
                        activeQuery.isNotBlank() -> {
                            Text(stringResource(R.string.filter_sort), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(
                                    "mr" to stringResource(R.string.jm_sort_latest),
                                    "mv" to stringResource(R.string.jm_sort_views),
                                    "mp" to stringResource(R.string.jm_sort_pages),
                                    "tf" to stringResource(R.string.jm_sort_likes)
                                ).forEach { (code, label) ->
                                    FilterChip(
                                        selected = cacheState.jmSearchSort == code,
                                        onClick = {
                                            cacheState.jmSearchSort = code
                                            showFilterSheet = false
                                        },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                        cacheState.selectedTabIndex == 1 -> {
                            if (cacheState.jmCategories.isNotEmpty()) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    cacheState.jmCategories.forEach { cat ->
                                        FilterChip(
                                            selected = cacheState.jmSelectedCategory == cat.slug,
                                            onClick = {
                                                cacheState.jmSelectedCategory = cat.slug
                                                showFilterSheet = false
                                            },
                                            label = { Text(cat.name) }
                                        )
                                    }
                                }
                            }
                        }
                        cacheState.selectedTabIndex == 2 -> {
                            Text(stringResource(R.string.filter_ranking), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(
                                    "mv" to stringResource(R.string.jm_rank_all),
                                    "mv_m" to stringResource(R.string.jm_rank_month),
                                    "mv_w" to stringResource(R.string.jm_rank_week),
                                    "mv_t" to stringResource(R.string.jm_rank_day),
                                    "tf" to stringResource(R.string.jm_rank_likes)
                                ).forEach { (code, label) ->
                                    FilterChip(
                                        selected = cacheState.jmRankSort == code,
                                        onClick = { cacheState.jmRankSort = code },
                                        label = { Text(label) }
                                    )
                                }
                            }
                            if (cacheState.jmCategories.isNotEmpty()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                                Text(stringResource(R.string.filter_category), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    cacheState.jmCategories.forEach { cat ->
                                        FilterChip(
                                            selected = cacheState.jmSelectedCategory == cat.slug,
                                            onClick = { cacheState.jmSelectedCategory = cat.slug },
                                            label = { Text(cat.name) }
                                        )
                                    }
                                }
                            }
                        }
                        cacheState.selectedTabIndex == 3 -> {
                            Text(stringResource(R.string.filter_category), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(
                                    "hanman" to stringResource(R.string.jm_week_hanman),
                                    "manga" to stringResource(R.string.jm_week_manga),
                                    "another" to stringResource(R.string.jm_week_other)
                                ).forEach { (code, label) ->
                                    FilterChip(
                                        selected = cacheState.jmWeekType == code,
                                        onClick = { cacheState.jmWeekType = code },
                                        label = { Text(label) }
                                    )
                                }
                            }
                            if (cacheState.jmWeekPeriods.isNotEmpty()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                                Text(stringResource(R.string.filter_issue), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 260.dp)
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    cacheState.jmWeekPeriods.forEach { period ->
                                        val selected = cacheState.jmSelectedWeekId == period.id
                                        Surface(
                                            onClick = {
                                                cacheState.jmSelectedWeekId = period.id
                                                showFilterSheet = false
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceContainerLow,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                            ) {
                                                Text(
                                                    text = period.title,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (selected) {
                                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 保留兼容签名供其他组件调用（内部直接委托给 UnifiedDensityGalleryItem）。
 */
@Composable
fun UnifiedGalleryCard(
    summary: UnifiedGallerySummary,
    showSourceBadge: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    UnifiedDensityGalleryItem(
        summary = summary,
        densityMode = BrowseDensityMode.GRID_2,
        showSourceBadge = showSourceBadge,
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier
    )
}
