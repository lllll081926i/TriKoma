package com.maxwai.nclientv3.settings;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.graphics.Point;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.util.DisplayMetrics;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.graphics.drawable.DrawableCompat;

import com.maxwai.nclientv3.BuildConfig;
import com.maxwai.nclientv3.CopyToClipboardActivity;
import com.maxwai.nclientv3.R;
import com.maxwai.nclientv3.api.components.GenericGallery;
import com.maxwai.nclientv3.api.enums.Language;
import com.maxwai.nclientv3.api.enums.SortType;
import com.maxwai.nclientv3.api.enums.TitleType;
import com.maxwai.nclientv3.api.local.LocalSortType;
import com.maxwai.nclientv3.components.CdnMirrorInterceptor;
import com.maxwai.nclientv3.components.CustomCookieJar;
import com.maxwai.nclientv3.utility.LogUtility;
import com.maxwai.nclientv3.utility.Utility;
import com.maxwai.nclientv3.utility.network.NetworkUtil;
import com.franmontiel.persistentcookiejar.cache.SetCookieCache;
import com.franmontiel.persistentcookiejar.persistence.SharedPrefsCookiePersistor;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

import okhttp3.Cache;
import okhttp3.ConnectionPool;
import okhttp3.CookieJar;
import okhttp3.Dispatcher;
import okhttp3.OkHttpClient;

public class Global {
    public static final String CHANNEL_ID1 = "download_gallery", CHANNEL_ID2 = "create_pdf", CHANNEL_ID3 = "create_zip";
    private static final String MAINFOLDER_NAME = "NClientV3";
    private static final String DOWNLOADFOLDER_NAME = "Download";
    private static final String SCREENFOLDER_NAME = "Screen";
    private static final String PDFFOLDER_NAME = "PDF";
    private static final String UPDATEFOLDER_NAME = "Update";
    private static final String ZIPFOLDER_NAME = "ZIP";
    private static final String BACKUPFOLDER_NAME = "Backup";
    private static final DisplayMetrics lastDisplay = new DisplayMetrics();
    private static final Object CLIENT_LOCK = new Object();
    private static final ConnectionPool SHARED_CONNECTION_POOL = new ConnectionPool(16, 5, TimeUnit.MINUTES);
    private static final ConcurrentHashMap<Integer, File> galleryFolderIndex = new ConcurrentHashMap<>();
    private static volatile boolean folderIndexBuilt = false;
    public static volatile OkHttpClient client = null;
    private static volatile OkHttpClient glideClient = null;
    private static volatile OkHttpClient refreshClient = null;
    private static volatile CustomCookieJar activeCookieJar = null;
    public static File MAINFOLDER;
    public static File DOWNLOADFOLDER;
    public static File SCREENFOLDER;
    public static File PDFFOLDER;
    public static File UPDATEFOLDER;
    public static File ZIPFOLDER;
    public static File BACKUPFOLDER;
    private static Language onlyLanguage;
    private static TitleType titleType;
    private static SortType sortType;
    private static LocalSortType localSortType;
    private static boolean buttonChangePage, hideMultitask, enableBeta, volumeOverride, zoomOneColumn, keepHistory, lockScreen, onlyTag, showTitles, removeAvoidedGalleries, useRtl;
    private static DataUsageType usageMobile, usageWifi;
    private static String lastVersion, mirror;
    private static int maxHistory, columnCount, maxId, galleryWidth = -1, galleryHeight = -1;
    private static int colPortStat, colLandStat, colPortHist, colLandHist, colPortMain, colLandMain, colPortDownload, colLandDownload, colLandFavorite, colPortFavorite;
    private static boolean infiniteScrollMain, infiniteScrollFavorite, exactTagMatch;
    private static int defaultZoom, offscreenLimit;
    private static Point screenSize;

    public static long recursiveSize(File path) {
        if (path.isFile()) return path.length();
        long size = 0;
        File[] files = path.listFiles();
        if (files == null) return size;
        for (File f : files)
            size += f.isFile() ? f.length() : recursiveSize(f);

        return size;
    }

    public static boolean isExactTagMatch() {
        return exactTagMatch;
    }

    public static int getFavoriteLimit(Context context) {
        return context.getSharedPreferences("Settings", 0).getInt(context.getString(R.string.preference_key_favorite_limit), 10);
    }

    public static String getLastVersion(Context context) {
        if (context != null)
            lastVersion = context.getSharedPreferences("Settings", 0).getString("last_version", "0.0.0");
        return lastVersion;
    }

    public static boolean isEnableBeta() {
        return enableBeta;
    }

    public static void setEnableBeta(boolean enableBeta) {
        Global.enableBeta = enableBeta;
    }

    public static void setLastVersion(Context context) {
        lastVersion = BuildConfig.VERSION_NAME;
        context.getSharedPreferences("Settings", 0).edit().putString("last_version", lastVersion).apply();
    }


    public static int getColLandHistory() {
        return colLandHist;
    }

    public static int getColPortHistory() {
        return colPortHist;
    }

    public static int getColLandStatus() {
        return colLandStat;
    }

    public static int getColPortStatus() {
        return colPortStat;
    }

    public static boolean isDestroyed(Activity activity) {
        return activity.isDestroyed();
    }

    @Nullable
    public static String getDefaultFileParent(Context context) {
        File f;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            f = context.getExternalFilesDir(null);
        } else {
            f = Environment.getExternalStorageDirectory();
        }
        return f == null ? null : f.getAbsolutePath();
    }

    private static void initFilesTree(@NonNull Context context) {
        SharedPreferences prefs = context.getSharedPreferences("Settings", Context.MODE_PRIVATE);
        List<File> files = getUsableFolders(context);
        String path = prefs.getString(context.getString(R.string.preference_key_save_path), Objects.requireNonNull(getDefaultFileParent(context)));
        File ROOTFOLDER = new File(path);
        //in case the permission is removed
        if (!files.contains(ROOTFOLDER) && !isExternalStorageManager() && !(ROOTFOLDER.exists() && ROOTFOLDER.canWrite()))
            ROOTFOLDER = new File(Objects.requireNonNull(getDefaultFileParent(context)));
        MAINFOLDER = new File(ROOTFOLDER, MAINFOLDER_NAME);
        LogUtility.d(MAINFOLDER);

        String customDl = prefs.getString("custom_download_path", "");
        File customDlDir = customDl.isEmpty() ? null : new File(customDl);
        if (customDlDir != null && (customDlDir.exists() || customDlDir.mkdirs()) && customDlDir.canWrite()) {
            DOWNLOADFOLDER = customDlDir;
        } else {
            DOWNLOADFOLDER = new File(MAINFOLDER, DOWNLOADFOLDER_NAME);
        }

        SCREENFOLDER = new File(MAINFOLDER, SCREENFOLDER_NAME);
        UPDATEFOLDER = new File(MAINFOLDER, UPDATEFOLDER_NAME);

        String customExport = prefs.getString("custom_export_path", "");
        File customExpDir = customExport.isEmpty() ? null : new File(customExport);
        if (customExpDir != null && (customExpDir.exists() || customExpDir.mkdirs()) && customExpDir.canWrite()) {
            PDFFOLDER = new File(customExpDir, PDFFOLDER_NAME);
            ZIPFOLDER = new File(customExpDir, ZIPFOLDER_NAME);
            BACKUPFOLDER = new File(customExpDir, BACKUPFOLDER_NAME);
        } else {
            PDFFOLDER = new File(MAINFOLDER, PDFFOLDER_NAME);
            ZIPFOLDER = new File(MAINFOLDER, ZIPFOLDER_NAME);
            BACKUPFOLDER = new File(MAINFOLDER, BACKUPFOLDER_NAME);
        }
    }

    public static void setCustomDownloadPath(@NonNull Context context, @Nullable String path) {
        context.getSharedPreferences("Settings", Context.MODE_PRIVATE).edit()
            .putString("custom_download_path", path == null ? "" : path.trim())
            .apply();
        initStorage(context);
    }

    @NonNull
    public static String getCustomDownloadPath(@NonNull Context context) {
        return context.getSharedPreferences("Settings", Context.MODE_PRIVATE)
            .getString("custom_download_path", "");
    }

    public static void setCustomExportPath(@NonNull Context context, @Nullable String path) {
        context.getSharedPreferences("Settings", Context.MODE_PRIVATE).edit()
            .putString("custom_export_path", path == null ? "" : path.trim())
            .apply();
        initStorage(context);
    }

    @NonNull
    public static String getCustomExportPath(@NonNull Context context) {
        return context.getSharedPreferences("Settings", Context.MODE_PRIVATE)
            .getString("custom_export_path", "");
    }

    public static void setCustomExportTreeUri(@NonNull Context context, @Nullable Uri uri) {
        context.getSharedPreferences("Settings", Context.MODE_PRIVATE).edit()
            .putString("custom_export_tree_uri", uri == null ? "" : uri.toString())
            .apply();
    }

    @Nullable
    public static Uri getCustomExportTreeUri(@NonNull Context context) {
        String s = context.getSharedPreferences("Settings", Context.MODE_PRIVATE)
            .getString("custom_export_tree_uri", "");
        return s.isEmpty() ? null : Uri.parse(s);
    }

    @Nullable
    public static OkHttpClient getClient() {
        return client;
    }

    @NonNull
    public static OkHttpClient getClient(@NonNull Context context) {
        OkHttpClient local = client;
        if (local == null) {
            initHttpClient(context);
            local = client;
        }
        return Objects.requireNonNull(local);
    }

    @NonNull
    public static OkHttpClient getGlideClient(@NonNull Context context) {
        OkHttpClient local = glideClient;
        if (local == null) {
            initHttpClient(context);
            local = glideClient;
        }
        return Objects.requireNonNull(local);
    }

    @NonNull
    public static OkHttpClient getRefreshClient(@NonNull Context context) {
        OkHttpClient local = refreshClient;
        if (local == null) {
            initHttpClient(context);
            local = refreshClient;
        }
        return Objects.requireNonNull(local);
    }

    public static void clearCookies(@NonNull Context context) {
        CustomCookieJar jar = activeCookieJar;
        if (jar != null) {
            jar.clear();
        }
        context.getApplicationContext().getSharedPreferences("Login", Context.MODE_PRIVATE).edit().clear().apply();
    }

    public static int getGalleryWidth() {
        return galleryWidth;
    }

    public static void initScreenSize(AppCompatActivity activity) {
        if (screenSize == null) {
            screenSize = new Point();
            activity.getWindowManager().getDefaultDisplay().getSize(screenSize);
        }
    }

    private static void initGallerySize() {
        galleryHeight = screenSize.y / 2;
        galleryWidth = (galleryHeight * 3) / 4;//the ratio is 3:4
    }

    public static int getGalleryHeight() {
        return galleryHeight;
    }

    public static int getMaxHistory() {
        return maxHistory;
    }

    public static boolean isInfiniteScrollMain() {
        return infiniteScrollMain;
    }

    public static boolean isInfiniteScrollFavorite() {
        return infiniteScrollFavorite;
    }


    private static void initTitleType(@NonNull Context context) {
        String s = context.getSharedPreferences("Settings", 0).getString(context.getString(R.string.preference_key_title_type), "pretty");
        switch (s) {
            case "pretty":
                titleType = TitleType.PRETTY;
                break;
            case "english":
                titleType = TitleType.ENGLISH;
                break;
            case "japanese":
                titleType = TitleType.JAPANESE;
                break;
        }
    }

    public static int getDeviceWidth(@Nullable Activity activity) {
        getDeviceMetrics(activity);
        return lastDisplay.widthPixels;
    }

    public static int getDeviceHeight(@Nullable Activity activity) {
        getDeviceMetrics(activity);
        return lastDisplay.heightPixels;
    }

    private static void getDeviceMetrics(Activity activity) {
        if (activity != null)
            activity.getWindowManager().getDefaultDisplay().getMetrics(lastDisplay);
    }

    public static void initFromShared(@NonNull Context context) {
        reloadPreferencesOnly(context);
        Login.initLogin(context);
        initHttpClient(context);
        loadNotificationChannel(context);
        NotificationSettings.initializeNotificationManager(context);
    }

    /**
     * Lightweight preference refresh for UI toggles — avoids repeating disk mkdir() & NotificationChannel IPC.
     */
    public static void reloadPreferencesOnly(@NonNull Context context) {
        SharedPreferences shared = context.getSharedPreferences("Settings", 0);
        if (shared.contains("local_sort")) {
            shared.edit().remove("local_sort").apply();
        }
        localSortType = new LocalSortType(shared.getInt(context.getString(R.string.key_local_sort), 0));
        useRtl = shared.getBoolean(context.getString(R.string.preference_key_use_rtl), false);
        mirror = shared.getString(context.getString(R.string.preference_key_site_mirror), Utility.ORIGINAL_URL);
        keepHistory = shared.getBoolean(context.getString(R.string.preference_key_keep_history), true);
        removeAvoidedGalleries = shared.getBoolean(context.getString(R.string.preference_key_remove_ignored), true);
        onlyTag = shared.getBoolean(context.getString(R.string.key_ignore_tags), true);
        volumeOverride = shared.getBoolean(context.getString(R.string.preference_key_override_volume), true);
        enableBeta = shared.getBoolean(context.getString(R.string.preference_key_enable_beta), true);
        columnCount = shared.getInt(context.getString(R.string.key_column_count), 2);
        showTitles = shared.getBoolean(context.getString(R.string.preference_key_show_titles), true);
        exactTagMatch = shared.getBoolean(context.getString(R.string.preference_key_exact_title_match), false);
        buttonChangePage = shared.getBoolean(context.getString(R.string.preference_key_change_page_buttons), true);
        lockScreen = shared.getBoolean(context.getString(R.string.preference_key_disable_lock), false);
        hideMultitask = shared.getBoolean(context.getString(R.string.preference_key_hide_multitasking), true);
        infiniteScrollFavorite = shared.getBoolean(context.getString(R.string.key_infinite_scroll_favo), false);
        infiniteScrollMain = shared.getBoolean(context.getString(R.string.key_infinite_scroll_main), false);
        maxId = shared.getInt(context.getString(R.string.key_max_id), 300000);
        offscreenLimit = Math.max(1, Math.min(8, shared.getInt(context.getString(R.string.preference_key_offscreen_limit), 5)));
        maxHistory = Math.max(1, shared.getInt(context.getString(R.string.preference_key_max_history_size), 25));
        defaultZoom = shared.getInt(context.getString(R.string.preference_key_default_zoom), 100);
        colPortMain = shared.getInt(context.getString(R.string.key_column_port_main), 2);
        colLandMain = shared.getInt(context.getString(R.string.key_column_land_main), 4);
        colPortDownload = shared.getInt(context.getString(R.string.key_column_port_down), 2);
        colLandDownload = shared.getInt(context.getString(R.string.key_column_land_down), 4);
        colPortFavorite = shared.getInt(context.getString(R.string.key_column_port_favo), 2);
        colLandFavorite = shared.getInt(context.getString(R.string.key_column_land_favo), 4);
        colPortHist = shared.getInt(context.getString(R.string.key_column_port_hist), 2);
        colLandHist = shared.getInt(context.getString(R.string.key_column_land_hist), 4);
        colPortStat = shared.getInt(context.getString(R.string.key_column_port_stat), 2);
        colLandStat = shared.getInt(context.getString(R.string.key_column_land_stat), 4);
        zoomOneColumn = shared.getBoolean(context.getString(R.string.preference_key_zoom_one_column), false);
        int x = Math.max(0, shared.getInt(context.getString(R.string.key_only_language), Language.ALL.ordinal()));
        sortType = SortType.values()[shared.getInt(context.getString(R.string.key_by_popular), SortType.RECENT_ALL_TIME.ordinal())];
        usageMobile = DataUsageType.values()[shared.getInt(context.getString(R.string.key_mobile_usage), DataUsageType.FULL.ordinal())];
        usageWifi = DataUsageType.values()[shared.getInt(context.getString(R.string.key_wifi_usage), DataUsageType.FULL.ordinal())];
        if (Language.values()[x] == Language.UNKNOWN) {
            updateOnlyLanguage(context, Language.ALL);
            x = Language.ALL.ordinal();
        }
        onlyLanguage = Language.values()[x];
        initTitleType(context);
    }

    public static boolean isButtonChangePage() {
        return buttonChangePage;
    }

    public static boolean hideMultitask() {
        return hideMultitask;
    }

    public static LocalSortType getLocalSortType() {
        return localSortType;
    }

    public static void setLocalSortType(Context context, LocalSortType localSortType) {
        context.getSharedPreferences("Settings", 0).edit().putInt(context.getString(R.string.key_local_sort), localSortType.hashCode()).apply();
        Global.localSortType = localSortType;
        LogUtility.d("Assigning: " + localSortType);
    }

    public static String getMirror() {
        return mirror;
    }

    public static DataUsageType getDownloadPolicy() {
        switch (NetworkUtil.getType()) {
            case WIFI:
                return usageWifi;
            case CELLULAR:
                return usageMobile;
        }
        return usageWifi;
    }

    public static boolean volumeOverride() {
        return volumeOverride;
    }

    public static boolean isZoomOneColumn() {
        return zoomOneColumn;
    }

    public static void reloadHttpClient(@NonNull Context context) {
        Context appCtx = context.getApplicationContext();
        synchronized (CLIENT_LOCK) {
            SharedPreferences preferences = appCtx.getSharedPreferences("Login", 0);
            CustomCookieJar cookieJar = new CustomCookieJar(
                new SetCookieCache(),
                new SharedPrefsCookiePersistor(preferences)
            );
            activeCookieJar = cookieJar;

            Dispatcher apiDispatcher = new Dispatcher();
            apiDispatcher.setMaxRequests(64);
            apiDispatcher.setMaxRequestsPerHost(12);

            Dispatcher imageDispatcher = new Dispatcher();
            imageDispatcher.setMaxRequests(32);
            imageDispatcher.setMaxRequestsPerHost(12);

            Cache httpCache = new Cache(new File(appCtx.getCacheDir(), "http_cache"), 20L * 1024L * 1024L);

            OkHttpClient baseClient = new OkHttpClient.Builder()
                .connectionPool(SHARED_CONNECTION_POOL)
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(25, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .callTimeout(45, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build();

            client = baseClient.newBuilder()
                .dispatcher(apiDispatcher)
                .cache(httpCache)
                .cookieJar(cookieJar)
                .addInterceptor(new ApiAuthInterceptor(appCtx, BuildConfig.DEBUG))
                .addInterceptor(new CdnMirrorInterceptor())
                .build();

            // Dedicated Glide client: shares ConnectionPool, never starves API calls, strips cookies from image CDNs
            glideClient = baseClient.newBuilder()
                .dispatcher(imageDispatcher)
                .cookieJar(CookieJar.NO_COOKIES)
                .addInterceptor(new CdnMirrorInterceptor())
                .build();

            // Dedicated refresh client: shares ConnectionPool, no ApiAuthInterceptor recursion, short timeouts
            refreshClient = baseClient.newBuilder()
                .cookieJar(cookieJar)
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .callTimeout(20, TimeUnit.SECONDS)
                .build();
        }
        Login.isLogged(appCtx);
    }

    private static void initHttpClient(@NonNull Context context) {
        if (client != null && glideClient != null && refreshClient != null) return;
        reloadHttpClient(context);
    }

    public static int getOffscreenLimit() {
        return offscreenLimit;
    }

    public static boolean shouldCheckForUpdates(Context context) {
        return context.getSharedPreferences("Settings", 0).getBoolean(context.getString(R.string.preference_key_check_update), true);
    }

    public static Drawable getLogo(Resources resources) {
        return ResourcesCompat.getDrawable(resources, R.drawable.ic_logo, null);
    }

    public static float getDefaultZoom() {
        return ((float) defaultZoom) / 100f;
    }

    public static TitleType getTitleType() {
        return titleType;
    }

    public static boolean removeAvoidedGalleries() {
        return removeAvoidedGalleries;
    }

    @NonNull
    public static Language getOnlyLanguage() {
        return onlyLanguage;
    }

    public static boolean isOnlyTag() {
        return onlyTag;
    }

    public static boolean isLockScreen() {
        return lockScreen;
    }

    public static int getColLandDownload() {
        return colLandDownload;
    }

    public static int getColPortMain() {
        return colPortMain;
    }

    public static int getColLandMain() {
        return colLandMain;
    }

    public static int getColPortDownload() {
        return colPortDownload;
    }

    public static int getColLandFavorite() {
        return colLandFavorite;
    }

    public static int getColPortFavorite() {
        return colPortFavorite;
    }

    public static boolean isKeepHistory() {
        return keepHistory;
    }

    public static boolean useRtl() {
        return useRtl;
    }

    public static boolean showTitles() {
        return showTitles;
    }

    public static SortType getSortType() {
        return sortType;
    }


    public static int getColumnCount() {
        return columnCount;
    }

    public static int getMaxId() {
        return maxId;
    }

    public static void initStorage(Context context) {
        if (!Global.hasStoragePermission(context)) return;
        Global.initFilesTree(context);
        boolean[] bools = new boolean[]{
            Global.MAINFOLDER.mkdirs(),
            Global.DOWNLOADFOLDER.mkdir(),
            Global.PDFFOLDER.mkdir(),
            Global.UPDATEFOLDER.mkdir(),
            Global.SCREENFOLDER.mkdir(),
            Global.ZIPFOLDER.mkdir(),
            Global.BACKUPFOLDER.mkdir(),
        };
        LogUtility.d(
            "0:" + context.getFilesDir() + '\n' +
                "1:" + Global.MAINFOLDER + bools[0] + '\n' +
                "2:" + Global.DOWNLOADFOLDER + bools[1] + '\n' +
                "3:" + Global.PDFFOLDER + bools[2] + '\n' +
                "4:" + Global.UPDATEFOLDER + bools[3] + '\n' +
                "5:" + Global.SCREENFOLDER + bools[4] + '\n' +
                "5:" + Global.ZIPFOLDER + bools[5] + '\n' +
                "6:" + Global.BACKUPFOLDER + bools[6] + '\n'
        );

        try {
            //noinspection ResultOfMethodCallIgnored
            new File(Global.MAINFOLDER, ".nomedia").createNewFile();
        } catch (IOException e) {
            LogUtility.e("Couldn't create nomedia file", e);
        }
    }

    public static void updateOnlyLanguage(@NonNull Context context, @NonNull Language type) {
        context.getSharedPreferences("Settings", 0).edit().putInt(context.getString((R.string.key_only_language)), type.ordinal()).apply();
        onlyLanguage = type;
    }

    public static void updateSortType(@NonNull Context context, @NonNull SortType sortType) {
        context.getSharedPreferences("Settings", 0).edit().putInt(context.getString((R.string.key_by_popular)), sortType.ordinal()).apply();
        Global.sortType = sortType;
    }

    public static void updateColumnCount(@NonNull Context context, int count) {
        context.getSharedPreferences("Settings", 0).edit().putInt(context.getString((R.string.key_column_count)), count).apply();
        columnCount = count;
    }

    public static void updateMaxId(@NonNull Context context, int id) {
        context.getSharedPreferences("Settings", 0).edit().putInt(context.getString((R.string.key_max_id)), id).apply();
        maxId = id;
    }

    public static int getStatusBarHeight(Context context) {
        return context.getResources().getDimensionPixelSize(R.dimen.status_bar_height);
    }

    public static int getNavigationBarHeight(Context context) {
        return context.getResources().getDimensionPixelSize(R.dimen.nav_header_height);
    }

    public static void shareURL(Context context, String title, String url) {
        Intent sendIntent = new Intent();
        sendIntent.setAction(Intent.ACTION_SEND);
        sendIntent.putExtra(Intent.EXTRA_TEXT, title + ": " + url);
        sendIntent.setType("text/plain");
        Intent clipboardIntent = new Intent(context, CopyToClipboardActivity.class);
        clipboardIntent.setData(Uri.parse(url));
        Intent chooserIntent = Intent.createChooser(sendIntent, context.getString(R.string.share_with));
        chooserIntent.putExtra(Intent.EXTRA_INITIAL_INTENTS, new Intent[]{clipboardIntent});
        context.startActivity(chooserIntent);
    }

    public static void shareGallery(Context context, GenericGallery gallery) {
        shareURL(context, gallery.getTitle(), Utility.getBaseUrl() + "g/" + gallery.getId());
    }

    public static void setTint(Context context, Drawable drawable) {
        if (drawable == null) return;
        DrawableCompat.setTint(drawable, context.getColor(R.color.tint_dark));
    }

    private static void loadNotificationChannel(@NonNull Context context) {
        NotificationChannel channel1 = new NotificationChannel(CHANNEL_ID1, context.getString(R.string.channel1_name), NotificationManager.IMPORTANCE_DEFAULT);
        NotificationChannel channel2 = new NotificationChannel(CHANNEL_ID2, context.getString(R.string.channel2_name), NotificationManager.IMPORTANCE_DEFAULT);
        NotificationChannel channel3 = new NotificationChannel(CHANNEL_ID3, context.getString(R.string.channel3_name), NotificationManager.IMPORTANCE_DEFAULT);
        channel1.setDescription(context.getString(R.string.channel1_description));
        channel2.setDescription(context.getString(R.string.channel2_description));
        channel3.setDescription(context.getString(R.string.channel3_description));
        NotificationManager notificationManager = context.getSystemService(NotificationManager.class);
        if (notificationManager != null) {
            notificationManager.createNotificationChannel(channel1);
            notificationManager.createNotificationChannel(channel2);
            notificationManager.createNotificationChannel(channel3);
        }
    }

    public static List<File> getUsableFolders(Context context) {
        List<File> strings = new ArrayList<>(3);
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R)
            strings.add(Environment.getExternalStorageDirectory());

        File[] files = context.getExternalFilesDirs(null);
        strings.addAll(Arrays.asList(files));
        return strings;
    }

    public static boolean hasStoragePermission(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return true;
        } else {
            return ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
        }
    }

    public static boolean isJPEGCorrupted(String path) {
        File f = new File(path);
        if (!f.exists() || f.length() < 10L) return true;
        try (RandomAccessFile fh = new RandomAccessFile(f, "r")) {
            byte[] header = new byte[4];
            fh.readFully(header);
            // Non-JPEG formats (PNG / GIF / WebP RIFF): validate non-empty header instead of JPEG EOI
            if ((header[0] == (byte) 0x89 && header[1] == 0x50 && header[2] == 0x4E && header[3] == 0x47)
                || (header[0] == 0x47 && header[1] == 0x49 && header[2] == 0x46)
                || (header[0] == 0x52 && header[1] == 0x49 && header[2] == 0x46 && header[3] == 0x46)) {
                return false;
            }
            if (header[0] != (byte) 0xFF || header[1] != (byte) 0xD8) {
                return true;
            }
            long length = fh.length();
            fh.seek(length - 2);
            byte[] eoi = new byte[2];
            fh.readFully(eoi);
            return eoi[0] != (byte) 0xFF || eoi[1] != (byte) 0xD9; // FF D9
        } catch (IOException e) {
            LogUtility.e(e.getMessage(), e);
        }
        return true;
    }

    public static void invalidateFolderIndex() {
        folderIndexBuilt = false;
        galleryFolderIndex.clear();
    }

    public static void indexGalleryFolder(int id, @Nullable File folder) {
        if (id <= 0) return;
        if (folder == null) {
            galleryFolderIndex.remove(id);
        } else {
            galleryFolderIndex.put(id, folder);
        }
    }

    private static void ensureFolderIndex(@Nullable Context context) {
        if (folderIndexBuilt) return;
        synchronized (galleryFolderIndex) {
            if (folderIndexBuilt) return;
            List<File> roots = new ArrayList<>(4);
            if (DOWNLOADFOLDER != null) roots.add(DOWNLOADFOLDER);
            if (context != null) {
                for (File base : getUsableFolders(context)) {
                    if (base == null) continue;
                    File candidate = new File(new File(base, MAINFOLDER_NAME), DOWNLOADFOLDER_NAME);
                    if (!roots.contains(candidate)) roots.add(candidate);
                }
            }
            for (File root : roots) {
                if (root == null || !root.exists() || !root.isDirectory()) continue;
                File[] children = root.listFiles();
                if (children == null) continue;
                for (File dir : children) {
                    if (!dir.isDirectory()) continue;
                    String[] names = dir.list();
                    if (names == null) continue;
                    for (String name : names) {
                        if (name.length() >= 2 && name.charAt(0) == '.' && Character.isDigit(name.charAt(1))) {
                            try {
                                int gid = Integer.parseInt(name.substring(1));
                                if (gid > 0) galleryFolderIndex.putIfAbsent(gid, dir);
                                break;
                            } catch (NumberFormatException ignore) {
                            }
                        }
                    }
                }
            }
            folderIndexBuilt = true;
        }
    }

    private static File findGalleryFolder(File directory, int id) {
        if (directory == null || !directory.exists() || !directory.isDirectory()) return null;
        String fileName = "." + id;
        File[] tmp = directory.listFiles();
        if (tmp == null) return null;
        for (File tmp2 : tmp) {
            if (tmp2.isDirectory() && new File(tmp2, fileName).exists()) {
                galleryFolderIndex.put(id, tmp2);
                return tmp2;
            }
        }
        return null;
    }

    @Nullable
    public static File findGalleryFolder(Context context, int id) {
        if (id < 1) return null;
        File cached = galleryFolderIndex.get(id);
        if (cached != null) {
            if (cached.exists() && cached.isDirectory()) return cached;
            galleryFolderIndex.remove(id);
        }
        if (!folderIndexBuilt) {
            ensureFolderIndex(context);
            cached = galleryFolderIndex.get(id);
            if (cached != null && cached.exists() && cached.isDirectory()) return cached;
        }
        // Fallback check on active DOWNLOADFOLDER in case newly created outside index
        if (DOWNLOADFOLDER != null) {
            File f = findGalleryFolder(DOWNLOADFOLDER, id);
            if (f != null) return f;
        }
        if (context == null) return null;
        for (File dir : getUsableFolders(context)) {
            if (dir == null) continue;
            File candidate = new File(new File(dir, MAINFOLDER_NAME), DOWNLOADFOLDER_NAME);
            if (candidate.equals(DOWNLOADFOLDER)) continue;
            File f = findGalleryFolder(candidate, id);
            if (f != null) return f;
        }
        return null;
    }

    public static void initActivity(AppCompatActivity context) {
        initScreenSize(context);
        initGallerySize();
    }

    public static void recursiveDelete(File file) {
        if (file == null || !file.exists()) return;
        if (file.isDirectory()) {
            File[] files = file.listFiles();
            if (files == null) return;
            for (File x : files) recursiveDelete(x);
        }
        //noinspection ResultOfMethodCallIgnored
        file.delete();
    }

    public static boolean isExternalStorageManager() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager();
    }

    @NonNull
    public static String getLanguageFlag(Language language) {
        switch (language) {
            case CHINESE:
                return "\uD83C\uDDE8\uD83C\uDDF3";
            case ENGLISH:
                return "\uD83C\uDDEC\uD83C\uDDE7";
            case JAPANESE:
                return "\uD83C\uDDEF\uD83C\uDDF5";
            case UNKNOWN:
                return "\uD83C\uDFF3";
        }
        return "";
    }

    public enum DataUsageType {NONE, THUMBNAIL, FULL}


}
