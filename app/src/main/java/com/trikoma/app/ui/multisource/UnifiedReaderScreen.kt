package com.trikoma.app.ui.multisource

import android.app.Activity
import android.content.ComponentCallbacks2
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.trikoma.app.sources.core.GalleryKey
import com.trikoma.app.sources.core.MultiSourceDownloader
import com.trikoma.app.sources.core.MultiSourceStore
import com.trikoma.app.sources.core.SourceId
import com.trikoma.app.sources.core.UnifiedChapter
import com.trikoma.app.sources.core.UnifiedGalleryDetail
import com.trikoma.app.sources.core.UnifiedPageRequest
import com.trikoma.app.sources.eh.EhApiClient
import com.trikoma.app.sources.eh.EhCookieStore
import com.trikoma.app.sources.jm.JmApiClient
import com.trikoma.app.ui.components.GlideAsyncImage
import com.trikoma.app.ui.components.PageJumpDialog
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
    externalPageDeltaTrigger: Pair<Int, Long> = 0 to 0L,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val view = LocalView.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val prefs = remember(appContext) { appContext.getSharedPreferences("Settings", Context.MODE_PRIVATE) }
    val rtlKey = stringResource(R.string.preference_key_use_rtl)
    val appThemeIsLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    var detail by remember(sourceId, galleryId) { mutableStateOf(initialDetail) }
    var activeChapterId by remember(sourceId, galleryId, initialChapterId) { mutableStateOf(initialChapterId) }
    var chapters by remember(sourceId, galleryId) { mutableStateOf(initialDetail?.chapters.orEmpty()) }
    var pages by remember(sourceId, galleryId, activeChapterId) { mutableStateOf<List<UnifiedPageRequest>>(emptyList()) }
    var isLoading by remember(sourceId, galleryId, activeChapterId) { mutableStateOf(true) }
    var errorMsg by remember(sourceId, galleryId, activeChapterId) { mutableStateOf<String?>(null) }
    var retryLoadNonce by remember(sourceId, galleryId, activeChapterId) { mutableIntStateOf(0) }

    // 全三站严格共用同一套全局阅读方向偏好（与 ZoomReaderScreen 完全一致，零割裂感）
    var readMode by rememberSaveable {
        mutableStateOf(
            when {
                prefs.getInt(UNIFIED_SCROLL_TYPE_KEY, 0) == 1 -> ReaderDirectionMode.VERTICAL
                Global.useRtl() -> ReaderDirectionMode.RTL
                else -> ReaderDirectionMode.LTR
            }
        )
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
    var preloadCount by remember { mutableIntStateOf(Global.getOffscreenLimit().coerceIn(1, 7)) }
    var readerPrefVersion by remember { mutableIntStateOf(0) }
    val pageAngles = remember(activeChapterId) { mutableStateMapOf<Int, Int>() }
    var currentPage by rememberSaveable(activeChapterId) { mutableIntStateOf(initialPageZeroBased.coerceAtLeast(0)) }

    val pageReloadNonces = remember(activeChapterId) { mutableStateMapOf<Int, Int>() }
    val pageCustomNl = remember(activeChapterId) { mutableStateMapOf<Int, String>() }
    val pageRatios = remember(activeChapterId) { mutableStateMapOf<Int, Float>() }

    // 条漫模式全局双指缩放状态（与 ZoomReaderScreen 同一套物理手势）
    val webtoonZoom = rememberWebtoonZoomState()

    val screenWidthPx = remember(appContext) {
        appContext.resources.displayMetrics.widthPixels.coerceIn(720, 1440)
    }
    val maxStripHeightPx = remember(screenWidthPx) {
        (screenWidthPx * 2.5f).toInt().coerceAtMost(3200)
    }
    val activePreloadTargets = remember(galleryId, activeChapterId) { ConcurrentHashMap<Int, Target<*>>() }
    val diskPreloadedPages = remember(galleryId, activeChapterId) { ConcurrentHashMap.newKeySet<Int>() }
    var ehLoadedThumbPage by remember(galleryId, activeChapterId) { mutableIntStateOf(0) }
    var ehFetchingMoreThumbs by remember(galleryId, activeChapterId) { mutableStateOf(false) }
    val edgeTapEnabled = remember(readerPrefVersion) { Global.isButtonChangePage() }
    val stripDampingConnection = rememberStripScrollDampingConnection(scrollSpeed)

    LaunchedEffect(statusBannerText) {
        if (statusBannerText != null) {
            delay(1500)
            statusBannerText = null
        }
    }

    // 返回键先收起悬浮控制栏，再退出阅读器
    BackHandler(enabled = barsVisible) {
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
    LaunchedEffect(sourceId, galleryId, token, activeChapterId, preferEhOriginal, retryLoadNonce) {
        isLoading = true
        errorMsg = null
        webtoonZoom.reset()

        val key = GalleryKey(sourceId, galleryId, token, activeChapterId)
        val offlineFiles = withContext(Dispatchers.IO) {
            val explicit = localFolderPath?.takeIf { it.isNotBlank() }
                ?.let { MultiSourceDownloader.listDownloadedPages(it) }
                .orEmpty()
            if (explicit.isNotEmpty()) return@withContext explicit
            val dbRec = MultiSourceStore.findDownload(key)
            if (dbRec != null) MultiSourceDownloader.listDownloadedPages(dbRec.dirPath) else emptyList()
        }

        if (offlineFiles.isNotEmpty()) {
            pages = offlineFiles.mapIndexed { idx, file ->
                UnifiedPageRequest.LocalFile(pageIndex = idx, filePath = file.absolutePath)
            }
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
                    activeChapterId = targetChapter
                    pages = JmApiClient.fetchChapterPages(context, targetChapter).getOrThrow()
                    isLoading = false
                }
                SourceId.EHENTAI -> {
                    val d = detail ?: EhApiClient.fetchGalleryDetail(context, galleryId, token).getOrThrow().also { detail = it }
                    if (chapters.isEmpty() && d.chapters.isNotEmpty()) chapters = d.chapters

                    fun toEhLazy(thumb: com.trikoma.app.sources.core.UnifiedThumbItem): UnifiedPageRequest.EhLazy {
                        val imgKey = EH_IMG_KEY_REGEX.find(thumb.pageHref)?.groupValues?.get(1).orEmpty()
                        return UnifiedPageRequest.EhLazy(
                            pageIndex = thumb.pageIndex,
                            gid = d.key.galleryId,
                            token = d.key.token,
                            isEx = d.ehIsEx,
                            pageHref = thumb.pageHref,
                            imgKey = imgKey,
                            preferOriginal = preferEhOriginal
                        )
                    }

                    // 首屏缩略图立刻进阅读器，后续缩略图页按需在翻近末尾时懒加载（绝不抢占阅读主站限速令牌）
                    val initialThumbs = d.thumbnails.sortedBy { it.pageIndex }
                    ehLoadedThumbPage = 0
                    if (initialThumbs.isNotEmpty()) {
                        pages = initialThumbs.map(::toEhLazy)
                    } else if (d.pageCount > 0) {
                        val firstBatch = EhApiClient.fetchThumbnailPage(context, d.key.galleryId, d.key.token, 0, d.ehIsEx)
                            .getOrNull().orEmpty()
                        pages = firstBatch.sortedBy { it.pageIndex }.map(::toEhLazy)
                    }
                    isLoading = false
                }
                SourceId.NHENTAI -> {
                    errorMsg = "Unsupported"
                    isLoading = false
                }
            }
        } catch (e: Exception) {
            errorMsg = e.message?.takeIf { it.isNotBlank() } ?: context.getString(R.string.unable_to_connect_to_the_site)
            isLoading = false
        }
    }

    // 800ms 防抖持久化阅读进度 + 退出时立即落库最终页码（与 ZoomReaderScreen 一致）
    LaunchedEffect(currentPage, activeChapterId, pages.size) {
        if (pages.isNotEmpty()) {
            delay(800)
            val key = GalleryKey(sourceId, galleryId, token, activeChapterId)
            val pageToSave = currentPage
            withContext(Dispatchers.IO) {
                MultiSourceStore.saveResumePage(key, pageToSave)
            }
        }
    }
    DisposableEffect(sourceId, galleryId, activeChapterId) {
        onDispose {
            if (pages.isNotEmpty()) {
                val key = GalleryKey(sourceId, galleryId, token, activeChapterId)
                val pageToSave = currentPage
                UnifiedReaderIoScope.launch {
                    MultiSourceStore.saveResumePage(key, pageToSave)
                }
            }
        }
    }

    val isVerticalStrip = readMode == ReaderDirectionMode.VERTICAL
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

    // EH 超长画廊按需懒加载后续缩略图页（接近已加载页尾 12 页内时自动补拉一页）
    LaunchedEffect(sourceId, currentPage, pages.size, detail?.pageCount) {
        if (sourceId != SourceId.EHENTAI || ehFetchingMoreThumbs) return@LaunchedEffect
        val d = detail ?: return@LaunchedEffect
        if (pages.isEmpty() || pages.size >= d.pageCount) return@LaunchedEffect
        if (currentPage < pages.size - 12) return@LaunchedEffect
        ehFetchingMoreThumbs = true
        val nextThumbPage = ehLoadedThumbPage + 1
        val more = EhApiClient.fetchThumbnailPage(appContext, d.key.galleryId, d.key.token, nextThumbPage, d.ehIsEx)
            .getOrNull().orEmpty()
        if (more.isNotEmpty()) {
            ehLoadedThumbPage = nextThumbPage
            val existing = LinkedHashMap<Int, UnifiedPageRequest>(pages.size + more.size)
            pages.forEach { existing[it.pageIndex] = it }
            more.forEach { t ->
                val imgKey = EH_IMG_KEY_REGEX.find(t.pageHref)?.groupValues?.get(1).orEmpty()
                existing[t.pageIndex] = UnifiedPageRequest.EhLazy(
                    pageIndex = t.pageIndex,
                    gid = d.key.galleryId,
                    token = d.key.token,
                    isEx = d.ehIsEx,
                    pageHref = t.pageHref,
                    imgKey = imgKey,
                    preferOriginal = preferEhOriginal
                )
            }
            pages = existing.values.sortedBy { it.pageIndex }
        }
        ehFetchingMoreThumbs = false
    }

    // 内存友好防抖预加载（与 ZoomReaderScreen 完全一致：120ms 防抖、追踪并取消滑出窗口请求、Priority.LOW、退出 trimMemory）
    LaunchedEffect(currentPage, pages.size, preloadCount, activeChapterId) {
        if (pages.isEmpty() || Global.getDownloadPolicy() == Global.DataUsageType.NONE) return@LaunchedEffect
        delay(120)
        val lookahead = preloadCount.coerceIn(1, 7)
        val current = currentPage
        withContext(Dispatchers.IO) {
            val rm = try { Glide.with(appContext) } catch (_: Throwable) { null } ?: return@withContext
            val windowMin = (current - 1).coerceAtLeast(0)
            val windowMax = (current + lookahead).coerceAtMost(pages.lastIndex)
            val staleKeys = activePreloadTargets.keys.filter { it < windowMin || it > windowMax }
            for (k in staleKeys) {
                activePreloadTargets.remove(k)?.let { t ->
                    try { rm.clear(t) } catch (_: Throwable) {}
                }
            }
            for (ahead in 1..lookahead) {
                val targetIdx = current + ahead
                val target = pages.getOrNull(targetIdx) ?: continue
                if (target is UnifiedPageRequest.LocalFile) continue
                if (!diskPreloadedPages.add(targetIdx)) continue
                try {
                    val reqModel = resolveGlideModel(target, pageCustomNl[targetIdx].orEmpty(), pageReloadNonces[targetIdx] ?: 0)
                    val t = if (isVerticalStrip && ahead == 1) {
                        rm.asDrawable()
                            .load(reqModel)
                            .override(screenWidthPx, maxStripHeightPx)
                            .diskCacheStrategy(DiskCacheStrategy.AUTOMATIC)
                            .priority(Priority.HIGH)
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

    DisposableEffect(galleryId, activeChapterId) {
        onDispose {
            try {
                val rm = Glide.with(appContext)
                for (t in activePreloadTargets.values) {
                    try { rm.clear(t) } catch (_: Throwable) {}
                }
                activePreloadTargets.clear()
                Glide.get(appContext).trimMemory(ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN)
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
            val deltaPx = (view.height.takeIf { it > 0 } ?: 900) * scrollSpeed.stepRatio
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
        prefs.edit()
            .putInt(UNIFIED_SCROLL_TYPE_KEY, if (next == ReaderDirectionMode.VERTICAL) 1 else 0)
            .putBoolean(rtlKey, next == ReaderDirectionMode.RTL)
            .apply()
        Global.reloadPreferencesOnly(appContext)
        val modeRes = when (next) {
            ReaderDirectionMode.LTR -> R.string.reader_mode_ltr
            ReaderDirectionMode.RTL -> R.string.reader_mode_rtl
            ReaderDirectionMode.VERTICAL -> R.string.reader_mode_vertical
        }
        statusBannerText = "${context.getString(R.string.change_scroll_type)}: ${context.getString(modeRes)}"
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

    // 音量键翻页
    LaunchedEffect(externalPageDeltaTrigger) {
        val delta = externalPageDeltaTrigger.first
        if (delta != 0) stepPage(delta)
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
            activeChapterId = ch.chapterId
            currentPage = 0
        }
    }

    // 零 Bitmap 堆分配获取原始缓存文件（与 ZoomReaderScreen 统一：彻底消除大图 OOM 与二次 JPEG 压缩劣化）
    suspend fun withCurrentImageFile(block: suspend (File, String) -> Boolean): Boolean {
        val req = pages.getOrNull(currentPage) ?: return false
        if (req is UnifiedPageRequest.LocalFile) {
            val f = File(req.filePath)
            if (f.exists()) {
                val ext = f.extension.takeIf { it.isNotBlank() } ?: "jpg"
                return withContext(Dispatchers.IO) { runCatching { block(f, ext) }.getOrDefault(false) }
            }
            return false
        }
        val model = resolveGlideModel(req, pageCustomNl[currentPage].orEmpty(), pageReloadNonces[currentPage] ?: 0)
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

    fun saveCurrentPageToGallery() {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val pageNo = currentPage + 1
        scope.launch {
            val ok = withCurrentImageFile { src, ext ->
                saveImageFileToPictures(appContext, src, "TriKoma_${sourceId.dbKey}_${galleryId}_P$pageNo.$ext", ext)
            }
            statusBannerText = context.getString(if (ok) R.string.save_page else R.string.failed)
        }
    }

    fun shareCurrentPage() {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val pageNo = currentPage + 1
        scope.launch {
            var shareUri: android.net.Uri? = null
            var mime = "image/jpeg"
            withCurrentImageFile { src, ext ->
                val dir = File(appContext.cacheDir, "share").apply { mkdirs() }
                val dest = File(dir, "TriKoma_${galleryId}_$pageNo.$ext")
                src.inputStream().use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                }
                mime = mimeFromExt(ext)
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
                context.startActivity(Intent.createChooser(intent, context.getString(R.string.share)))
            } else {
                statusBannerText = context.getString(R.string.send_image_error)
            }
        }
    }

    val readerBackdrop = rememberLayerBackdrop()
    val readerGlassActive = barsVisible || sliderDragPage != null || statusBannerText != null
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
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
                    modifier = Modifier
                        .fillMaxSize()
                        .conditionalLayerBackdrop(readerBackdrop, readerGlassActive)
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
                                onRatioLoaded = { r -> if (r in 0.1f..4f) pageRatios[idx] = r },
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
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Button(onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        openChapter(nextChapter)
                                    }) {
                                        Text(stringResource(R.string.reader_next_chapter_fmt, nextChapter.title))
                                    }
                                }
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
                        .conditionalLayerBackdrop(readerBackdrop, readerGlassActive)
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
                canSave = true,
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
                    statusBannerText = "${context.getString(R.string.reader_scroll_speed)}: ${context.getString(spd.labelRes)}"
                },
                onPreloadCountChanged = { preloadCount = it },
                onPrefsChanged = { readerPrefVersion++ },
                onDismiss = { showSettingsSheet = false },
                showEhOriginalOption = sourceId == SourceId.EHENTAI,
                ehPreferOriginal = preferEhOriginal,
                onToggleEhOriginal = if (sourceId == SourceId.EHENTAI) {
                    { enabled ->
                        preferEhOriginal = enabled
                        EhCookieStore.setPreferOriginalImage(appContext, enabled)
                        statusBannerText = context.getString(
                            if (enabled) R.string.eh_image_original else R.string.eh_image_standard
                        )
                    }
                } else null
            )
        }

        // 7. 阅读器内章节目录抽屉
        if (showChapterSheet && chapters.isNotEmpty()) {
            ModalBottomSheet(onDismissRequest = { showChapterSheet = false }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = MdSpacing.md, vertical = MdSpacing.xs)
                ) {
                    Text(
                        text = "${stringResource(R.string.reader_chapters)} (${chapters.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = MdSpacing.sm)
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(360.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(chapters, key = { idx, c -> "${c.chapterId}_$idx" }) { idx, ch ->
                            val isCurrent = idx == currentChapterIdx
                            Surface(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showChapterSheet = false
                                    openChapter(ch)
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    width = if (isCurrent) 1.dp else 0.5.dp,
                                    color = if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    Text(
                                        text = ch.title.ifBlank { stringResource(R.string.chapter_index_format, idx + 1) },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (ch.isPageJumpChapter && ch.sortLabel.isNotBlank()) {
                                        Text(
                                            text = ch.sortLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(end = 6.dp)
                                        )
                                    }
                                    if (isCurrent) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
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

private fun detectImageExt(file: File): String {
    val header = ByteArray(12)
    val n = runCatching { file.inputStream().use { it.read(header) } }.getOrDefault(0)
    if (n >= 8 && header[0] == 0x89.toByte() && header[1] == 0x50.toByte() && header[2] == 0x4E.toByte() && header[3] == 0x47.toByte()) return "png"
    if (n >= 6 && header[0] == 0x47.toByte() && header[1] == 0x49.toByte() && header[2] == 0x46.toByte()) return "gif"
    if (n >= 12 && header[0] == 0x52.toByte() && header[1] == 0x49.toByte() && header[8] == 0x57.toByte() && header[9] == 0x45.toByte()) return "webp"
    return "jpg"
}

private fun mimeFromExt(ext: String): String = when (ext.lowercase()) {
    "png" -> "image/png"
    "gif" -> "image/gif"
    "webp" -> "image/webp"
    else -> "image/jpeg"
}

private fun saveImageFileToPictures(context: Context, src: File, fileName: String, ext: String): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, mimeFromExt(ext))
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/TriKoma")
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        context.contentResolver.openOutputStream(uri)?.use { out ->
            src.inputStream().use { input -> input.copyTo(out) }
            true
        } ?: false
    } else {
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "TriKoma")
        dir.mkdirs()
        FileOutputStream(File(dir, fileName)).use { out ->
            src.inputStream().use { input -> input.copyTo(out) }
        }
        true
    }
}

private fun resolveGlideModel(req: UnifiedPageRequest, customNl: String, reloadNonce: Int): Any = when (req) {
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
    val model = remember(pageRequest, customNl, reloadNonce) {
        resolveGlideModel(pageRequest, customNl, reloadNonce)
    }
    if (isVerticalMode) {
        // 条漫模式专用零开销分支：绝不分配 Telephoto zoomableState 与多余协程，保证 120Hz 丝滑长图滚动
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(verticalAspectRatio.coerceIn(0.15f, 3.5f))
                .clipToBounds()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            GlideAsyncImage(
                model = model,
                contentDescription = "P${pageRequest.pageIndex + 1}",
                contentScale = ContentScale.FillWidth,
                rotationDegrees = rotationDegrees,
                maxSizePx = verticalMaxSizePx,
                maxHeightPx = verticalMaxHeightPx,
                respectDataPolicy = pageRequest !is UnifiedPageRequest.LocalFile,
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
