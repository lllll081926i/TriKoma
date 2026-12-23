package com.trikoma.app.sources.eh

import androidx.compose.runtime.Immutable
import com.trikoma.app.sources.core.GalleryKey
import com.trikoma.app.sources.core.SourceId
import com.trikoma.app.sources.core.UnifiedChapter
import com.trikoma.app.sources.core.UnifiedComment
import com.trikoma.app.sources.core.UnifiedFavoriteSlot
import com.trikoma.app.sources.core.UnifiedFeedPage
import com.trikoma.app.sources.core.UnifiedGalleryDetail
import com.trikoma.app.sources.core.UnifiedGallerySummary
import com.trikoma.app.sources.core.UnifiedLinkedGallery
import com.trikoma.app.sources.core.UnifiedTag
import com.trikoma.app.sources.core.UnifiedTagGroup
import com.trikoma.app.sources.core.UnifiedThumbItem
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.jsoup.Jsoup
import org.jsoup.parser.Parser
import kotlin.math.abs

@Immutable
data class EhResolvedImage(
    val imageUrl: String,
    val originImageUrl: String = "",
    val showKey: String = "",
    val reloadNl: String = "",
    val fileName: String = "",
    val width: Int = 0,
    val height: Int = 0
)

@Immutable
data class EhFavPopupInfo(
    val selectedSlot: Int?, // null = unfavorited, 0..9 = slot
    val note: String,
    val slotNames: List<String>
)

@Immutable
data class EhQuotaInfo(
    val currentUsed: Int,
    val totalLimit: Int,
    val resetCostGp: Int
)

@Immutable
data class EhArchiverOption(
    val resKey: String,
    val label: String,
    val size: String,
    val cost: String
)

@Immutable
data class EhArchiverInfo(
    val gpBalance: String,
    val creditsBalance: String,
    val originalCost: String,
    val originalSize: String,
    val resampleCost: String,
    val resampleSize: String,
    val hathOptions: List<EhArchiverOption>
)

@Immutable
data class EhTorrentItem(
    val name: String,
    val size: String,
    val seeds: String,
    val peers: String,
    val downloads: String,
    val uploader: String,
    val downloadUrl: String,
    val infoHash: String
)

@Immutable
data class EhAdvSearchParams(
    val minRating: Int = 0, // 0=off, 2..5
    val minPages: String = "",
    val maxPages: String = "",
    val includeExpunged: Boolean = false,
    val hasTorrent: Boolean = false,
    val jump: String = "",
    val seek: String = ""
) {
    val isActive: Boolean
        get() = minRating in 2..5 || minPages.isNotBlank() || maxPages.isNotBlank() ||
            includeExpunged || hasTorrent || jump.isNotBlank() || seek.isNotBlank()
}

/**
 * E-Hentai / ExHentai 全量 HTML & JSON 解析器（基于 Jsoup + Regex）。
 */
object EhParsers {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val GALLERY_URL_REGEX = Regex("""/g/(\d+)/([0-9a-f]+)/?""")
    private val IMG_PAGE_URL_REGEX = Regex("""/s/([0-9a-f]+)/(\d+)-(\d+)""")
    private val RATING_POS_REGEX = Regex("""background-position:\s*(-?\d+)px\s+(-?\d+)px""")
    private val SPRITE_STYLE_REGEX = Regex("""width:(\d+)px;\s*height:(\d+)px;\s*background:transparent\s+url\(([^)]+)\)\s*(-?\d+)px""")
    private val BG_URL_REGEX = Regex("""url\(([^)]+)\)""")
    private val SHOWKEY_REGEX = Regex("""showkey\s*=\s*["']([^"']+)["']""")
    private val NL_REGEX = Regex("""nl\(['"]([^'"]+)['"]\)""")
    private val APIUID_REGEX = Regex("""var\s+apiuid\s*=\s*(\d+)""")
    private val APIKEY_REGEX = Regex("""var\s+apikey\s*=\s*["']([0-9a-f]+)["']""")
    private val ARCHIVER_OR_REGEX = Regex("""archiver\.php\?gid=\d+&amp;token=[0-9a-f]+&amp;or=([^'"&]+)""")
    private val ARCHIVER_OR_RAW_REGEX = Regex("""archiver\.php\?gid=\d+&token=[0-9a-f]+&or=([^'"&]+)""")
    private val REG_509 = Regex("""\.org/.+/509s?\.gif""", RegexOption.IGNORE_CASE)
    private val FULLIMG_REGEX = Regex("""<a\s+href="([^"]*fullimg[^"]*)"""")
    private val DIM_REGEX = Regex("""(\S+)\s+::\s+(\d+)\s+x\s+(\d+)""")
    private val FAV_SLOT_POS_REGEX = Regex("""background-position:\s*0px\s+-(\d+)px""")

    val FAV_SLOT_COLORS: LongArray = longArrayOf(
        0xFF555555, 0xFFE53935, 0xFFFF9800, 0xFFFDD835, 0xFF43A047,
        0xFF9CCC65, 0xFF29B6F6, 0xFF1E88E5, 0xFF8E24AA, 0xFFEC407A
    )

    val CATEGORY_COLORS: Map<String, Long> = mapOf(
        "Doujinshi" to 0xFFF44336,
        "Manga" to 0xFFFF9800,
        "Artist CG" to 0xFFFBC02D,
        "Game CG" to 0xFF4CAF50,
        "Western" to 0xFF8BC34A,
        "Non-H" to 0xFF2196F3,
        "Image Set" to 0xFF3F51B5,
        "Cosplay" to 0xFF9C27B0,
        "Asian Porn" to 0xFF9575CD,
        "Misc" to 0xFF9E9E9E
    )

    // f_cats exclusion bitmask
    val CATEGORY_BITMASKS: List<Pair<String, Int>> = listOf(
        "Misc" to 1,
        "Doujinshi" to 2,
        "Manga" to 4,
        "Artist CG" to 8,
        "Game CG" to 16,
        "Image Set" to 32,
        "Cosplay" to 64,
        "Asian Porn" to 128,
        "Non-H" to 256,
        "Western" to 512
    )

    fun is509Url(url: String): Boolean = REG_509.containsMatchIn(url)

    fun checkHtmlErrors(html: String) {
        if (html.length < 600) {
            val lower = html.lowercase()
            if (lower.contains("ip address has been temporarily banned")) {
                throw EhIpBannedException(html.trim().take(240))
            }
            if (html.isBlank()) {
                throw EhAuthRequiredException("站点返回空白响应（ExHentai 需要有效的 igneous 权限）")
            }
        }
    }

    fun isCompactMode(html: String): Boolean {
        val doc = Jsoup.parse(html)
        val selected = doc.selectFirst("#dms option[selected]")?.attr("value")
        if (selected != null) return selected == "l"
        // Fallback: compact mode table has td.gl1c
        return doc.selectFirst("table.itg.gltc") != null || doc.selectFirst("td.gl1c") != null
    }

    private fun parseRatingFromStyle(style: String): Float {
        val m = RATING_POS_REGEX.find(style) ?: return 0f
        val x = m.groupValues[1].toIntOrNull() ?: 0
        val y = m.groupValues[2].toIntOrNull() ?: 0
        val fullStars = 5f - (abs(x) / 16f)
        val half = if (abs(y) >= 20) 0.5f else 0f
        return (fullStars - half).coerceIn(0f, 5f)
    }

    fun parseGalleryList(html: String, isEx: Boolean): UnifiedFeedPage {
        checkHtmlErrors(html)
        val doc = Jsoup.parse(html)
        val rows = doc.select("table.itg.gltc > tbody > tr")
        val items = ArrayList<UnifiedGallerySummary>(rows.size)

        for (tr in rows) {
            val nameLink = tr.selectFirst("td.gl3c.glname > a") ?: continue
            val href = nameLink.attr("href")
            val match = GALLERY_URL_REGEX.find(href) ?: continue
            val gid = match.groupValues[1]
            val token = match.groupValues[2]

            val title = nameLink.selectFirst("div.glink")?.text()?.trim().orEmpty()
            val catText = tr.selectFirst("td.gl1c.glcat > div")?.text()?.trim().orEmpty()
            val thumbImg = tr.selectFirst("td.gl2c div.glthumb img")
            val coverUrl = thumbImg?.attr("data-src")?.takeIf { it.isNotBlank() }
                ?: thumbImg?.attr("src").orEmpty()

            val ratingStyle = tr.selectFirst("td.gl2c div.ir")?.attr("style").orEmpty()
            val rating = parseRatingFromStyle(ratingStyle)

            val postedEl = tr.selectFirst("td.gl2c div[id^=posted_]")
            val postedTime = postedEl?.text()?.trim().orEmpty()
            val favTitleAttr = postedEl?.attr("title").orEmpty()
            val favBorderStyle = postedEl?.attr("style").orEmpty()
            val favSlot = if (favTitleAttr.isNotBlank() || favBorderStyle.contains("border-color")) {
                parseFavSlotFromBorderStyle(favBorderStyle)
            } else null

            val gl4Divs = tr.select("td.gl4c.glhide > div")
            val uploader = gl4Divs.getOrNull(0)?.text()?.trim().orEmpty()
            val pagesRaw = gl4Divs.getOrNull(1)?.text()?.trim().orEmpty()
            val pageCount = Regex("""(\d+)""").find(pagesRaw)?.groupValues?.get(1)?.toIntOrNull() ?: 0

            val tagEls = tr.select("td.gl3c.glname div.gt, td.gl3c.glname div.gtl")
            val tagsPreview = tagEls.mapNotNull { it.text().trim().takeIf(String::isNotEmpty) }.take(6)
            val langTag = tagEls.firstOrNull { it.attr("title").startsWith("language:") }
                ?.text()?.trim().orEmpty()
            val favNote = tr.selectFirst("div.glfnote")?.text()?.trim()
                ?.removePrefix("Note:")?.trim().orEmpty()

            val subtitle = buildString {
                if (catText.isNotBlank()) append(catText)
                if (pageCount > 0) {
                    if (isNotEmpty()) append(" · ")
                    append("${pageCount}P")
                }
                if (rating > 0f) {
                    if (isNotEmpty()) append(" · ★")
                    append(String.format(java.util.Locale.getDefault(), "%.1f", rating))
                }
            }

            items.add(
                UnifiedGallerySummary(
                    key = GalleryKey(SourceId.EHENTAI, gid, token),
                    title = title.ifBlank { "EH#$gid" },
                    subtitle = subtitle,
                    coverUrl = coverUrl,
                    category = catText,
                    categoryColorHex = CATEGORY_COLORS[catText] ?: 0xFF607D8B,
                    pageCount = pageCount,
                    rating = rating,
                    language = langTag,
                    uploader = uploader,
                    postedTime = postedTime,
                    favoriteSlot = favSlot,
                    favoriteNote = favNote,
                    tagsPreview = tagsPreview
                )
            )
        }

        // Cursor pagination (#unext / #uprev)
        val nextHref = doc.selectFirst("#unext")?.attr("href").orEmpty()
        val prevHref = doc.selectFirst("#uprev")?.attr("href").orEmpty()
        val nextCursor = Regex("""[?&]next=([^&]+)""").find(nextHref)?.groupValues?.get(1)
        val prevCursor = Regex("""[?&]prev=([^&]+)""").find(prevHref)?.groupValues?.get(1)
        val totalHint = doc.selectFirst("div.searchtext p")?.text()?.trim().orEmpty()

        return UnifiedFeedPage(
            items = items,
            hasNextPage = !nextCursor.isNullOrBlank(),
            nextCursor = nextCursor,
            prevCursor = prevCursor,
            totalHint = totalHint
        )
    }

    fun parseToplist(html: String, currentPageZeroBased: Int): UnifiedFeedPage {
        checkHtmlErrors(html)
        val doc = Jsoup.parse(html)
        val rows = doc.select("table.itg.gltc > tbody > tr")
        val items = ArrayList<UnifiedGallerySummary>(rows.size)
        for (tr in rows) {
            val link = tr.selectFirst("td.gl3c.glname > a") ?: continue
            val m = GALLERY_URL_REGEX.find(link.attr("href")) ?: continue
            val gid = m.groupValues[1]
            val token = m.groupValues[2]
            val title = link.selectFirst("div.glink")?.text()?.trim().orEmpty()
            val cat = tr.selectFirst("td.gl1c.glcat > div")?.text()?.trim().orEmpty()
            val thumb = tr.selectFirst("td.gl2c div.glthumb img")
            val cover = thumb?.attr("data-src")?.takeIf { it.isNotBlank() } ?: thumb?.attr("src").orEmpty()
            val rating = parseRatingFromStyle(tr.selectFirst("td.gl2c div.ir")?.attr("style").orEmpty())
            val pages = Regex("""(\d+)""").find(tr.select("td.gl4c.glhide > div").getOrNull(1)?.text().orEmpty())
                ?.groupValues?.get(1)?.toIntOrNull() ?: 0
            items.add(
                UnifiedGallerySummary(
                    key = GalleryKey(SourceId.EHENTAI, gid, token),
                    title = title.ifBlank { "EH#$gid" },
                    subtitle = "$cat · ${pages}P · ★${String.format(java.util.Locale.getDefault(), "%.1f", rating)}",
                    coverUrl = cover,
                    category = cat,
                    categoryColorHex = CATEGORY_COLORS[cat] ?: 0xFF607D8B,
                    pageCount = pages,
                    rating = rating
                )
            )
        }
        val hasNext = doc.select("table.ptt td").any { it.text().trim() == ">" && it.selectFirst("a") != null }
        return UnifiedFeedPage(
            items = items,
            hasNextPage = hasNext,
            nextPageNumber = currentPageZeroBased + 1
        )
    }

    private fun parseFavSlotFromBorderStyle(style: String): Int {
        val lower = style.lowercase()
        return when {
            lower.contains("#000") -> 0
            lower.contains("#f00") -> 1
            lower.contains("#fa0") -> 2
            lower.contains("#dd0") -> 3
            lower.contains("#080") -> 4
            lower.contains("#9f4") -> 5
            lower.contains("#4bf") -> 6
            lower.contains("#00f") -> 7
            lower.contains("#508") -> 8
            lower.contains("#e8e") -> 9
            else -> 0
        }
    }

    fun parseFavoriteSlots(html: String): List<UnifiedFavoriteSlot> {
        val doc = Jsoup.parse(html)
        val fpDivs = doc.select("div.ido > div.nosel > div.fp")
        val parsedTen = ArrayList<UnifiedFavoriteSlot>(10)
        var fallbackIdx = 0
        val favCatRegex = Regex("""favcat=(\d)""")
        for (div in fpDivs) {
            val divs = div.select("> div")
            if (divs.size >= 3) {
                val onclick = div.attr("onclick")
                val idx = favCatRegex.find(onclick)?.groupValues?.getOrNull(1)?.toIntOrNull()
                    ?: fallbackIdx
                if (idx in 0..9) {
                    val count = divs[0].text().trim().toIntOrNull() ?: 0
                    val name = divs[2].text().trim().ifBlank { "Favorites $idx" }
                    parsedTen.add(
                        UnifiedFavoriteSlot(
                            id = idx.toString(),
                            name = name,
                            count = count,
                            colorHex = FAV_SLOT_COLORS.getOrElse(idx) { 0xFF607D8B }
                        )
                    )
                }
                fallbackIdx++
                if (parsedTen.size >= 10) break
            }
        }
        val totalCount = if (parsedTen.isNotEmpty()) parsedTen.sumOf { it.count.coerceAtLeast(0) } else -1
        return buildList(parsedTen.size + 1) {
            add(UnifiedFavoriteSlot(id = "a", name = "全部", count = totalCount, colorHex = 0xFF607D8B))
            addAll(parsedTen.sortedBy { it.id.toIntOrNull() ?: 99 })
        }
    }

    fun parseGalleryDetail(html: String, gid: String, token: String, isEx: Boolean): UnifiedGalleryDetail {
        checkHtmlErrors(html)
        val doc = Jsoup.parse(html)

        val titleEn = doc.selectFirst("#gn")?.text()?.trim().orEmpty()
        val titleJpn = doc.selectFirst("#gj")?.text()?.trim().orEmpty()
        val coverStyle = doc.selectFirst("#gd1 > div")?.attr("style").orEmpty()
        val coverUrl = BG_URL_REGEX.find(coverStyle)?.groupValues?.get(1)?.trim('"', '\'', ' ').orEmpty()
        val category = doc.selectFirst("#gdc > div")?.text()?.trim().orEmpty()
        val uploader = doc.selectFirst("#gdn > a")?.text()?.trim().orEmpty()

        var posted = ""
        var language = ""
        var fileSize = ""
        var pageCount = 0
        var favCount = 0
        var parentGallery: UnifiedLinkedGallery? = null
        for (tr in doc.select("#gdd table tbody tr")) {
            val k = tr.selectFirst("td.gdt1")?.text()?.trim()?.lowercase().orEmpty()
            val vCell = tr.selectFirst("td.gdt2")
            val v = vCell?.text()?.trim().orEmpty()
            when {
                k.startsWith("parent") -> {
                    val href = vCell?.selectFirst("a")?.attr("href").orEmpty()
                    val m = GALLERY_URL_REGEX.find(href)
                    if (m != null) {
                        parentGallery = UnifiedLinkedGallery(
                            key = GalleryKey(SourceId.EHENTAI, m.groupValues[1], m.groupValues[2]),
                            title = "前作 #${m.groupValues[1]}",
                            badge = "前作"
                        )
                    }
                }
                k.startsWith("posted") -> posted = v
                k.startsWith("language") -> language = v.substringBefore(' ').trim()
                k.startsWith("file size") -> fileSize = v
                k.startsWith("length") -> pageCount = Regex("""(\d+)""").find(v)?.groupValues?.get(1)?.toIntOrNull() ?: 0
                k.startsWith("favorited") -> favCount = Regex("""(\d+)""").find(v)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            }
        }

        // 后续连载/更新版本 (#gnd)
        val newerVersions = doc.select("#gnd > a").mapNotNull { a ->
            val m = GALLERY_URL_REGEX.find(a.attr("href")) ?: return@mapNotNull null
            UnifiedLinkedGallery(
                key = GalleryKey(SourceId.EHENTAI, m.groupValues[1], m.groupValues[2]),
                title = a.text().trim().ifBlank { "新版 #${m.groupValues[1]}" },
                badge = "新版"
            )
        }

        val torrentText = doc.select("#gd5 a").firstOrNull { it.text().contains("Torrent", ignoreCase = true) }?.text().orEmpty()
        val torrentCount = Regex("""\((\d+)\)""").find(torrentText)?.groupValues?.get(1)?.toIntOrNull() ?: 0

        val ratingLabel = doc.selectFirst("#rating_label")?.text().orEmpty()
        val rating = Regex("""([\d.]+)""").find(ratingLabel)?.groupValues?.get(1)?.toFloatOrNull() ?: 0f
        val ratingCount = doc.selectFirst("#rating_count")?.text()?.trim()?.toIntOrNull() ?: 0

        // Favorite slot detection
        val favDiv = doc.selectFirst("#fav > div")
        val favLinkText = doc.selectFirst("#favoritelink")?.text()?.trim().orEmpty()
        val isFav = favDiv != null || (favLinkText.isNotEmpty() && !favLinkText.equals("Add to Favorites", ignoreCase = true))
        val favSlot = if (favDiv != null) {
            val pos = FAV_SLOT_POS_REGEX.find(favDiv.attr("style"))?.groupValues?.get(1)?.toIntOrNull() ?: 2
            ((pos - 2) / 19).coerceIn(0, 9)
        } else null

        val apiUid = APIUID_REGEX.find(html)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        val apiKey = APIKEY_REGEX.find(html)?.groupValues?.get(1).orEmpty()
        val archiverOr = ARCHIVER_OR_REGEX.find(html)?.groupValues?.get(1)
            ?: ARCHIVER_OR_RAW_REGEX.find(html)?.groupValues?.get(1).orEmpty()

        // Tags
        val tagGroups = ArrayList<UnifiedTagGroup>()
        for (tr in doc.select("#taglist table tbody tr")) {
            val ns = tr.selectFirst("td.tc")?.text()?.trim()?.removeSuffix(":").orEmpty()
            if (ns.isEmpty()) continue
            val tags = tr.select("td > div > a").mapNotNull { a ->
                val tName = a.text().trim()
                if (tName.isEmpty()) return@mapNotNull null
                val cls = a.className()
                val vote = when {
                    cls.contains("tup") -> 1
                    cls.contains("tdn") -> -1
                    else -> 0
                }
                val qToken = if (tName.contains(' ')) "$ns:\"$tName$\"" else "$ns:$tName$"
                UnifiedTag(namespace = ns, name = tName, queryToken = qToken, voteStatus = vote)
            }
            if (tags.isNotEmpty()) {
                tagGroups.add(UnifiedTagGroup(namespace = ns, displayTitle = ns, tags = tags))
            }
        }

        val thumbnails = parseThumbnailsFromDoc(doc)
        val comments = parseCommentsFromDoc(doc)
        val resolvedPageCount = pageCount.coerceAtLeast(thumbnails.size)
        val commentChapters = parseChaptersFromComments(comments, resolvedPageCount)

        val prefTitleType = runCatching { com.trikoma.app.settings.Global.getTitleType() }.getOrNull()
        val prettyStrip = Regex("""^(\s*(\[[^]]*]|\([^)]*\)|\{[^}]*\})\s*)+|(\s*(\[[^]]*]|\([^)]*\)|\{[^}]*\})\s*)+$""")
        val resolvedTitle: String
        val resolvedSubtitle: String
        when (prefTitleType) {
            com.trikoma.app.api.enums.TitleType.ENGLISH -> {
                resolvedTitle = titleEn.ifBlank { titleJpn }.ifBlank { "EH#$gid" }
                resolvedSubtitle = if (titleJpn.isNotBlank() && titleEn.isNotBlank() && titleJpn != titleEn) titleJpn else ""
            }
            com.trikoma.app.api.enums.TitleType.PRETTY -> {
                val base = titleJpn.ifBlank { titleEn }
                val stripped = base.replace(prettyStrip, "").trim()
                resolvedTitle = stripped.ifBlank { base }.ifBlank { "EH#$gid" }
                resolvedSubtitle = if (titleEn.isNotBlank() && titleEn != resolvedTitle) titleEn else ""
            }
            else -> {
                resolvedTitle = titleJpn.ifBlank { titleEn }.ifBlank { "EH#$gid" }
                resolvedSubtitle = if (titleJpn.isNotBlank() && titleEn.isNotBlank() && titleJpn != titleEn) titleEn else ""
            }
        }

        return UnifiedGalleryDetail(
            key = GalleryKey(SourceId.EHENTAI, gid, token),
            title = resolvedTitle,
            subtitle = resolvedSubtitle,
            coverUrl = coverUrl,
            category = category,
            categoryColorHex = CATEGORY_COLORS[category] ?: 0xFF607D8B,
            uploader = uploader,
            postedTime = posted,
            fileSizeText = fileSize,
            language = language,
            pageCount = resolvedPageCount,
            rating = rating,
            ratingCount = ratingCount,
            favoriteCount = favCount,
            isFavorited = isFav,
            favoriteSlot = favSlot,
            favoriteSlotName = if (isFav) favLinkText else "",
            tagGroups = tagGroups,
            chapters = commentChapters,
            parentGallery = parentGallery,
            newerVersions = newerVersions,
            torrentCount = torrentCount,
            thumbnails = thumbnails,
            ehApiUid = apiUid,
            ehApiKey = apiKey,
            ehArchiverOr = archiverOr,
            ehIsEx = isEx,
            commentCount = comments.size
        )
    }

    fun parseThumbnails(html: String): List<UnifiedThumbItem> =
        parseThumbnailsFromDoc(Jsoup.parse(html))

    private fun parseThumbnailsFromDoc(doc: org.jsoup.nodes.Document): List<UnifiedThumbItem> {
        val result = ArrayList<UnifiedThumbItem>()
        val gdt = doc.selectFirst("#gdt") ?: return result

        // 1. New unified DOM: #gdt > a
        val directAnchors = gdt.select("> a")
        if (directAnchors.isNotEmpty()) {
            for (a in directAnchors) {
                val href = a.attr("href")
                val div = a.selectFirst("div") ?: continue
                val style = div.attr("style")
                val titleAttr = div.attr("title")
                val pageNum = Regex("""Page\s+(\d+)""").find(titleAttr)?.groupValues?.get(1)?.toIntOrNull()
                    ?: IMG_PAGE_URL_REGEX.find(href)?.groupValues?.get(3)?.toIntOrNull()
                    ?: (result.size + 1)
                val sm = SPRITE_STYLE_REGEX.find(style)
                if (sm != null) {
                    result.add(
                        UnifiedThumbItem(
                            pageIndex = (pageNum - 1).coerceAtLeast(0),
                            thumbUrl = sm.groupValues[3].trim('"', '\'', ' '),
                            pageHref = href,
                            spriteWidth = sm.groupValues[1].toIntOrNull() ?: 0,
                            spriteHeight = sm.groupValues[2].toIntOrNull() ?: 0,
                            spriteOffsetX = abs(sm.groupValues[4].toIntOrNull() ?: 0)
                        )
                    )
                } else {
                    val url = BG_URL_REGEX.find(style)?.groupValues?.get(1)?.trim('"', '\'', ' ')
                        ?: a.selectFirst("img")?.attr("src").orEmpty()
                    result.add(
                        UnifiedThumbItem(
                            pageIndex = (pageNum - 1).coerceAtLeast(0),
                            thumbUrl = url,
                            pageHref = href
                        )
                    )
                }
            }
            return result
        }

        // 2. Legacy small sprite-sheet: #gdt > div.gdtm
        val gdtmList = gdt.select("div.gdtm")
        if (gdtmList.isNotEmpty()) {
            for (item in gdtmList) {
                val div = item.selectFirst("> div") ?: continue
                val a = div.selectFirst("a") ?: continue
                val href = a.attr("href")
                val style = div.attr("style")
                val pageNum = IMG_PAGE_URL_REGEX.find(href)?.groupValues?.get(3)?.toIntOrNull()
                    ?: (result.size + 1)
                val sm = SPRITE_STYLE_REGEX.find(style)
                if (sm != null) {
                    result.add(
                        UnifiedThumbItem(
                            pageIndex = (pageNum - 1).coerceAtLeast(0),
                            thumbUrl = sm.groupValues[3].trim('"', '\'', ' '),
                            pageHref = href,
                            spriteWidth = sm.groupValues[1].toIntOrNull() ?: 0,
                            spriteHeight = sm.groupValues[2].toIntOrNull() ?: 0,
                            spriteOffsetX = abs(sm.groupValues[4].toIntOrNull() ?: 0)
                        )
                    )
                }
            }
            return result
        }

        // 3. Legacy large individual: #gdt > div.gdtl
        for (item in gdt.select("div.gdtl")) {
            val a = item.selectFirst("a") ?: continue
            val href = a.attr("href")
            val img = a.selectFirst("img")?.attr("src").orEmpty()
            val pageNum = IMG_PAGE_URL_REGEX.find(href)?.groupValues?.get(3)?.toIntOrNull()
                ?: (result.size + 1)
            result.add(
                UnifiedThumbItem(
                    pageIndex = (pageNum - 1).coerceAtLeast(0),
                    thumbUrl = img,
                    pageHref = href
                )
            )
        }
        return result
    }

    fun parseComments(html: String): List<UnifiedComment> =
        parseCommentsFromDoc(Jsoup.parse(html))

    private fun parseCommentsFromDoc(doc: org.jsoup.nodes.Document): List<UnifiedComment> {
        val list = ArrayList<UnifiedComment>()
        for (c1 in doc.select("#cdiv > div.c1")) {
            val idAnchor = c1.selectFirst("a[name^=c]")?.attr("name").orEmpty().removePrefix("c")
            val c3 = c1.selectFirst("div.c3")
            val author = c3?.selectFirst("a")?.text()?.trim().orEmpty()
            val posted = c3?.ownText()?.substringAfter("Posted on")?.substringBefore("by")?.trim().orEmpty()
            val isUploader = c1.selectFirst("div.c4.nosel")?.text()?.contains("Uploader Comment", ignoreCase = true) == true
            val scoreText = c1.selectFirst("div.c5 span")?.text()?.trim().orEmpty()
            val score = scoreText.replace("+", "").toIntOrNull()
            val c6 = c1.selectFirst("div.c6")
            val content = c6?.wholeText()?.trim().orEmpty()
            val voteUp = c1.selectFirst("div.c4 a[id^=comment_vote_up]")?.attr("style")?.contains("color:blue") == true
            val voteDn = c1.selectFirst("div.c4 a[id^=comment_vote_down]")?.attr("style")?.contains("color:blue") == true
            val vote = when {
                voteUp -> 1
                voteDn -> -1
                else -> 0
            }
            val canEdit = c1.selectFirst("div.c4 a[onclick*=edit_comment]") != null
            list.add(
                UnifiedComment(
                    id = idAnchor.ifBlank { list.size.toString() },
                    author = author.ifBlank { "Anonymous" },
                    postedTime = posted,
                    content = content,
                    score = score,
                    voteState = vote,
                    isUploader = isUploader,
                    canEdit = canEdit
                )
            )
        }
        return list
    }

    fun parseImagePageHtml(html: String): EhResolvedImage {
        checkHtmlErrors(html)
        val doc = Jsoup.parse(html)
        val imgUrl = doc.selectFirst("#img")?.attr("src").orEmpty()
        if (is509Url(imgUrl)) throw EhQuota509Exception()

        val showKey = SHOWKEY_REGEX.find(html)?.groupValues?.get(1).orEmpty()
        val reloadNl = NL_REGEX.find(doc.selectFirst("#loadfail")?.attr("onclick").orEmpty())
            ?.groupValues?.get(1).orEmpty()
        val origRaw = FULLIMG_REGEX.find(html)?.groupValues?.get(1).orEmpty()
        val origUrl = if (origRaw.isNotBlank()) Parser.unescapeEntities(origRaw, false) else ""

        val i2Text = doc.selectFirst("#i2 > div:nth-child(1)")?.text().orEmpty()
        val dimMatch = DIM_REGEX.find(i2Text)
        return EhResolvedImage(
            imageUrl = imgUrl,
            originImageUrl = origUrl,
            showKey = showKey,
            reloadNl = reloadNl,
            fileName = dimMatch?.groupValues?.get(1).orEmpty(),
            width = dimMatch?.groupValues?.get(2)?.toIntOrNull() ?: 0,
            height = dimMatch?.groupValues?.get(3)?.toIntOrNull() ?: 0
        )
    }

    fun parseShowPageJson(rawJson: String): EhResolvedImage {
        val obj = json.parseToJsonElement(rawJson).jsonObject
        val error = obj["error"]?.jsonPrimitive?.contentOrNull.orEmpty()
        if (error.contains("Key mismatch", ignoreCase = true)) {
            throw EhKeyMismatchException()
        }
        val i3 = obj["i3"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val imgUrl = Jsoup.parseBodyFragment(i3).selectFirst("img")?.attr("src").orEmpty()
        if (is509Url(imgUrl)) throw EhQuota509Exception()

        val i6 = obj["i6"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val nl = NL_REGEX.find(i6)?.groupValues?.get(1).orEmpty()
        val origRaw = FULLIMG_REGEX.find(i6)?.groupValues?.get(1).orEmpty()
        val origUrl = if (origRaw.isNotBlank()) Parser.unescapeEntities(origRaw, false) else ""
        return EhResolvedImage(
            imageUrl = imgUrl,
            originImageUrl = origUrl,
            reloadNl = nl,
            fileName = obj["i"]?.jsonPrimitive?.contentOrNull?.substringBefore(" ")?.trim().orEmpty(),
            width = obj["x"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 0,
            height = obj["y"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 0
        )
    }

    fun parseMpvData(html: String): Pair<String, List<String>>? {
        val mpvKey = Regex("""var\s+mpvkey\s*=\s*["']([^"']+)["']""").find(html)?.groupValues?.get(1) ?: return null
        val listStr = Regex("""var\s+imagelist\s*=\s*(\[.*?\]);""", RegexOption.DOT_MATCHES_ALL)
            .find(html)?.groupValues?.get(1) ?: return null
        val arr = runCatching { json.parseToJsonElement(listStr).jsonArray }.getOrNull() ?: return null
        val keys = arr.mapNotNull { it.jsonObject["k"]?.jsonPrimitive?.contentOrNull }
        return mpvKey to keys
    }

    fun parseMpvDispatchJson(rawJson: String): EhResolvedImage {
        val obj = json.parseToJsonElement(rawJson).jsonObject
        val imgUrl = obj["i"]?.jsonPrimitive?.contentOrNull.orEmpty()
        if (is509Url(imgUrl)) throw EhQuota509Exception()
        return EhResolvedImage(
            imageUrl = imgUrl,
            originImageUrl = obj["lf"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            reloadNl = obj["s"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            width = obj["xres"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 0,
            height = obj["yres"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 0
        )
    }

    fun parseAddFavPopup(html: String): EhFavPopupInfo {
        val doc = Jsoup.parse(html)
        var selected: Int? = null
        val names = ArrayList<String>(10)
        for (i in 0..9) {
            val radio = doc.selectFirst("input[name=favcat][value=$i]")
            if (radio?.hasAttr("checked") == true) selected = i
            val label = radio?.parent()?.parent()?.select("div")?.lastOrNull()?.text()?.trim()
                ?.takeIf { it.isNotEmpty() } ?: "收藏夹 $i"
            names.add(label)
        }
        val note = doc.selectFirst("textarea[name=favnote]")?.text().orEmpty()
        return EhFavPopupInfo(selectedSlot = selected, note = note, slotNames = names)
    }

    fun parseHomeQuota(html: String): EhQuotaInfo? {
        val doc = Jsoup.parse(html)
        val strongs = doc.select("div.homebox p strong")
        if (strongs.size < 2) return null
        val used = strongs[0].text().replace(",", "").trim().toIntOrNull() ?: return null
        val total = strongs[1].text().replace(",", "").trim().toIntOrNull() ?: return null
        val resetCost = strongs.getOrNull(2)?.text()?.replace(",", "")?.trim()?.toIntOrNull() ?: 0
        return EhQuotaInfo(currentUsed = used, totalLimit = total, resetCostGp = resetCost)
    }

    fun parseForumUserProfile(html: String): Pair<String, String> {
        val doc = Jsoup.parse(html)
        val name = doc.selectFirst("#profilename")?.text()?.trim().orEmpty()
        val avatar = doc.selectFirst("div.borderwrap img[src*=av-]")?.attr("src").orEmpty()
        return name to avatar
    }

    /**
     * 从 E-Hentai 评论区自动识别单行本/杂志/连载合集的章节页码目录（如 `P.001 第一话` / `025-048 Chapter 2` / `[12] 标题`）。
     */
    fun parseChaptersFromComments(comments: List<UnifiedComment>, totalPages: Int): List<UnifiedChapter> {
        if (totalPages < 10 || comments.isEmpty()) return emptyList()
        val linePattern = Regex("""^\s*(?:[Pp]\.?|\[)?(\d{1,4})(?:[-~]\d{1,4})?[\].:：\-\s]+(.{1,60})$""")
        var bestList: List<UnifiedChapter> = emptyList()
        for (c in comments) {
            val found = ArrayList<UnifiedChapter>()
            val seenPages = HashSet<Int>()
            for (line in c.content.lines()) {
                val m = linePattern.find(line.trim()) ?: continue
                val pageOne = m.groupValues[1].toIntOrNull() ?: continue
                if (pageOne !in 1..totalPages || !seenPages.add(pageOne)) continue
                val title = m.groupValues[2].trim().trim('-', ':', '：')
                if (title.length < 2) continue
                found.add(
                    UnifiedChapter(
                        chapterId = "p$pageOne",
                        title = title,
                        sortLabel = "P.$pageOne",
                        index = found.size,
                        startPageZeroBased = pageOne - 1
                    )
                )
            }
            if (found.size >= 2 && found.size > bestList.size) {
                bestList = found.sortedBy { it.startPageZeroBased }
            }
        }
        return bestList
    }

    fun parseTorrents(html: String): List<EhTorrentItem> {
        val doc = Jsoup.parse(html)
        val list = ArrayList<EhTorrentItem>()
        for (form in doc.select("form[action*=gallerytorrents.php]")) {
            val table = form.selectFirst("table") ?: continue
            val link = table.selectFirst("a[href]") ?: continue
            val href = link.attr("href")
            val name = link.text().trim()
            if (name.isEmpty()) continue
            val fullText = table.text()
            val size = Regex("""Size:\s*([0-9.]+\s*[A-Za-z]+)""").find(fullText)?.groupValues?.get(1).orEmpty()
            val seeds = Regex("""Seeds:\s*(\d+)""").find(fullText)?.groupValues?.get(1).orEmpty()
            val peers = Regex("""Peers:\s*(\d+)""").find(fullText)?.groupValues?.get(1).orEmpty()
            val dls = Regex("""Downloads:\s*(\d+)""").find(fullText)?.groupValues?.get(1).orEmpty()
            val uploader = Regex("""Uploader:\s*(\S+)""").find(fullText)?.groupValues?.get(1).orEmpty()
            val hash = Regex("""([0-9a-f]{40})""", RegexOption.IGNORE_CASE).find(href)?.groupValues?.get(1).orEmpty()
            list.add(
                EhTorrentItem(
                    name = name,
                    size = size,
                    seeds = seeds,
                    peers = peers,
                    downloads = dls,
                    uploader = uploader,
                    downloadUrl = href,
                    infoHash = hash
                )
            )
        }
        return list
    }

    fun parseArchiverInfo(html: String): EhArchiverInfo {
        val doc = Jsoup.parse(html)
        val text = doc.body().text()
        val gp = Regex("""([\d,]+)\s*GP""").find(text)?.groupValues?.get(1).orEmpty()
        val credits = Regex("""([\d,]+)\s*Credits""").find(text)?.groupValues?.get(1).orEmpty()
        val strongs = doc.select("#db > div > div > div > strong")
        val orgCost = strongs.getOrNull(0)?.text().orEmpty()
        val orgSize = strongs.getOrNull(1)?.text().orEmpty()
        val resCost = strongs.getOrNull(2)?.text().orEmpty()
        val resSize = strongs.getOrNull(3)?.text().orEmpty()

        val hath = ArrayList<EhArchiverOption>()
        for (td in doc.select("#db table td")) {
            val link = td.selectFirst("a[onclick*=do_hathdl]") ?: continue
            val resKey = Regex("""do_hathdl\('([^']+)'\)""").find(link.attr("onclick"))?.groupValues?.get(1) ?: continue
            val ps = td.select("p")
            hath.add(
                EhArchiverOption(
                    resKey = resKey,
                    label = link.text().trim(),
                    size = ps.getOrNull(1)?.text()?.trim().orEmpty(),
                    cost = ps.getOrNull(2)?.text()?.trim().orEmpty()
                )
            )
        }
        return EhArchiverInfo(
            gpBalance = gp,
            creditsBalance = credits,
            originalCost = orgCost,
            originalSize = orgSize,
            resampleCost = resCost,
            resampleSize = resSize,
            hathOptions = hath
        )
    }
}
