package com.maxwai.nclientv3.ui.tags

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Alignment
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import com.maxwai.nclientv3.ui.components.Md3ConfirmDialog
import com.maxwai.nclientv3.ui.components.Md3InputDialog
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maxwai.nclientv3.R
import com.maxwai.nclientv3.api.components.Tag
import com.maxwai.nclientv3.api.enums.TagStatus
import com.maxwai.nclientv3.api.enums.TagType
import com.maxwai.nclientv3.async.database.Queries
import com.maxwai.nclientv3.settings.Global
import com.maxwai.nclientv3.settings.Login
import com.maxwai.nclientv3.settings.TagV2
import com.maxwai.nclientv3.ui.components.EmptyStateView
import com.maxwai.nclientv3.ui.components.WithTooltip
import com.maxwai.nclientv3.ui.theme.MdSpacing
import com.maxwai.nclientv3.utility.Utility
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.Locale

private data class TagFilterTab(
    val titleRes: Int,
    val type: TagType?,
    val isOnlineBlacklist: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagFilterScreen(
    initialTabIndex: Int = 0,
    showBackButton: Boolean = true,
    onBack: () -> Unit,
    onOpenApiKey: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val authVersion by com.maxwai.nclientv3.settings.AuthStateStore.authVersion.collectAsState()
    val isLogged = remember(authVersion) { Login.isLogged(context) }
    val tabs = remember(isLogged) {
        buildList {
            add(TagFilterTab(R.string.applied_filters, null, false))
            if (isLogged) add(TagFilterTab(R.string.online_tags, null, true))
            add(TagFilterTab(R.string.tags, TagType.TAG))
            add(TagFilterTab(R.string.artists, TagType.ARTIST))
            add(TagFilterTab(R.string.characters, TagType.CHARACTER))
            add(TagFilterTab(R.string.parodies, TagType.PARODY))
            add(TagFilterTab(R.string.groups, TagType.GROUP))
            add(TagFilterTab(R.string.categories, TagType.CATEGORY))
            add(TagFilterTab(R.string.languages, TagType.LANGUAGE))
        }
    }

    val pagerState = rememberPagerState(
        initialPage = initialTabIndex.coerceIn(0, (tabs.size - 1).coerceAtLeast(0)),
        pageCount = { tabs.size }
    )

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var sortByName by rememberSaveable { mutableStateOf(TagV2.isSortedByName()) }
    var minCount by rememberSaveable { mutableIntStateOf(TagV2.getMinCount()) }
    var showMinCountDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.manage_tags), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                        }
                    }
                },
                actions = {
                    WithTooltip(stringResource(if (sortByName) R.string.sort_by_count else R.string.sort_by_name)) {
                        IconButton(onClick = {
                            sortByName = TagV2.updateSortByName(context)
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = null)
                        }
                    }
                    WithTooltip(stringResource(R.string.set_minimum_count)) {
                        IconButton(onClick = { showMinCountDialog = true }) {
                            Icon(Icons.Rounded.Tune, contentDescription = stringResource(R.string.set_minimum_count))
                        }
                    }
                    WithTooltip(stringResource(R.string.reset)) {
                        IconButton(onClick = { showResetDialog = true }) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = stringResource(R.string.reset))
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
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PrimaryScrollableTabRow(
                selectedTabIndex = pagerState.currentPage,
                edgePadding = MdSpacing.sm
            ) {
                tabs.forEachIndexed { idx, tab ->
                    Tab(
                        selected = pagerState.currentPage == idx,
                        onClick = { scope.launch { pagerState.animateScrollToPage(idx) } },
                        text = { Text(stringResource(tab.titleRes)) }
                    )
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .padding(horizontal = MdSpacing.md, vertical = MdSpacing.sm),
                placeholder = { Text(stringResource(R.string.search)) },
                singleLine = true,
                shape = MaterialTheme.shapes.extraLarge,
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cancel))
                        }
                    }
                }
            )

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
            ) { pageIndex ->
                val tab = tabs.getOrNull(pageIndex) ?: return@HorizontalPager
                TagFilterPage(
                    tab = tab,
                    isActivePage = pagerState.currentPage == pageIndex,
                    searchQuery = searchQuery,
                    sortByName = sortByName,
                    minCount = minCount,
                    reloadNonce = reloadNonce,
                    onTagUpdated = { reloadNonce++ },
                    onOpenApiKey = onOpenApiKey,
                    onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                )
            }
        }
    }

    if (showMinCountDialog) {
        Md3InputDialog(
            title = stringResource(R.string.set_minimum_count),
            initialValue = minCount.toString(),
            label = stringResource(R.string.set_minimum_count),
            icon = Icons.Rounded.Tune,
            keyboardType = KeyboardType.Number,
            onConfirm = { text ->
                val value = text.filter { it.isDigit() }.toIntOrNull()?.coerceAtLeast(0) ?: 0
                minCount = value
                TagV2.updateMinCount(context, value)
                showMinCountDialog = false
            },
            onDismiss = { showMinCountDialog = false }
        )
    }

    if (showResetDialog) {
        Md3ConfirmDialog(
            title = stringResource(R.string.reset),
            message = stringResource(R.string.are_you_sure),
            icon = Icons.Rounded.DeleteSweep,
            isDestructive = true,
            confirmText = stringResource(R.string.yes),
            dismissText = stringResource(R.string.no),
            onConfirm = {
                showResetDialog = false
                scope.launch(Dispatchers.IO) {
                    Queries.TagTable.resetAllStatus()
                    withContext(Dispatchers.Main) { reloadNonce++ }
                }
            },
            onDismiss = { showResetDialog = false }
        )
    }
}

@Composable
private fun TagFilterPage(
    tab: TagFilterTab,
    isActivePage: Boolean,
    searchQuery: String,
    sortByName: Boolean,
    minCount: Int,
    reloadNonce: Int,
    onTagUpdated: () -> Unit,
    onOpenApiKey: (() -> Unit)?,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val tags = remember { mutableStateListOf<Tag>() }
    val inFlightOnlineIds = remember { androidx.compose.runtime.mutableStateMapOf<Int, Boolean>() }
    var isLoading by remember { mutableStateOf(true) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var hasMore by remember { mutableStateOf(true) }
    var localVersion by remember { mutableIntStateOf(0) }
    var requestGen by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    var hasLoadedOnce by remember { mutableStateOf(false) }
    val pageSize = 100

    // Only query active visible tab immediately so typing doesn't launch 3 parallel 40k-row SQLite LIKE scans
    LaunchedEffect(tab, isActivePage, searchQuery, sortByName, minCount, reloadNonce) {
        if (!isActivePage && hasLoadedOnce) return@LaunchedEffect
        if (!isActivePage) kotlinx.coroutines.delay(250)
        else kotlinx.coroutines.delay(160)
        val gen = ++requestGen
        isLoading = true
        isLoadingMore = false
        hasMore = true
        val loaded = withContext(Dispatchers.IO) {
            Queries.TagTable.getFilterPage(
                searchQuery.lowercase(Locale.US),
                tab.type,
                tab.isOnlineBlacklist,
                sortByName,
                pageSize,
                0
            )
        }
        if (gen != requestGen) return@LaunchedEffect
        tags.clear()
        tags.addAll(loaded)
        hasMore = loaded.size >= pageSize
        isLoading = false
        hasLoadedOnce = true
    }

    val shouldLoadMore by remember {
        androidx.compose.runtime.derivedStateOf {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            hasMore && !isLoading && !isLoadingMore && total > 0 && lastVisible >= total - 15
        }
    }

    LaunchedEffect(shouldLoadMore, tags.size, isLoading, isLoadingMore) {
        if (!shouldLoadMore) return@LaunchedEffect
        val gen = requestGen
        isLoadingMore = true
        val offset = tags.size
        val nextChunk = withContext(Dispatchers.IO) {
            Queries.TagTable.getFilterPage(
                searchQuery.lowercase(Locale.US),
                tab.type,
                tab.isOnlineBlacklist,
                sortByName,
                pageSize,
                offset
            )
        }
        if (gen != requestGen) return@LaunchedEffect
        if (nextChunk.isNotEmpty()) {
            tags.addAll(nextChunk)
        }
        hasMore = nextChunk.size >= pageSize
        isLoadingMore = false
    }

    fun toggleTag(tag: Tag) {
        if (tab.isOnlineBlacklist) {
            if (inFlightOnlineIds[tag.id] == true) return
            if (!Login.isLogged(context)) {
                onOpenApiKey?.invoke()
                return
            }
            inFlightOnlineIds[tag.id] = true
            scope.launch(Dispatchers.IO) {
                val url = "${Utility.getApiBaseUrl()}blacklist"
                val alreadyBlacklisted = Login.isOnlineTags(tag)
                val json = if (alreadyBlacklisted) {
                    "{\"added\":[],\"removed\":[${tag.id}]}"
                } else {
                    "{\"added\":[${tag.id}],\"removed\":[]}"
                }
                val req = Request.Builder()
                    .url(url)
                    .post(json.toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .build()
                try {
                    Global.getClient(context).newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            if (alreadyBlacklisted) Login.removeOnlineTag(tag) else Login.addOnlineTag(tag)
                            withContext(Dispatchers.Main) {
                                inFlightOnlineIds.remove(tag.id)
                                onTagUpdated()
                            }
                        } else {
                            withContext(Dispatchers.Main) {
                                inFlightOnlineIds.remove(tag.id)
                                onShowMessage(context.getString(R.string.online_blacklist_add_error))
                            }
                        }
                    }
                } catch (_: Exception) {
                    withContext(Dispatchers.Main) {
                        inFlightOnlineIds.remove(tag.id)
                        onShowMessage(context.getString(R.string.online_blacklist_add_error))
                    }
                }
            }
            return
        }

        val next = when (tag.status) {
            TagStatus.DEFAULT -> TagStatus.ACCEPTED
            TagStatus.ACCEPTED -> TagStatus.AVOIDED
            TagStatus.AVOIDED -> TagStatus.DEFAULT
        }
        scope.launch {
            if (next != TagStatus.DEFAULT && tag.status == TagStatus.DEFAULT) {
                val reached = withContext(Dispatchers.IO) { TagV2.maxTagReached() }
                if (reached) {
                    onShowMessage(context.getString(R.string.tags_max_reached, TagV2.MAXTAGS))
                    return@launch
                }
            }
            tag.status = next
            localVersion++
            withContext(Dispatchers.IO) {
                Queries.TagTable.updateTag(tag)
            }
            if (tab.type == null && next == TagStatus.DEFAULT) {
                onTagUpdated()
            }
        }
    }

    if (isLoading && tags.isEmpty()) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    } else if (tags.isEmpty()) {
        EmptyStateView(
            icon = Icons.Rounded.FilterList,
            title = stringResource(R.string.no_entry_found)
        )
    } else {
        // Trigger recomposition when localVersion increments
        @Suppress("UNUSED_EXPRESSION")
        localVersion
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = MdSpacing.xl * 2)
        ) {
            items(
                items = tags,
                key = { "${it.type.id}_${it.id}_${it.name}" },
                contentType = { "tag_row" }
            ) { tag ->
                val (statusIcon, statusTint, statusLabel) = when (tag.status) {
                    TagStatus.ACCEPTED -> Triple(Icons.Rounded.CheckCircle, MaterialTheme.colorScheme.primary, "+")
                    TagStatus.AVOIDED -> Triple(Icons.Rounded.Block, MaterialTheme.colorScheme.error, "-")
                    TagStatus.DEFAULT -> Triple(Icons.Rounded.RadioButtonUnchecked, MaterialTheme.colorScheme.onSurfaceVariant, "")
                }
                ListItem(
                    headlineContent = {
                        Text(
                            text = tag.name,
                            fontWeight = if (tag.status != TagStatus.DEFAULT) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    supportingContent = {
                        Row(horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm)) {
                            Text(tag.type.single.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelSmall)
                            if (tag.count > 0) {
                                Text("(${tag.count})", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    },
                    leadingContent = {
                        Icon(statusIcon, contentDescription = null, tint = statusTint)
                    },
                    trailingContent = {
                        if (statusLabel.isNotEmpty()) {
                            AssistChip(onClick = { toggleTag(tag) }, label = { Text(statusLabel) })
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }
                    },
                    modifier = Modifier.clickable { toggleTag(tag) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            }
        }
    }
}
