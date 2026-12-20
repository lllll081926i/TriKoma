package com.trikoma.app.settings

import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.Immutable
import com.trikoma.app.sources.core.SourceId
import com.trikoma.app.sources.eh.EhCookieStore
import com.trikoma.app.sources.eh.EhNetwork
import com.trikoma.app.sources.jm.JmNetwork
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetSocketAddress
import java.net.Proxy
import java.util.concurrent.TimeUnit

enum class AppProxyType(val prefValue: String, val displayLabel: String) {
    NONE("none", "直连（遵循系统）"),
    HTTP("http", "HTTP 代理"),
    SOCKS("socks", "SOCKS5 代理");

    companion object {
        fun fromPref(raw: String?): AppProxyType =
            entries.firstOrNull { it.prefValue.equals(raw, ignoreCase = true) } ?: NONE
    }
}

@Immutable
data class AppProxyConfig(
    val type: AppProxyType = AppProxyType.NONE,
    val host: String = "",
    val port: Int = 7890
) {
    val isActive: Boolean
        get() = type != AppProxyType.NONE && host.isNotBlank() && port in 1..65535

    fun summaryText(): String = when {
        !isActive -> type.displayLabel
        else -> "${type.prefValue.uppercase()}://$host:$port"
    }

    fun toJavaProxy(): Proxy? {
        if (!isActive) return null
        val javaType = when (type) {
            AppProxyType.HTTP -> Proxy.Type.HTTP
            AppProxyType.SOCKS -> Proxy.Type.SOCKS
            AppProxyType.NONE -> return null
        }
        return Proxy(javaType, InetSocketAddress.createUnresolved(host.trim(), port))
    }
}

enum class SiteProxyMode(val prefValue: String, val displayLabel: String) {
    FOLLOW_GLOBAL("follow_global", "跟随全局代理"),
    DIRECT("direct", "强制直连（不走代理）"),
    CUSTOM("custom", "独立代理");

    companion object {
        fun fromPref(raw: String?): SiteProxyMode =
            entries.firstOrNull { it.prefValue.equals(raw, ignoreCase = true) } ?: FOLLOW_GLOBAL
    }
}

@Immutable
data class SiteProxyOverride(
    val mode: SiteProxyMode = SiteProxyMode.FOLLOW_GLOBAL,
    val customConfig: AppProxyConfig = AppProxyConfig()
) {
    fun summaryText(): String = when (mode) {
        SiteProxyMode.FOLLOW_GLOBAL -> mode.displayLabel
        SiteProxyMode.DIRECT -> mode.displayLabel
        SiteProxyMode.CUSTOM -> if (customConfig.isActive) customConfig.summaryText() else "独立代理（未配置）"
    }
}

@Immutable
data class SiteDiagnosticItem(
    val id: String,
    val label: String,
    val target: String,
    val reachable: Boolean,
    val latencyMs: Long,
    val detail: String = ""
)

/**
 * 全局应用内代理（支持按站点覆写：跟随全局 / 强制直连 / 独立代理）与三站连通性一键诊断中心：
 * - 支持 HTTP / SOCKS5 独立代理并热刷新 nHentai / E-Hentai / JMComic 全部 OkHttpClient（零重启生效）；
 * - 三站可按需独立覆写代理策略（如 NH/EH 走代理，JM 强制直连）；
 * - 并发实测三站 API + JM 图床连通性与真实毫秒延迟。
 */
object ProxyManager {
    private const val PREF_NAME = "Settings"
    private const val KEY_TYPE = "app_proxy_type"
    private const val KEY_HOST = "app_proxy_host"
    private const val KEY_PORT = "app_proxy_port"
    private fun siteModeKey(source: SourceId) = "site_proxy_mode_${source.dbKey}"
    private fun siteTypeKey(source: SourceId) = "site_proxy_type_${source.dbKey}"
    private fun siteHostKey(source: SourceId) = "site_proxy_host_${source.dbKey}"
    private fun sitePortKey(source: SourceId) = "site_proxy_port_${source.dbKey}"

    @Volatile
    private var initialized = false

    private val _config = MutableStateFlow(AppProxyConfig())
    val config: StateFlow<AppProxyConfig> = _config.asStateFlow()

    private val _siteOverrides = MutableStateFlow<Map<SourceId, SiteProxyOverride>>(emptyMap())
    val siteOverrides: StateFlow<Map<SourceId, SiteProxyOverride>> = _siteOverrides.asStateFlow()

    @JvmStatic
    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val p = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            _config.value = AppProxyConfig(
                type = AppProxyType.fromPref(p.getString(KEY_TYPE, AppProxyType.NONE.prefValue)),
                host = p.getString(KEY_HOST, "").orEmpty().trim(),
                port = p.getInt(KEY_PORT, 7890).coerceIn(1, 65535)
            )
            val overrides = HashMap<SourceId, SiteProxyOverride>(SourceId.entries.size)
            for (src in SourceId.entries) {
                val mode = SiteProxyMode.fromPref(p.getString(siteModeKey(src), SiteProxyMode.FOLLOW_GLOBAL.prefValue))
                val custom = AppProxyConfig(
                    type = AppProxyType.fromPref(p.getString(siteTypeKey(src), AppProxyType.HTTP.prefValue)),
                    host = p.getString(siteHostKey(src), "").orEmpty().trim(),
                    port = p.getInt(sitePortKey(src), 7890).coerceIn(1, 65535)
                )
                overrides[src] = SiteProxyOverride(mode = mode, customConfig = custom)
            }
            _siteOverrides.value = overrides
            initialized = true
        }
    }

    fun getSiteOverride(context: Context? = null, sourceId: SourceId): SiteProxyOverride {
        if (context != null) init(context)
        return _siteOverrides.value[sourceId] ?: SiteProxyOverride()
    }

    @JvmStatic
    fun currentJavaProxy(context: Context? = null): Proxy? {
        if (context != null) init(context)
        return _config.value.toJavaProxy()
    }

    @JvmStatic
    fun currentJavaProxyFor(context: Context? = null, sourceId: SourceId): Proxy? {
        if (context != null) init(context)
        val ov = _siteOverrides.value[sourceId] ?: return _config.value.toJavaProxy()
        return when (ov.mode) {
            SiteProxyMode.FOLLOW_GLOBAL -> _config.value.toJavaProxy()
            SiteProxyMode.DIRECT -> Proxy.NO_PROXY
            SiteProxyMode.CUSTOM -> ov.customConfig.toJavaProxy()
        }
    }

    @JvmStatic
    fun applyProxy(builder: OkHttpClient.Builder, context: Context? = null): OkHttpClient.Builder {
        val p = currentJavaProxy(context)
        if (p != null) {
            builder.proxy(p)
        }
        return builder
    }

    @JvmStatic
    fun applyProxy(builder: OkHttpClient.Builder, context: Context?, sourceId: SourceId): OkHttpClient.Builder {
        val p = currentJavaProxyFor(context, sourceId)
        if (p != null) {
            builder.proxy(p)
        }
        return builder
    }

    fun updateConfig(context: Context, newConfig: AppProxyConfig) {
        val appCtx = context.applicationContext
        val clean = newConfig.copy(
            host = newConfig.host.trim(),
            port = newConfig.port.coerceIn(1, 65535)
        )
        appCtx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_TYPE, clean.type.prefValue)
            .putString(KEY_HOST, clean.host)
            .putInt(KEY_PORT, clean.port)
            .apply()
        _config.value = clean
        initialized = true
        // 热重建三站全部 OkHttpClient，使代理变更零重启立刻生效
        Global.reloadHttpClient(appCtx)
        EhNetwork.resetClients()
        JmNetwork.resetClients()
    }

    fun updateSiteOverride(context: Context, sourceId: SourceId, override: SiteProxyOverride) {
        val appCtx = context.applicationContext
        init(appCtx)
        val cleanCustom = override.customConfig.copy(
            host = override.customConfig.host.trim(),
            port = override.customConfig.port.coerceIn(1, 65535)
        )
        val clean = override.copy(customConfig = cleanCustom)
        appCtx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putString(siteModeKey(sourceId), clean.mode.prefValue)
            .putString(siteTypeKey(sourceId), cleanCustom.type.prefValue)
            .putString(siteHostKey(sourceId), cleanCustom.host)
            .putInt(sitePortKey(sourceId), cleanCustom.port)
            .apply()
        _siteOverrides.value = _siteOverrides.value.toMutableMap().apply { put(sourceId, clean) }
        when (sourceId) {
            SourceId.NHENTAI -> Global.reloadHttpClient(appCtx)
            SourceId.EHENTAI -> EhNetwork.resetClients()
            SourceId.JMCOMIC -> JmNetwork.resetClients()
        }
    }

    fun isValidHostPort(host: String, portText: String): Boolean {
        val h = host.trim()
        val p = portText.trim().toIntOrNull() ?: return false
        return h.isNotEmpty() && !h.contains(' ') && !h.contains("://") && p in 1..65535
    }

    /**
     * 并发一键诊断三站与图床真实可达性与延迟（每路独立 5s 短超时，避免单路阻塞）。
     */
    suspend fun runFullDiagnostics(context: Context): List<SiteDiagnosticItem> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        init(appCtx)
        EhCookieStore.ensureInit(appCtx)
        JmNetwork.ensureInit(appCtx)

        fun probeClientFor(sourceId: SourceId): OkHttpClient = applyProxy(
            OkHttpClient.Builder()
                .connectionPool(Global.getSharedConnectionPool())
                .connectTimeout(4, TimeUnit.SECONDS)
                .readTimeout(5, TimeUnit.SECONDS)
                .callTimeout(6, TimeUnit.SECONDS)
                .retryOnConnectionFailure(false),
            appCtx,
            sourceId
        ).build()

        val nhProbe = probeClientFor(SourceId.NHENTAI)
        val ehProbe = probeClientFor(SourceId.EHENTAI)
        val jmImgProbe = probeClientFor(SourceId.JMCOMIC)

        suspend fun probeHttp(
            id: String,
            label: String,
            url: String,
            client: OkHttpClient,
            headOnly: Boolean = false
        ): SiteDiagnosticItem {
            val t0 = SystemClock.elapsedRealtime()
            return try {
                val rb = Request.Builder()
                    .url(url)
                    .header("User-Agent", EhCookieStore.activeUserAgent(appCtx))
                val req = if (headOnly) rb.head().build() else rb.get().build()
                client.newCall(req).execute().use { resp ->
                    val dt = (SystemClock.elapsedRealtime() - t0).coerceAtLeast(1L)
                    val ok = resp.code in 200..499
                    SiteDiagnosticItem(
                        id = id,
                        label = label,
                        target = url.removePrefix("https://").substringBefore('/'),
                        reachable = ok,
                        latencyMs = if (ok) dt else Long.MAX_VALUE,
                        detail = "HTTP ${resp.code}"
                    )
                }
            } catch (e: Exception) {
                val err = when (e) {
                    is java.net.SocketTimeoutException -> "超时"
                    is java.net.UnknownHostException -> "DNS 失败"
                    is javax.net.ssl.SSLException -> "TLS 失败"
                    else -> e.message?.take(22) ?: "不可达"
                }
                SiteDiagnosticItem(
                    id = id,
                    label = label,
                    target = url.removePrefix("https://").substringBefore('/'),
                    reachable = false,
                    latencyMs = Long.MAX_VALUE,
                    detail = err
                )
            }
        }

        val jmApiHost = JmNetwork.activeApiHost
        val jmImgHost = JmNetwork.activeImgHost

        coroutineScope {
            listOf(
                async { probeHttp("nh", "nHentai API", "https://nhentai.net/api/v2/galleries?page=1", client = nhProbe) },
                async { probeHttp("eh", "E-Hentai", "https://e-hentai.org/", client = ehProbe, headOnly = true) },
                async {
                    val exClient = EhNetwork.getNoRedirectClient(appCtx).newBuilder()
                        .connectTimeout(4, TimeUnit.SECONDS)
                        .readTimeout(5, TimeUnit.SECONDS)
                        .callTimeout(6, TimeUnit.SECONDS)
                        .build()
                    probeHttp("ex", "ExHentai", "https://exhentai.org/", client = exClient, headOnly = true)
                },
                async {
                    val jmClient = JmNetwork.getApiClient(appCtx).newBuilder()
                        .connectTimeout(4, TimeUnit.SECONDS)
                        .readTimeout(5, TimeUnit.SECONDS)
                        .callTimeout(6, TimeUnit.SECONDS)
                        .build()
                    probeHttp("jm_api", "JMComic API", "https://$jmApiHost/setting", client = jmClient)
                },
                async { probeHttp("jm_img", "JMComic 图床", "$jmImgHost/media/albums/blank.jpg", client = jmImgProbe, headOnly = true) }
            ).awaitAll()
        }
    }
}
