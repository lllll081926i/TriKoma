package com.trikoma.app.settings;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.trikoma.app.BuildConfig;
import com.trikoma.app.CopyToClipboardActivity;
import com.trikoma.app.R;
import com.trikoma.app.api.components.GenericGallery;
import com.trikoma.app.api.enums.Language;
import com.trikoma.app.api.enums.SortType;
import com.trikoma.app.api.enums.TitleType;
import com.trikoma.app.api.local.LocalSortType;
import com.trikoma.app.components.CdnMirrorInterceptor;
import com.trikoma.app.utility.LogUtility;
import com.trikoma.app.utility.Utility;
import com.trikoma.app.utility.network.NetworkUtil;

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
    public static final String CHANNEL_ID1 = "download_gallery";
    private static final String MAINFOLDER_NAME = "TriKoma";
    private static final String DOWNLOADFOLDER_NAME = "Download";
    private static final String SCREENFOLDER_NAME = "Screen";
    private static final Object CLIENT_LOCK = new Object();
    private static final ConnectionPool SHARED_CONNECTION_POOL = new ConnectionPool(32, 5, TimeUnit.MINUTES);
    private static final ConcurrentHashMap<Integer, File> galleryFolderIndex = new ConcurrentHashMap<>();
    private static volatile boolean folderIndexBuilt = false;
    public static volatile OkHttpClient client = null;
    private static volatile OkHttpClient glideClient = null;
    private static volatile OkHttpClient refreshClient = null;
    public static volatile File MAINFOLDER;
    public static volatile File DOWNLOADFOLDER;
    public static volatile File SCREENFOLDER;
    private static Language onlyLanguage;
    private static TitleType titleType;
    private static SortType sortType;
    private static LocalSortType localSortType;
    private static boolean buttonChangePage, hideMultitask, enableBeta, volumeOverride, keepHistory, lockScreen, onlyTag, showTitles, removeAvoidedGalleries, useRtl;
    private static volatile DataUsageType usageMobile = DataUsageType.NONE, usageWifi = DataUsageType.NONE;
    private static String lastVersion, mirror;
    private static volatile int maxHistory = 25;
    private static int columnCount, maxId;
    private static int colPortStat, colLandStat, colPortHist, colLandHist, colPortMain, colLandMain, colPortDownload, colLandDownload, colLandFavorite, colPortFavorite;
    private static boolean exactTagMatch;
    private static int offscreenLimit;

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

    @NonNull
    public static String getDefaultFileParent(Context context) {
        File f;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R || !hasStoragePermission(context)) {
            f = context.getExternalFilesDir(null);
            if (f == null) f = context.getFilesDir();
        } else {
            f = Environment.getExternalStorageDirectory();
            if (f == null) f = context.getExternalFilesDir(null);
            if (f == null) f = context.getFilesDir();
        }
        return f.getAbsolutePath();
    }

    private static void initFilesTree(@NonNull Context context) {
        SharedPreferences prefs = context.getSharedPreferences("Settings", Context.MODE_PRIVATE);
        List<File> files = getUsableFolders(context);
        String defaultParent = getDefaultFileParent(context);
        String path = prefs.getString(context.getString(R.string.preference_key_save_path), defaultParent);
        File ROOTFOLDER = new File(path);
        // in case the permission is removed or path is not writable
        if (!hasStoragePermission(context) || (!files.contains(ROOTFOLDER) && !(ROOTFOLDER.exists() && ROOTFOLDER.canWrite())))
            ROOTFOLDER = new File(defaultParent);
        MAINFOLDER = new File(ROOTFOLDER, MAINFOLDER_NAME);
        LogUtility.d(MAINFOLDER);

        String customDl = prefs.getString("custom_download_path", "");
        File customDlDir = customDl.isEmpty() ? null : new File(customDl);
        DOWNLOADFOLDER = customDlDir != null ? customDlDir : new File(MAINFOLDER, DOWNLOADFOLDER_NAME);
        invalidateFolderIndex();

        SCREENFOLDER = new File(MAINFOLDER, SCREENFOLDER_NAME);
    }

    public static void setCustomDownloadPath(@NonNull Context context, @Nullable String path) {
        com.trikoma.app.files.DownloadFiles.INSTANCE.reset(context);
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

    @NonNull
    public static ConnectionPool getSharedConnectionPool() {
        return SHARED_CONNECTION_POOL;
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
        context.getApplicationContext().getSharedPreferences("Login", Context.MODE_PRIVATE).edit().clear().apply();
    }

    public static int getMaxHistory() {
        return maxHistory;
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
        Login.reloadTagPreference(context);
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
        maxId = shared.getInt(context.getString(R.string.key_max_id), 300000);
        offscreenLimit = Math.max(1, Math.min(7, shared.getInt(context.getString(R.string.preference_key_offscreen_limit), 3)));
        maxHistory = Math.max(1, shared.getInt(context.getString(R.string.preference_key_max_history_size), 25));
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
        return imagePolicy(NetworkUtil.getType(), usageMobile, usageWifi);
    }

    public static DataUsageType imagePolicy(NetworkUtil.ConnectionType type, DataUsageType mobile, DataUsageType wifi) {
        switch (type) {
            case WIFI:
                return wifi;
            case CELLULAR:
                return mobile;
            default:
                return mobile.ordinal() <= wifi.ordinal() ? mobile : wifi;
        }
    }

    public static boolean volumeOverride() {
        return volumeOverride;
    }

    private static final Dispatcher SHARED_IMAGE_DISPATCHER = createImageDispatcher();

    private static Dispatcher createImageDispatcher() {
        Dispatcher d = new Dispatcher();
        d.setMaxRequests(48);
        d.setMaxRequestsPerHost(16);
        return d;
    }

    @NonNull
    public static Dispatcher getSharedImageDispatcher() {
        return SHARED_IMAGE_DISPATCHER;
    }

    public static void evictHttpCache(@NonNull Context context) {
        synchronized (CLIENT_LOCK) {
            OkHttpClient c = client;
            if (c != null && c.cache() != null) {
                try {
                    c.cache().evictAll();
                } catch (IOException ignored) {
                }
            }
        }
    }

    public static void reloadHttpClient(@NonNull Context context) {
        Context appCtx = context.getApplicationContext();
        synchronized (CLIENT_LOCK) {
            Dispatcher apiDispatcher = new Dispatcher();
            apiDispatcher.setMaxRequests(64);
            apiDispatcher.setMaxRequestsPerHost(12);

            // 复用已有 HttpCache 实例，避免 close() 中断仍在执行的网络请求
            Cache httpCache = (client != null && client.cache() != null)
                ? client.cache()
                : new Cache(new File(appCtx.getCacheDir(), "http_cache"), 16L * 1024L * 1024L);

            // API v2 uses Bearer Authorization headers exclusively — no PersistentCookieJar disk I/O needed!
            OkHttpClient baseClient = ProxyManager.applyProxy(
                new OkHttpClient.Builder()
                    .connectionPool(SHARED_CONNECTION_POOL)
                    .cookieJar(CookieJar.NO_COOKIES)
                    .connectTimeout(12, TimeUnit.SECONDS)
                    .readTimeout(22, TimeUnit.SECONDS)
                    .writeTimeout(15, TimeUnit.SECONDS)
                    .callTimeout(40, TimeUnit.SECONDS)
                    .retryOnConnectionFailure(true),
                appCtx,
                com.trikoma.app.sources.core.SourceId.NHENTAI
            ).build();

            client = baseClient.newBuilder()
                .dispatcher(apiDispatcher)
                .cache(httpCache)
                .addInterceptor(new ApiAuthInterceptor(appCtx, BuildConfig.DEBUG))
                .addInterceptor(new CdnMirrorInterceptor())
                .build();

            glideClient = baseClient.newBuilder()
                .dispatcher(SHARED_IMAGE_DISPATCHER)
                .addInterceptor(new CdnMirrorInterceptor())
                .build();

            refreshClient = baseClient.newBuilder()
                .dispatcher(apiDispatcher)
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .callTimeout(20, TimeUnit.SECONDS)
                .build();
        }
        Login.isLogged(appCtx);
    }

    private static void initHttpClient(@NonNull Context context) {
        if (client != null && glideClient != null && refreshClient != null) return;
        synchronized (CLIENT_LOCK) {
            if (client != null && glideClient != null && refreshClient != null) return;
            reloadHttpClient(context);
        }
    }

    public static int getOffscreenLimit() {
        return offscreenLimit;
    }

    public static boolean shouldCheckForUpdates(Context context) {
        return context.getSharedPreferences("Settings", 0).getBoolean(context.getString(R.string.preference_key_check_update), true);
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

    /**
     * 轻量同步初始化目录 File 引用（零磁盘 mkdirs/写入 I/O），供主线程启动阶段避免 MAINFOLDER/DOWNLOADFOLDER/SCREENFOLDER 竞态为 null。
     */
    public static void initStoragePathsOnly(@NonNull Context context) {
        if (MAINFOLDER != null && DOWNLOADFOLDER != null && SCREENFOLDER != null) return;
        SharedPreferences prefs = context.getSharedPreferences("Settings", Context.MODE_PRIVATE);
        String defaultParent = getDefaultFileParent(context);
        String path = prefs.getString(context.getString(R.string.preference_key_save_path), defaultParent);
        File rootFolder = new File(hasStoragePermission(context) ? path : defaultParent);
        File mainFolder = new File(rootFolder, MAINFOLDER_NAME);
        String customDl = prefs.getString("custom_download_path", "");
        File dlFolder = customDl.isEmpty() ? new File(mainFolder, DOWNLOADFOLDER_NAME) : new File(customDl);
        MAINFOLDER = mainFolder;
        DOWNLOADFOLDER = dlFolder;
        SCREENFOLDER = new File(mainFolder, SCREENFOLDER_NAME);
    }

    public static void initStorage(Context context) {
        // 无外部存储权限时仍安全回退到应用专属目录，避免 MAINFOLDER/DOWNLOADFOLDER/SCREENFOLDER 保持 null
        Global.initFilesTree(context);
        boolean[] bools = new boolean[]{
            Global.MAINFOLDER.mkdirs(),
            Global.DOWNLOADFOLDER.mkdirs(),
            Global.SCREENFOLDER.mkdirs(),
        };
        LogUtility.d(
            "0:" + context.getFilesDir() + '\n' +
                "1:" + Global.MAINFOLDER + bools[0] + '\n' +
                "2:" + Global.DOWNLOADFOLDER + bools[1] + '\n' +
                "3:" + Global.SCREENFOLDER + bools[2] + '\n'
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

    private static void loadNotificationChannel(@NonNull Context context) {
        NotificationChannel channel1 = new NotificationChannel(CHANNEL_ID1, context.getString(R.string.channel1_name), NotificationManager.IMPORTANCE_LOW);
        channel1.setDescription(context.getString(R.string.channel1_description));
        channel1.setLockscreenVisibility(android.app.Notification.VISIBILITY_SECRET);
        NotificationManager notificationManager = context.getSystemService(NotificationManager.class);
        if (notificationManager != null) {
            notificationManager.createNotificationChannel(channel1);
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
                    if (!dir.isDirectory() || (context != null &&
                        com.trikoma.app.files.DownloadFiles.INSTANCE.hidden(context, dir))) continue;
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
        // Index is already built and kept fresh on download creation/deletion — O(1) negative miss instead of O(N) disk scan!
        return null;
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
