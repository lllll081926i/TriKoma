package com.trikoma.app.sources.jm

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import android.util.Base64
import androidx.compose.runtime.Immutable
import com.trikoma.app.settings.AuthStateStore
import com.trikoma.app.settings.Global
import com.trikoma.app.settings.ProxyManager
import com.trikoma.app.settings.SecurePrefsCrypto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.ResponseBody.Companion.toResponseBody
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

@Immutable
data class JmNodeProbeResult(
    val host: String,
    val reachable: Boolean,
    val latencyMs: Long,
    val imgHost: String = "",
    val error: String = ""
)

@Serializable
@Immutable
data class JmUserProfile(
    val uid: String = "",
    val username: String = "",
    val email: String = "",
    val avatar: String = "",
    val level: Int = 0,
    val levelName: String = "",
    val coin: Int = 0,
    val exp: Int = 0,
    val nextLevelExp: Int = 0,
    val favoritesCount: Int = 0,
    val favoritesMax: Int = 0
) {
    val isLoggedIn: Boolean get() = uid.isNotBlank() && username.isNotBlank()
}

/**
 * JMComic 网络核心：
 * 1. 复用全局 OkHttp ConnectionPool；
 * 2. Host 无关持久化 CookieJar（AVS 跨所有镜像域名生效）；
 * 3. 请求级 MD5 Token 签名 + 响应级 AES-256-ECB 严格解密校验（绝不吞错放行假阳性）；
 * 4. 多源动态镜像发现 + 真并发端到端延迟测速 + 最优 API/图床节点自动优选与毫秒级竞速容灾。
 */
object JmNetwork {
    private const val PREF_NAME = "TriKomaJmPrefs"
    private const val KEY_API_HOST = "api_host"
    private const val KEY_IMG_HOST = "img_host"
    private const val KEY_IMG_SHUNT = "img_shunt"
    private const val KEY_COOKIES = "cookies_serialized"
    private const val KEY_USER_JSON = "user_profile_json"
    private const val KEY_CRED_U = "cred_u"
    private const val KEY_CRED_P = "cred_p"
    private const val KEY_EXTRA_DOMAINS = "extra_domains"

    private val REMOTE_DOMAIN_DISCOVERY_URLS = listOf(
        "https://proxy-api.prohibitorum.top/jm-mobile-api",
        "https://jm365.work/jm-domains.txt",
        "https://raw.githubusercontent.com/hect0x7/JMComic-Crawler-Python/master/assets/domains.txt"
    )

    val SEED_API_DOMAINS: List<String> = listOf(
        "www.cdngwc.cc",
        "www.cdnhth.club",
        "www.cdnbea.net",
        "www.cdnzack.cc",
        "www.jmapiproxyxxx.vip",
        "www.cdnxxx-proxy.xyz",
        "www.jmeadpoolcdn.life",
        "www.cdnmhws.cc",
        "www.cdnmhwscc.vip",
        "www.cdnsha.org"
    )

    private val FALLBACK_IMG_HOSTS: List<String> = listOf(
        "https://cdn-msp2.jmapiproxy1.cc",
        "https://cdn-msp.jmapiproxy1.cc",
        "https://cdn-msp3.jmapiproxy1.cc",
        "https://cdn-msp.jmapiproxy2.cc",
        "https://cdn-msp2.jmapiproxy2.cc",
        "https://cdn-msp3.jmapiproxy2.cc",
        "https://cdn-msp.jmapinodeudzn.net"
    )

    private const val DEFAULT_IMG_HOST = "https://cdn-msp2.jmapiproxy1.cc"

    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        allowTrailingComma = true
    }

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var apiClientInstance: OkHttpClient? = null

    @Volatile
    private var imageClientInstance: OkHttpClient? = null

    private val cookieMap = ConcurrentHashMap<String, String>()

    private val _userProfile = MutableStateFlow(JmUserProfile())
    val userProfile: StateFlow<JmUserProfile> = _userProfile.asStateFlow()

    private val _activeApiHostFlow = MutableStateFlow(SEED_API_DOMAINS.first())
    val activeApiHostFlow: StateFlow<String> = _activeApiHostFlow.asStateFlow()

    private val _activeImgHostFlow = MutableStateFlow(DEFAULT_IMG_HOST)
    val activeImgHostFlow: StateFlow<String> = _activeImgHostFlow.asStateFlow()

    private val _lastProbeResultsFlow = MutableStateFlow<List<JmNodeProbeResult>>(emptyList())
    val lastProbeResultsFlow: StateFlow<List<JmNodeProbeResult>> = _lastProbeResultsFlow.asStateFlow()

    private val _isProbingFlow = MutableStateFlow(false)
    val isProbingFlow: StateFlow<Boolean> = _isProbingFlow.asStateFlow()

    private val _nodeRevisionFlow = MutableStateFlow(0)
    val nodeRevisionFlow: StateFlow<Int> = _nodeRevisionFlow.asStateFlow()

    @Volatile
    var activeApiHost: String = SEED_API_DOMAINS.first()
        private set

    @Volatile
    private var lastRemoteDiscoveryMs: Long = 0L

    @Volatile
    var lastProbeCompletedMs: Long = 0L
        private set

    @Volatile
    var activeImgHost: String = DEFAULT_IMG_HOST
        private set

    @Volatile
    var activeImgShunt: Int = 1
        private set

    private val probeMutex = Mutex()

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun ensureInit(context: Context) {
        if (appContext != null) return
        synchronized(this) {
            if (appContext != null) return
            val ctx = context.applicationContext
            appContext = ctx
            val p = prefs(ctx)
            activeApiHost = p.getString(KEY_API_HOST, SEED_API_DOMAINS.first())
                ?.takeIf { it.isNotBlank() } ?: SEED_API_DOMAINS.first()
            _activeApiHostFlow.value = activeApiHost
            activeImgHost = p.getString(KEY_IMG_HOST, DEFAULT_IMG_HOST)
                ?.takeIf { it.isNotBlank() } ?: DEFAULT_IMG_HOST
            _activeImgHostFlow.value = activeImgHost
            activeImgShunt = p.getInt(KEY_IMG_SHUNT, 1).coerceIn(1, 4)

            // Restore persisted cookies (AES-256-GCM 硬件加密)
            val rawCookies = SecurePrefsCrypto.decrypt(p.getString(KEY_COOKIES, ""))
            if (rawCookies.isNotBlank()) {
                rawCookies.split(";").forEach { pair ->
                    val idx = pair.indexOf('=')
                    if (idx > 0) {
                        val k = pair.substring(0, idx).trim()
                        val v = pair.substring(idx + 1).trim()
                        if (k.isNotEmpty()) cookieMap[k] = v
                    }
                }
            }

            // Restore user profile
            val userJson = p.getString(KEY_USER_JSON, null)
            if (!userJson.isNullOrBlank()) {
                runCatching { json.decodeFromString(JmUserProfile.serializer(), userJson) }
                    .onSuccess { _userProfile.value = it }
            }
        }
    }

    fun isLoggedIn(context: Context): Boolean {
        ensureInit(context)
        return _userProfile.value.isLoggedIn && cookieMap.containsKey("AVS")
    }

    fun getBaseUrl(context: Context): String {
        ensureInit(context)
        val host = activeApiHost.removePrefix("https://").removePrefix("http://").trimEnd('/')
        return "https://$host"
    }

    fun setApiHost(context: Context, host: String) {
        ensureInit(context)
        val clean = normalizeHost(host) ?: return
        val changed = !clean.equals(activeApiHost, ignoreCase = true)
        activeApiHost = clean
        _activeApiHostFlow.value = clean
        prefs(context).edit().putString(KEY_API_HOST, clean).apply()
        if (changed) {
            _nodeRevisionFlow.value = _nodeRevisionFlow.value + 1
        }
    }

    fun setImgHost(context: Context, imgHost: String) {
        ensureInit(context)
        val clean = imgHost.trim().trimEnd('/')
        if (clean.isEmpty()) return
        val normalized = if (clean.startsWith("http://") || clean.startsWith("https://")) clean else "https://$clean"
        activeImgHost = normalized
        _activeImgHostFlow.value = normalized
        prefs(context).edit().putString(KEY_IMG_HOST, normalized).apply()
    }

    fun setImgShunt(context: Context, shunt: Int) {
        ensureInit(context)
        activeImgShunt = shunt.coerceIn(1, 4)
        prefs(context).edit().putInt(KEY_IMG_SHUNT, activeImgShunt).apply()
    }

    fun saveUserProfile(context: Context, profile: JmUserProfile) {
        ensureInit(context)
        if (_userProfile.value.uid != profile.uid) {
            com.trikoma.app.settings.UnifiedDetailCache.invalidate(com.trikoma.app.sources.core.SourceId.JMCOMIC)
        }
        _userProfile.value = profile
        prefs(context).edit()
            .putString(KEY_USER_JSON, json.encodeToString(JmUserProfile.serializer(), profile))
            .apply()
        AuthStateStore.notifyChanged()
    }

    fun saveCredentials(context: Context, username: String, password: String) {
        ensureInit(context)
        val encU = SecurePrefsCrypto.encrypt(username)
        val encP = SecurePrefsCrypto.encrypt(password)
        prefs(context).edit().putString(KEY_CRED_U, encU).putString(KEY_CRED_P, encP).apply()
    }

    fun getSavedCredentials(context: Context): Pair<String, String>? {
        ensureInit(context)
        val p = prefs(context)
        val u = SecurePrefsCrypto.decrypt(p.getString(KEY_CRED_U, null))
        val pw = SecurePrefsCrypto.decrypt(p.getString(KEY_CRED_P, null))
        return if (u.isNotBlank() && pw.isNotBlank()) u to pw else null
    }

    fun clearSession(context: Context) {
        ensureInit(context)
        cookieMap.clear()
        _userProfile.value = JmUserProfile()
        com.trikoma.app.settings.UnifiedDetailCache.invalidate(com.trikoma.app.sources.core.SourceId.JMCOMIC)
        prefs(context).edit()
            .remove(KEY_COOKIES)
            .remove(KEY_USER_JSON)
            .remove(KEY_CRED_U)
            .remove(KEY_CRED_P)
            .apply()
        AuthStateStore.notifyChanged()
    }

    private fun normalizeHost(raw: String): String? {
        val clean = raw.trim()
            .trim('"', '\'', ',', '[', ']')
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore('/')
            .trim()
            .lowercase()
        if (clean.length !in 4..80) return null
        if (!clean.contains('.') || clean.contains(' ') || clean.contains(':')) return null
        return clean
    }

    private fun mergeExtraDomains(context: Context, newDomains: Collection<String>) {
        if (newDomains.isEmpty()) return
        val existing = prefs(context).getString(KEY_EXTRA_DOMAINS, "").orEmpty()
            .split(",")
            .mapNotNull { normalizeHost(it) }
        val merged = LinkedHashSet<String>()
        newDomains.mapNotNull { normalizeHost(it) }.forEach { merged.add(it) }
        existing.forEach { merged.add(it) }
        val trimmed = merged.take(24)
        prefs(context).edit().putString(KEY_EXTRA_DOMAINS, trimmed.joinToString(",")).apply()
    }

    fun getAllCandidateDomains(context: Context): List<String> {
        ensureInit(context)
        val extra = prefs(context).getString(KEY_EXTRA_DOMAINS, "")
            .orEmpty()
            .split(",")
            .mapNotNull { normalizeHost(it) }
        val ordered = LinkedHashSet<String>()
        normalizeHost(activeApiHost)?.let { ordered.add(it) }
        ordered.addAll(extra)
        ordered.addAll(SEED_API_DOMAINS)
        return ordered.toList()
    }

    private fun persistCookies() {
        val ctx = appContext ?: return
        val serialized = cookieMap.entries.joinToString(";") { "${it.key}=${it.value}" }
        prefs(ctx).edit().putString(KEY_COOKIES, SecurePrefsCrypto.encrypt(serialized)).apply()
    }

    /**
     * Host 无关的持久化 CookieJar：保证 AVS 等登录 Cookie 在多镜像切换后依然有效。
     */
    private val hostAgnosticCookieJar = object : CookieJar {
        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            var changed = false
            for (c in cookies) {
                if (c.value.isNotEmpty() && c.value != "deleted") {
                    cookieMap[c.name] = c.value
                    changed = true
                }
            }
            if (changed) persistCookies()
        }

        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            if (cookieMap.isEmpty()) return emptyList()
            val host = url.host
            return cookieMap.entries.mapNotNull { (k, v) ->
                runCatching {
                    Cookie.Builder()
                        .name(k)
                        .value(v)
                        .domain(host)
                        .path("/")
                        .build()
                }.getOrNull()
            }
        }
    }

    /**
     * 请求签名 + 响应 AES-256-ECB 严格解密拦截器：
     * 严禁吞掉解密或格式异常，彻底杜绝损坏代理/污染域名被误判为 HTTP 200 健康节点。
     */
    private val jmCryptoInterceptor = Interceptor { chain ->
        val ts = System.currentTimeMillis() / 1000L
        val token = JmCrypto.generateToken(ts)
        val orig = chain.request()
        val signedReq = orig.newBuilder()
            .header("tokenparam", "$ts,${JmCrypto.API_VERSION}")
            .header("token", token)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Mobile")
            .build()

        val response = chain.proceed(signedReq)
        val path = orig.url.encodedPath
        // chapter_view_template 返回的是 HTML 模板，不走 AES 解密
        if (path.contains("chapter_view_template") || !response.isSuccessful) {
            return@Interceptor response
        }

        val body = response.body
        val rawStr = body.string()
        val trimmed = rawStr.trimStart()
        if (trimmed.isBlank() || !trimmed.startsWith("{")) {
            throw IOException("JM API returned non-JSON body")
        }

        val root = try {
            json.parseToJsonElement(trimmed).jsonObject
        } catch (e: Exception) {
            throw IOException("JM API JSON parse failed", e)
        }
        val code = root["code"]?.jsonPrimitive?.intOrNull
            ?: throw IOException("JM API missing status code")
        val errorMsg = root["errorMsg"]?.jsonPrimitive?.contentOrNull.orEmpty()
        if (code != 200) {
            throw JmRejectedRequest(errorMsg.ifBlank { "JM API error code=$code" })
        }
        val dataElem = root["data"]
            ?: throw IOException("JM API missing data field")

        if (dataElem !is JsonObject && dataElem !is JsonArray) {
            val enc = dataElem.jsonPrimitive.contentOrNull.orEmpty().trim()
            if (enc.isEmpty()) {
                throw IOException("JM API empty encrypted payload")
            }
            if (!enc.startsWith("{") && !enc.startsWith("[")) {
                val decrypted = try {
                    JmCrypto.decryptResponseData(enc, token).trim()
                } catch (e: Exception) {
                    throw IOException("JM response AES decrypt failed", e)
                }
                if (!(decrypted.startsWith("{") || decrypted.startsWith("["))) {
                    throw IOException("JM decrypted payload is not JSON")
                }
                return@Interceptor response.newBuilder()
                    .body(decrypted.toResponseBody("application/json; charset=utf-8".toMediaType()))
                    .build()
            }
            return@Interceptor response.newBuilder()
                .body(enc.toResponseBody("application/json; charset=utf-8".toMediaType()))
                .build()
        }

        val passBody = dataElem.toString()
        response.newBuilder()
            .body(passBody.toResponseBody("application/json; charset=utf-8".toMediaType()))
            .build()
    }

    fun resetClients() {
        synchronized(this) {
            apiClientInstance = null
            imageClientInstance = null
        }
    }

    fun getApiClient(context: Context): OkHttpClient {
        ensureInit(context)
        return apiClientInstance ?: synchronized(this) {
            apiClientInstance ?: ProxyManager.applyProxy(
                OkHttpClient.Builder()
                    .connectionPool(Global.getSharedConnectionPool())
                    .cookieJar(hostAgnosticCookieJar)
                    .followRedirects(false)
                    .followSslRedirects(false)
                    .addInterceptor(jmCryptoInterceptor)
                    .connectTimeout(8, TimeUnit.SECONDS)
                    .readTimeout(15, TimeUnit.SECONDS)
                    .writeTimeout(12, TimeUnit.SECONDS)
                    .callTimeout(25, TimeUnit.SECONDS)
                    .retryOnConnectionFailure(true),
                context,
                com.trikoma.app.sources.core.SourceId.JMCOMIC
            ).build().also { apiClientInstance = it }
        }
    }

    fun getImageClient(context: Context): OkHttpClient {
        ensureInit(context)
        return imageClientInstance ?: synchronized(this) {
            imageClientInstance ?: ProxyManager.applyProxy(
                OkHttpClient.Builder()
                    .connectionPool(Global.getSharedConnectionPool())
                    .dispatcher(Global.getSharedImageDispatcher())
                    .cookieJar(CookieJar.NO_COOKIES)
                    .connectTimeout(10, TimeUnit.SECONDS)
                    .readTimeout(22, TimeUnit.SECONDS)
                    .writeTimeout(15, TimeUnit.SECONDS)
                    .callTimeout(40, TimeUnit.SECONDS)
                    .retryOnConnectionFailure(true),
                context,
                com.trikoma.app.sources.core.SourceId.JMCOMIC
            ).build().also { imageClientInstance = it }
        }
    }

    /**
     * 多源拉取远端最新域名列表（短超时并发发现，支持 JSON 数组与纯文本行格式），并合并持久化到本地候选池。
     */
    suspend fun refreshRemoteDomains(context: Context, force: Boolean = false): List<String> = withContext(Dispatchers.IO) {
        ensureInit(context)
        val now = System.currentTimeMillis()
        if (!force && now - lastRemoteDiscoveryMs < 120_000L) {
            return@withContext getAllCandidateDomains(context)
        }
        lastRemoteDiscoveryMs = now
        val discoveryClient = getImageClient(context).newBuilder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .callTimeout(5, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .build()

        val discovered = coroutineScope {
            REMOTE_DOMAIN_DISCOVERY_URLS.map { url ->
                async(Dispatchers.IO) {
                    runCatching {
                        val req = Request.Builder().url(url).get().build()
                        discoveryClient.newCall(req).execute().use { resp ->
                            if (resp.isSuccessful) parseRemoteHostList(resp.body.string().trim())
                            else emptyList()
                        }
                    }.getOrDefault(emptyList())
                }
            }.awaitAll().flatten().distinct()
        }
        if (discovered.isNotEmpty()) {
            mergeExtraDomains(context, discovered)
        }
        getAllCandidateDomains(context)
    }

    private fun parseRemoteHostList(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        val parsed = ArrayList<String>()
        if (raw.startsWith("[")) {
            runCatching {
                val arr = json.parseToJsonElement(raw).jsonArray
                for (elem in arr) {
                    normalizeHost(elem.jsonPrimitive.contentOrNull.orEmpty())?.let { parsed.add(it) }
                }
            }
        }
        if (parsed.isEmpty()) {
            raw.lines().forEach { line ->
                val cleaned = line.substringBefore('#').trim()
                normalizeHost(cleaned)?.let { parsed.add(it) }
            }
        }
        return parsed.distinct()
    }

    private fun buildProbeClient(context: Context): OkHttpClient =
        getApiClient(context).newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(5000, TimeUnit.MILLISECONDS)
            .readTimeout(6000, TimeUnit.MILLISECONDS)
            .callTimeout(7500, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(false)
            .build()

    /**
     * 对单个 JM 节点执行端到端真实探活与延迟测量：
     * 请求 `/setting` -> 验证签名/HTTP 200 -> 验证 AES-256-ECB 解密 -> 验证真实业务字段 (`img_host`/`version`)。
     */
    private fun probeSingleDomainSync(
        context: Context,
        probeClient: OkHttpClient,
        domain: String
    ): JmNodeProbeResult {
        val startMs = SystemClock.elapsedRealtime()
        return try {
            val req = Request.Builder().url("https://$domain/setting").get().build()
            probeClient.newCall(req).execute().use { resp ->
                val elapsed = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(1L)
                if (resp.code != 200) {
                    return JmNodeProbeResult(
                        host = domain,
                        reachable = false,
                        latencyMs = Long.MAX_VALUE,
                        error = "HTTP ${resp.code}"
                    )
                }
                val body = resp.body.string().trim()
                val obj = json.parseToJsonElement(body).jsonObject
                val imgHost = obj["img_host"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
                val version = obj["version"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val hasValidSchema = imgHost.startsWith("http") || version.isNotBlank() || obj.containsKey("logo_path")
                if (!hasValidSchema) {
                    return JmNodeProbeResult(
                        host = domain,
                        reachable = false,
                        latencyMs = Long.MAX_VALUE,
                        error = "响应校验失败"
                    )
                }
                // 提取官方 /setting 下发的最新可用域名并合并至候选池
                val extraServers = ArrayList<String>()
                obj["base_url"]?.jsonPrimitive?.contentOrNull?.let { normalizeHost(it)?.let(extraServers::add) }
                obj["cn_base_url"]?.jsonPrimitive?.contentOrNull?.let { normalizeHost(it)?.let(extraServers::add) }
                (obj["Server"] as? JsonArray)?.forEach { el ->
                    normalizeHost(el.jsonPrimitive.contentOrNull.orEmpty())?.let { extraServers.add(it) }
                }
                (obj["server"] as? JsonArray)?.forEach { el ->
                    normalizeHost(el.jsonPrimitive.contentOrNull.orEmpty())?.let { extraServers.add(it) }
                }
                if (extraServers.isNotEmpty()) {
                    mergeExtraDomains(context, extraServers)
                }
                JmNodeProbeResult(
                    host = domain,
                    reachable = true,
                    latencyMs = elapsed,
                    imgHost = imgHost
                )
            }
        } catch (e: Exception) {
            val msg = when (e) {
                is java.net.SocketTimeoutException -> "超时"
                is java.net.UnknownHostException -> "DNS 失败"
                is javax.net.ssl.SSLException -> "TLS 失败"
                else -> e.message?.take(24) ?: "不可达"
            }
            JmNodeProbeResult(
                host = domain,
                reachable = false,
                latencyMs = Long.MAX_VALUE,
                error = msg
            )
        }
    }

    /**
     * 校验并同步最优图床地址（解决 API 节点通但图床被墙/超时导致封面与漫画裂图的问题）。
     */
    suspend fun verifyAndSetBestImgHost(context: Context, preferredImgHosts: List<String>) = withContext(Dispatchers.IO) {
        ensureInit(context)
        val candidates = LinkedHashSet<String>()
        preferredImgHosts.forEach { raw ->
            val clean = raw.trim().trimEnd('/')
            if (clean.startsWith("http://") || clean.startsWith("https://")) candidates.add(clean)
        }
        if (activeImgHost.startsWith("http")) candidates.add(activeImgHost)
        FALLBACK_IMG_HOSTS.forEach { candidates.add(it) }

        val imgProbeClient = getImageClient(context).newBuilder()
            .connectTimeout(2500, TimeUnit.MILLISECONDS)
            .readTimeout(3000, TimeUnit.MILLISECONDS)
            .callTimeout(4000, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(false)
            .build()

        // 优先直接检查首选图床，通了立即采用
        val firstPreferred = preferredImgHosts.firstOrNull { it.startsWith("http") }?.trimEnd('/')
        if (firstPreferred != null && isImgHostReachable(imgProbeClient, firstPreferred)) {
            setImgHost(context, firstPreferred)
            return@withContext
        }

        // 否则并发竞速选择延迟最低的可用图床
        val results = coroutineScope {
            candidates.map { host ->
                async(Dispatchers.IO) {
                    val t0 = SystemClock.elapsedRealtime()
                    val ok = isImgHostReachable(imgProbeClient, host)
                    val dt = SystemClock.elapsedRealtime() - t0
                    if (ok) host to dt else null
                }
            }.awaitAll().filterNotNull()
        }
        val fastest = results.minByOrNull { it.second }?.first ?: firstPreferred
        if (!fastest.isNullOrBlank()) {
            setImgHost(context, fastest)
        }
    }

    private fun isImgHostReachable(client: OkHttpClient, imgHost: String): Boolean = runCatching {
        val req = Request.Builder().url("$imgHost/media/albums/blank.jpg").head().build()
        client.newCall(req).execute().use { resp ->
            // 200 / 304 / 403 / 404 均代表 CDN TLS 握手与回源路由通畅，仅排除 5xx 与网络异常
            resp.code in 200..499
        }
    }.getOrDefault(false)

    /**
     * 全量真并发测速所有候选节点（6 路限流并发，测量真实端到端解密延迟），
     * 按 可用优先 + 延迟升序 排序，并更新全局 `lastProbeResultsFlow`。
     */
    suspend fun probeAllDomains(
        context: Context,
        forceRefreshRemote: Boolean = true
    ): List<JmNodeProbeResult> = probeMutex.withLock {
        withContext(Dispatchers.IO) {
            ensureInit(context)
            _isProbingFlow.value = true
            try {
                val candidates = refreshRemoteDomains(context, force = forceRefreshRemote)
                val probeClient = buildProbeClient(context)
                val semaphore = Semaphore(6)
                val results = coroutineScope {
                    candidates.map { domain ->
                        async(Dispatchers.IO) {
                            semaphore.withPermit {
                                probeSingleDomainSync(context, probeClient, domain)
                            }
                        }
                    }.awaitAll()
                }.sortedWith(compareByDescending<JmNodeProbeResult> { it.reachable }.thenBy { it.latencyMs })

                _lastProbeResultsFlow.value = results
                lastProbeCompletedMs = SystemClock.elapsedRealtime()
                results
            } finally {
                _isProbingFlow.value = false
            }
        }
    }

    /**
     * 手动“自动优选最佳节点”专用：
     * 全量真并发测速所有节点，真正按实测延迟挑选最快的健康节点并同步校验图床，返回胜出节点及真实毫秒延迟。
     */
    suspend fun probeAndSelectFastestDomain(
        context: Context,
        forceRefreshRemote: Boolean = true
    ): JmNodeProbeResult? {
        val all = probeAllDomains(context, forceRefreshRemote = forceRefreshRemote)
        val best = all.firstOrNull { it.reachable } ?: return null
        setApiHost(context, best.host)
        val imgCandidates = all.filter { it.reachable && it.imgHost.isNotBlank() }.map { it.imgHost }
        verifyAndSetBestImgHost(context, imgCandidates)
        return best
    }

    /**
     * 可取消的异步探活调用：协程取消时立即调用 call.cancel() 中断底层阻塞 socket，杜绝竞速胜出后继续干等 7.5s 超时。
     */
    private suspend fun probeSingleDomainCancellable(
        context: Context,
        probeClient: OkHttpClient,
        domain: String
    ): JmNodeProbeResult = kotlinx.coroutines.suspendCancellableCoroutine { cont ->
        val startMs = SystemClock.elapsedRealtime()
        val req = Request.Builder().url("https://$domain/setting").get().build()
        val call = probeClient.newCall(req)
        cont.invokeOnCancellation { call.cancel() }
        call.enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: IOException) {
                if (!cont.isActive) return
                val msg = when (e) {
                    is java.net.SocketTimeoutException -> "超时"
                    is java.net.UnknownHostException -> "DNS 失败"
                    is javax.net.ssl.SSLException -> "TLS 失败"
                    else -> e.message?.take(24) ?: "不可达"
                }
                cont.resumeWith(
                    Result.success(
                        JmNodeProbeResult(host = domain, reachable = false, latencyMs = Long.MAX_VALUE, error = msg)
                    )
                )
            }

            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                val res = try {
                    response.use { r ->
                        val elapsed = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(1L)
                        if (r.code != 200) {
                            JmNodeProbeResult(domain, false, Long.MAX_VALUE, error = "HTTP ${r.code}")
                        } else {
                            val body = r.body.string().trim()
                            val obj = json.parseToJsonElement(body).jsonObject
                            val imgHost = obj["img_host"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
                            val version = obj["version"]?.jsonPrimitive?.contentOrNull.orEmpty()
                            val hasValidSchema = imgHost.startsWith("http") || version.isNotBlank() || obj.containsKey("logo_path")
                            if (!hasValidSchema) {
                                JmNodeProbeResult(domain, false, Long.MAX_VALUE, error = "响应校验失败")
                            } else {
                                val extraServers = ArrayList<String>()
                                obj["base_url"]?.jsonPrimitive?.contentOrNull?.let { normalizeHost(it)?.let(extraServers::add) }
                                obj["cn_base_url"]?.jsonPrimitive?.contentOrNull?.let { normalizeHost(it)?.let(extraServers::add) }
                                (obj["Server"] as? JsonArray)?.forEach { el ->
                                    normalizeHost(el.jsonPrimitive.contentOrNull.orEmpty())?.let { extraServers.add(it) }
                                }
                                (obj["server"] as? JsonArray)?.forEach { el ->
                                    normalizeHost(el.jsonPrimitive.contentOrNull.orEmpty())?.let { extraServers.add(it) }
                                }
                                if (extraServers.isNotEmpty()) mergeExtraDomains(context, extraServers)
                                JmNodeProbeResult(domain, true, elapsed, imgHost = imgHost)
                            }
                        }
                    }
                } catch (e: Exception) {
                    JmNodeProbeResult(domain, false, Long.MAX_VALUE, error = e.message?.take(24) ?: "不可达")
                }
                if (cont.isActive) cont.resumeWith(Result.success(res))
            }
        })
    }

    /**
     * 容灾竞速切线：当当前节点请求失败时，真并发竞速（首个通过严格解密校验的节点立即胜出并立即 cancel 所有慢节点 Call），
     * 毫秒级恢复访问并同步图床。
     */
    suspend fun discoverAndProbeBestDomain(
        context: Context,
        excludeHosts: Set<String> = emptySet(),
        forceRefreshRemote: Boolean = true
    ): String? = probeMutex.withLock {
        withContext(Dispatchers.IO) {
            ensureInit(context)
            _isProbingFlow.value = true
            try {
                val allCandidates = refreshRemoteDomains(context, force = forceRefreshRemote)
                val candidates = allCandidates.filter { it !in excludeHosts }.ifEmpty { allCandidates }
                val probeClient = buildProbeClient(context)
                val winnerChannel = Channel<JmNodeProbeResult>(capacity = candidates.size.coerceAtLeast(1))
                val semaphore = Semaphore(6)

                var winner: JmNodeProbeResult? = null
                coroutineScope {
                    val jobs = candidates.map { domain ->
                        launch(Dispatchers.IO) {
                            val res = semaphore.withPermit {
                                probeSingleDomainCancellable(context, probeClient, domain)
                            }
                            if (res.reachable) {
                                winnerChannel.trySend(res)
                            }
                        }
                    }
                    val closer = launch {
                        jobs.forEach { it.join() }
                        winnerChannel.close()
                    }
                    winner = winnerChannel.receiveCatching().getOrNull()
                    if (winner != null) {
                        closer.cancel()
                        jobs.forEach { it.cancel() }
                    }
                }

                val picked = winner ?: return@withContext null
                setApiHost(context, picked.host)
                if (picked.imgHost.isNotBlank()) {
                    verifyAndSetBestImgHost(context, listOf(picked.imgHost))
                }
                picked.host
            } finally {
                _isProbingFlow.value = false
            }
        }
    }
}

