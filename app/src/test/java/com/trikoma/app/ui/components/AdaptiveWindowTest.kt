package com.trikoma.app.ui.components

import androidx.compose.ui.unit.dp
import org.junit.Assert.*
import org.junit.Test

class AdaptiveWindowTest {
    @Test
    fun navigationFollowsAvailableWindow() {
        fun layout(width: Int, height: Int) = navigationLayout(width.dp, height.dp, reader = false, book = false)
        assertEquals(NavigationLayout.Bottom, layout(599, 900))
        assertEquals(NavigationLayout.Rail, layout(600, 900))
        assertEquals(NavigationLayout.Bottom, layout(900, 380))
        assertEquals(NavigationLayout.Rail, layout(1119, 800))
        assertEquals(NavigationLayout.Drawer, layout(1120, 800))
        assertEquals(NavigationLayout.Reader, navigationLayout(1280.dp, 800.dp, true, true))
    }

    @Test
    fun reserveNavigationBeforeSplittingListAndDetails() {
        assertFalse(canSplitContent(900.dp - 80.dp, 640.dp, null))
        assertTrue(canSplitContent(920.dp - 80.dp, 640.dp, null))
        assertTrue(canSplitContent(1120.dp - 256.dp, 640.dp, null))
        assertFalse(canSplitContent(1200.dp, 399.dp, null))
    }

    @Test
    fun foldMustLeaveTwoUsableRegions() {
        fun canSplit(fold: FoldGap) = canSplitContent(680.dp, 760.dp, fold)
        assertTrue(canSplit(FoldGap(true, 320.dp, 360.dp)))
        assertTrue(canSplit(FoldGap(true, 340.dp, 340.dp)))
        assertFalse(canSplit(FoldGap(true, 280.dp, 300.dp)))
        assertFalse(canSplit(FoldGap(false, 340.dp, 360.dp)))
        assertFalse(canSplit(FoldGap(true, 360.dp, 320.dp)))
        assertFalse(canSplit(FoldGap(true, 680.dp, 680.dp)))
    }
}
