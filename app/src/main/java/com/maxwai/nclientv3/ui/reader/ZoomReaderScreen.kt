package com.maxwai.nclientv3.ui.reader

import android.app.Activity
import android.content.Context
import android.graphics.drawable.Animatable as AndroidAnimatable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.view.WindowManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.East
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.West
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.drawable.toBitmap
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.window.layout.FoldingFeature
import com.bumptech.glide.Glide
import com.bumptech.glide.Priority
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.load.resource.bitmap.Rotate
import com.bumptech.glide.load.resource.gif.GifDrawable
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.RequestOptions
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.target.Target
import com.bumptech.glide.request.transition.Transition
import com.maxwai.nclientv3.R
import com.maxwai.nclientv3.api.components.Gallery
import com.maxwai.nclientv3.api.components.GenericGallery
import com.maxwai.nclientv3.async.database.Queries
import com.maxwai.nclientv3.files.GalleryFolder
import com.maxwai.nclientv3.files.PageFile
import com.maxwai.nclientv3.settings.Global
import com.maxwai.nclientv3.ui.components.CoverAspectRatioCache
import com.maxwai.nclientv3.ui.components.PageJumpDialog
import com.maxwai.nclientv3.ui.components.rememberFoldingFeature
import com.maxwai.nclientv3.ui.theme.MdSpacing
import com.maxwai.nclientv3.ui.theme.NClientMotion
import com.maxwai.nclientv3.utility.Utility
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.saket.telephoto.zoomable.ZoomSpec
import me.saket.telephoto.zoomable.glide.ZoomableGlideImage
import me.saket.telephoto.zoomable.rememberZoomableImageState
import me.saket.telephoto.zoomable.rememberZoomableState
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.roundToInt

private const val MAX_PHOTO_SCALE = 8f
private const val CHANGE_PAGE_THRESHOLD = 0.2f
private const val SCROLL_TYPE_KEY = "zoomScrollType"
private val ReaderIoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

internal enum class ReaderDirectionMode {
    LTR, RTL, VERTICAL
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ZoomReaderScreen(
    gallery: GenericGallery,
    directory: GalleryFolder?,
    initialPageZeroBased: Int,
    externalPageDeltaTrigger: Pair<Int, Long>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val view = LocalView.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val prefs = remember { appContext.getSharedPreferences("Settings", Context.MODE_PRIVATE) }
    val rtlKey = stringResource(R.string.preference_key_use_rtl)

    val pageCount = gallery.pageCount.coerceAtLeast(1)
    val startPage = initialPageZeroBased.coerceIn(0, pageCount - 1)
    val pagerState = rememberPagerState(initialPage = startPage, pageCount = { pageCount })
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = startPage)

    var directionMode by rememberSaveable {
        mutableStateOf(
            when {
                prefs.getInt(SCROLL_TYPE_KEY, 0) == 1 -> ReaderDirectionMode.VERTICAL
                Global.useRtl() -> ReaderDirectionMode.RTL
                else -> ReaderDirectionMode.LTR
            }
        )
    }
    var currentPageIndex by rememberSaveable { mutableIntStateOf(startPage) }
    // 默认沉浸隐藏工具条和顶部状态栏，点击屏幕再唤出/收起
    var isHudVisible by rememberSaveable { mutableStateOf(false) }
    val pageAngles = remember(gallery.id) { mutableStateMapOf<Int, Int>() }
    var showJumpDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var sliderDragPage by remember { mutableStateOf<Int?>(null) }
    var statusBannerText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(statusBannerText) {
        if (statusBannerText != null) {
            delay(1600)
            statusBannerText = null
        }
    }

    val isRtl = directionMode == ReaderDirectionMode.RTL
    val isVertical = directionMode == ReaderDirectionMode.VERTICAL
    val appThemeIsLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    // 翻页防抖自动持久化阅读进度（防止后台被杀丢失），退出时立即落库最终页码
    LaunchedEffect(gallery.id, currentPageIndex) {
        val gid = gallery.id
        if (gid <= 0) return@LaunchedEffect
        delay(800)
        val page = currentPageIndex
        withContext(Dispatchers.IO) {
            if (page > 0) Queries.ResumeTable.insert(gid, page + 1)
            else Queries.ResumeTable.remove(gid)
        }
    }

    DisposableEffect(gallery.id) {
        onDispose {
            val gid = gallery.id
            val savedIdx = currentPageIndex
            if (gid > 0) {
                ReaderIoScope.launch {
                    if (savedIdx > 0) {
                        Queries.ResumeTable.insert(gid, savedIdx + 1)
                    } else {
                        Queries.ResumeTable.remove(gid)
                    }
                }
            }
        }
    }

    // 屏幕常亮设置同步
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val keepOn = Global.isLockScreen()
        if (window != null && keepOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (window != null && keepOn) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    // 分离系统栏显隐与退出恢复：避免每次切换 HUD 时先触发 onDispose 导致状态栏闪跳！
    // 黑色阅读画布上强制浅色图标（isAppearanceLightStatusBars = false），彻底杜绝浅色主题黑字黑底。
    LaunchedEffect(isHudVisible, view) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.isAppearanceLightStatusBars = false
        controller.isAppearanceLightNavigationBars = false
        if (isHudVisible) {
            controller.show(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
    }
    DisposableEffect(view, appThemeIsLight) {
        onDispose {
            val window = (view.context as? Activity)?.window ?: return@onDispose
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = appThemeIsLight
            controller.isAppearanceLightNavigationBars = appThemeIsLight
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // 页码同步 + 开始翻页/滑动时自动收起 HUD（沉浸连贯体验）
    LaunchedEffect(isVertical, pagerState) {
        if (!isVertical) {
            snapshotFlow { pagerState.currentPage }.collect { page ->
                currentPageIndex = page
            }
        }
    }
    LaunchedEffect(isVertical, pagerState) {
        if (!isVertical) {
            snapshotFlow { pagerState.isScrollInProgress }.collect { scrolling ->
                if (scrolling && isHudVisible && sliderDragPage == null) {
                    isHudVisible = false
                }
            }
        }
    }
    LaunchedEffect(isVertical, listState) {
        if (isVertical) {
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
            }.collect { idx ->
                currentPageIndex = idx.coerceIn(0, pageCount - 1)
            }
        }
    }
    LaunchedEffect(isVertical, listState) {
        if (isVertical) {
            snapshotFlow { listState.isScrollInProgress }.collect { scrolling ->
                if (scrolling && isHudVisible && sliderDragPage == null) {
                    isHudVisible = false
                }
            }
        }
    }

    fun jumpToPage(targetZeroBased: Int, animated: Boolean = false) {
        val target = targetZeroBased.coerceIn(0, pageCount - 1)
        currentPageIndex = target
        scope.launch {
            if (isVertical) {
                if (animated) listState.animateScrollToItem(target) else listState.scrollToItem(target)
            } else {
                if (animated) pagerState.animateScrollToPage(target) else pagerState.scrollToPage(target)
            }
        }
    }

    fun stepLogicalPage(logicalNext: Boolean) {
        if (isVertical) {
            val deltaPx = (view.height.takeIf { it > 0 } ?: 900) * 0.85f
            scope.launch {
                listState.animateScrollBy(
                    value = if (logicalNext) deltaPx else -deltaPx,
                    animationSpec = NClientMotion.snappySpring()
                )
            }
            return
        }
        val target = if (logicalNext) {
            (currentPageIndex + 1).coerceAtMost(pageCount - 1)
        } else {
            (currentPageIndex - 1).coerceAtLeast(0)
        }
        if (target != currentPageIndex) {
            jumpToPage(target, animated = true)
        }
    }

    fun stepPage(visualRight: Boolean) {
        val logicalNext = if (isRtl && !isVertical) !visualRight else visualRight
        stepLogicalPage(logicalNext)
    }

    // 切换阅读方向模式后在新容器挂载完成后精准同步到目标页码，避免切换竞态
    var pendingSyncPage by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(directionMode, pendingSyncPage) {
        val target = pendingSyncPage ?: return@LaunchedEffect
        val clamped = target.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        if (directionMode == ReaderDirectionMode.VERTICAL) {
            listState.scrollToItem(clamped)
        } else {
            pagerState.scrollToPage(clamped)
        }
        pendingSyncPage = null
    }

    fun cycleDirectionMode() {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val prevPage = currentPageIndex
        val next = when (directionMode) {
            ReaderDirectionMode.LTR -> ReaderDirectionMode.RTL
            ReaderDirectionMode.RTL -> ReaderDirectionMode.VERTICAL
            ReaderDirectionMode.VERTICAL -> ReaderDirectionMode.LTR
        }
        pendingSyncPage = prevPage
        directionMode = next
        prefs.edit()
            .putInt(SCROLL_TYPE_KEY, if (next == ReaderDirectionMode.VERTICAL) 1 else 0)
            .putBoolean(rtlKey, next == ReaderDirectionMode.RTL)
            .apply()
        Global.reloadPreferencesOnly(appContext)
        val toastRes = when (next) {
            ReaderDirectionMode.LTR -> R.string.reader_mode_ltr
            ReaderDirectionMode.RTL -> R.string.reader_mode_rtl
            ReaderDirectionMode.VERTICAL -> R.string.reader_mode_vertical
        }
        statusBannerText = context.getString(R.string.change_scroll_type) + ": " + context.getString(toastRes)
    }

    // 硬件按键（音量键/方向键/PageDown）始终执行逻辑翻页，不被 RTL 反向翻转
    LaunchedEffect(externalPageDeltaTrigger) {
        val (delta, timestamp) = externalPageDeltaTrigger
        if (timestamp > 0L && delta != 0) {
            stepLogicalPage(delta > 0)
        }
    }

    // 内存友好双向预加载：
    // - 条漫仅将后 1 页预加载进 L1 内存（与 WebtoonStripPage 严格同参数 + dontAnimate），其余更远页仅 downloadOnly() 预热磁盘零堆占用！
    // - 水平单页全部 downloadOnly() 预热磁盘，由 Telephoto 子采样解码，避免挤爆 20MB L1 内存缓存。
    // - 追踪活跃预加载 Target，滑离窗口或退出阅读器立即 clear() 取消在途请求。
    val screenWidthPx = remember(appContext) {
        appContext.resources.displayMetrics.widthPixels.coerceIn(720, 1280)
    }
    val maxStripHeightPx = remember(screenWidthPx) {
        (screenWidthPx * 2.5f).toInt().coerceAtMost(3200)
    }
    val activePreloadTargets = remember(gallery.id, isVertical) { ConcurrentHashMap<Int, Target<*>>() }
    val diskPreloadedPages = remember(gallery.id) { ConcurrentHashMap.newKeySet<Int>() }

    LaunchedEffect(currentPageIndex, gallery.id, isVertical) {
        if (gallery.isLocal || Global.getDownloadPolicy() == Global.DataUsageType.NONE) return@LaunchedEffect
        val onlineGallery = gallery as? Gallery ?: return@LaunchedEffect
        delay(120)
        val lookahead = Global.getOffscreenLimit().coerceIn(1, 4)
        val current = currentPageIndex
        withContext(Dispatchers.IO) {
            val rm = try { Glide.with(appContext) } catch (_: Throwable) { null } ?: return@withContext
            val windowMin = (current - 1).coerceAtLeast(0)
            val windowMax = (current + lookahead).coerceAtMost(pageCount - 1)

            // 取消已滑出窗口的在途预加载请求
            val staleKeys = activePreloadTargets.keys.filter { it < windowMin || it > windowMax }
            for (k in staleKeys) {
                activePreloadTargets.remove(k)?.let { t ->
                    try { rm.clear(t) } catch (_: Throwable) {}
                }
            }

            for (offset in 1..lookahead) {
                val targetPage = current + offset
                if (targetPage >= pageCount) break
                if (directory?.getPage(targetPage + 1) != null) continue
                val pageUrl = onlineGallery.getPageUrl(targetPage) ?: continue
                try {
                    if (isVertical && offset == 1) {
                        if (!activePreloadTargets.containsKey(targetPage)) {
                            val t = rm.load(pageUrl)
                                .override(screenWidthPx, maxStripHeightPx)
                                .diskCacheStrategy(DiskCacheStrategy.AUTOMATIC)
                                .dontAnimate()
                                .priority(Priority.LOW)
                                .preload()
                            activePreloadTargets[targetPage] = t
                        }
                    } else if (diskPreloadedPages.add(targetPage)) {
                        val t = rm.downloadOnly()
                            .load(pageUrl)
                            .priority(Priority.LOW)
                            .preload()
                        activePreloadTargets[targetPage] = t
                    }
                } catch (_: Throwable) {
                    diskPreloadedPages.remove(targetPage)
                }
            }
        }
    }

    // 离开阅读器时取消全部预加载任务并释放大图内存
    DisposableEffect(gallery.id) {
        onDispose {
            try {
                val rm = Glide.with(appContext)
                for (t in activePreloadTargets.values) {
                    try { rm.clear(t) } catch (_: Throwable) {}
                }
                activePreloadTargets.clear()
                Glide.get(appContext).trimMemory(android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN)
            } catch (_: Throwable) {
            }
        }
    }

    // 零 Bitmap 堆分配获取原始缓存文件（彻底杜绝保存/分享原图 OOM 与二次 JPEG 压缩劣化）
    suspend fun withCurrentImageFile(block: suspend (File, String) -> Boolean): Boolean {
        val current = currentPageIndex
        val pageFile = directory?.getPage(current + 1)
        if (pageFile != null && pageFile.exists()) {
            val ext = pageFile.extension.takeIf { it.isNotBlank() } ?: "jpg"
            return withContext(Dispatchers.IO) { runCatching { block(pageFile, ext) }.getOrDefault(false) }
        }
        val model: Any = (if (!gallery.isLocal) (gallery as? Gallery)?.getPageUrl(current) else null) ?: return false
        val ext = when (model) {
            is Uri -> model.lastPathSegment?.substringAfterLast('.', "")?.takeIf { it.length in 2..4 } ?: "jpg"
            else -> "jpg"
        }
        return withContext(Dispatchers.IO) {
            val rm = try { Glide.with(appContext) } catch (_: Throwable) { null } ?: return@withContext false
            val future = rm.downloadOnly().load(model).submit()
            try {
                val cachedFile = future.get()
                if (cachedFile != null && cachedFile.exists()) {
                    block(cachedFile, ext)
                } else false
            } catch (_: Exception) {
                false
            } finally {
                try { rm.clear(future) } catch (_: Throwable) {}
            }
        }
    }

    val foldingFeature = rememberFoldingFeature()
    val isTabletop = foldingFeature != null &&
        foldingFeature.state == FoldingFeature.State.HALF_OPENED &&
        foldingFeature.orientation == FoldingFeature.Orientation.HORIZONTAL

    // 使用 IgnoringVisibility Insets + displayCutout 锁定 HUD 空间位置，彻底消除系统栏切换时的跳动！
    val topHudInsets = WindowInsets.statusBarsIgnoringVisibility
        .union(WindowInsets.displayCutout.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
    val bottomHudInsets = WindowInsets.navigationBarsIgnoringVisibility
        .union(WindowInsets.displayCutout.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))

    val onToggleHud = remember { { isHudVisible = !isHudVisible } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (isTabletop) {
            val density = LocalDensity.current
            val topHeightDp = with(density) { foldingFeature.bounds.top.toDp() }
            val hingeHeightDp = with(density) { foldingFeature.bounds.height().toDp() }

            Column(modifier = Modifier.fillMaxSize()) {
                ReaderCanvas(
                    gallery = gallery,
                    directory = directory,
                    pageCount = pageCount,
                    isVertical = isVertical,
                    isRtl = isRtl,
                    pagerState = pagerState,
                    listState = listState,
                    pageAngles = pageAngles,
                    screenWidthPx = screenWidthPx,
                    maxStripHeightPx = maxStripHeightPx,
                    onTapLeftEdge = { if (Global.isButtonChangePage()) stepPage(false) else onToggleHud() },
                    onTapRightEdge = { if (Global.isButtonChangePage()) stepPage(true) else onToggleHud() },
                    onTapCenter = onToggleHud,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(topHeightDp.coerceAtLeast(180.dp))
                )
                Spacer(Modifier.height(hingeHeightDp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.surface)
                        .navigationBarsPadding()
                        .padding(MdSpacing.md),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    ReaderTopCapsule(
                        title = gallery.title,
                        onBack = onBack,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ReaderBottomDock(
                        currentPageIndex = currentPageIndex,
                        sliderDragPage = sliderDragPage,
                        pageCount = pageCount,
                        directionMode = directionMode,
                        canSave = Global.hasStoragePermission(appContext),
                        onSliderChange = { sliderDragPage = it },
                        onSliderFinished = { target ->
                            sliderDragPage = null
                            jumpToPage(target, animated = false)
                        },
                        onStepLeft = { stepPage(false) },
                        onStepRight = { stepPage(true) },
                        onOpenJumpDialog = { showJumpDialog = true },
                        onCycleDirection = ::cycleDirectionMode,
                        onRotate = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val p = currentPageIndex
                            pageAngles[p] = ((pageAngles[p] ?: 0) + 270) % 360
                        },
                        onBookmark = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val pageToSave = currentPageIndex + 1
                            ReaderIoScope.launch { Queries.ResumeTable.insert(gallery.id, pageToSave) }
                            statusBannerText = context.getString(R.string.bookmark_here)
                        },
                        onSave = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch {
                                val ok = withCurrentImageFile { src, ext ->
                                    val out = File(Global.SCREENFOLDER, "${gallery.id}-${currentPageIndex + 1}.$ext")
                                    Utility.copyFile(src, out)
                                }
                                statusBannerText = context.getString(if (ok) R.string.save_page else R.string.failed)
                            }
                        },
                        onShare = {
                            if (gallery.id <= 0) {
                                scope.launch {
                                    val ok = withCurrentImageFile { src, ext -> Utility.sendImageFile(appContext, src, ext, null) }
                                    if (!ok) statusBannerText = context.getString(R.string.send_image_error)
                                }
                            } else {
                                showShareDialog = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            ReaderCanvas(
                gallery = gallery,
                directory = directory,
                pageCount = pageCount,
                isVertical = isVertical,
                isRtl = isRtl,
                pagerState = pagerState,
                listState = listState,
                pageAngles = pageAngles,
                screenWidthPx = screenWidthPx,
                maxStripHeightPx = maxStripHeightPx,
                onTapLeftEdge = { if (Global.isButtonChangePage()) stepPage(false) else onToggleHud() },
                onTapRightEdge = { if (Global.isButtonChangePage()) stepPage(true) else onToggleHud() },
                onTapCenter = onToggleHud,
                modifier = Modifier.fillMaxSize()
            )

            // 顶部悬浮胶囊（widthIn 在前，平板居中限宽生效！）
            AnimatedVisibility(
                visible = isHudVisible,
                enter = slideInVertically(NClientMotion.snappySpring(), initialOffsetY = { -it }) + fadeIn(NClientMotion.enterTween()),
                exit = slideOutVertically(NClientMotion.snappySpring(), targetOffsetY = { -it }) + fadeOut(NClientMotion.exitTween()),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(topHudInsets)
                    .padding(horizontal = MdSpacing.sm, vertical = 6.dp)
            ) {
                ReaderTopCapsule(
                    title = gallery.title,
                    onBack = onBack,
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                )
            }

            // 底部悬浮控制岛
            AnimatedVisibility(
                visible = isHudVisible,
                enter = slideInVertically(NClientMotion.snappySpring(), initialOffsetY = { it }) + fadeIn(NClientMotion.enterTween()),
                exit = slideOutVertically(NClientMotion.snappySpring(), targetOffsetY = { it }) + fadeOut(NClientMotion.exitTween()),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(bottomHudInsets)
                    .padding(horizontal = MdSpacing.sm, vertical = 6.dp)
            ) {
                ReaderBottomDock(
                    currentPageIndex = currentPageIndex,
                    sliderDragPage = sliderDragPage,
                    pageCount = pageCount,
                    directionMode = directionMode,
                    canSave = Global.hasStoragePermission(appContext),
                    onSliderChange = { sliderDragPage = it },
                    onSliderFinished = { target ->
                        sliderDragPage = null
                        jumpToPage(target, animated = false)
                    },
                    onStepLeft = { stepPage(false) },
                    onStepRight = { stepPage(true) },
                    onOpenJumpDialog = { showJumpDialog = true },
                    onCycleDirection = ::cycleDirectionMode,
                    onRotate = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val p = currentPageIndex
                        pageAngles[p] = ((pageAngles[p] ?: 0) + 270) % 360
                    },
                    onBookmark = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val pageToSave = currentPageIndex + 1
                        ReaderIoScope.launch { Queries.ResumeTable.insert(gallery.id, pageToSave) }
                        statusBannerText = context.getString(R.string.bookmark_here)
                    },
                    onSave = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        scope.launch {
                            val ok = withCurrentImageFile { src, ext ->
                                val out = File(Global.SCREENFOLDER, "${gallery.id}-${currentPageIndex + 1}.$ext")
                                Utility.copyFile(src, out)
                            }
                            statusBannerText = context.getString(if (ok) R.string.save_page else R.string.failed)
                        }
                    },
                    onShare = {
                        if (gallery.id <= 0) {
                            scope.launch {
                                val ok = withCurrentImageFile { src, ext -> Utility.sendImageFile(appContext, src, ext, null) }
                                if (!ok) statusBannerText = context.getString(R.string.send_image_error)
                            }
                        } else {
                            showShareDialog = true
                        }
                    },
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                )
            }

            // 悬浮状态反馈胶囊
            AnimatedVisibility(
                visible = statusBannerText != null,
                enter = slideInVertically(initialOffsetY = { -it / 2 }, animationSpec = NClientMotion.expressiveSpring()) +
                    fadeIn(NClientMotion.quickTween()),
                exit = slideOutVertically(targetOffsetY = { -it / 2 }) + fadeOut(NClientMotion.quickTween()),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(topHudInsets)
                    .padding(top = 60.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.92f),
                    shadowElevation = 6.dp
                ) {
                    Text(
                        text = statusBannerText.orEmpty(),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.inverseOnSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            // 拖动进度条时居中页码预览气泡
            AnimatedVisibility(
                visible = sliderDragPage != null,
                enter = scaleIn(initialScale = 0.85f, animationSpec = NClientMotion.expressiveSpring()) + fadeIn(NClientMotion.quickTween()),
                exit = scaleOut(targetScale = 0.9f) + fadeOut(NClientMotion.quickTween()),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = stringResource(R.string.page_format, (sliderDragPage ?: currentPageIndex) + 1, pageCount),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                    )
                }
            }

            // 沉浸阅读最右下角轻量页码角标（贴合屏幕最右下角，仅避让屏幕挖孔/异形区）
            AnimatedVisibility(
                visible = !isHudVisible,
                enter = fadeIn(NClientMotion.quickTween()),
                exit = fadeOut(NClientMotion.quickTween()),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Bottom + WindowInsetsSides.End))
                    .padding(end = 8.dp, bottom = 6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.56f),
                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.18f))
                ) {
                    Text(
                        text = stringResource(R.string.page_format, currentPageIndex + 1, pageCount),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }

    if (showJumpDialog) {
        PageJumpDialog(
            title = stringResource(R.string.change_page),
            initialValue = currentPageIndex + 1,
            minValue = 1,
            maxValue = pageCount,
            onConfirm = { target ->
                showJumpDialog = false
                jumpToPage(target - 1, animated = false)
            },
            onDismiss = { showJumpDialog = false }
        )
    }

    // 修正分享确认框：点击空白/返回键仅关闭弹窗，不再误发图片！
    if (showShareDialog) {
        AlertDialog(
            onDismissRequest = { showShareDialog = false },
            icon = { Icon(Icons.Rounded.Share, contentDescription = null) },
            title = { Text(stringResource(R.string.send_with_title)) },
            text = { Text(stringResource(R.string.caption_send_with_title)) },
            confirmButton = {
                FilledTonalButton(
                    onClick = {
                        showShareDialog = false
                        scope.launch {
                            val ok = withCurrentImageFile { src, ext ->
                                Utility.sendImageFile(appContext, src, ext, gallery.sharePageUrl(currentPageIndex))
                            }
                            if (!ok) statusBannerText = context.getString(R.string.send_image_error)
                        }
                    }
                ) {
                    Text(stringResource(R.string.yes))
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            showShareDialog = false
                            scope.launch {
                                val ok = withCurrentImageFile { src, ext -> Utility.sendImageFile(appContext, src, ext, null) }
                                if (!ok) statusBannerText = context.getString(R.string.send_image_error)
                            }
                        }
                    ) {
                        Text(stringResource(R.string.no))
                    }
                    TextButton(onClick = { showShareDialog = false }) {
                        Text(stringResource(android.R.string.cancel))
                    }
                }
            }
        )
    }
}

@Composable
private fun ReaderCanvas(
    gallery: GenericGallery,
    directory: GalleryFolder?,
    pageCount: Int,
    isVertical: Boolean,
    isRtl: Boolean,
    pagerState: PagerState,
    listState: LazyListState,
    pageAngles: Map<Int, Int>,
    screenWidthPx: Int,
    maxStripHeightPx: Int,
    onTapLeftEdge: () -> Unit,
    onTapRightEdge: () -> Unit,
    onTapCenter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val onlineGallery = gallery as? Gallery
    if (isVertical) {
        ReaderWebtoonCanvas(
            gallery = gallery,
            onlineGallery = onlineGallery,
            directory = directory,
            pageCount = pageCount,
            listState = listState,
            pageAngles = pageAngles,
            screenWidthPx = screenWidthPx,
            maxStripHeightPx = maxStripHeightPx,
            onTapTop = onTapLeftEdge,
            onTapBottom = onTapRightEdge,
            onTapCenter = onTapCenter,
            modifier = modifier
        )
    } else {
        HorizontalPager(
            state = pagerState,
            reverseLayout = isRtl,
            beyondViewportPageCount = 1,
            modifier = modifier
        ) { pageIndex ->
            val angle = pageAngles[pageIndex] ?: 0
            val pageFile = directory?.getPage(pageIndex + 1)
            val fullUrl = if (gallery.isLocal) null else onlineGallery?.getPageUrl(pageIndex)
            val thumbUrl = if (gallery.isLocal) null else onlineGallery?.getLowPage(pageIndex)
            ReaderSubsampledPage(
                fullUrl = fullUrl,
                thumbUrl = thumbUrl,
                pageFile = pageFile,
                angle = angle,
                onTapLeftEdge = onTapLeftEdge,
                onTapRightEdge = onTapRightEdge,
                onTapCenter = onTapCenter,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * 纯 Compose 子采样高清缩放单页（基于 Telephoto ZoomableGlideImage）：
 * - 自动按视口分块渲染高分辨率漫画原图，8x 放大依然锐利清晰且不爆内存
 * - 与 HorizontalPager 原生协作，边缘滑动无缝翻页，彻底消除 PhotoView 锁页卡顿
 * - 全区域响应点击（包括黑边、加载中、加载失败态），轻触即唤出/隐藏 HUD
 * - 缩略图渐进加载 + 居中加载圈 + MD3 失败重试按钮
 */
@Composable
private fun ReaderSubsampledPage(
    fullUrl: Uri?,
    thumbUrl: Uri?,
    pageFile: PageFile?,
    angle: Int,
    onTapLeftEdge: () -> Unit,
    onTapRightEdge: () -> Unit,
    onTapCenter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val model: Any? = remember(pageFile, fullUrl) {
        when {
            pageFile != null -> pageFile as File
            fullUrl != null && Global.getDownloadPolicy() != Global.DataUsageType.NONE -> fullUrl
            else -> null
        }
    }
    var reloadNonce by remember(model) { mutableIntStateOf(0) }
    var loadFailed by remember(model, angle, reloadNonce) { mutableStateOf(false) }

    val zoomableState = rememberZoomableState(
        zoomSpec = ZoomSpec(maxZoomFactor = MAX_PHOTO_SCALE)
    )
    val imageState = rememberZoomableImageState(zoomableState = zoomableState)

    // 切换页面后如果缩放状态残留，重置到 1x
    LaunchedEffect(model) {
        zoomableState.resetZoom(animationSpec = androidx.compose.animation.core.snap())
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        val viewportWidthPx = constraints.maxWidth.coerceAtLeast(1).toFloat()

        val handleTap: (Float) -> Unit = remember(viewportWidthPx, onTapLeftEdge, onTapRightEdge, onTapCenter) {
            { xPx ->
                val relX = xPx / viewportWidthPx
                when {
                    relX < CHANGE_PAGE_THRESHOLD -> onTapLeftEdge()
                    relX > 1f - CHANGE_PAGE_THRESHOLD -> onTapRightEdge()
                    else -> onTapCenter()
                }
            }
        }

        if (model == null || loadFailed) {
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
                        tint = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(40.dp)
                    )
                    if (model != null) {
                        FilledTonalButton(
                            onClick = {
                                loadFailed = false
                                reloadNonce++
                            },
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(stringResource(R.string.retry))
                        }
                    }
                }
            }
        } else {
            val effectiveModel = remember(model, reloadNonce, angle) { model }
            ZoomableGlideImage(
                model = effectiveModel,
                contentDescription = null,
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
                if (angle != 0) {
                    rb = rb.transform(Rotate(angle))
                }
                if (thumbUrl != null && thumbUrl != fullUrl && pageFile == null) {
                    rb = rb.thumbnail(requestBuilder.clone().load(thumbUrl))
                }
                rb
            }

            if (!imageState.isImageDisplayed && !loadFailed) {
                CircularProgressIndicator(
                    modifier = Modifier.size(34.dp),
                    strokeWidth = 3.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

/**
 * 丝滑条漫（Vertical Webtoon）连续滚动容器：
 * - 使用 PointerEventPass.Initial 在 LazyColumn 抢手势前截获双指缩放
 * - 同步动画化 scale 与 offset（双击按落点缩放、复位完全同频无横跳）
 * - 预读取 API v2 提供的精确页面宽高比，彻底消除加载完跳动
 */
@Composable
private fun ReaderWebtoonCanvas(
    gallery: GenericGallery,
    onlineGallery: Gallery?,
    directory: GalleryFolder?,
    pageCount: Int,
    listState: LazyListState,
    pageAngles: Map<Int, Int>,
    screenWidthPx: Int,
    maxStripHeightPx: Int,
    onTapTop: () -> Unit,
    onTapBottom: () -> Unit,
    onTapCenter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    // Direct float states during pinch/pan = 0 coroutine allocations per pointer frame; Animatable used only for double-tap spring!
    var liveScale by remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    var liveOffsetX by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var zoomAnimJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    do {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val pressedCount = event.changes.count { it.pressed }
                        if (pressedCount >= 2) {
                            zoomAnimJob?.cancel()
                            val zoomChange = event.calculateZoom()
                            val pan = event.calculatePan()
                            val curScale = liveScale
                            val nextScale = (curScale * zoomChange).coerceIn(1f, 3.5f)
                            val maxOffsetX = (size.width * (nextScale - 1f)) / 2f
                            val centroid = event.calculateCentroid(useCurrent = true)
                            val focalShift = if (nextScale > 1.01f && curScale > 0f) {
                                (centroid.x - size.width / 2f) * (1f - nextScale / curScale)
                            } else 0f
                            liveScale = nextScale
                            liveOffsetX = if (nextScale <= 1.02f) 0f
                            else (liveOffsetX + pan.x + focalShift).coerceIn(-maxOffsetX, maxOffsetX)
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        } else if (pressedCount == 1 && liveScale > 1.05f) {
                            val pan = event.calculatePan()
                            if (abs(pan.x) > abs(pan.y) * 1.15f) {
                                zoomAnimJob?.cancel()
                                val maxOffsetX = (size.width * (liveScale - 1f)) / 2f
                                liveOffsetX = (liveOffsetX + pan.x).coerceIn(-maxOffsetX, maxOffsetX)
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .pointerInput(onTapTop, onTapBottom, onTapCenter) {
                detectTapGestures(
                    onDoubleTap = { tapPos ->
                        zoomAnimJob?.cancel()
                        zoomAnimJob = scope.launch {
                            val startScale = liveScale
                            val startOffsetX = liveOffsetX
                            val targetScale = if (startScale > 1.15f) 1f else 2.2f
                            val maxOffsetX = (size.width * (targetScale - 1f)) / 2f
                            val targetOffsetX = if (targetScale <= 1f) 0f
                            else ((size.width / 2f - tapPos.x) * (targetScale - 1f)).coerceIn(-maxOffsetX, maxOffsetX)
                            val anim = Animatable(0f)
                            anim.animateTo(1f, NClientMotion.snappySpring()) {
                                liveScale = startScale + (targetScale - startScale) * value
                                liveOffsetX = startOffsetX + (targetOffsetX - startOffsetX) * value
                            }
                        }
                    },
                    onTap = { pos ->
                        if (Global.isButtonChangePage()) {
                            val h = size.height
                            when {
                                pos.y < h * 0.25f -> onTapTop()
                                pos.y > h * 0.75f -> onTapBottom()
                                else -> onTapCenter()
                            }
                        } else {
                            onTapCenter()
                        }
                    }
                )
            }
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(0.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = liveScale
                    scaleY = liveScale
                    translationX = liveOffsetX
                }
        ) {
            items(
                count = pageCount,
                key = { idx -> "wt_${gallery.id}_$idx" },
                contentType = { "webtoon_page" }
            ) { pageIndex ->
                val angle = pageAngles[pageIndex] ?: 0
                val pageFile = directory?.getPage(pageIndex + 1)
                val url: Uri? = if (gallery.isLocal) null else onlineGallery?.getPageUrl(pageIndex)
                val knownRatio = remember(gallery.id, pageIndex, angle) {
                    val pages = onlineGallery?.galleryData?.pages
                    val p = if (pages != null && pageIndex < pages.size) pages[pageIndex] else null
                    val pw = p?.width ?: 0
                    val ph = p?.height ?: 0
                    if (pw > 0 && ph > 0) {
                        val raw = if (angle % 180 != 0) ph.toFloat() / pw.toFloat() else pw.toFloat() / ph.toFloat()
                        raw.coerceIn(0.12f, 3.0f)
                    } else null
                }
                WebtoonStripPage(
                    url = url,
                    pageFile = pageFile,
                    angle = angle,
                    knownAspectRatio = knownRatio,
                    screenWidthPx = screenWidthPx,
                    maxStripHeightPx = maxStripHeightPx
                )
            }
        }
    }
}

@Composable
private fun WebtoonStripPage(
    url: Uri?,
    pageFile: PageFile?,
    angle: Int,
    knownAspectRatio: Float?,
    screenWidthPx: Int,
    maxStripHeightPx: Int
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }

    val model: Any? = remember(pageFile, url) {
        when {
            pageFile != null -> pageFile as File
            url != null && Global.getDownloadPolicy() != Global.DataUsageType.NONE -> url
            else -> null
        }
    }

    var aspectRatio by remember(model, angle, knownAspectRatio) {
        mutableFloatStateOf(knownAspectRatio ?: CoverAspectRatioCache.get("wt_${model}_$angle") ?: 0.70f)
    }
    var loadedDrawable by remember(model, angle) { mutableStateOf<Drawable?>(null) }
    var loadFailed by remember(model, angle) { mutableStateOf(false) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    DisposableEffect(appContext, model, angle, reloadNonce) {
        if (model == null) {
            loadFailed = true
            return@DisposableEffect onDispose {}
        }
        loadFailed = false
        val rm = try { Glide.with(appContext) } catch (_: Throwable) { null }
        if (rm == null) {
            loadFailed = true
            return@DisposableEffect onDispose {}
        }

        var activeGif: GifDrawable? = null
        val target = object : CustomTarget<Drawable>() {
            override fun onResourceReady(resource: Drawable, transition: Transition<in Drawable>?) {
                val w = resource.intrinsicWidth
                val h = resource.intrinsicHeight
                if (w > 0 && h > 0) {
                    val natural = (w.toFloat() / h.toFloat()).coerceIn(0.12f, 3.0f)
                    CoverAspectRatioCache.put("wt_${model}_$angle", natural)
                    if (abs(natural - aspectRatio) > 0.02f) {
                        aspectRatio = natural
                    }
                }
                if (resource is GifDrawable) {
                    activeGif = resource
                    resource.start()
                } else if (resource is AndroidAnimatable) {
                    resource.start()
                }
                loadedDrawable = resource
                loadFailed = false
            }

            override fun onLoadFailed(errorDrawable: Drawable?) {
                loadFailed = true
            }

            override fun onLoadCleared(placeholder: Drawable?) {
                activeGif?.stop()
                activeGif = null
                loadedDrawable = null
            }
        }

        var builder = rm.load(model)
            .override(screenWidthPx, maxStripHeightPx)
            .diskCacheStrategy(DiskCacheStrategy.AUTOMATIC)
            .priority(Priority.HIGH)
            .dontAnimate()

        if (angle != 0) {
            builder = builder.transform(Rotate(angle))
        }
        builder.into(target)

        onDispose {
            activeGif?.stop()
            activeGif = null
            try { rm.clear(target) } catch (_: Throwable) {}
        }
    }

    Box(
        modifier = Modifier
            .widthIn(max = 860.dp)
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        val drawable = loadedDrawable
        when {
            loadFailed -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.clickable { reloadNonce++ }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BrokenImage,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = stringResource(R.string.retry),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.75f)
                    )
                }
            }
            drawable == null -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            drawable is GifDrawable -> {
                AndroidView(
                    factory = { ctx ->
                        android.widget.ImageView(ctx).apply {
                            scaleType = android.widget.ImageView.ScaleType.FIT_XY
                        }
                    },
                    update = { iv ->
                        iv.setImageDrawable(drawable)
                        drawable.start()
                    },
                    onRelease = { iv ->
                        iv.setImageDrawable(null)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                val bmp = remember(drawable) {
                    when (drawable) {
                        is BitmapDrawable -> drawable.bitmap.asImageBitmap()
                        else -> drawable.toBitmap(
                            width = drawable.intrinsicWidth.coerceAtLeast(1),
                            height = drawable.intrinsicHeight.coerceAtLeast(1)
                        ).asImageBitmap()
                    }
                }
                Image(
                    bitmap = bmp,
                    contentDescription = null,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
