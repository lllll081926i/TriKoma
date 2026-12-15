package com.trikoma.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.trikoma.app.R
import com.trikoma.app.api.components.Gallery
import com.trikoma.app.api.enums.TagType
import com.trikoma.app.ui.theme.MdSpacing

/**
 * 书架统一排序维度（覆盖本地收藏书架与状态分类书架）。
 */
enum class BookshelfSortOption(
    val labelRes: Int,
    val icon: ImageVector
) {
    ADDED_TIME(R.string.sort_by_added_time, Icons.Rounded.Schedule),
    TITLE(R.string.sort_by_title, Icons.Rounded.SortByAlpha),
    UPLOAD_DATE(R.string.sort_by_upload_date, Icons.Rounded.CalendarMonth),
    FAVORITE_COUNT(R.string.sort_by_favorites_count, Icons.Rounded.Favorite),
    PAGE_COUNT(R.string.page_count, Icons.Rounded.Numbers),
    ARTIST(R.string.artist, Icons.Rounded.Brush),
    GROUP(R.string.group, Icons.Rounded.Groups),
    GALLERY_ID(R.string.sort_by_gallery_id, Icons.Rounded.Tag),
    READING_PROGRESS(R.string.sort_by_reading_progress, Icons.AutoMirrored.Rounded.MenuBook),
    LANGUAGE(R.string.sort_by_language, Icons.Rounded.Language),
    RANDOM(R.string.random, Icons.Rounded.Shuffle)
}

data class BookshelfSortSpec(
    val option: BookshelfSortOption = BookshelfSortOption.ADDED_TIME,
    val descending: Boolean = true,
    val randomSeed: Int = 0
)

/**
 * 对书架列表应用指定排序规则（在内存中稳定排序，结合预加载的阅读进度 Map 实现 0 主线程查库）。
 */
fun sortGalleryBookshelf(
    items: List<Gallery>,
    spec: BookshelfSortSpec,
    resumePages: Map<Int, Int> = emptyMap()
): List<Gallery> {
    if (items.size <= 1) return items
    if (spec.option == BookshelfSortOption.ADDED_TIME) {
        return if (spec.descending) items else items.reversed()
    }
    if (spec.option == BookshelfSortOption.ARTIST || spec.option == BookshelfSortOption.GROUP) {
        val tagType = if (spec.option == BookshelfSortOption.ARTIST) TagType.ARTIST else TagType.GROUP
        val keyed = items.map { g ->
            g to g.galleryData.tags.retrieveForType(tagType)?.firstOrNull()?.name?.takeIf { it.isNotBlank() }
        }
        val nameCmp = if (spec.descending) String.CASE_INSENSITIVE_ORDER.reversed() else String.CASE_INSENSITIVE_ORDER
        return keyed.sortedWith { a, b ->
            val ka = a.second
            val kb = b.second
            when {
                ka == null && kb == null -> 0
                ka == null -> 1
                kb == null -> -1
                else -> nameCmp.compare(ka, kb)
            }
        }.map { it.first }
    }
    val comparator: Comparator<Gallery> = when (spec.option) {
        // 默认数据库已按加入时间 DESC 返回，这里通过索引保持并在升序时翻转
        BookshelfSortOption.ADDED_TIME -> return if (spec.descending) items else items.reversed()
        BookshelfSortOption.TITLE -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }
        BookshelfSortOption.UPLOAD_DATE -> compareBy { it.uploadDate?.time ?: 0L }
        BookshelfSortOption.FAVORITE_COUNT -> compareBy { it.favoriteCount }
        BookshelfSortOption.PAGE_COUNT -> compareBy { it.pageCount }
        BookshelfSortOption.ARTIST -> compareBy(String.CASE_INSENSITIVE_ORDER) {
            it.galleryData.tags.retrieveForType(TagType.ARTIST)?.firstOrNull()?.name ?: "\uFFFF"
        }
        BookshelfSortOption.GROUP -> compareBy(String.CASE_INSENSITIVE_ORDER) {
            it.galleryData.tags.retrieveForType(TagType.GROUP)?.firstOrNull()?.name ?: "\uFFFF"
        }
        BookshelfSortOption.GALLERY_ID -> compareBy { it.id }
        BookshelfSortOption.READING_PROGRESS -> compareBy<Gallery> { g ->
            val p = resumePages[g.id] ?: -1
            if (p <= 0 || g.pageCount <= 0) -1f else p.toFloat() / g.pageCount.toFloat()
        }.thenBy { resumePages[it.id] ?: -1 }
        BookshelfSortOption.LANGUAGE -> compareBy<Gallery> { it.language.ordinal }
            .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
        BookshelfSortOption.RANDOM -> compareBy { (it.id * 2654435761L) xor spec.randomSeed.toLong() }
    }
    val sorted = items.sortedWith(comparator)
    return if (spec.descending && spec.option != BookshelfSortOption.RANDOM) sorted.reversed() else sorted
}

/**
 * 统一的 MD3 书架排序底部弹窗（支持升/降序分段切换与多维度列表）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookshelfSortSheet(
    current: BookshelfSortSpec,
    onApply: (BookshelfSortSpec) -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var selectedOption by remember(current) { mutableStateOf(current.option) }
    var descending by remember(current) { mutableStateOf(current.descending) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MdSpacing.md)
                .padding(bottom = MdSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(MdSpacing.sm)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = MdSpacing.xs)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(Modifier.width(MdSpacing.sm))
                Text(
                    text = stringResource(R.string.sort_select_type),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }

            if (selectedOption != BookshelfSortOption.RANDOM) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = descending,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            descending = true
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        icon = { Icon(Icons.Rounded.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    ) {
                        Text(stringResource(R.string.sort_descending))
                    }
                    SegmentedButton(
                        selected = !descending,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            descending = false
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        icon = { Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    ) {
                        Text(stringResource(R.string.sort_ascending))
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(
                    items = BookshelfSortOption.entries,
                    key = { it.name }
                ) { opt ->
                    val selected = selectedOption == opt
                    val cardBg by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        label = "bookshelfSortBg"
                    )
                    val fg = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedOption = opt
                        },
                        shape = MaterialTheme.shapes.large,
                        color = cardBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = MdSpacing.md, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm)
                        ) {
                            Icon(
                                imageVector = opt.icon,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(opt.labelRes),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = fg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
            Button(
                onClick = {
                    val seed = if (selectedOption == BookshelfSortOption.RANDOM) {
                        (System.nanoTime() and 0x7FFFFFFF).toInt()
                    } else current.randomSeed
                    onApply(BookshelfSortSpec(selectedOption, descending, seed))
                },
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.ok))
            }
        }
    }
}
