package com.trikoma.app.sources.core

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import com.trikoma.app.settings.Database
import com.trikoma.app.settings.Global
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * 多源数据与 NH 共用 TriKoma.db。浏览历史按来源独立限制条数。
 */
object MultiSourceStore {
    private val _downloadsVersion = MutableStateFlow(0)
    val downloadsVersion: StateFlow<Int> = _downloadsVersion.asStateFlow()

    private val _favoritesVersion = MutableStateFlow(0)
    val favoritesVersion: StateFlow<Int> = _favoritesVersion.asStateFlow()

    private val _historyVersion = MutableStateFlow(0)
    val historyVersion: StateFlow<Int> = _historyVersion.asStateFlow()

    private val resumeWriteCount = java.util.concurrent.atomic.AtomicInteger(0)

    private fun dbOrNull(): SQLiteDatabase? = Database.ensureOpen()

    private fun trimHistory(db: SQLiteDatabase, source: SourceId) {
        db.execSQL(
            "DELETE FROM UnifiedHistory WHERE source_id = ? AND rowid NOT IN (" +
                "SELECT rowid FROM UnifiedHistory WHERE source_id = ? ORDER BY time DESC, rowid DESC LIMIT ?)",
            arrayOf<Any>(source.dbKey, source.dbKey, Global.getMaxHistory())
        )
    }

    fun pruneOldRecords() {
        val db = dbOrNull() ?: return
        runCatching {
            com.trikoma.app.async.database.Queries.HistoryTable.cleanHistory()
            SourceId.entries.forEach { trimHistory(db, it) }
            _historyVersion.update { it + 1 }
            db.execSQL(
                "DELETE FROM UnifiedResume WHERE rowid NOT IN (" +
                    "SELECT rowid FROM UnifiedResume ORDER BY updated_at DESC LIMIT 1500)"
            )
        }
    }

    // region History
    fun upsertHistory(
        key: GalleryKey,
        title: String,
        coverUrl: String,
        subtitle: String = "",
        pageCount: Int = 0,
        lastChapterId: String = key.chapterId
    ) {
        val db = dbOrNull() ?: return
        val cv = ContentValues().apply {
            put("source_id", key.sourceId.dbKey)
            put("gallery_id", key.galleryId)
            put("token", key.token)
            put("title", title)
            put("cover_url", coverUrl)
            put("subtitle", subtitle)
            put("page_count", pageCount)
            put("last_chapter_id", lastChapterId)
            put("time", System.currentTimeMillis())
        }
        runCatching {
            db.insertWithOnConflict("UnifiedHistory", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            trimHistory(db, key.sourceId)
            _historyVersion.update { it + 1 }
        }
    }

    fun getHistory(sourceFilter: SourceId? = null): List<UnifiedHistoryRecord> {
        if (sourceFilter == null) {
            return SourceId.entries.filterNot { it == SourceId.NHENTAI }
                .flatMap { getHistory(it) }.sortedByDescending { it.time }
        }
        val db = dbOrNull() ?: return emptyList()
        val result = ArrayList<UnifiedHistoryRecord>()
        runCatching {
            db.query(
                "UnifiedHistory",
                null,
                "source_id = ?",
                arrayOf(sourceFilter.dbKey),
                null,
                null,
                "time DESC, rowid DESC",
                Global.getMaxHistory().toString()
            ).use { c ->
                while (c.moveToNext()) {
                    val sid = SourceId.fromKey(c.getString(c.getColumnIndexOrThrow("source_id")))
                    val gid = c.getString(c.getColumnIndexOrThrow("gallery_id"))
                    val token = c.getString(c.getColumnIndexOrThrow("token"))
                    val lastChap = c.getString(c.getColumnIndexOrThrow("last_chapter_id"))
                    result.add(
                        UnifiedHistoryRecord(
                            key = GalleryKey(sid, gid, token, lastChap),
                            title = c.getString(c.getColumnIndexOrThrow("title")),
                            coverUrl = c.getString(c.getColumnIndexOrThrow("cover_url")),
                            subtitle = c.getString(c.getColumnIndexOrThrow("subtitle")),
                            pageCount = c.getInt(c.getColumnIndexOrThrow("page_count")),
                            lastChapterId = lastChap,
                            time = c.getLong(c.getColumnIndexOrThrow("time"))
                        )
                    )
                }
            }
        }
        return result
    }

    fun deleteHistory(key: GalleryKey) {
        val db = dbOrNull() ?: return
        runCatching {
            db.delete("UnifiedHistory", "source_id = ? AND gallery_id = ?", arrayOf(key.sourceId.dbKey, key.galleryId))
            _historyVersion.update { it + 1 }
        }
    }

    fun clearHistory(sourceFilter: SourceId? = null) {
        val db = dbOrNull() ?: return
        runCatching {
            if (sourceFilter == null) {
                db.delete("UnifiedHistory", null, null)
            } else {
                db.delete("UnifiedHistory", "source_id = ?", arrayOf(sourceFilter.dbKey))
            }
            _historyVersion.update { it + 1 }
        }
    }
    // endregion

    // region Resume
    fun saveResumePage(key: GalleryKey, pageIndexZeroBased: Int) {
        val db = dbOrNull() ?: return
        val cv = ContentValues().apply {
            put("source_id", key.sourceId.dbKey)
            put("gallery_id", key.galleryId)
            put("chapter_id", key.chapterId)
            put("page_index", pageIndexZeroBased.coerceAtLeast(0))
            put("updated_at", System.currentTimeMillis())
        }
        runCatching {
            db.insertWithOnConflict("UnifiedResume", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            // 每 25 次断点写入低频裁剪一次，消除翻页时全表扫描写盘
            if (resumeWriteCount.incrementAndGet() % 25 == 0) {
                db.execSQL(
                    "DELETE FROM UnifiedResume WHERE rowid NOT IN (" +
                        "SELECT rowid FROM UnifiedResume ORDER BY updated_at DESC LIMIT 1500)"
                )
            }
        }
    }

    fun getResumePage(key: GalleryKey): Int {
        val db = dbOrNull() ?: return 0
        return runCatching {
            db.query(
                "UnifiedResume",
                arrayOf("page_index"),
                "source_id = ? AND gallery_id = ? AND chapter_id = ?",
                arrayOf(key.sourceId.dbKey, key.galleryId, key.chapterId),
                null,
                null,
                null,
                "1"
            ).use { c ->
                if (c.moveToFirst()) c.getInt(0) else 0
            }
        }.getOrDefault(0)
    }

    fun getLastReadChapter(sourceId: SourceId, galleryId: String): Pair<String, Int>? {
        val db = dbOrNull() ?: return null
        return runCatching {
            db.query(
                "UnifiedResume",
                arrayOf("chapter_id", "page_index"),
                "source_id = ? AND gallery_id = ?",
                arrayOf(sourceId.dbKey, galleryId),
                null,
                null,
                "updated_at DESC",
                "1"
            ).use { c ->
                if (c.moveToFirst()) c.getString(0) to c.getInt(1) else null
            }
        }.getOrNull()
    }

    fun getReadChapters(sourceId: SourceId, galleryId: String): Map<String, Int> {
        val db = dbOrNull() ?: return emptyMap()
        val map = LinkedHashMap<String, Int>()
        runCatching {
            db.query(
                "UnifiedResume",
                arrayOf("chapter_id", "page_index"),
                "source_id = ? AND gallery_id = ?",
                arrayOf(sourceId.dbKey, galleryId),
                null,
                null,
                "updated_at DESC"
            ).use { c ->
                while (c.moveToNext()) {
                    map[c.getString(0)] = c.getInt(1)
                }
            }
        }
        return map
    }
    // endregion

    // region Local Favorites (Fallback / Offline Favorites for JM & EH)
    fun upsertLocalFavorite(
        summary: UnifiedGallerySummary,
        folderId: String = "local",
        favNote: String = ""
    ) {
        val db = dbOrNull() ?: return
        val cv = ContentValues().apply {
            put("source_id", summary.key.sourceId.dbKey)
            put("gallery_id", summary.key.galleryId)
            put("token", summary.key.token)
            put("title", summary.title)
            put("cover_url", summary.coverUrl)
            put("subtitle", summary.subtitle)
            put("page_count", summary.pageCount)
            put("folder_id", folderId)
            put("fav_note", favNote)
            put("time", System.currentTimeMillis())
        }
        runCatching {
            db.insertWithOnConflict("UnifiedFavorite", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            _favoritesVersion.update { it + 1 }
        }
    }

    fun removeLocalFavorite(key: GalleryKey) {
        val db = dbOrNull() ?: return
        runCatching {
            db.delete("UnifiedFavorite", "source_id = ? AND gallery_id = ?", arrayOf(key.sourceId.dbKey, key.galleryId))
            _favoritesVersion.update { it + 1 }
        }
    }

    fun isLocalFavorited(key: GalleryKey): Boolean {
        val db = dbOrNull() ?: return false
        return runCatching {
            db.query(
                "UnifiedFavorite",
                arrayOf("1"),
                "source_id = ? AND gallery_id = ?",
                arrayOf(key.sourceId.dbKey, key.galleryId),
                null,
                null,
                null,
                "1"
            ).use { it.moveToFirst() }
        }.getOrDefault(false)
    }

    fun getLocalFavorites(sourceId: SourceId, query: String = ""): List<UnifiedGallerySummary> {
        val db = dbOrNull() ?: return emptyList()
        val result = ArrayList<UnifiedGallerySummary>()
        val trimmed = query.trim()
        val selection = if (trimmed.isEmpty()) "source_id = ?" else "source_id = ? AND (title LIKE ? OR subtitle LIKE ?)"
        val args = if (trimmed.isEmpty()) arrayOf(sourceId.dbKey) else arrayOf(sourceId.dbKey, "%$trimmed%", "%$trimmed%")
        runCatching {
            db.query("UnifiedFavorite", null, selection, args, null, null, "time DESC").use { c ->
                while (c.moveToNext()) {
                    val gid = c.getString(c.getColumnIndexOrThrow("gallery_id"))
                    val token = c.getString(c.getColumnIndexOrThrow("token"))
                    result.add(
                        UnifiedGallerySummary(
                            key = GalleryKey(sourceId, gid, token),
                            title = c.getString(c.getColumnIndexOrThrow("title")),
                            subtitle = c.getString(c.getColumnIndexOrThrow("subtitle")),
                            coverUrl = c.getString(c.getColumnIndexOrThrow("cover_url")),
                            pageCount = c.getInt(c.getColumnIndexOrThrow("page_count"))
                        )
                    )
                }
            }
        }
        return result
    }
    // endregion

    // region Downloads
    fun queueDownloads(records: List<UnifiedDownloadRecord>): Boolean {
        val db = dbOrNull() ?: return false
        return runCatching {
            db.beginTransactionNonExclusive()
            try {
                records.forEach { upsertDownload(db, it) }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
            _downloadsVersion.update { it + 1 }
            true
        }.getOrDefault(false)
    }

    private fun upsertDownload(db: SQLiteDatabase, record: UnifiedDownloadRecord) {
        val cv = ContentValues().apply {
            put("source_id", record.key.sourceId.dbKey)
            put("gallery_id", record.key.galleryId)
            put("token", record.key.token)
            put("chapter_id", record.key.chapterId)
            put("chapter_title", record.chapterTitle)
            put("title", record.title)
            put("cover_url", record.coverUrl)
            put("dir_path", record.dirPath)
            put("page_count", record.pageCount)
            put("downloaded_count", record.downloadedCount)
            put("status", record.status)
            put("generation", record.generation)
            put("updated_at", System.currentTimeMillis())
        }
        check(db.insertWithOnConflict("UnifiedDownload", null, cv, SQLiteDatabase.CONFLICT_REPLACE) != -1L)
    }

    fun updateDownloadProgress(
        key: GalleryKey,
        downloadedCount: Int,
        pageCount: Int,
        status: Int,
        generation: String
    ): Boolean {
        val db = dbOrNull() ?: return false
        val cv = ContentValues().apply {
            put("downloaded_count", downloadedCount)
            if (pageCount > 0) put("page_count", pageCount)
            put("status", status)
            put("updated_at", System.currentTimeMillis())
        }
        val changed = db.update(
            "UnifiedDownload", cv,
            "source_id = ? AND gallery_id = ? AND chapter_id = ? AND generation = ? AND status IN (?, ?)",
            arrayOf(key.sourceId.dbKey, key.galleryId, key.chapterId, generation,
                UnifiedDownloadStatus.QUEUED.toString(), UnifiedDownloadStatus.DOWNLOADING.toString())
        ) == 1
        if (changed) _downloadsVersion.update { it + 1 }
        return changed
    }

    fun deleteDownload(key: GalleryKey) {
        val db = dbOrNull() ?: return
        runCatching {
            db.delete(
                "UnifiedDownload",
                "source_id = ? AND gallery_id = ? AND chapter_id = ?",
                arrayOf(key.sourceId.dbKey, key.galleryId, key.chapterId)
            )
            _downloadsVersion.update { it + 1 }
        }
    }

    @Volatile
    private var nhDownloadsIndexed = false

    @Volatile
    private var lastNhFolderSignature = ""

    /**
     * 将 nHentai 本地下载目录增量索引同步到 UnifiedDownload 表中，使三站离线下载索引完全统一，
     * 彻底消除每次进入下载管理页全量扫描磁盘带来的卡顿与骨架屏闪烁。
     */
    @JvmStatic
    fun syncNhDownloadsFromDisk(context: android.content.Context, force: Boolean = false) {
        val db = dbOrNull() ?: return
        val root = Global.DOWNLOADFOLDER ?: return
        if (!root.exists() || !root.isDirectory) return

        val subDirs = root.listFiles()?.filter { it.isDirectory } ?: return
        val sig = buildString {
            append(subDirs.size)
            append('|')
            for (d in subDirs) {
                if (d.name.equals(SourceId.EHENTAI.dbKey, true) || d.name.equals(SourceId.JMCOMIC.dbKey, true)) continue
                append(d.name).append(':').append(d.lastModified()).append(';')
            }
        }
        if (!force && nhDownloadsIndexed && sig == lastNhFolderSignature) return

        synchronized(this) {
            if (!force && nhDownloadsIndexed && sig == lastNhFolderSignature) return
            val validIds = HashSet<String>()
            var changed = false
            val existingById = getDownloads(SourceId.NHENTAI).associateBy { it.key.galleryId }
            val existingByPath = existingById.values.associateBy { it.dirPath }

            for (dir in subDirs) {
                if (dir.name.equals(SourceId.EHENTAI.dbKey, true) || dir.name.equals(SourceId.JMCOMIC.dbKey, true)) continue
                val previous = existingByPath[dir.absolutePath]
                if (previous != null && previous.key.galleryId.toIntOrNull()?.let { it > 0 } == true &&
                    java.io.File(dir, ".${previous.key.galleryId}").isFile
                ) {
                    com.trikoma.app.files.DownloadFiles.restore(context, previous.key.compositeId, dir)
                }
                val lg = runCatching { com.trikoma.app.api.local.LocalGallery(dir) }.getOrNull() ?: continue
                if (!lg.isValid || lg.id <= 0 || !java.io.File(dir, ".${lg.id}").isFile ||
                    com.trikoma.app.files.DownloadFiles.hidden(context, dir)) continue
                val gid = lg.id.toString()
                validIds.add(gid)
                val pageCnt = lg.pageCount.coerceAtLeast(0)
                val mtime = dir.lastModified()
                val prev = existingById[gid]
                if (prev == null || prev.dirPath != dir.absolutePath || prev.pageCount != pageCnt || prev.updatedAt != mtime) {
                    val cv = ContentValues().apply {
                        put("source_id", SourceId.NHENTAI.dbKey)
                        put("gallery_id", gid)
                        put("token", "")
                        put("chapter_id", "")
                        put("chapter_title", "")
                        put("title", lg.title.ifBlank { dir.name })
                        put("cover_url", lg.galleryFolder?.firstPage?.absolutePath.orEmpty())
                        put("dir_path", dir.absolutePath)
                        put("page_count", pageCnt)
                        put("downloaded_count", pageCnt)
                        put("status", UnifiedDownloadStatus.COMPLETED)
                        put("updated_at", mtime)
                    }
                    runCatching {
                        db.insertWithOnConflict("UnifiedDownload", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
                        changed = true
                    }
                }
            }
            for ((gid, _) in existingById) {
                if (gid !in validIds) {
                    runCatching {
                        db.delete("UnifiedDownload", "source_id = ? AND gallery_id = ?", arrayOf(SourceId.NHENTAI.dbKey, gid))
                        changed = true
                    }
                }
            }
            lastNhFolderSignature = sig
            nhDownloadsIndexed = true
            if (changed) {
                _downloadsVersion.update { it + 1 }
            }
        }
    }

    fun getDownloads(sourceFilter: SourceId? = null): List<UnifiedDownloadRecord> {
        val db = dbOrNull() ?: return emptyList()
        val result = ArrayList<UnifiedDownloadRecord>()
        val selection = if (sourceFilter != null) "source_id = ?" else null
        val args = if (sourceFilter != null) arrayOf(sourceFilter.dbKey) else null
        runCatching {
            db.query("UnifiedDownload", null, selection, args, null, null, "updated_at DESC").use { c ->
                while (c.moveToNext()) {
                    val sid = SourceId.fromKey(c.getString(c.getColumnIndexOrThrow("source_id")))
                    val gid = c.getString(c.getColumnIndexOrThrow("gallery_id"))
                    val token = c.getString(c.getColumnIndexOrThrow("token"))
                    val cid = c.getString(c.getColumnIndexOrThrow("chapter_id"))
                    result.add(
                        UnifiedDownloadRecord(
                            key = GalleryKey(sid, gid, token, cid),
                            chapterTitle = c.getString(c.getColumnIndexOrThrow("chapter_title")),
                            title = c.getString(c.getColumnIndexOrThrow("title")),
                            coverUrl = c.getString(c.getColumnIndexOrThrow("cover_url")),
                            dirPath = c.getString(c.getColumnIndexOrThrow("dir_path")),
                            pageCount = c.getInt(c.getColumnIndexOrThrow("page_count")),
                            generation = c.getString(c.getColumnIndexOrThrow("generation")),
                            downloadedCount = c.getInt(c.getColumnIndexOrThrow("downloaded_count")),
                            status = c.getInt(c.getColumnIndexOrThrow("status")),
                            updatedAt = c.getLong(c.getColumnIndexOrThrow("updated_at"))
                        )
                    )
                }
            }
        }
        return result
    }

    fun getDownloadsForGallery(sourceId: SourceId, galleryId: String): List<UnifiedDownloadRecord> {
        val db = dbOrNull() ?: return emptyList()
        val result = ArrayList<UnifiedDownloadRecord>()
        runCatching {
            db.query(
                "UnifiedDownload",
                null,
                "source_id = ? AND gallery_id = ?",
                arrayOf(sourceId.dbKey, galleryId),
                null,
                null,
                "updated_at DESC"
            ).use { c ->
                while (c.moveToNext()) {
                    val token = c.getString(c.getColumnIndexOrThrow("token"))
                    val cid = c.getString(c.getColumnIndexOrThrow("chapter_id"))
                    result.add(
                        UnifiedDownloadRecord(
                            key = GalleryKey(sourceId, galleryId, token, cid),
                            chapterTitle = c.getString(c.getColumnIndexOrThrow("chapter_title")),
                            title = c.getString(c.getColumnIndexOrThrow("title")),
                            coverUrl = c.getString(c.getColumnIndexOrThrow("cover_url")),
                            dirPath = c.getString(c.getColumnIndexOrThrow("dir_path")),
                            pageCount = c.getInt(c.getColumnIndexOrThrow("page_count")),
                            generation = c.getString(c.getColumnIndexOrThrow("generation")),
                            downloadedCount = c.getInt(c.getColumnIndexOrThrow("downloaded_count")),
                            status = c.getInt(c.getColumnIndexOrThrow("status")),
                            updatedAt = c.getLong(c.getColumnIndexOrThrow("updated_at"))
                        )
                    )
                }
            }
        }
        return result
    }

    fun findDownload(key: GalleryKey): UnifiedDownloadRecord? {
        val db = dbOrNull() ?: return null
        return runCatching {
            db.query(
                "UnifiedDownload",
                null,
                "source_id = ? AND gallery_id = ? AND chapter_id = ?",
                arrayOf(key.sourceId.dbKey, key.galleryId, key.chapterId),
                null,
                null,
                null,
                "1"
            ).use { c ->
                if (!c.moveToFirst()) return@use null
                UnifiedDownloadRecord(
                    key = key,
                    chapterTitle = c.getString(c.getColumnIndexOrThrow("chapter_title")),
                    title = c.getString(c.getColumnIndexOrThrow("title")),
                    coverUrl = c.getString(c.getColumnIndexOrThrow("cover_url")),
                    dirPath = c.getString(c.getColumnIndexOrThrow("dir_path")),
                    pageCount = c.getInt(c.getColumnIndexOrThrow("page_count")),
                    generation = c.getString(c.getColumnIndexOrThrow("generation")),
                    downloadedCount = c.getInt(c.getColumnIndexOrThrow("downloaded_count")),
                    status = c.getInt(c.getColumnIndexOrThrow("status")),
                    updatedAt = c.getLong(c.getColumnIndexOrThrow("updated_at"))
                )
            }
        }.getOrNull()
    }
    // endregion

    // region Search History
    fun addSearchHistory(sourceId: SourceId, query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        val db = dbOrNull() ?: return
        val cv = ContentValues().apply {
            put("source_id", sourceId.dbKey)
            put("query", trimmed)
            put("time", System.currentTimeMillis())
        }
        runCatching {
            db.insertWithOnConflict("UnifiedSearchHistory", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            db.execSQL(
                "DELETE FROM UnifiedSearchHistory WHERE source_id = ? AND rowid NOT IN (" +
                    "SELECT rowid FROM UnifiedSearchHistory WHERE source_id = ? ORDER BY time DESC LIMIT 100)",
                arrayOf(sourceId.dbKey, sourceId.dbKey)
            )
        }
    }

    fun getSearchHistory(sourceId: SourceId, limit: Int = 20): List<String> {
        val db = dbOrNull() ?: return emptyList()
        val list = ArrayList<String>()
        runCatching {
            db.query(
                "UnifiedSearchHistory",
                arrayOf("query"),
                "source_id = ?",
                arrayOf(sourceId.dbKey),
                null,
                null,
                "time DESC",
                limit.toString()
            ).use { c ->
                while (c.moveToNext()) list.add(c.getString(0))
            }
        }
        return list
    }

    fun removeSearchHistory(sourceId: SourceId, query: String) {
        val db = dbOrNull() ?: return
        runCatching {
            db.delete("UnifiedSearchHistory", "source_id = ? AND query = ?", arrayOf(sourceId.dbKey, query))
        }
    }

    fun clearSearchHistory(sourceId: SourceId) {
        val db = dbOrNull() ?: return
        runCatching {
            db.delete("UnifiedSearchHistory", "source_id = ?", arrayOf(sourceId.dbKey))
        }
    }
    // endregion
}
