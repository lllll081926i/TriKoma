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
    private const val KEY_LAST_CACHE_ENFORCE_MS = "last_cache_enforce_ms"
    private const val CACHE_ENFORCE_INTERVAL_MS = 24L * 3600L * 1000L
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
     * 启动时节流调用：距上次裁剪不足 24 小时直接跳过，避免每次冷启动全盘遍历缓存目录。
     */
    @JvmStatic
    fun enforceCacheLimitIfDue(context: Context): Long {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val last = prefs.getLong(KEY_LAST_CACHE_ENFORCE_MS, 0L)
        if (last > 0L && (now - last) < CACHE_ENFORCE_INTERVAL_MS) return 0L
        prefs.edit().putLong(KEY_LAST_CACHE_ENFORCE_MS, now).apply()
        return enforceCacheLimit(context)
    }

    /**
     * 当总缓存（含 Glide 的 `image_cache`）超过设定上限时：
     * 1. 优先按最后修改时间清理非 DiskLruCache 管理的散落缓存文件（如 `jm_descrambled/`、`share/`），直至回落到上限的 85%；
     * 2. 若仅清理散落文件后总占用仍超限（例如用户调低了缓存上限而 Glide 磁盘池尚在当前会话中未重建），
     *    则通过官方 API `Glide.get(ctx).clearDiskCache()` 安全清空，全程绝不绕过 DiskLruCache 直接删 `image_cache` 内部文件。
     */
    @JvmStatic
    fun enforceCacheLimit(context: Context): Long {
        val limitMb = getCacheLimitMb(context)
        if (limitMb <= 0) return 0L
        val limitBytes = limitMb.toLong() * 1024L * 1024L
        val targetBytes = (limitBytes * 85L) / 100L
        val appCtx = context.applicationContext
        val cacheRoot = appCtx.cacheDir ?: return 0L

        val managedDirs = setOf("updates", "http_cache", "image_cache")
        val files = ArrayList<File>(256)
        var unmanagedSize = 0L
        fun collectUnmanaged(dir: File) {
            val children = dir.listFiles() ?: return
            for (f in children) {
                if (dir == cacheRoot && f.name in managedDirs) continue
                if (f.isDirectory) {
                    collectUnmanaged(f)
                } else if (f.isFile) {
                    val len = f.length()
                    unmanagedSize += len
                    if (!f.name.equals("journal", ignoreCase = true) && !f.name.endsWith(".tmp")) {
                        files.add(f)
                    }
                }
            }
        }
        collectUnmanaged(cacheRoot)

        val glideCacheDir = File(cacheRoot, "image_cache")
        val glideSize = if (glideCacheDir.exists()) Global.recursiveSize(glideCacheDir) else 0L
        val totalSize = unmanagedSize + glideSize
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
        if (totalSize - freed > limitBytes && glideSize > 0L) {
            runCatching {
                com.bumptech.glide.Glide.get(appCtx).clearDiskCache()
                freed += glideSize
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
