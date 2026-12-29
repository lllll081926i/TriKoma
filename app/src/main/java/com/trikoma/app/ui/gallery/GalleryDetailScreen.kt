package com.trikoma.app.ui.gallery

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.text.format.DateFormat
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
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
import com.trikoma.app.ui.components.LocalPaneWidth
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import com.bumptech.glide.Glide
import com.trikoma.app.CopyToClipboardActivity
import com.trikoma.app.R
import com.trikoma.app.api.InspectorV3
import com.trikoma.app.api.SimpleGallery
import com.trikoma.app.api.components.Gallery
import com.trikoma.app.api.components.GenericGallery
import com.trikoma.app.api.components.Tag
import com.trikoma.app.api.enums.Language
import com.trikoma.app.api.enums.SpecialTagIds
import com.trikoma.app.api.enums.TagType
import com.trikoma.app.api.local.LocalGallery
import com.trikoma.app.async.database.Queries
import com.trikoma.app.async.downloader.DownloadGalleryV2
import com.trikoma.app.components.status.StatusManager
import com.trikoma.app.files.GalleryFolder
import com.trikoma.app.settings.AuthStateStore
import com.trikoma.app.settings.AuthStore
import com.trikoma.app.settings.CloudFavoriteResult
import com.trikoma.app.settings.CloudFavoritesStore
import com.trikoma.app.settings.Global
import com.trikoma.app.ui.favorites.FavoriteFolderPickerSheet
import com.trikoma.app.ui.components.DownloadRangeBottomSheet
import com.trikoma.app.ui.components.EmptyStateView
import com.trikoma.app.ui.components.GalleryCard
import com.trikoma.app.ui.components.GlideAsyncImage
import com.trikoma.app.ui.components.Md3ChoiceBottomSheet
import com.trikoma.app.ui.components.Md3ColorPickerDialog
import com.trikoma.app.ui.components.Md3ConfirmDialog
import com.trikoma.app.ui.components.tagNamespacePalette
import com.trikoma.app.ui.components.Md3SheetChoice
import com.trikoma.app.ui.components.WithTooltip
import com.trikoma.app.ui.components.rememberNotificationPermissionRequester
import com.trikoma.app.ui.components.rememberStoragePermissionRequester
import com.trikoma.app.ui.reader.saveNhPage
import com.trikoma.app.ui.components.sharedGalleryCover
import com.trikoma.app.ui.navigation.NavTransferCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.draw.blur
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.trikoma.app.ui.components.LiquidGlassIconButton
import com.trikoma.app.ui.theme.ExpressiveWavyProgressBar
import com.trikoma.app.ui.theme.LocalLiquidGlassBackdrop
import com.trikoma.app.ui.theme.MdSpacing
import com.trikoma.app.ui.theme.NClientMotion
import com.trikoma.app.ui.theme.bottomEdgeGlassScrimBrush
import com.trikoma.app.ui.theme.liquidGlassSurface
import com.trikoma.app.ui.theme.appHeaderSurface
import com.trikoma.app.utility.LogUtility
import com.trikoma.app.utility.Utility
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
    onOpenRelatedSimple: ((SimpleGallery) -> Unit)? = null,
    onOpenReader: ((GenericGallery, GalleryFolder?, Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val cloudSyncVersion by CloudFavoritesStore.syncVersion.collectAsState()
    val authVersion by AuthStateStore.authVersion.collectAsState()
    val context = LocalContext.current
    val resources = LocalResources.current
    val haptics = LocalHapticFeedback.current
    val paneWidth = LocalPaneWidth.current
    val scope = rememberCoroutineScope()
    val gallery = state.gallery
    val preview = state.previewSimple
    val displayKey = gallery?.id ?: preview?.id ?: -1
    val dateFormatter = remember(context) { DateFormat.getDateFormat(context) }
    val timeFormatter = remember(context) { DateFormat.getTimeFormat(context) }
    var tagsExpanded by rememberSaveable(displayKey) { mutableStateOf(false) }
    var titleExpanded by rememberSaveable(displayKey) { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val gridState = rememberLazyGridState()

    val pageAngles = remember(displayKey) { mutableStateMapOf<Int, Int>() }
    var showDownloadSheet by remember { mutableStateOf(false) }
    var pendingDownloadRange by rememberSaveable { mutableStateOf<IntArray?>(null) }
    var readyToDownload by rememberSaveable { mutableStateOf(false) }
    var showFolderPickerSheet by remember { mutableStateOf(false) }
    var pageOptionTarget by remember { mutableStateOf<Int?>(null) }
    var shareCaptionPage by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(cloudSyncVersion, authVersion) {
        viewModel.refreshMeta()
    }

    val requestStorageThenDownload = rememberStoragePermissionRequester {
        showDownloadSheet = true
    }
    val requestNotificationThenStartDownload = rememberNotificationPermissionRequester { _ ->
        readyToDownload = true
    }
    LaunchedEffect(readyToDownload, gallery?.id) {
        if (!readyToDownload) return@LaunchedEffect
        val range = pendingDownloadRange ?: return@LaunchedEffect
        val targetGallery = gallery as? Gallery ?: return@LaunchedEffect
        readyToDownload = false
        pendingDownloadRange = null
        scope.launch {
            withContext(Dispatchers.IO) {
                DownloadGalleryV2.downloadRange(context.applicationContext, targetGallery, range[0], range[1])
            }
            snackbarHostState.showSnackbar(resources.getString(R.string.downloading_format, targetGallery.title))
        }
    }

    val isWidePane = paneWidth >= 720.dp
    val isUltraWide = paneWidth >= 1024.dp

    fun launchReader(pageOneBased: Int) {
        if (gallery == null) return
        if (!gallery.isLocal && state.directory?.getPage(pageOneBased) == null &&
            Global.getDownloadPolicy() == Global.DataUsageType.NONE
        ) {
            scope.launch {
                snackbarHostState.showSnackbar(resources.getString(R.string.enable_network_to_continue))
            }
            return
        }
        val safePage = if (gallery.isLocal && state.directory?.getPage(pageOneBased) == null) {
            state.directory?.originalPageAt(0) ?: 1
        } else pageOneBased.coerceAtLeast(1)
        onOpenReader?.invoke(gallery, state.directory, safePage)
    }

    val detailBackdrop = rememberLayerBackdrop()
    val showFloatingTitle by remember {
        derivedStateOf {
            gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 180
        }
    }
    val heroCoverModel: Any? = remember(state.directory, gallery, preview) {
        when {
            gallery?.isLocal == true -> state.directory?.firstPage
            state.directory?.getPage(1) != null -> state.directory?.getPage(1)
            gallery is Gallery -> gallery.thumbnail ?: gallery.cover
            preview != null -> preview.thumbnail
            else -> null
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = if (gallery != null && !isWidePane) 78.dp else 0.dp)
            )
        }
    ) { innerPadding ->
        val statusTopPad = innerPadding.calculateTopPadding()
        val navBottomPad = innerPadding.calculateBottomPadding()
        val topBarSpace = statusTopPad + 46.dp
        val bgColor = MaterialTheme.colorScheme.background
        val hasDisplayTarget = gallery != null || preview != null

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(detailBackdrop)
            ) {
                if (heroCoverModel != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp)
                    ) {
                        GlideAsyncImage(
                            model = heroCoverModel,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            maxSizePx = 144,
                            modifier = Modifier
                                .fillMaxSize()
                                .blur(22.dp)
                                .graphicsLayer { alpha = 0.28f }
                        )
                        val heroScrimBrush = remember(bgColor) {
                            Brush.verticalGradient(
                                0f to bgColor.copy(alpha = 0.22f),
                                0.55f to bgColor.copy(alpha = 0.68f),
                                1f to bgColor
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(heroScrimBrush)
                        )
                    }
                }

        when {
            state.isLoading && !hasDisplayTarget -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topBarSpace, start = MdSpacing.md, end = MdSpacing.md, bottom = navBottomPad),
                    verticalArrangement = Arrangement.spacedBy(MdSpacing.md)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(MdSpacing.md)
                    ) {
                        com.trikoma.app.ui.components.ShimmerPlaceholder(
                            modifier = Modifier
                                .width(116.dp)
                                .aspectRatio(0.72f)
                                .clip(MaterialTheme.shapes.large)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            com.trikoma.app.ui.components.ShimmerPlaceholder(
                                modifier = Modifier
                                    .fillMaxWidth(0.9f)
                                    .height(20.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            com.trikoma.app.ui.components.ShimmerPlaceholder(
                                modifier = Modifier
                                    .fillMaxWidth(0.65f)
                                    .height(16.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            com.trikoma.app.ui.components.ShimmerPlaceholder(
                                modifier = Modifier
                                    .fillMaxWidth(0.45f)
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Spacer(Modifier.height(4.dp))
                            com.trikoma.app.ui.components.ShimmerPlaceholder(
                                modifier = Modifier
                                    .width(120.dp)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs)) {
                        repeat(4) { idx ->
                            com.trikoma.app.ui.components.ShimmerPlaceholder(
                                modifier = Modifier
                                    .width((62 + idx * 14).dp)
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm)
                    ) {
                        repeat(2) {
                            com.trikoma.app.ui.components.ShimmerPlaceholder(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(0.72f)
                                    .clip(MaterialTheme.shapes.large)
                            )
                        }
                    }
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

                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.92f),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.32f)),
                        shadowElevation = 0.dp,
                        modifier = secMod
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize(NClientMotion.snappySpring())
                                .padding(MdSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(MdSpacing.md),
                                verticalAlignment = Alignment.Top
                            ) {
                                val coverModel: Any? = when {
                                    gallery?.isLocal == true -> state.directory?.firstPage
                                    state.directory?.getPage(1) != null -> state.directory?.getPage(1)
                                    gallery is Gallery -> gallery.thumbnail ?: gallery.cover
                                    preview != null -> preview.thumbnail
                                    else -> R.drawable.ic_logo
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    shadowElevation = 6.dp,
                                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.22f)),
                                    modifier = Modifier
                                        .width(106.dp)
                                        .aspectRatio(0.71f)
                                ) {
                                    GlideAsyncImage(
                                        model = coverModel,
                                        contentDescription = displayTitle,
                                        maxSizePx = 560,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .sharedGalleryCover(
                                                galleryId = displayId,
                                                clipShape = RoundedCornerShape(14.dp)
                                            )
                                            .clickable(enabled = gallery != null) { launchReader(1) }
                                    )
                                }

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
                                                    snackbarHostState.showSnackbar(resources.getString(R.string.title_copied_to_clipboard))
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
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    CopyToClipboardActivity.copyTextToClipboard(context, displayId.toString())
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(resources.getString(R.string.id_copied_to_clipboard))
                                                    }
                                                }
                                            )
                                        }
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
                                    val favScaleAnim = remember { Animatable(1f) }
                                    var prevFavState by remember(displayId) { mutableStateOf(state.isCloudFavorite) }
                                    LaunchedEffect(state.isCloudFavorite) {
                                        if (state.isCloudFavorite != prevFavState) {
                                            prevFavState = state.isCloudFavorite
                                            if (state.isCloudFavorite) {
                                                favScaleAnim.animateTo(1.22f, NClientMotion.quickTween())
                                                favScaleAnim.animateTo(1f, NClientMotion.snappySpring())
                                            }
                                        }
                                    }
                                    FilledTonalIconButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.toggleCloudFavorite(
                                                onNotLoggedIn = {
                                                    scope.launch {
                                                        val res = snackbarHostState.showSnackbar(
                                                            message = resources.getString(R.string.login_required_online_fav),
                                                            actionLabel = resources.getString(R.string.sign_in_now)
                                                        )
                                                        if (res == SnackbarResult.ActionPerformed) {
                                                            onOpenApiKey()
                                                        }
                                                    }
                                                },
                                                onAdded = {
                                                    scope.launch {
                                                        val res = snackbarHostState.showSnackbar(
                                                            message = resources.getString(R.string.added_to_cloud_favorites),
                                                            actionLabel = resources.getString(R.string.fav_folder_organize)
                                                        )
                                                        if (res == SnackbarResult.ActionPerformed) {
                                                            showFolderPickerSheet = true
                                                        }
                                                    }
                                                },
                                                onRemoved = {
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(resources.getString(R.string.removed_from_cloud_favorites))
                                                    }
                                                },
                                                onError = {
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(resources.getString(R.string.failed))
                                                    }
                                                }
                                            )
                                        },
                                        modifier = Modifier
                                            .size(38.dp)
                                            .graphicsLayer {
                                                val s = favScaleAnim.value
                                                scaleX = s
                                                scaleY = s
                                            }
                                    ) {
                                        Icon(
                                            imageVector = if (state.isCloudFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = stringResource(R.string.tab_favorites),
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
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            requestStorageThenDownload()
                                        },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = stringResource(R.string.download_gallery), modifier = Modifier.size(18.dp))
                                    }

                                    FilledTonalIconButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onOpenComments(displayId)
                                        },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Comment, contentDescription = stringResource(R.string.comments), modifier = Modifier.size(18.dp))
                                    }
                                } else if (gallery != null && state.isLocal && gallery.isValid) {
                                    FilledTonalButton(
                                        onClick = {
                                            viewModel.switchToOnline {
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(resources.getString(R.string.unable_to_connect_to_the_site))
                                                }
                                            }
                                        },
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

                                    orderedPairs.forEach { (tagType, titleRes, list) ->
                                        if (remainingQuota <= 0) {
                                            hiddenTagCount += list.size
                                        } else {
                                            val showList = if (list.size <= remainingQuota) list else {
                                                hiddenTagCount += (list.size - remainingQuota)
                                                list.take(remainingQuota)
                                            }
                                            remainingQuota -= showList.size
                                            val nsKey = when (tagType) {
                                                TagType.ARTIST -> "artist"
                                                TagType.GROUP -> "group"
                                                TagType.PARODY -> "parody"
                                                TagType.CHARACTER -> "character"
                                                TagType.LANGUAGE -> "language"
                                                TagType.CATEGORY -> "category"
                                                else -> "tag"
                                            }
                                            val palette = tagNamespacePalette(nsKey)

                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(5.dp),
                                                    color = palette.headerBg
                                                ) {
                                                    Text(
                                                        text = stringResource(titleRes),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = palette.headerFg,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                                showList.forEach { tag ->
                                                    val displayName = if (!tagsExpanded && tag.name.length > 22) {
                                                        tag.name.take(20) + "…"
                                                    } else tag.name
                                                    Surface(
                                                        shape = RoundedCornerShape(5.dp),
                                                        color = palette.chipBg,
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(5.dp))
                                                            .combinedClickable(
                                                                onClick = { onOpenTag(tag) },
                                                                onLongClick = {
                                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                    CopyToClipboardActivity.copyTextToClipboard(context, tag.name)
                                                                    scope.launch {
                                                                        snackbarHostState.showSnackbar(resources.getString(R.string.copied_to_clipboard))
                                                                    }
                                                                }
                                                            )
                                                    ) {
                                                        Text(
                                                            text = displayName,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = palette.chipFg,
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
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                tagsExpanded = !tagsExpanded
                                            },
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
                        isUltraWide -> maxOf(state.columnCount, 4)
                        isWidePane -> maxOf(state.columnCount, if (paneWidth >= 840.dp) 3 else 2)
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
                            items(pageCols * 3, contentType = { "skeleton_page" }) {
                                com.trikoma.app.ui.components.ShimmerPlaceholder(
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
                                val oneBased = (if (gallery.isLocal) state.directory?.originalPageAt(zeroIndex) else null)
                                    ?: (zeroIndex + 1)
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
                                            contentDescription = stringResource(R.string.page_format, oneBased, maxOf(gallery.pageCount, state.directory?.max ?: 0)),
                                            rotationDegrees = angle,
                                            maxSizePx = if (pageCols == 1) 900 else 360,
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
                                                if (onOpenRelatedSimple != null) {
                                                    onOpenRelatedSimple(related)
                                                } else {
                                                    InspectorV3.galleryInspector(
                                                        context.applicationContext,
                                                        related.id,
                                                        object : InspectorV3.DefaultInspectorResponse() {
                                                            override fun onSuccess(galleries: MutableList<GenericGallery>) {
                                                                val loaded = galleries.firstOrNull() as? Gallery ?: return
                                                                scope.launch(Dispatchers.Main) { onOpenRelatedGallery(loaded) }
                                                            }

                                                            override fun onFailure(e: Exception) {
                                                                val folder = Global.findGalleryFolder(context.applicationContext, related.id)
                                                                scope.launch(Dispatchers.Main) {
                                                                    if (folder != null) {
                                                                        onOpenRelatedLocal(folder)
                                                                    } else {
                                                                        snackbarHostState.showSnackbar(
                                                                            resources.getString(R.string.unable_to_connect_to_the_site)
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    ).start()
                                                }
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
                    val leftWeight = if (isUltraWide) 0.34f else if (paneWidth >= 840.dp) 0.38f else 0.42f
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = MdSpacing.md),
                        horizontalArrangement = Arrangement.spacedBy(MdSpacing.md)
                    ) {
                        infoAndTagsSection(
                            Modifier
                                .weight(leftWeight)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(top = topBarSpace, bottom = navBottomPad + MdSpacing.md)
                        )
                        pagesAndRelatedSection(
                            Modifier
                                .weight(1f - leftWeight)
                                .fillMaxHeight(),
                            PaddingValues(
                                top = topBarSpace,
                                bottom = navBottomPad + MdSpacing.md
                            )
                        )
                    }
                } else {
                    pagesAndRelatedSection(
                        Modifier.fillMaxSize(),
                        PaddingValues(
                            start = MdSpacing.sm,
                            end = MdSpacing.sm,
                            top = topBarSpace,
                            bottom = navBottomPad + 86.dp
                        )
                    )
                }
            }
        }
            }

            // 顶层液态玻璃悬浮导航层（顶部玻璃返回/列数/分享球 + 滚动浮现标题胶囊 + 底部悬浮阅读浮坞）
            CompositionLocalProvider(LocalLiquidGlassBackdrop provides detailBackdrop) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .appHeaderSurface()
                        .padding(top = statusTopPad, start = 10.dp, end = 10.dp, bottom = 2.dp)
                ) {
                    if (showBackButton) {
                        LiquidGlassIconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.prev),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showFloatingTitle,
                            enter = fadeIn(NClientMotion.quickTween()) + scaleIn(initialScale = 0.92f, animationSpec = NClientMotion.expressiveSpring()),
                            exit = fadeOut(NClientMotion.quickTween()) + scaleOut(targetScale = 0.94f)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(40.dp)
                                    .liquidGlassSurface(
                                        shape = CircleShape,
                                        blurRadius = 14.dp,
                                        lensHeight = 9.dp,
                                        lensAmount = 16.dp
                                    )
                                    .padding(horizontal = 14.dp)
                            ) {
                                Text(
                                    text = gallery?.title ?: preview?.title ?: stringResource(R.string.title_activity_gallery),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (gallery != null && gallery.isValid) {
                        WithTooltip(stringResource(R.string.change_view)) {
                            LiquidGlassIconButton(onClick = { viewModel.cycleColumns() }) {
                                AnimatedContent(
                                    targetState = state.columnCount,
                                    transitionSpec = {
                                        (scaleIn(NClientMotion.expressiveSpring()) + fadeIn(NClientMotion.quickTween())) togetherWith
                                            (scaleOut() + fadeOut(NClientMotion.quickTween()))
                                    },
                                    label = "detailColCount"
                                ) { cols ->
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.GridView,
                                            contentDescription = stringResource(R.string.change_view),
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(19.dp)
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .size(13.dp)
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
                            LiquidGlassIconButton(onClick = { Global.shareGallery(context, gallery) }) {
                                Icon(
                                    Icons.Rounded.Share,
                                    contentDescription = stringResource(R.string.share),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }

                if (!isWidePane && gallery != null && gallery.isValid) {
                    val resumePage = state.resumePage.coerceAtLeast(1)
                    AnimatedVisibility(
                        visible = showFloatingTitle,
                        enter = fadeIn(NClientMotion.quickTween()) + scaleIn(initialScale = 0.92f, animationSpec = NClientMotion.expressiveSpring()),
                        exit = fadeOut(NClientMotion.quickTween()) + scaleOut(targetScale = 0.94f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(bottomEdgeGlassScrimBrush())
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 460.dp)
                                .height(56.dp)
                                .liquidGlassSurface(
                                    shape = CircleShape,
                                    blurRadius = 14.dp,
                                    lensHeight = 10.dp,
                                    lensAmount = 16.dp,
                                    chromaticAberration = false
                                )
                                .padding(horizontal = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                if (!state.isLocal) {
                                    IconButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.toggleCloudFavorite(
                                                onNotLoggedIn = { onOpenApiKey() },
                                                onAdded = {
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(resources.getString(R.string.added_to_cloud_favorites))
                                                    }
                                                },
                                                onRemoved = {
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(resources.getString(R.string.removed_from_cloud_favorites))
                                                    }
                                                },
                                                onError = {
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(resources.getString(R.string.failed))
                                                    }
                                                }
                                            )
                                        },
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (state.isCloudFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = stringResource(R.string.tab_favorites),
                                            tint = if (state.isCloudFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                Button(
                                    onClick = { launchReader(resumePage) },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (resumePage > 1) stringResource(R.string.resume_from_page, resumePage)
                                        else stringResource(R.string.action_read),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1
                                    )
                                }

                                if (gallery is Gallery && !state.isLocal) {
                                    IconButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            requestStorageThenDownload()
                                        },
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Download,
                                            contentDescription = stringResource(R.string.download_gallery),
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDownloadSheet && gallery is Gallery) {
        DownloadRangeBottomSheet(
            totalPages = gallery.pageCount,
            onConfirmRange = { startZero, endZero ->
                showDownloadSheet = false
                pendingDownloadRange = intArrayOf(startZero, endZero)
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
                        message = resources.getString(R.string.login_required_online_fav),
                        actionLabel = resources.getString(R.string.sign_in_now)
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
            title = stringResource(R.string.page_format, oneBased, maxOf(gallery?.pageCount ?: oneBased, state.directory?.max ?: 0)),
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
                            ?: (gallery as? Gallery)?.takeIf { Global.getDownloadPolicy() != Global.DataUsageType.NONE }?.getPageUrl(oneBased - 1)
                        if (fileModel != null) {
                            val appCtx = context.applicationContext
                            val ext = when (fileModel) {
                                is File -> fileModel.extension.takeIf { it.isNotBlank() } ?: "jpg"
                                is Uri -> fileModel.lastPathSegment?.substringAfterLast('.', "")?.takeIf { it.length in 2..4 } ?: "jpg"
                                else -> "jpg"
                            }
                            scope.launch {
                                val saved = withContext(Dispatchers.IO) {
                                    if (fileModel is File && fileModel.exists()) {
                                        saveNhPage(appCtx, fileModel, gallery.id, oneBased, ext)
                                    } else {
                                        val rm = Glide.with(appCtx)
                                        val future = rm.downloadOnly().load(fileModel).submit()
                                        try {
                                            val cachedFile = future.get()
                                            if (cachedFile != null && cachedFile.exists()) {
                                                saveNhPage(appCtx, cachedFile, gallery.id, oneBased, ext)
                                            } else false
                                        } catch (e: Exception) {
                                            LogUtility.e("Error saving page", e)
                                            false
                                        } finally {
                                            runCatching { rm.clear(future) }
                                        }
                                    }
                                }
                                snackbarHostState.showSnackbar(
                                    resources.getString(if (saved) R.string.save_page else R.string.failed)
                                )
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
                    ?: (g as? Gallery)?.takeIf { Global.getDownloadPolicy() != Global.DataUsageType.NONE }?.getPageUrl(oneBased - 1)
                if (fileModel != null) {
                    val appCtx = context.applicationContext
                    val ext = when (fileModel) {
                        is File -> fileModel.extension.takeIf { it.isNotBlank() } ?: "jpg"
                        is Uri -> fileModel.lastPathSegment?.substringAfterLast('.', "")?.takeIf { it.length in 2..4 } ?: "jpg"
                        else -> "jpg"
                    }
                    val caption = if (withCaption) g.sharePageUrl(oneBased - 1) else null
                    scope.launch(Dispatchers.IO) {
                        val ok = if (fileModel is File && fileModel.exists()) {
                            Utility.sendImageFile(appCtx, fileModel, ext, caption)
                        } else {
                            val rm = Glide.with(appCtx)
                            val future = rm.downloadOnly().load(fileModel).submit()
                            try {
                                val cachedFile = future.get()
                                if (cachedFile != null && cachedFile.exists()) {
                                    Utility.sendImageFile(appCtx, cachedFile, ext, caption)
                                } else false
                            } catch (_: Exception) {
                                false
                            } finally {
                                runCatching { rm.clear(future) }
                            }
                        }
                        if (!ok) {
                            withContext(Dispatchers.Main) {
                                snackbarHostState.showSnackbar(resources.getString(R.string.send_image_error))
                            }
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
