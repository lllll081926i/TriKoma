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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.mutableIntStateOf
import com.trikoma.app.ui.components.LiquidGlassSearchCapsule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.trikoma.app.ui.components.LiquidGlassIconButton
import com.trikoma.app.ui.components.LiquidSegmentedTabBar
import com.trikoma.app.ui.theme.LocalLiquidGlassBackdrop
import com.trikoma.app.ui.theme.appHeaderSurface
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.trikoma.app.R
import com.trikoma.app.api.local.LocalGallery
import com.trikoma.app.async.downloader.DownloadGalleryV2
import com.trikoma.app.async.downloader.DownloadQueue
import com.trikoma.app.async.downloader.DownloadQueueState
import com.trikoma.app.async.downloader.GalleryDownloaderV2
import com.trikoma.app.settings.Global
import com.trikoma.app.files.DownloadFiles
import com.trikoma.app.sources.core.EhDirectImageModel
import com.trikoma.app.sources.core.GalleryKey
import com.trikoma.app.sources.core.JmDirectImageModel
import com.trikoma.app.sources.core.MultiSourceDownloader
import com.trikoma.app.sources.core.MultiSourceStore
import com.trikoma.app.sources.core.SourceId
import com.trikoma.app.sources.core.UnifiedDownloadRecord
import com.trikoma.app.sources.core.UnifiedDownloadStatus
import com.trikoma.app.ui.components.EmptyStateView
import com.trikoma.app.ui.components.GallerySkeletonGrid
import com.trikoma.app.ui.components.GlideAsyncImage
import com.trikoma.app.ui.components.Md3ConfirmDialog
import com.trikoma.app.ui.components.ScrollToTopFab
import com.trikoma.app.ui.components.TrackScrollDirection
import com.trikoma.app.ui.components.sharedUnifiedCover
import com.trikoma.app.ui.theme.ExpressiveWavyProgressBar
import com.trikoma.app.ui.theme.MdSpacing
import com.trikoma.app.ui.theme.NClientMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * JMComic & E-Hentai 统一离线下载管理页：
 * - 统一 MD3 Scaffold(WindowInsets.safeDrawing) + TopAppBar + SnackbarHost + TrackScrollDirection；
 * - 删除操作二次确认、骨架屏防闪烁、平滑进度动画与返回顶部。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedDownloadsScreen(
    sourceId: SourceId,
    showDrawerButton: Boolean = true,
    onOpenDrawer: () -> Unit = {},
    onOpenOfflineReader: (UnifiedDownloadRecord) -> Unit,
    onOpenDetail: (UnifiedDownloadRecord) -> Unit,
    onScrollDirectionChanged: (Boolean) -> Unit = {},
    bottomOverlayPadding: Dp = 0.dp
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val downloadsVersion by MultiSourceStore.downloadsVersion.collectAsStateWithLifecycle()
    val nhQueueTasks by DownloadQueueState.tasks.collectAsStateWithLifecycle()
    val nhCompletionVersion by DownloadQueueState.completionVersion.collectAsStateWithLifecycle()

    var filterSource by rememberSaveable(sourceId) { mutableStateOf<SourceId?>(sourceId) }
    var records by remember { mutableStateOf<List<UnifiedDownloadRecord>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var localRefreshNonce by remember { mutableStateOf(0) }
    var multiChapterGroup by remember { mutableStateOf<List<UnifiedDownloadRecord>?>(null) }
    var pendingDeleteGroup by remember { mutableStateOf<List<UnifiedDownloadRecord>?>(null) }
    val listState = rememberLazyListState()
    var subBarVisible by remember { mutableStateOf(true) }

    TrackScrollDirection(listState) { scrollingUp ->
        subBarVisible = scrollingUp
        onScrollDirectionChanged(scrollingUp)
    }
    var lastFilterSource by remember { mutableStateOf(filterSource) }
    LaunchedEffect(filterSource) {
        subBarVisible = true
        if (lastFilterSource != filterSource) {
            lastFilterSource = filterSource
            listState.scrollToItem(0)
        }
    }
    val showScrollToTop by remember { derivedStateOf { listState.firstVisibleItemIndex > 2 } }

    val includesNh = filterSource == null || filterSource == SourceId.NHENTAI
    var indexedCompletion by remember { mutableStateOf(nhCompletionVersion) }
    var indexedRefresh by remember { mutableStateOf(0) }
    LaunchedEffect(includesNh, nhCompletionVersion, localRefreshNonce) {
        if (!includesNh) return@LaunchedEffect
        val completion = nhCompletionVersion
        val refresh = localRefreshNonce
        val force = completion != indexedCompletion || refresh != indexedRefresh
        withContext(Dispatchers.IO) {
            MultiSourceStore.syncNhDownloadsFromDisk(context.applicationContext, force = force)
        }
        indexedCompletion = completion
        indexedRefresh = refresh
    }

    LaunchedEffect(downloadsVersion, filterSource, localRefreshNonce) {
        if (records.isEmpty()) isLoading = true
        records = withContext(Dispatchers.IO) {
            MultiSourceStore.getDownloads(filterSource).sortedByDescending { it.updatedAt }
        }
        isLoading = false
    }

    val mergedRecords = remember(records, nhQueueTasks, filterSource) {
        if (filterSource != null && filterSource != SourceId.NHENTAI) {
            records
        } else {
            val activeNh = nhQueueTasks
                .filter { it.status != GalleryDownloaderV2.Status.FINISHED && it.status != GalleryDownloaderV2.Status.CANCELED }
                .map { task ->
                    val st = when (task.status) {
                        GalleryDownloaderV2.Status.DOWNLOADING -> UnifiedDownloadStatus.DOWNLOADING
                        GalleryDownloaderV2.Status.PAUSED -> UnifiedDownloadStatus.PAUSED
                        else -> UnifiedDownloadStatus.QUEUED
                    }
                    UnifiedDownloadRecord(
                        key = GalleryKey(SourceId.NHENTAI, task.id.toString()),
                        title = task.title.ifBlank { "#${task.id}" },
                        chapterTitle = "",
                        coverUrl = task.thumbnail?.toString().orEmpty(),
                        dirPath = "",
                        status = st,
                        downloadedCount = task.percentage.coerceIn(0, 100),
                        pageCount = 100,
                        updatedAt = Long.MAX_VALUE
                    )
                }
            val activeIds = activeNh.map { it.key.galleryId }.toSet()
            activeNh + records.filterNot { it.key.sourceId == SourceId.NHENTAI && it.key.galleryId in activeIds }
        }
    }

    var searchVisible by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    // 0 = 按最近, 1 = 按标题, 2 = 按进度
    var sortMode by rememberSaveable { mutableIntStateOf(0) }

    fun closeSearch() {
        searchQuery = ""
        searchVisible = false
    }
    BackHandler(enabled = searchVisible, onBack = ::closeSearch)

    val grouped = remember(mergedRecords, searchQuery, sortMode) {
        val rawGroups = mergedRecords.groupBy { "${it.key.sourceId.dbKey}:${it.key.galleryId}" }.values.toList()
        val q = searchQuery.trim().lowercase()
        val filtered = if (q.isEmpty()) {
            rawGroups
        } else {
            rawGroups.filter { grp ->
                val p = grp.first()
                p.title.lowercase().contains(q) || p.key.galleryId.lowercase().contains(q)
            }
        }
        when (sortMode) {
            1 -> filtered.sortedBy { it.first().title.lowercase() }
            2 -> filtered.sortedByDescending { grp ->
                val p = grp.first()
                if (p.pageCount > 0) p.downloadedCount.toFloat() / p.pageCount.toFloat() else 0f
            }
            else -> filtered.sortedByDescending { grp -> grp.maxOfOrNull { it.updatedAt } ?: 0L }
        }
    }

    val sourceFilters = remember { listOf<SourceId?>(null, SourceId.NHENTAI, SourceId.EHENTAI, SourceId.JMCOMIC) }
    val allLabel = stringResource(R.string.fav_folder_all)
    val filterLabels = remember(allLabel) {
        listOf(allLabel, SourceId.NHENTAI.shortBadge, SourceId.EHENTAI.shortBadge, SourceId.JMCOMIC.shortBadge)
    }

    Scaffold(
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
        var headerHeight by remember(density, statusTopPad) { mutableStateOf(statusTopPad + 98.dp) }
        val listTopPad = headerHeight + 4.dp
        val listBottomPad = innerPadding.calculateBottomPadding() + bottomOverlayPadding + MdSpacing.md

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            val viewState = when {
                isLoading && mergedRecords.isEmpty() -> "loading"
                grouped.isEmpty() -> "empty"
                else -> "list"
            }

            val filterIdx = sourceFilters.indexOf(filterSource).coerceAtLeast(0)
            AnimatedContent(
                targetState = Pair(filterIdx, viewState),
                transitionSpec = {
                    if (targetState.first != initialState.first) {
                        val forward = targetState.first > initialState.first
                        (slideInHorizontally(tween(240, easing = NClientMotion.EmphasizedDecelerate)) { if (forward) it / 2 else -it / 2 } +
                            fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(tween(200, easing = NClientMotion.EmphasizedAccelerate)) { if (forward) -it / 3 else it / 3 } +
                                fadeOut(tween(150)))
                    } else {
                        fadeIn(NClientMotion.quickTween()) togetherWith fadeOut(NClientMotion.quickTween())
                    }
                },
                label = "dlState",
                modifier = Modifier.fillMaxSize()
            ) { (_, st) ->
                when (st) {
                    "loading" -> GallerySkeletonGrid(
                        columns = 1,
                        contentPadding = PaddingValues(
                            start = 8.dp,
                            end = 8.dp,
                            top = listTopPad,
                            bottom = listBottomPad
                        ),
                        isListMode = true
                    )
                    "empty" -> Box(
                        Modifier
                            .fillMaxSize()
                            .padding(top = listTopPad, bottom = listBottomPad),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyStateView(
                            icon = Icons.Rounded.Download,
                            title = stringResource(R.string.no_entry_found)
                        )
                    }
                    else -> LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(
                            start = 8.dp,
                            end = 8.dp,
                            top = listTopPad,
                            bottom = listBottomPad
                        ),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            grouped,
                            key = { "${it.first().key.sourceId.dbKey}:${it.first().key.galleryId}" },
                            contentType = { "dl_card" }
                        ) { group ->
                            val primary = group.first()
                            val isMulti = group.size > 1
                            val displayRec = if (isMulti) {
                                val doneCnt = group.count { it.status == UnifiedDownloadStatus.COMPLETED }
                                val aggStatus = when {
                                    group.any { it.status == UnifiedDownloadStatus.DOWNLOADING } -> UnifiedDownloadStatus.DOWNLOADING
                                    group.any { it.status == UnifiedDownloadStatus.QUEUED } -> UnifiedDownloadStatus.QUEUED
                                    doneCnt == group.size -> UnifiedDownloadStatus.COMPLETED
                                    group.any { it.status == UnifiedDownloadStatus.FAILED } -> UnifiedDownloadStatus.FAILED
                                    else -> UnifiedDownloadStatus.PAUSED
                                }
                                val aggDownloaded = group.sumOf { it.downloadedCount.coerceAtLeast(0) }
                                val aggTotal = group.sumOf { it.pageCount.coerceAtLeast(0) }
                                primary.copy(
                                    chapterTitle = "$doneCnt / ${group.size}",
                                    status = aggStatus,
                                    downloadedCount = aggDownloaded,
                                    pageCount = aggTotal
                                )
                            } else primary

                            Box(
                                modifier = Modifier.animateItem(
                                    fadeInSpec = NClientMotion.quickTween(),
                                    fadeOutSpec = NClientMotion.exitTween(),
                                    placementSpec = NClientMotion.snappySpring()
                                )
                            ) {
                                UnifiedDownloadCard(
                                    record = displayRec,
                                    onRead = {
                                        if (isMulti) multiChapterGroup = group else onOpenOfflineReader(primary)
                                    },
                                    onOpenDetail = {
                                        if (isMulti) multiChapterGroup = group else onOpenDetail(primary)
                                    },
                                    onPause = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        scope.launch(Dispatchers.IO) {
                                            group.forEach { rec ->
                                                if (rec.key.sourceId == SourceId.NHENTAI) {
                                                    rec.key.galleryId.toIntOrNull()?.let { DownloadQueue.findById(it)?.setUserPaused(true) }
                                                } else MultiSourceDownloader.pauseDownload(context, rec.key)
                                            }
                                        }
                                    },
                                    onResume = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        scope.launch {
                                            val result = withContext(Dispatchers.IO) {
                                                if (!DownloadFiles.available(context)) return@withContext R.string.download_tree_unavailable
                                                var resumed = false
                                                group.filter { it.status != UnifiedDownloadStatus.COMPLETED }.forEach { rec ->
                                                    if (rec.key.sourceId == SourceId.NHENTAI) {
                                                        rec.key.galleryId.toIntOrNull()?.let { DownloadQueue.findById(it) }?.let { d ->
                                                            d.setUserPaused(false)
                                                            DownloadQueue.givePriority(d)
                                                            DownloadGalleryV2.startWork(context)
                                                            resumed = true
                                                        }
                                                    } else if (MultiSourceDownloader.resumeDownload(context, rec)) resumed = true
                                                }
                                                if (resumed) R.string.dl_resume else R.string.failed
                                            }
                                            snackbarHostState.showSnackbar(resources.getString(result))
                                        }
                                    },
                                    onDelete = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        pendingDeleteGroup = group
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 顶层悬浮顶栏 + 可拖动 4 站源分段条 + 返回顶部球
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .onSizeChanged { size ->
                            if (subBarVisible) headerHeight = with(density) { size.height.toDp() }
                        }
                        .appHeaderSurface()
                        .padding(top = statusTopPad, bottom = 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp)
                    ) {
                        if (showDrawerButton) {
                            LiquidGlassIconButton(onClick = onOpenDrawer) {
                                Icon(
                                    Icons.Rounded.Menu,
                                    contentDescription = stringResource(R.string.navigation_drawer_open),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        if (searchVisible) {
                            LiquidGlassSearchCapsule(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = stringResource(R.string.downloads_search_hint),
                                onSearch = {},
                                onClear = { searchQuery = "" },
                                modifier = Modifier.weight(1f)
                            )
                            LiquidGlassIconButton(onClick = ::closeSearch) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cancel),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = stringResource(R.string.tab_downloads),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (grouped.isNotEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
                                    ) {
                                        Text(
                                            text = "${grouped.size}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            LiquidGlassIconButton(
                                onClick = { searchVisible = true },
                                highlighted = searchQuery.isNotBlank()
                            ) {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = stringResource(R.string.search),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            LiquidGlassIconButton(
                                highlighted = sortMode != 0,
                                onClick = {
                                    sortMode = (sortMode + 1) % 3
                                    val labelRes = when (sortMode) {
                                        1 -> R.string.downloads_sort_title
                                        2 -> R.string.downloads_sort_progress
                                        else -> R.string.downloads_sort_recent
                                    }
                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showSnackbar(resources.getString(labelRes))
                                    }
                                }
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Sort,
                                    contentDescription = stringResource(R.string.sort_by_title),
                                    tint = if (sortMode != 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = subBarVisible,
                        enter = expandVertically(NClientMotion.snappySpring()) + fadeIn(NClientMotion.quickTween()),
                        exit = shrinkVertically(NClientMotion.snappySpring()) + fadeOut(NClientMotion.quickTween())
                    ) {
                        LiquidSegmentedTabBar(
                            labels = filterLabels,
                            selectedIndex = sourceFilters.indexOf(filterSource).coerceAtLeast(0),
                            onSelect = { idx ->
                                filterSource = sourceFilters.getOrNull(idx)
                            },
                            modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 6.dp)
                        )
                    }
                }

                ScrollToTopFab(
                    visible = showScrollToTop,
                    onClick = { scope.launch { listState.animateScrollToItem(0) } },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 12.dp, bottom = innerPadding.calculateBottomPadding() + bottomOverlayPadding + 12.dp)
                )
            }
        }
    }

    // 删除二次确认弹窗（防止误触整本删除）
    val deleteTarget = pendingDeleteGroup
    if (deleteTarget != null) {
        Md3ConfirmDialog(
            title = stringResource(R.string.dl_confirm_delete_title),
            message = stringResource(R.string.remove_owned_download),
            confirmText = stringResource(R.string.delete),
            isDestructive = true,
            onConfirm = {
                pendingDeleteGroup = null
                scope.launch {
                    withContext(Dispatchers.IO) {
                        deleteTarget.forEach { rec ->
                            if (rec.key.sourceId == SourceId.NHENTAI) {
                                rec.key.galleryId.toIntOrNull()?.let { id ->
                                    DownloadQueue.findById(id)?.let { d -> DownloadQueue.remove(d, true) }
                                }
                                if (rec.dirPath.isNotBlank()) {
                                    val dir = File(rec.dirPath)
                                    DownloadFiles.hide(context, dir)
                                    DownloadFiles.removeOwned(context, rec.key.compositeId, dir)
                                    rec.key.galleryId.toIntOrNull()?.let { Global.indexGalleryFolder(it, null) }
                                }
                                MultiSourceStore.deleteDownload(rec.key)
                            } else {
                                MultiSourceDownloader.deleteDownload(context, rec)
                            }
                        }
                    }
                    localRefreshNonce++
                    snackbarHostState.showSnackbar(resources.getString(R.string.delete))
                }
            },
            onDismiss = { pendingDeleteGroup = null }
        )
    }

    // 本地已下载多话选择/管理弹窗
    val activeGroup = multiChapterGroup
    if (activeGroup != null) {
        AlertDialog(
            onDismissRequest = { multiChapterGroup = null },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(activeGroup.first().title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(activeGroup, key = { it.key.compositeId }) { rec ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    multiChapterGroup = null
                                    onOpenOfflineReader(rec)
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rec.chapterTitle.ifBlank { rec.key.chapterId },
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${rec.downloadedCount}/${rec.pageCount}P",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    pendingDeleteGroup = listOf(rec)
                                    multiChapterGroup = activeGroup.filterNot { it.key == rec.key }.takeIf { it.isNotEmpty() }
                                }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.delete), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { multiChapterGroup = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun UnifiedDownloadCard(
    record: UnifiedDownloadRecord,
    onRead: () -> Unit,
    onOpenDetail: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit
) {
    val coverModel by produceState<Any?>(null, record.dirPath, record.coverUrl, record.status) {
        val coverFile = if (record.dirPath.isBlank()) null else withContext(Dispatchers.IO) {
            File(record.dirPath, "cover.jpg").takeIf { it.isFile && it.length() > 0 }
        }
        value = coverFile ?: when (record.key.sourceId) {
            SourceId.EHENTAI -> EhDirectImageModel(record.coverUrl)
            SourceId.JMCOMIC -> JmDirectImageModel(record.coverUrl, "jm_cover:${record.key.galleryId}")
            SourceId.NHENTAI -> record.coverUrl.takeIf { it.isNotBlank() }?.let { raw ->
                if (raw.startsWith("http://", true) || raw.startsWith("https://", true) || raw.startsWith("content://", true)) {
                    raw
                } else {
                    File(raw)
                }
            } ?: R.drawable.ic_logo
        }
    }

    val isNhPercent = record.key.sourceId == SourceId.NHENTAI && record.status != UnifiedDownloadStatus.COMPLETED && record.pageCount == 100
    val progressLabel = if (isNhPercent) "${record.downloadedCount}%" else "${record.downloadedCount}/${record.pageCount}"
    val statusText = when (record.status) {
        UnifiedDownloadStatus.QUEUED -> stringResource(R.string.dl_status_queued)
        UnifiedDownloadStatus.DOWNLOADING -> "${stringResource(R.string.dl_status_downloading)} $progressLabel"
        UnifiedDownloadStatus.PAUSED -> "${stringResource(R.string.dl_status_paused)} $progressLabel"
        UnifiedDownloadStatus.COMPLETED -> "${stringResource(R.string.dl_status_completed)} · ${record.pageCount}P"
        UnifiedDownloadStatus.PAUSED_QUOTA_509 -> "${stringResource(R.string.dl_status_paused)} (509)"
        else -> "${stringResource(R.string.dl_status_failed)} $progressLabel"
    }

    val animatedProgress by animateFloatAsState(
        targetValue = record.progress.coerceIn(0f, 1f),
        animationSpec = NClientMotion.quickTween(),
        label = "dlProgress"
    )
    val coverShape = RoundedCornerShape(10.dp)

    ElevatedCard(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                if (record.downloadedCount > 0) onRead() else onOpenDetail()
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm),
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(64.dp)
                    .aspectRatio(0.72f)
                    .sharedUnifiedCover(record.key.compositeId, coverShape)
                    .clip(coverShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            ) {
                GlideAsyncImage(
                    model = coverModel,
                    maxSizePx = 256,
                    contentDescription = record.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    shape = RoundedCornerShape(bottomEnd = 8.dp),
                    color = Color(record.key.sourceId.accentHex).copy(alpha = 0.9f),
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Text(
                        text = record.key.sourceId.shortBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = record.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (record.chapterTitle.isNotBlank()) {
                    Text(
                        text = record.chapterTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (record.status == UnifiedDownloadStatus.PAUSED_QUOTA_509 || record.status == UnifiedDownloadStatus.FAILED) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                if (record.status != UnifiedDownloadStatus.COMPLETED && record.pageCount > 0) {
                    ExpressiveWavyProgressBar(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                when (record.status) {
                    UnifiedDownloadStatus.DOWNLOADING, UnifiedDownloadStatus.QUEUED -> {
                        IconButton(onClick = onPause) {
                            Icon(Icons.Rounded.Pause, contentDescription = stringResource(R.string.dl_pause))
                        }
                    }
                    UnifiedDownloadStatus.COMPLETED -> {
                        IconButton(onClick = onRead) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = stringResource(R.string.action_read))
                        }
                    }
                    else -> {
                        IconButton(onClick = onResume) {
                            Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.dl_resume))
                        }
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.delete))
                }
            }
        }
    }
}
