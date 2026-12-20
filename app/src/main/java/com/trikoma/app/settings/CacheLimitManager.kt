package com.trikoma.app.settings

import android.content.Context
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * 统一缓存上限管理（自动清理最旧文件）+ 预测性返回手势（Android 14+ 默认开启）+ 可选根部防误退开关。
 */
object CacheLimitManager {
    private const val PREF_NAME = "Settings"
    private const val KEY_CACHE_LIMIT_MB = "cache_limit_mb"
    private const val KEY_PREDICTIVE_BACK = "experimental_predictive_back"
    private const val KEY_DOUBLE_BACK_EXIT = "double_back_to_exit"

    /** 0 表示不限制；默认 512 MB */
    const val DEFAULT_CACHE_LIMIT_MB = 512

    val PRESET_LIMITS_MB: List<Int> = listOf(256, 512, 1024, 2048, 4096, 0)

    private val defaultPredictiveBack: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE

    private val _predictiveBackEnabled = MutableStateFlow(defaultPredictiveBack)
    val predictiveBackEnabled: StateFlow<Boolean> = _predictiveBackEnabled.asStateFlow()

    private val _doubleBackExitEnabled = MutableStateFlow(false)
    val doubleBackExitEnabled: StateFlow<Boolean> = _doubleBackExitEnabled.asStateFlow()

    @Volatile
    private var predictiveInit = false

    @JvmStatic
    fun getCacheLimitMb(context: Context): Int {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_CACHE_LIMIT_MB, DEFAULT_CACHE_LIMIT_MB).coerceAtLeast(0)
    }

    @JvmStatic
    fun setCacheLimitMb(context: Context, limitMb: Int) {
        context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_CACHE_LIMIT_MB, limitMb.coerceAtLeast(0))
            .apply()
    }

    /**
     * 为 Glide DiskLruCache 计算字节上限（不限制时给定 4 GB 上界，防止 DiskLruCache 拒绝 0）。
     */
    @JvmStatic
    fun getGlideDiskCacheLimitBytes(context: Context): Long {
        val mb = getCacheLimitMb(context)
        val effectiveMb = if (mb <= 0) 4096L else mb.toLong().coerceIn(64L, 4096L)
        return effectiveMb * 1024L * 1024L
    }

    /**
     * 当总缓存超过设定上限时，按最后修改时间从旧到新清理最旧缓存文件，直至回落到上限的 85%。
     * 自动保护 `updates/` 与 `http_cache/journal` 等关键文件，避免误删。
     */
    @JvmStatic
    fun enforceCacheLimit(context: Context): Long {
        val limitMb = getCacheLimitMb(context)
        if (limitMb <= 0) return 0L
        val limitBytes = limitMb.toLong() * 1024L * 1024L
        val targetBytes = (limitBytes * 85L) / 100L
        val cacheRoot = context.applicationContext.cacheDir ?: return 0L

        val files = ArrayList<File>(256)
        var totalSize = 0L
        fun collect(dir: File) {
            val children = dir.listFiles() ?: return
            for (f in children) {
                if (dir == cacheRoot && f.name == "updates") continue
                if (f.isDirectory) {
                    collect(f)
                } else if (f.isFile) {
                    val len = f.length()
                    totalSize += len
                    if (!f.name.equals("journal", ignoreCase = true) && !f.name.endsWith(".tmp")) {
                        files.add(f)
                    }
                }
            }
        }
        collect(cacheRoot)
        if (totalSize <= limitBytes) return 0L

        files.sortBy { it.lastModified() }
        var freed = 0L
        for (f in files) {
            if (totalSize - freed <= targetBytes) break
            val len = f.length()
            if (f.delete()) {
                freed += len
            }
        }
        return freed
    }

    @JvmStatic
    fun initPredictiveBack(context: Context) {
        if (predictiveInit) return
        synchronized(this) {
            if (predictiveInit) return
            val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            _predictiveBackEnabled.value = if (prefs.contains(KEY_PREDICTIVE_BACK)) {
                prefs.getBoolean(KEY_PREDICTIVE_BACK, defaultPredictiveBack)
            } else {
                defaultPredictiveBack
            }
            _doubleBackExitEnabled.value = prefs.getBoolean(KEY_DOUBLE_BACK_EXIT, false)
            predictiveInit = true
        }
    }

    @JvmStatic
    fun isPredictiveBackEnabled(context: Context): Boolean {
        initPredictiveBack(context)
        return _predictiveBackEnabled.value
    }

    @JvmStatic
    fun setPredictiveBackEnabled(context: Context, enabled: Boolean) {
        context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PREDICTIVE_BACK, enabled)
            .apply()
        _predictiveBackEnabled.value = enabled
        predictiveInit = true
    }

    @JvmStatic
    fun isDoubleBackExitEnabled(context: Context): Boolean {
        initPredictiveBack(context)
        return _doubleBackExitEnabled.value
    }

    @JvmStatic
    fun setDoubleBackExitEnabled(context: Context, enabled: Boolean) {
        context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DOUBLE_BACK_EXIT, enabled)
            .apply()
        _doubleBackExitEnabled.value = enabled
        predictiveInit = true
    }
}
