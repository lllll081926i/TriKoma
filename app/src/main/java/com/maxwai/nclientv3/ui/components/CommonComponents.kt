package com.maxwai.nclientv3.ui.components

import android.app.Activity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FirstPage
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.LastPage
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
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
import com.maxwai.nclientv3.R
import com.maxwai.nclientv3.ui.theme.MdSpacing
import com.maxwai.nclientv3.ui.theme.NClientMotion
import kotlinx.coroutines.flow.map
import kotlin.math.abs

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalNClientSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

/**
 * Attaches a Navigation 3 shared-element transition to gallery covers when rendered inside
 * [LocalNClientSharedTransitionScope] (one-shot Home -> Detail -> Reader hero continuity).
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedGalleryCover(galleryId: Int): Modifier {
    val sharedScope = LocalNClientSharedTransitionScope.current ?: return this
    val animScope = LocalNavAnimatedContentScope.current
    return with(sharedScope) {
        this@sharedGalleryCover.sharedElement(
            sharedContentState = rememberSharedContentState(key = "cover_$galleryId"),
            animatedVisibilityScope = animScope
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
 * Floating MD3 Island Tab Bar with sliding spring pill indicator, bouncy icon scale,
 * and smooth visibility transitions.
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
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 4.dp,
            shadowElevation = 6.dp,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            ),
            modifier = Modifier
                .widthIn(min = 192.dp, max = 236.dp)
                .height(58.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
            ) {
                val tabWidth: Dp = maxWidth / items.size.coerceAtLeast(1)
                val tabWidthPx = with(density) { tabWidth.toPx() }
                val indicatorOffsetPx by animateFloatAsState(
                    targetValue = tabWidthPx * safeSelectedIndex,
                    animationSpec = NClientMotion.expressiveSpring(),
                    label = "islandPillOffset"
                )

                // GPU 平移渲染阶段绘制激活胶囊，避免动画帧反复触发 layout
                Box(
                    modifier = Modifier
                        .graphicsLayer { translationX = indicatorOffsetPx }
                        .width(tabWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEachIndexed { index, tab ->
                        val isSelected = index == safeSelectedIndex
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.12f else 0.96f,
                            animationSpec = NClientMotion.expressiveSpring(),
                            label = "islandIconScale_$index"
                        )
                        val contentColor by animateColorAsState(
                            targetValue = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = tween(200),
                            label = "islandColor_$index"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(index)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (isSelected) tab.selectedIcon else tab.icon,
                                    contentDescription = tab.label,
                                    tint = contentColor,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        }
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = contentColor,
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
fun LazyGridState.isScrollingUp(): Boolean {
    var previousIndex by remember(this) { mutableIntStateOf(firstVisibleItemIndex) }
    var previousScrollOffset by remember(this) { mutableIntStateOf(firstVisibleItemScrollOffset) }
    return remember(this) {
        derivedStateOf {
            val scrollingUp = if (previousIndex != firstVisibleItemIndex) {
                previousIndex > firstVisibleItemIndex
            } else {
                previousScrollOffset >= firstVisibleItemScrollOffset
            }
            previousIndex = firstVisibleItemIndex
            previousScrollOffset = firstVisibleItemScrollOffset
            scrollingUp || firstVisibleItemIndex == 0
        }
    }.value
}

/**
 * Animated MD3 Shimmer skeleton grid sharing a single pulse ticker across all placeholder cells.
 */
@Composable
fun GallerySkeletonGrid(
    columns: Int,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val pulse = rememberInfiniteTransition(label = "skeletonPulse")
    val shimmerAlpha by pulse.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeletonAlpha"
    )

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(MdSpacing.xs),
        userScrollEnabled = false,
        modifier = modifier.fillMaxSize()
    ) {
        items(columns * 3) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.72f)
                    .clip(MaterialTheme.shapes.large)
                    .graphicsLayer { alpha = shimmerAlpha }
                    .background(base)
            )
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
    AnimatedVisibility(
        visible = visible && totalPages > 1,
        enter = slideInVertically(
            animationSpec = NClientMotion.expressiveSpring(),
            initialOffsetY = { it }
        ) + fadeIn(NClientMotion.enterTween()) + scaleIn(initialScale = 0.92f),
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
                    onClick = { onPageSelected(1) },
                    enabled = currentPage > 1,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FirstPage,
                        contentDescription = stringResource(R.string.prev_page),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = { onPageSelected((currentPage - 1).coerceAtLeast(1)) },
                    enabled = currentPage > 1,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.prev),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Surface(
                    onClick = onOpenJumpDialog,
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.padding(horizontal = MdSpacing.xxs)
                ) {
                    AnimatedContent(
                        targetState = currentPage,
                        transitionSpec = {
                            (fadeIn(tween(180)) + scaleIn(initialScale = 0.9f)) togetherWith fadeOut(tween(120))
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
                    onClick = { onPageSelected((currentPage + 1).coerceAtMost(totalPages)) },
                    enabled = currentPage < totalPages,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.next),
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = { onPageSelected(totalPages) },
                    enabled = currentPage < totalPages,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LastPage,
                        contentDescription = stringResource(R.string.next_page),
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
        enter = scaleIn(NClientMotion.expressiveSpring()) + fadeIn(),
        exit = scaleOut() + fadeOut(),
        modifier = modifier
    ) {
        SmallFloatingActionButton(
            onClick = onClick,
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            shape = RoundedCornerShape(50)
        ) {
            Icon(
                imageVector = Icons.Rounded.ArrowUpward,
                contentDescription = stringResource(R.string.scroll_to_top)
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
    val context = LocalContext.current
    val activity = context as? Activity ?: return null
    val flow = remember(activity) {
        WindowInfoTracker.getOrCreate(activity)
            .windowLayoutInfo(activity)
            .map { info -> info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull() }
    }
    val feature by flow.collectAsState(initial = null)
    return feature
}

/**
 * Computes responsive grid column counts while respecting user column preferences on phones/landscape.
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
        windowWidthDp >= 840 -> maxOf(4, safeLand)
        windowWidthDp >= 600 -> maxOf(3, if (isLandscape) safeLand else safePort)
        isLandscape -> safeLand
        else -> safePort
    }
}
