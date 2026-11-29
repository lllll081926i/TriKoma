package com.maxwai.nclientv3.ui.comments

import android.text.format.DateFormat
import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maxwai.nclientv3.R
import com.maxwai.nclientv3.api.comments.Comment
import com.maxwai.nclientv3.settings.Global
import com.maxwai.nclientv3.settings.Login
import com.maxwai.nclientv3.ui.components.EmptyStateView
import com.maxwai.nclientv3.ui.components.GlideAsyncImage
import com.maxwai.nclientv3.ui.theme.MdSpacing
import com.maxwai.nclientv3.utility.LogUtility
import com.maxwai.nclientv3.utility.Utility
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.InputStreamReader
import java.io.StringWriter
import java.util.Locale

private const val MIN_COMMENT_LENGTH = 10

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentScreen(
    galleryId: Int,
    showBackButton: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val comments = remember { mutableStateListOf<Comment>() }
    var isLoading by remember { mutableStateOf(true) }
    var commentDraft by remember { mutableStateOf("") }
    val dateFormat = remember(context) { DateFormat.getDateFormat(context) }
    val currentUserId = remember {
        if (Login.isLogged() && Login.getUser() != null) Login.getUser().id else -1
    }

    suspend fun fetchComments() {
        isLoading = true
        val fetched = withContext(Dispatchers.IO) {
            val result = ArrayList<Comment>()
            val url = String.format(Locale.US, "${Utility.getApiBaseUrl()}galleries/%d/comments", galleryId)
            try {
                Global.getClient(context).newCall(Request.Builder().url(url).build()).execute().use { resp ->
                    val body = resp.body
                    if (resp.isSuccessful && body != null) {
                        JsonReader(InputStreamReader(body.byteStream())).use { reader ->
                            when (reader.peek()) {
                                JsonToken.BEGIN_ARRAY -> {
                                    reader.beginArray()
                                    while (reader.hasNext()) {
                                        result.add(Comment(reader))
                                    }
                                    reader.endArray()
                                }
                                JsonToken.BEGIN_OBJECT -> {
                                    // 2026-05-21 新版 v2 分页结构: { "result": [...], "num_pages": N, "per_page": 50, "total": T }
                                    reader.beginObject()
                                    while (reader.hasNext()) {
                                        if (reader.nextName() == "result" && reader.peek() == JsonToken.BEGIN_ARRAY) {
                                            reader.beginArray()
                                            while (reader.hasNext()) {
                                                result.add(Comment(reader))
                                            }
                                            reader.endArray()
                                        } else {
                                            reader.skipValue()
                                        }
                                    }
                                    reader.endObject()
                                }
                                else -> Unit
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                LogUtility.w("Error getting comments", e)
            }
            result
        }
        comments.clear()
        comments.addAll(fetched)
        isLoading = false
    }

    LaunchedEffect(galleryId) {
        fetchComments()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.comments)) },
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
            if (Login.isLogged()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = MdSpacing.md, vertical = MdSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs)
                    ) {
                        OutlinedTextField(
                            value = commentDraft,
                            onValueChange = { commentDraft = it },
                            enabled = false,
                            placeholder = { Text(stringResource(R.string.comment_deactivated)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            enabled = false,
                            onClick = {
                                if (commentDraft.length < MIN_COMMENT_LENGTH) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            context.getString(R.string.minimum_comment_length, MIN_COMMENT_LENGTH)
                                        )
                                    }
                                    return@IconButton
                                }
                                val payload = StringWriter().use { sw ->
                                    JsonWriter(sw).use { jw ->
                                        jw.beginObject().name("body").value(commentDraft).endObject()
                                    }
                                    sw.toString()
                                }
                                commentDraft = ""
                                scope.launch(Dispatchers.IO) {
                                    val url = String.format(Locale.US, "${Utility.getApiBaseUrl()}galleries/%d/comments", galleryId)
                                    val body = payload.toRequestBody("application/json".toMediaType())
                                    Global.getClient(context).newCall(Request.Builder().url(url).post(body).build()).execute().use { resp ->
                                        resp.body?.charStream()?.let { stream ->
                                            val added = Comment(JsonReader(stream))
                                            withContext(Dispatchers.Main) { comments.add(0, added) }
                                        }
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = stringResource(R.string.send))
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = isLoading,
            onRefresh = { scope.launch { fetchComments() } },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!isLoading && comments.isEmpty()) {
                EmptyStateView(
                    title = stringResource(R.string.no_entry_found),
                    icon = Icons.AutoMirrored.Rounded.Comment
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                LazyColumn(
                    contentPadding = PaddingValues(MdSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(MdSpacing.sm),
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                ) {
                    itemsIndexed(
                        items = comments,
                        key = { index, item -> "${item.id}_$index" },
                        contentType = { _, _ -> "comment_card" }
                    ) { _, comment ->
                        var expanded by remember(comment.id) { mutableStateOf(false) }
                        ElevatedCard(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize()
                                .clickable { expanded = !expanded }
                        ) {
                            Column(
                                modifier = Modifier.padding(MdSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(MdSpacing.xs)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (comment.avatarUrl != null && Global.getDownloadPolicy() == Global.DataUsageType.FULL) {
                                        GlideAsyncImage(
                                            model = comment.avatarUrl,
                                            contentDescription = comment.username,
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
                                        val postDateText = comment.postDate?.let { dateFormat.format(it).toString() }.orEmpty()
                                        if (postDateText.isNotEmpty()) {
                                            Text(
                                                text = postDateText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (comment.posterId == currentUserId && currentUserId != -1) {
                                        IconButton(onClick = {
                                            scope.launch(Dispatchers.IO) {
                                                val url = String.format(Locale.US, "${Utility.getApiBaseUrl()}comments/%d", comment.id)
                                                Global.getClient(context).newCall(Request.Builder().url(url).delete().build()).execute().use { resp ->
                                                    if (resp.body?.string()?.contains("true") == true) {
                                                        withContext(Dispatchers.Main) { comments.remove(comment) }
                                                    }
                                                }
                                            }
                                        }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.delete))
                                        }
                                    }
                                }
                                Text(
                                    text = comment.comment.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = if (expanded) 100 else 6,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                }
            }
        }
    }
}
