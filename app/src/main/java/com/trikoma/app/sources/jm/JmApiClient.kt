package com.trikoma.app.sources.jm

import android.content.Context
import com.trikoma.app.R
import androidx.compose.runtime.Immutable
import androidx.core.text.HtmlCompat
import com.trikoma.app.sources.core.GalleryKey
import com.trikoma.app.sources.core.SourceId
import com.trikoma.app.sources.core.UnifiedChapter
import com.trikoma.app.sources.core.UnifiedComment
import com.trikoma.app.sources.core.UnifiedCommentReply
import com.trikoma.app.sources.core.UnifiedFavoriteSlot
import com.trikoma.app.sources.core.UnifiedFeedPage
import com.trikoma.app.sources.core.UnifiedGalleryDetail
import com.trikoma.app.sources.core.UnifiedGallerySummary
import com.trikoma.app.sources.core.UnifiedPageRequest
import com.trikoma.app.sources.core.UnifiedPromoteSection
import com.trikoma.app.sources.core.UnifiedTag
import com.trikoma.app.sources.core.UnifiedTagGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import java.io.IOException

// 切换收藏和发评论等操作无法安全重放。禁止 OkHttp 在网络恢复或收到 503 时重发请求体。
internal class JmWriteBody(private val delegate: RequestBody) : RequestBody() {
    override fun contentType() = delegate.contentType()
    override fun contentLength() = delegate.contentLength()
    override fun writeTo(sink: BufferedSink) = delegate.writeTo(sink)
    override fun isOneShot() = true
}

internal class JmWriteUnconfirmed(message: String, cause: IOException) : IOException(message, cause)
internal class JmRejectedRequest(message: String) : IOException(message)

@Immutable
data class JmCategoryOption(
    val slug: String,
    val name: String
)

@Immutable
data class JmWeekPeriod(
    val id: String,
    val title: String
)

@Immutable
data class JmDailyDay(
    val dayNumber: Int,
    val signed: Boolean,
    val bonus: Boolean = false,
    val rawDate: String = ""
)

@Immutable
data class JmDailyInfo(
    val dailyId: String,
    val signedToday: Boolean,
    val message: String,
    val streakText: String = "",
    val days: List<JmDailyDay> = emptyList(),
    val signedDates: Set<String> = emptySet(),
    val bonusDates: Set<String> = emptySet(),
    val currentStreak: Int = 0,
    val eventName: String = "",
    val currentProgress: String = "",
    val threeDaysCoin: Int = 0,
    val threeDaysExp: Int = 0,
    val sevenDaysCoin: Int = 0,
    val sevenDaysExp: Int = 0
)

/**
 * JMComic 每日签到本地持久化日历记录（按 UID 隔离，保存 `yyyy-MM-dd` 历史打卡日期，与服务端当月签到记录双向合并）。
 */
object JmCheckInHistoryStore {
    private const val PREF_NAME = "jm_checkin_history"
    private fun prefKey(uid: String) = "dates_${uid.ifBlank { "default" }}"

    fun formatDate(year: Int, monthOneBased: Int, day: Int): String =
        "%04d-%02d-%02d".format(year, monthOneBased, day)

    fun todayDate(): String {
        val cal = java.util.Calendar.getInstance()
        return formatDate(
            cal.get(java.util.Calendar.YEAR),
            cal.get(java.util.Calendar.MONTH) + 1,
            cal.get(java.util.Calendar.DAY_OF_MONTH)
        )
    }

    fun getDates(context: Context, uid: String): Set<String> {
        if (uid.isBlank()) return emptySet()
        val sp = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return sp.getStringSet(prefKey(uid), emptySet())?.toSet().orEmpty()
    }

    fun isSignedToday(context: Context, uid: String): Boolean =
        todayDate() in getDates(context, uid)

    fun recordDate(context: Context, uid: String, isoDate: String = todayDate()): Set<String> {
        if (uid.isBlank()) return emptySet()
        val sp = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val merged = HashSet(sp.getStringSet(prefKey(uid), emptySet()).orEmpty())
        merged.add(isoDate)
        sp.edit().putStringSet(prefKey(uid), merged).apply()
        return merged
    }

    /**
     * 以云端 GET /daily 当月真实签到记录作为权威真源（Single Source of Truth）：
     * 精确替换本机缓存中的当月记录（防止重装/换机后缺失或脏数据残留），同时保留历史月份的本地归档。
     */
    fun replaceCurrentMonthFromServer(context: Context, uid: String, days: List<JmDailyDay>): Set<String> {
        if (uid.isBlank()) return emptySet()
        val cal = java.util.Calendar.getInstance()
        val year = cal.get(java.util.Calendar.YEAR)
        val month = cal.get(java.util.Calendar.MONTH) + 1
        val maxDay = cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH)
        val currentMonthPrefix = "%04d-%02d-".format(year, month)

        val sp = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val merged = HashSet(sp.getStringSet(prefKey(uid), emptySet()).orEmpty())
        if (days.isNotEmpty()) {
            // 仅当云端返回了有效当月数组时，以云端当月记录覆盖当月本地记录
            merged.removeAll { it.startsWith(currentMonthPrefix) }
            for (d in days) {
                if (d.signed && d.dayNumber in 1..maxDay) {
                    merged.add(formatDate(year, month, d.dayNumber))
                }
            }
            sp.edit().putStringSet(prefKey(uid), merged).apply()
        }
        return merged
    }

    fun mergeCurrentMonthServerDays(context: Context, uid: String, days: List<JmDailyDay>): Set<String> =
        replaceCurrentMonthFromServer(context, uid, days)

    fun computeStreak(dates: Set<String>): Int {
        if (dates.isEmpty()) return 0
        val cal = java.util.Calendar.getInstance()
        val today = formatDate(
            cal.get(java.util.Calendar.YEAR),
            cal.get(java.util.Calendar.MONTH) + 1,
            cal.get(java.util.Calendar.DAY_OF_MONTH)
        )
        if (today !in dates) {
            cal.add(java.util.Calendar.DAY_OF_MONTH, -1)
        }
        var streak = 0
        while (streak < 366) {
            val key = formatDate(
                cal.get(java.util.Calendar.YEAR),
                cal.get(java.util.Calendar.MONTH) + 1,
                cal.get(java.util.Calendar.DAY_OF_MONTH)
            )
            if (key in dates) {
                streak++
                cal.add(java.util.Calendar.DAY_OF_MONTH, -1)
            } else {
                break
            }
        }
        return streak
    }
}

@Immutable
data class JmFavoritesResult(
    val items: List<UnifiedGallerySummary>,
    val folders: List<UnifiedFavoriteSlot>,
    val hasNextPage: Boolean
)

/**
 * JMComic 全栈协议客户端：
 * 覆盖镜像探活、登录/自动续登、每日签到、首页推荐/分类/排行/每周必看/搜索、
 * 多章节详情、章节图片模板解析、云端收藏/收藏夹、观看记录、评论与点赞。
 */
object JmApiClient {
    private val json get() = JmNetwork.json
    private val photoToAlbumCache = android.util.LruCache<String, String>(64)

    private fun coverUrl(context: Context, albumId: String): String {
        JmNetwork.ensureInit(context)
        return "${JmNetwork.activeImgHost}/media/albums/${albumId}_3x4.jpg"
    }

    private fun avatarUrl(context: Context, avatar: String): String {
        if (avatar.isBlank()) return ""
        if (avatar.startsWith("http")) return avatar
        JmNetwork.ensureInit(context)
        return "${JmNetwork.activeImgHost}/media/users/$avatar"
    }

    private fun cleanHtmlText(raw: String): String {
        if (raw.isBlank()) return ""
        if (!raw.contains('<') && !raw.contains('&')) return raw.trim()
        return HtmlCompat.fromHtml(raw, HtmlCompat.FROM_HTML_MODE_COMPACT)
            .toString()
            .replace('\uFFFC', ' ')
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trim()
    }

    internal fun computeHasNextPage(
        page: Int,
        itemsSize: Int,
        total: Int,
        defaultPageSize: Int = 20
    ): Boolean {
        if (itemsSize <= 0) return false
        val safePage = page.coerceAtLeast(1)
        val safePageSize = defaultPageSize.coerceAtLeast(1)
        if (total > 0) {
            if (safePage == 1 && itemsSize >= total) return false
            return safePage * safePageSize < total
        }
        return itemsSize >= 20
    }

    private fun JsonElement?.str(): String = when (this) {
        is JsonPrimitive -> contentOrNull.orEmpty()
        else -> ""
    }

    private fun JsonElement?.intVal(default: Int = 0): Int = when (this) {
        is JsonPrimitive -> intOrNull ?: contentOrNull?.toIntOrNull() ?: default
        else -> default
    }

    private suspend fun executeWithFailover(
        context: Context,
        path: String,
        queryParams: Map<String, String> = emptyMap(),
        multipartFields: Map<String, String>? = null
    ): String = withContext(Dispatchers.IO) {
        JmNetwork.ensureInit(context)
        val client = JmNetwork.getApiClient(context)

        fun buildRequest(baseUrl: String): Request {
            val urlBuilder = "$baseUrl/$path".toHttpUrl().newBuilder()
            queryParams.forEach { (k, v) -> urlBuilder.addQueryParameter(k, v) }
            val reqBuilder = Request.Builder().url(urlBuilder.build())
            if (multipartFields != null) {
                val mb = MultipartBody.Builder().setType(MultipartBody.FORM)
                multipartFields.forEach { (k, v) -> mb.addFormDataPart(k, v) }
                reqBuilder.post(JmWriteBody(mb.build()))
            } else {
                reqBuilder.get()
            }
            return reqBuilder.build()
        }

        fun executeOnHost(host: String): String {
            val req = buildRequest("https://$host")
            val isHtmlTemplate = path.contains("chapter_view_template")
            return client.newCall(req).execute().use { resp ->
                if (resp.code in 400..499 && resp.code != 408) throw JmRejectedRequest("HTTP ${resp.code}")
                if (resp.code != 200) throw IOException("HTTP ${resp.code}")
                val raw = resp.body.string()
                val trimmed = raw.trimStart()
                if (!isHtmlTemplate && !(trimmed.startsWith("{") || trimmed.startsWith("["))) {
                    throw IOException("Invalid JSON response")
                }
                raw
            }
        }

        // 1. 首次使用当前主域名
        val firstHost = JmNetwork.activeApiHost
        if (multipartFields != null) {
            try {
                return@withContext executeOnHost(firstHost)
            } catch (e: IOException) {
                if (path == "login" || e is JmRejectedRequest) throw e
                throw JmWriteUnconfirmed(context.getString(R.string.jm_write_unconfirmed), e)
            }
        }
        val firstAttempt = runCatching { executeOnHost(firstHost) }
        if (firstAttempt.isSuccess) return@withContext firstAttempt.getOrThrow()

        // 2. 若因登录态过期（AVS 失效）报错且非 login 请求，尝试静默续登一次
        val errMsg = firstAttempt.exceptionOrNull()?.message.orEmpty()
        if (path != "login" && (errMsg.contains("登录") || errMsg.contains("登入") || errMsg.contains("login", true) || errMsg.contains("401"))) {
            if (tryAutoRelogin(context)) {
                val reloginRetry = runCatching { executeOnHost(JmNetwork.activeApiHost) }
                if (reloginRetry.isSuccess) return@withContext reloginRetry.getOrThrow()
            }
        }

        // 3. 当前域名异常时：先快速尝试最近测速已知的次优健康节点，若无或仍失败则立即并发竞速探活毫秒级切线
        val lastError: Throwable = firstAttempt.exceptionOrNull() ?: IOException("JM 节点异常")
        val fastFallbackHost = JmNetwork.lastProbeResultsFlow.value
            .firstOrNull { it.reachable && !it.host.equals(firstHost, ignoreCase = true) }
            ?.host
        if (fastFallbackHost != null) {
            val fastAttempt = runCatching { executeOnHost(fastFallbackHost) }
            if (fastAttempt.isSuccess) {
                JmNetwork.setApiHost(context, fastFallbackHost)
                return@withContext fastAttempt.getOrThrow()
            }
        }

        val excluded = buildSet {
            add(firstHost)
            if (fastFallbackHost != null) add(fastFallbackHost)
        }
        val recoveredHost = JmNetwork.discoverAndProbeBestDomain(
            context = context,
            excludeHosts = excluded,
            forceRefreshRemote = true
        ) ?: throw lastError
        executeOnHost(recoveredHost)
    }

    suspend fun fetchSettings(context: Context): Result<Unit> = runCatching {
        val raw = executeWithFailover(context, "setting")
        val obj = json.parseToJsonElement(raw).jsonObject
        val imgHost = obj["img_host"].str()
        if (imgHost.isNotBlank()) {
            JmNetwork.setImgHost(context, imgHost)
        }
    }

    suspend fun login(context: Context, username: String, password: String): Result<JmUserProfile> = runCatching {
        val raw = executeWithFailover(
            context = context,
            path = "login",
            multipartFields = mapOf(
                "username" to username.trim(),
                "password" to password
            )
        )
        val obj = json.parseToJsonElement(raw).jsonObject
        val uid = obj["uid"].str()
        if (uid.isBlank()) throw IOException("登录失败：请检查账号或密码")
        val profile = JmUserProfile(
            uid = uid,
            username = obj["username"].str().ifBlank { username.trim() },
            email = obj["email"].str(),
            avatar = avatarUrl(context, obj["photo"].str()),
            level = obj["level"].intVal(),
            levelName = obj["level_name"].str(),
            coin = obj["coin"].intVal(),
            exp = obj["exp"].intVal(),
            nextLevelExp = obj["nextLevelExp"].intVal(),
            favoritesCount = obj["favorites"].intVal(),
            favoritesMax = obj["album_favorites_max"].intVal()
        )
        JmNetwork.saveUserProfile(context, profile)
        JmNetwork.saveCredentials(context, username.trim(), password)
        profile
    }

    suspend fun tryAutoRelogin(context: Context): Boolean {
        val creds = JmNetwork.getSavedCredentials(context) ?: return false
        return login(context, creds.first, creds.second).isSuccess
    }

    suspend fun fetchDailyInfo(context: Context): Result<JmDailyInfo> = runCatching {
        val uid = JmNetwork.userProfile.value.uid
        if (uid.isBlank()) throw IOException("请先登录 JMComic")
        val raw = executeWithFailover(context, "daily", mapOf("user_id" to uid))
        val obj = json.parseToJsonElement(raw).jsonObject
        val dailyId = obj["daily_id"].str()

        // JM 服务端 GET /daily 返回的 record 为按周分组的二维数组 List<List<RecordItem>>，同时兼容一维数组
        val rawRecord = obj["record"] as? JsonArray
        val flatObjects = ArrayList<JsonObject>(31)
        rawRecord?.forEach { el ->
            when (el) {
                is JsonArray -> el.forEach { inner ->
                    if (inner is JsonObject) flatObjects.add(inner)
                }
                is JsonObject -> flatObjects.add(el)
                else -> Unit
            }
        }

        val cal = java.util.Calendar.getInstance()
        val curYear = cal.get(java.util.Calendar.YEAR)
        val curMonth = cal.get(java.util.Calendar.MONTH) + 1
        val maxDay = cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH)
        val todayDay = cal.get(java.util.Calendar.DAY_OF_MONTH)
        val todayIso = JmCheckInHistoryStore.todayDate()

        val days = flatObjects.mapIndexed { idx, d ->
            val rawDate = d["date"].str()
            val parsedDay = rawDate.trim().toIntOrNull()
                ?: Regex("""(\d{1,2})$""").find(rawDate.trim())?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: (idx + 1)
            val isSigned = d["signed"].intVal(0) == 1 || d["signed"].str().equals("true", ignoreCase = true)
            val isBonus = d["bonus"].intVal(0) == 1 || d["bonus"].str().equals("true", ignoreCase = true)
            JmDailyDay(
                dayNumber = parsedDay,
                signed = isSigned,
                bonus = isBonus,
                rawDate = rawDate
            )
        }

        val bonusDates = buildSet {
            for (d in days) {
                if (d.bonus && d.dayNumber in 1..maxDay) {
                    add(JmCheckInHistoryStore.formatDate(curYear, curMonth, d.dayNumber))
                }
            }
        }

        // 以云端当月签到记录作为权威真源同步更新本地缓存
        var allDates = JmCheckInHistoryStore.replaceCurrentMonthFromServer(context, uid, days)
        val serverMsg = obj["msg"].str()
        val serverTodaySigned = days.any { it.dayNumber == todayDay && it.signed } ||
            obj["is_signed"].intVal(0) == 1 ||
            obj["signed"].intVal(0) == 1 ||
            serverMsg.contains("已签到") || serverMsg.contains("已簽到")
        val signedToday = if (days.isNotEmpty()) serverTodaySigned else (serverTodaySigned || (todayIso in allDates))
        if (signedToday && todayIso !in allDates) {
            allDates = JmCheckInHistoryStore.recordDate(context, uid, todayIso)
        }
        val currentMonthPrefix = "%04d-%02d-".format(curYear, curMonth)
        val monthSignedCount = allDates.count { it.startsWith(currentMonthPrefix) }
        val streak = JmCheckInHistoryStore.computeStreak(allDates)
        JmDailyInfo(
            dailyId = dailyId,
            signedToday = signedToday,
            message = serverMsg,
            streakText = if (monthSignedCount > 0) "$monthSignedCount" else "",
            days = days,
            signedDates = allDates,
            bonusDates = bonusDates,
            currentStreak = streak,
            eventName = obj["event_name"].str(),
            currentProgress = obj["currentProgress"].str(),
            threeDaysCoin = obj["three_days_coin"].intVal(0),
            threeDaysExp = obj["three_days_exp"].intVal(0),
            sevenDaysCoin = obj["seven_days_coin"].intVal(0),
            sevenDaysExp = obj["seven_days_exp"].intVal(0)
        )
    }

    suspend fun dailyCheckIn(context: Context): Result<String> = runCatching {
        val uid = JmNetwork.userProfile.value.uid
        if (uid.isBlank()) throw IOException("请先登录 JMComic")
        val info = fetchDailyInfo(context).getOrThrow()
        val raw = executeWithFailover(
            context = context,
            path = "daily_chk",
            multipartFields = mapOf(
                "user_id" to uid,
                "daily_id" to info.dailyId
            )
        )
        val obj = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()
        val msg = obj?.get("msg").str().ifBlank { "签到成功" }
        // 无论首次签到成功还是服务端提示今日已签，均立刻写入本地打卡日历，并静默刷新用户硬币与经验
        JmCheckInHistoryStore.recordDate(context, uid)
        runCatching { tryAutoRelogin(context) }
        msg
    }

    private fun parseAlbumItem(context: Context, obj: JsonObject): UnifiedGallerySummary? {
        val id = obj["id"].str().ifBlank { obj["aid"].str() }
        if (id.isBlank()) return null
        val title = obj["name"].str().ifBlank { obj["title"].str() }
        val author = obj["author"].str()
        val category = (obj["category"] as? JsonObject)?.get("title").str()
            .ifBlank { obj["category_sub"]?.let { (it as? JsonObject)?.get("title").str() }.orEmpty() }
        val likesNum = obj["liked"].intVal(0)
        val subtitle = buildString {
            if (author.isNotBlank()) append(author)
            if (category.isNotBlank()) {
                if (isNotEmpty()) append(" · ")
                append(category)
            }
            if (likesNum > 0) {
                if (isNotEmpty()) append(" · ♥ ")
                append(likesNum)
            }
        }
        return UnifiedGallerySummary(
            key = GalleryKey(SourceId.JMCOMIC, id),
            title = title.ifBlank { "JM$id" },
            subtitle = subtitle,
            coverUrl = coverUrl(context, id),
            category = category,
            uploader = author
        )
    }

    suspend fun fetchPromoteSections(context: Context): Result<List<UnifiedPromoteSection>> = runCatching {
        val raw = executeWithFailover(context, "promote")
        val arr = json.parseToJsonElement(raw).jsonArray
        val sections = ArrayList<UnifiedPromoteSection>()
        for ((idx, blockEl) in arr.withIndex()) {
            val block = blockEl as? JsonObject ?: continue
            val type = block["type"].str().lowercase()
            if (type == "library" || type == "novels") continue
            val title = block["title"].str().ifBlank { "精选推荐" }
            val slug = block["slug"].str()
            val content = block["content"] as? JsonArray ?: continue
            val seen = HashSet<String>()
            val items = content.mapNotNull { itemEl ->
                val itemObj = itemEl as? JsonObject ?: return@mapNotNull null
                val parsed = parseAlbumItem(context, itemObj) ?: return@mapNotNull null
                if (seen.add(parsed.key.galleryId)) parsed else null
            }
            if (items.isNotEmpty()) {
                sections.add(UnifiedPromoteSection(id = "${block["id"].str()}_$idx", title = title, slug = slug, items = items))
            }
        }
        sections
    }

    suspend fun fetchPromote(context: Context): Result<UnifiedFeedPage> = runCatching {
        val sections = fetchPromoteSections(context).getOrThrow()
        val seen = HashSet<String>()
        val items = ArrayList<UnifiedGallerySummary>()
        sections.forEach { sec ->
            sec.items.forEach { if (seen.add(it.key.galleryId)) items.add(it) }
        }
        UnifiedFeedPage(items = items, hasNextPage = false, nextPageNumber = 1)
    }

    suspend fun fetchCategories(context: Context): Result<List<JmCategoryOption>> = runCatching {
        val raw = executeWithFailover(context, "categories")
        val obj = json.parseToJsonElement(raw).jsonObject
        val arr = obj["categories"] as? JsonArray ?: JsonArray(emptyList())
        val list = ArrayList<JmCategoryOption>()
        list.add(JmCategoryOption(slug = "0", name = "全部"))
        for (el in arr) {
            val c = el as? JsonObject ?: continue
            val slug = c["slug"].str()
            val name = c["name"].str()
            if (slug.isNotBlank() && name.isNotBlank()) {
                list.add(JmCategoryOption(slug = slug, name = name))
            }
        }
        list
    }

    suspend fun fetchCategoryFilter(
        context: Context,
        page: Int = 1,
        categorySlug: String = "0",
        sort: String = "" // ""=最新, mv=总排行, mv_m=月排行, mv_w=周排行, mv_t=日排行, tf=最多爱心
    ): Result<UnifiedFeedPage> = runCatching {
        val raw = executeWithFailover(
            context = context,
            path = "categories/filter",
            queryParams = mapOf(
                "page" to page.coerceAtLeast(1).toString(),
                "c" to categorySlug,
                "o" to sort
            )
        )
        val obj = json.parseToJsonElement(raw).jsonObject
        val content = obj["content"] as? JsonArray ?: JsonArray(emptyList())
        val items = content.mapNotNull { (it as? JsonObject)?.let { o -> parseAlbumItem(context, o) } }
        val total = obj["total"].intVal()
        UnifiedFeedPage(
            items = items,
            hasNextPage = computeHasNextPage(page, items.size, total, defaultPageSize = 80),
            nextPageNumber = page + 1,
            totalHint = if (total > 0) "共 $total 本" else ""
        )
    }

    suspend fun fetchWeekPeriods(context: Context): Result<List<JmWeekPeriod>> = runCatching {
        val raw = executeWithFailover(context, "week")
        val obj = json.parseToJsonElement(raw).jsonObject
        val cats = obj["categories"] as? JsonArray ?: JsonArray(emptyList())
        cats.mapNotNull { el ->
            val c = el as? JsonObject ?: return@mapNotNull null
            val id = c["id"].str()
            val title = c["time"].str().ifBlank { c["title"].str() }
            if (id.isNotBlank()) JmWeekPeriod(id, title.ifBlank { "第 $id 期" }) else null
        }
    }

    suspend fun fetchWeekFilter(
        context: Context,
        periodId: String,
        type: String = "hanman", // hanman / manga / another
        page: Int = 1
    ): Result<UnifiedFeedPage> = runCatching {
        val raw = executeWithFailover(
            context = context,
            path = "week/filter",
            queryParams = mapOf(
                "page" to page.coerceAtLeast(1).toString(),
                "id" to periodId,
                "type" to type
            )
        )
        val obj = json.parseToJsonElement(raw).jsonObject
        val content = obj["list"] as? JsonArray ?: JsonArray(emptyList())
        val items = content.mapNotNull { (it as? JsonObject)?.let { o -> parseAlbumItem(context, o) } }
        val total = obj["total"].intVal(obj["count"].intVal(0))
        UnifiedFeedPage(
            items = items,
            hasNextPage = computeHasNextPage(page, items.size, total, defaultPageSize = 20),
            nextPageNumber = page + 1
        )
    }

    suspend fun search(
        context: Context,
        query: String,
        page: Int = 1,
        sort: String = "mr" // mr=最新, mv=最多点击, mp=最多图片, tf=最多爱心
    ): Result<UnifiedFeedPage> = runCatching {
        val trimmed = query.trim()
        val raw = executeWithFailover(
            context = context,
            path = "search",
            queryParams = mapOf(
                "page" to page.coerceAtLeast(1).toString(),
                "o" to sort,
                "search_query" to trimmed
            )
        )
        val obj = json.parseToJsonElement(raw).jsonObject
        val redirectAid = obj["redirect_aid"].str()
        if (redirectAid.isNotBlank() && redirectAid != "0") {
            return@runCatching UnifiedFeedPage(
                items = emptyList(),
                hasNextPage = false,
                redirectGalleryKey = GalleryKey(SourceId.JMCOMIC, redirectAid)
            )
        }
        val content = obj["content"] as? JsonArray ?: JsonArray(emptyList())
        val items = content.mapNotNull { (it as? JsonObject)?.let { o -> parseAlbumItem(context, o) } }
        val total = obj["total"].intVal()
        UnifiedFeedPage(
            items = items,
            hasNextPage = computeHasNextPage(page, items.size, total, defaultPageSize = 20),
            nextPageNumber = page + 1,
            totalHint = if (total > 0) "共 $total 本" else ""
        )
    }

    /**
     * 将 JM `/photo/{chapterId}` 章节 ID 反查为所属相册 ID（带内存 LRU 缓存，单话本或查询失败时回退为原 ID）。
     */
    suspend fun resolveAlbumIdForPhoto(context: Context, photoId: String): String {
        val clean = photoId.filter(Char::isDigit)
        if (clean.isBlank()) return photoId
        photoToAlbumCache.get(clean)?.let { return it }
        return runCatching {
            val raw = executeWithFailover(context, "chapter", mapOf("id" to clean))
            val obj = json.parseToJsonElement(raw).jsonObject
            val seriesId = obj["series_id"].str().filter(Char::isDigit)
            val resolved = if (seriesId.isNotBlank() && seriesId != "0") seriesId else clean
            photoToAlbumCache.put(clean, resolved)
            resolved
        }.getOrDefault(clean)
    }

    suspend fun fetchAlbumDetail(context: Context, albumId: String): Result<UnifiedGalleryDetail> = runCatching {
        val raw = executeWithFailover(context, "album", mapOf("id" to albumId))
        val obj = json.parseToJsonElement(raw).jsonObject

        val id = obj["id"].str().ifBlank { albumId }
        val name = obj["name"].str().ifBlank { "JM$id" }
        val desc = obj["description"].str()
        val totalViews = obj["total_views"].str()
        val likes = obj["likes"].intVal()
        val isFav = obj["is_favorite"]?.jsonPrimitive?.contentOrNull?.equals("true", ignoreCase = true) == true
        val isLiked = obj["liked"]?.jsonPrimitive?.contentOrNull?.equals("true", ignoreCase = true) == true
        val commentTotal = obj["comment_total"].intVal()

        fun extractStringList(key: String): List<String> {
            val arr = obj[key] as? JsonArray ?: return emptyList()
            return arr.mapNotNull { it.str().trim().takeIf { s -> s.isNotEmpty() } }
        }

        val authors = extractStringList("author")
        val tags = extractStringList("tags")
        val works = extractStringList("works")
        val actors = extractStringList("actors")

        val tagGroups = ArrayList<UnifiedTagGroup>()
        if (authors.isNotEmpty()) {
            tagGroups.add(UnifiedTagGroup("author", "作者", authors.map { UnifiedTag("author", it, it) }))
        }
        if (works.isNotEmpty()) {
            tagGroups.add(UnifiedTagGroup("works", "作品", works.map { UnifiedTag("works", it, it) }))
        }
        if (actors.isNotEmpty()) {
            tagGroups.add(UnifiedTagGroup("actors", "角色", actors.map { UnifiedTag("actors", it, it) }))
        }
        if (tags.isNotEmpty()) {
            tagGroups.add(UnifiedTagGroup("tags", "标签", tags.map { UnifiedTag("tags", it, it) }))
        }

        val seriesArr = obj["series"] as? JsonArray ?: JsonArray(emptyList())
        val chapters = if (seriesArr.isEmpty()) {
            listOf(UnifiedChapter(chapterId = id, title = "全一话", sortLabel = "1", index = 0))
        } else {
            val rawPairs = seriesArr.mapIndexedNotNull { index, el ->
                val s = el as? JsonObject ?: return@mapIndexedNotNull null
                val cid = s["id"].str()
                if (cid.isBlank()) return@mapIndexedNotNull null
                val sortLabel = s["sort"].str().ifBlank { (index + 1).toString() }
                val rawName = s["name"].str().trim()
                Triple(cid, sortLabel, rawName)
            }
            val sortCounts = rawPairs.groupingBy { it.second }.eachCount()
            val sortSeen = HashMap<String, Int>()
            val baseNamed = rawPairs.map { (cid, sortLabel, rawName) ->
                val occ = (sortSeen[sortLabel] ?: 0) + 1
                sortSeen[sortLabel] = occ
                val baseTitle = when {
                    rawName.isNotBlank() -> rawName
                    (sortCounts[sortLabel] ?: 1) > 1 -> "第 $sortLabel-$occ 话"
                    else -> "第 $sortLabel 话"
                }
                Triple(cid, sortLabel, baseTitle)
            }
            val titleCounts = baseNamed.groupingBy { it.third }.eachCount()
            val titleSeen = HashMap<String, Int>()
            baseNamed.mapIndexed { index, (cid, sortLabel, baseTitle) ->
                val dupIdx = (titleSeen[baseTitle] ?: 0) + 1
                titleSeen[baseTitle] = dupIdx
                val finalTitle = if ((titleCounts[baseTitle] ?: 1) > 1) "$baseTitle ($dupIdx)" else baseTitle
                UnifiedChapter(chapterId = cid, title = finalTitle, sortLabel = sortLabel, index = index)
            }
        }

        val relatedArr = obj["related_list"] as? JsonArray ?: JsonArray(emptyList())
        val related = relatedArr.mapNotNull { (it as? JsonObject)?.let { o -> parseAlbumItem(context, o) } }

        UnifiedGalleryDetail(
            key = GalleryKey(SourceId.JMCOMIC, id),
            title = name,
            subtitle = "JM$id",
            description = desc,
            coverUrl = coverUrl(context, id),
            uploader = authors.joinToString(", "),
            viewsCount = totalViews,
            likesCount = likes,
            isFavorited = isFav,
            isLiked = isLiked,
            tagGroups = tagGroups,
            chapters = chapters,
            related = related,
            commentCount = commentTotal
        )
    }

    /**
     * 解析章节 HTML 模板，提取图片列表、imghost、scramble_id、speed。
     */
    suspend fun fetchChapterPages(
        context: Context,
        chapterId: String,
        shunt: Int = JmNetwork.activeImgShunt
    ): Result<List<UnifiedPageRequest.JmScrambled>> = runCatching {
        val ts = System.currentTimeMillis() / 1000L
        val html = executeWithFailover(
            context = context,
            path = "chapter_view_template",
            queryParams = mapOf(
                "id" to chapterId,
                "app_img_shunt" to shunt.coerceIn(1, 4).toString(),
                "mode" to "vertical",
                "page" to "0",
                "express" to "off",
                "v" to ts.toString()
            )
        )

        val resultRegex = Regex("""const\s+result\s*=\s*(\{.*?\});""", RegexOption.DOT_MATCHES_ALL)
        val configRegex = Regex("""const\s+config\s*=\s*(\{.*?\});""", RegexOption.DOT_MATCHES_ALL)
        val scrambleRegex = Regex("""var\s+scramble_id\s*=\s*(\d+)""")
        val speedRegex = Regex("""var\s+speed\s*=\s*['"]?([^'";\s]+)['"]?""")

        val resultJsonStr = resultRegex.find(html)?.groupValues?.getOrNull(1)
            ?: throw IOException("无法解析章节图片列表（可能需要切换分流或稍后重试）")
        val configJsonStr = configRegex.find(html)?.groupValues?.getOrNull(1)

        // chapter_view_template 内嵌的是 JS 对象字面量（含单引号和尾逗号），统一转为合法 JSON 再解析
        fun sanitizeJsObject(raw: String): String = raw
            .replace('\'', '"')
            .replace(Regex(",\\s*([}\\]])"), "$1")

        val resultObj = json.parseToJsonElement(sanitizeJsObject(resultJsonStr)).jsonObject
        val configObj = configJsonStr?.let {
            runCatching { json.parseToJsonElement(sanitizeJsObject(it)).jsonObject }.getOrNull()
        }

        val imagesArr = resultObj["images"] as? JsonArray ?: JsonArray(emptyList())
        val jmId = configObj?.get("jmid").str().ifBlank { chapterId }
        val imgHost = configObj?.get("imghost").str()
            .ifBlank { JmNetwork.activeImgHost }
            .trimEnd('/')
        val cacheSuffix = configObj?.get("cache").str()
        val scrambleId = scrambleRegex.find(html)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 220980
        val speed = speedRegex.find(html)?.groupValues?.getOrNull(1).orEmpty()

        imagesArr.mapIndexedNotNull { idx, el ->
            val fileName = el.str().trim()
            if (fileName.isEmpty()) return@mapIndexedNotNull null
            val fullUrl = "$imgHost/media/photos/$jmId/$fileName$cacheSuffix"
            UnifiedPageRequest.JmScrambled(
                pageIndex = idx,
                chapterId = jmId,
                pageName = fileName,
                url = fullUrl,
                scrambleId = scrambleId,
                speed = speed
            )
        }
    }

    suspend fun fetchFavorites(
        context: Context,
        page: Int = 1,
        sort: String = "mr", // mr=最新收藏, mp=最新更新
        folderId: String = "0"
    ): Result<JmFavoritesResult> = runCatching {
        val raw = executeWithFailover(
            context = context,
            path = "favorite",
            queryParams = mapOf(
                "page" to page.coerceAtLeast(1).toString(),
                "o" to sort,
                "folder_id" to folderId
            )
        )
        val obj = json.parseToJsonElement(raw).jsonObject
        val listArr = obj["list"] as? JsonArray ?: JsonArray(emptyList())
        val items = listArr.mapNotNull { (it as? JsonObject)?.let { o -> parseAlbumItem(context, o) } }

        val folderArr = obj["folder_list"] as? JsonArray ?: JsonArray(emptyList())
        val folders = ArrayList<UnifiedFavoriteSlot>()
        folders.add(UnifiedFavoriteSlot(id = "0", name = "全部收藏", count = obj["total"].intVal(-1)))
        for (el in folderArr) {
            val f = el as? JsonObject ?: continue
            val fid = f["FID"].str().ifBlank { f["id"].str() }
            val fname = f["name"].str()
            if (fid.isNotBlank() && fname.isNotBlank()) {
                folders.add(UnifiedFavoriteSlot(id = fid, name = fname))
            }
        }

        val totalFav = obj["total"].intVal(obj["count"].intVal(0))
        JmFavoritesResult(
            items = items,
            folders = folders,
            hasNextPage = computeHasNextPage(page, items.size, totalFav, defaultPageSize = 20)
        )
    }

    suspend fun toggleFavorite(context: Context, albumId: String, wasFavorite: Boolean): Result<Boolean> = runCatching {
        val account = JmNetwork.userProfile.value.uid
        val raw = try {
            executeWithFailover(
                context = context,
                path = "favorite",
                multipartFields = mapOf("aid" to albumId)
            )
        } catch (e: JmWriteUnconfirmed) {
            // 只回读明确的布尔值，缺少字段不能推断为已取消。
            val confirmed = runCatching {
                val latest = executeWithFailover(context, "album", mapOf("id" to albumId))
                json.parseToJsonElement(latest).jsonObject["is_favorite"].str().lowercase().toBooleanStrictOrNull()
            }.getOrNull()
            if (account.isEmpty() || account != JmNetwork.userProfile.value.uid) throw e
            return@runCatching confirmed?.takeIf { it != wasFavorite } ?: throw e
        }
        val obj = json.parseToJsonElement(raw).jsonObject
        val status = obj["status"].str().lowercase()
        val type = obj["type"].str().lowercase()
        when (type) {
            "add" -> true
            "remove" -> false
            else -> if (status == "ok") !wasFavorite else throw JmWriteUnconfirmed(
                context.getString(R.string.jm_write_unconfirmed), IOException("收藏响应缺少明确结果")
            )
        }
    }

    suspend fun createFavoriteFolder(context: Context, folderName: String): Result<Unit> = runCatching {
        executeWithFailover(
            context = context,
            path = "favorite_folder",
            multipartFields = mapOf(
                "type" to "add",
                "folder_name" to folderName.trim()
            )
        )
    }

    suspend fun moveToFavoriteFolder(context: Context, albumId: String, folderId: String): Result<Unit> = runCatching {
        executeWithFailover(
            context = context,
            path = "favorite_folder",
            multipartFields = mapOf(
                "type" to "move",
                "folder_id" to folderId,
                "aid" to albumId
            )
        )
    }

    suspend fun fetchWatchHistory(context: Context, page: Int = 1): Result<UnifiedFeedPage> = runCatching {
        val raw = executeWithFailover(context, "watch_list", mapOf("page" to page.coerceAtLeast(1).toString()))
        val obj = json.parseToJsonElement(raw).jsonObject
        val listArr = obj["list"] as? JsonArray ?: JsonArray(emptyList())
        val items = listArr.mapNotNull { (it as? JsonObject)?.let { o -> parseAlbumItem(context, o) } }
        val total = obj["total"].intVal(obj["count"].intVal(0))
        UnifiedFeedPage(
            items = items,
            hasNextPage = computeHasNextPage(page, items.size, total, defaultPageSize = 20),
            nextPageNumber = page + 1
        )
    }

    suspend fun likeAlbum(context: Context, id: String): Result<String> = runCatching {
        val raw = executeWithFailover(context, "like", multipartFields = mapOf("id" to id))
        val obj = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()
        obj?.get("msg").str().ifBlank { "已点赞" }
    }

    suspend fun fetchComments(context: Context, albumId: String, page: Int = 1): Result<List<UnifiedComment>> = runCatching {
        val raw = executeWithFailover(
            context = context,
            path = "forum",
            queryParams = mapOf(
                "page" to page.coerceAtLeast(1).toString(),
                "aid" to albumId,
                "mode" to "manhua"
            )
        )
        val obj = json.parseToJsonElement(raw).jsonObject
        val arr = obj["list"] as? JsonArray ?: JsonArray(emptyList())
        arr.mapNotNull { el ->
            val c = el as? JsonObject ?: return@mapNotNull null
            val cid = c["CID"].str().ifBlank { c["id"].str() }
            val user = c["username"].str().ifBlank { c["nickname"].str() }
            val content = cleanHtmlText(c["content"].str())
            val time = c["addtime"].str()
            val photo = avatarUrl(context, c["photo"].str())
            val repliesArr = c["replys"] as? JsonArray ?: JsonArray(emptyList())
            val replies = repliesArr.mapNotNull { rEl ->
                val r = rEl as? JsonObject ?: return@mapNotNull null
                UnifiedCommentReply(
                    id = r["CID"].str().ifBlank { r["id"].str() },
                    author = r["username"].str().ifBlank { r["nickname"].str() }.ifBlank { "匿名" },
                    postedTime = r["addtime"].str(),
                    content = cleanHtmlText(r["content"].str())
                )
            }
            UnifiedComment(
                id = cid,
                author = user.ifBlank { "匿名" },
                avatarUrl = photo,
                postedTime = time,
                content = content,
                replyCount = replies.size,
                replies = replies
            )
        }
    }

    suspend fun fetchMyComments(context: Context, page: Int = 1): Result<List<UnifiedComment>> = runCatching {
        val uid = JmNetwork.userProfile.value.uid
        if (uid.isBlank()) throw IOException("请先登录 JMComic")
        val raw = executeWithFailover(
            context = context,
            path = "forum",
            queryParams = mapOf(
                "page" to page.coerceAtLeast(1).toString(),
                "uid" to uid
            )
        )
        val obj = json.parseToJsonElement(raw).jsonObject
        val arr = obj["list"] as? JsonArray ?: JsonArray(emptyList())
        arr.mapNotNull { el ->
            val c = el as? JsonObject ?: return@mapNotNull null
            UnifiedComment(
                id = c["CID"].str().ifBlank { c["id"].str() },
                author = c["name"].str().ifBlank { "JM#${c["AID"].str()}" },
                postedTime = c["addtime"].str(),
                content = cleanHtmlText(c["content"].str())
            )
        }
    }

    suspend fun postComment(
        context: Context,
        albumId: String,
        content: String,
        replyCommentId: String? = null
    ): Result<Unit> = runCatching {
        val fields = LinkedHashMap<String, String>()
        fields["comment"] = content.trim()
        fields["aid"] = albumId
        fields["status"] = ""
        if (!replyCommentId.isNullOrBlank()) {
            fields["comment_id"] = replyCommentId
        }
        executeWithFailover(context, "comment", multipartFields = fields)
    }
}
