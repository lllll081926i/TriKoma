package com.trikoma.app.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.trikoma.app.BuildConfig
import com.trikoma.app.R
import com.trikoma.app.settings.Global
import com.trikoma.app.settings.ProxyManager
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
 * - 支持已下载校验缓存复用，授权「安装未知应用」返回后一键秒装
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
        return nowMs < lastCheckMs || (nowMs - lastCheckMs) >= AUTO_CHECK_INTERVAL_MS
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
        val isVerifying: Boolean = false,
        val release: ReleaseInfo? = null,
        val isDownloading: Boolean = false,
        val downloadedBytes: Long = 0L,
        val totalBytes: Long = -1L,
        val cachedApkPath: String? = null,
        val errorMessage: Int? = null
    ) {
        val busy: Boolean get() = isVerifying || isDownloading
        val progress: Float?
            get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else null
    }

    private val _state = MutableStateFlow(UpdateUiState())
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    private val _checkStatus = MutableStateFlow<Int?>(null)
    val checkStatus: StateFlow<Int?> = _checkStatus.asStateFlow()

    fun dismiss() {
        _state.update { if (it.busy) it else UpdateUiState() }
    }

    fun checkForUpdates(context: Context, silent: Boolean) {
        if (BuildConfig.FLAVOR == "pre28" || _state.value.release != null) return
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences("Settings", Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (silent && (!Global.shouldCheckForUpdates(appContext) ||
                !shouldPerformAutoCheck(prefs.getLong(KEY_LAST_AUTO_CHECK_MS, 0L), now))) return
        val previous = _checkStatus.value
        if (previous == R.string.update_checking || !_checkStatus.compareAndSet(previous, R.string.update_checking)) return
        if (silent) prefs.edit().putLong(KEY_LAST_AUTO_CHECK_MS, now).apply()

        managerScope.launch {
            // 查询、文件读取和签名校验都在 IO 调度器完成，仅发布一次结果。
            val status = try {
                val parsed = fetchLatestReleaseWithFallback(appContext, Global.isEnableBeta())
                if (parsed != null && isNewerVersion(parsed.tagName, BuildConfig.VERSION_NAME)) {
                    val ready = findReadyCachedApk(appContext, parsed)
                    _state.value = UpdateUiState(release = parsed, cachedApkPath = ready?.absolutePath)
                    null
                } else R.string.no_updates_found
            } catch (e: Exception) {
                LogUtility.w("检查更新失败", e)
                R.string.error_retrieving
            }
            _checkStatus.value = if (silent) null else status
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
        return tail.takeIf { it.matches(Regex("[vV]?[0-9]+[.][0-9]+[.][0-9]+(?:-(?:pre|rc)[0-9]+)?")) }
    }

    private fun synthesizeReleaseFromTag(tag: String): ReleaseInfo {
        val ver = tag.removePrefix("v").removePrefix("V")
        val abi = pickPreferredAbiTag()
        val apkName = "TriKoma_${ver}_${abi}.apk"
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
    @Volatile private var activeDownloadCall: okhttp3.Call? = null

    fun cancelDownload() {
        val job = activeDownloadJob ?: return
        job.cancel()
        activeDownloadCall?.cancel()
        // 等旧任务停止写入后才重新启用下载按钮。
        job.invokeOnCompletion {
            _state.update { it.copy(isDownloading = false, isVerifying = false, downloadedBytes = 0L) }
        }
    }

    private suspend fun installVerified(context: Context, file: File) {
        val allowed = context.packageManager.canRequestPackageInstalls()
        withContext(Dispatchers.Main) {
            val launched = launchApkInstaller(context, file, allowed)
            _state.update {
                if (allowed && launched) UpdateUiState() else it.copy(
                    isDownloading = false,
                    isVerifying = false,
                    cachedApkPath = file.absolutePath,
                    errorMessage = if (launched) R.string.update_grant_install_permission
                        else R.string.update_cannot_install
                )
            }
        }
    }

    fun downloadAndInstall(context: Context, release: ReleaseInfo) {
        val asset = release.matchedAsset
        if (asset == null) {
            openReleasePage(context, release.htmlUrl)
            return
        }
        val appContext = context.applicationContext
        if (_state.value.busy || activeDownloadJob?.isActive == true) return
        val hasCache = _state.value.cachedApkPath != null
        _state.update {
            it.copy(isVerifying = hasCache, isDownloading = !hasCache, errorMessage = null,
                downloadedBytes = 0L, totalBytes = asset.sizeBytes)
        }
        activeDownloadJob = managerScope.launch {
            val updateDir = File(appContext.cacheDir, "updates")
            val safeName = asset.name.ifBlank { "TriKoma_${release.tagName}.apk" }
            val targetFile = File(updateDir, safeName)
            val partFile = File(updateDir, "$safeName.part.apk")
            try {
                val ready = if (hasCache) findReadyCachedApk(appContext, release) else null
                if (ready != null) {
                    installVerified(appContext, ready)
                    return@launch
                }
                ensureActive()
                _state.update {
                    it.copy(isVerifying = false, isDownloading = true, cachedApkPath = null,
                        downloadedBytes = 0L, totalBytes = asset.sizeBytes)
                }
                updateDir.mkdirs()
                // 仅清理更新目录里的旧包。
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

                ensureActive()
                _state.update { it.copy(isDownloading = false, isVerifying = true) }
                val signatureCompatible = verifyApkSignatureCompatibility(appContext, partFile)
                if (!signatureCompatible) {
                    runCatching { partFile.delete() }
                    _state.update { it.copy(isVerifying = false, errorMessage = R.string.update_signature_mismatch) }
                    return@launch
                }
                ensureActive()
                if (!partFile.renameTo(targetFile)) {
                    partFile.copyTo(targetFile, overwrite = true)
                    partFile.delete()
                }
                installVerified(appContext, targetFile)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                LogUtility.e("更新下载失败", e)
                _state.update {
                    it.copy(isDownloading = false, isVerifying = false,
                        errorMessage = R.string.download_update_failed)
                }
            } finally {
                activeDownloadCall = null
                runCatching { partFile.delete() }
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
    private fun launchApkInstaller(context: Context, file: File, allowed: Boolean): Boolean {
        val appContext = context.applicationContext
        return runCatching {
            if (!allowed) {
                val permIntent = Intent(
                    android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${appContext.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                appContext.startActivity(permIntent)
                return@runCatching
            }
            val apkUri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.provider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
        }.onFailure { e ->
            LogUtility.e("无法打开安装程序", e)
        }.isSuccess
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
        for (i in 0 until assets.length()) {
            val item: JSONObject = assets.optJSONObject(i) ?: continue
            val name = item.optString("name", "")
            val url = item.optString("browser_download_url", "")
            if (!name.endsWith(".apk", ignoreCase = true) || url.isBlank() || File(name).name != name) continue
            if (name.contains("pre28", ignoreCase = true)) continue
            apks.add(ReleaseAssetInfo(name = name, downloadUrl = url, sizeBytes = item.optLong("size", -1L)))
        }
        if (apks.isEmpty()) return null

        return selectAsset(apks, Build.SUPPORTED_ABIS.toList())
    }

    internal fun selectAsset(apks: List<ReleaseAssetInfo>, abis: List<String>): ReleaseAssetInfo? {
        // 按完整 ABI 匹配，避免 x86 误选 x86_64。
        for (abi in abis + "universal") {
            apks.firstOrNull { it.name.endsWith("_$abi.apk", ignoreCase = true) }?.let { return it }
        }
        return null
    }

    // 限制弹窗首次排版量，完整日志仍可从发布页查看。
    internal fun cleanReleaseNotes(raw: String, tag: String): String {
        val heading = Regex("^#{1,6}\\s+")
        val bullet = Regex("^[-*+]\\s+")
        val link = Regex("!?\\[([^]]+)]\\([^)]+\\)")
        val text = raw.lineSequence()
            .map { it.trim().replaceFirst(heading, "").replace("**", "").replace("`", "") }
            .filterNot { it.isBlank() || it == "---" || it.equals("TriKoma $tag", true) }
            .map { it.replaceFirst(bullet, "•  ").replace(link, "$1") }
            .take(13)
            .joinToString("\n")
        if (text.length <= 900 && text.count { it == '\n' } < 12) return text
        return text.lineSequence().take(12).joinToString("\n").take(900)
            .trimEnd { it.isWhitespace() || it.isHighSurrogate() } + "…"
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
