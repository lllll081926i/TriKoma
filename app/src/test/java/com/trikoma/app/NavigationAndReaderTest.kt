package com.trikoma.app

import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigationevent.NavigationEvent
import com.trikoma.app.sources.core.GalleryKey
import com.trikoma.app.sources.core.JmStripImage
import com.trikoma.app.sources.core.SourceId
import com.trikoma.app.sources.core.UnifiedGallerySummary
import com.trikoma.app.sources.core.UnifiedPageRequest
import com.trikoma.app.sources.core.stripImageModel
import com.trikoma.app.sources.core.stripSampleSize
import com.trikoma.app.ui.multisource.BrowseDensityMode
import com.trikoma.app.ui.multisource.FeedTabCache
import com.trikoma.app.ui.navigation.NClientRoute
import com.trikoma.app.ui.navigation.NavigationState
import com.trikoma.app.ui.navigation.Navigator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationAndReaderTest {
    private val home = NClientRoute.BrowseRoute()
    private val favorites = NClientRoute.FavoritesRoute
    private val downloads = NClientRoute.DownloadsRoute
    private val state = NavigationState(
        home, NavBackStack(home),
        listOf<NavKey>(home, favorites, downloads).associateWith { NavBackStack(it) }
    )
    private val navigator = Navigator(state)

    @Test
    fun previewMatchesCommittedBackAcrossTabsAndDetails() {
        navigator.navigate(favorites)
        navigator.navigate(NClientRoute.GalleryDetailRoute(45))
        navigator.navigate(downloads)
        repeat(3) {
            val preview = state.stacksInUse.flatMap { state.backStacks.getValue(it) }.dropLast(1)
            assertTrue(navigator.goBack())
            assertEquals(preview, state.stacksInUse.flatMap { state.backStacks.getValue(it) })
        }
        assertTrue(state.isAtTrueRoot)
        assertFalse(navigator.goBack())
    }

    @Test
    fun revisitingHomeClearsStaleTabHistory() {
        navigator.navigate(favorites)
        navigator.navigate(downloads)
        navigator.navigate(favorites)
        assertEquals(listOf(home, downloads, favorites), state.stacksInUse)
        navigator.navigate(home)
        navigator.navigate(downloads)
        assertTrue(navigator.goBack())
        assertEquals(home, state.topLevelRoute)
        assertFalse(navigator.goBack())
    }

    @Test
    fun drawerReplacesSettingsChildWithoutDuplicatingParent() {
        navigator.navigateDrawerDestination(NClientRoute.SettingsRoute)
        navigator.navigate(NClientRoute.SettingsSubRoute(1))
        navigator.navigateDrawerDestination(NClientRoute.SettingsRoute)
        assertEquals(listOf(home, NClientRoute.SettingsRoute), state.currentStack.toList())
        navigator.navigate(NClientRoute.UnifiedAccountHubRoute())
        assertTrue(navigator.goBack())
        assertEquals(NClientRoute.SettingsRoute, state.currentStack.last())
        assertTrue(navigator.goBack())
        assertTrue(state.isAtTrueRoot)
    }

    @Test
    fun physicalEdgesHaveOppositeDirectionsAndUnknownIsNeutral() {
        assertEquals(1, backSlideDirection(NavigationEvent.EDGE_LEFT))
        assertEquals(-1, backSlideDirection(NavigationEvent.EDGE_RIGHT))
        assertEquals(0, backSlideDirection(NavigationEvent.EDGE_NONE))
        assertEquals(0, backSlideDirection(-1))
    }

    @Test
    fun stripUsesDirectBitmapOnlyForSlicedStaticPages() {
        val page = UnifiedPageRequest.JmScrambled(0, "500000", "001.webp", "001.webp", 220980)
        assertEquals(JmStripImage(page), stripImageModel(page))
        listOf(page.copy(pageName = "001.GIF?v=1"), page.copy(speed = "1"), page.copy(chapterId = "10"))
            .forEach { assertSame(it, stripImageModel(it)) }
    }

    @Test
    fun stripSamplingKeepsNormalPagesAndBoundsOversizedBitmaps() {
        assertEquals(1, stripSampleSize(1080, 1600, 720, 1800))
        assertEquals(2, stripSampleSize(2160, 3200, 1080, 2700))
        assertEquals(4, stripSampleSize(1080, 15000, 720, 1800))
        assertEquals(1, stripSampleSize(2160, 3200, Int.MIN_VALUE, Int.MIN_VALUE))
    }

    @Test
    fun feedsAndFavoritesUseTheSameWindowBreakpoints() {
        val list = BrowseDensityMode.INFO_LIST
        assertEquals(1, list.columnsFor(360.dp))
        assertEquals(2, list.columnsFor(720.dp))
        assertEquals(3, list.columnsFor(1100.dp))
        assertEquals(2, BrowseDensityMode.GRID_2.columnsFor(719.dp))
        assertEquals(3, BrowseDensityMode.GRID_2.columnsFor(720.dp))
    }

    @Test
    fun trimmingRestoresOriginalFirstPageAndCursorTogether() {
        fun item(id: Int) = UnifiedGallerySummary(GalleryKey(SourceId.EHENTAI, "$id"), "$id", coverUrl = "")
        val tab = FeedTabCache()
        val first = (1..50).map(::item)
        tab.items.addAll(first)
        tab.hasNextPage = true
        tab.nextCursor = "next"
        tab.nextPageNumber = 2
        tab.recordFirstPageSnapshot()
        tab.items.addAll((51..380).map(::item))
        tab.trimToWindow()
        tab.hasNextPage = false
        tab.nextCursor = null
        tab.nextPageNumber = 9
        tab.trimBackToFirstPage()
        assertEquals(first, tab.items.toList())
        assertTrue(tab.hasNextPage)
        assertEquals("next", tab.nextCursor)
        assertEquals(2, tab.nextPageNumber)
    }
}
