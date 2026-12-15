package com.trikoma.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateManagerTest {

    @Test
    fun isNewerVersion_handlesReleaseAndSuffixes() {
        assertTrue(AppUpdateManager.isNewerVersion("v1.2.1", "1.2.0-release"))
        assertTrue(AppUpdateManager.isNewerVersion("1.3.0", "1.2.1-release"))
        assertTrue(AppUpdateManager.isNewerVersion("v2.0.0", "1.9.9-release"))
        assertFalse(AppUpdateManager.isNewerVersion("v1.2.0", "1.2.0-release"))
        assertFalse(AppUpdateManager.isNewerVersion("v1.1.9", "1.2.0-release"))
        assertTrue(AppUpdateManager.isNewerVersion("v1.2.1", "1.2.1-rc1"))
        assertTrue(AppUpdateManager.isNewerVersion("v1.2.1-rc2", "1.2.1-rc1"))
        assertFalse(AppUpdateManager.isNewerVersion("v1.2.1-rc1", "1.2.1-release"))
    }

    @Test
    fun extractTagFromReleaseLocation_parsesStandardAndMirroredRedirects() {
        assertEquals(
            "v1.2.1",
            AppUpdateManager.extractTagFromReleaseLocation(
                "https://github.com/lllll081926i/TriKoma/releases/tag/v1.2.1"
            )
        )
        assertEquals(
            "v1.3.0-rc1",
            AppUpdateManager.extractTagFromReleaseLocation(
                "https://gh-proxy.com/https://github.com/lllll081926i/TriKoma/releases/tag/v1.3.0-rc1?foo=bar"
            )
        )
        assertNull(
            AppUpdateManager.extractTagFromReleaseLocation(
                "https://github.com/lllll081926i/TriKoma/releases"
            )
        )
    }
}
