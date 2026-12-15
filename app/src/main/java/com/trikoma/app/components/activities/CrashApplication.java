package com.trikoma.app.components.activities;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import androidx.annotation.DeprecatedSinceApi;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;

import com.trikoma.app.BuildConfig;
import com.trikoma.app.R;
import com.trikoma.app.async.database.DatabaseHelper;
import com.trikoma.app.async.database.Queries;
import com.trikoma.app.async.downloader.DownloadGalleryV2;
import com.trikoma.app.settings.Global;
import com.trikoma.app.settings.TagV2;
import com.trikoma.app.ui.theme.ThemeStateHolder;
import com.trikoma.app.utility.LogUtility;
import com.trikoma.app.utility.network.NetworkUtil;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CrashApplication extends Application {
    private static final ExecutorService STARTUP_IO = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "nclient-startup-io");
        t.setPriority(Thread.NORM_PRIORITY - 1);
        return t;
    });

    /**
     * Don't use on API >= 31 (S)
     */
    @DeprecatedSinceApi(api = Build.VERSION_CODES.S)
    public static void setDarkLightTheme(String theme, Context ctx) {
        String[] availableThemes = ctx.getResources().getStringArray(R.array.theme_data);
        ContextCompat.getMainExecutor(ctx).execute(() ->
            AppCompatDelegate.setDefaultNightMode(theme.equals(availableThemes[0]) ? // light
                AppCompatDelegate.MODE_NIGHT_NO :
                AppCompatDelegate.MODE_NIGHT_YES));
    }

    @Override
    public void onCreate() {
        super.onCreate();
        final Context appCtx = getApplicationContext();
        SharedPreferences preferences = getSharedPreferences("Settings", 0);

        // Fast synchronous init needed before first Compose frame (zero disk mkdir/Binder IPC on Main Thread!)
        ThemeStateHolder.INSTANCE.init(this);
        // DatabaseHelper.onOpen() invokes Database.setDatabase(db) once (no duplicate init)
        //noinspection resource
        new DatabaseHelper(appCtx).getWritableDatabase();
        Global.reloadPreferencesOnly(this);
        com.trikoma.app.settings.ProxyManager.init(this);
        com.trikoma.app.settings.Login.initLogin(this);
        com.trikoma.app.settings.PrivacyLockManager.init(this);
        NetworkUtil.initConnectivity(this);
        TagV2.initMinCount(this);
        TagV2.initSortByName(this);

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            String theme = preferences.getString(getString(R.string.preference_key_theme_select), "");
            setDarkLightTheme(theme, this);
        }

        // Defer disk mkdirs, OkHttp DiskLruCache, NotificationChannel IPC & download queue hydration off Main Thread
        final String lastVersion = Global.getLastVersion(this);
        STARTUP_IO.execute(() -> {
            try {
                Global.initStorage(appCtx);
                Global.initFromShared(appCtx);
                if (!BuildConfig.VERSION_NAME.equals(lastVersion)) {
                    afterUpdateChecks(preferences, lastVersion);
                }
                Queries.GalleryTable.clearGalleries();
                DownloadGalleryV2.loadDownloads(appCtx);
                cleanupStaleShareCache(appCtx);
                com.trikoma.app.sources.core.MultiSourceStore.INSTANCE.pruneOldRecords();
                com.trikoma.app.settings.CacheLimitManager.enforceCacheLimit(appCtx);
            } catch (Throwable t) {
                LogUtility.w("Background startup task failed", t);
            }
        });
    }

    private void cleanupStaleShareCache(Context appCtx) {
        long cutoff = System.currentTimeMillis() - 24L * 60L * 60L * 1000L;
        File shareDir = new File(appCtx.getCacheDir(), "share");
        if (shareDir.isDirectory()) {
            File[] files = shareDir.listFiles();
            if (files != null) {
                for (File f : files) {
                    if (f.lastModified() < cutoff) {
                        //noinspection ResultOfMethodCallIgnored
                        f.delete();
                    }
                }
            }
        }
        File[] cacheFiles = appCtx.getCacheDir().listFiles();
        if (cacheFiles != null) {
            for (File f : cacheFiles) {
                if (f.isFile() && f.getName().startsWith("toSend") && f.lastModified() < cutoff) {
                    //noinspection ResultOfMethodCallIgnored
                    f.delete();
                }
            }
        }
    }

    private void afterUpdateChecks(SharedPreferences preferences, String oldVersion) {
        SharedPreferences.Editor editor = preferences.edit();
        removeOldUpdates();
        if ("0.0.0".equals(oldVersion))
            editor.putBoolean(getString(R.string.preference_key_check_update), true);
        editor.apply();
        Global.setLastVersion(this);
    }

    private void removeOldUpdates() {
        File cacheUpdates = new File(getCacheDir(), "updates");
        if (cacheUpdates.exists()) {
            Global.recursiveDelete(cacheUpdates);
        }
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        try {
            com.bumptech.glide.Glide.get(this).trimMemory(level);
            if (level >= TRIM_MEMORY_UI_HIDDEN) {
                com.trikoma.app.ui.navigation.NavTransferCache.INSTANCE.trim(level >= TRIM_MEMORY_MODERATE);
                com.trikoma.app.sources.core.EhSpriteSheetCache.evictAll();
                com.trikoma.app.ui.components.CoverBitmapL1Cache.evictAll();
                if (level >= TRIM_MEMORY_MODERATE) {
                    com.trikoma.app.ui.components.CoverAspectRatioCache.INSTANCE.clear();
            com.trikoma.app.ui.components.CoverBitmapL1Cache.evictAll();
                    com.trikoma.app.sources.eh.EhApiClient.clearCaches();
                }
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        try {
            com.bumptech.glide.Glide.get(this).clearMemory();
            com.trikoma.app.ui.navigation.NavTransferCache.INSTANCE.trim(true);
            com.trikoma.app.ui.components.CoverAspectRatioCache.INSTANCE.clear();
            com.trikoma.app.ui.components.CoverBitmapL1Cache.evictAll();
            com.trikoma.app.sources.core.EhSpriteSheetCache.evictAll();
            com.trikoma.app.sources.eh.EhApiClient.clearCaches();
        } catch (Throwable ignored) {
        }
    }
}
