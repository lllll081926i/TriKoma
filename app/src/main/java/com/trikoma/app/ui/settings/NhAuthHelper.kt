package com.trikoma.app.ui.settings

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color as AndroidColor
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.trikoma.app.loginapi.LoadTags
import com.trikoma.app.loginapi.User
import com.trikoma.app.settings.AuthStore
import com.trikoma.app.settings.Global
import com.trikoma.app.settings.Login
import com.trikoma.app.utility.LogUtility
import com.trikoma.app.utility.Utility
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

internal data class NhCaptchaConfig(val provider: String, val siteKey: String)
private data class PowChallenge(val challenge: String, val difficulty: Int)

internal sealed interface NhLoginOutcome {
    data class Success(val accessToken: String, val refreshToken: String) : NhLoginOutcome
    data object BadCredentials : NhLoginOutcome
    data object RateLimited : NhLoginOutcome
    data object NetworkError : NhLoginOutcome
    data class ServerError(val message: String?) : NhLoginOutcome
}

internal suspend fun fetchNhCaptchaConfig(context: Context): NhCaptchaConfig? =
    withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url("${Utility.getApiBaseUrl()}captcha")
                .build()
            Global.getClient(context).newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null
                else {
                    val j = JSONObject(resp.body.string())
                    val provider = j.optString("provider", "")
                    val siteKey = j.optString("site_key", "")
                    if (siteKey.isNotEmpty()) NhCaptchaConfig(provider, siteKey) else null
                }
            }
        } catch (e: Exception) {
            LogUtility.w("Failed to load captcha info", e)
            null
        }
    }

internal suspend fun verifyAndSaveNhApiKey(context: Context, rawKey: String): Boolean =
    withContext(Dispatchers.IO) {
        val trimmed = rawKey.trim()
        if (trimmed.length < 8) return@withContext false
        try {
            val req = Request.Builder()
                .url("${Utility.getApiBaseUrl()}user")
                .header("Authorization", "Key $trimmed")
                .build()
            Global.getClient(context).newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext false
                AuthStore.saveApiKey(context, trimmed, true)
                User.createUser(context) { user ->
                    if (user != null) {
                        runCatching { LoadTags(context).start() }
                    }
                }
                true
            }
        } catch (e: Exception) {
            LogUtility.w("Verify nHentai API key failed", e)
            false
        }
    }

internal suspend fun executeNhPasswordLogin(
    context: Context,
    username: String,
    password: String,
    captchaToken: String
): NhLoginOutcome {
    return try {
        val pow = withContext(Dispatchers.IO) {
            val powReq = Request.Builder()
                .url("${Utility.getApiBaseUrl()}pow?action=login")
                .build()
            Global.getClient(context).newCall(powReq).execute().use { resp ->
                if (!resp.isSuccessful) null
                else {
                    val j = JSONObject(resp.body.string())
                    PowChallenge(j.optString("challenge", ""), j.optInt("difficulty", 0))
                }
            }
        } ?: return NhLoginOutcome.NetworkError

        val nonce = withContext(Dispatchers.Default) {
            solveSha256Pow(pow.challenge, pow.difficulty)
        } ?: return NhLoginOutcome.NetworkError

        withContext(Dispatchers.IO) {
            val bodyJson = JSONObject().apply {
                put("username", username.trim())
                put("password", password)
                put("pow_challenge", pow.challenge)
                put("pow_nonce", nonce)
                put("captcha_response", captchaToken)
            }
            val loginReq = Request.Builder()
                .url("${Utility.getApiBaseUrl()}auth/login")
                .post(bodyJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            Global.getClient(context).newCall(loginReq).execute().use { resp ->
                val text = resp.body.string()
                when {
                    resp.isSuccessful -> {
                        val json = JSONObject(text)
                        val access = json.optString("access_token", "")
                        val refresh = json.optString("refresh_token", "")
                        if (access.isNotEmpty()) NhLoginOutcome.Success(access, refresh)
                        else NhLoginOutcome.ServerError(null)
                    }
                    resp.code == 401 -> NhLoginOutcome.BadCredentials
                    resp.code == 429 -> NhLoginOutcome.RateLimited
                    else -> {
                        val errMsg = runCatching { JSONObject(text).optString("error", "") }.getOrNull()
                        NhLoginOutcome.ServerError(errMsg?.takeIf { it.isNotBlank() })
                    }
                }
            }
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        LogUtility.e("Native password login failed", e)
        NhLoginOutcome.NetworkError
    }
}

private fun destroyTurnstileWebView(webView: WebView) {
    runCatching {
        webView.stopLoading()
        webView.onPause()
        webView.removeJavascriptInterface("TurnstileBridge")
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.clearHistory()
        webView.destroy()
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun TurnstileWidgetWebView(
    siteKey: String,
    isDark: Boolean,
    reloadNonce: Int,
    onWebViewCreated: (WebView?) -> Unit,
    onTokenReceived: (String) -> Unit,
    onExpired: () -> Unit,
    onError: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val baseOrigin = remember { Utility.getBaseUrl() }
    val themeStr = if (isDark) "dark" else "light"
    val escapedSiteKey = remember(siteKey) { JSONObject.quote(siteKey) }
    var widgetHeightDp by remember(reloadNonce) { mutableIntStateOf(78) }
    val html = remember(escapedSiteKey, themeStr) {
        """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
          <style>
            html, body {
              margin: 0;
              padding: 4px 0;
              background: transparent;
              display: flex;
              align-items: center;
              justify-content: center;
              min-height: 70px;
              box-sizing: border-box;
            }
          </style>
          <script src="https://challenges.cloudflare.com/turnstile/v0/api.js?onload=onTurnstileLoad" async defer></script>
          <script>
            function reportHeight() {
              try {
                var el = document.getElementById('cf-box');
                var h = Math.ceil(Math.max(el ? el.getBoundingClientRect().height : 0, document.body.scrollHeight));
                if (h > 0 && window.TurnstileBridge) window.TurnstileBridge.onHeightChanged(h + 8);
              } catch (e) {}
            }
            function onTurnstileLoad() {
              if (!window.turnstile) return;
              window.turnstile.render('#cf-box', {
                sitekey: $escapedSiteKey,
                theme: '$themeStr',
                size: 'flexible',
                callback: function(token) {
                  reportHeight();
                  if (window.TurnstileBridge) window.TurnstileBridge.onToken(token);
                },
                'expired-callback': function() {
                  reportHeight();
                  if (window.TurnstileBridge) window.TurnstileBridge.onExpired();
                },
                'error-callback': function() {
                  reportHeight();
                  if (window.TurnstileBridge) window.TurnstileBridge.onError();
                }
              });
              if (window.ResizeObserver) {
                new ResizeObserver(reportHeight).observe(document.body);
              }
              setTimeout(reportHeight, 250);
              setTimeout(reportHeight, 900);
            }
          </script>
        </head>
        <body><div id="cf-box" style="width:100%;display:flex;justify-content:center;"></div></body>
        </html>
        """.trimIndent()
    }

    val latestOnToken by rememberUpdatedState(onTokenReceived)
    val latestOnExpired by rememberUpdatedState(onExpired)
    val latestOnError by rememberUpdatedState(onError)
    val latestOnCreated by rememberUpdatedState(onWebViewCreated)

    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                setBackgroundColor(AndroidColor.TRANSPARENT)
                isFocusable = true
                isFocusableInTouchMode = true
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    userAgentString = userAgentString.replace("; wv", "")
                }
                CookieManager.getInstance().setAcceptCookie(true)
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                addJavascriptInterface(
                    object {
                        @JavascriptInterface
                        fun onToken(token: String) {
                            scope.launch(Dispatchers.Main) { latestOnToken(token) }
                        }

                        @JavascriptInterface
                        fun onExpired() {
                            scope.launch(Dispatchers.Main) { latestOnExpired() }
                        }

                        @JavascriptInterface
                        fun onError() {
                            scope.launch(Dispatchers.Main) { latestOnError() }
                        }

                        @JavascriptInterface
                        fun onHeightChanged(cssPx: Int) {
                            val clamped = cssPx.coerceIn(76, 420)
                            scope.launch(Dispatchers.Main) { widgetHeightDp = clamped }
                        }
                    },
                    "TurnstileBridge"
                )
                webChromeClient = WebChromeClient()
                webViewClient = WebViewClient()
                tag = null
                latestOnCreated(this)
            }
        },
        update = { webView ->
            val signature = Triple(reloadNonce, siteKey, isDark)
            if (webView.tag != signature) {
                webView.tag = signature
                webView.loadDataWithBaseURL(baseOrigin, html, "text/html", "UTF-8", null)
            }
        },
        onRelease = { webView ->
            latestOnCreated(null)
            destroyTurnstileWebView(webView)
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(widgetHeightDp.dp)
            .clip(RoundedCornerShape(12.dp))
    )
}

/**
 * 求解 nhentai API v2 Proof-of-Work：寻找最小非负整数 nonce 使 SHA-256(challenge + nonce) 前置 0 比特数 >= difficulty。
 */
private suspend fun solveSha256Pow(challenge: String, difficulty: Int): String? {
    if (difficulty <= 0 || challenge.isEmpty()) return ""
    val digest = MessageDigest.getInstance("SHA-256")
    val prefixBytes = challenge.toByteArray(Charsets.UTF_8)
    val digits = ByteArray(20)
    var nonce = 0L
    val maxIterations = 25_000_000L
    while (nonce < maxIterations) {
        if ((nonce and 0x3FFL) == 0L) {
            coroutineContext.ensureActive()
        }
        digest.reset()
        digest.update(prefixBytes)
        val len = writeLongAscii(nonce, digits)
        digest.update(digits, 20 - len, len)
        val hash = digest.digest()
        if (leadingZeroBits(hash) >= difficulty) {
            return nonce.toString()
        }
        nonce++
    }
    return null
}

private fun writeLongAscii(value: Long, buf: ByteArray): Int {
    if (value == 0L) {
        buf[19] = '0'.code.toByte()
        return 1
    }
    var v = value
    var pos = 20
    while (v > 0L) {
        pos--
        buf[pos] = ('0'.code + (v % 10L).toInt()).toByte()
        v /= 10L
    }
    return 20 - pos
}

private fun leadingZeroBits(bytes: ByteArray): Int {
    var count = 0
    for (b in bytes) {
        val v = b.toInt() and 0xFF
        if (v == 0) {
            count += 8
        } else {
            count += Integer.numberOfLeadingZeros(v) - 24
            break
        }
    }
    return count
}
