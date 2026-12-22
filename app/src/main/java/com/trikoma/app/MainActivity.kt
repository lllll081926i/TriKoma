package com.trikoma.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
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
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay
import com.trikoma.app.api.InspectorV3
import com.trikoma.app.api.SimpleGallery
import com.trikoma.app.api.components.Gallery
import com.trikoma.app.api.local.LocalGallery
import com.trikoma.app.async.ScrapeTags
import com.trikoma.app.async.database.Queries
import com.trikoma.app.components.activities.GeneralActivity
import com.trikoma.app.settings.AuthStateStore
import com.trikoma.app.settings.AuthStore
import com.trikoma.app.settings.CacheLimitManager
import com.trikoma.app.settings.Global
import com.trikoma.app.settings.Login
import com.trikoma.app.sources.core.GalleryKey
import com.trikoma.app.sources.core.MultiSourceStore
import com.trikoma.app.sources.core.SourceId
import com.trikoma.app.sources.core.SourceManager
import com.trikoma.app.sources.core.SourceQuickAction
import com.trikoma.app.sources.eh.EhApiClient
import com.trikoma.app.sources.eh.EhCookieStore
import com.trikoma.app.sources.jm.JmApiClient
import com.trikoma.app.sources.jm.JmNetwork
import com.trikoma.app.ui.browse.BrowseScreen
import com.trikoma.app.ui.browse.BrowseViewModel
import com.trikoma.app.ui.multisource.EhImageSearchDialog
import com.trikoma.app.ui.multisource.JmSignInDialog
import com.trikoma.app.ui.multisource.UnifiedAccountHubScreen
import com.trikoma.app.ui.multisource.UnifiedBrowseScreen
import com.trikoma.app.ui.multisource.UnifiedBrowseViewModel
import com.trikoma.app.ui.multisource.UnifiedCommentsScreen
import com.trikoma.app.ui.multisource.UnifiedDetailScreen
import com.trikoma.app.ui.multisource.UnifiedDownloadsScreen
import com.trikoma.app.ui.multisource.UnifiedFavoritesScreen
import com.trikoma.app.ui.multisource.UnifiedHistoryScreen
import com.trikoma.app.ui.multisource.UnifiedReaderScreen
import com.trikoma.app.ui.components.AppUpdateDialogHost
import com.trikoma.app.ui.components.AppUpdateManager
import com.trikoma.app.ui.components.EmptyStateView
import com.trikoma.app.ui.components.FloatingIslandTabBar
import com.trikoma.app.ui.components.IslandTabItem
import com.trikoma.app.ui.components.LocalDisableSharedCover
import com.trikoma.app.ui.components.LocalNClientSharedTransitionScope
import com.trikoma.app.ui.favorites.FavoritesScreen
import com.trikoma.app.ui.gallery.GalleryDetailScreen
import com.trikoma.app.ui.gallery.GalleryDetailViewModel
import com.trikoma.app.ui.navigation.HomeDrawerContent
import com.trikoma.app.ui.navigation.NClientRoute
import com.trikoma.app.ui.navigation.NavTransferCache
import com.trikoma.app.ui.navigation.Navigator
import com.trikoma.app.ui.navigation.SearchNavPayload
import com.trikoma.app.ui.navigation.rememberNavigationState
import com.trikoma.app.ui.navigation.toEntries
import com.trikoma.app.ui.other.RandomScreen
import com.trikoma.app.ui.reader.ZoomReaderScreen
import com.trikoma.app.ui.search.SearchScreen
import com.trikoma.app.ui.settings.SettingsScreen
import com.trikoma.app.ui.settings.SettingsSection
import com.trikoma.app.ui.tags.TagFilterScreen
import com.trikoma.app.ui.theme.LocalDismissOverlaysTick
import com.trikoma.app.ui.theme.LocalLiquidGlassBackdrop
import com.trikoma.app.ui.theme.conditionalLayerBackdrop
import com.trikoma.app.ui.theme.liquidGlassSurface
import com.trikoma.app.ui.theme.MdSpacing
import com.trikoma.app.ui.theme.NClientMotion
import com.trikoma.app.ui.theme.NClientTheme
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
    private val unifiedBrowseViewModel: UnifiedBrowseViewModel by viewModels()
    private val unifiedFavoritesViewModel: com.trikoma.app.ui.multisource.UnifiedFavoritesViewModel by viewModels()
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
        val shortcutAction = incoming.getStringExtra(com.trikoma.app.utility.AppShortcutsHelper.EXTRA_SHORTCUT_ACTION)
        if (!shortcutAction.isNullOrBlank()) {
            return when (shortcutAction) {
                com.trikoma.app.utility.AppShortcutsHelper.ACTION_OPEN_FAVORITES -> NClientRoute.FavoritesRoute
                com.trikoma.app.utility.AppShortcutsHelper.ACTION_SWITCH_SOURCE -> {
                    val srcKey = incoming.getStringExtra(com.trikoma.app.utility.AppShortcutsHelper.EXTRA_SHORTCUT_SOURCE)
                    SourceManager.selectSource(this, SourceId.fromKey(srcKey))
                    NClientRoute.BrowseRoute(null)
                }
                else -> null
            }
        }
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
        val host = uri.host?.lowercase().orEmpty()
        val path = uri.path?.lowercase().orEmpty()
        val segments = uri.pathSegments

        // 1. E-Hentai / ExHentai App Links (/g/{gid}/{token}/)
        if (host == "e-hentai.org" || host.endsWith(".e-hentai.org") ||
            host == "exhentai.org" || host.endsWith(".exhentai.org")
        ) {
            if (segments.size >= 3 && segments[0].equals("g", ignoreCase = true)) {
                val gid = segments[1]
                val token = segments[2]
                if (gid.all(Char::isDigit) && token.isNotBlank()) {
                    val isExLink = host == "exhentai.org" || host.endsWith(".exhentai.org")
                    return NClientRoute.UnifiedDetailRoute(
                        sourceId = SourceId.EHENTAI.dbKey,
                        galleryId = gid,
                        token = token,
                        ehForceEx = isExLink
                    )
                }
            }
            return null
        }

        // 2. JMComic App Links (/album/{id} or /photo/{id}) — 仅匹配已知 JM 域名
        val isJmHost = host == "18comic.vip" || host.endsWith(".18comic.vip") ||
            host == "18comic.org" || host.endsWith(".18comic.org") ||
            host == "jmcomic.me" || host.endsWith(".jmcomic.me") ||
            host == JmNetwork.activeApiHost.lowercase()
        if (isJmHost) {
            val isAlbum = segments.size >= 2 && segments[0].equals("album", ignoreCase = true)
            val isPhoto = segments.size >= 2 && segments[0].equals("photo", ignoreCase = true)
            if (isAlbum || isPhoto) {
                val aid = segments[1].filter(Char::isDigit)
                if (aid.isNotBlank()) {
                    return NClientRoute.UnifiedDetailRoute(
                        sourceId = SourceId.JMCOMIC.dbKey,
                        galleryId = aid,
                        jmIsPhotoLink = isPhoto
                    )
                }
            }
            return null
        }

        // 3. nHentai App Links — 显式校验 host 避免劫持第三方链接
        val isNhHost = host == "nhentai.net" || host.endsWith(".nhentai.net")
        if (!isNhHost) return null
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

    private fun hasExplicitNhBrowseIntent(incoming: Intent?): Boolean {
        if (incoming == null) return false
        val pkg = packageName
        if (incoming.getBooleanExtra("$pkg.ISBYTAG", false) ||
            incoming.getBooleanExtra("$pkg.SEARCHMODE", false) ||
            incoming.getBooleanExtra("$pkg.FAVORITE", false) ||
            incoming.getBooleanExtra("$pkg.BYBOOKMARK", false)
        ) {
            return true
        }
        val host = incoming.data?.host?.lowercase().orEmpty()
        return host.endsWith("nhentai.net")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SourceManager.init(this)
        EhCookieStore.ensureInit(this)
        JmNetwork.ensureInit(this)
        CacheLimitManager.initPredictiveBack(this)
        com.trikoma.app.utility.AppShortcutsHelper.syncDynamicShortcuts(this)
        volumeSide = getSharedPreferences("Settings", Context.MODE_PRIVATE).getBoolean("volumeSide", true)
        if (savedInstanceState == null) {
            val specialRoute = resolveSpecialRouteFromIntent(intent)
            val isNhActive = SourceManager.activeSource.value == SourceId.NHENTAI
            if (specialRoute != null) {
                if (isNhActive) {
                    browseViewModel.initializeFromIntentIfNeeded(intent = null, transferKey = null, forceReinit = true)
                }
                _pendingRouteFlow.tryEmit(specialRoute)
            } else if (hasExplicitNhBrowseIntent(intent)) {
                SourceManager.selectSource(this, SourceId.NHENTAI)
                browseViewModel.initializeFromIntentIfNeeded(intent = intent, transferKey = null, forceReinit = true)
            } else if (isNhActive) {
                // 冷启动阶段 1：仅优先加载当前记忆站点，非 nHentai 时绝不无条件强刷 nHentai
                browseViewModel.initializeFromIntentIfNeeded(intent = intent, transferKey = null, forceReinit = true)
            }
            checkForUpdatesIfNeeded()
            if (getSharedPreferences("Settings", Context.MODE_PRIVATE)
                    .getBoolean(getString(R.string.preference_key_fetch_metadata), true)
            ) {
                ScrapeTags.startWork(this)
            }
        } else if (SourceManager.activeSource.value == SourceId.NHENTAI) {
            // 进程被杀重建后仅在当前激活站点为 nHentai 且尚未初始化时恢复默认首页
            browseViewModel.initializeFromIntentIfNeeded(intent = null, transferKey = null, forceReinit = false)
        }

        val readerDeltaFlow = _readerPageDeltaFlow.asSharedFlow()
        val searchShortcutFlow = _openSearchShortcutFlow.asSharedFlow()
        val routeFlow = _pendingRouteFlow.asSharedFlow()

        setContent {
            NClientTheme {
                NClientAdaptiveApp(
                    browseViewModel = browseViewModel,
                    unifiedBrowseViewModel = unifiedBrowseViewModel,
                    unifiedFavoritesViewModel = unifiedFavoritesViewModel,
                    startRoute = NClientRoute.BrowseRoute(null),
                    readerPageDeltaFlow = readerDeltaFlow,
                    openSearchShortcutFlow = searchShortcutFlow,
                    pendingRouteFlow = routeFlow,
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
        } else if (hasExplicitNhBrowseIntent(intent)) {
            SourceManager.selectSource(this, SourceId.NHENTAI)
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
        if (!Global.shouldCheckForUpdates(this)) return
        AppUpdateManager.checkForUpdates(this, silent = true)
    }
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class, ExperimentalSharedTransitionApi::class)
@Composable
private fun NClientAdaptiveApp(
    browseViewModel: BrowseViewModel,
    unifiedBrowseViewModel: UnifiedBrowseViewModel,
    unifiedFavoritesViewModel: com.trikoma.app.ui.multisource.UnifiedFavoritesViewModel,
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
    val activeSource by SourceManager.activeSource.collectAsStateWithLifecycle()
    val isTabletOrMedium = configuration.screenWidthDp >= 600
    val isDesktopOrLargeTablet = configuration.screenWidthDp >= 1024
    val useNavigationRail = isTabletOrMedium && !isDesktopOrLargeTablet &&
        currentRoute !is NClientRoute.ReaderRoute &&
        currentRoute !is NClientRoute.UnifiedReaderRoute

    val isCoreIslandRoute = currentRoute in topKeys
    val islandVisState = remember { androidx.compose.runtime.mutableStateOf(true) }
    val onScrollDirectionChanged: (Boolean) -> Unit = remember { { up -> islandVisState.value = up } }
    val islandReserveDp = if (!isTabletOrMedium && isCoreIslandRoute) 80.dp else 0.dp

    val drawerState = rememberDrawerState(
        initialValue = if (isDesktopOrLargeTablet) DrawerValue.Open else DrawerValue.Closed
    )
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val predictiveBackEnabled by CacheLimitManager.predictiveBackEnabled.collectAsStateWithLifecycle()
    val doubleBackExitEnabled by CacheLimitManager.doubleBackExitEnabled.collectAsStateWithLifecycle()
    var dismissOverlaysTick by remember { mutableIntStateOf(0) }
    var lastBackExitMs by remember { mutableStateOf(0L) }
    var browseScrollToTopTick by remember { mutableIntStateOf(0) }
    var showJmSignInDialog by remember { mutableStateOf(false) }
    var showEhImageSearchDialog by remember { mutableStateOf(false) }

    // 两段式冷启动异步预热：
    // 阶段 1 优先完成当前记忆站点首屏（或 900ms 兜底），阶段 2 后台低优先级静默预热其余两站默认首屏与已登录收藏夹首页
    LaunchedEffect(Unit) {
        val initialSource = SourceManager.activeSource.value
        val waitPrimaryJob = launch {
            if (initialSource == SourceId.NHENTAI) {
                browseViewModel.uiState.collect { st ->
                    if (!st.isLoading && (st.galleries.isNotEmpty() || st.errorMessage != null)) {
                        throw kotlinx.coroutines.CancellationException("primary_ready")
                    }
                }
            } else {
                unifiedBrowseViewModel.primaryFirstLoadReady.collect { ready ->
                    if (ready) throw kotlinx.coroutines.CancellationException("primary_ready")
                }
            }
        }
        kotlinx.coroutines.withTimeoutOrNull(900L) {
            runCatching { waitPrimaryJob.join() }
        }
        waitPrimaryJob.cancel()

        // 后台异步预热另外两个站点的首页 + 三站中已登录站点的收藏夹第 1 页（全部静默执行，失败不打扰用户）
        SourceId.entries.forEach { src ->
            if (src != initialSource) {
                if (src == SourceId.NHENTAI) {
                    browseViewModel.initializeFromIntentIfNeeded(intent = null, transferKey = null, forceReinit = false)
                } else {
                    unifiedBrowseViewModel.prewarmSourceIfNeeded(context, src)
                }
            }
            unifiedFavoritesViewModel.prewarmFavoritesIfLoggedIn(context, src)
        }
    }

    // 抽屉即将展开或展开中时，自动通知所有页面互斥关闭搜索弹窗、筛选抽屉与软键盘
    LaunchedEffect(drawerState.targetValue) {
        if (!isDesktopOrLargeTablet && drawerState.targetValue == DrawerValue.Open) {
            dismissOverlaysTick++
            keyboardController?.hide()
            focusManager.clearFocus(force = true)
        }
    }

    // 抽屉展开时，按系统返回键优先关闭抽屉，而不是直接退出 App 或弹出当前页面
    BackHandler(enabled = !isDesktopOrLargeTablet && (drawerState.isOpen || drawerState.targetValue == DrawerValue.Open)) {
        scope.launch { drawerState.close() }
    }

    // 根部“再按一次退出”改为可选开关（默认关闭以释放 Android 14+ 系统原生 Back-to-Home 预测性返回缩放动画）
    BackHandler(
        enabled = doubleBackExitEnabled &&
            !isDesktopOrLargeTablet &&
            !drawerState.isOpen &&
            drawerState.targetValue == DrawerValue.Closed &&
            navState.isAtTrueRoot
    ) {
        val now = SystemClock.uptimeMillis()
        if (now - lastBackExitMs < 2000L) {
            (context as? Activity)?.finish()
        } else {
            lastBackExitMs = now
            Toast.makeText(context, R.string.press_back_again_exit, Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(currentRoute, isDesktopOrLargeTablet) {
        islandVisState.value = true
        dismissOverlaysTick++
        val inReader = currentRoute is NClientRoute.ReaderRoute || currentRoute is NClientRoute.UnifiedReaderRoute
        onReaderActiveChanged(inReader)
        if (inReader && drawerState.isOpen) {
            drawerState.close()
        }
    }

    LaunchedEffect(openSearchShortcutFlow, navigator, activeSource) {
        openSearchShortcutFlow.collect {
            if (activeSource == SourceId.NHENTAI) {
                navigator.navigate(NClientRoute.SearchRoute())
            } else {
                navigator.navigate(NClientRoute.UnifiedSearchBrowseRoute(sourceId = activeSource.dbKey, query = ""))
            }
        }
    }

    LaunchedEffect(pendingRouteFlow, navigator) {
        pendingRouteFlow.collect { route ->
            navigator.navigate(route)
        }
    }

    val toggleDrawer: () -> Unit = remember(drawerState, scope, focusManager, keyboardController) {
        {
            dismissOverlaysTick++
            keyboardController?.hide()
            focusManager.clearFocus(force = true)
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
            navigator.navigateDrawerDestination(route)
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
                if (key.transferKey == null && key.query == null && activeSource != SourceId.NHENTAI) {
                    UnifiedBrowseScreen(
                        sourceId = activeSource,
                        browseViewModel = unifiedBrowseViewModel,
                        isChildSearchPage = false,
                        showDrawerButton = !useNavigationRail && navState.currentStack.size <= 1,
                        onOpenDrawer = toggleDrawer,
                        onBack = { navigator.goBack() },
                        onSubmitChildSearch = { q ->
                            navigator.navigate(
                                NClientRoute.UnifiedSearchBrowseRoute(
                                    sourceId = activeSource.dbKey,
                                    query = q,
                                    title = q
                                )
                            )
                        },
                        onOpenDetail = { summary ->
                            val tKey = NavTransferCache.putUnifiedSummary(summary)
                            navigator.navigate(
                                NClientRoute.UnifiedDetailRoute(
                                    sourceId = summary.key.sourceId.dbKey,
                                    galleryId = summary.key.galleryId,
                                    token = summary.key.token,
                                    transferKey = tKey
                                )
                            )
                        },
                        onOpenDetailByKey = { gKey ->
                            navigator.navigate(
                                NClientRoute.UnifiedDetailRoute(
                                    sourceId = gKey.sourceId.dbKey,
                                    galleryId = gKey.galleryId,
                                    token = gKey.token
                                )
                            )
                        },
                        onScrollDirectionChanged = onScrollDirectionChanged,
                        scrollToTopTrigger = browseScrollToTopTick,
                        bottomOverlayPadding = if (navState.currentStack.size <= 1) islandReserveDp else 0.dp
                    )
                } else {
                    val isChildBrowse = key.transferKey != null || !key.query.isNullOrBlank()
                    val vmKey = key.transferKey ?: "q_${key.query}"
                    val routeViewModel: BrowseViewModel = if (!isChildBrowse) {
                        browseViewModel
                    } else {
                        viewModel(key = vmKey)
                    }
                    LaunchedEffect(key.transferKey, key.query) {
                        val inspKey = key.transferKey
                        val directQ = key.query
                        if (isChildBrowse) {
                            // 若 ViewModel 已初始化完成，即使 NavTransferCache 被低内存裁剪也不再把用户误踢出搜索页！
                            if (routeViewModel.isInitialized) {
                                return@LaunchedEffect
                            }
                            if (NavTransferCache.hasKey(inspKey) || !directQ.isNullOrBlank()) {
                                routeViewModel.initializeFromIntentIfNeeded(
                                    intent = null,
                                    transferKey = inspKey,
                                    forceReinit = false,
                                    directQuery = directQ
                                )
                            } else {
                                // 内存载荷已随进程结束失效且无 query 兜底：安全退回首页根页
                                navigator.goBack()
                            }
                        } else {
                            // 兜底保证首页根路由始终处于默认推荐态
                            browseViewModel.initializeFromIntentIfNeeded(
                                intent = null,
                                transferKey = null,
                                forceReinit = false
                            )
                        }
                    }
                    BrowseScreen(
                        viewModel = routeViewModel,
                        showBackButton = isChildBrowse,
                        showDrawerButton = !useNavigationRail && !isChildBrowse,
                        onOpenDrawer = toggleDrawer,
                        onBack = { navigator.goBack() },
                        onOpenSearch = { q -> navigator.navigate(NClientRoute.SearchRoute(initialQuery = q)) },
                        onSubmitDirectSearch = { rawQuery ->
                            val directId = rawQuery.trim().removePrefix("#").toIntOrNull()
                            if (directId != null && directId > 0) {
                                navigator.navigate(NClientRoute.GalleryDetailRoute(galleryId = directId))
                            } else {
                                val trimmedQ = rawQuery.trim()
                                val pKey = NavTransferCache.putSearch(
                                    SearchNavPayload(
                                        query = trimmedQ,
                                        advanced = false,
                                        tags = arrayListOf(),
                                        ranges = null
                                    )
                                )
                                navigator.navigate(NClientRoute.BrowseRoute(transferKey = pKey, query = trimmedQ))
                            }
                        },
                        onOpenTagSuggestion = { tag ->
                            val tKey = NavTransferCache.putTag(tag)
                            navigator.navigate(NClientRoute.BrowseRoute(tKey))
                        },
                        onOpenGallery = openGallery,
                        onOpenSimpleGallery = openSimpleGallery,
                        onOpenLocalFolder = openLocalFolder,
                        onOpenOnlineFavorites = openOnlineFavorites,
                        onScrollDirectionChanged = onScrollDirectionChanged,
                        scrollToTopTrigger = if (!isChildBrowse) browseScrollToTopTick else 0,
                        bottomOverlayPadding = if (!isChildBrowse && isCoreIslandRoute) islandReserveDp else 0.dp
                    )
                }
            }

            is NClientRoute.FavoritesRoute -> NavEntry(
                key = key,
                metadata = ListDetailSceneStrategy.listPane()
            ) {
                if (activeSource != SourceId.NHENTAI) {
                    UnifiedFavoritesScreen(
                        sourceId = activeSource,
                        favoritesViewModel = unifiedFavoritesViewModel,
                        showDrawerButton = !useNavigationRail,
                        onOpenDrawer = toggleDrawer,
                        onOpenAccountHub = {
                            navigator.navigate(NClientRoute.UnifiedAccountHubRoute(focusSource = activeSource.dbKey))
                        },
                        onOpenDetail = { summary ->
                            val tKey = NavTransferCache.putUnifiedSummary(summary)
                            navigator.navigate(
                                NClientRoute.UnifiedDetailRoute(
                                    sourceId = summary.key.sourceId.dbKey,
                                    galleryId = summary.key.galleryId,
                                    token = summary.key.token,
                                    transferKey = tKey
                                )
                            )
                        },
                        onScrollDirectionChanged = onScrollDirectionChanged,
                        bottomOverlayPadding = islandReserveDp
                    )
                } else {
                    FavoritesScreen(
                        showBackButton = false,
                        favoritesViewModel = unifiedFavoritesViewModel,
                        showDrawerButton = !useNavigationRail,
                        onOpenDrawer = toggleDrawer,
                        onBack = { navigator.goBack() },
                        onOpenGallery = openGallery,
                        onOpenSimpleGallery = openSimpleGallery,
                        onOpenGalleryById = { gid ->
                            navigator.navigate(NClientRoute.GalleryDetailRoute(galleryId = gid))
                        },
                        onOpenOnlineFavorites = openOnlineFavorites,
                        onOpenApiKey = { navigator.navigate(NClientRoute.UnifiedAccountHubRoute(focusSource = SourceId.NHENTAI.dbKey)) },
                        onScrollDirectionChanged = onScrollDirectionChanged,
                        bottomOverlayPadding = islandReserveDp
                    )
                }
            }

            is NClientRoute.DownloadsRoute -> NavEntry(
                key = key,
                metadata = ListDetailSceneStrategy.listPane()
            ) {
                UnifiedDownloadsScreen(
                    sourceId = activeSource,
                    showDrawerButton = !useNavigationRail,
                    onOpenDrawer = toggleDrawer,
                    onOpenOfflineReader = { rec ->
                        if (rec.key.sourceId == SourceId.NHENTAI) {
                            val gid = rec.key.galleryId.toIntOrNull() ?: 0
                            scope.launch(Dispatchers.IO) {
                                val resume = if (gid > 0) Queries.ResumeTable.pageFromId(gid).coerceAtLeast(1) else 1
                                withContext(Dispatchers.Main) {
                                    navigator.navigate(
                                        NClientRoute.ReaderRoute(
                                            galleryId = gid,
                                            initialPageOneBased = resume,
                                            isLocal = true,
                                            localFolderPath = rec.dirPath
                                        )
                                    )
                                }
                            }
                        } else {
                            scope.launch(Dispatchers.IO) {
                                val resume = MultiSourceStore.getResumePage(rec.key)
                                withContext(Dispatchers.Main) {
                                    navigator.navigate(
                                        NClientRoute.UnifiedReaderRoute(
                                            sourceId = rec.key.sourceId.dbKey,
                                            galleryId = rec.key.galleryId,
                                            token = rec.key.token,
                                            chapterId = rec.key.chapterId,
                                            initialPageZeroBased = resume,
                                            isLocal = true,
                                            localFolderPath = rec.dirPath
                                        )
                                    )
                                }
                            }
                        }
                    },
                    onOpenDetail = { rec ->
                        if (rec.key.sourceId == SourceId.NHENTAI) {
                            navigator.navigate(
                                NClientRoute.GalleryDetailRoute(
                                    galleryId = rec.key.galleryId.toIntOrNull() ?: 0,
                                    isLocal = rec.dirPath.isNotBlank(),
                                    localFolderPath = rec.dirPath.takeIf { it.isNotBlank() }
                                )
                            )
                        } else {
                            navigator.navigate(
                                NClientRoute.UnifiedDetailRoute(
                                    sourceId = rec.key.sourceId.dbKey,
                                    galleryId = rec.key.galleryId,
                                    token = rec.key.token
                                )
                            )
                        }
                    },
                    onScrollDirectionChanged = onScrollDirectionChanged,
                    bottomOverlayPadding = islandReserveDp
                )
            }

            is NClientRoute.SettingsRoute -> NavEntry(key = key) {
                SettingsScreen(
                    section = SettingsSection.MAIN,
                    showBackButton = true,
                    onBack = { navigator.goBack() },
                    onOpenSubSection = { sec ->
                        navigator.navigate(NClientRoute.SettingsSubRoute(sec.ordinal))
                    },
                    onOpenApiKey = { navigator.navigate(NClientRoute.UnifiedAccountHubRoute(focusSource = activeSource.dbKey)) }
                )
            }

            is NClientRoute.SettingsSubRoute -> NavEntry(key = key) {
                val section = SettingsSection.entries.getOrElse(key.section) { SettingsSection.MAIN }
                SettingsScreen(
                    section = section,
                    showBackButton = true,
                    onBack = { navigator.goBack() },
                    onOpenApiKey = { navigator.navigate(NClientRoute.UnifiedAccountHubRoute(focusSource = activeSource.dbKey)) }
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
                    onOpenComments = { id ->
                        navigator.navigate(
                            NClientRoute.UnifiedCommentsRoute(
                                sourceId = SourceId.NHENTAI.dbKey,
                                galleryId = id.toString(),
                                title = ""
                            )
                        )
                    },
                    onOpenApiKey = { navigator.navigate(NClientRoute.UnifiedAccountHubRoute(focusSource = SourceId.NHENTAI.dbKey)) },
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
                        readerPageDeltaFlow = readerPageDeltaFlow,
                        onBack = { navigator.goBack() }
                    )
                    recoveryError -> NClientTheme(forceDark = true, showPrivacyShield = false) {
                        Box(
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
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.prev),
                                    tint = Color.White
                                )
                            }
                            EmptyStateView(
                                icon = Icons.Rounded.WifiOff,
                                title = stringResource(R.string.unable_to_connect_to_the_site),
                                actionLabel = stringResource(R.string.retry),
                                onAction = { retryToken++ }
                            )
                        }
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

            is NClientRoute.SearchRoute -> NavEntry(key = key) {
                SearchScreen(
                    initialQuery = key.initialQuery,
                    onBack = { navigator.goBack() },
                    onSubmitSearch = { q, adv, tags, ranges ->
                        val directId = if (!adv && tags.isEmpty() && ranges.isDefault) {
                            q.trim().removePrefix("#").toIntOrNull()?.takeIf { it > 0 }
                        } else null
                        if (directId != null) {
                            navigator.replaceTop(NClientRoute.GalleryDetailRoute(galleryId = directId))
                        } else {
                            val pKey = NavTransferCache.putSearch(
                                SearchNavPayload(q, adv, tags, ranges)
                            )
                            navigator.replaceTop(
                                NClientRoute.BrowseRoute(
                                    transferKey = pKey,
                                    query = q.trim().takeIf { it.isNotBlank() && !adv && tags.isEmpty() }
                                )
                            )
                        }
                    }
                )
            }

            is NClientRoute.TagFilterRoute -> NavEntry(key = key) {
                TagFilterScreen(
                    initialTabIndex = key.initialTab,
                    showBackButton = true,
                    onBack = { navigator.goBack() },
                    onOpenApiKey = { navigator.navigate(NClientRoute.UnifiedAccountHubRoute(focusSource = SourceId.NHENTAI.dbKey)) }
                )
            }

            is NClientRoute.RandomRoute -> NavEntry(key = key) {
                RandomScreen(
                    showBackButton = true,
                    onBack = { navigator.goBack() },
                    onOpenGallery = openGallery,
                    onOpenTag = { tag ->
                        val tKey = NavTransferCache.putTag(tag)
                        navigator.navigate(NClientRoute.BrowseRoute(tKey))
                    },
                    onOpenApiKey = { navigator.navigate(NClientRoute.UnifiedAccountHubRoute(focusSource = SourceId.NHENTAI.dbKey)) }
                )
            }

            is NClientRoute.HistoryRoute -> NavEntry(key = key) {
                UnifiedHistoryScreen(
                    initialSource = activeSource,
                    onBack = { navigator.goBack() },
                    onOpenDetail = { gKey ->
                        if (gKey.sourceId == SourceId.NHENTAI) {
                            gKey.galleryId.toIntOrNull()?.let { gid ->
                                navigator.navigate(NClientRoute.GalleryDetailRoute(galleryId = gid))
                            }
                        } else {
                            navigator.navigate(
                                NClientRoute.UnifiedDetailRoute(
                                    sourceId = gKey.sourceId.dbKey,
                                    galleryId = gKey.galleryId,
                                    token = gKey.token
                                )
                            )
                        }
                    }
                )
            }

            is NClientRoute.UnifiedAccountHubRoute -> NavEntry(key = key) {
                UnifiedAccountHubScreen(
                    focusSource = key.focusSource,
                    onBack = { navigator.goBack() }
                )
            }

            is NClientRoute.UnifiedSearchBrowseRoute -> NavEntry(
                key = key,
                metadata = ListDetailSceneStrategy.listPane()
            ) {
                val sid = SourceId.fromKey(key.sourceId)
                UnifiedBrowseScreen(
                    sourceId = sid,
                    browseViewModel = unifiedBrowseViewModel,
                    initialQuery = key.query,
                    isChildSearchPage = true,
                    showDrawerButton = false,
                    onBack = { navigator.goBack() },
                    onOpenDetail = { summary ->
                        val tKey = NavTransferCache.putUnifiedSummary(summary)
                        navigator.navigate(
                            NClientRoute.UnifiedDetailRoute(
                                sourceId = summary.key.sourceId.dbKey,
                                galleryId = summary.key.galleryId,
                                token = summary.key.token,
                                transferKey = tKey
                            )
                        )
                    },
                    onOpenDetailByKey = { gKey ->
                        navigator.navigate(
                            NClientRoute.UnifiedDetailRoute(
                                sourceId = gKey.sourceId.dbKey,
                                galleryId = gKey.galleryId,
                                token = gKey.token
                            )
                        )
                    }
                )
            }

            is NClientRoute.UnifiedDetailRoute -> NavEntry(
                key = key,
                metadata = ListDetailSceneStrategy.detailPane()
            ) {
                val sid = SourceId.fromKey(key.sourceId)
                val initialSummary = remember(key.transferKey) { NavTransferCache.getUnifiedSummary(key.transferKey) }
                UnifiedDetailScreen(
                    sourceId = sid,
                    galleryId = key.galleryId,
                    token = key.token,
                    initialSummary = initialSummary,
                    ehForceEx = key.ehForceEx,
                    jmIsPhotoLink = key.jmIsPhotoLink,
                    onBack = { navigator.goBack() },
                    onOpenReader = { detail, chapterId, pageZero ->
                        val dKey = NavTransferCache.putUnifiedDetail(detail)
                        navigator.navigate(
                            NClientRoute.UnifiedReaderRoute(
                                sourceId = detail.key.sourceId.dbKey,
                                galleryId = detail.key.galleryId,
                                token = detail.key.token,
                                chapterId = chapterId,
                                initialPageZeroBased = pageZero,
                                transferKey = dKey,
                                ehForceEx = if (detail.key.sourceId == SourceId.EHENTAI) detail.ehIsEx else null
                            )
                        )
                    },
                    onOpenTagSearch = { s, tagQuery ->
                        navigator.navigate(
                            NClientRoute.UnifiedSearchBrowseRoute(
                                sourceId = s.dbKey,
                                query = tagQuery,
                                title = tagQuery
                            )
                        )
                    },
                    onOpenRelated = { rel ->
                        val tKey = NavTransferCache.putUnifiedSummary(rel)
                        navigator.navigate(
                            NClientRoute.UnifiedDetailRoute(
                                sourceId = rel.key.sourceId.dbKey,
                                galleryId = rel.key.galleryId,
                                token = rel.key.token,
                                transferKey = tKey
                            )
                        )
                    },
                    onOpenLinkedGallery = { linkedKey ->
                        navigator.navigate(
                            NClientRoute.UnifiedDetailRoute(
                                sourceId = linkedKey.sourceId.dbKey,
                                galleryId = linkedKey.galleryId,
                                token = linkedKey.token
                            )
                        )
                    },
                    onOpenComments = { detail ->
                        navigator.navigate(
                            NClientRoute.UnifiedCommentsRoute(
                                sourceId = detail.key.sourceId.dbKey,
                                galleryId = detail.key.galleryId,
                                token = detail.key.token,
                                title = detail.title,
                                ehForceEx = if (detail.key.sourceId == SourceId.EHENTAI) detail.ehIsEx else null
                            )
                        )
                    },
                    onOpenAccountHub = {
                        navigator.navigate(NClientRoute.UnifiedAccountHubRoute(focusSource = sid.dbKey))
                    },
                    onFavoriteMutated = { mutatedSource ->
                        unifiedFavoritesViewModel.invalidateSource(mutatedSource)
                    }
                )
            }

            is NClientRoute.UnifiedReaderRoute -> NavEntry(key = key) {
                val cachedDetail = remember(key.transferKey) { NavTransferCache.getUnifiedDetail(key.transferKey) }
                UnifiedReaderScreen(
                    sourceId = SourceId.fromKey(key.sourceId),
                    galleryId = key.galleryId,
                    token = key.token,
                    initialChapterId = key.chapterId,
                    initialPageZeroBased = key.initialPageZeroBased,
                    initialDetail = cachedDetail,
                    localFolderPath = key.localFolderPath,
                    ehForceEx = key.ehForceEx,
                    readerPageDeltaFlow = readerPageDeltaFlow,
                    onBack = { navigator.goBack() }
                )
            }

            is NClientRoute.UnifiedCommentsRoute -> NavEntry(
                key = key,
                metadata = ListDetailSceneStrategy.extraPane()
            ) {
                UnifiedCommentsScreen(
                    sourceId = SourceId.fromKey(key.sourceId),
                    galleryId = key.galleryId,
                    token = key.token,
                    title = key.title,
                    ehForceEx = key.ehForceEx,
                    onBack = { navigator.goBack() },
                    onOpenAccountHub = {
                        navigator.navigate(NClientRoute.UnifiedAccountHubRoute(focusSource = key.sourceId))
                    }
                )
            }

            else -> NavEntry(key = key) {
                Box(Modifier.fillMaxSize())
            }
        }
    }

    val drawerSheetContent: @Composable () -> Unit = {
        HomeDrawerContent(
            activeSource = activeSource,
            currentRoute = currentRoute,
            isDrawerVisible = isDesktopOrLargeTablet || drawerState.isOpen,
            islandRoutes = ISLAND_ROUTES,
            showTopTabs = isDesktopOrLargeTablet,
            selectedIslandIndex = selectedIslandIndex,
            islandItems = islandItems,
            onSelectSource = { newSource ->
                SourceManager.selectSource(context, newSource)
                unifiedBrowseViewModel.trimInactiveSources(newSource)
                // 切源后平滑回到当前根频道顶部，避免残留上一个源的深层子页
                val stack = navState.currentStack
                while (stack.size > 1) {
                    stack.removeLastOrNull()
                }
                if (!isDesktopOrLargeTablet) {
                    scope.launch { drawerState.close() }
                }
            },
            onSelectIsland = { idx ->
                val target = ISLAND_ROUTES[idx]
                if (navState.topLevelRoute == target && isCoreIslandRoute) {
                    if (target == NClientRoute.BrowseRoute(null)) browseScrollToTopTick++
                } else {
                    navigator.navigate(target)
                }
            },
            onOpenJmSignIn = {
                if (!isDesktopOrLargeTablet) scope.launch { drawerState.close() }
                showJmSignInDialog = true
            },
            onOpenEhImageSearch = {
                if (!isDesktopOrLargeTablet) scope.launch { drawerState.close() }
                showEhImageSearchDialog = true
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
                            val railHaptics = LocalHapticFeedback.current
                            islandItems.forEachIndexed { idx, tab ->
                                val selected = isCoreIslandRoute && selectedIslandIndex == idx
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        railHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val target = ISLAND_ROUTES[idx]
                                        if (navState.topLevelRoute == target && isCoreIslandRoute) {
                                            if (target == NClientRoute.BrowseRoute(null)) browseScrollToTopTick++
                                        } else {
                                            navigator.navigate(target)
                                        }
                                    },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1) }
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            NavigationRailItem(
                                selected = currentRoute is NClientRoute.SearchRoute || currentRoute is NClientRoute.UnifiedSearchBrowseRoute,
                                onClick = {
                                    railHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (activeSource == SourceId.NHENTAI) {
                                        navigator.navigate(NClientRoute.SearchRoute())
                                    } else {
                                        navigator.navigate(NClientRoute.UnifiedSearchBrowseRoute(sourceId = activeSource.dbKey, query = ""))
                                    }
                                },
                                icon = { Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.search)) },
                                label = { Text(stringResource(R.string.search), maxLines = 1) }
                            )
                            NavigationRailItem(
                                selected = currentRoute == NClientRoute.SettingsRoute || currentRoute is NClientRoute.SettingsSubRoute,
                                onClick = {
                                    railHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    navigator.navigateDrawerDestination(NClientRoute.SettingsRoute)
                                },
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
                    Box(modifier = Modifier.fillMaxSize()) {
                        SharedTransitionLayout {
                            CompositionLocalProvider(
                                LocalNClientSharedTransitionScope provides this,
                                LocalDisableSharedCover provides isDualPane,
                                LocalDismissOverlaysTick provides dismissOverlaysTick
                            ) {
                                NavDisplay(
                                entries = entries,
                                onBack = { navigator.goBack() },
                                sceneStrategies = listOf(sceneStrategy),
                                transitionSpec = {
                                    val fromTabIdx = ISLAND_ROUTES.indexOf(initialState.key)
                                    val toTabIdx = ISLAND_ROUTES.indexOf(targetState.key)
                                    if (fromTabIdx >= 0 && toTabIdx >= 0) {
                                        val goingRight = toTabIdx >= fromTabIdx
                                        (slideInHorizontally(NClientMotion.defaultSpatial()) { if (goingRight) it else -it } +
                                            fadeIn(NClientMotion.fastEffects())) togetherWith
                                            (slideOutHorizontally(NClientMotion.defaultSpatial()) { if (goingRight) -it / 3 else it / 3 } +
                                                fadeOut(NClientMotion.fastEffects()))
                                    } else {
                                        (slideInHorizontally(NClientMotion.defaultSpatial()) { it } +
                                            fadeIn(NClientMotion.fastEffects())) togetherWith
                                            (slideOutHorizontally(NClientMotion.defaultSpatial()) { -it / 4 } +
                                                fadeOut(NClientMotion.fastEffects()))
                                    }
                                },
                                popTransitionSpec = {
                                    val fromTabIdx = ISLAND_ROUTES.indexOf(initialState.key)
                                    val toTabIdx = ISLAND_ROUTES.indexOf(targetState.key)
                                    val isSharedCoverDetail = !isDualPane && (
                                        initialState.key is NClientRoute.GalleryDetailRoute ||
                                            initialState.key is NClientRoute.UnifiedDetailRoute
                                    )
                                    if (fromTabIdx >= 0 && toTabIdx >= 0) {
                                        val goingRight = toTabIdx >= fromTabIdx
                                        (slideInHorizontally(NClientMotion.defaultSpatial()) { if (goingRight) it else -it } +
                                            fadeIn(NClientMotion.fastEffects())) togetherWith
                                            (slideOutHorizontally(NClientMotion.defaultSpatial()) { if (goingRight) -it / 3 else it / 3 } +
                                                fadeOut(NClientMotion.fastEffects()))
                                    } else if (isSharedCoverDetail) {
                                        // 详情页返回列表时优先让共享元素封面平滑飞回网格，避免整页横滑拉扯封面
                                        fadeIn(NClientMotion.defaultEffects()) togetherWith fadeOut(NClientMotion.fastEffects())
                                    } else {
                                        (slideInHorizontally(NClientMotion.defaultSpatial()) { -it / 4 } +
                                            fadeIn(NClientMotion.defaultEffects())) togetherWith
                                            (slideOutHorizontally(NClientMotion.defaultSpatial()) { it } +
                                                fadeOut(NClientMotion.fastEffects()))
                                    }
                                },
                                predictivePopTransitionSpec = { swipeEdge ->
                                    val isRightEdge = swipeEdge == androidx.activity.BackEventCompat.EDGE_RIGHT
                                    val fromTabIdx = ISLAND_ROUTES.indexOf(initialState.key)
                                    val toTabIdx = ISLAND_ROUTES.indexOf(targetState.key)
                                    val isSharedCoverDetail = !isDualPane && (
                                        initialState.key is NClientRoute.GalleryDetailRoute ||
                                            initialState.key is NClientRoute.UnifiedDetailRoute
                                    )
                                    if (fromTabIdx >= 0 && toTabIdx >= 0) {
                                        // 频道间预测性回退同样严格遵循手指滑动边缘方向，杜绝右边缘左滑反向顶手
                                        val exitDir = if (isRightEdge) -1 else 1
                                        (slideInHorizontally(NClientMotion.defaultSpatial()) { -exitDir * it / 4 } +
                                            fadeIn(NClientMotion.fastEffects())) togetherWith
                                            (slideOutHorizontally(NClientMotion.defaultSpatial()) { exitDir * it / 2 } +
                                                scaleOut(targetScale = 0.94f, animationSpec = NClientMotion.defaultSpatial()) +
                                                fadeOut(NClientMotion.fastEffects()))
                                    } else if (isSharedCoverDetail && predictiveBackEnabled) {
                                        // 共享元素与 Predictive Back 协同避坑：不叠加整页 90% 缩小，仅轻微跟手淡出，让封面无抖动精准归位
                                        fadeIn(NClientMotion.defaultEffects()) togetherWith
                                            fadeOut(NClientMotion.fastEffects())
                                    } else if (predictiveBackEnabled) {
                                        // MD3 预测性返回：当前页随手势向滑出边轻移并微缩至 0.90f 淡出，底页从 0.94f 视差浮出
                                        val exitDir = if (isRightEdge) -1 else 1
                                        (fadeIn(NClientMotion.defaultEffects()) +
                                            slideInHorizontally(NClientMotion.defaultSpatial()) { -exitDir * it / 8 } +
                                            scaleIn(initialScale = 0.94f, animationSpec = NClientMotion.defaultSpatial())) togetherWith
                                            (slideOutHorizontally(NClientMotion.defaultSpatial()) { exitDir * it / 3 } +
                                                scaleOut(targetScale = 0.90f, animationSpec = NClientMotion.defaultSpatial()) +
                                                fadeOut(NClientMotion.fastEffects()))
                                    } else {
                                        // 关闭预测性缩放时同样遵守 swipeEdge 方向，彻底杜绝反向顶手
                                        val exitDir = if (isRightEdge) -1 else 1
                                        (slideInHorizontally(NClientMotion.defaultSpatial()) { -exitDir * it / 4 } +
                                            fadeIn(NClientMotion.defaultEffects())) togetherWith
                                            (slideOutHorizontally(NClientMotion.defaultSpatial()) { exitDir * it } +
                                                fadeOut(NClientMotion.fastEffects()))
                                    }
                                }
                                )
                            }
                        }
                    }

                    // 手机端：120Hz 零嵌套 FBO 悬浮岛导航栏（独立子作用域订阅 islandVisState，滚动方向变化零根部重组）
                    if (!isTabletOrMedium && isCoreIslandRoute) {
                        ObservedFloatingIslandBar(
                            items = islandItems,
                            selectedIndex = selectedIslandIndex,
                            visibleState = islandVisState,
                            onSelect = { idx ->
                                val target = ISLAND_ROUTES[idx]
                                if (navState.topLevelRoute == target && isCoreIslandRoute) {
                                    if (target == NClientRoute.BrowseRoute(null)) browseScrollToTopTick++
                                } else {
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
            }

            // 全局 MD3 应用更新弹窗宿主
            AppUpdateDialogHost()

            if (showJmSignInDialog) {
                JmSignInDialog(
                    onDismiss = { showJmSignInDialog = false },
                    onOpenLogin = {
                        showJmSignInDialog = false
                        navigator.navigate(NClientRoute.UnifiedAccountHubRoute(focusSource = SourceId.JMCOMIC.dbKey))
                    }
                )
            }
            if (showEhImageSearchDialog) {
                EhImageSearchDialog(
                    onDismiss = { showEhImageSearchDialog = false },
                    onOpenGallery = { summary ->
                        val tKey = NavTransferCache.putUnifiedSummary(summary)
                        navigator.navigate(
                            NClientRoute.UnifiedDetailRoute(
                                sourceId = summary.key.sourceId.dbKey,
                                galleryId = summary.key.galleryId,
                                token = summary.key.token,
                                transferKey = tKey
                            )
                        )
                    }
                )
            }
        }
    }

    if (isDesktopOrLargeTablet) {
        DismissibleNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                DismissibleDrawerSheet(
                    drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(256.dp)
                ) {
                    drawerSheetContent()
                }
            },
            content = mainContent
        )
    } else {
        val drawerBackdrop = rememberLayerBackdrop()
        val drawerShape = remember { RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp) }
        val drawerGlassActive by remember(drawerState) {
            androidx.compose.runtime.derivedStateOf {
                drawerState.currentValue != DrawerValue.Closed ||
                    drawerState.targetValue != DrawerValue.Closed ||
                    drawerState.isAnimationRunning
            }
        }
        val drawerBlocking by remember(drawerState) {
            androidx.compose.runtime.derivedStateOf {
                drawerState.isOpen || drawerState.targetValue == DrawerValue.Open
            }
        }
        ModalNavigationDrawer(
            drawerState = drawerState,
            // 仅抽屉展开时允许左滑关闭，避免与全面屏系统返回手势和瀑布流滑动冲突
            gesturesEnabled = drawerState.isOpen,
            scrimColor = Color.Black.copy(alpha = 0.44f),
            drawerContent = {
                ModalDrawerSheet(
                    drawerContainerColor = Color.Transparent,
                    drawerShape = drawerShape,
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(256.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (drawerGlassActive) {
                                    Modifier.liquidGlassSurface(
                                        shape = drawerShape,
                                        backdrop = drawerBackdrop,
                                        blurRadius = 14.dp,
                                        lensHeight = 10.dp,
                                        lensAmount = 14.dp,
                                        chromaticAberration = false,
                                        highLegibility = true
                                    )
                                } else {
                                    Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow)
                                }
                            )
                    ) {
                        drawerSheetContent()
                    }
                }
            },
            content = {
                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .conditionalLayerBackdrop(drawerBackdrop, drawerGlassActive)
                    ) {
                        mainContent()
                    }
                    // 全屏互斥事件拦截层：抽屉展开或动画期间彻底拦截背后全部页面点击，点击遮罩即收起抽屉
                    if (drawerBlocking) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    detectTapGestures {
                                        scope.launch { drawerState.close() }
                                    }
                                }
                        )
                    }
                }
            }
        )
    }
}

@Composable
private fun ObservedFloatingIslandBar(
    items: List<IslandTabItem>,
    selectedIndex: Int,
    visibleState: androidx.compose.runtime.State<Boolean>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    FloatingIslandTabBar(
        items = items,
        selectedIndex = selectedIndex,
        visible = visibleState.value,
        onSelect = onSelect,
        modifier = modifier
    )
}

