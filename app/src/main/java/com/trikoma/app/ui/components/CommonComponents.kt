package com.trikoma.app.ui.components

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.text.input.ImeAction
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.trikoma.app.ui.theme.LocalLiquidGlassBackdrop
import com.trikoma.app.ui.theme.liquidGlassLens
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.LastPage
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FirstPage
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.trikoma.app.R
import com.trikoma.app.ui.theme.MdSpacing
import com.trikoma.app.ui.theme.NClientMotion
import com.trikoma.app.ui.theme.liquidGlassSurface
import kotlinx.coroutines.flow.map
import kotlin.math.abs

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalNClientSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

@OptIn(ExperimentalSharedTransitionApi::class)
private val CoverSharedBoundsTransform = BoundsTransform { _, _ ->
    tween(
        durationMillis = NClientMotion.DurationSharedBounds,
        easing = NClientMotion.EmphasizedEasing
    )
}

val LocalDisableSharedCover = androidx.compose.runtime.staticCompositionLocalOf { false }

/**
 * 为漫画封面挂载 Navigation 3 共享元素过渡：
 * 1. 使用 `clipInOverlayDuringTransition` 在 overlay 飞行阶段持续保持圆角裁切，彻底杜绝返回时圆角变方形闪烁；
 * 2. 统一采用 `CoverSharedBoundsTransform`（Emphasized 曲线）让封面缩放位移顺滑连贯；
 * 3. 平板双栏模式下自动禁用，避免列表与详情同屏注册重复 key 冲突。
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedGalleryCover(
    galleryId: Int,
    clipShape: Shape = RoundedCornerShape(12.dp)
): Modifier = sharedUnifiedCover(compositeId = "nh_$galleryId", clipShape = clipShape)

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedUnifiedCover(
    compositeId: String,
    clipShape: Shape = RoundedCornerShape(12.dp)
): Modifier {
    if (LocalDisableSharedCover.current) return this
    val sharedScope = LocalNClientSharedTransitionScope.current ?: return this
    val animScope = LocalNavAnimatedContentScope.current
    return with(sharedScope) {
        this@sharedUnifiedCover.sharedElement(
            sharedContentState = rememberSharedContentState(key = "cover_$compositeId"),
            animatedVisibilityScope = animScope,
            boundsTransform = CoverSharedBoundsTransform,
            clipInOverlayDuringTransition = OverlayClip(clipShape)
        )
    }
}

data class IslandTabItem(
    val key: Any,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon,
    val badgeCount: Int = 0
)

/**
 * Floating Liquid Glass Island Tab Bar:
 * - 外层浮岛实时折射底层滚动漫画流；
 * - 激活胶囊是真正的「双层光学液态玻璃透镜」，支持直接按住并左右丝滑拖动切换标签（带橡胶边缘阻尼、速度弹性拉伸、越界触觉反馈与松手惯性吸附）；
 * - 即使在纯白/纯黑页面上，透镜依然对下方图标与文字产生真实折射放大，玻璃质感永不消失。
 */
@Composable
fun FloatingIslandTabBar(
    items: List<IslandTabItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    visible: Boolean = true,
    modifier: Modifier = Modifier
) {
    val safeSelectedIndex = selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val outerBackdrop = LocalLiquidGlassBackdrop.current

    AnimatedVisibility(
        visible = visible && items.isNotEmpty(),
        enter = slideInVertically(
            animationSpec = NClientMotion.expressiveSpring(),
            initialOffsetY = { it + it / 2 }
        ) + fadeIn(NClientMotion.enterTween()) + scaleIn(
            initialScale = 0.9f,
            animationSpec = NClientMotion.expressiveSpring()
        ),
        exit = slideOutVertically(
            animationSpec = NClientMotion.snappySpring(),
            targetOffsetY = { it + it / 2 }
        ) + fadeOut(NClientMotion.exitTween()) + scaleOut(targetScale = 0.92f),
        modifier = modifier
    ) {
        val islandShape = CircleShape
        val surfaceBackdrop = rememberLayerBackdrop()
        val lensBackdrop = if (outerBackdrop != null) surfaceBackdrop else null

        Box(
            modifier = Modifier
                .widthIn(min = 224.dp, max = 272.dp)
                .height(62.dp)
                .liquidGlassSurface(
                    shape = islandShape,
                    blurRadius = 14.dp,
                    lensHeight = 10.dp,
                    lensAmount = 18.dp,
                    chromaticAberration = false,
                    exportedBackdrop = surfaceBackdrop
                )
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp)
            ) {
                val count = items.size.coerceAtLeast(1)
                val tabWidth: Dp = maxWidth / count
                val tabWidthPx = with(density) { tabWidth.toPx() }.coerceAtLeast(1f)
                val maxOffsetPx = (count - 1) * tabWidthPx

                val pillOffsetPx = remember { Animatable(safeSelectedIndex * tabWidthPx) }
                val dragOffsetPx = remember { mutableFloatStateOf(safeSelectedIndex * tabWidthPx) }
                var isInteracting by remember { mutableStateOf(false) }
                val velocityStretch = remember { mutableFloatStateOf(0f) }

                val latestSelectedIndex by rememberUpdatedState(safeSelectedIndex)
                val latestOnSelect by rememberUpdatedState(onSelect)

                LaunchedEffect(safeSelectedIndex, tabWidthPx) {
                    if (!isInteracting) {
                        val target = safeSelectedIndex * tabWidthPx
                        if (abs(pillOffsetPx.value - target) > 0.5f) {
                            pillOffsetPx.animateTo(target, NClientMotion.expressiveSpring())
                        } else {
                            pillOffsetPx.snapTo(target)
                        }
                        dragOffsetPx.floatValue = target
                    }
                }

                val lensScaleState = animateFloatAsState(
                    targetValue = if (isInteracting) 1.07f else 1f,
                    animationSpec = NClientMotion.expressiveSpring(),
                    label = "islandLensScale"
                )

                val activeColor = MaterialTheme.colorScheme.primary
                val inactiveColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)

                // 手势层：同步直写 dragOffsetPx（0 协程排队延迟，真正 120Hz 指哪到哪）
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(count, tabWidthPx) {
                            val touchSlopPx = viewConfiguration.touchSlop
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val downX = down.position.x
                                var didDrag = false
                                dragOffsetPx.floatValue = pillOffsetPx.value
                                var lastHovered = ((dragOffsetPx.floatValue + tabWidthPx * 0.5f) / tabWidthPx)
                                    .toInt()
                                    .coerceIn(0, count - 1)
                                val velocityTracker = VelocityTracker()
                                velocityTracker.addPosition(down.uptimeMillis, down.position)
                                isInteracting = true

                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                            ?: event.changes.firstOrNull()
                                            ?: break
                                        if (!change.pressed) {
                                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                                            val vx = velocityTracker.calculateVelocity().x
                                            val releaseOffset = dragOffsetPx.floatValue
                                            if (!didDrag) {
                                                isInteracting = false
                                                break
                                            }
                                            val projectedCenter = releaseOffset + tabWidthPx * 0.5f + vx * 0.065f
                                            val targetIndex = (projectedCenter / tabWidthPx).toInt().coerceIn(0, count - 1)
                                            isInteracting = false
                                            velocityStretch.floatValue = 0f
                                            scope.launch {
                                                pillOffsetPx.snapTo(releaseOffset)
                                                pillOffsetPx.animateTo(
                                                    targetValue = targetIndex * tabWidthPx,
                                                    animationSpec = NClientMotion.expressiveSpring(),
                                                    initialVelocity = vx * 0.35f
                                                )
                                            }
                                            latestOnSelect(targetIndex)
                                            break
                                        }

                                        val deltaX = change.positionChange().x
                                        if (!didDrag && abs(change.position.x - downX) > touchSlopPx) {
                                            didDrag = true
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        if (didDrag && deltaX != 0f) {
                                            change.consume()
                                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                                            val rawTarget = change.position.x - tabWidthPx * 0.5f
                                            // 边缘柔和橡胶阻尼，模拟液滴边界张力
                                            val damped = when {
                                                rawTarget < 0f -> rawTarget * 0.16f
                                                rawTarget > maxOffsetPx -> maxOffsetPx + (rawTarget - maxOffsetPx) * 0.16f
                                                else -> rawTarget
                                            }
                                            dragOffsetPx.floatValue = damped
                                            val vxNow = velocityTracker.calculateVelocity().x
                                            val targetStretch = (abs(vxNow) / 2600f).coerceIn(0f, 0.12f)
                                            velocityStretch.floatValue = velocityStretch.floatValue * 0.65f + targetStretch * 0.35f

                                            val hovered = ((damped + tabWidthPx * 0.5f) / tabWidthPx)
                                                .toInt()
                                                .coerceIn(0, count - 1)
                                            if (hovered != lastHovered) {
                                                lastHovered = hovered
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }
                                    }
                                } finally {
                                    if (isInteracting) {
                                        val cancelledOffset = dragOffsetPx.floatValue
                                        isInteracting = false
                                        velocityStretch.floatValue = 0f
                                        scope.launch {
                                            pillOffsetPx.snapTo(cancelledOffset)
                                            pillOffsetPx.animateTo(
                                                latestSelectedIndex * tabWidthPx,
                                                NClientMotion.expressiveSpring()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                ) {
                    // 底层：可拖动液态玻璃光学透镜滑块（所有位姿/形变均在绘制阶段读值，拖动 0 重组）
                    Box(
                        modifier = Modifier
                            .width(tabWidth)
                            .fillMaxHeight()
                            .liquidGlassLens(
                                shape = CircleShape,
                                backdrop = lensBackdrop,
                                isInteractive = isInteracting,
                                layerBlock = {
                                    val base = lensScaleState.value
                                    val stretch = velocityStretch.floatValue
                                    translationX = if (isInteracting) dragOffsetPx.floatValue else pillOffsetPx.value
                                    scaleX = base + stretch
                                    scaleY = (base - stretch * 0.40f).coerceAtLeast(0.92f)
                                }
                            )
                    )

                    // 顶层：100% 矢量化锐利图标与文字（跨项才切换选中态，连续缩放纯在 graphicsLayer 绘制期计算）
                    Row(
                        modifier = Modifier.fillMaxSize().selectableGroup(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items.forEachIndexed { index, tab ->
                            val isDominant by remember(index, tabWidthPx) {
                                derivedStateOf {
                                    val curX = if (isInteracting) dragOffsetPx.floatValue else pillOffsetPx.value
                                    abs(curX / tabWidthPx - index) < 0.5f
                                }
                            }
                            val tintColor by animateColorAsState(
                                targetValue = if (isDominant) activeColor else inactiveColor,
                                animationSpec = NClientMotion.quickTween(),
                                label = "islandTabTint"
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .selectable(selected = safeSelectedIndex == index, role = Role.Tab) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        latestOnSelect(index)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = if (isDominant) tab.selectedIcon else tab.icon,
                                        contentDescription = null,
                                        tint = tintColor,
                                        modifier = Modifier
                                            .size(21.dp)
                                            .graphicsLayer {
                                                val curX = if (isInteracting) dragOffsetPx.floatValue else pillOffsetPx.value
                                                val focus = (1f - abs(curX / tabWidthPx - index)).coerceIn(0f, 1f)
                                                val s = 0.96f + 0.14f * focus
                                                scaleX = s
                                                scaleY = s
                                            }
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isDominant) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = tintColor,
                                        maxLines = 1,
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

/**
 * 全站共用的可拖动液态玻璃分段胶囊条（用于 JM/EH 首页子分页、下载站源筛选、历史站源筛选）：
 * 支持轻点切换与手指按住玻璃透镜直接左右拖动，与底栏浮岛构成完全一致的物理语言。
 */
@Composable
fun LiquidSegmentedTabBar(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    icons: List<ImageVector>? = null,
    height: Dp = 42.dp
) {
    if (labels.isEmpty()) return
    val safeSelectedIndex = selectedIndex.coerceIn(0, labels.lastIndex)
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val outerBackdrop = LocalLiquidGlassBackdrop.current

    val surfaceBackdrop = rememberLayerBackdrop()
    val lensBackdrop = if (outerBackdrop != null) surfaceBackdrop else null

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .liquidGlassSurface(
                shape = CircleShape,
                blurRadius = 14.dp,
                lensHeight = 9.dp,
                lensAmount = 16.dp,
                chromaticAberration = false,
                exportedBackdrop = surfaceBackdrop
            )
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            val count = labels.size.coerceAtLeast(1)
            val tabWidth = maxWidth / count
            val tabWidthPx = with(density) { tabWidth.toPx() }.coerceAtLeast(1f)
            val maxOffsetPx = (count - 1) * tabWidthPx

            val pillOffsetPx = remember { Animatable(safeSelectedIndex * tabWidthPx) }
            val dragOffsetPx = remember { mutableFloatStateOf(safeSelectedIndex * tabWidthPx) }
            var isInteracting by remember { mutableStateOf(false) }
            val velocityStretch = remember { mutableFloatStateOf(0f) }

            val latestSelectedIndex by rememberUpdatedState(safeSelectedIndex)
            val latestOnSelect by rememberUpdatedState(onSelect)

            LaunchedEffect(safeSelectedIndex, tabWidthPx) {
                if (!isInteracting) {
                    val target = safeSelectedIndex * tabWidthPx
                    if (abs(pillOffsetPx.value - target) > 0.5f) {
                        pillOffsetPx.animateTo(target, NClientMotion.expressiveSpring())
                    } else {
                        pillOffsetPx.snapTo(target)
                    }
                    dragOffsetPx.floatValue = target
                }
            }

            val lensScaleState = animateFloatAsState(
                targetValue = if (isInteracting) 1.06f else 1f,
                animationSpec = NClientMotion.expressiveSpring(),
                label = "segLensScale"
            )

            val activeColor = MaterialTheme.colorScheme.primary
            val inactiveColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(count, tabWidthPx) {
                        val touchSlopPx = viewConfiguration.touchSlop
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val downX = down.position.x
                            var didDrag = false
                            dragOffsetPx.floatValue = pillOffsetPx.value
                            var lastHovered = ((dragOffsetPx.floatValue + tabWidthPx * 0.5f) / tabWidthPx)
                                .toInt()
                                .coerceIn(0, count - 1)
                            val velocityTracker = VelocityTracker()
                            velocityTracker.addPosition(down.uptimeMillis, down.position)
                            isInteracting = true

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                        ?: event.changes.firstOrNull()
                                        ?: break
                                    if (!change.pressed) {
                                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                                        val vx = velocityTracker.calculateVelocity().x
                                        val releaseOffset = dragOffsetPx.floatValue
                                        if (!didDrag) {
                                            isInteracting = false
                                            break
                                        }
                                        val projectedCenter = releaseOffset + tabWidthPx * 0.5f + vx * 0.06f
                                        val targetIdx = (projectedCenter / tabWidthPx).toInt().coerceIn(0, count - 1)
                                        isInteracting = false
                                        velocityStretch.floatValue = 0f
                                        scope.launch {
                                            pillOffsetPx.snapTo(releaseOffset)
                                            pillOffsetPx.animateTo(
                                                targetValue = targetIdx * tabWidthPx,
                                                animationSpec = NClientMotion.expressiveSpring(),
                                                initialVelocity = vx * 0.35f
                                            )
                                        }
                                        latestOnSelect(targetIdx)
                                        break
                                    }

                                    val deltaX = change.positionChange().x
                                    if (!didDrag && abs(change.position.x - downX) > touchSlopPx) {
                                        didDrag = true
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    if (didDrag && deltaX != 0f) {
                                        change.consume()
                                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                                        val rawTarget = change.position.x - tabWidthPx * 0.5f
                                        val damped = when {
                                            rawTarget < 0f -> rawTarget * 0.14f
                                            rawTarget > maxOffsetPx -> maxOffsetPx + (rawTarget - maxOffsetPx) * 0.14f
                                            else -> rawTarget
                                        }
                                        dragOffsetPx.floatValue = damped
                                        val vxNow = velocityTracker.calculateVelocity().x
                                        val targetStretch = (abs(vxNow) / 2800f).coerceIn(0f, 0.10f)
                                        velocityStretch.floatValue = velocityStretch.floatValue * 0.65f + targetStretch * 0.35f

                                        val hovered = ((damped + tabWidthPx * 0.5f) / tabWidthPx)
                                            .toInt()
                                            .coerceIn(0, count - 1)
                                        if (hovered != lastHovered) {
                                            lastHovered = hovered
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                }
                            } finally {
                                if (isInteracting) {
                                    val cancelledOffset = dragOffsetPx.floatValue
                                    isInteracting = false
                                    velocityStretch.floatValue = 0f
                                    scope.launch {
                                        pillOffsetPx.snapTo(cancelledOffset)
                                        pillOffsetPx.animateTo(
                                            latestSelectedIndex * tabWidthPx,
                                            NClientMotion.expressiveSpring()
                                        )
                                    }
                                }
                            }
                        }
                    }
            ) {
                Box(
                    modifier = Modifier
                        .width(tabWidth)
                        .fillMaxHeight()
                        .liquidGlassLens(
                            shape = CircleShape,
                            backdrop = lensBackdrop,
                            isInteractive = isInteracting,
                            layerBlock = {
                                val base = lensScaleState.value
                                val stretch = velocityStretch.floatValue
                                translationX = if (isInteracting) dragOffsetPx.floatValue else pillOffsetPx.value
                                scaleX = base + stretch
                                scaleY = (base - stretch * 0.36f).coerceAtLeast(0.92f)
                            }
                        )
                )

                Row(
                    modifier = Modifier.fillMaxSize().selectableGroup(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    labels.forEachIndexed { idx, label ->
                        val isDominant by remember(idx, tabWidthPx) {
                            derivedStateOf {
                                val curX = if (isInteracting) dragOffsetPx.floatValue else pillOffsetPx.value
                                abs(curX / tabWidthPx - idx) < 0.5f
                            }
                        }
                        val tintColor by animateColorAsState(
                            targetValue = if (isDominant) activeColor else inactiveColor,
                            animationSpec = NClientMotion.quickTween(),
                            label = "segTabTint"
                        )
                        val icon = icons?.getOrNull(idx)

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .selectable(selected = safeSelectedIndex == idx, role = Role.Tab) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    latestOnSelect(idx)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                if (icon != null) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = tintColor,
                                        modifier = Modifier
                                            .size(14.dp)
                                            .graphicsLayer {
                                                val curX = if (isInteracting) dragOffsetPx.floatValue else pillOffsetPx.value
                                                val focus = (1f - abs(curX / tabWidthPx - idx)).coerceIn(0f, 1f)
                                                val s = 0.94f + 0.12f * focus
                                                scaleX = s
                                                scaleY = s
                                            }
                                    )
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isDominant) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = tintColor,
                                    maxLines = 1,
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

/**
 * 悬浮圆形液态玻璃图标球按钮（用于全站顶栏返回/菜单/筛选/布局/分享与详情页悬浮操作球）。
 * 自带按压弹簧缩回与实时折射光学质感。
 */
@Composable
fun LiquidGlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    isDarkOverlay: Boolean = false,
    highlighted: Boolean = false,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.89f else 1f,
        animationSpec = NClientMotion.expressiveSpring(),
        label = "glassOrbScale"
    )
    val scheme = MaterialTheme.colorScheme
    val tint = if (highlighted) {
        scheme.primaryContainer.copy(alpha = 0.68f)
    } else null

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .then(
                if (scaleState.value < 0.999f || !enabled) {
                    Modifier.graphicsLayer {
                        val s = scaleState.value
                        scaleX = s
                        scaleY = s
                        alpha = if (enabled) 1f else 0.45f
                    }
                } else Modifier
            )
            .liquidGlassSurface(
                shape = CircleShape,
                blurRadius = 10.dp,
                lensHeight = 9.dp,
                lensAmount = 14.dp,
                chromaticAberration = false,
                tintColor = tint,
                isDarkOverlay = isDarkOverlay
            )
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    ) {
        content()
    }
}

/**
 * 全三站共用的悬浮液态玻璃搜索胶囊（实时折射下方滚过的漫画封面）。
 */
@Composable
fun LiquidGlassSearchCapsule(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onSearch: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    onFocusChanged: ((Boolean) -> Unit)? = null,
    trailingContent: @Composable () -> Unit = {}
) {
    Box(
        modifier = modifier
            .height(42.dp)
            .liquidGlassSurface(
                shape = CircleShape,
                blurRadius = 14.dp,
                lensHeight = 9.dp,
                lensAmount = 16.dp,
                chromaticAberration = false
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 13.dp, end = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.84f),
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { fs -> onFocusChanged?.invoke(fs.isFocused) }
                )
            }
            if (value.isNotEmpty()) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.clear_text),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            trailingContent()
        }
    }
}

/**
 * Tracks scroll direction of a [LazyGridState] inside a side-effect using [snapshotFlow]
 * with a scroll deadzone so micro-jitters never cause the floating island bar to flicker.
 */
@Composable
fun TrackScrollDirection(
    state: LazyGridState,
    onScrollingUpChanged: (Boolean) -> Unit
) {
    val latestCallback by rememberUpdatedState(onScrollingUpChanged)
    val thresholdPx = with(LocalDensity.current) { 18.dp.roundToPx() }
    LaunchedEffect(state, thresholdPx) {
        var prevIdx = state.firstVisibleItemIndex
        var prevOffset = state.firstVisibleItemScrollOffset
        var lastReported = true
        var accumulatedDelta = 0
        snapshotFlow { state.firstVisibleItemIndex to state.firstVisibleItemScrollOffset }
            .collect { (idx, off) ->
                if (idx == 0 && off <= thresholdPx) {
                    prevIdx = idx
                    prevOffset = off
                    accumulatedDelta = 0
                    if (!lastReported) {
                        lastReported = true
                        latestCallback(true)
                    }
                    return@collect
                }
                val step = when {
                    idx > prevIdx -> thresholdPx
                    idx < prevIdx -> -thresholdPx
                    else -> off - prevOffset
                }
                prevIdx = idx
                prevOffset = off
                if (step == 0) return@collect
                accumulatedDelta = if ((step > 0 && accumulatedDelta < 0) || (step < 0 && accumulatedDelta > 0)) {
                    step
                } else {
                    accumulatedDelta + step
                }
                if (abs(accumulatedDelta) >= thresholdPx) {
                    val visible = accumulatedDelta < 0
                    accumulatedDelta = 0
                    if (visible != lastReported) {
                        lastReported = visible
                        latestCallback(visible)
                    }
                }
            }
    }
}

@Composable
fun TrackScrollDirection(
    state: LazyStaggeredGridState,
    onScrollingUpChanged: (Boolean) -> Unit
) {
    val latestCallback by rememberUpdatedState(onScrollingUpChanged)
    val thresholdPx = with(LocalDensity.current) { 18.dp.roundToPx() }
    LaunchedEffect(state, thresholdPx) {
        var prevIdx = state.firstVisibleItemIndex
        var prevOffset = state.firstVisibleItemScrollOffset
        var lastReported = true
        var accumulatedDelta = 0
        snapshotFlow { state.firstVisibleItemIndex to state.firstVisibleItemScrollOffset }
            .collect { (idx, off) ->
                if (idx == 0 && off <= thresholdPx) {
                    prevIdx = idx
                    prevOffset = off
                    accumulatedDelta = 0
                    if (!lastReported) {
                        lastReported = true
                        latestCallback(true)
                    }
                    return@collect
                }
                val step = when {
                    idx > prevIdx -> thresholdPx
                    idx < prevIdx -> -thresholdPx
                    else -> off - prevOffset
                }
                prevIdx = idx
                prevOffset = off
                if (step == 0) return@collect
                accumulatedDelta = if ((step > 0 && accumulatedDelta < 0) || (step < 0 && accumulatedDelta > 0)) {
                    step
                } else {
                    accumulatedDelta + step
                }
                if (abs(accumulatedDelta) >= thresholdPx) {
                    val visible = accumulatedDelta < 0
                    accumulatedDelta = 0
                    if (visible != lastReported) {
                        lastReported = visible
                        latestCallback(visible)
                    }
                }
            }
    }
}

@Composable
fun TrackScrollDirection(
    state: LazyListState,
    onScrollingUpChanged: (Boolean) -> Unit
) {
    val latestCallback by rememberUpdatedState(onScrollingUpChanged)
    val thresholdPx = with(LocalDensity.current) { 18.dp.roundToPx() }
    LaunchedEffect(state, thresholdPx) {
        var prevIdx = state.firstVisibleItemIndex
        var prevOffset = state.firstVisibleItemScrollOffset
        var lastReported = true
        var accumulatedDelta = 0
        snapshotFlow { state.firstVisibleItemIndex to state.firstVisibleItemScrollOffset }
            .collect { (idx, off) ->
                if (idx == 0 && off <= thresholdPx) {
                    prevIdx = idx
                    prevOffset = off
                    accumulatedDelta = 0
                    if (!lastReported) {
                        lastReported = true
                        latestCallback(true)
                    }
                    return@collect
                }
                val step = when {
                    idx > prevIdx -> thresholdPx
                    idx < prevIdx -> -thresholdPx
                    else -> off - prevOffset
                }
                prevIdx = idx
                prevOffset = off
                if (step == 0) return@collect
                accumulatedDelta = if ((step > 0 && accumulatedDelta < 0) || (step < 0 && accumulatedDelta > 0)) {
                    step
                } else {
                    accumulatedDelta + step
                }
                if (abs(accumulatedDelta) >= thresholdPx) {
                    val visible = accumulatedDelta < 0
                    accumulatedDelta = 0
                    if (visible != lastReported) {
                        lastReported = visible
                        latestCallback(visible)
                    }
                }
            }
    }
}

@Composable
fun LazyGridState.isScrollingUp(): Boolean {
    var scrollingUp by remember(this) { androidx.compose.runtime.mutableStateOf(true) }
    TrackScrollDirection(this) { scrollingUp = it }
    return scrollingUp
}

/**
 * 全局共享单 Ticker 的斜向微光骨架屏占位（支持瀑布流、网格与详情列表三种形态），
 * 全屏仅维护一个 InfiniteTransition 且在 onDrawBehind 延迟读取进度，零重组开销。
 */
@Composable
fun GallerySkeletonGrid(
    columns: Int,
    contentPadding: PaddingValues,
    isListMode: Boolean = false,
    isStaggered: Boolean = false,
    modifier: Modifier = Modifier
) {
    val baseColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlightColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.72f)
    val transition = rememberInfiniteTransition(label = "skeletonSweep")
    val progressState = transition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "skeletonSweepOffset"
    )

    val shimmerModifier = Modifier.drawWithCache {
        val w = size.width.coerceAtLeast(1f)
        val h = size.height.coerceAtLeast(1f)
        val brush = Brush.linearGradient(
            colors = listOf(baseColor, highlightColor, baseColor),
            start = Offset(-w * 0.45f, 0f),
            end = Offset(w * 0.45f, h * 0.65f)
        )
        onDrawBehind {
            drawRect(color = baseColor)
            translate(left = w * progressState.value) {
                drawRect(brush = brush)
            }
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns.coerceAtLeast(1)),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(MdSpacing.xs),
        userScrollEnabled = false,
        modifier = modifier.fillMaxSize()
    ) {
        items(count = if (isListMode) 8 else columns * 4, key = { "skel_$it" }) { idx ->
            if (isListMode) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(MdSpacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(92.dp)
                                .aspectRatio(0.71f)
                                .clip(MaterialTheme.shapes.medium)
                                .then(shimmerModifier)
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.35f)
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .then(shimmerModifier)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.92f)
                                    .height(16.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .then(shimmerModifier)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.68f)
                                    .height(16.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .then(shimmerModifier)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                repeat(3) {
                                    Box(
                                        modifier = Modifier
                                            .width(52.dp)
                                            .height(18.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .then(shimmerModifier)
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (isStaggered) {
                val ratio = when (idx % 4) {
                    0 -> 0.68f
                    1 -> 0.78f
                    2 -> 0.72f
                    else -> 0.64f
                }
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(ratio)
                                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                                .then(shimmerModifier)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = MdSpacing.sm, vertical = MdSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.85f)
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .then(shimmerModifier)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.55f)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .then(shimmerModifier)
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.72f)
                        .clip(MaterialTheme.shapes.large)
                        .then(shimmerModifier)
                )
            }
        }
    }
}

/**
 * Floating MD3 pill pagination bar replacing the legacy PageSwitcher view.
 */
@Composable
fun PageSwitcherBar(
    visible: Boolean,
    currentPage: Int,
    totalPages: Int,
    onPageSelected: (Int) -> Unit,
    onOpenJumpDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    AnimatedVisibility(
        visible = visible && totalPages > 1,
        enter = slideInVertically(
            animationSpec = NClientMotion.expressiveSpring(),
            initialOffsetY = { it }
        ) + fadeIn(NClientMotion.enterTween()) + scaleIn(initialScale = 0.92f, animationSpec = NClientMotion.snappySpring()),
        exit = slideOutVertically(
            animationSpec = NClientMotion.snappySpring(),
            targetOffsetY = { it }
        ) + fadeOut(NClientMotion.exitTween()),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
            tonalElevation = 4.dp,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = MdSpacing.xs, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPageSelected(1)
                    },
                    enabled = currentPage > 1,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FirstPage,
                        contentDescription = stringResource(R.string.first_page),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPageSelected((currentPage - 1).coerceAtLeast(1))
                    },
                    enabled = currentPage > 1,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.prev),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Surface(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenJumpDialog()
                    },
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.padding(horizontal = MdSpacing.xxs)
                ) {
                    AnimatedContent(
                        targetState = currentPage,
                        transitionSpec = {
                            (fadeIn(NClientMotion.quickTween()) + scaleIn(initialScale = 0.9f, animationSpec = NClientMotion.snappySpring())) togetherWith
                                fadeOut(NClientMotion.quickTween())
                        },
                        label = "pageNumber"
                    ) { page ->
                        Text(
                            text = "$page / $totalPages",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = MdSpacing.sm, vertical = 6.dp)
                        )
                    }
                }

                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPageSelected((currentPage + 1).coerceAtMost(totalPages))
                    },
                    enabled = currentPage < totalPages,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.next),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPageSelected(totalPages)
                    },
                    enabled = currentPage < totalPages,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.LastPage,
                        contentDescription = stringResource(R.string.last_page),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ScrollToTopFab(
    visible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = scaleIn(NClientMotion.expressiveSpring()) + fadeIn(NClientMotion.quickTween()),
        exit = scaleOut(targetScale = 0.85f, animationSpec = NClientMotion.quickTween()) + fadeOut(NClientMotion.quickTween()),
        modifier = modifier
    ) {
        LiquidGlassIconButton(
            onClick = onClick,
            size = 46.dp
        ) {
            Icon(
                imageVector = Icons.Rounded.ArrowUpward,
                contentDescription = stringResource(R.string.scroll_to_top),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun EmptyStateView(
    title: String,
    subtitle: String? = null,
    icon: ImageVector = Icons.Rounded.Inbox,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(MdSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.size(72.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(MdSpacing.md)
                    .fillMaxSize()
            )
        }
        Spacer(Modifier.height(MdSpacing.md))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(MdSpacing.xs))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(MdSpacing.md))
            FilledTonalButton(onClick = onAction) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(MdSpacing.xs))
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun ErrorStateBanner(
    message: String,
    onRetry: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = MdSpacing.md, vertical = MdSpacing.xs),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.errorContainer
    ) {
        Row(
            modifier = Modifier.padding(MdSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(Modifier.width(MdSpacing.sm))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f)
            )
            if (onRetry != null) {
                Spacer(Modifier.width(MdSpacing.xs))
                FilledTonalButton(onClick = onRetry) {
                    Text(stringResource(R.string.retry))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WithTooltip(
    text: String,
    content: @Composable () -> Unit
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
        tooltip = {
            PlainTooltip { Text(text) }
        },
        state = rememberTooltipState(),
        content = content
    )
}

/**
 * Observes Jetpack WindowManager [FoldingFeature] for tabletop / book posture adaptation.
 */
@Composable
fun rememberFoldingFeature(): FoldingFeature? {
    val activity = LocalActivity.current ?: return null
    val flow = remember(activity) {
        WindowInfoTracker.getOrCreate(activity)
            .windowLayoutInfo(activity)
            .map { info ->
                val features = info.displayFeatures.filterIsInstance<FoldingFeature>()
                features.firstOrNull { it.isSeparating || it.occlusionType == FoldingFeature.OcclusionType.FULL }
                    ?: features.firstOrNull()
            }
    }
    val feature by flow.collectAsStateWithLifecycle(initialValue = null)
    return feature
}

/**
 * Computes responsive grid column counts across phone portrait/landscape and tablet portrait/landscape widths.
 */
fun computeAdaptiveColumns(
    windowWidthDp: Int,
    isLandscape: Boolean,
    portraitPref: Int = 2,
    landscapePref: Int = 3
): Int {
    val safePort = portraitPref.coerceIn(1, 4)
    val safeLand = landscapePref.coerceIn(2, 6)
    return when {
        windowWidthDp >= 1200 -> maxOf(5, safeLand)
        windowWidthDp >= 960 -> maxOf(4, safeLand)
        windowWidthDp >= 720 -> if (isLandscape) maxOf(4, safeLand) else maxOf(3, safePort)
        windowWidthDp >= 600 -> maxOf(3, if (isLandscape) safeLand else safePort)
        isLandscape -> safeLand
        else -> safePort
    }
}

/**
 * 语义化标签强调配色（三站通用，自动适配亮/暗色主题）：
 * 用高辨识度但柔和和谐的色系区分 作者/角色/原作/女性/男性/社团/语言/分类/通用标签。
 */
data class TagAccentPalette(
    val headerBg: Color,
    val headerFg: Color,
    val chipBg: Color,
    val chipFg: Color
)

@Composable
fun tagNamespacePalette(namespace: String): TagAccentPalette {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val key = namespace.trim().lowercase()

    fun pair(lightAccent: Long, darkAccent: Long): TagAccentPalette {
        val accent = Color(if (isDark) darkAccent else lightAccent)
        return TagAccentPalette(
            headerBg = accent.copy(alpha = if (isDark) 0.28f else 0.16f),
            headerFg = accent,
            chipBg = accent.copy(alpha = if (isDark) 0.15f else 0.10f),
            chipFg = if (isDark) Color(darkAccent) else Color(lightAccent)
        )
    }

    return when {
        key.contains("artist") || key.contains("author") || key.contains("作者") -> pair(0xFFD84315, 0xFFFF8A65)
        key.contains("character") || key.contains("actor") || key.contains("角色") -> pair(0xFF7B1FA2, 0xFFCE93D8)
        key.contains("parody") || key.contains("work") || key.contains("原作") || key.contains("作品") -> pair(0xFF00796B, 0xFF4DB6AC)
        key.contains("female") || key.contains("女性") -> pair(0xFFC2185B, 0xFFF48FB1)
        key.contains("male") || key.contains("男性") -> pair(0xFF303F9F, 0xFF9FA8DA)
        key.contains("group") || key.contains("社团") -> pair(0xFF2E7D32, 0xFF81C784)
        key.contains("language") || key.contains("语言") -> pair(0xFF0277BD, 0xFF4FC3F7)
        key.contains("category") || key.contains("分类") -> pair(0xFFE65100, 0xFFFFB74D)
        key.contains("mixed") || key.contains("other") || key.contains("cosplayer") -> pair(0xFF5D4037, 0xFFBCAAA4)
        else -> TagAccentPalette(
            headerBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
            headerFg = MaterialTheme.colorScheme.onPrimaryContainer,
            chipBg = MaterialTheme.colorScheme.secondaryContainer,
            chipFg = MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}
