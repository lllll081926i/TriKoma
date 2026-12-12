package com.maxwai.nclientv3.ui.settings

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import android.content.ClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.maxwai.nclientv3.R
import com.maxwai.nclientv3.loginapi.LoadTags
import com.maxwai.nclientv3.loginapi.User
import com.maxwai.nclientv3.settings.AuthStateStore
import com.maxwai.nclientv3.settings.AuthStore
import com.maxwai.nclientv3.settings.CloudFavoritesStore
import com.maxwai.nclientv3.settings.Global
import com.maxwai.nclientv3.settings.Login
import com.maxwai.nclientv3.ui.components.Md3ConfirmDialog
import com.maxwai.nclientv3.ui.theme.MdSpacing
import com.maxwai.nclientv3.ui.theme.NClientMotion
import com.maxwai.nclientv3.utility.LogUtility
import com.maxwai.nclientv3.utility.Utility
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.security.MessageDigest

private data class CaptchaConfig(val provider: String, val siteKey: String)
private data class PowChallenge(val challenge: String, val difficulty: Int)
private enum class CaptchaStatus { LOADING, READY, EXPIRED, ERROR }

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApiKeyScreen(
    showBackButton: Boolean = true,
    autoReturnOnSuccess: Boolean = false,
    onBack: () -> Unit,
    onAuthChanged: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = remember(context) { context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? ClipboardManager }
    fun readClipboardText(): String {
        return runCatching { clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty() }.getOrDefault("")
    }
    val focusManager = LocalFocusManager.current
    val haptics = LocalHapticFeedback.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val authVersion by AuthStateStore.authVersion.collectAsState()

    val settingsApiKeyUrl = remember { "${Utility.getBaseUrl()}user/settings#apikeys" }
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f

    // 0 = 原生账号密码登录（直连 /api/v2/auth/login），1 = API Key 粘贴登录
    val initialTab = remember {
        if (AuthStore.hasCredentials(context) && !AuthStore.hasUserToken(context)) 1 else 0
    }
    var selectedTab by rememberSaveable { mutableIntStateOf(initialTab) }
    var usernameInput by rememberSaveable { mutableStateOf("") }
    // Never persist raw password in savedInstanceState Bundle
    var passwordInput by remember { mutableStateOf("") }
    var pwdVisible by remember { mutableStateOf(false) }

    var apiKeyInput by remember { mutableStateOf(AuthStore.getApiKey(context) ?: "") }
    var keyVisible by remember { mutableStateOf(false) }

    var isBusy by remember { mutableStateOf(false) }
    var busyHint by remember { mutableStateOf<String?>(null) }
    var statusTick by remember { mutableIntStateOf(0) }
    var showSignOutDialog by remember { mutableStateOf(false) }

    val hasCred = remember(statusTick, authVersion) { AuthStore.hasCredentials(context) }
    val isValidCred = remember(statusTick, authVersion) { AuthStore.hasValidApiKey(context) }
    val isUserToken = remember(statusTick, authVersion) { AuthStore.hasUserToken(context) }
    val currentUser = remember(statusTick, authVersion) { if (Login.isLogged()) Login.getUser() else null }

    // 已登录时默认折叠登录表单，避免无谓加载 30-60MB Turnstile WebView；凭据失效时自动展开方便重登
    var showLoginFormWhenSignedIn by rememberSaveable { mutableStateOf(false) }
    val shouldShowLoginForm = !isValidCred || showLoginFormWhenSignedIn

    // Turnstile 人机验证状态
    var captchaConfig by remember { mutableStateOf<CaptchaConfig?>(null) }
    var captchaToken by remember { mutableStateOf<String?>(null) }
    var captchaStatus by remember { mutableStateOf(CaptchaStatus.LOADING) }
    var captchaReloadNonce by remember { mutableIntStateOf(0) }
    var captchaWebViewRef by remember { mutableStateOf<WebView?>(null) }

    // 仅在 API Key 标签页才检测剪贴板，避免密码页频繁弹出 Android 12+ 剪贴板读取提示
    var clipboardCandidate by remember { mutableStateOf<String?>(null) }
    fun refreshClipboardCandidate() {
        if (selectedTab != 1 || !shouldShowLoginForm) {
            clipboardCandidate = null
            return
        }
        val clip = readClipboardText()
        clipboardCandidate = if (looksLikeApiKey(clip) && clip != apiKeyInput.trim()) clip else null
    }

    LaunchedEffect(selectedTab, shouldShowLoginForm) { refreshClipboardCandidate() }

    // 加载 /api/v2/captcha 获取 Turnstile site_key（仅当密码表单实际展示时）
    LaunchedEffect(selectedTab, captchaReloadNonce, shouldShowLoginForm) {
        if (selectedTab != 0 || !shouldShowLoginForm) return@LaunchedEffect
        captchaToken = null
        captchaStatus = CaptchaStatus.LOADING
        if (captchaConfig != null) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            try {
                val req = Request.Builder()
                    .url("${Utility.getApiBaseUrl()}captcha")
                    .build()
                Global.getClient(context).newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) null
                    else {
                        val j = JSONObject(resp.body.string())
                        val provider = j.optString("provider", "")
                        val siteKey = j.optString("site_key", "")
                        if (siteKey.isNotEmpty()) CaptchaConfig(provider, siteKey) else null
                    }
                }
            } catch (e: Exception) {
                LogUtility.w("Failed to load captcha info", e)
                null
            }
        }
        captchaConfig = loaded
        if (loaded == null) captchaStatus = CaptchaStatus.ERROR
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    captchaWebViewRef?.onResume()
                    refreshClipboardCandidate()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    captchaWebViewRef?.onPause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            captchaWebViewRef = null
        }
    }

    val statusSubtitle = when {
        currentUser != null -> stringResource(R.string.logged_in_user_format, currentUser.username)
        isValidCred && isUserToken -> stringResource(R.string.login_mode_user_token)
        isValidCred -> stringResource(R.string.login_mode_api_key)
        hasCred -> stringResource(R.string.login_status_api_key_invalid)
        else -> stringResource(R.string.login_api_key_intro_message)
    }

    fun performPasswordLogin() {
        if (isBusy) return
        keyboardController?.hide()
        val user = usernameInput.trim()
        val pass = passwordInput
        if (user.isEmpty() || pass.isEmpty()) {
            scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.login_empty_credentials)) }
            return
        }
        val token = captchaToken
        if (token.isNullOrBlank()) {
            scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.login_captcha_required)) }
            return
        }

        isBusy = true
        busyHint = context.getString(R.string.login_solving_pow)
        scope.launch {
            val outcome = try {
                // 1. 拉取 PoW 挑战（IO 线程）
                val pow = withContext(Dispatchers.IO) {
                    val powReq = Request.Builder()
                        .url("${Utility.getApiBaseUrl()}pow?action=login")
                        .build()
                    Global.getClient(context).newCall(powReq).execute().use { resp ->
                        if (!resp.isSuccessful) null
                        else {
                            val j = JSONObject(resp.body.string())
                            PowChallenge(j.optString("challenge", ""), j.optInt("difficulty", 0))
                        }
                    }
                }
                if (pow == null) {
                    LoginOutcome.NetworkError
                } else {
                    // 2. 后台可取消计算 SHA-256 PoW Nonce（CPU 线程）
                    val nonce = withContext(Dispatchers.Default) {
                        solveSha256Pow(pow.challenge, pow.difficulty)
                    }
                    if (nonce == null) {
                        LoginOutcome.NetworkError
                    } else {
                        // 3. POST /api/v2/auth/login（IO 线程）
                        withContext(Dispatchers.IO) {
                            val bodyJson = JSONObject().apply {
                                put("username", user)
                                put("password", pass)
                                put("pow_challenge", pow.challenge)
                                put("pow_nonce", nonce)
                                put("captcha_response", token)
                            }
                            val loginReq = Request.Builder()
                                .url("${Utility.getApiBaseUrl()}auth/login")
                                .post(bodyJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                                .build()

                            Global.getClient(context).newCall(loginReq).execute().use { resp ->
                                val text = resp.body.string()
                                if (resp.isSuccessful) {
                                    val json = JSONObject(text)
                                    val access = json.optString("access_token", "")
                                    val refresh = json.optString("refresh_token", "")
                                    if (access.isNotEmpty()) {
                                        LoginOutcome.Success(access, refresh)
                                    } else {
                                        LoginOutcome.ServerError(null)
                                    }
                                } else if (resp.code == 401) {
                                    LoginOutcome.BadCredentials
                                } else if (resp.code == 429) {
                                    LoginOutcome.RateLimited
                                } else {
                                    val errMsg = runCatching { JSONObject(text).optString("error", "") }.getOrNull()
                                    LoginOutcome.ServerError(errMsg?.takeIf { it.isNotBlank() })
                                }
                            }
                        }
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                LogUtility.e("Native password login failed", e)
                LoginOutcome.NetworkError
            }

            isBusy = false
            busyHint = null

            when (outcome) {
                is LoginOutcome.Success -> {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    val appCtx = context.applicationContext
                    AuthStore.saveUserTokens(appCtx, outcome.accessToken, outcome.refreshToken, true)
                    Login.initLogin(appCtx)
                    User.createUser(appCtx) { u ->
                        if (u != null) LoadTags(appCtx).start()
                    }
                    passwordInput = ""
                    captchaToken = null
                    showLoginFormWhenSignedIn = false
                    statusTick++
                    CloudFavoritesStore.clearSessionOverrides()
                    onAuthChanged()
                    if (autoReturnOnSuccess) {
                        android.widget.Toast.makeText(appCtx, R.string.login_success, android.widget.Toast.LENGTH_SHORT).show()
                        onBack()
                    } else {
                        snackbarHostState.showSnackbar(context.getString(R.string.login_success))
                    }
                }
                LoginOutcome.BadCredentials -> {
                    captchaReloadNonce++
                    snackbarHostState.showSnackbar(context.getString(R.string.login_failed_credentials))
                }
                LoginOutcome.RateLimited -> {
                    captchaReloadNonce++
                    snackbarHostState.showSnackbar(context.getString(R.string.login_rate_limited))
                }
                LoginOutcome.NetworkError -> {
                    captchaReloadNonce++
                    snackbarHostState.showSnackbar(context.getString(R.string.unable_to_connect_to_the_site))
                }
                is LoginOutcome.ServerError -> {
                    captchaReloadNonce++
                    snackbarHostState.showSnackbar(outcome.message ?: context.getString(R.string.failed))
                }
            }
        }
    }

    fun validateAndSaveApiKey(explicitKey: String = apiKeyInput) {
        if (isBusy) return
        keyboardController?.hide()
        val trimmed = explicitKey.trim()
        if (trimmed.isEmpty()) {
            scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.login_api_key_empty)) }
            return
        }
        apiKeyInput = trimmed
        isBusy = true
        busyHint = null
        scope.launch {
            val code = withContext(Dispatchers.IO) {
                try {
                    val req = Request.Builder()
                        .url("${Utility.getApiBaseUrl()}favorites")
                        .header("Authorization", "Key $trimmed")
                        .build()
                    Global.getClient(context).newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) 200 else resp.code
                    }
                } catch (e: Exception) {
                    LogUtility.e("API key validation failed", e)
                    -1
                }
            }
            isBusy = false
            if (code == 200) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                val appCtx = context.applicationContext
                AuthStore.saveApiKey(appCtx, trimmed, true)
                Login.initLogin(appCtx)
                User.createUser(appCtx) { user ->
                    if (user != null) LoadTags(appCtx).start()
                }
                clipboardCandidate = null
                showLoginFormWhenSignedIn = false
                statusTick++
                CloudFavoritesStore.clearSessionOverrides()
                onAuthChanged()
                if (autoReturnOnSuccess) {
                    android.widget.Toast.makeText(appCtx, R.string.login_api_key_saved, android.widget.Toast.LENGTH_SHORT).show()
                    onBack()
                } else {
                    snackbarHostState.showSnackbar(context.getString(R.string.login_api_key_saved))
                }
            } else if (code == -1) {
                snackbarHostState.showSnackbar(context.getString(R.string.unable_to_connect_to_the_site))
            } else {
                snackbarHostState.showSnackbar(context.getString(R.string.login_api_key_invalid))
            }
        }
    }

    fun signOut() {
        val appCtx = context.applicationContext
        val wasUserToken = AuthStore.hasUserToken(appCtx)
        val authHeader = AuthStore.getAuthorizationHeader(appCtx)
        val refresh = AuthStore.getRefreshToken(appCtx)
        AuthStore.clear(appCtx)
        Login.updateUser(null)
        CookieManager.getInstance().removeAllCookies(null)
        apiKeyInput = ""
        passwordInput = ""
        showLoginFormWhenSignedIn = false
        statusTick++
        CloudFavoritesStore.clearSessionOverrides()
        onAuthChanged()
        scope.launch(Dispatchers.IO) {
            Login.clearOnlineTags()
            Global.clearCookies(appCtx)
            if (wasUserToken && authHeader != null) {
                runCatching {
                    val body = JSONObject().apply {
                        if (!refresh.isNullOrBlank()) put("refresh_token", refresh)
                    }
                    val req = Request.Builder()
                        .url("${Utility.getApiBaseUrl()}auth/logout")
                        .header("Authorization", authHeader)
                        .post(body.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                        .build()
                    Global.getClient(appCtx).newCall(req).execute().close()
                }
            }
        }
        scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.login_signed_out)) }
    }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.title_activity_api_key)) },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = MdSpacing.md),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .padding(top = MdSpacing.xs, bottom = MdSpacing.md),
                verticalArrangement = Arrangement.spacedBy(MdSpacing.sm)
            ) {
                AnimatedVisibility(visible = isBusy) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        busyHint?.let { hint ->
                            Text(
                                text = hint,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // 账号状态卡片（已登录支持直接退出）
                ElevatedCard(
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = when {
                            isValidCred -> MaterialTheme.colorScheme.primaryContainer
                            hasCred -> MaterialTheme.colorScheme.errorContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = MdSpacing.md, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = when {
                                        currentUser != null -> Icons.Rounded.Person
                                        isValidCred -> Icons.Rounded.CheckCircle
                                        hasCred -> Icons.Rounded.ErrorOutline
                                        else -> Icons.Rounded.Key
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isValidCred) stringResource(R.string.signed_in_status)
                                else stringResource(R.string.title_activity_api_key),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = statusSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (hasCred) {
                            IconButton(
                                enabled = !isBusy,
                                onClick = { showSignOutDialog = true }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = stringResource(R.string.login_sign_out),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                if (isValidCred && !showLoginFormWhenSignedIn) {
                    OutlinedButton(
                        onClick = { showLoginFormWhenSignedIn = true },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.login_switch_account))
                    }
                }

                if (shouldShowLoginForm) {
                // 登录方式切换：账号密码 | 密钥登录
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text(stringResource(R.string.login_tab_password), maxLines = 1)
                    }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text(stringResource(R.string.api_key_login_tab), maxLines = 1)
                    }
                }

                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        fadeIn(NClientMotion.enterTween()) togetherWith fadeOut(NClientMotion.exitTween())
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = "nativeLoginTabs"
                ) { tab ->
                    if (tab == 0) {
                        // 原生 MD3 账号密码登录（自动解 PoW + 嵌入式 Turnstile 人机验证）
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(MdSpacing.sm)
                        ) {
                            ElevatedCard(
                                shape = MaterialTheme.shapes.extraLarge,
                                colors = CardDefaults.elevatedCardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(MdSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(MdSpacing.sm)
                                ) {
                                    OutlinedTextField(
                                        value = usernameInput,
                                        onValueChange = { usernameInput = it },
                                        label = { Text(stringResource(R.string.login_username_hint)) },
                                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                        singleLine = true,
                                        enabled = !isBusy,
                                        shape = MaterialTheme.shapes.large,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Email,
                                            imeAction = ImeAction.Next
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    OutlinedTextField(
                                        value = passwordInput,
                                        onValueChange = { passwordInput = it },
                                        label = { Text(stringResource(R.string.login_password_hint)) },
                                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                        singleLine = true,
                                        enabled = !isBusy,
                                        shape = MaterialTheme.shapes.large,
                                        visualTransformation = if (pwdVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Password,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(onDone = { performPasswordLogin() }),
                                        trailingIcon = {
                                            IconButton(onClick = { pwdVisible = !pwdVisible }) {
                                                Icon(
                                                    imageVector = if (pwdVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                    contentDescription = null
                                                )
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    // 轻量 Turnstile 人机验证卡片
                                    Surface(
                                        shape = MaterialTheme.shapes.large,
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = if (captchaToken != null) {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                            }
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (captchaToken != null) Icons.Rounded.VerifiedUser else Icons.Rounded.Lock,
                                                        contentDescription = null,
                                                        tint = if (captchaToken != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = when (captchaStatus) {
                                                            CaptchaStatus.READY -> stringResource(R.string.login_captcha_ready)
                                                            CaptchaStatus.EXPIRED -> stringResource(R.string.login_captcha_expired)
                                                            CaptchaStatus.ERROR -> stringResource(R.string.unable_to_connect_to_the_site)
                                                            CaptchaStatus.LOADING -> stringResource(R.string.login_captcha_title)
                                                        },
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                                        color = when (captchaStatus) {
                                                            CaptchaStatus.READY -> MaterialTheme.colorScheme.primary
                                                            CaptchaStatus.EXPIRED, CaptchaStatus.ERROR -> MaterialTheme.colorScheme.error
                                                            CaptchaStatus.LOADING -> MaterialTheme.colorScheme.onSurface
                                                        }
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        if (captchaConfig == null) {
                                                            captchaStatus = CaptchaStatus.LOADING
                                                        }
                                                        captchaReloadNonce++
                                                    },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Refresh,
                                                        contentDescription = stringResource(R.string.retry),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }

                                            val cfg = captchaConfig
                                            when {
                                                cfg != null -> {
                                                    TurnstileWidgetWebView(
                                                        siteKey = cfg.siteKey,
                                                        isDark = isDarkTheme,
                                                        reloadNonce = captchaReloadNonce,
                                                        onWebViewCreated = { captchaWebViewRef = it },
                                                        onTokenReceived = { tok ->
                                                            captchaToken = tok
                                                            captchaStatus = CaptchaStatus.READY
                                                        },
                                                        onExpired = {
                                                            captchaToken = null
                                                            captchaStatus = CaptchaStatus.EXPIRED
                                                        },
                                                        onError = {
                                                            captchaToken = null
                                                            captchaStatus = CaptchaStatus.ERROR
                                                        }
                                                    )
                                                    if (captchaStatus == CaptchaStatus.EXPIRED || captchaStatus == CaptchaStatus.ERROR) {
                                                        Text(
                                                            text = stringResource(
                                                                if (captchaStatus == CaptchaStatus.EXPIRED) R.string.login_captcha_expired
                                                                else R.string.unable_to_connect_to_the_site
                                                            ),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.error
                                                        )
                                                    }
                                                }
                                                captchaStatus == CaptchaStatus.ERROR -> {
                                                    Text(
                                                        text = stringResource(R.string.unable_to_connect_to_the_site),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                                else -> {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(76.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Button(
                                        onClick = ::performPasswordLogin,
                                        enabled = !isBusy && usernameInput.isNotBlank() && passwordInput.isNotEmpty() && !captchaToken.isNullOrBlank(),
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(46.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.login_action_sign_in),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(MdSpacing.xl))
                        }
                    } else {
                        // 极简 API Key 登录（直达 user/settings#apikeys，不再跳 api-docs/）
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(MdSpacing.sm)
                        ) {
                            AnimatedVisibility(
                                visible = !clipboardCandidate.isNullOrBlank() && !isBusy,
                                enter = expandVertically(NClientMotion.snappySpring()) + fadeIn(),
                                exit = shrinkVertically(NClientMotion.snappySpring()) + fadeOut()
                            ) {
                                Surface(
                                    onClick = { clipboardCandidate?.let { validateAndSaveApiKey(it) } },
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = MdSpacing.md, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.login_web_key_detected),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            ElevatedCard(
                                shape = MaterialTheme.shapes.extraLarge,
                                colors = CardDefaults.elevatedCardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(MdSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(MdSpacing.sm)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.login_api_key_input_title),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                        Text(
                                            text = stringResource(R.string.login_api_key_input_message),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }

                                    OutlinedTextField(
                                        value = apiKeyInput,
                                        onValueChange = { apiKeyInput = it },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text(stringResource(R.string.login_api_key_hint)) },
                                        singleLine = true,
                                        enabled = !isBusy,
                                        shape = MaterialTheme.shapes.large,
                                        visualTransformation = if (keyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = { validateAndSaveApiKey() }),
                                        trailingIcon = {
                                            Row {
                                                IconButton(onClick = {
                                                    val pasted = readClipboardText()
                                                    if (pasted.isNotEmpty()) apiKeyInput = pasted
                                                }) {
                                                    Icon(Icons.Rounded.ContentPaste, contentDescription = stringResource(R.string.paste_from_clipboard))
                                                }
                                                IconButton(onClick = { keyVisible = !keyVisible }) {
                                                    Icon(
                                                        imageVector = if (keyVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                        contentDescription = null
                                                    )
                                                }
                                            }
                                        }
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm)
                                    ) {
                                        Button(
                                            onClick = { validateAndSaveApiKey() },
                                            enabled = !isBusy,
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(stringResource(R.string.login_validate_and_save), maxLines = 1)
                                        }
                                        FilledTonalButton(
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(settingsApiKeyUrl)))
                                                }.onFailure {
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(context.getString(R.string.unable_to_connect_to_the_site))
                                                    }
                                                }
                                            },
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(stringResource(R.string.login_open_api_key_page), maxLines = 1)
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(MdSpacing.xl))
                        }
                    }
                }
                }
            }
        }
    }

    if (showSignOutDialog) {
        Md3ConfirmDialog(
            title = stringResource(R.string.login_sign_out),
            message = statusSubtitle,
            icon = Icons.AutoMirrored.Rounded.Logout,
            confirmText = stringResource(R.string.login_sign_out),
            isDestructive = true,
            onConfirm = {
                showSignOutDialog = false
                signOut()
            },
            onDismiss = { showSignOutDialog = false }
        )
    }
}

private fun destroyTurnstileWebView(webView: WebView) {
    runCatching {
        webView.stopLoading()
        webView.onPause()
        webView.removeJavascriptInterface("TurnstileBridge")
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.clearHistory()
        webView.destroy()
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun TurnstileWidgetWebView(
    siteKey: String,
    isDark: Boolean,
    reloadNonce: Int,
    onWebViewCreated: (WebView?) -> Unit,
    onTokenReceived: (String) -> Unit,
    onExpired: () -> Unit,
    onError: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val baseOrigin = remember { Utility.getBaseUrl() }
    val themeStr = if (isDark) "dark" else "light"
    val escapedSiteKey = remember(siteKey) { JSONObject.quote(siteKey) }
    var widgetHeightDp by remember(reloadNonce) { mutableIntStateOf(78) }
    val html = remember(escapedSiteKey, themeStr) {
        """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
          <style>
            html, body {
              margin: 0;
              padding: 4px 0;
              background: transparent;
              display: flex;
              align-items: center;
              justify-content: center;
              min-height: 70px;
              box-sizing: border-box;
            }
          </style>
          <script src="https://challenges.cloudflare.com/turnstile/v0/api.js?onload=onTurnstileLoad" async defer></script>
          <script>
            function reportHeight() {
              try {
                var el = document.getElementById('cf-box');
                var h = Math.ceil(Math.max(el ? el.getBoundingClientRect().height : 0, document.body.scrollHeight));
                if (h > 0 && window.TurnstileBridge) window.TurnstileBridge.onHeightChanged(h + 8);
              } catch (e) {}
            }
            function onTurnstileLoad() {
              if (!window.turnstile) return;
              window.turnstile.render('#cf-box', {
                sitekey: $escapedSiteKey,
                theme: '$themeStr',
                size: 'flexible',
                callback: function(token) {
                  reportHeight();
                  if (window.TurnstileBridge) window.TurnstileBridge.onToken(token);
                },
                'expired-callback': function() {
                  reportHeight();
                  if (window.TurnstileBridge) window.TurnstileBridge.onExpired();
                },
                'error-callback': function() {
                  reportHeight();
                  if (window.TurnstileBridge) window.TurnstileBridge.onError();
                }
              });
              if (window.ResizeObserver) {
                new ResizeObserver(reportHeight).observe(document.body);
              }
              setTimeout(reportHeight, 250);
              setTimeout(reportHeight, 900);
            }
          </script>
        </head>
        <body><div id="cf-box" style="width:100%;display:flex;justify-content:center;"></div></body>
        </html>
        """.trimIndent()
    }

    val latestOnToken by androidx.compose.runtime.rememberUpdatedState(onTokenReceived)
    val latestOnExpired by androidx.compose.runtime.rememberUpdatedState(onExpired)
    val latestOnError by androidx.compose.runtime.rememberUpdatedState(onError)
    val latestOnCreated by androidx.compose.runtime.rememberUpdatedState(onWebViewCreated)

    AndroidView(
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                setBackgroundColor(AndroidColor.TRANSPARENT)
                isFocusable = true
                isFocusableInTouchMode = true
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    userAgentString = userAgentString.replace("; wv", "")
                }
                CookieManager.getInstance().setAcceptCookie(true)
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                addJavascriptInterface(
                    object {
                        @JavascriptInterface
                        fun onToken(token: String) {
                            scope.launch(Dispatchers.Main) { latestOnToken(token) }
                        }

                        @JavascriptInterface
                        fun onExpired() {
                            scope.launch(Dispatchers.Main) { latestOnExpired() }
                        }

                        @JavascriptInterface
                        fun onError() {
                            scope.launch(Dispatchers.Main) { latestOnError() }
                        }

                        @JavascriptInterface
                        fun onHeightChanged(cssPx: Int) {
                            val clamped = cssPx.coerceIn(76, 420)
                            scope.launch(Dispatchers.Main) { widgetHeightDp = clamped }
                        }
                    },
                    "TurnstileBridge"
                )
                webChromeClient = WebChromeClient()
                webViewClient = WebViewClient()
                tag = null
                latestOnCreated(this)
            }
        },
        update = { webView ->
            val signature = Triple(reloadNonce, siteKey, isDark)
            if (webView.tag != signature) {
                webView.tag = signature
                webView.loadDataWithBaseURL(baseOrigin, html, "text/html", "UTF-8", null)
            }
        },
        onRelease = { webView ->
            latestOnCreated(null)
            destroyTurnstileWebView(webView)
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(widgetHeightDp.dp)
            .clip(RoundedCornerShape(12.dp))
    )
}

private sealed interface LoginOutcome {
    data class Success(val accessToken: String, val refreshToken: String) : LoginOutcome
    data object BadCredentials : LoginOutcome
    data object RateLimited : LoginOutcome
    data object NetworkError : LoginOutcome
    data class ServerError(val message: String?) : LoginOutcome
}

/**
 * 求解 nhentai API v2 Proof-of-Work：寻找最小非负整数 nonce 使 SHA-256(challenge + nonce) 前置 0 比特数 >= difficulty。
 * 支持协程取消（每 1024 次迭代检查 ensureActive）及零字符串分配 ASCII 编码。
 */
private suspend fun solveSha256Pow(challenge: String, difficulty: Int): String? {
    if (difficulty <= 0 || challenge.isEmpty()) return ""
    val digest = MessageDigest.getInstance("SHA-256")
    val prefixBytes = challenge.toByteArray(Charsets.UTF_8)
    val digits = ByteArray(20)
    var nonce = 0L
    val maxIterations = 25_000_000L
    while (nonce < maxIterations) {
        if ((nonce and 0x3FFL) == 0L) {
            coroutineContext.ensureActive()
        }
        digest.reset()
        digest.update(prefixBytes)
        val len = writeLongAscii(nonce, digits)
        digest.update(digits, 20 - len, len)
        val hash = digest.digest()
        if (leadingZeroBits(hash) >= difficulty) {
            return nonce.toString()
        }
        nonce++
    }
    return null
}

private fun writeLongAscii(value: Long, buf: ByteArray): Int {
    if (value == 0L) {
        buf[19] = '0'.code.toByte()
        return 1
    }
    var v = value
    var pos = 20
    while (v > 0L) {
        pos--
        buf[pos] = ('0'.code + (v % 10L).toInt()).toByte()
        v /= 10L
    }
    return 20 - pos
}

private fun leadingZeroBits(bytes: ByteArray): Int {
    var count = 0
    for (b in bytes) {
        val v = b.toInt() and 0xFF
        if (v == 0) {
            count += 8
        } else {
            count += Integer.numberOfLeadingZeros(v) - 24
            break
        }
    }
    return count
}

private fun looksLikeApiKey(text: String): Boolean {
    if (text.length !in 24..160) return false
    if (text.any { it.isWhitespace() }) return false
    return text.all { it.isLetterOrDigit() || it == '_' || it == '-' || it == '.' }
}
