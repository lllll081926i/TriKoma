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

    @Test
    fun normalizeMirrorUrl_rejectsInsecureHttpAndNormalizesHttps() {
        assertEquals("", AppUpdateManager.normalizeMirrorUrl(""))
        assertEquals("", AppUpdateManager.normalizeMirrorUrl("http://evil.example.com/"))
        assertEquals("", AppUpdateManager.normalizeMirrorUrl("HTTP://mirror.test"))
        assertEquals("", AppUpdateManager.normalizeMirrorUrl("ftp://mirror.test"))
        assertEquals("https://gh-proxy.com/", AppUpdateManager.normalizeMirrorUrl("gh-proxy.com"))
        assertEquals("https://gh-proxy.com/", AppUpdateManager.normalizeMirrorUrl("https://gh-proxy.com"))
        assertEquals("https://gh-proxy.com/", AppUpdateManager.normalizeMirrorUrl("  https://gh-proxy.com/  "))
    }

    @Test
    fun shouldPerformAutoCheck_enforcesIntervalThrottle() {
        val now = 1_700_000_000_000L
        assertTrue(AppUpdateManager.shouldPerformAutoCheck(0L, now))
        assertFalse(AppUpdateManager.shouldPerformAutoCheck(now - 60_000L, now))
        assertFalse(AppUpdateManager.shouldPerformAutoCheck(now - AppUpdateManager.AUTO_CHECK_INTERVAL_MS + 1L, now))
        assertTrue(AppUpdateManager.shouldPerformAutoCheck(now - AppUpdateManager.AUTO_CHECK_INTERVAL_MS, now))
    }
}
