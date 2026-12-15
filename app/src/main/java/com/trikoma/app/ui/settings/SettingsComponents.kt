package com.trikoma.app.ui.settings

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.trikoma.app.ui.theme.MdSpacing
import kotlin.math.roundToInt

private val SettingsCardShape = RoundedCornerShape(24.dp)
private val IconBoxShape = RoundedCornerShape(10.dp)

@Composable
internal fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        modifier = Modifier.padding(start = 6.dp, top = 4.dp, bottom = 0.dp)
    )
}

@Composable
internal fun SettingsCardContainer(content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    // 纯实心高对比容器（零半透明透底光晕色带 + 零投影伪影），120Hz 滑动零混合开销
    val containerBg = if (isDark) scheme.surfaceContainerLow else scheme.surfaceContainerLowest
    val borderColor = if (isDark) {
        Color.White.copy(alpha = 0.08f)
    } else {
        scheme.outlineVariant.copy(alpha = 0.30f)
    }
    Surface(
        shape = SettingsCardShape,
        color = containerBg,
        border = BorderStroke(0.75.dp, borderColor),
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(SettingsCardShape)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
internal fun SingleRowNavigationItem(
    icon: ImageVector,
    title: String,
    trailingValue: String? = null,
    selected: Boolean = false,
    onClick: () -> Unit,
    showDivider: Boolean = true
) {
    val rowBg = if (selected) {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
    } else Color.Transparent

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .background(rowBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(IconBoxShape)
                .background(
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f)
                )
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!trailingValue.isNullOrBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = trailingValue,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 128.dp)
            )
        }
        Spacer(Modifier.width(4.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
    if (showDivider) {
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f),
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@Composable
internal fun SingleRowValueItem(
    icon: ImageVector,
    title: String,
    value: String?,
    enabled: Boolean = true,
    onClick: () -> Unit,
    showDivider: Boolean = true
) {
    val haptics = LocalHapticFeedback.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(enabled = enabled) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .clip(IconBoxShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!value.isNullOrBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 156.dp)
            )
        }
    }
    if (showDivider) {
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f),
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@Composable
internal fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector? = null,
    subtitle: String? = null,
    enabled: Boolean = true,
    showDivider: Boolean = true
) {
    val haptics = LocalHapticFeedback.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(enabled = enabled) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            }
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        if (icon != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(IconBoxShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            enabled = enabled,
            checked = checked,
            onCheckedChange = { next ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(next)
            }
        )
    }
    if (showDivider) {
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f),
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@Composable
internal fun PrefSwitchRow(
    title: String,
    key: String,
    defaultVal: Boolean,
    refreshVersion: Int = 0,
    onChanged: (Boolean) -> Unit,
    showDivider: Boolean = true
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.applicationContext.getSharedPreferences("Settings", Context.MODE_PRIVATE) }
    var checked by remember(key, refreshVersion) { mutableStateOf(prefs.getBoolean(key, defaultVal)) }
    SettingsSwitchRow(
        title = title,
        checked = checked,
        onCheckedChange = { next ->
            checked = next
            prefs.edit().putBoolean(key, next).apply()
            onChanged(next)
        },
        showDivider = showDivider
    )
}

@Composable
internal fun PrefSliderRow(
    title: String,
    key: String,
    defaultVal: Int,
    range: ClosedFloatingPointRange<Float>,
    steps: Int = (range.endInclusive - range.start).roundToInt() - 1,
    formatValue: (Int) -> String = { it.toString() },
    refreshVersion: Int = 0,
    onChanged: (Int) -> Unit,
    showDivider: Boolean = true
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.applicationContext.getSharedPreferences("Settings", Context.MODE_PRIVATE) }
    var sliderVal by remember(key, refreshVersion) {
        mutableFloatStateOf(prefs.getInt(key, defaultVal).toFloat().coerceIn(range.start, range.endInclusive))
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MdSpacing.md, vertical = MdSpacing.xs)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(
                text = formatValue(sliderVal.roundToInt()),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = sliderVal,
            onValueChange = { sliderVal = it },
            valueRange = range,
            steps = steps.coerceAtLeast(0),
            onValueChangeFinished = {
                val rounded = sliderVal.roundToInt()
                prefs.edit().putInt(key, rounded).apply()
                onChanged(rounded)
            }
        )
    }
    if (showDivider) {
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f),
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}
