package com.trikoma.app.ui.multisource

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalDensity
import com.trikoma.app.ui.components.LocalPaneWidth
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.trikoma.app.R
import com.trikoma.app.sources.core.SourceId
import com.trikoma.app.sources.core.SourceManager
import com.trikoma.app.sources.core.SourceQuickAction
import com.trikoma.app.sources.core.UnifiedFavoriteSlot
import com.trikoma.app.sources.core.UnifiedGallerySummary
import com.trikoma.app.sources.eh.EhApiClient
import com.trikoma.app.sources.eh.EhCookieStore
import com.trikoma.app.sources.eh.EhParsers
import com.trikoma.app.sources.jm.JmApiClient
import com.trikoma.app.sources.jm.JmNetwork
import com.trikoma.app.ui.components.EmptyStateView
import com.trikoma.app.ui.components.LiquidGlassIconButton
import com.trikoma.app.ui.components.LiquidGlassSearchCapsule
import com.trikoma.app.ui.components.LiquidSegmentedTabBar
import com.trikoma.app.ui.components.Md3ChoiceBottomSheet
import com.trikoma.app.ui.components.Md3ConfirmDialog
import com.trikoma.app.ui.components.Md3InputDialog
import com.trikoma.app.ui.components.Md3SheetChoice
import com.trikoma.app.ui.components.ScrollToTopFab
import com.trikoma.app.ui.components.TrackScrollDirection
import com.trikoma.app.ui.components.WithTooltip
import com.trikoma.app.ui.reader.ReaderStatusBanner
import com.trikoma.app.ui.theme.ExpressiveLoadingIndicator
import com.trikoma.app.ui.theme.ExpressiveWavyProgressBar
import com.trikoma.app.ui.theme.LocalDismissOverlaysTick
import com.trikoma.app.ui.theme.LocalLiquidGlassBackdrop
import com.trikoma.app.ui.theme.MdSpacing
import com.trikoma.app.ui.theme.NClientMotion
import com.trikoma.app.ui.theme.bottomEdgeGlassScrimBrush
import com.trikoma.app.ui.theme.liquidGlassSurface
import com.trikoma.app.ui.theme.appHeaderSurface
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * E-Hentai / ExHentai & JMComic 统一云端收藏页：
 * - E-Hentai 完整支持 10 色云端收藏夹切换、文件夹重命名（同步 uconfig.php）、长按移动/编辑云端备注/移出、
 *   多选批量移动与批量移除、标题/标签/备注三范围搜索、随机挑选与按收藏/发布时间排序；
 * - JMComic 支持云端收藏夹新建与切换、云端观看记录切换、排序与四档全局密度。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UnifiedFavoritesScreen(
    sourceId: SourceId,
    favoritesViewModel: UnifiedFavoritesViewModel,
    showDrawerButton: Boolean = true,
    onOpenDrawer: () -> Unit = {},
    onOpenDetail: (UnifiedGallerySummary) -> Unit,
    onOpenAccountHub: () -> Unit,
    onScrollDirectionChanged: (Boolean) -> Unit = {},
    bottomOverlayPadding: Dp = 0.dp
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val paneWidth = LocalPaneWidth.current
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val haptics = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }

    val ehSession by EhCookieStore.session.collectAsStateWithLifecycle()
    val jmProfile by JmNetwork.userProfile.collectAsStateWithLifecycle()
    val densityFlow = remember(sourceId) { BrowseDensityStore.flowFor(context, sourceId) }
    val densityMode by densityFlow.collectAsStateWithLifecycle()
    var layoutToastText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(layoutToastText) {
        if (layoutToastText != null) {
            delay(1000)
            layoutToastText = null
        }
    }

    val isLoggedIn = when (sourceId) {
        SourceId.EHENTAI -> ehSession.isLoggedIn
        SourceId.JMCOMIC -> jmProfile.isLoggedIn
        SourceId.NHENTAI -> false
    }

    // "cloud" | "watch" (JM only)
    var mode by rememberSaveable(sourceId) { mutableStateOf("cloud") }
    var selectedSlotId by rememberSaveable(sourceId) { mutableStateOf(if (sourceId == SourceId.EHENTAI) "a" else "0") }
    var sortKey by rememberSaveable(sourceId) { mutableStateOf(if (sourceId == SourceId.EHENTAI) "fs_f" else "mr") }
    var showEhSearchBar by rememberSaveable(sourceId) { mutableStateOf(false) }
    var ehFavSearchInput by rememberSaveable(sourceId) { mutableStateOf("") }
    var ehFavSearchQuery by rememberSaveable(sourceId) { mutableStateOf("") }
    var ehSearchName by rememberSaveable(sourceId) { mutableStateOf(true) }
    var ehSearchTags by rememberSaveable(sourceId) { mutableStateOf(true) }
    var ehSearchNote by rememberSaveable(sourceId) { mutableStateOf(true) }
    val accountIdentity = remember(sourceId, ehSession.memberId, jmProfile.uid) {
        when (sourceId) {
            SourceId.EHENTAI -> ehSession.memberId
            SourceId.JMCOMIC -> jmProfile.uid
            SourceId.NHENTAI -> ""
        }
    }
    var slots by remember(sourceId, accountIdentity) {
        mutableStateOf(favoritesViewModel.getCachedSlots(sourceId))
    }

    val effectiveUseEx = sourceId == SourceId.EHENTAI && ehSession.useExHentai
    val bucketSignature = remember(
        sourceId,
        mode,
        selectedSlotId,
        sortKey,
        ehFavSearchQuery,
        ehSearchName,
        ehSearchTags,
        ehSearchNote,
        effectiveUseEx
    ) {
        favoritesViewModel.buildUnifiedSignature(
            mode = mode,
            slotId = selectedSlotId,
            sortKey = sortKey,
            ehQuery = ehFavSearchQuery,
            ehSearchName = ehSearchName,
            ehSearchTags = ehSearchTags,
            ehSearchNote = ehSearchNote,
            useEx = effectiveUseEx
        )
    }
    val activeBucket = remember(sourceId, bucketSignature, accountIdentity, isLoggedIn) {
        favoritesViewModel.getUnifiedBucket(sourceId, bucketSignature)
    }
    val items = activeBucket.items
    var isLoading by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var isMutating by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val hasNextPage = activeBucket.hasNextPage
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }

    // E-Hentai 特色收藏管理状态：10 文件夹管理与重命名、单本操作弹窗、多选批量移动/删除
    var showEhMoreMenu by remember { mutableStateOf(false) }
    var showEhFolderManager by remember { mutableStateOf(false) }
    var renameTargetSlot by remember { mutableStateOf<UnifiedFavoriteSlot?>(null) }
    var itemActionTarget by remember { mutableStateOf<UnifiedGallerySummary?>(null) }
    var selectionMode by remember(sourceId) { mutableStateOf(false) }
    val selectedGids = remember(sourceId) { mutableStateListOf<String>() }
    var showBatchMoveSheet by remember { mutableStateOf(false) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }

    var subBarVisible by remember(sourceId) { mutableStateOf(true) }
    BackHandler(enabled = !selectionMode && showEhSearchBar) {
        showEhSearchBar = false
        subBarVisible = true
        keyboard?.hide()
    }
    BackHandler(enabled = selectionMode) {
        selectionMode = false
        selectedGids.clear()
    }
    BackHandler(enabled = !selectionMode && sourceId == SourceId.JMCOMIC && mode == "watch") {
        mode = "cloud"
    }

    val dismissOverlaysTick = LocalDismissOverlaysTick.current
    LaunchedEffect(dismissOverlaysTick) {
        if (dismissOverlaysTick > 0) {
            showEhSearchBar = false
            showEhMoreMenu = false
            showSortSheet = false
            keyboard?.hide()
        }
    }
    LaunchedEffect(sourceId, mode, selectedSlotId) {
        subBarVisible = true
    }

    val gridState = androidx.compose.runtime.key(sourceId) { rememberLazyGridState() }
    TrackScrollDirection(gridState) { scrollingUp ->
        subBarVisible = scrollingUp
        onScrollDirectionChanged(scrollingUp)
    }
    val showScrollToTop by remember(gridState) { derivedStateOf { gridState.firstVisibleItemIndex > 2 } }

    val effectiveColumns = densityMode.columnsFor(paneWidth)

    var activeLoadJob by remember { mutableStateOf<Job?>(null) }
    var loadSeq by remember { mutableIntStateOf(0) }
    DisposableEffect(Unit) {
        onDispose {
            loadSeq++
            activeLoadJob?.cancel()
        }
    }

    fun load(reset: Boolean) {
        val bucket = activeBucket
        if (reset) {
            isLoading = bucket.items.isEmpty()
            isRefreshing = bucket.items.isNotEmpty()
            isLoadingMore = false
            errorMsg = null
        } else {
            if (isRefreshing || isLoadingMore || isLoading || !bucket.hasNextPage) return
            isLoadingMore = true
        }

        val mySeq = ++loadSeq
        if (reset) activeLoadJob?.cancel()
        activeLoadJob = scope.launch {
            if (!isLoggedIn) {
                if (mySeq != loadSeq) return@launch
                bucket.items.clear()
                bucket.hasLoadedOnce = false
                errorMsg = resources.getString(R.string.not_logged_in)
                bucket.hasNextPage = false
                isLoading = false
                isRefreshing = false
                isLoadingMore = false
                return@launch
            }

            fun handleFailure(err: Throwable) {
                if (mySeq != loadSeq) return
                val msg = err.message ?: resources.getString(R.string.failed)
                if (reset && bucket.items.isEmpty()) {
                    errorMsg = msg
                } else {
                    scope.launch {
                        val res = snackbarHostState.showSnackbar(msg, actionLabel = resources.getString(R.string.retry))
                        if (res == SnackbarResult.ActionPerformed && mySeq == loadSeq) load(reset)
                    }
                }
            }

            when (sourceId) {
                SourceId.EHENTAI -> {
                    EhApiClient.fetchFavorites(
                        context = context,
                        favCat = selectedSlotId,
                        query = ehFavSearchQuery,
                        nextCursor = if (reset) null else bucket.nextCursor,
                        sortOrder = sortKey,
                        searchName = ehSearchName,
                        searchTags = ehSearchTags,
                        searchNote = ehSearchNote
                    ).onSuccess { (page, parsedSlots) ->
                        if (mySeq != loadSeq) return@launch
                        if (parsedSlots.isNotEmpty()) {
                            slots = parsedSlots
                            favoritesViewModel.updateSlots(SourceId.EHENTAI, parsedSlots)
                        }
                        if (reset) {
                            bucket.items.clear()
                            bucket.items.addAll(page.items.distinctBy { it.key.compositeId })
                        } else {
                            val seen = bucket.items.mapTo(HashSet()) { it.key.compositeId }
                            page.items.forEach { if (seen.add(it.key.compositeId)) bucket.items.add(it) }
                        }
                        bucket.hasNextPage = page.hasNextPage
                        bucket.nextCursor = page.nextCursor
                        bucket.hasLoadedOnce = true
                        bucket.loadedAtMs = System.currentTimeMillis()
                        errorMsg = null
                    }.onFailure(::handleFailure)
                }
                SourceId.JMCOMIC -> {
                    val pageNum = if (reset) 1 else bucket.nextPage
                    if (mode == "watch") {
                        JmApiClient.fetchWatchHistory(context, pageNum).onSuccess { page ->
                            if (mySeq != loadSeq) return@launch
                            if (reset) {
                                bucket.items.clear()
                                bucket.items.addAll(page.items.distinctBy { it.key.compositeId })
                            } else {
                                val seen = bucket.items.mapTo(HashSet()) { it.key.compositeId }
                                page.items.forEach { if (seen.add(it.key.compositeId)) bucket.items.add(it) }
                            }
                            bucket.hasNextPage = page.hasNextPage
                            bucket.nextPage = page.nextPageNumber
                            bucket.hasLoadedOnce = true
                            bucket.loadedAtMs = System.currentTimeMillis()
                            errorMsg = null
                        }.onFailure(::handleFailure)
                    } else {
                        JmApiClient.fetchFavorites(context, pageNum, sortKey, selectedSlotId).onSuccess { favRes ->
                            if (mySeq != loadSeq) return@launch
                            if (favRes.folders.isNotEmpty()) {
                                slots = favRes.folders
                                favoritesViewModel.updateSlots(SourceId.JMCOMIC, favRes.folders)
                            }
                            if (reset) {
                                bucket.items.clear()
                                bucket.items.addAll(favRes.items.distinctBy { it.key.compositeId })
                            } else {
                                val seen = bucket.items.mapTo(HashSet()) { it.key.compositeId }
                                favRes.items.forEach { if (seen.add(it.key.compositeId)) bucket.items.add(it) }
                            }
                            bucket.hasNextPage = favRes.hasNextPage
                            bucket.nextPage = pageNum + 1
                            bucket.hasLoadedOnce = true
                            bucket.loadedAtMs = System.currentTimeMillis()
                            errorMsg = null
                        }.onFailure(::handleFailure)
                    }
                }
                SourceId.NHENTAI -> Unit
            }
            if (mySeq == loadSeq) {
                isLoading = false
                isRefreshing = false
                isLoadingMore = false
            }
        }
    }

    var lastAppliedBucketSig by remember(sourceId) { mutableStateOf<String?>(null) }
    LaunchedEffect(sourceId, bucketSignature, isLoggedIn, accountIdentity) {
        // 命中缓存也要使旧请求和重试回调失效。
        loadSeq++
        activeLoadJob?.cancel()
        isLoadingMore = false
        isRefreshing = false
        isLoading = false
        selectionMode = false
        selectedGids.clear()
        val sigChanged = lastAppliedBucketSig != null && lastAppliedBucketSig != bucketSignature
        lastAppliedBucketSig = bucketSignature
        if (!isLoggedIn) {
            slots = emptyList()
            favoritesViewModel.invalidateSource(sourceId)
            load(reset = true)
            return@LaunchedEffect
        }
        val cachedSlots = favoritesViewModel.getCachedSlots(sourceId)
        if (cachedSlots.isNotEmpty()) {
            slots = cachedSlots
        }
        // 命中 ViewModel 内新鲜分桶缓存时秒开零重载；若用户切换了筛选/收藏夹则滚回顶部
        if (favoritesViewModel.isBucketFresh(activeBucket)) {
            if (sigChanged) gridState.requestScrollToItem(0)
            isLoading = false
            isRefreshing = false
            errorMsg = null
        } else {
            gridState.requestScrollToItem(0)
            load(reset = true)
        }
    }

    LaunchedEffect(sourceId) {
        SourceManager.quickActions.collect { action ->
            if (action is SourceQuickAction.OpenJmWatchHistory && sourceId == SourceId.JMCOMIC) {
                mode = "watch"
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
    LaunchedEffect(activeBucket, shouldLoadMore, hasNextPage, activeBucket.nextPage, activeBucket.nextCursor) {
        if (isLoggedIn && shouldLoadMore && hasNextPage) load(reset = false)
    }

    // 10 个 E-Hentai 文件夹（供管理弹窗、移动弹窗与单本编辑共用）
    val ehTenSlots = remember(slots) {
        val parsed = slots.filter { it.id != "a" && it.id.toIntOrNull() in 0..9 }
        if (parsed.size == 10) parsed
        else (0..9).map { idx ->
            parsed.firstOrNull { it.id == idx.toString() }
                ?: UnifiedFavoriteSlot(
                    id = idx.toString(),
                    name = "Favorites $idx",
                    count = 0,
                    colorHex = EhParsers.FAV_SLOT_COLORS.getOrElse(idx) { 0xFF607D8B }
                )
        }
    }

    val pullRefreshState = rememberPullToRefreshState()

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = bottomOverlayPadding + if (selectionMode) 68.dp else 0.dp)
            )
        }
    ) { innerPadding ->
        val statusTopPad = innerPadding.calculateTopPadding()
        val density = LocalDensity.current
        var headerHeight by remember(density, statusTopPad, sourceId, mode, isLoggedIn) { mutableStateOf(statusTopPad + if (isLoggedIn) 98.dp else 52.dp) }
        val listTopPad = headerHeight + 4.dp
        val listBottomPad = innerPadding.calculateBottomPadding() + bottomOverlayPadding + MdSpacing.md + if (selectionMode) 68.dp else 0.dp
        val contentPad = PaddingValues(
            start = 6.dp,
            end = 6.dp,
            top = listTopPad,
            bottom = listBottomPad
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { load(reset = true) },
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
                val viewState = when {
                    !isLoggedIn -> "need_login"
                    isLoading && items.isEmpty() -> "skeleton"
                    errorMsg != null && items.isEmpty() -> "error"
                    items.isEmpty() -> "empty"
                    else -> "content"
                }
                AnimatedContent(
                    targetState = viewState,
                    transitionSpec = { fadeIn(NClientMotion.quickTween()) togetherWith fadeOut(NClientMotion.quickTween()) },
                    label = "unifiedFavViewState",
                    modifier = Modifier.fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                ) { st ->
                    when (st) {
                        "need_login" -> EmptyStateView(
                            icon = Icons.Rounded.Key,
                            title = stringResource(R.string.not_logged_in),
                            actionLabel = stringResource(R.string.sign_in_now),
                            onAction = onOpenAccountHub,
                            modifier = Modifier.padding(top = listTopPad, bottom = listBottomPad)
                        )
                        "skeleton" -> UnifiedFeedSkeleton(
                            densityMode = densityMode,
                            contentPadding = contentPad
                        )
                        "error" -> EmptyStateView(
                            icon = Icons.Rounded.WifiOff,
                            title = errorMsg ?: stringResource(R.string.failed),
                            actionLabel = stringResource(R.string.retry),
                            onAction = { load(reset = true) },
                            modifier = Modifier.padding(top = listTopPad, bottom = listBottomPad)
                        )
                        "empty" -> EmptyStateView(
                            icon = Icons.Rounded.FavoriteBorder,
                            title = stringResource(R.string.no_entry_found),
                            actionLabel = stringResource(R.string.action_refresh),
                            onAction = { load(reset = true) },
                            modifier = Modifier.padding(top = listTopPad, bottom = listBottomPad)
                        )
                        else -> LazyVerticalGrid(
                            columns = GridCells.Fixed(effectiveColumns),
                            state = gridState,
                            contentPadding = contentPad,
                            horizontalArrangement = Arrangement.spacedBy(if (effectiveColumns >= 4) 4.dp else 6.dp),
                            verticalArrangement = Arrangement.spacedBy(if (densityMode.isListStyle) 7.dp else if (effectiveColumns >= 4) 4.dp else 6.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(
                                items = items,
                                key = { it.key.compositeId },
                                contentType = { densityMode.ordinal }
                            ) { summary ->
                                val gid = summary.key.galleryId
                                val isSelected = selectionMode && gid in selectedGids
                                Box(
                                    modifier = Modifier
                                        .animateItem(
                                            fadeInSpec = NClientMotion.quickTween(),
                                            fadeOutSpec = NClientMotion.exitTween(),
                                            placementSpec = NClientMotion.snappySpring()
                                        )
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(
                                                    width = 2.5.dp,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    shape = RoundedCornerShape(16.dp)
                                                )
                                            } else Modifier
                                        )
                                ) {
                                    UnifiedDensityGalleryItem(
                                        summary = summary,
                                        densityMode = densityMode,
                                        onClick = {
                                            if (selectionMode) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                if (gid in selectedGids) selectedGids.remove(gid) else selectedGids.add(gid)
                                            } else {
                                                onOpenDetail(summary)
                                            }
                                        },
                                        onLongClick = if (sourceId == SourceId.EHENTAI && isLoggedIn) ({
                                            if (selectionMode) {
                                                if (gid in selectedGids) selectedGids.remove(gid) else selectedGids.add(gid)
                                            } else {
                                                itemActionTarget = summary
                                            }
                                        }) else null
                                    )
                                    if (selectionMode) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary
                                            else Color.Black.copy(alpha = 0.45f),
                                            border = BorderStroke(1.5.dp, Color.White),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(8.dp)
                                                .size(24.dp)
                                        ) {
                                            if (isSelected) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onPrimary,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (isLoadingMore) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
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

            // 顶层通透玻璃悬浮操控层（固定 listTopPad，零滚动布局抖动）
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .onSizeChanged { size ->
                            if (subBarVisible || showEhSearchBar || selectionMode) headerHeight = with(density) { size.height.toDp() }
                        }
                        .appHeaderSurface()
                        .padding(top = statusTopPad, bottom = 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                    ) {
                        if (selectionMode) {
                            LiquidGlassIconButton(
                                onClick = {
                                    selectionMode = false
                                    selectedGids.clear()
                                }
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cancel),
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

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (selectionMode) {
                                    stringResource(R.string.eh_fav_selected_count, selectedGids.size)
                                } else stringResource(R.string.tab_favorites),
                                modifier = Modifier.weight(1f, fill = false),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!selectionMode && isLoggedIn && items.isNotEmpty()) {
                                val activeSlotCount = slots.firstOrNull { it.id == selectedSlotId }?.count ?: -1
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.82f)
                                ) {
                                    Text(
                                        text = if (activeSlotCount >= 0) "$activeSlotCount" else "${items.size}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        if (selectionMode) {
                            LiquidGlassIconButton(
                                onClick = {
                                    if (selectedGids.size == items.size && items.isNotEmpty()) {
                                        selectedGids.clear()
                                    } else {
                                        selectedGids.clear()
                                        selectedGids.addAll(items.map { it.key.galleryId })
                                    }
                                }
                            ) {
                                Icon(
                                    Icons.Rounded.SelectAll,
                                    contentDescription = stringResource(R.string.select_all),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else if (mode == "cloud" && isLoggedIn) {
                            if (sourceId == SourceId.EHENTAI) {
                                WithTooltip(stringResource(R.string.search)) {
                                    LiquidGlassIconButton(
                                        onClick = { subBarVisible = true; showEhSearchBar = !showEhSearchBar },
                                        highlighted = showEhSearchBar || ehFavSearchQuery.isNotBlank()
                                    ) {
                                        Icon(
                                            Icons.Rounded.Search,
                                            contentDescription = stringResource(R.string.search),
                                            tint = if (showEhSearchBar || ehFavSearchQuery.isNotBlank()) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                                Box {
                                    LiquidGlassIconButton(onClick = { showEhMoreMenu = true }) {
                                        Icon(
                                            Icons.Rounded.MoreVert,
                                            contentDescription = stringResource(R.string.more_actions),
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showEhMoreMenu,
                                        onDismissRequest = { showEhMoreMenu = false },
                                        shape = RoundedCornerShape(18.dp)
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.eh_fav_manage_folders)) },
                                            leadingIcon = { Icon(Icons.Rounded.FolderOpen, contentDescription = null) },
                                            onClick = {
                                                showEhMoreMenu = false
                                                showEhFolderManager = true
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.eh_fav_batch_select)) },
                                            leadingIcon = { Icon(Icons.Rounded.Checklist, contentDescription = null) },
                                            enabled = items.isNotEmpty(),
                                            onClick = {
                                                showEhMoreMenu = false
                                                selectionMode = true
                                                selectedGids.clear()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.random_manga)) },
                                            leadingIcon = { Icon(Icons.Rounded.Shuffle, contentDescription = null) },
                                            enabled = items.isNotEmpty(),
                                            onClick = {
                                                showEhMoreMenu = false
                                                items.randomOrNull()?.let { onOpenDetail(it) }
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.filter_sort)) },
                                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = null) },
                                            onClick = {
                                                showEhMoreMenu = false
                                                showSortSheet = true
                                            }
                                        )
                                    }
                                }
                            } else {
                                WithTooltip(stringResource(R.string.filter_sort)) {
                                    LiquidGlassIconButton(onClick = { showSortSheet = true }) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.Sort,
                                            contentDescription = stringResource(R.string.filter_sort),
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                            if (sourceId == SourceId.JMCOMIC) {
                                WithTooltip(stringResource(R.string.jm_folder_create)) {
                                    LiquidGlassIconButton(onClick = { showCreateFolderDialog = true }) {
                                        Icon(
                                            Icons.Rounded.CreateNewFolder,
                                            contentDescription = stringResource(R.string.jm_folder_create),
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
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
                        } else {
                            DensityCycleIconButton(
                                densityMode = densityMode,
                                glass = true,
                                onCycle = { nextMode ->
                                    BrowseDensityStore.setMode(context, sourceId, nextMode)
                                    layoutToastText = resources.getString(nextMode.labelRes)
                                }
                            )
                        }
                    }

                    // E-Hentai 展开式液态玻璃搜索框 + 标题/标签/备注三范围搜索筛选
                    AnimatedVisibility(
                        visible = sourceId == SourceId.EHENTAI && isLoggedIn && showEhSearchBar,
                        enter = expandVertically(NClientMotion.expressiveSpring()) + fadeIn(),
                        exit = shrinkVertically(NClientMotion.snappySpring()) + fadeOut()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 6.dp)
                        ) {
                            LiquidGlassSearchCapsule(
                                value = ehFavSearchInput,
                                onValueChange = { ehFavSearchInput = it },
                                placeholder = stringResource(R.string.search),
                                onSearch = {
                                    keyboard?.hide()
                                    ehFavSearchQuery = ehFavSearchInput.trim()
                                },
                                onClear = {
                                    ehFavSearchInput = ""
                                    ehFavSearchQuery = ""
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = ehSearchName,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        ehSearchName = !ehSearchName
                                    },
                                    label = { Text(stringResource(R.string.eh_fav_scope_title), style = MaterialTheme.typography.labelSmall) }
                                )
                                FilterChip(
                                    selected = ehSearchTags,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        ehSearchTags = !ehSearchTags
                                    },
                                    label = { Text(stringResource(R.string.eh_fav_scope_tags), style = MaterialTheme.typography.labelSmall) }
                                )
                                FilterChip(
                                    selected = ehSearchNote,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        ehSearchNote = !ehSearchNote
                                    },
                                    label = { Text(stringResource(R.string.eh_fav_scope_note), style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = sourceId == SourceId.JMCOMIC && subBarVisible,
                        enter = expandVertically(NClientMotion.snappySpring()) + fadeIn(NClientMotion.quickTween()),
                        exit = shrinkVertically(NClientMotion.snappySpring()) + fadeOut(NClientMotion.quickTween())
                    ) {
                        val jmModeLabels = listOf(
                            stringResource(R.string.jm_cloud_favorites),
                            stringResource(R.string.jm_watch_history)
                        )
                        val jmModeIcons = listOf(Icons.Rounded.FavoriteBorder, Icons.Rounded.History)
                        LiquidSegmentedTabBar(
                            labels = jmModeLabels,
                            icons = jmModeIcons,
                            selectedIndex = if (mode == "watch") 1 else 0,
                            onSelect = { idx -> mode = if (idx == 1) "watch" else "cloud" },
                            modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 6.dp)
                        )
                    }

                    // 10 色云端收藏夹快捷条（上滑自动折叠腾出视野，下滑/搜索/多选时弹出）
                    AnimatedVisibility(
                        visible = mode == "cloud" && isLoggedIn && slots.isNotEmpty() && (subBarVisible || showEhSearchBar || selectionMode),
                        enter = expandVertically(NClientMotion.snappySpring()) + fadeIn(NClientMotion.quickTween()),
                        exit = shrinkVertically(NClientMotion.snappySpring()) + fadeOut(NClientMotion.quickTween())
                    ) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(slots, key = { it.id }) { slot ->
                                FilterChip(
                                    selected = selectedSlotId == slot.id,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedSlotId = slot.id
                                    },
                                    leadingIcon = if (slot.colorHex != 0L && slot.id != "a") {
                                        {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(slot.colorHex))
                                            )
                                        }
                                    } else null,
                                    label = {
                                        Text(
                                            text = if (slot.count >= 0) "${slot.name} (${slot.count})" else slot.name,
                                            maxLines = 1
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                // 仅在云端批量提交变更时悬浮显示波浪进度条（绝不与首屏骨架屏或下拉刷新指示器叠加双加载动画）
                AnimatedVisibility(
                    visible = isMutating,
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

                // E-Hentai 批量管理悬浮液态玻璃底栏（移动至 0..9 / 批量移出收藏）
                AnimatedVisibility(
                    visible = selectionMode,
                    enter = slideInVertically(NClientMotion.expressiveSpring()) { it } + fadeIn(),
                    exit = slideOutVertically(NClientMotion.snappySpring()) { it } + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(bottomEdgeGlassScrimBrush())
                        .navigationBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, bottom = bottomOverlayPadding + 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 460.dp)
                            .height(56.dp)
                            .liquidGlassSurface(
                                shape = CircleShape,
                                blurRadius = 24.dp,
                                lensHeight = 14.dp,
                                lensAmount = 24.dp,
                                chromaticAberration = true,
                                highLegibility = true
                            )
                            .padding(horizontal = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            FilledTonalButton(
                                enabled = selectedGids.isNotEmpty() && !isMutating,
                                onClick = { showBatchMoveSheet = true },
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.eh_fav_move_to), maxLines = 1)
                            }
                            OutlinedButton(
                                enabled = selectedGids.isNotEmpty() && !isMutating,
                                onClick = { showBatchDeleteConfirm = true },
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    stringResource(R.string.eh_fav_remove),
                                    color = MaterialTheme.colorScheme.error,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                ScrollToTopFab(
                    visible = showScrollToTop && !selectionMode,
                    onClick = { scope.launch { gridState.animateScrollToItem(0) } },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 12.dp, bottom = listBottomPad)
                )
            }
        }
    }

    // 排序选择抽屉
    if (showSortSheet) {
        val options = when (sourceId) {
            SourceId.EHENTAI -> listOf(
                Md3SheetChoice("fs_f", stringResource(R.string.jm_sort_fav_time)),
                Md3SheetChoice("fs_p", stringResource(R.string.jm_sort_pub_time))
            )
            SourceId.JMCOMIC -> listOf(
                Md3SheetChoice("mr", stringResource(R.string.jm_sort_fav_latest)),
                Md3SheetChoice("mp", stringResource(R.string.jm_sort_update_latest))
            )
            SourceId.NHENTAI -> emptyList()
        }
        Md3ChoiceBottomSheet(
            title = stringResource(R.string.filter_sort),
            headerIcon = Icons.AutoMirrored.Rounded.Sort,
            selectedValue = sortKey,
            options = options,
            onSelect = { code ->
                sortKey = code
                showSortSheet = false
            },
            onDismiss = { showSortSheet = false }
        )
    }

    // E-Hentai 10 槽位文件夹总览与重命名管理抽屉
    if (showEhFolderManager && sourceId == SourceId.EHENTAI) {
        ModalBottomSheet(
            onDismissRequest = { showEhFolderManager = false },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = MdSpacing.md)
                    .padding(bottom = MdSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(MdSpacing.xs)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.eh_fav_manage_folders),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    TextButton(onClick = {
                        selectedSlotId = "a"
                        showEhFolderManager = false
                    }) {
                        Text(stringResource(R.string.fav_folder_all))
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(ehTenSlots, key = { it.id }) { slot ->
                        val isActive = selectedSlotId == slot.id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedSlotId = slot.id
                                    showEhFolderManager = false
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(Color(slot.colorHex))
                                )
                                Text(
                                    text = slot.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (slot.count >= 0) {
                                    Text(
                                        text = "${slot.count}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        renameTargetSlot = slot
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = stringResource(R.string.eh_fav_rename_folder),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // E-Hentai 文件夹重命名弹窗（同步 uconfig.php）
    renameTargetSlot?.let { target ->
        val slotIdx = target.id.toIntOrNull()
        Md3InputDialog(
            title = stringResource(R.string.eh_fav_rename_folder),
            initialValue = target.name,
            label = stringResource(R.string.jm_folder_name_hint),
            icon = Icons.Rounded.Edit,
            onConfirm = { newName ->
                renameTargetSlot = null
                if (slotIdx != null) {
                    scope.launch {
                        isMutating = true
                        val res = EhApiClient.renameFavoriteFolders(context, mapOf(slotIdx to newName))
                        isMutating = false
                        if (res.isSuccess) {
                            favoritesViewModel.invalidateSource(sourceId)
                            snackbarHostState.showSnackbar(resources.getString(R.string.eh_fav_saved))
                            load(reset = true)
                        } else {
                            snackbarHostState.showSnackbar(res.exceptionOrNull()?.message ?: resources.getString(R.string.failed))
                        }
                    }
                }
            },
            onDismiss = { renameTargetSlot = null }
        )
    }

    // E-Hentai 长按单本收藏管理弹窗（切换 10 色收藏夹 / 编辑云端备注 / 移出收藏 / 进入多选）
    itemActionTarget?.let { target ->
        EhFavItemManageSheet(
            summary = target,
            slots = ehTenSlots,
            isEx = ehSession.useExHentai,
            onDismiss = { itemActionTarget = null },
            onEnterMultiSelect = {
                itemActionTarget = null
                selectionMode = true
                selectedGids.clear()
                selectedGids.add(target.key.galleryId)
            },
            onSave = { chosenSlot, noteText ->
                itemActionTarget = null
                scope.launch {
                    isMutating = true
                    val res = EhApiClient.mutateFavorite(
                        context = context,
                        gid = target.key.galleryId,
                        token = target.key.token,
                        favSlot = chosenSlot,
                        note = noteText,
                        isEx = ehSession.useExHentai
                    )
                    isMutating = false
                    if (res.isSuccess) {
                        favoritesViewModel.invalidateSource(sourceId)
                        snackbarHostState.showSnackbar(
                            resources.getString(if (chosenSlot == null) R.string.removed_from_cloud_favorites else R.string.eh_fav_saved)
                        )
                        load(reset = true)
                    } else {
                        snackbarHostState.showSnackbar(res.exceptionOrNull()?.message ?: resources.getString(R.string.failed))
                    }
                }
            }
        )
    }

    // E-Hentai 批量移动到 0..9 收藏夹弹窗
    if (showBatchMoveSheet) {
        ModalBottomSheet(
            onDismissRequest = { showBatchMoveSheet = false },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = MdSpacing.md)
                    .padding(bottom = MdSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(MdSpacing.xs)
            ) {
                Text(
                    text = "${stringResource(R.string.eh_fav_move_to)} (${selectedGids.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                LazyColumn(
                    modifier = Modifier.heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(ehTenSlots, key = { it.id }) { slot ->
                        val slotIdx = slot.id.toIntOrNull() ?: return@items
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    val gidsCopy = selectedGids.toList()
                                    showBatchMoveSheet = false
                                    scope.launch {
                                        isMutating = true
                                        val res = EhApiClient.batchModifyFavorites(context, gidsCopy, slotIdx, selectedSlotId)
                                        isMutating = false
                                        if (res.isSuccess) {
                                            favoritesViewModel.invalidateSource(sourceId)
                                            selectionMode = false
                                            selectedGids.clear()
                                            snackbarHostState.showSnackbar(resources.getString(R.string.eh_fav_saved))
                                            load(reset = true)
                                        } else {
                                            snackbarHostState.showSnackbar(res.exceptionOrNull()?.message ?: resources.getString(R.string.failed))
                                        }
                                    }
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 11.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(Color(slot.colorHex))
                                )
                                Text(
                                    text = slot.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${slot.count}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // E-Hentai 批量移出收藏确认弹窗
    if (showBatchDeleteConfirm) {
        Md3ConfirmDialog(
            title = stringResource(R.string.eh_fav_remove),
            message = stringResource(R.string.eh_fav_remove_confirm, selectedGids.size),
            confirmText = stringResource(R.string.eh_fav_remove),
            isDestructive = true,
            onConfirm = {
                val gidsCopy = selectedGids.toList()
                showBatchDeleteConfirm = false
                scope.launch {
                    isMutating = true
                    val res = EhApiClient.batchModifyFavorites(context, gidsCopy, null, selectedSlotId)
                    isMutating = false
                    if (res.isSuccess) {
                        favoritesViewModel.invalidateSource(sourceId)
                        selectionMode = false
                        selectedGids.clear()
                        snackbarHostState.showSnackbar(resources.getString(R.string.removed_from_cloud_favorites))
                        load(reset = true)
                    } else {
                        snackbarHostState.showSnackbar(res.exceptionOrNull()?.message ?: resources.getString(R.string.failed))
                    }
                }
            },
            onDismiss = { showBatchDeleteConfirm = false }
        )
    }

    // JM 新建收藏夹弹窗
    if (showCreateFolderDialog) {
        var folderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(stringResource(R.string.jm_folder_create)) },
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = { Text(stringResource(R.string.jm_folder_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = folderName.isNotBlank(),
                    onClick = {
                        val name = folderName.trim()
                        showCreateFolderDialog = false
                        scope.launch {
                            val result = JmApiClient.createFavoriteFolder(context, name)
                            snackbarHostState.showSnackbar(
                                if (result.isSuccess) resources.getString(R.string.jm_folder_created)
                                else result.exceptionOrNull()?.message ?: resources.getString(R.string.failed)
                            )
                            if (result.isSuccess) {
                                favoritesViewModel.invalidateSource(sourceId)
                                load(reset = true)
                            }
                        }
                    }
                ) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolderDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

/**
 * E-Hentai 长按单本收藏管理抽屉：
 * - 实时拉取云端当前槽位与备注；
 * - 支持一键切换 0..9 彩色收藏夹、修改云端备注、移出收藏或进入多选批量模式。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EhFavItemManageSheet(
    summary: UnifiedGallerySummary,
    slots: List<UnifiedFavoriteSlot>,
    isEx: Boolean,
    onDismiss: () -> Unit,
    onEnterMultiSelect: () -> Unit,
    onSave: (targetSlot: Int?, note: String) -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var chosenSlot by remember(summary.key) { mutableIntStateOf(summary.favoriteSlot ?: 0) }
    var noteInput by remember(summary.key) { mutableStateOf(summary.favoriteNote) }
    var loadingPopup by remember(summary.key) { mutableStateOf(true) }

    LaunchedEffect(summary.key) {
        val popup = EhApiClient.fetchFavoritePopup(context, summary.key.galleryId, summary.key.token, isEx).getOrNull()
        if (popup != null) {
            popup.selectedSlot?.let { chosenSlot = it }
            if (popup.note.isNotBlank() || noteInput.isBlank()) {
                noteInput = popup.note
            }
        }
        loadingPopup = false
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(MdSpacing.sm),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = MdSpacing.md)
                .padding(bottom = MdSpacing.lg)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = summary.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onEnterMultiSelect) {
                    Icon(Icons.Rounded.Checklist, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.eh_fav_batch_select))
                }
            }

            if (loadingPopup) {
                ExpressiveWavyProgressBar(modifier = Modifier.fillMaxWidth())
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                slots.forEach { slot ->
                    val idx = slot.id.toIntOrNull() ?: return@forEach
                    FilterChip(
                        selected = chosenSlot == idx,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            chosenSlot = idx
                        },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(slot.colorHex))
                            )
                        },
                        label = { Text(slot.name, maxLines = 1) }
                    )
                }
            }

            OutlinedTextField(
                value = noteInput,
                onValueChange = { noteInput = it.take(200) },
                label = { Text(stringResource(R.string.eh_fav_note_label)) },
                placeholder = { Text(stringResource(R.string.eh_fav_note_hint)) },
                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.StickyNote2, contentDescription = null, modifier = Modifier.size(18.dp)) },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSave(null, "")
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.eh_fav_remove), color = MaterialTheme.colorScheme.error)
                }
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSave(chosenSlot, noteInput.trim())
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.ok))
                }
            }
        }
    }
}
