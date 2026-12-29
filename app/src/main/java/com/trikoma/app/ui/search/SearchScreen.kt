package com.trikoma.app.ui.search

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.trikoma.app.ui.components.LocalPaneWidth
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.trikoma.app.R
import com.trikoma.app.api.components.Ranges
import com.trikoma.app.api.components.Tag
import com.trikoma.app.api.enums.Language
import com.trikoma.app.api.enums.SpecialTagIds
import com.trikoma.app.api.enums.TagStatus
import com.trikoma.app.api.enums.TagType
import com.trikoma.app.async.database.Queries
import com.trikoma.app.settings.Global
import com.trikoma.app.settings.Login
import com.trikoma.app.ui.components.Md3ChoiceBottomSheet
import com.trikoma.app.ui.components.Md3SheetChoice
import com.trikoma.app.ui.components.PageJumpDialog
import com.trikoma.app.ui.components.ShimmerPlaceholder
import com.trikoma.app.ui.theme.MdSpacing
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.ui.text.font.FontWeight
import com.trikoma.app.ui.components.LiquidGlassIconButton
import com.trikoma.app.ui.theme.liquidGlassSurface
import com.trikoma.app.ui.theme.appHeaderSurface
import com.trikoma.app.ui.theme.NClientMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private var customTagIdCounter = 100_000_000

private val SEARCH_TAG_GROUPS: List<Pair<TagType, Int>> = listOf(
    TagType.PARODY to R.string.parodies,
    TagType.CHARACTER to R.string.characters,
    TagType.TAG to R.string.tags,
    TagType.ARTIST to R.string.artists,
    TagType.GROUP to R.string.groups,
    TagType.LANGUAGE to R.string.languages,
    TagType.CATEGORY to R.string.categories
)

private fun tagKey(tag: Tag): String = "${tag.type.id}:${tag.name}"

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    initialQuery: String = "",
    onBack: () -> Unit,
    onSubmitSearch: (query: String, advanced: Boolean, tags: ArrayList<Tag>, ranges: Ranges) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val windowWidth = LocalPaneWidth.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val isExpanded = windowWidth >= 720.dp

    var query by rememberSaveable(initialQuery) { mutableStateOf(initialQuery) }
    var advancedEnabled by rememberSaveable { mutableStateOf(false) }
    var filtersExpanded by rememberSaveable { mutableStateOf(false) }

    // SQLite-backed indexed search history (auto-migrates legacy SharedPreferences StringSet)
    val historyItems = remember { mutableStateListOf<String>() }
    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) {
            if (!Global.isKeepHistory()) {
                Queries.SearchHistoryTable.clear(appContext)
                emptyList()
            } else {
                Queries.SearchHistoryTable.getAll(appContext, 50)
            }
        }
        historyItems.clear()
        historyItems.addAll(loaded)
    }

    fun addHistoryEntryAsync(term: String) {
        historyItems.remove(term)
        historyItems.add(0, term)
        scope.launch(Dispatchers.IO) { Queries.SearchHistoryTable.add(appContext, term) }
    }

    fun deleteHistoryEntryAsync(term: String) {
        historyItems.remove(term)
        scope.launch(Dispatchers.IO) { Queries.SearchHistoryTable.delete(term) }
    }

    fun clearHistoryAsync() {
        historyItems.clear()
        scope.launch(Dispatchers.IO) { Queries.SearchHistoryTable.clear(appContext) }
    }

    // Ranges state
    var fromPage by rememberSaveable { mutableIntStateOf(Ranges.UNDEFINED) }
    var toPage by rememberSaveable { mutableIntStateOf(Ranges.UNDEFINED) }
    var fromDateVal by rememberSaveable { mutableIntStateOf(Ranges.UNDEFINED) }
    var fromDateUnitOrd by rememberSaveable { mutableIntStateOf(-1) }
    var toDateVal by rememberSaveable { mutableIntStateOf(Ranges.UNDEFINED) }
    var toDateUnitOrd by rememberSaveable { mutableIntStateOf(-1) }

    // Tag list + reactive status map (local per-chip recomposition instead of recomposing all 7 groups)
    val tagList = remember { mutableStateListOf<Tag>() }
    val tagStatusMap = remember { mutableStateMapOf<String, TagStatus>() }
    var tagsLoaded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val (loaded, initialStatuses) = withContext(Dispatchers.IO) {
            val list = ArrayList<Tag>()
            val statuses = HashMap<String, TagStatus>()
            val seen = HashSet<String>()
            fun addUnique(t: Tag, statusOverride: TagStatus? = null) {
                val k = tagKey(t)
                if (seen.add(k)) {
                    list.add(t)
                    statuses[k] = statusOverride ?: t.status
                } else if (statusOverride != null && statuses[k] == TagStatus.DEFAULT) {
                    statuses[k] = statusOverride
                }
            }
            for (type in arrayOf(TagType.TAG, TagType.PARODY, TagType.CHARACTER, TagType.ARTIST, TagType.GROUP)) {
                Queries.TagTable.getTopTags(type, Global.getFavoriteLimit(appContext)).forEach { addUnique(it) }
            }
            Queries.TagTable.getAllFiltered().forEach { addUnique(it) }
            Queries.TagTable.getTrueAllType(TagType.CATEGORY).forEach { addUnique(it) }
            Queries.TagTable.getTrueAllType(TagType.LANGUAGE).forEach { t ->
                val langStatus = when {
                    t.id == SpecialTagIds.LANGUAGE_ENGLISH.toInt() && Global.getOnlyLanguage() == Language.ENGLISH -> TagStatus.ACCEPTED
                    t.id == SpecialTagIds.LANGUAGE_JAPANESE.toInt() && Global.getOnlyLanguage() == Language.JAPANESE -> TagStatus.ACCEPTED
                    t.id == SpecialTagIds.LANGUAGE_CHINESE.toInt() && Global.getOnlyLanguage() == Language.CHINESE -> TagStatus.ACCEPTED
                    else -> t.status
                }
                addUnique(t, langStatus)
            }
            if (Login.useAccountTag()) {
                Queries.TagTable.getAllOnlineBlacklisted().forEach { addUnique(it, TagStatus.AVOIDED) }
            }
            list to statuses
        }
        tagList.clear()
        tagList.addAll(loaded)
        tagStatusMap.clear()
        tagStatusMap.putAll(initialStatuses)
        tagsLoaded = true
    }

    val groupedTags by remember {
        derivedStateOf { tagList.groupBy { it.type } }
    }

    val activeFilterCount by remember {
        derivedStateOf {
            var count = 0
            if (fromPage != Ranges.UNDEFINED) count++
            if (toPage != Ranges.UNDEFINED) count++
            if (fromDateVal != Ranges.UNDEFINED && fromDateUnitOrd >= 0) count++
            if (toDateVal != Ranges.UNDEFINED && toDateUnitOrd >= 0) count++
            count += tagStatusMap.values.count { it != TagStatus.DEFAULT }
            count
        }
    }

    // Dialog states
    var pageDialogMode by remember { mutableStateOf<String?>(null) }
    var unitDialogFrom by remember { mutableStateOf<Boolean?>(null) }
    var timeValueDialogData by remember { mutableStateOf<Pair<Boolean, Ranges.TimeUnit>?>(null) }
    var addTagType by remember { mutableStateOf<TagType?>(null) }

    fun resetAllFilters() {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        fromPage = Ranges.UNDEFINED
        toPage = Ranges.UNDEFINED
        fromDateVal = Ranges.UNDEFINED
        fromDateUnitOrd = -1
        toDateVal = Ranges.UNDEFINED
        toDateUnitOrd = -1
        tagStatusMap.keys.toList().forEach { key ->
            tagStatusMap[key] = TagStatus.DEFAULT
        }
        advancedEnabled = false
    }

    fun submit(explicitQuery: String = query) {
        val trimmed = explicitQuery.trim()
        val hasFilters = advancedEnabled || activeFilterCount > 0
        if (trimmed.isEmpty() && !hasFilters) return
        if (trimmed.isNotEmpty() && Global.isKeepHistory()) {
            addHistoryEntryAsync(trimmed)
        }
        val ranges = Ranges().apply {
            this.fromPage = fromPage
            this.toPage = toPage
            setFromDate(fromDateVal)
            setFromDateUnit(Ranges.TimeUnit.entries.getOrNull(fromDateUnitOrd) ?: Ranges.UNDEFINED_DATE)
            setToDate(toDateVal)
            setToDateUnit(Ranges.TimeUnit.entries.getOrNull(toDateUnitOrd) ?: Ranges.UNDEFINED_DATE)
        }
        val selectedTags = ArrayList<Tag>()
        if (hasFilters) {
            for (tag in tagList) {
                val st = tagStatusMap[tagKey(tag)] ?: TagStatus.DEFAULT
                if (st != TagStatus.DEFAULT) {
                    tag.status = st
                    selectedTags.add(tag)
                }
            }
        }
        onSubmitSearch(trimmed, hasFilters, selectedTags, ranges)
    }

    val renderFilters: @Composable (Modifier) -> Unit = { filterMod ->
        SearchFiltersContent(
            fromPage = fromPage,
            toPage = toPage,
            fromDateVal = fromDateVal,
            fromDateUnitOrd = fromDateUnitOrd,
            toDateVal = toDateVal,
            toDateUnitOrd = toDateUnitOrd,
            tagsLoaded = tagsLoaded,
            groupedTags = groupedTags,
            tagStatusMap = tagStatusMap,
            onOpenFromPage = { pageDialogMode = "from_page" },
            onOpenToPage = { pageDialogMode = "to_page" },
            onOpenFromTime = { unitDialogFrom = true },
            onOpenToTime = { unitDialogFrom = false },
            onToggleTag = { tag, canAvoid ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val k = tagKey(tag)
                val current = tagStatusMap[k] ?: TagStatus.DEFAULT
                val next = if (canAvoid) {
                    when (current) {
                        TagStatus.DEFAULT -> TagStatus.ACCEPTED
                        TagStatus.ACCEPTED -> TagStatus.AVOIDED
                        TagStatus.AVOIDED -> TagStatus.DEFAULT
                    }
                } else {
                    if (current == TagStatus.ACCEPTED) TagStatus.DEFAULT else TagStatus.ACCEPTED
                }
                tagStatusMap[k] = next
                advancedEnabled = true
            },
            onAddTag = { type -> addTagType = type },
            modifier = filterMod
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentWindowInsets = WindowInsets.safeDrawing,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { submit() },
                icon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                text = { Text(stringResource(R.string.search)) }
            )
        }
    ) { innerPadding ->
        val statusTopPad = innerPadding.calculateTopPadding()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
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
                    Text(
                        text = stringResource(R.string.search),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (activeFilterCount > 0) {
                    LiquidGlassIconButton(onClick = ::resetAllFilters) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.reset),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        if (isExpanded) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = MdSpacing.lg, vertical = MdSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(MdSpacing.lg)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(MdSpacing.sm)
                ) {
                    SearchInputBar(
                        query = query,
                        onQueryChange = { query = it },
                        onSubmit = { submit() }
                    )
                    if (historyItems.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.search_history),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            TextButton(onClick = ::clearHistoryAsync) {
                                Text(stringResource(R.string.clear_history))
                            }
                        }
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(bottom = 96.dp)
                        ) {
                            items(
                                items = historyItems,
                                key = { it },
                                contentType = { "history_row" }
                            ) { entry ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { submit(entry) }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                        Text(entry, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        IconButton(onClick = { query = entry }, modifier = Modifier.size(34.dp)) {
                                            Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.edit), modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { deleteHistoryEntryAsync(entry) }, modifier = Modifier.size(34.dp)) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.delete), modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                renderFilters(
                    Modifier
                        .weight(0.55f)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = MdSpacing.md, vertical = MdSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(MdSpacing.sm)
            ) {
                SearchInputBar(
                    query = query,
                    onQueryChange = { query = it },
                    onSubmit = { submit() }
                )

                if (historyItems.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.search_history),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(onClick = ::clearHistoryAsync) {
                            Text(stringResource(R.string.clear_history))
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        historyItems.take(12).forEach { entry ->
                            FilterChip(
                                selected = false,
                                onClick = { submit(entry) },
                                label = { Text(entry, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                trailingIcon = {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .clickable { deleteHistoryEntryAsync(entry) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.delete),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            )
                        }
                    }
                }

                // 精简折叠高级筛选开关条：未展开时保持搜索页极其干净，点击即平滑展开
                Surface(
                    onClick = { filtersExpanded = !filtersExpanded },
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = MdSpacing.md, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs)
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (activeFilterCount > 0) {
                                    "${stringResource(R.string.filters)} ($activeFilterCount)"
                                } else {
                                    stringResource(R.string.filters)
                                },
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        Icon(
                            imageVector = if (filtersExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                AnimatedVisibility(
                    visible = filtersExpanded,
                    enter = expandVertically(NClientMotion.snappySpring()) + fadeIn(NClientMotion.enterTween()),
                    exit = shrinkVertically(NClientMotion.snappySpring()) + fadeOut(NClientMotion.exitTween())
                ) {
                    renderFilters(Modifier.fillMaxWidth())
                }
            }
        }
            }
        }
    }

    // Page range dialog
    pageDialogMode?.let { mode ->
        val isFrom = mode == "from_page"
        val min = if (isFrom) 1 else fromPage.coerceAtLeast(1)
        val initial = if (isFrom) fromPage.coerceAtLeast(1) else toPage.coerceAtLeast(min)
        PageJumpDialog(
            title = stringResource(if (isFrom) R.string.from_page else R.string.to_page),
            initialValue = initial,
            minValue = min,
            maxValue = 2000,
            showReset = true,
            onReset = {
                if (isFrom) fromPage = Ranges.UNDEFINED else toPage = Ranges.UNDEFINED
                pageDialogMode = null
            },
            onConfirm = { chosen ->
                if (isFrom) {
                    fromPage = chosen
                    if (toPage != Ranges.UNDEFINED && fromPage > toPage) toPage = Ranges.UNDEFINED
                } else {
                    toPage = chosen
                }
                advancedEnabled = true
                pageDialogMode = null
            },
            onDismiss = { pageDialogMode = null }
        )
    }

    // Time unit picker
    unitDialogFrom?.let { isFrom ->
        val currentOrd = if (isFrom) fromDateUnitOrd else toDateUnitOrd
        val currentUnit = Ranges.TimeUnit.entries.getOrNull(currentOrd)
        Md3ChoiceBottomSheet(
            title = stringResource(R.string.choose_unit),
            headerIcon = Icons.Rounded.Schedule,
            selectedValue = currentUnit,
            options = Ranges.TimeUnit.entries.map { unit ->
                Md3SheetChoice(unit, stringResource(unit.string))
            },
            footerContent = {
                FilledTonalButton(
                    onClick = {
                        if (isFrom) {
                            fromDateVal = Ranges.UNDEFINED
                            fromDateUnitOrd = -1
                        } else {
                            toDateVal = Ranges.UNDEFINED
                            toDateUnitOrd = -1
                        }
                        unitDialogFrom = null
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.reset))
                }
            },
            onSelect = { unit ->
                unitDialogFrom = null
                timeValueDialogData = isFrom to unit
            },
            onDismiss = { unitDialogFrom = null }
        )
    }

    // Time numeric picker
    timeValueDialogData?.let { (isFrom, unit) ->
        val maxVal = if (unit == Ranges.TimeUnit.YEAR) 10 else 100
        val currentVal = if (isFrom) fromDateVal else toDateVal
        PageJumpDialog(
            title = stringResource(if (isFrom) R.string.from_time else R.string.to_time),
            initialValue = if (currentVal != Ranges.UNDEFINED) currentVal.coerceIn(1, maxVal) else 1,
            minValue = 1,
            maxValue = maxVal,
            showReset = true,
            onReset = {
                if (isFrom) {
                    fromDateVal = Ranges.UNDEFINED
                    fromDateUnitOrd = -1
                } else {
                    toDateVal = Ranges.UNDEFINED
                    toDateUnitOrd = -1
                }
                timeValueDialogData = null
            },
            onConfirm = { value ->
                if (isFrom) {
                    fromDateVal = value
                    fromDateUnitOrd = unit.ordinal
                } else {
                    toDateVal = value
                    toDateUnitOrd = unit.ordinal
                }
                advancedEnabled = true
                timeValueDialogData = null
            },
            onDismiss = { timeValueDialogData = null }
        )
    }

    // Add tag autocomplete BottomSheet (SQL LIMIT 30)
    addTagType?.let { type ->
        var tagInput by remember(type) { mutableStateOf("") }
        val suggestions = remember(type) { mutableStateListOf<Tag>() }
        LaunchedEffect(type, tagInput) {
            val q = tagInput.trim().lowercase(Locale.US)
            if (q.isNotEmpty()) delay(150)
            val loaded = withContext(Dispatchers.IO) {
                val list = ArrayList<Tag>(30)
                Queries.TagTable.getFilterCursor(q, type, false, false, 30)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        do {
                            val t = Queries.TagTable.cursorToTag(cursor)
                            if (t != null) list.add(t)
                        } while (cursor.moveToNext())
                    }
                }
                list
            }
            suggestions.clear()
            suggestions.addAll(loaded)
        }
        ModalBottomSheet(
            onDismissRequest = { addTagType = null },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MdSpacing.md)
                    .padding(bottom = MdSpacing.xl),
                verticalArrangement = Arrangement.spacedBy(MdSpacing.sm)
            ) {
                Text(
                    text = stringResource(R.string.insert_tag_name),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = MdSpacing.xs)
                )
                OutlinedTextField(
                    value = tagInput,
                    onValueChange = { tagInput = it },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    placeholder = { Text(stringResource(R.string.search)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier.height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(
                        items = suggestions,
                        key = { "${it.type.id}_${it.id}_${it.name}" }
                    ) { suggestion ->
                        Surface(
                            onClick = {
                                val k = tagKey(suggestion)
                                if (tagList.none { tagKey(it) == k }) {
                                    tagList.add(suggestion)
                                }
                                tagStatusMap[k] = TagStatus.ACCEPTED
                                advancedEnabled = true
                                addTagType = null
                            },
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.animateItem()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = MdSpacing.md, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(suggestion.name, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = suggestion.count.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm)
                ) {
                    FilledTonalButton(
                        onClick = { addTagType = null },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.cancel))
                    }
                    Button(
                        onClick = {
                            val normalized = tagInput.trim().lowercase(Locale.US)
                            addTagType = null
                            if (normalized.isNotEmpty()) {
                                scope.launch {
                                    val tag = withContext(Dispatchers.IO) {
                                        Queries.TagTable.searchTag(normalized, type)
                                    } ?: Tag(normalized, 0, customTagIdCounter++, type, TagStatus.ACCEPTED)
                                    val k = tagKey(tag)
                                    if (tagList.none { tagKey(it) == k }) {
                                        tagList.add(tag)
                                    }
                                    tagStatusMap[k] = TagStatus.ACCEPTED
                                    advancedEnabled = true
                                }
                            }
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.ok))
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchInputBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(stringResource(R.string.quick_search_hint)) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.reset))
                }
            }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.extraLarge,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
        modifier = Modifier.fillMaxWidth()
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SearchFiltersContent(
    fromPage: Int,
    toPage: Int,
    fromDateVal: Int,
    fromDateUnitOrd: Int,
    toDateVal: Int,
    toDateUnitOrd: Int,
    tagsLoaded: Boolean,
    groupedTags: Map<TagType, List<Tag>>,
    tagStatusMap: Map<String, TagStatus>,
    onOpenFromPage: () -> Unit,
    onOpenToPage: () -> Unit,
    onOpenFromTime: () -> Unit,
    onOpenToTime: () -> Unit,
    onToggleTag: (Tag, Boolean) -> Unit,
    onAddTag: (TagType) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(MdSpacing.md)
    ) {
        ElevatedCard(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(MdSpacing.md),
                verticalArrangement = Arrangement.spacedBy(MdSpacing.sm)
            ) {
                Text(
                    text = stringResource(R.string.page_range),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs)
                ) {
                    OutlinedButton(onClick = onOpenFromPage, modifier = Modifier.weight(1f)) {
                        Text(
                            if (fromPage == Ranges.UNDEFINED) stringResource(R.string.from_page)
                            else "${stringResource(R.string.from_page)} $fromPage",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(onClick = onOpenToPage, modifier = Modifier.weight(1f)) {
                        Text(
                            if (toPage == Ranges.UNDEFINED) stringResource(R.string.to_page)
                            else "${stringResource(R.string.to_page)} $toPage",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.upload_time),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = MdSpacing.xs)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs)
                ) {
                    OutlinedButton(onClick = onOpenFromTime, modifier = Modifier.weight(1f)) {
                        val unit = Ranges.TimeUnit.entries.getOrNull(fromDateUnitOrd)
                        val label = if (fromDateVal == Ranges.UNDEFINED || unit == null) {
                            stringResource(R.string.from_time)
                        } else {
                            "$fromDateVal ${stringResource(unit.string)}"
                        }
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(onClick = onOpenToTime, modifier = Modifier.weight(1f)) {
                        val unit = Ranges.TimeUnit.entries.getOrNull(toDateUnitOrd)
                        val label = if (toDateVal == Ranges.UNDEFINED || unit == null) {
                            stringResource(R.string.to_time)
                        } else {
                            "$toDateVal ${stringResource(unit.string)}"
                        }
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        if (!tagsLoaded) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(MdSpacing.xs)
            ) {
                repeat(12) { idx ->
                    ShimmerPlaceholder(
                        modifier = Modifier
                            .width((64 + (idx % 4) * 20).dp)
                            .height(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                }
            }
        } else {
            SEARCH_TAG_GROUPS.forEach { (type, titleRes) ->
                val groupTags = groupedTags[type].orEmpty()
                val canAdd = type != TagType.LANGUAGE && type != TagType.CATEGORY
                Column(verticalArrangement = Arrangement.spacedBy(MdSpacing.xs)) {
                    Text(
                        text = stringResource(titleRes),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(MdSpacing.xxs)
                    ) {
                        groupTags.forEach { tag ->
                            val status = tagStatusMap[tagKey(tag)] ?: TagStatus.DEFAULT
                            val isAccepted = status == TagStatus.ACCEPTED
                            val isAvoided = status == TagStatus.AVOIDED
                            FilterChip(
                                selected = isAccepted || isAvoided,
                                onClick = { onToggleTag(tag, canAdd) },
                                label = { Text(tag.name) },
                                leadingIcon = when {
                                    isAccepted -> ({ Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) })
                                    isAvoided -> ({ Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp)) })
                                    else -> null
                                },
                                colors = if (isAvoided) {
                                    FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer,
                                        selectedLeadingIconColor = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                } else {
                                    FilterChipDefaults.filterChipColors()
                                }
                            )
                        }
                        if (canAdd) {
                            AssistChip(
                                onClick = { onAddTag(type) },
                                label = { Text(stringResource(R.string.add)) },
                                leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(104.dp))
    }
}
