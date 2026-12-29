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
import androidx.work.Constraints;
import androidx.work.NetworkType;
import com.trikoma.app.settings.Database;
import com.trikoma.app.files.DownloadFiles;

import com.trikoma.app.R;
import com.trikoma.app.api.SimpleGallery;
import com.trikoma.app.api.components.Gallery;
import com.trikoma.app.api.components.GenericGallery;
import com.trikoma.app.async.database.Queries;
import com.trikoma.app.settings.Global;
import com.trikoma.app.utility.LogUtility;

import java.util.concurrent.locks.ReentrantLock;

public class DownloadGalleryV2 extends Worker {
    private static final String UNIQUE_WORK_NAME = "nclient_gallery_downloads";
    private static final int FOREGROUND_NOTIFICATION_ID = 998;
    private static final ReentrantLock lock = new ReentrantLock();
    private static volatile boolean loaded;
    private volatile GalleryDownloaderV2 running;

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
        loadDownloads(appCtx);
        DownloadQueue.add(new GalleryDownloaderManager(appCtx, title, thumbnail, id));
        startWork(appCtx);
    }

    private static void downloadGallery(Context context, Gallery gallery) {
        downloadGallery(context, gallery, 0, gallery.getPageCount() - 1);
    }

    private static void downloadGallery(Context context, Gallery gallery, int start, int end) {
        Context appCtx = context.getApplicationContext();
        loadDownloads(appCtx);
        GalleryDownloaderV2 active = DownloadQueue.findById(gallery.getId());
        if (active != null && active.getStatus() == GalleryDownloaderV2.Status.DOWNLOADING) return;
        DownloadQueue.add(new GalleryDownloaderManager(appCtx, gallery, start, end));
        startWork(appCtx);
    }

    public static synchronized void loadDownloads(Context context) {
        if (loaded) return;
        Context appCtx = context.getApplicationContext();
        if (Database.ensureOpen() == null) throw new IllegalStateException("下载数据库未就绪");
        for (GalleryDownloaderManager manager : Queries.DownloadTable.getAllDownloads(appCtx)) {
            if (DownloadQueue.findById(manager.downloader().getId()) == null) DownloadQueue.add(manager);
        }
        loaded = true;
        DownloadQueue.notifyStateChanged();
    }

    public static void reconcileWork(Context context) {
        loadDownloads(context);
        if (DownloadQueue.fetch() != null) {
            try {
                boolean pending = WorkManager.getInstance(context).getWorkInfosForUniqueWork(UNIQUE_WORK_NAME)
                    .get().stream().anyMatch(info -> !info.getState().isFinished());
                if (!pending) startWork(context);
            } catch (Exception e) {
                LogUtility.w("检查下载任务失败", e);
            }
        }
        com.trikoma.app.sources.core.MultiSourceDownloader.reconcileWork(context);
    }

    public static void downloadRange(Context context, Gallery gallery, int start, int end) {
        downloadGallery(context, gallery, start, end);
    }

    public static void startWork(@Nullable Context context) {
        if (context == null) return;
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(DownloadGalleryV2.class)
            .setConstraints(new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build();
        // 使用 APPEND_OR_REPLACE 避免旧 Worker 刚判断 entry == null 正在退出时 KEEP 丢弃新任务
        WorkManager.getInstance(context.getApplicationContext())
            .enqueueUniqueWork(UNIQUE_WORK_NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, request);
    }

    private boolean promoteToForeground() {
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
            setForegroundAsync(info).get();
            return true;
        } catch (Exception t) {
            LogUtility.w("下载任务无法进入前台", t);
            return false;
        }
    }

    @Override
    public void onStopped() {
        GalleryDownloaderV2 active = running;
        if (active != null && active.canBeFetched()) {
            active.setStatus(GalleryDownloaderV2.Status.NOT_STARTED);
            active.cancelActiveCalls();
        }
    }

    @NonNull
    @Override
    public Result doWork() {
        lock.lock();
        try {
            loadDownloads(getApplicationContext());
            if (isStopped()) return Result.failure();
            if (DownloadQueue.fetch() == null) return Result.success();
            if (!promoteToForeground() || !DownloadFiles.available(getApplicationContext())) {
                if (isStopped() || getRunAttemptCount() < 3) return Result.retry();
                for (GalleryDownloaderV2 d : DownloadQueue.getDownloaders()) {
                    if (d.canBeFetched()) d.setUserPaused(true);
                }
                return Result.failure();
            }
            boolean failed = false;
            while (!isStopped()) {
                GalleryDownloaderManager entry = DownloadQueue.fetch();
                if (entry == null) break;
                running = entry.downloader();
                if (isStopped()) break;
                if (running.downloadGalleryData()) {
                    if (!isStopped()) running.download(this::isStopped);
                } else if (running.canBeFetched()) {
                    running.setStatus(GalleryDownloaderV2.Status.PAUSED);
                }
                if (isStopped()) break;
                if (running.getStatus() == GalleryDownloaderV2.Status.PAUSED && !running.isUserPaused()) {
                    if (getRunAttemptCount() < 3) {
                        running.setStatus(GalleryDownloaderV2.Status.NOT_STARTED);
                        DownloadQueue.notifyStateChanged();
                        return Result.retry();
                    }
                    running.setUserPaused(true);
                    failed = true;
                }
                running = null;
            }
            return failed || isStopped() ? Result.failure() : Result.success();
        } finally {
            running = null;
            lock.unlock();
        }
    }
}
