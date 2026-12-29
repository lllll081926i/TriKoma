package com.trikoma.app.ui.settings

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.trikoma.app.files.DownloadFiles
import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.platform.LocalWindowInfo
import com.trikoma.app.ui.components.canSplitContent
import com.trikoma.app.ui.components.separatingFold
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SwipeRight
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.clip
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.trikoma.app.ui.components.LiquidGlassIconButton
import com.trikoma.app.ui.theme.LocalLiquidGlassBackdrop
import com.trikoma.app.ui.theme.ambientGlassBackdropCanvas
import com.trikoma.app.ui.theme.liquidGlassSurface
import com.trikoma.app.ui.theme.appHeaderSurface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.trikoma.app.ui.components.LocalPaneWidth
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.trikoma.app.R
import com.trikoma.app.async.ScrapeTags
import com.trikoma.app.components.launcher.LauncherCalculator
import com.trikoma.app.components.launcher.LauncherReal
import com.trikoma.app.settings.AuthStateStore
import com.trikoma.app.settings.AuthStore
import com.trikoma.app.settings.CacheLimitManager
import com.trikoma.app.settings.Global
import com.trikoma.app.settings.Login
import com.trikoma.app.settings.PrivacyLockManager
import com.trikoma.app.sources.core.SourceId
import com.trikoma.app.sources.eh.EhApiClient
import com.trikoma.app.sources.eh.EhCookieStore
import com.trikoma.app.sources.jm.JmApiClient
import com.trikoma.app.sources.jm.JmNetwork
import com.trikoma.app.ui.components.AppUpdateManager
import com.trikoma.app.ui.components.Md3ChoiceBottomSheet
import com.trikoma.app.ui.components.Md3InputDialog
import com.trikoma.app.ui.components.Md3SheetChoice
import com.trikoma.app.ui.theme.AppThemeMode
import com.trikoma.app.ui.theme.MdSpacing
import com.trikoma.app.ui.theme.NClientMotion
import com.trikoma.app.ui.theme.ThemeStateHolder
import com.trikoma.app.utility.LogUtility
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt

enum class SettingsSection {
    MAIN, APPEARANCE, READER, STORAGE, PRIVACY, SITE_NHENTAI, SITE_EHENTAI, SITE_JMCOMIC
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    section: SettingsSection = SettingsSection.MAIN,
    showBackButton: Boolean = false,
    onBack: () -> Unit = {},
    onOpenSubSection: (SettingsSection) -> Unit = {},
    onOpenApiKey: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val appContext = remember(context) { context.applicationContext }
    val windowWidth = LocalPaneWidth.current
    val haptics = LocalHapticFeedback.current
    val windowHeight = LocalWindowInfo.current.containerDpSize.height
    val hinge = separatingFold()?.takeIf { it.vertical }
    val split = hinge?.takeIf { canSplitContent(windowWidth, windowHeight, it) }
    val isTabletDualPane = split != null || (hinge == null && windowWidth >= 720.dp)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val prefs = remember(appContext) { appContext.getSharedPreferences("Settings", Context.MODE_PRIVATE) }
    val sectionStates = SettingsSection.entries.map { rememberLazyListState() }
    var selection by rememberSaveable(section) { mutableStateOf<SettingsSection?>(null) }
    val activeSection = selection ?: section
    val tabletSelectedSection = if (activeSection == SettingsSection.MAIN) SettingsSection.APPEARANCE else activeSection
    val returnToMenu = !isTabletDualPane && section == SettingsSection.MAIN && selection != null
    BackHandler(enabled = returnToMenu) { selection = null }
    val predictiveBackEnabled by CacheLimitManager.predictiveBackEnabled.collectAsStateWithLifecycle()
    val doubleBackExitEnabled by CacheLimitManager.doubleBackExitEnabled.collectAsStateWithLifecycle()
    val siteProxyOverrides by com.trikoma.app.settings.ProxyManager.siteOverrides.collectAsStateWithLifecycle()
    var siteProxyDialogSource by remember { mutableStateOf<SourceId?>(null) }

    val themeConfig by ThemeStateHolder.config.collectAsStateWithLifecycle()
    var themeMode by remember(themeConfig.mode) { mutableStateOf(themeConfig.mode) }
    var dynamicColor by remember(themeConfig.dynamicColor) { mutableStateOf(themeConfig.dynamicColor) }

    var showThemeSheet by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showTitleTypeSheet by remember { mutableStateOf(false) }
    var showMobileUsageSheet by remember { mutableStateOf(false) }
    var showWifiUsageSheet by remember { mutableStateOf(false) }
    var showJmShuntSheet by remember { mutableStateOf(false) }
    var showJmHostSheet by remember { mutableStateOf(false) }
    var showMirrorUrlDialog by remember { mutableStateOf(false) }
    var showCacheLimitSheet by remember { mutableStateOf(false) }
    var showProxyDialog by remember { mutableStateOf(false) }
    var showDiagnosticsSheet by remember { mutableStateOf(false) }
    var showDownloadPathSheet by remember { mutableStateOf(false) }
    var showDownloadManualPathDialog by remember { mutableStateOf(false) }
    var cacheSizeText by remember { mutableStateOf("…") }
    var prefVersion by remember { mutableIntStateOf(0) }
    var cacheVersion by remember { mutableIntStateOf(0) }

    // Dedicated cacheVersion so toggling unrelated preferences never recursively walks cacheDir
    LaunchedEffect(cacheVersion) {
        val bytes = withContext(Dispatchers.IO) { Global.recursiveSize(appContext.cacheDir) }
        cacheSizeText = Formatter.formatFileSize(appContext, bytes)
    }

    var downloadPathAvailable by remember { mutableStateOf(true) }
    LaunchedEffect(prefVersion) {
        downloadPathAvailable = withContext(Dispatchers.IO) { DownloadFiles.available(appContext) }
    }
    val downloadDirLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val resolved = withContext(Dispatchers.IO) { DownloadFiles.select(appContext, uri) }
                if (resolved) {
                    prefVersion++
                } else {
                    snackbarHostState.showSnackbar(resources.getString(R.string.failed))
                }
            }
        }
    }

    val topTitle = when (if (isTabletDualPane) tabletSelectedSection else activeSection) {
        SettingsSection.MAIN -> stringResource(R.string.settings)
        SettingsSection.APPEARANCE -> stringResource(R.string.settings_cat_appearance)
        SettingsSection.READER -> stringResource(R.string.settings_cat_browsing)
        SettingsSection.STORAGE -> stringResource(R.string.settings_cat_storage)
        SettingsSection.PRIVACY -> stringResource(R.string.settings_cat_privacy)
        SettingsSection.SITE_NHENTAI -> SourceId.NHENTAI.displayName
        SettingsSection.SITE_EHENTAI -> "E-Hentai / ExHentai"
        SettingsSection.SITE_JMCOMIC -> SourceId.JMCOMIC.displayName
    }

    val settingsBackdrop = rememberLayerBackdrop()

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        val statusTopPad = innerPadding.calculateTopPadding()
        val headerSpace = if (isTabletDualPane) 8.dp else statusTopPad + 48.dp
        val renderSectionList: @Composable (SettingsSection, Modifier) -> Unit = { currentSection, listMod ->
            val sectionListState = sectionStates[currentSection.ordinal]
            LazyColumn(
                state = sectionListState,
                modifier = listMod,
                contentPadding = PaddingValues(
                    start = 12.dp,
                    end = 12.dp,
                    top = headerSpace,
                    bottom = innerPadding.calculateBottomPadding() + MdSpacing.md
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (currentSection) {
                    SettingsSection.MAIN -> {
                        val onPickCat: (SettingsSection) -> Unit = { sec ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (isTabletDualPane) selection = sec else onOpenSubSection(sec)
                        }
                        // 1. 三站账号总览
                        item(key = "sec_account") {
                            val authVersion by AuthStateStore.authVersion.collectAsStateWithLifecycle()
                            val ehSession by EhCookieStore.session.collectAsStateWithLifecycle()
                            val jmProfile by JmNetwork.userProfile.collectAsStateWithLifecycle()
                            val nhLogged = remember(prefVersion, authVersion) { AuthStore.hasValidApiKey(appContext) }
                            val loggedCount = (if (nhLogged) 1 else 0) + (if (ehSession.isLoggedIn) 1 else 0) + (if (jmProfile.isLoggedIn) 1 else 0)
                            SettingsCardContainer {
                                SingleRowNavigationItem(
                                    icon = Icons.Rounded.Key,
                                    title = stringResource(R.string.settings_accounts),
                                    trailingValue = if (loggedCount > 0) stringResource(R.string.settings_accounts_count, loggedCount)
                                    else stringResource(R.string.not_logged_in),
                                    onClick = onOpenApiKey,
                                    showDivider = false
                                )
                            }
                        }

                        // 2. 通用设置（含显眼的原生三语切换入口）
                        item(key = "hdr_general") {
                            SettingsSectionHeader(stringResource(R.string.settings_section_general))
                        }
                        item(key = "sec_categories") {
                            val themeNames = stringArrayResource(R.array.theme)
                            val appearanceSummary = when (themeMode) {
                                AppThemeMode.SYSTEM -> stringResource(R.string.system_default)
                                AppThemeMode.LIGHT -> themeNames.getOrElse(0) { "Light" }
                                AppThemeMode.DARK -> themeNames.getOrElse(1) { "Dark" }
                                AppThemeMode.BLACK -> stringResource(R.string.theme_black)
                            }
                            val keepHist = remember(prefVersion, activeSection) {
                                prefs.getBoolean(resources.getString(R.string.preference_key_keep_history), true)
                            }
                            val readerSummary = if (keepHist) null else stringResource(R.string.status_none)
                            val usageChoices = listOf(
                                stringResource(R.string.data_usage_no),
                                stringResource(R.string.data_usage_thumb),
                                stringResource(R.string.data_usage_full)
                            )
                            val wifiVal = remember(prefVersion, activeSection) {
                                prefs.getInt(resources.getString(R.string.key_wifi_usage), 2).coerceIn(0, 2)
                            }
                            val lockEnabled = remember(prefVersion, activeSection) {
                                prefs.getBoolean(resources.getString(R.string.preference_key_has_credentials), false)
                            }
                            val disguiseEnabled by PrivacyLockManager.isDisguisedAsCalculator.collectAsStateWithLifecycle()
                            val privacySummary = when {
                                disguiseEnabled -> stringResource(R.string.app_name_fake_calculator)
                                lockEnabled -> stringResource(R.string.use_device_credentials)
                                else -> null
                            }
                            val currentLangDisplay = remember(prefVersion, resources.configuration.locales) {
                                formatAppLanguageLabel(resources, AppCompatDelegate.getApplicationLocales().toLanguageTags())
                            }

                            SettingsCardContainer {
                                SingleRowNavigationItem(
                                    icon = Icons.Rounded.Palette,
                                    title = stringResource(R.string.settings_cat_appearance),
                                    trailingValue = appearanceSummary,
                                    selected = isTabletDualPane && tabletSelectedSection == SettingsSection.APPEARANCE,
                                    onClick = { onPickCat(SettingsSection.APPEARANCE) }
                                )
                                SingleRowValueItem(
                                    icon = Icons.Rounded.Language,
                                    title = stringResource(R.string.change_language),
                                    value = currentLangDisplay,
                                    onClick = { showLanguageSheet = true }
                                )
                                SingleRowNavigationItem(
                                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                                    title = stringResource(R.string.settings_cat_browsing),
                                    trailingValue = readerSummary,
                                    selected = isTabletDualPane && tabletSelectedSection == SettingsSection.READER,
                                    onClick = { onPickCat(SettingsSection.READER) }
                                )
                                SingleRowNavigationItem(
                                    icon = Icons.Rounded.Folder,
                                    title = stringResource(R.string.settings_cat_storage),
                                    trailingValue = usageChoices[wifiVal],
                                    selected = isTabletDualPane && tabletSelectedSection == SettingsSection.STORAGE,
                                    onClick = { onPickCat(SettingsSection.STORAGE) }
                                )
                                SingleRowNavigationItem(
                                    icon = Icons.Rounded.Security,
                                    title = stringResource(R.string.settings_cat_privacy),
                                    trailingValue = privacySummary,
                                    selected = isTabletDualPane && tabletSelectedSection == SettingsSection.PRIVACY,
                                    onClick = { onPickCat(SettingsSection.PRIVACY) },
                                    showDivider = false
                                )
                            }
                        }

                        // 3. 站点独立设置
                        item(key = "hdr_sites") {
                            SettingsSectionHeader(stringResource(R.string.settings_section_sites))
                        }
                        item(key = "sec_sites") {
                            val ehSession by EhCookieStore.session.collectAsStateWithLifecycle()
                            val authVersion by AuthStateStore.authVersion.collectAsStateWithLifecycle()
                            val nhLogged = remember(prefVersion, authVersion) { AuthStore.hasValidApiKey(appContext) }
                            val jmHost by JmNetwork.activeApiHostFlow.collectAsStateWithLifecycle()
                            SettingsCardContainer {
                                SingleRowNavigationItem(
                                    icon = Icons.Rounded.Language,
                                    title = SourceId.NHENTAI.displayName,
                                    trailingValue = if (nhLogged) stringResource(R.string.signed_in_status) else null,
                                    selected = isTabletDualPane && tabletSelectedSection == SettingsSection.SITE_NHENTAI,
                                    onClick = { onPickCat(SettingsSection.SITE_NHENTAI) }
                                )
                                SingleRowNavigationItem(
                                    icon = Icons.Rounded.Language,
                                    title = "E-Hentai / ExHentai",
                                    trailingValue = if (ehSession.useExHentai) "ExH" else "E-H",
                                    selected = isTabletDualPane && tabletSelectedSection == SettingsSection.SITE_EHENTAI,
                                    onClick = { onPickCat(SettingsSection.SITE_EHENTAI) }
                                )
                                SingleRowNavigationItem(
                                    icon = Icons.Rounded.Language,
                                    title = SourceId.JMCOMIC.displayName,
                                    trailingValue = jmHost.removePrefix("www.").substringBefore('.').ifBlank { jmHost },
                                    selected = isTabletDualPane && tabletSelectedSection == SettingsSection.SITE_JMCOMIC,
                                    onClick = { onPickCat(SettingsSection.SITE_JMCOMIC) },
                                    showDivider = false
                                )
                            }
                        }

                        // 4. 关于与更新（默认自动检查更新 + 默认内置国内 GitHub 下载加速）
                        item(key = "hdr_data") {
                            SettingsSectionHeader(stringResource(R.string.settings_section_about))
                        }
                        item(key = "sec_data_about") {
                            val mirrorUrl = remember(prefVersion) {
                                AppUpdateManager.getMirrorUrl(appContext)
                            }
                            val mirrorDisplay = remember(mirrorUrl) {
                                if (mirrorUrl.isBlank()) null
                                else mirrorUrl.removePrefix("https://").removePrefix("http://").trimEnd('/')
                            }
                            SettingsCardContainer {
                                SingleRowValueItem(
                                    icon = Icons.Rounded.CleaningServices,
                                    title = stringResource(R.string.clear_cache),
                                    value = cacheSizeText,
                                    onClick = {
                                        scope.launch {
                                            com.trikoma.app.settings.AppCacheRegistry.clearMemoryCaches(appContext)
                                            withContext(Dispatchers.IO) {
                                                com.trikoma.app.settings.AppCacheRegistry.clearDiskCaches(appContext)
                                            }
                                            cacheVersion++
                                            snackbarHostState.showSnackbar(resources.getString(R.string.cache_cleared))
                                        }
                                    }
                                )
                                val currentCacheCapMb = remember(prefVersion) { CacheLimitManager.getCacheLimitMb(appContext) }
                                val cacheCapLabel = when {
                                    currentCacheCapMb <= 0 -> stringResource(R.string.settings_cache_limit_unlimited)
                                    currentCacheCapMb >= 1024 -> "${currentCacheCapMb / 1024} GB"
                                    else -> "$currentCacheCapMb MB"
                                }
                                SingleRowValueItem(
                                    icon = Icons.Rounded.Storage,
                                    title = stringResource(R.string.settings_cache_limit),
                                    value = cacheCapLabel,
                                    onClick = { showCacheLimitSheet = true }
                                )
                                val check by AppUpdateManager.checkStatus.collectAsStateWithLifecycle()
                                val localBuild = com.trikoma.app.BuildConfig.FLAVOR == "pre28"
                                val checking = check == R.string.update_checking
                                val summary = when {
                                    localBuild -> stringResource(R.string.update_local_build)
                                    check != null -> stringResource(check!!)
                                    else -> stringResource(R.string.update_version_current,
                                        com.trikoma.app.BuildConfig.VERSION_NAME.substringBefore("-"))
                                }
                                ListItem(
                                    supportingContent = { Text(summary) },
                                    leadingContent = {
                                        if (checking) {
                                            androidx.compose.material3.CircularProgressIndicator(
                                                modifier = Modifier.size(24.dp), strokeWidth = 2.dp
                                            )
                                        } else Icon(Icons.Rounded.SystemUpdate, contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary)
                                    },
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                    modifier = Modifier.clickable(enabled = !localBuild && !checking) {
                                        AppUpdateManager.checkForUpdates(appContext, silent = false)
                                    }
                                ) { Text(stringResource(R.string.check_for_updates)) }
                                if (!localBuild) {
                                    PrefSwitchRow(
                                        title = stringResource(R.string.auto_check_updates),
                                        key = stringResource(R.string.preference_key_check_update),
                                        defaultVal = true,
                                        refreshVersion = prefVersion,
                                        onChanged = { prefVersion++ }
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                                SingleRowValueItem(
                                    icon = Icons.Rounded.BugReport,
                                    title = stringResource(R.string.settings_feedback),
                                    value = "GitHub",
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/lllll081926i/TriKoma/issues/new"))
                                            )
                                        }
                                    }
                                )
                                SingleRowValueItem(
                                    icon = Icons.Rounded.Speed,
                                    title = stringResource(R.string.settings_update_accelerate),
                                    value = mirrorDisplay ?: stringResource(R.string.settings_update_mirror_disabled),
                                    onClick = { showMirrorUrlDialog = true },
                                    showDivider = false
                                )
                            }
                        }
                    }

                    // Level-2: Appearance & Theme (fixed R.array.theme 0-based indexing!)
                    SettingsSection.APPEARANCE -> {
                        item(key = "sec_appearance") {
                            val themeNames = stringArrayResource(R.array.theme)
                            val themeLabel = when (themeMode) {
                                AppThemeMode.SYSTEM -> stringResource(R.string.system_default)
                                AppThemeMode.LIGHT -> themeNames.getOrElse(0) { "Light" }
                                AppThemeMode.DARK -> themeNames.getOrElse(1) { "Dark" }
                                AppThemeMode.BLACK -> stringResource(R.string.theme_black)
                            }
                            val currentLocaleTag = remember(prefVersion, resources.configuration.locales) {
                                formatAppLanguageLabel(resources, AppCompatDelegate.getApplicationLocales().toLanguageTags())
                            }

                            SettingsCardContainer {
                                SingleRowValueItem(
                                    icon = Icons.Rounded.DarkMode,
                                    title = stringResource(R.string.change_theme),
                                    value = themeLabel,
                                    onClick = { showThemeSheet = true }
                                )
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    SettingsSwitchRow(
                                        icon = Icons.Rounded.ColorLens,
                                        title = stringResource(R.string.dynamic_color),
                                        checked = dynamicColor,
                                        onCheckedChange = { next ->
                                            dynamicColor = next
                                            ThemeStateHolder.setDynamicColor(appContext, next)
                                        },
                                        showDivider = true
                                    )
                                }
                                SettingsSwitchRow(
                                    icon = Icons.Rounded.SwipeRight,
                                    title = stringResource(R.string.settings_predictive_back),
                                    checked = predictiveBackEnabled,
                                    onCheckedChange = { next ->
                                        CacheLimitManager.setPredictiveBackEnabled(appContext, next)
                                    },
                                    showDivider = true
                                )
                                SettingsSwitchRow(
                                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                    title = stringResource(R.string.settings_double_back_exit),
                                    checked = doubleBackExitEnabled,
                                    onCheckedChange = { next ->
                                        CacheLimitManager.setDoubleBackExitEnabled(appContext, next)
                                    },
                                    showDivider = false
                                )
                            }
                        }
                    }

                    // Level-2: 浏览与历史（全局标题语言偏好对 nHentai 与 E-Hentai 统一生效）
                    SettingsSection.READER -> {
                        item(key = "sec_reader") {
                            SettingsCardContainer {
                                SingleRowValueItem(
                                    icon = Icons.Rounded.Title,
                                    title = stringResource(R.string.change_title_type),
                                    value = stringArrayResource(R.array.title_type_array)
                                        .getOrElse(Global.getTitleType().ordinal) { "" },
                                    onClick = { showTitleTypeSheet = true }
                                )
                                PrefSwitchRow(
                                    title = stringResource(R.string.show_gallery_titles),
                                    key = stringResource(R.string.preference_key_show_titles),
                                    defaultVal = true,
                                    refreshVersion = prefVersion,
                                    onChanged = { Global.reloadPreferencesOnly(appContext) }
                                )
                                PrefSwitchRow(
                                    title = stringResource(R.string.keep_history),
                                    key = stringResource(R.string.preference_key_keep_history),
                                    defaultVal = true,
                                    refreshVersion = prefVersion,
                                    onChanged = { Global.reloadPreferencesOnly(appContext) }
                                )
                                PrefSliderRow(
                                    title = stringResource(R.string.history_size),
                                    key = stringResource(R.string.preference_key_max_history_size),
                                    defaultVal = 25,
                                    range = 5f..100f,
                                    steps = 18,
                                    refreshVersion = prefVersion,
                                    onChanged = {
                                        Global.reloadPreferencesOnly(appContext)
                                        scope.launch(Dispatchers.IO) {
                                            com.trikoma.app.sources.core.MultiSourceStore.pruneOldRecords()
                                        }
                                    },
                                    showDivider = false
                                )
                            }
                        }
                    }

                    // Level-2: Downloads, Paths (consolidated 4 rows -> 2 rows!) & Data Usage
                    SettingsSection.STORAGE -> {
                        item(key = "sec_storage") {
                            val usageChoices = listOf(
                                stringResource(R.string.data_usage_no),
                                stringResource(R.string.data_usage_thumb),
                                stringResource(R.string.data_usage_full)
                            )
                            val dlPathVal = when {
                                !downloadPathAvailable -> stringResource(R.string.download_tree_unavailable)
                                DownloadFiles.tree(appContext).isNotBlank() -> stringResource(
                                    R.string.download_mirror_path, Uri.decode(DownloadFiles.tree(appContext))
                                )
                                else -> Global.getCustomDownloadPath(appContext).ifBlank { stringResource(R.string.default_location) }
                            }
                            val mobileVal = prefs.getInt(stringResource(R.string.key_mobile_usage), 2).coerceIn(0, 2)
                            val wifiVal = prefs.getInt(stringResource(R.string.key_wifi_usage), 2).coerceIn(0, 2)
                            val proxyCfg by com.trikoma.app.settings.ProxyManager.config.collectAsStateWithLifecycle()

                            SettingsCardContainer {
                                SingleRowValueItem(
                                    icon = Icons.Rounded.Download,
                                    title = stringResource(R.string.custom_download_location),
                                    value = dlPathVal,
                                    onClick = { showDownloadPathSheet = true }
                                )
                                SingleRowValueItem(
                                    icon = Icons.Rounded.SignalCellularAlt,
                                    title = stringResource(R.string.mobile_data_usage_setting),
                                    value = usageChoices[mobileVal],
                                    onClick = { showMobileUsageSheet = true }
                                )
                                SingleRowValueItem(
                                    icon = Icons.Rounded.Wifi,
                                    title = stringResource(R.string.wifi_data_usage_setting),
                                    value = usageChoices[wifiVal],
                                    onClick = { showWifiUsageSheet = true }
                                )
                                SingleRowValueItem(
                                    icon = Icons.Rounded.Language,
                                    title = stringResource(R.string.settings_proxy_title),
                                    value = if (proxyCfg.isActive) proxyCfg.summaryText() else stringResource(R.string.settings_proxy_direct),
                                    onClick = { showProxyDialog = true }
                                )
                                SingleRowValueItem(
                                    icon = Icons.Rounded.Speed,
                                    title = stringResource(R.string.settings_net_diag_title),
                                    value = stringResource(R.string.settings_net_diag_action),
                                    onClick = { showDiagnosticsSheet = true },
                                    showDivider = false
                                )
                            }
                        }
                    }

                    // Level-2: Privacy & Security (purely privacy/security items only!)
                    SettingsSection.PRIVACY -> {
                        item(key = "sec_privacy") {
                            val canAuth = remember {
                                BiometricManager.from(appContext).canAuthenticate(BIOMETRIC_WEAK or DEVICE_CREDENTIAL)
                            }
                            val credKey = stringResource(R.string.preference_key_has_credentials)
                            var hasCred by remember(prefVersion) { mutableStateOf(prefs.getBoolean(credKey, false)) }

                            val canAuthSuccess = canAuth == BiometricManager.BIOMETRIC_SUCCESS
                            SettingsCardContainer {
                                SettingsSwitchRow(
                                    icon = Icons.Rounded.Lock,
                                    title = stringResource(R.string.use_device_credentials),
                                    subtitle = if (!canAuthSuccess) stringResource(R.string.device_credentials_unavailable) else null,
                                    enabled = canAuthSuccess,
                                    checked = hasCred,
                                    onCheckedChange = { next ->
                                        hasCred = next
                                        prefs.edit().putBoolean(credKey, next).apply()
                                    },
                                    showDivider = true
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                                PrefSwitchRow(
                                    title = stringResource(R.string.title_hide_multitasking),
                                    key = stringResource(R.string.preference_key_hide_multitasking),
                                    defaultVal = true,
                                    refreshVersion = prefVersion,
                                    onChanged = { enabled ->
                                        Global.reloadPreferencesOnly(appContext)
                                        PrivacyLockManager.setHideMultitask(enabled)
                                        val act = context as? android.app.Activity
                                        if (act != null) {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                act.setRecentsScreenshotEnabled(!enabled)
                                                act.window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                                            } else {
                                                if (enabled) act.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                                                else act.window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                                            }
                                        }
                                    }
                                )
                                PrefSwitchRow(
                                    title = stringResource(R.string.disguise_app_in_drawer),
                                    key = stringResource(R.string.preference_key_fake_icon),
                                    defaultVal = false,
                                    refreshVersion = prefVersion,
                                    onChanged = { enabled ->
                                        runCatching {
                                            val pm = appContext.packageManager
                                            val real = ComponentName(appContext, LauncherReal::class.java)
                                            val calc = ComponentName(appContext, LauncherCalculator::class.java)
                                            pm.setComponentEnabledSetting(
                                                real,
                                                if (enabled) PackageManager.COMPONENT_ENABLED_STATE_DISABLED else PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                                                PackageManager.DONT_KILL_APP
                                            )
                                            pm.setComponentEnabledSetting(
                                                calc,
                                                if (enabled) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                                                PackageManager.DONT_KILL_APP
                                            )
                                            PrivacyLockManager.setDisguisedAsCalculator(enabled)
                                        }
                                    },
                                    showDivider = false
                                )
                            }
                        }
                    }

                    // 站点独立设置：nHentai
                    SettingsSection.SITE_NHENTAI -> {
                        item(key = "sec_site_nh") {
                            val nhProxySummary = (siteProxyOverrides[SourceId.NHENTAI]
                                ?: com.trikoma.app.settings.SiteProxyOverride()).summaryText()
                            SettingsCardContainer {
                                SingleRowValueItem(
                                    icon = Icons.Rounded.Language,
                                    title = stringResource(R.string.settings_site_proxy),
                                    value = nhProxySummary,
                                    onClick = { siteProxyDialogSource = SourceId.NHENTAI }
                                )
                                PrefSwitchRow(
                                    title = stringResource(R.string.remove_ignored_galleries),
                                    key = stringResource(R.string.preference_key_remove_ignored),
                                    defaultVal = true,
                                    refreshVersion = prefVersion,
                                    onChanged = { Global.reloadPreferencesOnly(appContext) }
                                )
                                PrefSwitchRow(
                                    title = stringResource(R.string.exact_title_match_title),
                                    key = stringResource(R.string.preference_key_exact_title_match),
                                    defaultVal = false,
                                    refreshVersion = prefVersion,
                                    onChanged = { Global.reloadPreferencesOnly(appContext) }
                                )
                                PrefSwitchRow(
                                    title = stringResource(R.string.use_account_tag),
                                    key = stringResource(R.string.preference_key_use_account_tag),
                                    defaultVal = false,
                                    refreshVersion = prefVersion,
                                    onChanged = { Global.reloadPreferencesOnly(appContext) }
                                )
                                PrefSwitchRow(
                                    title = stringResource(R.string.title_fetch_metadata),
                                    key = stringResource(R.string.preference_key_fetch_metadata),
                                    defaultVal = true,
                                    refreshVersion = prefVersion,
                                    onChanged = { on ->
                                        if (on) ScrapeTags.startWork(appContext)
                                        Global.reloadPreferencesOnly(appContext)
                                    },
                                    showDivider = false
                                )
                            }
                        }
                    }

                    // 站点独立设置：E-Hentai / ExHentai
                    SettingsSection.SITE_EHENTAI -> {
                        item(key = "sec_site_eh") {
                            val ehSession by EhCookieStore.session.collectAsStateWithLifecycle()
                            var quotaText by remember { mutableStateOf<String?>(null) }
                            val toggleEx: (Boolean) -> Unit = { target ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (!target) {
                                    EhCookieStore.setUseExHentai(appContext, false)
                                } else if (!ehSession.isLoggedIn) {
                                    onOpenApiKey()
                                } else if (ehSession.hasValidExAccess) {
                                    EhCookieStore.setUseExHentai(appContext, true)
                                } else {
                                    scope.launch {
                                        val ok = EhApiClient.unlockExHentai(appContext, autoSwitchToEx = true).getOrDefault(false)
                                        snackbarHostState.showSnackbar(
                                            resources.getString(if (ok) R.string.eh_ex_unlocked else R.string.eh_ex_no_access)
                                        )
                                    }
                                }
                            }
                            val ehProxySummary = (siteProxyOverrides[SourceId.EHENTAI]
                                ?: com.trikoma.app.settings.SiteProxyOverride()).summaryText()
                            SettingsCardContainer {
                                SingleRowValueItem(
                                    icon = Icons.Rounded.Language,
                                    title = stringResource(R.string.settings_site_proxy),
                                    value = ehProxySummary,
                                    onClick = { siteProxyDialogSource = SourceId.EHENTAI }
                                )
                                SettingsSwitchRow(
                                    title = stringResource(R.string.settings_eh_ex_mode),
                                    checked = ehSession.useExHentai,
                                    onCheckedChange = toggleEx,
                                    showDivider = true
                                )
                                SettingsSwitchRow(
                                    title = stringResource(R.string.settings_eh_prefer_original),
                                    checked = ehSession.preferOriginalImage,
                                    onCheckedChange = { next ->
                                        EhCookieStore.setPreferOriginalImage(appContext, next)
                                    },
                                    showDivider = true
                                )
                                SingleRowValueItem(
                                    icon = Icons.Rounded.Language,
                                    title = stringResource(R.string.settings_eh_check_access),
                                    value = if (ehSession.hasValidExAccess) stringResource(R.string.settings_eh_access_ok) else null,
                                    onClick = {
                                        if (!ehSession.isLoggedIn) {
                                            onOpenApiKey()
                                        } else {
                                            scope.launch {
                                                val ok = EhApiClient.unlockExHentai(appContext, autoSwitchToEx = false).getOrDefault(false)
                                                snackbarHostState.showSnackbar(
                                                    resources.getString(if (ok) R.string.eh_ex_valid else R.string.eh_ex_no_access)
                                                )
                                            }
                                        }
                                    }
                                )
                                SingleRowValueItem(
                                    icon = Icons.Rounded.SignalCellularAlt,
                                    title = stringResource(R.string.settings_eh_quota),
                                    value = quotaText,
                                    onClick = {
                                        if (!ehSession.isLoggedIn) {
                                            onOpenApiKey()
                                        } else {
                                            scope.launch {
                                                val q = EhApiClient.fetchHomeQuota(appContext).getOrNull()
                                                quotaText = q?.let { "${it.currentUsed}/${it.totalLimit}" } ?: resources.getString(R.string.failed)
                                            }
                                        }
                                    },
                                    showDivider = false
                                )
                            }
                        }
                    }

                    // 站点独立设置：JMComic（阅读方向统一共用全局阅读器设置，此处仅保留 JM 站内线路配置）
                    SettingsSection.SITE_JMCOMIC -> {
                        item(key = "sec_site_jm") {
                            val apiHost by JmNetwork.activeApiHostFlow.collectAsStateWithLifecycle()
                            val probeResults by JmNetwork.lastProbeResultsFlow.collectAsStateWithLifecycle()
                            val isProbing by JmNetwork.isProbingFlow.collectAsStateWithLifecycle()
                            var imgShunt by remember(prefVersion) { mutableIntStateOf(JmNetwork.activeImgShunt) }
                            val currentLatency = remember(apiHost, probeResults) {
                                probeResults.firstOrNull { it.host.equals(apiHost, ignoreCase = true) && it.reachable }?.latencyMs
                            }
                            val jmProxySummary = (siteProxyOverrides[SourceId.JMCOMIC]
                                ?: com.trikoma.app.settings.SiteProxyOverride()).summaryText()
                            SettingsCardContainer {
                                SingleRowValueItem(
                                    icon = Icons.Rounded.Language,
                                    title = stringResource(R.string.settings_site_proxy),
                                    value = jmProxySummary,
                                    onClick = { siteProxyDialogSource = SourceId.JMCOMIC }
                                )
                                SingleRowValueItem(
                                    icon = Icons.Rounded.Wifi,
                                    title = stringResource(R.string.settings_jm_image_line),
                                    value = stringResource(R.string.settings_jm_line_format, imgShunt),
                                    onClick = { showJmShuntSheet = true }
                                )
                                SingleRowValueItem(
                                    icon = Icons.Rounded.Language,
                                    title = stringResource(R.string.settings_jm_api_server),
                                    value = if (currentLatency != null) "$apiHost (${currentLatency}ms)" else apiHost,
                                    onClick = { showJmHostSheet = true }
                                )
                                SingleRowValueItem(
                                    icon = Icons.Rounded.SignalCellularAlt,
                                    title = stringResource(R.string.settings_jm_auto_speed),
                                    value = if (isProbing) stringResource(R.string.settings_jm_testing) else null,
                                    onClick = {
                                        if (isProbing) return@SingleRowValueItem
                                        scope.launch {
                                            val best = JmNetwork.probeAndSelectFastestDomain(appContext, forceRefreshRemote = true)
                                            if (best != null) {
                                                prefVersion++
                                                snackbarHostState.showSnackbar(
                                                    resources.getString(R.string.settings_jm_switched_ms, best.host, best.latencyMs)
                                                )
                                            } else {
                                                snackbarHostState.showSnackbar(resources.getString(R.string.settings_jm_no_server))
                                            }
                                        }
                                    },
                                    showDivider = false
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isTabletDualPane) {
            val menuWidth = split?.start ?: (windowWidth * 0.38f).coerceIn(304.dp, 400.dp)
            val gap = split?.let { it.end - it.start } ?: MdSpacing.sm
            Row(
                modifier = Modifier.fillMaxSize().ambientGlassBackdropCanvas().padding(top = statusTopPad),
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                Column(Modifier.width(menuWidth).fillMaxHeight().windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Start)
                )) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (showBackButton) {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.prev))
                            }
                        }
                        Text(stringResource(R.string.settings), style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
                    }
                    renderSectionList(SettingsSection.MAIN, Modifier.fillMaxSize())
                }
                Column(Modifier.weight(1f).fillMaxHeight().windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.End)
                )) {
                    Text(topTitle, style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp))
                    AnimatedContent(
                        targetState = tabletSelectedSection,
                        transitionSpec = { fadeIn(NClientMotion.quickTween()) togetherWith fadeOut(NClientMotion.quickTween()) },
                        modifier = Modifier.fillMaxSize(),
                        label = "tabletSettingsDetail"
                    ) { detailSec ->
                        renderSectionList(detailSec, Modifier.fillMaxSize())
                    }
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
                // 单层采集至 settingsBackdrop 供顶栏液态玻璃实时折射（移除双层全屏 FBO，列表卡片轻盈 120Hz 滚动）
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .ambientGlassBackdropCanvas()
                        .layerBackdrop(settingsBackdrop),
                    contentAlignment = Alignment.TopCenter
                ) {
                    renderSectionList(
                        activeSection,
                        Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp)
                    )
                }

                // 顶层悬浮液态玻璃顶栏（玻璃返回球 + 液态玻璃标题胶囊，实时折射下方滚过的卡片）
                CompositionLocalProvider(LocalLiquidGlassBackdrop provides settingsBackdrop) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .appHeaderSurface()
                            .padding(top = statusTopPad, start = 10.dp, end = 12.dp, bottom = 2.dp)
                    ) {
                        if (activeSection != SettingsSection.MAIN || showBackButton) {
                            LiquidGlassIconButton(
                                onClick = { if (returnToMenu) selection = null else onBack() }
                            ) {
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
                                .height(42.dp)
                                .liquidGlassSurface(
                                    shape = CircleShape,
                                    blurRadius = 14.dp,
                                    lensHeight = 9.dp,
                                    lensAmount = 16.dp,
                                    highLegibility = true
                                )
                                .padding(horizontal = 18.dp)
                        ) {
                            AnimatedContent(
                                targetState = topTitle,
                                transitionSpec = { fadeIn(NClientMotion.quickTween()) togetherWith fadeOut(NClientMotion.quickTween()) },
                                label = "settingsTitleAnim"
                            ) { titleText ->
                                Text(
                                    text = titleText,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMirrorUrlDialog) {
        val currentMirror = AppUpdateManager.getMirrorUrl(appContext)
        Md3InputDialog(
            title = stringResource(R.string.settings_update_accelerate),
            initialValue = currentMirror,
            label = stringResource(R.string.settings_update_mirror_hint),
            icon = Icons.Rounded.Speed,
            onConfirm = { input ->
                AppUpdateManager.setMirrorUrl(appContext, input)
                showMirrorUrlDialog = false
                prefVersion++
            },
            onDismiss = { showMirrorUrlDialog = false }
        )
    }

    if (showJmShuntSheet) {
        Md3ChoiceBottomSheet(
            title = stringResource(R.string.settings_jm_image_line),
            headerIcon = Icons.Rounded.Wifi,
            selectedValue = JmNetwork.activeImgShunt,
            options = (1..4).map { Md3SheetChoice(it, stringResource(R.string.settings_jm_line_format, it)) },
            onSelect = { shunt ->
                JmNetwork.setImgShunt(appContext, shunt)
                prefVersion++
                showJmShuntSheet = false
            },
            onDismiss = { showJmShuntSheet = false }
        )
    }

    if (showJmHostSheet) {
        com.trikoma.app.ui.multisource.JmNodeSelectorBottomSheet(
            onDismiss = { showJmHostSheet = false },
            onPicked = { host, latencyMs ->
                prefVersion++
                scope.launch {
                    val msg = if (latencyMs != null) {
                        resources.getString(R.string.settings_jm_switched_ms, host, latencyMs)
                    } else {
                        resources.getString(R.string.settings_jm_switched, host)
                    }
                    snackbarHostState.showSnackbar(msg)
                }
            }
        )
    }

    if (showThemeSheet) {
        val themeNames = stringArrayResource(R.array.theme)
        Md3ChoiceBottomSheet(
            title = stringResource(R.string.change_theme),
            headerIcon = Icons.Rounded.DarkMode,
            selectedValue = themeMode,
            options = listOf(
                Md3SheetChoice(AppThemeMode.SYSTEM, stringResource(R.string.system_default)),
                Md3SheetChoice(AppThemeMode.LIGHT, themeNames.getOrElse(0) { "Light" }),
                Md3SheetChoice(AppThemeMode.DARK, themeNames.getOrElse(1) { "Dark" }),
                Md3SheetChoice(AppThemeMode.BLACK, stringResource(R.string.theme_black))
            ),
            onSelect = { mode ->
                themeMode = mode
                ThemeStateHolder.setThemeMode(appContext, mode)
                showThemeSheet = false
            },
            onDismiss = { showThemeSheet = false }
        )
    }

    if (showLanguageSheet) {
        val defaultTag = stringResource(R.string.key_default_value)
        val rawTag = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        val currentTag = remember(prefVersion, rawTag) {
            when {
                rawTag.isBlank() -> defaultTag
                rawTag.startsWith("zh-TW", ignoreCase = true) || rawTag.startsWith("zh-Hant", ignoreCase = true) -> "zh-TW"
                rawTag.startsWith("zh", ignoreCase = true) -> "zh-CN"
                rawTag.startsWith("en", ignoreCase = true) -> "en"
                else -> defaultTag
            }
        }
        val opts = listOf(
            Md3SheetChoice(defaultTag, stringResource(R.string.system_default)),
            Md3SheetChoice("zh-CN", stringResource(R.string.lang_zh_cn)),
            Md3SheetChoice("zh-TW", stringResource(R.string.lang_zh_tw)),
            Md3SheetChoice("en", stringResource(R.string.lang_en))
        )
        Md3ChoiceBottomSheet(
            title = stringResource(R.string.change_language),
            headerIcon = Icons.Rounded.Language,
            selectedValue = currentTag,
            options = opts,
            onSelect = { tag ->
                prefs.edit().putString(resources.getString(R.string.preference_key_language), tag).apply()
                if (tag == defaultTag) {
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
                } else {
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
                }
                showLanguageSheet = false
                prefVersion++
            },
            onDismiss = { showLanguageSheet = false }
        )
    }

    if (showTitleTypeSheet) {
        val titles = stringArrayResource(R.array.title_type_array)
        val values = stringArrayResource(R.array.title_type_array_data)
        val currentVal = values.getOrElse(Global.getTitleType().ordinal) { "" }
        Md3ChoiceBottomSheet(
            title = stringResource(R.string.change_title_type),
            headerIcon = Icons.Rounded.Title,
            selectedValue = currentVal,
            options = titles.mapIndexed { idx, label ->
                Md3SheetChoice(values.getOrElse(idx) { idx.toString() }, label)
            },
            onSelect = { dataVal ->
                prefs.edit().putString(resources.getString(R.string.preference_key_title_type), dataVal).apply()
                Global.reloadPreferencesOnly(appContext)
                showTitleTypeSheet = false
                prefVersion++
            },
            onDismiss = { showTitleTypeSheet = false }
        )
    }

    if (showCacheLimitSheet) {
        val currentLimit = CacheLimitManager.getCacheLimitMb(appContext)
        val unlimitedText = stringResource(R.string.settings_cache_limit_unlimited)
        val options = remember(unlimitedText) {
            CacheLimitManager.PRESET_LIMITS_MB.map { mb ->
                val label = when {
                    mb <= 0 -> unlimitedText
                    mb >= 1024 -> "${mb / 1024} GB"
                    else -> "$mb MB"
                }
                Md3SheetChoice(mb, label)
            }
        }
        Md3ChoiceBottomSheet(
            title = stringResource(R.string.settings_cache_limit),
            headerIcon = Icons.Rounded.Storage,
            selectedValue = currentLimit,
            options = options,
            onSelect = { chosen ->
                showCacheLimitSheet = false
                CacheLimitManager.setCacheLimitMb(appContext, chosen)
                prefVersion++
                scope.launch {
                    val freed = withContext(Dispatchers.IO) {
                        CacheLimitManager.enforceCacheLimit(appContext)
                    }
                    cacheVersion++
                    if (freed > 0L) {
                        snackbarHostState.showSnackbar(resources.getString(R.string.cache_cleared))
                    }
                }
            },
            onDismiss = { showCacheLimitSheet = false }
        )
    }

    if (showMobileUsageSheet || showWifiUsageSheet) {
        val isMobile = showMobileUsageSheet
        val key = stringResource(if (isMobile) R.string.key_mobile_usage else R.string.key_wifi_usage)
        val current = prefs.getInt(key, 2).coerceIn(0, 2)
        val usageChoices = listOf(
            Md3SheetChoice(0, stringResource(R.string.data_usage_no)),
            Md3SheetChoice(1, stringResource(R.string.data_usage_thumb)),
            Md3SheetChoice(2, stringResource(R.string.data_usage_full))
        )
        Md3ChoiceBottomSheet(
            title = stringResource(if (isMobile) R.string.mobile_data_usage_setting else R.string.wifi_data_usage_setting),
            selectedValue = current,
            options = usageChoices,
            onSelect = { chosen ->
                prefs.edit().putInt(key, chosen).apply()
                Global.reloadPreferencesOnly(appContext)
                showMobileUsageSheet = false
                showWifiUsageSheet = false
                prefVersion++
            },
            onDismiss = {
                showMobileUsageSheet = false
                showWifiUsageSheet = false
            }
        )
    }

    if (showProxyDialog) {
        com.trikoma.app.ui.multisource.AppProxyConfigDialog(
            onDismiss = { showProxyDialog = false },
            onSaved = {
                scope.launch { snackbarHostState.showSnackbar(resources.getString(R.string.settings_proxy_saved)) }
            }
        )
    }

    if (showDiagnosticsSheet) {
        com.trikoma.app.ui.multisource.SiteDiagnosticsBottomSheet(
            onDismiss = { showDiagnosticsSheet = false }
        )
    }

    if (showDownloadPathSheet) {
        Md3ChoiceBottomSheet(
            title = stringResource(R.string.custom_download_location),
            headerIcon = Icons.Rounded.Folder,
            selectedValue = "",
            options = listOf(
                Md3SheetChoice("pick", stringResource(R.string.download_mirror_select)),
                Md3SheetChoice("manual", stringResource(R.string.insert_path)),
                Md3SheetChoice("reset", stringResource(R.string.default_location))
            ),
            onSelect = { action ->
                showDownloadPathSheet = false
                when (action) {
                    "pick" -> downloadDirLauncher.launch(null)
                    "manual" -> showDownloadManualPathDialog = true
                    "reset" -> scope.launch {
                        withContext(Dispatchers.IO) { Global.setCustomDownloadPath(appContext, "") }
                        prefVersion++
                    }
                }
            },
            onDismiss = { showDownloadPathSheet = false }
        )
    }

    if (showDownloadManualPathDialog) {
        val current = Global.getCustomDownloadPath(appContext)
        Md3InputDialog(
            title = stringResource(R.string.custom_download_location),
            initialValue = current,
            label = stringResource(R.string.insert_path),
            icon = Icons.Rounded.Folder,
            onConfirm = { input ->
                val trimmed = input.trim()
                showDownloadManualPathDialog = false
                scope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        if (trimmed.isEmpty()) {
                            Global.setCustomDownloadPath(appContext, "")
                            true
                        } else {
                            val dir = File(trimmed)
                            if (dir.isAbsolute && (dir.isDirectory || dir.mkdirs()) && dir.isDirectory &&
                                runCatching {
                                    val probe = File.createTempFile("TriKoma-", ".tmp", dir)
                                    try { probe.writeBytes(byteArrayOf(1)); probe.readBytes().contentEquals(byteArrayOf(1)) }
                                    finally { probe.delete() }
                                }.getOrDefault(false)
                            ) {
                                Global.setCustomDownloadPath(appContext, trimmed)
                                true
                            } else false
                        }
                    }
                    if (ok) {
                        prefVersion++
                    } else {
                        snackbarHostState.showSnackbar(resources.getString(R.string.failed))
                    }
                }
            },
            onDismiss = { showDownloadManualPathDialog = false }
        )
    }

    siteProxyDialogSource?.let { targetSource ->
        com.trikoma.app.ui.multisource.SiteProxyOverrideDialog(
            sourceId = targetSource,
            onDismiss = { siteProxyDialogSource = null },
            onSaved = {
                scope.launch { snackbarHostState.showSnackbar(resources.getString(R.string.settings_proxy_saved)) }
            }
        )
    }
}

private fun formatAppLanguageLabel(resources: android.content.res.Resources, tags: String): String {
    return when {
        tags.isBlank() -> resources.getString(R.string.system_default)
        tags.startsWith("zh-TW", ignoreCase = true) || tags.startsWith("zh-Hant", ignoreCase = true) -> resources.getString(R.string.lang_zh_tw)
        tags.startsWith("zh", ignoreCase = true) -> resources.getString(R.string.lang_zh_cn)
        tags.startsWith("en", ignoreCase = true) -> resources.getString(R.string.lang_en)
        else -> resources.getString(R.string.system_default)
    }
}
