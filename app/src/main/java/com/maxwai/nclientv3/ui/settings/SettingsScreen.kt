package com.maxwai.nclientv3.ui.settings

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.text.format.Formatter
import android.webkit.CookieManager
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.maxwai.nclientv3.R
import com.maxwai.nclientv3.async.ScrapeTags
import com.maxwai.nclientv3.async.database.export.Exporter
import com.maxwai.nclientv3.async.database.export.Manager
import com.maxwai.nclientv3.components.launcher.LauncherCalculator
import com.maxwai.nclientv3.components.launcher.LauncherReal
import com.maxwai.nclientv3.settings.AuthStateStore
import com.maxwai.nclientv3.settings.AuthStore
import com.maxwai.nclientv3.settings.Global
import com.maxwai.nclientv3.settings.Login
import com.maxwai.nclientv3.ui.components.AppUpdateDialogHost
import com.maxwai.nclientv3.ui.components.AppUpdateManager
import com.maxwai.nclientv3.ui.components.Md3ChoiceBottomSheet
import com.maxwai.nclientv3.ui.components.Md3InputDialog
import com.maxwai.nclientv3.ui.components.Md3SheetChoice
import com.maxwai.nclientv3.ui.theme.AppThemeMode
import com.maxwai.nclientv3.ui.theme.MdSpacing
import com.maxwai.nclientv3.ui.theme.NClientMotion
import com.maxwai.nclientv3.ui.theme.ThemeStateHolder
import com.maxwai.nclientv3.utility.LogUtility
import com.maxwai.nclientv3.utility.Utility
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt

enum class SettingsSection {
    MAIN, APPEARANCE, READER, STORAGE, PRIVACY
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    section: SettingsSection = SettingsSection.MAIN,
    showBackButton: Boolean = false,
    onBack: () -> Unit = {},
    onOpenSubSection: (SettingsSection) -> Unit = {},
    onOpenApiKey: () -> Unit = {},
    onOpenStatuses: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isTabletDualPane = configuration.screenWidthDp >= 720
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val prefs = remember { context.getSharedPreferences("Settings", Context.MODE_PRIVATE) }

    var activeSection by rememberSaveable(section) { mutableStateOf(section) }
    var tabletSelectedSection by rememberSaveable {
        mutableStateOf(if (section == SettingsSection.MAIN) SettingsSection.APPEARANCE else section)
    }
    var predictiveProgress by remember { mutableFloatStateOf(0f) }

    PredictiveBackHandler(enabled = !isTabletDualPane && activeSection != SettingsSection.MAIN) { flow ->
        try {
            flow.collect { event ->
                predictiveProgress = event.progress
            }
            predictiveProgress = 0f
            activeSection = SettingsSection.MAIN
        } catch (_: CancellationException) {
            predictiveProgress = 0f
        }
    }

    val themeConfig by ThemeStateHolder.config.collectAsState()
    var themeMode by remember(themeConfig.mode) { mutableStateOf(themeConfig.mode) }
    var dynamicColor by remember(themeConfig.dynamicColor) { mutableStateOf(themeConfig.dynamicColor) }

    var showThemeSheet by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showMirrorSheet by remember { mutableStateOf(false) }
    var showTitleTypeSheet by remember { mutableStateOf(false) }
    var showMobileUsageSheet by remember { mutableStateOf(false) }
    var showWifiUsageSheet by remember { mutableStateOf(false) }
    var customPathMode by remember { mutableStateOf<String?>(null) } // "download" | "export"
    var cacheSizeText by remember { mutableStateOf("…") }
    var prefVersion by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit, prefVersion) {
        val bytes = withContext(Dispatchers.IO) { Global.recursiveSize(context.cacheDir) }
        cacheSizeText = Formatter.formatFileSize(context, bytes)
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            Manager(uri, context, true) {
                scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.export_finished)) }
            }.start()
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            Manager(uri, context, false) {
                Global.initFromShared(context)
                com.maxwai.nclientv3.settings.PrivacyLockManager.refreshFromPrefs(context)
                prefVersion++
                scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.import_finished)) }
            }.start()
        }
    }

    val downloadDirLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            val resolved = resolveTreePathOrFallback(uri)
            if (resolved != null) {
                Global.setCustomDownloadPath(context, resolved)
            }
            prefVersion++
        }
    }

    val exportDirLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            Global.setCustomExportTreeUri(context, uri)
            val resolved = resolveTreePathOrFallback(uri)
            if (resolved != null) {
                Global.setCustomExportPath(context, resolved)
            }
            prefVersion++
        }
    }

    val topTitle = when (if (isTabletDualPane) SettingsSection.MAIN else activeSection) {
        SettingsSection.MAIN -> stringResource(R.string.settings)
        SettingsSection.APPEARANCE -> stringResource(R.string.settings_cat_appearance)
        SettingsSection.READER -> stringResource(R.string.settings_cat_reader)
        SettingsSection.STORAGE -> stringResource(R.string.settings_cat_storage)
        SettingsSection.PRIVACY -> stringResource(R.string.settings_cat_privacy)
    }

    Scaffold(
        modifier = modifier.graphicsLayer {
            val scale = 1f - predictiveProgress * 0.06f
            scaleX = scale
            scaleY = scale
            translationX = predictiveProgress * 42f
        },
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(topTitle) },
                navigationIcon = {
                    if ((!isTabletDualPane && activeSection != SettingsSection.MAIN) || showBackButton) {
                        IconButton(onClick = {
                            if (!isTabletDualPane && activeSection != SettingsSection.MAIN) {
                                activeSection = SettingsSection.MAIN
                            } else {
                                onBack()
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        val renderSectionList: @Composable (SettingsSection, Modifier) -> Unit = { currentSection, listMod ->
            LazyColumn(
                modifier = listMod,
                contentPadding = PaddingValues(
                    start = MdSpacing.md,
                    end = MdSpacing.md,
                    top = MdSpacing.sm,
                    bottom = MdSpacing.xl * 2
                ),
                verticalArrangement = Arrangement.spacedBy(MdSpacing.md)
            ) {
                when (currentSection) {
                    SettingsSection.MAIN -> {
                        // 1. Account & Login
                        item {
                            val authVersion by AuthStateStore.authVersion.collectAsState()
                            val hasValidKey = remember(prefVersion, authVersion) { AuthStore.hasValidApiKey(context) }
                            val userName = remember(prefVersion, authVersion) {
                                if (Login.isLogged(context) && Login.getUser() != null) Login.getUser().username else null
                            }
                            SettingsCardContainer {
                                SingleRowNavigationItem(
                                    icon = Icons.Rounded.Key,
                                    title = stringResource(R.string.setting_api_key_title),
                                    trailingValue = userName ?: stringResource(
                                        if (hasValidKey) R.string.signed_in_status else R.string.not_logged_in
                                    ),
                                    onClick = onOpenApiKey,
                                    showDivider = false
                                )
                            }
                        }

                        // 2. Level-1 Categories
                        item {
                            val onPickCat: (SettingsSection) -> Unit = { sec ->
                                if (isTabletDualPane) tabletSelectedSection = sec else activeSection = sec
                            }
                            SettingsCardContainer {
                                SingleRowNavigationItem(
                                    icon = Icons.Rounded.Palette,
                                    title = stringResource(R.string.settings_cat_appearance),
                                    selected = isTabletDualPane && tabletSelectedSection == SettingsSection.APPEARANCE,
                                    onClick = { onPickCat(SettingsSection.APPEARANCE) }
                                )
                                SingleRowNavigationItem(
                                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                                    title = stringResource(R.string.settings_cat_reader),
                                    selected = isTabletDualPane && tabletSelectedSection == SettingsSection.READER,
                                    onClick = { onPickCat(SettingsSection.READER) }
                                )
                                SingleRowNavigationItem(
                                    icon = Icons.Rounded.Folder,
                                    title = stringResource(R.string.settings_cat_storage),
                                    selected = isTabletDualPane && tabletSelectedSection == SettingsSection.STORAGE,
                                    onClick = { onPickCat(SettingsSection.STORAGE) }
                                )
                                SingleRowNavigationItem(
                                    icon = Icons.Rounded.Security,
                                    title = stringResource(R.string.settings_cat_privacy),
                                    selected = isTabletDualPane && tabletSelectedSection == SettingsSection.PRIVACY,
                                    onClick = { onPickCat(SettingsSection.PRIVACY) },
                                    showDivider = false
                                )
                            }
                        }

            // 3. Data & About (few concise items directly in main level)
                            item {
                                val versionStr = remember {
                                    try {
                                        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
                                    } catch (_: Exception) {
                                        ""
                                    }
                                }
                                val mirrorVal = prefs.getString(stringResource(R.string.preference_key_site_mirror), Utility.ORIGINAL_URL)
                                    ?: Utility.ORIGINAL_URL

                                SettingsCardContainer {
                                    SingleRowValueItem(
                                        icon = Icons.Rounded.Language,
                                        title = stringResource(R.string.title_site_mirror),
                                        value = mirrorVal,
                                        onClick = { showMirrorSheet = true }
                                    )
                                    SingleRowValueItem(
                                        icon = Icons.Rounded.Upload,
                                        title = stringResource(R.string.export_data),
                                        value = null,
                                        onClick = { exportLauncher.launch(Exporter.defaultExportName(context)) }
                                    )
                                    SingleRowValueItem(
                                        icon = Icons.Rounded.Download,
                                        title = stringResource(R.string.import_data),
                                        value = null,
                                        onClick = { importLauncher.launch(arrayOf("application/zip", "*/*")) }
                                    )
                                    SingleRowValueItem(
                                        icon = Icons.Rounded.CleaningServices,
                                        title = stringResource(R.string.clear_cache),
                                        value = cacheSizeText,
                                        onClick = {
                                            scope.launch {
                                                runCatching { com.bumptech.glide.Glide.get(context).clearMemory() }
                                                withContext(Dispatchers.IO) {
                                                    runCatching { com.bumptech.glide.Glide.get(context).clearDiskCache() }
                                                    Global.recursiveDelete(context.cacheDir)
                                                }
                                                prefVersion++
                                                snackbarHostState.showSnackbar(context.getString(R.string.cache_cleared))
                                            }
                                        }
                                    )
                                    SingleRowValueItem(
                                        icon = Icons.Rounded.Cookie,
                                        title = stringResource(R.string.clear_cookies),
                                        value = null,
                                        onClick = {
                                            scope.launch {
                                                CookieManager.getInstance().removeAllCookies(null)
                                                withContext(Dispatchers.IO) {
                                                    Global.clearCookies(context)
                                                }
                                                snackbarHostState.showSnackbar(context.getString(R.string.clear_cookies))
                                            }
                                        }
                                    )
                                    SingleRowValueItem(
                                        icon = Icons.Rounded.SystemUpdate,
                                        title = stringResource(R.string.check_for_updates),
                                        value = stringResource(R.string.app_version_format, versionStr),
                                        onClick = {
                                            scope.launch {
                                                snackbarHostState.currentSnackbarData?.dismiss()
                                                snackbarHostState.showSnackbar(context.getString(R.string.update_checking))
                                            }
                                            AppUpdateManager.checkForUpdates(context, silent = false) { msg ->
                                                scope.launch {
                                                    snackbarHostState.currentSnackbarData?.dismiss()
                                                    snackbarHostState.showSnackbar(msg)
                                                }
                                            }
                                        }
                                    )
                                    SingleRowValueItem(
                                        icon = Icons.Rounded.BugReport,
                                        title = stringResource(R.string.send_bug_on_github),
                                        value = null,
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/lllll081926i/NClientV4/issues/new"))
                                                )
                                            }
                                        },
                                        showDivider = false
                                    )
                                }
                            }
                        }

                        // Level-2: Appearance & Theme (clean single-line rows!)
                        SettingsSection.APPEARANCE -> {
                            item {
                                val themeLabel = when (themeMode) {
                                    AppThemeMode.SYSTEM -> stringResource(R.string.system_default)
                                    AppThemeMode.LIGHT -> context.resources.getStringArray(R.array.theme).getOrElse(1) { "Light" }
                                    AppThemeMode.DARK -> context.resources.getStringArray(R.array.theme).getOrElse(2) { "Dark" }
                                    AppThemeMode.BLACK -> stringResource(R.string.theme_black)
                                }
                                val currentLocaleTag = remember(prefVersion) {
                                    AppCompatDelegate.getApplicationLocales().toLanguageTags().ifBlank {
                                        context.getString(R.string.system_default)
                                    }
                                }

                                SettingsCardContainer {
                                    SingleRowValueItem(
                                        icon = Icons.Rounded.DarkMode,
                                        title = stringResource(R.string.change_theme),
                                        value = themeLabel,
                                        onClick = { showThemeSheet = true }
                                    )
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        ListItem(
                                            leadingContent = { Icon(Icons.Rounded.ColorLens, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                            headlineContent = { Text(stringResource(R.string.dynamic_color), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            trailingContent = {
                                                Switch(
                                                    checked = dynamicColor,
                                                    onCheckedChange = {
                                                        dynamicColor = it
                                                        ThemeStateHolder.setDynamicColor(context, it)
                                                    }
                                                )
                                            },
                                            modifier = Modifier.clickable {
                                                val next = !dynamicColor
                                                dynamicColor = next
                                                ThemeStateHolder.setDynamicColor(context, next)
                                            }
                                        )
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                                    }
                                    SingleRowValueItem(
                                        icon = Icons.Rounded.Language,
                                        title = stringResource(R.string.change_language),
                                        value = currentLocaleTag,
                                        onClick = { showLanguageSheet = true }
                                    )
                                    SingleRowValueItem(
                                        icon = Icons.Rounded.Palette,
                                        title = stringResource(R.string.change_title_type),
                                        value = context.resources.getStringArray(R.array.title_type_array)
                                            .getOrElse(Global.getTitleType().ordinal) { "" },
                                        onClick = { showTitleTypeSheet = true }
                                    )
                                    SingleRowValueItem(
                                        icon = Icons.Rounded.Palette,
                                        title = stringResource(R.string.manage_statuses),
                                        value = null,
                                        onClick = onOpenStatuses
                                    )
                                    PrefSwitchRow(
                                        title = stringResource(R.string.show_gallery_titles),
                                        key = stringResource(R.string.preference_key_show_titles),
                                        defaultVal = true,
                                        refreshVersion = prefVersion,
                                        onChanged = { Global.reloadPreferencesOnly(context); prefVersion++ }
                                    )
                                    PrefSwitchRow(
                                        title = stringResource(R.string.remove_ignored_galleries),
                                        key = stringResource(R.string.preference_key_remove_ignored),
                                        defaultVal = true,
                                        refreshVersion = prefVersion,
                                        onChanged = { Global.reloadPreferencesOnly(context); prefVersion++ },
                                        showDivider = false
                                    )
                                }
                            }
                        }

                        // Level-2: Reader & Browsing
                        SettingsSection.READER -> {
                            item {
                                SettingsCardContainer {
                                    PrefSwitchRow(
                                        title = stringResource(R.string.enable_right_to_left),
                                        key = stringResource(R.string.preference_key_use_rtl),
                                        defaultVal = false,
                                        refreshVersion = prefVersion,
                                        onChanged = { Global.reloadPreferencesOnly(context); prefVersion++ }
                                    )
                                    PrefSwitchRow(
                                        title = stringResource(R.string.volume_change_setting),
                                        key = stringResource(R.string.preference_key_override_volume),
                                        defaultVal = true,
                                        refreshVersion = prefVersion,
                                        onChanged = { Global.reloadPreferencesOnly(context); prefVersion++ }
                                    )
                                    PrefSwitchRow(
                                        title = stringResource(R.string.disable_lock_title),
                                        key = stringResource(R.string.preference_key_disable_lock),
                                        defaultVal = false,
                                        refreshVersion = prefVersion,
                                        onChanged = { Global.reloadPreferencesOnly(context); prefVersion++ }
                                    )
                                    PrefSwitchRow(
                                        title = stringResource(R.string.title_change_page_buttons),
                                        key = stringResource(R.string.preference_key_change_page_buttons),
                                        defaultVal = true,
                                        refreshVersion = prefVersion,
                                        onChanged = { Global.reloadPreferencesOnly(context); prefVersion++ }
                                    )
                                    PrefSwitchRow(
                                        title = stringResource(R.string.exact_title_match_title),
                                        key = stringResource(R.string.preference_key_exact_title_match),
                                        defaultVal = false,
                                        refreshVersion = prefVersion,
                                        onChanged = { Global.reloadPreferencesOnly(context); prefVersion++ }
                                    )
                                    PrefSwitchRow(
                                        title = stringResource(R.string.keep_history),
                                        key = stringResource(R.string.preference_key_keep_history),
                                        defaultVal = true,
                                        refreshVersion = prefVersion,
                                        onChanged = { Global.reloadPreferencesOnly(context); prefVersion++ }
                                    )
                                    PrefSliderRow(
                                        title = stringResource(R.string.history_size),
                                        key = stringResource(R.string.preference_key_max_history_size),
                                        defaultVal = 25,
                                        range = 5f..100f,
                                        steps = 18,
                                        refreshVersion = prefVersion,
                                        onChanged = { Global.reloadPreferencesOnly(context); prefVersion++ }
                                    )
                                    PrefSwitchRow(
                                        title = stringResource(R.string.use_account_tag),
                                        key = stringResource(R.string.preference_key_use_account_tag),
                                        defaultVal = false,
                                        refreshVersion = prefVersion,
                                        onChanged = { Global.reloadPreferencesOnly(context); prefVersion++ }
                                    )
                                    PrefSliderRow(
                                        title = stringResource(R.string.default_zoom),
                                        key = stringResource(R.string.preference_key_default_zoom),
                                        defaultVal = 100,
                                        range = 100f..300f,
                                        steps = 19,
                                        formatValue = { "$it%" },
                                        refreshVersion = prefVersion,
                                        onChanged = { Global.reloadPreferencesOnly(context); prefVersion++ }
                                    )
                                    PrefSliderRow(
                                        title = stringResource(R.string.title_offscreen_limit),
                                        key = stringResource(R.string.preference_key_offscreen_limit),
                                        defaultVal = 5,
                                        range = 1f..8f,
                                        refreshVersion = prefVersion,
                                        onChanged = { Global.reloadPreferencesOnly(context); prefVersion++ },
                                        showDivider = false
                                    )
                                }
                            }
                        }

                        // Level-2: Downloads, Custom Paths & Data Usage
                        SettingsSection.STORAGE -> {
                            item {
                                val usageChoices = listOf(
                                    stringResource(R.string.data_usage_no),
                                    stringResource(R.string.data_usage_thumb),
                                    stringResource(R.string.data_usage_full)
                                )
                                val dlPathVal = remember(prefVersion) {
                                    Global.getCustomDownloadPath(context).ifBlank {
                                        context.getString(R.string.default_location)
                                    }
                                }
                                val exportPathVal = remember(prefVersion) {
                                    Global.getCustomExportPath(context).ifBlank {
                                        Global.getCustomExportTreeUri(context)?.lastPathSegment
                                            ?: context.getString(R.string.default_location)
                                    }
                                }
                                val mobileVal = prefs.getInt(stringResource(R.string.key_mobile_usage), 2).coerceIn(0, 2)
                                val wifiVal = prefs.getInt(stringResource(R.string.key_wifi_usage), 2).coerceIn(0, 2)

                                SettingsCardContainer {
                                    SingleRowValueItem(
                                        icon = Icons.Rounded.Download,
                                        title = stringResource(R.string.custom_download_location),
                                        value = dlPathVal,
                                        onClick = { downloadDirLauncher.launch(null) }
                                    )
                                    SingleRowValueItem(
                                        icon = Icons.Rounded.Folder,
                                        title = stringResource(R.string.custom_download_manual_path),
                                        value = null,
                                        onClick = { customPathMode = "download" }
                                    )
                                    SingleRowValueItem(
                                        icon = Icons.Rounded.Upload,
                                        title = stringResource(R.string.custom_export_location),
                                        value = exportPathVal,
                                        onClick = { exportDirLauncher.launch(null) }
                                    )
                                    SingleRowValueItem(
                                        icon = Icons.Rounded.Folder,
                                        title = stringResource(R.string.custom_export_manual_path),
                                        value = null,
                                        onClick = { customPathMode = "export" }
                                    )
                                    SingleRowValueItem(
                                        icon = Icons.Rounded.Language,
                                        title = stringResource(R.string.mobile_data_usage_setting),
                                        value = usageChoices[mobileVal],
                                        onClick = { showMobileUsageSheet = true }
                                    )
                                    SingleRowValueItem(
                                        icon = Icons.Rounded.Language,
                                        title = stringResource(R.string.wifi_data_usage_setting),
                                        value = usageChoices[wifiVal],
                                        onClick = { showWifiUsageSheet = true },
                                        showDivider = false
                                    )
                                }
                            }
                        }

                        // Level-2: Privacy & Security
                        SettingsSection.PRIVACY -> {
                            item {
                                val canAuth = remember {
                                    BiometricManager.from(context).canAuthenticate(BIOMETRIC_WEAK or DEVICE_CREDENTIAL)
                                }
                                val credKey = stringResource(R.string.preference_key_has_credentials)
                                var hasCred by remember(prefVersion) { mutableStateOf(prefs.getBoolean(credKey, false)) }

                                SettingsCardContainer {
                                    ListItem(
                                        leadingContent = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                        headlineContent = { Text(stringResource(R.string.use_device_credentials), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        trailingContent = {
                                            Switch(
                                                enabled = canAuth == BiometricManager.BIOMETRIC_SUCCESS,
                                                checked = hasCred,
                                                onCheckedChange = { next ->
                                                    hasCred = next
                                                    prefs.edit().putBoolean(credKey, next).apply()
                                                    prefVersion++
                                                }
                                            )
                                        }
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                                    PrefSwitchRow(
                                        title = stringResource(R.string.title_hide_multitasking),
                                        key = stringResource(R.string.preference_key_hide_multitasking),
                                        defaultVal = true,
                                        refreshVersion = prefVersion,
                                        onChanged = { enabled ->
                                            Global.reloadPreferencesOnly(context)
                                            com.maxwai.nclientv3.settings.PrivacyLockManager.setHideMultitask(enabled)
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
                                            prefVersion++
                                        }
                                    )
                                    PrefSwitchRow(
                                        title = stringResource(R.string.disguise_app_in_drawer),
                                        key = stringResource(R.string.preference_key_fake_icon),
                                        defaultVal = false,
                                        refreshVersion = prefVersion,
                                        onChanged = { enabled ->
                                            val pm = context.packageManager
                                            val real = ComponentName(context, LauncherReal::class.java)
                                            val calc = ComponentName(context, LauncherCalculator::class.java)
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
                                            com.maxwai.nclientv3.settings.PrivacyLockManager.setDisguisedAsCalculator(enabled)
                                            prefVersion++
                                        }
                                    )
                                    PrefSwitchRow(
                                        title = stringResource(R.string.title_fetch_metadata),
                                        key = stringResource(R.string.preference_key_fetch_metadata),
                                        defaultVal = true,
                                        refreshVersion = prefVersion,
                                        onChanged = { on ->
                                            if (on) ScrapeTags.startWork(context)
                                            Global.reloadPreferencesOnly(context)
                                            prefVersion++
                                        }
                                    )
                                    PrefSwitchRow(
                                        title = stringResource(R.string.check_for_update_on_startup),
                                        key = stringResource(R.string.preference_key_check_update),
                                        defaultVal = true,
                                        refreshVersion = prefVersion,
                                        onChanged = { prefVersion++ }
                                    )
                                    PrefSwitchRow(
                                        title = stringResource(R.string.check_beta_releases),
                                        key = stringResource(R.string.preference_key_enable_beta),
                                        defaultVal = true,
                                        refreshVersion = prefVersion,
                                        onChanged = { on -> Global.setEnableBeta(on); prefVersion++ },
                                        showDivider = false
                                    )
                                }
                            }
                        }
                    }
                }
        }

        if (isTabletDualPane) {
            // 平板横/竖大屏双栏设置：左侧主导航与数据操作，右侧即时切换对应子分类详情
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = MdSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm)
            ) {
                renderSectionList(
                    SettingsSection.MAIN,
                    Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                )
                AnimatedContent(
                    targetState = tabletSelectedSection,
                    transitionSpec = {
                        (fadeIn(NClientMotion.enterTween()) +
                            slideInHorizontally(NClientMotion.snappySpring()) { it / 12 }) togetherWith
                            fadeOut(NClientMotion.exitTween())
                    },
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight(),
                    label = "tabletSettingsDetail"
                ) { detailSec ->
                    renderSectionList(detailSec, Modifier.fillMaxSize())
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                AnimatedContent(
                    targetState = activeSection,
                    transitionSpec = {
                        if (targetState != SettingsSection.MAIN) {
                            (slideInHorizontally(NClientMotion.snappySpring()) { it / 6 } + fadeIn()) togetherWith
                                fadeOut(NClientMotion.exitTween())
                        } else {
                            (fadeIn(NClientMotion.enterTween()) + scaleIn(initialScale = 0.96f)) togetherWith
                                (slideOutHorizontally(NClientMotion.snappySpring()) { it / 6 } + fadeOut())
                        }
                    },
                    label = "settingsLevelTransition"
                ) { currentSection ->
                    renderSectionList(
                        currentSection,
                        Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp)
                    )
                }
            }
        }
    }

    if (showThemeSheet) {
        Md3ChoiceBottomSheet(
            title = stringResource(R.string.change_theme),
            headerIcon = Icons.Rounded.DarkMode,
            selectedValue = themeMode,
            options = listOf(
                Md3SheetChoice(AppThemeMode.SYSTEM, stringResource(R.string.system_default)),
                Md3SheetChoice(AppThemeMode.LIGHT, context.resources.getStringArray(R.array.theme).getOrElse(1) { "Light" }),
                Md3SheetChoice(AppThemeMode.DARK, context.resources.getStringArray(R.array.theme).getOrElse(2) { "Dark" }),
                Md3SheetChoice(AppThemeMode.BLACK, stringResource(R.string.theme_black))
            ),
            onSelect = { mode ->
                themeMode = mode
                ThemeStateHolder.setThemeMode(context, mode)
                showThemeSheet = false
            },
            onDismiss = { showThemeSheet = false }
        )
    }

    if (showLanguageSheet) {
        val locales = remember { loadAvailableLocaleTags(context) }
        val defaultTag = stringResource(R.string.key_default_value)
        val currentTag = remember(prefVersion) {
            AppCompatDelegate.getApplicationLocales().toLanguageTags().ifBlank { defaultTag }
        }
        val opts = buildList {
            add(Md3SheetChoice(defaultTag, stringResource(R.string.system_default)))
            locales.forEach { tag ->
                val locale = Locale.forLanguageTag(tag)
                add(Md3SheetChoice(tag, locale.getDisplayName(locale).replaceFirstChar { it.uppercase() }, subtitle = tag))
            }
        }
        Md3ChoiceBottomSheet(
            title = stringResource(R.string.change_language),
            headerIcon = Icons.Rounded.Language,
            selectedValue = currentTag,
            options = opts,
            onSelect = { tag ->
                prefs.edit().putString(context.getString(R.string.preference_key_language), tag).apply()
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

    if (showMirrorSheet) {
        val mirrors = stringArrayResource(R.array.site_mirrors)
        val current = prefs.getString(stringResource(R.string.preference_key_site_mirror), Utility.ORIGINAL_URL) ?: Utility.ORIGINAL_URL
        Md3ChoiceBottomSheet(
            title = stringResource(R.string.title_site_mirror),
            headerIcon = Icons.Rounded.Language,
            selectedValue = current,
            options = mirrors.map { Md3SheetChoice(it, it) },
            onSelect = { url ->
                prefs.edit().putString(context.getString(R.string.preference_key_site_mirror), url).apply()
                Global.initFromShared(context)
                showMirrorSheet = false
                prefVersion++
            },
            onDismiss = { showMirrorSheet = false }
        )
    }

    if (showTitleTypeSheet) {
        val titles = stringArrayResource(R.array.title_type_array)
        val values = stringArrayResource(R.array.title_type_array_data)
        val currentVal = values.getOrElse(Global.getTitleType().ordinal) { "" }
        Md3ChoiceBottomSheet(
            title = stringResource(R.string.change_title_type),
            headerIcon = Icons.Rounded.Palette,
            selectedValue = currentVal,
            options = titles.mapIndexed { idx, label ->
                Md3SheetChoice(values.getOrElse(idx) { idx.toString() }, label)
            },
            onSelect = { dataVal ->
                prefs.edit().putString(context.getString(R.string.preference_key_title_type), dataVal).apply()
                Global.initFromShared(context)
                showTitleTypeSheet = false
                prefVersion++
            },
            onDismiss = { showTitleTypeSheet = false }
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
                Global.initFromShared(context)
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

    customPathMode?.let { mode ->
        val isDl = mode == "download"
        val current = if (isDl) Global.getCustomDownloadPath(context) else Global.getCustomExportPath(context)
        Md3InputDialog(
            title = stringResource(if (isDl) R.string.custom_download_location else R.string.custom_export_location),
            initialValue = current,
            label = stringResource(R.string.insert_path),
            icon = Icons.Rounded.Folder,
            onConfirm = { input ->
                val trimmed = input.trim()
                if (trimmed.isEmpty()) {
                    if (isDl) Global.setCustomDownloadPath(context, "")
                    else {
                        Global.setCustomExportPath(context, "")
                        Global.setCustomExportTreeUri(context, null)
                    }
                    prefVersion++
                } else {
                    val dir = File(trimmed)
                    if (dir.exists() || dir.mkdirs()) {
                        if (isDl) Global.setCustomDownloadPath(context, trimmed)
                        else Global.setCustomExportPath(context, trimmed)
                        prefVersion++
                    } else {
                        scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.failed)) }
                    }
                }
                customPathMode = null
            },
            onDismiss = { customPathMode = null }
        )
    }
}

@Composable
private fun SettingsCardContainer(content: @Composable () -> Unit) {
    ElevatedCard(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun SingleRowNavigationItem(
    icon: ImageVector,
    title: String,
    trailingValue: String? = null,
    selected: Boolean = false,
    onClick: () -> Unit,
    showDivider: Boolean = true
) {
    ListItem(
        colors = androidx.compose.material3.ListItemDefaults.colors(
            containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
            else androidx.compose.ui.graphics.Color.Transparent
        ),
        leadingContent = {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.primary
            )
        },
        headlineContent = {
            Text(
                title,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        trailingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (!trailingValue.isNullOrBlank()) {
                    Text(
                        text = trailingValue,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        modifier = Modifier.clickable(onClick = onClick)
    )
    if (showDivider) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
    }
}

@Composable
private fun SingleRowValueItem(
    icon: ImageVector,
    title: String,
    value: String?,
    onClick: () -> Unit,
    showDivider: Boolean = true
) {
    ListItem(
        leadingContent = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        headlineContent = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        trailingContent = if (!value.isNullOrBlank()) ({
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 140.dp)
            )
        }) else null,
        modifier = Modifier.clickable(onClick = onClick)
    )
    if (showDivider) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
    }
}

@Composable
private fun PrefSwitchRow(
    title: String,
    key: String,
    defaultVal: Boolean,
    refreshVersion: Int = 0,
    onChanged: (Boolean) -> Unit,
    showDivider: Boolean = true
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("Settings", Context.MODE_PRIVATE) }
    var checked by remember(key, refreshVersion) { mutableStateOf(prefs.getBoolean(key, defaultVal)) }
    ListItem(
        headlineContent = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = {
                    checked = it
                    prefs.edit().putBoolean(key, it).apply()
                    onChanged(it)
                }
            )
        },
        modifier = Modifier.clickable {
            val next = !checked
            checked = next
            prefs.edit().putBoolean(key, next).apply()
            onChanged(next)
        }
    )
    if (showDivider) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
    }
}

@Composable
private fun PrefSliderRow(
    title: String,
    key: String,
    defaultVal: Int,
    range: ClosedFloatingPointRange<Float>,
    steps: Int = (range.endInclusive - range.start).roundToInt() - 1,
    formatValue: (Int) -> String = { it.toString() },
    refreshVersion: Int = 0,
    onChanged: (Int) -> Unit,
    showDivider: Boolean = true
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("Settings", Context.MODE_PRIVATE) }
    var sliderVal by remember(key, refreshVersion) {
        mutableFloatStateOf(prefs.getInt(key, defaultVal).toFloat().coerceIn(range.start, range.endInclusive))
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MdSpacing.md, vertical = MdSpacing.xs)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(
                text = formatValue(sliderVal.roundToInt()),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = sliderVal,
            onValueChange = { sliderVal = it },
            valueRange = range,
            steps = steps.coerceAtLeast(0),
            onValueChangeFinished = {
                val rounded = sliderVal.roundToInt()
                prefs.edit().putInt(key, rounded).apply()
                onChanged(rounded)
            }
        )
    }
    if (showDivider) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
    }
}

private fun resolveTreePathOrFallback(treeUri: Uri): String? {
    return try {
        val docId = DocumentsContract.getTreeDocumentId(treeUri)
        val split = docId.split(":")
        if (split.size >= 2 && split[0].equals("primary", ignoreCase = true)) {
            File(Environment.getExternalStorageDirectory(), split[1]).absolutePath
        } else null
    } catch (_: Exception) {
        null
    }
}

private fun loadAvailableLocaleTags(context: Context): List<String> {
    val list = ArrayList<String>()
    try {
        val xpp = context.resources.getXml(R.xml._generated_res_locale_config)
        while (xpp.eventType != XmlPullParser.END_DOCUMENT) {
            if (xpp.eventType == XmlPullParser.START_TAG && xpp.name == "locale") {
                val name = xpp.getAttributeValue("http://schemas.android.com/apk/res/android", "name")
                if (!name.isNullOrBlank()) list.add(name)
            }
            xpp.next()
        }
    } catch (e: Exception) {
        LogUtility.w("Problem parsing locales xml", e)
    }
    return list
}
