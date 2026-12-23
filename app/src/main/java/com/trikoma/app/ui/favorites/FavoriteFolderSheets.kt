package com.trikoma.app.ui.favorites

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.trikoma.app.R
import com.trikoma.app.api.components.GenericGallery
import com.trikoma.app.async.database.Queries
import com.trikoma.app.settings.AuthStore
import com.trikoma.app.settings.CloudFavoriteResult
import com.trikoma.app.settings.CloudFavoritesStore
import com.trikoma.app.ui.components.Md3ColorPickerDialog
import com.trikoma.app.ui.components.Md3ConfirmDialog
import com.trikoma.app.ui.theme.MdSpacing
import kotlinx.coroutines.launch

@Composable
fun FavoriteFolderEditorDialog(
    initialFolder: Queries.FavoriteFolderTable.FolderRecord? = null,
    onConfirm: (name: String, color: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val defaultPrimary = MaterialTheme.colorScheme.primary.toArgb()
    var name by remember(initialFolder) { mutableStateOf(initialFolder?.name.orEmpty()) }
    var colorInt by remember(initialFolder) { mutableIntStateOf(initialFolder?.color ?: defaultPrimary) }
    var showColorPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = stringResource(if (initialFolder == null) R.string.fav_folder_new else R.string.fav_folder_edit),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(MdSpacing.sm)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    shape = MaterialTheme.shapes.large,
                    label = { Text(stringResource(R.string.fav_folder_name_hint)) },
                    modifier = Modifier.fillMaxWidth()
                )
                FilledTonalButton(
                    onClick = { showColorPicker = true },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(colorInt),
                        modifier = Modifier.size(18.dp)
                    ) {}
                    Spacer(Modifier.width(MdSpacing.xs))
                    Text(stringResource(R.string.pick_color))
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.trim().isNotEmpty(),
                shape = RoundedCornerShape(50),
                onClick = { onConfirm(name.trim(), colorInt) }
            ) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            FilledTonalButton(
                shape = RoundedCornerShape(50),
                onClick = onDismiss
            ) {
                Text(stringResource(R.string.cancel))
            }
        }
    )

    if (showColorPicker) {
        Md3ColorPickerDialog(
            initialColor = colorInt,
            onColorSelected = {
                colorInt = it
                showColorPicker = false
            },
            onDismiss = { showColorPicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoriteFolderPickerSheet(
    gallery: GenericGallery,
    isCloudFavorited: Boolean,
    showRemoveCloudFavorite: Boolean = false,
    onCloudFavorited: ((Boolean) -> Unit)? = null,
    onRequireLogin: () -> Unit,
    onMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var folders by remember { mutableStateOf<List<Queries.FavoriteFolderTable.FolderRecord>>(emptyList()) }
    var assignedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var isLoadingFolders by remember(gallery.id) { mutableStateOf(true) }
    var cloudFavState by remember(gallery.id, isCloudFavorited) { mutableStateOf(isCloudFavorited) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var isUpdating by remember { mutableStateOf(false) }

    val snapshot = remember(gallery) { CloudFavoritesStore.extractSnapshot(gallery) }

    suspend fun reload() {
        folders = CloudFavoritesStore.getAllFolders()
        assignedIds = CloudFavoritesStore.getGalleryFolderIds(gallery.id)
        isLoadingFolders = false
    }

    LaunchedEffect(gallery.id) {
        reload()
    }

    fun toggleFolder(folder: Queries.FavoriteFolderTable.FolderRecord, check: Boolean) {
        if (isUpdating) return
        if (!AuthStore.hasValidApiKey(context)) {
            onDismiss()
            onRequireLogin()
            return
        }
        scope.launch {
            isUpdating = true
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            if (check && !cloudFavState) {
                when (CloudFavoritesStore.setCloudFavorite(context, gallery.id, true)) {
                    is CloudFavoriteResult.Success -> {
                        cloudFavState = true
                        onCloudFavorited?.invoke(true)
                    }
                    CloudFavoriteResult.NotLoggedIn -> {
                        isUpdating = false
                        onDismiss()
                        onRequireLogin()
                        return@launch
                    }
                    else -> {
                        isUpdating = false
                        onMessage(resources.getString(R.string.failed))
                        return@launch
                    }
                }
            }
            CloudFavoritesStore.setGalleryInFolder(snapshot, folder.id, check)
            reload()
            isUpdating = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = MdSpacing.xs)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CreateNewFolder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(Modifier.width(MdSpacing.sm))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.fav_folder_select_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = gallery.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isLoadingFolders) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = MdSpacing.md),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(24.dp))
                }
            } else if (folders.isEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.no_entry_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(MdSpacing.md)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(folders, key = { it.id }) { folder ->
                        val checked = folder.id in assignedIds
                        Surface(
                            onClick = { toggleFolder(folder, !checked) },
                            enabled = !isUpdating,
                            shape = MaterialTheme.shapes.large,
                            color = if (checked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = MdSpacing.sm, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(Color(folder.color))
                                )
                                Spacer(Modifier.width(MdSpacing.sm))
                                Text(
                                    text = folder.name,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = folder.count.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = MdSpacing.xs)
                                )
                                Checkbox(
                                    checked = checked,
                                    enabled = !isUpdating,
                                    onCheckedChange = { toggleFolder(folder, it) }
                                )
                            }
                        }
                    }
                }
            }

            FilledTonalButton(
                onClick = { showCreateDialog = true },
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(MdSpacing.xs))
                Text(stringResource(R.string.fav_folder_new))
            }

            if (showRemoveCloudFavorite && cloudFavState) {
                FilledTonalButton(
                    onClick = {
                        if (isUpdating) return@FilledTonalButton
                        scope.launch {
                            isUpdating = true
                            when (CloudFavoritesStore.setCloudFavorite(context, gallery.id, false)) {
                                is CloudFavoriteResult.Success -> {
                                    cloudFavState = false
                                    onCloudFavorited?.invoke(false)
                                    onMessage(resources.getString(R.string.removed_from_cloud_favorites))
                                    onDismiss()
                                }
                                CloudFavoriteResult.NotLoggedIn -> {
                                    onDismiss()
                                    onRequireLogin()
                                }
                                else -> onMessage(resources.getString(R.string.failed))
                            }
                            isUpdating = false
                        }
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(MdSpacing.xs))
                    Text(stringResource(R.string.remove_from_online_favorites))
                }
            }
        }
    }

    if (showCreateDialog) {
        FavoriteFolderEditorDialog(
            onConfirm = { newName, color ->
                if (!AuthStore.hasValidApiKey(context)) {
                    showCreateDialog = false
                    onDismiss()
                    onRequireLogin()
                    return@FavoriteFolderEditorDialog
                }
                scope.launch {
                    val createdId = CloudFavoritesStore.createFolder(newName, color)
                    if (createdId > 0) {
                        var favOk = cloudFavState
                        if (!favOk) {
                            when (CloudFavoritesStore.setCloudFavorite(context, gallery.id, true)) {
                                is CloudFavoriteResult.Success -> {
                                    cloudFavState = true
                                    favOk = true
                                    onCloudFavorited?.invoke(true)
                                }
                                CloudFavoriteResult.NotLoggedIn -> {
                                    showCreateDialog = false
                                    onDismiss()
                                    onRequireLogin()
                                    return@launch
                                }
                                else -> {
                                    onMessage(resources.getString(R.string.failed))
                                }
                            }
                        }
                        if (favOk) {
                            CloudFavoritesStore.setGalleryInFolder(snapshot, createdId, true)
                        }
                        reload()
                    } else {
                        onMessage(resources.getString(R.string.duplicated_name))
                    }
                    showCreateDialog = false
                }
            },
            onDismiss = { showCreateDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoriteFolderManageSheet(
    onMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    var folders by remember { mutableStateOf<List<Queries.FavoriteFolderTable.FolderRecord>>(emptyList()) }
    var editingFolder by remember { mutableStateOf<Queries.FavoriteFolderTable.FolderRecord?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var deletingFolder by remember { mutableStateOf<Queries.FavoriteFolderTable.FolderRecord?>(null) }

    suspend fun reload() {
        folders = CloudFavoritesStore.getAllFolders()
    }

    LaunchedEffect(Unit) { reload() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = MdSpacing.xs)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(Modifier.width(MdSpacing.sm))
                Text(
                    text = stringResource(R.string.fav_folder_manage_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.weight(1f)
                )
            }

            if (folders.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_entry_found),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = MdSpacing.md, horizontal = MdSpacing.xs)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 340.dp),
                    contentPadding = PaddingValues(vertical = MdSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(folders, key = { it.id }) { folder ->
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingFolder = folder }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = MdSpacing.md, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color(folder.color))
                                )
                                Spacer(Modifier.width(MdSpacing.sm))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = folder.name,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = stringResource(R.string.galleries_count_format, folder.count),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { editingFolder = folder }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.edit))
                                }
                                IconButton(onClick = { deletingFolder = folder }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.delete))
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

            Button(
                onClick = { showCreateDialog = true },
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(MdSpacing.xs))
                Text(stringResource(R.string.fav_folder_new))
            }
        }
    }

    if (showCreateDialog) {
        FavoriteFolderEditorDialog(
            onConfirm = { newName, color ->
                scope.launch {
                    val created = CloudFavoritesStore.createFolder(newName, color)
                    if (created <= 0) {
                        onMessage(resources.getString(R.string.duplicated_name))
                    } else {
                        reload()
                    }
                    showCreateDialog = false
                }
            },
            onDismiss = { showCreateDialog = false }
        )
    }

    editingFolder?.let { target ->
        FavoriteFolderEditorDialog(
            initialFolder = target,
            onConfirm = { newName, color ->
                scope.launch {
                    val ok = CloudFavoritesStore.renameFolder(target.id, newName, color)
                    if (!ok) onMessage(resources.getString(R.string.duplicated_name))
                    else reload()
                    editingFolder = null
                }
            },
            onDismiss = { editingFolder = null }
        )
    }

    deletingFolder?.let { target ->
        Md3ConfirmDialog(
            title = stringResource(R.string.delete),
            message = stringResource(R.string.fav_folder_delete_confirm, target.name),
            icon = Icons.Rounded.Delete,
            isDestructive = true,
            confirmText = stringResource(R.string.yes),
            dismissText = stringResource(R.string.no),
            onConfirm = {
                deletingFolder = null
                scope.launch {
                    CloudFavoritesStore.deleteFolder(target.id)
                    reload()
                }
            },
            onDismiss = { deletingFolder = null }
        )
    }
}
