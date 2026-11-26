package com.maxwai.nclientv3.ui.components

import android.graphics.drawable.Animatable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.bumptech.glide.Glide
import com.bumptech.glide.Priority
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.load.resource.bitmap.Rotate
import com.bumptech.glide.load.resource.gif.GifDrawable
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import com.maxwai.nclientv3.R
import com.maxwai.nclientv3.settings.Global
import java.io.File

/**
 * Thread-safe in-memory cache for cover aspect ratios so Waterfall / Staggered grids
 * never relayout repeatedly when scrolling back or switching layout modes.
 */
object CoverAspectRatioCache {
    private val cache = LruCache<String, Float>(600)

    fun get(model: Any?): Float? = model?.toString()?.let { cache.get(it) }

    fun put(model: Any?, ratio: Float) {
        val key = model?.toString() ?: return
        cache.put(key, ratio)
    }
}

private sealed interface GlideLoadState {
    data object Loading : GlideLoadState
    data class Success(val drawable: Drawable) : GlideLoadState
    data object Error : GlideLoadState
}

/**
 * Memory-safe, zero-jank Compose image component backed by Glide 5 + OkHttp3.
 * Uses unified bitmap sizing (540px default) so Waterfall / Grid / Detail share L1 memory cache hits,
 * avoids per-card infinite shimmer tickers and AnimatedContent subcompositions,
 * and clears Glide targets immediately on disposal.
 */
@Composable
fun GlideAsyncImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    rotationDegrees: Int = 0,
    maxSizePx: Int = 540,
    respectDataPolicy: Boolean = true,
    priority: Priority = Priority.NORMAL,
    onRatioLoaded: ((Float) -> Unit)? = null,
    @DrawableRes fallbackRes: Int = R.drawable.ic_logo
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val policyAllows = !respectDataPolicy || Global.getDownloadPolicy() != Global.DataUsageType.NONE
    val effectiveModel = when {
        !policyAllows -> fallbackRes
        model == null -> fallbackRes
        model is File && !model.exists() -> fallbackRes
        else -> model
    }

    var state by remember(effectiveModel, rotationDegrees, maxSizePx) {
        mutableStateOf<GlideLoadState>(GlideLoadState.Loading)
    }

    DisposableEffect(appContext, effectiveModel, rotationDegrees, maxSizePx, priority) {
        val requestManager = try {
            Glide.with(appContext)
        } catch (_: Throwable) {
            null
        }
        if (requestManager == null) {
            state = GlideLoadState.Error
            return@DisposableEffect onDispose {}
        }

        val target = object : CustomTarget<Drawable>() {
            override fun onResourceReady(resource: Drawable, transition: Transition<in Drawable>?) {
                val w = resource.intrinsicWidth
                val h = resource.intrinsicHeight
                if (w > 0 && h > 0 && effectiveModel != fallbackRes) {
                    val clamped = (w.toFloat() / h.toFloat()).coerceIn(0.55f, 1.35f)
                    CoverAspectRatioCache.put(effectiveModel, clamped)
                    onRatioLoaded?.invoke(clamped)
                }
                if (resource is Animatable) {
                    resource.start()
                }
                state = GlideLoadState.Success(resource)
            }

            override fun onLoadFailed(errorDrawable: Drawable?) {
                state = GlideLoadState.Error
            }

            override fun onLoadCleared(placeholder: Drawable?) {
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
            .dontAnimate()

        if (maxSizePx > 0 && effectiveModel != fallbackRes) {
            builder = builder.override(maxSizePx)
        }
        if (rotationDegrees != 0) {
            builder = builder.transform(Rotate(rotationDegrees))
        }

        builder.into(target)

        onDispose {
            state = GlideLoadState.Loading
            try {
                requestManager.clear(target)
            } catch (_: Throwable) {
            }
        }
    }

    Box(modifier = modifier) {
        when (val loadState = state) {
            is GlideLoadState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                )
            }
            is GlideLoadState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BrokenImage,
                        contentDescription = contentDescription,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            is GlideLoadState.Success -> {
                val drawable = loadState.drawable
                if (drawable is GifDrawable) {
                    androidx.compose.ui.viewinterop.AndroidView(
                        factory = { ctx ->
                            android.widget.ImageView(ctx).apply {
                                scaleType = when (contentScale) {
                                    ContentScale.Fit -> android.widget.ImageView.ScaleType.FIT_CENTER
                                    else -> android.widget.ImageView.ScaleType.CENTER_CROP
                                }
                            }
                        },
                        update = { imageView ->
                            imageView.setImageDrawable(drawable)
                            drawable.start()
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    val bitmap = remember(drawable) {
                        when (drawable) {
                            is BitmapDrawable -> drawable.bitmap.asImageBitmap()
                            else -> drawable.toBitmap(
                                width = drawable.intrinsicWidth.coerceAtLeast(1),
                                height = drawable.intrinsicHeight.coerceAtLeast(1)
                            ).asImageBitmap()
                        }
                    }
                    Image(
                        bitmap = bitmap,
                        contentDescription = contentDescription,
                        contentScale = contentScale,
                        modifier = Modifier.fillMaxSize(),
                        colorFilter = if (effectiveModel == fallbackRes) {
                            ColorFilter.tint(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                        } else null
                    )
                }
            }
        }
    }
}

@Composable
fun ShimmerPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)
    )
}
