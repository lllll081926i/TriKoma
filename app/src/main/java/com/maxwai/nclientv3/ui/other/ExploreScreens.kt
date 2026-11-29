package com.maxwai.nclientv3.ui.other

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
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maxwai.nclientv3.R
import com.maxwai.nclientv3.api.InspectorV3
import com.maxwai.nclientv3.api.SimpleGallery
import com.maxwai.nclientv3.api.components.Gallery
import com.maxwai.nclientv3.api.components.GenericGallery
import com.maxwai.nclientv3.api.enums.Language
import com.maxwai.nclientv3.api.enums.TagType
import com.maxwai.nclientv3.async.database.Queries
import com.maxwai.nclientv3.components.classes.Bookmark
import com.maxwai.nclientv3.components.classes.History
import com.maxwai.nclientv3.components.status.Status
import com.maxwai.nclientv3.components.status.StatusManager
import com.maxwai.nclientv3.settings.AuthStore
import com.maxwai.nclientv3.settings.CloudFavoriteResult
import com.maxwai.nclientv3.settings.CloudFavoritesStore
import com.maxwai.nclientv3.settings.Global
import com.maxwai.nclientv3.settings.Login
import com.maxwai.nclientv3.ui.favorites.FavoriteFolderPickerSheet
import com.maxwai.nclientv3.ui.components.BookshelfSortOption
import com.maxwai.nclientv3.ui.components.BookshelfSortSheet
import com.maxwai.nclientv3.ui.components.BookshelfSortSpec
import com.maxwai.nclientv3.ui.components.EmptyStateView
import com.maxwai.nclientv3.ui.components.GalleryCard
import com.maxwai.nclientv3.ui.components.GlideAsyncImage
import com.maxwai.nclientv3.ui.components.Md3ColorPickerDialog
import com.maxwai.nclientv3.ui.components.Md3ConfirmDialog
import com.maxwai.nclientv3.ui.components.WithTooltip
import com.maxwai.nclientv3.ui.components.computeAdaptiveColumns
import com.maxwai.nclientv3.ui.components.sharedGalleryCover
import com.maxwai.nclientv3.ui.components.sortGalleryBookshelf
import com.maxwai.nclientv3.ui.theme.MdSpacing
import com.maxwai.nclientv3.ui.theme.NClientMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private data class ExploreDestinationItem(
    val titleRes: Int,
    val subtitle: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreHubScreen(
    onOpenRandom: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenTagFilter: () -> Unit,
    onOpenStatuses: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenApiKey: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isWide = configuration.screenWidthDp >= 600
    val hasKey = remember { AuthStore.hasValidApiKey(context) }
    val userName = remember { if (Login.isLogged() && Login.getUser() != null) Login.getUser().username else null }

    val cards = listOf(
        ExploreDestinationItem(
            R.string.random_manga,
            stringResource(R.string.random),
            Icons.Rounded.Shuffle,
            onOpenRandom
        ),
        ExploreDestinationItem(
            R.string.search,
            stringResource(R.string.search_settings),
            Icons.Rounded.Search,
            onOpenSearch
        ),
        ExploreDestinationItem(
            R.string.manage_tags,
            stringResource(R.string.tag_preference),
            Icons.Rounded.FilterAlt,
            onOpenTagFilter
        ),
        ExploreDestinationItem(
            R.string.view_statuses,
            stringResource(R.string.statuses_count_format, StatusManager.toList().size),
            Icons.Rounded.Label,
            onOpenStatuses
        ),
        ExploreDestinationItem(
            R.string.manage_bookmarks,
            stringResource(R.string.bookmarks_count_format, Queries.BookmarkTable.getBookmarks().size),
            Icons.Rounded.Bookmark,
            onOpenBookmarks
        ),
        ExploreDestinationItem(
            R.string.history,
            stringResource(R.string.view_history),
            Icons.Rounded.History,
            onOpenHistory
        )
    )

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.explore)) })
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(if (isWide) 3 else 2),
            contentPadding = PaddingValues(
                start = MdSpacing.md,
                end = MdSpacing.md,
                top = innerPadding.calculateTopPadding() + MdSpacing.sm,
                bottom = innerPadding.calculateBottomPadding() + MdSpacing.xl
            ),
            horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(MdSpacing.sm),
            modifier = Modifier.fillMaxSize()
        ) {
            item(
                span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) },
                key = "account_banner"
            ) {
                ElevatedCard(
                    onClick = onOpenApiKey,
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(MdSpacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(MdSpacing.md)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (hasKey) Icons.Rounded.Person else Icons.Rounded.Key,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = userName ?: stringResource(R.string.setting_api_key_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = stringResource(
                                    if (hasKey) R.string.setting_api_key_summary_valid else R.string.setting_api_key_summary_missing
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }

            items(cards, key = { it.titleRes }) { item ->
                ElevatedCard(
                    onClick = item.onClick,
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(MdSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(MdSpacing.sm)
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = stringResource(item.titleRes),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RandomScreen(
    showBackButton: Boolean,
    onBack: () -> Unit,
    onOpenGallery: (Gallery) -> Unit,
    onOpenApiKey: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isExpanded = configuration.screenWidthDp >= 700
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val cloudSyncVersion by CloudFavoritesStore.syncVersion.collectAsState()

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

    LaunchedEffect(cloudSyncVersion, currentGallery?.id) {
        val g = currentGallery ?: return@LaunchedEffect
        isFavorite = CloudFavoritesStore.resolvedFavoriteState(g.id, g.isOnlineFavorite)
        hasFolders = CloudFavoritesStore.getGalleryFolderIds(g.id).isNotEmpty()
    }

    LaunchedEffect(shuffleTrigger) {
        isLoading = true
        censorRevealed = false
        errorMsg = null
        val inspector = InspectorV3.randomInspector(
            context,
            object : InspectorV3.DefaultInspectorResponse() {
                override fun onSuccess(galleries: MutableList<GenericGallery>) {
                    val g = galleries.firstOrNull() as? Gallery
                    val fav = g != null && CloudFavoritesStore.resolvedFavoriteState(g.id, g.isOnlineFavorite)
                    scope.launch(Dispatchers.Main) {
                        currentGallery = g
                        isFavorite = fav
                        hasFolders = if (g != null) CloudFavoritesStore.getGalleryFolderIds(g.id).isNotEmpty() else false
                        isLoading = false
                    }
                }

                override fun onFailure(e: Exception) {
                    scope.launch(Dispatchers.Main) {
                        errorMsg = e.localizedMessage ?: context.getString(R.string.error_retrieving)
                        isLoading = false
                    }
                }
            },
            false
        )
        inspector.start()
    }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.random_manga)) },
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                        }
                    }
                },
                actions = {
                    currentGallery?.let { g ->
                        WithTooltip(stringResource(R.string.share)) {
                            IconButton(onClick = { Global.shareGallery(context, g) }) {
                                Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.share))
                            }
                        }
                    }
                }
            )
        },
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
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
                val ignored = remember(g.id, g.galleryData) { g.hasIgnoredTags(emptySet()) }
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
                                            Text(stringResource(R.string.hide), color = Color.White)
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
                                Text(stringResource(R.string.ok))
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
                                                        message = context.getString(R.string.added_to_cloud_favorites),
                                                        actionLabel = context.getString(R.string.fav_folder_organize)
                                                    )
                                                    if (act == SnackbarResult.ActionPerformed) {
                                                        showFolderPicker = true
                                                    }
                                                } else {
                                                    snackbarHostState.showSnackbar(context.getString(R.string.removed_from_cloud_favorites))
                                                }
                                            }
                                            CloudFavoriteResult.NotLoggedIn -> {
                                                isFavorite = !targetFav
                                                val act = snackbarHostState.showSnackbar(
                                                    message = context.getString(R.string.login_required_online_fav),
                                                    actionLabel = context.getString(R.string.sign_in_now)
                                                )
                                                if (act == SnackbarResult.ActionPerformed) {
                                                    onOpenApiKey()
                                                }
                                            }
                                            else -> {
                                                isFavorite = !targetFav
                                                snackbarHostState.showSnackbar(context.getString(R.string.failed))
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
                        val tags = g.galleryData?.tags?.allTagsList ?: emptyList()
                        if (tags.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
                                verticalArrangement = Arrangement.spacedBy(MdSpacing.xs)
                            ) {
                                tags.take(24).forEach { t ->
                                    AssistChip(
                                        onClick = { onOpenGallery(g) },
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

    currentGallery?.let { activeGallery ->
        if (showFolderPicker) {
            FavoriteFolderPickerSheet(
                gallery = activeGallery,
                isCloudFavorited = isFavorite,
                showRemoveCloudFavorite = isFavorite,
                onCloudFavorited = { nowFav -> isFavorite = nowFav },
                onRequireLogin = onOpenApiKey,
                onMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                onDismiss = { showFolderPicker = false }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarkScreen(
    showBackButton: Boolean,
    onBack: () -> Unit,
    onOpenInspector: (InspectorV3) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bookmarks = remember { mutableStateListOf<Bookmark>() }
    var version by remember { mutableIntStateOf(0) }

    LaunchedEffect(version) {
        val loaded = withContext(Dispatchers.IO) { Queries.BookmarkTable.getBookmarks() }
        bookmarks.clear()
        bookmarks.addAll(loaded)
    }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.manage_bookmarks)) },
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (bookmarks.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.Bookmark,
                title = stringResource(R.string.no_entry_found),
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(vertical = MdSpacing.sm)
            ) {
                items(bookmarks, key = { "${it.url}_${it.page}" }) { bm ->
                    ListItem(
                        headlineContent = { Text(bm.toString(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        supportingContent = {
                            Text(
                                "${stringResource(R.string.bookmark_page_format, bm.page)} • ${bm.url}",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingContent = {
                            Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        },
                        trailingContent = {
                            IconButton(onClick = {
                                bm.deleteBookmark()
                                version++
                            }) {
                                Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.delete))
                            }
                        },
                        modifier = Modifier.clickable {
                            bm.createInspector(context, null)?.let(onOpenInspector)
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    showBackButton: Boolean,
    onBack: () -> Unit,
    onOpenGalleryById: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val scope = rememberCoroutineScope()
    val viewedGalleries = remember { mutableStateListOf<SimpleGallery>() }
    val statusColors = remember { androidx.compose.runtime.mutableStateMapOf<Int, Int>() }
    val searchHistory = remember { mutableStateListOf<History>() }
    var showClearDialog by remember { mutableStateOf(false) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(reloadNonce) {
        val (viewed, searches, colors) = withContext(Dispatchers.IO) {
            val g = Queries.HistoryTable.getHistory()
            val prefs = context.getSharedPreferences("History", Context.MODE_PRIVATE)
            val s = History.setToList(prefs.getStringSet("history", emptySet()) ?: emptySet())
            val colorMap = HashMap<Int, Int>(g.size)
            g.forEach { sg -> colorMap[sg.id] = Queries.StatusMangaTable.getStatus(sg.id).color }
            Triple(g, s, colorMap)
        }
        viewedGalleries.clear()
        viewedGalleries.addAll(viewed)
        statusColors.clear()
        statusColors.putAll(colors)
        searchHistory.clear()
        searchHistory.addAll(searches)
    }

    val colCount = computeAdaptiveColumns(
        windowWidthDp = configuration.screenWidthDp,
        isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE,
        portraitPref = Global.getColPortHistory(),
        landscapePref = Global.getColLandHistory()
    )

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.history)) },
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                        }
                    }
                },
                actions = {
                    if (viewedGalleries.isNotEmpty() || searchHistory.isNotEmpty()) {
                        WithTooltip(stringResource(R.string.clear_history)) {
                            IconButton(onClick = { showClearDialog = true }) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = stringResource(R.string.clear_history))
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (viewedGalleries.isEmpty() && searchHistory.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.History,
                title = stringResource(R.string.no_entry_found),
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(colCount),
                contentPadding = PaddingValues(
                    start = MdSpacing.sm,
                    end = MdSpacing.sm,
                    top = innerPadding.calculateTopPadding() + MdSpacing.sm,
                    bottom = innerPadding.calculateBottomPadding() + MdSpacing.xl
                ),
                horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(MdSpacing.sm),
                modifier = Modifier.fillMaxSize()
            ) {
                if (viewedGalleries.isNotEmpty()) {
                    item(
                        span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) },
                        key = "hdr_viewed"
                    ) {
                        Text(
                            text = stringResource(R.string.viewed_history),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(MdSpacing.xs)
                        )
                    }
                    items(viewedGalleries, key = { "hist_${it.id}_${it.hashCode()}" }) { sg ->
                        GalleryCard(
                            title = sg.title,
                            thumbnailModel = sg.thumbnail,
                            language = sg.language,
                            statusColorInt = statusColors[sg.id] ?: 0,
                            hasIgnoredTags = false,
                            showLanguageBadge = Global.getOnlyLanguage() == Language.ALL,
                            onClick = { onOpenGalleryById(sg.id) },
                            modifier = Modifier.animateItem(
                                fadeInSpec = NClientMotion.enterTween(),
                                fadeOutSpec = NClientMotion.exitTween(),
                                placementSpec = NClientMotion.snappySpring()
                            )
                        )
                    }
                }
                if (searchHistory.isNotEmpty()) {
                    item(
                        span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) },
                        key = "hdr_search"
                    ) {
                        Text(
                            text = stringResource(R.string.search_history),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = MdSpacing.md, start = MdSpacing.xs, end = MdSpacing.xs)
                        )
                    }
                    items(
                        items = searchHistory,
                        span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) },
                        key = { "sh_${it.value}" }
                    ) { entry ->
                        ListItem(
                            headlineContent = { Text(entry.value, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            leadingContent = { Icon(Icons.Rounded.History, contentDescription = null) }
                        )
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        Md3ConfirmDialog(
            title = stringResource(R.string.clear_history),
            message = stringResource(R.string.are_you_sure),
            icon = Icons.Rounded.DeleteSweep,
            isDestructive = true,
            confirmText = stringResource(R.string.yes),
            dismissText = stringResource(R.string.no),
            onConfirm = {
                showClearDialog = false
                scope.launch(Dispatchers.IO) {
                    Queries.HistoryTable.emptyHistory()
                    context.getSharedPreferences("History", Context.MODE_PRIVATE).edit().clear().apply()
                    withContext(Dispatchers.Main) { reloadNonce++ }
                }
            },
            onDismiss = { showClearDialog = false }
        )
    }
}

/**
 * Unified MD3 Records Hub consolidating Viewed History, Search History, and Bookmarks
 * into one clean segmented screen (reduces redundant drawer pages).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordsHubScreen(
    showBackButton: Boolean = true,
    onBack: () -> Unit,
    onOpenGalleryById: (Int) -> Unit,
    onOpenInspector: (InspectorV3) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val scope = rememberCoroutineScope()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = History, 1 = Bookmarks
    var reloadNonce by remember { mutableIntStateOf(0) }
    var showClearDialog by remember { mutableStateOf(false) }

    val viewedGalleries = remember { mutableStateListOf<SimpleGallery>() }
    val statusColors = remember { androidx.compose.runtime.mutableStateMapOf<Int, Int>() }
    val searchHistory = remember { mutableStateListOf<History>() }
    val bookmarks = remember { mutableStateListOf<Bookmark>() }

    LaunchedEffect(reloadNonce) {
        val loaded = withContext(Dispatchers.IO) {
            val g = Queries.HistoryTable.getHistory()
            val prefs = context.getSharedPreferences("History", Context.MODE_PRIVATE)
            val s = History.setToList(prefs.getStringSet("history", emptySet()) ?: emptySet())
            val b = Queries.BookmarkTable.getBookmarks()
            val colorMap = HashMap<Int, Int>(g.size)
            g.forEach { sg -> colorMap[sg.id] = Queries.StatusMangaTable.getStatus(sg.id).color }
            Pair(Triple(g, s, b), colorMap)
        }
        val (viewed, searches, bms) = loaded.first
        viewedGalleries.clear()
        viewedGalleries.addAll(viewed)
        statusColors.clear()
        statusColors.putAll(loaded.second)
        searchHistory.clear()
        searchHistory.addAll(searches)
        bookmarks.clear()
        bookmarks.addAll(bms)
    }

    val colCount = computeAdaptiveColumns(
        windowWidthDp = configuration.screenWidthDp,
        isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE,
        portraitPref = Global.getColPortHistory(),
        landscapePref = Global.getColLandHistory()
    )

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.drawer_records)) },
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                        }
                    }
                },
                actions = {
                    if (selectedTab == 0 && (viewedGalleries.isNotEmpty() || searchHistory.isNotEmpty())) {
                        WithTooltip(stringResource(R.string.clear_history)) {
                            IconButton(onClick = { showClearDialog = true }) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = stringResource(R.string.clear_history))
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MdSpacing.md, vertical = 6.dp)
            ) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) {
                    Text(stringResource(R.string.history))
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) {
                    Text(stringResource(R.string.manage_bookmarks))
                }
            }

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    fadeIn(NClientMotion.enterTween()) togetherWith fadeOut(NClientMotion.exitTween())
                },
                label = "recordsTab"
            ) { tab ->
                if (tab == 0) {
                    if (viewedGalleries.isEmpty() && searchHistory.isEmpty()) {
                        EmptyStateView(icon = Icons.Rounded.History, title = stringResource(R.string.no_entry_found))
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(colCount),
                            contentPadding = PaddingValues(MdSpacing.sm),
                            horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(MdSpacing.sm),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (viewedGalleries.isNotEmpty()) {
                                item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                                    Text(
                                        text = stringResource(R.string.viewed_history),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(MdSpacing.xs)
                                    )
                                }
                                items(viewedGalleries, key = { "rh_${it.id}_${it.hashCode()}" }) { sg ->
                                    GalleryCard(
                                        title = sg.title,
                                        thumbnailModel = sg.thumbnail,
                                        language = sg.language,
                                        statusColorInt = statusColors[sg.id] ?: 0,
                                        hasIgnoredTags = false,
                                        showLanguageBadge = Global.getOnlyLanguage() == Language.ALL,
                                        onClick = { onOpenGalleryById(sg.id) },
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = NClientMotion.enterTween(),
                                            fadeOutSpec = NClientMotion.exitTween(),
                                            placementSpec = NClientMotion.snappySpring()
                                        )
                                    )
                                }
                            }
                            if (searchHistory.isNotEmpty()) {
                                item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                                    Text(
                                        text = stringResource(R.string.search_history),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(top = MdSpacing.md, start = MdSpacing.xs, end = MdSpacing.xs)
                                    )
                                }
                                items(
                                    items = searchHistory,
                                    span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) },
                                    key = { "rsh_${it.value}" }
                                ) { entry ->
                                    ListItem(
                                        headlineContent = { Text(entry.value, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        leadingContent = { Icon(Icons.Rounded.History, contentDescription = null) }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    if (bookmarks.isEmpty()) {
                        EmptyStateView(icon = Icons.Rounded.Bookmark, title = stringResource(R.string.no_entry_found))
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = MdSpacing.sm)
                        ) {
                            items(bookmarks, key = { "${it.url}_${it.page}" }) { bm ->
                                ListItem(
                                    headlineContent = { Text(bm.toString(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    supportingContent = {
                                        Text(
                                            "${stringResource(R.string.bookmark_page_format, bm.page)} · ${bm.url}",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    leadingContent = { Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                    trailingContent = {
                                        IconButton(onClick = {
                                            bm.deleteBookmark()
                                            reloadNonce++
                                        }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.delete))
                                        }
                                    },
                                    modifier = Modifier.clickable { bm.createInspector(context, null)?.let(onOpenInspector) }
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        Md3ConfirmDialog(
            title = stringResource(R.string.clear_history),
            message = stringResource(R.string.are_you_sure),
            icon = Icons.Rounded.DeleteSweep,
            isDestructive = true,
            confirmText = stringResource(R.string.yes),
            dismissText = stringResource(R.string.no),
            onConfirm = {
                showClearDialog = false
                scope.launch(Dispatchers.IO) {
                    Queries.HistoryTable.emptyHistory()
                    context.getSharedPreferences("History", Context.MODE_PRIVATE).edit().clear().apply()
                    withContext(Dispatchers.Main) { reloadNonce++ }
                }
            },
            onDismiss = { showClearDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatusViewerScreen(
    initialStatusName: String? = null,
    showBackButton: Boolean = true,
    onBack: () -> Unit,
    onManageStatuses: () -> Unit,
    onOpenGallery: (Gallery) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val scope = rememberCoroutineScope()
    val statuses = remember { mutableStateListOf<Status>().apply { addAll(StatusManager.toList()) } }

    val startIdx = remember(initialStatusName) {
        initialStatusName?.let { name -> statuses.indexOfFirst { it.name == name } }?.takeIf { it >= 0 } ?: 0
    }
    val pagerState = rememberPagerState(initialPage = startIdx, pageCount = { statuses.size.coerceAtLeast(1) })
    val prefs = remember { context.getSharedPreferences("Settings", Context.MODE_PRIVATE) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var sortSpec by remember {
        val savedOpt = prefs.getString("status_sort_option", BookshelfSortOption.ADDED_TIME.name)
            ?.let { runCatching { BookshelfSortOption.valueOf(it) }.getOrNull() }
            ?: BookshelfSortOption.ADDED_TIME
        val savedDesc = prefs.getBoolean("status_sort_desc", true)
        mutableStateOf(BookshelfSortSpec(savedOpt, savedDesc))
    }
    var showSortSheet by remember { mutableStateOf(false) }

    val colCount = computeAdaptiveColumns(
        windowWidthDp = configuration.screenWidthDp,
        isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE,
        portraitPref = Global.getColPortStatus(),
        landscapePref = Global.getColLandStatus()
    )

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.view_statuses))
                        Text(
                            text = stringResource(sortSpec.option.labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                        }
                    }
                },
                actions = {
                    WithTooltip(stringResource(R.string.sort_select_type)) {
                        IconButton(onClick = { showSortSheet = true }) {
                            Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = stringResource(R.string.sort_select_type))
                        }
                    }
                    WithTooltip(stringResource(R.string.manage_statuses)) {
                        IconButton(onClick = onManageStatuses) {
                            Icon(Icons.Rounded.Palette, contentDescription = stringResource(R.string.manage_statuses))
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (statuses.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.Label,
                    title = stringResource(R.string.no_entry_found),
                    actionLabel = stringResource(R.string.manage_statuses),
                    onAction = onManageStatuses
                )
            } else {
                PrimaryScrollableTabRow(
                    selectedTabIndex = pagerState.currentPage,
                    edgePadding = MdSpacing.sm
                ) {
                    statuses.forEachIndexed { idx, st ->
                        Tab(
                            selected = pagerState.currentPage == idx,
                            onClick = { scope.launch { pagerState.animateScrollToPage(idx) } },
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(Color(st.color))
                                    )
                                    Text(st.name)
                                }
                            }
                        )
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = MdSpacing.md, vertical = MdSpacing.xs),
                    placeholder = { Text(stringResource(R.string.search)) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.extraLarge,
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) }
                )

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val status = statuses[page]
                    val pageGalleries = remember(status.name) { mutableStateListOf<Gallery>() }
                    val resumePages = remember(status.name) { androidx.compose.runtime.mutableStateMapOf<Int, Int>() }
                    var loading by remember(status.name) { mutableStateOf(true) }

                    LaunchedEffect(status.name, searchQuery) {
                        if (searchQuery.isNotBlank()) kotlinx.coroutines.delay(180)
                        loading = true
                        val (loaded, resumes) = withContext(Dispatchers.IO) {
                            val list = ArrayList<Gallery>()
                            Queries.StatusMangaTable.getGalleryOfStatus(status.name, searchQuery, false)?.use { cur ->
                                if (cur.moveToFirst()) {
                                    do {
                                        Queries.GalleryTable.cursorToGallery(context, cur)?.let(list::add)
                                    } while (cur.moveToNext())
                                }
                            }
                            val rMap = HashMap<Int, Int>(list.size)
                            list.forEach { g -> rMap[g.id] = Queries.ResumeTable.pageFromId(g.id) }
                            list to rMap
                        }
                        pageGalleries.clear()
                        pageGalleries.addAll(loaded)
                        resumePages.clear()
                        resumePages.putAll(resumes)
                        loading = false
                    }

                    val sortedPageGalleries = remember(pageGalleries.size, sortSpec, resumePages.size) {
                        sortGalleryBookshelf(pageGalleries.toList(), sortSpec, resumePages)
                    }

                    if (loading && pageGalleries.isEmpty()) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    } else if (sortedPageGalleries.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Rounded.Label,
                            title = stringResource(R.string.no_entry_found)
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(colCount),
                            contentPadding = PaddingValues(MdSpacing.sm),
                            horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(MdSpacing.sm),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(sortedPageGalleries, key = { "st_${status.name}_${it.id}" }) { g ->
                                GalleryCard(
                                    title = g.title,
                                    thumbnailModel = g.thumbnail,
                                    language = g.language,
                                    pageCount = g.pageCount,
                                    statusColorInt = status.color,
                                    hasIgnoredTags = false,
                                    showLanguageBadge = Global.getOnlyLanguage() == Language.ALL,
                                    sharedCoverModifier = Modifier.sharedGalleryCover(
                                        galleryId = g.id,
                                        clipShape = MaterialTheme.shapes.large
                                    ),
                                    onClick = { onOpenGallery(g) },
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = NClientMotion.quickTween(),
                                        fadeOutSpec = NClientMotion.exitTween(),
                                        placementSpec = NClientMotion.snappySpring()
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSortSheet) {
        BookshelfSortSheet(
            current = sortSpec,
            onApply = { next ->
                sortSpec = next
                prefs.edit()
                    .putString("status_sort_option", next.option.name)
                    .putBoolean("status_sort_desc", next.descending)
                    .apply()
                showSortSheet = false
            },
            onDismiss = { showSortSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatusManagerScreen(
    showBackButton: Boolean = true,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val statuses = remember { mutableStateListOf<Status>().apply { addAll(StatusManager.toList()) } }
    val statusCounts = remember { androidx.compose.runtime.mutableStateMapOf<String, Int>() }
    var editingStatus by remember { mutableStateOf<Status?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var deletingStatus by remember { mutableStateOf<Status?>(null) }
    var version by remember { mutableIntStateOf(0) }

    LaunchedEffect(version) {
        val (loadedStatuses, counts) = withContext(Dispatchers.IO) {
            val list = StatusManager.toList()
            val map = HashMap<String, Int>(list.size)
            list.forEach { st -> map[st.name] = Queries.StatusMangaTable.getCountPerStatus(st.name) }
            list to map
        }
        statuses.clear()
        statuses.addAll(loadedStatuses)
        statusCounts.clear()
        statusCounts.putAll(counts)
    }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.manage_statuses)) },
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreateDialog = true }) {
                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.create_new_status))
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = MdSpacing.xl * 2)
        ) {
            items(statuses, key = { it.name }) { st ->
                val count = statusCounts[st.name] ?: 0
                ListItem(
                    headlineContent = { Text(st.name, fontWeight = FontWeight.Medium) },
                    supportingContent = { Text(stringResource(R.string.galleries_count_format, count)) },
                    leadingContent = {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(st.color))
                        )
                    },
                    trailingContent = {
                        Row {
                            IconButton(onClick = { editingStatus = st }) {
                                Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.edit))
                            }
                            IconButton(onClick = { deletingStatus = st }) {
                                Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.delete))
                            }
                        }
                    },
                    modifier = Modifier.clickable { editingStatus = st }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            }
        }
    }

    if (showCreateDialog || editingStatus != null) {
        val target = editingStatus
        var statusName by remember(target) { mutableStateOf(target?.name ?: "") }
        val defaultPrimary = MaterialTheme.colorScheme.primary.toArgb()
        var chosenColorInt by remember(target) { mutableIntStateOf(target?.color ?: defaultPrimary) }
        var showPalette by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = {
                showCreateDialog = false
                editingStatus = null
            },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    text = stringResource(if (target == null) R.string.create_new_status else R.string.update_status),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(MdSpacing.md)) {
                    OutlinedTextField(
                        value = statusName,
                        onValueChange = { statusName = it },
                        label = { Text(stringResource(R.string.title)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FilledTonalButton(
                        onClick = { showPalette = true },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(chosenColorInt),
                            modifier = Modifier.size(20.dp)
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
                        if (statusName.trim().length >= 2) {
                            StatusManager.updateStatus(target, statusName.trim(), chosenColorInt)
                            version++
                        }
                        showCreateDialog = false
                        editingStatus = null
                    }
                ) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                FilledTonalButton(
                    shape = RoundedCornerShape(50),
                    onClick = {
                        showCreateDialog = false
                        editingStatus = null
                    }
                ) { Text(stringResource(R.string.cancel)) }
            }
        )

        if (showPalette) {
            Md3ColorPickerDialog(
                initialColor = chosenColorInt,
                onColorSelected = {
                    chosenColorInt = it
                    showPalette = false
                },
                onDismiss = { showPalette = false }
            )
        }
    }

    deletingStatus?.let { target ->
        Md3ConfirmDialog(
            title = stringResource(R.string.remove_status),
            message = "${target.name} · ${stringResource(R.string.are_you_sure)}",
            icon = Icons.Rounded.Delete,
            isDestructive = true,
            confirmText = stringResource(R.string.yes),
            dismissText = stringResource(R.string.no),
            onConfirm = {
                StatusManager.remove(target)
                deletingStatus = null
                version++
            },
            onDismiss = { deletingStatus = null }
        )
    }
}
