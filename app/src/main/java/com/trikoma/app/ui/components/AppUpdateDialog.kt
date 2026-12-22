package com.trikoma.app.ui.components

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
import com.trikoma.app.BuildConfig
import com.trikoma.app.R
import com.trikoma.app.settings.Global
import com.trikoma.app.settings.ProxyManager
import com.trikoma.app.ui.theme.MdSpacing
import com.trikoma.app.ui.theme.NClientMotion
import com.trikoma.app.utility.LogUtility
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
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

/**
 * GitHub Release 元数据与更新检查状态管理（MD3 Compose 弹窗驱动）。
 * - 独立 OkHttpClient（遵循应用代理配置，不携带站内鉴权拦截器，下载不设 40s 硬超时）
 * - 支持 GitHub API + `releases/latest` 重定向零限额兜底
 * - 镜像下载自动校验 APK Magic Bytes（PK\x03\x04），防 HTML 错误页误判，失败自动回退直连
 * - 支持断点/已下载校验缓存复用，授权「安装未知应用」返回后一键秒装
 */
object AppUpdateManager {
    const val REPO_OWNER = "lllll081926i"
    const val REPO_NAME = "TriKoma"
    const val RELEASES_API_URL = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases?per_page=10"
    const val RELEASES_PAGE_URL = "https://github.com/$REPO_OWNER/$REPO_NAME/releases"
    const val LATEST_RELEASE_URL = "https://github.com/$REPO_OWNER/$REPO_NAME/releases/latest"

    const val DEFAULT_GITHUB_MIRROR = "https://gh-proxy.com/"
    private const val BACKUP_GITHUB_MIRROR = "https://gh-proxy.org/"
    private const val KEY_GITHUB_MIRROR_URL = "github_update_mirror_url"
    private const val KEY_LAST_AUTO_CHECK_MS = "last_auto_update_check_ms"
    internal const val AUTO_CHECK_INTERVAL_MS = 12L * 3600L * 1000L

    internal fun normalizeMirrorUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return ""
        // 仅允许 HTTPS 镜像源，拒绝明文 HTTP 镜像以防 APK 更新劫持
        if (trimmed.startsWith("http://", ignoreCase = true)) return ""
        val withScheme = if (trimmed.startsWith("https://", ignoreCase = true)) {
            trimmed
        } else if (trimmed.contains("://")) {
            return ""
        } else {
            "https://$trimmed"
        }
        return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
    }

    internal fun shouldPerformAutoCheck(lastCheckMs: Long, nowMs: Long): Boolean {
        if (lastCheckMs <= 0L) return true
        return (nowMs - lastCheckMs) >= AUTO_CHECK_INTERVAL_MS
    }

    fun getMirrorUrl(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences("Settings", Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_GITHUB_MIRROR_URL)) return DEFAULT_GITHUB_MIRROR
        return normalizeMirrorUrl(prefs.getString(KEY_GITHUB_MIRROR_URL, "").orEmpty())
    }

    fun setMirrorUrl(context: Context, rawUrl: String) {
        val normalized = normalizeMirrorUrl(rawUrl)
        context.applicationContext
            .getSharedPreferences("Settings", Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_GITHUB_MIRROR_URL, normalized)
            .apply()
    }

    private fun buildUpdateClient(context: Context, forDownload: Boolean, followRedirects: Boolean = true): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .followRedirects(followRedirects)
            .followSslRedirects(followRedirects)
            .retryOnConnectionFailure(true)
        if (forDownload) {
            builder
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(45, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .callTimeout(0, TimeUnit.SECONDS)
        } else {
            builder
                .connectTimeout(6, TimeUnit.SECONDS)
                .readTimeout(8, TimeUnit.SECONDS)
                .callTimeout(10, TimeUnit.SECONDS)
        }
        return ProxyManager.applyProxy(builder, context.applicationContext).build()
    }

    private fun buildCandidateDownloadUrls(context: Context, originalUrl: String): List<String> {
        val clean = originalUrl.trim()
        val mirror = getMirrorUrl(context)
        val urls = LinkedHashSet<String>()
        if (mirror.isNotBlank()) {
            urls.add(mirror + clean)
            if (mirror.equals(DEFAULT_GITHUB_MIRROR, ignoreCase = true)) {
                urls.add(BACKUP_GITHUB_MIRROR + clean)
            }
        }
        urls.add(clean)
        return urls.toList()
    }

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
        val cachedApkPath: String? = null,
        val errorMessage: String? = null
    ) {
        val progress: Float?
            get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else null
    }

    private val _state = MutableStateFlow(UpdateUiState())
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    fun dismiss() {
        if (!_state.value.isDownloading) {
            _state.update {
                it.copy(
                    release = null,
                    errorMessage = null,
                    downloadedBytes = 0L,
                    totalBytes = -1L,
                    cachedApkPath = null
                )
            }
        }
    }

    fun checkForUpdates(
        context: Context,
        silent: Boolean,
        onStatusMessage: ((String) -> Unit)? = null
    ) {
        val appContext = context.applicationContext
        if (silent) {
            if (!Global.shouldCheckForUpdates(appContext)) return
            val prefs = appContext.getSharedPreferences("Settings", Context.MODE_PRIVATE)
            val now = System.currentTimeMillis()
            val lastCheck = prefs.getLong(KEY_LAST_AUTO_CHECK_MS, 0L)
            if (!shouldPerformAutoCheck(lastCheck, now)) return
            prefs.edit().putLong(KEY_LAST_AUTO_CHECK_MS, now).apply()
        }
        if (_state.value.isChecking) return
        _state.update { it.copy(isChecking = true, errorMessage = null) }

        managerScope.launch {
            try {
                val includePrerelease = Global.isEnableBeta()
                val parsed: ReleaseInfo? = fetchLatestReleaseWithFallback(appContext, includePrerelease)

                withContext(Dispatchers.Main) {
                    _state.update { it.copy(isChecking = false) }
                    if (parsed != null && isNewerVersion(parsed.tagName, BuildConfig.VERSION_NAME)) {
                        val readyApk = findReadyCachedApk(appContext, parsed)?.absolutePath
                        _state.update {
                            it.copy(
                                release = parsed,
                                cachedApkPath = readyApk,
                                errorMessage = null
                            )
                        }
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

    private suspend fun <T> raceCalls(
        urls: List<String>,
        client: OkHttpClient,
        buildRequest: (String) -> Request,
        parseResponse: (okhttp3.Response) -> T?
    ): Pair<T?, Exception?> = kotlinx.coroutines.coroutineScope {
        if (urls.isEmpty()) return@coroutineScope null to null
        val winner = kotlinx.coroutines.CompletableDeferred<T?>()
        val calls = java.util.concurrent.CopyOnWriteArrayList<okhttp3.Call>()
        val remaining = java.util.concurrent.atomic.AtomicInteger(urls.size)
        val lastError = java.util.concurrent.atomic.AtomicReference<Exception?>(null)

        val jobs = urls.map { url ->
            launch(Dispatchers.IO) {
                try {
                    val call = client.newCall(buildRequest(url))
                    calls.add(call)
                    call.execute().use { resp ->
                        val parsed = parseResponse(resp)
                        if (parsed != null && winner.complete(parsed)) {
                            calls.forEach { if (it !== call) it.cancel() }
                        }
                    }
                } catch (e: Exception) {
                    if (!winner.isCompleted) {
                        LogUtility.w("Update check candidate failed ($url): ${e.message}")
                        lastError.set(e)
                    }
                } finally {
                    if (remaining.decrementAndGet() == 0 && !winner.isCompleted) {
                        winner.complete(null)
                    }
                }
            }
        }

        val result = winner.await()
        jobs.forEach { it.cancel() }
        result to lastError.get()
    }

    private suspend fun fetchLatestReleaseWithFallback(appContext: Context, includePrerelease: Boolean): ReleaseInfo? {
        val client = buildUpdateClient(appContext, forDownload = false)
        val mirror = getMirrorUrl(appContext)
        var lastError: Exception? = null

        // 1. Primary: GitHub Releases API（直连短超时，不向文件下载镜像发送 JSON API 请求以避免 404/HTML 无效请求）
        val (apiResult, apiErr) = raceCalls(
            urls = listOf(RELEASES_API_URL),
            client = client,
            buildRequest = { url ->
                Request.Builder()
                    .url(url)
                    .cacheControl(CacheControl.FORCE_NETWORK)
                    .header("Accept", "application/vnd.github+json")
                    .header("X-GitHub-Api-Version", "2022-11-28")
                    .header("User-Agent", "TriKoma/${BuildConfig.VERSION_NAME}")
                    .build()
            },
            parseResponse = { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                parseLatestRelease(resp.body.string(), includePrerelease)
            }
        )
        if (apiResult != null) return apiResult
        if (apiErr != null) lastError = apiErr

        // 2. Fallback: GitHub /releases/latest HTTP 302 redirect (zero API rate-limit)
        val noRedirectClient = buildUpdateClient(appContext, forDownload = false, followRedirects = false)
        val redirectCandidates = LinkedHashSet<String>().apply {
            add(LATEST_RELEASE_URL)
            if (mirror.isNotBlank()) add(mirror + LATEST_RELEASE_URL)
        }.toList()
        val (redirectResult, redirectErr) = raceCalls(
            urls = redirectCandidates,
            client = noRedirectClient,
            buildRequest = { url ->
                Request.Builder()
                    .url(url)
                    .cacheControl(CacheControl.FORCE_NETWORK)
                    .header("User-Agent", "TriKoma/${BuildConfig.VERSION_NAME}")
                    .build()
            },
            parseResponse = { resp ->
                val location = resp.header("Location").orEmpty()
                val tag = extractTagFromReleaseLocation(location)
                if (!tag.isNullOrBlank()) synthesizeReleaseFromTag(tag) else null
            }
        )
        if (redirectResult != null) return redirectResult
        if (redirectErr != null) lastError = redirectErr

        if (lastError != null) throw lastError
        return null
    }

    internal fun extractTagFromReleaseLocation(location: String): String? {
        val marker = "/releases/tag/"
        val idx = location.indexOf(marker)
        if (idx < 0) return null
        val tail = location.substring(idx + marker.length)
            .substringBefore("?")
            .substringBefore("#")
            .trim('/')
        return tail.takeIf { it.isNotBlank() && VERSION_PATTERN.matcher(it).find() }
    }

    private fun synthesizeReleaseFromTag(tag: String): ReleaseInfo {
        val ver = tag.removePrefix("v").removePrefix("V")
        val abi = pickPreferredAbiTag()
        val preSuffix = if (BuildConfig.FLAVOR == "pre28") "_pre28" else ""
        val apkName = "TriKoma_${ver}_${abi}${preSuffix}.apk"
        val downloadUrl = "https://github.com/$REPO_OWNER/$REPO_NAME/releases/download/$tag/$apkName"
        return ReleaseInfo(
            tagName = tag,
            title = "TriKoma $tag",
            notes = "",
            htmlUrl = "https://github.com/$REPO_OWNER/$REPO_NAME/releases/tag/$tag",
            isPrerelease = tag.contains("-pre", ignoreCase = true) || tag.contains("-rc", ignoreCase = true),
            matchedAsset = ReleaseAssetInfo(name = apkName, downloadUrl = downloadUrl, sizeBytes = -1L)
        )
    }

    private fun pickPreferredAbiTag(): String {
        for (abi in Build.SUPPORTED_ABIS) {
            when (abi.lowercase()) {
                "arm64-v8a" -> return "arm64-v8a"
                "armeabi-v7a" -> return "armeabi-v7a"
            }
        }
        return "universal"
    }

    private fun isValidApkZipHeader(file: File): Boolean {
        if (!file.exists() || file.length() < 1024L * 100L) return false
        return runCatching {
            FileInputStream(file).use { fis ->
                val magic = ByteArray(4)
                fis.read(magic) == 4 &&
                    magic[0] == 0x50.toByte() &&
                    magic[1] == 0x4B.toByte() &&
                    magic[2] == 0x03.toByte() &&
                    magic[3] == 0x04.toByte()
            }
        }.getOrDefault(false)
    }

    private fun findReadyCachedApk(appContext: Context, release: ReleaseInfo): File? {
        val asset = release.matchedAsset ?: return null
        val updateDir = File(appContext.cacheDir, "updates")
        val safeName = asset.name.ifBlank { "TriKoma_${release.tagName}.apk" }
        val file = File(updateDir, safeName)
        if (!file.exists()) return null
        if (asset.sizeBytes > 0L && file.length() != asset.sizeBytes) return null
        if (!isValidApkZipHeader(file)) return null
        if (!verifyApkSignatureCompatibility(appContext, file)) return null
        return file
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

        // Fast path: APK already downloaded and verified (e.g. returning after granting install permission)
        val alreadyReady = findReadyCachedApk(appContext, release)
        if (alreadyReady != null) {
            val canInstallNow = Build.VERSION.SDK_INT < Build.VERSION_CODES.O || appContext.packageManager.canRequestPackageInstalls()
            _state.update {
                it.copy(
                    cachedApkPath = alreadyReady.absolutePath,
                    errorMessage = if (canInstallNow) null else appContext.getString(R.string.update_grant_install_permission),
                    release = if (canInstallNow) null else it.release
                )
            }
            launchApkInstaller(appContext, alreadyReady)
            return
        }

        _state.update { it.copy(isDownloading = true, downloadedBytes = 0L, totalBytes = asset.sizeBytes, errorMessage = null) }

        activeDownloadJob = managerScope.launch {
            val updateDir = File(appContext.cacheDir, "updates").apply { mkdirs() }
            val safeName = asset.name.ifBlank { "TriKoma_${release.tagName}.apk" }
            val targetFile = File(updateDir, safeName)
            val partFile = File(updateDir, "$safeName.part")
            try {
                // Clean up stale update APKs from previous versions
                updateDir.listFiles()?.forEach { old ->
                    if (old.name != safeName) runCatching { old.delete() }
                }
                if (targetFile.exists()) targetFile.delete()
                if (partFile.exists()) partFile.delete()

                val downloadClient = buildUpdateClient(appContext, forDownload = true)
                val candidateUrls = buildCandidateDownloadUrls(appContext, asset.downloadUrl)
                var lastErr: Exception? = null
                var downloadedOk = false
                for (downloadUrl in candidateUrls) {
                    kotlinx.coroutines.currentCoroutineContext().ensureActive()
                    if (partFile.exists()) partFile.delete()
                    try {
                        val req = Request.Builder()
                            .url(downloadUrl)
                            .cacheControl(CacheControl.FORCE_NETWORK)
                            .header("User-Agent", "TriKoma/${BuildConfig.VERSION_NAME}")
                            .build()
                        val call = downloadClient.newCall(req)
                        activeDownloadCall = call
                        call.execute().use { resp ->
                            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                            val contentType = resp.header("Content-Type").orEmpty()
                            if (contentType.startsWith("text/html", ignoreCase = true)) {
                                throw IllegalStateException("Mirror returned HTML instead of APK")
                            }
                            val body = resp.body
                            val total = body.contentLength().takeIf { it > 0 } ?: asset.sizeBytes
                            _state.update { it.copy(totalBytes = total, downloadedBytes = 0L) }

                            body.byteStream().use { input ->
                                FileOutputStream(partFile).use { output ->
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
                        if (isValidApkZipHeader(partFile)) {
                            if (asset.sizeBytes > 0L && partFile.length() != asset.sizeBytes) {
                                throw IllegalStateException("Incomplete APK (${partFile.length()} != ${asset.sizeBytes})")
                            }
                            downloadedOk = true
                            break
                        } else {
                            throw IllegalStateException("Invalid APK magic header")
                        }
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        LogUtility.w("Update mirror attempt failed ($downloadUrl): ${e.message}")
                        lastErr = e
                    }
                }
                activeDownloadCall = null
                if (!downloadedOk) throw lastErr ?: IllegalStateException("Download failed")

                val signatureCompatible = verifyApkSignatureCompatibility(appContext, partFile)
                if (!signatureCompatible) {
                    runCatching { partFile.delete() }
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

                if (!partFile.renameTo(targetFile)) {
                    partFile.copyTo(targetFile, overwrite = true)
                    runCatching { partFile.delete() }
                }

                withContext(Dispatchers.Main) {
                    val canInstallNow = Build.VERSION.SDK_INT < Build.VERSION_CODES.O || appContext.packageManager.canRequestPackageInstalls()
                    _state.update {
                        it.copy(
                            isDownloading = false,
                            cachedApkPath = targetFile.absolutePath,
                            errorMessage = if (canInstallNow) null else appContext.getString(R.string.update_grant_install_permission),
                            release = if (canInstallNow) null else it.release
                        )
                    }
                    launchApkInstaller(appContext, targetFile)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                activeDownloadCall = null
                runCatching { partFile.delete() }
                withContext(Dispatchers.Main) {
                    _state.update { it.copy(isDownloading = false, downloadedBytes = 0L) }
                }
            } catch (e: Exception) {
                activeDownloadCall = null
                runCatching { partFile.delete() }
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
            if (archiveDigests.isEmpty() || installedDigests.isEmpty()) {
                LogUtility.w("APK signature digest empty: installed=${installedDigests.size} archive=${archiveDigests.size}")
                return false
            }
            val match = archiveDigests.any { it in installedDigests }
            if (!match) {
                LogUtility.w("APK signature mismatch: installed=$installedDigests archive=$archiveDigests")
            }
            match
        }.getOrElse { e ->
            LogUtility.w("Unable to pre-check APK signature (fail-closed)", e)
            false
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
            .replace("## TriKoma $tag", "")
            .replace("TriKoma $tag", "")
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
            val isReadyToInstall = !state.cachedApkPath.isNullOrBlank()
            val primaryMode = when {
                isReadyToInstall -> 2
                state.errorMessage != null -> 1
                else -> 0
            }
            AnimatedContent(
                targetState = primaryMode,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "updatePrimaryAction"
            ) { mode ->
                Button(
                    enabled = !state.isDownloading,
                    onClick = { AppUpdateManager.downloadAndInstall(context, release) },
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(
                        imageVector = when (mode) {
                            2 -> Icons.Rounded.SystemUpdate
                            1 -> Icons.Rounded.Refresh
                            else -> Icons.Rounded.Download
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            when (mode) {
                                2 -> R.string.update_install_now
                                1 -> R.string.update_retry_download
                                else -> R.string.update_download_install
                            }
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
