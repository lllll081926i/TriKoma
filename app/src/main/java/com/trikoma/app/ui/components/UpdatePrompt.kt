package com.trikoma.app.ui.components

import android.text.format.Formatter
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.trikoma.app.BuildConfig
import com.trikoma.app.R
import com.trikoma.app.ui.components.AppUpdateManager.ReleaseInfo
import com.trikoma.app.ui.components.AppUpdateManager.UpdateUiState
import com.trikoma.app.ui.theme.NClientMotion

internal fun updateAction(state: UpdateUiState): Int = when {
    state.release?.matchedAsset == null || state.errorMessage == R.string.update_signature_mismatch -> R.string.update_release_page
    state.cachedApkPath != null -> R.string.update_install_now
    state.errorMessage != null -> R.string.update_retry_download
    else -> R.string.update_download_install
}

@Composable
fun AppUpdateDialogHost() {
    val snapshot = AppUpdateManager.state.collectAsStateWithLifecycle()
    // 进度字节只在底部读取，日志和窗口不跟随每次网络写入重组。
    val release by remember { derivedStateOf { snapshot.value.release } }
    val content = release ?: return
    val context = LocalContext.current
    val fold = separatingFold()
    Dialog(
        onDismissRequest = AppUpdateManager::dismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        DisposableEffect(window) {
            window?.setWindowAnimations(0)
            window?.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            onDispose {}
        }
        val entrance = remember(content.tagName) { Animatable(0f) }
        LaunchedEffect(entrance) {
            entrance.animateTo(1f, tween(210, easing = NClientMotion.EmphasizedDecelerate))
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            Box(Modifier.matchParentSize()
                .graphicsLayer { alpha = entrance.value * 0.42f }
                .background(Color.Black)
                .pointerInput(Unit) { detectTapGestures { AppUpdateManager.dismiss() } })
            // 始终在一块连续可用的屏幕内居中，横向半折优先选择靠近手的下半屏。
            val region = when {
                fold == null -> Modifier
                fold.vertical && fold.useFirst(maxWidth) -> Modifier.absolutePadding(right = maxWidth - fold.start)
                fold.vertical -> Modifier.absolutePadding(left = fold.end)
                maxHeight - fold.end >= 240.dp -> Modifier.padding(top = fold.end)
                else -> Modifier.padding(bottom = maxHeight - fold.start)
            }
            Box(
                modifier = Modifier.fillMaxSize().then(region).safeDrawingPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                UpdateCard(
                    release = content,
                    snapshot = snapshot,
                    onDismiss = AppUpdateManager::dismiss,
                    onCancel = AppUpdateManager::cancelDownload,
                    onUpdate = { AppUpdateManager.downloadAndInstall(context, content) },
                    onOpen = { AppUpdateManager.openReleasePage(context, content.htmlUrl) },
                    modifier = Modifier.graphicsLayer {
                        alpha = entrance.value
                        translationY = ((1f - entrance.value) * 12.dp.toPx()).toInt().toFloat()
                    }
                )
            }
        }
    }
}

@Composable
internal fun UpdateCard(
    release: ReleaseInfo,
    snapshot: State<UpdateUiState>,
    onDismiss: () -> Unit,
    onCancel: () -> Unit,
    onUpdate: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val context = LocalContext.current
    val asset = release.matchedAsset
    val details = remember(asset, context) {
        val abi = listOf("arm64-v8a", "armeabi-v7a", "x86_64", "x86", "universal")
            .firstOrNull { asset?.name?.contains(it, ignoreCase = true) == true }
        val size = asset?.sizeBytes?.takeIf { it > 0 }?.let { Formatter.formatShortFileSize(context, it) }
        listOfNotNull(abi, size).joinToString("  ·  ")
    }
    Surface(
        modifier = modifier.widthIn(max = 480.dp).fillMaxWidth().heightIn(max = 540.dp),
        shape = RoundedCornerShape(28.dp),
        color = colors.surfaceContainerHigh
    ) {
        BoxWithConstraints {
            val compact = maxHeight < 300.dp || androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.4f
            val scroll = rememberScrollState()
            Column(
                Modifier.then(if (compact) Modifier.verticalScroll(scroll) else Modifier)
                    .padding(horizontal = 22.dp, vertical = 16.dp)
            ) {
                val body = if (compact) Modifier else Modifier.weight(1f, fill = false).verticalScroll(scroll)
                Column(body) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.SystemUpdate, contentDescription = null,
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(44.dp).background(colors.primaryContainer, CircleShape).padding(10.dp)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(if (release.isPrerelease) R.string.new_beta_version_found else R.string.new_version_found),
                                style = type.labelLarge, color = colors.primary
                            )
                            Text(
                                "TriKoma " + release.tagName,
                                style = type.titleLarge, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.semantics { heading() }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        listOf(stringResource(R.string.update_version_current, BuildConfig.VERSION_NAME.substringBefore("-")), details)
                            .filter { it.isNotBlank() }.joinToString("  ·  "),
                        style = type.bodySmall, color = colors.onSurfaceVariant
                    )
                    HorizontalDivider(Modifier.padding(vertical = 16.dp), color = colors.outlineVariant)
                    Text(stringResource(R.string.update_changelog_label), style = type.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        release.notes.ifBlank { stringResource(R.string.update_no_notes) },
                        style = type.bodyMedium, color = colors.onSurfaceVariant
                    )
                    if (asset != null) {
                        TextButton(onClick = onOpen, contentPadding = PaddingValues(horizontal = 0.dp)) {
                            Text(stringResource(R.string.update_notes_more))
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    } else {
                        Text(stringResource(R.string.update_no_package), style = type.bodySmall,
                            modifier = Modifier.padding(vertical = 10.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
                UpdateActions(snapshot, onDismiss, onCancel, onUpdate, onOpen)
            }
        }
    }
}

@Composable
private fun UpdateActions(
    snapshot: State<UpdateUiState>,
    onDismiss: () -> Unit,
    onCancel: () -> Unit,
    onUpdate: () -> Unit,
    onOpen: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val state = snapshot.value
    if (state.busy) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 56.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val progress = state.progress.takeIf { state.isDownloading }
                val status = stringResource(if (state.isVerifying) R.string.update_verify else R.string.update_downloading)
                Text(status + (progress?.let { "  " + (it * 100).toInt() + "%" } ?: ""),
                    style = MaterialTheme.typography.labelLarge)
                if (progress == null) LinearProgressIndicator(Modifier.fillMaxWidth())
                else {
                    val value = animateFloatAsState(progress, tween(100), label = "updateProgress")
                    LinearProgressIndicator(progress = { value.value }, modifier = Modifier.fillMaxWidth())
                }
            }
            Spacer(Modifier.width(12.dp))
            TextButton(onClick = onCancel) { Text(stringResource(android.R.string.cancel)) }
        }
        return
    }
    state.errorMessage?.let { message ->
        Text(
            stringResource(message), style = MaterialTheme.typography.bodySmall,
            color = if (message == R.string.update_grant_install_permission) colors.onSurfaceVariant else colors.error,
            modifier = Modifier.heightIn(max = 80.dp).verticalScroll(rememberScrollState())
                .semantics { liveRegion = LiveRegionMode.Polite }.padding(bottom = 8.dp)
        )
    }
    val action = updateAction(state)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TextButton(onClick = onDismiss) { Text(stringResource(R.string.update_later)) }
        Button(onClick = if (action == R.string.update_release_page) onOpen else onUpdate) {
            Text(stringResource(action))
        }
    }
}
