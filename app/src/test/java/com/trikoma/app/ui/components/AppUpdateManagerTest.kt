package com.trikoma.app.ui.components

import com.trikoma.app.R
import com.trikoma.app.ui.components.AppUpdateManager.ReleaseAssetInfo
import com.trikoma.app.ui.components.AppUpdateManager.ReleaseInfo
import com.trikoma.app.ui.components.AppUpdateManager.UpdateUiState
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
        assertTrue(AppUpdateManager.shouldPerformAutoCheck(now + 60_000L, now))
        assertTrue(AppUpdateManager.shouldPerformAutoCheck(0L, now))
        assertFalse(AppUpdateManager.shouldPerformAutoCheck(now - 60_000L, now))
        assertFalse(AppUpdateManager.shouldPerformAutoCheck(now - AppUpdateManager.AUTO_CHECK_INTERVAL_MS + 1L, now))
        assertTrue(AppUpdateManager.shouldPerformAutoCheck(now - AppUpdateManager.AUTO_CHECK_INTERVAL_MS, now))
    }

    @Test
    fun previewRemovesMarkupAndTruncatesAtLineOrCharacterLimit() {
        val raw = "# TriKoma v2\n\n- **正文**\n* [记录](https://example.org)"
        assertEquals("•  正文\n•  记录", AppUpdateManager.cleanReleaseNotes(raw, "v2"))
        val lines = AppUpdateManager.cleanReleaseNotes("日志\n".repeat(50), "v2")
        assertEquals(12, lines.lines().size)
        assertTrue(lines.endsWith("…"))
        val text = AppUpdateManager.cleanReleaseNotes("a".repeat(899) + "📖", "v2")
        assertEquals("a".repeat(899) + "…", text)
    }

    @Test
    fun packageMustMatchAnEntireSupportedAbi() {
        fun asset(abi: String) = ReleaseAssetInfo("TriKoma_2.0.0_$abi.apk", "", 0)
        val assets = listOf(asset("x86_64"), asset("arm64-v8a"))
        assertNull(AppUpdateManager.selectAsset(assets, listOf("x86")))
        val all = assets + asset("universal")
        assertEquals(asset("universal"), AppUpdateManager.selectAsset(all, listOf("x86")))
        assertEquals(asset("arm64-v8a"), AppUpdateManager.selectAsset(all, listOf("arm64-v8a", "x86_64")))
    }

    @Test
    fun primaryActionFollowsInstallState() {
        val info = ReleaseInfo("v2", "", "", "", false, ReleaseAssetInfo("app.apk", "", 1024))
        val ready = UpdateUiState(release = info)
        assertEquals(R.string.update_download_install, updateAction(ready))
        assertEquals(R.string.update_retry_download, updateAction(ready.copy(errorMessage = R.string.download_update_failed)))
        assertEquals(R.string.update_install_now, updateAction(ready.copy(cachedApkPath = "app.apk")))
        assertEquals(R.string.update_release_page, updateAction(ready.copy(errorMessage = R.string.update_signature_mismatch)))
        assertEquals(R.string.update_release_page, updateAction(ready.copy(release = info.copy(matchedAsset = null))))
        assertTrue(ready.copy(isVerifying = true).busy)
        assertNull(ready.copy(isDownloading = true).progress)
        assertEquals(1f, ready.copy(totalBytes = 10, downloadedBytes = 11).progress)
    }
}
