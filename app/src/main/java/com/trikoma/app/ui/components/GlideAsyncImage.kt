package com.trikoma.app.ui.components

import android.graphics.drawable.Animatable
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.view.View
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable as ComposeAnimatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.bumptech.glide.Glide
import com.bumptech.glide.Priority
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.load.resource.bitmap.Rotate
import com.bumptech.glide.load.resource.gif.GifDrawable
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.target.Target
import com.bumptech.glide.request.transition.Transition
import com.trikoma.app.R
import com.trikoma.app.settings.Global
import com.trikoma.app.ui.theme.NClientMotion
import java.io.File

/**
 * Thread-safe in-memory cache for cover aspect ratios so Waterfall / Staggered grids
 * never relayout repeatedly when scrolling back or switching layout modes.
 */
object CoverAspectRatioCache {
    private val cache = LruCache<String, Float>(400)

    fun get(model: Any?): Float? = model?.toString()?.let { cache.get(it) }

    fun put(model: Any?, ratio: Float) {
        val key = model?.toString() ?: return
        cache.put(key, ratio)
    }

    fun clear() {
        cache.evictAll()
    }
}

/**
 * 同步帧零 L1 封面位图缓存（16MB，仅缓存 <=420px 的列表/网格封面缩略图）：
 * 120Hz 快速回滑时直接命中内存位图，跳过 DisposableEffect 与二次重组，首帧直出零闪烁。
 */
object CoverBitmapL1Cache {
    private const val MAX_BYTES = 12 * 1024 * 1024
    private data class Entry(val raw: android.graphics.Bitmap, val image: ImageBitmap)
    private val cache = object : LruCache<String, Entry>(MAX_BYTES) {
        override fun sizeOf(key: String, value: Entry): Int =
            value.raw.allocationByteCount.coerceAtLeast(1024)
    }

    fun buildKey(model: Any?, maxSizePx: Int): String? {
        if (model == null || maxSizePx <= 0 || maxSizePx > 420) return null
        return "$maxSizePx|$model"
    }

    fun get(key: String?): ImageBitmap? {
        if (key == null) return null
        val entry = cache.get(key) ?: return null
        return if (!entry.raw.isRecycled) entry.image else {
            cache.remove(key)
            null
        }
    }

    /**
     * 复制一份独立不可变位图存入 L1 缓存（与 Glide BitmapPool 彻底解耦，杜绝 Glide 回收池复用导致 Canvas 崩溃）。
     */
    fun putCopy(key: String?, source: android.graphics.Bitmap) {
        if (key == null || source.isRecycled || source.width > 480 || source.height > 680) return
        if (get(key) != null) return
        val cfg = source.config ?: android.graphics.Bitmap.Config.RGB_565
        val copy = try {
            source.copy(cfg, false)
        } catch (_: Throwable) {
            null
        } ?: return
        cache.put(key, Entry(copy, copy.asImageBitmap()))
    }

    @JvmStatic
    fun evictAll() {
        cache.evictAll()
    }
}

private sealed interface GlideLoadState {
    data object Loading : GlideLoadState
    data class BitmapSuccess(
        val bitmap: ImageBitmap,
        val fromMemoryCache: Boolean
    ) : GlideLoadState
    data class AnimatedSuccess(
        val drawable: Drawable,
        val fromMemoryCache: Boolean
    ) : GlideLoadState
    data object Error : GlideLoadState
}

/**
 * Memory-safe, zero-jank Compose image component backed by Glide 5 + OkHttp3.
 * Uses unified bitmap sizing (480px default) + RGB_565 decoding so Waterfall / Grid / Detail share L1 memory cache hits
 * with ~50% lower RAM footprint, skips fade-in for memory-cache hits while smoothly crossfading network/disk loads,
 * supports tap-to-retry on failures, and clears Glide targets immediately on disposal.
 */
@Composable
fun GlideAsyncImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    rotationDegrees: Int = 0,
    maxSizePx: Int = 480,
    maxHeightPx: Int? = null,
    respectDataPolicy: Boolean = true,
    priority: Priority = Priority.NORMAL,
    allowErrorRetry: Boolean = false,
    onRatioLoaded: ((Float) -> Unit)? = null,
    placeholderColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    @DrawableRes fallbackRes: Int = R.drawable.ic_logo
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val latestOnRatioLoaded by rememberUpdatedState(onRatioLoaded)
    val isLocalModel = model is File || (model is Uri && (model.scheme == "file" || model.scheme == "content"))
    val policyAllows = isLocalModel || !respectDataPolicy || Global.getDownloadPolicy() != Global.DataUsageType.NONE
    val useFallbackPainter = !policyAllows || model == null

    if (useFallbackPainter) {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(fallbackRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)),
                modifier = Modifier.size(44.dp)
            )
        }
        return
    }

    val effectiveModel = model
    val fastCacheKey = remember(effectiveModel, rotationDegrees, maxSizePx, maxHeightPx) {
        if (rotationDegrees == 0 && maxHeightPx == null) CoverBitmapL1Cache.buildKey(effectiveModel, maxSizePx) else null
    }
    var retryNonce by remember(effectiveModel) { mutableIntStateOf(0) }
    val initialFastCached = remember(effectiveModel, rotationDegrees, maxSizePx, maxHeightPx, retryNonce) {
        if (retryNonce == 0) CoverBitmapL1Cache.get(fastCacheKey) else null
    }
    var state by remember(effectiveModel, rotationDegrees, maxSizePx, maxHeightPx, retryNonce) {
        mutableStateOf<GlideLoadState>(
            if (initialFastCached != null) GlideLoadState.BitmapSuccess(initialFastCached, fromMemoryCache = true)
            else GlideLoadState.Loading
        )
    }

    DisposableEffect(appContext, effectiveModel, rotationDegrees, maxSizePx, maxHeightPx, retryNonce, initialFastCached != null) {
        if (initialFastCached != null) {
            return@DisposableEffect onDispose {}
        }
        val requestManager = try {
            Glide.with(appContext)
        } catch (_: Throwable) {
            null
        }
        if (requestManager == null) {
            state = GlideLoadState.Error
            return@DisposableEffect onDispose {}
        }

        var loadedFromMemory = false
        var activeAnim: Animatable? = null

        val target = object : CustomTarget<Drawable>() {
            override fun onResourceReady(resource: Drawable, transition: Transition<in Drawable>?) {
                val w = resource.intrinsicWidth
                val h = resource.intrinsicHeight
                if (w > 0 && h > 0) {
                    val natural = (w.toFloat() / h.toFloat()).coerceIn(0.12f, 3.5f)
                    CoverAspectRatioCache.put(effectiveModel, natural.coerceIn(0.55f, 1.35f))
                    latestOnRatioLoaded?.invoke(natural)
                }
                if (resource is GifDrawable) {
                    resource.setLoopCount(GifDrawable.LOOP_FOREVER)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && resource is AnimatedImageDrawable) {
                    resource.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                }
                val isAnimated = resource is Animatable
                if (isAnimated) {
                    activeAnim = resource as Animatable
                    state = GlideLoadState.AnimatedSuccess(
                        drawable = resource,
                        fromMemoryCache = loadedFromMemory
                    )
                } else {
                    activeAnim = null
                    val rawBitmap = when (resource) {
                        is BitmapDrawable -> resource.bitmap.takeUnless { it.isRecycled }
                        else -> {
                            val cap = if (maxSizePx > 0) maxSizePx.coerceIn(64, 1080) else 720
                            val rawW = resource.intrinsicWidth.coerceAtLeast(1)
                            val rawH = resource.intrinsicHeight.coerceAtLeast(1)
                            val scale = minOf(1f, cap.toFloat() / maxOf(rawW, rawH).toFloat())
                            resource.toBitmap(
                                width = (rawW * scale).toInt().coerceAtLeast(1),
                                height = (rawH * scale).toInt().coerceAtLeast(1)
                            )
                        }
                    } ?: run {
                        state = GlideLoadState.Error
                        return
                    }
                    CoverBitmapL1Cache.putCopy(fastCacheKey, rawBitmap)
                    val safeImageBitmap = CoverBitmapL1Cache.get(fastCacheKey) ?: rawBitmap.asImageBitmap()
                    state = GlideLoadState.BitmapSuccess(
                        bitmap = safeImageBitmap,
                        fromMemoryCache = loadedFromMemory
                    )
                }
            }

            override fun onLoadFailed(errorDrawable: Drawable?) {
                state = GlideLoadState.Error
            }

            override fun onLoadCleared(placeholder: Drawable?) {
                activeAnim?.stop()
                activeAnim = null
                state = GlideLoadState.Loading
            }
        }

        var builder = when (effectiveModel) {
            is Uri -> requestManager.load(effectiveModel)
            is File -> requestManager.load(effectiveModel)
            is Int -> requestManager.load(effectiveModel)
            is String -> requestManager.load(effectiveModel)
            else -> requestManager.load(effectiveModel)
        }
            .priority(priority)
            .diskCacheStrategy(DiskCacheStrategy.AUTOMATIC)
            .listener(object : RequestListener<Drawable> {
                override fun onLoadFailed(
                    e: GlideException?,
                    model: Any?,
                    target: Target<Drawable>,
                    isFirstResource: Boolean
                ): Boolean = false

                override fun onResourceReady(
                    resource: Drawable,
                    model: Any,
                    target: Target<Drawable>?,
                    dataSource: DataSource,
                    isFirstResource: Boolean
                ): Boolean {
                    loadedFromMemory = dataSource == DataSource.MEMORY_CACHE
                    return false
                }
            })

        if (maxSizePx > 0) {
            builder = if (maxHeightPx != null && maxHeightPx > 0) {
                builder.override(maxSizePx, maxHeightPx)
            } else {
                builder.override(maxSizePx)
            }
        }
        if (rotationDegrees != 0) {
            builder = builder.transform(Rotate(rotationDegrees))
        }

        builder.into(target)

        onDispose {
            activeAnim?.stop()
            activeAnim = null
            state = GlideLoadState.Loading
            try {
                requestManager.clear(target)
            } catch (_: Throwable) {
            }
        }
    }

    Box(
        modifier = modifier.background(placeholderColor)
    ) {
        when (val loadState = state) {
            is GlideLoadState.Loading -> Unit
            is GlideLoadState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        .then(
                            if (allowErrorRetry) {
                                Modifier.clickable {
                                    state = GlideLoadState.Loading
                                    retryNonce++
                                }
                            } else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (allowErrorRetry) Icons.Rounded.Refresh else Icons.Rounded.BrokenImage,
                            contentDescription = contentDescription,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
            is GlideLoadState.BitmapSuccess -> {
                if (loadState.fromMemoryCache) {
                    // L1 内存缓存命中：零 Animatable、零 LaunchedEffect、零 graphicsLayer 离屏层，极致滚动帧率
                    Image(
                        bitmap = loadState.bitmap,
                        contentDescription = contentDescription,
                        contentScale = contentScale,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    val alphaAnim = remember(loadState.bitmap) { ComposeAnimatable(0f) }
                    LaunchedEffect(loadState.bitmap) {
                        alphaAnim.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 110, easing = NClientMotion.EmphasizedDecelerate)
                        )
                    }
                    Image(
                        bitmap = loadState.bitmap,
                        contentDescription = contentDescription,
                        contentScale = contentScale,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = alphaAnim.value }
                    )
                }
            }
            is GlideLoadState.AnimatedSuccess -> {
                val drawable = loadState.drawable
                val alphaAnim = remember(drawable) {
                    ComposeAnimatable(if (loadState.fromMemoryCache) 1f else 0f)
                }
                LaunchedEffect(drawable) {
                    if (!loadState.fromMemoryCache) {
                        alphaAnim.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 150, easing = NClientMotion.EmphasizedDecelerate)
                        )
                    }
                }
                androidx.compose.ui.viewinterop.AndroidView(
                    factory = { ctx ->
                        android.widget.ImageView(ctx).apply {
                            scaleType = when (contentScale) {
                                ContentScale.FillWidth -> android.widget.ImageView.ScaleType.FIT_XY
                                ContentScale.Fit -> android.widget.ImageView.ScaleType.FIT_CENTER
                                else -> android.widget.ImageView.ScaleType.CENTER_CROP
                            }
                            adjustViewBounds = true
                            addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                                override fun onViewAttachedToWindow(v: View) {
                                    (this@apply.drawable as? Animatable)?.start()
                                }
                                override fun onViewDetachedFromWindow(v: View) {
                                    (this@apply.drawable as? Animatable)?.stop()
                                }
                            })
                        }
                    },
                    update = { imageView ->
                        if (imageView.drawable !== drawable) {
                            imageView.setImageDrawable(drawable)
                        }
                        imageView.post {
                            if (imageView.isAttachedToWindow) {
                                (imageView.drawable as? Animatable)?.start()
                            }
                        }
                    },
                    onRelease = { imageView ->
                        (imageView.drawable as? Animatable)?.stop()
                        imageView.setImageDrawable(null)
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (loadState.fromMemoryCache) Modifier
                            else Modifier.graphicsLayer { alpha = alphaAnim.value }
                        )
                )
            }
        }
    }
}

@Composable
fun ShimmerPlaceholder(modifier: Modifier = Modifier) {
    val baseColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlightColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.72f)
    val transition = rememberInfiniteTransition(label = "placeholderSweep")
    // Keep as State<Float> (never `by` in Composition) so animation only invalidates the Draw phase at 0 recompositions/sec!
    val progressState = transition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "placeholderOffset"
    )
    Box(
        modifier = modifier.drawWithCache {
            val w = size.width.coerceAtLeast(1f)
            val h = size.height.coerceAtLeast(1f)
            val brush = Brush.linearGradient(
                colors = listOf(baseColor, highlightColor, baseColor),
                start = Offset(-w * 0.45f, 0f),
                end = Offset(w * 0.45f, h * 0.65f)
            )
            onDrawBehind {
                drawRect(color = baseColor)
                translate(left = w * progressState.value) {
                    drawRect(brush = brush)
                }
            }
        }
    )
}
