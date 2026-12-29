package com.trikoma.app.sources.eh

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import com.trikoma.app.settings.AuthStateStore
import com.trikoma.app.settings.SecurePrefsCrypto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

@Immutable
data class EhSessionState(
    val memberId: String = "",
    val passHash: String = "",
    val igneous: String = "",
    val sk: String = "",
    val sp: String = "",
    val hathPerks: String = "",
    val cfClearance: String = "",
    val cfClearanceEx: String = "",
    val boundUserAgent: String = "",
    val username: String = "",
    val avatarUrl: String = "",
    val useExHentai: Boolean = false,
    val preferOriginalImage: Boolean = false
) {
    val isLoggedIn: Boolean get() = memberId.isNotBlank() && passHash.isNotBlank()
    val hasValidExAccess: Boolean
        get() = isLoggedIn && igneous.isNotBlank() && !igneous.equals("mystery", ignoreCase = true)
}

/**
 * E-Hentai / ExHentai Cookie、UA 绑定与双站模式持久化存储。
 * 规则：
 * 1. 无论是否登录，始终注入 nw=1 跳过内容警告页；
 * 2. 显式拒绝保存 igneous=mystery（避免哭泣熊猫污染）；
 * 3. 保存 WebView 登录时的 navigator.userAgent，保证 cf_clearance 持续有效。
 */
object EhCookieStore {
    private const val PREF_NAME = "TriKomaEhPrefs"
    const val DEFAULT_CHROME_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private const val KEY_MEMBER_ID = "ipb_member_id"
    private const val KEY_PASS_HASH = "ipb_pass_hash"
    private const val KEY_IGNEOUS = "igneous"
    private const val KEY_SK = "sk"
    private const val KEY_SP = "sp"
    private const val KEY_HATH_PERKS = "hath_perks"
    private const val KEY_CF_CLEARANCE = "cf_clearance"
    private const val KEY_CF_CLEARANCE_EX = "cf_clearance_ex"
    private const val KEY_BOUND_UA = "bound_ua"
    private const val KEY_USERNAME = "username"
    private const val KEY_AVATAR = "avatar"
    private const val KEY_USE_EX = "use_exhentai"
    private const val KEY_PREFER_ORIG = "prefer_original_image"

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Volatile
    private var initialized = false

    private val _session = MutableStateFlow(EhSessionState())
    val session: StateFlow<EhSessionState> = _session.asStateFlow()

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun ensureInit(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val p = prefs(context)
            val igneousRaw = SecurePrefsCrypto.decrypt(p.getString(KEY_IGNEOUS, ""))
            val cleanIgneous = if (igneousRaw.equals("mystery", ignoreCase = true)) "" else igneousRaw
            _session.value = EhSessionState(
                memberId = SecurePrefsCrypto.decrypt(p.getString(KEY_MEMBER_ID, "")),
                passHash = SecurePrefsCrypto.decrypt(p.getString(KEY_PASS_HASH, "")),
                igneous = cleanIgneous,
                sk = SecurePrefsCrypto.decrypt(p.getString(KEY_SK, "")),
                sp = SecurePrefsCrypto.decrypt(p.getString(KEY_SP, "")),
                hathPerks = SecurePrefsCrypto.decrypt(p.getString(KEY_HATH_PERKS, "")),
                cfClearance = SecurePrefsCrypto.decrypt(p.getString(KEY_CF_CLEARANCE, "")),
                cfClearanceEx = SecurePrefsCrypto.decrypt(p.getString(KEY_CF_CLEARANCE_EX, "")),
                boundUserAgent = p.getString(KEY_BOUND_UA, "").orEmpty(),
                username = p.getString(KEY_USERNAME, "").orEmpty(),
                avatarUrl = p.getString(KEY_AVATAR, "").orEmpty(),
                useExHentai = p.getBoolean(KEY_USE_EX, false) && cleanIgneous.isNotBlank(),
                preferOriginalImage = p.getBoolean(KEY_PREFER_ORIG, false)
            )
            initialized = true
        }
    }

    fun isLoggedIn(context: Context): Boolean {
        ensureInit(context)
        return _session.value.isLoggedIn
    }

    fun isExMode(context: Context): Boolean {
        ensureInit(context)
        val s = _session.value
        return s.useExHentai && s.isLoggedIn
    }

    fun activeBaseUrl(context: Context): String =
        if (isExMode(context)) "https://exhentai.org" else "https://e-hentai.org"

    fun activeUserAgent(context: Context): String {
        ensureInit(context)
        return _session.value.boundUserAgent.ifBlank { DEFAULT_CHROME_UA }
    }

    fun buildCookieHeader(context: Context, forExHost: Boolean = false): String {
        ensureInit(context)
        val s = _session.value
        val parts = ArrayList<String>(8)
        parts.add("nw=1")
        if (s.memberId.isNotBlank()) parts.add("ipb_member_id=${s.memberId}")
        if (s.passHash.isNotBlank()) parts.add("ipb_pass_hash=${s.passHash}")
        if (s.igneous.isNotBlank() && !s.igneous.equals("mystery", ignoreCase = true)) {
            parts.add("igneous=${s.igneous}")
        }
        if (s.sk.isNotBlank()) parts.add("sk=${s.sk}")
        if (s.sp.isNotBlank()) parts.add("sp=${s.sp}")
        if (s.hathPerks.isNotBlank()) parts.add("hath_perks=${s.hathPerks}")
        val cf = if (forExHost) s.cfClearanceEx.ifBlank { s.cfClearance } else s.cfClearance
        if (cf.isNotBlank()) parts.add("cf_clearance=$cf")
        return parts.joinToString("; ")
    }

    /**
     * 完整替换登录会话 Cookie（用于 WebView 登录或手动导入 Cookie）。
     * 每次替换均无条件清空旧账号的全部会话凭据与资料字段（含半损坏状态下的残留 igneous / sk / cf_clearance），
     * 仅保留用户本地偏好（preferOriginalImage / boundUserAgent），再写入新会话。
     */
    fun replaceSessionCookies(
        context: Context,
        cookies: Map<String, String>,
        userAgent: String? = null,
        cfClearanceEh: String? = null,
        cfClearanceEx: String? = null
    ) {
        ensureInit(context)
        val previous = _session.value
        prefs(context).edit()
            .remove(KEY_MEMBER_ID)
            .remove(KEY_PASS_HASH)
            .remove(KEY_IGNEOUS)
            .remove(KEY_SK)
            .remove(KEY_SP)
            .remove(KEY_HATH_PERKS)
            .remove(KEY_CF_CLEARANCE)
            .remove(KEY_CF_CLEARANCE_EX)
            .remove(KEY_USERNAME)
            .remove(KEY_AVATAR)
            .putBoolean(KEY_USE_EX, false)
            .apply()
        _session.value = EhSessionState(
            boundUserAgent = previous.boundUserAgent,
            preferOriginalImage = previous.preferOriginalImage
        )
        EhApiClient.clearCaches()
        com.trikoma.app.settings.UnifiedDetailCache.invalidate(com.trikoma.app.sources.core.SourceId.EHENTAI)

        val merged = LinkedHashMap<String, String>(cookies)
        if (!cfClearanceEh.isNullOrBlank()) merged["cf_clearance"] = cfClearanceEh
        updateCookies(context, merged, userAgent = userAgent, forExHost = false, notify = false)
        if (!cfClearanceEx.isNullOrBlank()) {
            updateCookies(context, mapOf("cf_clearance" to cfClearanceEx), forExHost = true, notify = false)
        }
        AuthStateStore.notifyChanged()
    }

    fun updateCookies(
        context: Context,
        cookies: Map<String, String>,
        userAgent: String? = null,
        forExHost: Boolean = false,
        allowDeletions: Boolean = false,
        notify: Boolean = true
    ) {
        ensureInit(context)
        val cur = _session.value
        val edit = prefs(context).edit()

        var memberId = cur.memberId
        var passHash = cur.passHash
        var igneous = cur.igneous
        var sk = cur.sk
        var sp = cur.sp
        var hathPerks = cur.hathPerks
        var cfClearance = cur.cfClearance
        var cfClearanceEx = cur.cfClearanceEx
        var useExHentai = cur.useExHentai
        var ua = cur.boundUserAgent

        var changed = false
        cookies.forEach { (k, rawVal) ->
            val v = rawVal.trim()
            val isDelete = v.isEmpty() || v.equals("deleted", ignoreCase = true) ||
                (k.equals("ipb_member_id", ignoreCase = true) && v == "0")
            if (isDelete) {
                if (!allowDeletions) return@forEach
                when (k.lowercase()) {
                    "ipb_member_id" -> if (memberId.isNotEmpty()) { memberId = ""; edit.remove(KEY_MEMBER_ID); changed = true }
                    "ipb_pass_hash" -> if (passHash.isNotEmpty()) { passHash = ""; edit.remove(KEY_PASS_HASH); changed = true }
                    "igneous" -> if (igneous.isNotEmpty() || useExHentai) {
                        igneous = ""
                        useExHentai = false
                        edit.remove(KEY_IGNEOUS).putBoolean(KEY_USE_EX, false)
                        changed = true
                    }
                    "sk" -> if (sk.isNotEmpty()) { sk = ""; edit.remove(KEY_SK); changed = true }
                    "sp" -> if (sp.isNotEmpty()) { sp = ""; edit.remove(KEY_SP); changed = true }
                    "hath_perks" -> if (hathPerks.isNotEmpty()) { hathPerks = ""; edit.remove(KEY_HATH_PERKS); changed = true }
                    "cf_clearance" -> if (forExHost) {
                        if (cfClearanceEx.isNotEmpty()) { cfClearanceEx = ""; edit.remove(KEY_CF_CLEARANCE_EX); changed = true }
                    } else {
                        if (cfClearance.isNotEmpty()) { cfClearance = ""; edit.remove(KEY_CF_CLEARANCE); changed = true }
                    }
                }
                return@forEach
            }
            when (k.lowercase()) {
                "ipb_member_id" -> if (v != memberId) { memberId = v; edit.putString(KEY_MEMBER_ID, SecurePrefsCrypto.encrypt(v)); changed = true }
                "ipb_pass_hash" -> if (v != passHash) { passHash = v; edit.putString(KEY_PASS_HASH, SecurePrefsCrypto.encrypt(v)); changed = true }
                "igneous" -> {
                    if (!v.equals("mystery", ignoreCase = true) && v != igneous) {
                        igneous = v
                        edit.putString(KEY_IGNEOUS, SecurePrefsCrypto.encrypt(v))
                        changed = true
                    }
                }
                "sk" -> if (v != sk) { sk = v; edit.putString(KEY_SK, SecurePrefsCrypto.encrypt(v)); changed = true }
                "sp" -> if (v != sp) { sp = v; edit.putString(KEY_SP, SecurePrefsCrypto.encrypt(v)); changed = true }
                "hath_perks" -> if (v != hathPerks) { hathPerks = v; edit.putString(KEY_HATH_PERKS, SecurePrefsCrypto.encrypt(v)); changed = true }
                "cf_clearance" -> if (forExHost) {
                    if (v != cfClearanceEx) { cfClearanceEx = v; edit.putString(KEY_CF_CLEARANCE_EX, SecurePrefsCrypto.encrypt(v)); changed = true }
                } else {
                    if (v != cfClearance) { cfClearance = v; edit.putString(KEY_CF_CLEARANCE, SecurePrefsCrypto.encrypt(v)); changed = true }
                }
            }
        }
        if (!userAgent.isNullOrBlank()) {
            val trimmedUa = userAgent.trim()
            if (trimmedUa != ua) {
                ua = trimmedUa
                edit.putString(KEY_BOUND_UA, ua)
                changed = true
            }
        }
        if (!changed) return
        edit.apply()

        if (memberId != cur.memberId || passHash != cur.passHash) {
            com.trikoma.app.settings.UnifiedDetailCache.invalidate(com.trikoma.app.sources.core.SourceId.EHENTAI)
        }
        _session.value = cur.copy(
            memberId = memberId,
            passHash = passHash,
            igneous = igneous,
            sk = sk,
            sp = sp,
            hathPerks = hathPerks,
            cfClearance = cfClearance,
            cfClearanceEx = cfClearanceEx,
            useExHentai = useExHentai,
            boundUserAgent = ua
        )
        if (notify) AuthStateStore.notifyChanged()
    }

    fun setUserProfile(context: Context, username: String, avatarUrl: String) {
        ensureInit(context)
        prefs(context).edit()
            .putString(KEY_USERNAME, username)
            .putString(KEY_AVATAR, avatarUrl)
            .apply()
        _session.value = _session.value.copy(username = username, avatarUrl = avatarUrl)
        AuthStateStore.notifyChanged()
    }

    fun setUseExHentai(context: Context, enabled: Boolean) {
        ensureInit(context)
        prefs(context).edit().putBoolean(KEY_USE_EX, enabled).apply()
        _session.value = _session.value.copy(useExHentai = enabled)
        AuthStateStore.notifyChanged()
    }

    fun setPreferOriginalImage(context: Context, enabled: Boolean) {
        ensureInit(context)
        prefs(context).edit().putBoolean(KEY_PREFER_ORIG, enabled).apply()
        _session.value = _session.value.copy(preferOriginalImage = enabled)
    }

    fun clearIgneous(context: Context) {
        ensureInit(context)
        prefs(context).edit().remove(KEY_IGNEOUS).putBoolean(KEY_USE_EX, false).apply()
        _session.value = _session.value.copy(igneous = "", useExHentai = false)
        AuthStateStore.notifyChanged()
    }

    fun clearWebViewCookies() {
        runCatching {
            val cm = android.webkit.CookieManager.getInstance()
            cm.removeAllCookies(null)
            cm.flush()
        }
    }

    fun logout(context: Context) {
        ensureInit(context)
        prefs(context).edit().clear().apply()
        _session.value = EhSessionState()
        EhApiClient.clearCaches()
        com.trikoma.app.settings.UnifiedDetailCache.invalidate(com.trikoma.app.sources.core.SourceId.EHENTAI)
        clearWebViewCookies()
        AuthStateStore.notifyChanged()
    }

    /**
     * 解析剪贴板或用户粘贴的 Cookie 文本：
     * 支持 Cookie-Editor JSON 数组格式，以及标准 `k=v; k2=v2` 或换行键值对格式。
     */
    fun parseImportedCookies(raw: String): Map<String, String> {
        val text = raw.trim()
        if (text.isEmpty()) return emptyMap()
        val result = LinkedHashMap<String, String>()

        if (text.startsWith("[")) {
            runCatching {
                val arr = json.parseToJsonElement(text) as? JsonArray ?: return@runCatching
                for (el in arr) {
                    val obj = el as? JsonObject ?: continue
                    val name = obj["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    val value = obj["value"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    if (name.isNotEmpty() && value.isNotEmpty()) {
                        result[name] = value
                    }
                }
            }
            if (result.isNotEmpty()) return result
        } else if (text.startsWith("{")) {
            runCatching {
                val obj = json.parseToJsonElement(text) as? JsonObject ?: return@runCatching
                for ((k, v) in obj) {
                    val key = k.trim()
                    val value = v.jsonPrimitive.contentOrNull?.trim().orEmpty()
                    if (key.isNotEmpty() && value.isNotEmpty()) {
                        result[key] = value
                    }
                }
            }
            if (result.isNotEmpty()) return result
        }

        // Standard cookie string or newline-separated pairs
        val tokens = text.split(Regex("[;\n\r]+"))
        for (token in tokens) {
            val cleaned = token.trim()
            val eqIdx = cleaned.indexOf('=')
            if (eqIdx > 0) {
                val k = cleaned.substring(0, eqIdx).trim()
                val v = cleaned.substring(eqIdx + 1).trim().trim('"')
                if (k.isNotEmpty() && v.isNotEmpty()) {
                    result[k] = v
                }
            }
        }
        return result
    }
}
