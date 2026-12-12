package com.maxwai.nclientv3.components.activities;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import androidx.annotation.DeprecatedSinceApi;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;

import com.maxwai.nclientv3.BuildConfig;
import com.maxwai.nclientv3.R;
import com.maxwai.nclientv3.async.database.DatabaseHelper;
import com.maxwai.nclientv3.async.database.Queries;
import com.maxwai.nclientv3.async.downloader.DownloadGalleryV2;
import com.maxwai.nclientv3.settings.Global;
import com.maxwai.nclientv3.settings.TagV2;
import com.maxwai.nclientv3.ui.theme.ThemeStateHolder;
import com.maxwai.nclientv3.utility.LogUtility;
import com.maxwai.nclientv3.utility.network.NetworkUtil;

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
        com.maxwai.nclientv3.settings.Login.initLogin(this);
        com.maxwai.nclientv3.settings.PrivacyLockManager.init(this);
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
            } catch (Throwable t) {
                LogUtility.w("Background startup task failed", t);
            }
        });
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
        if (Global.UPDATEFOLDER != null && Global.hasStoragePermission(this)) {
            Global.recursiveDelete(Global.UPDATEFOLDER);
            //noinspection ResultOfMethodCallIgnored
            Global.UPDATEFOLDER.mkdir();
        }
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        try {
            com.bumptech.glide.Glide.get(this).trimMemory(level);
            if (level >= TRIM_MEMORY_UI_HIDDEN) {
                com.maxwai.nclientv3.ui.navigation.NavTransferCache.INSTANCE.trim(level >= TRIM_MEMORY_MODERATE);
                if (level >= TRIM_MEMORY_MODERATE) {
                    com.maxwai.nclientv3.ui.components.CoverAspectRatioCache.INSTANCE.clear();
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
            com.maxwai.nclientv3.ui.navigation.NavTransferCache.INSTANCE.trim(true);
            com.maxwai.nclientv3.ui.components.CoverAspectRatioCache.INSTANCE.clear();
        } catch (Throwable ignored) {
        }
    }
}
