package com.maxwai.nclientv3.settings

import android.content.Context
import com.maxwai.nclientv3.api.SimpleGallery
import com.maxwai.nclientv3.api.components.Gallery
import com.maxwai.nclientv3.api.components.GenericGallery
import com.maxwai.nclientv3.api.enums.Language
import com.maxwai.nclientv3.async.database.Queries
import com.maxwai.nclientv3.utility.LogUtility
import com.maxwai.nclientv3.utility.Utility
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
    private val _syncVersion = MutableStateFlow(0)
    val syncVersion: StateFlow<Int> = _syncVersion.asStateFlow()

    private val _stateOverrides = MutableStateFlow<Map<Int, Boolean>>(emptyMap())
    val stateOverrides: StateFlow<Map<Int, Boolean>> = _stateOverrides.asStateFlow()

    fun notifyChanged() {
        _syncVersion.update { it + 1 }
    }

    fun resolvedFavoriteState(galleryId: Int, serverFlag: Boolean): Boolean {
        return _stateOverrides.value[galleryId] ?: serverFlag
    }

    fun recordKnownState(galleryId: Int, favorited: Boolean) {
        if (galleryId <= 0) return
        _stateOverrides.update { it + (galleryId to favorited) }
    }

    fun clearSessionOverrides() {
        _stateOverrides.value = emptyMap()
        notifyChanged()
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
                val body = resp.body?.string().orEmpty()
                val actualFav = runCatching {
                    JSONObject(body).optBoolean("favorited", favorited)
                }.getOrElse { favorited }

                if (!actualFav) {
                    Queries.FavoriteFolderTable.removeGalleryFromAllFolders(galleryId)
                }
                _stateOverrides.update { it + (galleryId to actualFav) }
                notifyChanged()
                CloudFavoriteResult.Success(actualFav)
            }
        } catch (e: Exception) {
            LogUtility.e("Cloud favorite toggle failed for $galleryId", e)
            CloudFavoriteResult.NetworkError
        }
    }

    suspend fun syncCloudFavoriteState(context: Context, galleryId: Int): Boolean? = withContext(Dispatchers.IO) {
        if (!AuthStore.hasValidApiKey(context) || galleryId <= 0) return@withContext null
        try {
            val url = String.format(Locale.US, "%sgalleries/%d/favorite", Utility.getApiBaseUrl(), galleryId)
            val req = Request.Builder().url(url).build()
            Global.getClient(context).newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val fav = JSONObject(resp.body.string()).optBoolean("favorited", false)
                recordKnownState(galleryId, fav)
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
        if (id > 0) notifyChanged()
        id
    }

    suspend fun renameFolder(folderId: Long, name: String, color: Int): Boolean = withContext(Dispatchers.IO) {
        val ok = Queries.FavoriteFolderTable.renameFolder(folderId, name, color)
        if (ok) notifyChanged()
        ok
    }

    suspend fun deleteFolder(folderId: Long) = withContext(Dispatchers.IO) {
        Queries.FavoriteFolderTable.deleteFolder(folderId)
        notifyChanged()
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
        notifyChanged()
    }

    suspend fun refreshFolderSnapshots(items: List<SimpleGallery>) = withContext(Dispatchers.IO) {
        items.forEach { sg ->
            Queries.FavoriteFolderTable.refreshGallerySnapshot(
                sg.id,
                sg.title,
                sg.mediaId,
                sg.thumbnail?.toString().orEmpty(),
                sg.language.ordinal
            )
        }
    }

    suspend fun getFolderGalleries(folderId: Long): List<SimpleGallery> = withContext(Dispatchers.IO) {
        Queries.FavoriteFolderTable.getFolderGalleries(folderId)
    }
}
