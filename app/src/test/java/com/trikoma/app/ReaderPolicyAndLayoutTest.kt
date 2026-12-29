package com.trikoma.app

import androidx.compose.ui.unit.dp
import com.trikoma.app.settings.Global
import com.trikoma.app.settings.Global.DataUsageType
import com.trikoma.app.sources.core.SourceId
import com.trikoma.app.ui.components.FoldGap
import com.trikoma.app.ui.reader.ReaderPane
import com.trikoma.app.ui.reader.readerImageName
import com.trikoma.app.ui.reader.readerPanes
import com.trikoma.app.ui.reader.reserveImageFile
import com.trikoma.app.utility.network.NetworkUtil.ConnectionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ReaderPolicyAndLayoutTest {
    @get:Rule val files = TemporaryFolder()

    @Test
    fun unknownNetworkUsesTheMoreRestrictivePolicy() {
        for (mobile in DataUsageType.entries) for (wifi in DataUsageType.entries) {
            assertEquals(mobile, Global.imagePolicy(ConnectionType.CELLULAR, mobile, wifi))
            assertEquals(wifi, Global.imagePolicy(ConnectionType.WIFI, mobile, wifi))
            assertEquals(minOf(mobile, wifi), Global.imagePolicy(ConnectionType.UNKNOWN, mobile, wifi))
        }
    }

    @Test
    fun bookUsesWiderPaneAndLeavesHingeUncovered() {
        val gap = FoldGap(true, 380.dp, 400.dp)
        val (page, controls) = readerPanes(920.dp, 600.dp, gap, false)
        assertEquals(ReaderPane(400.dp, 0.dp, 520.dp, 600.dp), page)
        assertEquals(ReaderPane(0.dp, 0.dp, 380.dp, 600.dp), controls)
        val center = FoldGap(true, 460.dp, 460.dp)
        assertEquals(460.dp, readerPanes(920.dp, 600.dp, center, true).first.x)
        assertEquals(0.dp, readerPanes(920.dp, 600.dp, center, false).first.x)
    }

    @Test
    fun tabletopDoesNotExpandPageAcrossShortTopPane() {
        val (page, controls) = readerPanes(720.dp, 480.dp, FoldGap(false, 162.dp, 170.dp), true)
        assertEquals(ReaderPane(0.dp, 0.dp, 720.dp, 162.dp), page)
        assertEquals(ReaderPane(0.dp, 170.dp, 720.dp, 310.dp), controls)
    }

    @Test
    fun repeatedExportsKeepOriginalAndDistinguishChapters() {
        val first = readerImageName(SourceId.JMCOMIC, "19", "a/b", 1, "png")
        val second = readerImageName(SourceId.JMCOMIC, "19", "c", 1, "png")
        assertFalse(first.contains('/'))
        assertNotEquals(first, second)
        val original = reserveImageFile(files.root, first).apply { writeText("原图") }
        val repeated = reserveImageFile(files.root, first)
        assertNotEquals(original, repeated)
        assertEquals("原图", original.readText())
        assertEquals("png", repeated.extension)
    }
}
