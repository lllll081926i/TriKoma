package com.maxwai.nclientv3.ui.comments

import android.text.format.DateFormat
import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import androidx.compose.animation.animateContentSize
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maxwai.nclientv3.R
import com.maxwai.nclientv3.api.comments.Comment
import com.maxwai.nclientv3.settings.AuthStateStore
import com.maxwai.nclientv3.settings.AuthStore
import com.maxwai.nclientv3.settings.Global
import com.maxwai.nclientv3.settings.Login
import com.maxwai.nclientv3.ui.components.EmptyStateView
import com.maxwai.nclientv3.ui.components.GlideAsyncImage
import com.maxwai.nclientv3.ui.components.Md3ConfirmDialog
import com.maxwai.nclientv3.ui.theme.MdSpacing
import com.maxwai.nclientv3.utility.LogUtility
import com.maxwai.nclientv3.utility.Utility
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.InputStreamReader
import java.io.StringWriter
import java.util.Locale

private const val MIN_COMMENT_LENGTH = 10

private data class CommentsPageResult(
    val items: List<Comment>,
    val numPages: Int,
    val total: Int,
    val error: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentScreen(
    galleryId: Int,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onOpenApiKey: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    val comments = remember { mutableStateListOf<Comment>() }
    var isLoading by remember { mutableStateOf(true) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var currentPage by remember { mutableIntStateOf(1) }
    var totalPages by remember { mutableIntStateOf(1) }
    var totalCount by remember { mutableIntStateOf(0) }
    var loadError by remember { mutableStateOf<String?>(null) }

    var commentDraft by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Comment?>(null) }

    val dateFormat = remember(context) { DateFormat.getDateFormat(context) }
    val timeFormat = remember(context) { DateFormat.getTimeFormat(context) }
    val authVersion by AuthStateStore.authVersion.collectAsState()
    val canPost = remember(authVersion) { AuthStore.hasValidApiKey(appContext) || Login.isLogged(appContext) }
    val currentUserId = remember(authVersion) { Login.getUser()?.id ?: -1 }
    var fetchGen by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    val activeFetchCall = remember { java.util.concurrent.atomic.AtomicReference<okhttp3.Call?>(null) }

    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            activeFetchCall.getAndSet(null)?.cancel()
        }
    }

    suspend fun fetchCommentsPage(page: Int, reset: Boolean) {
        if (reset) {
            activeFetchCall.getAndSet(null)?.cancel()
            isLoading = true
            isLoadingMore = false
            loadError = null
        } else {
            if (isLoading || isLoadingMore || page > totalPages) return
            isLoadingMore = true
        }
        val gen = ++fetchGen
        val result = withContext(Dispatchers.IO) {
            val items = ArrayList<Comment>()
            var parsedPages = 1
            var parsedTotal = -1
            val url = String.format(Locale.US, "${Utility.getApiBaseUrl()}galleries/%d/comments?page=%d", galleryId, page)
            val call = Global.getClient(appContext).newCall(Request.Builder().url(url).build())
            activeFetchCall.set(call)
            try {
                call.execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@withContext CommentsPageResult(
                            items = emptyList(),
                            numPages = 1,
                            total = 0,
                            error = appContext.getString(R.string.unable_to_connect_to_the_site)
                        )
                    }
                    val body = resp.body
                    JsonReader(InputStreamReader(body.byteStream())).use { reader ->
                        when (reader.peek()) {
                            JsonToken.BEGIN_ARRAY -> {
                                reader.beginArray()
                                while (reader.hasNext()) {
                                    items.add(Comment(reader))
                                }
                                reader.endArray()
                                parsedTotal = items.size
                            }
                            JsonToken.BEGIN_OBJECT -> {
                                reader.beginObject()
                                while (reader.hasNext()) {
                                    when (reader.nextName()) {
                                        "result" -> {
                                            if (reader.peek() == JsonToken.BEGIN_ARRAY) {
                                                reader.beginArray()
                                                while (reader.hasNext()) {
                                                    items.add(Comment(reader))
                                                }
                                                reader.endArray()
                                            } else {
                                                reader.skipValue()
                                            }
                                        }
                                        "num_pages" -> parsedPages = reader.nextInt().coerceAtLeast(1)
                                        "total" -> parsedTotal = reader.nextInt().coerceAtLeast(0)
                                        else -> reader.skipValue()
                                    }
                                }
                                reader.endObject()
                            }
                            else -> Unit
                        }
                    }
                    CommentsPageResult(
                        items = items,
                        numPages = parsedPages,
                        total = if (parsedTotal >= 0) parsedTotal else items.size
                    )
                }
            } catch (e: Exception) {
                LogUtility.w("Error getting comments", e)
                CommentsPageResult(
                    items = emptyList(),
                    numPages = 1,
                    total = 0,
                    error = appContext.getString(R.string.unable_to_connect_to_the_site)
                )
            } finally {
                activeFetchCall.compareAndSet(call, null)
            }
        }

        if (gen != fetchGen) return
        if (result.error != null) {
            if (reset && comments.isEmpty()) {
                loadError = result.error
            } else {
                snackbarHostState.showSnackbar(result.error)
            }
        } else {
            loadError = null
            if (reset) {
                comments.clear()
                comments.addAll(result.items)
            } else {
                val existingIds = comments.mapTo(HashSet(comments.size)) { it.id }
                comments.addAll(result.items.filter { it.id !in existingIds })
            }
            currentPage = page
            totalPages = result.numPages
            totalCount = result.total.coerceAtLeast(comments.size)
        }
        isLoading = false
        isLoadingMore = false
    }

    fun submitComment() {
        val text = commentDraft.trim()
        if (isSending) return
        if (text.length < MIN_COMMENT_LENGTH) {
            scope.launch {
                snackbarHostState.showSnackbar(
                    context.getString(R.string.minimum_comment_length, MIN_COMMENT_LENGTH)
                )
            }
            return
        }
        keyboardController?.hide()
        isSending = true
        scope.launch {
            val outcome = withContext(Dispatchers.IO) {
                try {
                    val payload = StringWriter().use { sw ->
                        JsonWriter(sw).use { jw ->
                            jw.beginObject().name("body").value(text).endObject()
                        }
                        sw.toString()
                    }
                    val url = String.format(Locale.US, "${Utility.getApiBaseUrl()}galleries/%d/comments", galleryId)
                    val body = payload.toRequestBody("application/json; charset=utf-8".toMediaType())
                    Global.getClient(appContext).newCall(Request.Builder().url(url).post(body).build()).execute().use { resp ->
                        val raw = resp.body.string()
                        if (resp.isSuccessful) {
                            val parsed = runCatching {
                                Comment(JsonReader(java.io.StringReader(raw)))
                            }.getOrNull()
                            Result.success(parsed)
                        } else {
                            val errMsg = runCatching {
                                JSONObject(raw).optString("error", "").takeIf { it.isNotBlank() }
                            }.getOrNull() ?: appContext.getString(R.string.failed)
                            Result.failure(IllegalStateException(errMsg))
                        }
                    }
                } catch (e: Exception) {
                    LogUtility.w("Failed posting comment", e)
                    Result.failure(IllegalStateException(appContext.getString(R.string.unable_to_connect_to_the_site)))
                }
            }
            isSending = false
            outcome.onSuccess { added ->
                commentDraft = ""
                if (added != null && added.id > 0) {
                    comments.add(0, added)
                    totalCount = (totalCount + 1).coerceAtLeast(comments.size)
                } else {
                    fetchCommentsPage(1, reset = true)
                }
            }.onFailure { err ->
                snackbarHostState.showSnackbar(err.message ?: context.getString(R.string.failed))
            }
        }
    }

    LaunchedEffect(galleryId) {
        fetchCommentsPage(1, reset = true)
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            !isLoading && !isLoadingMore && currentPage < totalPages && total > 0 && lastVisible >= total - 5
        }
    }
    LaunchedEffect(shouldLoadMore, currentPage, totalPages) {
        if (shouldLoadMore) {
            fetchCommentsPage(currentPage + 1, reset = false)
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = {
                    val base = stringResource(R.string.comments)
                    Text(if (totalCount > 0) "$base ($totalCount)" else base)
                },
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.prev))
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (canPost) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(horizontal = MdSpacing.md, vertical = MdSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs)
                    ) {
                        val trimmedLen = commentDraft.trim().length
                        OutlinedTextField(
                            value = commentDraft,
                            onValueChange = { commentDraft = it },
                            enabled = !isSending,
                            placeholder = { Text(stringResource(R.string.minimum_comment_length, MIN_COMMENT_LENGTH)) },
                            supportingText = if (trimmedLen in 1 until MIN_COMMENT_LENGTH) ({
                                Text("$trimmedLen / $MIN_COMMENT_LENGTH")
                            }) else null,
                            maxLines = 4,
                            shape = RoundedCornerShape(20.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { submitComment() }),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            enabled = !isSending && trimmedLen >= MIN_COMMENT_LENGTH,
                            onClick = ::submitComment
                        ) {
                            if (isSending) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = stringResource(R.string.send))
                            }
                        }
                    }
                }
            } else if (onOpenApiKey != null) {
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
                        androidx.compose.material3.FilledTonalButton(
                            onClick = onOpenApiKey,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(stringResource(R.string.sign_in_now))
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = isLoading && comments.isNotEmpty(),
            onRefresh = { scope.launch { fetchCommentsPage(1, reset = true) } },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                isLoading && comments.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                loadError != null && comments.isEmpty() -> {
                    EmptyStateView(
                        title = loadError ?: stringResource(R.string.unable_to_connect_to_the_site),
                        icon = Icons.Rounded.ErrorOutline,
                        actionLabel = stringResource(R.string.retry),
                        onAction = { scope.launch { fetchCommentsPage(1, reset = true) } }
                    )
                }
                comments.isEmpty() -> {
                    EmptyStateView(
                        title = stringResource(R.string.no_entry_found),
                        icon = Icons.AutoMirrored.Rounded.Comment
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
                            items(
                                items = comments,
                                key = { item -> if (item.id > 0) item.id else item.hashCode() },
                                contentType = { "comment_card" }
                            ) { comment ->
                                var expanded by remember(comment.id) { mutableStateOf(false) }
                                var hasOverflow by remember(comment.id) { mutableStateOf(false) }
                                ElevatedCard(
                                    shape = MaterialTheme.shapes.large,
                                    colors = CardDefaults.elevatedCardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateContentSize()
                                        .then(
                                            if (hasOverflow || expanded) {
                                                Modifier.clickable { expanded = !expanded }
                                            } else Modifier
                                        )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(MdSpacing.md),
                                        verticalArrangement = Arrangement.spacedBy(MdSpacing.xs)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            if (comment.avatarUrl != null && Global.getDownloadPolicy() != Global.DataUsageType.NONE) {
                                                GlideAsyncImage(
                                                    model = comment.avatarUrl,
                                                    contentDescription = comment.username,
                                                    maxSizePx = 128,
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .clip(CircleShape)
                                                )
                                            } else {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Person,
                                                        contentDescription = null,
                                                        modifier = Modifier.padding(6.dp)
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.width(MdSpacing.sm))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = comment.username ?: "Anonymous",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                                )
                                                val postDateText = remember(comment.postDate) {
                                                    comment.postDate?.let {
                                                        "${dateFormat.format(it)} ${timeFormat.format(it)}"
                                                    }.orEmpty()
                                                }
                                                if (postDateText.isNotEmpty()) {
                                                    Text(
                                                        text = postDateText,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            if (comment.posterId == currentUserId && currentUserId != -1) {
                                                IconButton(onClick = { deleteTarget = comment }) {
                                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.delete))
                                                }
                                            }
                                        }
                                        Text(
                                            text = comment.comment.orEmpty(),
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = if (expanded) Int.MAX_VALUE else 6,
                                            overflow = TextOverflow.Ellipsis,
                                            onTextLayout = { layout ->
                                                if (!expanded && layout.hasVisualOverflow) {
                                                    hasOverflow = true
                                                }
                                            }
                                        )
                                    }
                                }
                            }

                            if (isLoadingMore) {
                                item(key = "comments_loading_more") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = MdSpacing.md),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    deleteTarget?.let { target ->
        Md3ConfirmDialog(
            title = stringResource(R.string.delete),
            message = stringResource(R.string.are_you_sure),
            icon = Icons.Rounded.DeleteOutline,
            confirmText = stringResource(R.string.delete),
            isDestructive = true,
            onConfirm = {
                deleteTarget = null
                scope.launch {
                    val deleted = withContext(Dispatchers.IO) {
                        try {
                            val url = String.format(Locale.US, "${Utility.getApiBaseUrl()}comments/%d", target.id)
                            Global.getClient(appContext).newCall(Request.Builder().url(url).delete().build()).execute().use { resp ->
                                resp.isSuccessful && (resp.code == 204 || resp.body.string().contains("true"))
                            }
                        } catch (e: Exception) {
                            LogUtility.w("Delete comment failed", e)
                            false
                        }
                    }
                    if (deleted) {
                        comments.remove(target)
                        totalCount = (totalCount - 1).coerceAtLeast(comments.size)
                    } else {
                        snackbarHostState.showSnackbar(context.getString(R.string.failed))
                    }
                }
            },
            onDismiss = { deleteTarget = null }
        )
    }
}
