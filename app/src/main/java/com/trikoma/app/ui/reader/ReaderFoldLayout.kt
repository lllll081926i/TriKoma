package com.trikoma.app.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.trikoma.app.ui.components.FoldGap

internal data class ReaderPane(val x: Dp, val y: Dp, val width: Dp, val height: Dp)

internal fun readerPanes(width: Dp, height: Dp, fold: FoldGap, rtl: Boolean): Pair<ReaderPane, ReaderPane> {
    if (!fold.vertical) {
        return ReaderPane(0.dp, 0.dp, width, fold.start) to
            ReaderPane(0.dp, fold.end, width, height - fold.end)
    }
    val left = ReaderPane(0.dp, 0.dp, fold.start, height)
    val right = ReaderPane(fold.end, 0.dp, width - fold.end, height)
    return if (right.width > left.width || (right.width == left.width && rtl)) right to left else left to right
}

@Composable
internal fun ReaderFoldLayout(
    fold: FoldGap,
    rtl: Boolean,
    status: String?,
    dragPage: Int?,
    pageCount: Int,
    canvas: @Composable () -> Unit,
    controls: @Composable () -> Unit
) {
    // 铰链坐标来自窗口左上角，不能随系统布局方向镜像。
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = AbsoluteAlignment.TopLeft) {
        val (page, dock) = readerPanes(maxWidth, maxHeight, fold, rtl)
        fun ReaderPane.bounds() = Modifier.absoluteOffset(x, y).size(width, height).clipToBounds()
        Box(page.bounds()) {
            canvas()
            ReaderStatusBanner(
                text = status,
                modifier = Modifier.align(Alignment.TopCenter).windowInsetsPadding(WindowInsets.safeDrawing)
            )
            ReaderDragPreviewBubble(
                visible = dragPage != null && pageCount > 0,
                displayPage = (dragPage ?: 0) + 1,
                pageCount = pageCount,
                modifier = Modifier.align(Alignment.Center)
            )
        }
        Box(
            dock.bounds().background(MaterialTheme.colorScheme.surface).windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 680.dp).verticalScroll(rememberScrollState()).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                controls()
            }
        }
    }
}
