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
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                statuses.clear()
                statuses.addAll(StatusManager.toList())
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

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
                    icon = Icons.AutoMirrored.Rounded.Label,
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
                    val status = statuses.getOrNull(page) ?: return@HorizontalPager
                    var sortedPageGalleries by remember(status.name) { mutableStateOf<List<Gallery>>(emptyList()) }
                    var loading by remember(status.name) { mutableStateOf(true) }

                    LaunchedEffect(status.name, searchQuery, sortSpec) {
                        if (searchQuery.isNotBlank()) kotlinx.coroutines.delay(180)
                        loading = true
                        val sorted = withContext(Dispatchers.IO) {
                            // Uses 1 batched tag JOIN query instead of N+1 per-row SQLite queries!
                            val list = Queries.StatusMangaTable.getGalleriesOfStatus(context.applicationContext, status.name, searchQuery, false)
                            val rMap = Queries.ResumeTable.getPagesForIds(list.map { it.id })
                            sortGalleryBookshelf(list, sortSpec, rMap)
                        }
                        sortedPageGalleries = sorted
                        loading = false
                    }

                    if (loading && sortedPageGalleries.isEmpty()) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    } else if (sortedPageGalleries.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.AutoMirrored.Rounded.Label,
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
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                statuses.clear()
                statuses.addAll(StatusManager.toList())
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }
    val scope = rememberCoroutineScope()
    val statusCounts = remember { androidx.compose.runtime.mutableStateMapOf<String, Int>() }
    var editingStatus by remember { mutableStateOf<Status?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var deletingStatus by remember { mutableStateOf<Status?>(null) }
    var version by remember { mutableIntStateOf(0) }

    LaunchedEffect(version) {
        val (loadedStatuses, counts) = withContext(Dispatchers.IO) {
            val list = StatusManager.toList()
            val map = Queries.StatusMangaTable.getAllCounts()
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
        if (statuses.isEmpty()) {
            EmptyStateView(
                icon = Icons.AutoMirrored.Rounded.Label,
                title = stringResource(R.string.no_entry_found),
                modifier = Modifier.padding(innerPadding)
            )
        } else {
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
                        modifier = Modifier
                            .animateItem()
                            .clickable { editingStatus = st }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                }
            }
        }
    }

    if (showCreateDialog || editingStatus != null) {
        val target = editingStatus
        var statusName by remember(target) { mutableStateOf(target?.name ?: "") }
        var isDuplicateError by remember(target) { mutableStateOf(false) }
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
                        onValueChange = {
                            statusName = it
                            isDuplicateError = false
                        },
                        label = { Text(stringResource(R.string.title)) },
                        isError = isDuplicateError,
                        supportingText = if (isDuplicateError) ({ Text(stringResource(R.string.duplicated_name)) }) else null,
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
                    enabled = statusName.trim().length >= 2,
                    shape = RoundedCornerShape(50),
                    onClick = {
                        val trimmed = statusName.trim()
                        val duplicate = StatusManager.getByName(trimmed)
                        if (trimmed.length >= 2 && (duplicate == null || (target != null && target.name == trimmed))) {
                            scope.launch(Dispatchers.IO) {
                                StatusManager.updateStatus(target, trimmed, chosenColorInt)
                                withContext(Dispatchers.Main) { version++ }
                            }
                            showCreateDialog = false
                            editingStatus = null
                        } else {
                            isDuplicateError = true
                        }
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
                deletingStatus = null
                scope.launch(Dispatchers.IO) {
                    StatusManager.remove(target)
                    withContext(Dispatchers.Main) { version++ }
                }
            },
            onDismiss = { deletingStatus = null }
        )
    }
}
