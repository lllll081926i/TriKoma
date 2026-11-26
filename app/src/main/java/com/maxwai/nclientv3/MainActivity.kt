package com.maxwai.nclientv3

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.DismissibleDrawerSheet
import androidx.compose.material3.DismissibleNavigationDrawer
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay
import com.maxwai.nclientv3.api.InspectorV3
import com.maxwai.nclientv3.api.SimpleGallery
import com.maxwai.nclientv3.api.components.Gallery
import com.maxwai.nclientv3.api.local.LocalGallery
import com.maxwai.nclientv3.async.ScrapeTags
import com.maxwai.nclientv3.async.VersionChecker
import com.maxwai.nclientv3.async.database.Queries
import com.maxwai.nclientv3.components.activities.GeneralActivity
import com.maxwai.nclientv3.settings.Global
import com.maxwai.nclientv3.ui.browse.BrowseScreen
import com.maxwai.nclientv3.ui.browse.BrowseViewModel
import com.maxwai.nclientv3.ui.comments.CommentScreen
import com.maxwai.nclientv3.ui.components.FloatingIslandTabBar
import com.maxwai.nclientv3.ui.components.IslandTabItem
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
import kotlinx.coroutines.launch
import java.io.File

private val ISLAND_ROUTES: List<NClientRoute> = listOf(
    NClientRoute.BrowseRoute(null),
    NClientRoute.FavoritesRoute,
    NClientRoute.DownloadsRoute
)

class MainActivity : GeneralActivity() {

    private val browseViewModel: BrowseViewModel by viewModels()
    var inspectorSetting: Boolean = false
    private var isInReader: Boolean = false
    private var readerPageDelta by mutableStateOf(0 to 0L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        if (savedInstanceState == null) {
            browseViewModel.initializeFromIntentIfNeeded(intent = intent, transferKey = null, forceReinit = true)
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
                    readerPageDeltaTrigger = readerPageDelta,
                    onReaderActiveChanged = { active -> isInReader = active }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        browseViewModel.initializeFromIntentIfNeeded(intent = intent, transferKey = null, forceReinit = true)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (isInReader && Global.volumeOverride()) {
            val volumeSide = getSharedPreferences("Settings", 0).getBoolean("volumeSide", true)
            when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    readerPageDelta = (if (volumeSide) 1 else -1) to System.nanoTime()
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    readerPageDelta = (if (!volumeSide) 1 else -1) to System.nanoTime()
                    return true
                }
            }
        }
        if (isInReader) {
            when (keyCode) {
                KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_PAGE_DOWN -> {
                    readerPageDelta = 1 to System.nanoTime()
                    return true
                }
                KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_PAGE_UP -> {
                    readerPageDelta = -1 to System.nanoTime()
                    return true
                }
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (isInReader && Global.volumeOverride() &&
            (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)
        ) {
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    override fun onKeyShortcut(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_F && event.isCtrlPressed) {
            startActivity(Intent(this, SearchActivity::class.java))
            return true
        }
        return super.onKeyShortcut(keyCode, event)
    }

    private fun checkForUpdatesIfNeeded() {
        if (Global.shouldCheckForUpdates(this)) {
            VersionChecker(this, true)
        }
    }
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class, ExperimentalSharedTransitionApi::class)
@Composable
private fun NClientAdaptiveApp(
    browseViewModel: BrowseViewModel,
    startRoute: NClientRoute,
    readerPageDeltaTrigger: Pair<Int, Long>,
    onReaderActiveChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val scope = rememberCoroutineScope()
    val adaptiveInfo = currentWindowAdaptiveInfo()
    val directive = remember(adaptiveInfo) {
        calculatePaneScaffoldDirective(adaptiveInfo)
    }
    val sceneStrategy = rememberListDetailSceneStrategy<NavKey>(directive = directive)

    val topKeys = remember {
        ISLAND_ROUTES.map { it as NavKey }.toSet()
    }
    val navState = rememberNavigationState(
        startRoute = startRoute,
        topLevelRoutes = topKeys
    )
    val navigator = remember(navState) { Navigator(navState) }

    val currentRoute = navState.currentStack.lastOrNull() ?: navState.topLevelRoute
    val isCoreIslandRoute = currentRoute in topKeys
    var islandScrollVisible by remember { mutableStateOf(true) }
    val showIslandBar = isCoreIslandRoute && islandScrollVisible
    val islandReserveDp = if (isCoreIslandRoute) 80.dp else 0.dp

    var isTabSwitching by remember { mutableStateOf(false) }

    LaunchedEffect(currentRoute) {
        islandScrollVisible = true
        onReaderActiveChanged(currentRoute is NClientRoute.ReaderRoute)
        if (isTabSwitching) {
            delay(260)
            isTabSwitching = false
        }
    }

    val isDesktopOrLargeTablet = configuration.screenWidthDp >= 1024
    val drawerState = rememberDrawerState(
        initialValue = if (isDesktopOrLargeTablet) DrawerValue.Open else DrawerValue.Closed
    )

    val toggleDrawer: () -> Unit = {
        scope.launch {
            if (drawerState.isOpen) drawerState.close() else drawerState.open()
        }
    }

    val islandItems = listOf(
        IslandTabItem(
            key = NClientRoute.BrowseRoute(null),
            label = stringResource(R.string.tab_discover),
            icon = Icons.Rounded.Explore
        ),
        IslandTabItem(
            key = NClientRoute.FavoritesRoute,
            label = stringResource(R.string.tab_favorites),
            icon = Icons.Rounded.Favorite
        ),
        IslandTabItem(
            key = NClientRoute.DownloadsRoute,
            label = stringResource(R.string.tab_downloads),
            icon = Icons.Rounded.Download
        )
    )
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

    val openLocalFolder: (File) -> Unit = remember(navigator) {
        { folder ->
            scope.launch(Dispatchers.IO) {
                val local = LocalGallery(folder)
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
                            forceReinit = true
                        )
                    }
                }
                BrowseScreen(
                    viewModel = routeViewModel,
                    showBackButton = key.transferKey != null || navState.currentStack.size > 1,
                    showDrawerButton = key.transferKey == null && navState.currentStack.size <= 1,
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
                    showDrawerButton = true,
                    onOpenDrawer = toggleDrawer,
                    onBack = { navigator.goBack() },
                    onOpenGallery = openGallery,
                    onOpenSimpleGallery = openSimpleGallery,
                    onOpenOnlineFavorites = openOnlineFavorites,
                    onOpenApiKey = { navigator.navigate(NClientRoute.ApiKeyRoute) },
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
                    showDrawerButton = true,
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
                    onOpenApiKey = { navigator.navigate(NClientRoute.ApiKeyRoute) },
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
                    onOpenApiKey = { navigator.navigate(NClientRoute.ApiKeyRoute) },
                    onOpenStatuses = { navigator.navigate(NClientRoute.StatusManagerRoute) }
                )
            }

            is NClientRoute.ApiKeyRoute -> NavEntry(
                key = key,
                metadata = ListDetailSceneStrategy.detailPane()
            ) {
                ApiKeyScreen(
                    showBackButton = true,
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
                LaunchedEffect(key, currentRoute) {
                    if (currentRoute == key) {
                        vm.load(
                            galleryId = key.galleryId,
                            isLocal = key.isLocal,
                            localFolderPath = key.localFolderPath,
                            transferKey = key.transferKey,
                            deepLinkUri = null
                        )
                    }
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
                    onOpenRelatedLocal = openLocalFolder,
                    onOpenComments = { id -> navigator.navigate(NClientRoute.CommentsRoute(id)) },
                    onOpenReader = { gal, dir, pageOneBased ->
                        val gKey = NavTransferCache.putGallery(gal)
                        val fKey = dir?.let { NavTransferCache.putFolder(it) }
                        navigator.navigate(
                            NClientRoute.ReaderRoute(
                                galleryId = gal.id,
                                initialPageOneBased = pageOneBased,
                                transferKey = gKey,
                                folderKey = fKey
                            )
                        )
                    }
                )
            }

            is NClientRoute.ReaderRoute -> NavEntry(key = key) {
                val gallery = remember(key.transferKey) {
                    NavTransferCache.getGallery(key.transferKey) ?: Gallery.emptyGallery()
                }
                val folder = remember(key.folderKey) {
                    NavTransferCache.getFolder(key.folderKey)
                }
                ZoomReaderScreen(
                    gallery = gallery,
                    directory = folder,
                    initialPageZeroBased = (key.initialPageOneBased - 1).coerceAtLeast(0),
                    externalPageDeltaTrigger = readerPageDeltaTrigger,
                    onBack = { navigator.goBack() }
                )
            }

            is NClientRoute.CommentsRoute -> NavEntry(
                key = key,
                metadata = ListDetailSceneStrategy.extraPane()
            ) {
                CommentScreen(
                    galleryId = key.galleryId,
                    showBackButton = true,
                    onBack = { navigator.goBack() }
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
                    onBack = { navigator.goBack() }
                )
            }

            is NClientRoute.RandomRoute -> NavEntry(
                key = key,
                metadata = ListDetailSceneStrategy.listPane()
            ) {
                RandomScreen(
                    showBackButton = true,
                    onBack = { navigator.goBack() },
                    onOpenGallery = openGallery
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
            onNavigate = navigateFromDrawer
        )
    }

    val mainContent: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            SharedTransitionLayout {
                CompositionLocalProvider(LocalNClientSharedTransitionScope provides this) {
                    NavDisplay(
                        entries = entries,
                        onBack = {
                            if (currentRoute in topKeys) isTabSwitching = true
                            navigator.goBack()
                        },
                        sceneStrategies = listOf(sceneStrategy),
                        transitionSpec = {
                            if (isTabSwitching) {
                                (fadeIn(tween(200, easing = NClientMotion.EmphasizedDecelerate)) +
                                    scaleIn(initialScale = 0.985f, animationSpec = tween(200, easing = NClientMotion.EmphasizedDecelerate))) togetherWith
                                    fadeOut(tween(150, easing = NClientMotion.EmphasizedAccelerate))
                            } else {
                                (slideInHorizontally(NClientMotion.snappySpring()) { it / 7 } +
                                    fadeIn(NClientMotion.enterTween())) togetherWith
                                    (slideOutHorizontally(NClientMotion.snappySpring()) { -it / 14 } +
                                        fadeOut(NClientMotion.exitTween()))
                            }
                        },
                        popTransitionSpec = {
                            if (isTabSwitching) {
                                (fadeIn(tween(200, easing = NClientMotion.EmphasizedDecelerate)) +
                                    scaleIn(initialScale = 0.985f, animationSpec = tween(200, easing = NClientMotion.EmphasizedDecelerate))) togetherWith
                                    fadeOut(tween(150, easing = NClientMotion.EmphasizedAccelerate))
                            } else {
                                (slideInHorizontally(NClientMotion.snappySpring()) { -it / 12 } +
                                    fadeIn(NClientMotion.enterTween())) togetherWith
                                    (slideOutHorizontally(NClientMotion.snappySpring()) { it / 6 } +
                                        fadeOut(NClientMotion.exitTween()))
                            }
                        },
                        predictivePopTransitionSpec = {
                            if (isTabSwitching) {
                                fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                            } else {
                                (fadeIn(NClientMotion.enterTween()) +
                                    scaleIn(initialScale = 0.95f, animationSpec = NClientMotion.snappySpring())) togetherWith
                                    (slideOutHorizontally(NClientMotion.snappySpring()) { it / 5 } +
                                        fadeOut(NClientMotion.exitTween()))
                            }
                        }
                    )
                }
            }

            // Centered Floating Island Tab Bar (icon on top, concise 2-char label below)
            FloatingIslandTabBar(
                items = islandItems,
                selectedIndex = selectedIslandIndex,
                visible = showIslandBar,
                onSelect = { idx ->
                    val target = ISLAND_ROUTES[idx]
                    if (navState.topLevelRoute != target) {
                        isTabSwitching = true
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
            gesturesEnabled = isCoreIslandRoute,
            scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.36f),
            drawerContent = {
                ModalDrawerSheet(
                    drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                    modifier = Modifier.width(248.dp)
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
    onNavigate: (NClientRoute) -> Unit
) {
    val bmCount by produceState(initialValue = 0, currentRoute) {
        value = withContext(Dispatchers.IO) { Queries.BookmarkTable.getBookmarks().size }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = MdSpacing.md)
    ) {
        // Plain-text clean title without box, icon, "DEBUG" suffix, or theme button
        Text(
            text = "NClientV3",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp)
        )

        Spacer(Modifier.height(MdSpacing.xs))

        NavigationDrawerItem(
            icon = { Icon(Icons.Rounded.Shuffle, contentDescription = null) },
            label = { Text(stringResource(R.string.random_manga), maxLines = 1) },
            selected = currentRoute == NClientRoute.RandomRoute,
            onClick = { onNavigate(NClientRoute.RandomRoute) },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )
        NavigationDrawerItem(
            icon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            label = { Text(stringResource(R.string.search), maxLines = 1) },
            selected = currentRoute == NClientRoute.SearchRoute,
            onClick = { onNavigate(NClientRoute.SearchRoute) },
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
            icon = { Icon(Icons.Rounded.Label, contentDescription = null) },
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
