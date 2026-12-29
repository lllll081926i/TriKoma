package com.trikoma.app.settings

import android.content.Context
import com.trikoma.app.api.SimpleGallery
import com.trikoma.app.api.components.Gallery
import com.trikoma.app.api.components.GenericGallery
import com.trikoma.app.api.enums.Language
import com.trikoma.app.async.database.Queries
import com.trikoma.app.utility.LogUtility
import com.trikoma.app.utility.Utility
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.Request
import okhttp3.RequestBody
import org.json.JSONObject
import java.util.Locale

data class GallerySnapshot(
    val id: Int,
    val title: String,
    val mediaId: Int,
    val thumbnailUrl: String,
    val languageOrdinal: Int
)

sealed interface CloudFavoriteResult {
    data class Success(val favorited: Boolean) : CloudFavoriteResult
    data object NotLoggedIn : CloudFavoriteResult
    data class HttpError(val code: Int) : CloudFavoriteResult
    data object NetworkError : CloudFavoriteResult
}

/**
 * 统一管理云端收藏 API（/api/v2/galleries/{id}/favorite、/api/v2/favorites/random）
 * 以及本地自定义收藏夹文件夹映射与跨页面状态同步。
 */
object CloudFavoritesStore {
    private const val MAX_OVERRIDE_ENTRIES = 2000

    private val _syncVersion = MutableStateFlow(0)
    val syncVersion: StateFlow<Int> = _syncVersion.asStateFlow()

    // Separate local folder mutation counter so folder edits never wipe cloud favorites pagination!
    private val _folderSyncVersion = MutableStateFlow(0)
    val folderSyncVersion: StateFlow<Int> = _folderSyncVersion.asStateFlow()

    private val _stateOverrides = MutableStateFlow<Map<Int, Boolean>>(emptyMap())
    val stateOverrides: StateFlow<Map<Int, Boolean>> = _stateOverrides.asStateFlow()

    fun notifyChanged() {
        _syncVersion.update { it + 1 }
    }

    fun notifyFoldersChanged() {
        _folderSyncVersion.update { it + 1 }
    }

    fun resolvedFavoriteState(galleryId: Int, serverFlag: Boolean): Boolean {
        return _stateOverrides.value[galleryId] ?: serverFlag
    }

    fun recordKnownState(galleryId: Int, favorited: Boolean) {
        if (galleryId <= 0) return
        _stateOverrides.update { current ->
            if (current[galleryId] == favorited) return@update current
            val next = LinkedHashMap<Int, Boolean>(current.size + 1)
            next.putAll(current)
            next[galleryId] = favorited
            trimOverrides(next)
            next
        }
    }

    /**
     * Batch records multiple known favorite states in ONE atomic StateFlow emission instead of N map copies.
     */
    fun recordKnownStates(ids: Collection<Int>, favorited: Boolean) {
        if (ids.isEmpty()) return
        _stateOverrides.update { current ->
            var changed = false
            for (id in ids) {
                if (id > 0 && current[id] != favorited) {
                    changed = true
                    break
                }
            }
            if (!changed) return@update current
            val next = LinkedHashMap<Int, Boolean>(current.size + ids.size)
            next.putAll(current)
            for (id in ids) {
                if (id > 0) next[id] = favorited
            }
            trimOverrides(next)
            next
        }
    }

    private fun trimOverrides(map: LinkedHashMap<Int, Boolean>) {
        if (map.size <= MAX_OVERRIDE_ENTRIES) return
        val it = map.entries.iterator()
        while (map.size > MAX_OVERRIDE_ENTRIES && it.hasNext()) {
            it.next()
            it.remove()
        }
    }

    fun clearSessionOverrides() {
        _stateOverrides.value = emptyMap()
        notifyChanged()
        notifyFoldersChanged()
    }

    fun extractSnapshot(gallery: GenericGallery): GallerySnapshot {
        return when (gallery) {
            is Gallery -> GallerySnapshot(
                id = gallery.id,
                title = gallery.title,
                mediaId = gallery.mediaId,
                thumbnailUrl = gallery.thumbnail?.toString().orEmpty(),
                languageOrdinal = gallery.language.ordinal
            )
            is SimpleGallery -> GallerySnapshot(
                id = gallery.id,
                title = gallery.title,
                mediaId = gallery.mediaId,
                thumbnailUrl = gallery.thumbnail?.toString().orEmpty(),
                languageOrdinal = gallery.language.ordinal
            )
            else -> GallerySnapshot(
                id = gallery.id,
                title = gallery.title,
                mediaId = 0,
                thumbnailUrl = "",
                languageOrdinal = Language.UNKNOWN.ordinal
            )
        }
    }

    suspend fun setCloudFavorite(
        context: Context,
        galleryId: Int,
        favorited: Boolean
    ): CloudFavoriteResult = withContext(Dispatchers.IO) {
        val generation = AuthStore.generation()
        if (!AuthStore.hasValidApiKey(context)) {
            return@withContext CloudFavoriteResult.NotLoggedIn
        }
        val url = String.format(Locale.US, "%sgalleries/%d/favorite", Utility.getApiBaseUrl(), galleryId)
        val method = if (favorited) "POST" else "DELETE"
        try {
            val req = Request.Builder()
                .url(url)
                .method(method, RequestBody.EMPTY)
                .build()
            Global.getClient(context).newCall(req).execute().use { resp ->
                if (resp.code == 401 || resp.code == 403) {
                    return@withContext CloudFavoriteResult.NotLoggedIn
                }
                if (!resp.isSuccessful) {
                    return@withContext CloudFavoriteResult.HttpError(resp.code)
                }
                val body = resp.body.string()
                val actualFav = runCatching {
                    JSONObject(body).optBoolean("favorited", favorited)
                }.getOrElse { favorited }

                if (generation != AuthStore.generation()) return@withContext CloudFavoriteResult.NotLoggedIn
                if (!actualFav) {
                    Queries.FavoriteFolderTable.removeGalleryFromAllFolders(galleryId)
                    notifyFoldersChanged()
                }
                synchronized(AuthStore::class.java) {
                    if (generation != AuthStore.generation()) return@withContext CloudFavoriteResult.NotLoggedIn
                    recordKnownState(galleryId, actualFav)
                    notifyChanged()
                }
                CloudFavoriteResult.Success(actualFav)
            }
        } catch (e: Exception) {
            LogUtility.e("Cloud favorite toggle failed for $galleryId", e)
            CloudFavoriteResult.NetworkError
        }
    }

    suspend fun syncCloudFavoriteState(context: Context, galleryId: Int): Boolean? = withContext(Dispatchers.IO) {
        val generation = AuthStore.generation()
        if (!AuthStore.hasValidApiKey(context) || galleryId <= 0) return@withContext null
        try {
            val url = String.format(Locale.US, "%sgalleries/%d/favorite", Utility.getApiBaseUrl(), galleryId)
            val req = Request.Builder().url(url).build()
            Global.getClient(context).newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val fav = JSONObject(resp.body.string()).optBoolean("favorited", false)
                synchronized(AuthStore::class.java) {
                    if (generation != AuthStore.generation()) return@withContext null
                    recordKnownState(galleryId, fav)
                }
                fav
            }
        } catch (e: Exception) {
            LogUtility.w("Failed to sync cloud favorite status for $galleryId", e)
            null
        }
    }

    suspend fun fetchRandomCloudFavoriteId(context: Context): Int? = withContext(Dispatchers.IO) {
        if (!AuthStore.hasValidApiKey(context)) return@withContext null
        try {
            val req = Request.Builder()
                .url("${Utility.getApiBaseUrl()}favorites/random")
                .build()
            Global.getClient(context).newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val json = JSONObject(resp.body.string())
                json.optInt("id", -1).takeIf { it > 0 }
            }
        } catch (e: Exception) {
            LogUtility.w("Failed to fetch random cloud favorite", e)
            null
        }
    }

    suspend fun getAllFolders(): List<Queries.FavoriteFolderTable.FolderRecord> = withContext(Dispatchers.IO) {
        Queries.FavoriteFolderTable.getAllFolders()
    }

    suspend fun createFolder(name: String, color: Int): Long = withContext(Dispatchers.IO) {
        val id = Queries.FavoriteFolderTable.createFolder(name, color)
        if (id > 0) notifyFoldersChanged()
        id
    }

    suspend fun renameFolder(folderId: Long, name: String, color: Int): Boolean = withContext(Dispatchers.IO) {
        val ok = Queries.FavoriteFolderTable.renameFolder(folderId, name, color)
        if (ok) notifyFoldersChanged()
        ok
    }

    suspend fun deleteFolder(folderId: Long) = withContext(Dispatchers.IO) {
        Queries.FavoriteFolderTable.deleteFolder(folderId)
        notifyFoldersChanged()
    }

    suspend fun getGalleryFolderIds(galleryId: Int): Set<Long> = withContext(Dispatchers.IO) {
        Queries.FavoriteFolderTable.getFolderIdsForGallery(galleryId).toSet()
    }

    suspend fun getAllGalleryFolderMap(): Map<Int, Set<Long>> = withContext(Dispatchers.IO) {
        Queries.FavoriteFolderTable.getAllGalleryFolderMap()
    }

    suspend fun setGalleryInFolder(
        snapshot: GallerySnapshot,
        folderId: Long,
        inFolder: Boolean
    ) = withContext(Dispatchers.IO) {
        Queries.FavoriteFolderTable.setGalleryInFolder(
            snapshot.id,
            folderId,
            inFolder,
            snapshot.title,
            snapshot.mediaId,
            snapshot.thumbnailUrl,
            snapshot.languageOrdinal
        )
        notifyFoldersChanged()
    }

    suspend fun refreshFolderSnapshots(items: List<SimpleGallery>) = withContext(Dispatchers.IO) {
        if (items.isNotEmpty()) {
            Queries.FavoriteFolderTable.refreshGallerySnapshotsBatch(items)
        }
    }

    suspend fun getFolderGalleries(folderId: Long): List<SimpleGallery> = withContext(Dispatchers.IO) {
        Queries.FavoriteFolderTable.getFolderGalleries(folderId)
    }
}
