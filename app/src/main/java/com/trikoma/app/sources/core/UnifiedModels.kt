package com.trikoma.app.sources.core

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

/**
 * 跨源唯一画廊/章节定位键。
 * - nHentai: galleryId = "512345"
 * - E-Hentai/ExHentai: galleryId = gid, token = 10位 hex token
 * - JMComic: galleryId = albumId, chapterId = photoId（单话为空或等于 albumId）
 */
@Serializable
@Immutable
data class GalleryKey(
    val sourceId: SourceId,
    val galleryId: String,
    val token: String = "",
    val chapterId: String = ""
) {
    val compositeId: String
        get() = if (chapterId.isNotEmpty()) "${sourceId.dbKey}:$galleryId:$chapterId"
        else "${sourceId.dbKey}:$galleryId"
}

@Immutable
data class UnifiedTag(
    val namespace: String,
    val name: String,
    val queryToken: String = if (namespace.isNotBlank()) "$namespace:\"$name$\"" else name,
    val voteStatus: Int = 0 // 0=normal, 1=up, -1=down
)

@Immutable
data class UnifiedTagGroup(
    val namespace: String,
    val displayTitle: String,
    val tags: List<UnifiedTag>
)

@Immutable
data class UnifiedChapter(
    val chapterId: String,
    val title: String,
    val sortLabel: String = "",
    val index: Int = 0,
    val startPageZeroBased: Int = -1 // >=0 表示画廊内页码跳转章节（如 EH 单行本/合集目录）
) {
    val isPageJumpChapter: Boolean get() = startPageZeroBased >= 0
}

@Immutable
data class UnifiedLinkedGallery(
    val key: GalleryKey,
    val title: String,
    val badge: String = ""
)

@Immutable
data class UnifiedGallerySummary(
    val key: GalleryKey,
    val title: String,
    val subtitle: String = "",
    val coverUrl: String,
    val category: String = "",
    val categoryColorHex: Long = 0L,
    val pageCount: Int = 0,
    val rating: Float = 0f,
    val language: String = "",
    val uploader: String = "",
    val postedTime: String = "",
    val favoriteSlot: Int? = null, // EH: 0..9
    val favoriteNote: String = "",
    val tagsPreview: List<String> = emptyList()
)

@Immutable
data class UnifiedGalleryDetail(
    val key: GalleryKey,
    val title: String,
    val subtitle: String = "",
    val description: String = "",
    val coverUrl: String,
    val category: String = "",
    val categoryColorHex: Long = 0L,
    val uploader: String = "",
    val postedTime: String = "",
    val fileSizeText: String = "",
    val language: String = "",
    val pageCount: Int = 0,
    val rating: Float = 0f,
    val ratingCount: Int = 0,
    val favoriteCount: Int = 0,
    val isFavorited: Boolean = false,
    val favoriteSlot: Int? = null,      // EH: 0..9
    val favoriteSlotName: String = "",
    val favoriteNote: String = "",
    val isLiked: Boolean = false,       // JM like
    val likesCount: Int = 0,
    val viewsCount: String = "",
    val tagGroups: List<UnifiedTagGroup> = emptyList(),
    val chapters: List<UnifiedChapter> = emptyList(), // JM 多话或 EH 评论解析章节目录
    val parentGallery: UnifiedLinkedGallery? = null,  // EH 前作/父画廊
    val newerVersions: List<UnifiedLinkedGallery> = emptyList(), // EH 后续连载/更新版本 (#gnd)
    val torrentCount: Int = 0,
    val related: List<UnifiedGallerySummary> = emptyList(),
    val thumbnails: List<UnifiedThumbItem> = emptyList(),
    val ehApiUid: Long = 0L,
    val ehApiKey: String = "",
    val ehArchiverOr: String = "",
    val ehIsEx: Boolean = false,
    val ehShowKey: String = "",
    val commentCount: Int = 0
)

@Immutable
data class UnifiedThumbItem(
    val pageIndex: Int, // 0-based
    val thumbUrl: String,
    val pageHref: String = "",
    val spriteOffsetX: Int = 0,
    val spriteWidth: Int = 0,
    val spriteHeight: Int = 0
) {
    val isSprite: Boolean get() = spriteWidth > 0 && spriteHeight > 0
}

@Immutable
data class UnifiedCommentReply(
    val id: String,
    val author: String,
    val postedTime: String,
    val content: String
)

@Immutable
data class UnifiedComment(
    val id: String,
    val author: String,
    val avatarUrl: String = "",
    val postedTime: String = "",
    val content: String,
    val score: Int? = null,
    val voteState: Int = 0, // 0, +1, -1
    val isUploader: Boolean = false,
    val canEdit: Boolean = false,
    val replyCount: Int = 0,
    val replies: List<UnifiedCommentReply> = emptyList()
)

@Immutable
data class UnifiedPromoteSection(
    val id: String,
    val title: String,
    val slug: String = "",
    val items: List<UnifiedGallerySummary>
)

@Immutable
data class UnifiedFavoriteSlot(
    val id: String, // EH: "a", "0".."9", "l" | JM: "0" or server folder id
    val name: String,
    val count: Int = -1,
    val colorHex: Long = 0L
)

@Immutable
data class UnifiedFeedTab(
    val id: String,
    val label: String
)

@Immutable
data class UnifiedFeedPage(
    val items: List<UnifiedGallerySummary>,
    val hasNextPage: Boolean = false,
    val nextPageNumber: Int = 1,
    val nextCursor: String? = null,
    val prevCursor: String? = null,
    val totalHint: String = "",
    val redirectGalleryKey: GalleryKey? = null // JM 搜车牌号直达
)

/**
 * 统一阅读器单页加载描述符（直接交给 Glide 5 自定义 ModelLoader 消费）。
 */
@Immutable
sealed interface UnifiedPageRequest {
    val pageIndex: Int // 0-based

    @Immutable
    data class Missing(override val pageIndex: Int) : UnifiedPageRequest

    @Immutable
    data class LocalFile(
        override val pageIndex: Int,
        val filePath: String
    ) : UnifiedPageRequest

    @Immutable
    data class DirectUrl(
        override val pageIndex: Int,
        val sourceId: SourceId,
        val url: String,
        val cacheKey: String = url
    ) : UnifiedPageRequest

    /**
     * JMComic 混淆切片图：必须先 SIZE_ORIGINAL 解码，再执行垂直条带还原。
     * cacheKey 与域名无关，切换镜像域名后磁盘缓存仍 100% 命中。
     */
    @Immutable
    data class JmScrambled(
        override val pageIndex: Int,
        val chapterId: String,
        val pageName: String,
        val url: String,
        val scrambleId: Int,
        val speed: String = ""
    ) : UnifiedPageRequest {
        val cacheKey: String get() = "jm_v1:$chapterId:$pageName"
    }

    /**
     * E-Hentai / ExHentai 延迟解析页：通过 /s/{imgKey}/{gid}-{page} 或 showpage / MPV 获取实时 H@H 图片地址。
     */
    @Immutable
    data class EhLazy(
        override val pageIndex: Int,
        val gid: String,
        val token: String,
        val isEx: Boolean,
        val pageHref: String, // /s/{imgkey}/{gid}-{page} or /mpv/...
        val imgKey: String,
        val reloadNl: String = "",
        val preferOriginal: Boolean = false,
        val reloadNonce: Int = 0
    ) : UnifiedPageRequest {
        val cacheKey: String
            get() = "eh_v1:${if (isEx) "ex" else "eh"}:$gid:${pageIndex + 1}:${if (preferOriginal) "orig" else "res"}:$reloadNl:$reloadNonce"
    }
}

/**
 * E-Hentai 详情页雪碧缩略图裁剪模型（共享整张雪碧图缓存，零重复请求）。
 */
@Immutable
data class EhSpriteThumbModel(
    val url: String,
    val offsetX: Int,
    val width: Int,
    val height: Int
)

/**
 * E-Hentai 封面/缩略图直连模型（自动走 ehClient 携带 Cookie + 限速）。
 */
@Immutable
data class EhDirectImageModel(
    val url: String,
    val isEx: Boolean = false
)

/**
 * JM 封面/头像直连模型（自动走 jmClient，cacheKey 屏蔽动态镜像域名）。
 */
@Immutable
data class JmDirectImageModel(
    val url: String,
    val stableKey: String
)

@Immutable
data class UnifiedHistoryRecord(
    val key: GalleryKey,
    val title: String,
    val coverUrl: String,
    val subtitle: String,
    val pageCount: Int,
    val lastChapterId: String,
    val time: Long
)

object UnifiedDownloadStatus {
    const val QUEUED = 0
    const val DOWNLOADING = 1
    const val PAUSED = 2
    const val COMPLETED = 3
    const val FAILED = 4
    const val PAUSED_QUOTA_509 = 5
}

@Immutable
data class UnifiedDownloadRecord(
    val key: GalleryKey,
    val chapterTitle: String,
    val title: String,
    val coverUrl: String,
    val dirPath: String,
    val pageCount: Int,
    val downloadedCount: Int,
    val status: Int,
    val updatedAt: Long,
    val generation: String = ""
) {
    val progress: Float
        get() = if (pageCount > 0) (downloadedCount.toFloat() / pageCount.toFloat()).coerceIn(0f, 1f) else 0f
}
