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
import com.maxwai.nclientv3.ZoomActivity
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

        val cached = NavTransferCache.getGallery(transferKey)
        if (cached != null && cached !is SimpleGallery) {
            val cachedIsLocal = isLocal || cached is LocalGallery
            applyLoadedGallery(cached, cachedIsLocal)
            if (!cachedIsLocal && cached.id > 0 && AuthStore.hasValidApiKey(appContext)) {
                viewModelScope.launch {
                    val synced = CloudFavoritesStore.syncCloudFavoriteState(appContext, cached.id)
                    if (synced != null) {
                        _uiState.update { it.copy(isCloudFavorite = synced) }
                    }
                }
            }
            return
        }
        val simplePreview = cached as? SimpleGallery

        if (isLocal && !localFolderPath.isNullOrBlank()) {
            _uiState.update { it.copy(isLoading = true, error = null) }
            viewModelScope.launch(Dispatchers.IO) {
                val folder = File(localFolderPath)
                if (folder.isDirectory) {
                    val lg = LocalGallery(folder)
                    applyLoadedGallery(lg, true)
                } else {
                    _uiState.update { it.copy(isLoading = false, error = appContext.getString(R.string.no_entry_found)) }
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
        InspectorV3.galleryInspector(appContext, targetId, object : InspectorV3.DefaultInspectorResponse() {
            override fun onSuccess(galleries: MutableList<GenericGallery>) {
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
                val localFolder = Global.findGalleryFolder(appContext, targetId)
                if (localFolder != null) {
                    applyLoadedGallery(LocalGallery(localFolder), true)
                } else {
                    _uiState.update {
                        it.copy(isLoading = false, error = appContext.getString(R.string.unable_to_connect_to_the_site))
                    }
                }
            }
        }).start()
    }

    private fun parseGalleryIdFromUri(uri: Uri?): Int {
        val segments = uri?.pathSegments ?: return -1
        if (segments.size < 2) return -1
        return segments[1].toIntOrNull() ?: -1
    }

    fun applyLoadedGallery(gallery: GenericGallery, isLocal: Boolean) {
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

    fun switchToOnline() {
        val g = _uiState.value.gallery ?: return
        _uiState.update { it.copy(isLoading = true) }
        InspectorV3.galleryInspector(appContext, g.id, object : InspectorV3.DefaultInspectorResponse() {
            override fun onSuccess(galleries: MutableList<GenericGallery>) {
                val loaded = galleries.firstOrNull() as? Gallery
                if (loaded != null) {
                    applyLoadedGallery(loaded, false)
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                }
            }

            override fun onFailure(e: Exception) {
                super.onFailure(e)
                _uiState.update { it.copy(isLoading = false) }
            }
        }).start()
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun GalleryDetailScreen(
    viewModel: GalleryDetailViewModel,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onOpenTag: (Tag) -> Unit,
    onOpenRelatedGallery: (Gallery) -> Unit,
    onOpenRelatedLocal: (File) -> Unit,
    onOpenComments: (Int) -> Unit,
    onOpenApiKey: () -> Unit = {},
    onOpenReader: ((GenericGallery, GalleryFolder?, Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val cloudSyncVersion by CloudFavoritesStore.syncVersion.collectAsState()
    val authVersion by AuthStateStore.authVersion.collectAsState()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val configuration = LocalConfiguration.current
    val scope = rememberCoroutineScope()
    val gallery = state.gallery
    val preview = state.previewSimple
    val displayKey = gallery?.id ?: preview?.id ?: -1
    val dateFormatter = remember(context) { DateFormat.getDateFormat(context) }
    val timeFormatter = remember(context) { DateFormat.getTimeFormat(context) }
    var tagsExpanded by rememberSaveable(displayKey) { mutableStateOf(false) }
    var titleExpanded by rememberSaveable(displayKey) { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val gridState = rememberLazyGridState()

    val pageAngles = remember { mutableStateMapOf<Int, Int>() }
    var showDownloadSheet by remember { mutableStateOf(false) }
    var pendingDownloadRange by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var showStatusSheet by remember { mutableStateOf(false) }
    var showFolderPickerSheet by remember { mutableStateOf(false) }
    var showCreateStatusDialog by remember { mutableStateOf(false) }
    var pageOptionTarget by remember { mutableStateOf<Int?>(null) }
    var shareCaptionPage by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(cloudSyncVersion, authVersion) {
        viewModel.refreshMeta()
    }

    val requestStorageThenDownload = rememberStoragePermissionRequester {
        showDownloadSheet = true
    }
    val requestNotificationThenStartDownload = rememberNotificationPermissionRequester { _ ->
        val range = pendingDownloadRange
        pendingDownloadRange = null
        val targetGallery = state.gallery as? Gallery
        if (range != null && targetGallery != null) {
            DownloadGalleryV2.downloadRange(context, targetGallery, range.first, range.second)
            scope.launch {
                snackbarHostState.showSnackbar(context.getString(R.string.downloading_format, targetGallery.title))
            }
        }
    }

    val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val isWidePane = configuration.screenWidthDp >= 720
    val isUltraWide = configuration.screenWidthDp >= 1024

    fun launchReader(pageOneBased: Int) {
        if (gallery == null) return
        if (!gallery.isLocal && Global.getDownloadPolicy() == Global.DataUsageType.NONE) {
            scope.launch {
                snackbarHostState.showSnackbar(context.getString(R.string.enable_network_to_continue))
            }
            return
        }
        val safePage = pageOneBased.coerceAtLeast(1)
        if (onOpenReader != null) {
            onOpenReader(gallery, state.directory, safePage)
        } else {
            val intent = Intent(context, ZoomActivity::class.java).apply {
                putExtra("${context.packageName}.GALLERY", gallery)
                putExtra("${context.packageName}.DIRECTORY", state.directory)
                putExtra("${context.packageName}.PAGE", safePage)
            }
            context.startActivity(intent)
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = {
                    Text(
                        text = gallery?.title ?: preview?.title ?: stringResource(R.string.title_activity_gallery),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.prev))
                        }
                    }
                },
                actions = {
                    if (gallery != null && gallery.isValid) {
                        WithTooltip(stringResource(R.string.change_view)) {
                            IconButton(onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.cycleColumns()
                            }) {
                                AnimatedContent(
                                    targetState = state.columnCount,
                                    transitionSpec = {
                                        (scaleIn(NClientMotion.expressiveSpring()) + fadeIn(NClientMotion.quickTween())) togetherWith
                                            (scaleOut() + fadeOut(NClientMotion.quickTween()))
                                    },
                                    label = "detailColCount"
                                ) { cols ->
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.GridView, contentDescription = stringResource(R.string.change_view))
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .size(14.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = cols.toString(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        WithTooltip(stringResource(R.string.share)) {
                            IconButton(onClick = { Global.shareGallery(context, gallery) }) {
                                Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.share))
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        val hasDisplayTarget = gallery != null || preview != null
        when {
            state.isLoading && !hasDisplayTarget -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            state.error != null && gallery == null -> {
                EmptyStateView(
                    title = state.error!!,
                    actionLabel = stringResource(R.string.retry),
                    onAction = { viewModel.retryLoad() },
                    modifier = Modifier.padding(innerPadding)
                )
            }
            hasDisplayTarget -> {
                val displayId = gallery?.id ?: preview!!.id
                val displayTitle = gallery?.title ?: preview!!.title
                val displayLanguage = (gallery as? Gallery)?.language ?: preview?.language ?: Language.UNKNOWN
                val data = gallery?.galleryData
                val isValidOnline = gallery != null && gallery.isValid && !state.isLocal

                val infoAndTagsSection: @Composable (Modifier) -> Unit = { secMod ->
                    val tagTypes = listOf(
                        TagType.ARTIST to R.string.tag_artist_gallery,
                        TagType.GROUP to R.string.tag_group_gallery,
                        TagType.PARODY to R.string.tag_parody_gallery,
                        TagType.CHARACTER to R.string.tag_character_gallery,
                        TagType.LANGUAGE to R.string.tag_language_gallery,
                        TagType.CATEGORY to R.string.tag_category_gallery,
                        TagType.TAG to R.string.tag_tag_gallery
                    )
                    val tagsObj = data?.tags ?: preview?.tagList
                    val orderedPairs = remember(tagsObj) {
                        if (tagsObj == null) emptyList()
                        else buildList {
                            tagTypes.forEach { (type, titleRes) ->
                                val list = tagsObj.retrieveForType(type)
                                if (!list.isNullOrEmpty()) add(Triple(type, titleRes, list))
                            }
                        }
                    }

                    ElevatedCard(
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        modifier = secMod
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize(NClientMotion.snappySpring())
                                .padding(horizontal = MdSpacing.sm, vertical = MdSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Top row: identical 92dp cover & layout from preview frame 0 -> loaded!
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm),
                                verticalAlignment = Alignment.Top
                            ) {
                                val coverModel: Any? = when {
                                    state.directory?.getPage(1) != null -> state.directory?.getPage(1)
                                    gallery is Gallery -> gallery.thumbnail ?: gallery.cover
                                    preview != null -> preview.thumbnail
                                    else -> R.drawable.ic_logo
                                }
                                GlideAsyncImage(
                                    model = coverModel,
                                    contentDescription = displayTitle,
                                    maxSizePx = 480,
                                    modifier = Modifier
                                        .width(92.dp)
                                        .aspectRatio(0.72f)
                                        .sharedGalleryCover(
                                            galleryId = displayId,
                                            clipShape = MaterialTheme.shapes.medium
                                        )
                                        .clip(MaterialTheme.shapes.medium)
                                        .clickable(enabled = gallery != null) { launchReader(1) }
                                )

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = displayTitle,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = if (titleExpanded) Int.MAX_VALUE else 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.combinedClickable(
                                            onClick = { titleExpanded = !titleExpanded },
                                            onLongClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                CopyToClipboardActivity.copyTextToClipboard(context, displayTitle)
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(context.getString(R.string.title_copied_to_clipboard))
                                                }
                                            }
                                        )
                                    )

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (displayId > 0 && displayId != SpecialTagIds.INVALID_ID.toInt()) {
                                            DetailMetaPill(
                                                text = "#$displayId",
                                                leadingIcon = Icons.Rounded.ContentCopy,
                                                onClick = {
                                                    CopyToClipboardActivity.copyTextToClipboard(context, displayId.toString())
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(context.getString(R.string.id_copied_to_clipboard))
                                                    }
                                                }
                                            )
                                        }
                                        val localizedStatus = if (state.statusName == StatusManager.DEFAULT_STATUS) {
                                            stringResource(R.string.status_none)
                                        } else state.statusName
                                        DetailMetaPill(
                                            text = localizedStatus,
                                            badgeColor = if (state.statusColor != 0) Color(state.statusColor or 0xFF000000.toInt()) else null,
                                            leadingIcon = if (state.statusColor == 0) Icons.AutoMirrored.Rounded.Label else null,
                                            onClick = { if (gallery != null) showStatusSheet = true }
                                        )
                                        if (state.assignedFolders.isNotEmpty()) {
                                            val firstFolder = state.assignedFolders.first()
                                            val folderLabel = if (state.assignedFolders.size == 1) {
                                                firstFolder.name
                                            } else {
                                                "${firstFolder.name} +${state.assignedFolders.size - 1}"
                                            }
                                            DetailMetaPill(
                                                text = folderLabel,
                                                badgeColor = Color(firstFolder.color or 0xFF000000.toInt()),
                                                onClick = { if (isValidOnline) showFolderPickerSheet = true }
                                            )
                                        }
                                        val flag = Global.getLanguageFlag(displayLanguage)
                                        if (flag.isNotEmpty()) {
                                            DetailMetaPill(text = flag, onClick = {})
                                        }
                                    }

                                    if (data != null) {
                                        Text(
                                            text = stringResource(R.string.page_count_format, data.pageCount) +
                                                " · " +
                                                stringResource(R.string.favorite_count_format, data.favoriteCount),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.upload_date_format,
                                                dateFormatter.format(data.uploadDate),
                                                timeFormatter.format(data.uploadDate)
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.55f)
                                                .height(14.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        )
                                    }
                                }
                            }

                            // Compact Action Row (reserved height from frame 0 so card never snaps)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        launchReader(if (state.resumePage > 0) state.resumePage else 1)
                                    },
                                    enabled = gallery != null,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (state.resumePage > 0) stringResource(R.string.resume_from_page, state.resumePage)
                                        else stringResource(R.string.action_read),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }

                                if (isValidOnline) {
                                    val favScale by animateFloatAsState(
                                        targetValue = if (state.isCloudFavorite) 1.12f else 1f,
                                        animationSpec = NClientMotion.snappySpring(),
                                        label = "favScale"
                                    )
                                    FilledTonalIconButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.toggleCloudFavorite(
                                                onNotLoggedIn = {
                                                    scope.launch {
                                                        val res = snackbarHostState.showSnackbar(
                                                            message = context.getString(R.string.login_required_online_fav),
                                                            actionLabel = context.getString(R.string.sign_in_now)
                                                        )
                                                        if (res == SnackbarResult.ActionPerformed) {
                                                            onOpenApiKey()
                                                        }
                                                    }
                                                },
                                                onAdded = {
                                                    scope.launch {
                                                        val res = snackbarHostState.showSnackbar(
                                                            message = context.getString(R.string.added_to_cloud_favorites),
                                                            actionLabel = context.getString(R.string.fav_folder_organize)
                                                        )
                                                        if (res == SnackbarResult.ActionPerformed) {
                                                            showFolderPickerSheet = true
                                                        }
                                                    }
                                                },
                                                onRemoved = {
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(context.getString(R.string.removed_from_cloud_favorites))
                                                    }
                                                },
                                                onError = {
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(context.getString(R.string.failed))
                                                    }
                                                }
                                            )
                                        },
                                        modifier = Modifier
                                            .size(38.dp)
                                            .graphicsLayer { scaleX = favScale; scaleY = favScale }
                                    ) {
                                        Icon(
                                            imageVector = if (state.isCloudFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = stringResource(R.string.online_favorites),
                                            tint = if (state.isCloudFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    FilledTonalIconButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            showFolderPickerSheet = true
                                        },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (state.assignedFolders.isNotEmpty()) Icons.Rounded.Folder else Icons.Rounded.CreateNewFolder,
                                            contentDescription = stringResource(R.string.fav_folder_select_title),
                                            tint = if (state.assignedFolders.isNotEmpty()) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    FilledTonalIconButton(
                                        onClick = { requestStorageThenDownload() },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = stringResource(R.string.download_gallery), modifier = Modifier.size(18.dp))
                                    }

                                    FilledTonalIconButton(
                                        onClick = { onOpenComments(displayId) },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Comment, contentDescription = stringResource(R.string.comments), modifier = Modifier.size(18.dp))
                                    }
                                } else if (gallery != null && state.isLocal && gallery.isValid) {
                                    FilledTonalButton(
                                        onClick = { viewModel.switchToOnline() },
                                        modifier = Modifier.height(38.dp)
                                    ) {
                                        Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(stringResource(R.string.go_online), style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }

                            // Unified Tags section right inside the same card!
                            if (orderedPairs.isNotEmpty()) {
                                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                                val totalTagCount = orderedPairs.sumOf { it.third.size }
                                val collapsedLimit = 10

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateContentSize(NClientMotion.snappySpring()),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    var remainingQuota = if (tagsExpanded) Int.MAX_VALUE else collapsedLimit
                                    var hiddenTagCount = 0

                                    orderedPairs.forEach { (_, titleRes, list) ->
                                        if (remainingQuota <= 0) {
                                            hiddenTagCount += list.size
                                        } else {
                                            val showList = if (list.size <= remainingQuota) list else {
                                                hiddenTagCount += (list.size - remainingQuota)
                                                list.take(remainingQuota)
                                            }
                                            remainingQuota -= showList.size

                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(5.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                                ) {
                                                    Text(
                                                        text = stringResource(titleRes),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                                showList.forEach { tag ->
                                                    val displayName = if (!tagsExpanded && tag.name.length > 22) {
                                                        tag.name.take(20) + "…"
                                                    } else tag.name
                                                    Surface(
                                                        shape = RoundedCornerShape(5.dp),
                                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(5.dp))
                                                            .combinedClickable(
                                                                onClick = { onOpenTag(tag) },
                                                                onLongClick = {
                                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                    CopyToClipboardActivity.copyTextToClipboard(context, tag.name)
                                                                    scope.launch {
                                                                        snackbarHostState.showSnackbar(context.getString(R.string.copied_to_clipboard))
                                                                    }
                                                                }
                                                            )
                                                    ) {
                                                        Text(
                                                            text = displayName,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                            maxLines = 1,
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (totalTagCount > collapsedLimit) {
                                        Surface(
                                            onClick = { tagsExpanded = !tagsExpanded },
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            modifier = Modifier.align(Alignment.End)
                                        ) {
                                            Text(
                                                text = if (tagsExpanded) stringResource(R.string.collapse_tags)
                                                else stringResource(R.string.more_tags_format, hiddenTagCount),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                val pagesAndRelatedSection: @Composable (Modifier, PaddingValues) -> Unit = { gridMod, contentPadding ->
                    val pageCols = when {
                        isUltraWide -> maxOf(state.columnCount, if (isLandscape) 4 else 3)
                        isWidePane -> maxOf(state.columnCount, if (isLandscape) 3 else 2)
                        else -> state.columnCount
                    }
                    val relatedList = if (gallery != null && !gallery.isLocal && gallery is Gallery && gallery.isRelatedLoaded) {
                        gallery.related.orEmpty()
                    } else emptyList()

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(pageCols),
                        state = gridState,
                        contentPadding = contentPadding,
                        horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(MdSpacing.xs),
                        modifier = gridMod
                    ) {
                        if (!isWidePane) {
                            item(
                                span = { GridItemSpan(maxLineSpan) },
                                key = "header_info",
                                contentType = "header_info"
                            ) {
                                infoAndTagsSection(Modifier.fillMaxWidth().padding(bottom = MdSpacing.sm))
                            }
                        }

                        if (gallery == null) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "loading_bar") {
                                androidx.compose.material3.LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = MdSpacing.xs)
                                )
                            }
                            items(pageCols * 3, contentType = { "skeleton_page" }) {
                                com.maxwai.nclientv3.ui.components.ShimmerPlaceholder(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(if (pageCols == 1) 0.72f else 0.75f)
                                        .clip(MaterialTheme.shapes.medium)
                                )
                            }
                        } else {
                            items(
                                count = gallery.pageCount,
                                key = { idx -> "page_${gallery.id}_$idx" },
                                contentType = { "gallery_page" }
                            ) { zeroIndex ->
                                val oneBased = zeroIndex + 1
                                val angle = pageAngles[oneBased] ?: 0
                                val localFile = state.directory?.getPage(oneBased)
                                val model: Any? = when {
                                    localFile != null -> localFile
                                    gallery is Gallery -> gallery.getLowPage(zeroIndex)
                                    else -> R.drawable.ic_logo
                                }
                                Card(
                                    shape = MaterialTheme.shapes.medium,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.medium)
                                        .combinedClickable(
                                            onClick = { launchReader(oneBased) },
                                            onLongClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                pageOptionTarget = oneBased
                                            }
                                        )
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(if (pageCols == 1) 0.72f else 0.75f)
                                    ) {
                                        GlideAsyncImage(
                                            model = model,
                                            contentDescription = "Page $oneBased",
                                            rotationDegrees = angle,
                                            maxSizePx = if (pageCols == 1) 540 else 320,
                                            contentScale = if (pageCols == 1) ContentScale.Fit else ContentScale.Crop,
                                            allowErrorRetry = true,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = Color.Black.copy(alpha = 0.65f),
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(6.dp)
                                        ) {
                                            Text(
                                                text = "$oneBased",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (relatedList.isNotEmpty()) {
                            item(
                                span = { GridItemSpan(maxLineSpan) },
                                key = "related_header",
                                contentType = "related_header"
                            ) {
                                Text(
                                    text = stringResource(R.string.related),
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.padding(top = MdSpacing.md, bottom = MdSpacing.xs)
                                )
                            }
                            item(
                                span = { GridItemSpan(maxLineSpan) },
                                key = "related_carousel",
                                contentType = "related_carousel"
                            ) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm),
                                    contentPadding = PaddingValues(vertical = MdSpacing.xs)
                                ) {
                                    items(
                                        items = relatedList,
                                        key = { it.id },
                                        contentType = { "related_card" }
                                    ) { related ->
                                        GalleryCard(
                                            title = related.title,
                                            thumbnailModel = related.thumbnail,
                                            language = related.language,
                                            showLanguageBadge = true,
                                            onClick = {
                                                InspectorV3.galleryInspector(
                                                    context,
                                                    related.id,
                                                    object : InspectorV3.DefaultInspectorResponse() {
                                                        override fun onSuccess(galleries: MutableList<GenericGallery>) {
                                                            val loaded = galleries.firstOrNull() as? Gallery ?: return
                                                            scope.launch(Dispatchers.Main) { onOpenRelatedGallery(loaded) }
                                                        }

                                                        override fun onFailure(e: Exception) {
                                                            val folder = Global.findGalleryFolder(context, related.id)
                                                            scope.launch(Dispatchers.Main) {
                                                                if (folder != null) {
                                                                    onOpenRelatedLocal(folder)
                                                                } else {
                                                                    snackbarHostState.showSnackbar(
                                                                        context.getString(R.string.unable_to_connect_to_the_site)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                ).start()
                                            },
                                            modifier = Modifier.width(156.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (isWidePane) {
                    val leftWeight = if (isUltraWide) 0.34f else if (isLandscape) 0.38f else 0.42f
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = innerPadding.calculateTopPadding())
                            .padding(horizontal = MdSpacing.md),
                        horizontalArrangement = Arrangement.spacedBy(MdSpacing.md)
                    ) {
                        infoAndTagsSection(
                            Modifier
                                .weight(leftWeight)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(top = MdSpacing.sm, bottom = innerPadding.calculateBottomPadding() + MdSpacing.md)
                        )
                        pagesAndRelatedSection(
                            Modifier
                                .weight(1f - leftWeight)
                                .fillMaxHeight(),
                            PaddingValues(
                                top = MdSpacing.sm,
                                bottom = innerPadding.calculateBottomPadding() + MdSpacing.md
                            )
                        )
                    }
                } else {
                    pagesAndRelatedSection(
                        Modifier
                            .fillMaxSize()
                            .padding(top = innerPadding.calculateTopPadding()),
                        PaddingValues(
                            start = MdSpacing.sm,
                            end = MdSpacing.sm,
                            top = MdSpacing.sm,
                            bottom = innerPadding.calculateBottomPadding() + MdSpacing.lg
                        )
                    )
                }
            }
        }
    }

    if (showDownloadSheet && gallery is Gallery) {
        DownloadRangeBottomSheet(
            totalPages = gallery.pageCount,
            onConfirmRange = { startZero, endZero ->
                showDownloadSheet = false
                pendingDownloadRange = startZero to endZero
                requestNotificationThenStartDownload()
            },
            onDismiss = { showDownloadSheet = false }
        )
    }

    if (showFolderPickerSheet && gallery != null && !state.isLocal && gallery.isValid) {
        FavoriteFolderPickerSheet(
            gallery = gallery,
            isCloudFavorited = state.isCloudFavorite,
            showRemoveCloudFavorite = state.isCloudFavorite,
            onCloudFavorited = { viewModel.refreshMeta() },
            onRequireLogin = {
                scope.launch {
                    val res = snackbarHostState.showSnackbar(
                        message = context.getString(R.string.login_required_online_fav),
                        actionLabel = context.getString(R.string.sign_in_now)
                    )
                    if (res == SnackbarResult.ActionPerformed) {
                        onOpenApiKey()
                    }
                }
            },
            onMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
            onDismiss = {
                showFolderPickerSheet = false
                viewModel.refreshMeta()
            }
        )
    }

    if (showStatusSheet) {
        val statusNames = remember(showStatusSheet) { StatusManager.getNames() }
        val options = buildList {
            add(Md3SheetChoice("__remove__", stringResource(R.string.remove_status)))
            statusNames.forEach { name ->
                val statusColor = StatusManager.getByName(name)?.opaqueColor() ?: Color.Gray.toArgb()
                add(Md3SheetChoice(name, name, badgeColor = Color(statusColor)))
            }
        }
        val selectedKey = if (state.statusName == StatusManager.DEFAULT_STATUS) "__remove__" else state.statusName
        Md3ChoiceBottomSheet(
            title = stringResource(R.string.change_status_title),
            headerIcon = Icons.AutoMirrored.Rounded.Label,
            selectedValue = selectedKey,
            options = options,
            footerContent = {
                FilledTonalButton(
                    onClick = {
                        showStatusSheet = false
                        showCreateStatusDialog = true
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(MdSpacing.xs))
                    Text(stringResource(R.string.create_new_status))
                }
            },
            onSelect = { choice ->
                if (choice == "__remove__") viewModel.setStatus(null)
                else viewModel.setStatus(choice)
                showStatusSheet = false
            },
            onDismiss = { showStatusSheet = false }
        )
    }

    if (showCreateStatusDialog) {
        var newName by remember { mutableStateOf("") }
        var pickedColor by remember { mutableIntStateOf(0xFFE53935.toInt()) }
        var showColorPicker by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showCreateStatusDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    text = stringResource(R.string.create_new_status),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(MdSpacing.sm)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        singleLine = true,
                        shape = MaterialTheme.shapes.large,
                        label = { Text(stringResource(R.string.title)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    FilledTonalButton(
                        onClick = { showColorPicker = true },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(pickedColor),
                            modifier = Modifier.size(18.dp)
                        ) {}
                        Spacer(Modifier.width(MdSpacing.xs))
                        Text(stringResource(R.string.pick_color))
                    }
                }
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(50),
                    onClick = {
                        val trimmed = newName.trim()
                        when {
                            trimmed.length < 2 -> scope.launch {
                                snackbarHostState.showSnackbar(context.getString(R.string.name_too_short))
                            }
                            StatusManager.getByName(trimmed) != null -> scope.launch {
                                snackbarHostState.showSnackbar(context.getString(R.string.duplicated_name))
                            }
                            else -> {
                                viewModel.createAndAssignStatus(trimmed, pickedColor)
                                showCreateStatusDialog = false
                            }
                        }
                    }
                ) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                FilledTonalButton(
                    shape = RoundedCornerShape(50),
                    onClick = { showCreateStatusDialog = false }
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )

        if (showColorPicker) {
            Md3ColorPickerDialog(
                initialColor = pickedColor,
                onColorSelected = {
                    pickedColor = it
                    showColorPicker = false
                },
                onDismiss = { showColorPicker = false }
            )
        }
    }

    pageOptionTarget?.let { oneBased ->
        val pageActions = buildList {
            add(Md3SheetChoice("share", stringResource(R.string.share), icon = Icons.Rounded.Share))
            add(Md3SheetChoice("rotate", stringResource(R.string.rotate_image), icon = Icons.AutoMirrored.Rounded.RotateLeft))
            add(Md3SheetChoice("bookmark", stringResource(R.string.bookmark_here), icon = Icons.Rounded.Bookmark))
            if (Global.hasStoragePermission(context) && gallery != null) {
                add(Md3SheetChoice("save", stringResource(R.string.save_page), icon = Icons.Rounded.Save))
            }
        }
        Md3ChoiceBottomSheet(
            title = stringResource(R.string.page_format, oneBased, gallery?.pageCount ?: oneBased),
            selectedValue = null,
            options = pageActions,
            onSelect = { act ->
                pageOptionTarget = null
                when (act) {
                    "share" -> shareCaptionPage = oneBased
                    "rotate" -> pageAngles[oneBased] = ((pageAngles[oneBased] ?: 0) + 270) % 360
                    "bookmark" -> gallery?.let { g ->
                        scope.launch(Dispatchers.IO) {
                            Queries.ResumeTable.insert(g.id, oneBased)
                            withContext(Dispatchers.Main) { viewModel.refreshMeta() }
                        }
                    }
                    "save" -> if (gallery != null) {
                        val fileModel: Any? = state.directory?.getPage(oneBased)
                            ?: (gallery as? Gallery)?.getPageUrl(oneBased - 1)
                        if (fileModel != null) {
                            val appCtx = context.applicationContext
                            scope.launch {
                                val saved = withContext(Dispatchers.IO) {
                                    val rm = Glide.with(appCtx)
                                    val future = rm.asDrawable()
                                        .load(fileModel)
                                        .apply(com.bumptech.glide.request.RequestOptions().disallowHardwareConfig())
                                        .submit()
                                    try {
                                        val d = future.get()
                                        if (d != null) {
                                            val outFile = File(Global.SCREENFOLDER, "${gallery.id}-$oneBased.jpg")
                                            Utility.saveImage(d, outFile)
                                            true
                                        } else false
                                    } catch (e: Exception) {
                                        LogUtility.e("Error saving page", e)
                                        false
                                    } finally {
                                        runCatching { rm.clear(future) }
                                    }
                                }
                                if (saved) {
                                    snackbarHostState.showSnackbar(context.getString(R.string.save_page))
                                }
                            }
                        }
                    }
                }
            },
            onDismiss = { pageOptionTarget = null }
        )
    }

    shareCaptionPage?.let { oneBased ->
        fun sharePage(withCaption: Boolean) {
            val g = gallery
            shareCaptionPage = null
            if (g != null) {
                val fileModel: Any? = state.directory?.getPage(oneBased)
                    ?: (g as? Gallery)?.getPageUrl(oneBased - 1)
                if (fileModel != null) {
                    val appCtx = context.applicationContext
                    scope.launch(Dispatchers.IO) {
                        val rm = Glide.with(appCtx)
                        val future = rm.asDrawable()
                            .load(fileModel)
                            .apply(com.bumptech.glide.request.RequestOptions().disallowHardwareConfig())
                            .submit()
                        try {
                            val d = future.get()
                            if (d != null) {
                                Utility.sendImage(appCtx, d, if (withCaption) g.sharePageUrl(oneBased - 1) else null)
                            }
                        } catch (_: Exception) {
                        } finally {
                            runCatching { rm.clear(future) }
                        }
                    }
                }
            }
        }
        AlertDialog(
            onDismissRequest = { shareCaptionPage = null },
            icon = { Icon(Icons.Rounded.Share, contentDescription = null) },
            title = { Text(stringResource(R.string.send_with_title)) },
            text = { Text(stringResource(R.string.caption_send_with_title)) },
            confirmButton = {
                FilledTonalButton(onClick = { sharePage(true) }) {
                    Text(stringResource(R.string.yes))
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { sharePage(false) }) {
                        Text(stringResource(R.string.no))
                    }
                    TextButton(onClick = { shareCaptionPage = null }) {
                        Text(stringResource(android.R.string.cancel))
                    }
                }
            }
        )
    }
}

@Composable
private fun DetailMetaPill(
    text: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    badgeColor: Color? = null,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (badgeColor != null) {
                Surface(
                    shape = CircleShape,
                    color = badgeColor,
                    modifier = Modifier.size(8.dp)
                ) {}
            } else if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
