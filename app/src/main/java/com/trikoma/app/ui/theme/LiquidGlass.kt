package com.trikoma.app.ui.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow

/**
 * 全局液态玻璃背景采样源（由各页面内容层、MainActivity 主内容层与阅读器画布层分别注入）。
 */
val LocalLiquidGlassBackdrop = compositionLocalOf<Backdrop?> { null }

/**
 * 全局互斥弹窗关闭信号：当抽屉展开或触发互斥操作时递增，所有页面监听后自动收起搜索浮层、筛选弹窗与软键盘。
 */
val LocalDismissOverlaysTick = compositionLocalOf { 0 }

private val SubtleHighlightProvider: () -> Highlight = { Highlight.Ambient }

/**
 * 条件按需背景采集：仅在前景液态玻璃控件实际可见时挂载离屏 RenderNode，
 * 抽屉关闭 / 底栏隐藏 / 沉浸阅读时直接直通渲染（零全屏 FBO、零显存拷贝、零额外 GPU pass）。
 */
fun Modifier.conditionalLayerBackdrop(
    backdrop: LayerBackdrop,
    enabled: Boolean
): Modifier = if (enabled) this.layerBackdrop(backdrop) else this

/**
 * TriKoma 高性能 120Hz 高可读性液态玻璃材质修饰符（基于 Kyant0/AndroidLiquidGlass `backdrop` 2.0）：
 * - 直接传 `shadow = null` / `innerShadow = null`，彻底消除 backdrop ShadowNode/InnerShadowNode 每帧离屏 FBO 与 BlurMaskFilter 伪影；
 * - 默认对静态工具栏/顶栏关闭逐帧 AGSL `lens` 折射，仅在交互拖动滑块时开启光学透镜，模糊半径收束至 10dp，稳定跑满 120Hz；
 * - 精准标定明/暗主题磨砂白纱/深纱比例（WCAG AA/AAA 对比度）+ 精致描边轮廓；
 * - 低版本或无 Backdrop 场景自动降级为通透磨砂 Surface（零离屏开销）。
 */
@Composable
fun Modifier.liquidGlassSurface(
    shape: Shape,
    backdrop: Backdrop? = null,
    blurRadius: Dp = 10.dp,
    lensHeight: Dp = 10.dp,
    lensAmount: Dp = 18.dp,
    chromaticAberration: Boolean = false,
    tintColor: Color? = null,
    isDarkOverlay: Boolean = false,
    highLegibility: Boolean = false,
    @Suppress("UNUSED_PARAMETER") innerShadow: Boolean = false,
    enableLens: Boolean = false,
    exportedBackdrop: LayerBackdrop? = null,
    layerBlock: (GraphicsLayerScope.() -> Unit)? = null
): Modifier {
    val activeBackdrop = backdrop ?: LocalLiquidGlassBackdrop.current
    val scheme = MaterialTheme.colorScheme
    val isDarkTheme = isDarkOverlay || scheme.background.luminance() < 0.5f

    val resolvedTint = tintColor ?: when {
        isDarkOverlay -> Color(0xFF100F16).copy(alpha = 0.74f)
        highLegibility && isDarkTheme -> scheme.surfaceContainerHigh.copy(alpha = 0.84f)
        highLegibility -> Color.White.copy(alpha = 0.86f)
        isDarkTheme -> scheme.surfaceContainerHigh.copy(alpha = 0.78f)
        else -> Color.White.copy(alpha = 0.80f)
    }

    val glassBorder = if (isDarkOverlay || isDarkTheme) {
        Color.White.copy(alpha = 0.14f)
    } else {
        scheme.outlineVariant.copy(alpha = 0.34f)
    }

    // 限制单层最大模糊半径 10dp，保证 120Hz 滑动帧耗时远低于 8.33ms
    val effectiveBlur = blurRadius.coerceAtMost(10.dp)

    return if (activeBackdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val shapeBlock = remember(shape) { { shape } }
        val surfaceBlock: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit = remember(resolvedTint) {
            { drawRect(resolvedTint) }
        }
        val effectsBlock: com.kyant.backdrop.BackdropEffectScope.() -> Unit = remember(
            effectiveBlur, enableLens, lensHeight, lensAmount, chromaticAberration
        ) {
            {
                if (effectiveBlur > 0.dp) {
                    blur(effectiveBlur.toPx())
                }
                if (enableLens && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && lensAmount > 0.dp) {
                    vibrancy()
                    lens(
                        refractionHeight = lensHeight.toPx(),
                        refractionAmount = lensAmount.toPx(),
                        depthEffect = true,
                        chromaticAberration = chromaticAberration
                    )
                }
            }
        }
        this
            .drawBackdrop(
                backdrop = activeBackdrop,
                shape = shapeBlock,
                effects = effectsBlock,
                highlight = if (highLegibility) null else SubtleHighlightProvider,
                shadow = null,
                innerShadow = null,
                layerBlock = layerBlock,
                exportedBackdrop = exportedBackdrop,
                onDrawSurface = surfaceBlock
            )
            .border(width = 0.75.dp, color = glassBorder, shape = shape)
    } else {
        val fallbackBg = tintColor ?: when {
            isDarkOverlay -> Color(0xFF14131B).copy(alpha = 0.90f)
            isDarkTheme -> scheme.surfaceContainerHigh.copy(alpha = 0.93f)
            else -> Color.White.copy(alpha = 0.94f)
        }
        val fallbackBorder = if (isDarkOverlay || isDarkTheme) {
            Color.White.copy(alpha = 0.16f)
        } else {
            scheme.outlineVariant.copy(alpha = 0.34f)
        }
        val base = if (layerBlock != null) this.graphicsLayer(layerBlock) else this
        base
            .clip(shape)
            .background(fallbackBg)
            .border(width = 0.75.dp, color = fallbackBorder, shape = shape)
    }
}

/**
 * 交互式液态玻璃光学透镜滑块（用于可拖动浮岛底栏、分段导航胶囊）：
 * - 静止态走零 AGSL 轻量高光玻璃晶片（120Hz 滚动 0 GPU 着色器负载）；
 * - 手指按住拖动瞬间自动激活真实 AGSL 光学透镜折射与边缘色散，松手优雅回落；
 * - 传 `shadow = null` / `innerShadow = null` 杜绝离屏阴影开销。
 */
@Composable
fun Modifier.liquidGlassLens(
    shape: Shape,
    backdrop: Backdrop?,
    isInteractive: Boolean,
    layerBlock: GraphicsLayerScope.() -> Unit
): Modifier {
    val scheme = MaterialTheme.colorScheme
    val isDarkTheme = scheme.background.luminance() < 0.5f

    val sheenTint = if (isDarkTheme) {
        scheme.surfaceContainerHighest.copy(alpha = if (isInteractive) 0.62f else 0.78f)
    } else {
        Color.White.copy(alpha = if (isInteractive) 0.74f else 0.88f)
    }
    val accentTint = when {
        isInteractive && isDarkTheme -> scheme.primary.copy(alpha = 0.22f)
        isInteractive -> scheme.primary.copy(alpha = 0.14f)
        isDarkTheme -> scheme.primary.copy(alpha = 0.18f)
        else -> scheme.primary.copy(alpha = 0.12f)
    }

    return if (isInteractive && backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shapeBlock = remember(shape) { { shape } }
        val effectsBlock: com.kyant.backdrop.BackdropEffectScope.() -> Unit = remember {
            {
                vibrancy()
                lens(
                    refractionHeight = 10.dp.toPx(),
                    refractionAmount = 18.dp.toPx(),
                    depthEffect = true,
                    chromaticAberration = true
                )
            }
        }
        val surfaceBlock: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit = remember(sheenTint, accentTint) {
            {
                drawRect(sheenTint)
                drawRect(accentTint)
            }
        }
        this.drawBackdrop(
            backdrop = backdrop,
            shape = shapeBlock,
            effects = effectsBlock,
            highlight = SubtleHighlightProvider,
            shadow = null,
            innerShadow = null,
            layerBlock = layerBlock,
            onDrawSurface = surfaceBlock
        )
    } else {
        val fallbackFill = if (isDarkTheme) {
            scheme.primaryContainer.copy(alpha = if (isInteractive) 0.76f else 0.88f)
        } else {
            scheme.primaryContainer.copy(alpha = if (isInteractive) 0.78f else 0.82f)
        }
        this
            .graphicsLayer(layerBlock)
            .clip(shape)
            .background(fallbackFill)
            .border(
                width = 0.75.dp,
                color = if (isDarkTheme) Color.White.copy(alpha = 0.22f) else scheme.primary.copy(alpha = 0.18f),
                shape = shape
            )
    }
}

/**
 * 柔和动态取色氛围底景（使用 drawWithCache 缓存渐变着色器，每帧 0 对象分配）。
 */
@Composable
fun Modifier.ambientGlassBackdropCanvas(): Modifier {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    val primaryGlow = scheme.primaryContainer.copy(alpha = if (isDark) 0.22f else 0.36f)
    val tertiaryGlow = scheme.tertiaryContainer.copy(alpha = if (isDark) 0.18f else 0.28f)
    val secondaryGlow = scheme.secondaryContainer.copy(alpha = if (isDark) 0.14f else 0.22f)
    val baseBg = scheme.background

    return this.drawWithCache {
        val b1 = Brush.radialGradient(
            colors = listOf(primaryGlow, Color.Transparent),
            center = Offset(size.width * 0.16f, size.height * 0.08f),
            radius = (size.width * 0.88f).coerceAtLeast(1f)
        )
        val b2 = Brush.radialGradient(
            colors = listOf(tertiaryGlow, Color.Transparent),
            center = Offset(size.width * 0.88f, size.height * 0.32f),
            radius = (size.width * 0.78f).coerceAtLeast(1f)
        )
        val b3 = Brush.radialGradient(
            colors = listOf(secondaryGlow, Color.Transparent),
            center = Offset(size.width * 0.28f, size.height * 0.78f),
            radius = (size.width * 0.82f).coerceAtLeast(1f)
        )
        onDrawBehind {
            drawRect(baseBg)
            drawRect(brush = b1)
            drawRect(brush = b2)
            drawRect(brush = b3)
        }
    }
}

/** 整个标题和操作区使用不透明底色，阻止点击穿透到被遮住的列表项。 */
@Composable
fun Modifier.appHeaderSurface(): Modifier = this
    .background(MaterialTheme.colorScheme.background)
    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
    .pointerInput(Unit) { kotlinx.coroutines.awaitCancellation() }

/**
 * 底部通透渐隐遮罩（remember 缓存 Brush）。
 */
@Composable
fun bottomEdgeGlassScrimBrush(): Brush {
    val bg = MaterialTheme.colorScheme.background
    return remember(bg) {
        Brush.verticalGradient(
            0f to Color.Transparent,
            0.45f to bg.copy(alpha = 0.22f),
            1f to bg.copy(alpha = 0.74f)
        )
    }
}

/**
 * Material 3 Expressive 变形几何加载指示器（替代传统静态转圈）。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    contained: Boolean = false,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer
) {
    if (contained) {
        ContainedLoadingIndicator(
            modifier = modifier.size(size),
            containerColor = containerColor,
            indicatorColor = color
        )
    } else {
        LoadingIndicator(
            modifier = modifier.size(size),
            color = color
        )
    }
}

/**
 * Material 3 Expressive 波浪进度条（用于详情加载、下载进度等场景）。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveWavyProgressBar(
    modifier: Modifier = Modifier,
    progress: (() -> Float)? = null,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest
) {
    if (progress != null) {
        LinearWavyProgressIndicator(
            progress = progress,
            modifier = modifier,
            color = color,
            trackColor = trackColor
        )
    } else {
        LinearWavyProgressIndicator(
            modifier = modifier,
            color = color,
            trackColor = trackColor
        )
    }
}
