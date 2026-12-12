package com.maxwai.nclientv3.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableFloatStateOf
import com.maxwai.nclientv3.api.components.Tag
import com.maxwai.nclientv3.api.components.TagList
import com.maxwai.nclientv3.api.enums.TagType
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.maxwai.nclientv3.R
import com.maxwai.nclientv3.api.enums.Language
import com.maxwai.nclientv3.settings.Global
import com.maxwai.nclientv3.ui.theme.MdSpacing
import com.maxwai.nclientv3.ui.theme.NClientMotion
import kotlin.math.abs

private val CardBottomScrimBrush = Brush.verticalGradient(
    colors = listOf(
        Color.Transparent,
        Color.Black.copy(alpha = 0.55f),
        Color.Black.copy(alpha = 0.86f)
    )
)

/**
 * Lightweight, smooth Material Design 3 Gallery Card.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GalleryCard(
    title: String,
    thumbnailModel: Any?,
    language: Language,
    pageCount: Int = 0,
    statusColorInt: Int = 0,
    hasIgnoredTags: Boolean = false,
    showLanguageBadge: Boolean = true,
    showTitles: Boolean = Global.showTitles(),
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    sharedCoverModifier: Modifier = Modifier,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    var titleOverlayVisible by remember(showTitles) { mutableStateOf(showTitles) }
    var titleExpanded by remember { mutableStateOf(false) }
    var censorDismissed by remember(thumbnailModel) { mutableStateOf(false) }

    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.96f else if (isSelected) 0.97f else 1f,
        animationSpec = NClientMotion.snappySpring(),
        label = "cardScale"
    )

    val borderColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
        label = "selectionBorder"
    )

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .clip(MaterialTheme.shapes.large)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = {
                    if (hasIgnoredTags && !censorDismissed) {
                        censorDismissed = true
                    } else {
                        onClick()
                    }
                },
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (onLongClick != null) {
                        onLongClick()
                    } else {
                        titleOverlayVisible = !titleOverlayVisible
                    }
                }
            ),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
                .then(sharedCoverModifier)
                .clip(MaterialTheme.shapes.large)
        ) {
            GlideAsyncImage(
                model = thumbnailModel,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                maxSizePx = 480,
                modifier = Modifier.fillMaxSize()
            )

            androidx.compose.animation.AnimatedVisibility(
                visible = titleOverlayVisible,
                enter = fadeIn(NClientMotion.quickTween()),
                exit = fadeOut(NClientMotion.quickTween()),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(CardBottomScrimBrush)
                            .padding(top = MdSpacing.lg)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize(NClientMotion.snappySpring())
                                .then(
                                    if (statusColorInt != 0) {
                                        Modifier.background(Color(statusColorInt).copy(alpha = 0.65f))
                                    } else Modifier
                                )
                                .padding(horizontal = MdSpacing.sm, vertical = MdSpacing.xs)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                color = Color.White,
                                maxLines = if (titleExpanded) 6 else 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = if (onLongClick == null) {
                                    Modifier.combinedClickable(
                                        interactionSource = interactionSource,
                                        indication = null,
                                        onClick = {
                                            if (hasIgnoredTags && !censorDismissed) {
                                                censorDismissed = true
                                            } else {
                                                onClick()
                                            }
                                        },
                                        onLongClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            titleExpanded = !titleExpanded
                                        }
                                    )
                                } else Modifier
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(MdSpacing.xs),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showLanguageBadge && language != Language.UNKNOWN) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                            ) {
                                Text(
                                    text = Global.getLanguageFlag(language),
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        } else {
                            Box(modifier = Modifier.size(1.dp))
                        }

                        if (pageCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f)
                            ) {
                                Text(
                                    text = "${pageCount}P",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = hasIgnoredTags && !censorDismissed,
                enter = fadeIn(NClientMotion.quickTween()),
                exit = fadeOut(NClientMotion.quickTween()),
                modifier = Modifier.fillMaxSize()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(MdSpacing.md),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = stringResource(R.string.ignore_tags),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = MdSpacing.xs)
                        )
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = isSelected,
                enter = fadeIn(NClientMotion.quickTween()) + scaleIn(
                    initialScale = 0.82f,
                    animationSpec = NClientMotion.expressiveSpring()
                ),
                exit = fadeOut(NClientMotion.quickTween()) + scaleOut(targetScale = 0.88f),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        border = BorderStroke(2.5.dp, borderColor)
                    ) {}
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.onPrimary),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(MdSpacing.xs)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .padding(2.dp)
                                .size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Extracts compact prioritized tags for cards (`ARTIST -> GROUP -> PARODY -> CHARACTER -> CATEGORY -> TAG`)
 * so high-signal metadata appears first while keeping vertical footprint small.
 */
fun prioritizedCompactTags(tagList: TagList?, maxCount: Int = 3): Pair<List<Tag>, Int> {
    if (tagList == null) return emptyList<Tag>() to 0
    val order = arrayOf(
        TagType.ARTIST,
        TagType.GROUP,
        TagType.PARODY,
        TagType.CHARACTER,
        TagType.CATEGORY,
        TagType.TAG
    )
    val ordered = ArrayList<Tag>()
    for (t in order) {
        val list = tagList.retrieveForType(t)
        if (!list.isNullOrEmpty()) {
            ordered.addAll(list)
        }
    }
    if (ordered.isEmpty()) return emptyList<Tag>() to 0
    val shown = ordered.take(maxCount)
    return shown to (ordered.size - shown.size).coerceAtLeast(0)
}

/**
 * Waterfall / Staggered MD3 Gallery Card:
 * dynamically adapts to each cover's true aspect ratio smoothly, shows crisp title below cover,
 * and compacts prioritized tag pills to maximize grid readability and visual variety.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun WaterfallGalleryCard(
    title: String,
    thumbnailModel: Any?,
    language: Language,
    tagList: TagList?,
    statusColorInt: Int = 0,
    hasIgnoredTags: Boolean = false,
    showLanguageBadge: Boolean = true,
    showTitles: Boolean = Global.showTitles(),
    onClick: () -> Unit,
    sharedCoverModifier: Modifier = Modifier,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    var titleExpanded by remember { mutableStateOf(false) }
    var censorDismissed by remember(thumbnailModel) { mutableStateOf(false) }
    var targetRatio by remember(thumbnailModel) {
        mutableFloatStateOf(CoverAspectRatioCache.get(thumbnailModel) ?: 0.71f)
    }
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.965f else 1f,
        animationSpec = NClientMotion.snappySpring(),
        label = "wfCardScale"
    )

    val (compactTags, hiddenCount) = remember(tagList) {
        prioritizedCompactTags(tagList, maxCount = 3)
    }

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .clip(MaterialTheme.shapes.large)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = {
                    if (hasIgnoredTags && !censorDismissed) {
                        censorDismissed = true
                    } else {
                        onClick()
                    }
                },
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    titleExpanded = !titleExpanded
                }
            ),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(targetRatio)
                    .then(sharedCoverModifier)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            ) {
                GlideAsyncImage(
                    model = thumbnailModel,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    maxSizePx = 480,
                    onRatioLoaded = { ratio ->
                        if (abs(ratio - targetRatio) > 0.04f) {
                            targetRatio = ratio
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                if (statusColorInt != 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(Color(statusColorInt))
                    )
                }

                if (showLanguageBadge && language != Language.UNKNOWN) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = Global.getLanguageFlag(language),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = hasIgnoredTags && !censorDismissed,
                    enter = fadeIn(NClientMotion.quickTween()),
                    exit = fadeOut(NClientMotion.quickTween()),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(MdSpacing.sm),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VisibilityOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = stringResource(R.string.ignore_tags),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }

            if (showTitles || compactTags.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(NClientMotion.snappySpring())
                        .padding(horizontal = MdSpacing.sm, vertical = MdSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (showTitles) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = if (titleExpanded) 6 else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (compactTags.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            compactTags.forEach { t ->
                                val isPriorityType = t.type == TagType.ARTIST || t.type == TagType.PARODY
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isPriorityType) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    }
                                ) {
                                    Text(
                                        text = if (t.name.length > 14) t.name.take(13) + "…" else t.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isPriorityType) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (hiddenCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                                ) {
                                    Text(
                                        text = "+$hiddenCount",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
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
 * Horizontal Magazine Card for Rich List layout mode.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun RichListGalleryCard(
    id: Int,
    title: String,
    thumbnailModel: Any?,
    language: Language,
    tagList: TagList?,
    statusColorInt: Int = 0,
    hasIgnoredTags: Boolean = false,
    onClick: () -> Unit,
    sharedCoverModifier: Modifier = Modifier,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var censorDismissed by remember(thumbnailModel) { mutableStateOf(false) }

    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = NClientMotion.snappySpring(),
        label = "listCardScale"
    )
    val (compactTags, hiddenCount) = remember(tagList) {
        prioritizedCompactTags(tagList, maxCount = 5)
    }

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .clip(MaterialTheme.shapes.large)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = {
                    if (hasIgnoredTags && !censorDismissed) censorDismissed = true else onClick()
                }
            ),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(MdSpacing.sm),
            horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .width(92.dp)
                    .aspectRatio(0.71f)
                    .then(sharedCoverModifier)
                    .clip(MaterialTheme.shapes.medium)
            ) {
                GlideAsyncImage(
                    model = thumbnailModel,
                    contentDescription = title,
                    maxSizePx = 280,
                    modifier = Modifier.fillMaxSize()
                )
                androidx.compose.animation.AnimatedVisibility(
                    visible = hasIgnoredTags && !censorDismissed,
                    enter = fadeIn(NClientMotion.quickTween()),
                    exit = fadeOut(NClientMotion.quickTween()),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.VisibilityOff, contentDescription = null)
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (statusColorInt != 0) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(statusColorInt))
                        )
                    }
                    Text(
                        text = "#$id",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (language != Language.UNKNOWN) {
                        Text(
                            text = Global.getLanguageFlag(language),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (compactTags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        compactTags.forEach { t ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (t.type == TagType.ARTIST || t.type == TagType.PARODY) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                            ) {
                                Text(
                                    text = if (t.name.length > 18) t.name.take(17) + "…" else t.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (hiddenCount > 0) {
                            Text(
                                text = "+$hiddenCount",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
