package com.maxwai.nclientv3.ui.downloads

import android.content.res.Configuration
import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maxwai.nclientv3.ui.components.isScrollingUp
import com.maxwai.nclientv3.R
import com.maxwai.nclientv3.api.enums.Language
import com.maxwai.nclientv3.api.enums.TagType
import com.maxwai.nclientv3.api.local.LocalGallery
import com.maxwai.nclientv3.api.local.LocalSortType
import com.maxwai.nclientv3.async.converters.CreatePdfOrZip
import com.maxwai.nclientv3.async.database.Queries
import com.maxwai.nclientv3.async.downloader.DownloadGalleryV2
import com.maxwai.nclientv3.async.downloader.DownloadObserver
import com.maxwai.nclientv3.async.downloader.DownloadQueue
import com.maxwai.nclientv3.async.downloader.GalleryDownloaderV2
import com.maxwai.nclientv3.components.status.StatusManager
import com.maxwai.nclientv3.settings.Global
import com.maxwai.nclientv3.ui.components.EmptyStateView
import com.maxwai.nclientv3.ui.components.GlideAsyncImage
import com.maxwai.nclientv3.ui.components.Md3ChoiceBottomSheet
import com.maxwai.nclientv3.ui.components.Md3ConfirmDialog
import com.maxwai.nclientv3.ui.components.Md3SheetChoice
import com.maxwai.nclientv3.ui.components.ScrollToTopFab
import com.maxwai.nclientv3.ui.components.TrackScrollDirection
import com.maxwai.nclientv3.ui.components.WithTooltip
import com.maxwai.nclientv3.ui.components.computeAdaptiveColumns
import com.maxwai.nclientv3.ui.components.rememberNotificationPermissionRequester
import com.maxwai.nclientv3.ui.components.rememberStoragePermissionRequester
import com.maxwai.nclientv3.ui.components.sharedGalleryCover
import com.maxwai.nclientv3.ui.theme.MdSpacing
import com.maxwai.nclientv3.ui.theme.NClientMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(
    showBackButton: Boolean,
    onBack: () -> Unit,
    showDrawerButton: Boolean = false,
    onOpenDrawer: () -> Unit = {},
    onOpenLocalGallery: (LocalGallery) -> Unit,
    onScrollDirectionChanged: (Boolean) -> Unit = {},
    bottomOverlayPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val gridState = rememberLazyGridState()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    TrackScrollDirection(gridState, onScrollDirectionChanged)

    var currentFolder by remember { mutableStateOf(Global.DOWNLOADFOLDER) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showSearchBar by rememberSaveable { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var showFolderSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showPdfConfirmDialog by remember { mutableStateOf(false) }
    var showZipConfirmDialog by remember { mutableStateOf(false) }
    var pendingExportJob by remember { mutableStateOf<Pair<List<LocalGallery>, Boolean>?>(null) }

    val localGalleries = remember { mutableStateListOf<LocalGallery>() }
    val statusColors = remember { androidx.compose.runtime.mutableStateMapOf<Int, Int>() }
    val folderSizes = remember { androidx.compose.runtime.mutableStateMapOf<String, Long>() }
    val folderLastModified = remember { androidx.compose.runtime.mutableStateMapOf<String, Long>() }
    val resumePages = remember { androidx.compose.runtime.mutableStateMapOf<Int, Int>() }
    val activeDownloaders = remember { mutableStateListOf<GalleryDownloaderV2>() }
    var isScanning by remember { mutableStateOf(false) }
    var sortType by remember { mutableStateOf(Global.getLocalSortType()) }
    var randomSeed by remember { mutableIntStateOf(0) }
    var downloadTick by remember { mutableIntStateOf(0) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    // 每次返回下载页时同步设置里的新下载路径
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                val latest = Global.DOWNLOADFOLDER
                if (latest != null && latest != currentFolder) {
                    currentFolder = latest
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    // O(1) lookup selected keys ("local:<dirPath>" or "dl:<id>")
    var selectedKeys by remember { mutableStateOf(emptySet<String>()) }
    val inSelectionMode = selectedKeys.isNotEmpty()

    BackHandler(enabled = inSelectionMode || showSearchBar) {
        if (inSelectionMode) {
            selectedKeys = emptySet()
        } else if (showSearchBar) {
            showSearchBar = false
            searchQuery = ""
        }
    }

    val requestStoragePermission = rememberStoragePermissionRequester(
        onGranted = { reloadNonce++ }
    )
    val requestNotificationThenExport = rememberNotificationPermissionRequester { _ ->
        val job = pendingExportJob
        pendingExportJob = null
        if (job != null) {
            val (items, isPdf) = job
            items.forEach { CreatePdfOrZip.startWork(context, it, isPdf) }
            scope.launch {
                snackbarHostState.showSnackbar(
                    context.getString(if (isPdf) R.string.writing_pdf else R.string.created_zip, items.size)
                )
            }
        }
    }

    // Observe DownloadQueue updates live (线程安全 AtomicLong 节流)
    DisposableEffect(Unit) {
        val lastUiPush = java.util.concurrent.atomic.AtomicLong(0L)
        val observer = object : DownloadObserver {
            private fun postTick(force: Boolean) {
                val now = android.os.SystemClock.uptimeMillis()
                val prev = lastUiPush.get()
                if (!force && now - prev < 160L) return
                if (force || lastUiPush.compareAndSet(prev, now)) {
                    if (force) lastUiPush.set(now)
                    scope.launch(Dispatchers.Main) { downloadTick++ }
                }
            }
            override fun triggerStartDownload(downloader: GalleryDownloaderV2) = postTick(true)
            override fun triggerUpdateProgress(downloader: GalleryDownloaderV2, reach: Int, total: Int) =
                postTick(reach >= total)
            override fun triggerEndDownload(downloader: GalleryDownloaderV2) {
                scope.launch(Dispatchers.Main) { reloadNonce++ }
            }
            override fun triggerCancelDownload(downloader: GalleryDownloaderV2) {
                scope.launch(Dispatchers.Main) { reloadNonce++ }
            }
            override fun triggerPauseDownload(downloader: GalleryDownloaderV2) = postTick(true)
        }
        DownloadQueue.addObserver(observer)
        onDispose { DownloadQueue.removeObserver(observer) }
    }

    // 单遍扫描目录 + 批量查询 SQLite（消除双重 listFiles() 与 2N 次 SQLite 查询！）
    LaunchedEffect(currentFolder, reloadNonce) {
        isScanning = true
        val scanResult = withContext(Dispatchers.IO) {
            Global.initStorage(context)
            val targetDir = currentFolder ?: Global.DOWNLOADFOLDER
            val result = ArrayList<LocalGallery>()
            val sizeMap = HashMap<String, Long>()
            val modifiedMap = HashMap<String, Long>()
            targetDir?.listFiles()?.forEach { file ->
                if (file.isDirectory) {
                    val lg = LocalGallery(file)
                    if (lg.isValid) {
                        result.add(lg)
                        val gf = lg.galleryFolder
                        sizeMap[file.absolutePath] = gf?.totalSizeBytes ?: 0L
                        modifiedMap[file.absolutePath] = gf?.lastModifiedMs ?: 0L
                    }
                }
            }
            val validIds = result.mapNotNull { it.id.takeIf { id -> id > 0 } }
            val colorMap = Queries.StatusMangaTable.getStatusesForIds(validIds)
                .mapValues { (_, st) -> st.color }
            val resumeMap = Queries.ResumeTable.getPagesForIds(validIds)
            listOf(result, colorMap, sizeMap, resumeMap, modifiedMap)
        }
        @Suppress("UNCHECKED_CAST")
        val scanned = scanResult[0] as List<LocalGallery>
        @Suppress("UNCHECKED_CAST")
        val colors = scanResult[1] as Map<Int, Int>
        @Suppress("UNCHECKED_CAST")
        val sizes = scanResult[2] as Map<String, Long>
        @Suppress("UNCHECKED_CAST")
        val resumes = scanResult[3] as Map<Int, Int>
        @Suppress("UNCHECKED_CAST")
        val modifieds = scanResult[4] as Map<String, Long>

        localGalleries.clear()
        localGalleries.addAll(scanned)
        statusColors.clear()
        statusColors.putAll(colors)
        folderSizes.clear()
        folderSizes.putAll(sizes)
        folderLastModified.clear()
        folderLastModified.putAll(modifieds)
        resumePages.clear()
        resumePages.putAll(resumes)
        activeDownloaders.clear()
        activeDownloaders.addAll(DownloadQueue.getDownloaders().toList())
        isScanning = false
    }

    // Refresh downloaders list whenever downloadTick bumps
    LaunchedEffect(downloadTick) {
        activeDownloaders.clear()
        activeDownloaders.addAll(DownloadQueue.getDownloaders().toList())
    }

    val sortedFilteredGalleries by remember(localGalleries.size, searchQuery, sortType, randomSeed, reloadNonce) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase(Locale.US)
            val filtered = if (q.isEmpty()) localGalleries.toList() else {
                localGalleries.filter { it.title.lowercase(Locale.US).contains(q) }
            }
            val comparator: Comparator<LocalGallery> = when (sortType.type) {
                LocalSortType.Type.DATE -> compareBy { folderLastModified[it.directory.absolutePath] ?: 0L }
                LocalSortType.Type.PAGE_COUNT -> compareBy { it.pageCount }
                LocalSortType.Type.TITLE -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }
                LocalSortType.Type.ARTIST -> compareBy(String.CASE_INSENSITIVE_ORDER) {
                    it.galleryData?.tags?.retrieveForType(TagType.ARTIST)?.firstOrNull()?.name ?: "\uFFFF"
                }
                LocalSortType.Type.GROUP -> compareBy(String.CASE_INSENSITIVE_ORDER) {
                    it.galleryData?.tags?.retrieveForType(TagType.GROUP)?.firstOrNull()?.name ?: "\uFFFF"
                }
                LocalSortType.Type.ID -> compareBy { it.id }
                LocalSortType.Type.FOLDER_SIZE -> compareBy { folderSizes[it.directory.absolutePath] ?: 0L }
                LocalSortType.Type.READING_PROGRESS -> compareBy<LocalGallery> { lg ->
                    val p = resumePages[lg.id] ?: -1
                    if (p <= 0 || lg.pageCount <= 0) -1f else p.toFloat() / lg.pageCount.toFloat()
                }.thenBy { resumePages[it.id] ?: -1 }
                LocalSortType.Type.RANDOM -> compareBy { (it.directory.hashCode() * 2654435761L) xor randomSeed.toLong() }
            }
            val sorted = filtered.sortedWith(comparator)
            if (sortType.descending && sortType.type != LocalSortType.Type.RANDOM) sorted.reversed() else sorted
        }
    }

    val filteredDownloaders by remember(activeDownloaders.size, searchQuery, downloadTick) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase(Locale.US)
            if (q.isEmpty()) activeDownloaders.toList() else {
                activeDownloaders.filter { it.pathTitle.lowercase(Locale.US).contains(q) }
            }
        }
    }

    val colCount = computeAdaptiveColumns(
        windowWidthDp = configuration.screenWidthDp,
        isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE,
        portraitPref = Global.getColPortDownload(),
        landscapePref = Global.getColLandDownload()
    )

    val showScrollToTop by remember {
        derivedStateOf { gridState.firstVisibleItemIndex > 3 }
    }

    fun localKey(lg: LocalGallery) = "local:${lg.directory.absolutePath}"
    fun dlKey(d: GalleryDownloaderV2) = "dl:${d.id}:${d.pathTitle}"

    val selectedLocalGalleries = remember(selectedKeys, localGalleries.size) {
        localGalleries.filter { localKey(it) in selectedKeys }
    }
    val selectedDownloaders = remember(selectedKeys, activeDownloaders.size) {
        activeDownloaders.filter { dlKey(it) in selectedKeys }
    }

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(MdSpacing.sm),
                modifier = Modifier.padding(bottom = bottomOverlayPadding + 8.dp)
            ) {
                ScrollToTopFab(
                    visible = showScrollToTop,
                    onClick = { scope.launch { gridState.animateScrollToItem(0) } }
                )
            }
        },
        topBar = {
            AnimatedContent(
                targetState = inSelectionMode,
                transitionSpec = {
                    (fadeIn(NClientMotion.enterTween()) + scaleIn(initialScale = 0.98f)) togetherWith
                        fadeOut(NClientMotion.exitTween())
                },
                label = "dlTopBar"
            ) { selectionActive ->
            if (selectionActive) {
                TopAppBar(
                    title = { Text(stringResource(R.string.selected_count_format, selectedKeys.size)) },
                    navigationIcon = {
                        IconButton(onClick = { selectedKeys = emptySet() }) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.clear_selection))
                        }
                    },
                    actions = {
                        WithTooltip(stringResource(R.string.select_all)) {
                            IconButton(onClick = {
                                val all = HashSet<String>()
                                sortedFilteredGalleries.forEach { all.add(localKey(it)) }
                                filteredDownloaders.forEach { all.add(dlKey(it)) }
                                selectedKeys = all
                            }) {
                                Icon(Icons.Rounded.SelectAll, contentDescription = stringResource(R.string.select_all))
                            }
                        }
                        if (selectedDownloaders.isNotEmpty()) {
                            WithTooltip(stringResource(R.string.start_selected_downloads)) {
                                IconButton(onClick = {
                                    selectedDownloaders.forEach { d ->
                                        if (d.status == GalleryDownloaderV2.Status.PAUSED) {
                                            d.status = GalleryDownloaderV2.Status.NOT_STARTED
                                        }
                                    }
                                    DownloadGalleryV2.startWork(context)
                                    downloadTick++
                                }) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = stringResource(R.string.start_selected_downloads))
                                }
                            }
                            WithTooltip(stringResource(R.string.pause_selected_downloads)) {
                                IconButton(onClick = {
                                    selectedDownloaders.forEach { d -> d.status = GalleryDownloaderV2.Status.PAUSED }
                                    downloadTick++
                                }) {
                                    Icon(Icons.Rounded.Pause, contentDescription = stringResource(R.string.pause_selected_downloads))
                                }
                            }
                        }
                        if (selectedLocalGalleries.isNotEmpty() && CreatePdfOrZip.hasPDFCapabilities()) {
                            WithTooltip(stringResource(R.string.create_pdf)) {
                                IconButton(onClick = { showPdfConfirmDialog = true }) {
                                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = stringResource(R.string.create_pdf))
                                }
                            }
                        }
                        if (selectedLocalGalleries.isNotEmpty()) {
                            WithTooltip(stringResource(R.string.create_zip)) {
                                IconButton(onClick = { showZipConfirmDialog = true }) {
                                    Icon(Icons.Rounded.Archive, contentDescription = stringResource(R.string.create_zip))
                                }
                            }
                        }
                        WithTooltip(stringResource(R.string.delete)) {
                            IconButton(onClick = { showDeleteDialog = true }) {
                                Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.delete), tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                )
            } else {
                TopAppBar(
                    title = {
                        Column {
                            Text(stringResource(R.string.downloaded_manga), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = stringResource(
                                    R.string.local_and_active_format,
                                    sortedFilteredGalleries.size,
                                    filteredDownloaders.size
                                ),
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
                        } else if (showDrawerButton) {
                            IconButton(onClick = onOpenDrawer) {
                                Icon(Icons.Rounded.Menu, contentDescription = stringResource(R.string.navigation_drawer_open))
                            }
                        }
                    },
                    scrollBehavior = scrollBehavior,
                    actions = {
                        WithTooltip(stringResource(R.string.search)) {
                            IconButton(onClick = {
                                if (showSearchBar) {
                                    showSearchBar = false
                                    searchQuery = ""
                                } else {
                                    showSearchBar = true
                                }
                            }) {
                                Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.search))
                            }
                        }
                        WithTooltip(stringResource(R.string.random_manga)) {
                            IconButton(
                                enabled = sortedFilteredGalleries.isNotEmpty(),
                                onClick = {
                                    sortedFilteredGalleries.randomOrNull()?.let(onOpenLocalGallery)
                                }
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = stringResource(R.string.random_manga))
                            }
                        }
                        WithTooltip(stringResource(R.string.sort_select_type)) {
                            IconButton(onClick = { showSortSheet = true }) {
                                Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = stringResource(R.string.sort_select_type))
                            }
                        }
                        WithTooltip(stringResource(R.string.retry)) {
                            IconButton(onClick = { reloadNonce++ }) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null)
                            }
                        }
                    }
                )
            }
            }
        }
    ) { innerPadding ->
        val gridBottomPad by animateDpAsState(
            targetValue = innerPadding.calculateBottomPadding() + bottomOverlayPadding + MdSpacing.xl,
            animationSpec = NClientMotion.snappySpring(),
            label = "dlBottomPad"
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
        ) {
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
                    shape = MaterialTheme.shapes.extraLarge,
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

            if (isScanning) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (!Global.hasStoragePermission(context)) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(MdSpacing.md),
                        modifier = Modifier.padding(MdSpacing.lg)
                    ) {
                        Icon(
                            Icons.Rounded.Folder,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.request_storage_manager_summary),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Button(onClick = requestStoragePermission) {
                            Text(stringResource(R.string.ok))
                        }
                    }
                }
            } else if (!isScanning && filteredDownloaders.isEmpty() && sortedFilteredGalleries.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Rounded.Download,
                    title = stringResource(R.string.no_entry_found),
                    actionLabel = stringResource(R.string.retry),
                    onAction = { reloadNonce++ }
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(colCount),
                    state = gridState,
                    contentPadding = PaddingValues(
                        start = MdSpacing.sm,
                        end = MdSpacing.sm,
                        top = MdSpacing.sm,
                        bottom = gridBottomPad
                    ),
                    horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(MdSpacing.sm),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (filteredDownloaders.isNotEmpty()) {
                        items(
                            items = filteredDownloaders,
                            key = { "dl_${it.id}_${it.pathTitle}" },
                            contentType = { "active_download" },
                            span = { GridItemSpan(maxLineSpan) }
                        ) { downloader ->
                            val key = dlKey(downloader)
                            val selected = key in selectedKeys
                            ActiveDownloaderCard(
                                downloader = downloader,
                                isSelected = selected,
                                inSelectionMode = inSelectionMode,
                                onToggleSelect = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    selectedKeys = if (selected) selectedKeys - key else selectedKeys + key
                                },
                                onTogglePlayPause = {
                                    when (downloader.status) {
                                        GalleryDownloaderV2.Status.PAUSED -> {
                                            downloader.status = GalleryDownloaderV2.Status.NOT_STARTED
                                            DownloadGalleryV2.startWork(context)
                                        }
                                        GalleryDownloaderV2.Status.DOWNLOADING -> {
                                            downloader.status = GalleryDownloaderV2.Status.PAUSED
                                        }
                                        GalleryDownloaderV2.Status.NOT_STARTED -> {
                                            DownloadQueue.givePriority(downloader)
                                        }
                                        else -> {}
                                    }
                                    downloadTick++
                                },
                                onCancel = {
                                    activeDownloaders.remove(downloader)
                                    scope.launch(Dispatchers.IO) {
                                        DownloadQueue.remove(downloader, true)
                                    }
                                },
                                modifier = Modifier.animateItem(
                                    fadeInSpec = NClientMotion.enterTween(),
                                    fadeOutSpec = NClientMotion.exitTween(),
                                    placementSpec = NClientMotion.snappySpring()
                                )
                            )
                        }
                    }

                    items(
                        items = sortedFilteredGalleries,
                        key = { "lg_${it.directory.absolutePath}" },
                        contentType = { "local_gallery" }
                    ) { lg ->
                        val key = localKey(lg)
                        val selected = key in selectedKeys
                        val statusColor = statusColors[lg.id] ?: 0
                        LocalGalleryGridCard(
                            gallery = lg,
                            statusColor = statusColor,
                            isSelected = selected,
                            onClick = {
                                if (inSelectionMode) {
                                    selectedKeys = if (selected) selectedKeys - key else selectedKeys + key
                                } else {
                                    onOpenLocalGallery(lg)
                                }
                            },
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                selectedKeys = if (selected) selectedKeys - key else selectedKeys + key
                            },
                            modifier = Modifier.animateItem(
                                fadeInSpec = NClientMotion.enterTween(),
                                fadeOutSpec = NClientMotion.exitTween(),
                                placementSpec = NClientMotion.snappySpring()
                            )
                        )
                    }
                }
            }
        }
    }

    if (showSortSheet) {
        LocalSortSheet(
            currentSort = sortType,
            onSelect = { newSort ->
                sortType = newSort
                if (newSort.type == LocalSortType.Type.RANDOM) {
                    randomSeed = (System.nanoTime() and 0x7FFFFFFF).toInt()
                }
                Global.setLocalSortType(context, newSort)
                showSortSheet = false
                scope.launch { gridState.animateScrollToItem(0) }
            },
            onDismiss = { showSortSheet = false }
        )
    }

    if (showDeleteDialog) {
        val names = buildString {
            selectedDownloaders.forEach { appendLine(it.title) }
            selectedLocalGalleries.forEach { appendLine(it.title) }
        }
        Md3ConfirmDialog(
            title = stringResource(R.string.delete_galleries),
            message = names.trim(),
            icon = Icons.Rounded.Delete,
            isDestructive = true,
            confirmText = stringResource(R.string.yes),
            dismissText = stringResource(R.string.no),
            onConfirm = {
                val toDelLocal = selectedLocalGalleries.toList()
                val toDelDl = selectedDownloaders.toList()
                selectedKeys = emptySet()
                showDeleteDialog = false
                scope.launch(Dispatchers.IO) {
                    toDelDl.forEach { DownloadQueue.remove(it, true) }
                    toDelLocal.forEach { Global.recursiveDelete(it.directory) }
                    withContext(Dispatchers.Main) { reloadNonce++ }
                }
            },
            onDismiss = { showDeleteDialog = false }
        )
    }

    if (showPdfConfirmDialog || showZipConfirmDialog) {
        val isPdf = showPdfConfirmDialog
        Md3ConfirmDialog(
            title = stringResource(if (isPdf) R.string.create_pdf else R.string.create_zip),
            message = selectedLocalGalleries.joinToString("\n") { it.title },
            icon = if (isPdf) Icons.Rounded.PictureAsPdf else Icons.Rounded.Archive,
            confirmText = stringResource(R.string.yes),
            dismissText = stringResource(R.string.no),
            onConfirm = {
                val items = selectedLocalGalleries.toList()
                selectedKeys = emptySet()
                showPdfConfirmDialog = false
                showZipConfirmDialog = false
                pendingExportJob = items to isPdf
                requestNotificationThenExport()
            },
            onDismiss = {
                showPdfConfirmDialog = false
                showZipConfirmDialog = false
            }
        )
    }
}

@Composable
private fun ActiveDownloaderCard(
    downloader: GalleryDownloaderV2,
    isSelected: Boolean,
    inSelectionMode: Boolean,
    onToggleSelect: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pct = downloader.percentage
    val status = downloader.status
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        label = "dl_card_bg"
    )
    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { if (inSelectionMode) onToggleSelect() else onTogglePlayPause() },
                onLongClick = onToggleSelect
            ),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(containerColor = containerColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(MdSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm)
        ) {
            GlideAsyncImage(
                model = downloader.thumbnail,
                contentDescription = downloader.pathTitle,
                modifier = Modifier
                    .width(56.dp)
                    .aspectRatio(0.72f)
                    .clip(MaterialTheme.shapes.medium)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(MdSpacing.xs)
            ) {
                Text(
                    text = downloader.pathTitle,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val smoothProgress by animateFloatAsState(
                    targetValue = (pct.coerceIn(0, 100)) / 100f,
                    animationSpec = NClientMotion.snappySpring(),
                    label = "dlProgress"
                )
                if (status == GalleryDownloaderV2.Status.NOT_STARTED) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                } else {
                    LinearProgressIndicator(
                        progress = { smoothProgress },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Text(
                    text = if (status == GalleryDownloaderV2.Status.NOT_STARTED) {
                        stringResource(R.string.download_queued)
                    } else {
                        stringResource(R.string.percentage_format, pct)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilledTonalIconButton(onClick = onTogglePlayPause) {
                AnimatedContent(
                    targetState = status == GalleryDownloaderV2.Status.DOWNLOADING,
                    transitionSpec = {
                        (scaleIn(NClientMotion.expressiveSpring()) + fadeIn()) togetherWith fadeOut()
                    },
                    label = "playPauseIcon"
                ) { isDownloading ->
                    Icon(
                        imageVector = if (isDownloading) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null
                    )
                }
            }
            IconButton(onClick = onCancel) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cancel))
            }
        }
    }
}

@Composable
private fun LocalGalleryGridCard(
    gallery: LocalGallery,
    statusColor: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else if (isSelected) 0.97f else 1f,
        animationSpec = NClientMotion.snappySpring(),
        label = "localCardScale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent,
        label = "localCardBorder"
    )
    val border = if (isSelected) BorderStroke(2.dp, borderColor) else null
    val cover = remember(gallery.directory) { gallery.getPage(gallery.min) }

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(MaterialTheme.shapes.large)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Surface(
            color = androidx.compose.ui.graphics.Color.Transparent,
            border = border,
            shape = MaterialTheme.shapes.large
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.72f)
                        .then(
                            if (gallery.id > 0) {
                                Modifier.sharedGalleryCover(
                                    galleryId = gallery.id,
                                    clipShape = MaterialTheme.shapes.large
                                )
                            } else Modifier
                        )
                        .clip(MaterialTheme.shapes.large)
                ) {
                    GlideAsyncImage(
                        model = cover,
                        contentDescription = gallery.title,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.72f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(MdSpacing.xs)
                    ) {
                        Text(
                            text = "${gallery.pageCount}P",
                            style = MaterialTheme.typography.labelSmall,
                            color = androidx.compose.ui.graphics.Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (statusColor != 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .fillMaxWidth()
                                .height(4.dp)
                                .background(androidx.compose.ui.graphics.Color(statusColor))
                        )
                    }
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isSelected,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(MdSpacing.xs)
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(24.dp)
                                .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.extraLarge)
                        )
                    }
                }
                Text(
                    text = gallery.title,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = MdSpacing.sm, vertical = MdSpacing.xs)
                        .animateContentSize()
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LocalSortSheet(
    currentSort: LocalSortType,
    onSelect: (LocalSortType) -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var descending by remember { mutableStateOf(currentSort.descending) }
    var selectedType by remember { mutableStateOf(currentSort.type) }

    val labels = mapOf(
        LocalSortType.Type.DATE to stringResource(R.string.download_date),
        LocalSortType.Type.TITLE to stringResource(R.string.sort_by_title),
        LocalSortType.Type.PAGE_COUNT to stringResource(R.string.page_count),
        LocalSortType.Type.FOLDER_SIZE to stringResource(R.string.sort_by_folder_size),
        LocalSortType.Type.READING_PROGRESS to stringResource(R.string.sort_by_reading_progress),
        LocalSortType.Type.ARTIST to stringResource(R.string.artist),
        LocalSortType.Type.GROUP to stringResource(R.string.group),
        LocalSortType.Type.ID to stringResource(R.string.sort_by_gallery_id),
        LocalSortType.Type.RANDOM to stringResource(R.string.random)
    )
    val orderedTypes = listOf(
        LocalSortType.Type.DATE,
        LocalSortType.Type.TITLE,
        LocalSortType.Type.PAGE_COUNT,
        LocalSortType.Type.FOLDER_SIZE,
        LocalSortType.Type.READING_PROGRESS,
        LocalSortType.Type.ARTIST,
        LocalSortType.Type.GROUP,
        LocalSortType.Type.ID,
        LocalSortType.Type.RANDOM
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MdSpacing.md)
                .padding(bottom = MdSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(MdSpacing.sm)
        ) {
            Text(
                text = stringResource(R.string.sort_select_type),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier.padding(horizontal = MdSpacing.sm, vertical = MdSpacing.xs)
            )
            if (selectedType != LocalSortType.Type.RANDOM) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = descending,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            descending = true
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text(stringResource(R.string.sort_descending))
                    }
                    SegmentedButton(
                        selected = !descending,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            descending = false
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text(stringResource(R.string.sort_ascending))
                    }
                }
            }
            androidx.compose.foundation.lazy.LazyColumn(
                modifier = Modifier.height(340.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(orderedTypes.size, key = { orderedTypes[it].name }) { idx ->
                    val t = orderedTypes[idx]
                    val selected = selectedType == t
                    val bg by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        label = "localSortBg"
                    )
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedType = t
                        },
                        shape = MaterialTheme.shapes.large,
                        color = bg
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = MdSpacing.md, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selected, onClick = null)
                            Spacer(Modifier.width(MdSpacing.xs))
                            Text(
                                text = labels[t] ?: t.name,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Button(
                onClick = { onSelect(LocalSortType(selectedType, descending)) },
                modifier = Modifier.fillMaxWidth(),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(50)
            ) {
                Text(stringResource(R.string.ok))
            }
        }
    }
}
