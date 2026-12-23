package com.trikoma.app.ui.other

import android.content.Context
import android.content.res.Configuration
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.trikoma.app.R
import com.trikoma.app.api.InspectorV3
import com.trikoma.app.api.SimpleGallery
import com.trikoma.app.api.components.Gallery
import com.trikoma.app.api.components.GenericGallery
import com.trikoma.app.api.enums.Language
import com.trikoma.app.api.enums.TagType
import com.trikoma.app.async.database.Queries
import com.trikoma.app.components.classes.Bookmark
import com.trikoma.app.components.status.Status
import com.trikoma.app.components.status.StatusManager
import com.trikoma.app.settings.AuthStateStore
import com.trikoma.app.settings.AuthStore
import com.trikoma.app.settings.CloudFavoriteResult
import com.trikoma.app.settings.CloudFavoritesStore
import com.trikoma.app.settings.Global
import com.trikoma.app.settings.Login
import com.trikoma.app.ui.favorites.FavoriteFolderPickerSheet
import com.trikoma.app.ui.components.BookshelfSortOption
import com.trikoma.app.ui.components.BookshelfSortSheet
import com.trikoma.app.ui.components.BookshelfSortSpec
import com.trikoma.app.ui.components.EmptyStateView
import com.trikoma.app.ui.components.GalleryCard
import com.trikoma.app.ui.components.GlideAsyncImage
import com.trikoma.app.ui.components.Md3ColorPickerDialog
import com.trikoma.app.ui.components.Md3ConfirmDialog
import com.trikoma.app.ui.components.WithTooltip
import com.trikoma.app.ui.components.computeAdaptiveColumns
import com.trikoma.app.ui.components.sharedGalleryCover
import com.trikoma.app.ui.components.sortGalleryBookshelf
import com.trikoma.app.ui.theme.ExpressiveWavyProgressBar
import com.trikoma.app.ui.theme.MdSpacing
import com.trikoma.app.ui.theme.NClientMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.trikoma.app.ui.components.LiquidGlassIconButton
import com.trikoma.app.ui.theme.liquidGlassSurface
import com.trikoma.app.ui.theme.appHeaderSurface
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RandomScreen(
    showBackButton: Boolean,
    onBack: () -> Unit,
    onOpenGallery: (Gallery) -> Unit,
    onOpenTag: ((com.trikoma.app.api.components.Tag) -> Unit)? = null,
    onOpenApiKey: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val windowWidth = LocalWindowInfo.current.containerDpSize.width
    val isExpanded = windowWidth >= 700.dp
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val cloudSyncVersion by CloudFavoritesStore.syncVersion.collectAsState()
    val authVersion by AuthStateStore.authVersion.collectAsState()

    var currentGallery by remember { mutableStateOf<Gallery?>(null) }
    var isFavorite by remember { mutableStateOf(false) }
    var hasFolders by remember { mutableStateOf(false) }
    var showFolderPicker by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var censorRevealed by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var shuffleTrigger by remember { mutableIntStateOf(0) }
    val shuffleSpin by animateFloatAsState(
        targetValue = shuffleTrigger * 360f,
        animationSpec = NClientMotion.expressiveSpring(),
        label = "shuffleSpin"
    )

    LaunchedEffect(cloudSyncVersion, authVersion, currentGallery?.id) {
        val g = currentGallery ?: return@LaunchedEffect
        isFavorite = CloudFavoritesStore.resolvedFavoriteState(g.id, g.isOnlineFavorite)
        hasFolders = CloudFavoritesStore.getGalleryFolderIds(g.id).isNotEmpty()
    }

    var activeRandomInspector by remember { mutableStateOf<InspectorV3?>(null) }
    var randomRequestGen by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            activeRandomInspector?.cancel()
            activeRandomInspector?.initialize(null, null)
            activeRandomInspector = null
        }
    }

    LaunchedEffect(shuffleTrigger) {
        activeRandomInspector?.cancel()
        val gen = ++randomRequestGen
        isLoading = true
        censorRevealed = false
        errorMsg = null
        val inspector = InspectorV3.randomInspector(
            context.applicationContext,
            object : InspectorV3.DefaultInspectorResponse() {
                override fun onSuccess(galleries: MutableList<GenericGallery>) {
                    val g = galleries.firstOrNull() as? Gallery
                    val fav = g != null && CloudFavoritesStore.resolvedFavoriteState(g.id, g.isOnlineFavorite)
                    scope.launch(Dispatchers.Main) {
                        if (gen != randomRequestGen) return@launch
                        currentGallery = g
                        isFavorite = fav
                        hasFolders = if (g != null) CloudFavoritesStore.getGalleryFolderIds(g.id).isNotEmpty() else false
                        isLoading = false
                    }
                }

                override fun onFailure(e: Exception) {
                    scope.launch(Dispatchers.Main) {
                        if (gen != randomRequestGen) return@launch
                        errorMsg = e.localizedMessage ?: resources.getString(R.string.error_retrieving)
                        isLoading = false
                    }
                }
            },
            false
        )
        activeRandomInspector = inspector
        inspector.start()
    }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { if (!isLoading) shuffleTrigger++ },
                icon = {
                    Icon(
                        Icons.Rounded.Shuffle,
                        contentDescription = null,
                        modifier = Modifier.graphicsLayer { rotationZ = shuffleSpin }
                    )
                },
                text = { Text(stringResource(R.string.random)) }
            )
        }
    ) { innerPadding ->
        val statusTopPad = innerPadding.calculateTopPadding()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .appHeaderSurface()
                        .padding(top = statusTopPad, start = 10.dp, end = 10.dp, bottom = 4.dp)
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
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .liquidGlassSurface(shape = CircleShape, highLegibility = true)
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.random_manga),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    currentGallery?.let { g ->
                        WithTooltip(stringResource(R.string.share)) {
                            LiquidGlassIconButton(onClick = { Global.shareGallery(context, g) }) {
                                Icon(
                                    Icons.Rounded.Share,
                                    contentDescription = stringResource(R.string.share),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (isLoading) {
                ExpressiveWavyProgressBar(modifier = Modifier.fillMaxWidth())
            }
            AnimatedContent(
                targetState = currentGallery to (!isLoading && currentGallery == null),
                transitionSpec = {
                    (slideInHorizontally(NClientMotion.snappySpring()) { it / 6 } +
                        fadeIn(NClientMotion.enterTween()) +
                        scaleIn(initialScale = 0.96f)) togetherWith
                        (slideOutHorizontally(NClientMotion.snappySpring()) { -it / 6 } +
                            fadeOut(NClientMotion.exitTween()))
                },
                label = "randomGalleryTransition"
            ) { (g, showError) ->
            if (showError) {
                EmptyStateView(
                    icon = Icons.Rounded.Shuffle,
                    title = errorMsg ?: stringResource(R.string.error_retrieving),
                    actionLabel = stringResource(R.string.retry),
                    onAction = { shuffleTrigger++ }
                )
            } else if (g != null) {
                val ignored by androidx.compose.runtime.produceState(initialValue = false, g.id) {
                    value = withContext(Dispatchers.IO) { g.hasIgnoredTags() }
                }
                val coverSection: @Composable (Modifier) -> Unit = { mod ->
                    ElevatedCard(
                        modifier = mod,
                        shape = MaterialTheme.shapes.extraLarge,
                        onClick = { onOpenGallery(g) }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.72f)
                        ) {
                            GlideAsyncImage(
                                model = g.cover,
                                contentDescription = g.title,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (ignored && !censorRevealed) {
                                Surface(
                                    color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.85f),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clickable { censorRevealed = true }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(Icons.Rounded.Visibility, contentDescription = null, tint = Color.White, modifier = Modifier.size(40.dp))
                                            Spacer(Modifier.height(MdSpacing.xs))
                                            Text(stringResource(R.string.ignore_tags), color = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                val detailsSection: @Composable (Modifier) -> Unit = { mod ->
                    Column(
                        modifier = mod,
                        verticalArrangement = Arrangement.spacedBy(MdSpacing.md)
                    ) {
                        Text(
                            text = g.title,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "${g.pageCount}P • #${g.id} • ${Global.getLanguageFlag(g.language)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm)) {
                            Button(
                                onClick = { onOpenGallery(g) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null)
                                Spacer(Modifier.width(MdSpacing.xs))
                                Text(stringResource(R.string.title_activity_gallery))
                            }
                            FilledTonalButton(
                                onClick = {
                                    val targetFav = !isFavorite
                                    isFavorite = targetFav
                                    scope.launch {
                                        when (val res = CloudFavoritesStore.setCloudFavorite(context, g.id, targetFav)) {
                                            is CloudFavoriteResult.Success -> {
                                                isFavorite = res.favorited
                                                if (res.favorited) {
                                                    val act = snackbarHostState.showSnackbar(
                                                        message = resources.getString(R.string.added_to_cloud_favorites),
                                                        actionLabel = resources.getString(R.string.fav_folder_organize)
                                                    )
                                                    if (act == SnackbarResult.ActionPerformed) {
                                                        showFolderPicker = true
                                                    }
                                                } else {
                                                    snackbarHostState.showSnackbar(resources.getString(R.string.removed_from_cloud_favorites))
                                                }
                                            }
                                            CloudFavoriteResult.NotLoggedIn -> {
                                                isFavorite = !targetFav
                                                val act = snackbarHostState.showSnackbar(
                                                    message = resources.getString(R.string.login_required_online_fav),
                                                    actionLabel = resources.getString(R.string.sign_in_now)
                                                )
                                                if (act == SnackbarResult.ActionPerformed) {
                                                    onOpenApiKey()
                                                }
                                            }
                                            else -> {
                                                isFavorite = !targetFav
                                                snackbarHostState.showSnackbar(resources.getString(R.string.failed))
                                            }
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = stringResource(R.string.online_favorites)
                                )
                            }
                            FilledTonalButton(
                                onClick = { showFolderPicker = true }
                            ) {
                                Icon(
                                    imageVector = if (hasFolders) Icons.Rounded.Folder else Icons.Rounded.CreateNewFolder,
                                    contentDescription = stringResource(R.string.fav_folder_select_title)
                                )
                            }
                        }
                        val tags = g.galleryData.tags.allTagsList
                        if (tags.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
                                verticalArrangement = Arrangement.spacedBy(MdSpacing.xs)
                            ) {
                                tags.take(24).forEach { t ->
                                    AssistChip(
                                        onClick = { onOpenTag?.invoke(t) ?: onOpenGallery(g) },
                                        label = { Text(t.name) }
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(MdSpacing.xl * 2))
                    }
                }

                if (isExpanded) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(MdSpacing.lg),
                        horizontalArrangement = Arrangement.spacedBy(MdSpacing.lg)
                    ) {
                        coverSection(Modifier.weight(0.42f))
                        detailsSection(
                            Modifier
                                .weight(0.58f)
                                .verticalScroll(rememberScrollState())
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(MdSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(MdSpacing.md)
                    ) {
                        coverSection(Modifier.fillMaxWidth(0.75f).align(Alignment.CenterHorizontally))
                        detailsSection(Modifier.fillMaxWidth())
                    }
                }
            }
            }
            }
        }
        }
    }

    currentGallery?.let { activeGallery ->
        if (showFolderPicker) {
            FavoriteFolderPickerSheet(
                gallery = activeGallery,
                isCloudFavorited = isFavorite,
                showRemoveCloudFavorite = isFavorite,
                onCloudFavorited = { nowFav -> isFavorite = nowFav },
                onRequireLogin = onOpenApiKey,
                onMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                onDismiss = {
                    showFolderPicker = false
                    scope.launch {
                        hasFolders = CloudFavoritesStore.getGalleryFolderIds(activeGallery.id).isNotEmpty()
                    }
                }
            )
        }
    }
}

