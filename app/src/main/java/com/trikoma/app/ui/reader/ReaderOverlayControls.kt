package com.trikoma.app.ui.reader

import android.content.Context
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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.East
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.West
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.trikoma.app.R
import com.trikoma.app.settings.Global
import com.trikoma.app.ui.theme.MdSpacing
import com.trikoma.app.ui.theme.NClientMotion
import com.trikoma.app.ui.theme.liquidGlassSurface
import kotlin.math.roundToInt

/**
 * 阅读器画布护眼色彩滤镜（纯 GPU 零解码开销，三站阅读器共用）：
 * - NONE：原色
 * - NIGHT_DIM：夜间柔光压暗（半透明黑层柔和压低黑白纸底刺眼高光）
 * - WARM_PAPER：暖色护眼（浅琥珀柔光过滤蓝光）
 */
enum class ReaderColorFilterMode(val code: Int, val labelRes: Int) {
    NONE(0, R.string.reader_filter_none),
    NIGHT_DIM(1, R.string.reader_filter_night_dim),
    WARM_PAPER(2, R.string.reader_filter_warm);

    companion object {
        private const val KEY = "reader_color_filter_mode"
        fun load(context: Context): ReaderColorFilterMode {
            val v = context.applicationContext
                .getSharedPreferences("Settings", Context.MODE_PRIVATE)
                .getInt(KEY, 0)
            return entries.firstOrNull { it.code == v } ?: NONE
        }

        fun save(context: Context, mode: ReaderColorFilterMode) {
            context.applicationContext
                .getSharedPreferences("Settings", Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY, mode.code)
                .apply()
        }
    }
}

/**
 * 纯 GPU 零开销阅读护眼叠加层（不拦截任何触摸手势，不触发图片重解码）。
 */
@Composable
fun ReaderColorFilterOverlay(
    mode: ReaderColorFilterMode,
    modifier: Modifier = Modifier
) {
    val tint = when (mode) {
        ReaderColorFilterMode.NONE -> Color.Transparent
        ReaderColorFilterMode.NIGHT_DIM -> Color.Black.copy(alpha = 0.28f)
        ReaderColorFilterMode.WARM_PAPER -> Color(0xFFFFB74D).copy(alpha = 0.14f)
    }
    if (tint != Color.Transparent) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(tint)
        )
    }
}

/**
 * 章节无缝衔接过渡卡（用于多章节条漫章尾）：
 * 展示已完成当前话与下一话标题、离线/在线徽标及一键直达按钮。
 */
@Composable
fun ChapterTransitionCard(
    currentChapterTitle: String,
    nextChapterTitle: String,
    nextChapterOffline: Boolean,
    onOpenNextChapter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = MdSpacing.md, vertical = 28.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF1A1C22),
            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.14f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                if (currentChapterTitle.isNotBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.reader_chapter_finished),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.56f)
                        )
                        Text(
                            text = currentChapterTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.reader_chapter_next_up),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (nextChapterOffline) {
                                Color(0xFF2E7D32).copy(alpha = 0.28f)
                            } else {
                                Color.White.copy(alpha = 0.12f)
                            }
                        ) {
                            Text(
                                text = stringResource(
                                    if (nextChapterOffline) R.string.reader_chapter_offline_ready
                                    else R.string.reader_chapter_online
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (nextChapterOffline) Color(0xFFA5D6A7) else Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = nextChapterTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenNextChapter()
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.reader_next_chapter),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * 条漫滚动速度/阻尼档位（三站阅读器共用）：
 * - SLOW (0)：慢速平滑滚动（高阻尼，适合精细看长图）
 * - SMOOTH (1)：柔和滚动（中等阻尼）
 * - NORMAL (2)：标准原生速度
 */
enum class ReaderStripScrollSpeed(val code: Int, val labelRes: Int, val damping: Float, val stepRatio: Float) {
    SLOW(0, R.string.reader_speed_slow, 0.48f, 0.45f),
    SMOOTH(1, R.string.reader_speed_smooth, 0.72f, 0.68f),
    NORMAL(2, R.string.reader_speed_normal, 1.0f, 0.86f);

    companion object {
        private const val KEY = "reader_strip_scroll_speed"
        fun load(context: Context): ReaderStripScrollSpeed {
            val v = context.applicationContext
                .getSharedPreferences("Settings", Context.MODE_PRIVATE)
                .getInt(KEY, NORMAL.code)
            return entries.firstOrNull { it.code == v } ?: NORMAL
        }

        fun save(context: Context, speed: ReaderStripScrollSpeed) {
            context.applicationContext
                .getSharedPreferences("Settings", Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY, speed.code)
                .apply()
        }
    }
}

/**
 * 条漫慢速/柔和滚动阻尼 NestedScrollConnection（零重组、零分配）。
 */
@Composable
fun rememberStripScrollDampingConnection(speed: ReaderStripScrollSpeed): NestedScrollConnection {
    return remember(speed) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (speed == ReaderStripScrollSpeed.NORMAL || available.y == 0f) return Offset.Zero
                return Offset(0f, available.y * (1f - speed.damping))
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (speed == ReaderStripScrollSpeed.NORMAL || available.y == 0f) return Velocity.Zero
                return Velocity(0f, available.y * (1f - speed.damping))
            }
        }
    }
}

/**
 * 全三站共用的阅读器顶部悬浮胶囊（Material 3 统一风格）。
 */
@Composable
fun ReaderTopCapsule(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailingContent: @Composable RowScope.() -> Unit = {}
) {
    val capsuleShape = remember { RoundedCornerShape(24.dp) }
    Box(
        modifier = modifier.liquidGlassSurface(
            shape = capsuleShape,
            blurRadius = 14.dp,
            lensHeight = 10.dp,
            lensAmount = 16.dp,
            chromaticAberration = false,
            isDarkOverlay = true
        )
    ) {
        CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides Color.White) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (subtitle.isNullOrBlank()) 48.dp else 54.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.prev),
                        tint = Color.White
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                trailingContent()
            }
        }
    }
}

/**
 * 全三站共用的阅读器底部悬浮控制坞（进度条、页码胶囊、阅读方向/旋转/书签/保存/分享、可选章节切换）。
 */
@Composable
fun ReaderBottomDock(
    currentPageIndex: Int,
    sliderDragPage: Int?,
    pageCount: Int,
    directionMode: ReaderDirectionMode,
    canSave: Boolean,
    onSliderChange: (Int) -> Unit,
    onSliderFinished: (Int) -> Unit,
    onStepLeft: () -> Unit,
    onStepRight: () -> Unit,
    onOpenJumpDialog: () -> Unit,
    onCycleDirection: () -> Unit,
    onRotate: () -> Unit,
    onBookmark: (() -> Unit)? = null,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onOpenSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    showChapterControls: Boolean = false,
    hasPrevChapter: Boolean = false,
    hasNextChapter: Boolean = false,
    onPrevChapter: (() -> Unit)? = null,
    onNextChapter: (() -> Unit)? = null,
    onOpenChapters: (() -> Unit)? = null
) {
    val haptics = LocalHapticFeedback.current
    val isRtl = directionMode == ReaderDirectionMode.RTL
    val isVertical = directionMode == ReaderDirectionMode.VERTICAL
    val safeCount = pageCount.coerceAtLeast(1)
    val displayPage = (sliderDragPage ?: currentPageIndex).coerceIn(0, safeCount - 1) + 1
    val canStepLeft = when {
        isVertical -> true
        isRtl -> currentPageIndex < safeCount - 1
        else -> currentPageIndex > 0
    }
    val canStepRight = when {
        isVertical -> true
        isRtl -> currentPageIndex > 0
        else -> currentPageIndex < safeCount - 1
    }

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

    val dockShape = remember { RoundedCornerShape(26.dp) }
    Box(
        modifier = modifier.liquidGlassSurface(
            shape = dockShape,
            blurRadius = 14.dp,
            lensHeight = 10.dp,
            lensAmount = 16.dp,
            chromaticAberration = false,
            isDarkOverlay = true
        )
    ) {
        CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides Color.White) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
            // 1. 页码滑动条与快捷翻页行
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onStepLeft()
                    },
                    enabled = canStepLeft,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = stringResource(if (isRtl) R.string.next_page else R.string.prev_page),
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (pageCount > 1) {
                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                    ) {
                        Slider(
                            value = (sliderDragPage ?: currentPageIndex).coerceIn(0, pageCount - 1).toFloat(),
                            onValueChange = { onSliderChange(it.roundToInt().coerceIn(0, pageCount - 1)) },
                            onValueChangeFinished = {
                                onSliderFinished((sliderDragPage ?: currentPageIndex).coerceIn(0, pageCount - 1))
                            },
                            valueRange = 0f..(pageCount - 1).toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color.White,
                                inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier.clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenJumpDialog()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.page_format, displayPage, safeCount),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onStepRight()
                    },
                    enabled = canStepRight,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = stringResource(if (isRtl) R.string.prev_page else R.string.next_page),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // 2. 可选连载章节切换条（仅多章节作品显示）
            if (showChapterControls) {
                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
                val chapterBtnColors = ButtonDefaults.textButtonColors(
                    contentColor = Color.White,
                    disabledContentColor = Color.White.copy(alpha = 0.36f)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        enabled = hasPrevChapter && onPrevChapter != null,
                        onClick = { onPrevChapter?.invoke() },
                        colors = chapterBtnColors,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.reader_prev_chapter),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    if (onOpenChapters != null) {
                        TextButton(
                            onClick = onOpenChapters,
                            colors = chapterBtnColors,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.FormatListBulleted,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = " " + stringResource(R.string.reader_chapters),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    TextButton(
                        enabled = hasNextChapter && onNextChapter != null,
                        onClick = { onNextChapter?.invoke() },
                        colors = chapterBtnColors,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.reader_next_chapter),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false
                        )
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // 3. 底部统一快捷操作行
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCycleDirection) {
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
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                IconButton(onClick = onRotate) {
                    Icon(
                        Icons.AutoMirrored.Rounded.RotateLeft,
                        contentDescription = stringResource(R.string.rotate_image),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (onBookmark != null) {
                    IconButton(onClick = onBookmark) {
                        Icon(
                            Icons.Rounded.BookmarkAdd,
                            contentDescription = stringResource(R.string.bookmark_here),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (canSave) {
                    IconButton(onClick = onSave) {
                        Icon(
                            Icons.Rounded.Save,
                            contentDescription = stringResource(R.string.save_page),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                IconButton(onClick = onShare) {
                    Icon(
                        Icons.Rounded.Share,
                        contentDescription = stringResource(R.string.share),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (onOpenSettings != null) {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = stringResource(R.string.reader_settings_title),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
        }
    }
}

/**
 * 全三站共用的悬浮状态提示胶囊（模式切换、保存完成等）。
 */
@Composable
fun ReaderStatusBanner(
    text: String?,
    modifier: Modifier = Modifier
) {
    // 退场动画期间保留最后一条文案，杜绝退出时缩成无字圆点闪烁
    var lastText by remember { mutableStateOf("") }
    if (!text.isNullOrBlank()) {
        lastText = text
    }
    AnimatedVisibility(
        visible = !text.isNullOrBlank(),
        enter = slideInVertically(initialOffsetY = { -it / 2 }, animationSpec = NClientMotion.expressiveSpring()) +
            fadeIn(NClientMotion.quickTween()),
        exit = slideOutVertically(targetOffsetY = { -it / 2 }) + fadeOut(NClientMotion.quickTween()),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.92f),
            shadowElevation = 6.dp
        ) {
            Text(
                text = lastText,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.inverseOnSurface,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

/**
 * 全三站共用的进度条拖动居中页码预览气泡。
 */
@Composable
fun ReaderDragPreviewBubble(
    visible: Boolean,
    displayPage: Int,
    pageCount: Int,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = scaleIn(initialScale = 0.85f, animationSpec = NClientMotion.expressiveSpring()) + fadeIn(NClientMotion.quickTween()),
        exit = scaleOut(targetScale = 0.9f) + fadeOut(NClientMotion.quickTween()),
        modifier = modifier
    ) {
        val bubbleShape = RoundedCornerShape(24.dp)
        Box(
            modifier = Modifier.liquidGlassSurface(
                shape = bubbleShape,
                blurRadius = 20.dp,
                lensHeight = 14.dp,
                lensAmount = 22.dp,
                chromaticAberration = true,
                isDarkOverlay = true
            )
        ) {
            Text(
                text = stringResource(R.string.page_format, displayPage, pageCount.coerceAtLeast(1)),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = Color.White,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
            )
        }
    }
}

/**
 * 全三站共用的沉浸态右下角极简页码角标。
 */
@Composable
fun ReaderCornerPageBadge(
    visible: Boolean,
    currentPageIndex: Int,
    pageCount: Int,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible && pageCount > 0,
        enter = fadeIn(NClientMotion.quickTween()),
        exit = fadeOut(NClientMotion.quickTween()),
        modifier = modifier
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

/**
 * 全三站共用的阅读器内设置面板：
 * 集中管理阅读方向（左→右/右→左/条漫）、条漫滚动阻尼（慢速/柔和/标准）、
 * 预加载页数（1-7 页）、音量键翻页、点击边缘翻页、屏幕常亮及可选原图开关。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderSettingsSheet(
    directionMode: ReaderDirectionMode,
    scrollSpeed: ReaderStripScrollSpeed,
    preloadCount: Int,
    onSelectDirection: (ReaderDirectionMode) -> Unit,
    onSelectScrollSpeed: (ReaderStripScrollSpeed) -> Unit,
    onPreloadCountChanged: (Int) -> Unit,
    onPrefsChanged: () -> Unit,
    onDismiss: () -> Unit,
    colorFilterMode: ReaderColorFilterMode = ReaderColorFilterMode.NONE,
    onSelectColorFilter: ((ReaderColorFilterMode) -> Unit)? = null,
    showEhOriginalOption: Boolean = false,
    ehPreferOriginal: Boolean = false,
    onToggleEhOriginal: ((Boolean) -> Unit)? = null
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val haptics = LocalHapticFeedback.current
    val prefs = remember(appContext) { appContext.getSharedPreferences("Settings", Context.MODE_PRIVATE) }

    val volKey = stringResource(R.string.preference_key_override_volume)
    val edgeKey = stringResource(R.string.preference_key_change_page_buttons)
    val lockKey = stringResource(R.string.preference_key_disable_lock)
    val offscreenKey = stringResource(R.string.preference_key_offscreen_limit)

    var volEnabled by remember { mutableStateOf(prefs.getBoolean(volKey, true)) }
    var edgeEnabled by remember { mutableStateOf(prefs.getBoolean(edgeKey, true)) }
    var keepScreenOn by remember { mutableStateOf(prefs.getBoolean(lockKey, false)) }
    var sliderPreload by remember(preloadCount) { mutableFloatStateOf(preloadCount.coerceIn(1, 7).toFloat()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MdSpacing.md)
                .padding(bottom = MdSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.reader_settings_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            // 1. 阅读方向（左→右 / 右→左 / 条漫）+ 滚动阻尼（慢速 / 柔和 / 标准）
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.change_scroll_type),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val dirs = listOf(
                            ReaderDirectionMode.LTR to R.string.reader_mode_ltr,
                            ReaderDirectionMode.RTL to R.string.reader_mode_rtl,
                            ReaderDirectionMode.VERTICAL to R.string.reader_mode_vertical
                        )
                        dirs.forEach { (mode, labelRes) ->
                            val selected = directionMode == mode
                            Surface(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectDirection(mode)
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                ) {
                                    Text(
                                        text = stringResource(labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f))
                    Text(
                        text = stringResource(R.string.reader_scroll_speed),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ReaderStripScrollSpeed.entries.forEach { spd ->
                            val selected = scrollSpeed == spd
                            Surface(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    ReaderStripScrollSpeed.save(appContext, spd)
                                    onSelectScrollSpeed(spd)
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                ) {
                                    Text(
                                        text = stringResource(spd.labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 1.5 护眼色彩滤镜（原色 / 夜间柔光 / 暖色护眼，纯 GPU 零解码开销）
            if (onSelectColorFilter != null) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.reader_color_filter),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ReaderColorFilterMode.entries.forEach { mode ->
                                val selected = mode == colorFilterMode
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainer,
                                    border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            ReaderColorFilterMode.save(appContext, mode)
                                            onSelectColorFilter(mode)
                                        }
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = stringResource(mode.labelRes),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. 预加载页数（1 - 7 页）
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.title_offscreen_limit),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = stringResource(R.string.page_count_format, sliderPreload.roundToInt()),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = sliderPreload,
                        onValueChange = { sliderPreload = it },
                        valueRange = 1f..7f,
                        steps = 5,
                        onValueChangeFinished = {
                            val v = sliderPreload.roundToInt().coerceIn(1, 7)
                            prefs.edit().putInt(offscreenKey, v).apply()
                            Global.reloadPreferencesOnly(appContext)
                            onPreloadCountChanged(v)
                            onPrefsChanged()
                        }
                    )
                }
            }

            // 3. 翻页与屏幕常亮开关
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ReaderSheetSwitchRow(
                        title = stringResource(R.string.volume_change_setting),
                        checked = volEnabled,
                        onCheckedChange = {
                            volEnabled = it
                            prefs.edit().putBoolean(volKey, it).apply()
                            Global.reloadPreferencesOnly(appContext)
                            onPrefsChanged()
                        }
                    )
                    ReaderSheetSwitchRow(
                        title = stringResource(R.string.title_change_page_buttons),
                        checked = edgeEnabled,
                        onCheckedChange = {
                            edgeEnabled = it
                            prefs.edit().putBoolean(edgeKey, it).apply()
                            Global.reloadPreferencesOnly(appContext)
                            onPrefsChanged()
                        }
                    )
                    ReaderSheetSwitchRow(
                        title = stringResource(R.string.disable_lock_title),
                        checked = keepScreenOn,
                        showDivider = showEhOriginalOption && onToggleEhOriginal != null,
                        onCheckedChange = {
                            keepScreenOn = it
                            prefs.edit().putBoolean(lockKey, it).apply()
                            Global.reloadPreferencesOnly(appContext)
                            onPrefsChanged()
                        }
                    )
                    if (showEhOriginalOption && onToggleEhOriginal != null) {
                        ReaderSheetSwitchRow(
                            title = stringResource(R.string.settings_eh_prefer_original),
                            checked = ehPreferOriginal,
                            showDivider = false,
                            onCheckedChange = onToggleEhOriginal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderSheetSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    showDivider: Boolean = true
) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(it)
            }
        )
    }
    if (showDivider) {
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
            modifier = Modifier.padding(horizontal = 14.dp)
        )
    }
}

/**
 * 全三站条漫（Vertical Webtoon）共享缩放手势状态与 Modifier：
 * - 双指捏合、放大后单指水平拖拽均使用零协程直写；
 * - 双击按落点同步弹性缩放到 2.2x / 复位 1x；
 * - 1x 正常浏览时不挂载全屏 graphicsLayer 离屏层，极致滚动帧率。
 */
@Stable
class WebtoonZoomState {
    var scale by mutableFloatStateOf(1f)
    var offsetX by mutableFloatStateOf(0f)
    internal var animJob: Job? = null

    val isZoomed: Boolean
        get() = scale > 1.001f || abs(offsetX) > 0.5f

    fun reset() {
        animJob?.cancel()
        scale = 1f
        offsetX = 0f
    }

    internal fun animateDoubleTap(scope: CoroutineScope, viewportWidth: Float, tapX: Float) {
        animJob?.cancel()
        animJob = scope.launch {
            val startScale = scale
            val startOffsetX = offsetX
            val targetScale = if (startScale > 1.15f) 1f else 2.2f
            val maxOff = (viewportWidth * (targetScale - 1f)) / 2f
            val targetOffsetX = if (targetScale <= 1f) 0f
            else ((viewportWidth / 2f - tapX) * (targetScale - 1f)).coerceIn(-maxOff, maxOff)
            val anim = Animatable(0f)
            anim.animateTo(1f, NClientMotion.snappySpring()) {
                scale = startScale + (targetScale - startScale) * value
                offsetX = startOffsetX + (targetOffsetX - startOffsetX) * value
            }
        }
    }
}

@Composable
fun rememberWebtoonZoomState(): WebtoonZoomState = remember { WebtoonZoomState() }

@Composable
fun Modifier.webtoonZoomGestures(
    zoomState: WebtoonZoomState,
    edgeTapEnabled: Boolean,
    onTapTop: () -> Unit,
    onTapBottom: () -> Unit,
    onTapCenter: () -> Unit
): Modifier {
    val scope = rememberCoroutineScope()
    val latestEdgeTap by rememberUpdatedState(edgeTapEnabled)
    val latestTop by rememberUpdatedState(onTapTop)
    val latestBottom by rememberUpdatedState(onTapBottom)
    val latestCenter by rememberUpdatedState(onTapCenter)

    return this
        .pointerInput(zoomState) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                do {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val pressedCount = event.changes.count { it.pressed }
                    if (pressedCount >= 2) {
                        zoomState.animJob?.cancel()
                        val zoomDelta = event.calculateZoom()
                        val pan = event.calculatePan()
                        val curScale = zoomState.scale
                        val nextScale = (curScale * zoomDelta).coerceIn(1f, 3.5f)
                        val maxOff = (size.width * (nextScale - 1f)) / 2f
                        val centroid = event.calculateCentroid(useCurrent = true)
                        val focalShift = if (nextScale > 1.01f && curScale > 0f) {
                            (centroid.x - size.width / 2f) * (1f - nextScale / curScale)
                        } else 0f
                        zoomState.scale = nextScale
                        zoomState.offsetX = if (nextScale <= 1.02f) 0f
                        else (zoomState.offsetX + pan.x + focalShift).coerceIn(-maxOff, maxOff)
                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                    } else if (pressedCount == 1 && zoomState.scale > 1.05f) {
                        val pan = event.calculatePan()
                        if (abs(pan.x) > abs(pan.y) * 1.15f) {
                            zoomState.animJob?.cancel()
                            val maxOff = (size.width * (zoomState.scale - 1f)) / 2f
                            zoomState.offsetX = (zoomState.offsetX + pan.x).coerceIn(-maxOff, maxOff)
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    }
                } while (event.changes.any { it.pressed })
            }
        }
        .pointerInput(zoomState, scope) {
            detectTapGestures(
                onDoubleTap = { tapPos ->
                    zoomState.animateDoubleTap(scope, size.width.toFloat(), tapPos.x)
                },
                onTap = { pos ->
                    if (latestEdgeTap) {
                        val h = size.height
                        when {
                            pos.y < h * 0.25f -> latestTop()
                            pos.y > h * 0.75f -> latestBottom()
                            else -> latestCenter()
                        }
                    } else {
                        latestCenter()
                    }
                }
            )
        }
}

fun Modifier.applyWebtoonZoomLayer(zoomState: WebtoonZoomState): Modifier =
    if (zoomState.isZoomed) {
        this.graphicsLayer {
            scaleX = zoomState.scale
            scaleY = zoomState.scale
            translationX = zoomState.offsetX
        }
    } else this

