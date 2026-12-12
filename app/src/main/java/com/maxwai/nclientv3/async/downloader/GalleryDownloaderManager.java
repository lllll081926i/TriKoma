package com.maxwai.nclientv3.async.downloader;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.SystemClock;

import androidx.core.app.NotificationCompat;

import com.maxwai.nclientv3.MainActivity;
import com.maxwai.nclientv3.R;
import com.maxwai.nclientv3.api.components.Gallery;
import com.maxwai.nclientv3.settings.Global;
import com.maxwai.nclientv3.settings.NotificationSettings;

import java.io.File;
import java.util.Locale;

public class GalleryDownloaderManager {
    private final int notificationId = NotificationSettings.getNotificationId();
    private final GalleryDownloaderV2 downloaderV2;
    private final Context context;
    private final Object notifyLock = new Object();
    private NotificationCompat.Builder notification;
    private Gallery gallery;
    private long lastNotifyMs;

    private final DownloadObserver observer = new DownloadObserver() {
        @Override
        public void triggerStartDownload(GalleryDownloaderV2 downloader) {
            synchronized (notifyLock) {
                gallery = downloader.getGallery();
                prepareNotificationLocked();
                lastNotifyMs = SystemClock.elapsedRealtime();
                notificationUpdateLocked();
            }
        }

        @Override
        public void triggerUpdateProgress(GalleryDownloaderV2 downloader, int reach, int total) {
            synchronized (notifyLock) {
                if (notification == null) return;
                notification.setProgress(total, reach, false);
                long now = SystemClock.elapsedRealtime();
                if (reach >= total || now - lastNotifyMs >= 350L) {
                    lastNotifyMs = now;
                    notificationUpdateLocked();
                }
            }
        }

        @Override
        public void triggerEndDownload(GalleryDownloaderV2 downloader) {
            synchronized (notifyLock) {
                if (notification != null) {
                    endNotificationLocked();
                    addClickListenerLocked();
                    notificationUpdateLocked();
                }
            }
            DownloadQueue.remove(downloader, false);
        }

        @Override
        public void triggerCancelDownload(GalleryDownloaderV2 downloader) {
            cancelNotification();
        }

        @Override
        public void triggerPauseDownload(GalleryDownloaderV2 downloader) {
            synchronized (notifyLock) {
                notificationUpdateLocked();
            }
        }
    };

    public GalleryDownloaderManager(Context context, Gallery gallery, int start, int end) {
        this.context = context.getApplicationContext();
        this.gallery = gallery;
        this.downloaderV2 = new GalleryDownloaderV2(this.context, gallery, start, end);
        this.downloaderV2.addObserver(observer);
    }

    public GalleryDownloaderManager(Context context, String title, Uri thumbnail, int id) {
        this.context = context.getApplicationContext();
        this.downloaderV2 = new GalleryDownloaderV2(this.context, title, thumbnail, id);
        this.downloaderV2.addObserver(observer);
    }

    private void cancelNotification() {
        NotificationSettings.cancel(notificationId);
    }

    private void addClickListenerLocked() {
        // Route directly into single-Activity MainActivity Navigation 3 shell (zero TransactionTooLargeException)
        Intent notifyIntent = new Intent(context, MainActivity.class);
        notifyIntent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        notifyIntent.putExtra(context.getPackageName() + ".ISLOCAL", true);
        notifyIntent.putExtra(context.getPackageName() + ".GALLERY_ID", downloaderV2.getId());
        File dir = downloaderV2.getFolder();
        if (dir != null) {
            notifyIntent.putExtra(context.getPackageName() + ".LOCAL_FOLDER_PATH", dir.getAbsolutePath());
        }
        PendingIntent notifyPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            notifyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        notification.setContentIntent(notifyPendingIntent);
    }

    public GalleryDownloaderV2 downloader() {
        return downloaderV2;
    }

    private void endNotificationLocked() {
        notification.setProgress(0, 0, false);
        String title = gallery != null ? gallery.getTitle() : downloaderV2.getTitle();
        if (downloaderV2.getStatus() != GalleryDownloaderV2.Status.CANCELED) {
            notification.setSmallIcon(R.drawable.ic_check);
            notification.setContentTitle(String.format(Locale.US, context.getString(R.string.completed_format), title));
        } else {
            notification.setSmallIcon(R.drawable.ic_close);
            notification.setContentTitle(String.format(Locale.US, context.getString(R.string.cancelled_format), title));
        }
    }

    private void prepareNotificationLocked() {
        String title = gallery != null ? gallery.getTitle() : downloaderV2.getTitle();
        int total = gallery != null ? Math.max(1, gallery.getPageCount()) : 1;
        notification = new NotificationCompat.Builder(context.getApplicationContext(), Global.CHANNEL_ID1)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setContentTitle(String.format(Locale.US, context.getString(R.string.downloading_format), title))
            .setProgress(total, 0, false)
            .setSmallIcon(R.drawable.ic_file);
    }

    private void notificationUpdateLocked() {
        if (notification == null) return;
        try {
            NotificationSettings.notify(context, notificationId, notification.build());
        } catch (RuntimeException ignore) {
        }
    }

}
