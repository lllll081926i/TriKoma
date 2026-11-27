package com.maxwai.nclientv3.ui.settings

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.maxwai.nclientv3.R
import com.maxwai.nclientv3.loginapi.LoadTags
import com.maxwai.nclientv3.loginapi.User
import com.maxwai.nclientv3.settings.AuthStore
import com.maxwai.nclientv3.settings.Global
import com.maxwai.nclientv3.settings.Login
import com.maxwai.nclientv3.ui.theme.MdSpacing
import com.maxwai.nclientv3.ui.theme.NClientMotion
import com.maxwai.nclientv3.utility.LogUtility
import com.maxwai.nclientv3.utility.Utility
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApiKeyScreen(
    showBackButton: Boolean = true,
    onBack: () -> Unit,
    onAuthChanged: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = API Key, 1 = Web Login
    var apiKeyInput by rememberSaveable { mutableStateOf(AuthStore.getApiKey(context) ?: "") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var isValidating by remember { mutableStateOf(false) }
    var webProgress by remember { mutableIntStateOf(0) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var statusTick by remember { mutableIntStateOf(0) }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    // 网页快捷登录页内按返回键优先执行网页后退，无法后退时再退出页面
    BackHandler(enabled = selectedTab == 1 && webViewRef?.canGoBack() == true) {
        webViewRef?.goBack()
    }

    val hasKey = remember(statusTick) { AuthStore.hasApiKey(context) }
    val isValidKey = remember(statusTick) { AuthStore.hasValidApiKey(context) }
    val currentUser = remember(statusTick) { if (Login.isLogged()) Login.getUser() else null }

    val statusMessage = when {
        currentUser != null -> stringResource(R.string.logged_in_user_format, currentUser.username)
        isValidKey -> stringResource(R.string.login_status_api_key_saved)
        hasKey -> stringResource(R.string.login_status_api_key_invalid)
        else -> stringResource(R.string.login_api_key_intro_message)
    }

    fun validateAndSave() {
        val trimmed = apiKeyInput.trim()
        if (trimmed.isEmpty()) {
            scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.login_api_key_empty)) }
            return
        }
        isValidating = true
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    val req = Request.Builder()
                        .url("${Utility.getApiBaseUrl()}favorites")
                        .header("Authorization", "Key $trimmed")
                        .build()
                    Global.getClient(context).newCall(req).execute().use { resp ->
                        resp.isSuccessful
                    }
                } catch (e: Exception) {
                    LogUtility.e("API key validation failed", e)
                    false
                }
            }
            if (ok) {
                AuthStore.saveApiKey(context, trimmed, true)
                Login.initLogin(context)
                User.createUser(context) { user ->
                    if (user != null) {
                        LoadTags(context).start()
                    }
                    scope.launch(Dispatchers.Main) {
                        statusTick++
                        onAuthChanged()
                    }
                }
                statusTick++
                onAuthChanged()
                snackbarHostState.showSnackbar(context.getString(R.string.login_api_key_saved))
            } else {
                snackbarHostState.showSnackbar(context.getString(R.string.login_api_key_invalid))
            }
            isValidating = false
        }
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
                },
                actions = {
                    if (selectedTab == 1) {
                        IconButton(onClick = { webViewRef?.reload() }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.retry))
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
                .padding(horizontal = MdSpacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MdSpacing.sm)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                verticalArrangement = Arrangement.spacedBy(MdSpacing.sm)
            ) {
            if (isValidating) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            // Account status banner
            ElevatedCard(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.elevatedCardColors(
                    containerColor = when {
                        isValidKey -> MaterialTheme.colorScheme.primaryContainer
                        hasKey -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(MdSpacing.md),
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
                                    isValidKey -> Icons.Rounded.CheckCircle
                                    hasKey -> Icons.Rounded.ErrorOutline
                                    else -> Icons.Rounded.Key
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isValidKey) stringResource(R.string.signed_in_status)
                            else stringResource(R.string.login_api_key_intro_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = statusMessage,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            // Login Mode Switcher: API Key | In-App Web Login
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) {
                    Text(stringResource(R.string.api_key_login_tab))
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) {
                    Text(stringResource(R.string.web_login_helper))
                }
            }

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    fadeIn(NClientMotion.enterTween()) togetherWith fadeOut(NClientMotion.exitTween())
                },
                modifier = Modifier.weight(1f),
                label = "loginTabContent"
            ) { tab ->
                if (tab == 0) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(MdSpacing.md)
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
                                    shape = MaterialTheme.shapes.large,
                                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        Row {
                                            IconButton(onClick = {
                                                clipboard.getText()?.text?.let { apiKeyInput = it.trim() }
                                            }) {
                                                Icon(Icons.Rounded.ContentPaste, contentDescription = stringResource(R.string.paste_from_clipboard))
                                            }
                                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                                Icon(
                                                    imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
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
                                        onClick = ::validateAndSave,
                                        enabled = !isValidating,
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(stringResource(R.string.login_validate_and_save), maxLines = 1)
                                    }

                                    if (hasKey) {
                                        OutlinedButton(
                                            enabled = !isValidating,
                                            shape = RoundedCornerShape(50),
                                            onClick = {
                                                AuthStore.clear(context)
                                                Login.updateUser(null)
                                                Login.clearOnlineTags()
                                                CookieManager.getInstance().removeAllCookies(null)
                                                apiKeyInput = ""
                                                statusTick++
                                                onAuthChanged()
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(context.getString(R.string.login_api_key_removed))
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(stringResource(R.string.remove_api_key), maxLines = 1)
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm)
                                ) {
                                    FilledTonalButton(
                                        onClick = { selectedTab = 1 },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(stringResource(R.string.login_open_api_key_page), maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val url = "${Utility.getBaseUrl()}api-docs/"
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        },
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(stringResource(R.string.open_in_external_browser), maxLines = 1)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(MdSpacing.xl))
                    }
                } else {
                    // Built-in In-App Web Login & API Key Helper
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = MdSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(MdSpacing.xs)
                    ) {
                        if (webProgress in 1..99) {
                            LinearProgressIndicator(
                                progress = { webProgress / 100f },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    CookieManager.getInstance().setAcceptCookie(true)
                                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                                    webChromeClient = object : WebChromeClient() {
                                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                            webProgress = newProgress
                                        }
                                    }
                                    webViewClient = object : WebViewClient() {
                                        override fun onPageFinished(view: WebView?, url: String?) {
                                            CookieManager.getInstance().flush()
                                            // Sync CF / session cookies cleanly
                                            Global.reloadHttpClient(ctx)
                                        }
                                    }
                                    loadUrl("${Utility.getBaseUrl()}login/")
                                    webViewRef = this
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.large)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm)
                        ) {
                            FilledTonalButton(
                                onClick = { webViewRef?.loadUrl("${Utility.getBaseUrl()}api-docs/") },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.login_open_api_key_page), maxLines = 1)
                            }
                            Button(
                                onClick = {
                                    clipboard.getText()?.text?.let { apiKeyInput = it.trim() }
                                    selectedTab = 0
                                },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.paste_from_clipboard), maxLines = 1)
                            }
                        }
                    }
                }
            }
            }
        }
    }
}
