package com.trikoma.app.async.downloader;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CopyOnWriteArraySet;

public class DownloadQueue {
    private static final Object QUEUE_LOCK = new Object();
    private static final List<GalleryDownloaderManager> downloadQueue = new CopyOnWriteArrayList<>();
    private static final CopyOnWriteArraySet<DownloadObserver> globalObservers = new CopyOnWriteArraySet<>();

    private static final DownloadObserver STATE_BRIDGE = new DownloadObserver() {
        @Override
        public void triggerStartDownload(GalleryDownloaderV2 downloader) {
            DownloadQueueState.publishSnapshot(getDownloaders(), true);
        }

        @Override
        public void triggerUpdateProgress(GalleryDownloaderV2 downloader, int reach, int total) {
            DownloadQueueState.publishSnapshot(getDownloaders(), reach >= total);
        }

        @Override
        public void triggerEndDownload(GalleryDownloaderV2 downloader) {
            DownloadQueueState.publishSnapshot(getDownloaders(), true);
            DownloadQueueState.notifyLibraryChanged();
        }

        @Override
        public void triggerCancelDownload(GalleryDownloaderV2 downloader) {
            DownloadQueueState.publishSnapshot(getDownloaders(), true);
            DownloadQueueState.notifyLibraryChanged();
        }

        @Override
        public void triggerPauseDownload(GalleryDownloaderV2 downloader) {
            DownloadQueueState.publishSnapshot(getDownloaders(), true);
        }
    };

    public static void add(GalleryDownloaderManager x) {
        synchronized (QUEUE_LOCK) {
            for (GalleryDownloaderManager manager : downloadQueue) {
                if (x.downloader().getId() == manager.downloader().getId()) {
                    GalleryDownloaderV2 existing = manager.downloader();
                    if (existing.getStatus() == GalleryDownloaderV2.Status.DOWNLOADING) {
                        return;
                    }
                    GalleryDownloaderV2 incoming = x.downloader();
                    if (incoming.getStart() >= 0 && incoming.getEnd() >= incoming.getStart()) {
                        existing.updateRangeAndReset(incoming.getGallery(), incoming.getStart(), incoming.getEnd());
                    } else {
                        existing.setStatus(GalleryDownloaderV2.Status.NOT_STARTED);
                    }
                    givePriority(existing);
                    return;
                }
            }
            x.downloader().addObserver(STATE_BRIDGE);
            for (DownloadObserver observer : globalObservers) {
                x.downloader().addObserver(observer);
            }
            downloadQueue.add(x);
        }
        DownloadQueueState.publishSnapshot(getDownloaders(), true);
        for (DownloadObserver observer : globalObservers) {
            observer.triggerUpdateProgress(x.downloader(), 0, Math.max(1, x.downloader().getEnd() - x.downloader().getStart() + 1));
        }
    }

    public static GalleryDownloaderV2 findById(int id) {
        for (GalleryDownloaderManager manager : downloadQueue) {
            if (manager.downloader().getId() == id) return manager.downloader();
        }
        return null;
    }

    public static GalleryDownloaderV2 fetchForData() {
        for (GalleryDownloaderManager x : downloadQueue)
            if (!x.downloader().hasData() && x.downloader().canBeFetched()) return x.downloader();
        return null;
    }

    public static GalleryDownloaderManager fetch() {
        for (GalleryDownloaderManager x : downloadQueue)
            if (x.downloader().canBeFetched()) return x;
        return null;
    }

    public static CopyOnWriteArrayList<GalleryDownloaderV2> getDownloaders() {
        List<GalleryDownloaderV2> snapshot = new ArrayList<>(downloadQueue.size());
        for (GalleryDownloaderManager manager : downloadQueue)
            snapshot.add(manager.downloader());
        return new CopyOnWriteArrayList<>(snapshot);
    }

    public static void addObserver(DownloadObserver observer) {
        if (observer == null) return;
        globalObservers.add(observer);
        for (GalleryDownloaderManager manager : downloadQueue)
            manager.downloader().addObserver(observer);
    }

    public static void removeObserver(DownloadObserver observer) {
        if (observer == null) return;
        globalObservers.remove(observer);
        for (GalleryDownloaderManager manager : downloadQueue)
            manager.downloader().removeObserver(observer);
    }

    private static GalleryDownloaderManager findManagerFromDownloader(GalleryDownloaderV2 downloader) {
        for (GalleryDownloaderManager manager : downloadQueue)
            if (manager.downloader() == downloader)
                return manager;
        return null;
    }

    public static void remove(GalleryDownloaderV2 downloader, boolean cancel) {
        synchronized (QUEUE_LOCK) {
            GalleryDownloaderManager manager = findManagerFromDownloader(downloader);
            if (manager == null) return;
            if (cancel)
                downloader.setStatus(GalleryDownloaderV2.Status.CANCELED);
            downloadQueue.remove(manager);
        }
        DownloadQueueState.publishSnapshot(getDownloaders(), true);
    }

    public static void givePriority(GalleryDownloaderV2 downloader) {
        synchronized (QUEUE_LOCK) {
            GalleryDownloaderManager manager = findManagerFromDownloader(downloader);
            if (manager == null) return;
            downloadQueue.remove(manager);
            downloadQueue.add(0, manager);
        }
        DownloadQueueState.publishSnapshot(getDownloaders(), true);
    }

    public static void notifyStateChanged() {
        DownloadQueueState.publishSnapshot(getDownloaders(), true);
    }
}
