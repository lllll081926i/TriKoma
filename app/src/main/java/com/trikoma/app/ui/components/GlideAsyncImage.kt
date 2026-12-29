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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import com.trikoma.app.utility.network.NetworkUtil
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
import com.bumptech.glide.load.resource.bitmap.DownsampleStrategy
import com.trikoma.app.sources.core.EhSpriteThumbModel
import com.trikoma.app.sources.core.JmStripImage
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
import com.trikoma.app.ui.theme.ExpressiveLoadingIndicator
import androidx.compose.ui.res.stringResource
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

private sealed interface GlideLoadState {
    data object Loading : GlideLoadState
    data class BitmapSuccess(
        val bitmap: ImageBitmap,
        val fromMemoryCache: Boolean
    ) : GlideLoadState
    data class DrawableSuccess(
        val drawable: Drawable,
        val fromMemoryCache: Boolean
    ) : GlideLoadState
    data object Error : GlideLoadState
}

val LocalImagePolicy = compositionLocalOf { Global.getDownloadPolicy() }

@Composable
fun ImagePolicyProvider(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val connection by NetworkUtil.connectionType().collectAsState()
    val prefs = remember(context) { context.getSharedPreferences("Settings", android.content.Context.MODE_PRIVATE) }
    val mobileKey = stringResource(R.string.key_mobile_usage)
    val wifiKey = stringResource(R.string.key_wifi_usage)
    var version by remember { mutableIntStateOf(0) }
    DisposableEffect(prefs, mobileKey, wifiKey) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key == mobileKey || key == wifiKey) version++
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val policy = remember(version, connection) {
        fun get(key: String) = Global.DataUsageType.entries.getOrElse(prefs.getInt(key, 2)) { Global.DataUsageType.NONE }
        Global.imagePolicy(connection, get(mobileKey), get(wifiKey))
    }
    CompositionLocalProvider(LocalImagePolicy provides policy, content = content)
}

/** 由 Glide 目标持有位图，离开组合时清理请求。 */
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
    val policyAllows = isLocalModel || !respectDataPolicy || LocalImagePolicy.current != Global.DataUsageType.NONE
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
    var retryNonce by remember(effectiveModel) { mutableIntStateOf(0) }
    var state by remember(effectiveModel, rotationDegrees, maxSizePx, maxHeightPx, retryNonce) {
        mutableStateOf<GlideLoadState>(GlideLoadState.Loading)
    }

    DisposableEffect(appContext, effectiveModel, rotationDegrees, maxSizePx, maxHeightPx, retryNonce, priority) {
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
                if (w > 0 && h > 0 && latestOnRatioLoaded != null) {
                    val natural = (w.toFloat() / h).coerceIn(0.05f, 20f)
                    if (maxHeightPx == null) CoverAspectRatioCache.put(effectiveModel, natural.coerceIn(0.55f, 1.35f))
                    latestOnRatioLoaded?.invoke(natural)
                }
                if (resource is GifDrawable) {
                    resource.setLoopCount(GifDrawable.LOOP_FOREVER)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && resource is AnimatedImageDrawable) {
                    resource.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                }
                if (resource !is BitmapDrawable) {
                    activeAnim = resource as? Animatable
                    state = GlideLoadState.DrawableSuccess(
                        drawable = resource,
                        fromMemoryCache = loadedFromMemory
                    )
                } else {
                    activeAnim = null
                    if (resource.bitmap.isRecycled) {
                        state = GlideLoadState.Error
                        return
                    }
                    state = GlideLoadState.BitmapSuccess(
                        bitmap = resource.bitmap.asImageBitmap(),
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

        val diskStrategy = when (effectiveModel) {
            is JmStripImage -> DiskCacheStrategy.NONE // JM 使用独立的整页磁盘缓存
            is EhSpriteThumbModel -> DiskCacheStrategy.RESOURCE
            else -> DiskCacheStrategy.AUTOMATIC
        }
        var builder = requestManager.load(effectiveModel)
            .priority(priority)
            .downsample(DownsampleStrategy.CENTER_INSIDE)
            .diskCacheStrategy(diskStrategy)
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
            is GlideLoadState.Loading -> if (maxHeightPx != null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ExpressiveLoadingIndicator(size = 36.dp, color = Color.White)
                }
            }
            is GlideLoadState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(if (maxHeightPx != null) placeholderColor else MaterialTheme.colorScheme.surfaceContainerHighest)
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
                            contentDescription = if (allowErrorRetry) stringResource(R.string.retry) else contentDescription,
                            tint = if (maxHeightPx != null) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
            is GlideLoadState.BitmapSuccess -> {
                if (loadState.fromMemoryCache || maxHeightPx != null) {
                    // 条漫和内存命中直接上屏，避免整页淡入。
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
            is GlideLoadState.DrawableSuccess -> {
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
                        imageView.contentDescription = contentDescription
                        if (imageView.isAttachedToWindow) (drawable as? Animatable)?.start()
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
