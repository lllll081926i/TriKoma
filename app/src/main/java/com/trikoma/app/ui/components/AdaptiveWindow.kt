package com.trikoma.app.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.layout.FoldingFeature

internal data class FoldGap(val vertical: Boolean, val start: Dp, val end: Dp) {
    fun usable(extent: Dp) = start > 0.dp && end >= start && end < extent
    fun useFirst(extent: Dp) = start >= extent - end
}

@Composable
internal fun separatingFold(): FoldGap? {
    val fold = rememberFoldingFeature() ?: return null
    if (!fold.isSeparating && fold.occlusionType != FoldingFeature.OcclusionType.FULL) return null
    val bounds = fold.bounds
    val size = LocalWindowInfo.current.containerDpSize
    return with(LocalDensity.current) {
        if (fold.orientation == FoldingFeature.Orientation.VERTICAL) {
            FoldGap(true, bounds.left.toDp(), bounds.right.toDp()).takeIf { it.usable(size.width) }
        } else {
            FoldGap(false, bounds.top.toDp(), bounds.bottom.toDp()).takeIf { it.usable(size.height) }
        }
    }
}

internal enum class NavigationLayout { Bottom, Rail, Drawer, Reader }

internal fun navigationLayout(width: Dp, height: Dp, reader: Boolean, book: Boolean): NavigationLayout = when {
    reader -> NavigationLayout.Reader
    width >= 1120.dp && height >= 480.dp && !book -> NavigationLayout.Drawer
    width >= 600.dp && height >= 420.dp -> NavigationLayout.Rail
    else -> NavigationLayout.Bottom
}

internal fun canSplitContent(width: Dp, height: Dp, hinge: FoldGap?): Boolean {
    if (height < 400.dp) return false
    if (hinge == null) return width >= 840.dp
    return hinge.vertical && hinge.usable(width) && hinge.start >= 320.dp && width - hinge.end >= 320.dp
}

internal val LocalPaneWidth = compositionLocalOf { Dp.Unspecified }

@Composable
internal fun MeasuredPane(content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalPaneWidth provides maxWidth, content = content)
    }
}
