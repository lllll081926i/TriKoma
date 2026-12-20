package com.trikoma.app.sources.core

import android.content.Context
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable

/**
 * 侧边栏站点专属快捷指令（复用现有发现/收藏页面子 Tab，零重复造轮子）。
 */
sealed interface SourceQuickAction {
    data class SelectBrowseTab(val source: SourceId, val tabIndex: Int) : SourceQuickAction
    data object OpenEhFilter : SourceQuickAction
    data object OpenJmWatchHistory : SourceQuickAction
}

/**
 * TriKoma 支持的三大漫画源标识。
 * 保持简洁稳定的持久化 key，供数据库、下载目录、导航路由与侧边栏切换器统一使用。
 */
@Serializable
enum class SourceId(
    val dbKey: String,
    val displayName: String,
    val shortBadge: String,
    val accentHex: Long
) {
    NHENTAI("nhentai", "nHentai", "NH", 0xFFED2553),
    EHENTAI("ehentai", "E-Hentai", "EH", 0xFF4CAF50),
    JMCOMIC("jmcomic", "JMComic", "JM", 0xFFFF8F00);

    companion object {
        fun fromKey(key: String?): SourceId =
            entries.firstOrNull { it.dbKey.equals(key, ignoreCase = true) } ?: NHENTAI
    }
}

/**
 * 全局激活站点状态管理器（单一真源）。
 * 负责持久化当前激活站点以及各站点上次停留的子 Tab 索引，支持两段式冷启动按记忆站点分流。
 */
object SourceManager {
    private const val PREF_NAME = "TriKomaSources"
    private const val KEY_ACTIVE_SOURCE = "active_source"
    private fun tabKey(source: SourceId) = "last_tab_${source.dbKey}"

    private val _activeSource = MutableStateFlow(SourceId.NHENTAI)
    val activeSource: StateFlow<SourceId> = _activeSource.asStateFlow()

    private val _quickActions = MutableSharedFlow<SourceQuickAction>(extraBufferCapacity = 4)
    val quickActions: SharedFlow<SourceQuickAction> = _quickActions.asSharedFlow()

    fun emitQuickAction(action: SourceQuickAction) {
        _quickActions.tryEmit(action)
    }

    @Volatile
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val saved = context.applicationContext
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .getString(KEY_ACTIVE_SOURCE, SourceId.NHENTAI.dbKey)
            _activeSource.value = SourceId.fromKey(saved)
            initialized = true
        }
    }

    fun selectSource(context: Context, source: SourceId) {
        if (_activeSource.value == source) return
        _activeSource.value = source
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ACTIVE_SOURCE, source.dbKey)
            .apply()
    }

    fun getLastTabIndex(context: Context, source: SourceId): Int {
        return context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getInt(tabKey(source), 0)
            .coerceAtLeast(0)
    }

    fun setLastTabIndex(context: Context, source: SourceId, tabIndex: Int) {
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(tabKey(source), tabIndex.coerceAtLeast(0))
            .apply()
    }
}
