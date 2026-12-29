package com.trikoma.app.ui.tags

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
import com.trikoma.app.ui.components.Md3ConfirmDialog
import com.trikoma.app.ui.components.Md3InputDialog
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
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.trikoma.app.R
import com.trikoma.app.api.components.Tag
import com.trikoma.app.api.enums.TagStatus
import com.trikoma.app.api.enums.TagType
import com.trikoma.app.async.database.Queries
import com.trikoma.app.settings.Global
import com.trikoma.app.settings.Login
import com.trikoma.app.settings.TagV2
import com.trikoma.app.ui.components.EmptyStateView
import com.trikoma.app.ui.components.WithTooltip
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import com.trikoma.app.ui.components.LiquidGlassIconButton
import com.trikoma.app.ui.components.LiquidGlassSearchCapsule
import com.trikoma.app.ui.theme.liquidGlassSurface
import com.trikoma.app.ui.theme.appHeaderSurface
import com.trikoma.app.ui.theme.ExpressiveWavyProgressBar
import com.trikoma.app.ui.theme.MdSpacing
import com.trikoma.app.utility.Utility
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

    val authVersion by com.trikoma.app.settings.AuthStateStore.authVersion.collectAsState()
    val isLogged = remember(authVersion) { Login.isLogged(context) }
    val tabs = remember(isLogged, authVersion) {
        buildList {
            add(TagFilterTab(R.string.applied_filters, null, false))
            if (isLogged && Login.hasAccountTags()) add(TagFilterTab(R.string.online_tags, null, true))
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
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        val statusTopPad = innerPadding.calculateTopPadding()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .appHeaderSurface()
                    .padding(top = statusTopPad, start = 10.dp, end = 10.dp, bottom = 4.dp)
            ) {
                if (showBackButton) {
                    LiquidGlassIconButton(onClick = onBack) {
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
                        .weight(1f)
                        .height(42.dp)
                        .liquidGlassSurface(shape = CircleShape, highLegibility = true)
                        .padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.manage_tags),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                WithTooltip(stringResource(if (sortByName) R.string.sort_by_count else R.string.sort_by_name)) {
                    LiquidGlassIconButton(
                        highlighted = sortByName,
                        onClick = { sortByName = TagV2.updateSortByName(context) }
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Sort,
                            contentDescription = null,
                            tint = if (sortByName) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                WithTooltip(stringResource(R.string.set_minimum_count)) {
                    LiquidGlassIconButton(
                        highlighted = minCount > 0,
                        onClick = { showMinCountDialog = true }
                    ) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = stringResource(R.string.set_minimum_count),
                            tint = if (minCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                WithTooltip(stringResource(R.string.reset)) {
                    LiquidGlassIconButton(onClick = { showResetDialog = true }) {
                        Icon(
                            Icons.Rounded.DeleteSweep,
                            contentDescription = stringResource(R.string.reset),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            PrimaryScrollableTabRow(
                selectedTabIndex = pagerState.currentPage.coerceIn(0, (tabs.size - 1).coerceAtLeast(0)),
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

            LiquidGlassSearchCapsule(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = stringResource(R.string.search),
                onSearch = {},
                onClear = { searchQuery = "" },
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .padding(horizontal = MdSpacing.md, vertical = MdSpacing.xs)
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
    val resources = LocalResources.current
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
                                onShowMessage(resources.getString(R.string.online_blacklist_add_error))
                            }
                        }
                    }
                } catch (_: Exception) {
                    withContext(Dispatchers.Main) {
                        inFlightOnlineIds.remove(tag.id)
                        onShowMessage(resources.getString(R.string.online_blacklist_add_error))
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
                    onShowMessage(resources.getString(R.string.tags_max_reached, TagV2.MAXTAGS))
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
        ExpressiveWavyProgressBar(modifier = Modifier.fillMaxWidth())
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
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(
                items = tags,
                key = { "${it.type.id}_${it.id}_${it.name}" },
                contentType = { "tag_row" }
            ) { tag ->
                val isInFlight = tab.isOnlineBlacklist && inFlightOnlineIds[tag.id] == true
                val effectiveStatus = if (tab.isOnlineBlacklist) {
                    if (Login.isOnlineTags(tag)) TagStatus.AVOIDED else TagStatus.DEFAULT
                } else tag.status
                val (statusIcon, statusTint, statusLabel) = when (effectiveStatus) {
                    TagStatus.ACCEPTED -> Triple(Icons.Rounded.CheckCircle, MaterialTheme.colorScheme.primary, "+")
                    TagStatus.AVOIDED -> Triple(Icons.Rounded.Block, MaterialTheme.colorScheme.error, "-")
                    TagStatus.DEFAULT -> Triple(Icons.Rounded.RadioButtonUnchecked, MaterialTheme.colorScheme.onSurfaceVariant, "")
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = !isInFlight) { toggleTag(tag) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp)
                    ) {
                        if (isInFlight) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        } else {
                            Icon(statusIcon, contentDescription = null, tint = statusTint, modifier = Modifier.size(22.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tag.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (effectiveStatus != TagStatus.DEFAULT) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm)) {
                                Text(
                                    tag.type.single.replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (tag.count > 0) {
                                    Text(
                                        "(${tag.count})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (statusLabel.isNotEmpty()) {
                            Surface(
                                shape = CircleShape,
                                color = statusTint.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = statusTint,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
