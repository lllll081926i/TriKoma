package com.trikoma.app.sources.eh

import android.content.Context
import com.trikoma.app.settings.Global
import com.trikoma.app.settings.ProxyManager
import okhttp3.CookieJar
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

class EhQuota509Exception(message: String = "图片配额已耗尽 (509.gif)，请前往 E-Hentai 首页重置或等待恢复") : IOException(message)
class EhRateLimit429Exception(message: String = "请求频率过高 (HTTP 429)，已自动暂停") : IOException(message)
class EhIpBannedException(message: String) : IOException(message)
class EhKeyMismatchException(message: String = "showKey 已失效") : IOException(message)
class EhAuthRequiredException(message: String = "需要登录 E-Hentai / ExHentai 账号") : IOException(message)

/**
 * E-Hentai / ExHentai 专用网络底座：
 * - 共享全局 OkHttp ConnectionPool；
 * - 强制注入 nw=1 + 登录 Cookie + 绑定 WebView User-Agent；
 * - 双层限速（同主机 200ms 间隔 + 分域令牌桶：主站 5 令牌 1/800ms，图床 20 令牌 1/400ms），彻底防止封 IP。
 */
object EhNetwork {
    private class TokenBucket(
        private val capacity: Int,
        private val refillPeriodMs: Long
    ) {
        private val lock = ReentrantLock()
        private var tokens: Double = capacity.toDouble()
        private var lastRefillMs: Long = System.currentTimeMillis()
        private var lastAcquireMs: Long = 0L

        fun acquire(minIntervalMs: Long = 200L) {
            while (true) {
                val sleepMs = lock.withLock {
                    val now = System.currentTimeMillis()
                    val elapsed = now - lastRefillMs
                    if (elapsed > 0) {
                        tokens = (tokens + elapsed.toDouble() / refillPeriodMs.toDouble())
                            .coerceAtMost(capacity.toDouble())
                        lastRefillMs = now
                    }
                    val spacingWait = (lastAcquireMs + minIntervalMs) - now
                    if (tokens >= 1.0 && spacingWait <= 0L) {
                        tokens -= 1.0
                        lastAcquireMs = now
                        0L
                    } else {
                        val tokenWait = if (tokens < 1.0) ((1.0 - tokens) * refillPeriodMs).toLong().coerceAtLeast(50L) else 0L
                        maxOf(spacingWait, tokenWait, 50L)
                    }
                }
                if (sleepMs <= 0L) return
                try {
                    Thread.sleep(sleepMs)
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                    return
                }
            }
        }
    }

    private val buckets = ConcurrentHashMap<String, TokenBucket>()

    private fun bucketForHost(host: String): TokenBucket {
        val h = host.lowercase()
        val groupKey = when {
            h.endsWith("e-hentai.org") || h.endsWith("exhentai.org") -> "eh_main"
            h.endsWith("ehgt.org") || h == "s.exhentai.org" -> "eh_thumb"
            // H@H 节点分散在各独立主机 IP，按主机分桶避免所有阅读页被全局锁串行排队
            h.endsWith("hath.network") -> "eh_hath:$h"
            else -> "eh_other:$h"
        }
        return buckets.computeIfAbsent(groupKey) {
            when {
                groupKey == "eh_main" -> TokenBucket(capacity = 8, refillPeriodMs = 350L)
                groupKey == "eh_thumb" -> TokenBucket(capacity = 40, refillPeriodMs = 60L)
                groupKey.startsWith("eh_hath:") -> TokenBucket(capacity = 12, refillPeriodMs = 80L)
                else -> TokenBucket(capacity = 16, refillPeriodMs = 120L)
            }
        }
    }

    @Volatile
    private var clientInstance: OkHttpClient? = null

    @Volatile
    private var imageClientInstance: OkHttpClient? = null

    @Volatile
    private var noRedirectClientInstance: OkHttpClient? = null

    fun resetClients() {
        synchronized(this) {
            clientInstance = null
            imageClientInstance = null
            noRedirectClientInstance = null
        }
    }

    fun getClient(context: Context): OkHttpClient {
        EhCookieStore.ensureInit(context)
        return clientInstance ?: synchronized(this) {
            clientInstance ?: buildClient(context.applicationContext, followRedirects = true, forImages = false)
                .also { clientInstance = it }
        }
    }

    /**
     * 高并发图片专用客户端（共享全局图片 Dispatcher 16/host，解除主站 200ms 串行阻塞，多列网格封面与阅读页提速数倍）。
     */
    fun getImageClient(context: Context): OkHttpClient {
        EhCookieStore.ensureInit(context)
        return imageClientInstance ?: synchronized(this) {
            imageClientInstance ?: buildClient(context.applicationContext, followRedirects = true, forImages = true)
                .also { imageClientInstance = it }
        }
    }

    fun getNoRedirectClient(context: Context): OkHttpClient {
        EhCookieStore.ensureInit(context)
        return noRedirectClientInstance ?: synchronized(this) {
            noRedirectClientInstance ?: getClient(context).newBuilder()
                .followRedirects(false)
                .followSslRedirects(false)
                .build()
                .also { noRedirectClientInstance = it }
        }
    }

    private fun buildClient(appContext: Context, followRedirects: Boolean, forImages: Boolean): OkHttpClient {
        val rateLimitInterceptor = Interceptor { chain ->
            val req = chain.request()
            val host = req.url.host.lowercase()
            val isMain = host.endsWith("e-hentai.org") || host.endsWith("exhentai.org")
            if (isMain) {
                bucketForHost(host).acquire(minIntervalMs = 80L)
            } else if (!forImages) {
                bucketForHost(host).acquire(minIntervalMs = 20L)
            } else {
                // 封面/H@H 图床零强制串行间隔，仅靠高容量令牌桶防瞬间风暴
                bucketForHost(host).acquire(minIntervalMs = 0L)
            }
            val resp = chain.proceed(req)
            if (resp.code == 429) {
                resp.close()
                throw EhRateLimit429Exception()
            }
            resp
        }

        val cookieAndUaInterceptor = Interceptor { chain ->
            val orig = chain.request()
            val host = orig.url.host.lowercase()
            val isExHost = host.endsWith("exhentai.org")
            val isEhDomain = host.endsWith("e-hentai.org") || isExHost
            val reqBuilder = orig.newBuilder()
                .header("User-Agent", EhCookieStore.activeUserAgent(appContext))
                .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
            if (isEhDomain && orig.header("Cookie").isNullOrBlank()) {
                reqBuilder.header("Cookie", EhCookieStore.buildCookieHeader(appContext, forExHost = isExHost))
            }
            val resp = chain.proceed(reqBuilder.build())
            if (isEhDomain) {
                val setCookies = resp.headers("Set-Cookie")
                if (setCookies.isNotEmpty()) {
                    val parsed = LinkedHashMap<String, String>()
                    for (header in setCookies) {
                        val parts = header.split(';')
                        val firstPart = parts.firstOrNull()?.trim().orEmpty()
                        val eq = firstPart.indexOf('=')
                        if (eq > 0) {
                            val k = firstPart.substring(0, eq).trim()
                            val v = firstPart.substring(eq + 1).trim()
                            if (k.isEmpty()) continue
                            val isExpired = parts.drop(1).any { attr ->
                                val a = attr.trim().lowercase()
                                a == "max-age=0" || a.startsWith("max-age=-")
                            }
                            if (isExpired || v.isEmpty() || v.equals("deleted", ignoreCase = true)) {
                                parsed[k] = "deleted"
                            } else if (k.equals("ipb_member_id", ignoreCase = true) && v == "0") {
                                parsed[k] = "deleted"
                            } else {
                                parsed[k] = v
                            }
                        }
                    }
                    if (parsed.isNotEmpty()) {
                        EhCookieStore.updateCookies(
                            context = appContext,
                            cookies = parsed,
                            forExHost = isExHost,
                            allowDeletions = true,
                            notify = false
                        )
                    }
                }
            }
            resp
        }

        val builder = ProxyManager.applyProxy(
            OkHttpClient.Builder()
                .connectionPool(Global.getSharedConnectionPool())
                .cookieJar(CookieJar.NO_COOKIES)
                .followRedirects(followRedirects)
                .followSslRedirects(followRedirects)
                .addInterceptor(cookieAndUaInterceptor)
                .addInterceptor(rateLimitInterceptor)
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .callTimeout(35, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true),
            appContext,
            com.trikoma.app.sources.core.SourceId.EHENTAI
        )
        if (forImages) {
            builder.dispatcher(Global.getSharedImageDispatcher())
        }
        return builder.build()
    }
}
