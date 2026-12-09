package com.maxwai.nclientv3.components;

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
import com.bumptech.glide.load.model.GlideUrl;
import com.bumptech.glide.module.AppGlideModule;
import com.bumptech.glide.request.RequestOptions;
import com.maxwai.nclientv3.settings.Global;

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

    private static final long DISK_CACHE_SIZE_BYTES = 250L * 1024L * 1024L;
    private static final long MAX_MEMORY_CACHE_BYTES = 32L * 1024L * 1024L;
    private static final long MAX_BITMAP_POOL_BYTES = 16L * 1024L * 1024L;
    private static final long LOW_RAM_MEMORY_CACHE_BYTES = 16L * 1024L * 1024L;
    private static final long LOW_RAM_BITMAP_POOL_BYTES = 8L * 1024L * 1024L;

    @Override
    public void applyOptions(@NonNull Context context, @NonNull GlideBuilder builder) {
        ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        boolean isLowRam = am != null && am.isLowRamDevice();

        MemorySizeCalculator calculator = new MemorySizeCalculator.Builder(context)
            .setMemoryCacheScreens(isLowRam ? 0.8f : 1.25f)
            .setBitmapPoolScreens(isLowRam ? 0.5f : 0.75f)
            .build();

        long memLimit = Math.min(
            calculator.getMemoryCacheSize(),
            isLowRam ? LOW_RAM_MEMORY_CACHE_BYTES : MAX_MEMORY_CACHE_BYTES
        );
        long poolLimit = Math.min(
            calculator.getBitmapPoolSize(),
            isLowRam ? LOW_RAM_BITMAP_POOL_BYTES : MAX_BITMAP_POOL_BYTES
        );

        builder
            .setMemoryCache(new LruResourceCache(memLimit))
            .setBitmapPool(new LruBitmapPool(poolLimit))
            .setDiskCache(new InternalCacheDiskCacheFactory(context, "image_cache", DISK_CACHE_SIZE_BYTES))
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
    }

    @Override
    public boolean isManifestParsingEnabled() {
        return false;
    }
}
