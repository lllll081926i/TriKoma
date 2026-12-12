package com.maxwai.nclientv3.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.text.format.Formatter
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.maxwai.nclientv3.BuildConfig
import com.maxwai.nclientv3.R
import com.maxwai.nclientv3.settings.Global
import com.maxwai.nclientv3.ui.theme.MdSpacing
import com.maxwai.nclientv3.ui.theme.NClientMotion
import com.maxwai.nclientv3.utility.LogUtility
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.regex.Pattern

/**
 * 私人仓库 Release 元数据与更新检查状态管理（MD3 Compose 弹窗驱动）。
 */
object AppUpdateManager {
    const val REPO_OWNER = "lllll081926i"
    const val REPO_NAME = "NClientV4"
    const val RELEASES_API_URL = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases"
    const val RELEASES_PAGE_URL = "https://github.com/$REPO_OWNER/$REPO_NAME/releases"
    const val LATEST_RELEASE_URL = "https://github.com/$REPO_OWNER/$REPO_NAME/releases/latest"

    private val VERSION_PATTERN = Pattern.compile("(\\d+)\\.(\\d+)\\.(\\d+)(?:-((?:pre|rc)\\d+))?")
    private val managerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    data class ReleaseAssetInfo(
        val name: String,
        val downloadUrl: String,
        val sizeBytes: Long
    )

    data class ReleaseInfo(
        val tagName: String,
        val title: String,
        val notes: String,
        val htmlUrl: String,
        val isPrerelease: Boolean,
        val matchedAsset: ReleaseAssetInfo?
    )

    data class UpdateUiState(
        val isChecking: Boolean = false,
        val release: ReleaseInfo? = null,
        val isDownloading: Boolean = false,
        val downloadedBytes: Long = 0L,
        val totalBytes: Long = -1L,
        val errorMessage: String? = null
    ) {
        val progress: Float?
            get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else null
    }

    private val _state = MutableStateFlow(UpdateUiState())
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    fun dismiss() {
        if (!_state.value.isDownloading) {
            _state.update { it.copy(release = null, errorMessage = null, downloadedBytes = 0L, totalBytes = -1L) }
        }
    }

    fun checkForUpdates(
        context: Context,
        silent: Boolean,
        onStatusMessage: ((String) -> Unit)? = null
    ) {
        val appContext = context.applicationContext
        if (_state.value.isChecking) return
        _state.update { it.copy(isChecking = true, errorMessage = null) }

        managerScope.launch {
            try {
                val includePrerelease = Global.isEnableBeta()
                val req = Request.Builder()
                    .url(RELEASES_API_URL)
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "NClientV4/${BuildConfig.VERSION_NAME}")
                    .build()

                val parsed: ReleaseInfo? = Global.getClient(appContext).newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("HTTP ${resp.code}")
                    }
                    val body = resp.body.string()
                    parseLatestRelease(body, includePrerelease)
                }

                withContext(Dispatchers.Main) {
                    _state.update { it.copy(isChecking = false) }
                    if (parsed != null && isNewerVersion(parsed.tagName, BuildConfig.VERSION_NAME)) {
                        _state.update { it.copy(release = parsed, errorMessage = null) }
                    } else if (!silent) {
                        onStatusMessage?.invoke(appContext.getString(R.string.no_updates_found))
                    }
                }
            } catch (e: Exception) {
                LogUtility.w("Update check failed", e)
                withContext(Dispatchers.Main) {
                    _state.update { it.copy(isChecking = false) }
                    if (!silent) {
                        onStatusMessage?.invoke(appContext.getString(R.string.error_retrieving))
                    }
                }
            }
        }
    }

    private var activeDownloadJob: kotlinx.coroutines.Job? = null
    private var activeDownloadCall: okhttp3.Call? = null

    fun cancelDownload() {
        activeDownloadCall?.cancel()
        activeDownloadCall = null
        activeDownloadJob?.cancel()
        activeDownloadJob = null
        _state.update { it.copy(isDownloading = false, downloadedBytes = 0L, errorMessage = null) }
    }

    fun downloadAndInstall(context: Context, release: ReleaseInfo) {
        val asset = release.matchedAsset
        if (asset == null) {
            openReleasePage(context, release.htmlUrl)
            return
        }
        val appContext = context.applicationContext
        if (_state.value.isDownloading) return
        _state.update { it.copy(isDownloading = true, downloadedBytes = 0L, totalBytes = asset.sizeBytes, errorMessage = null) }

        activeDownloadJob = managerScope.launch {
            try {
                val updateDir = File(appContext.cacheDir, "updates").apply { mkdirs() }
                val safeName = asset.name.ifBlank { "NClientV4_${release.tagName}.apk" }
                val targetFile = File(updateDir, safeName)
                if (targetFile.exists()) targetFile.delete()

                val req = Request.Builder()
                    .url(asset.downloadUrl)
                    .header("User-Agent", "NClientV4/${BuildConfig.VERSION_NAME}")
                    .build()

                val call = Global.getClient(appContext).newCall(req)
                activeDownloadCall = call
                call.execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                    val body = resp.body
                    val total = body.contentLength().takeIf { it > 0 } ?: asset.sizeBytes
                    _state.update { it.copy(totalBytes = total) }

                    body.byteStream().use { input ->
                        FileOutputStream(targetFile).use { output ->
                            val buffer = ByteArray(64 * 1024)
                            var copied = 0L
                            var lastNotify = 0L
                            while (true) {
                                kotlinx.coroutines.currentCoroutineContext().ensureActive()
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                copied += read
                                val now = android.os.SystemClock.uptimeMillis()
                                if (now - lastNotify >= 80L) {
                                    lastNotify = now
                                    _state.update { it.copy(downloadedBytes = copied) }
                                }
                            }
                            output.flush()
                            _state.update { it.copy(downloadedBytes = copied) }
                        }
                    }
                }
                activeDownloadCall = null

                val signatureCompatible = verifyApkSignatureCompatibility(appContext, targetFile)
                if (!signatureCompatible) {
                    runCatching { targetFile.delete() }
                    withContext(Dispatchers.Main) {
                        _state.update {
                            it.copy(
                                isDownloading = false,
                                errorMessage = appContext.getString(R.string.update_signature_mismatch)
                            )
                        }
                    }
                    return@launch
                }

                withContext(Dispatchers.Main) {
                    _state.update { it.copy(isDownloading = false, release = null) }
                    launchApkInstaller(appContext, targetFile)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                activeDownloadCall = null
                runCatching { File(File(appContext.cacheDir, "updates"), asset.name.ifBlank { "NClientV4_${release.tagName}.apk" }).delete() }
                withContext(Dispatchers.Main) {
                    _state.update { it.copy(isDownloading = false, downloadedBytes = 0L) }
                }
            } catch (e: Exception) {
                activeDownloadCall = null
                runCatching { File(File(appContext.cacheDir, "updates"), asset.name.ifBlank { "NClientV4_${release.tagName}.apk" }).delete() }
                LogUtility.e("Update download failed", e)
                withContext(Dispatchers.Main) {
                    _state.update {
                        it.copy(
                            isDownloading = false,
                            errorMessage = appContext.getString(R.string.download_update_failed)
                        )
                    }
                }
            }
        }
    }

    fun openReleasePage(context: Context, url: String = LATEST_RELEASE_URL) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url.ifBlank { LATEST_RELEASE_URL }))
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    @Suppress("DEPRECATION")
    private fun verifyApkSignatureCompatibility(context: Context, apkFile: File): Boolean {
        return runCatching {
            val pm = context.packageManager
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                android.content.pm.PackageManager.GET_SIGNATURES
            }
            val archiveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(apkFile.absolutePath, android.content.pm.PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
            } ?: return false

            if (archiveInfo.packageName != context.packageName) {
                LogUtility.w("APK package mismatch: ${archiveInfo.packageName} vs ${context.packageName}")
                return false
            }

            val installedInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(context.packageName, android.content.pm.PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                pm.getPackageInfo(context.packageName, flags)
            }

            val archiveDigests = extractCertSha256Set(archiveInfo)
            val installedDigests = extractCertSha256Set(installedInfo)
            if (archiveDigests.isEmpty() || installedDigests.isEmpty()) return true
            val match = archiveDigests.any { it in installedDigests }
            if (!match) {
                LogUtility.w("APK signature mismatch: installed=$installedDigests archive=$archiveDigests")
            }
            match
        }.getOrElse { e ->
            LogUtility.w("Unable to pre-check APK signature", e)
            true
        }
    }

    @Suppress("DEPRECATION")
    private fun extractCertSha256Set(info: android.content.pm.PackageInfo): Set<String> {
        val sigs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val si = info.signingInfo ?: return emptySet()
            if (si.hasMultipleSigners()) si.apkContentsSigners else si.signingCertificateHistory
        } else {
            info.signatures
        } ?: return emptySet()

        val md = java.security.MessageDigest.getInstance("SHA-256")
        return sigs.mapTo(HashSet()) { sig ->
            md.reset()
            md.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        }
    }

    @SuppressLint("RequestInstallPackagesPolicy")
    private fun launchApkInstaller(context: Context, file: File) {
        val appContext = context.applicationContext
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !appContext.packageManager.canRequestPackageInstalls()) {
                val permIntent = Intent(
                    android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${appContext.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                appContext.startActivity(permIntent)
                return
            }
            val apkUri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.provider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
        }.onFailure { e ->
            LogUtility.e("Failed launching APK installer", e)
        }
    }

    private fun parseLatestRelease(jsonStr: String, includePrerelease: Boolean): ReleaseInfo? {
        val trimmed = jsonStr.trim()
        if (!trimmed.startsWith("[")) return null
        val arr = JSONArray(trimmed)
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            if (obj.optBoolean("draft", false)) continue
            val isPre = obj.optBoolean("prerelease", false)
            if (isPre && !includePrerelease) continue
            val tag = obj.optString("tag_name", "").trim()
            if (tag.isEmpty()) continue
            val title = obj.optString("name", tag).ifBlank { tag }
            val body = cleanReleaseNotes(obj.optString("body", ""), tag)
            val htmlUrl = obj.optString("html_url", LATEST_RELEASE_URL).ifBlank { LATEST_RELEASE_URL }
            val asset = pickBestApkAsset(obj.optJSONArray("assets"))
            return ReleaseInfo(
                tagName = tag,
                title = title,
                notes = body,
                htmlUrl = htmlUrl,
                isPrerelease = isPre,
                matchedAsset = asset
            )
        }
        return null
    }

    private fun pickBestApkAsset(assets: JSONArray?): ReleaseAssetInfo? {
        if (assets == null || assets.length() == 0) return null
        val apks = ArrayList<ReleaseAssetInfo>()
        val isPre28 = BuildConfig.FLAVOR == "pre28"
        for (i in 0 until assets.length()) {
            val item: JSONObject = assets.optJSONObject(i) ?: continue
            val name = item.optString("name", "")
            val url = item.optString("browser_download_url", "")
            if (!name.endsWith(".apk", ignoreCase = true) || url.isBlank()) continue
            if (isPre28 && !name.contains("pre28", ignoreCase = true)) continue
            if (!isPre28 && name.contains("pre28", ignoreCase = true)) continue
            apks.add(ReleaseAssetInfo(name = name, downloadUrl = url, sizeBytes = item.optLong("size", -1L)))
        }
        if (apks.isEmpty()) return null

        val abis = Build.SUPPORTED_ABIS.map { it.lowercase() }
        for (abi in abis) {
            apks.firstOrNull { it.name.contains(abi, ignoreCase = true) }?.let { return it }
        }
        return apks.firstOrNull { it.name.contains("universal", ignoreCase = true) } ?: apks.first()
    }

    private fun cleanReleaseNotes(raw: String, tag: String): String {
        return raw
            .replace("\r\n", "\n")
            .replace("## NClientV4 $tag", "")
            .replace("NClientV4 $tag", "")
            .replace("## NClientV3 $tag", "")
            .replace("NClientV3 $tag", "")
            .replace(Regex("(\\n\\s*){3,}"), "\n\n")
            .trim()
    }

    fun isNewerVersion(candidate: String, current: String): Boolean {
        val cur = parseSemVer(current) ?: return false
        val next = parseSemVer(candidate) ?: return false
        for (i in 0..2) {
            if (next.nums[i] != cur.nums[i]) return next.nums[i] > cur.nums[i]
        }
        if (cur.suffix == null && next.suffix == null) return false
        if (cur.suffix == null) return false
        if (next.suffix == null) return true
        return comparePrerelease(next.suffix, cur.suffix) > 0
    }

    private fun comparePrerelease(a: String, b: String): Int {
        val tokenRegex = Regex("(\\d+|[^\\d]+)")
        val tokensA = tokenRegex.findAll(a).map { it.value }.toList()
        val tokensB = tokenRegex.findAll(b).map { it.value }.toList()
        val len = maxOf(tokensA.size, tokensB.size)
        for (i in 0 until len) {
            val ta = tokensA.getOrNull(i) ?: return -1
            val tb = tokensB.getOrNull(i) ?: return 1
            val na = ta.toLongOrNull()
            val nb = tb.toLongOrNull()
            val cmp = if (na != null && nb != null) na.compareTo(nb) else ta.compareTo(tb, ignoreCase = true)
            if (cmp != 0) return cmp
        }
        return 0
    }

    private data class SemVer(val nums: IntArray, val suffix: String?)

    private fun parseSemVer(version: String): SemVer? {
        val m = VERSION_PATTERN.matcher(version)
        if (!m.find()) return null
        return SemVer(
            nums = intArrayOf(
                m.group(1)?.toIntOrNull() ?: return null,
                m.group(2)?.toIntOrNull() ?: return null,
                m.group(3)?.toIntOrNull() ?: return null
            ),
            suffix = m.group(4)
        )
    }
}

/**
 * 现代化 Material Design 3 应用更新弹窗：
 * 展示版本跃迁胶囊、ABI 匹配包信息、可滚动更新日志、平滑下载进度条以及一键跳转私库 Release。
 */
@Composable
fun AppUpdateDialogHost() {
    val context = LocalContext.current
    val state by AppUpdateManager.state.collectAsState()
    val release = state.release ?: return
    val scope = rememberCoroutineScope()

    val cleanCurrent = BuildConfig.VERSION_NAME.substringBefore("-")
    val cleanNext = release.tagName.removePrefix("v").removePrefix("V")
    val animatedProgress by animateFloatAsState(
        targetValue = state.progress ?: 0f,
        animationSpec = NClientMotion.snappySpring(),
        label = "updateDownloadProgress"
    )

    AlertDialog(
        onDismissRequest = { if (!state.isDownloading) AppUpdateManager.dismiss() },
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        icon = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (release.isPrerelease) Icons.Rounded.NewReleases else Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        },
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(
                        if (release.isPrerelease) R.string.new_beta_version_found else R.string.new_version_found
                    ),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = stringResource(R.string.update_version_transition, cleanCurrent, "v$cleanNext"),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(MdSpacing.sm)
            ) {
                // 更新日志卡片（可滚动）
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(MdSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.update_changelog_label),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = release.notes.ifBlank { stringResource(R.string.update_no_notes) },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp, max = 220.dp)
                                .verticalScroll(rememberScrollState())
                        )
                    }
                }

                // 匹配的 ABI 安装包信息
                release.matchedAsset?.let { asset ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = asset.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (asset.sizeBytes > 0) {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = Formatter.formatShortFileSize(context, asset.sizeBytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // 实时下载进度区
                AnimatedVisibility(
                    visible = state.isDownloading,
                    enter = expandVertically(NClientMotion.snappySpring()) + fadeIn(),
                    exit = shrinkVertically(NClientMotion.snappySpring()) + fadeOut()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.update_downloading),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val pctText = state.progress?.let { "${(it * 100).toInt()}%" }
                                ?: Formatter.formatShortFileSize(context, state.downloadedBytes)
                            Text(
                                text = pctText,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (state.progress != null) {
                            LinearProgressIndicator(
                                progress = { animatedProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                            )
                        }
                    }
                }

                // 下载失败提示
                AnimatedVisibility(
                    visible = state.errorMessage != null,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            AnimatedContent(
                targetState = state.errorMessage != null,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "updatePrimaryAction"
            ) { hasError ->
                Button(
                    enabled = !state.isDownloading,
                    onClick = { AppUpdateManager.downloadAndInstall(context, release) },
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(
                        imageVector = if (hasError) Icons.Rounded.Refresh else Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (hasError) R.string.update_retry_download else R.string.update_download_install
                        )
                    )
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(
                    enabled = !state.isDownloading,
                    onClick = { AppUpdateManager.openReleasePage(context, release.htmlUrl) }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.update_open_release_page))
                }
                if (state.isDownloading) {
                    FilledTonalButton(
                        onClick = { AppUpdateManager.cancelDownload() },
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(stringResource(android.R.string.cancel))
                    }
                } else {
                    FilledTonalButton(
                        onClick = { AppUpdateManager.dismiss() },
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(stringResource(R.string.update_later))
                    }
                }
            }
        }
    )
}
