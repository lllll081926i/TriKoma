package com.trikoma.app.utility

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.trikoma.app.MainActivity
import com.trikoma.app.R
import com.trikoma.app.sources.core.SourceId

/**
 * 现代 Android 桌面长按快捷方式（App Shortcuts）：
 * 提供快速打开收藏页与一键直达 nHentai / E-Hentai / JMComic 站点入口。
 */
object AppShortcutsHelper {
    const val EXTRA_SHORTCUT_ACTION = "trikoma_shortcut_action"
    const val EXTRA_SHORTCUT_SOURCE = "trikoma_shortcut_source"
    const val ACTION_OPEN_FAVORITES = "open_favorites"
    const val ACTION_SWITCH_SOURCE = "switch_source"

    fun syncDynamicShortcuts(context: Context) {
        val appCtx = context.applicationContext
        runCatching {
            val favIntent = Intent(appCtx, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                putExtra(EXTRA_SHORTCUT_ACTION, ACTION_OPEN_FAVORITES)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            fun sourceIntent(source: SourceId) = Intent(appCtx, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                putExtra(EXTRA_SHORTCUT_ACTION, ACTION_SWITCH_SOURCE)
                putExtra(EXTRA_SHORTCUT_SOURCE, source.dbKey)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }

            val icon = IconCompat.createWithResource(appCtx, R.mipmap.ic_launcher)
            val shortcuts = listOf(
                ShortcutInfoCompat.Builder(appCtx, "sc_favorites")
                    .setShortLabel(appCtx.getString(R.string.shortcut_favorites))
                    .setIcon(icon)
                    .setIntent(favIntent)
                    .build(),
                ShortcutInfoCompat.Builder(appCtx, "sc_source_eh")
                    .setShortLabel(appCtx.getString(R.string.shortcut_switch_eh))
                    .setIcon(icon)
                    .setIntent(sourceIntent(SourceId.EHENTAI))
                    .build(),
                ShortcutInfoCompat.Builder(appCtx, "sc_source_jm")
                    .setShortLabel(appCtx.getString(R.string.shortcut_switch_jm))
                    .setIcon(icon)
                    .setIntent(sourceIntent(SourceId.JMCOMIC))
                    .build(),
                ShortcutInfoCompat.Builder(appCtx, "sc_source_nh")
                    .setShortLabel(appCtx.getString(R.string.shortcut_switch_nh))
                    .setIcon(icon)
                    .setIntent(sourceIntent(SourceId.NHENTAI))
                    .build()
            )
            ShortcutManagerCompat.setDynamicShortcuts(appCtx, shortcuts)
        }
    }
}
