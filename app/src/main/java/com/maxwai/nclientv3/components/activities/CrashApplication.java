package com.maxwai.nclientv3.components.activities;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import androidx.annotation.DeprecatedSinceApi;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.maxwai.nclientv3.BuildConfig;
import com.maxwai.nclientv3.R;
import com.maxwai.nclientv3.async.database.DatabaseHelper;
import com.maxwai.nclientv3.async.downloader.DownloadGalleryV2;
import com.maxwai.nclientv3.settings.Database;
import com.maxwai.nclientv3.settings.Global;
import com.maxwai.nclientv3.settings.TagV2;
import com.maxwai.nclientv3.ui.theme.ThemeStateHolder;
import com.maxwai.nclientv3.utility.network.NetworkUtil;

public class CrashApplication extends Application {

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
        AppCompatDelegate.setCompatVectorFromResourcesEnabled(true);
        Global.initStorage(this);
        //noinspection resource
        Database.setDatabase(new DatabaseHelper(getApplicationContext()).getWritableDatabase());
        String version = Global.getLastVersion(this);
        SharedPreferences preferences = getSharedPreferences("Settings", 0);
        if (!BuildConfig.VERSION_NAME.equals(version))
            afterUpdateChecks(preferences, version);

        Global.initFromShared(this);
        NetworkUtil.initConnectivity(this);
        TagV2.initMinCount(this);
        TagV2.initSortByName(this);
        DownloadGalleryV2.loadDownloads(this);
        ThemeStateHolder.INSTANCE.init(this);
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            String theme = preferences.getString(getString(R.string.preference_key_theme_select), "");
            setDarkLightTheme(theme, this);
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
        if (!Global.hasStoragePermission(this)) return;
        Global.recursiveDelete(Global.UPDATEFOLDER);
        //noinspection ResultOfMethodCallIgnored
        Global.UPDATEFOLDER.mkdir();
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        try {
            Glide.get(this).trimMemory(level);
            if (level >= TRIM_MEMORY_UI_HIDDEN) {
                com.maxwai.nclientv3.ui.navigation.NavTransferCache.INSTANCE.trim(level >= TRIM_MEMORY_MODERATE);
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        try {
            Glide.get(this).clearMemory();
            com.maxwai.nclientv3.ui.navigation.NavTransferCache.INSTANCE.trim(true);
            com.maxwai.nclientv3.ui.components.CoverAspectRatioCache.INSTANCE.clear();
        } catch (Throwable ignored) {
        }
    }
}
