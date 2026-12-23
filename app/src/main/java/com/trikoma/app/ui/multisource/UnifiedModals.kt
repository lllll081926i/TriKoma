package com.trikoma.app.ui.multisource

import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.trikoma.app.R
import com.trikoma.app.sources.core.UnifiedGallerySummary
import com.trikoma.app.sources.eh.EhApiClient
import com.trikoma.app.sources.jm.JmApiClient
import com.trikoma.app.sources.jm.JmCheckInHistoryStore
import com.trikoma.app.sources.jm.JmDailyInfo
import com.trikoma.app.sources.jm.JmNetwork
import java.util.Calendar
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.ui.text.style.TextOverflow
import com.trikoma.app.settings.AppProxyConfig
import com.trikoma.app.settings.AppProxyType
import com.trikoma.app.settings.ProxyManager
import com.trikoma.app.settings.SiteDiagnosticItem
import com.trikoma.app.settings.SiteProxyMode
import com.trikoma.app.settings.SiteProxyOverride
import com.trikoma.app.sources.core.SourceId
import com.trikoma.app.sources.jm.JmNodeProbeResult
import com.trikoma.app.ui.theme.MdSpacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * JMComic 每日签到月历与历史打卡记录面板（M3 Expressive BottomSheet）：
 * - 支持跨月翻阅历史打卡记录，双向同步服务端当月签到与本地持久化记录；
 * - 今日未签高亮主色边框提示，签到成功后立刻写入当日记录；
 * - 今日已签到时按钮自动置灰禁用（不可重复点击），清晰反馈状态。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JmSignInDialog(
    onDismiss: () -> Unit,
    onOpenLogin: () -> Unit = {}
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val profile by JmNetwork.userProfile.collectAsStateWithLifecycle()

    val nowCal = remember { Calendar.getInstance() }
    val todayYear = remember { nowCal.get(Calendar.YEAR) }
    val todayMonth = remember { nowCal.get(Calendar.MONTH) + 1 }
    val todayDay = remember { nowCal.get(Calendar.DAY_OF_MONTH) }
    val todayIso = remember { JmCheckInHistoryStore.formatDate(todayYear, todayMonth, todayDay) }

    var displayYear by remember { mutableIntStateOf(todayYear) }
    var displayMonth by remember { mutableIntStateOf(todayMonth) }

    var localDates by remember(profile.uid) {
        mutableStateOf(JmCheckInHistoryStore.getDates(context, profile.uid))
    }
    var info by remember(profile.uid) { mutableStateOf<JmDailyInfo?>(null) }
    var loading by remember(profile.isLoggedIn) { mutableStateOf(profile.isLoggedIn) }
    var signing by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var statusIsError by remember { mutableStateOf(false) }

    val signedDates = remember(localDates, info?.signedDates) {
        if (info != null) info!!.signedDates else localDates
    }
    val bonusDates = remember(info?.bonusDates) { info?.bonusDates.orEmpty() }
    val signedToday = remember(signedDates, info?.signedToday, todayIso) {
        if (info != null) info!!.signedToday else (todayIso in signedDates)
    }
    val currentStreak = remember(signedDates) { JmCheckInHistoryStore.computeStreak(signedDates) }
    val displayedMonthPrefix = remember(displayYear, displayMonth) {
        "%04d-%02d-".format(displayYear, displayMonth)
    }
    val displayedMonthCount = remember(signedDates, displayedMonthPrefix) {
        signedDates.count { it.startsWith(displayedMonthPrefix) }
    }
    val isCurrentMonth = displayYear == todayYear && displayMonth == todayMonth

    fun refresh() {
        if (!profile.isLoggedIn) {
            loading = false
            return
        }
        scope.launch {
            loading = true
            JmApiClient.fetchDailyInfo(context).onSuccess { fetched ->
                info = fetched
                localDates = JmCheckInHistoryStore.getDates(context, profile.uid)
            }.onFailure { err ->
                if (statusMessage == null) {
                    statusIsError = true
                    statusMessage = err.message ?: resources.getString(R.string.failed)
                }
            }
            loading = false
        }
    }

    LaunchedEffect(profile.isLoggedIn, profile.uid) { refresh() }

    val weekdays = stringResource(R.string.jm_checkin_weekdays).split(",")
    val accentAmber = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
        Color(0xFFFFB74D)
    } else {
        Color(0xFFE65100)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded)),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = MdSpacing.md)
                .padding(bottom = MdSpacing.lg)
        ) {
            // 顶部标题与连续/累计打卡徽标
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = CircleShape,
                    color = accentAmber.copy(alpha = 0.16f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = accentAmber,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.jm_daily_checkin),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (profile.isLoggedIn) {
                        Text(
                            text = buildString {
                                append(stringResource(R.string.jm_checkin_month_count, displayedMonthCount))
                                if (currentStreak > 0) {
                                    append(" · ")
                                    append(stringResource(R.string.jm_checkin_streak, currentStreak))
                                }
                                if (signedDates.isNotEmpty()) {
                                    append(" · ")
                                    append(stringResource(R.string.jm_checkin_total_count, signedDates.size))
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (profile.isLoggedIn && loading) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                }
            }

            if (!profile.isLoggedIn) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp, horizontal = 16.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.not_logged_in),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onOpenLogin,
                            shape = CircleShape
                        ) {
                            Text(stringResource(R.string.sign_in_now))
                        }
                    }
                }
            } else {
                // 月历卡片（支持跨月切换查看历史打卡记录）
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        // 月份切换条
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            IconButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (displayMonth == 1) {
                                        displayYear -= 1
                                        displayMonth = 12
                                    } else {
                                        displayMonth -= 1
                                    }
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null)
                            }
                            Text(
                                text = stringResource(R.string.jm_checkin_month_fmt, displayYear, displayMonth),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                enabled = !isCurrentMonth,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (displayMonth == 12) {
                                        displayYear += 1
                                        displayMonth = 1
                                    } else {
                                        displayMonth += 1
                                    }
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                            }
                        }

                        // 星期表头（日 一 二 三 四 五 六）
                        Row(modifier = Modifier.fillMaxWidth()) {
                            weekdays.take(7).forEach { w ->
                                Text(
                                    text = w,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // 7 列对齐月历日期格
                        val monthCal = remember(displayYear, displayMonth) {
                            Calendar.getInstance().apply {
                                set(Calendar.YEAR, displayYear)
                                set(Calendar.MONTH, displayMonth - 1)
                                set(Calendar.DAY_OF_MONTH, 1)
                            }
                        }
                        val firstDayOffset = remember(displayYear, displayMonth) {
                            (monthCal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6)
                        }
                        val daysInMonth = remember(displayYear, displayMonth) {
                            monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
                        }
                        val totalCells = firstDayOffset + daysInMonth
                        val rowCount = (totalCells + 6) / 7

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (r in 0 until rowCount) {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    for (c in 0 until 7) {
                                        val cellIdx = r * 7 + c
                                        val dayNum = cellIdx - firstDayOffset + 1
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(36.dp)
                                        ) {
                                            if (dayNum in 1..daysInMonth) {
                                                val iso = JmCheckInHistoryStore.formatDate(displayYear, displayMonth, dayNum)
                                                val isSigned = iso in signedDates
                                                val isBonusDay = iso in bonusDates
                                                val isTodayCell = isCurrentMonth && dayNum == todayDay
                                                val isFuture = isCurrentMonth && dayNum > todayDay

                                                val bgColor = when {
                                                    isSigned -> accentAmber
                                                    isTodayCell -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                                    else -> Color.Transparent
                                                }
                                                val borderStroke = when {
                                                    isTodayCell && isSigned -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                                    isTodayCell -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                                    isBonusDay && !isSigned -> BorderStroke(1.dp, accentAmber.copy(alpha = 0.75f))
                                                    else -> null
                                                }
                                                Box(contentAlignment = Alignment.Center) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = bgColor,
                                                        border = borderStroke,
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            if (isSigned) {
                                                                Text(
                                                                    text = "$dayNum",
                                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                    color = Color.White
                                                                )
                                                            } else {
                                                                Text(
                                                                    text = "$dayNum",
                                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                                        fontWeight = if (isTodayCell || isBonusDay) FontWeight.Bold else FontWeight.Normal
                                                                    ),
                                                                    color = when {
                                                                        isTodayCell -> MaterialTheme.colorScheme.primary
                                                                        isBonusDay -> accentAmber
                                                                        isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.36f)
                                                                        else -> MaterialTheme.colorScheme.onSurface
                                                                    }
                                                                )
                                                            }
                                                        }
                                                    }
                                                    if (isBonusDay) {
                                                        Box(
                                                            modifier = Modifier
                                                                .align(Alignment.TopEnd)
                                                                .size(6.dp)
                                                                .clip(CircleShape)
                                                                .background(if (isSigned) Color(0xFFFFF59D) else accentAmber)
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
                }

                // 云端连续签到活动进度与奖励摘要
                val dailyRewardInfo = info
                if (dailyRewardInfo != null && (dailyRewardInfo.threeDaysCoin > 0 || dailyRewardInfo.sevenDaysCoin > 0 || dailyRewardInfo.currentProgress.isNotBlank())) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            if (dailyRewardInfo.eventName.isNotBlank() || dailyRewardInfo.currentProgress.isNotBlank()) {
                                Text(
                                    text = listOf(dailyRewardInfo.eventName, dailyRewardInfo.currentProgress)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" · "),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentAmber
                                )
                            }
                            if (dailyRewardInfo.threeDaysCoin > 0 || dailyRewardInfo.sevenDaysCoin > 0) {
                                Text(
                                    text = stringResource(
                                        R.string.jm_checkin_reward_summary,
                                        dailyRewardInfo.threeDaysCoin,
                                        dailyRewardInfo.threeDaysExp,
                                        dailyRewardInfo.sevenDaysCoin,
                                        dailyRewardInfo.sevenDaysExp
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // 服务端签到反馈横幅
                if (!statusMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (statusIsError) MaterialTheme.colorScheme.errorContainer
                        else MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = statusMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (statusIsError) MaterialTheme.colorScheme.onErrorContainer
                            else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                // 签到主按钮：已签过到自动置灰禁用，未签到呈高亮主按钮
                Button(
                    enabled = !signedToday && !signing && !loading,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentAmber,
                        contentColor = Color.White,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        scope.launch {
                            signing = true
                            statusMessage = null
                            val res = JmApiClient.dailyCheckIn(context)
                            signing = false
                            res.onSuccess { msg ->
                                statusIsError = false
                                statusMessage = msg
                                localDates = JmCheckInHistoryStore.getDates(context, profile.uid)
                                refresh()
                            }.onFailure { err ->
                                statusIsError = true
                                statusMessage = err.message ?: resources.getString(R.string.failed)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    when {
                        signing -> CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        signedToday -> {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.jm_checked_in_today),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        else -> {
                            Icon(Icons.Rounded.Stars, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.jm_checkin_now),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 安全压缩/下采样本地图片用于 E-Hentai 以图搜图，避免高像素大图整图读入内存引发 OOM，同时保留准确 MIME 与扩展名。
 */
private fun prepareImageForEhLookup(context: Context, uri: android.net.Uri): Triple<ByteArray, String, String>? = runCatching {
    val cr = context.contentResolver
    val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    cr.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, bounds) }
    val rawW = bounds.outWidth
    val rawH = bounds.outHeight
    val maxSide = 1280
    if (rawW > 0 && rawH > 0) {
        var sample = 1
        while ((rawW / sample) > maxSide * 2 || (rawH / sample) > maxSide * 2) {
            sample *= 2
        }
        val decodeOpts = android.graphics.BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
        }
        val decoded = cr.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, decodeOpts) }
            ?: return@runCatching null
        try {
            val scale = minOf(1f, maxSide.toFloat() / maxOf(decoded.width, decoded.height).coerceAtLeast(1))
            val target = if (scale < 0.99f) {
                android.graphics.Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else decoded
            try {
                val out = java.io.ByteArrayOutputStream()
                target.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, out)
                val bytes = out.toByteArray()
                if (bytes.isEmpty()) null else Triple(bytes, "search.jpg", "image/jpeg")
            } finally {
                if (target !== decoded) target.recycle()
            }
        } finally {
            decoded.recycle()
        }
    } else {
        // 无法读取尺寸时限流最多读取 4MB，按实际 MIME 上传
        val mime = cr.getType(uri)?.takeIf { it.startsWith("image/") } ?: "image/jpeg"
        val ext = when {
            mime.contains("png") -> "png"
            mime.contains("webp") -> "webp"
            mime.contains("gif") -> "gif"
            else -> "jpg"
        }
        val out = java.io.ByteArrayOutputStream()
        cr.openInputStream(uri)?.use { input ->
            val buf = ByteArray(16 * 1024)
            var total = 0
            while (total < 4 * 1024 * 1024) {
                val n = input.read(buf)
                if (n <= 0) break
                out.write(buf, 0, n)
                total += n
            }
        }
        val bytes = out.toByteArray()
        if (bytes.isEmpty()) null else Triple(bytes, "search.$ext", mime)
    }
}.getOrNull()

/**
 * E-Hentai / ExHentai 以图搜图弹窗（选择本地图片 → upld.e-hentai.org/image_lookup.php）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EhImageSearchDialog(
    onDismiss: () -> Unit,
    onOpenGallery: (UnifiedGallerySummary) -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    var searching by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<UnifiedGallerySummary>>(emptyList()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            searching = true
            errorMsg = null
            val prepared = withContext(Dispatchers.IO) {
                prepareImageForEhLookup(context, uri)
            }
            if (prepared == null) {
                errorMsg = resources.getString(R.string.failed)
                searching = false
                return@launch
            }
            val (bytes, fileName, mimeType) = prepared
            EhApiClient.searchByImage(context, bytes, fileName = fileName, mimeType = mimeType).onSuccess { page ->
                results = page.items
                if (page.items.isEmpty()) errorMsg = resources.getString(R.string.no_similar_found)
            }.onFailure { err ->
                errorMsg = err.message ?: resources.getString(R.string.failed)
            }
            searching = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded)),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(MdSpacing.sm),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = MdSpacing.md)
                .padding(bottom = MdSpacing.lg)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.ImageSearch,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.eh_image_search),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    enabled = !searching,
                    shape = CircleShape,
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                ) {
                    Icon(Icons.Rounded.ImageSearch, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(if (searching) R.string.searching else R.string.choose_image))
                }
            }

            if (searching) {
                Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (errorMsg != null) {
                Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            } else if (results.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(results, key = { it.key.compositeId }, contentType = { "eh_img_res" }) { item ->
                        UnifiedDensityGalleryItem(
                            summary = item,
                            densityMode = BrowseDensityMode.INFO_LIST,
                            onClick = {
                                onDismiss()
                                onOpenGallery(item)
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * JMComic 真实节点测速与线路选择面板：
 * 展示所有候选节点端到端解密实测延迟（绿/橙/红状态点 + ms）、当前图床 CDN，
 * 支持一键真并发测速并自动切换到实测最快节点，或手动点选任意节点并同步图床。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JmNodeSelectorBottomSheet(
    onDismiss: () -> Unit,
    onPicked: (host: String, latencyMs: Long?) -> Unit
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    val activeHost by JmNetwork.activeApiHostFlow.collectAsStateWithLifecycle()
    val activeImgHost by JmNetwork.activeImgHostFlow.collectAsStateWithLifecycle()
    val probeResults by JmNetwork.lastProbeResultsFlow.collectAsStateWithLifecycle()
    val isProbing by JmNetwork.isProbingFlow.collectAsStateWithLifecycle()
    var allHosts by remember { mutableStateOf(JmNetwork.getAllCandidateDomains(appContext)) }

    val listState = rememberLazyListState()

    // 打开面板若无近 60 秒测速记录，自动启动全量并发测速；完成后立即滚回顶部展示绿灯最快节点
    LaunchedEffect(Unit) {
        val now = android.os.SystemClock.elapsedRealtime()
        val stale = probeResults.isEmpty() || now - JmNetwork.lastProbeCompletedMs > 60_000L
        if (stale && !isProbing) {
            JmNetwork.probeAllDomains(appContext, forceRefreshRemote = true)
            allHosts = JmNetwork.getAllCandidateDomains(appContext)
        }
    }

    LaunchedEffect(probeResults) {
        if (probeResults.isNotEmpty()) {
            listState.scrollToItem(0)
        }
    }

    val resultMap = remember(probeResults) { probeResults.associateBy { it.host } }
    val displayRows = remember(allHosts, probeResults, resultMap) {
        if (probeResults.isNotEmpty()) {
            val ordered = probeResults.toMutableList()
            allHosts.forEach { h ->
                if (h !in resultMap) {
                    ordered.add(JmNodeProbeResult(host = h, reachable = false, latencyMs = Long.MAX_VALUE, error = ""))
                }
            }
            ordered
        } else {
            allHosts.map { JmNodeProbeResult(host = it, reachable = false, latencyMs = Long.MAX_VALUE, error = "") }
        }
    }
    val reachableCount = remember(probeResults) { probeResults.count { it.reachable } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded)),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(MdSpacing.sm),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = MdSpacing.md)
                .padding(bottom = MdSpacing.md)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_jm_api_server),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = buildString {
                            append(stringResource(R.string.settings_jm_img_host, activeImgHost.removePrefix("https://")))
                            if (probeResults.isNotEmpty()) {
                                append(" · ")
                                append(stringResource(R.string.settings_jm_reachable_count, reachableCount, probeResults.size))
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledTonalButton(
                    enabled = !isProbing,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        scope.launch {
                            val best = JmNetwork.probeAndSelectFastestDomain(appContext, forceRefreshRemote = true)
                            allHosts = JmNetwork.getAllCandidateDomains(appContext)
                            if (best != null) {
                                onPicked(best.host, best.latencyMs)
                            } else {
                                Toast.makeText(appContext, R.string.settings_jm_no_server, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                ) {
                    if (isProbing) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                    } else {
                        Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        text = stringResource(R.string.settings_jm_retest_pick),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
            ) {
                items(displayRows, key = { it.host }) { row ->
                    val isSelected = row.host.equals(activeHost, ignoreCase = true)
                    val tested = row.host in resultMap
                    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                    val dotColor = when {
                        !tested && isProbing -> MaterialTheme.colorScheme.outline
                        !tested -> MaterialTheme.colorScheme.outlineVariant
                        !row.reachable -> if (isDark) Color(0xFFEF5350) else Color(0xFFE53935)
                        row.latencyMs < 500L -> if (isDark) Color(0xFF66BB6A) else Color(0xFF2E7D32)
                        row.latencyMs < 1500L -> if (isDark) Color(0xFFFFA726) else Color(0xFFEF6C00)
                        else -> if (isDark) Color(0xFFFF7043) else Color(0xFFD84315)
                    }
                    val unreachableLabel = stringResource(R.string.node_unreachable)
                    val statusLabel = when {
                        !tested && isProbing -> "…"
                        !tested -> "—"
                        row.reachable -> "${row.latencyMs} ms"
                        else -> row.error.ifBlank { unreachableLabel }
                    }
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            JmNetwork.setApiHost(appContext, row.host)
                            if (row.imgHost.isNotBlank()) {
                                scope.launch { JmNetwork.verifyAndSetBestImgHost(appContext, listOf(row.imgHost)) }
                            }
                            onPicked(row.host, if (row.reachable) row.latencyMs else null)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            width = if (isSelected) 1.dp else 0.5.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Text(
                                text = row.host,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (tested && !row.reachable) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = CircleShape,
                                color = dotColor.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = dotColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 应用内独立 HTTP / SOCKS5 代理配置弹窗：保存后立刻热重建三站全部 OkHttpClient，零重启生效。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppProxyConfigDialog(
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val current by ProxyManager.config.collectAsStateWithLifecycle()
    var selectedType by remember(current) { mutableStateOf(current.type) }
    var hostInput by remember(current) { mutableStateOf(current.host) }
    var portInput by remember(current) { mutableStateOf(current.port.toString()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        icon = { Icon(Icons.Rounded.VpnKey, contentDescription = null) },
        title = { Text(stringResource(R.string.settings_proxy_title), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AppProxyType.entries.forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = {
                                selectedType = t
                                errorMsg = null
                            },
                            label = {
                                Text(
                                    text = if (t == AppProxyType.NONE) stringResource(R.string.settings_proxy_direct) else t.displayLabel,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        )
                    }
                }
                if (selectedType != AppProxyType.NONE) {
                    OutlinedTextField(
                        value = hostInput,
                        onValueChange = {
                            hostInput = it
                            errorMsg = null
                        },
                        label = { Text(stringResource(R.string.settings_proxy_host)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = portInput,
                        onValueChange = {
                            portInput = it.filter(Char::isDigit).take(5)
                            errorMsg = null
                        },
                        label = { Text(stringResource(R.string.settings_proxy_port)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selectedType == AppProxyType.NONE) {
                        ProxyManager.updateConfig(context, AppProxyConfig(type = AppProxyType.NONE))
                        onSaved()
                        onDismiss()
                        return@Button
                    }
                    if (!ProxyManager.isValidHostPort(hostInput, portInput)) {
                        errorMsg = resources.getString(R.string.settings_proxy_invalid)
                        return@Button
                    }
                    ProxyManager.updateConfig(
                        context,
                        AppProxyConfig(
                            type = selectedType,
                            host = hostInput.trim(),
                            port = portInput.trim().toInt()
                        )
                    )
                    onSaved()
                    onDismiss()
                }
            ) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

/**
 * 按站点独立代理策略覆写弹窗（跟随全局代理 / 强制直连 / 独立 HTTP 或 SOCKS5 代理）。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SiteProxyOverrideDialog(
    sourceId: SourceId,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val overrides by ProxyManager.siteOverrides.collectAsStateWithLifecycle()
    val current = overrides[sourceId] ?: SiteProxyOverride()

    var selectedMode by remember(sourceId, current) { mutableStateOf(current.mode) }
    var customType by remember(sourceId, current) {
        mutableStateOf(
            if (current.customConfig.type == AppProxyType.NONE) AppProxyType.HTTP else current.customConfig.type
        )
    }
    var hostInput by remember(sourceId, current) { mutableStateOf(current.customConfig.host) }
    var portInput by remember(sourceId, current) { mutableStateOf(current.customConfig.port.toString()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        icon = { Icon(Icons.Rounded.VpnKey, contentDescription = null) },
        title = {
            Text(
                text = "${sourceId.displayName} · ${stringResource(R.string.settings_site_proxy)}",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val modeLabels = mapOf(
                        SiteProxyMode.FOLLOW_GLOBAL to stringResource(R.string.settings_site_proxy_follow),
                        SiteProxyMode.DIRECT to stringResource(R.string.settings_site_proxy_direct),
                        SiteProxyMode.CUSTOM to stringResource(R.string.settings_site_proxy_custom)
                    )
                    SiteProxyMode.entries.forEach { m ->
                        FilterChip(
                            selected = selectedMode == m,
                            onClick = {
                                selectedMode = m
                                errorMsg = null
                            },
                            label = { Text(modeLabels[m] ?: m.displayLabel, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
                if (selectedMode == SiteProxyMode.CUSTOM) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(AppProxyType.HTTP, AppProxyType.SOCKS).forEach { t ->
                            FilterChip(
                                selected = customType == t,
                                onClick = {
                                    customType = t
                                    errorMsg = null
                                },
                                label = { Text(t.displayLabel, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = hostInput,
                        onValueChange = {
                            hostInput = it
                            errorMsg = null
                        },
                        label = { Text(stringResource(R.string.settings_proxy_host)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = portInput,
                        onValueChange = {
                            portInput = it.filter(Char::isDigit).take(5)
                            errorMsg = null
                        },
                        label = { Text(stringResource(R.string.settings_proxy_port)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selectedMode == SiteProxyMode.CUSTOM && !ProxyManager.isValidHostPort(hostInput, portInput)) {
                        errorMsg = resources.getString(R.string.settings_proxy_invalid)
                        return@Button
                    }
                    val customCfg = if (selectedMode == SiteProxyMode.CUSTOM) {
                        AppProxyConfig(
                            type = customType,
                            host = hostInput.trim(),
                            port = portInput.trim().toInt()
                        )
                    } else {
                        current.customConfig
                    }
                    ProxyManager.updateSiteOverride(
                        context = context,
                        sourceId = sourceId,
                        override = SiteProxyOverride(mode = selectedMode, customConfig = customCfg)
                    )
                    onSaved()
                    onDismiss()
                }
            ) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

/**
 * 三站连通性一键并发诊断面板（nHentai / E-Hentai / ExHentai / JM API / JM 图床）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteDiagnosticsBottomSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val proxyConfig by ProxyManager.config.collectAsStateWithLifecycle()

    var results by remember { mutableStateOf<List<SiteDiagnosticItem>>(emptyList()) }
    var running by remember { mutableStateOf(false) }

    fun runCheck() {
        if (running) return
        scope.launch {
            running = true
            results = ProxyManager.runFullDiagnostics(context)
            running = false
        }
    }

    LaunchedEffect(Unit) { runCheck() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded)),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(MdSpacing.sm),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = MdSpacing.md)
                .padding(bottom = MdSpacing.md)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.NetworkCheck,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_net_diag_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = proxyConfig.summaryText(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledTonalButton(
                    enabled = !running,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        runCheck()
                    }
                ) {
                    if (running) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(stringResource(R.string.settings_net_diag_action), style = MaterialTheme.typography.labelMedium)
                }
            }

            if (running && results.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = MdSpacing.lg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.settings_net_diag_running),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
                    results.forEach { item ->
                        val dotColor = when {
                            !item.reachable -> if (isDark) Color(0xFFEF5350) else Color(0xFFE53935)
                            item.latencyMs < 500L -> if (isDark) Color(0xFF66BB6A) else Color(0xFF2E7D32)
                            item.latencyMs < 1500L -> if (isDark) Color(0xFFFFA726) else Color(0xFFEF6C00)
                            else -> if (isDark) Color(0xFFFF7043) else Color(0xFFD84315)
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = item.target,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = dotColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = if (item.reachable) "${item.latencyMs} ms" else item.detail,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = dotColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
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


