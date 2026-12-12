package com.maxwai.nclientv3

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DismissibleDrawerSheet
import androidx.compose.material3.DismissibleNavigationDrawer
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay
import com.maxwai.nclientv3.api.InspectorV3
import com.maxwai.nclientv3.api.SimpleGallery
import com.maxwai.nclientv3.api.components.Gallery
import com.maxwai.nclientv3.api.local.LocalGallery
import com.maxwai.nclientv3.async.ScrapeTags
import com.maxwai.nclientv3.async.database.Queries
import com.maxwai.nclientv3.components.activities.GeneralActivity
import com.maxwai.nclientv3.settings.AuthStateStore
import com.maxwai.nclientv3.settings.AuthStore
import com.maxwai.nclientv3.settings.Global
import com.maxwai.nclientv3.settings.Login
import com.maxwai.nclientv3.ui.browse.BrowseScreen
import com.maxwai.nclientv3.ui.browse.BrowseViewModel
import com.maxwai.nclientv3.ui.comments.CommentScreen
import com.maxwai.nclientv3.ui.components.AppUpdateDialogHost
import com.maxwai.nclientv3.ui.components.AppUpdateManager
import com.maxwai.nclientv3.ui.components.EmptyStateView
import com.maxwai.nclientv3.ui.components.FloatingIslandTabBar
import com.maxwai.nclientv3.ui.components.IslandTabItem
import com.maxwai.nclientv3.ui.components.LocalDisableSharedCover
import com.maxwai.nclientv3.ui.components.LocalNClientSharedTransitionScope
import com.maxwai.nclientv3.ui.downloads.DownloadsScreen
import com.maxwai.nclientv3.ui.favorites.FavoritesScreen
import com.maxwai.nclientv3.ui.gallery.GalleryDetailScreen
import com.maxwai.nclientv3.ui.gallery.GalleryDetailViewModel
import com.maxwai.nclientv3.ui.navigation.NClientRoute
import com.maxwai.nclientv3.ui.navigation.NavTransferCache
import com.maxwai.nclientv3.ui.navigation.Navigator
import com.maxwai.nclientv3.ui.navigation.SearchNavPayload
import com.maxwai.nclientv3.ui.navigation.rememberNavigationState
import com.maxwai.nclientv3.ui.navigation.toEntries
import com.maxwai.nclientv3.ui.other.BookmarkScreen
import com.maxwai.nclientv3.ui.other.HistoryScreen
import com.maxwai.nclientv3.ui.other.RandomScreen
import com.maxwai.nclientv3.ui.other.RecordsHubScreen
import com.maxwai.nclientv3.ui.other.StatusManagerScreen
import com.maxwai.nclientv3.ui.other.StatusViewerScreen
import com.maxwai.nclientv3.ui.reader.ZoomReaderScreen
import com.maxwai.nclientv3.ui.search.SearchScreen
import com.maxwai.nclientv3.ui.settings.ApiKeyScreen
import com.maxwai.nclientv3.ui.settings.SettingsScreen
import com.maxwai.nclientv3.ui.settings.SettingsSection
import com.maxwai.nclientv3.ui.tags.TagFilterScreen
import com.maxwai.nclientv3.ui.theme.MdSpacing
import com.maxwai.nclientv3.ui.theme.NClientMotion
import com.maxwai.nclientv3.ui.theme.NClientTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val ISLAND_ROUTES: List<NClientRoute> = listOf(
    NClientRoute.BrowseRoute(null),
    NClientRoute.FavoritesRoute,
    NClientRoute.DownloadsRoute
)

class MainActivity : GeneralActivity() {

    private val browseViewModel: BrowseViewModel by viewModels()
    private var isInReader: Boolean = false
    private var upPressed: Boolean = false
    private var downPressed: Boolean = false
    private var volumeSide: Boolean = true
    // Use SharedFlow instead of Compose state at Activity root so volume-key turns NEVER recompose MainActivity/NavDisplay!
    private val _readerPageDeltaFlow = MutableSharedFlow<Pair<Int, Long>>(extraBufferCapacity = 8)
    private val _openSearchShortcutFlow = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val _pendingRouteFlow = MutableSharedFlow<NClientRoute>(replay = 1, extraBufferCapacity = 4)

    private fun resolveSpecialRouteFromIntent(incoming: Intent?): NClientRoute? {
        if (incoming == null) return null
        val pkg = packageName
        val localFolderPath = incoming.getStringExtra("$pkg.LOCAL_FOLDER_PATH")
        val explicitId = incoming.getIntExtra("$pkg.GALLERY_ID", -1)
        val isLocal = incoming.getBooleanExtra("$pkg.ISLOCAL", false)
        if (!localFolderPath.isNullOrBlank() || explicitId > 0) {
            return NClientRoute.GalleryDetailRoute(
                galleryId = explicitId,
                isLocal = isLocal || !localFolderPath.isNullOrBlank(),
                localFolderPath = localFolderPath
            )
        }
        val uri = incoming.data ?: return null
        val path = uri.path?.lowercase().orEmpty()
        val segments = uri.pathSegments
        return when {
            segments.size >= 2 && segments[0].equals("g", ignoreCase = true) -> {
                val gid = segments[1].toIntOrNull() ?: return null
                NClientRoute.GalleryDetailRoute(galleryId = gid)
            }
            path.startsWith("/random") -> NClientRoute.RandomRoute
            path.startsWith("/tags") || path.startsWith("/artists") ||
                path.startsWith("/characters") || path.startsWith("/parodies") ||
                path.startsWith("/groups") -> {
                val offset = if (Login.isLogged(this)) 1 else 0
                val tab = when {
                    path.contains("/tags") -> 1 + offset
                    path.contains("/artists") -> 2 + offset
                    path.contains("/characters") -> 3 + offset
                    path.contains("/parodies") -> 4 + offset
                    path.contains("/groups") -> 5 + offset
                    else -> 0
                }
                NClientRoute.TagFilterRoute(initialTab = tab)
            }
            else -> null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        volumeSide = getSharedPreferences("Settings", Context.MODE_PRIVATE).getBoolean("volumeSide", true)
        if (savedInstanceState == null) {
            val specialRoute = resolveSpecialRouteFromIntent(intent)
            if (specialRoute != null) {
                browseViewModel.initializeFromIntentIfNeeded(intent = null, transferKey = null, forceReinit = true)
                _pendingRouteFlow.tryEmit(specialRoute)
            } else {
                browseViewModel.initializeFromIntentIfNeeded(intent = intent, transferKey = null, forceReinit = true)
            }
            checkForUpdatesIfNeeded()
            if (getSharedPreferences("Settings", Context.MODE_PRIVATE)
                    .getBoolean(getString(R.string.preference_key_fetch_metadata), true)
            ) {
                ScrapeTags.startWork(this)
            }
        }

        setContent {
            NClientTheme {
                NClientAdaptiveApp(
                    browseViewModel = browseViewModel,
                    startRoute = NClientRoute.BrowseRoute(null),
                    readerPageDeltaFlow = _readerPageDeltaFlow.asSharedFlow(),
                    openSearchShortcutFlow = _openSearchShortcutFlow.asSharedFlow(),
                    pendingRouteFlow = _pendingRouteFlow.asSharedFlow(),
                    onReaderActiveChanged = { active -> isInReader = active }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val specialRoute = resolveSpecialRouteFromIntent(intent)
        if (specialRoute != null) {
            _pendingRouteFlow.tryEmit(specialRoute)
        } else {
            browseViewModel.initializeFromIntentIfNeeded(intent = intent, transferKey = null, forceReinit = true)
            _pendingRouteFlow.tryEmit(NClientRoute.BrowseRoute(null))
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (isInReader && Global.volumeOverride()) {
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    upPressed = true
                    _readerPageDeltaFlow.tryEmit((if (volumeSide) 1 else -1) to System.nanoTime())
                    if (upPressed && downPressed) flipVolumeSide()
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    downPressed = true
                    _readerPageDeltaFlow.tryEmit((if (!volumeSide) 1 else -1) to System.nanoTime())
                    if (upPressed && downPressed) flipVolumeSide()
                    return true
                }
            }
        }
        if (isInReader) {
            when (keyCode) {
                KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_PAGE_DOWN -> {
                    _readerPageDeltaFlow.tryEmit(1 to System.nanoTime())
                    return true
                }
                KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_PAGE_UP -> {
                    _readerPageDeltaFlow.tryEmit(-1 to System.nanoTime())
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (isInReader && Global.volumeOverride()) {
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    upPressed = false
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    downPressed = false
                    return true
                }
            }
        }
        return super.onKeyUp(keyCode, event)
    }

    private fun flipVolumeSide() {
        volumeSide = !volumeSide
        getSharedPreferences("Settings", Context.MODE_PRIVATE).edit().putBoolean("volumeSide", volumeSide).apply()
        android.widget.Toast.makeText(
            this,
            if (volumeSide) R.string.next_page_volume_up else R.string.next_page_volume_down,
            android.widget.Toast.LENGTH_SHORT
        ).show()
    }

    override fun onKeyShortcut(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_F && event.isCtrlPressed) {
            _openSearchShortcutFlow.tryEmit(Unit)
            return true
        }
        return super.onKeyShortcut(keyCode, event)
    }

    private fun checkForUpdatesIfNeeded() {
        if (Global.shouldCheckForUpdates(this)) {
            AppUpdateManager.checkForUpdates(this, silent = true)
        }
    }
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class, ExperimentalSharedTransitionApi::class)
@Composable
private fun NClientAdaptiveApp(
    browseViewModel: BrowseViewModel,
    startRoute: NClientRoute,
    readerPageDeltaFlow: SharedFlow<Pair<Int, Long>>,
    openSearchShortcutFlow: SharedFlow<Unit>,
    pendingRouteFlow: SharedFlow<NClientRoute>,
    onReaderActiveChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val scope = rememberCoroutineScope()
    val adaptiveInfo = androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2()
    val directive = remember(adaptiveInfo) {
        calculatePaneScaffoldDirective(adaptiveInfo)
    }
    val sceneStrategy = rememberListDetailSceneStrategy<NavKey>(directive = directive)
    val isDualPane = directive.maxHorizontalPartitions > 1

    val topKeys = remember {
        ISLAND_ROUTES.map { it as NavKey }.toSet()
    }
    val navState = rememberNavigationState(
        startRoute = startRoute,
        topLevelRoutes = topKeys
    )
    val navigator = remember(navState) { Navigator(navState) }

    val currentRoute = navState.currentStack.lastOrNull() ?: navState.topLevelRoute
    val isTabletOrMedium = configuration.screenWidthDp >= 600
    val isDesktopOrLargeTablet = configuration.screenWidthDp >= 1024
    val useNavigationRail = isTabletOrMedium && !isDesktopOrLargeTablet && currentRoute !is NClientRoute.ReaderRoute

    val isCoreIslandRoute = currentRoute in topKeys
    var islandScrollVisible by remember { mutableStateOf(true) }
    val showIslandBar = !isTabletOrMedium && isCoreIslandRoute && islandScrollVisible
    val islandReserveDp = if (!isTabletOrMedium && isCoreIslandRoute) 80.dp else 0.dp

    val drawerState = rememberDrawerState(
        initialValue = if (isDesktopOrLargeTablet) DrawerValue.Open else DrawerValue.Closed
    )

    LaunchedEffect(currentRoute, isDesktopOrLargeTablet) {
        islandScrollVisible = true
        val inReader = currentRoute is NClientRoute.ReaderRoute
        onReaderActiveChanged(inReader)
        if (inReader && drawerState.isOpen) {
            drawerState.close()
        }
    }

    LaunchedEffect(openSearchShortcutFlow, navigator) {
        openSearchShortcutFlow.collect {
            navigator.navigate(NClientRoute.SearchRoute)
        }
    }

    LaunchedEffect(pendingRouteFlow, navigator) {
        pendingRouteFlow.collect { route ->
            navigator.navigate(route)
        }
    }

    val toggleDrawer: () -> Unit = remember(drawerState, scope) {
        {
            scope.launch {
                if (drawerState.isOpen) drawerState.close() else drawerState.open()
            }
        }
    }

    val discoverLabel = stringResource(R.string.tab_discover)
    val favoritesLabel = stringResource(R.string.tab_favorites)
    val downloadsLabel = stringResource(R.string.tab_downloads)
    val islandItems = remember(discoverLabel, favoritesLabel, downloadsLabel) {
        listOf(
            IslandTabItem(
                key = NClientRoute.BrowseRoute(null),
                label = discoverLabel,
                icon = Icons.Rounded.Explore
            ),
            IslandTabItem(
                key = NClientRoute.FavoritesRoute,
                label = favoritesLabel,
                icon = Icons.Rounded.Favorite
            ),
            IslandTabItem(
                key = NClientRoute.DownloadsRoute,
                label = downloadsLabel,
                icon = Icons.Rounded.Download
            )
        )
    }
    val selectedIslandIndex = ISLAND_ROUTES.indexOfFirst { it == navState.topLevelRoute }.coerceAtLeast(0)

    val openGallery: (Gallery) -> Unit = remember(navigator) {
        { gallery ->
            val transferKey = NavTransferCache.putGallery(gallery)
            navigator.navigate(
                NClientRoute.GalleryDetailRoute(
                    galleryId = gallery.id,
                    isLocal = false,
                    transferKey = transferKey
                )
            )
        }
    }

    val openSimpleGallery: (SimpleGallery) -> Unit = remember(navigator) {
        { simple ->
            val transferKey = NavTransferCache.putGallery(simple)
            navigator.navigate(
                NClientRoute.GalleryDetailRoute(
                    galleryId = simple.id,
                    isLocal = false,
                    transferKey = transferKey
                )
            )
        }
    }

    val openLocalFolder: (File) -> Unit = remember(navigator, context) {
        { folder ->
            scope.launch(Dispatchers.IO) {
                val local = runCatching { LocalGallery(folder) }.getOrNull()
                if (local == null || !local.isValid) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, R.string.no_entry_found, Toast.LENGTH_SHORT).show()
                    }
                    return@launch
                }
                val key = NavTransferCache.putGallery(local)
                withContext(Dispatchers.Main) {
                    navigator.navigate(
                        NClientRoute.GalleryDetailRoute(
                            galleryId = local.id,
                            isLocal = true,
                            localFolderPath = folder.absolutePath,
                            transferKey = key
                        )
                    )
                }
            }
        }
    }

    val openOnlineFavorites: () -> Unit = remember(navigator, context) {
        {
            val insp = InspectorV3.favoriteInspector(context, null, 1, null)
            val tKey = NavTransferCache.putInspector(insp)
            navigator.navigate(NClientRoute.BrowseRoute(tKey))
        }
    }

    val navigateFromDrawer: (NClientRoute) -> Unit = remember(navigator, isDesktopOrLargeTablet) {
        { route ->
            navigator.navigate(route)
            if (!isDesktopOrLargeTablet) {
                scope.launch { drawerState.close() }
            }
        }
    }

    val entries = navState.toEntries { key ->
        when (key) {
            is NClientRoute.BrowseRoute -> NavEntry(
                key = key,
                metadata = ListDetailSceneStrategy.listPane()
            ) {
                val routeViewModel: BrowseViewModel = if (key.transferKey == null) {
                    browseViewModel
                } else {
                    viewModel(key = key.transferKey)
                }
                LaunchedEffect(key.transferKey) {
                    val inspKey = key.transferKey
                    if (inspKey != null) {
                        routeViewModel.initializeFromIntentIfNeeded(
                            intent = null,
                            transferKey = inspKey,
                            forceReinit = false
                        )
                    }
                }
                BrowseScreen(
                    viewModel = routeViewModel,
                    showBackButton = key.transferKey != null || navState.currentStack.size > 1,
                    showDrawerButton = !useNavigationRail && key.transferKey == null && navState.currentStack.size <= 1,
                    onOpenDrawer = toggleDrawer,
                    onBack = { navigator.goBack() },
                    onOpenSearch = { navigator.navigate(NClientRoute.SearchRoute) },
                    onOpenRandom = { navigator.navigate(NClientRoute.RandomRoute) },
                    onOpenGallery = openGallery,
                    onOpenSimpleGallery = openSimpleGallery,
                    onOpenLocalFolder = openLocalFolder,
                    onOpenOnlineFavorites = openOnlineFavorites,
                    onScrollDirectionChanged = { scrollingUp -> islandScrollVisible = scrollingUp },
                    bottomOverlayPadding = if (key.transferKey == null && navState.currentStack.size <= 1) islandReserveDp else 0.dp
                )
            }

            is NClientRoute.FavoritesRoute -> NavEntry(
                key = key,
                metadata = ListDetailSceneStrategy.listPane()
            ) {
                FavoritesScreen(
                    showBackButton = false,
                    showDrawerButton = !useNavigationRail,
                    onOpenDrawer = toggleDrawer,
                    onBack = { navigator.goBack() },
                    onOpenGallery = openGallery,
                    onOpenSimpleGallery = openSimpleGallery,
                    onOpenGalleryById = { gid ->
                        navigator.navigate(NClientRoute.GalleryDetailRoute(galleryId = gid))
                    },
                    onOpenOnlineFavorites = openOnlineFavorites,
                    onOpenApiKey = { navigator.navigate(NClientRoute.ApiKeyRoute(autoReturnOnSuccess = true)) },
                    onScrollDirectionChanged = { scrollingUp -> islandScrollVisible = scrollingUp },
                    bottomOverlayPadding = islandReserveDp
                )
            }

            is NClientRoute.DownloadsRoute -> NavEntry(
                key = key,
                metadata = ListDetailSceneStrategy.listPane()
            ) {
                DownloadsScreen(
                    showBackButton = false,
                    showDrawerButton = !useNavigationRail,
                    onOpenDrawer = toggleDrawer,
                    onBack = { navigator.goBack() },
                    onOpenLocalGallery = { local ->
                        val tKey = NavTransferCache.putGallery(local)
                        navigator.navigate(
                            NClientRoute.GalleryDetailRoute(
                                galleryId = local.id,
                                isLocal = true,
                                localFolderPath = local.directory.absolutePath,
                                transferKey = tKey
                            )
                        )
                    },
                    onScrollDirectionChanged = { scrollingUp -> islandScrollVisible = scrollingUp },
                    bottomOverlayPadding = islandReserveDp
                )
            }

            is NClientRoute.SettingsRoute -> NavEntry(
                key = key,
                metadata = ListDetailSceneStrategy.detailPane()
            ) {
                SettingsScreen(
                    section = SettingsSection.MAIN,
                    showBackButton = true,
                    onBack = { navigator.goBack() },
                    onOpenSubSection = { sec ->
                        navigator.navigate(NClientRoute.SettingsSubRoute(sec.ordinal))
                    },
                    onOpenApiKey = { navigator.navigate(NClientRoute.ApiKeyRoute(autoReturnOnSuccess = false)) },
                    onOpenStatuses = { navigator.navigate(NClientRoute.StatusManagerRoute) }
                )
            }

            is NClientRoute.SettingsSubRoute -> NavEntry(
                key = key,
                metadata = ListDetailSceneStrategy.detailPane()
            ) {
                val section = SettingsSection.entries.getOrElse(key.section) { SettingsSection.MAIN }
                SettingsScreen(
                    section = section,
                    showBackButton = true,
                    onBack = { navigator.goBack() },
                    onOpenApiKey = { navigator.navigate(NClientRoute.ApiKeyRoute(autoReturnOnSuccess = false)) },
                    onOpenStatuses = { navigator.navigate(NClientRoute.StatusManagerRoute) }
                )
            }

            is NClientRoute.ApiKeyRoute -> NavEntry(
                key = key,
                metadata = ListDetailSceneStrategy.detailPane()
            ) {
                ApiKeyScreen(
                    showBackButton = true,
                    autoReturnOnSuccess = key.autoReturnOnSuccess,
                    onBack = { navigator.goBack() }
                )
            }

            is NClientRoute.GalleryDetailRoute -> NavEntry(
                key = key,
                metadata = ListDetailSceneStrategy.detailPane()
            ) {
                val vm: GalleryDetailViewModel = viewModel(
                    key = "gal_${key.galleryId}_${key.isLocal}_${key.transferKey}"
                )
                LaunchedEffect(key) {
                    vm.load(
                        galleryId = key.galleryId,
                        isLocal = key.isLocal,
                        localFolderPath = key.localFolderPath,
                        transferKey = key.transferKey,
                        deepLinkUri = null
                    )
                }
                GalleryDetailScreen(
                    viewModel = vm,
                    showBackButton = true,
                    onBack = { navigator.goBack() },
                    onOpenTag = { tag ->
                        val tKey = NavTransferCache.putTag(tag)
                        navigator.navigate(NClientRoute.BrowseRoute(tKey))
                    },
                    onOpenRelatedGallery = openGallery,
                    onOpenRelatedSimple = openSimpleGallery,
                    onOpenRelatedLocal = openLocalFolder,
                    onOpenComments = { id -> navigator.navigate(NClientRoute.CommentsRoute(id)) },
                    onOpenApiKey = { navigator.navigate(NClientRoute.ApiKeyRoute(autoReturnOnSuccess = true)) },
                    onOpenReader = { gal, dir, pageOneBased ->
                        val gKey = NavTransferCache.putGallery(gal)
                        val fKey = dir?.let { NavTransferCache.putFolder(it) }
                        navigator.navigate(
                            NClientRoute.ReaderRoute(
                                galleryId = gal.id,
                                initialPageOneBased = pageOneBased,
                                isLocal = gal.isLocal,
                                localFolderPath = (gal as? LocalGallery)?.directory?.absolutePath ?: dir?.folder?.absolutePath,
                                transferKey = gKey,
                                folderKey = fKey
                            )
                        )
                    }
                )
            }

            is NClientRoute.ReaderRoute -> NavEntry(key = key) {
                var readerDelta by remember { mutableStateOf(0 to 0L) }
                LaunchedEffect(readerPageDeltaFlow) {
                    readerPageDeltaFlow.collect { delta -> readerDelta = delta }
                }
                var resolvedGallery by remember(key.transferKey, key.galleryId, key.localFolderPath) {
                    mutableStateOf(NavTransferCache.getGallery(key.transferKey))
                }
                var resolvedFolder by remember(key.folderKey, key.localFolderPath) {
                    mutableStateOf(NavTransferCache.getFolder(key.folderKey))
                }
                var recoveryError by remember(key.transferKey, key.galleryId, key.localFolderPath) {
                    mutableStateOf(false)
                }
                var retryToken by remember(key.transferKey, key.galleryId, key.localFolderPath) {
                    mutableIntStateOf(0)
                }
                // 缓存淘汰或进程重建时先恢复元数据，再挂载阅读器，确保精准保留 initialPageOneBased 且无错图闪烁
                LaunchedEffect(key.transferKey, key.galleryId, key.localFolderPath, retryToken) {
                    if (resolvedGallery == null) {
                        recoveryError = false
                        val recovered = withContext(Dispatchers.IO) {
                            val localPath = key.localFolderPath
                            if (!localPath.isNullOrBlank()) {
                                val f = File(localPath)
                                if (f.exists() && f.isDirectory) {
                                    val lg = runCatching { LocalGallery(f) }.getOrNull()
                                    if (lg != null && lg.isValid) return@withContext lg to lg.galleryFolder
                                }
                            }
                            if (key.galleryId > 0) {
                                val insp = InspectorV3.galleryInspector(context.applicationContext, key.galleryId, null)
                                if (runCatching { insp.createDocument() }.getOrDefault(false)) {
                                    runCatching { insp.parseDocument() }
                                    val g = insp.galleries?.firstOrNull() as? Gallery
                                    if (g != null && g.isValid) return@withContext g to g.galleryFolder
                                }
                            }
                            null
                        }
                        if (recovered != null) {
                            resolvedGallery = recovered.first
                            if (resolvedFolder == null) resolvedFolder = recovered.second
                        } else {
                            recoveryError = true
                        }
                    }
                }
                val readyGallery = resolvedGallery
                when {
                    readyGallery != null -> ZoomReaderScreen(
                        gallery = readyGallery,
                        directory = resolvedFolder,
                        initialPageZeroBased = (key.initialPageOneBased - 1).coerceAtLeast(0),
                        externalPageDeltaTrigger = readerDelta,
                        onBack = { navigator.goBack() }
                    )
                    recoveryError -> Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        IconButton(
                            onClick = { navigator.goBack() },
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .statusBarsPadding()
                                .padding(MdSpacing.sm)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = Color.White)
                        }
                        EmptyStateView(
                            icon = Icons.Rounded.WifiOff,
                            title = stringResource(R.string.unable_to_connect_to_the_site),
                            actionLabel = stringResource(R.string.retry),
                            onAction = { retryToken++ }
                        )
                    }
                    else -> Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Color.White)
                    }
                }
            }

            is NClientRoute.CommentsRoute -> NavEntry(
                key = key,
                metadata = ListDetailSceneStrategy.extraPane()
            ) {
                CommentScreen(
                    galleryId = key.galleryId,
                    showBackButton = true,
                    onBack = { navigator.goBack() },
                    onOpenApiKey = { navigator.navigate(NClientRoute.ApiKeyRoute(autoReturnOnSuccess = true)) }
                )
            }

            is NClientRoute.SearchRoute -> NavEntry(
                key = key,
                metadata = ListDetailSceneStrategy.detailPane()
            ) {
                SearchScreen(
                    onBack = { navigator.goBack() },
                    onSubmitSearch = { q, adv, tags, ranges ->
                        val pKey = NavTransferCache.putSearch(
                            SearchNavPayload(q, adv, tags, ranges)
                        )
                        navigator.replaceTop(NClientRoute.BrowseRoute(pKey))
                    }
                )
            }

            is NClientRoute.TagFilterRoute -> NavEntry(
                key = key,
                metadata = ListDetailSceneStrategy.detailPane()
            ) {
                TagFilterScreen(
                    initialTabIndex = key.initialTab,
                    showBackButton = true,
                    onBack = { navigator.goBack() },
                    onOpenApiKey = { navigator.navigate(NClientRoute.ApiKeyRoute(autoReturnOnSuccess = true)) }
                )
            }

            is NClientRoute.RandomRoute -> NavEntry(
                key = key,
                metadata = ListDetailSceneStrategy.listPane()
            ) {
                RandomScreen(
                    showBackButton = true,
                    onBack = { navigator.goBack() },
                    onOpenGallery = openGallery,
                    onOpenApiKey = { navigator.navigate(NClientRoute.ApiKeyRoute(autoReturnOnSuccess = true)) }
                )
            }

            is NClientRoute.RecordsRoute -> NavEntry(
                key = key,
                metadata = ListDetailSceneStrategy.listPane()
            ) {
                RecordsHubScreen(
                    showBackButton = true,
                    onBack = { navigator.goBack() },
                    onOpenGalleryById = { gid ->
                        navigator.navigate(NClientRoute.GalleryDetailRoute(galleryId = gid))
                    },
                    onOpenInspector = { insp ->
                        val tKey = NavTransferCache.putInspector(insp)
                        navigator.navigate(NClientRoute.BrowseRoute(tKey))
                    }
                )
            }

            is NClientRoute.BookmarksRoute -> NavEntry(
                key = key,
                metadata = ListDetailSceneStrategy.listPane()
            ) {
                BookmarkScreen(
                    showBackButton = true,
                    onBack = { navigator.goBack() },
                    onOpenInspector = { insp ->
                        val tKey = NavTransferCache.putInspector(insp)
                        navigator.navigate(NClientRoute.BrowseRoute(tKey))
                    }
                )
            }

            is NClientRoute.HistoryRoute -> NavEntry(
                key = key,
                metadata = ListDetailSceneStrategy.listPane()
            ) {
                HistoryScreen(
                    showBackButton = true,
                    onBack = { navigator.goBack() },
                    onOpenGalleryById = { gid ->
                        navigator.navigate(NClientRoute.GalleryDetailRoute(galleryId = gid))
                    }
                )
            }

            is NClientRoute.StatusViewerRoute -> NavEntry(
                key = key,
                metadata = ListDetailSceneStrategy.listPane()
            ) {
                StatusViewerScreen(
                    showBackButton = true,
                    onBack = { navigator.goBack() },
                    onManageStatuses = { navigator.navigate(NClientRoute.StatusManagerRoute) },
                    onOpenGallery = openGallery
                )
            }

            is NClientRoute.StatusManagerRoute -> NavEntry(
                key = key,
                metadata = ListDetailSceneStrategy.detailPane()
            ) {
                StatusManagerScreen(
                    showBackButton = true,
                    onBack = { navigator.goBack() }
                )
            }

            else -> NavEntry(key = key) {
                Box(Modifier.fillMaxSize())
            }
        }
    }

    val drawerSheetContent: @Composable () -> Unit = {
        HomeDrawerContent(
            currentRoute = currentRoute,
            isDrawerVisible = isDesktopOrLargeTablet || drawerState.isOpen,
            showTopTabs = isDesktopOrLargeTablet,
            selectedIslandIndex = selectedIslandIndex,
            islandItems = islandItems,
            onSelectIsland = { idx ->
                val target = ISLAND_ROUTES[idx]
                if (navState.topLevelRoute != target || !isCoreIslandRoute) {
                    navigator.navigate(target)
                }
            },
            onNavigate = navigateFromDrawer
        )
    }

    val mainContent: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                // 平板竖屏 / 中等横屏（600dp ~ 1023dp）：MD3 侧边 NavigationRail 替代底部悬浮岛
                AnimatedVisibility(
                    visible = useNavigationRail,
                    enter = slideInHorizontally(NClientMotion.snappySpring()) { -it } + fadeIn(NClientMotion.quickTween()),
                    exit = slideOutHorizontally(NClientMotion.snappySpring()) { -it } + fadeOut(NClientMotion.quickTween())
                ) {
                    Row(modifier = Modifier.fillMaxHeight()) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            header = {
                                IconButton(
                                    onClick = toggleDrawer,
                                    modifier = Modifier.padding(top = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Menu,
                                        contentDescription = stringResource(R.string.navigation_drawer_open)
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxHeight()
                                .displayCutoutPadding()
                                .statusBarsPadding()
                                .navigationBarsPadding()
                        ) {
                            Spacer(Modifier.height(MdSpacing.sm))
                            islandItems.forEachIndexed { idx, tab ->
                                val selected = isCoreIslandRoute && selectedIslandIndex == idx
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        val target = ISLAND_ROUTES[idx]
                                        if (navState.topLevelRoute != target || !isCoreIslandRoute) {
                                            navigator.navigate(target)
                                        }
                                    },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1) }
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            NavigationRailItem(
                                selected = currentRoute == NClientRoute.SearchRoute,
                                onClick = { navigator.navigate(NClientRoute.SearchRoute) },
                                icon = { Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.search)) },
                                label = { Text(stringResource(R.string.search), maxLines = 1) }
                            )
                            NavigationRailItem(
                                selected = currentRoute == NClientRoute.SettingsRoute || currentRoute is NClientRoute.SettingsSubRoute,
                                onClick = { navigator.navigate(NClientRoute.SettingsRoute) },
                                icon = { Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.settings)) },
                                label = { Text(stringResource(R.string.settings), maxLines = 1) }
                            )
                            Spacer(Modifier.height(MdSpacing.sm))
                        }
                        VerticalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .then(
                            if (useNavigationRail) {
                                Modifier.consumeWindowInsets(
                                    WindowInsets.displayCutout.only(WindowInsetsSides.Start)
                                )
                            } else Modifier
                        )
                ) {
                    SharedTransitionLayout {
                        CompositionLocalProvider(
                            LocalNClientSharedTransitionScope provides this,
                            LocalDisableSharedCover provides isDualPane
                        ) {
                            NavDisplay(
                                entries = entries,
                                onBack = { navigator.goBack() },
                                sceneStrategies = listOf(sceneStrategy),
                                transitionSpec = {
                                    val tabSwitch = initialState.key in topKeys && targetState.key in topKeys
                                    if (tabSwitch) {
                                        (fadeIn(tween(200, easing = NClientMotion.EmphasizedDecelerate)) +
                                            scaleIn(initialScale = 0.985f, animationSpec = tween(200, easing = NClientMotion.EmphasizedDecelerate))) togetherWith
                                            fadeOut(tween(140, easing = NClientMotion.EmphasizedAccelerate))
                                    } else {
                                        (fadeIn(tween(240, easing = NClientMotion.EmphasizedDecelerate)) +
                                            slideInHorizontally(tween(280, easing = NClientMotion.EmphasizedDecelerate)) { it / 14 }) togetherWith
                                            (fadeOut(tween(160, easing = NClientMotion.EmphasizedAccelerate)) +
                                                slideOutHorizontally(tween(240, easing = NClientMotion.EmphasizedAccelerate)) { -it / 22 })
                                    }
                                },
                                popTransitionSpec = {
                                    val tabSwitch = initialState.key in topKeys && targetState.key in topKeys
                                    if (tabSwitch) {
                                        (fadeIn(tween(200, easing = NClientMotion.EmphasizedDecelerate)) +
                                            scaleIn(initialScale = 0.985f, animationSpec = tween(200, easing = NClientMotion.EmphasizedDecelerate))) togetherWith
                                            fadeOut(tween(140, easing = NClientMotion.EmphasizedAccelerate))
                                    } else {
                                        (fadeIn(tween(240, easing = NClientMotion.EmphasizedDecelerate)) +
                                            slideInHorizontally(tween(280, easing = NClientMotion.EmphasizedDecelerate)) { -it / 18 }) togetherWith
                                            (fadeOut(tween(160, easing = NClientMotion.EmphasizedAccelerate)) +
                                                slideOutHorizontally(tween(240, easing = NClientMotion.EmphasizedAccelerate)) { it / 12 })
                                    }
                                },
                                predictivePopTransitionSpec = {
                                    val tabSwitch = initialState.key in topKeys && targetState.key in topKeys
                                    if (tabSwitch) {
                                        fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                                    } else {
                                        (fadeIn(tween(220, easing = NClientMotion.EmphasizedDecelerate)) +
                                            scaleIn(initialScale = 0.96f, animationSpec = tween(240, easing = NClientMotion.EmphasizedDecelerate))) togetherWith
                                            (slideOutHorizontally(tween(240, easing = NClientMotion.EmphasizedAccelerate)) { it / 8 } +
                                                fadeOut(tween(160, easing = NClientMotion.EmphasizedAccelerate)))
                                    }
                                }
                            )
                        }
                    }

                    // 手机端：底部悬浮岛导航栏（平板端由左侧 NavigationRail / Drawer 承接，不遮挡大屏内容）
                    FloatingIslandTabBar(
                        items = islandItems,
                        selectedIndex = selectedIslandIndex,
                        visible = showIslandBar,
                        onSelect = { idx ->
                            val target = ISLAND_ROUTES[idx]
                            if (navState.topLevelRoute != target) {
                                navigator.navigate(target)
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = MdSpacing.sm)
                    )
                }
            }

            // 全局 MD3 应用更新弹窗宿主
            AppUpdateDialogHost()
        }
    }

    if (isDesktopOrLargeTablet) {
        DismissibleNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                DismissibleDrawerSheet(
                    drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.width(248.dp)
                ) {
                    drawerSheetContent()
                }
            },
            content = mainContent
        )
    } else {
        ModalNavigationDrawer(
            drawerState = drawerState,
            // 仅抽屉展开时允许左滑关闭，避免与全面屏系统返回手势和瀑布流滑动冲突
            gesturesEnabled = drawerState.isOpen,
            scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.36f),
            drawerContent = {
                ModalDrawerSheet(
                    drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                    modifier = Modifier.width(252.dp)
                ) {
                    drawerSheetContent()
                }
            },
            content = mainContent
        )
    }
}

@Composable
private fun HomeDrawerContent(
    currentRoute: NavKey,
    isDrawerVisible: Boolean,
    showTopTabs: Boolean = false,
    selectedIslandIndex: Int = 0,
    islandItems: List<IslandTabItem> = emptyList(),
    onSelectIsland: (Int) -> Unit = {},
    onNavigate: (NClientRoute) -> Unit
) {
    val context = LocalContext.current
    val authVersion by AuthStateStore.authVersion.collectAsStateWithLifecycle()
    val hasValidKey = remember(authVersion) { AuthStore.hasValidApiKey(context) }
    val userName = remember(authVersion) {
        if (Login.isLogged(context) && Login.getUser() != null) Login.getUser().username else null
    }
    // Only query SQLite when drawer is actually visible instead of on every route change while closed
    val bmCount by produceState(initialValue = 0, isDrawerVisible, currentRoute) {
        if (isDrawerVisible) {
            value = withContext(Dispatchers.IO) { Queries.BookmarkTable.countBookmarks() }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = MdSpacing.md)
    ) {
        // 顶部精简账号状态卡片：一眼查看登录状态并一键直达账号配置
        Surface(
            onClick = { onNavigate(NClientRoute.ApiKeyRoute(autoReturnOnSuccess = false)) },
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MdSpacing.md, vertical = MdSpacing.xs)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm),
                modifier = Modifier.padding(horizontal = MdSpacing.sm, vertical = 12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (hasValidKey) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = null,
                            tint = if (hasValidKey) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = userName ?: "NClientV4",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(
                            if (hasValidKey) R.string.signed_in_status else R.string.setting_api_key_summary_missing
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasValidKey) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(Modifier.height(MdSpacing.xs))

        // 大屏横屏（>=1024dp）永久侧栏直接承载核心三大主频道，一站式切换
        if (showTopTabs && islandItems.isNotEmpty()) {
            islandItems.forEachIndexed { idx, item ->
                NavigationDrawerItem(
                    icon = { Icon(item.icon, contentDescription = null) },
                    label = { Text(item.label, maxLines = 1) },
                    selected = currentRoute in ISLAND_ROUTES && selectedIslandIndex == idx,
                    onClick = { onSelectIsland(idx) },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
            }
            HorizontalDivider(modifier = Modifier.padding(horizontal = MdSpacing.md, vertical = MdSpacing.xs))
        }

        NavigationDrawerItem(
            icon = { Icon(Icons.Rounded.Shuffle, contentDescription = null) },
            label = { Text(stringResource(R.string.random_manga), maxLines = 1) },
            selected = currentRoute == NClientRoute.RandomRoute,
            onClick = { onNavigate(NClientRoute.RandomRoute) },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )
        NavigationDrawerItem(
            icon = { Icon(Icons.Rounded.FilterAlt, contentDescription = null) },
            label = { Text(stringResource(R.string.manage_tags), maxLines = 1) },
            selected = currentRoute is NClientRoute.TagFilterRoute,
            onClick = { onNavigate(NClientRoute.TagFilterRoute()) },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )
        NavigationDrawerItem(
            icon = { Icon(Icons.AutoMirrored.Rounded.Label, contentDescription = null) },
            label = { Text(stringResource(R.string.view_statuses), maxLines = 1) },
            selected = currentRoute == NClientRoute.StatusViewerRoute || currentRoute == NClientRoute.StatusManagerRoute,
            onClick = { onNavigate(NClientRoute.StatusViewerRoute) },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )
        NavigationDrawerItem(
            icon = { Icon(Icons.Rounded.Bookmark, contentDescription = null) },
            label = { Text(stringResource(R.string.drawer_records), maxLines = 1) },
            badge = if (bmCount > 0) ({ Text(bmCount.toString()) }) else null,
            selected = currentRoute == NClientRoute.RecordsRoute,
            onClick = { onNavigate(NClientRoute.RecordsRoute) },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )

        HorizontalDivider(modifier = Modifier.padding(horizontal = MdSpacing.md, vertical = MdSpacing.xs))

        NavigationDrawerItem(
            icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
            label = { Text(stringResource(R.string.settings), maxLines = 1) },
            selected = currentRoute == NClientRoute.SettingsRoute || currentRoute is NClientRoute.SettingsSubRoute,
            onClick = { onNavigate(NClientRoute.SettingsRoute) },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )
    }
}
