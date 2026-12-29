package com.trikoma.app

import android.content.res.Configuration
import androidx.core.content.FileProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class UpdateIntegrationTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun updateCacheResolvesToInstallerContentUri() {
        val file = File(context.cacheDir, "updates/TriKoma_universal.apk")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
        assertEquals("content", uri.scheme)
        assertEquals("/update_apks/${file.name}", uri.path)
        assertEquals("application/vnd.android.package-archive", context.contentResolver.getType(uri))
    }

    @Test
    fun updateStatusUsesTheActiveLanguage() {
        fun label(locale: Locale) = context.createConfigurationContext(
            Configuration(context.resources.configuration).apply { setLocale(locale) }
        ).getString(R.string.update_checking)
        assertEquals("正在检查更新…", label(Locale.SIMPLIFIED_CHINESE))
        assertEquals("正在檢查更新…", label(Locale.TRADITIONAL_CHINESE))
        assertEquals("Checking for updates…", label(Locale.ENGLISH))
    }
}
