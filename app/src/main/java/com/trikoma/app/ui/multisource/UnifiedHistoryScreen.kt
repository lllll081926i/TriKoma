package com.trikoma.app.ui.multisource

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.trikoma.app.R
import com.trikoma.app.async.database.Queries
import com.trikoma.app.sources.core.EhDirectImageModel
import com.trikoma.app.sources.core.GalleryKey
import com.trikoma.app.sources.core.JmDirectImageModel
import com.trikoma.app.sources.core.MultiSourceStore
import com.trikoma.app.sources.core.SourceId
import com.trikoma.app.sources.core.UnifiedHistoryRecord
import com.trikoma.app.ui.components.EmptyStateView
import com.trikoma.app.ui.components.GallerySkeletonGrid
import com.trikoma.app.ui.components.GlideAsyncImage
import com.trikoma.app.ui.components.Md3ConfirmDialog
import com.trikoma.app.ui.components.ScrollToTopFab
import com.trikoma.app.ui.components.sharedUnifiedCover
import com.trikoma.app.ui.theme.MdSpacing
import com.trikoma.app.ui.theme.NClientMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * JMComic & E-Hentai 统一阅读历史页（支持按源筛选、单条删除、一键清空确认、骨架加载与返回顶部）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedHistoryScreen(
    initialSource: SourceId,
    onBack: () -> Unit,
    onOpenDetail: (GalleryKey) -> Unit
) {
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val historyVersion by MultiSourceStore.historyVersion.collectAsStateWithLifecycle()

    var filter by rememberSaveable(initialSource) { mutableStateOf<SourceId?>(initialSource) }
    var records by remember { mutableStateOf<List<UnifiedHistoryRecord>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var nhRefreshNonce by remember { mutableStateOf(0) }
    var showClearConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(filter, historyVersion, nhRefreshNonce) {
        if (records.isEmpty()) isLoading = true
        records = withContext(Dispatchers.IO) {
            val out = ArrayList<UnifiedHistoryRecord>()
            if (filter != SourceId.NHENTAI) {
                out.addAll(MultiSourceStore.getHistory(filter))
            }
            if (filter == null || filter == SourceId.NHENTAI) {
                val nhList = runCatching { Queries.HistoryTable.getHistoryWithTimestamps() }.getOrDefault(emptyList())
                nhList.forEach { entry ->
                    val sg = entry.gallery
                    out.add(
                        UnifiedHistoryRecord(
                            key = GalleryKey(SourceId.NHENTAI, sg.id.toString()),
                            title = sg.title.orEmpty(),
                            coverUrl = sg.thumbnail?.toString().orEmpty(),
                            subtitle = "#${sg.id}",
                            pageCount = 0,
                            lastChapterId = "",
                            time = entry.time
                        )
                    )
                }
            }
            out.sortedByDescending { it.time }
        }
        isLoading = false
    }

    val showScrollToTop by remember { derivedStateOf { listState.firstVisibleItemIndex > 2 } }
    val sourceFilters = remember { listOf<SourceId?>(null, SourceId.NHENTAI, SourceId.EHENTAI, SourceId.JMCOMIC) }
    val allLabel = stringResource(R.string.fav_folder_all)
    val filterLabels = remember(allLabel) {
        listOf(allLabel, SourceId.NHENTAI.shortBadge, SourceId.EHENTAI.shortBadge, SourceId.JMCOMIC.shortBadge)
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        val statusTopPad = padding.calculateTopPadding()
        val density = LocalDensity.current
        var headerHeight by remember(density, statusTopPad) { mutableStateOf(statusTopPad + 98.dp) }
        val listTopPad = headerHeight + 4.dp
        val listBottomPad = padding.calculateBottomPadding() + MdSpacing.md

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            val viewState = when {
                isLoading && records.isEmpty() -> "loading"
                records.isEmpty() -> "empty"
                else -> "list"
            }

            AnimatedContent(
                targetState = viewState,
                transitionSpec = { fadeIn(NClientMotion.quickTween()) togetherWith fadeOut(NClientMotion.quickTween()) },
                label = "historyState",
                modifier = Modifier.fillMaxSize()
            ) { st ->
                when (st) {
                    "loading" -> GallerySkeletonGrid(
                        columns = 1,
                        contentPadding = PaddingValues(start = MdSpacing.sm, end = MdSpacing.sm, top = listTopPad, bottom = listBottomPad),
                        isListMode = true
                    )
                    "empty" -> Box(
                        Modifier
                            .fillMaxSize()
                            .padding(top = listTopPad, bottom = listBottomPad),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyStateView(icon = Icons.Rounded.History, title = stringResource(R.string.no_entry_found))
                    }
                    else -> LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(start = MdSpacing.sm, end = MdSpacing.sm, top = listTopPad, bottom = listBottomPad),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(records, key = { it.key.compositeId }, contentType = { "hist_card" }) { rec ->
                            val coverModel: Any = remember(rec.coverUrl, rec.key) {
                                when (rec.key.sourceId) {
                                    SourceId.EHENTAI -> EhDirectImageModel(rec.coverUrl)
                                    SourceId.JMCOMIC -> JmDirectImageModel(rec.coverUrl, "jm_cover:${rec.key.galleryId}")
                                    SourceId.NHENTAI -> rec.coverUrl
                                }
                            }
                            val coverShape = RoundedCornerShape(10.dp)
                            ElevatedCard(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.elevatedCardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                ),
                                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem(
                                        fadeInSpec = NClientMotion.quickTween(),
                                        fadeOutSpec = NClientMotion.exitTween(),
                                        placementSpec = NClientMotion.snappySpring()
                                    )
                                    .clickable { onOpenDetail(rec.key) }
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
                                            .width(56.dp)
                                            .aspectRatio(0.72f)
                                            .sharedUnifiedCover(rec.key.compositeId, coverShape)
                                            .clip(coverShape)
                                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                    ) {
                                        GlideAsyncImage(
                                            model = coverModel,
                                            maxSizePx = 256,
                                            contentDescription = rec.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(bottomEnd = 8.dp),
                                            color = Color(rec.key.sourceId.accentHex).copy(alpha = 0.9f),
                                            modifier = Modifier.align(Alignment.TopStart)
                                        ) {
                                            Text(
                                                text = rec.key.sourceId.shortBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = rec.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (rec.subtitle.isNotBlank()) {
                                            Text(
                                                text = rec.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    IconButton(onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        scope.launch {
                                            withContext(Dispatchers.IO) {
                                                if (rec.key.sourceId == SourceId.NHENTAI) {
                                                    rec.key.galleryId.toIntOrNull()?.let { Queries.HistoryTable.removeGallery(it) }
                                                } else {
                                                    MultiSourceStore.deleteHistory(rec.key)
                                                }
                                            }
                                            if (rec.key.sourceId == SourceId.NHENTAI) nhRefreshNonce++
                                            if (rec.key.sourceId != SourceId.NHENTAI) {
                                                val res = snackbarHostState.showSnackbar(
                                                    message = resources.getString(R.string.item_deleted),
                                                    actionLabel = resources.getString(R.string.action_undo),
                                                    duration = androidx.compose.material3.SnackbarDuration.Short
                                                )
                                                if (res == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                                                    withContext(Dispatchers.IO) {
                                                        MultiSourceStore.upsertHistory(
                                                            key = rec.key,
                                                            title = rec.title,
                                                            coverUrl = rec.coverUrl,
                                                            subtitle = rec.subtitle,
                                                            pageCount = rec.pageCount
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = stringResource(R.string.delete),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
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
                            headerHeight = with(density) { size.height.toDp() }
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
                        LiquidGlassIconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.prev),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.view_history),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (records.isNotEmpty()) {
                            LiquidGlassIconButton(onClick = { showClearConfirm = true }) {
                                Icon(
                                    Icons.Rounded.DeleteSweep,
                                    contentDescription = stringResource(R.string.action_clear_history),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }

                    LiquidSegmentedTabBar(
                        labels = filterLabels,
                        selectedIndex = sourceFilters.indexOf(filter).coerceAtLeast(0),
                        onSelect = { idx ->
                            val next = sourceFilters.getOrNull(idx)
                            if (filter != next) {
                                filter = next
                                scope.launch { listState.scrollToItem(0) }
                            }
                        },
                        modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp)
                    )
                }

                ScrollToTopFab(
                    visible = showScrollToTop,
                    onClick = { scope.launch { listState.animateScrollToItem(0) } },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 12.dp, bottom = listBottomPad)
                )
            }
        }
    }

    if (showClearConfirm) {
        Md3ConfirmDialog(
            title = stringResource(R.string.action_clear_history),
            message = stringResource(R.string.history_clear_confirm),
            confirmText = stringResource(R.string.delete),
            isDestructive = true,
            onConfirm = {
                showClearConfirm = false
                scope.launch {
                    withContext(Dispatchers.IO) {
                        if (filter == null || filter == SourceId.NHENTAI) {
                            Queries.HistoryTable.emptyHistory()
                        }
                        if (filter != SourceId.NHENTAI) {
                            MultiSourceStore.clearHistory(filter)
                        }
                    }
                    nhRefreshNonce++
                    snackbarHostState.showSnackbar(resources.getString(R.string.action_clear_history))
                }
            },
            onDismiss = { showClearConfirm = false }
        )
    }
}
