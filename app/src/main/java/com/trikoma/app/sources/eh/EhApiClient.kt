package com.trikoma.app.sources.eh

import android.content.Context
import com.trikoma.app.sources.core.UnifiedComment
import com.trikoma.app.sources.core.UnifiedFavoriteSlot
import com.trikoma.app.sources.core.UnifiedFeedPage
import com.trikoma.app.sources.core.UnifiedGalleryDetail
import com.trikoma.app.sources.core.UnifiedThumbItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

enum class EhFeedType {
    FRONT, POPULAR, WATCHED, TOPLIST
}

/**
 * 固定大小条带互斥锁池：恒定内存占用，永不清空表项，确保同一 key 始终严格串行单飞。
 */
private class StripedMutex(stripes: Int = 64) {
    private val mask = stripes - 1
    private val pool = Array(stripes) { Mutex() }

    init {
        require(stripes > 0 && (stripes and mask) == 0) { "stripes must be a power of 2" }
    }

    operator fun get(key: String): Mutex = pool[key.hashCode() and mask]
}

/**
 * E-Hentai / ExHentai 全栈协议客户端：
 * 覆盖表/里站自动切换、紧凑模式强校验、双向游标分页、详情/缩略图分页、
 * showKey 并发协调 + showpage/MPV 2步高速解图、10槽位收藏写后读回校验、
 * 评分、评论发表/投票、ExHentai 解锁与 GP 配额查询。
 */
object EhApiClient {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    private val showKeyCache = android.util.LruCache<String, String>(64)
    private val showKeyLocks = StripedMutex(64)
    private val mpvCache = android.util.LruCache<String, Pair<String, List<String>>>(24)
    private val favMutationLocks = StripedMutex(32)
    private val thumbPageCache = android.util.LruCache<String, List<UnifiedThumbItem>>(96)
    private val pageLinkCache = android.util.LruCache<String, Pair<String, String>>(1024)
    private val galleryThumbPerPage = ConcurrentHashMap<String, Int>()
    private val thumbPageLocks = StripedMutex(64)
    private val IMG_KEY_REGEX = Regex("""/s/([0-9a-f]+)/""")

    // 内存缓存已解析的图片地址（有界 256 项，含 nl 参数供重试切换 H@H 节点），彻底杜绝长会话无限增长
    private val resolvedPageCache = android.util.LruCache<String, EhResolvedImage>(256)

    @JvmStatic
    fun clearCaches() {
        resolvedPageCache.evictAll()
        mpvCache.evictAll()
        showKeyCache.evictAll()
        thumbPageCache.evictAll()
        pageLinkCache.evictAll()
        galleryThumbPerPage.clear()
    }

    fun getCachedPageLink(gid: String, isEx: Boolean, pageOneBased: Int): Pair<String, String>? =
        pageLinkCache.get("$gid:$isEx:$pageOneBased")

    fun getEstimatedThumbsPerPage(gid: String, isEx: Boolean): Int =
        galleryThumbPerPage["$gid:$isEx"] ?: 20

    fun cacheThumbnailsFromDetail(detail: UnifiedGalleryDetail) {
        val gid = detail.key.galleryId
        val isEx = detail.ehIsEx
        val thumbs = detail.thumbnails
        if (thumbs.isEmpty()) return
        thumbPageCache.put("$gid:$isEx:0", thumbs)
        if (detail.pageCount > thumbs.size) {
            galleryThumbPerPage["$gid:$isEx"] = thumbs.size.coerceAtLeast(1)
        } else {
            galleryThumbPerPage.putIfAbsent("$gid:$isEx", thumbs.size.coerceAtLeast(20))
        }
        cacheThumbLinks(gid, isEx, thumbs)
    }

    private fun cacheThumbLinks(gid: String, isEx: Boolean, thumbs: List<UnifiedThumbItem>) {
        for (t in thumbs) {
            if (t.pageHref.isBlank()) continue
            val imgKey = IMG_KEY_REGEX.find(t.pageHref)?.groupValues?.get(1).orEmpty()
            pageLinkCache.put("$gid:$isEx:${t.pageIndex + 1}", t.pageHref to imgKey)
        }
    }

    private fun baseUrl(context: Context, forceEx: Boolean? = null): String = when (forceEx) {
        true -> "https://exhentai.org"
        false -> "https://e-hentai.org"
        null -> EhCookieStore.activeBaseUrl(context)
    }

    private suspend fun getHtml(context: Context, url: String): String = withContext(Dispatchers.IO) {
        val req = Request.Builder().url(url).get().build()
        EhNetwork.getClient(context).newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
            resp.body.string()
        }
    }

    private suspend fun postApiJson(context: Context, isEx: Boolean, payload: String): String = withContext(Dispatchers.IO) {
        val url = "${baseUrl(context, isEx)}/api.php"
        val req = Request.Builder()
            .url(url)
            .post(payload.toRequestBody(JSON_MEDIA))
            .build()
        EhNetwork.getClient(context).newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
            resp.body.string()
        }
    }

    suspend fun fetchFeed(
        context: Context,
        feedType: EhFeedType = EhFeedType.FRONT,
        query: String = "",
        fCatsExclusionMask: Int = 0,
        advParams: EhAdvSearchParams = EhAdvSearchParams(),
        nextCursor: String? = null,
        prevCursor: String? = null,
        toplistType: String = "15", // 15=昨日, 13=本月, 12=本年, 11=历史
        toplistPageZeroBased: Int = 0
    ): Result<UnifiedFeedPage> = runCatching {
        val isEx = EhCookieStore.isExMode(context)
        if (feedType == EhFeedType.TOPLIST) {
            val url = "https://e-hentai.org/toplist.php".toHttpUrl().newBuilder()
                .addQueryParameter("tl", toplistType)
                .addQueryParameter("p", toplistPageZeroBased.coerceAtLeast(0).toString())
                .build().toString()
            val html = getHtml(context, url)
            return@runCatching EhParsers.parseToplist(html, toplistPageZeroBased)
        }

        val path = when (feedType) {
            EhFeedType.FRONT -> ""
            EhFeedType.POPULAR -> "popular"
            EhFeedType.WATCHED -> "watched"
            EhFeedType.TOPLIST -> ""
        }
        val b = "${baseUrl(context, isEx)}/$path".toHttpUrl().newBuilder()
        if (feedType != EhFeedType.POPULAR) {
            if (fCatsExclusionMask > 0) b.addQueryParameter("f_cats", fCatsExclusionMask.toString())
            if (query.isNotBlank()) b.addQueryParameter("f_search", query.trim())
            if (advParams.isActive) {
                b.addQueryParameter("advsearch", "1")
                if (advParams.minRating in 2..5) {
                    b.addQueryParameter("f_sr", "on")
                    b.addQueryParameter("f_srdd", advParams.minRating.toString())
                }
                if (advParams.minPages.isNotBlank() || advParams.maxPages.isNotBlank()) {
                    b.addQueryParameter("f_sp", "on")
                    if (advParams.minPages.isNotBlank()) b.addQueryParameter("f_spf", advParams.minPages.trim())
                    if (advParams.maxPages.isNotBlank()) b.addQueryParameter("f_spt", advParams.maxPages.trim())
                }
                if (advParams.includeExpunged) b.addQueryParameter("f_sh", "on")
                if (advParams.hasTorrent) b.addQueryParameter("f_sto", "on")
            }
            if (!nextCursor.isNullOrBlank()) b.addQueryParameter("next", nextCursor)
            if (!prevCursor.isNullOrBlank()) b.addQueryParameter("prev", prevCursor)
            if (advParams.jump.isNotBlank()) b.addQueryParameter("jump", advParams.jump.trim())
            if (advParams.seek.isNotBlank()) b.addQueryParameter("seek", advParams.seek.trim())
        }
        // 首请求直接附带 inline_set=dm_l，避免每次冷请求先走默认模式再强制二次请求
        b.addQueryParameter("inline_set", "dm_l")
        val html = getHtml(context, b.build().toString())
        EhParsers.parseGalleryList(html, isEx)
    }

    suspend fun fetchFavorites(
        context: Context,
        favCat: String = "a", // "a" = All, "0".."9" = Slot
        query: String = "",
        nextCursor: String? = null,
        sortOrder: String? = null, // "fs_f" or "fs_p"
        searchName: Boolean = true,
        searchTags: Boolean = true,
        searchNote: Boolean = true
    ): Result<Pair<UnifiedFeedPage, List<UnifiedFavoriteSlot>>> = runCatching {
        if (!EhCookieStore.isLoggedIn(context)) throw EhAuthRequiredException()
        val isEx = EhCookieStore.isExMode(context)
        val b = "${baseUrl(context, isEx)}/favorites.php".toHttpUrl().newBuilder()
        if (favCat != "a" && favCat.toIntOrNull() in 0..9) {
            b.addQueryParameter("favcat", favCat)
        }
        if (query.isNotBlank()) {
            b.addQueryParameter("f_search", query.trim())
            if (searchName) b.addQueryParameter("sn", "on")
            if (searchTags) b.addQueryParameter("st", "on")
            if (searchNote) b.addQueryParameter("sf", "on")
        }
        if (!nextCursor.isNullOrBlank()) b.addQueryParameter("next", nextCursor)
        val requestedCompactInFirst = sortOrder.isNullOrBlank()
        if (!sortOrder.isNullOrBlank()) {
            b.addQueryParameter("inline_set", sortOrder)
        } else {
            b.addQueryParameter("inline_set", "dm_l")
        }

        var html = getHtml(context, b.build().toString())
        if (!requestedCompactInFirst && !EhParsers.isCompactMode(html)) {
            // 先切换会话显示模式为紧凑列表 (dm_l)，再按原排序参数重拉一次，确保既解析紧凑列表又不丢失排序
            val dmUrl = b.build().newBuilder().setQueryParameter("inline_set", "dm_l").build().toString()
            getHtml(context, dmUrl)
            html = getHtml(context, b.build().toString())
        }
        val page = EhParsers.parseGalleryList(html, isEx)
        val slots = EhParsers.parseFavoriteSlots(html)
        page to slots
    }

    /**
     * 批量移动或移出 E-Hentai 收藏（POST favorites.php: ddact=fav0..fav9 | delete, modifygids[]=...）。
     */
    suspend fun batchModifyFavorites(
        context: Context,
        gids: Collection<String>,
        targetSlot: Int?, // 0..9 移动到指定收藏夹；null 批量移出收藏
        currentFavCat: String = "a"
    ): Result<Unit> = runCatching {
        if (!EhCookieStore.isLoggedIn(context)) throw EhAuthRequiredException()
        if (gids.isEmpty()) return@runCatching
        val isEx = EhCookieStore.isExMode(context)
        val urlBuilder = "${baseUrl(context, isEx)}/favorites.php".toHttpUrl().newBuilder()
        if (currentFavCat != "a" && currentFavCat.toIntOrNull() in 0..9) {
            urlBuilder.addQueryParameter("favcat", currentFavCat)
        }
        val form = FormBody.Builder()
            .add("ddact", targetSlot?.coerceIn(0, 9)?.let { "fav$it" } ?: "delete")
            .add("apply", "Apply")
        gids.forEach { gid ->
            if (gid.isNotBlank()) form.add("modifygids[]", gid)
        }
        withContext(Dispatchers.IO) {
            val req = Request.Builder()
                .url(urlBuilder.build())
                .post(form.build())
                .build()
            EhNetwork.getClient(context).newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("批量收藏操作失败 (HTTP ${resp.code})")
                val body = resp.body.string()
                if (body.contains("cf-chl-") || body.contains("<title>Just a moment")) {
                    throw IOException("触发 Cloudflare 校验，请重新登录刷新凭证")
                }
            }
        }
        gids.forEach { com.trikoma.app.settings.UnifiedDetailCache.invalidate(com.trikoma.app.sources.core.SourceId.EHENTAI, it) }
    }

    /**
     * 修改 E-Hentai 云端 10 个收藏夹名称（安全回读 uconfig.php 全部表单项，仅覆写 favorite_0..favorite_9 后提交，不破坏其他设置）。
     */
    suspend fun renameFavoriteFolders(
        context: Context,
        renamedSlots: Map<Int, String>
    ): Result<Unit> = runCatching {
        if (!EhCookieStore.isLoggedIn(context)) throw EhAuthRequiredException()
        if (renamedSlots.isEmpty()) return@runCatching
        val isEx = EhCookieStore.isExMode(context)
        val uconfigUrl = "${baseUrl(context, isEx)}/uconfig.php"
        val html = getHtml(context, uconfigUrl)
        val doc = org.jsoup.Jsoup.parse(html)
        val formEl = doc.selectFirst("form[action*=uconfig]") ?: doc.selectFirst("form")
            ?: throw IOException("未能加载 E-Hentai 设置表单")

        val formBuilder = FormBody.Builder()
        val handledNames = HashSet<String>()

        formEl.select("input").forEach { inp ->
            val name = inp.attr("name")
            if (name.isBlank()) return@forEach
            val type = inp.attr("type").lowercase()
            if (type == "submit" || type == "button" || type == "reset") return@forEach
            if ((type == "checkbox" || type == "radio") && !inp.hasAttr("checked")) return@forEach

            val favIdx = if (name.startsWith("favorite_")) name.removePrefix("favorite_").toIntOrNull() else null
            val value = if (favIdx != null && renamedSlots.containsKey(favIdx)) {
                handledNames.add(name)
                renamedSlots[favIdx]!!.trim().ifBlank { "Favorites $favIdx" }.take(20)
            } else {
                inp.attr("value")
            }
            formBuilder.add(name, value)
        }
        formEl.select("select").forEach { sel ->
            val name = sel.attr("name")
            if (name.isBlank()) return@forEach
            val selectedOpt = sel.selectFirst("option[selected]") ?: sel.selectFirst("option")
            if (selectedOpt != null) {
                formBuilder.add(name, selectedOpt.attr("value"))
            }
        }
        formEl.select("textarea").forEach { ta ->
            val name = ta.attr("name")
            if (name.isNotBlank()) formBuilder.add(name, ta.text())
        }
        renamedSlots.forEach { (idx, label) ->
            val key = "favorite_$idx"
            if (idx in 0..9 && handledNames.add(key)) {
                formBuilder.add(key, label.trim().ifBlank { "Favorites $idx" }.take(20))
            }
        }
        formBuilder.add("apply", "Apply")

        withContext(Dispatchers.IO) {
            val req = Request.Builder()
                .url(uconfigUrl)
                .header("Referer", uconfigUrl)
                .post(formBuilder.build())
                .build()
            EhNetwork.getClient(context).newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("保存收藏夹名称失败 (HTTP ${resp.code})")
            }
        }
        com.trikoma.app.settings.UnifiedDetailCache.invalidate(com.trikoma.app.sources.core.SourceId.EHENTAI)
    }

    suspend fun fetchGalleryDetail(
        context: Context,
        gid: String,
        token: String,
        forceEx: Boolean? = null
    ): Result<UnifiedGalleryDetail> = runCatching {
        val isEx = forceEx ?: EhCookieStore.isExMode(context)
        val url = "${baseUrl(context, isEx)}/g/$gid/$token/"
        val html = getHtml(context, url)
        EhParsers.parseGalleryDetail(html, gid, token, isEx).also { detail ->
            cacheThumbnailsFromDetail(detail)
        }
    }

    suspend fun fetchGalleryComments(
        context: Context,
        gid: String,
        token: String,
        forceEx: Boolean? = null
    ): Result<List<UnifiedComment>> = runCatching {
        val isEx = forceEx ?: EhCookieStore.isExMode(context)
        val url = "${baseUrl(context, isEx)}/g/$gid/$token/?hc=1"
        val html = getHtml(context, url)
        EhParsers.parseComments(html)
    }

    suspend fun fetchThumbnailPage(
        context: Context,
        gid: String,
        token: String,
        thumbPageZeroBased: Int,
        isEx: Boolean
    ): Result<List<UnifiedThumbItem>> = runCatching {
        val p = thumbPageZeroBased.coerceAtLeast(0)
        val cacheKey = "$gid:$isEx:$p"
        thumbPageCache.get(cacheKey)?.let { cached ->
            if (cached.isNotEmpty()) return@runCatching cached
        }
        val mutex = thumbPageLocks[cacheKey]
        mutex.withLock {
            thumbPageCache.get(cacheKey)?.let { cached ->
                if (cached.isNotEmpty()) return@withLock cached
            }
            val url = "${baseUrl(context, isEx)}/g/$gid/$token/?p=$p"
            val html = getHtml(context, url)
            val parsed = EhParsers.parseThumbnails(html)
            if (parsed.isNotEmpty()) {
                thumbPageCache.put(cacheKey, parsed)
                cacheThumbLinks(gid, isEx, parsed)
                if (p == 0 && parsed.size >= 10) {
                    galleryThumbPerPage["$gid:$isEx"] = parsed.size
                }
            }
            parsed
        }
    }

    /**
     * 按页码精确按需获取页面链接 (pageHref, imgKey)，支持 20/40 缩略图分页自适应与同页并发合并。
     */
    suspend fun ensurePageLink(
        context: Context,
        gid: String,
        token: String,
        pageOneBased: Int,
        isEx: Boolean
    ): Pair<String, String>? {
        val linkKey = "$gid:$isEx:$pageOneBased"
        pageLinkCache.get(linkKey)?.let { return it }

        val perPageKey = "$gid:$isEx"
        var perPage = galleryThumbPerPage[perPageKey] ?: 20
        val tried = HashSet<Int>()

        suspend fun probe(thumbPage: Int): Pair<String, String>? {
            val safeP = thumbPage.coerceAtLeast(0)
            if (!tried.add(safeP)) return pageLinkCache.get(linkKey)
            val items = fetchThumbnailPage(context, gid, token, safeP, isEx).getOrNull().orEmpty()
            pageLinkCache.get(linkKey)?.let { return it }
            // 根据实际返回页码区间自动校正每页缩略图数量（兼容账号设置 20 / 40 / 其他分档）
            if (items.size >= 10 && safeP > 0) {
                val firstIdx = items.first().pageIndex
                if (firstIdx > 0 && firstIdx % safeP == 0) {
                    perPage = firstIdx / safeP
                    galleryThumbPerPage[perPageKey] = perPage
                }
            }
            return null
        }

        // 1. 直接按当前已知每页条数定位目标缩略图页
        probe((pageOneBased - 1) / perPage)?.let { return it }

        // 2. 若未能命中（账号改过每页 20/40 或首次未读到 p=0），校正后再探测目标页
        val correctedPage = (pageOneBased - 1) / perPage.coerceAtLeast(1)
        probe(correctedPage)?.let { return it }

        // 3. 兜底尝试 40 / 20 两种官方标准分档
        val altPerPage = if (perPage == 40) 20 else 40
        probe((pageOneBased - 1) / altPerPage)?.let { return it }

        return pageLinkCache.get(linkKey)
    }

    /**
     * 拉取画廊全部缩略图页（按需并发/顺序拉取），返回按 pageIndex 排序的完整页面列表。
     */
    suspend fun ensureAllThumbnails(
        context: Context,
        detail: UnifiedGalleryDetail
    ): List<UnifiedThumbItem> {
        val map = LinkedHashMap<Int, UnifiedThumbItem>()
        detail.thumbnails.forEach { map[it.pageIndex] = it }
        if (map.isEmpty() && detail.pageCount > 0) {
            fetchThumbnailPage(context, detail.key.galleryId, detail.key.token, 0, detail.ehIsEx)
                .getOrThrow().forEach { map[it.pageIndex] = it }
        }
        val firstPageSize = map.size.coerceAtLeast(1)
        if (map.size >= detail.pageCount || detail.pageCount <= 0) {
            return map.values.sortedBy { it.pageIndex }
        }
        val totalThumbPages = ((detail.pageCount - 1) / firstPageSize) + 1
        for (p in 1 until totalThumbPages) {
            val pageThumbs = fetchThumbnailPage(
                context = context,
                gid = detail.key.galleryId,
                token = detail.key.token,
                thumbPageZeroBased = p,
                isEx = detail.ehIsEx
            ).getOrThrow()
            if (pageThumbs.isEmpty()) throw java.io.IOException("缺少缩略图分页")
            pageThumbs.forEach { map[it.pageIndex] = it }
            if (map.size >= detail.pageCount) break
        }
        return map.values.sortedBy { it.pageIndex }
    }

    fun getLastResolvedNl(gid: String, pageOneBased: Int): String =
        resolvedPageCache.get("$gid:$pageOneBased")?.reloadNl.orEmpty()

    fun hasShowKey(gid: String): Boolean = !showKeyCache.get(gid).isNullOrBlank()

    /**
     * 2~3 步高速解图引擎：
     * 1. 若是 MPV 链接走 imagedispatch；
     * 2. 若无 reloadNl 且已有 showKey，直接走 POST /api.php showpage JSON（省 80% 流量与 HTML 解析开销）；
     * 3. 首次或 Key mismatch 或带 ?nl= 切节点时，走 /s/{imgKey}/{gid}-{page} HTML 并更新 showKey。
     */
    suspend fun resolvePageImage(
        context: Context,
        gid: String,
        token: String,
        pageOneBased: Int,
        pageHref: String,
        imgKey: String,
        isEx: Boolean,
        reloadNl: String = ""
    ): EhResolvedImage {
        val cacheId = "$gid:$pageOneBased"
        if (reloadNl.isBlank()) {
            resolvedPageCache.get(cacheId)?.let { cached ->
                if (cached.imageUrl.isNotBlank()) return cached
            }
        }

        // 若阅读器直接预占位总页数（跳页/续看/超 20 页），此处按需单飞拉取对应缩略图分页补全 pageHref & imgKey
        var effectiveHref = pageHref
        var effectiveImgKey = imgKey
        if (effectiveHref.isBlank() && effectiveImgKey.isBlank()) {
            val cachedLink = getCachedPageLink(gid, isEx, pageOneBased)
                ?: ensurePageLink(context, gid, token, pageOneBased, isEx)
            if (cachedLink != null) {
                effectiveHref = cachedLink.first
                effectiveImgKey = cachedLink.second
            }
        }
        if (effectiveHref.isBlank() && effectiveImgKey.isBlank()) {
            throw IOException("无法获取第 $pageOneBased 页链接")
        }

        // MPV path
        if (effectiveHref.contains("/mpv/")) {
            val mpv = mpvCache.get(gid) ?: run {
                val mpvHtml = getHtml(context, "${baseUrl(context, isEx)}/mpv/$gid/$token/")
                EhParsers.parseMpvData(mpvHtml)?.also { mpvCache.put(gid, it) }
            }
            if (mpv != null) {
                val pageKey = mpv.second.getOrNull(pageOneBased - 1) ?: effectiveImgKey
                val payload = buildJsonObject {
                    put("method", "imagedispatch")
                    put("gid", gid.toLongOrNull() ?: 0L)
                    put("page", pageOneBased)
                    put("imgkey", pageKey)
                    put("mpvkey", mpv.first)
                    if (reloadNl.isNotBlank()) put("nl", reloadNl)
                }.toString()
                val res = EhParsers.parseMpvDispatchJson(postApiJson(context, isEx, payload))
                resolvedPageCache.put(cacheId, res)
                return res
            }
        }

        val resolvedImgKey = effectiveImgKey.ifBlank {
            IMG_KEY_REGEX.find(effectiveHref)?.groupValues?.get(1).orEmpty()
        }

        // Fast JSON showpage path when showKey is available and not forcing nl reload
        val cachedShowKey = showKeyCache.get(gid)
        if (reloadNl.isBlank() && !cachedShowKey.isNullOrBlank() && resolvedImgKey.isNotBlank()) {
            try {
                val payload = buildJsonObject {
                    put("method", "showpage")
                    put("gid", gid.toLongOrNull() ?: 0L)
                    put("page", pageOneBased)
                    put("imgkey", resolvedImgKey)
                    put("showkey", cachedShowKey)
                }.toString()
                val res = EhParsers.parseShowPageJson(postApiJson(context, isEx, payload))
                if (res.imageUrl.isNotBlank()) {
                    resolvedPageCache.put(cacheId, res)
                    return res
                }
            } catch (_: EhKeyMismatchException) {
                showKeyCache.remove(gid)
            }
        }

        // HTML path (acquires per-gallery striped mutex when showKey is missing so concurrent pages don't stampede)
        val mutex = showKeyLocks[gid]
        val htmlUrl = buildString {
            val base = effectiveHref.ifBlank { "${baseUrl(context, isEx)}/s/$resolvedImgKey/$gid-$pageOneBased" }
            append(if (base.startsWith("http")) base else "${baseUrl(context, isEx)}$base")
            if (reloadNl.isNotBlank()) {
                append(if (contains("?")) "&nl=" else "?nl=")
                append(reloadNl)
            }
        }
        val res = if (showKeyCache.get(gid).isNullOrBlank() && reloadNl.isBlank()) {
            // 锁内双重检查：首个请求拉完 HTML 并写入 showKey 后，后续排队页直接拿到 showKey 退出锁并走快速 showpage JSON 路径，彻底杜绝串行排队雪崩
            var fastShowKey: String? = null
            var lockedResult: EhResolvedImage? = null
            mutex.withLock {
                resolvedPageCache.get(cacheId)?.takeIf { it.imageUrl.isNotBlank() }?.let {
                    lockedResult = it
                    return@withLock
                }
                val nowKey = showKeyCache.get(gid)
                if (!nowKey.isNullOrBlank() && resolvedImgKey.isNotBlank()) {
                    fastShowKey = nowKey
                    return@withLock
                }
                val html = getHtml(context, htmlUrl)
                lockedResult = EhParsers.parseImagePageHtml(html).also {
                    if (it.showKey.isNotBlank()) showKeyCache.put(gid, it.showKey)
                }
            }
            val locked = lockedResult
            val showKey = fastShowKey
            if (locked != null) {
                locked
            } else if (!showKey.isNullOrBlank() && resolvedImgKey.isNotBlank()) {
                try {
                    val payload = buildJsonObject {
                        put("method", "showpage")
                        put("gid", gid.toLongOrNull() ?: 0L)
                        put("page", pageOneBased)
                        put("imgkey", resolvedImgKey)
                        put("showkey", showKey)
                    }.toString()
                    val fastRes = EhParsers.parseShowPageJson(postApiJson(context, isEx, payload))
                    if (fastRes.imageUrl.isNotBlank()) {
                        fastRes
                    } else {
                        val html = getHtml(context, htmlUrl)
                        EhParsers.parseImagePageHtml(html).also {
                            if (it.showKey.isNotBlank()) showKeyCache.put(gid, it.showKey)
                        }
                    }
                } catch (_: EhKeyMismatchException) {
                    showKeyCache.remove(gid)
                    val html = getHtml(context, htmlUrl)
                    EhParsers.parseImagePageHtml(html).also {
                        if (it.showKey.isNotBlank()) showKeyCache.put(gid, it.showKey)
                    }
                }
            } else {
                val html = getHtml(context, htmlUrl)
                EhParsers.parseImagePageHtml(html).also {
                    if (it.showKey.isNotBlank()) showKeyCache.put(gid, it.showKey)
                }
            }
        } else {
            val html = getHtml(context, htmlUrl)
            EhParsers.parseImagePageHtml(html).also {
                if (it.showKey.isNotBlank()) showKeyCache.put(gid, it.showKey)
            }
        }
        resolvedPageCache.put(cacheId, res)
        return res
    }

    fun invalidateResolvedPage(gid: String, pageOneBased: Int) {
        resolvedPageCache.remove("$gid:$pageOneBased")
    }

    suspend fun fetchFavoritePopup(
        context: Context,
        gid: String,
        token: String,
        isEx: Boolean
    ): Result<EhFavPopupInfo> = runCatching {
        if (!EhCookieStore.isLoggedIn(context)) throw EhAuthRequiredException()
        val url = "${baseUrl(context, isEx)}/gallerypopups.php?gid=$gid&t=$token&act=addfav"
        val html = getHtml(context, url)
        EhParsers.parseAddFavPopup(html)
    }

    /**
     * 云端 10 槽位收藏变更（带单飞锁 + 写后读回校验）。
     * favSlot: 0..9 表示加入/移动到该槽位；null 表示取消收藏 (favdel)。
     */
    suspend fun mutateFavorite(
        context: Context,
        gid: String,
        token: String,
        favSlot: Int?,
        note: String = "",
        isEx: Boolean
    ): Result<Int?> = runCatching {
        if (!EhCookieStore.isLoggedIn(context)) throw EhAuthRequiredException()
        val lock = favMutationLocks[gid]
        lock.withLock {
            val url = "${baseUrl(context, isEx)}/gallerypopups.php?gid=$gid&t=$token&act=addfav"
            val form = FormBody.Builder()
                .add("favcat", favSlot?.coerceIn(0, 9)?.toString() ?: "favdel")
                .add("favnote", note)
                .add("apply", if (favSlot == null) "Apply Changes" else "Add to Favorites")
                .add("update", "1")
                .build()
            withContext(Dispatchers.IO) {
                val req = Request.Builder().url(url).post(form).build()
                EhNetwork.getNoRedirectClient(context).newCall(req).execute().use { resp ->
                    val loc = resp.header("Location").orEmpty()
                    if (loc.contains("forums.e-hentai.org") || loc.contains("bounce_login")) {
                        throw EhAuthRequiredException("登录态已失效，请重新登录")
                    }
                    if (resp.code !in 200..399) {
                        throw IOException("收藏操作失败 (HTTP ${resp.code})")
                    }
                    val body = resp.body.string()
                    if (body.contains("cf-chl-") || body.contains("<title>Just a moment")) {
                        throw IOException("触发 Cloudflare 校验，请通过 WebView 重新登录刷新凭证")
                    }
                }
            }

            // Read-back confirmation（严格校验写后读回结果，不匹配直接报错，拒绝假成功）
            val backoff = longArrayOf(0L, 450L)
            for (waitMs in backoff) {
                if (waitMs > 0) delay(waitMs)
                val check = fetchGalleryDetail(context, gid, token, isEx).getOrNull()
                if (check != null) {
                    val matched = if (favSlot == null) !check.isFavorited else (check.isFavorited && check.favoriteSlot == favSlot)
                    if (matched) {
                        com.trikoma.app.settings.UnifiedDetailCache.invalidate(com.trikoma.app.sources.core.SourceId.EHENTAI, gid)
                        return@withLock check.favoriteSlot
                    }
                }
            }
            throw IOException("收藏状态校验未生效，请检查登录状态后重试")
        }
    }

    suspend fun rateGallery(
        context: Context,
        gid: String,
        token: String,
        apiUid: Long,
        apiKey: String,
        stars: Float, // 0.5 .. 5.0
        isEx: Boolean
    ): Result<Float> = runCatching {
        if (!EhCookieStore.isLoggedIn(context)) throw EhAuthRequiredException()
        val halfStep = (stars * 2f).toInt().coerceIn(1, 10)
        val payload = buildJsonObject {
            put("method", "rategallery")
            put("apikey", apiKey)
            put("apiuid", apiUid)
            put("gid", gid.toLongOrNull() ?: 0L)
            put("token", token)
            put("rating", halfStep)
        }.toString()
        val raw = postApiJson(context, isEx, payload)
        val obj = json.parseToJsonElement(raw).jsonObject
        obj["rating_avg"]?.let { it.toString().toFloatOrNull() } ?: stars
    }

    private fun validateCommentMutationResponse(resp: okhttp3.Response, gid: String, actionLabel: String) {
        val loc = resp.header("Location").orEmpty()
        if (loc.contains("forums.e-hentai.org", ignoreCase = true) || loc.contains("bounce_login", ignoreCase = true)) {
            throw EhAuthRequiredException("登录态已失效，请重新登录")
        }
        if (resp.code in 300..399) {
            // 合法评论提交后可能重定向回画廊本身；重定向到其他未知地址视为失败
            if (!loc.contains("/g/$gid/", ignoreCase = true)) {
                throw IOException("$actionLabel 失败：服务器重定向至异常地址")
            }
            return
        }
        if (resp.code !in 200..299) {
            throw IOException("$actionLabel 失败 (HTTP ${resp.code})")
        }
        val body = resp.body.string()
        if (body.contains("cf-chl-") || body.contains("<title>Just a moment")) {
            throw IOException("触发 Cloudflare 校验，请通过 WebView 重新登录刷新凭证")
        }
        val chdError = org.jsoup.Jsoup.parse(body).selectFirst("#chd p.br")?.text()?.trim().orEmpty()
        if (chdError.isNotBlank()) {
            throw IOException(chdError)
        }
    }

    suspend fun postComment(
        context: Context,
        gid: String,
        token: String,
        content: String,
        isEx: Boolean
    ): Result<Unit> = runCatching {
        if (!EhCookieStore.isLoggedIn(context)) throw EhAuthRequiredException()
        val trimmed = content.trim()
        if (trimmed.toByteArray(Charsets.UTF_8).size < 10) {
            throw IOException("E-Hentai 评论长度至少需要 10 字节")
        }
        val url = "${baseUrl(context, isEx)}/g/$gid/$token/"
        val form = FormBody.Builder()
            .add("commenttext_new", trimmed)
            .build()
        withContext(Dispatchers.IO) {
            val req = Request.Builder().url(url).post(form).build()
            EhNetwork.getNoRedirectClient(context).newCall(req).execute().use { resp ->
                validateCommentMutationResponse(resp, gid, "发表评论")
            }
        }
    }

    suspend fun voteComment(
        context: Context,
        gid: String,
        token: String,
        apiUid: Long,
        apiKey: String,
        commentId: String,
        vote: Int, // +1 or -1
        isEx: Boolean
    ): Result<Int> = runCatching {
        val payload = buildJsonObject {
            put("method", "votecomment")
            put("apikey", apiKey)
            put("apiuid", apiUid)
            put("gid", gid.toLongOrNull() ?: 0L)
            put("token", token)
            put("comment_id", commentId.toLongOrNull() ?: 0L)
            put("comment_vote", if (vote >= 0) 1 else -1)
        }.toString()
        val raw = postApiJson(context, isEx, payload)
        val obj = json.parseToJsonElement(raw).jsonObject
        obj["comment_score"]?.toString()?.toIntOrNull() ?: 0
    }

    /**
     * 解锁 / 检测 ExHentai 权限（请求 exhentai.org/uconfig.php 拉取非 mystery 的 igneous）。
     * autoSwitchToEx = true 时成功后自动切到里站；false 时仅静默拉取并缓存 igneous。
     */
    suspend fun unlockExHentai(context: Context, autoSwitchToEx: Boolean = true): Result<Boolean> = runCatching {
        if (!EhCookieStore.isLoggedIn(context)) throw EhAuthRequiredException()
        withContext(Dispatchers.IO) {
            val req = Request.Builder().url("https://exhentai.org/uconfig.php").get().build()
            EhNetwork.getClient(context).newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("ExHentai 访问失败 (HTTP ${resp.code})")
                val body = resp.body.string()
                if (body.length < 300) {
                    EhCookieStore.clearIgneous(context)
                    return@use false
                }
                val hasIgneous = EhCookieStore.session.value.hasValidExAccess
                if (hasIgneous || body.contains("uconfig")) {
                    if (autoSwitchToEx) {
                        EhCookieStore.setUseExHentai(context, true)
                    }
                    true
                } else {
                    false
                }
            }
        }
    }

    suspend fun fetchUserProfile(context: Context): Result<Pair<String, String>> = runCatching {
        val uid = EhCookieStore.session.value.memberId
        if (uid.isBlank()) throw EhAuthRequiredException()
        val html = getHtml(context, "https://forums.e-hentai.org/index.php?showuser=$uid")
        val profile = EhParsers.parseForumUserProfile(html)
        if (profile.first.isNotBlank()) {
            EhCookieStore.setUserProfile(context, profile.first, profile.second)
        }
        profile
    }

    suspend fun fetchHomeQuota(context: Context): Result<EhQuotaInfo> = runCatching {
        if (!EhCookieStore.isLoggedIn(context)) throw EhAuthRequiredException()
        val html = getHtml(context, "https://e-hentai.org/home.php")
        EhParsers.parseHomeQuota(html) ?: throw IOException("未能解析配额信息")
    }

    suspend fun fetchTorrents(
        context: Context,
        gid: String,
        token: String,
        isEx: Boolean
    ): Result<List<EhTorrentItem>> = runCatching {
        val url = "${baseUrl(context, isEx)}/gallerytorrents.php?gid=$gid&t=$token"
        val html = getHtml(context, url)
        EhParsers.parseTorrents(html)
    }

    /**
     * 以图搜图（POST upld.e-hentai.org / exhentai.org image_lookup.php）。
     */
    suspend fun searchByImage(
        context: Context,
        imageBytes: ByteArray,
        fileName: String = "search.jpg",
        mimeType: String = "image/jpeg"
    ): Result<UnifiedFeedPage> = runCatching {
        val isEx = EhCookieStore.isExMode(context)
        val lookupHost = if (isEx) "https://exhentai.org/upld/image_lookup.php" else "https://upld.e-hentai.org/image_lookup.php"
        val resolvedMime = mimeType.ifBlank { "image/jpeg" }
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("sfile", fileName.ifBlank { "search.jpg" }, imageBytes.toRequestBody(resolvedMime.toMediaType()))
            .addFormDataPart("fs_similar", "on")
            .addFormDataPart("fs_covers", "on")
            .addFormDataPart("f_sfile", "File Search")
            .build()
        val redirectUrl = withContext(Dispatchers.IO) {
            val req = Request.Builder().url(lookupHost).post(body).build()
            EhNetwork.getNoRedirectClient(context).newCall(req).execute().use { resp ->
                resp.header("Location")?.takeIf { it.isNotBlank() }
                    ?: throw IOException("以图搜图未返回跳转结果 (HTTP ${resp.code})")
            }
        }
        val target = if (redirectUrl.startsWith("http")) redirectUrl else "${baseUrl(context, isEx)}$redirectUrl"
        val b = target.toHttpUrl().newBuilder()
        b.setQueryParameter("inline_set", "dm_l")
        val html = getHtml(context, b.build().toString())
        EhParsers.parseGalleryList(html, isEx)
    }

    /**
     * 标签投票 / 新增标签（POST /api.php taggallery）。
     */
    suspend fun voteTag(
        context: Context,
        gid: String,
        token: String,
        apiUid: Long,
        apiKey: String,
        tags: String,
        vote: Int, // +1 or -1
        isEx: Boolean
    ): Result<Unit> = runCatching {
        if (!EhCookieStore.isLoggedIn(context)) throw EhAuthRequiredException()
        val payload = buildJsonObject {
            put("method", "taggallery")
            put("apikey", apiKey)
            put("apiuid", apiUid)
            put("gid", gid.toLongOrNull() ?: 0L)
            put("token", token)
            put("tags", tags.trim())
            put("vote", if (vote >= 0) 1 else -1)
        }.toString()
        val raw = postApiJson(context, isEx, payload)
        val obj = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()
        val err = obj?.get("error")?.toString()?.trim('"').orEmpty()
        if (err.isNotBlank() && err != "null") throw IOException(err)
    }

    /**
     * 编辑自己的评论（POST commenttext_edit + edit_comment）。
     */
    suspend fun editComment(
        context: Context,
        gid: String,
        token: String,
        commentId: String,
        content: String,
        isEx: Boolean
    ): Result<Unit> = runCatching {
        if (!EhCookieStore.isLoggedIn(context)) throw EhAuthRequiredException()
        val trimmed = content.trim()
        if (trimmed.toByteArray(Charsets.UTF_8).size < 10) {
            throw IOException("评论至少 10 字节")
        }
        val url = "${baseUrl(context, isEx)}/g/$gid/$token/"
        val form = FormBody.Builder()
            .add("edit_comment", commentId)
            .add("commenttext_edit", trimmed)
            .build()
        withContext(Dispatchers.IO) {
            val req = Request.Builder().url(url).post(form).build()
            EhNetwork.getNoRedirectClient(context).newCall(req).execute().use { resp ->
                validateCommentMutationResponse(resp, gid, "编辑评论")
            }
        }
    }

    suspend fun fetchArchiverInfo(
        context: Context,
        gid: String,
        token: String,
        archiverOr: String,
        isEx: Boolean
    ): Result<EhArchiverInfo> = runCatching {
        if (!EhCookieStore.isLoggedIn(context)) throw EhAuthRequiredException()
        val url = "${baseUrl(context, isEx)}/archiver.php?gid=$gid&token=$token&or=$archiverOr"
        val html = getHtml(context, url)
        EhParsers.parseArchiverInfo(html)
    }

    suspend fun requestArchiverHath(
        context: Context,
        gid: String,
        token: String,
        archiverOr: String,
        resKey: String,
        isEx: Boolean
    ): Result<String> = runCatching {
        if (!EhCookieStore.isLoggedIn(context)) throw EhAuthRequiredException()
        val url = "${baseUrl(context, isEx)}/archiver.php?gid=$gid&token=$token&or=$archiverOr"
        val form = FormBody.Builder().add("hathdl_xres", resKey).build()
        withContext(Dispatchers.IO) {
            val req = Request.Builder().url(url).post(form).build()
            EhNetwork.getClient(context).newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                "已推送 H@H 下载 ($resKey)"
            }
        }
    }
}
