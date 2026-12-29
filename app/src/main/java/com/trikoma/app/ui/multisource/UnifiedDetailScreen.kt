package com.trikoma.app.ui.multisource

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.trikoma.app.ui.components.LiquidGlassIconButton
import com.trikoma.app.ui.theme.LocalLiquidGlassBackdrop
import com.trikoma.app.ui.theme.bottomEdgeGlassScrimBrush
import com.trikoma.app.ui.theme.liquidGlassSurface
import com.trikoma.app.ui.theme.appHeaderSurface
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.trikoma.app.R
import com.trikoma.app.settings.Global
import com.trikoma.app.sources.core.EhDirectImageModel
import com.trikoma.app.sources.core.EhSpriteThumbModel
import com.trikoma.app.sources.core.GalleryKey
import com.trikoma.app.sources.core.JmDirectImageModel
import com.trikoma.app.sources.core.MultiSourceDownloader
import com.trikoma.app.sources.core.MultiSourceStore
import com.trikoma.app.sources.core.SourceId
import com.trikoma.app.sources.core.UnifiedComment
import com.trikoma.app.sources.core.UnifiedChapter
import com.trikoma.app.sources.core.UnifiedDownloadStatus
import com.trikoma.app.sources.core.UnifiedFavoriteSlot
import com.trikoma.app.sources.core.UnifiedGalleryDetail
import com.trikoma.app.sources.core.UnifiedGallerySummary
import com.trikoma.app.sources.core.UnifiedTag
import com.trikoma.app.sources.core.UnifiedThumbItem
import com.trikoma.app.sources.eh.EhApiClient
import com.trikoma.app.sources.eh.EhArchiverInfo
import com.trikoma.app.sources.eh.EhCookieStore
import com.trikoma.app.sources.eh.EhFavPopupInfo
import com.trikoma.app.sources.eh.EhParsers
import com.trikoma.app.sources.eh.EhTorrentItem
import com.trikoma.app.sources.jm.JmApiClient
import com.trikoma.app.sources.jm.JmNetwork
import com.trikoma.app.ui.components.EmptyStateView
import com.trikoma.app.ui.components.GlideAsyncImage
import com.trikoma.app.ui.components.rememberNotificationPermissionRequester
import com.trikoma.app.ui.components.ShimmerPlaceholder
import com.trikoma.app.ui.components.sharedUnifiedCover
import com.trikoma.app.ui.components.tagNamespacePalette
import com.trikoma.app.ui.theme.ExpressiveLoadingIndicator
import com.trikoma.app.ui.theme.ExpressiveWavyProgressBar
import com.trikoma.app.ui.theme.MdSpacing
import com.trikoma.app.ui.theme.NClientMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * JMComic & E-Hentai/ExHentai 统一详情页（完全对齐原版 GalleryDetailScreen 视觉范式、骨架屏、折叠标签与动效）。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun UnifiedDetailScreen(
    sourceId: SourceId,
    galleryId: String,
    token: String,
    initialSummary: UnifiedGallerySummary? = null,
    ehForceEx: Boolean? = null,
    jmIsPhotoLink: Boolean = false,
    onBack: () -> Unit,
    onOpenReader: (detail: UnifiedGalleryDetail, chapterId: String, pageZeroBased: Int) -> Unit,
    onOpenTagSearch: (SourceId, String) -> Unit,
    onOpenRelated: (UnifiedGallerySummary) -> Unit,
    onOpenLinkedGallery: (GalleryKey) -> Unit = {},
    onOpenComments: (UnifiedGalleryDetail) -> Unit,
    onOpenAccountHub: () -> Unit,
    onFavoriteMutated: (SourceId) -> Unit = {}
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val haptics = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val downloadsVersion by MultiSourceStore.downloadsVersion.collectAsStateWithLifecycle()

    val ehAccount by EhCookieStore.session.collectAsStateWithLifecycle()
    val jmAccount by JmNetwork.userProfile.collectAsStateWithLifecycle()
    val accountId = when (sourceId) {
        SourceId.EHENTAI -> if (ehAccount.isLoggedIn) ehAccount.memberId else ""
        SourceId.JMCOMIC -> jmAccount.uid
        SourceId.NHENTAI -> ""
    }
    val effectiveEhIsEx = sourceId == SourceId.EHENTAI &&
        (ehForceEx ?: (ehAccount.useExHentai && ehAccount.isLoggedIn))
    val scope = androidx.compose.runtime.key(sourceId, galleryId, accountId, effectiveEhIsEx) { rememberCoroutineScope() }
    var resolvedGalleryId by remember(sourceId, galleryId, jmIsPhotoLink) { mutableStateOf(galleryId) }
    val cachedDetail = remember(sourceId, galleryId, accountId, effectiveEhIsEx, jmIsPhotoLink) {
        if (jmIsPhotoLink) null
        else com.trikoma.app.settings.UnifiedDetailCache.get(sourceId, galleryId, effectiveEhIsEx, accountId)
    }
    var detail by remember(sourceId, galleryId, accountId, effectiveEhIsEx) { mutableStateOf(cachedDetail) }
    var isLoading by remember(sourceId, galleryId, accountId, effectiveEhIsEx) { mutableStateOf(cachedDetail == null) }
    var errorMsg by remember(sourceId, galleryId) { mutableStateOf<String?>(null) }
    var lastReadInfo by remember(sourceId, galleryId) { mutableStateOf<Pair<String, Int>?>(null) }
    var readChapters by remember(sourceId, galleryId) { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var downloadedChapters by remember(sourceId, galleryId) { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var reverseChapters by remember(sourceId, galleryId) { mutableStateOf(false) }
    var showFullChapterName by remember(sourceId, galleryId) { mutableStateOf(false) }
    var chapterGroupIdx by remember(sourceId, galleryId) { mutableIntStateOf(0) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var titleExpanded by rememberSaveable(sourceId.dbKey, galleryId) { mutableStateOf(false) }
    var descExpanded by rememberSaveable(sourceId.dbKey, galleryId) { mutableStateOf(false) }
    var tagsExpanded by rememberSaveable(sourceId.dbKey, galleryId) { mutableStateOf(false) }
    var isFavBusy by remember(accountId) { mutableStateOf(false) }
    var isLikeBusy by remember(accountId) { mutableStateOf(false) }

    // 弹窗状态
    var showEhFavDialog by remember(accountId) { mutableStateOf(false) }
    var ehFavPopup by remember(accountId) { mutableStateOf<EhFavPopupInfo?>(null) }
    var showEhRateDialog by remember { mutableStateOf(false) }
    var showChapterDownloadDialog by remember { mutableStateOf(false) }
    var pendingDownloadIds by rememberSaveable(sourceId, galleryId) { mutableStateOf<ArrayList<String>?>(null) }
    var canQueueDownload by rememberSaveable(sourceId, galleryId) { mutableStateOf(false) }
    var queueBusy by remember(sourceId, galleryId) { mutableStateOf(false) }
    val requestNotifications = rememberNotificationPermissionRequester {
        // 拒绝通知也可以通过下载页查看进度。
        canQueueDownload = true
    }
    fun requestDownload(d: UnifiedGalleryDetail, chapters: List<UnifiedChapter>? = null) {
        if (queueBusy || pendingDownloadIds != null) return
        if (chapters == null && sourceId == SourceId.JMCOMIC && d.chapters.size > 1) {
            showChapterDownloadDialog = true
            return
        }
        pendingDownloadIds = chapters.orEmpty().mapTo(arrayListOf()) { it.chapterId }
        requestNotifications()
    }
    LaunchedEffect(canQueueDownload, detail?.key) {
        if (!canQueueDownload) return@LaunchedEffect
        val ids = pendingDownloadIds ?: return@LaunchedEffect
        val d = detail ?: return@LaunchedEffect
        pendingDownloadIds = null
        canQueueDownload = false
        queueBusy = true
        val app = context.applicationContext
        scope.launch {
            val added = try {
                withContext(Dispatchers.IO) {
                    val selected = ids.toSet()
                    val targets = if (selected.isEmpty()) {
                        listOf(d.chapters.firstOrNull { sourceId == SourceId.JMCOMIC && !it.isPageJumpChapter })
                    } else d.chapters.filter { it.chapterId in selected }
                    MultiSourceDownloader.enqueueDownloads(app, d, targets)
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                0
            } finally {
                queueBusy = false
            }
            val expected = ids.size.coerceAtLeast(1)
            val message = when {
                added < expected -> resources.getString(R.string.download_batch_result, added, expected - added)
                ids.isEmpty() -> resources.getString(R.string.detail_added_download)
                else -> resources.getString(R.string.detail_added_chapters_download, added)
            }
            snackbarHostState.showSnackbar(message)
        }
    }
    var showJmFolderDialog by remember(accountId) { mutableStateOf(false) }
    var jmFolders by remember(accountId) { mutableStateOf<List<UnifiedFavoriteSlot>>(emptyList()) }
    var showEhTorrentsDialog by remember { mutableStateOf(false) }
    var ehTorrents by remember { mutableStateOf<List<EhTorrentItem>>(emptyList()) }
    var showAllThumbsSheet by remember { mutableStateOf(false) }
    var actionTagTarget by remember { mutableStateOf<UnifiedTag?>(null) }
    var showAddEhTagDialog by remember { mutableStateOf(false) }
    var showArchiverDialog by remember { mutableStateOf(false) }
    var ehArchiverInfo by remember { mutableStateOf<EhArchiverInfo?>(null) }

    // 本地乐观更新实时回写 UnifiedDetailCache，并检测收藏变化自动失效收藏页分桶缓存
    var lastCachedFavState by remember(sourceId, galleryId, accountId, effectiveEhIsEx) {
        mutableStateOf(cachedDetail?.let { Triple(it.isFavorited, it.favoriteSlot, it.favoriteNote) })
    }
    LaunchedEffect(detail, accountId) {
        val d = detail ?: return@LaunchedEffect
        if (d !== cachedDetail) com.trikoma.app.settings.UnifiedDetailCache.put(d, accountId)
        val curFav = Triple(d.isFavorited, d.favoriteSlot, d.favoriteNote)
        val prev = lastCachedFavState
        if (prev != null && prev != curFav) {
            onFavoriteMutated(sourceId)
        }
        lastCachedFavState = curFav
    }

    LaunchedEffect(sourceId, galleryId, token, effectiveEhIsEx, accountId, jmIsPhotoLink, reloadNonce) {
        errorMsg = null
        val effectiveGalleryId = if (sourceId == SourceId.JMCOMIC && jmIsPhotoLink) {
            JmApiClient.resolveAlbumIdForPhoto(context, galleryId)
        } else {
            galleryId
        }
        resolvedGalleryId = effectiveGalleryId
        lastReadInfo = withContext(Dispatchers.IO) { MultiSourceStore.getLastReadChapter(sourceId, effectiveGalleryId) }
        readChapters = withContext(Dispatchers.IO) { MultiSourceStore.getReadChapters(sourceId, effectiveGalleryId) }

        val freshCached = if (reloadNonce == 0) {
            com.trikoma.app.settings.UnifiedDetailCache.get(sourceId, effectiveGalleryId, effectiveEhIsEx, accountId)
        } else null

        isLoading = detail == null
        val result = if (freshCached != null) Result.success(freshCached) else when (sourceId) {
            SourceId.JMCOMIC -> JmApiClient.fetchAlbumDetail(context, effectiveGalleryId)
            SourceId.EHENTAI -> EhApiClient.fetchGalleryDetail(context, effectiveGalleryId, token, forceEx = ehForceEx)
            SourceId.NHENTAI -> Result.failure(IllegalStateException("Unsupported"))
        }
        result.onSuccess { d ->
            detail = d
            isLoading = false
            if (Global.isKeepHistory()) {
                withContext(Dispatchers.IO) {
                    MultiSourceStore.upsertHistory(
                        key = d.key,
                        title = d.title,
                        coverUrl = d.coverUrl,
                        subtitle = d.subtitle.ifBlank { d.uploader },
                        pageCount = d.pageCount
                    )
                }
            }
        }.onFailure { err ->
            if (detail == null) {
                errorMsg = err.message?.takeIf { it.isNotBlank() } ?: resources.getString(R.string.unable_to_connect_to_the_site)
            }
        }
        isLoading = false
    }

    LaunchedEffect(sourceId, resolvedGalleryId, downloadsVersion) {
        val records = withContext(Dispatchers.IO) {
            MultiSourceStore.getDownloadsForGallery(sourceId, resolvedGalleryId)
        }
        downloadedChapters = records.associate { it.key.chapterId to it.status }
    }

    fun copyAndNotify(text: String, msg: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("text", text))
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    val detailBackdrop = rememberLayerBackdrop()
    val detailListState = rememberLazyListState()
    val showFloatingTitle by remember {
        derivedStateOf {
            detailListState.firstVisibleItemIndex > 0 || detailListState.firstVisibleItemScrollOffset > 180
        }
    }
    val heroCoverModel: Any? = remember(detail?.coverUrl, initialSummary?.coverUrl, detail?.key, initialSummary?.key) {
        val d = detail
        val s = initialSummary
        when {
            d != null -> when (sourceId) {
                SourceId.EHENTAI -> EhDirectImageModel(d.coverUrl, d.ehIsEx)
                SourceId.JMCOMIC -> JmDirectImageModel(d.coverUrl, "jm_cover:${d.key.galleryId}")
                SourceId.NHENTAI -> d.coverUrl
            }
            s != null -> when (sourceId) {
                SourceId.EHENTAI -> EhDirectImageModel(s.coverUrl, EhCookieStore.isExMode(context))
                SourceId.JMCOMIC -> JmDirectImageModel(s.coverUrl, "jm_cover:${s.key.galleryId}")
                SourceId.NHENTAI -> s.coverUrl
            }
            else -> null
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = if (detail != null) 78.dp else 0.dp)
            )
        }
    ) { padding ->
        val statusTopPad = padding.calculateTopPadding()
        val navBottomPad = padding.calculateBottomPadding()
        val topBarSpace = statusTopPad + 46.dp
        val bgColor = MaterialTheme.colorScheme.background

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor)
        ) {
            // 底层：沉浸式封面氛围光晕 + 全幅滚动详情流（采集进 detailBackdrop 供顶部与底部液态玻璃悬浮控件实时折射）
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(detailBackdrop)
            ) {
                // 第一性原理封面氛围光晕：低透明度柔和散景，随封面自然融入背景
                if (heroCoverModel != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp)
                    ) {
                        GlideAsyncImage(
                            model = heroCoverModel,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            maxSizePx = 144,
                            modifier = Modifier
                                .fillMaxSize()
                                .blur(22.dp)
                                .graphicsLayer { alpha = 0.28f }
                        )
                        val heroScrimBrush = remember(bgColor) {
                            Brush.verticalGradient(
                                0f to bgColor.copy(alpha = 0.22f),
                                0.55f to bgColor.copy(alpha = 0.68f),
                                1f to bgColor
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(heroScrimBrush)
                        )
                    }
                }

        when {
            isLoading && detail == null && initialSummary != null -> {
                val preview = initialSummary
                val previewCoverModel: Any = remember(preview.coverUrl, preview.key) {
                    when (sourceId) {
                        SourceId.EHENTAI -> EhDirectImageModel(preview.coverUrl, EhCookieStore.isExMode(context))
                        SourceId.JMCOMIC -> JmDirectImageModel(preview.coverUrl, "jm_cover:${preview.key.galleryId}")
                        SourceId.NHENTAI -> preview.coverUrl
                    }
                }
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 860.dp)
                            .fillMaxSize()
                            .padding(top = topBarSpace, start = MdSpacing.sm, end = MdSpacing.sm, bottom = navBottomPad + MdSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(MdSpacing.sm)
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.extraLarge,
                            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.86f),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(MdSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(MdSpacing.md),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    GlideAsyncImage(
                                        model = previewCoverModel,
                                        contentDescription = preview.title,
                                        contentScale = ContentScale.Crop,
                                        maxSizePx = 480,
                                        modifier = Modifier
                                            .width(108.dp)
                                            .aspectRatio(0.71f)
                                            .sharedUnifiedCover(preview.key.compositeId, RoundedCornerShape(14.dp))
                                            .clip(RoundedCornerShape(14.dp))
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = preview.title,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        ShimmerPlaceholder(Modifier.fillMaxWidth(0.55f).height(14.dp).clip(RoundedCornerShape(6.dp)))
                                        ShimmerPlaceholder(Modifier.fillMaxWidth(0.4f).height(12.dp).clip(RoundedCornerShape(6.dp)))
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm)
                        ) {
                            repeat(3) {
                                ShimmerPlaceholder(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(0.72f)
                                        .clip(MaterialTheme.shapes.medium)
                                )
                            }
                        }
                    }
                }
            }
            isLoading && detail == null -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 860.dp)
                            .fillMaxSize()
                            .padding(top = topBarSpace, start = MdSpacing.md, end = MdSpacing.md, bottom = navBottomPad),
                        verticalArrangement = Arrangement.spacedBy(MdSpacing.md)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(MdSpacing.md)
                        ) {
                            ShimmerPlaceholder(
                                modifier = Modifier
                                    .width(108.dp)
                                    .aspectRatio(0.71f)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ShimmerPlaceholder(Modifier.fillMaxWidth(0.92f).height(20.dp).clip(RoundedCornerShape(8.dp)))
                                ShimmerPlaceholder(Modifier.fillMaxWidth(0.65f).height(16.dp).clip(RoundedCornerShape(8.dp)))
                                ShimmerPlaceholder(Modifier.fillMaxWidth(0.45f).height(14.dp).clip(RoundedCornerShape(8.dp)))
                                Spacer(Modifier.height(4.dp))
                                ShimmerPlaceholder(Modifier.width(120.dp).height(34.dp).clip(RoundedCornerShape(50)))
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs)) {
                            repeat(4) { idx ->
                                ShimmerPlaceholder(Modifier.width((58 + idx * 14).dp).height(26.dp).clip(RoundedCornerShape(6.dp)))
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm)
                        ) {
                            repeat(3) {
                                ShimmerPlaceholder(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(0.72f)
                                        .clip(MaterialTheme.shapes.medium)
                                )
                            }
                        }
                    }
                }
            }
            errorMsg != null && detail == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topBarSpace),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStateView(
                        icon = Icons.Rounded.WifiOff,
                        title = errorMsg ?: stringResource(R.string.failed),
                        actionLabel = stringResource(R.string.retry),
                        onAction = { reloadNonce++ }
                    )
                }
            }
            else -> {
                val d = detail ?: return@Box
                val coverModel: Any = remember(d.coverUrl, d.key) {
                    when (sourceId) {
                        SourceId.EHENTAI -> EhDirectImageModel(d.coverUrl, d.ehIsEx)
                        SourceId.JMCOMIC -> JmDirectImageModel(d.coverUrl, "jm_cover:${d.key.galleryId}")
                        SourceId.NHENTAI -> d.coverUrl
                    }
                }
                val resumeChapterId = lastReadInfo?.first?.takeIf { it.isNotBlank() }
                    ?: d.chapters.firstOrNull { !it.isPageJumpChapter }?.chapterId.orEmpty()
                val resumePage = lastReadInfo?.second ?: 0

                val allDone = if (sourceId == SourceId.JMCOMIC && d.chapters.isNotEmpty()) {
                    d.chapters.all { downloadedChapters[it.chapterId] == UnifiedDownloadStatus.COMPLETED }
                } else {
                    downloadedChapters[""] == UnifiedDownloadStatus.COMPLETED
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        state = detailListState,
                        modifier = Modifier
                            .widthIn(max = 860.dp)
                            .fillMaxSize(),
                        contentPadding = PaddingValues(
                            top = topBarSpace,
                            start = MdSpacing.sm,
                            end = MdSpacing.sm,
                            bottom = navBottomPad + 86.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(MdSpacing.sm)
                    ) {
                        // 1. 通透精致的头部画册卡片（大比例封面 + 层次排版 + 操作 + 折叠标签）
                        item(key = "hero_card") {
                            Surface(
                                shape = MaterialTheme.shapes.extraLarge,
                                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.92f),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.32f)),
                                shadowElevation = 0.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateContentSize(NClientMotion.snappySpring())
                                        .padding(MdSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // 封面 + 标题 + 元信息胶囊
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(MdSpacing.md),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            shadowElevation = 6.dp,
                                            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.22f)),
                                            modifier = Modifier
                                                .width(108.dp)
                                                .aspectRatio(0.71f)
                                        ) {
                                            GlideAsyncImage(
                                                model = coverModel,
                                                contentDescription = d.title,
                                                contentScale = ContentScale.Crop,
                                                maxSizePx = 560,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .sharedUnifiedCover(d.key.compositeId, RoundedCornerShape(14.dp))
                                                    .clickable { onOpenReader(d, resumeChapterId, resumePage) }
                                            )
                                        }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = d.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = if (titleExpanded) Int.MAX_VALUE else 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.combinedClickable(
                                                onClick = { titleExpanded = !titleExpanded },
                                                onLongClick = {
                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    copyAndNotify(d.title, resources.getString(R.string.title_copied_to_clipboard))
                                                }
                                            )
                                        )

                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            val idBadge = if (sourceId == SourceId.JMCOMIC) "JM${d.key.galleryId}" else "#${d.key.galleryId}"
                                            Surface(
                                                onClick = {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    copyAndNotify(d.key.galleryId, resources.getString(R.string.id_copied_to_clipboard))
                                                },
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerHighest
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.ContentCopy,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                    Text(
                                                        text = idBadge,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            if (d.category.isNotBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = Color(if (d.categoryColorHex != 0L) d.categoryColorHex else 0xFF607D8B)
                                                ) {
                                                    Text(
                                                        text = d.category,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color.White,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            if (d.rating > 0f) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFFFB300), modifier = Modifier.size(12.dp))
                                                        Text(
                                                            text = stringResource(R.string.rating_detail_format, d.rating),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        val metaLine = buildString {
                                            if (d.uploader.isNotBlank()) append(d.uploader)
                                            if (d.pageCount > 0) {
                                                if (isNotEmpty()) append(" · ")
                                                append(resources.getString(R.string.page_count_format, d.pageCount))
                                            }
                                            if (d.chapters.size > 1) {
                                                if (isNotEmpty()) append(" · ")
                                                append("${d.chapters.size} ${resources.getString(R.string.reader_chapters)}")
                                            }
                                            if (d.fileSizeText.isNotBlank()) {
                                                if (isNotEmpty()) append(" · ")
                                                append(d.fileSizeText)
                                            }
                                        }
                                        if (metaLine.isNotBlank()) {
                                            Text(
                                                text = metaLine,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                // 紧凑操作行（对齐原版 GalleryDetailScreen：主阅读按钮 + 弹簧缩放收藏 + 下载 + 评价/点赞 + 评论）
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = { onOpenReader(d, resumeChapterId, resumePage) },
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(38.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (resumePage > 0) stringResource(R.string.resume_from_page, resumePage + 1)
                                            else stringResource(R.string.action_read),
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }

                                    val favScaleAnim = remember { Animatable(1f) }
                                    var prevFavState by remember(d.key.compositeId) { mutableStateOf(d.isFavorited) }
                                    LaunchedEffect(d.isFavorited) {
                                        if (d.isFavorited != prevFavState) {
                                            prevFavState = d.isFavorited
                                            if (d.isFavorited) {
                                                favScaleAnim.animateTo(1.22f, NClientMotion.quickTween())
                                                favScaleAnim.animateTo(1f, NClientMotion.snappySpring())
                                            }
                                        }
                                    }
                                    FilledTonalIconButton(
                                        enabled = !isFavBusy,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            when (sourceId) {
                                                SourceId.EHENTAI -> {
                                                    if (!EhCookieStore.isLoggedIn(context)) {
                                                        onOpenAccountHub()
                                                        return@FilledTonalIconButton
                                                    }
                                                    scope.launch {
                                                        isFavBusy = true
                                                        val pop = EhApiClient.fetchFavoritePopup(context, d.key.galleryId, d.key.token, d.ehIsEx).getOrNull()
                                                        ehFavPopup = pop ?: EhFavPopupInfo(d.favoriteSlot, "", (0..9).map { resources.getString(R.string.eh_fav_slot_format, it) })
                                                        isFavBusy = false
                                                        showEhFavDialog = true
                                                    }
                                                }
                                                SourceId.JMCOMIC -> {
                                                    if (!JmNetwork.isLoggedIn(context)) {
                                                        onOpenAccountHub()
                                                        return@FilledTonalIconButton
                                                    }
                                                    scope.launch {
                                                        isFavBusy = true
                                                        val res = JmApiClient.toggleFavorite(context, d.key.galleryId, d.isFavorited)
                                                        isFavBusy = false
                                                        res.onSuccess { nowFav ->
                                                            detail = d.copy(isFavorited = nowFav)
                                                            snackbarHostState.showSnackbar(
                                                                resources.getString(if (nowFav) R.string.added_to_cloud_favorites else R.string.removed_from_cloud_favorites)
                                                            )
                                                        }.onFailure {
                                                            snackbarHostState.showSnackbar(it.message ?: resources.getString(R.string.failed))
                                                        }
                                                    }
                                                }
                                                SourceId.NHENTAI -> Unit
                                            }
                                        },
                                        modifier = Modifier
                                            .size(38.dp)
                                            .graphicsLayer {
                                                scaleX = favScaleAnim.value
                                                scaleY = favScaleAnim.value
                                            }
                                    ) {
                                        Icon(
                                            imageVector = if (d.isFavorited) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = stringResource(R.string.tab_favorites),
                                            tint = if (d.isFavorited) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    FilledTonalIconButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            requestDownload(d)
                                        },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (allDone) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                                            contentDescription = stringResource(R.string.detail_download),
                                            tint = if (allDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    if (sourceId == SourceId.JMCOMIC) {
                                        FilledTonalIconButton(
                                            enabled = !isLikeBusy,
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                if (d.isLiked) return@FilledTonalIconButton
                                                scope.launch {
                                                    isLikeBusy = true
                                                    val res = JmApiClient.likeAlbum(context, d.key.galleryId)
                                                    isLikeBusy = false
                                                    if (res.isSuccess) detail = d.copy(isLiked = true, likesCount = d.likesCount + 1)
                                                    snackbarHostState.showSnackbar(res.getOrElse { it.message ?: resources.getString(R.string.failed) })
                                                }
                                            },
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.ThumbUp,
                                                contentDescription = null,
                                                tint = if (d.isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    } else if (sourceId == SourceId.EHENTAI) {
                                        FilledTonalIconButton(
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                if (!EhCookieStore.isLoggedIn(context)) onOpenAccountHub() else showEhRateDialog = true
                                            },
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Icon(Icons.Rounded.Star, contentDescription = stringResource(R.string.detail_rate), modifier = Modifier.size(18.dp))
                                        }
                                    }

                                    FilledTonalIconButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onOpenComments(d)
                                        },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Comment, contentDescription = stringResource(R.string.comments), modifier = Modifier.size(18.dp))
                                    }
                                }

                                // 站内特色次要快捷行（仅当可用时展示：JM 收藏夹归档 / EH 种子 / EH 归档）
                                val showJmFolderBtn = sourceId == SourceId.JMCOMIC && d.isFavorited && JmNetwork.isLoggedIn(context)
                                val showEhTorrentBtn = sourceId == SourceId.EHENTAI && d.torrentCount > 0
                                val showEhArchiverBtn = sourceId == SourceId.EHENTAI && d.ehArchiverOr.isNotBlank() && EhCookieStore.isLoggedIn(context)
                                if (showJmFolderBtn || showEhTorrentBtn || showEhArchiverBtn) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (showJmFolderBtn) {
                                            AssistChip(
                                                onClick = {
                                                    scope.launch {
                                                        val res = JmApiClient.fetchFavorites(context, 1).getOrNull()
                                                        jmFolders = res?.folders?.filter { it.id != "0" }.orEmpty()
                                                        showJmFolderDialog = true
                                                    }
                                                },
                                                leadingIcon = { Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                                label = { Text(stringResource(R.string.detail_folder), style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                        if (showEhTorrentBtn) {
                                            AssistChip(
                                                onClick = {
                                                    scope.launch {
                                                        ehTorrents = EhApiClient.fetchTorrents(context, d.key.galleryId, d.key.token, d.ehIsEx).getOrDefault(emptyList())
                                                        showEhTorrentsDialog = true
                                                    }
                                                },
                                                leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                                label = { Text("${stringResource(R.string.detail_torrents)} (${d.torrentCount})", style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                        if (showEhArchiverBtn) {
                                            AssistChip(
                                                onClick = {
                                                    scope.launch {
                                                        ehArchiverInfo = EhApiClient.fetchArchiverInfo(
                                                            context, d.key.galleryId, d.key.token, d.ehArchiverOr, d.ehIsEx
                                                        ).getOrNull()
                                                        showArchiverDialog = true
                                                    }
                                                },
                                                leadingIcon = { Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                                label = { Text(stringResource(R.string.detail_archiver), style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                }

                                // 可折叠简介
                                if (d.description.isNotBlank()) {
                                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                                    Text(
                                        text = d.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = if (descExpanded) Int.MAX_VALUE else 3,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { descExpanded = !descExpanded }
                                    )
                                }

                                // 紧凑可折叠标签区（完全对齐原版 GalleryDetailScreen：小胶囊、超过 10 个自动折叠、弹簧展开收起）
                                if (d.tagGroups.isNotEmpty()) {
                                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                                    val totalTags = remember(d.tagGroups) { d.tagGroups.sumOf { it.tags.size } }
                                    val collapsedLimit = 10
                                    var remainingQuota = if (tagsExpanded) Int.MAX_VALUE else collapsedLimit
                                    var hiddenTagCount = 0

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .animateContentSize(NClientMotion.snappySpring()),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        d.tagGroups.forEach { group ->
                                            if (remainingQuota <= 0) {
                                                hiddenTagCount += group.tags.size
                                            } else {
                                                val showList = if (group.tags.size <= remainingQuota) group.tags else {
                                                    hiddenTagCount += (group.tags.size - remainingQuota)
                                                    group.tags.take(remainingQuota)
                                                }
                                                remainingQuota -= showList.size

                                                val palette = tagNamespacePalette(group.namespace.ifBlank { group.displayTitle })
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(5.dp),
                                                        color = palette.headerBg
                                                    ) {
                                                        Text(
                                                            text = group.displayTitle,
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                            color = palette.headerFg,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                    showList.forEach { tag ->
                                                        val displayName = if (!tagsExpanded && tag.name.length > 22) tag.name.take(20) + "…" else tag.name
                                                        Surface(
                                                            shape = RoundedCornerShape(5.dp),
                                                            color = palette.chipBg,
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(5.dp))
                                                                .combinedClickable(
                                                                    onClick = {
                                                                        if (sourceId == SourceId.EHENTAI && EhCookieStore.isLoggedIn(context) && d.ehApiKey.isNotBlank()) {
                                                                            actionTagTarget = tag
                                                                        } else {
                                                                            onOpenTagSearch(sourceId, tag.queryToken)
                                                                        }
                                                                    },
                                                                    onLongClick = {
                                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                        copyAndNotify(tag.name, resources.getString(R.string.copied_to_clipboard))
                                                                    }
                                                                )
                                                        ) {
                                                            Text(
                                                                text = displayName,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = palette.chipFg,
                                                                maxLines = 1,
                                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (sourceId == SourceId.EHENTAI && EhCookieStore.isLoggedIn(context) && d.ehApiKey.isNotBlank()) {
                                                Surface(
                                                    onClick = { showAddEhTagDialog = true },
                                                    shape = RoundedCornerShape(50),
                                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                                    modifier = Modifier.padding(end = 6.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                                                        Text(
                                                            text = stringResource(R.string.add),
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                }
                                            }
                                            if (totalTags > collapsedLimit) {
                                                Surface(
                                                    onClick = {
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        tagsExpanded = !tagsExpanded
                                                    },
                                                    shape = RoundedCornerShape(50),
                                                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                                                ) {
                                                    Text(
                                                        text = if (tagsExpanded) stringResource(R.string.collapse_tags)
                                                        else stringResource(R.string.more_tags_format, hiddenTagCount),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. E-Hentai 前作 & 后续连载/更新版本链
                    if (sourceId == SourceId.EHENTAI && (d.parentGallery != null || d.newerVersions.isNotEmpty())) {
                        item(key = "eh_versions") {
                            ElevatedCard(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(MdSpacing.sm),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(stringResource(R.string.detail_versions), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        d.parentGallery?.let { parent ->
                                            AssistChip(
                                                onClick = { onOpenLinkedGallery(parent.key) },
                                                label = { Text(parent.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                            )
                                        }
                                        d.newerVersions.forEach { newer ->
                                            AssistChip(
                                                onClick = { onOpenLinkedGallery(newer.key) },
                                                label = { Text(newer.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. 统一章节目录卡片（支持 JM 多话分页分组 1-50/51-100 & EH 页码目录）
                    if (d.chapters.isNotEmpty()) {
                        item(key = "chapters") {
                            val orderedAll = remember(d.chapters, reverseChapters) {
                                if (reverseChapters) d.chapters.asReversed() else d.chapters
                            }
                            val chunkSize = 50
                            val chunkCount = ((orderedAll.size - 1) / chunkSize) + 1
                            val safeChunkIdx = chapterGroupIdx.coerceIn(0, (chunkCount - 1).coerceAtLeast(0))
                            val displayChapters = remember(orderedAll, safeChunkIdx) {
                                if (orderedAll.size <= chunkSize) orderedAll
                                else orderedAll.subList(safeChunkIdx * chunkSize, ((safeChunkIdx + 1) * chunkSize).coerceAtMost(orderedAll.size))
                            }
                            ElevatedCard(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateContentSize(NClientMotion.snappySpring())
                                        .padding(MdSpacing.sm),
                                    verticalArrangement = Arrangement.spacedBy(MdSpacing.xs)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "${stringResource(R.string.reader_chapters)} (${d.chapters.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            TextButton(
                                                onClick = {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    showFullChapterName = !showFullChapterName
                                                },
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.chapter_display_toggle),
                                                    fontWeight = if (showFullChapterName) FontWeight.Bold else FontWeight.Medium
                                                )
                                            }
                                            if (sourceId == SourceId.JMCOMIC && d.chapters.size > 1) {
                                                TextButton(
                                                    onClick = { showChapterDownloadDialog = true },
                                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Checklist, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(3.dp))
                                                    Text(stringResource(R.string.detail_select_chapters))
                                                }
                                            }
                                            TextButton(
                                                onClick = {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    reverseChapters = !reverseChapters
                                                    chapterGroupIdx = 0
                                                },
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Icon(Icons.Rounded.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(2.dp))
                                                Text(stringResource(if (reverseChapters) R.string.detail_order_desc else R.string.detail_order_asc))
                                            }
                                        }
                                    }
                                    if (chunkCount > 1) {
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            items(chunkCount) { gIdx ->
                                                val start = gIdx * chunkSize + 1
                                                val end = ((gIdx + 1) * chunkSize).coerceAtMost(orderedAll.size)
                                                FilterChip(
                                                    selected = safeChunkIdx == gIdx,
                                                    onClick = { chapterGroupIdx = gIdx },
                                                    label = { Text("$start-$end") }
                                                )
                                            }
                                        }
                                    }
                                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                        val cols = remember(d.chapters, maxWidth, showFullChapterName) {
                                            computeAdaptiveChapterColumns(d.chapters, maxWidth.value, showFullChapterName)
                                        }
                                        val rows = remember(displayChapters, cols) { displayChapters.chunked(cols) }
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            rows.forEach { rowChapters ->
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    rowChapters.forEach { ch ->
                                                        val isLast = !ch.isPageJumpChapter && lastReadInfo?.first == ch.chapterId
                                                        val hasRead = !ch.isPageJumpChapter && readChapters.containsKey(ch.chapterId)
                                                        val dlStatus = if (ch.isPageJumpChapter) null else downloadedChapters[ch.chapterId]
                                                        val fallbackText = stringResource(R.string.chapter_index_format, ch.index + 1)
                                                        val chapterLabel = remember(ch.title, fallbackText, showFullChapterName) {
                                                            formatChapterGridLabel(
                                                                rawTitle = ch.title,
                                                                fallback = fallbackText,
                                                                showFullName = showFullChapterName
                                                            )
                                                        }
                                                        Surface(
                                                            onClick = {
                                                                if (ch.isPageJumpChapter) {
                                                                    onOpenReader(d, "", ch.startPageZeroBased)
                                                                } else {
                                                                    val p = readChapters[ch.chapterId] ?: 0
                                                                    onOpenReader(d, ch.chapterId, p)
                                                                }
                                                            },
                                                            shape = RoundedCornerShape(10.dp),
                                                            color = when {
                                                                isLast -> MaterialTheme.colorScheme.primaryContainer
                                                                hasRead -> MaterialTheme.colorScheme.surfaceContainerHighest
                                                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                                            },
                                                            border = if (dlStatus == UnifiedDownloadStatus.COMPLETED) {
                                                                BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                                            } else null,
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.Center,
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(horizontal = 6.dp, vertical = 9.dp)
                                                            ) {
                                                                if (ch.isPageJumpChapter && ch.sortLabel.isNotBlank()) {
                                                                    Text(
                                                                        text = ch.sortLabel,
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        color = MaterialTheme.colorScheme.primary,
                                                                        fontWeight = FontWeight.Bold,
                                                                        maxLines = 1,
                                                                        modifier = Modifier.padding(end = 2.dp)
                                                                    )
                                                                }
                                                                Text(
                                                                    text = chapterLabel,
                                                                    style = MaterialTheme.typography.labelMedium,
                                                                    color = if (isLast) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                                                    maxLines = if (showFullChapterName) 2 else 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                                if (dlStatus == UnifiedDownloadStatus.COMPLETED) {
                                                                    Icon(
                                                                        Icons.Rounded.DownloadDone,
                                                                        contentDescription = null,
                                                                        tint = MaterialTheme.colorScheme.primary,
                                                                        modifier = Modifier
                                                                            .padding(start = 2.dp)
                                                                            .size(12.dp)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                    repeat(cols - rowChapters.size) {
                                                        Spacer(modifier = Modifier.weight(1f))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. E-Hentai 缩略图预览墙（滑近末尾自动续拉后续分页，不再局限于首屏 20 页，并支持一键展开全部预览）
                    if (sourceId == SourceId.EHENTAI && d.thumbnails.isNotEmpty()) {
                        item(key = "eh_thumbs") {
                            val inlineThumbs = remember(d.key.compositeId) {
                                mutableStateListOf<UnifiedThumbItem>().apply { addAll(d.thumbnails) }
                            }
                            var inlineThumbPage by remember(d.key.compositeId) { mutableIntStateOf(0) }
                            var inlineLoadingMore by remember(d.key.compositeId) { mutableStateOf(false) }
                            val inlineRowState = rememberLazyListState()
                            val firstPageSize = d.thumbnails.size.coerceAtLeast(20)
                            val totalThumbPages = ((d.pageCount - 1) / firstPageSize) + 1
                            val shouldLoadMoreInline by remember(d.pageCount) {
                                derivedStateOf {
                                    val total = inlineRowState.layoutInfo.totalItemsCount
                                    val lastVisible = inlineRowState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                                    total > 0 && lastVisible >= total - 5
                                }
                            }
                            LaunchedEffect(shouldLoadMoreInline, inlineThumbPage, inlineThumbs.size) {
                                if (shouldLoadMoreInline && !inlineLoadingMore && inlineThumbPage + 1 < totalThumbPages && inlineThumbs.size < d.pageCount) {
                                    inlineLoadingMore = true
                                    val nextP = inlineThumbPage + 1
                                    val more = EhApiClient.fetchThumbnailPage(context, d.key.galleryId, d.key.token, nextP, d.ehIsEx)
                                        .getOrNull().orEmpty()
                                    if (more.isNotEmpty()) {
                                        val seen = inlineThumbs.mapTo(HashSet()) { it.pageIndex }
                                        more.forEach { if (seen.add(it.pageIndex)) inlineThumbs.add(it) }
                                        inlineThumbPage = nextP
                                    }
                                    inlineLoadingMore = false
                                }
                            }
                            ElevatedCard(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(MdSpacing.sm),
                                    verticalArrangement = Arrangement.spacedBy(MdSpacing.xs)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "${stringResource(R.string.detail_preview)} (${d.pageCount}P)",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (d.pageCount > d.thumbnails.size) {
                                            TextButton(onClick = { showAllThumbsSheet = true }) {
                                                Icon(Icons.Rounded.GridView, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(stringResource(R.string.detail_all_previews))
                                            }
                                        }
                                    }
                                    LazyRow(
                                        state = inlineRowState,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(inlineThumbs, key = { it.pageIndex }) { thumb ->
                                            val model: Any = if (thumb.isSprite) {
                                                EhSpriteThumbModel(
                                                    url = thumb.thumbUrl,
                                                    offsetX = thumb.spriteOffsetX,
                                                    width = thumb.spriteWidth,
                                                    height = thumb.spriteHeight
                                                )
                                            } else {
                                                EhDirectImageModel(thumb.thumbUrl, d.ehIsEx)
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .width(96.dp)
                                                    .aspectRatio(0.71f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                                    .clickable { onOpenReader(d, "", thumb.pageIndex) }
                                            ) {
                                                GlideAsyncImage(
                                                    model = model,
                                                    contentDescription = "P${thumb.pageIndex + 1}",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(topStart = 8.dp),
                                                    color = Color.Black.copy(alpha = 0.65f),
                                                    modifier = Modifier.align(Alignment.BottomEnd)
                                                ) {
                                                    Text(
                                                        text = "${thumb.pageIndex + 1}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color.White,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 5. 相关推荐
                    if (d.related.isNotEmpty()) {
                        item(key = "related") {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(MdSpacing.xs),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.related),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs)) {
                                    items(d.related, key = { it.key.compositeId }) { rel ->
                                        UnifiedGalleryCard(
                                            summary = rel,
                                            onClick = { onOpenRelated(rel) },
                                            modifier = Modifier.width(126.dp)
                                        )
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

            // 顶层液态玻璃悬浮导航层（顶部返回/分享球 + 滚动浮现玻璃标题胶囊 + 底部拇指直达液态玻璃阅读浮坞）
            CompositionLocalProvider(LocalLiquidGlassBackdrop provides detailBackdrop) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .appHeaderSurface()
                        .padding(top = statusTopPad, start = 10.dp, end = 10.dp, bottom = 2.dp)
                ) {
                    LiquidGlassIconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.prev),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showFloatingTitle,
                            enter = fadeIn(NClientMotion.quickTween()) + scaleIn(initialScale = 0.92f, animationSpec = NClientMotion.expressiveSpring()),
                            exit = fadeOut(NClientMotion.quickTween()) + scaleOut(targetScale = 0.94f)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(40.dp)
                                    .liquidGlassSurface(
                                        shape = CircleShape,
                                        blurRadius = 14.dp,
                                        lensHeight = 9.dp,
                                        lensAmount = 16.dp
                                    )
                                    .padding(horizontal = 14.dp)
                            ) {
                                Text(
                                    text = detail?.title ?: initialSummary?.title ?: "${sourceId.shortBadge}#$galleryId",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    detail?.let { d ->
                        LiquidGlassIconButton(
                            onClick = {
                                val shareUrl = when (sourceId) {
                                    SourceId.EHENTAI -> "https://${if (d.ehIsEx) "exhentai.org" else "e-hentai.org"}/g/${d.key.galleryId}/${d.key.token}/"
                                    SourceId.JMCOMIC -> "JM${d.key.galleryId}"
                                    SourceId.NHENTAI -> ""
                                }
                                if (shareUrl.isNotBlank()) {
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "${d.title}\n$shareUrl")
                                    }
                                    context.startActivity(Intent.createChooser(intent, resources.getString(R.string.share)))
                                }
                            }
                        ) {
                            Icon(
                                Icons.Rounded.Share,
                                contentDescription = stringResource(R.string.share),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                // 底部悬浮液态玻璃阅读浮坞：滚动看目录、看评论时，拇指随时一键「继续阅读 / 收藏 / 下载」
                detail?.let { d ->
                    val dockResumeChapterId = lastReadInfo?.first?.takeIf { it.isNotBlank() }
                        ?: d.chapters.firstOrNull { !it.isPageJumpChapter }?.chapterId.orEmpty()
                    val dockResumePage = lastReadInfo?.second ?: 0
                    val dockAllDone = if (sourceId == SourceId.JMCOMIC && d.chapters.isNotEmpty()) {
                        d.chapters.all { downloadedChapters[it.chapterId] == UnifiedDownloadStatus.COMPLETED }
                    } else {
                        downloadedChapters[""] == UnifiedDownloadStatus.COMPLETED
                    }

                    AnimatedVisibility(
                        visible = showFloatingTitle,
                        enter = fadeIn(NClientMotion.quickTween()) + scaleIn(initialScale = 0.92f, animationSpec = NClientMotion.expressiveSpring()),
                        exit = fadeOut(NClientMotion.quickTween()) + scaleOut(targetScale = 0.94f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(bottomEdgeGlassScrimBrush())
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 460.dp)
                                .height(56.dp)
                                .liquidGlassSurface(
                                    shape = CircleShape,
                                    blurRadius = 14.dp,
                                    lensHeight = 10.dp,
                                    lensAmount = 16.dp,
                                    chromaticAberration = false
                                )
                                .padding(horizontal = 6.dp)
                        ) {
                            val dockFavScaleAnim = remember { Animatable(1f) }
                            LaunchedEffect(d.isFavorited) {
                                if (d.isFavorited) {
                                    dockFavScaleAnim.animateTo(0.84f, NClientMotion.fastEffects())
                                    dockFavScaleAnim.animateTo(1.18f, NClientMotion.fastSpatial())
                                    dockFavScaleAnim.animateTo(1f, NClientMotion.fastSpatial())
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                IconButton(
                                    enabled = !isFavBusy,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        when (sourceId) {
                                            SourceId.EHENTAI -> {
                                                if (!EhCookieStore.isLoggedIn(context)) {
                                                    onOpenAccountHub()
                                                    return@IconButton
                                                }
                                                scope.launch {
                                                    isFavBusy = true
                                                    val pop = EhApiClient.fetchFavoritePopup(context, d.key.galleryId, d.key.token, d.ehIsEx).getOrNull()
                                                    ehFavPopup = pop ?: EhFavPopupInfo(d.favoriteSlot, "", (0..9).map { resources.getString(R.string.eh_fav_slot_format, it) })
                                                    isFavBusy = false
                                                    showEhFavDialog = true
                                                }
                                            }
                                            SourceId.JMCOMIC -> {
                                                if (!JmNetwork.isLoggedIn(context)) {
                                                    onOpenAccountHub()
                                                    return@IconButton
                                                }
                                                scope.launch {
                                                    isFavBusy = true
                                                    val res = JmApiClient.toggleFavorite(context, d.key.galleryId, d.isFavorited)
                                                    isFavBusy = false
                                                    res.onSuccess { nowFav ->
                                                        detail = d.copy(isFavorited = nowFav)
                                                        snackbarHostState.showSnackbar(
                                                            resources.getString(if (nowFav) R.string.added_to_cloud_favorites else R.string.removed_from_cloud_favorites)
                                                        )
                                                    }.onFailure {
                                                        snackbarHostState.showSnackbar(it.message ?: resources.getString(R.string.failed))
                                                    }
                                                }
                                            }
                                            SourceId.NHENTAI -> Unit
                                        }
                                    },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .graphicsLayer {
                                            val s = dockFavScaleAnim.value
                                            scaleX = s
                                            scaleY = s
                                        }
                                ) {
                                    Icon(
                                        imageVector = if (d.isFavorited) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = stringResource(R.string.tab_favorites),
                                        tint = if (d.isFavorited) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Button(
                                    onClick = { onOpenReader(d, dockResumeChapterId, dockResumePage) },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (dockResumePage > 0) stringResource(R.string.resume_from_page, dockResumePage + 1)
                                        else stringResource(R.string.action_read),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        requestDownload(d)
                                    },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        imageVector = if (dockAllDone) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                                        contentDescription = stringResource(R.string.detail_download),
                                        tint = if (dockAllDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // JM 多章节批量选择下载弹窗
    if (showChapterDownloadDialog && detail != null) {
        val d = detail!!
        val selectedIds = remember(d.chapters) {
            mutableStateListOf<String>().apply {
                d.chapters.forEach { ch ->
                    if (downloadedChapters[ch.chapterId] != UnifiedDownloadStatus.COMPLETED) {
                        add(ch.chapterId)
                    }
                }
            }
        }
        AlertDialog(
            onDismissRequest = { showChapterDownloadDialog = false },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.detail_select_chapters))
                    TextButton(onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (selectedIds.size == d.chapters.size) {
                            selectedIds.clear()
                        } else {
                            selectedIds.clear()
                            selectedIds.addAll(d.chapters.map { it.chapterId })
                        }
                    }) {
                        Text(stringResource(if (selectedIds.size == d.chapters.size) R.string.cancel else R.string.select_all))
                    }
                }
            },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    items(d.chapters, key = { it.chapterId }) { ch ->
                        val checked = ch.chapterId in selectedIds
                        val done = downloadedChapters[ch.chapterId] == UnifiedDownloadStatus.COMPLETED
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) selectedIds.remove(ch.chapterId) else selectedIds.add(ch.chapterId)
                                }
                                .padding(vertical = 2.dp)
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { on ->
                                    if (on) {
                                        if (!checked) selectedIds.add(ch.chapterId)
                                    } else {
                                        selectedIds.remove(ch.chapterId)
                                    }
                                }
                            )
                            Text(
                                text = ch.title,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (done) {
                                Icon(Icons.Rounded.DownloadDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = selectedIds.isNotEmpty(),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val selected = selectedIds.toSet()
                        requestDownload(d, d.chapters.filter { it.chapterId in selected })
                        showChapterDownloadDialog = false
                    }
                ) { Text("${stringResource(R.string.detail_download)} (${selectedIds.size})") }
            },
            dismissButton = {
                TextButton(onClick = { showChapterDownloadDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    // JM 移动至收藏夹弹窗
    if (showJmFolderDialog && detail != null) {
        val d = detail!!
        AlertDialog(
            onDismissRequest = { showJmFolderDialog = false },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(stringResource(R.string.detail_folder)) },
            text = {
                if (jmFolders.isEmpty()) {
                    Text(stringResource(R.string.no_entry_found))
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                        items(jmFolders, key = { it.id }) { folder ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showJmFolderDialog = false
                                        scope.launch {
                                            val res = JmApiClient.moveToFavoriteFolder(context, d.key.galleryId, folder.id)
                                            if (res.isSuccess) onFavoriteMutated(sourceId)
                                            snackbarHostState.showSnackbar(
                                                if (res.isSuccess) "${resources.getString(R.string.detail_folder)}: ${folder.name}"
                                                else res.exceptionOrNull()?.message ?: resources.getString(R.string.failed)
                                            )
                                        }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(folder.name)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showJmFolderDialog = false }) { Text(stringResource(R.string.ok)) } }
        )
    }

    // E-Hentai 种子列表弹窗
    if (showEhTorrentsDialog) {
        AlertDialog(
            onDismissRequest = { showEhTorrentsDialog = false },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(stringResource(R.string.detail_torrents)) },
            text = {
                if (ehTorrents.isEmpty()) {
                    Text(stringResource(R.string.no_entry_found))
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(ehTorrents, key = { it.downloadUrl }) { t ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val copyVal = if (t.infoHash.isNotBlank()) "magnet:?xt=urn:btih:${t.infoHash}" else t.downloadUrl
                                        copyAndNotify(copyVal, resources.getString(R.string.copied_to_clipboard))
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(t.name, style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = "${t.size} · S:${t.seeds} P:${t.peers}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showEhTorrentsDialog = false }) { Text(stringResource(R.string.ok)) } }
        )
    }

    // E-Hentai 10 彩色槽位收藏 + 备注弹窗
    if (showEhFavDialog && detail != null) {
        val d = detail!!
        val popup = ehFavPopup ?: EhFavPopupInfo(d.favoriteSlot, "", (0..9).map { resources.getString(R.string.eh_fav_slot_format, it) })
        var chosenSlot by remember(popup) { mutableStateOf(popup.selectedSlot ?: 0) }
        var noteText by remember(popup) { mutableStateOf(popup.note) }
        AlertDialog(
            onDismissRequest = { showEhFavDialog = false },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(stringResource(R.string.tab_favorites)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LazyColumn(modifier = Modifier.height(230.dp)) {
                        items(10) { idx ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        chosenSlot = idx
                                    }
                                    .padding(vertical = 4.dp)
                            ) {
                                RadioButton(selected = chosenSlot == idx, onClick = { chosenSlot = idx })
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color(EhParsers.FAV_SLOT_COLORS[idx]))
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(popup.slotNames.getOrElse(idx) { resources.getString(R.string.eh_fav_slot_format, idx) })
                            }
                        }
                    }
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text(stringResource(R.string.comments)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    showEhFavDialog = false
                    scope.launch {
                        val res = EhApiClient.mutateFavorite(context, d.key.galleryId, d.key.token, chosenSlot, noteText, d.ehIsEx)
                        res.onSuccess { slot ->
                            detail = d.copy(
                                isFavorited = slot != null,
                                favoriteSlot = slot,
                                favoriteNote = noteText,
                                favoriteSlotName = slot?.let { popup.slotNames.getOrElse(it) { resources.getString(R.string.eh_fav_slot_format, it) } }.orEmpty()
                            )
                            snackbarHostState.showSnackbar(resources.getString(R.string.eh_fav_saved))
                        }.onFailure {
                            snackbarHostState.showSnackbar(it.message ?: resources.getString(R.string.failed))
                        }
                    }
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                Row {
                    if (d.isFavorited) {
                        TextButton(onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showEhFavDialog = false
                            scope.launch {
                                val res = EhApiClient.mutateFavorite(context, d.key.galleryId, d.key.token, null, "", d.ehIsEx)
                                res.onSuccess {
                                    detail = d.copy(isFavorited = false, favoriteSlot = null, favoriteSlotName = "", favoriteNote = "")
                                    snackbarHostState.showSnackbar(resources.getString(R.string.eh_fav_removed))
                                }.onFailure {
                                    snackbarHostState.showSnackbar(it.message ?: resources.getString(R.string.failed))
                                }
                            }
                        }) { Text(stringResource(R.string.eh_fav_remove), color = MaterialTheme.colorScheme.error) }
                    }
                    TextButton(onClick = { showEhFavDialog = false }) { Text(stringResource(R.string.cancel)) }
                }
            }
        )
    }

    // E-Hentai 半星评分弹窗
    if (showEhRateDialog && detail != null) {
        val d = detail!!
        var score by remember { mutableFloatStateOf(d.rating.coerceIn(0.5f, 5f)) }
        AlertDialog(
            onDismissRequest = { showEhRateDialog = false },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(stringResource(R.string.detail_rate)) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("★ ${stringResource(R.string.rating_compact_format, score)}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Slider(
                        value = score,
                        onValueChange = { score = (kotlin.math.round(it * 2f) / 2f).coerceIn(0.5f, 5f) },
                        valueRange = 0.5f..5f,
                        steps = 8
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    showEhRateDialog = false
                    scope.launch {
                        val res = EhApiClient.rateGallery(
                            context, d.key.galleryId, d.key.token, d.ehApiUid, d.ehApiKey, score, d.ehIsEx
                        )
                        res.onSuccess { newAvg ->
                            detail = d.copy(rating = newAvg)
                            snackbarHostState.showSnackbar(resources.getString(R.string.eh_rating_saved, score))
                        }.onFailure {
                            snackbarHostState.showSnackbar(it.message ?: resources.getString(R.string.failed))
                        }
                    }
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { showEhRateDialog = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }

    // E-Hentai 标签操作弹窗（搜索 / 点赞 / 点踩）
    val tagTarget = actionTagTarget
    if (tagTarget != null && detail != null) {
        val d = detail!!
        AlertDialog(
            onDismissRequest = { actionTagTarget = null },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("${tagTarget.namespace}:${tagTarget.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            actionTagTarget = null
                            onOpenTagSearch(sourceId, tagTarget.queryToken)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.eh_tag_search)) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FilledTonalButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                actionTagTarget = null
                                scope.launch {
                                    val res = EhApiClient.voteTag(
                                        context, d.key.galleryId, d.key.token, d.ehApiUid, d.ehApiKey,
                                        "${tagTarget.namespace}:${tagTarget.name}", 1, d.ehIsEx
                                    )
                                    snackbarHostState.showSnackbar(
                                        if (res.isSuccess) resources.getString(R.string.eh_tag_vote_up)
                                        else (res.exceptionOrNull()?.message ?: resources.getString(R.string.failed))
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.eh_tag_vote_up))
                        }
                        OutlinedButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                actionTagTarget = null
                                scope.launch {
                                    val res = EhApiClient.voteTag(
                                        context, d.key.galleryId, d.key.token, d.ehApiUid, d.ehApiKey,
                                        "${tagTarget.namespace}:${tagTarget.name}", -1, d.ehIsEx
                                    )
                                    snackbarHostState.showSnackbar(
                                        if (res.isSuccess) resources.getString(R.string.eh_tag_vote_down)
                                        else (res.exceptionOrNull()?.message ?: resources.getString(R.string.failed))
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.ThumbDown, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.eh_tag_vote_down))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { actionTagTarget = null }) { Text(stringResource(R.string.ok)) } }
        )
    }

    // E-Hentai 添加标签弹窗
    if (showAddEhTagDialog && detail != null) {
        val d = detail!!
        var tagInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddEhTagDialog = false },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(stringResource(R.string.eh_tag_add)) },
            text = {
                OutlinedTextField(
                    value = tagInput,
                    onValueChange = { tagInput = it },
                    placeholder = { Text("namespace:tag") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = tagInput.isNotBlank(),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val raw = tagInput.trim()
                        showAddEhTagDialog = false
                        scope.launch {
                            val res = EhApiClient.voteTag(context, d.key.galleryId, d.key.token, d.ehApiUid, d.ehApiKey, raw, 1, d.ehIsEx)
                            snackbarHostState.showSnackbar(
                                if (res.isSuccess) resources.getString(R.string.eh_tag_add)
                                else (res.exceptionOrNull()?.message ?: resources.getString(R.string.failed))
                            )
                            if (res.isSuccess) reloadNonce++
                        }
                    }
                ) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { showAddEhTagDialog = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }

    // E-Hentai Archiver 弹窗（余额 & H@H 推送）
    if (showArchiverDialog && detail != null) {
        val d = detail!!
        val info = ehArchiverInfo
        AlertDialog(
            onDismissRequest = { showArchiverDialog = false },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(stringResource(R.string.detail_archiver)) },
            text = {
                if (info == null) {
                    Text(stringResource(R.string.failed))
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (info.gpBalance.isNotBlank() || info.creditsBalance.isNotBlank()) {
                            Text("GP: ${info.gpBalance} · Credits: ${info.creditsBalance}", style = MaterialTheme.typography.labelMedium)
                        }
                        if (info.originalSize.isNotBlank()) {
                            Text("${stringResource(R.string.eh_image_original)}: ${info.originalSize} (${info.originalCost})", style = MaterialTheme.typography.bodySmall)
                        }
                        if (info.resampleSize.isNotBlank()) {
                            Text("${stringResource(R.string.eh_image_standard)}: ${info.resampleSize} (${info.resampleCost})", style = MaterialTheme.typography.bodySmall)
                        }
                        if (info.hathOptions.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                info.hathOptions.forEach { opt ->
                                    FilledTonalButton(onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        scope.launch {
                                            val res = EhApiClient.requestArchiverHath(
                                                context, d.key.galleryId, d.key.token, d.ehArchiverOr, opt.resKey, d.ehIsEx
                                            )
                                            snackbarHostState.showSnackbar(res.getOrElse { it.message ?: resources.getString(R.string.failed) })
                                        }
                                    }) {
                                        Text("${opt.label} ${opt.cost}".trim())
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showArchiverDialog = false }) { Text(stringResource(R.string.ok)) } }
        )
    }

    // E-Hentai 全部缩略图懒加载抽屉（支持 200+ 页按需翻页预览并直跳对应页）
    if (showAllThumbsSheet && detail != null) {
        val d = detail!!
        val allThumbs = remember(d.key.compositeId) { mutableStateListOf<UnifiedThumbItem>().apply { addAll(d.thumbnails) } }
        var loadedThumbPage by remember(d.key.compositeId) { mutableIntStateOf(0) }
        var loadingMoreThumbs by remember { mutableStateOf(false) }
        val firstPageSize = d.thumbnails.size.coerceAtLeast(20)
        val totalThumbPages = ((d.pageCount - 1) / firstPageSize) + 1
        val sheetGridState = rememberLazyGridState()

        LaunchedEffect(loadedThumbPage, allThumbs.size) {
            if (loadedThumbPage + 1 < totalThumbPages && !loadingMoreThumbs && allThumbs.size < d.pageCount) {
                loadingMoreThumbs = true
                val nextP = loadedThumbPage + 1
                val more = EhApiClient.fetchThumbnailPage(context, d.key.galleryId, d.key.token, nextP, d.ehIsEx)
                    .getOrNull().orEmpty()
                if (more.isNotEmpty()) {
                    val seen = allThumbs.mapTo(HashSet()) { it.pageIndex }
                    more.forEach { if (seen.add(it.pageIndex)) allThumbs.add(it) }
                    loadedThumbPage = nextP
                }
                loadingMoreThumbs = false
            }
        }

        ModalBottomSheet(onDismissRequest = { showAllThumbsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = MdSpacing.md)
            ) {
                Text(
                    text = "${stringResource(R.string.detail_all_previews)} (${allThumbs.size}/${d.pageCount})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = MdSpacing.sm)
                )
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 86.dp),
                    state = sheetGridState,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(460.dp)
                ) {
                    gridItems(allThumbs, key = { it.pageIndex }) { thumb ->
                        val model: Any = if (thumb.isSprite) {
                            EhSpriteThumbModel(thumb.thumbUrl, thumb.spriteOffsetX, thumb.spriteWidth, thumb.spriteHeight)
                        } else {
                            EhDirectImageModel(thumb.thumbUrl, d.ehIsEx)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.71f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .clickable {
                                    showAllThumbsSheet = false
                                    onOpenReader(d, "", thumb.pageIndex)
                                }
                        ) {
                            GlideAsyncImage(
                                model = model,
                                contentDescription = "P${thumb.pageIndex + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                shape = RoundedCornerShape(topStart = 6.dp),
                                color = Color.Black.copy(alpha = 0.65f),
                                modifier = Modifier.align(Alignment.BottomEnd)
                            ) {
                                Text(
                                    text = "${thumb.pageIndex + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    if (loadingMoreThumbs) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

