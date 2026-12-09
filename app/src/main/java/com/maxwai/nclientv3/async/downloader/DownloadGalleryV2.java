package com.maxwai.nclientv3.async.downloader;

import android.content.Context;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.maxwai.nclientv3.api.SimpleGallery;
import com.maxwai.nclientv3.api.components.Gallery;
import com.maxwai.nclientv3.api.components.GenericGallery;
import com.maxwai.nclientv3.async.database.Queries;
import com.maxwai.nclientv3.utility.LogUtility;
import com.maxwai.nclientv3.utility.Utility;

import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

public class DownloadGalleryV2 extends Worker {
    private static final String UNIQUE_WORK_NAME = "nclient_gallery_downloads";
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
        }
        new PageChecker().start();
    }

    public static void downloadRange(Context context, Gallery gallery, int start, int end) {
        downloadGallery(context, gallery, start, end);
    }

    public static void startWork(@Nullable Context context) {
        if (context == null) return;
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(DownloadGalleryV2.class).build();
        WorkManager.getInstance(context.getApplicationContext())
            .enqueueUniqueWork(UNIQUE_WORK_NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, request);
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
                LogUtility.d("Downloading: " + entry.downloader().getId());
                if (entry.downloader().downloadGalleryData()) {
                    entry.downloader().download();
                } else {
                    // Metadata fetch failed; pause instead of looping infinitely
                    entry.downloader().setStatus(GalleryDownloaderV2.Status.PAUSED);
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
