package com.trikoma.app.settings

import android.content.Context
import com.trikoma.app.R
import com.trikoma.app.sources.core.SourceId
import com.trikoma.app.ui.reader.ReaderDirectionMode

/**
 * 按站点独立记忆的默认阅读方向存储：
 * - JMComic 默认 VERTICAL（适配海量条漫）
 * - E-Hentai 默认 RTL（适配日漫/同人志单页翻阅）
 * - nHentai 优先继承旧版全局配置（zoomScrollType / use_rtl），无旧配置时默认 RTL
 */
object ReaderDirectionStore {
    private const val PREF_NAME = "Settings"
    private const val LEGACY_SCROLL_TYPE_KEY = "zoomScrollType"

    private fun keyFor(sourceId: SourceId): String = "reader_direction_${sourceId.dbKey}"

    fun get(context: Context, sourceId: SourceId): ReaderDirectionMode {
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(keyFor(sourceId), null)
        if (!saved.isNullOrBlank()) {
            runCatching { ReaderDirectionMode.valueOf(saved) }.getOrNull()?.let { return it }
        }
        return when (sourceId) {
            SourceId.JMCOMIC -> ReaderDirectionMode.VERTICAL
            SourceId.EHENTAI -> ReaderDirectionMode.RTL
            SourceId.NHENTAI -> {
                if (prefs.contains(LEGACY_SCROLL_TYPE_KEY)) {
                    when {
                        prefs.getInt(LEGACY_SCROLL_TYPE_KEY, 0) == 1 -> ReaderDirectionMode.VERTICAL
                        Global.useRtl() -> ReaderDirectionMode.RTL
                        else -> ReaderDirectionMode.LTR
                    }
                } else {
                    if (Global.useRtl()) ReaderDirectionMode.RTL else ReaderDirectionMode.LTR
                }
            }
        }
    }

    fun set(context: Context, sourceId: SourceId, mode: ReaderDirectionMode) {
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit().putString(keyFor(sourceId), mode.name)
        // nHentai 同步回写旧键以保持全局偏好兼容
        if (sourceId == SourceId.NHENTAI) {
            val rtlKey = appCtx.getString(R.string.preference_key_use_rtl)
            editor
                .putInt(LEGACY_SCROLL_TYPE_KEY, if (mode == ReaderDirectionMode.VERTICAL) 1 else 0)
                .putBoolean(rtlKey, mode == ReaderDirectionMode.RTL)
        }
        editor.apply()
        if (sourceId == SourceId.NHENTAI) {
            Global.reloadPreferencesOnly(appCtx)
        }
    }
}
