package com.trikoma.app.ui.multisource

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Key
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.graphics.luminance
import com.trikoma.app.R
import com.trikoma.app.loginapi.LoadTags
import com.trikoma.app.loginapi.User
import com.trikoma.app.settings.AuthStateStore
import com.trikoma.app.settings.AuthStore
import com.trikoma.app.settings.CloudFavoritesStore
import com.trikoma.app.settings.Login
import com.trikoma.app.sources.core.SourceId
import com.trikoma.app.sources.eh.EhApiClient
import com.trikoma.app.sources.eh.EhCookieStore
import com.trikoma.app.sources.eh.EhQuotaInfo
import com.trikoma.app.sources.jm.JmApiClient
import com.trikoma.app.sources.jm.JmNetwork
import androidx.compose.runtime.CompositionLocalProvider
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import androidx.compose.runtime.saveable.rememberSaveable
import com.trikoma.app.ui.components.LiquidGlassIconButton
import com.trikoma.app.ui.components.LiquidSegmentedTabBar
import com.trikoma.app.ui.components.Md3ConfirmDialog
import com.trikoma.app.ui.settings.NhCaptchaConfig
import com.trikoma.app.ui.settings.NhLoginOutcome
import com.trikoma.app.ui.settings.TurnstileWidgetWebView
import com.trikoma.app.ui.settings.executeNhPasswordLogin
import com.trikoma.app.ui.settings.fetchNhCaptchaConfig
import com.trikoma.app.ui.theme.LocalLiquidGlassBackdrop
import com.trikoma.app.ui.theme.MdSpacing
import com.trikoma.app.ui.theme.NClientMotion
import com.trikoma.app.ui.theme.ambientGlassBackdropCanvas
import com.trikoma.app.ui.theme.liquidGlassSurface
import com.trikoma.app.ui.theme.appHeaderSurface
import kotlinx.coroutines.launch

/**
 * TriKoma 三合一统一账号中心：
 * - 统一 MD3 Scaffold(WindowInsets.safeDrawing) + SnackbarHost + 平板居中限宽 + 键盘避让；
 * - 全部文案三语本地化、操作触觉反馈、破坏性登出二次确认与 WebView 历史返回。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UnifiedAccountHubScreen(
    focusSource: String? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboard.current
    val focusManager = LocalFocusManager.current
    val haptics = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }

    val authVersion by AuthStateStore.authVersion.collectAsStateWithLifecycle()
    val nhLogged = remember(authVersion) { AuthStore.hasValidApiKey(context) }
    val nhUsername = remember(authVersion) {
        if (Login.isLogged(context) && Login.getUser() != null) Login.getUser().username else null
    }
    var nhUserInput by remember { mutableStateOf("") }
    var nhPassInput by remember { mutableStateOf("") }
    var nhPassVisible by remember { mutableStateOf(false) }
    var nhBusy by remember { mutableStateOf(false) }
    var showNhVerifyDialog by remember { mutableStateOf(false) }
    var showNhApiKeyDialog by remember { mutableStateOf(false) }

    val ehSession by EhCookieStore.session.collectAsStateWithLifecycle()
    var ehQuota by remember { mutableStateOf<EhQuotaInfo?>(null) }
    var ehLoading by remember { mutableStateOf(false) }
    var showEhWebLogin by remember { mutableStateOf(false) }
    var showEhCookieDialog by remember { mutableStateOf(false) }
    var confirmLogoutSource by remember { mutableStateOf<SourceId?>(null) }

    val jmProfile by JmNetwork.userProfile.collectAsStateWithLifecycle()
    var jmUsername by remember { mutableStateOf(JmNetwork.getSavedCredentials(context)?.first.orEmpty()) }
    var jmPassword by remember { mutableStateOf(JmNetwork.getSavedCredentials(context)?.second.orEmpty()) }
    var jmPasswordVisible by remember { mutableStateOf(false) }
    var jmBusy by remember { mutableStateOf(false) }
    val jmActiveHost by JmNetwork.activeApiHostFlow.collectAsStateWithLifecycle()
    val jmProbeResults by JmNetwork.lastProbeResultsFlow.collectAsStateWithLifecycle()
    val jmProbing by JmNetwork.isProbingFlow.collectAsStateWithLifecycle()
    var showJmNodeSheet by remember { mutableStateOf(false) }
    var showJmSignInSheet by remember { mutableStateOf(false) }
    var jmCheckInVersion by remember { mutableIntStateOf(0) }
    var jmShunt by remember { mutableIntStateOf(JmNetwork.activeImgShunt) }

    val initialTabIdx = remember(focusSource) {
        when {
            focusSource.equals(SourceId.EHENTAI.dbKey, ignoreCase = true) -> 1
            focusSource.equals(SourceId.JMCOMIC.dbKey, ignoreCase = true) -> 2
            else -> 0
        }
    }
    var selectedTab by rememberSaveable(focusSource) { mutableIntStateOf(initialTabIdx) }

    fun startNhLogin() {
        if (nhBusy) return
        if (nhUserInput.isBlank() || nhPassInput.isBlank()) {
            scope.launch { snackbarHostState.showSnackbar(resources.getString(R.string.login_empty_credentials)) }
            return
        }
        focusManager.clearFocus()
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        showNhVerifyDialog = true
    }

    fun submitNhWithCaptchaToken(token: String) {
        if (nhBusy) return
        showNhVerifyDialog = false
        scope.launch {
            nhBusy = true
            val outcome = executeNhPasswordLogin(context, nhUserInput, nhPassInput, token)
            nhBusy = false
            when (outcome) {
                is NhLoginOutcome.Success -> {
                    val appCtx = context.applicationContext
                    AuthStore.saveUserTokens(appCtx, outcome.accessToken, outcome.refreshToken, true)
                    Login.initLogin(appCtx)
                    User.createUser(appCtx) { u ->
                        if (u != null) LoadTags(appCtx).start()
                    }
                    nhPassInput = ""
                    CloudFavoritesStore.clearSessionOverrides()
                    snackbarHostState.showSnackbar(resources.getString(R.string.login_success))
                }
                NhLoginOutcome.BadCredentials -> snackbarHostState.showSnackbar(resources.getString(R.string.login_failed_credentials))
                NhLoginOutcome.RateLimited -> snackbarHostState.showSnackbar(resources.getString(R.string.login_rate_limited))
                NhLoginOutcome.NetworkError -> snackbarHostState.showSnackbar(resources.getString(R.string.unable_to_connect_to_the_site))
                is NhLoginOutcome.ServerError -> snackbarHostState.showSnackbar(outcome.message ?: resources.getString(R.string.failed))
            }
        }
    }

    fun submitJmLogin() {
        if (jmBusy || jmUsername.isBlank() || jmPassword.isBlank()) return
        focusManager.clearFocus()
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        scope.launch {
            jmBusy = true
            val res = JmApiClient.login(context, jmUsername, jmPassword)
            jmBusy = false
            snackbarHostState.showSnackbar(
                if (res.isSuccess) resources.getString(R.string.signed_in_status)
                else res.exceptionOrNull()?.message ?: resources.getString(R.string.failed)
            )
        }
    }

    val accountBackdrop = rememberLayerBackdrop()
    val tabLabels = remember(nhLogged, ehSession.isLoggedIn, jmProfile.isLoggedIn) {
        listOf(
            if (nhLogged) "nHentai ✓" else "nHentai",
            if (ehSession.isLoggedIn) "E-Hentai ✓" else "E-Hentai",
            if (jmProfile.isLoggedIn) "JMComic ✓" else "JMComic"
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        val statusTopPad = padding.calculateTopPadding()
        val headerSpace = statusTopPad + 106.dp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .ambientGlassBackdropCanvas()
                    .layerBackdrop(accountBackdrop),
                contentAlignment = Alignment.TopCenter
            ) {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        val forward = targetState >= initialState
                        (slideInHorizontally(tween(260, easing = NClientMotion.EmphasizedDecelerate)) { if (forward) it / 2 else -it / 2 } +
                            fadeIn(tween(200, easing = NClientMotion.EmphasizedDecelerate))) togetherWith
                            (slideOutHorizontally(tween(220, easing = NClientMotion.EmphasizedAccelerate)) { if (forward) -it / 3 else it / 3 } +
                                fadeOut(tween(150, easing = NClientMotion.EmphasizedAccelerate)))
                    },
                    label = "accountSiteTab",
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxSize()
                ) { activeTab ->
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(
                                    start = MdSpacing.md,
                                    end = MdSpacing.md,
                                    top = headerSpace,
                                    bottom = padding.calculateBottomPadding() + MdSpacing.md
                                )
                        ) {
                            when (activeTab) {
                                0 -> {
                                    // 1. nHentai 原生账密 + 人机验证直登卡片
                                    SourceAccountCard(
                                        sourceId = SourceId.NHENTAI,
                                        subtitle = if (nhLogged) nhUsername ?: stringResource(R.string.signed_in_status)
                                        else stringResource(R.string.not_logged_in),
                                        isLoggedIn = nhLogged,
                                        highlighted = false
                                    ) {
                        AnimatedContent(
                            targetState = nhLogged,
                            transitionSpec = { fadeIn(NClientMotion.quickTween()) togetherWith fadeOut(NClientMotion.quickTween()) },
                            label = "nhCardBody"
                        ) { loggedIn ->
                            if (loggedIn) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm)
                                ) {
                                    FilledTonalButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            showNhApiKeyDialog = true
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.edit))
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            confirmLogoutSource = SourceId.NHENTAI
                                        }
                                    ) {
                                        Text(stringResource(R.string.logout))
                                    }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(MdSpacing.sm)) {
                                    OutlinedTextField(
                                        value = nhUserInput,
                                        onValueChange = { nhUserInput = it },
                                        label = { Text(stringResource(R.string.nh_username_hint)) },
                                        singleLine = true,
                                        enabled = !nhBusy,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = nhPassInput,
                                        onValueChange = { nhPassInput = it },
                                        label = { Text(stringResource(R.string.nh_password_hint)) },
                                        singleLine = true,
                                        enabled = !nhBusy,
                                        visualTransformation = if (nhPassVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Password,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(onDone = { startNhLogin() }),
                                        trailingIcon = {
                                            IconButton(onClick = { nhPassVisible = !nhPassVisible }) {
                                                Icon(
                                                    imageVector = if (nhPassVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                    contentDescription = null
                                                )
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        enabled = !nhBusy && nhUserInput.isNotBlank() && nhPassInput.isNotBlank(),
                                        onClick = { startNhLogin() },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        if (nhBusy) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                        } else {
                                            Text(stringResource(R.string.sign_in_now))
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            showNhApiKeyDialog = true
                                        }) {
                                            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(stringResource(R.string.login_api_key_intro_title))
                                        }
                                    }
                                }
                            }
                        }
                                    }
                                }
                                1 -> {
                                    // 2. E-Hentai / ExHentai 原生账密登录卡片
                                    SourceAccountCard(
                                        sourceId = SourceId.EHENTAI,
                                        subtitle = if (ehSession.isLoggedIn) {
                                            buildString {
                                                append(ehSession.username.ifBlank { "UID ${ehSession.memberId}" })
                                                append(if (ehSession.useExHentai) " · ExH" else " · E-H")
                                            }
                                        } else stringResource(R.string.not_logged_in),
                                        isLoggedIn = ehSession.isLoggedIn,
                                        highlighted = false
                                    ) {
                        AnimatedContent(
                            targetState = ehSession.isLoggedIn,
                            transitionSpec = { fadeIn(NClientMotion.quickTween()) togetherWith fadeOut(NClientMotion.quickTween()) },
                            label = "ehCardBody"
                        ) { loggedIn ->
                            Column(verticalArrangement = Arrangement.spacedBy(MdSpacing.xs)) {
                                if (loggedIn) {
                                    val toggleEx: (Boolean) -> Unit = { target ->
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (!target) {
                                            EhCookieStore.setUseExHentai(context, false)
                                        } else if (ehSession.hasValidExAccess) {
                                            EhCookieStore.setUseExHentai(context, true)
                                        } else {
                                            scope.launch {
                                                ehLoading = true
                                                val ok = EhApiClient.unlockExHentai(context).getOrDefault(false)
                                                ehLoading = false
                                                snackbarHostState.showSnackbar(
                                                    resources.getString(if (ok) R.string.eh_ex_unlocked else R.string.eh_ex_no_access)
                                                )
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(MaterialTheme.shapes.medium)
                                            .clickable(enabled = !ehLoading) { toggleEx(!ehSession.useExHentai) }
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = stringResource(R.string.settings_eh_ex_mode),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Switch(
                                            checked = ehSession.useExHentai,
                                            enabled = !ehLoading,
                                            onCheckedChange = toggleEx
                                        )
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
                                        verticalArrangement = Arrangement.spacedBy(MdSpacing.xs)
                                    ) {
                                        OutlinedButton(
                                            enabled = !ehLoading,
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                scope.launch {
                                                    ehLoading = true
                                                    val ok = EhApiClient.unlockExHentai(context).getOrDefault(false)
                                                    ehLoading = false
                                                    snackbarHostState.showSnackbar(
                                                        resources.getString(if (ok) R.string.eh_ex_valid else R.string.eh_ex_no_access)
                                                    )
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(stringResource(R.string.settings_eh_check_access))
                                        }
                                        OutlinedButton(
                                            enabled = !ehLoading,
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                scope.launch {
                                                    ehLoading = true
                                                    val q = EhApiClient.fetchHomeQuota(context).getOrNull()
                                                    ehLoading = false
                                                    ehQuota = q
                                                    if (q == null) {
                                                        snackbarHostState.showSnackbar(resources.getString(R.string.failed))
                                                    }
                                                }
                                            }
                                        ) {
                                            Text(stringResource(R.string.settings_eh_quota))
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                showEhCookieDialog = true
                                            }
                                        ) {
                                            Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(stringResource(R.string.eh_cookie_import))
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                confirmLogoutSource = SourceId.EHENTAI
                                            }
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(stringResource(R.string.logout))
                                        }
                                    }

                                    AnimatedVisibility(
                                        visible = ehQuota != null,
                                        enter = fadeIn(NClientMotion.quickTween()),
                                        exit = fadeOut(NClientMotion.quickTween())
                                    ) {
                                        ehQuota?.let { q ->
                                            Surface(
                                                shape = MaterialTheme.shapes.medium,
                                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = "${stringResource(R.string.settings_eh_quota)}: ${q.currentUsed}/${q.totalLimit} (GP ${q.resetCostGp})",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    // E-Hentai 论坛带 Cloudflare/人机校验，直接以内置网页登录为主流程，辅以 Cookie 导入
                                    Column(verticalArrangement = Arrangement.spacedBy(MdSpacing.sm)) {
                                        Button(
                                            enabled = !ehLoading,
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                showEhWebLogin = true
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(stringResource(R.string.eh_web_login))
                                        }
                                        OutlinedButton(
                                            enabled = !ehLoading,
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                showEhCookieDialog = true
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(stringResource(R.string.eh_cookie_import))
                                        }
                                    }
                                }
                            }
                        }
                        AnimatedVisibility(
                            visible = ehLoading,
                            enter = fadeIn(NClientMotion.quickTween()),
                            exit = fadeOut(NClientMotion.quickTween())
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text(stringResource(R.string.checking_status), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                                    }
                                }
                                else -> {
                                    // 3. JMComic 原生账密登录卡片
                                    SourceAccountCard(
                                        sourceId = SourceId.JMCOMIC,
                                        subtitle = if (jmProfile.isLoggedIn) {
                                            "${jmProfile.username} · Lv.${jmProfile.level} · ${jmProfile.coin}"
                                        } else stringResource(R.string.not_logged_in),
                                        isLoggedIn = jmProfile.isLoggedIn,
                                        highlighted = false
                                    ) {
                        AnimatedContent(
                            targetState = jmProfile.isLoggedIn,
                            transitionSpec = { fadeIn(NClientMotion.quickTween()) togetherWith fadeOut(NClientMotion.quickTween()) },
                            label = "jmCardBody"
                        ) { loggedIn ->
                            if (loggedIn) {
                                val jmSignedToday = remember(jmProfile.uid, jmCheckInVersion) {
                                    com.trikoma.app.sources.jm.JmCheckInHistoryStore.isSignedToday(context, jmProfile.uid)
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
                                    verticalArrangement = Arrangement.spacedBy(MdSpacing.xs)
                                ) {
                                    if (jmSignedToday) {
                                        FilledTonalButton(
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                showJmSignInSheet = true
                                            },
                                            colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        ) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(stringResource(R.string.jm_checked_in_today))
                                        }
                                    } else {
                                        Button(
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                showJmSignInSheet = true
                                            }
                                        ) {
                                            Icon(Icons.Rounded.Stars, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(stringResource(R.string.jm_daily_checkin))
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            confirmLogoutSource = SourceId.JMCOMIC
                                        }
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(stringResource(R.string.logout))
                                    }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(MdSpacing.xs)) {
                                    OutlinedTextField(
                                        value = jmUsername,
                                        onValueChange = { jmUsername = it },
                                        label = { Text(stringResource(R.string.jm_username_hint)) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = jmPassword,
                                        onValueChange = { jmPassword = it },
                                        label = { Text(stringResource(R.string.jm_password_hint)) },
                                        singleLine = true,
                                        visualTransformation = if (jmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Password,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(onDone = { submitJmLogin() }),
                                        trailingIcon = {
                                            IconButton(onClick = { jmPasswordVisible = !jmPasswordVisible }) {
                                                Icon(
                                                    if (jmPasswordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                    contentDescription = stringResource(R.string.jm_password_hint)
                                                )
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Button(
                                        enabled = !jmBusy && jmUsername.isNotBlank() && jmPassword.isNotBlank(),
                                        onClick = ::submitJmLogin,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        if (jmBusy) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                            Spacer(Modifier.width(8.dp))
                                        }
                                        Text(stringResource(R.string.sign_in_now))
                                    }
                                }
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = MdSpacing.xs))

                        val currentJmLatency = remember(jmActiveHost, jmProbeResults) {
                            jmProbeResults.firstOrNull { it.host.equals(jmActiveHost, ignoreCase = true) && it.reachable }?.latencyMs
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showJmNodeSheet = true }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_jm_api_server),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (currentJmLatency != null) "$jmActiveHost (${currentJmLatency} ms)" else jmActiveHost,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            FilledTonalButton(
                                enabled = !jmBusy && !jmProbing,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    scope.launch {
                                        jmBusy = true
                                        val best = JmNetwork.probeAndSelectFastestDomain(context, forceRefreshRemote = true)
                                        jmBusy = false
                                        snackbarHostState.showSnackbar(
                                            if (best != null) resources.getString(R.string.settings_jm_switched_ms, best.host, best.latencyMs)
                                            else resources.getString(R.string.settings_jm_no_server)
                                        )
                                    }
                                }
                            ) {
                                if (jmProbing) {
                                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                                } else {
                                    Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.settings_jm_auto_speed))
                            }
                        }

                        Text(
                            text = stringResource(R.string.settings_jm_image_line),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            (1..4).forEach { shunt ->
                                FilterChip(
                                    selected = jmShunt == shunt,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        jmShunt = shunt
                                        JmNetwork.setImgShunt(context, shunt)
                                    },
                                    label = { Text(stringResource(R.string.settings_jm_line_format, shunt)) }
                                )
                            }
                        }
                                    }
                                }
                            }
                        }
                }
            }

            CompositionLocalProvider(LocalLiquidGlassBackdrop provides accountBackdrop) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .appHeaderSurface()
                        .padding(top = statusTopPad, start = 10.dp, end = 10.dp, bottom = 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        LiquidGlassIconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.prev),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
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
                            Text(
                                text = stringResource(R.string.settings_accounts),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // 顶部 3 站等宽顶满可拖动液态玻璃分段切换条（点击或滑动直切对应站点登录）
                    LiquidSegmentedTabBar(
                        labels = tabLabels,
                        selectedIndex = selectedTab,
                        onSelect = { idx ->
                            focusManager.clearFocus()
                            selectedTab = idx
                        },
                        height = 44.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showJmSignInSheet) {
        JmSignInDialog(
            onDismiss = {
                showJmSignInSheet = false
                jmCheckInVersion++
            }
        )
    }

    if (showNhApiKeyDialog) {
        var keyInput by remember { mutableStateOf("") }
        var savingKey by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!savingKey) showNhApiKeyDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            icon = { Icon(Icons.Rounded.Key, contentDescription = null) },
            title = { Text(stringResource(R.string.login_api_key_intro_title), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = { keyInput = it },
                        placeholder = { Text("nh_…") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = {
                            scope.launch {
                                val clip = clipboard.getClipEntry()?.clipData?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty().trim()
                                if (clip.isNotBlank()) keyInput = clip
                            }
                        }) { Text(stringResource(R.string.paste_from_clipboard)) }
                        TextButton(onClick = {
                            runCatching {
                                context.startActivity(
                                    android.content.Intent(
                                        android.content.Intent.ACTION_VIEW,
                                        android.net.Uri.parse("https://nhentai.net/user/settings#apikeys")
                                    )
                                )
                            }
                        }) { Text(stringResource(R.string.open_in_browser)) }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !savingKey && keyInput.trim().length >= 8,
                    shape = CircleShape,
                    onClick = {
                        val trimmed = keyInput.trim()
                        scope.launch {
                            savingKey = true
                            val ok = com.trikoma.app.ui.settings.verifyAndSaveNhApiKey(context, trimmed)
                            savingKey = false
                            if (ok) {
                                showNhApiKeyDialog = false
                                snackbarHostState.showSnackbar(resources.getString(R.string.signed_in_status))
                            } else {
                                snackbarHostState.showSnackbar(resources.getString(R.string.failed))
                            }
                        }
                    }
                ) {
                    if (savingKey) CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    else Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(enabled = !savingKey, onClick = { showNhApiKeyDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showJmNodeSheet) {
        JmNodeSelectorBottomSheet(
            onDismiss = { showJmNodeSheet = false },
            onPicked = { host, latencyMs ->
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

    if (confirmLogoutSource != null) {
        val target = confirmLogoutSource!!
        Md3ConfirmDialog(
            title = stringResource(R.string.confirm_logout_title),
            message = stringResource(R.string.confirm_logout_msg),
            confirmText = stringResource(R.string.logout),
            isDestructive = true,
            onConfirm = {
                confirmLogoutSource = null
                when (target) {
                    SourceId.NHENTAI -> {
                        AuthStore.clear(context)
                        Login.updateUser(null)
                    }
                    SourceId.EHENTAI -> {
                        EhCookieStore.logout(context)
                        ehQuota = null
                    }
                    SourceId.JMCOMIC -> {
                        JmNetwork.clearSession(context)
                        jmPassword = ""
                    }
                }
                scope.launch { snackbarHostState.showSnackbar(resources.getString(R.string.logout)) }
            },
            onDismiss = { confirmLogoutSource = null }
        )
    }

    if (showNhVerifyDialog) {
        NhTurnstileVerifyDialog(
            onDismiss = { showNhVerifyDialog = false },
            onTokenReceived = { token -> submitNhWithCaptchaToken(token) }
        )
    }

    if (showEhWebLogin) {
        EhWebLoginDialog(
            onDismiss = { showEhWebLogin = false },
            onLoggedIn = { cookies, ua, cfEh, cfEx ->
                showEhWebLogin = false
                EhCookieStore.replaceSessionCookies(
                    context = context,
                    cookies = cookies,
                    userAgent = ua,
                    cfClearanceEh = cfEh,
                    cfClearanceEx = cfEx
                )
                scope.launch {
                    snackbarHostState.showSnackbar(resources.getString(R.string.signed_in_status))
                    EhApiClient.fetchUserProfile(context)
                    EhApiClient.unlockExHentai(context, autoSwitchToEx = false)
                }
            }
        )
    }

    if (showEhCookieDialog) {
        var rawInput by remember { mutableStateOf("") }
        var cookieError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showEhCookieDialog = false },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text(stringResource(R.string.eh_cookie_import)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(MdSpacing.xs)) {
                    OutlinedTextField(
                        value = rawInput,
                        onValueChange = {
                            rawInput = it
                            cookieError = null
                        },
                        placeholder = { Text("Cookie / JSON") },
                        isError = cookieError != null,
                        supportingText = cookieError?.let { msg -> { Text(msg) } },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch {
                                clipboard.getClipEntry()?.clipData?.getItemAt(0)?.text?.toString()?.let {
                                    rawInput = it
                                    cookieError = null
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.paste_from_clipboard))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = EhCookieStore.parseImportedCookies(rawInput)
                        if (parsed["ipb_member_id"].isNullOrBlank() || parsed["ipb_pass_hash"].isNullOrBlank()) {
                            cookieError = resources.getString(R.string.eh_cookie_invalid)
                            return@Button
                        }
                        EhCookieStore.replaceSessionCookies(context, parsed)
                        showEhCookieDialog = false
                        scope.launch {
                            snackbarHostState.showSnackbar(resources.getString(R.string.signed_in_status))
                            EhApiClient.fetchUserProfile(context)
                        }
                    }
                ) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showEhCookieDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

private val AccountCardShape = RoundedCornerShape(24.dp)

@Composable
private fun SourceAccountCard(
    sourceId: SourceId,
    subtitle: String,
    isLoggedIn: Boolean,
    highlighted: Boolean,
    content: @Composable () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    val containerBg = if (isDark) scheme.surfaceContainerLow else scheme.surfaceContainerLowest
    val borderStroke = if (highlighted) {
        BorderStroke(1.5.dp, Color(sourceId.accentHex))
    } else {
        BorderStroke(
            0.75.dp,
            if (isDark) Color.White.copy(alpha = 0.10f) else scheme.outlineVariant.copy(alpha = 0.32f)
        )
    }
    Surface(
        shape = AccountCardShape,
        color = containerBg,
        border = borderStroke,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(NClientMotion.snappySpring())
                .padding(MdSpacing.md),
            verticalArrangement = Arrangement.spacedBy(MdSpacing.sm)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(sourceId.accentHex).copy(alpha = 0.16f))
                ) {
                    Text(
                        text = sourceId.shortBadge,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(sourceId.accentHex)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = sourceId.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (isLoggedIn) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            content()
        }
    }
}

/**
 * 沉浸式 E-Hentai 网页登录弹窗（主登录路径）：
 * - 标准移动 Chrome User-Agent（移除 WebView `; wv` 标识降低盾误杀）；
 * - 实时加载进度条 + 后退/刷新 + 1.2s 自动轮询 & 页面事件即时提取 Cookie；
 * - 登录成功后自动落盘 flush Cookie、绑定 UA 并自动回传解锁 ExHentai。
 */
@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EhWebLoginDialog(
    onDismiss: () -> Unit,
    onLoggedIn: (cookies: Map<String, String>, userAgent: String, cfClearanceEh: String?, cfClearanceEx: String?) -> Unit
) {
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var capturedUa by remember { mutableStateOf("") }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var canGoBack by remember { mutableStateOf(false) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var alreadyFinished by remember { mutableStateOf(false) }

    fun tryExtractAndFinish(url: String?, notifyOnMiss: Boolean = false): Boolean {
        if (alreadyFinished) return true
        val cm = CookieManager.getInstance()
        runCatching { cm.flush() }
        val forumsMap = EhCookieStore.parseImportedCookies(cm.getCookie("https://forums.e-hentai.org").orEmpty())
        val ehMap = EhCookieStore.parseImportedCookies(cm.getCookie("https://e-hentai.org").orEmpty())
        val exMap = EhCookieStore.parseImportedCookies(cm.getCookie("https://exhentai.org").orEmpty())
        val curMap = EhCookieStore.parseImportedCookies(url?.let { cm.getCookie(it) }.orEmpty())

        // 分域保存 cf_clearance，防止 forums / e-hentai / exhentai 互相覆盖
        val cfEh = ehMap["cf_clearance"] ?: forumsMap["cf_clearance"]
        val cfEx = exMap["cf_clearance"]
        val merged = LinkedHashMap<String, String>()
        merged.putAll(forumsMap)
        merged.putAll(ehMap)
        merged.putAll(exMap)
        merged.putAll(curMap)
        merged.remove("cf_clearance")

        val memberId = merged["ipb_member_id"].orEmpty()
        val passHash = merged["ipb_pass_hash"].orEmpty()
        if (memberId.isNotBlank() && memberId != "0" && passHash.isNotBlank()) {
            alreadyFinished = true
            onLoggedIn(merged, capturedUa, cfEh, cfEx)
            return true
        }
        if (notifyOnMiss) {
            scope.launch { snackbarHostState.showSnackbar(resources.getString(R.string.eh_cookie_not_found)) }
        }
        return false
    }

    // 定时轻量轮询 CookieManager，防止部分重定向/AJAX 登录后未触发 onPageFinished
    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (!alreadyFinished) {
            kotlinx.coroutines.delay(1200)
            if (tryExtractAndFinish(webViewRef?.url, notifyOnMiss = false)) break
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(enabled = canGoBack) {
            webViewRef?.goBack()
        }
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column {
                    TopAppBar(
                        expandedHeight = 52.dp,
                        title = {
                            Text(
                                text = stringResource(R.string.eh_web_login),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        navigationIcon = {
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cancel))
                            }
                        },
                        actions = {
                            IconButton(onClick = { webViewRef?.reload() }) {
                                Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.action_refresh))
                            }
                            TextButton(onClick = { tryExtractAndFinish(webViewRef?.url, notifyOnMiss = true) }) {
                                Text(stringResource(R.string.eh_cookie_extract))
                            }
                        }
                    )
                    if (loadProgress in 1..99) {
                        com.trikoma.app.ui.theme.ExpressiveWavyProgressBar(
                            progress = { loadProgress / 100f },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        ) { padding ->
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        webViewRef = this
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        settings.setSupportZoom(true)
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        // 移除 WebView `; wv` 标识，避免 Cloudflare/论坛风控拦截登录页
                        val cleanUa = settings.userAgentString
                            .replace("; wv)", ")")
                            .replace(Regex("Version/[0-9.]+\\s+"), "")
                        settings.userAgentString = cleanUa
                        capturedUa = cleanUa
                        val cm = CookieManager.getInstance()
                        cm.setAcceptCookie(true)
                        cm.setAcceptThirdPartyCookies(this, true)
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                loadProgress = newProgress
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false

                            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                                super.doUpdateVisitedHistory(view, url, isReload)
                                canGoBack = view?.canGoBack() == true
                                if (url != null && url.contains("e-hentai.org")) {
                                    tryExtractAndFinish(url)
                                }
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                loadProgress = 100
                                canGoBack = view?.canGoBack() == true
                                if (url != null && url.contains("e-hentai.org")) {
                                    tryExtractAndFinish(url)
                                }
                            }
                        }
                        // 先彻底清理 WebView 旧 Cookie，回调完成后再加载登录页，防止首次请求携带残留凭据
                        val targetUrl = "https://forums.e-hentai.org/index.php?act=Login"
                        cm.removeAllCookies {
                            runCatching { cm.flush() }
                            if (webViewRef === this) {
                                loadUrl(targetUrl)
                            }
                        }
                    }
                },
                onRelease = { wv ->
                    wv.stopLoading()
                    wv.destroy()
                }
            )
        }
    }
}

@Composable
private fun NhTurnstileVerifyDialog(
    onDismiss: () -> Unit,
    onTokenReceived: (String) -> Unit
) {
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var config by remember { mutableStateOf<NhCaptchaConfig?>(null) }
    var loadFailed by remember { mutableStateOf(false) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(reloadNonce) {
        loadFailed = false
        val loaded = fetchNhCaptchaConfig(context)
        config = loaded
        if (loaded == null) loadFailed = true
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("nHentai · ${stringResource(R.string.login_captcha_required)}") },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(MdSpacing.sm),
                modifier = Modifier.fillMaxWidth()
            ) {
                when {
                    loadFailed -> {
                        Text(
                            text = stringResource(R.string.unable_to_connect_to_the_site),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        FilledTonalButton(onClick = { reloadNonce++ }) {
                            Text(stringResource(R.string.retry))
                        }
                    }
                    config == null -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(84.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                        }
                    }
                    else -> {
                        TurnstileWidgetWebView(
                            siteKey = config!!.siteKey,
                            isDark = isDark,
                            reloadNonce = reloadNonce,
                            onWebViewCreated = {},
                            onTokenReceived = { token -> onTokenReceived(token) },
                            onExpired = { reloadNonce++ },
                            onError = { loadFailed = true }
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
