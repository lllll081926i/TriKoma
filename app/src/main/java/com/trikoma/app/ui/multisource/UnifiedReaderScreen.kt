package com.trikoma.app.ui.multisource

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.bumptech.glide.Glide
import com.bumptech.glide.Priority
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.load.resource.bitmap.Rotate
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.target.Target
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.trikoma.app.R
import com.trikoma.app.settings.Global
import com.trikoma.app.settings.ReaderDirectionStore
import com.trikoma.app.sources.core.GalleryKey
import com.trikoma.app.sources.core.EhDirectImageModel
import com.trikoma.app.sources.core.EhSpriteThumbModel
import com.trikoma.app.sources.core.UnifiedThumbItem
import com.trikoma.app.sources.core.MultiSourceDownloader
import com.trikoma.app.sources.core.OfflinePages
import com.trikoma.app.sources.core.MultiSourceStore
import com.trikoma.app.sources.core.SourceId
import com.trikoma.app.sources.core.UnifiedChapter
import com.trikoma.app.sources.core.UnifiedGalleryDetail
import com.trikoma.app.sources.core.UnifiedPageRequest
import com.trikoma.app.sources.core.JmStripImage
import com.trikoma.app.sources.core.stripImageModel
import com.bumptech.glide.load.resource.bitmap.DownsampleStrategy
import com.trikoma.app.sources.eh.EhApiClient
import com.trikoma.app.sources.eh.EhCookieStore
import com.trikoma.app.sources.jm.JmApiClient
import com.trikoma.app.ui.components.GlideAsyncImage
import com.trikoma.app.ui.components.LocalImagePolicy
import com.trikoma.app.ui.components.rememberStoragePermissionRequester
import com.trikoma.app.ui.reader.readerImageName
import com.trikoma.app.ui.reader.imageMime
import com.trikoma.app.ui.reader.exportReaderImage
import com.trikoma.app.ui.components.PageJumpDialog
import com.trikoma.app.ui.components.separatingFold
import com.trikoma.app.ui.reader.ReaderFoldLayout
import com.trikoma.app.ui.reader.ReaderBottomDock
import com.trikoma.app.ui.reader.ReaderCornerPageBadge
import com.trikoma.app.ui.reader.ReaderDirectionMode
import com.trikoma.app.ui.reader.ReaderDragPreviewBubble
import com.trikoma.app.ui.reader.ReaderSettingsSheet
import com.trikoma.app.ui.reader.ReaderStatusBanner
import com.trikoma.app.ui.reader.ReaderStripScrollSpeed
import com.trikoma.app.ui.reader.ReaderTopCapsule
import com.trikoma.app.ui.reader.applyWebtoonZoomLayer
import com.trikoma.app.ui.reader.rememberStripScrollDampingConnection
import com.trikoma.app.ui.reader.rememberWebtoonZoomState
import com.trikoma.app.ui.reader.webtoonZoomGestures
import com.trikoma.app.ui.theme.ExpressiveLoadingIndicator
import com.trikoma.app.ui.theme.LocalLiquidGlassBackdrop
import com.trikoma.app.ui.theme.MdSpacing
import com.trikoma.app.ui.theme.conditionalLayerBackdrop
import com.trikoma.app.ui.theme.NClientMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.saket.telephoto.zoomable.ZoomSpec
import me.saket.telephoto.zoomable.glide.ZoomableGlideImage
import me.saket.telephoto.zoomable.rememberZoomableImageState
import me.saket.telephoto.zoomable.rememberZoomableState
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

private val UnifiedReaderIoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
private const val UNIFIED_SCROLL_TYPE_KEY = "zoomScrollType"
private val EH_IMG_KEY_REGEX = Regex("""/s/([0-9a-f]+)/""")

/**
 * TriKoma 统一阅读器：与原版 ZoomReaderScreen 完全共用顶底悬浮胶囊、进度条、拖动气泡与动效。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UnifiedReaderScreen(
    sourceId: SourceId,
    galleryId: String,
    token: String,
    initialChapterId: String,
    initialPageZeroBased: Int,
    initialDetail: UnifiedGalleryDetail? = null,
    localFolderPath: String? = null,
    ehForceEx: Boolean? = null,
    readerPageDeltaFlow: kotlinx.coroutines.flow.SharedFlow<Pair<Int, Long>>? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val appContext = remember(context) { context.applicationContext }
    val view = LocalView.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val prefs = remember(appContext) { appContext.getSharedPreferences("Settings", Context.MODE_PRIVATE) }
    val rtlKey = stringResource(R.string.preference_key_use_rtl)
    val appThemeIsLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    var detail by remember(sourceId, galleryId) { mutableStateOf(initialDetail) }
    var activeChapterId by rememberSaveable(sourceId.dbKey, galleryId, initialChapterId) { mutableStateOf(initialChapterId) }
    var chapters by remember(sourceId, galleryId) { mutableStateOf(initialDetail?.chapters.orEmpty()) }
    var pages by remember(sourceId, galleryId, activeChapterId) { mutableStateOf<List<UnifiedPageRequest>>(emptyList()) }
    var isLoading by remember(sourceId, galleryId, activeChapterId) { mutableStateOf(true) }
    var errorMsg by remember(sourceId, galleryId, activeChapterId) { mutableStateOf<String?>(null) }
    var retryLoadNonce by remember(sourceId, galleryId, activeChapterId) { mutableIntStateOf(0) }

    // 按站点独立记忆阅读方向（JM 默认竖向条漫，EH 默认日漫右翻），跨站零干扰
    var readMode by rememberSaveable(sourceId) {
        mutableStateOf(ReaderDirectionStore.get(appContext, sourceId))
    }
    var preferEhOriginal by remember(sourceId) {
        mutableStateOf(if (sourceId == SourceId.EHENTAI) EhCookieStore.session.value.preferOriginalImage else false)
    }
    var barsVisible by rememberSaveable { mutableStateOf(false) }
    var sliderDragPage by remember { mutableStateOf<Int?>(null) }
    var statusBannerText by remember { mutableStateOf<String?>(null) }
    var showChapterSheet by remember { mutableStateOf(false) }
    var showJumpPageDialog by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var scrollSpeed by remember { mutableStateOf(ReaderStripScrollSpeed.load(appContext)) }
    var colorFilterMode by remember { mutableStateOf(com.trikoma.app.ui.reader.ReaderColorFilterMode.load(appContext)) }
    var preloadCount by remember { mutableIntStateOf(Global.getOffscreenLimit().coerceIn(1, 7)) }
    var readerPrefVersion by remember { mutableIntStateOf(0) }
    val pageAngles = remember(activeChapterId) { mutableStateMapOf<Int, Int>() }
    var currentPage by rememberSaveable(sourceId.dbKey, galleryId) { mutableIntStateOf(initialPageZeroBased.coerceAtLeast(0)) }

    val pageReloadNonces = remember(activeChapterId) { mutableStateMapOf<Int, Int>() }
    val pageCustomNl = remember(activeChapterId) { mutableStateMapOf<Int, String>() }
    val pageRatios = remember(activeChapterId) { mutableStateMapOf<Int, Float>() }
    val prefetchedJmChapters = remember(galleryId) { ConcurrentHashMap<String, List<UnifiedPageRequest>>() }

    // 条漫模式全局双指缩放状态（与 ZoomReaderScreen 同一套物理手势）
    val webtoonZoom = rememberWebtoonZoomState()

    val screenWidthPx = LocalWindowInfo.current.containerSize.width.coerceIn(720, 1440)
    val maxStripHeightPx = remember(screenWidthPx) {
        (screenWidthPx * 2.5f).toInt().coerceAtMost(3200)
    }
    val isVerticalStrip = readMode == ReaderDirectionMode.VERTICAL
    val imagePolicy = LocalImagePolicy.current
    val activePreloadTargets = remember(galleryId, activeChapterId, isVerticalStrip, screenWidthPx, imagePolicy) { ConcurrentHashMap<Int, Target<*>>() }
    val diskPreloadedPages = remember(galleryId, activeChapterId, isVerticalStrip, screenWidthPx, imagePolicy) { ConcurrentHashMap.newKeySet<Int>() }
    val edgeTapEnabled = remember(readerPrefVersion) { Global.isButtonChangePage() }
    val stripDampingConnection = rememberStripScrollDampingConnection(scrollSpeed)

    LaunchedEffect(statusBannerText) {
        if (statusBannerText != null) {
            delay(1500)
            statusBannerText = null
        }
    }

    // 返回键先收起悬浮控制栏，再退出阅读器
    val fold = separatingFold()
    BackHandler(enabled = barsVisible && fold == null) {
        barsVisible = false
    }

    // 屏幕常亮控制（实时响应阅读设置面板开关）
    DisposableEffect(view, readerPrefVersion) {
        val window = (view.context as? Activity)?.window
        val keepOn = Global.isLockScreen()
        if (window != null) {
            if (keepOn) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (window != null && keepOn) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    // 分离系统栏显隐与退出恢复（与 ZoomReaderScreen 保持完全一致，杜绝状态栏闪跳）
    LaunchedEffect(barsVisible, view) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        val ctrl = WindowCompat.getInsetsController(window, view)
        ctrl.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        ctrl.isAppearanceLightStatusBars = false
        ctrl.isAppearanceLightNavigationBars = false
        if (barsVisible) ctrl.show(WindowInsetsCompat.Type.systemBars())
        else ctrl.hide(WindowInsetsCompat.Type.systemBars())
    }
    DisposableEffect(view, appThemeIsLight) {
        onDispose {
            val w = (view.context as? Activity)?.window ?: return@onDispose
            val ctrl = WindowCompat.getInsetsController(w, view)
            ctrl.isAppearanceLightStatusBars = appThemeIsLight
            ctrl.isAppearanceLightNavigationBars = appThemeIsLight
            ctrl.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // 加载页面列表（优先离线目录；E-Hentai 先用首屏缩略图秒开，后台增量补齐后续页）
    LaunchedEffect(sourceId, galleryId, token, activeChapterId, preferEhOriginal, retryLoadNonce, imagePolicy == Global.DataUsageType.NONE) {
        isLoading = true
        errorMsg = null
        webtoonZoom.reset()

        val lookupChapterId = if (sourceId == SourceId.EHENTAI) "" else activeChapterId
        val key = GalleryKey(sourceId, galleryId, token, lookupChapterId)
        val explicit = localFolderPath?.takeIf { it.isNotBlank() && initialChapterId == activeChapterId }
        val offline = withContext(Dispatchers.IO) { OfflinePages.load(appContext, key, explicit) }
        val offlineOnly = explicit != null || imagePolicy == Global.DataUsageType.NONE
        if (offlineOnly || offline.complete && (sourceId != SourceId.EHENTAI ||
                (detail?.pageCount ?: 0) <= offline.expected)) {
            pages = offline.merge()
            if (pages.isEmpty()) errorMsg = resources.getString(
                if (imagePolicy == Global.DataUsageType.NONE) R.string.enable_network_to_continue else R.string.no_entry_found
            )
            isLoading = false
            return@LaunchedEffect
        }

        try {
            when (sourceId) {
                SourceId.JMCOMIC -> {
                    if (detail == null) {
                        detail = JmApiClient.fetchAlbumDetail(context, galleryId).getOrNull()
                        chapters = detail?.chapters.orEmpty()
                    }
                    val targetChapter = activeChapterId.ifBlank {
                        chapters.firstOrNull()?.chapterId ?: galleryId
                    }
                    if (targetChapter != activeChapterId) {
                        activeChapterId = targetChapter
                        return@LaunchedEffect
                    }
                    val prefetched = prefetchedJmChapters.remove(targetChapter)
                    pages = offline.merge(prefetched ?: JmApiClient.fetchChapterPages(context, targetChapter).getOrThrow())
                    isLoading = false
                }
                SourceId.EHENTAI -> {
                    val d = detail ?: EhApiClient.fetchGalleryDetail(context, galleryId, token, forceEx = ehForceEx)
                        .getOrThrow().also { detail = it }
                    if (chapters.isEmpty() && d.chapters.isNotEmpty()) chapters = d.chapters
                    EhApiClient.cacheThumbnailsFromDetail(d)

                    val thumbMap = HashMap<Int, com.trikoma.app.sources.core.UnifiedThumbItem>(d.thumbnails.size)
                    d.thumbnails.forEach { thumbMap[it.pageIndex] = it }
                    if (thumbMap.isEmpty() && d.pageCount > 0) {
                        val firstBatch = EhApiClient.fetchThumbnailPage(context, d.key.galleryId, d.key.token, 0, d.ehIsEx)
                            .getOrNull().orEmpty()
                        firstBatch.forEach { thumbMap[it.pageIndex] = it }
                    }
                    // 立即按画廊真实总页数完整构建页面槽位（进入即显示真实总页数，可直接拖进度条/跳任意页/续看任意页，
                    // 超过首屏的页码由 EhApiClient.ensurePageLink 自动按需单飞补拉对应分页，不再受 20 页分段截断）
                    val totalCount = d.pageCount.coerceAtLeast(thumbMap.keys.maxOrNull()?.plus(1) ?: 0)
                    pages = offline.merge(List(totalCount) { idx ->
                        val t = thumbMap[idx]
                        val cachedLink = if (t == null) EhApiClient.getCachedPageLink(d.key.galleryId, d.ehIsEx, idx + 1) else null
                        val href = t?.pageHref ?: cachedLink?.first.orEmpty()
                        val imgKey = if (t != null) {
                            EH_IMG_KEY_REGEX.find(t.pageHref)?.groupValues?.get(1).orEmpty()
                        } else {
                            cachedLink?.second.orEmpty()
                        }
                        UnifiedPageRequest.EhLazy(
                            pageIndex = idx,
                            gid = d.key.galleryId,
                            token = d.key.token,
                            isEx = d.ehIsEx,
                            pageHref = href,
                            imgKey = imgKey,
                            preferOriginal = preferEhOriginal
                        )
                    })
                    isLoading = false
                }
                SourceId.NHENTAI -> {
                    errorMsg = "Unsupported"
                    isLoading = false
                }
            }
        } catch (e: Exception) {
            ensureActive()
            if (offline.available) pages = offline.merge()
            else errorMsg = e.message?.takeIf { it.isNotBlank() } ?: resources.getString(R.string.unable_to_connect_to_the_site)
            isLoading = false
        }
    }

    // 800ms 防抖持久化阅读进度 + 退出阅读器时立即落库最终页码（切章时由 openChapter 显式先存旧章再归零，避免互相写坏）
    LaunchedEffect(currentPage, activeChapterId, pages.size) {
        if (pages.isNotEmpty()) {
            delay(800)
            val saveChapterId = if (sourceId == SourceId.EHENTAI) "" else activeChapterId
            val key = GalleryKey(sourceId, galleryId, token, saveChapterId)
            val pageToSave = currentPage
            withContext(Dispatchers.IO) {
                MultiSourceStore.saveResumePage(key, pageToSave)
            }
        }
    }
    val latestChapterId by rememberUpdatedState(activeChapterId)
    val latestPage by rememberUpdatedState(currentPage)
    val latestHasPages by rememberUpdatedState(pages.isNotEmpty())
    DisposableEffect(sourceId, galleryId) {
        onDispose {
            if (latestHasPages) {
                val saveChapterId = if (sourceId == SourceId.EHENTAI) "" else latestChapterId
                val key = GalleryKey(sourceId, galleryId, token, saveChapterId)
                val pageToSave = latestPage
                UnifiedReaderIoScope.launch {
                    MultiSourceStore.saveResumePage(key, pageToSave)
                }
            }
        }
    }

    val isRtl = readMode == ReaderDirectionMode.RTL

    val pagerState = rememberPagerState(
        initialPage = currentPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0)),
        pageCount = { pages.size }
    )
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = currentPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
    )

    // 切换章节或切换横/竖模式时同步定位当前页
    LaunchedEffect(activeChapterId, readMode, pages.isNotEmpty()) {
        if (pages.isNotEmpty()) {
            val clamped = currentPage.coerceIn(0, pages.lastIndex)
            if (isVerticalStrip) listState.scrollToItem(clamped) else pagerState.scrollToPage(clamped)
        }
    }

    // EH 后台静默预热当前页及下一页所属的缩略图分页（不改动 pages 列表、零 UI 重组，翻跨 20/40 页边界零等待）
    LaunchedEffect(sourceId, currentPage, pages.size, detail?.key?.compositeId, imagePolicy) {
        if (imagePolicy != Global.DataUsageType.FULL || pages.getOrNull(currentPage) !is UnifiedPageRequest.EhLazy) return@LaunchedEffect
        if (sourceId != SourceId.EHENTAI || pages.isEmpty()) return@LaunchedEffect
        val d = detail ?: return@LaunchedEffect
        val perPage = EhApiClient.getEstimatedThumbsPerPage(d.key.galleryId, d.ehIsEx).coerceAtLeast(1)
        val totalThumbPages = ((pages.size - 1) / perPage) + 1
        val curThumbPage = (currentPage / perPage).coerceIn(0, (totalThumbPages - 1).coerceAtLeast(0))
        withContext(Dispatchers.IO) {
            EhApiClient.fetchThumbnailPage(appContext, d.key.galleryId, d.key.token, curThumbPage, d.ehIsEx)
            val posInPage = currentPage % perPage
            if (curThumbPage + 1 < totalThumbPages && posInPage >= (perPage - 8).coerceAtLeast(0)) {
                EhApiClient.fetchThumbnailPage(appContext, d.key.galleryId, d.key.token, curThumbPage + 1, d.ehIsEx)
            }
        }
    }

    // 滚动停止后预加载，优先解码下一页。
    LaunchedEffect(currentPage, pages, preloadCount, activeChapterId, isVerticalStrip, screenWidthPx, maxStripHeightPx, imagePolicy) {
        if (pages.isEmpty() || imagePolicy != Global.DataUsageType.FULL) return@LaunchedEffect
        delay(160)
        // EH showKey 预载门控：首图拿到 showKey 之前暂缓后台批量预加载，杜绝并发撞锁雪崩
        if (sourceId == SourceId.EHENTAI && !EhApiClient.hasShowKey(galleryId)) {
            var waited = 0
            while (!EhApiClient.hasShowKey(galleryId) && waited < 10) {
                delay(250)
                waited++
            }
            if (!EhApiClient.hasShowKey(galleryId)) return@LaunchedEffect
        }
        val lookahead = preloadCount.coerceIn(1, 7)
        val current = currentPage
        withContext(Dispatchers.IO) {
            val rm = try { Glide.with(appContext) } catch (_: Throwable) { null } ?: return@withContext
            val windowMin = (current - 1).coerceAtLeast(0)
            val windowMax = (current + lookahead).coerceAtMost(pages.lastIndex)
            val staleKeys = activePreloadTargets.keys.filter { it < windowMin || it > windowMax }
            for (k in staleKeys) {
                diskPreloadedPages.remove(k)
                activePreloadTargets.remove(k)?.let { t ->
                    try { rm.clear(t) } catch (_: Throwable) {}
                }
            }
            for (ahead in 1..lookahead) {
                ensureActive()
                if (Global.getDownloadPolicy() != Global.DataUsageType.FULL) break
                val targetIdx = current + ahead
                val target = pages.getOrNull(targetIdx) ?: continue
                if (target is UnifiedPageRequest.LocalFile || target is UnifiedPageRequest.Missing) continue
                val decodeNext = isVerticalStrip && ahead == 1
                val previous = activePreloadTargets[targetIdx]
                if (previous != null) {
                    if (!decodeNext || previous.request?.isRunning == true) continue
                    if (!diskPreloadedPages.remove(targetIdx)) continue
                }
                if (!decodeNext) diskPreloadedPages.add(targetIdx)
                try {
                    val reqModel = resolveGlideModel(target, pageCustomNl[targetIdx].orEmpty(), pageReloadNonces[targetIdx] ?: 0)
                    // 所有后台预加载均采用 Priority.LOW，绝不与当前可见页（Priority.IMMEDIATE）争抢网络与解扰 CPU
                    val t = if (decodeNext) {
                        val stripModel = stripImageModel(reqModel)
                        rm.asDrawable()
                            .load(stripModel)
                            .downsample(DownsampleStrategy.CENTER_INSIDE)
                            .override(screenWidthPx, maxStripHeightPx)
                            .diskCacheStrategy(if (stripModel is JmStripImage) DiskCacheStrategy.NONE else DiskCacheStrategy.AUTOMATIC)
                            .priority(Priority.LOW)
                            .preload()
                    } else {
                        rm.downloadOnly()
                            .load(reqModel)
                            .diskCacheStrategy(DiskCacheStrategy.DATA)
                            .priority(Priority.LOW)
                            .preload()
                    }
                    activePreloadTargets[targetIdx] = t
                } catch (_: Throwable) {
                    diskPreloadedPages.remove(targetIdx)
                }
            }
        }
    }

    DisposableEffect(activePreloadTargets) {
        onDispose {
            try {
                val rm = Glide.with(appContext)
                for (t in activePreloadTargets.values) {
                    try { rm.clear(t) } catch (_: Throwable) {}
                }
                activePreloadTargets.clear()
            } catch (_: Throwable) {
            }
        }
    }

    // 横向 & 竖向统一页码追踪 + 开始滑动时自动收起 HUD
    LaunchedEffect(pagerState, isVerticalStrip, pages.size) {
        if (!isVerticalStrip && pages.isNotEmpty()) {
            snapshotFlow { pagerState.currentPage }.distinctUntilChanged().collect { p ->
                currentPage = p
            }
        }
    }
    LaunchedEffect(pagerState, isVerticalStrip) {
        if (!isVerticalStrip) {
            snapshotFlow { pagerState.isScrollInProgress }.collect { scrolling ->
                if (scrolling && barsVisible && sliderDragPage == null) barsVisible = false
            }
        }
    }
    LaunchedEffect(listState, isVerticalStrip, pages.size) {
        if (isVerticalStrip && pages.isNotEmpty()) {
            snapshotFlow {
                val info = listState.layoutInfo
                val items = info.visibleItemsInfo
                if (items.isEmpty()) {
                    listState.firstVisibleItemIndex
                } else {
                    val mid = (info.viewportStartOffset + info.viewportEndOffset) / 2
                    items.minByOrNull { abs((it.offset + it.size / 2) - mid) }?.index
                        ?: listState.firstVisibleItemIndex
                }
            }.distinctUntilChanged().collect { p ->
                currentPage = p.coerceIn(0, pages.lastIndex)
            }
        }
    }
    LaunchedEffect(listState, isVerticalStrip) {
        if (isVerticalStrip) {
            snapshotFlow { listState.isScrollInProgress }.collect { scrolling ->
                if (scrolling && barsVisible && sliderDragPage == null) barsVisible = false
            }
        }
    }

    fun jumpToPage(targetZeroBased: Int, animated: Boolean = false) {
        if (pages.isEmpty()) return
        val target = targetZeroBased.coerceIn(0, pages.lastIndex)
        currentPage = target
        scope.launch {
            if (isVerticalStrip) {
                if (animated) listState.animateScrollToItem(target) else listState.scrollToItem(target)
            } else {
                if (animated) pagerState.animateScrollToPage(target) else pagerState.scrollToPage(target)
            }
        }
    }

    fun stepPage(delta: Int) {
        if (pages.isEmpty()) return
        if (isVerticalStrip) {
            val deltaPx = listState.layoutInfo.viewportSize.height * scrollSpeed.stepRatio
            if (deltaPx <= 0f) return
            scope.launch {
                listState.animateScrollBy(
                    value = if (delta > 0) deltaPx else -deltaPx,
                    animationSpec = NClientMotion.snappySpring()
                )
            }
            return
        }
        val target = (currentPage + delta).coerceIn(0, pages.lastIndex)
        if (target != currentPage) jumpToPage(target, animated = true)
    }

    fun stepVisual(visualRight: Boolean) {
        val logicalNext = if (isRtl && !isVerticalStrip) !visualRight else visualRight
        stepPage(if (logicalNext) 1 else -1)
    }

    fun applyReadMode(next: ReaderDirectionMode) {
        readMode = next
        ReaderDirectionStore.set(appContext, sourceId, next)
        val modeRes = when (next) {
            ReaderDirectionMode.LTR -> R.string.reader_mode_ltr
            ReaderDirectionMode.RTL -> R.string.reader_mode_rtl
            ReaderDirectionMode.VERTICAL -> R.string.reader_mode_vertical
        }
        statusBannerText = "${resources.getString(R.string.change_scroll_type)}: ${resources.getString(modeRes)}"
    }

    fun cycleReadMode() {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val next = when (readMode) {
            ReaderDirectionMode.LTR -> ReaderDirectionMode.RTL
            ReaderDirectionMode.RTL -> ReaderDirectionMode.VERTICAL
            ReaderDirectionMode.VERTICAL -> ReaderDirectionMode.LTR
        }
        applyReadMode(next)
    }

    // 音量键翻页：直接消费 SharedFlow，避免外层 NavEntry 维护 state 引起整页重组
    val stepFromKey by rememberUpdatedState(::stepPage)
    LaunchedEffect(readerPageDeltaFlow) {
        readerPageDeltaFlow?.collect { (delta, _) ->
            if (delta != 0) stepFromKey(delta)
        }
    }

    val isPageJumpChapters = remember(chapters) { chapters.any { it.isPageJumpChapter } }
    val currentChapterIdx = remember(chapters, activeChapterId, currentPage, isPageJumpChapters) {
        if (isPageJumpChapters) {
            chapters.indexOfLast { it.startPageZeroBased <= currentPage }.coerceAtLeast(0)
        } else {
            chapters.indexOfFirst { it.chapterId == activeChapterId }
        }
    }
    val prevChapter: UnifiedChapter? = if (currentChapterIdx > 0) chapters[currentChapterIdx - 1] else null
    val nextChapter: UnifiedChapter? = if (currentChapterIdx in 0 until chapters.lastIndex) chapters[currentChapterIdx + 1] else null

    fun openChapter(ch: UnifiedChapter) {
        if (ch.isPageJumpChapter) {
            val idx = ch.startPageZeroBased.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
            currentPage = idx
            scope.launch {
                if (isVerticalStrip) listState.scrollToItem(idx) else pagerState.scrollToPage(idx)
            }
        } else {
            if (ch.chapterId == activeChapterId) return
            // 先保存旧章节的真实页码，再切换章节并重置新章节起始页为 0
            if (pages.isNotEmpty()) {
                val oldChapterId = if (sourceId == SourceId.EHENTAI) "" else activeChapterId
                val oldKey = GalleryKey(sourceId, galleryId, token, oldChapterId)
                val oldPage = currentPage
                UnifiedReaderIoScope.launch {
                    MultiSourceStore.saveResumePage(oldKey, oldPage)
                }
            }
            currentPage = 0
            activeChapterId = ch.chapterId
        }
    }

    // JM 多章节条漫：接近章尾静默预取下一章，滑到底部自动续接下一章并弹出轻提示
    LaunchedEffect(sourceId, isVerticalStrip, activeChapterId, currentPage, pages.size, nextChapter?.chapterId, imagePolicy) {
        if (imagePolicy != Global.DataUsageType.FULL) return@LaunchedEffect
        if (sourceId != SourceId.JMCOMIC || !isVerticalStrip || isLoading || pages.isEmpty()) return@LaunchedEffect
        val next = nextChapter?.takeUnless { it.isPageJumpChapter } ?: return@LaunchedEffect
        if (currentPage < (pages.size - 3).coerceAtLeast(0)) return@LaunchedEffect
        if (prefetchedJmChapters.containsKey(next.chapterId)) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            val nextKey = GalleryKey(sourceId, galleryId, token, next.chapterId)
            val offline = OfflinePages.load(appContext, nextKey)
            val nextPages = if (offline.complete) offline.merge()
                else JmApiClient.fetchChapterPages(appContext, next.chapterId).getOrNull()?.let { offline.merge(it) }
            if (!nextPages.isNullOrEmpty() && nextPages.first() !is UnifiedPageRequest.Missing) {
                prefetchedJmChapters[next.chapterId] = nextPages
                val firstPage = nextPages.first()
                ensureActive()
                if (firstPage !is UnifiedPageRequest.LocalFile && Global.getDownloadPolicy() == Global.DataUsageType.FULL) {
                    runCatching {
                        activePreloadTargets[pages.size] = Glide.with(appContext).downloadOnly()
                            .load(resolveGlideModel(firstPage, "", 0))
                            .priority(Priority.LOW)
                            .preload()
                    }
                }
            }
        }
    }

    LaunchedEffect(sourceId, isVerticalStrip, activeChapterId, pages.size, nextChapter?.chapterId, imagePolicy) {
        if (imagePolicy != Global.DataUsageType.FULL) return@LaunchedEffect
        if (sourceId != SourceId.JMCOMIC || !isVerticalStrip || pages.isEmpty()) return@LaunchedEffect
        val next = nextChapter?.takeUnless { it.isPageJumpChapter } ?: return@LaunchedEffect
        var triggered = false
        snapshotFlow {
            val layout = listState.layoutInfo
            val footerVisible = layout.visibleItemsInfo.any { it.key == "next_chapter_footer" }
            footerVisible && !listState.canScrollForward && !listState.isScrollInProgress
        }.collect { atBottom ->
            if (atBottom && !triggered && !isLoading) {
                delay(280)
                val stillAtBottom = !listState.canScrollForward &&
                    listState.layoutInfo.visibleItemsInfo.any { it.key == "next_chapter_footer" }
                if (stillAtBottom && !triggered) {
                    triggered = true
                    statusBannerText = resources.getString(R.string.reader_next_chapter_fmt, next.title)
                    openChapter(next)
                }
            }
        }
    }

    // 零 Bitmap 堆分配获取原始缓存文件（与 ZoomReaderScreen 统一：彻底消除大图 OOM 与二次 JPEG 压缩劣化）
    suspend fun withCurrentImageFile(
        req: UnifiedPageRequest,
        block: suspend (File, String) -> Boolean
    ): Boolean {
        if (req is UnifiedPageRequest.Missing) return false
        if (req is UnifiedPageRequest.LocalFile) {
            val f = File(req.filePath)
            if (f.exists()) {
                val ext = f.extension.takeIf { it.isNotBlank() } ?: "jpg"
                return withContext(Dispatchers.IO) { runCatching { block(f, ext) }.getOrDefault(false) }
            }
            return false
        }
        if (Global.getDownloadPolicy() != Global.DataUsageType.FULL) return false
        val model = resolveGlideModel(req, pageCustomNl[req.pageIndex].orEmpty(), pageReloadNonces[req.pageIndex] ?: 0)
        return withContext(Dispatchers.IO) {
            val rm = try { Glide.with(appContext) } catch (_: Throwable) { null } ?: return@withContext false
            val future = rm.downloadOnly().load(model).submit()
            try {
                val cachedFile = future.get()
                if (cachedFile != null && cachedFile.exists()) {
                    val ext = detectImageExt(cachedFile)
                    block(cachedFile, ext)
                } else false
            } catch (_: Exception) {
                false
            } finally {
                try { rm.clear(future) } catch (_: Throwable) {}
            }
        }
    }

    fun exportPage() {
        val request = pages.getOrNull(currentPage) ?: return
        val pageNo = request.pageIndex + 1
        val chapter = activeChapterId
        scope.launch {
            val ok = withCurrentImageFile(request) { src, ext ->
                exportReaderImage(appContext, src, readerImageName(sourceId, galleryId, chapter, pageNo, ext))
            }
            statusBannerText = resources.getString(if (ok) R.string.save_page else R.string.failed)
        }
    }

    val requestLegacyExport = rememberStoragePermissionRequester(::exportPage)
    fun saveCurrentPageToGallery() {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) exportPage() else requestLegacyExport()
    }

    fun shareCurrentPage() {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val request = pages.getOrNull(currentPage) ?: return
        val pageNo = request.pageIndex + 1
        val chapter = activeChapterId
        scope.launch {
            var shareUri: android.net.Uri? = null
            var mime = "image/jpeg"
            withCurrentImageFile(request) { src, ext ->
                val dir = File(appContext.cacheDir, "share").apply { mkdirs() }
                val prefix = readerImageName(sourceId, galleryId, chapter, pageNo, ext).substringBeforeLast('.')
                val dest = File.createTempFile("${prefix}_", ".$ext", dir)
                src.inputStream().use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                }
                mime = imageMime(ext)
                shareUri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.provider", dest)
                true
            }
            val uri = shareUri
            if (uri != null) {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = mime
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, resources.getString(R.string.share)))
            } else {
                statusBannerText = resources.getString(R.string.send_image_error)
            }
        }
    }

    val readerBackdrop = rememberLayerBackdrop()
    val readerGlassActive = barsVisible || sliderDragPage != null || statusBannerText != null
    val canExport = when (pages.getOrNull(currentPage)) {
        null, is UnifiedPageRequest.Missing -> false
        is UnifiedPageRequest.LocalFile -> true
        else -> imagePolicy == Global.DataUsageType.FULL
    }

    val readerCanvasContent: @Composable (Modifier) -> Unit = { canvasModifier ->
        Box(modifier = canvasModifier) {
            when {
                isLoading -> {
                    Box(Modifier.fillMaxSize()) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .statusBarsPadding()
                                .padding(MdSpacing.sm)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.prev),
                                tint = Color.White
                            )
                        }
                        ExpressiveLoadingIndicator(
                            size = 46.dp,
                            color = Color.White,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
                errorMsg != null || pages.isEmpty() -> {
                    Box(Modifier.fillMaxSize()) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .statusBarsPadding()
                                .padding(MdSpacing.sm)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.prev),
                                tint = Color.White
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(MdSpacing.sm),
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(MdSpacing.lg)
                        ) {
                            Icon(Icons.Rounded.BrokenImage, contentDescription = null, tint = Color.White.copy(alpha = 0.78f), modifier = Modifier.size(44.dp))
                            Text(
                                text = errorMsg ?: stringResource(R.string.no_entry_found),
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm)) {
                                FilledTonalButton(onClick = { retryLoadNonce++ }) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.retry))
                                }
                                Button(onClick = onBack) {
                                    Text(stringResource(R.string.prev))
                                }
                            }
                        }
                    }
                }
                isVerticalStrip -> {
                    // 竖向条漫：与 ZoomReaderScreen 共用统一手势引擎与按需离屏层（1x 浏览零额外 graphicsLayer）
                    Box(
                        contentAlignment = Alignment.TopCenter,
                        modifier = Modifier
                            .fillMaxSize()
                            .conditionalLayerBackdrop(readerBackdrop, readerGlassActive && fold == null)
                            .webtoonZoomGestures(
                                zoomState = webtoonZoom,
                                edgeTapEnabled = edgeTapEnabled,
                                onTapTop = { stepPage(-1) },
                                onTapBottom = { stepPage(1) },
                                onTapCenter = { barsVisible = !barsVisible }
                            )
                    ) {
                        LazyColumn(
                            state = listState,
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .widthIn(max = 840.dp)
                                .fillMaxSize()
                                .nestedScroll(stripDampingConnection)
                                .applyWebtoonZoomLayer(webtoonZoom)
                        ) {
                            itemsIndexed(pages, key = { idx, _ -> "${activeChapterId}_$idx" }) { idx, req ->
                                UnifiedReaderPageItem(
                                    pageRequest = req,
                                    customNl = pageCustomNl[idx].orEmpty(),
                                    reloadNonce = pageReloadNonces[idx] ?: 0,
                                    isVerticalMode = true,
                                    rotationDegrees = pageAngles[idx] ?: 0,
                                    verticalAspectRatio = pageRatios[idx] ?: 0.68f,
                                    verticalMaxSizePx = screenWidthPx,
                                    verticalMaxHeightPx = maxStripHeightPx,
                                    onRatioLoaded = { r -> pageRatios[idx] = r },
                                    onTapZone = { barsVisible = !barsVisible },
                                    onRetry = { useNl ->
                                        if (useNl && req is UnifiedPageRequest.EhLazy) {
                                            val nl = EhApiClient.getLastResolvedNl(req.gid, req.pageIndex + 1)
                                            EhApiClient.invalidateResolvedPage(req.gid, req.pageIndex + 1)
                                            if (nl.isNotBlank()) pageCustomNl[idx] = nl
                                        }
                                        pageReloadNonces[idx] = (pageReloadNonces[idx] ?: 0) + 1
                                    }
                                )
                            }
                            if (nextChapter != null && !nextChapter.isPageJumpChapter) {
                                item(key = "next_chapter_footer") {
                                    var nextOffline by remember(nextChapter.chapterId) { mutableStateOf(false) }
                                    LaunchedEffect(nextChapter.chapterId) {
                                        nextOffline = withContext(Dispatchers.IO) {
                                            val nextKey = GalleryKey(sourceId, galleryId, token, nextChapter.chapterId)
                                            val rec = MultiSourceStore.findDownload(nextKey)
                                            rec != null && MultiSourceDownloader.listDownloadedPages(rec.dirPath).isNotEmpty()
                                        }
                                    }
                                    val curChapterTitle = chapters.getOrNull(currentChapterIdx)?.title.orEmpty()
                                    com.trikoma.app.ui.reader.ChapterTransitionCard(
                                        currentChapterTitle = curChapterTitle,
                                        nextChapterTitle = nextChapter.title,
                                        nextChapterOffline = nextOffline,
                                        onOpenNextChapter = { openChapter(nextChapter) }
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {
                    HorizontalPager(
                        state = pagerState,
                        reverseLayout = isRtl,
                        beyondViewportPageCount = 1,
                        modifier = Modifier
                            .fillMaxSize()
                            .conditionalLayerBackdrop(readerBackdrop, readerGlassActive && fold == null)
                    ) { idx ->
                        val req = pages[idx]
                        UnifiedReaderPageItem(
                            pageRequest = req,
                            customNl = pageCustomNl[idx].orEmpty(),
                            reloadNonce = pageReloadNonces[idx] ?: 0,
                            isVerticalMode = false,
                            rotationDegrees = pageAngles[idx] ?: 0,
                            onTapZone = { zone ->
                                if (!edgeTapEnabled || zone == 0) {
                                    barsVisible = !barsVisible
                                } else {
                                    // zone: -1 = left 25%, +1 = right 25%
                                    val dir = if (isRtl) -zone else zone
                                    stepPage(dir)
                                }
                            },
                            onRetry = { useNl ->
                                if (useNl && req is UnifiedPageRequest.EhLazy) {
                                    val nl = EhApiClient.getLastResolvedNl(req.gid, req.pageIndex + 1)
                                    EhApiClient.invalidateResolvedPage(req.gid, req.pageIndex + 1)
                                    if (nl.isNotBlank()) pageCustomNl[idx] = nl
                                }
                                pageReloadNonces[idx] = (pageReloadNonces[idx] ?: 0) + 1
                            }
                        )
                    }
                }
            }
            com.trikoma.app.ui.reader.ReaderColorFilterOverlay(mode = colorFilterMode)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (fold != null) {
            ReaderFoldLayout(fold, isRtl, statusBannerText, sliderDragPage, pages.size, canvas = {
                readerCanvasContent(Modifier.fillMaxSize())
            }) {
                if (pages.isNotEmpty() && !isLoading && errorMsg == null) {
                    ReaderTopCapsule(
                        title = detail?.title ?: "${sourceId.shortBadge}#$galleryId",
                        subtitle = chapters.getOrNull(currentChapterIdx)?.title?.takeIf { it.isNotBlank() && chapters.size > 1 },
                        onBack = onBack,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ReaderBottomDock(
                        currentPageIndex = currentPage,
                        sliderDragPage = sliderDragPage,
                        pageCount = pages.size,
                        directionMode = readMode,
                        canSave = canExport,
                        onSliderChange = { sliderDragPage = it },
                        onSliderFinished = { target ->
                            sliderDragPage = null
                            jumpToPage(target, animated = false)
                        },
                        onStepLeft = { stepVisual(false) },
                        onStepRight = { stepVisual(true) },
                        onOpenJumpDialog = { showJumpPageDialog = true },
                        onCycleDirection = ::cycleReadMode,
                        onRotate = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val p = currentPage
                            pageAngles[p] = ((pageAngles[p] ?: 0) + 270) % 360
                        },
                        onBookmark = null,
                        onSave = ::saveCurrentPageToGallery,
                        onShare = ::shareCurrentPage,
                        onOpenSettings = { showSettingsSheet = true },
                        showChapterControls = chapters.size > 1,
                        hasPrevChapter = prevChapter != null,
                        hasNextChapter = nextChapter != null,
                        onPrevChapter = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            prevChapter?.let { openChapter(it) }
                        },
                        onNextChapter = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            nextChapter?.let { openChapter(it) }
                        },
                        onOpenChapters = if (chapters.size > 1) ({ showChapterSheet = true }) else null,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            readerCanvasContent(Modifier.fillMaxSize())

        val topHudInsets = WindowInsets.statusBarsIgnoringVisibility
            .union(WindowInsets.displayCutout.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
        val bottomHudInsets = WindowInsets.navigationBarsIgnoringVisibility
            .union(WindowInsets.displayCutout.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))

        // 1~5. 全三站共用的液态玻璃悬浮控制栏（实时折射漫画画面）
        CompositionLocalProvider(LocalLiquidGlassBackdrop provides readerBackdrop) {
        // 1. 与原版 ZoomReaderScreen 完全一致的顶部液态玻璃悬浮胶囊
        AnimatedVisibility(
            visible = barsVisible,
            enter = slideInVertically(NClientMotion.snappySpring(), initialOffsetY = { -it }) +
                fadeIn(NClientMotion.enterTween()),
            exit = slideOutVertically(NClientMotion.snappySpring(), targetOffsetY = { -it }) +
                fadeOut(NClientMotion.exitTween()),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(topHudInsets)
                .padding(horizontal = MdSpacing.sm, vertical = 6.dp)
        ) {
            ReaderTopCapsule(
                title = detail?.title ?: "${sourceId.shortBadge}#$galleryId",
                subtitle = chapters.getOrNull(currentChapterIdx)?.title?.takeIf { it.isNotBlank() && chapters.size > 1 },
                onBack = onBack,
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
            )
        }

        // 2. 与原版 ZoomReaderScreen 完全一致的底部液态玻璃悬浮控制坞
        AnimatedVisibility(
            visible = barsVisible && pages.isNotEmpty(),
            enter = slideInVertically(NClientMotion.snappySpring(), initialOffsetY = { it }) +
                fadeIn(NClientMotion.enterTween()),
            exit = slideOutVertically(NClientMotion.snappySpring(), targetOffsetY = { it }) +
                fadeOut(NClientMotion.exitTween()),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(bottomHudInsets)
                .padding(horizontal = MdSpacing.sm, vertical = 6.dp)
        ) {
            ReaderBottomDock(
                currentPageIndex = currentPage,
                sliderDragPage = sliderDragPage,
                pageCount = pages.size,
                directionMode = readMode,
                canSave = canExport,
                onSliderChange = { sliderDragPage = it },
                onSliderFinished = { target ->
                    sliderDragPage = null
                    jumpToPage(target, animated = false)
                },
                onStepLeft = { stepVisual(false) },
                onStepRight = { stepVisual(true) },
                onOpenJumpDialog = { showJumpPageDialog = true },
                onCycleDirection = ::cycleReadMode,
                onRotate = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val p = currentPage
                    pageAngles[p] = ((pageAngles[p] ?: 0) + 270) % 360
                },
                onBookmark = null,
                onSave = ::saveCurrentPageToGallery,
                onShare = ::shareCurrentPage,
                onOpenSettings = { showSettingsSheet = true },
                showChapterControls = chapters.size > 1,
                hasPrevChapter = prevChapter != null,
                hasNextChapter = nextChapter != null,
                onPrevChapter = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    prevChapter?.let { openChapter(it) }
                },
                onNextChapter = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    nextChapter?.let { openChapter(it) }
                },
                onOpenChapters = if (chapters.size > 1) ({ showChapterSheet = true }) else null,
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
            )
        }

        // 3. 悬浮状态反馈胶囊（与 ZoomReaderScreen 统一 top = 60.dp）
        ReaderStatusBanner(
            text = statusBannerText,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(topHudInsets)
                .padding(top = 60.dp)
        )

        // 4. 拖动进度条时居中液态玻璃页码预览气泡
        ReaderDragPreviewBubble(
            visible = sliderDragPage != null && pages.isNotEmpty(),
            displayPage = (sliderDragPage ?: currentPage) + 1,
            pageCount = pages.size,
            modifier = Modifier.align(Alignment.Center)
        )

        // 5. 沉浸阅读最右下角轻量页码角标（与原版完全统一）
        ReaderCornerPageBadge(
            visible = !barsVisible && pages.isNotEmpty(),
            currentPageIndex = currentPage,
            pageCount = pages.size,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Bottom + WindowInsetsSides.End))
                .padding(end = 8.dp, bottom = 6.dp)
        )
        }
        }

        // 6. 与原版共用的快速跳页弹窗
        if (showJumpPageDialog && pages.isNotEmpty()) {
            PageJumpDialog(
                title = stringResource(R.string.change_page),
                initialValue = currentPage + 1,
                minValue = 1,
                maxValue = pages.size,
                onConfirm = { target ->
                    showJumpPageDialog = false
                    jumpToPage(target - 1, animated = false)
                },
                onDismiss = { showJumpPageDialog = false }
            )
        }

        // 6.5 阅读器内集中设置面板（方向 / 滚动速度 / 1~7 页预加载 / 翻页与常亮 / EH 原图）
        if (showSettingsSheet) {
            ReaderSettingsSheet(
                directionMode = readMode,
                scrollSpeed = scrollSpeed,
                preloadCount = preloadCount,
                onSelectDirection = ::applyReadMode,
                onSelectScrollSpeed = { spd ->
                    scrollSpeed = spd
                    statusBannerText = "${resources.getString(R.string.reader_scroll_speed)}: ${resources.getString(spd.labelRes)}"
                },
                onPreloadCountChanged = { preloadCount = it },
                onPrefsChanged = { readerPrefVersion++ },
                onDismiss = { showSettingsSheet = false },
                colorFilterMode = colorFilterMode,
                onSelectColorFilter = { mode ->
                    colorFilterMode = mode
                    statusBannerText = "${resources.getString(R.string.reader_color_filter)}: ${resources.getString(mode.labelRes)}"
                },
                showEhOriginalOption = sourceId == SourceId.EHENTAI,
                ehPreferOriginal = preferEhOriginal,
                onToggleEhOriginal = if (sourceId == SourceId.EHENTAI) {
                    { enabled ->
                        preferEhOriginal = enabled
                        EhCookieStore.setPreferOriginalImage(appContext, enabled)
                        statusBannerText = resources.getString(
                            if (enabled) R.string.eh_image_original else R.string.eh_image_standard
                        )
                    }
                } else null
            )
        }

        // 7. 阅读器内章节目录抽屉（按章节名长度与屏幕宽度自适应 2~5 列固定等宽网格 + 「切换」精简/完整名 + 分段胶囊 + 正倒序 + 自动定位当前话）
        if (showChapterSheet && chapters.isNotEmpty()) {
            ModalBottomSheet(
                onDismissRequest = { showChapterSheet = false },
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                var reverseOrder by remember(chapters) { mutableStateOf(false) }
                var showFullChapterName by remember(chapters) { mutableStateOf(false) }
                val chunkSize = 40
                val indexedChapters = remember(chapters, reverseOrder) {
                    val base = chapters.mapIndexed { origIdx, ch -> origIdx to ch }
                    if (reverseOrder) base.asReversed() else base
                }
                val chunkCount = ((indexedChapters.size - 1) / chunkSize) + 1
                val initialChunk = remember(chapters, currentChapterIdx, reverseOrder) {
                    val pos = indexedChapters.indexOfFirst { it.first == currentChapterIdx }.coerceAtLeast(0)
                    (pos / chunkSize).coerceIn(0, (chunkCount - 1).coerceAtLeast(0))
                }
                var selectedChunk by remember(chapters, reverseOrder) { mutableIntStateOf(initialChunk) }
                val safeChunk = selectedChunk.coerceIn(0, (chunkCount - 1).coerceAtLeast(0))
                val visibleChunk = remember(indexedChapters, safeChunk) {
                    val from = safeChunk * chunkSize
                    val to = (from + chunkSize).coerceAtMost(indexedChapters.size)
                    if (from < to) indexedChapters.subList(from, to) else emptyList()
                }
                val chapterGridState = rememberLazyGridState()
                LaunchedEffect(safeChunk, reverseOrder, showChapterSheet) {
                    val localIdx = visibleChunk.indexOfFirst { it.first == currentChapterIdx }
                    if (localIdx >= 0) {
                        chapterGridState.scrollToItem(localIdx)
                    } else {
                        chapterGridState.scrollToItem(0)
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(MdSpacing.xs),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = MdSpacing.md)
                        .padding(bottom = MdSpacing.md)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${stringResource(R.string.reader_chapters)} (${chapters.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            TextButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showFullChapterName = !showFullChapterName
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.chapter_display_toggle),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (showFullChapterName) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                            TextButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    reverseOrder = !reverseOrder
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Rounded.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = stringResource(if (reverseOrder) R.string.detail_order_desc else R.string.detail_order_asc),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }

                    if (chunkCount > 1) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(chunkCount) { cIdx ->
                                val startNum = cIdx * chunkSize + 1
                                val endNum = ((cIdx + 1) * chunkSize).coerceAtMost(indexedChapters.size)
                                FilterChip(
                                    selected = safeChunk == cIdx,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedChunk = cIdx
                                    },
                                    label = {
                                        Text(
                                            text = "$startNum-$endNum",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                )
                            }
                        }
                    }

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(380.dp)
                    ) {
                        val cols = remember(chapters, maxWidth, showFullChapterName) {
                            computeAdaptiveChapterColumns(chapters, maxWidth.value, showFullChapterName)
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(cols),
                            state = chapterGridState,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 4.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            gridItemsIndexed(
                                items = visibleChunk,
                                key = { _, pair -> "${pair.second.chapterId}_${pair.first}" }
                            ) { _, (origIdx, ch) ->
                                val isCurrent = origIdx == currentChapterIdx
                                val fallbackLabel = stringResource(R.string.chapter_index_format, origIdx + 1)
                                val displayLabel = remember(ch.title, fallbackLabel, showFullChapterName) {
                                    formatChapterGridLabel(
                                        rawTitle = ch.title,
                                        fallback = fallbackLabel,
                                        showFullName = showFullChapterName
                                    )
                                }
                                Surface(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showChapterSheet = false
                                        openChapter(ch)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(
                                        width = if (isCurrent) 1.5.dp else 0.5.dp,
                                        color = if (isCurrent) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(if (showFullChapterName) 52.dp else 44.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            if (ch.isPageJumpChapter && ch.sortLabel.isNotBlank()) {
                                                Text(
                                                    text = ch.sortLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 1,
                                                    modifier = Modifier.padding(end = 3.dp)
                                                )
                                            }
                                            Text(
                                                text = displayLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer
                                                else MaterialTheme.colorScheme.onSurface,
                                                textAlign = TextAlign.Center,
                                                maxLines = if (showFullChapterName) 2 else 1,
                                                overflow = TextOverflow.Ellipsis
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
}

private val CHAPTER_ZH_REGEX = Regex("""第\s*\d+(?:\.\d+)?\s*[话話章回卷集篇]""")
private val CHAPTER_EN_REGEX = Regex("""(?i)\b(?:ep|ch|vol|part)\.?\s*\d+(?:\.\d+)?\b""")

private fun visualTextWidth(text: String): Int {
    var w = 0
    for (c in text) {
        w += if (c.code > 0x7F) 2 else 1
    }
    return w
}

/**
 * 章节网格标签格式化：
 * - 完整模式：保留服务端原始章节名；
 * - 精简模式（默认）：自动剥离冗余书名前缀并提取话号（如 "那個小太妹 第12話" -> "第12話"），
 *   确保多列网格下清晰看到是多少话，不再被长书名前缀截断。
 */
internal fun formatChapterGridLabel(
    rawTitle: String,
    fallback: String,
    showFullName: Boolean
): String {
    val clean = rawTitle.trim()
    if (clean.isBlank()) return fallback
    if (showFullName) return clean
    if (visualTextWidth(clean) <= 10) return clean

    val zhEp = CHAPTER_ZH_REGEX.find(clean)?.value
    if (!zhEp.isNullOrBlank()) return zhEp.replace(" ", "")

    val enEp = CHAPTER_EN_REGEX.find(clean)?.value
    if (!enEp.isNullOrBlank()) return enEp.replace(Regex("""\s+"""), "")

    return fallback
}

/**
 * 根据章节展示标签的视觉宽度与容器可用宽度，智能自适应固定等宽列数：
 * - 精简模式（默认）：短名称（「第1話」等）手机 4 列 / 宽屏 5 列；中等名称手机 3 列 / 宽屏 4 列；
 * - 完整名称模式：名称较长时自动放宽为手机 2 列 / 宽屏 3 列，避免长标题被过度裁切。
 */
internal fun computeAdaptiveChapterColumns(
    chapters: List<UnifiedChapter>,
    maxWidthDp: Float,
    showFullName: Boolean = false
): Int {
    if (chapters.isEmpty()) return 4
    val visualLens = chapters.take(60).mapIndexed { idx, ch ->
        val label = formatChapterGridLabel(
            rawTitle = ch.title,
            fallback = "第${idx + 1}话",
            showFullName = showFullName
        )
        visualTextWidth(label)
    }.sorted()
    val p75 = visualLens[((visualLens.size - 1) * 3) / 4]
    val isWide = maxWidthDp >= 420f
    return when {
        p75 <= 11 -> if (isWide) 5 else 4
        p75 <= 18 -> if (isWide) 4 else 3
        else -> if (isWide) 3 else 2
    }
}

private fun detectImageExt(file: File): String {
    val header = ByteArray(12)
    val n = runCatching { file.inputStream().use { it.read(header) } }.getOrDefault(0)
    if (n >= 8 && header[0] == 0x89.toByte() && header[1] == 0x50.toByte() && header[2] == 0x4E.toByte() && header[3] == 0x47.toByte()) return "png"
    if (n >= 6 && header[0] == 0x47.toByte() && header[1] == 0x49.toByte() && header[2] == 0x46.toByte()) return "gif"
    if (n >= 12 && header[0] == 0x52.toByte() && header[1] == 0x49.toByte() && header[8] == 0x57.toByte() && header[9] == 0x45.toByte()) return "webp"
    return "jpg"
}

private fun resolveGlideModel(req: UnifiedPageRequest, customNl: String, reloadNonce: Int): Any = when (req) {
    is UnifiedPageRequest.Missing -> R.drawable.ic_logo
    is UnifiedPageRequest.LocalFile -> File(req.filePath)
    is UnifiedPageRequest.DirectUrl -> req.url
    is UnifiedPageRequest.JmScrambled -> req
    is UnifiedPageRequest.EhLazy -> req.copy(reloadNl = customNl, reloadNonce = reloadNonce)
}

@Composable
private fun UnifiedReaderPageItem(
    pageRequest: UnifiedPageRequest,
    customNl: String,
    reloadNonce: Int,
    isVerticalMode: Boolean,
    rotationDegrees: Int = 0,
    verticalAspectRatio: Float = 0.68f,
    verticalMaxSizePx: Int = 1080,
    verticalMaxHeightPx: Int = 3200,
    onRatioLoaded: ((Float) -> Unit)? = null,
    onTapZone: (Int) -> Unit, // -1=left, 0=center, +1=right
    onRetry: (useNl: Boolean) -> Unit
) {
    val policy = LocalImagePolicy.current
    val thumbnailOnly = policy == Global.DataUsageType.THUMBNAIL && pageRequest is UnifiedPageRequest.EhLazy
    var thumbnail by remember(pageRequest, policy, reloadNonce) { mutableStateOf<UnifiedThumbItem?>(null) }
    var fetching by remember(pageRequest, policy, reloadNonce) { mutableStateOf(thumbnailOnly) }
    if (thumbnailOnly) {
        val app = LocalContext.current.applicationContext
        LaunchedEffect(pageRequest, reloadNonce) {
            val size = EhApiClient.getEstimatedThumbsPerPage(pageRequest.gid, pageRequest.isEx).coerceAtLeast(1)
            thumbnail = withContext(Dispatchers.IO) {
                EhApiClient.fetchThumbnailPage(app, pageRequest.gid, pageRequest.token, pageRequest.pageIndex / size, pageRequest.isEx)
                    .getOrNull()?.firstOrNull { it.pageIndex == pageRequest.pageIndex && it.thumbUrl.isNotBlank() }
            }
            fetching = false
        }
    }
    val model = remember(pageRequest, policy, thumbnail, customNl, reloadNonce, isVerticalMode) {
        when {
            pageRequest is UnifiedPageRequest.Missing -> null
            pageRequest is UnifiedPageRequest.LocalFile || policy == Global.DataUsageType.FULL -> {
                val resolved = resolveGlideModel(pageRequest, customNl, reloadNonce)
                if (isVerticalMode) stripImageModel(resolved) else resolved
            }
            thumbnailOnly -> thumbnail?.let {
                if (it.isSprite) EhSpriteThumbModel(it.thumbUrl, it.spriteOffsetX, it.spriteWidth, it.spriteHeight)
                else EhDirectImageModel(it.thumbUrl, pageRequest.isEx)
            }
            else -> null
        }
    }
    if (model == null) {
        val bounds = if (isVerticalMode) Modifier.fillMaxWidth().aspectRatio(verticalAspectRatio)
            else Modifier.fillMaxSize().pointerInput(onTapZone) { detectTapGestures { onTapZone(0) } }
        Box(bounds.padding(16.dp), contentAlignment = Alignment.Center) {
            if (fetching) ExpressiveLoadingIndicator(size = 32.dp, color = Color.White)
            else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val message = when {
                    pageRequest is UnifiedPageRequest.Missing -> stringResource(R.string.offline_page_missing, pageRequest.pageIndex + 1)
                    policy == Global.DataUsageType.NONE -> stringResource(R.string.enable_network_to_continue)
                    else -> stringResource(R.string.reader_thumbnail_unavailable)
                }
                Text(message, color = Color.White, textAlign = TextAlign.Center)
                if (thumbnailOnly) TextButton(onClick = { onRetry(false) }) { Text(stringResource(R.string.retry)) }
            }
        }
        return
    }
    if (isVerticalMode) {
        // 条漫模式专用零开销分支：绝不分配 Telephoto zoomableState 与多余协程，保证 120Hz 丝滑长图滚动
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(verticalAspectRatio)
                .clipToBounds()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            GlideAsyncImage(
                model = model,
                contentDescription = "P${pageRequest.pageIndex + 1}",
                contentScale = ContentScale.Fit,
                rotationDegrees = rotationDegrees,
                maxSizePx = verticalMaxSizePx,
                maxHeightPx = verticalMaxHeightPx,
                respectDataPolicy = pageRequest !is UnifiedPageRequest.LocalFile,
                priority = Priority.IMMEDIATE,
                allowErrorRetry = true,
                placeholderColor = Color.Black,
                onRatioLoaded = onRatioLoaded,
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }

    UnifiedZoomablePagerPage(
        pageRequest = pageRequest,
        model = model,
        reloadNonce = reloadNonce,
        rotationDegrees = rotationDegrees,
        onTapZone = onTapZone,
        onRetry = onRetry
    )
}

@Composable
private fun UnifiedZoomablePagerPage(
    pageRequest: UnifiedPageRequest,
    model: Any,
    reloadNonce: Int,
    rotationDegrees: Int,
    onTapZone: (Int) -> Unit,
    onRetry: (useNl: Boolean) -> Unit
) {
    val zoomableState = rememberZoomableState(zoomSpec = ZoomSpec(maxZoomFactor = 8f))
    val imageState = rememberZoomableImageState(zoomableState = zoomableState)
    var loadFailed by remember(model, reloadNonce, rotationDegrees) { mutableStateOf(false) }
    var showSlowFallback by remember(model, reloadNonce) { mutableStateOf(false) }

    LaunchedEffect(model) {
        zoomableState.resetZoom(animationSpec = androidx.compose.animation.core.snap())
    }

    LaunchedEffect(model, reloadNonce, imageState.isImageDisplayed, loadFailed) {
        if (!imageState.isImageDisplayed && !loadFailed) {
            showSlowFallback = false
            delay(4000)
            if (!imageState.isImageDisplayed && !loadFailed) showSlowFallback = true
        } else {
            showSlowFallback = false
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val handleTap: (Float) -> Unit = remember(widthPx, onTapZone) {
            { xPx ->
                val ratio = xPx / widthPx
                val zone = when {
                    ratio < 0.25f -> -1
                    ratio > 0.75f -> 1
                    else -> 0
                }
                onTapZone(zone)
            }
        }

        if (loadFailed) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(handleTap) {
                        detectTapGestures(onTap = { pos -> handleTap(pos.x) })
                    },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BrokenImage,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.68f),
                        modifier = Modifier.size(40.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = {
                            loadFailed = false
                            onRetry(false)
                        }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.retry))
                        }
                        if (pageRequest is UnifiedPageRequest.EhLazy) {
                            FilledTonalButton(onClick = {
                                loadFailed = false
                                onRetry(true)
                            }) {
                                Text(stringResource(R.string.eh_reload_node))
                            }
                        }
                    }
                }
            }
        } else {
            key(model, reloadNonce, rotationDegrees) {
                ZoomableGlideImage(
                    model = model,
                    contentDescription = "P${pageRequest.pageIndex + 1}",
                    state = imageState,
                    contentScale = ContentScale.Fit,
                    onClick = { offset -> handleTap(offset.x) },
                    modifier = Modifier.fillMaxSize()
                ) { requestBuilder ->
                    var rb = requestBuilder
                        .diskCacheStrategy(DiskCacheStrategy.AUTOMATIC)
                        .priority(Priority.IMMEDIATE)
                        .addListener(object : RequestListener<Drawable> {
                            override fun onLoadFailed(
                                e: GlideException?,
                                m: Any?,
                                target: Target<Drawable>,
                                isFirstResource: Boolean
                            ): Boolean {
                                loadFailed = true
                                return false
                            }

                            override fun onResourceReady(
                                resource: Drawable,
                                m: Any,
                                target: Target<Drawable>?,
                                dataSource: DataSource,
                                isFirstResource: Boolean
                            ): Boolean {
                                loadFailed = false
                                return false
                            }
                        })
                    if (rotationDegrees != 0) {
                        rb = rb.transform(Rotate(rotationDegrees))
                    }
                    rb
                }
            }
            if (!imageState.isImageDisplayed && !loadFailed) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(handleTap) {
                            detectTapGestures(onTap = { pos -> handleTap(pos.x) })
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ExpressiveLoadingIndicator(size = 38.dp, color = Color.White)
                        Text(
                            text = "${pageRequest.pageIndex + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                        AnimatedVisibility(
                            visible = showSlowFallback,
                            enter = fadeIn(NClientMotion.quickTween()),
                            exit = fadeOut(NClientMotion.quickTween())
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalButton(onClick = { onRetry(false) }) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.retry))
                                }
                                if (pageRequest is UnifiedPageRequest.EhLazy) {
                                    FilledTonalButton(onClick = { onRetry(true) }) {
                                        Text(stringResource(R.string.eh_reload_node))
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
