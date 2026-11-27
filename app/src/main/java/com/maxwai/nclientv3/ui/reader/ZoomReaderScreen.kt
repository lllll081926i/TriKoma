package com.maxwai.nclientv3.ui.reader

import android.app.Activity
import android.content.Context
import android.graphics.drawable.Animatable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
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
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.West
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import com.bumptech.glide.request.target.ImageViewTarget
import com.bumptech.glide.request.target.Target
import com.bumptech.glide.request.transition.Transition
import com.maxwai.nclientv3.R
import com.maxwai.nclientv3.api.components.Gallery
import com.maxwai.nclientv3.api.components.GenericGallery
import com.maxwai.nclientv3.async.database.Queries
import com.maxwai.nclientv3.files.GalleryFolder
import com.maxwai.nclientv3.files.PageFile
import com.maxwai.nclientv3.github.chrisbanes.photoview.PhotoView
import com.maxwai.nclientv3.settings.Global
import com.maxwai.nclientv3.ui.components.CoverAspectRatioCache
import com.maxwai.nclientv3.ui.components.Md3ConfirmDialog
import com.maxwai.nclientv3.ui.components.PageJumpDialog
import com.maxwai.nclientv3.ui.components.rememberFoldingFeature
import com.maxwai.nclientv3.ui.theme.MdSpacing
import com.maxwai.nclientv3.ui.theme.NClientMotion
import com.maxwai.nclientv3.utility.Utility
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

private const val MAX_PHOTO_SCALE = 8f
private const val CHANGE_PAGE_THRESHOLD = 0.2f
private const val SCROLL_TYPE_KEY = "zoomScrollType"

private enum class ReaderDirectionMode {
    LTR, RTL, VERTICAL
}

@OptIn(ExperimentalMaterial3Api::class)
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
    val view = LocalView.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("Settings", Context.MODE_PRIVATE) }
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
    var isHudVisible by rememberSaveable { mutableStateOf(true) }
    var pagerScrollEnabled by remember { mutableStateOf(true) }
    val pageAngles = remember { mutableStateMapOf<Int, Int>() }
    var showJumpDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var sliderDragPage by remember { mutableStateOf<Int?>(null) }
    var statusBannerText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(statusBannerText) {
        if (statusBannerText != null) {
            kotlinx.coroutines.delay(1600)
            statusBannerText = null
        }
    }

    val isRtl = directionMode == ReaderDirectionMode.RTL
    val isVertical = directionMode == ReaderDirectionMode.VERTICAL
    val isLightThemeSurface = MaterialTheme.colorScheme.surfaceContainerHigh.luminance() > 0.5f

    // 退出阅读器时自动记录最后阅读页码（第 1 页不覆写，离开任意后续页均保存）
    DisposableEffect(gallery.id) {
        onDispose {
            if (gallery.id > 0 && currentPageIndex > 0) {
                val savedPage = currentPageIndex + 1
                kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                    Queries.ResumeTable.insert(gallery.id, savedPage)
                }
            }
        }
    }

    // 阅读时保持屏幕常亮（与设置项同步，支持单 Activity Nav3 路由）
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val keepOn = Global.isLockScreen()
        if (window != null && keepOn) {
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (window != null && keepOn) {
                window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    DisposableEffect(isHudVisible, isLightThemeSurface, view) {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.isAppearanceLightStatusBars = isHudVisible && isLightThemeSurface
            controller.isAppearanceLightNavigationBars = isHudVisible && isLightThemeSurface
            if (isHudVisible) {
                controller.show(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = isLightThemeSurface
                controller.isAppearanceLightNavigationBars = isLightThemeSurface
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Keep currentPageIndex synced from whichever reader container is active
    LaunchedEffect(isVertical, pagerState) {
        if (!isVertical) {
            snapshotFlow { pagerState.currentPage }.collect { page ->
                currentPageIndex = page
                pagerScrollEnabled = true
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

    fun stepPage(forward: Boolean) {
        val logicalNext = if (isRtl && !isVertical) !forward else forward
        if (isVertical) {
            // 竖滑模式下平滑惯性滚动 85% 视口高度，避免瞬移跳变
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

    fun cycleDirectionMode() {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val prevPage = currentPageIndex
        val next = when (directionMode) {
            ReaderDirectionMode.LTR -> ReaderDirectionMode.RTL
            ReaderDirectionMode.RTL -> ReaderDirectionMode.VERTICAL
            ReaderDirectionMode.VERTICAL -> ReaderDirectionMode.LTR
        }
        directionMode = next
        prefs.edit()
            .putInt(SCROLL_TYPE_KEY, if (next == ReaderDirectionMode.VERTICAL) 1 else 0)
            .putBoolean(rtlKey, next == ReaderDirectionMode.RTL)
            .apply()
        Global.initFromShared(context)
        val toastRes = when (next) {
            ReaderDirectionMode.LTR -> R.string.reader_mode_ltr
            ReaderDirectionMode.RTL -> R.string.reader_mode_rtl
            ReaderDirectionMode.VERTICAL -> R.string.reader_mode_vertical
        }
        statusBannerText = context.getString(R.string.change_scroll_type) + ": " + context.getString(toastRes)
        scope.launch {
            if (next == ReaderDirectionMode.VERTICAL) {
                listState.scrollToItem(prevPage.coerceIn(0, pageCount - 1))
            } else {
                pagerState.scrollToPage(prevPage.coerceIn(0, pageCount - 1))
            }
        }
    }

    LaunchedEffect(externalPageDeltaTrigger) {
        val (delta, timestamp) = externalPageDeltaTrigger
        if (timestamp > 0L && delta != 0) {
            stepPage(delta > 0)
        }
    }

    // Forward lookahead preloading driven by Settings ("offscreen_limit", clamped to memory-safe bounds)
    val appContext = remember(context) { context.applicationContext }
    val screenWidthPx = remember(context) {
        context.resources.displayMetrics.widthPixels.coerceIn(720, 1440)
    }
    val maxPageDecodePx = remember(context) {
        val dm = context.resources.displayMetrics
        maxOf(dm.widthPixels, dm.heightPixels).coerceIn(1280, 2048)
    }
    val preloadedPages = remember(gallery.id, isVertical) { HashSet<Int>() }
    LaunchedEffect(currentPageIndex, gallery.id, isVertical) {
        if (gallery.isLocal || Global.getDownloadPolicy() == Global.DataUsageType.NONE) return@LaunchedEffect
        val onlineGallery = gallery as? Gallery ?: return@LaunchedEffect
        val lookahead = Global.getOffscreenLimit().coerceIn(1, 8)
        val current = currentPageIndex
        withContext(Dispatchers.IO) {
            val rm = try { Glide.with(appContext) } catch (_: Throwable) { null } ?: return@withContext
            for (offset in 1..lookahead) {
                val targetPage = current + offset
                if (targetPage >= pageCount) break
                if (!preloadedPages.add(targetPage)) continue
                val localExists = directory?.getPage(targetPage + 1)?.exists() == true
                if (!localExists) {
                    val pageUrl = onlineGallery.getPageUrl(targetPage) ?: continue
                    try {
                        val req = rm.load(pageUrl).apply(
                            RequestOptions()
                                .priority(Priority.LOW)
                                .diskCacheStrategy(DiskCacheStrategy.AUTOMATIC)
                        )
                        if (isVertical) {
                            req.override(screenWidthPx, maxPageDecodePx).preload()
                        } else {
                            req.override(maxPageDecodePx, maxPageDecodePx).preload()
                        }
                    } catch (_: Throwable) {
                        preloadedPages.remove(targetPage)
                    }
                }
            }
        }
    }

    // 离开阅读器时释放当前活跃的大图缓存压力，确保回到列表后内存快速回落
    DisposableEffect(gallery.id) {
        onDispose {
            try {
                Glide.get(appContext).trimMemory(android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE)
            } catch (_: Throwable) {
            }
        }
    }

    val foldingFeature = rememberFoldingFeature()
    val isTabletop = foldingFeature != null &&
        foldingFeature.state == FoldingFeature.State.HALF_OPENED &&
        foldingFeature.orientation == FoldingFeature.Orientation.HORIZONTAL

    // Webtoon seamless continuous zoom + pan state (used ONLY in VERTICAL mode)
    var webtoonScale by remember { mutableFloatStateOf(1f) }
    var webtoonOffsetX by remember { mutableFloatStateOf(0f) }

    val pageContent: @Composable (Modifier) -> Unit = { contentMod ->
        if (isVertical) {
            // Seamless Webtoon / 条漫 continuous vertical scroll (0dp gap, full width, natural stitched aspect ratio)
            val animatedScale by animateFloatAsState(
                targetValue = webtoonScale,
                animationSpec = NClientMotion.snappySpring(),
                label = "webtoonScale"
            )
            Box(
                modifier = contentMod
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val event = awaitPointerEvent()
                                val pressedCount = event.changes.count { it.pressed }
                                if (pressedCount >= 2) {
                                    val zoomChange = event.calculateZoom()
                                    val pan = event.calculatePan()
                                    val nextScale = (webtoonScale * zoomChange).coerceIn(1f, 3.5f)
                                    webtoonScale = nextScale
                                    val maxOffsetX = (size.width * (nextScale - 1f)) / 2f
                                    webtoonOffsetX = if (nextScale <= 1.02f) 0f
                                    else (webtoonOffsetX + pan.x).coerceIn(-maxOffsetX, maxOffsetX)
                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                } else if (pressedCount == 1 && webtoonScale > 1.05f) {
                                    val pan = event.calculatePan()
                                    if (abs(pan.x) > abs(pan.y) * 1.1f) {
                                        val maxOffsetX = (size.width * (webtoonScale - 1f)) / 2f
                                        webtoonOffsetX = (webtoonOffsetX + pan.x).coerceIn(-maxOffsetX, maxOffsetX)
                                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    }
                    .pointerInput(pageCount) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (webtoonScale > 1.15f) {
                                    webtoonScale = 1f
                                    webtoonOffsetX = 0f
                                } else {
                                    webtoonScale = 2f
                                }
                            },
                            onTap = { pos ->
                                if (Global.isButtonChangePage()) {
                                    val h = size.height
                                    when {
                                        pos.y < h * 0.25f -> stepPage(false)
                                        pos.y > h * 0.75f -> stepPage(true)
                                        else -> isHudVisible = !isHudVisible
                                    }
                                } else {
                                    isHudVisible = !isHudVisible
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
                            scaleX = animatedScale
                            scaleY = animatedScale
                            translationX = webtoonOffsetX
                        }
                ) {
                    items(
                        count = pageCount,
                        key = { idx -> "wt_${gallery.id}_$idx" },
                        contentType = { "webtoon_page" }
                    ) { pageIndex ->
                        val angle = pageAngles[pageIndex] ?: 0
                        val pageFile = directory?.getPage(pageIndex + 1)
                        val url: Uri? = if (gallery.isLocal) null else (gallery as? Gallery)?.getPageUrl(pageIndex)
                        WebtoonStripPage(
                            url = url,
                            pageFile = pageFile,
                            angle = angle,
                            isCurrentPage = abs(pageIndex - currentPageIndex) <= 1
                        )
                    }
                }
            }
        } else {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = pagerScrollEnabled,
                reverseLayout = isRtl,
                beyondViewportPageCount = 1,
                modifier = contentMod
            ) { pageIndex ->
                val angle = pageAngles[pageIndex] ?: 0
                val pageFile = directory?.getPage(pageIndex + 1)
                val url: Uri? = if (gallery.isLocal) null else (gallery as? Gallery)?.getPageUrl(pageIndex)
                val isCurrent = pageIndex == pagerState.currentPage
                ReaderPhotoPage(
                    url = url,
                    pageFile = pageFile,
                    angle = angle,
                    isCurrentPage = isCurrent,
                    onTapLeftEdge = {
                        if (Global.isButtonChangePage()) stepPage(false) else isHudVisible = !isHudVisible
                    },
                    onTapRightEdge = {
                        if (Global.isButtonChangePage()) stepPage(true) else isHudVisible = !isHudVisible
                    },
                    onTapCenter = { isHudVisible = !isHudVisible },
                    onZoomChanged = { zoom ->
                        if (isCurrent) {
                            pagerScrollEnabled = zoom < 1.1f
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    suspend fun loadCurrentDrawable(): Drawable? {
        val current = currentPageIndex
        val pageFile = directory?.getPage(current + 1)?.takeIf { it.exists() }
        val model: Any? = pageFile ?: if (!gallery.isLocal) (gallery as? Gallery)?.getPageUrl(current) else null
        if (model == null) return null
        return withContext(Dispatchers.IO) {
            try {
                Glide.with(context).asDrawable().load(model).submit().get()
            } catch (_: Exception) {
                null
            }
        }
    }

    // Native MD3 Opaque Floating Top Capsule Bar (matches app theme cleanly)
    val topActionsBar: @Composable (Modifier) -> Unit = { topMod ->
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 4.dp,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
            modifier = topMod
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.prev),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = gallery.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                )
            }
        }
    }

    // Native MD3 Opaque Compact Floating Bottom Island Dock (Progress Slider + Direct Icon Controls)
    val controlsBar: @Composable (Modifier) -> Unit = { barMod ->
        val displayPage = (sliderDragPage ?: currentPageIndex) + 1
        val canSave = Global.hasStoragePermission(context)
        val dirIcon = when (directionMode) {
            ReaderDirectionMode.LTR -> Icons.Rounded.East
            ReaderDirectionMode.RTL -> Icons.Rounded.West
            ReaderDirectionMode.VERTICAL -> Icons.Rounded.SwapVert
        }
        val dirLabel = stringResource(
            when (directionMode) {
                ReaderDirectionMode.LTR -> R.string.reader_mode_ltr
                ReaderDirectionMode.RTL -> R.string.reader_mode_rtl
                ReaderDirectionMode.VERTICAL -> R.string.reader_mode_vertical
            }
        )

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 4.dp,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
            modifier = barMod
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                // Row 1: Slim Progress Slider + Page Jump Pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = { stepPage(false) },
                        enabled = currentPageIndex > 0 || isVertical,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.prev_page),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (pageCount > 1) {
                        Slider(
                            value = (sliderDragPage ?: currentPageIndex).toFloat(),
                            onValueChange = { sliderDragPage = it.roundToInt().coerceIn(0, pageCount - 1) },
                            onValueChangeFinished = {
                                val target = sliderDragPage ?: currentPageIndex
                                sliderDragPage = null
                                jumpToPage(target, animated = false)
                            },
                            valueRange = 0f..(pageCount - 1).toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.clickable { showJumpDialog = true }
                    ) {
                        Text(
                            text = stringResource(R.string.page_format, displayPage, pageCount),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                        )
                    }

                    IconButton(
                        onClick = { stepPage(true) },
                        enabled = currentPageIndex < pageCount - 1 || isVertical,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.next_page),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Row 2: Compact MD3 1-Tap Action Controls (no vertical text bloat)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = ::cycleDirectionMode,
                        modifier = Modifier.size(32.dp)
                    ) {
                        AnimatedContent(
                            targetState = dirIcon,
                            transitionSpec = {
                                (scaleIn(NClientMotion.expressiveSpring()) + fadeIn()) togetherWith
                                    (scaleOut() + fadeOut())
                            },
                            label = "readerDirIcon"
                        ) { icon ->
                            Icon(
                                imageVector = icon,
                                contentDescription = dirLabel,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val p = currentPageIndex
                            pageAngles[p] = ((pageAngles[p] ?: 0) + 90) % 360
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.RotateLeft,
                            contentDescription = stringResource(R.string.rotate_image),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val pageToSave = currentPageIndex + 1
                            scope.launch(Dispatchers.IO) {
                                Queries.ResumeTable.insert(gallery.id, pageToSave)
                            }
                            statusBannerText = context.getString(R.string.bookmark_here)
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Rounded.BookmarkAdd,
                            contentDescription = stringResource(R.string.bookmark_here),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    if (canSave) {
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                scope.launch {
                                    val d = loadCurrentDrawable()
                                    if (d != null) {
                                        val out = File(Global.SCREENFOLDER, "${gallery.id}-${currentPageIndex + 1}.jpg")
                                        withContext(Dispatchers.IO) { Utility.saveImage(d, out) }
                                        statusBannerText = context.getString(R.string.save_page)
                                    }
                                }
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Save,
                                contentDescription = stringResource(R.string.save_page),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            if (gallery.id <= 0) {
                                scope.launch {
                                    loadCurrentDrawable()?.let { Utility.sendImage(context, it, null) }
                                }
                            } else {
                                showShareDialog = true
                            }
                        },
                        modifier = Modifier.size(32.dp)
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
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (isTabletop && foldingFeature != null) {
            val density = LocalDensity.current
            val topHeightDp = with(density) { foldingFeature.bounds.top.toDp() }
            val hingeHeightDp = with(density) { foldingFeature.bounds.height().toDp() }

            Column(modifier = Modifier.fillMaxSize()) {
                pageContent(
                    Modifier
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
                    topActionsBar(Modifier.fillMaxWidth())
                    controlsBar(Modifier.fillMaxWidth())
                }
            }
        } else {
            pageContent(Modifier.fillMaxSize())

            // Floating MD3 Opaque Top HUD (大屏居中限宽，避免拉伸过宽)
            AnimatedVisibility(
                visible = isHudVisible,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(NClientMotion.enterTween()),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(NClientMotion.exitTween()),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = MdSpacing.sm, vertical = 6.dp)
            ) {
                topActionsBar(Modifier.fillMaxWidth().widthIn(max = 680.dp))
            }

            // Floating MD3 Opaque Bottom Island Dock (大屏居中胶囊)
            AnimatedVisibility(
                visible = isHudVisible,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(NClientMotion.enterTween()),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(NClientMotion.exitTween()),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = MdSpacing.sm, vertical = 6.dp)
            ) {
                controlsBar(Modifier.fillMaxWidth().widthIn(max = 680.dp))
            }

            // MD3 轻量悬浮反馈胶囊（替代原生 Toast，动画丝滑贴合阅读器视觉）
            AnimatedVisibility(
                visible = statusBannerText != null,
                enter = slideInVertically(initialOffsetY = { -it / 2 }, animationSpec = NClientMotion.expressiveSpring()) +
                    fadeIn(NClientMotion.quickTween()),
                exit = slideOutVertically(targetOffsetY = { -it / 2 }) + fadeOut(NClientMotion.quickTween()),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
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

            // 拖动进度条时在屏幕上居中弹出实时页码预览气泡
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

            // Subtle corner page counter when HUD is hidden
            AnimatedVisibility(
                visible = !isHudVisible,
                enter = fadeIn(NClientMotion.quickTween()),
                exit = fadeOut(NClientMotion.quickTween()),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(MdSpacing.md)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = stringResource(R.string.page_format, currentPageIndex + 1, pageCount),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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

    if (showShareDialog) {
        Md3ConfirmDialog(
            title = stringResource(R.string.send_with_title),
            message = stringResource(R.string.caption_send_with_title),
            icon = Icons.Rounded.Share,
            confirmText = stringResource(R.string.yes),
            dismissText = stringResource(R.string.no),
            onConfirm = {
                showShareDialog = false
                scope.launch {
                    loadCurrentDrawable()?.let {
                        Utility.sendImage(context, it, gallery.sharePageUrl(currentPageIndex))
                    }
                }
            },
            onDismiss = {
                showShareDialog = false
                scope.launch {
                    loadCurrentDrawable()?.let { Utility.sendImage(context, it, null) }
                }
            }
        )
    }
}

/**
 * Seamless full-width Webtoon strip page rendered at native aspect ratio with 0dp vertical seams.
 */
@Composable
private fun WebtoonStripPage(
    url: Uri?,
    pageFile: PageFile?,
    angle: Int,
    isCurrentPage: Boolean
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val screenWidthPx = remember(context) {
        context.resources.displayMetrics.widthPixels.coerceIn(720, 1440)
    }
    val maxStripHeightPx = remember(screenWidthPx) { (screenWidthPx * 3).coerceAtMost(4096) }

    val model: Any? = when {
        pageFile != null && pageFile.exists() -> pageFile as File
        url != null && Global.getDownloadPolicy() != Global.DataUsageType.NONE -> url
        else -> null
    }

    var aspectRatio by remember(model, angle) {
        mutableFloatStateOf(CoverAspectRatioCache.get("wt_${model}_$angle") ?: 0.70f)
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
                if (resource is android.graphics.drawable.Animatable) {
                    resource.start()
                }
                loadedDrawable = resource
                loadFailed = false
            }

            override fun onLoadFailed(errorDrawable: Drawable?) {
                loadFailed = true
            }

            override fun onLoadCleared(placeholder: Drawable?) {
                loadedDrawable = null
            }
        }

        var builder = rm.load(model)
            .override(screenWidthPx, maxStripHeightPx)
            .diskCacheStrategy(DiskCacheStrategy.AUTOMATIC)
            .priority(if (isCurrentPage) Priority.IMMEDIATE else Priority.NORMAL)
            .dontAnimate()

        if (angle != 0) {
            builder = builder.transform(Rotate(angle))
        }
        builder.into(target)

        onDispose {
            val prev = loadedDrawable
            if (prev is GifDrawable) prev.stop()
            loadedDrawable = null
            try { rm.clear(target) } catch (_: Throwable) {}
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 860.dp)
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

private class PhotoViewHolder(
    val photoView: PhotoView,
    val retryButton: ImageButton,
    var lastSignature: Triple<Any?, Int, Int>? = null,
    var activeTarget: ImageViewTarget<Drawable>? = null
)

@Composable
private fun ReaderPhotoPage(
    url: Uri?,
    pageFile: PageFile?,
    angle: Int,
    isCurrentPage: Boolean,
    onTapLeftEdge: () -> Unit,
    onTapRightEdge: () -> Unit,
    onTapCenter: () -> Unit,
    onZoomChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    var reloadNonce by remember { mutableIntStateOf(0) }

    AndroidView(
        factory = { ctx ->
            val container = FrameLayout(ctx)
            val photoView = PhotoView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
                maximumScale = MAX_PHOTO_SCALE
                setAllowParentInterceptOnEdge(true)
            }
            val retryButton = ImageButton(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    android.view.Gravity.CENTER
                )
                setImageResource(R.drawable.ic_refresh)
                visibility = View.GONE
                setOnClickListener {
                    reloadNonce++
                }
            }
            container.addView(photoView)
            container.addView(retryButton)
            container.tag = PhotoViewHolder(photoView, retryButton)
            container
        },
        update = { container ->
            val holder = container.tag as PhotoViewHolder
            val photoView = holder.photoView
            val retryButton = holder.retryButton
            photoView.setOnPhotoTapListener { _, x, _ ->
                when {
                    x < CHANGE_PAGE_THRESHOLD -> onTapLeftEdge()
                    x > 1f - CHANGE_PAGE_THRESHOLD -> onTapRightEdge()
                    else -> onTapCenter()
                }
            }
            photoView.setOnScaleChangeListener { _, _, _ ->
                onZoomChanged(photoView.scale)
            }

            val model: Any? = when {
                pageFile != null && pageFile.exists() -> pageFile as File
                url != null && Global.getDownloadPolicy() != Global.DataUsageType.NONE -> url
                else -> null
            }

            val sig = Triple(model, angle, reloadNonce)
            if (holder.lastSignature == sig) {
                return@AndroidView
            }
            holder.lastSignature = sig

            val rm = try { Glide.with(appContext) } catch (_: Throwable) { null }
            if (rm != null && model != null) {
                val priority = if (isCurrentPage) Priority.IMMEDIATE else Priority.NORMAL
                val target = object : ImageViewTarget<Drawable>(photoView) {
                    override fun setResource(resource: Drawable?) {
                        photoView.setImageDrawable(resource)
                    }

                    override fun onLoadStarted(placeholder: Drawable?) {
                        super.onLoadStarted(placeholder)
                        photoView.visibility = View.VISIBLE
                        retryButton.visibility = View.GONE
                    }

                    override fun onLoadFailed(errorDrawable: Drawable?) {
                        super.onLoadFailed(errorDrawable)
                        photoView.visibility = View.GONE
                        retryButton.visibility = View.VISIBLE
                    }

                    override fun onResourceReady(resource: Drawable, transition: Transition<in Drawable>?) {
                        photoView.visibility = View.VISIBLE
                        retryButton.visibility = View.GONE
                        photoView.setImageDrawable(resource)
                        val w = resource.intrinsicWidth
                        val h = resource.intrinsicHeight
                        if (w > 0 && h > 0) {
                            val scale = computeInitialScale(appContext, w, h)
                            photoView.setScale(scale, 0f, 0f, false)
                        }
                        if (resource is Animatable) {
                            (resource as? GifDrawable)?.start()
                        }
                    }
                }
                holder.activeTarget = target
                val dm = appContext.resources.displayMetrics
                val maxDecode = maxOf(dm.widthPixels, dm.heightPixels).coerceIn(1280, 2048)
                val req = rm.load(model)
                    .override(maxDecode, maxDecode)
                    .apply(RequestOptions().fitCenter().priority(priority))
                    .error(R.drawable.ic_refresh)
                    .listener(object : RequestListener<Drawable> {
                        override fun onLoadFailed(e: GlideException?, m: Any?, t: Target<Drawable>, isFirst: Boolean): Boolean = false
                        override fun onResourceReady(r: Drawable, m: Any, t: Target<Drawable>?, ds: DataSource, isFirst: Boolean): Boolean = false
                    })
                (if (angle != 0) req.transform(Rotate(angle)) else req).into(target)
            }
        },
        onRelease = { container ->
            val holder = container.tag as? PhotoViewHolder ?: return@AndroidView
            holder.activeTarget?.let { target ->
                try { Glide.with(appContext).clear(target) } catch (_: Throwable) {}
            }
            holder.activeTarget = null
            holder.lastSignature = null
        },
        modifier = modifier
    )
}

private fun ctxOrApp(context: Context): Context = context

private fun computeInitialScale(context: Context, width: Int, height: Int): Float {
    if (height < width * 2) return Global.getDefaultZoom()
    val metrics = context.resources.displayMetrics
    val ratio = (metrics.widthPixels.toFloat() * height) / (metrics.heightPixels.toFloat() * width)
    val clamped = ratio.coerceAtLeast(Global.getDefaultZoom()).coerceAtMost(MAX_PHOTO_SCALE)
    return floor(clamped)
}
