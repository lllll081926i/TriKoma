package com.trikoma.app.ui.multisource

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.trikoma.app.R
import com.trikoma.app.sources.core.EhDirectImageModel
import com.trikoma.app.sources.core.JmDirectImageModel
import com.trikoma.app.sources.core.SourceId
import com.trikoma.app.sources.core.UnifiedComment
import com.trikoma.app.sources.eh.EhApiClient
import com.trikoma.app.sources.eh.EhCookieStore
import com.trikoma.app.sources.jm.JmApiClient
import com.trikoma.app.sources.jm.JmNetwork
import com.trikoma.app.ui.components.EmptyStateView
import com.trikoma.app.ui.components.GlideAsyncImage
import com.trikoma.app.ui.theme.ExpressiveLoadingIndicator
import com.trikoma.app.ui.theme.MdSpacing
import com.trikoma.app.ui.theme.NClientMotion
import androidx.compose.foundation.layout.height
import com.trikoma.app.ui.components.LiquidGlassIconButton
import com.trikoma.app.ui.theme.liquidGlassSurface
import com.trikoma.app.ui.theme.appHeaderSurface
import android.text.format.DateUtils
import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import androidx.compose.material.icons.rounded.DeleteOutline
import com.trikoma.app.api.comments.Comment as NhComment
import com.trikoma.app.settings.AuthStateStore
import com.trikoma.app.settings.AuthStore
import com.trikoma.app.settings.Global
import com.trikoma.app.settings.Login
import com.trikoma.app.ui.components.Md3ConfirmDialog
import com.trikoma.app.utility.Utility
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.InputStreamReader
import java.io.StringWriter
import java.util.Locale

/**
 * JMComic & E-Hentai 统一评论页（独立模块，支持下拉刷新、卡片展开、折叠二级回复动效、圆角发送栏）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedCommentsScreen(
    sourceId: SourceId,
    galleryId: String,
    token: String,
    title: String,
    ehForceEx: Boolean? = null,
    onBack: () -> Unit,
    onOpenAccountHub: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val keyboard = LocalSoftwareKeyboardController.current
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    val isMyJmComments = sourceId == SourceId.JMCOMIC && galleryId == "__my_comments__"
    val comments = remember(sourceId, galleryId) { mutableStateListOf<UnifiedComment>() }
    var page by remember(sourceId, galleryId) { mutableIntStateOf(1) }
    var hasMore by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var failedPage by remember(sourceId, galleryId) { mutableStateOf<Int?>(null) }
    var pageJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var inputText by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<UnifiedComment?>(null) }
    var editTarget by remember { mutableStateOf<UnifiedComment?>(null) }
    var nhDeleteTarget by remember { mutableStateOf<UnifiedComment?>(null) }
    var submitting by remember { mutableStateOf(false) }
    var ehApiUid by remember { mutableStateOf(0L) }
    var ehApiKey by remember { mutableStateOf("") }
    var ehIsEx by remember(ehForceEx) { mutableStateOf(ehForceEx ?: EhCookieStore.isExMode(context)) }

    val authVersion by AuthStateStore.authVersion.collectAsStateWithLifecycle()
    val ehSession by EhCookieStore.session.collectAsStateWithLifecycle()
    val jmProfile by JmNetwork.userProfile.collectAsStateWithLifecycle()
    val nhLogged = remember(authVersion) { AuthStore.hasValidApiKey(context) }
    val nhUserId = remember(authVersion) { Login.getUser()?.id ?: -1 }
    val canPost = remember(sourceId, nhLogged, ehSession, jmProfile) {
        when (sourceId) {
            SourceId.EHENTAI -> ehSession.isLoggedIn
            SourceId.JMCOMIC -> jmProfile.isLoggedIn
            SourceId.NHENTAI -> nhLogged
        }
    }

    BackHandler(enabled = replyTarget != null || editTarget != null) {
        replyTarget = null
        editTarget = null
    }

    fun load(reset: Boolean) {
        if (!reset && (isLoading || isLoadingMore || !hasMore)) return
        if (reset) pageJob?.cancel()
        isLoading = reset
        isLoadingMore = !reset
        failedPage = null
        loadError = null
        val p = if (reset) 1 else page + 1
        pageJob = scope.launch {
            when (sourceId) {
                SourceId.JMCOMIC -> {
                    val res = if (isMyJmComments) JmApiClient.fetchMyComments(context, p)
                    else JmApiClient.fetchComments(context, galleryId, p)
                    coroutineContext.ensureActive()
                    res.onSuccess { list ->
                        loadError = null
                        if (reset) comments.clear()
                        val seen = comments.mapTo(HashSet()) { it.id }
                        list.forEach { if (seen.add(it.id)) comments.add(it) }
                        page = p
                        hasMore = list.size >= 10
                    }.onFailure { err ->
                        val msg = err.message?.takeIf { it.isNotBlank() } ?: resources.getString(R.string.unable_to_connect_to_the_site)
                        if (reset && comments.isEmpty()) loadError = msg
                        else {
                            failedPage = page + 1
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    }
                }
                SourceId.EHENTAI -> {
                    if (ehApiKey.isBlank()) {
                        EhApiClient.fetchGalleryDetail(context, galleryId, token, forceEx = ehForceEx ?: ehIsEx).onSuccess { d ->
                            ehApiUid = d.ehApiUid
                            ehApiKey = d.ehApiKey
                            ehIsEx = d.ehIsEx
                        }
                    }
                    EhApiClient.fetchGalleryComments(context, galleryId, token, ehIsEx).onSuccess { list ->
                        loadError = null
                        comments.clear()
                        comments.addAll(list)
                        hasMore = false
                    }.onFailure { err ->
                        val msg = err.message?.takeIf { it.isNotBlank() } ?: resources.getString(R.string.unable_to_connect_to_the_site)
                        if (comments.isEmpty()) loadError = msg
                        else snackbarHostState.showSnackbar(msg)
                    }
                }
                SourceId.NHENTAI -> {
                    val nhRes = withContext(Dispatchers.IO) {
                        runCatching {
                            val url = String.format(Locale.US, "${Utility.getApiBaseUrl()}galleries/%s/comments?page=%d", galleryId, p)
                            val req = Request.Builder().url(url).build()
                            Global.getClient(context).newCall(req).execute().use { resp ->
                                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                                val items = ArrayList<NhComment>()
                                var numPages = 1
                                JsonReader(InputStreamReader(resp.body.byteStream())).use { reader ->
                                    when (reader.peek()) {
                                        JsonToken.BEGIN_ARRAY -> {
                                            reader.beginArray()
                                            while (reader.hasNext()) items.add(NhComment(reader))
                                            reader.endArray()
                                        }
                                        JsonToken.BEGIN_OBJECT -> {
                                            reader.beginObject()
                                            while (reader.hasNext()) {
                                                when (reader.nextName()) {
                                                    "result" -> if (reader.peek() == JsonToken.BEGIN_ARRAY) {
                                                        reader.beginArray()
                                                        while (reader.hasNext()) items.add(NhComment(reader))
                                                        reader.endArray()
                                                    } else reader.skipValue()
                                                    "num_pages" -> numPages = reader.nextInt().coerceAtLeast(1)
                                                    else -> reader.skipValue()
                                                }
                                            }
                                            reader.endObject()
                                        }
                                        else -> Unit
                                    }
                                }
                                val mapped = items.map { c ->
                                    val timeStr = c.postDate?.let {
                                        DateUtils.getRelativeTimeSpanString(it.time).toString()
                                    }.orEmpty()
                                    UnifiedComment(
                                        id = c.id.toString(),
                                        author = c.username,
                                        avatarUrl = c.avatarUrl?.toString().orEmpty(),
                                        postedTime = timeStr,
                                        content = c.comment,
                                        canEdit = nhUserId > 0 && c.posterId == nhUserId
                                    )
                                }
                                mapped to (p < numPages)
                            }
                        }
                    }
                    nhRes.onSuccess { (list, more) ->
                        loadError = null
                        if (reset) comments.clear()
                        val seen = comments.mapTo(HashSet()) { it.id }
                        list.forEach { if (seen.add(it.id)) comments.add(it) }
                        page = p
                        hasMore = more
                    }.onFailure { err ->
                        val msg = err.message?.takeIf { it.isNotBlank() } ?: resources.getString(R.string.unable_to_connect_to_the_site)
                        if (reset && comments.isEmpty()) loadError = msg
                        else {
                            failedPage = page + 1
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    }
                }
            }
            isLoading = false
            isLoadingMore = false
        }
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            !isLoading && !isLoadingMore && hasMore && failedPage != page + 1 &&
                total > 0 && lastVisible >= total - 4
        }
    }
    LaunchedEffect(shouldLoadMore, page) {
        if (shouldLoadMore) load(reset = false)
    }

    fun submitComment() {
        val text = inputText.trim()
        if (submitting || text.isBlank()) return
        if (sourceId == SourceId.NHENTAI && text.length < 10) {
            scope.launch {
                snackbarHostState.showSnackbar(resources.getString(R.string.minimum_comment_length, 10))
            }
            return
        }
        keyboard?.hide()
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        scope.launch {
            submitting = true
            val res = when {
                sourceId == SourceId.JMCOMIC -> JmApiClient.postComment(context, galleryId, text, replyTarget?.id)
                sourceId == SourceId.EHENTAI && editTarget != null -> EhApiClient.editComment(
                    context, galleryId, token, editTarget!!.id, text, ehIsEx
                )
                sourceId == SourceId.EHENTAI -> EhApiClient.postComment(context, galleryId, token, text, ehIsEx)
                sourceId == SourceId.NHENTAI -> withContext(Dispatchers.IO) {
                    runCatching {
                        val payload = StringWriter().use { sw ->
                            JsonWriter(sw).use { jw -> jw.beginObject().name("body").value(text).endObject() }
                            sw.toString()
                        }
                        val url = String.format(Locale.US, "${Utility.getApiBaseUrl()}galleries/%s/comments", galleryId)
                        val body = payload.toRequestBody("application/json; charset=utf-8".toMediaType())
                        Global.getClient(context).newCall(Request.Builder().url(url).post(body).build()).execute().use { resp ->
                            if (!resp.isSuccessful) error("HTTP ${resp.code}")
                        }
                    }
                }
                else -> Result.failure(IllegalStateException())
            }
            submitting = false
            res.onSuccess {
                inputText = ""
                replyTarget = null
                editTarget = null
                snackbarHostState.showSnackbar(resources.getString(R.string.detail_comment_sent))
                load(reset = true)
            }.onFailure {
                if (it is com.trikoma.app.sources.jm.JmWriteUnconfirmed) load(reset = true)
                snackbarHostState.showSnackbar(it.message ?: resources.getString(R.string.failed))
            }
        }
    }

    LaunchedEffect(sourceId, galleryId, token) { load(reset = true) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (!isMyJmComments && canPost) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                    ) {
                        val activeBanner = replyTarget?.let { "${stringResource(R.string.detail_reply)} @${it.author}" }
                            ?: editTarget?.let { "${stringResource(R.string.edit)} #${it.id}" }
                        AnimatedVisibility(
                            visible = activeBanner != null,
                            enter = expandVertically(NClientMotion.snappySpring()) + fadeIn(),
                            exit = shrinkVertically(NClientMotion.snappySpring()) + fadeOut()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
                                    .padding(horizontal = MdSpacing.md, vertical = 4.dp)
                            ) {
                                Text(
                                    text = activeBanner.orEmpty(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                IconButton(
                                    onClick = {
                                        val wasEdit = editTarget != null
                                        replyTarget = null
                                        editTarget = null
                                        if (wasEdit) inputText = ""
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cancel), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = MdSpacing.md, vertical = MdSpacing.xs)
                        ) {
                            OutlinedTextField(
                                value = inputText,
                                onValueChange = { inputText = it },
                                enabled = !submitting,
                                placeholder = { Text(stringResource(R.string.send_comment)) },
                                maxLines = 4,
                                shape = RoundedCornerShape(20.dp),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(onSend = { submitComment() }),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                enabled = !submitting && inputText.isNotBlank(),
                                onClick = ::submitComment
                            ) {
                                if (submitting) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = stringResource(R.string.send))
                                }
                            }
                        }
                    }
                }
            } else if (!isMyJmComments && onOpenAccountHub != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = MdSpacing.md, vertical = MdSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.login_to_comment),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenAccountHub()
                            },
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(stringResource(R.string.sign_in_now))
                        }
                    }
                }
            }
        }
    ) { padding ->
        val statusTopPad = padding.calculateTopPadding()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(bottom = padding.calculateBottomPadding())
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .appHeaderSurface()
                    .padding(top = statusTopPad, start = 10.dp, end = 10.dp, bottom = 4.dp)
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
                        .weight(1f)
                        .height(42.dp)
                        .liquidGlassSurface(shape = CircleShape, highLegibility = true)
                        .padding(horizontal = 16.dp)
                ) {
                    val base = if (isMyJmComments) stringResource(R.string.jm_my_comments) else title.ifBlank { stringResource(R.string.comments) }
                    Text(
                        text = if (comments.isNotEmpty() && !isMyJmComments) "$base (${comments.size})" else base,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            PullToRefreshBox(
                isRefreshing = isLoading && comments.isNotEmpty(),
                onRefresh = { load(reset = true) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
            when {
                isLoading && comments.isEmpty() -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        CommentsSkeletonList(modifier = Modifier.widthIn(max = 760.dp))
                    }
                }
                loadError != null && comments.isEmpty() -> {
                    EmptyStateView(
                        icon = Icons.Rounded.WifiOff,
                        title = loadError ?: stringResource(R.string.unable_to_connect_to_the_site),
                        actionLabel = stringResource(R.string.retry),
                        onAction = { load(reset = true) }
                    )
                }
                comments.isEmpty() -> {
                    EmptyStateView(
                        icon = Icons.AutoMirrored.Rounded.Comment,
                        title = stringResource(R.string.no_entry_found),
                        actionLabel = stringResource(R.string.action_refresh),
                        onAction = { load(reset = true) }
                    )
                }
                else -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(MdSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(MdSpacing.sm),
                            modifier = Modifier
                                .widthIn(max = 760.dp)
                                .fillMaxSize()
                        ) {
                            items(comments, key = { it.id }, contentType = { "unified_comment" }) { c ->
                                var expanded by remember(c.id) { mutableStateOf(false) }
                                var hasOverflow by remember(c.id) { mutableStateOf(false) }
                                var repliesExpanded by remember(c.id) { mutableStateOf(c.replies.size <= 2) }

                                ElevatedCard(
                                    shape = MaterialTheme.shapes.large,
                                    colors = CardDefaults.elevatedCardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateContentSize(NClientMotion.snappySpring())
                                        .then(if (hasOverflow || expanded) Modifier.clickable { expanded = !expanded } else Modifier)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(MdSpacing.md),
                                        verticalArrangement = Arrangement.spacedBy(MdSpacing.xs)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            if (c.avatarUrl.isNotBlank()) {
                                                val avatarModel: Any = remember(c.avatarUrl, sourceId) {
                                                    when (sourceId) {
                                                        SourceId.EHENTAI -> EhDirectImageModel(c.avatarUrl, ehIsEx)
                                                        SourceId.JMCOMIC -> JmDirectImageModel(c.avatarUrl, "jm_avatar:${c.id}")
                                                        SourceId.NHENTAI -> c.avatarUrl
                                                    }
                                                }
                                                GlideAsyncImage(
                                                    model = avatarModel,
                                                    contentDescription = c.author,
                                                    contentScale = ContentScale.Crop,
                                                    maxSizePx = 128,
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                )
                                            } else {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (c.isUploader) MaterialTheme.colorScheme.primaryContainer
                                                    else MaterialTheme.colorScheme.secondaryContainer,
                                                    modifier = Modifier.size(34.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Person,
                                                        contentDescription = null,
                                                        tint = if (c.isUploader) MaterialTheme.colorScheme.onPrimaryContainer
                                                        else MaterialTheme.colorScheme.onSecondaryContainer,
                                                        modifier = Modifier.padding(7.dp)
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.width(MdSpacing.sm))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = c.author.ifBlank { stringResource(R.string.anonymous_user) },
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (c.isUploader) {
                                                        Surface(
                                                            shape = RoundedCornerShape(4.dp),
                                                            color = MaterialTheme.colorScheme.primaryContainer
                                                        ) {
                                                            Text(
                                                                text = "UP",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                if (c.postedTime.isNotBlank()) {
                                                    Text(
                                                        text = c.postedTime,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }

                                        Text(
                                            text = c.content,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = if (expanded) Int.MAX_VALUE else 6,
                                            overflow = TextOverflow.Ellipsis,
                                            onTextLayout = { layout ->
                                                if (!expanded && layout.hasVisualOverflow) hasOverflow = true
                                            }
                                        )

                                        if (c.replies.isNotEmpty()) {
                                            if (c.replies.size > 2) {
                                                Surface(
                                                    onClick = {
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        repliesExpanded = !repliesExpanded
                                                    },
                                                    shape = RoundedCornerShape(50),
                                                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                                    ) {
                                                        Text(
                                                            text = stringResource(R.string.detail_replies_count, c.replies.size),
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                        Icon(
                                                            imageVector = if (repliesExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            AnimatedVisibility(
                                                visible = repliesExpanded,
                                                enter = expandVertically(NClientMotion.snappySpring()) + fadeIn(NClientMotion.quickTween()),
                                                exit = shrinkVertically(NClientMotion.snappySpring()) + fadeOut(NClientMotion.quickTween())
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(
                                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                                        modifier = Modifier.padding(10.dp)
                                                    ) {
                                                        c.replies.forEach { r ->
                                                            Text(
                                                                text = "${r.author}: ${r.content}",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        val hasActions = (sourceId == SourceId.JMCOMIC && !isMyJmComments && canPost) ||
                                            (sourceId == SourceId.EHENTAI && ehApiKey.isNotBlank() && !c.isUploader) ||
                                            (sourceId == SourceId.EHENTAI && c.canEdit) ||
                                            (sourceId == SourceId.NHENTAI && c.canEdit)
                                        if (hasActions) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                if (sourceId == SourceId.JMCOMIC && !isMyJmComments && canPost) {
                                                    TextButton(
                                                        onClick = {
                                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            replyTarget = c
                                                            editTarget = null
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                                    ) {
                                                        Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = null, modifier = Modifier.size(15.dp))
                                                        Spacer(Modifier.width(3.dp))
                                                        Text(stringResource(R.string.detail_reply), style = MaterialTheme.typography.labelMedium)
                                                    }
                                                }
                                                if (sourceId == SourceId.EHENTAI && ehApiKey.isNotBlank() && !c.isUploader) {
                                                    c.score?.let { sc ->
                                                        Text("$sc", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }
                                                    IconButton(
                                                        modifier = Modifier.size(36.dp),
                                                        onClick = {
                                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            scope.launch {
                                                                EhApiClient.voteComment(context, galleryId, token, ehApiUid, ehApiKey, c.id, 1, ehIsEx)
                                                                    .onSuccess { load(reset = true) }
                                                                    .onFailure { snackbarHostState.showSnackbar(it.message ?: resources.getString(R.string.failed)) }
                                                            }
                                                        }
                                                    ) { Icon(Icons.Rounded.ThumbUp, contentDescription = "Upvote", modifier = Modifier.size(16.dp)) }
                                                    IconButton(
                                                        modifier = Modifier.size(36.dp),
                                                        onClick = {
                                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            scope.launch {
                                                                EhApiClient.voteComment(context, galleryId, token, ehApiUid, ehApiKey, c.id, -1, ehIsEx)
                                                                    .onSuccess { load(reset = true) }
                                                                    .onFailure { snackbarHostState.showSnackbar(it.message ?: resources.getString(R.string.failed)) }
                                                            }
                                                        }
                                                    ) { Icon(Icons.Rounded.ThumbDown, contentDescription = "Downvote", modifier = Modifier.size(16.dp)) }
                                                }
                                                if (sourceId == SourceId.EHENTAI && c.canEdit) {
                                                    TextButton(
                                                        onClick = {
                                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            editTarget = c
                                                            replyTarget = null
                                                            inputText = c.content
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                                        Spacer(Modifier.width(3.dp))
                                                        Text(stringResource(R.string.edit), style = MaterialTheme.typography.labelMedium)
                                                    }
                                                }
                                                if (sourceId == SourceId.NHENTAI && c.canEdit) {
                                                    TextButton(
                                                        onClick = {
                                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            nhDeleteTarget = c
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(15.dp))
                                                        Spacer(Modifier.width(3.dp))
                                                        Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (isLoadingMore) {
                                item(key = "load_more_comments_spinner") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = MdSpacing.md),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        ExpressiveLoadingIndicator(size = 32.dp)
                                    }
                                }
                            } else if (hasMore) {
                                item(key = "load_more_comments") {
                                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                        TextButton(onClick = { load(reset = false) }) {
                                            Text(stringResource(if (failedPage != null) R.string.retry else R.string.detail_load_more))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }

    nhDeleteTarget?.let { target ->
        Md3ConfirmDialog(
            title = stringResource(R.string.delete),
            message = stringResource(R.string.are_you_sure),
            icon = Icons.Rounded.DeleteOutline,
            confirmText = stringResource(R.string.delete),
            isDestructive = true,
            onConfirm = {
                nhDeleteTarget = null
                scope.launch {
                    val deleted = withContext(Dispatchers.IO) {
                        runCatching {
                            val url = String.format(Locale.US, "${Utility.getApiBaseUrl()}comments/%s", target.id)
                            Global.getClient(context).newCall(Request.Builder().url(url).delete().build()).execute().use { resp ->
                                resp.isSuccessful
                            }
                        }.getOrDefault(false)
                    }
                    if (deleted) {
                        comments.remove(target)
                    } else {
                        snackbarHostState.showSnackbar(resources.getString(R.string.failed))
                    }
                }
            },
            onDismiss = { nhDeleteTarget = null }
        )
    }
}
