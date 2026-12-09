package com.maxwai.nclientv3.ui.search

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.maxwai.nclientv3.R
import com.maxwai.nclientv3.api.components.Ranges
import com.maxwai.nclientv3.api.components.Tag
import com.maxwai.nclientv3.api.enums.Language
import com.maxwai.nclientv3.api.enums.SpecialTagIds
import com.maxwai.nclientv3.api.enums.TagStatus
import com.maxwai.nclientv3.api.enums.TagType
import com.maxwai.nclientv3.async.database.Queries
import com.maxwai.nclientv3.components.classes.History
import com.maxwai.nclientv3.settings.Global
import com.maxwai.nclientv3.settings.Login
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import com.maxwai.nclientv3.ui.components.Md3ChoiceBottomSheet
import com.maxwai.nclientv3.ui.components.Md3SheetChoice
import com.maxwai.nclientv3.ui.components.PageJumpDialog
import com.maxwai.nclientv3.ui.theme.MdSpacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private var customTagIdCounter = 100_000_000

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onSubmitSearch: (query: String, advanced: Boolean, tags: ArrayList<Tag>, ranges: Ranges) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val isExpanded = configuration.screenWidthDp >= 720

    var query by rememberSaveable { mutableStateOf("") }
    var advancedEnabled by rememberSaveable { mutableStateOf(false) }
    var filtersExpanded by rememberSaveable { mutableStateOf(true) }

    // Search history backed by the existing History SharedPreferences
    val historyItems = remember {
        mutableStateListOf<History>().apply {
            if (!Global.isKeepHistory()) {
                context.getSharedPreferences("History", Context.MODE_PRIVATE).edit().clear().apply()
            } else {
                val saved = context.getSharedPreferences("History", Context.MODE_PRIVATE)
                    .getStringSet("history", emptySet()) ?: emptySet()
                addAll(History.setToList(saved))
            }
        }
    }

    // Ranges state
    var fromPage by rememberSaveable { mutableIntStateOf(Ranges.UNDEFINED) }
    var toPage by rememberSaveable { mutableIntStateOf(Ranges.UNDEFINED) }
    var fromDateVal by rememberSaveable { mutableIntStateOf(Ranges.UNDEFINED) }
    var fromDateUnitOrd by rememberSaveable { mutableIntStateOf(-1) }
    var toDateVal by rememberSaveable { mutableIntStateOf(Ranges.UNDEFINED) }
    var toDateUnitOrd by rememberSaveable { mutableIntStateOf(-1) }

    // Initial tags asynchronously populated on IO dispatcher so SearchScreen opens without jank
    val tagList = remember { mutableStateListOf<Tag>() }
    var tagsLoaded by remember { mutableStateOf(false) }
    var tagStatusVersion by remember { mutableIntStateOf(0) }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        val loaded = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val list = ArrayList<Tag>()
            val seen = HashSet<String>()
            fun addUnique(t: Tag) {
                if (seen.add("${t.type.id}:${t.name}")) list.add(t)
            }
            for (type in arrayOf(TagType.TAG, TagType.PARODY, TagType.CHARACTER, TagType.ARTIST, TagType.GROUP)) {
                Queries.TagTable.getTopTags(type, Global.getFavoriteLimit(context)).forEach { addUnique(it) }
            }
            Queries.TagTable.getAllFiltered().forEach { addUnique(it) }
            Queries.TagTable.getTrueAllType(TagType.CATEGORY).forEach { addUnique(it) }
            Queries.TagTable.getTrueAllType(TagType.LANGUAGE).forEach { t ->
                when {
                    t.id == SpecialTagIds.LANGUAGE_ENGLISH.toInt() && Global.getOnlyLanguage() == Language.ENGLISH -> t.status = TagStatus.ACCEPTED
                    t.id == SpecialTagIds.LANGUAGE_JAPANESE.toInt() && Global.getOnlyLanguage() == Language.JAPANESE -> t.status = TagStatus.ACCEPTED
                    t.id == SpecialTagIds.LANGUAGE_CHINESE.toInt() && Global.getOnlyLanguage() == Language.CHINESE -> t.status = TagStatus.ACCEPTED
                }
                addUnique(t)
            }
            if (Login.useAccountTag()) {
                Queries.TagTable.getAllOnlineBlacklisted().forEach { addUnique(it) }
            }
            list
        }
        tagList.clear()
        tagList.addAll(loaded)
        tagsLoaded = true
    }

    // Dialog states
    var pageDialogMode by remember { mutableStateOf<String?>(null) } // "from_page", "to_page"
    var unitDialogFrom by remember { mutableStateOf<Boolean?>(null) }
    var timeValueDialogData by remember { mutableStateOf<Pair<Boolean, Ranges.TimeUnit>?>(null) }
    var addTagType by remember { mutableStateOf<TagType?>(null) }

    fun submit(explicitQuery: String = query) {
        val trimmed = explicitQuery.trim()
        if (trimmed.isEmpty() && !advancedEnabled) return
        if (trimmed.isNotEmpty() && Global.isKeepHistory()) {
            val entry = History(trimmed, false)
            val idx = historyItems.indexOf(entry)
            if (idx >= 0) historyItems[idx] = entry else historyItems.add(0, entry)
            context.getSharedPreferences("History", Context.MODE_PRIVATE).edit()
                .putStringSet("history", History.listToSet(historyItems))
                .apply()
        }
        val ranges = Ranges().apply {
            this.fromPage = fromPage
            this.toPage = toPage
            setFromDate(fromDateVal)
            setFromDateUnit(if (fromDateUnitOrd >= 0) Ranges.TimeUnit.entries[fromDateUnitOrd] else Ranges.UNDEFINED_DATE)
            setToDate(toDateVal)
            setToDateUnit(if (toDateUnitOrd >= 0) Ranges.TimeUnit.entries[toDateUnitOrd] else Ranges.UNDEFINED_DATE)
        }
        val selectedTags = ArrayList<Tag>()
        if (advancedEnabled) {
            tagList.filterTo(selectedTags) { it.status != TagStatus.DEFAULT }
        }
        onSubmitSearch(trimmed, advancedEnabled, selectedTags, ranges)
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.search)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.prev))
                    }
                },
                actions = {
                    if (!isExpanded) {
                        IconButton(onClick = { filtersExpanded = !filtersExpanded }) {
                            Icon(
                                imageVector = if (filtersExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.Tune,
                                contentDescription = stringResource(R.string.options)
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { submit() },
                icon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                text = { Text(stringResource(R.string.search)) }
            )
        }
    ) { innerPadding ->
        val searchBoxSection: @Composable (Modifier) -> Unit = { boxMod ->
            Column(
                modifier = boxMod,
                verticalArrangement = Arrangement.spacedBy(MdSpacing.sm)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.search)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.reset))
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.extraLarge,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { submit() }),
                    modifier = Modifier.fillMaxWidth()
                )

                if (historyItems.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.history),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LazyColumn(
                        modifier = Modifier.weight(1f, fill = false),
                        contentPadding = PaddingValues(bottom = MdSpacing.md)
                    ) {
                        items(
                            items = historyItems,
                            key = { it.value },
                            contentType = { "history_row" }
                        ) { entry ->
                            ListItem(
                                headlineContent = { Text(entry.value) },
                                leadingContent = {
                                    Icon(Icons.Rounded.History, contentDescription = null)
                                },
                                trailingContent = {
                                    Row {
                                        IconButton(onClick = { query = entry.value }) {
                                            Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.edit))
                                        }
                                        IconButton(onClick = {
                                            historyItems.remove(entry)
                                            context.getSharedPreferences("History", Context.MODE_PRIVATE).edit()
                                                .putStringSet("history", History.listToSet(historyItems))
                                                .apply()
                                        }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.delete))
                                        }
                                    }
                                },
                                modifier = Modifier.clickable { submit(entry.value) }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        }
                    }
                }
            }
        }

        val filtersSection: @Composable (Modifier) -> Unit = { filterMod ->
            // Read version so chip status updates recompose smoothly
            @Suppress("UNUSED_EXPRESSION")
            tagStatusVersion
            Column(
                modifier = filterMod.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(MdSpacing.md)
            ) {
                // Ranges card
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
                            OutlinedButton(
                                onClick = { pageDialogMode = "from_page" },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    if (fromPage == Ranges.UNDEFINED) stringResource(R.string.from_page)
                                    else "${stringResource(R.string.from_page)} $fromPage"
                                )
                            }
                            OutlinedButton(
                                onClick = { pageDialogMode = "to_page" },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    if (toPage == Ranges.UNDEFINED) stringResource(R.string.to_page)
                                    else "${stringResource(R.string.to_page)} $toPage"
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
                            OutlinedButton(
                                onClick = { unitDialogFrom = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                val label = if (fromDateVal == Ranges.UNDEFINED || fromDateUnitOrd < 0) {
                                    stringResource(R.string.from_time)
                                } else {
                                    "$fromDateVal ${Ranges.TimeUnit.entries[fromDateUnitOrd].`val`.uppercaseChar()}"
                                }
                                Text(label)
                            }
                            OutlinedButton(
                                onClick = { unitDialogFrom = false },
                                modifier = Modifier.weight(1f)
                            ) {
                                val label = if (toDateVal == Ranges.UNDEFINED || toDateUnitOrd < 0) {
                                    stringResource(R.string.to_time)
                                } else {
                                    "$toDateVal ${Ranges.TimeUnit.entries[toDateUnitOrd].`val`.uppercaseChar()}"
                                }
                                Text(label)
                            }
                        }
                    }
                }

                // Tag groups
                val tagGroups = listOf(
                    TagType.PARODY to R.string.parodies,
                    TagType.CHARACTER to R.string.characters,
                    TagType.TAG to R.string.tags,
                    TagType.ARTIST to R.string.artists,
                    TagType.GROUP to R.string.groups,
                    TagType.LANGUAGE to R.string.languages,
                    TagType.CATEGORY to R.string.categories
                )

                tagGroups.forEach { (type, titleRes) ->
                    val groupTags = tagList.filter { it.type == type }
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
                                val isAccepted = tag.status == TagStatus.ACCEPTED
                                val isAvoided = tag.status == TagStatus.AVOIDED
                                FilterChip(
                                    selected = isAccepted || isAvoided,
                                    onClick = {
                                        if (canAdd) {
                                            tag.updateStatus()
                                        } else {
                                            tag.status = if (isAccepted) TagStatus.DEFAULT else TagStatus.ACCEPTED
                                        }
                                        tagStatusVersion++
                                        advancedEnabled = true
                                    },
                                    label = { Text(tag.name) },
                                    leadingIcon = when {
                                        isAccepted -> {
                                            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        }
                                        isAvoided -> {
                                            { Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        }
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
                                    onClick = { addTagType = type },
                                    label = { Text(stringResource(R.string.add)) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(104.dp))
            }
        }

        if (isExpanded) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = MdSpacing.lg, vertical = MdSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(MdSpacing.lg)
            ) {
                searchBoxSection(Modifier.weight(0.45f).fillMaxSize())
                filtersSection(Modifier.weight(0.55f).fillMaxSize())
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = MdSpacing.md, vertical = MdSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(MdSpacing.sm)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.search)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.reset))
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.extraLarge,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { submit() }),
                    modifier = Modifier.fillMaxWidth()
                )

                if (historyItems.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.history),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        historyItems.take(10).forEach { entry ->
                            FilterChip(
                                selected = false,
                                onClick = { submit(entry.value) },
                                label = { Text(entry.value, maxLines = 1) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.delete),
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable {
                                                historyItems.remove(entry)
                                                context.getSharedPreferences("History", Context.MODE_PRIVATE).edit()
                                                    .putStringSet("history", History.listToSet(historyItems))
                                                    .apply()
                                            }
                                    )
                                }
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = filtersExpanded) {
                    // Reuse unified filtersSection so phone (<720dp) reads tagStatusVersion and updates chips immediately!
                    Column(verticalArrangement = Arrangement.spacedBy(MdSpacing.md)) {
                        @Suppress("UNUSED_EXPRESSION")
                        tagStatusVersion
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
                                    OutlinedButton(
                                        onClick = { pageDialogMode = "from_page" },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            if (fromPage == Ranges.UNDEFINED) stringResource(R.string.from_page)
                                            else "${stringResource(R.string.from_page)} $fromPage"
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { pageDialogMode = "to_page" },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            if (toPage == Ranges.UNDEFINED) stringResource(R.string.to_page)
                                            else "${stringResource(R.string.to_page)} $toPage"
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
                                    OutlinedButton(
                                        onClick = { unitDialogFrom = true },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        val label = if (fromDateVal == Ranges.UNDEFINED || fromDateUnitOrd < 0) {
                                            stringResource(R.string.from_time)
                                        } else {
                                            "$fromDateVal ${Ranges.TimeUnit.entries[fromDateUnitOrd].`val`.uppercaseChar()}"
                                        }
                                        Text(label)
                                    }
                                    OutlinedButton(
                                        onClick = { unitDialogFrom = false },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        val label = if (toDateVal == Ranges.UNDEFINED || toDateUnitOrd < 0) {
                                            stringResource(R.string.to_time)
                                        } else {
                                            "$toDateVal ${Ranges.TimeUnit.entries[toDateUnitOrd].`val`.uppercaseChar()}"
                                        }
                                        Text(label)
                                    }
                                }
                            }
                        }

                        val groupedTags = remember(tagList.size, tagStatusVersion) {
                            tagList.groupBy { it.type }
                        }
                        val tagGroups = remember {
                            listOf(
                                TagType.PARODY to R.string.parodies,
                                TagType.CHARACTER to R.string.characters,
                                TagType.TAG to R.string.tags,
                                TagType.ARTIST to R.string.artists,
                                TagType.GROUP to R.string.groups,
                                TagType.LANGUAGE to R.string.languages,
                                TagType.CATEGORY to R.string.categories
                            )
                        }

                        tagGroups.forEach { (type, titleRes) ->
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
                                        val isAccepted = tag.status == TagStatus.ACCEPTED
                                        val isAvoided = tag.status == TagStatus.AVOIDED
                                        FilterChip(
                                            selected = isAccepted || isAvoided,
                                            onClick = {
                                                if (canAdd) tag.updateStatus()
                                                else tag.status = if (isAccepted) TagStatus.DEFAULT else TagStatus.ACCEPTED
                                                tagStatusVersion++
                                                advancedEnabled = true
                                            },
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
                                            } else FilterChipDefaults.filterChipColors()
                                        )
                                    }
                                    if (canAdd) {
                                        AssistChip(
                                            onClick = { addTagType = type },
                                            label = { Text(stringResource(R.string.add)) },
                                            leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(104.dp))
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

    // Time unit picker (MD3 BottomSheet)
    unitDialogFrom?.let { isFrom ->
        val currentOrd = if (isFrom) fromDateUnitOrd else toDateUnitOrd
        val currentUnit = currentOrd.takeIf { it in Ranges.TimeUnit.entries.indices }?.let { Ranges.TimeUnit.entries[it] }
        Md3ChoiceBottomSheet(
            title = stringResource(R.string.choose_unit),
            headerIcon = Icons.Rounded.Schedule,
            selectedValue = currentUnit,
            options = Ranges.TimeUnit.entries.map { unit ->
                Md3SheetChoice(unit, stringResource(unit.string))
            },
            footerContent = {
                androidx.compose.material3.FilledTonalButton(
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

    // Add tag autocomplete BottomSheet (MD3) - 使用 IO 异步过滤避免大标签库阻塞主线程
    addTagType?.let { type ->
        var tagInput by remember(type) { mutableStateOf("") }
        val suggestions = remember(type) { mutableStateListOf<Tag>() }
        androidx.compose.runtime.LaunchedEffect(type, tagInput) {
            val q = tagInput.trim().lowercase(Locale.US)
            if (q.isNotEmpty()) kotlinx.coroutines.delay(150)
            val loaded = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val list = ArrayList<Tag>(30)
                Queries.TagTable.getFilterCursor(q, type, false, false)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        var count = 0
                        do {
                            val t = Queries.TagTable.cursorToTag(cursor)
                            if (t != null) {
                                list.add(t)
                                count++
                            }
                        } while (cursor.moveToNext() && count < 30)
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
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
                                suggestion.status = TagStatus.ACCEPTED
                                if (tagList.none { it.name == suggestion.name && it.type == suggestion.type }) {
                                    tagList.add(suggestion)
                                }
                                tagStatusVersion++
                                advancedEnabled = true
                                addTagType = null
                            },
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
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
                    androidx.compose.material3.FilledTonalButton(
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
                                    tag.status = TagStatus.ACCEPTED
                                    if (tagList.none { it.name == tag.name && it.type == tag.type }) {
                                        tagList.add(tag)
                                    }
                                    tagStatusVersion++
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
