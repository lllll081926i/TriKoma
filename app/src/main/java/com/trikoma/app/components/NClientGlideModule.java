package com.trikoma.app.components;

import android.app.ActivityManager;
import android.content.Context;

import androidx.annotation.NonNull;

import com.bumptech.glide.Glide;
import com.bumptech.glide.GlideBuilder;
import com.bumptech.glide.Registry;
import com.bumptech.glide.annotation.GlideModule;
import com.bumptech.glide.integration.okhttp3.OkHttpUrlLoader;
import com.bumptech.glide.load.DecodeFormat;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.engine.bitmap_recycle.LruBitmapPool;
import com.bumptech.glide.load.engine.cache.InternalCacheDiskCacheFactory;
import com.bumptech.glide.load.engine.cache.LruResourceCache;
import com.bumptech.glide.load.engine.cache.MemorySizeCalculator;
import com.bumptech.glide.load.engine.executor.GlideExecutor;
import com.bumptech.glide.load.model.GlideUrl;
import com.bumptech.glide.module.AppGlideModule;
import com.bumptech.glide.request.RequestOptions;
import com.trikoma.app.settings.CacheLimitManager;
import com.trikoma.app.settings.Global;
import com.trikoma.app.sources.core.SourceGlideRegistrar;

import java.io.InputStream;

/**
 * 全局 Glide 内存与网络配置模块：
 * 1. 接入应用单例 OkHttpClient（复用连接池、Cookie 与鉴权头）；
 * 2. 采用 PREFER_RGB_565 解码格式降低封面与漫画位图约 50% 内存占用（含透明通道图片由 Glide 自动保真回退 ARGB_8888）；
 * 3. 按设备内存等级精确限制 L1 内存缓存与 BitmapPool 上限，避免漫画高频翻页触发 OOM 或 GC 抖动；
 * 4. 统一 250MB 内部磁盘缓存上限。
 */
@GlideModule
public final class NClientGlideModule extends AppGlideModule {

    private static final long MAX_MEMORY_CACHE_BYTES = 64L * 1024L * 1024L;
    private static final long MAX_BITMAP_POOL_BYTES = 32L * 1024L * 1024L;
    private static final long MID_MEMORY_CACHE_BYTES = 36L * 1024L * 1024L;
    private static final long MID_BITMAP_POOL_BYTES = 18L * 1024L * 1024L;
    private static final long LOW_RAM_MEMORY_CACHE_BYTES = 12L * 1024L * 1024L;
    private static final long LOW_RAM_BITMAP_POOL_BYTES = 6L * 1024L * 1024L;

    @Override
    public void applyOptions(@NonNull Context context, @NonNull GlideBuilder builder) {
        ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        boolean isLowRam = am != null && am.isLowRamDevice();
        int memClassMb = am != null ? am.getMemoryClass() : 192;

        MemorySizeCalculator calculator = new MemorySizeCalculator.Builder(context)
            .setMemoryCacheScreens(isLowRam ? 0.8f : 2.5f)
            .setBitmapPoolScreens(isLowRam ? 0.5f : 1.5f)
            .build();

        long capMem = isLowRam
            ? LOW_RAM_MEMORY_CACHE_BYTES
            : (memClassMb >= 256 ? MAX_MEMORY_CACHE_BYTES : MID_MEMORY_CACHE_BYTES);
        long capPool = isLowRam
            ? LOW_RAM_BITMAP_POOL_BYTES
            : (memClassMb >= 256 ? MAX_BITMAP_POOL_BYTES : MID_BITMAP_POOL_BYTES);

        long memLimit = Math.min(calculator.getMemoryCacheSize(), capMem);
        long poolLimit = Math.min(calculator.getBitmapPoolSize(), capPool);

        long diskLimit = CacheLimitManager.getGlideDiskCacheLimitBytes(context);

        // 提升网络与磁盘并发线程数（默认磁盘仅单线程），彻底消除快速上下滑动时的磁盘解码排队卡顿
        builder
            .setSourceExecutor(
                GlideExecutor.newSourceBuilder()
                    .setThreadCount(isLowRam ? 4 : 8)
                    .setName("glide-net")
                    .build()
            )
            .setDiskCacheExecutor(
                GlideExecutor.newDiskCacheBuilder()
                    .setThreadCount(isLowRam ? 2 : 4)
                    .setName("glide-disk")
                    .build()
            )
            .setMemoryCache(new LruResourceCache(memLimit))
            .setBitmapPool(new LruBitmapPool(poolLimit))
            .setDiskCache(new InternalCacheDiskCacheFactory(context, "image_cache", diskLimit))
            .setDefaultRequestOptions(
                new RequestOptions()
                    .format(DecodeFormat.PREFER_RGB_565)
                    .diskCacheStrategy(DiskCacheStrategy.AUTOMATIC)
            );
    }

    @Override
    public void registerComponents(@NonNull Context context, @NonNull Glide glide, @NonNull Registry registry) {
        final Context appContext = context.getApplicationContext();
        registry.replace(
            GlideUrl.class,
            InputStream.class,
            new OkHttpUrlLoader.Factory(request -> Global.getGlideClient(appContext).newCall(request))
        );
        SourceGlideRegistrar.register(appContext, registry);
    }

    @Override
    public boolean isManifestParsingEnabled() {
        return false;
    }
}
