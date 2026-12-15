package com.trikoma.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.graphics.luminance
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.trikoma.app.R
import com.trikoma.app.ui.theme.MdSpacing
import kotlin.math.roundToInt

/**
 * Cohesive MD3 Expressive Confirmation Dialog with soft icon header badge,
 * rounded surface container, and tonal button hierarchy.
 */
@Composable
fun Md3ConfirmDialog(
    title: String,
    message: String? = null,
    icon: ImageVector = Icons.Rounded.WarningAmber,
    isDestructive: Boolean = false,
    confirmText: String = stringResource(R.string.ok),
    dismissText: String = stringResource(R.string.cancel),
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val badgeBg = if (isDestructive) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
    val badgeFg = if (isDestructive) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        icon = {
            Surface(
                shape = CircleShape,
                color = badgeBg,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = badgeFg)
                }
            }
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        },
        text = if (!message.isNullOrBlank()) {
            {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 10,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(MdSpacing.md)
                    )
                }
            }
        } else null,
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(50),
                colors = if (isDestructive) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                } else {
                    ButtonDefaults.buttonColors()
                }
            ) {
                Text(confirmText)
            }
        },
        dismissButton = {
            FilledTonalButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(50)
            ) {
                Text(dismissText)
            }
        }
    )
}

/**
 * Cohesive MD3 Single-Text-Input Dialog.
 */
@Composable
fun Md3InputDialog(
    title: String,
    initialValue: String,
    label: String,
    icon: ImageVector = Icons.Rounded.Edit,
    keyboardType: KeyboardType = KeyboardType.Text,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var value by remember(initialValue) { mutableStateOf(initialValue) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        icon = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                singleLine = true,
                label = { Text(label) },
                shape = MaterialTheme.shapes.large,
                keyboardOptions = KeyboardOptions(
                    keyboardType = keyboardType,
                    imeAction = androidx.compose.ui.text.input.ImeAction.Done
                ),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                    onDone = { onConfirm(value) }
                ),
                trailingIcon = {
                    if (value.isNotEmpty()) {
                        IconButton(onClick = { value = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = null)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(value) },
                shape = RoundedCornerShape(50)
            ) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            FilledTonalButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(50)
            ) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

data class Md3SheetChoice<T>(
    val value: T,
    val title: String,
    val subtitle: String? = null,
    val icon: ImageVector? = null,
    val badgeColor: Color? = null
)

/**
 * Unified MD3 ModalBottomSheet option selector replacing raw DropdownMenus & plain list AlertDialogs.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> Md3ChoiceBottomSheet(
    title: String,
    options: List<Md3SheetChoice<T>>,
    selectedValue: T?,
    headerIcon: ImageVector? = null,
    footerContent: (@Composable () -> Unit)? = null,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = MdSpacing.md)
                .padding(bottom = MdSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(MdSpacing.xs)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = MdSpacing.sm, vertical = MdSpacing.xs)
            ) {
                if (headerIcon != null) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                headerIcon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(MdSpacing.sm))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }

            val listState = androidx.compose.foundation.lazy.rememberLazyListState()
            androidx.compose.runtime.LaunchedEffect(options, selectedValue) {
                val idx = options.indexOfFirst { it.value == selectedValue }
                if (idx > 3) listState.scrollToItem((idx - 2).coerceAtLeast(0))
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(
                    items = options,
                    key = { "${it.value}_${it.title}" }
                ) { item ->
                    val selected = item.value == selectedValue
                    val cardBg by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        label = "sheetChoiceBg"
                    )
                    val contentFg = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }

                    Surface(
                        onClick = { onSelect(item.value) },
                        shape = MaterialTheme.shapes.large,
                        color = cardBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = MdSpacing.md, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm)
                        ) {
                            if (item.badgeColor != null) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(item.badgeColor)
                                )
                            } else if (item.icon != null) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = contentFg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!item.subtitle.isNullOrBlank()) {
                                    Text(
                                        text = item.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = contentFg.copy(alpha = 0.72f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (footerContent != null) {
                Spacer(Modifier.height(MdSpacing.xs))
                footerContent()
            }
        }
    }
}

/**
 * MD3 Page Jumper dialog with interactive Slider, +/- steppers, and direct numeric input.
 */
@Composable
fun PageJumpDialog(
    title: String,
    initialValue: Int,
    minValue: Int,
    maxValue: Int,
    showReset: Boolean = false,
    onReset: (() -> Unit)? = null,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val safeMin = minValue.coerceAtLeast(1)
    val safeMax = maxValue.coerceAtLeast(safeMin)
    var current by remember(initialValue) {
        mutableIntStateOf(initialValue.coerceIn(safeMin, safeMax))
    }
    var textValue by remember(initialValue) {
        mutableStateOf(current.toString())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        icon = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.FindInPage, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(MdSpacing.sm)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs)
                ) {
                    IconButton(
                        onClick = {
                            if (current > safeMin) {
                                current -= 1
                                textValue = current.toString()
                            }
                        },
                        enabled = current > safeMin
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null)
                    }
                    OutlinedTextField(
                        value = textValue,
                        onValueChange = { input ->
                            val filtered = input.filter { it.isDigit() }
                            textValue = filtered
                            filtered.toIntOrNull()?.let { parsed ->
                                current = parsed.coerceIn(safeMin, safeMax)
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.large,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        suffix = { Text("/ $safeMax") },
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (current < safeMax) {
                                current += 1
                                textValue = current.toString()
                            }
                        },
                        enabled = current < safeMax
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                    }
                }
                if (safeMax > safeMin) {
                    Slider(
                        value = current.toFloat(),
                        onValueChange = {
                            current = it.roundToInt().coerceIn(safeMin, safeMax)
                            textValue = current.toString()
                        },
                        valueRange = safeMin.toFloat()..safeMax.toFloat()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalVal = textValue.toIntOrNull()?.coerceIn(safeMin, safeMax) ?: current
                    onConfirm(finalVal)
                },
                shape = RoundedCornerShape(50)
            ) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs)) {
                if (showReset && onReset != null) {
                    TextButton(onClick = onReset) {
                        Text(stringResource(R.string.reset))
                    }
                }
                FilledTonalButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        }
    )
}

/**
 * MD3 ModalBottomSheet for choosing a gallery download page range using Material 3 RangeSlider.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadRangeBottomSheet(
    totalPages: Int,
    onConfirmRange: (startZeroBased: Int, endZeroBased: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val safeTotal = totalPages.coerceAtLeast(1)
    var range by remember(safeTotal) {
        mutableStateOf(1f..safeTotal.toFloat())
    }
    val startPage = range.start.roundToInt().coerceIn(1, safeTotal)
    val endPage = range.endInclusive.roundToInt().coerceIn(startPage, safeTotal)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = MdSpacing.lg)
                .padding(bottom = MdSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(MdSpacing.md)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Spacer(Modifier.width(MdSpacing.sm))
                Text(
                    text = stringResource(R.string.download_gallery),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }

            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(MdSpacing.md),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.start_page),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.page_format, startPage, safeTotal),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = stringResource(R.string.end_page),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.page_format, endPage, safeTotal),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }

            if (safeTotal > 1) {
                RangeSlider(
                    value = range,
                    onValueChange = { range = it },
                    valueRange = 1f..safeTotal.toFloat()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm)
            ) {
                FilledTonalButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.cancel))
                }
                Button(
                    onClick = {
                        onConfirmRange(startPage - 1, endPage - 1)
                        onDismiss()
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

/**
 * Pure Compose MD3 Color Picker dialog (replaces legacy AmbilWarnaDialog with Material 3 styling).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Md3ColorPickerDialog(
    initialColor: Int,
    onColorSelected: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val presetColors = remember {
        listOf(
            0xFFE53935.toInt(), 0xFFD81B60.toInt(), 0xFF8E24AA.toInt(), 0xFF5E35B1.toInt(),
            0xFF3949AB.toInt(), 0xFF1E88E5.toInt(), 0xFF00ACC1.toInt(), 0xFF00897B.toInt(),
            0xFF43A047.toInt(), 0xFF7CB342.toInt(), 0xFFFDD835.toInt(), 0xFFFB8C00.toInt(),
            0xFFF4511E.toInt(), 0xFF6D4C41.toInt(), 0xFF546E7A.toInt()
        )
    }

    val hsv = remember(initialColor) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(initialColor or 0xFF000000.toInt(), it) }
    }
    var hue by remember(initialColor) { mutableFloatStateOf(hsv[0]) }
    var sat by remember(initialColor) { mutableFloatStateOf(hsv[1].coerceAtLeast(0.25f)) }
    var value by remember(initialColor) { mutableFloatStateOf(hsv[2].coerceIn(0.2f, 0.95f)) }

    val selectedColor = remember(hue, sat, value) {
        Color.hsv(hue, sat, value)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = selectedColor,
                    modifier = Modifier.size(30.dp)
                ) {}
                Spacer(Modifier.width(MdSpacing.sm))
                Text(
                    text = stringResource(R.string.pick_color),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(MdSpacing.md)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(MdSpacing.xs)
                ) {
                    presetColors.forEach { preset ->
                        val isMatch = (preset and 0x00FFFFFF) == (selectedColor.toArgb() and 0x00FFFFFF)
                        Surface(
                            onClick = {
                                val arr = FloatArray(3)
                                android.graphics.Color.colorToHSV(preset, arr)
                                hue = arr[0]
                                sat = arr[1]
                                value = arr[2]
                            },
                            shape = CircleShape,
                            color = Color(preset),
                            modifier = Modifier.size(34.dp)
                        ) {
                            if (isMatch) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = if (Color(preset).luminance() > 0.55f) Color.Black else Color.White,
                                    modifier = Modifier.padding(6.dp)
                                )
                            }
                        }
                    }
                }

                // Hue bar
                val hueColors = remember {
                    listOf(
                        Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(hueColors))
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                hue = ((offset.x / size.width).coerceIn(0f, 1f)) * 360f
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                hue = ((change.position.x / size.width).coerceIn(0f, 1f)) * 360f
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val r = 10.dp.toPx()
                        val x = ((hue / 360f) * size.width).coerceIn(r, (size.width - r).coerceAtLeast(r))
                        drawCircle(Color.White, radius = r, center = Offset(x, size.height / 2))
                        drawCircle(selectedColor, radius = 7.dp.toPx(), center = Offset(x, size.height / 2))
                    }
                }

                Column {
                    Text(
                        text = stringResource(R.string.color_saturation),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(value = sat, onValueChange = { sat = it }, valueRange = 0.15f..1f)
                    Text(
                        text = stringResource(R.string.color_brightness),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(value = value, onValueChange = { value = it }, valueRange = 0.2f..0.95f)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onColorSelected(selectedColor.toArgb() or 0xFF000000.toInt()) },
                shape = RoundedCornerShape(50)
            ) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            FilledTonalButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(50)
            ) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
