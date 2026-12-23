package com.trikoma.app.ui.multisource

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trikoma.app.R
import com.trikoma.app.settings.Global
import com.trikoma.app.sources.core.EhDirectImageModel
import com.trikoma.app.sources.core.JmDirectImageModel
import com.trikoma.app.sources.core.SourceId
import com.trikoma.app.sources.core.UnifiedGallerySummary
import com.trikoma.app.sources.eh.EhParsers
import com.trikoma.app.ui.components.GallerySkeletonGrid
import com.trikoma.app.ui.components.GlideAsyncImage
import com.trikoma.app.ui.components.LiquidGlassIconButton
import com.trikoma.app.ui.components.ShimmerPlaceholder
import com.trikoma.app.ui.components.sharedUnifiedCover
import com.trikoma.app.ui.components.tagNamespacePalette
import com.trikoma.app.ui.theme.MdSpacing
import com.trikoma.app.ui.theme.NClientMotion
import com.trikoma.app.ui.theme.tactilePressScale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 4 种全局通用信息密度与排布模式（全应用三站及全部主页面实时共用）：
 * 1. INFO_LIST — 信息流列表（高文字密度：标题+分类+标签+作者+评分+页数+时间）
 * 2. GRID_2    — 双列网格/瀑布流
 * 3. GRID_3    — 三列紧凑网格
 * 4. GRID_4    — 四列极密网格
 */
enum class BrowseDensityMode(val labelRes: Int, val label: String, val columns: Int, val isListStyle: Boolean = false) {
    INFO_LIST(R.string.density_info_list, "信息流", 1, isListStyle = true),
    GRID_2(R.string.density_grid_2, "双列", 2),
    GRID_3(R.string.density_grid_3, "三列紧凑", 3),
    GRID_4(R.string.density_grid_4, "四列极密", 4);

    fun columnsFor(width: androidx.compose.ui.unit.Dp): Int = when {
        isListStyle && width >= 1100.dp -> 3
        width >= 720.dp -> columns + 1
        else -> columns
    }

    fun next(): BrowseDensityMode {
        val list = entries
        return list[(ordinal + 1) % list.size]
    }
}

object BrowseDensityStore {
    private const val PREF = "TriKomaDensityPrefs"
    private const val KEY_GLOBAL = "global_density_name"
    private fun keyFor(sourceId: SourceId) = "density_${sourceId.dbKey}"

    private fun defaultFor(sourceId: SourceId): BrowseDensityMode = when (sourceId) {
        SourceId.EHENTAI -> BrowseDensityMode.INFO_LIST
        SourceId.NHENTAI -> BrowseDensityMode.GRID_2
        SourceId.JMCOMIC -> BrowseDensityMode.GRID_2
    }

    @Volatile
    private var globalFlow: MutableStateFlow<BrowseDensityMode>? = null

    private val sourceFlows = HashMap<SourceId, MutableStateFlow<BrowseDensityMode>>()

    @Synchronized
    fun flow(context: Context): StateFlow<BrowseDensityMode> {
        val existing = globalFlow
        if (existing != null) return existing.asStateFlow()
        val savedName = context.applicationContext
            .getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getString(KEY_GLOBAL, null)
        val initial = savedName
            ?.let { runCatching { BrowseDensityMode.valueOf(it) }.getOrNull() }
            ?: BrowseDensityMode.GRID_2
        val created = MutableStateFlow(initial)
        globalFlow = created
        return created.asStateFlow()
    }

    @Synchronized
    fun setGlobalMode(context: Context, mode: BrowseDensityMode) {
        val f = globalFlow ?: MutableStateFlow(mode).also { globalFlow = it }
        f.value = mode
        context.applicationContext
            .getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_GLOBAL, mode.name)
            .apply()
    }

    @Synchronized
    fun flowFor(context: Context, sourceId: SourceId): StateFlow<BrowseDensityMode> {
        sourceFlows[sourceId]?.let { return it.asStateFlow() }
        val prefs = context.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val savedPerSite = prefs.getString(keyFor(sourceId), null)
            ?.let { runCatching { BrowseDensityMode.valueOf(it) }.getOrNull() }
        val initial = savedPerSite
            ?: prefs.getString(KEY_GLOBAL, null)
                ?.let { runCatching { BrowseDensityMode.valueOf(it) }.getOrNull() }
                ?.takeIf { sourceId != SourceId.EHENTAI }
            ?: defaultFor(sourceId)
        val created = MutableStateFlow(initial)
        sourceFlows[sourceId] = created
        return created.asStateFlow()
    }

    @Synchronized
    fun setMode(context: Context, sourceId: SourceId, mode: BrowseDensityMode) {
        val f = sourceFlows.getOrPut(sourceId) { MutableStateFlow(mode) }
        f.value = mode
        context.applicationContext
            .getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit()
            .putString(keyFor(sourceId), mode.name)
            .apply()
    }
}

private val DensityCardScrim = Brush.verticalGradient(
    0f to Color.Transparent,
    0.32f to Color.Black.copy(alpha = 0.16f),
    0.68f to Color.Black.copy(alpha = 0.62f),
    1f to Color.Black.copy(alpha = 0.88f)
)
private val InfoCoverShape = RoundedCornerShape(10.dp)
private val PosterCardShapeNormal = RoundedCornerShape(16.dp)
private val PosterCardShapeUltra = RoundedCornerShape(12.dp)
private val BadgeCornerShape5 = RoundedCornerShape(5.dp)
private val TagCornerShape4 = RoundedCornerShape(4.dp)
private val RankCornerShape = RoundedCornerShape(bottomEnd = 8.dp)

/**
 * 通用多密度画廊条目组件：自动适配 5 种密度（信息流列表 / 单列 / 2~4 列网格）。
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun UnifiedDensityGalleryItem(
    summary: UnifiedGallerySummary,
    densityMode: BrowseDensityMode,
    rankNumber: Int = 0,
    showSourceBadge: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (densityMode.isListStyle) {
        UnifiedInfoListCard(
            summary = summary,
            rankNumber = rankNumber,
            showSourceBadge = showSourceBadge,
            onClick = onClick,
            onLongClick = onLongClick,
            modifier = modifier
        )
    } else {
        UnifiedPosterCard(
            summary = summary,
            compact = densityMode.columns >= 3,
            ultraCompact = densityMode.columns >= 4,
            rankNumber = rankNumber,
            showSourceBadge = showSourceBadge,
            onClick = onClick,
            onLongClick = onLongClick,
            modifier = modifier
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun UnifiedInfoListCard(
    summary: UnifiedGallerySummary,
    rankNumber: Int,
    showSourceBadge: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val imageModel: Any = remember(summary.coverUrl, summary.key) {
        when (summary.key.sourceId) {
            SourceId.EHENTAI -> EhDirectImageModel(summary.coverUrl)
            SourceId.JMCOMIC -> JmDirectImageModel(summary.coverUrl, "jm_cover:${summary.key.galleryId}")
            SourceId.NHENTAI -> summary.coverUrl
        }
    }
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val cardBorder = remember(outlineColor) { BorderStroke(0.5.dp, outlineColor.copy(alpha = 0.24f)) }
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = cardBorder,
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .tactilePressScale(interactionSource, pressedScale = 0.985f)
            .clip(MaterialTheme.shapes.large)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick,
                onLongClick = onLongClick?.let { cb ->
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        cb()
                    }
                }
            )
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(82.dp)
                    .aspectRatio(0.71f)
                    .sharedUnifiedCover(summary.key.compositeId, InfoCoverShape)
                    .clip(InfoCoverShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            ) {
                GlideAsyncImage(
                    model = imageModel,
                    contentDescription = summary.title,
                    contentScale = ContentScale.Crop,
                    maxSizePx = 220,
                    modifier = Modifier.fillMaxSize()
                )
                if (rankNumber in 1..99) {
                    Surface(
                        shape = RankCornerShape,
                        color = when (rankNumber) {
                            1 -> Color(0xFFFFB300)
                            2 -> Color(0xFF90A4AE)
                            3 -> Color(0xFFCD7F32)
                            else -> Color.Black.copy(alpha = 0.72f)
                        },
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            text = "#$rankNumber",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = summary.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (showSourceBadge) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = Color(summary.key.sourceId.accentHex)
                        ) {
                            Text(
                                text = summary.key.sourceId.shortBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (summary.category.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = Color(if (summary.categoryColorHex != 0L) summary.categoryColorHex else 0xFF607D8B)
                        ) {
                            Text(
                                text = summary.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (summary.language.isNotBlank()) {
                        Text(
                            text = summary.language,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (summary.pageCount > 0) {
                        Text(
                            text = "${summary.pageCount}P",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (summary.rating > 0f) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFFFB300), modifier = Modifier.size(13.dp))
                            Text(
                                text = stringResource(R.string.rating_compact_format, summary.rating),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    summary.favoriteSlot?.let { slot ->
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Color(EhParsers.FAV_SLOT_COLORS.getOrElse(slot) { 0xFFE53935 }))
                        )
                    }
                }

                if (summary.tagsPreview.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        summary.tagsPreview.take(6).forEach { tag ->
                            val ns = tag.substringBefore(':', "")
                            val pal = tagNamespacePalette(ns)
                            val label = tag.substringAfter(':').ifBlank { tag }
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = pal.chipBg
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = pal.chipFg,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }

                val bottomMeta = buildString {
                    if (summary.uploader.isNotBlank()) append(summary.uploader)
                    if (summary.postedTime.isNotBlank()) {
                        if (isNotEmpty()) append(" · ")
                        append(summary.postedTime)
                    }
                }
                if (bottomMeta.isNotBlank()) {
                    Text(
                        text = bottomMeta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (summary.favoriteNote.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.StickyNote2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = summary.favoriteNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun UnifiedPosterCard(
    summary: UnifiedGallerySummary,
    compact: Boolean,
    ultraCompact: Boolean,
    rankNumber: Int,
    showSourceBadge: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val imageModel: Any = remember(summary.coverUrl, summary.key) {
        when (summary.key.sourceId) {
            SourceId.EHENTAI -> EhDirectImageModel(summary.coverUrl)
            SourceId.JMCOMIC -> JmDirectImageModel(summary.coverUrl, "jm_cover:${summary.key.galleryId}")
            SourceId.NHENTAI -> summary.coverUrl
        }
    }

    val cardShape = if (ultraCompact) PosterCardShapeUltra else PosterCardShapeNormal
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val cardBorder = remember(outlineColor) { BorderStroke(0.5.dp, outlineColor.copy(alpha = 0.24f)) }
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        shape = cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = cardBorder,
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .tactilePressScale(interactionSource)
            .clip(cardShape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick,
                onLongClick = onLongClick?.let { cb ->
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        cb()
                    }
                }
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.71f)
                .sharedUnifiedCover(summary.key.compositeId, cardShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            GlideAsyncImage(
                model = imageModel,
                contentDescription = summary.title,
                contentScale = ContentScale.Crop,
                maxSizePx = if (ultraCompact) 220 else 360,
                modifier = Modifier.fillMaxSize()
            )

            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(if (ultraCompact) 3.dp else 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (rankNumber in 1..99) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = when (rankNumber) {
                                1 -> Color(0xFFFFB300)
                                2 -> Color(0xFF90A4AE)
                                3 -> Color(0xFFCD7F32)
                                else -> Color.Black.copy(alpha = 0.72f)
                            }
                        ) {
                            Text(
                                text = "#$rankNumber",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (showSourceBadge) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = Color(summary.key.sourceId.accentHex).copy(alpha = 0.9f)
                        ) {
                            Text(
                                text = summary.key.sourceId.shortBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (!ultraCompact && summary.category.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = Color(if (summary.categoryColorHex != 0L) summary.categoryColorHex else 0xCC222222).copy(alpha = 0.88f)
                        ) {
                            Text(
                                text = summary.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (!ultraCompact && summary.favoriteNote.isNotBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.62f)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.StickyNote2,
                                contentDescription = summary.favoriteNote,
                                tint = Color(0xFFFFE082),
                                modifier = Modifier
                                    .padding(3.dp)
                                    .size(11.dp)
                            )
                        }
                    }
                    summary.favoriteSlot?.let { slot ->
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Color(EhParsers.FAV_SLOT_COLORS.getOrElse(slot) { 0xFFE53935 }))
                        )
                    }
                }
            }

            if (Global.showTitles()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .background(DensityCardScrim)
                        .padding(horizontal = if (ultraCompact) 5.dp else 8.dp, vertical = if (ultraCompact) 4.dp else 7.dp)
                ) {
                    Text(
                        text = summary.title,
                        style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = if (ultraCompact) 1 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!compact && summary.subtitle.isNotBlank()) {
                        Text(
                            text = summary.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * 一键循环直切 4 档布局按钮（支持普通 IconButton 与悬浮液态玻璃球形态）。
 */
@Composable
fun DensityCycleIconButton(
    densityMode: BrowseDensityMode,
    onCycle: (BrowseDensityMode) -> Unit,
    modifier: Modifier = Modifier,
    glass: Boolean = false
) {
    val haptics = LocalHapticFeedback.current
    val content: @Composable () -> Unit = {
        AnimatedContent(
            targetState = densityMode,
            transitionSpec = {
                (scaleIn(NClientMotion.expressiveSpring()) + fadeIn(NClientMotion.quickTween())) togetherWith
                    (scaleOut(targetScale = 0.82f) + fadeOut(NClientMotion.quickTween()))
            },
            label = "densityCycleIcon"
        ) { mode ->
            val icon = when (mode) {
                BrowseDensityMode.INFO_LIST -> Icons.AutoMirrored.Rounded.ViewList
                BrowseDensityMode.GRID_2,
                BrowseDensityMode.GRID_3,
                BrowseDensityMode.GRID_4 -> Icons.Rounded.GridView
            }
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = stringResource(mode.labelRes),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
                if (!mode.isListStyle && mode.columns >= 2) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(13.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = mode.columns.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 8.5.sp,
                                    lineHeight = 9.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        }
    }

    if (glass) {
        LiquidGlassIconButton(
            onClick = { onCycle(densityMode.next()) },
            modifier = modifier
        ) {
            content()
        }
    } else {
        IconButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCycle(densityMode.next())
            },
            modifier = modifier
        ) {
            content()
        }
    }
}

/**
 * 与当前站点和当前布局密度严格一一对应的微光骨架屏占位动画：
 * - JM 推荐楼层：横向分区标题条 + 3 连画报卡片占位；
 * - 信息流：左封面右文字卡片占位；
 * - 单列大图 / 双列 / 三列紧凑 / 四列极密：精确对应列数网格占位。
 */
@Composable
fun UnifiedFeedSkeleton(
    densityMode: BrowseDensityMode,
    contentPadding: PaddingValues,
    isPromoteFloors: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (isPromoteFloors) {
        LazyColumn(
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            userScrollEnabled = false,
            modifier = modifier.fillMaxSize()
        ) {
            items(3, key = { "promote_skel_$it" }) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp)
                    ) {
                        ShimmerPlaceholder(
                            modifier = Modifier
                                .width(120.dp)
                                .height(18.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                        ShimmerPlaceholder(
                            modifier = Modifier
                                .width(40.dp)
                                .height(14.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        userScrollEnabled = false
                    ) {
                        items(4) {
                            ShimmerPlaceholder(
                                modifier = Modifier
                                    .width(122.dp)
                                    .aspectRatio(0.71f)
                                    .clip(MaterialTheme.shapes.large)
                            )
                        }
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
                        modifier = Modifier.padding(top = 4.dp, start = 10.dp, end = 10.dp)
                    )
                }
            }
        }
    } else {
        GallerySkeletonGrid(
            columns = densityMode.columns,
            contentPadding = contentPadding,
            isListMode = densityMode.isListStyle,
            modifier = modifier
        )
    }
}

/**
 * 评论区加载骨架屏（头像圆 + 用户名/时间 + 两行正文占位）。
 */
@Composable
fun CommentsSkeletonList(
    contentPadding: PaddingValues = PaddingValues(MdSpacing.md),
    modifier: Modifier = Modifier
) {
    LazyColumn(
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(MdSpacing.sm),
        userScrollEnabled = false,
        modifier = modifier.fillMaxSize()
    ) {
        items(6, key = { "comment_skel_$it" }) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(MdSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm)
                    ) {
                        ShimmerPlaceholder(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ShimmerPlaceholder(
                                modifier = Modifier
                                    .width(96.dp)
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(6.dp))
                            )
                            ShimmerPlaceholder(
                                modifier = Modifier
                                    .width(68.dp)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                            )
                        }
                    }
                    ShimmerPlaceholder(
                        modifier = Modifier
                            .fillMaxWidth(0.95f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                    ShimmerPlaceholder(
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                }
            }
        }
    }
}
