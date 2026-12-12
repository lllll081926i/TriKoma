package com.maxwai.nclientv3.ui.gallery

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.text.format.DateFormat
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.lifecycle.viewModelScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RotateLeft
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import com.bumptech.glide.Glide
import com.maxwai.nclientv3.CopyToClipboardActivity
import com.maxwai.nclientv3.R
import com.maxwai.nclientv3.api.InspectorV3
import com.maxwai.nclientv3.api.SimpleGallery
import com.maxwai.nclientv3.api.components.Gallery
import com.maxwai.nclientv3.api.components.GenericGallery
import com.maxwai.nclientv3.api.components.Tag
import com.maxwai.nclientv3.api.enums.Language
import com.maxwai.nclientv3.api.enums.SpecialTagIds
import com.maxwai.nclientv3.api.enums.TagType
import com.maxwai.nclientv3.api.local.LocalGallery
import com.maxwai.nclientv3.async.database.Queries
import com.maxwai.nclientv3.async.downloader.DownloadGalleryV2
import com.maxwai.nclientv3.components.status.StatusManager
import com.maxwai.nclientv3.files.GalleryFolder
import com.maxwai.nclientv3.settings.AuthStateStore
import com.maxwai.nclientv3.settings.AuthStore
import com.maxwai.nclientv3.settings.CloudFavoriteResult
import com.maxwai.nclientv3.settings.CloudFavoritesStore
import com.maxwai.nclientv3.settings.Global
import com.maxwai.nclientv3.ui.favorites.FavoriteFolderPickerSheet
import com.maxwai.nclientv3.ui.components.DownloadRangeBottomSheet
import com.maxwai.nclientv3.ui.components.EmptyStateView
import com.maxwai.nclientv3.ui.components.GalleryCard
import com.maxwai.nclientv3.ui.components.GlideAsyncImage
import com.maxwai.nclientv3.ui.components.Md3ChoiceBottomSheet
import com.maxwai.nclientv3.ui.components.Md3ColorPickerDialog
import com.maxwai.nclientv3.ui.components.Md3ConfirmDialog
import com.maxwai.nclientv3.ui.components.Md3SheetChoice
import com.maxwai.nclientv3.ui.components.WithTooltip
import com.maxwai.nclientv3.ui.components.rememberNotificationPermissionRequester
import com.maxwai.nclientv3.ui.components.rememberStoragePermissionRequester
import com.maxwai.nclientv3.ui.components.sharedGalleryCover
import com.maxwai.nclientv3.ui.navigation.NavTransferCache
import com.maxwai.nclientv3.ui.theme.MdSpacing
import com.maxwai.nclientv3.ui.theme.NClientMotion
import com.maxwai.nclientv3.utility.LogUtility
import com.maxwai.nclientv3.utility.Utility
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.Response
import java.io.File
import java.io.IOException
import java.util.Locale

data class GalleryDetailUiState(
    val gallery: GenericGallery? = null,
    val previewSimple: SimpleGallery? = null,
    val directory: GalleryFolder? = null,
    val isLocal: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
    val isCloudFavorite: Boolean = false,
    val assignedFolders: List<Queries.FavoriteFolderTable.FolderRecord> = emptyList(),
    val statusName: String = StatusManager.DEFAULT_STATUS,
    val statusColor: Int = 0,
    val resumePage: Int = -1,
    val columnCount: Int = Global.getColumnCount().coerceIn(1, 4)
)

class GalleryDetailViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val _uiState = MutableStateFlow(GalleryDetailUiState())
    val uiState: StateFlow<GalleryDetailUiState> = _uiState.asStateFlow()

    private var currentLoadedId: Int = -1
    private var currentLocalPath: String? = null
    private var activeInspector: InspectorV3? = null
    private var requestToken: Long = 0L

    override fun onCleared() {
        super.onCleared()
        activeInspector?.cancel()
        activeInspector?.initialize(null, null)
        activeInspector = null
    }

    fun load(
        galleryId: Int,
        isLocal: Boolean,
        localFolderPath: String?,
        transferKey: String?,
        deepLinkUri: Uri? = null
    ) {
        if (currentLoadedId == galleryId && currentLocalPath == localFolderPath && _uiState.value.gallery != null) {
            refreshMeta()
            return
        }
        currentLoadedId = galleryId
        currentLocalPath = localFolderPath
        activeInspector?.cancel()
        activeInspector?.initialize(null, null)
        activeInspector = null
        val token = ++requestToken

        val cached = NavTransferCache.getGallery(transferKey)
        if (cached != null && cached !is SimpleGallery) {
            val cachedIsLocal = isLocal || cached is LocalGallery
            applyLoadedGallery(cached, cachedIsLocal, syncCloudAfter = !cachedIsLocal)
            return
        }
        val simplePreview: SimpleGallery? = cached

        if (isLocal && !localFolderPath.isNullOrBlank()) {
            _uiState.update { it.copy(isLocal = true, isLoading = true, error = null) }
            viewModelScope.launch(Dispatchers.IO) {
                val folder = File(localFolderPath)
                if (folder.isDirectory) {
                    val lg = runCatching { LocalGallery(folder) }.getOrNull()
                    if (lg != null && lg.isValid) {
                        applyLoadedGallery(lg, true)
                    } else {
                        _uiState.update { it.copy(isLocal = true, isLoading = false, error = appContext.getString(R.string.no_entry_found)) }
                    }
                } else {
                    _uiState.update { it.copy(isLocal = true, isLoading = false, error = appContext.getString(R.string.no_entry_found)) }
                }
            }
            return
        }

        val targetId = if (galleryId > 0) galleryId else parseGalleryIdFromUri(deepLinkUri)
        if (targetId <= 0) {
            _uiState.update { it.copy(error = appContext.getString(R.string.no_entry_found), isLoading = false) }
            return
        }

        _uiState.update {
            it.copy(
                previewSimple = simplePreview,
                isLocal = false,
                isLoading = true,
                error = null
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            val previewStatus = Queries.StatusMangaTable.getStatus(targetId)
            val previewResume = Queries.ResumeTable.pageFromId(targetId)
            val previewFolders = loadAssignedFolders(targetId)
            val isPreviewCloudFav = CloudFavoritesStore.resolvedFavoriteState(targetId, false)
            _uiState.update {
                if (it.gallery != null) it
                else it.copy(
                    statusName = previewStatus.name,
                    statusColor = previewStatus.color,
                    resumePage = previewResume,
                    isCloudFavorite = isPreviewCloudFav,
                    assignedFolders = previewFolders
                )
            }
        }
        val insp = InspectorV3.galleryInspector(appContext, targetId, object : InspectorV3.DefaultInspectorResponse() {
            override fun onSuccess(galleries: MutableList<GenericGallery>) {
                if (token != requestToken) return
                val g = galleries.firstOrNull() as? Gallery
                if (g != null && g.isValid) {
                    CloudFavoritesStore.recordKnownState(g.id, g.isOnlineFavorite)
                    applyLoadedGallery(g, false)
                } else {
                    _uiState.update { it.copy(isLoading = false, error = appContext.getString(R.string.no_entry_found)) }
                }
            }

            override fun onFailure(e: Exception) {
                super.onFailure(e)
                if (token != requestToken) return
                val localFolder = Global.findGalleryFolder(appContext, targetId)
                if (localFolder != null) {
                    val lg = runCatching { LocalGallery(localFolder) }.getOrNull()
                    if (lg != null && lg.isValid) {
                        applyLoadedGallery(lg, true)
                        return
                    }
                }
                _uiState.update {
                    it.copy(isLoading = false, error = appContext.getString(R.string.unable_to_connect_to_the_site))
                }
            }
        })
        activeInspector = insp
        insp.start()
    }

    private fun parseGalleryIdFromUri(uri: Uri?): Int {
        val segments = uri?.pathSegments ?: return -1
        if (segments.size < 2) return -1
        return segments[1].toIntOrNull() ?: -1
    }

    fun applyLoadedGallery(gallery: GenericGallery, isLocal: Boolean, syncCloudAfter: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            if (!isLocal && gallery is Gallery && Global.isKeepHistory()) {
                Queries.HistoryTable.addGallery(gallery.toSimpleGallery())
            }
            val directory: GalleryFolder? = try {
                when {
                    gallery is LocalGallery -> gallery.galleryFolder
                    Global.hasStoragePermission(appContext) && gallery.id > 0 -> {
                        Global.findGalleryFolder(appContext, gallery.id)?.let { GalleryFolder(it) }
                    }
                    else -> null
                }
            } catch (_: IllegalArgumentException) {
                null
            }

            val status = Queries.StatusMangaTable.getStatus(gallery.id)
            val resume = Queries.ResumeTable.pageFromId(gallery.id)
            val serverFav = !isLocal && (gallery as? Gallery)?.isOnlineFavorite == true
            val isCloudFav = CloudFavoritesStore.resolvedFavoriteState(gallery.id, serverFav)
            val assignedFolders = loadAssignedFolders(gallery.id)
            _uiState.update {
                it.copy(
                    gallery = gallery,
                    previewSimple = null,
                    directory = directory,
                    isLocal = isLocal,
                    isLoading = false,
                    error = null,
                    isCloudFavorite = isCloudFav,
                    assignedFolders = assignedFolders,
                    statusName = status.name,
                    statusColor = status.color,
                    resumePage = resume
                )
            }
            if (syncCloudAfter && gallery.id > 0 && AuthStore.hasValidApiKey(appContext)) {
                val synced = CloudFavoritesStore.syncCloudFavoriteState(appContext, gallery.id)
                if (synced != null) {
                    _uiState.update { it.copy(isCloudFavorite = synced) }
                }
            }
        }
    }

    private fun loadAssignedFolders(galleryId: Int): List<Queries.FavoriteFolderTable.FolderRecord> {
        if (galleryId <= 0) return emptyList()
        val ids = Queries.FavoriteFolderTable.getFolderIdsForGallery(galleryId).toSet()
        if (ids.isEmpty()) return emptyList()
        return Queries.FavoriteFolderTable.getAllFolders().filter { it.id in ids }
    }

    fun refreshMeta() {
        val g = _uiState.value.gallery ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val status = Queries.StatusMangaTable.getStatus(g.id)
            val resume = Queries.ResumeTable.pageFromId(g.id)
            val serverFav = !_uiState.value.isLocal && (g as? Gallery)?.isOnlineFavorite == true
            val isCloudFav = CloudFavoritesStore.resolvedFavoriteState(g.id, serverFav)
            val assignedFolders = loadAssignedFolders(g.id)
            _uiState.update {
                it.copy(
                    isCloudFavorite = isCloudFav,
                    assignedFolders = assignedFolders,
                    statusName = status.name,
                    statusColor = status.color,
                    resumePage = resume
                )
            }
        }
    }

    fun toggleCloudFavorite(
        onNotLoggedIn: () -> Unit,
        onAdded: () -> Unit,
        onRemoved: () -> Unit,
        onError: () -> Unit
    ) {
        val g = _uiState.value.gallery ?: return
        val wasFav = _uiState.value.isCloudFavorite
        val targetFav = !wasFav
        _uiState.update { it.copy(isCloudFavorite = targetFav) }
        viewModelScope.launch {
            when (val res = CloudFavoritesStore.setCloudFavorite(appContext, g.id, targetFav)) {
                is CloudFavoriteResult.Success -> {
                    val folders = withContext(Dispatchers.IO) { loadAssignedFolders(g.id) }
                    _uiState.update { it.copy(isCloudFavorite = res.favorited, assignedFolders = folders) }
                    if (res.favorited) onAdded() else onRemoved()
                }
                CloudFavoriteResult.NotLoggedIn -> {
                    _uiState.update { it.copy(isCloudFavorite = wasFav) }
                    onNotLoggedIn()
                }
                else -> {
                    _uiState.update { it.copy(isCloudFavorite = wasFav) }
                    onError()
                }
            }
        }
    }

    fun cycleColumns() {
        val next = (_uiState.value.columnCount % 4) + 1
        Global.updateColumnCount(appContext, next)
        _uiState.update { it.copy(columnCount = next) }
    }

    fun setStatus(name: String?) {
        val g = _uiState.value.gallery ?: return
        if (name == null || name == StatusManager.DEFAULT_STATUS) {
            _uiState.update { it.copy(statusName = StatusManager.DEFAULT_STATUS, statusColor = 0) }
            viewModelScope.launch(Dispatchers.IO) { Queries.StatusMangaTable.remove(g.id) }
        } else {
            val status = StatusManager.getByName(name)
            _uiState.update {
                it.copy(statusName = name, statusColor = status?.color ?: 0)
            }
            viewModelScope.launch(Dispatchers.IO) { Queries.StatusMangaTable.insert(g, name) }
        }
    }

    fun createAndAssignStatus(name: String, color: Int) {
        val g = _uiState.value.gallery ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val status = StatusManager.add(name, color)
            Queries.StatusMangaTable.insert(g, status)
            _uiState.update { it.copy(statusName = status.name, statusColor = status.color) }
        }
    }

    fun switchToOnline(onError: (() -> Unit)? = null) {
        val g = _uiState.value.gallery ?: return
        activeInspector?.cancel()
        val token = ++requestToken
        _uiState.update { it.copy(isLoading = true) }
        val insp = InspectorV3.galleryInspector(appContext, g.id, object : InspectorV3.DefaultInspectorResponse() {
            override fun onSuccess(galleries: MutableList<GenericGallery>) {
                if (token != requestToken) return
                val loaded = galleries.firstOrNull() as? Gallery
                if (loaded != null && loaded.isValid) {
                    applyLoadedGallery(loaded, false)
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                    onError?.invoke()
                }
            }

            override fun onFailure(e: Exception) {
                super.onFailure(e)
                if (token != requestToken) return
                _uiState.update { it.copy(isLoading = false) }
                onError?.invoke()
            }
        })
        activeInspector = insp
        insp.start()
    }

    fun retryLoad() {
        val id = currentLoadedId
        val localPath = currentLocalPath
        currentLoadedId = -1
        currentLocalPath = null
        load(
            galleryId = id,
            isLocal = _uiState.value.isLocal,
            localFolderPath = localPath,
            transferKey = null,
            deepLinkUri = null
        )
    }
}
