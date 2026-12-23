package com.trikoma.app.ui.navigation

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import com.trikoma.app.BuildConfig
import com.trikoma.app.R
import com.trikoma.app.async.database.Queries
import com.trikoma.app.settings.AuthStateStore
import com.trikoma.app.settings.AuthStore
import com.trikoma.app.settings.Login
import com.trikoma.app.sources.core.SourceId
import com.trikoma.app.sources.core.SourceQuickAction
import com.trikoma.app.sources.eh.EhApiClient
import com.trikoma.app.sources.eh.EhCookieStore
import com.trikoma.app.sources.jm.JmNetwork
import com.trikoma.app.ui.components.IslandTabItem
import com.trikoma.app.ui.theme.MdSpacing
import com.trikoma.app.ui.theme.NClientMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun HomeDrawerContent(
    activeSource: SourceId,
    currentRoute: NavKey,
    isDrawerVisible: Boolean,
    islandRoutes: List<NClientRoute>,
    showTopTabs: Boolean = false,
    selectedIslandIndex: Int = 0,
    islandItems: List<IslandTabItem> = emptyList(),
    onSelectSource: (SourceId) -> Unit = {},
    onSelectIsland: (Int) -> Unit = {},
    onOpenJmSignIn: () -> Unit = {},
    onOpenEhImageSearch: () -> Unit = {},
    onNavigate: (NClientRoute) -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val authVersion by AuthStateStore.authVersion.collectAsStateWithLifecycle()
    val hasValidNhKey = remember(authVersion) { AuthStore.hasValidApiKey(context) }
    val nhUserName = remember(authVersion) {
        if (Login.isLogged(context) && Login.getUser() != null) Login.getUser().username else null
    }
    val ehSession by EhCookieStore.session.collectAsStateWithLifecycle()
    val jmProfile by JmNetwork.userProfile.collectAsStateWithLifecycle()

    val activeLoggedIn = when (activeSource) {
        SourceId.NHENTAI -> hasValidNhKey
        SourceId.EHENTAI -> ehSession.isLoggedIn
        SourceId.JMCOMIC -> jmProfile.isLoggedIn
    }
    val activeStatusText = when (activeSource) {
        SourceId.NHENTAI -> if (hasValidNhKey) {
            nhUserName?.takeIf { it.isNotBlank() }?.let { "${stringResource(R.string.signed_in_status)} · $it" }
                ?: stringResource(R.string.signed_in_status)
        } else stringResource(R.string.not_logged_in)
        SourceId.EHENTAI -> if (ehSession.isLoggedIn) {
            val u = ehSession.username.ifBlank { "UID ${ehSession.memberId}" }
            "${stringResource(R.string.signed_in_status)} · $u"
        } else stringResource(R.string.not_logged_in)
        SourceId.JMCOMIC -> if (jmProfile.isLoggedIn) {
            "${stringResource(R.string.signed_in_status)} · ${jmProfile.username}"
        } else stringResource(R.string.not_logged_in)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(vertical = MdSpacing.sm)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onNavigate(NClientRoute.UnifiedAccountHubRoute(focusSource = activeSource.dbKey))
                }
                .padding(horizontal = MdSpacing.lg, vertical = MdSpacing.sm)
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(
                            color = if (activeLoggedIn) Color(0xFF4CAF50)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                            shape = CircleShape
                        )
                )
                Text(
                    text = activeStatusText,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (activeLoggedIn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        DrawerSectionTitle(stringResource(R.string.drawer_section_sites))
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = MdSpacing.md, vertical = 2.dp)
        ) {
            val isDarkSurface = MaterialTheme.colorScheme.background.luminance() < 0.5f
            SourceId.entries.forEach { src ->
                val selected = src == activeSource
                val rawAccent = Color(src.accentHex)
                val accent = if (src == SourceId.JMCOMIC && !isDarkSurface) Color(0xFFD84315) else rawAccent
                val cardBg by animateColorAsState(
                    targetValue = if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
                    animationSpec = NClientMotion.quickTween(),
                    label = "srcBg_${src.dbKey}"
                )
                val borderColor by animateColorAsState(
                    targetValue = if (selected) accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                    animationSpec = NClientMotion.quickTween(),
                    label = "srcBorder_${src.dbKey}"
                )
                val badgeBg by animateColorAsState(
                    targetValue = accent.copy(alpha = if (selected) 0.92f else 0.16f),
                    animationSpec = NClientMotion.quickTween(),
                    label = "srcBadge_${src.dbKey}"
                )
                val labelColor by animateColorAsState(
                    targetValue = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                    animationSpec = NClientMotion.quickTween(),
                    label = "srcLabel_${src.dbKey}"
                )
                Surface(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectSource(src)
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = cardBg,
                    border = BorderStroke(
                        width = if (selected) 1.4.dp else 0.6.dp,
                        color = borderColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(26.dp)
                                .background(badgeBg, CircleShape)
                        ) {
                            Text(
                                text = if (src == SourceId.EHENTAI && ehSession.useExHentai) "EX" else src.shortBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (selected) Color.White else accent
                            )
                        }
                        Text(
                            text = if (src == SourceId.EHENTAI && ehSession.useExHentai) "ExHentai" else src.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = labelColor,
                            modifier = Modifier.weight(1f)
                        )
                        AnimatedVisibility(
                            visible = selected,
                            enter = fadeIn(NClientMotion.quickTween()),
                            exit = fadeOut(NClientMotion.quickTween())
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = activeSource == SourceId.EHENTAI,
                enter = expandVertically(NClientMotion.snappySpring()) + fadeIn(NClientMotion.quickTween()),
                exit = shrinkVertically(NClientMotion.snappySpring()) + fadeOut(NClientMotion.quickTween())
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp)
                ) {
                    val isEx = ehSession.useExHentai
                    val ehAccent = Color(SourceId.EHENTAI.accentHex)
                    val exAccent = Color(0xFF7E57C2)
                    val ehBg by animateColorAsState(
                        if (!isEx) ehAccent else MaterialTheme.colorScheme.surfaceContainerHighest,
                        NClientMotion.quickTween(),
                        label = "ehBg"
                    )
                    val exBg by animateColorAsState(
                        if (isEx) exAccent else MaterialTheme.colorScheme.surfaceContainerHighest,
                        NClientMotion.quickTween(),
                        label = "exBg"
                    )
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (isEx) {
                                EhCookieStore.setUseExHentai(context, false)
                                Toast.makeText(context, resources.getString(R.string.eh_site_surface), Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = ehBg,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                            Text(
                                text = stringResource(R.string.eh_site_surface),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (!isEx) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (!ehSession.isLoggedIn) {
                                onNavigate(NClientRoute.UnifiedAccountHubRoute(focusSource = SourceId.EHENTAI.dbKey))
                            } else if (ehSession.hasValidExAccess) {
                                EhCookieStore.setUseExHentai(context, true)
                                Toast.makeText(context, resources.getString(R.string.eh_site_ex), Toast.LENGTH_SHORT).show()
                            } else {
                                scope.launch {
                                    val ok = EhApiClient.unlockExHentai(context, autoSwitchToEx = true).getOrDefault(false)
                                    Toast.makeText(
                                        context,
                                        resources.getString(if (ok) R.string.eh_site_ex else R.string.eh_ex_no_access),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = exBg,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                            Text(
                                text = stringResource(R.string.eh_site_ex),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isEx) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
            modifier = Modifier.padding(horizontal = MdSpacing.md, vertical = MdSpacing.sm)
        )

        if (showTopTabs && islandItems.isNotEmpty()) {
            islandItems.forEachIndexed { idx, item ->
                NavigationDrawerItem(
                    icon = { Icon(item.icon, contentDescription = null) },
                    label = { Text(item.label, maxLines = 1) },
                    selected = currentRoute in islandRoutes && selectedIslandIndex == idx,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectIsland(idx)
                    },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
            }
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                modifier = Modifier.padding(horizontal = MdSpacing.md, vertical = MdSpacing.xs)
            )
        }

        AnimatedContent(
            targetState = activeSource,
            transitionSpec = { fadeIn(NClientMotion.quickTween()) togetherWith fadeOut(NClientMotion.quickTween()) },
            label = "drawerFeaturesAnim"
        ) { targetSrc ->
            Column(modifier = Modifier.fillMaxWidth()) {
                DrawerSectionTitle(stringResource(R.string.drawer_section_features))
                when (targetSrc) {
                    SourceId.NHENTAI -> {
                        NavigationDrawerItem(
                            icon = { Icon(Icons.Rounded.Shuffle, contentDescription = null) },
                            label = { Text(stringResource(R.string.random_manga), maxLines = 1) },
                            selected = currentRoute == NClientRoute.RandomRoute,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNavigate(NClientRoute.RandomRoute)
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                        NavigationDrawerItem(
                            icon = { Icon(Icons.Rounded.FilterAlt, contentDescription = null) },
                            label = { Text(stringResource(R.string.manage_tags), maxLines = 1) },
                            selected = currentRoute is NClientRoute.TagFilterRoute,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNavigate(NClientRoute.TagFilterRoute())
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                    }

                    SourceId.EHENTAI -> {
                        NavigationDrawerItem(
                            icon = { Icon(Icons.Rounded.ImageSearch, contentDescription = null) },
                            label = { Text(stringResource(R.string.eh_image_search), maxLines = 1) },
                            selected = false,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenEhImageSearch()
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                    }

                    SourceId.JMCOMIC -> {
                        NavigationDrawerItem(
                            icon = { Icon(Icons.Rounded.Stars, contentDescription = null) },
                            label = { Text(stringResource(R.string.jm_daily_checkin), maxLines = 1) },
                            selected = false,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenJmSignIn()
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                        if (jmProfile.isLoggedIn) {
                            NavigationDrawerItem(
                                icon = { Icon(Icons.AutoMirrored.Rounded.Comment, contentDescription = null) },
                                label = { Text(stringResource(R.string.jm_my_comments), maxLines = 1) },
                                selected = (currentRoute as? NClientRoute.UnifiedCommentsRoute)?.galleryId == "__my_comments__",
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onNavigate(
                                        NClientRoute.UnifiedCommentsRoute(
                                            sourceId = SourceId.JMCOMIC.dbKey,
                                            galleryId = "__my_comments__",
                                            title = resources.getString(R.string.jm_my_comments)
                                        )
                                    )
                                },
                                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
            modifier = Modifier.padding(horizontal = MdSpacing.md, vertical = MdSpacing.sm)
        )

        NavigationDrawerItem(
            icon = { Icon(Icons.Rounded.History, contentDescription = null) },
            label = { Text(stringResource(R.string.view_history), maxLines = 1) },
            selected = currentRoute == NClientRoute.HistoryRoute,
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onNavigate(NClientRoute.HistoryRoute)
            },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )

        NavigationDrawerItem(
            icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
            label = { Text(stringResource(R.string.settings), maxLines = 1) },
            selected = currentRoute == NClientRoute.SettingsRoute || currentRoute is NClientRoute.SettingsSubRoute,
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onNavigate(NClientRoute.SettingsRoute)
            },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )

        Spacer(Modifier.weight(1f, fill = true))
        Text(
            text = "${stringResource(R.string.app_name)} v${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.padding(horizontal = MdSpacing.lg, vertical = MdSpacing.xs)
        )
    }
}

@Composable
private fun DrawerSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        modifier = Modifier.padding(horizontal = MdSpacing.lg, vertical = 6.dp)
    )
}
