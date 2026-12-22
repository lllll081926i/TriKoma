package com.trikoma.app.async.downloader;

import android.app.Notification;
import android.content.Context;
import android.content.pm.ServiceInfo;
import android.net.Uri;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.work.ExistingWorkPolicy;
import androidx.work.ForegroundInfo;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.trikoma.app.R;
import com.trikoma.app.api.SimpleGallery;
import com.trikoma.app.api.components.Gallery;
import com.trikoma.app.api.components.GenericGallery;
import com.trikoma.app.async.database.Queries;
import com.trikoma.app.settings.Global;
import com.trikoma.app.utility.LogUtility;
import com.trikoma.app.utility.Utility;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.locks.ReentrantLock;

public class DownloadGalleryV2 extends Worker {
    private static final String UNIQUE_WORK_NAME = "nclient_gallery_downloads";
    private static final int FOREGROUND_NOTIFICATION_ID = 998;
    private static final ReentrantLock lock = new ReentrantLock();

    public DownloadGalleryV2(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    public static void downloadGallery(Context context, GenericGallery gallery) {
        if (gallery == null) return;
        if (gallery.isValid() && gallery instanceof Gallery) {
            downloadGallery(context, (Gallery) gallery);
            return;
        }
        if (gallery.getId() > 0) {
            if (gallery instanceof SimpleGallery) {
                SimpleGallery simple = (SimpleGallery) gallery;
                downloadGallery(context, gallery.getTitle(), simple.getThumbnail(), simple.getId());
            } else {
                downloadGallery(context, null, null, gallery.getId());
            }
        }
    }

    private static void downloadGallery(Context context, String title, Uri thumbnail, int id) {
        if (id < 1) return;
        Context appCtx = context.getApplicationContext();
        DownloadQueue.add(new GalleryDownloaderManager(appCtx, title, thumbnail, id));
        startWork(appCtx);
    }

    private static void downloadGallery(Context context, Gallery gallery) {
        downloadGallery(context, gallery, 0, gallery.getPageCount() - 1);
    }

    private static void downloadGallery(Context context, Gallery gallery, int start, int end) {
        Context appCtx = context.getApplicationContext();
        DownloadQueue.add(new GalleryDownloaderManager(appCtx, gallery, start, end));
        startWork(appCtx);
    }

    public static void loadDownloads(Context context) {
        Context appCtx = context.getApplicationContext();
        List<GalleryDownloaderManager> g = Queries.DownloadTable.getAllDownloads(appCtx);
        if (g.isEmpty()) return;
        for (GalleryDownloaderManager gg : g) {
            gg.downloader().setStatus(GalleryDownloaderV2.Status.PAUSED);
            DownloadQueue.add(gg);
            if (gg.downloader().hasData()) {
                gg.downloader().initDownload();
            }
        }
        DownloadQueue.notifyStateChanged();
    }

    public static void downloadRange(Context context, Gallery gallery, int start, int end) {
        downloadGallery(context, gallery, start, end);
    }

    public static void startWork(@Nullable Context context) {
        if (context == null) return;
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(DownloadGalleryV2.class).build();
        // 使用 APPEND_OR_REPLACE 避免旧 Worker 刚判断 entry == null 正在退出时 KEEP 丢弃新任务
        WorkManager.getInstance(context.getApplicationContext())
            .enqueueUniqueWork(UNIQUE_WORK_NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, request);
    }

    private void promoteToForeground(@Nullable String title) {
        try {
            Context appCtx = getApplicationContext();
            // 隐私保护：前台通知不暴露漫画标题，并设置锁屏不可见
            String safeTitle = appCtx.getString(R.string.download_notification_title);
            Notification notification = new NotificationCompat.Builder(appCtx, Global.CHANNEL_ID1)
                .setSmallIcon(R.drawable.ic_file)
                .setContentTitle(safeTitle)
                .setVisibility(NotificationCompat.VISIBILITY_SECRET)
                .setOnlyAlertOnce(true)
                .setOngoing(true)
                .build();
            ForegroundInfo info = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                ? new ForegroundInfo(FOREGROUND_NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
                : new ForegroundInfo(FOREGROUND_NOTIFICATION_ID, notification);
            setForegroundAsync(info);
        } catch (Throwable t) {
            LogUtility.w("Unable to promote download worker to foreground (falling back to standard worker)", t);
        }
    }

    @NonNull
    @Override
    public Result doWork() {
        lock.lock();
        try {
            while (!isStopped()) {
                obtainData();
                GalleryDownloaderManager entry = DownloadQueue.fetch();
                if (entry == null) break;
                promoteToForeground(entry.downloader().getTitle());
                LogUtility.d("Downloading: " + entry.downloader().getId());
                if (entry.downloader().downloadGalleryData()) {
                    entry.downloader().download();
                } else {
                    // Metadata fetch failed; pause instead of looping infinitely
                    entry.downloader().setStatus(GalleryDownloaderV2.Status.PAUSED);
                    DownloadQueue.notifyStateChanged();
                }
            }
        } finally {
            lock.unlock();
        }
        return Result.success();
    }

    private void obtainData() {
        GalleryDownloaderV2 downloader = DownloadQueue.fetchForData();
        int attempts = 0;
        while (downloader != null && !isStopped() && attempts < 20) {
            attempts++;
            if (!downloader.downloadGalleryData()) {
                downloader.setStatus(GalleryDownloaderV2.Status.PAUSED);
            }
            Utility.threadSleep(50);
            downloader = DownloadQueue.fetchForData();
        }
    }
}
