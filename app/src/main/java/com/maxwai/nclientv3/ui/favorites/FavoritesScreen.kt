package com.maxwai.nclientv3.ui.favorites

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maxwai.nclientv3.R
import com.maxwai.nclientv3.api.InspectorV3
import com.maxwai.nclientv3.api.SimpleGallery
import com.maxwai.nclientv3.api.components.Gallery
import com.maxwai.nclientv3.api.components.GenericGallery
import com.maxwai.nclientv3.api.enums.Language
import com.maxwai.nclientv3.async.database.Queries
import com.maxwai.nclientv3.async.downloader.DownloadGalleryV2
import com.maxwai.nclientv3.settings.AuthStore
import com.maxwai.nclientv3.settings.Global
import com.maxwai.nclientv3.ui.components.EmptyStateView
import com.maxwai.nclientv3.ui.components.GalleryCard
import com.maxwai.nclientv3.ui.components.GallerySkeletonGrid
import com.maxwai.nclientv3.ui.components.Md3ConfirmDialog
import com.maxwai.nclientv3.ui.components.ScrollToTopFab
import com.maxwai.nclientv3.ui.components.TrackScrollDirection
import com.maxwai.nclientv3.ui.components.WithTooltip
import com.maxwai.nclientv3.ui.components.computeAdaptiveColumns
import com.maxwai.nclientv3.ui.components.rememberStoragePermissionRequester
import com.maxwai.nclientv3.ui.components.sharedGalleryCover
import com.maxwai.nclientv3.ui.theme.MdSpacing
import com.maxwai.nclientv3.ui.theme.NClientMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    showBackButton: Boolean,
    onBack: () -> Unit,
    showDrawerButton: Boolean = false,
    onOpenDrawer: () -> Unit = {},
    onOpenGallery: (Gallery) -> Unit,
    onOpenSimpleGallery: ((SimpleGallery) -> Unit)? = null,
    onOpenOnlineFavorites: () -> Unit,
    onOpenApiKey: () -> Unit = {},
    onScrollDirectionChanged: (Boolean) -> Unit = {},
    bottomOverlayPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val gridState = rememberLazyGridState()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    TrackScrollDirection(gridState, onScrollDirectionChanged)

    var isOnlineTab by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showSearchBar by rememberSaveable { mutableStateOf(false) }
    var sortByTitle by rememberSaveable { mutableStateOf(false) }
    var totalCount by remember { mutableIntStateOf(0) }
    var loadedCount by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var showDownloadAllDialog by remember { mutableStateOf(false) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    val localGalleries = remember { mutableStateListOf<Gallery>() }
    val onlineGalleries = remember { mutableStateListOf<SimpleGallery>() }
    var onlinePage by remember { mutableIntStateOf(1) }
    var onlinePageCount by remember { mutableIntStateOf(1) }
    var onlineError by remember { mutableStateOf<String?>(null) }

    val pageSize = 40
    val hasValidKey = remember(reloadNonce, isOnlineTab) { AuthStore.hasValidApiKey(context) }

    val requestStoragePermission = rememberStoragePermissionRequester(
        onGranted = {
            localGalleries.forEach { DownloadGalleryV2.downloadGallery(context, it) }
            scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.download_gallery)) }
        }
    )

    suspend fun loadLocalPage(reset: Boolean) {
        if (isLoading) return
        isLoading = true
        val offset = if (reset) 0 else loadedCount
        val (count, chunk) = withContext(Dispatchers.IO) {
            val total = Queries.FavoriteTable.countFavorite(searchQuery.ifBlank { null })
            val items = ArrayList<Gallery>()
            Queries.FavoriteTable.getAllFavoriteGalleriesCursor(
                searchQuery,
                sortByTitle,
                pageSize,
                offset
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    do {
                        val g = Queries.GalleryTable.cursorToGallery(context, cursor)
                        if (g != null) items.add(g)
                    } while (cursor.moveToNext())
                }
            }
            total to items
        }
        if (reset) {
            localGalleries.clear()
            loadedCount = 0
        }
        localGalleries.addAll(chunk)
        loadedCount += chunk.size
        totalCount = count
        isLoading = false
    }

    fun loadOnlinePage(page: Int, reset: Boolean) {
        if (!hasValidKey) {
            onlineGalleries.clear()
            onlineError = context.getString(R.string.login_required_online_fav)
            isLoading = false
            return
        }
        isLoading = true
        onlineError = null
        val inspector = InspectorV3.favoriteInspector(
            context,
            searchQuery.ifBlank { null },
            page,
            object : InspectorV3.DefaultInspectorResponse() {
                override fun onSuccess(galleries: MutableList<GenericGallery>) {
                    val items = galleries.filterIsInstance<SimpleGallery>()
                    if (reset) onlineGalleries.clear()
                    onlineGalleries.addAll(items)
                    onlinePage = page
                    onlinePageCount = 1.coerceAtLeast(inspectorPageCountFallback(galleries))
                    isLoading = false
                }

                override fun onFailure(e: Exception) {
                    onlineError = context.getString(R.string.unable_to_connect_to_the_site)
                    isLoading = false
                }
            }
        )
        inspector.start()
    }

    LaunchedEffect(isOnlineTab, searchQuery, sortByTitle, reloadNonce) {
        if (isOnlineTab) {
            loadOnlinePage(1, reset = true)
        } else {
            loadLocalPage(reset = true)
        }
    }

    val shouldLoadMore by remember(isOnlineTab) {
        derivedStateOf {
            val info = gridState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            if (isOnlineTab) false
            else !isLoading && loadedCount < totalCount && info.totalItemsCount > 0 && lastVisible >= info.totalItemsCount - 6
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore && !isOnlineTab) {
            loadLocalPage(reset = false)
        }
    }

    val showScrollToTop by remember {
        derivedStateOf { gridState.firstVisibleItemIndex > 2 }
    }

    val colCount = computeAdaptiveColumns(
        windowWidthDp = configuration.screenWidthDp,
        isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE,
        portraitPref = Global.getColPortFavorite(),
        landscapePref = Global.getColLandFavorite()
    )

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ScrollToTopFab(
                visible = showScrollToTop,
                onClick = { scope.launch { gridState.animateScrollToItem(0) } },
                modifier = Modifier.padding(bottom = 8.dp)
            )
        },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                        }
                    } else if (showDrawerButton) {
                        IconButton(onClick = onOpenDrawer) {
                            Icon(Icons.Rounded.Menu, contentDescription = stringResource(R.string.navigation_drawer_open))
                        }
                    }
                },
                title = {
                    Column {
                        Text(
                            text = stringResource(if (isOnlineTab) R.string.online_favorites else R.string.local_favorites),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isOnlineTab) {
                            Text(
                                text = stringResource(R.string.galleries_count_format, totalCount),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
                actions = {
                    WithTooltip(stringResource(R.string.search)) {
                        IconButton(onClick = { showSearchBar = !showSearchBar }) {
                            Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.search))
                        }
                    }
                    if (!isOnlineTab) {
                        WithTooltip(if (sortByTitle) stringResource(R.string.sort_by_latest) else stringResource(R.string.sort_by_title)) {
                            IconButton(onClick = { sortByTitle = !sortByTitle }) {
                                Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = null)
                            }
                        }
                        WithTooltip(stringResource(R.string.random_manga)) {
                            IconButton(
                                enabled = localGalleries.isNotEmpty(),
                                onClick = { localGalleries.randomOrNull()?.let(onOpenGallery) }
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = stringResource(R.string.random_manga))
                            }
                        }
                        WithTooltip(stringResource(R.string.download_all_galleries)) {
                            IconButton(
                                enabled = localGalleries.isNotEmpty(),
                                onClick = { showDownloadAllDialog = true }
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = stringResource(R.string.download_all_galleries))
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        val gridBottomPad by animateDpAsState(
            targetValue = innerPadding.calculateBottomPadding() + bottomOverlayPadding + MdSpacing.xl,
            animationSpec = NClientMotion.snappySpring(),
            label = "favBottomPad"
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MdSpacing.md, vertical = 6.dp)
            ) {
                SegmentedButton(
                    selected = !isOnlineTab,
                    onClick = { isOnlineTab = false },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) {
                    Text(stringResource(R.string.local_favorites))
                }
                SegmentedButton(
                    selected = isOnlineTab,
                    onClick = { isOnlineTab = true },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) {
                    Text(stringResource(R.string.online_favorites))
                }
            }

            AnimatedVisibility(
                visible = showSearchBar,
                enter = expandVertically(NClientMotion.expressiveSpring()) + fadeIn(),
                exit = shrinkVertically(NClientMotion.snappySpring()) + fadeOut()
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = MdSpacing.md, vertical = MdSpacing.xs),
                    placeholder = { Text(stringResource(R.string.search)) },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = null)
                            }
                        }
                    }
                )
            }

            PullToRefreshBox(
                isRefreshing = isLoading && (localGalleries.isNotEmpty() || onlineGalleries.isNotEmpty()),
                onRefresh = { reloadNonce++ },
                state = rememberPullToRefreshState(),
                modifier = Modifier.fillMaxSize()
            ) {
                val activeEmpty = if (isOnlineTab) onlineGalleries.isEmpty() else localGalleries.isEmpty()
                val targetState = when {
                    isLoading && activeEmpty -> "skeleton"
                    !isLoading && activeEmpty -> "empty_${isOnlineTab}_${hasValidKey}"
                    else -> "list_$isOnlineTab"
                }
                AnimatedContent(
                    targetState = targetState,
                    transitionSpec = {
                        (fadeIn(NClientMotion.enterTween()) + scaleIn(initialScale = 0.98f)) togetherWith
                            fadeOut(NClientMotion.exitTween())
                    },
                    label = "favContent"
                ) { st ->
                    val pad = PaddingValues(
                        start = MdSpacing.sm,
                        end = MdSpacing.sm,
                        top = MdSpacing.sm,
                        bottom = gridBottomPad
                    )
                    when {
                        st == "skeleton" -> GallerySkeletonGrid(columns = colCount, contentPadding = pad)
                        st.startsWith("empty_") -> EmptyStateView(
                            icon = if (isOnlineTab) Icons.Rounded.Cloud else Icons.Rounded.FavoriteBorder,
                            title = if (isOnlineTab && !hasValidKey) {
                                stringResource(R.string.login_required_online_fav)
                            } else {
                                onlineError ?: stringResource(R.string.no_entry_found)
                            },
                            actionLabel = if (isOnlineTab && !hasValidKey) {
                                stringResource(R.string.setting_api_key_title)
                            } else {
                                stringResource(R.string.retry)
                            },
                            onAction = {
                                if (isOnlineTab && !hasValidKey) onOpenApiKey() else reloadNonce++
                            }
                        )
                        isOnlineTab -> LazyVerticalGrid(
                            columns = GridCells.Fixed(colCount),
                            state = gridState,
                            contentPadding = pad,
                            horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(MdSpacing.sm),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(
                                items = onlineGalleries,
                                key = { "ofav_${it.id}" },
                                contentType = { "online_fav_card" }
                            ) { sg ->
                                val statusColor = remember(sg.id) {
                                    Queries.StatusMangaTable.getStatus(sg.id).color
                                }
                                GalleryCard(
                                    title = sg.title,
                                    thumbnailModel = sg.thumbnail,
                                    language = sg.language,
                                    statusColorInt = statusColor,
                                    hasIgnoredTags = sg.hasIgnoredTags(""),
                                    showLanguageBadge = Global.getOnlyLanguage() == Language.ALL,
                                    sharedCoverModifier = Modifier.sharedGalleryCover(sg.id),
                                    onClick = {
                                        if (onOpenSimpleGallery != null) {
                                            onOpenSimpleGallery(sg)
                                        } else {
                                            InspectorV3.galleryInspector(
                                                context,
                                                sg.id,
                                                object : InspectorV3.DefaultInspectorResponse() {
                                                    override fun onSuccess(galleries: MutableList<GenericGallery>) {
                                                        (galleries.firstOrNull() as? Gallery)?.let(onOpenGallery)
                                                    }
                                                }
                                            ).start()
                                        }
                                    }
                                )
                            }
                        }
                        else -> LazyVerticalGrid(
                            columns = GridCells.Fixed(colCount),
                            state = gridState,
                            contentPadding = pad,
                            horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(MdSpacing.sm),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(
                                items = localGalleries,
                                key = { "fav_${it.id}" },
                                contentType = { "favorite_card" }
                            ) { gallery ->
                                val statusColor = remember(gallery.id) {
                                    Queries.StatusMangaTable.getStatus(gallery.id).color
                                }
                                GalleryCard(
                                    title = gallery.title,
                                    thumbnailModel = gallery.thumbnail,
                                    language = gallery.language,
                                    pageCount = gallery.pageCount,
                                    statusColorInt = statusColor,
                                    hasIgnoredTags = gallery.hasIgnoredTags(emptySet()),
                                    showLanguageBadge = Global.getOnlyLanguage() == Language.ALL,
                                    sharedCoverModifier = Modifier.sharedGalleryCover(gallery.id),
                                    onClick = { onOpenGallery(gallery) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDownloadAllDialog) {
        Md3ConfirmDialog(
            title = stringResource(R.string.download_all_galleries),
            message = stringResource(R.string.galleries_count_format, localGalleries.size),
            icon = Icons.Rounded.Download,
            onConfirm = {
                showDownloadAllDialog = false
                requestStoragePermission()
            },
            onDismiss = { showDownloadAllDialog = false }
        )
    }
}

private fun inspectorPageCountFallback(items: List<GenericGallery>): Int = if (items.isEmpty()) 1 else 2
