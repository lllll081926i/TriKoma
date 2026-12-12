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
import com.maxwai.nclientv3.components.status.Status
import com.maxwai.nclientv3.components.status.StatusManager
import com.maxwai.nclientv3.settings.AuthStateStore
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarkScreen(
    showBackButton: Boolean,
    onBack: () -> Unit,
    onOpenInspector: (InspectorV3) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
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
                                scope.launch(Dispatchers.IO) {
                                    bm.deleteBookmark()
                                    withContext(Dispatchers.Main) { version++ }
                                }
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
    val searchHistory = remember { mutableStateListOf<String>() }
    var isLoading by remember { mutableStateOf(true) }
    var showClearDialog by remember { mutableStateOf(false) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(reloadNonce) {
        val (viewed, searches, colors) = withContext(Dispatchers.IO) {
            val g = Queries.HistoryTable.getHistory().distinctBy { it.id }
            val s = Queries.SearchHistoryTable.getAll(context.applicationContext, 50)
            val colorMap = Queries.StatusMangaTable.getStatusesForIds(g.map { it.id })
                .mapValues { (_, st) -> st.color }
            Triple(g, s, colorMap)
        }
        viewedGalleries.clear()
        viewedGalleries.addAll(viewed)
        statusColors.clear()
        statusColors.putAll(colors)
        searchHistory.clear()
        searchHistory.addAll(searches)
        isLoading = false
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
        if (isLoading && viewedGalleries.isEmpty() && searchHistory.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter))
            }
        } else if (viewedGalleries.isEmpty() && searchHistory.isEmpty()) {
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
                    items(viewedGalleries, key = { "hist_${it.id}" }) { sg ->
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
                        key = { "sh_$it" }
                    ) { entry ->
                        ListItem(
                            headlineContent = { Text(entry, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            leadingContent = { Icon(Icons.Rounded.History, contentDescription = null) },
                            trailingContent = {
                                IconButton(onClick = {
                                    searchHistory.remove(entry)
                                    scope.launch(Dispatchers.IO) { Queries.SearchHistoryTable.delete(entry) }
                                }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.delete))
                                }
                            },
                            modifier = Modifier.animateItem()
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
                    Queries.SearchHistoryTable.clear(context.applicationContext)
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
    val searchHistory = remember { mutableStateListOf<String>() }
    val bookmarks = remember { mutableStateListOf<Bookmark>() }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(reloadNonce) {
        val loaded = withContext(Dispatchers.IO) {
            val g = Queries.HistoryTable.getHistory().distinctBy { it.id }
            val s = Queries.SearchHistoryTable.getAll(context.applicationContext, 50)
            val b = Queries.BookmarkTable.getBookmarks()
            val colorMap = Queries.StatusMangaTable.getStatusesForIds(g.map { it.id })
                .mapValues { (_, st) -> st.color }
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
        isLoading = false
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
                    if (isLoading && viewedGalleries.isEmpty() && searchHistory.isEmpty()) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    } else if (viewedGalleries.isEmpty() && searchHistory.isEmpty()) {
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
                                item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }, key = "rh_hdr_viewed") {
                                    Text(
                                        text = stringResource(R.string.viewed_history),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(MdSpacing.xs)
                                    )
                                }
                                items(viewedGalleries, key = { "rh_${it.id}" }) { sg ->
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
                                item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }, key = "rh_hdr_search") {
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
                                    key = { "rsh_$it" }
                                ) { entry ->
                                    ListItem(
                                        headlineContent = { Text(entry, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        leadingContent = { Icon(Icons.Rounded.History, contentDescription = null) },
                                        trailingContent = {
                                            IconButton(onClick = {
                                                searchHistory.remove(entry)
                                                scope.launch(Dispatchers.IO) { Queries.SearchHistoryTable.delete(entry) }
                                            }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.delete))
                                            }
                                        },
                                        modifier = Modifier
                                            .animateItem()
                                            .clickable {
                                                scope.launch(Dispatchers.IO) {
                                                    val insp = InspectorV3.searchInspector(
                                                        context.applicationContext, entry, null, 1, Global.getSortType(), null, null
                                                    )
                                                    withContext(Dispatchers.Main) { onOpenInspector(insp) }
                                                }
                                            }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    if (isLoading && bookmarks.isEmpty()) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    } else if (bookmarks.isEmpty()) {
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
                                            scope.launch(Dispatchers.IO) {
                                                bm.deleteBookmark()
                                                withContext(Dispatchers.Main) { reloadNonce++ }
                                            }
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
                    Queries.SearchHistoryTable.clear(context.applicationContext)
                    withContext(Dispatchers.Main) { reloadNonce++ }
                }
            },
            onDismiss = { showClearDialog = false }
        )
    }
}

