package com.maxwai.nclientv3.async.downloader;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CopyOnWriteArraySet;

public class DownloadQueue {
    private static final List<GalleryDownloaderManager> downloadQueue = new CopyOnWriteArrayList<>();
    private static final CopyOnWriteArraySet<DownloadObserver> globalObservers = new CopyOnWriteArraySet<>();

    public static void add(GalleryDownloaderManager x) {
        for (GalleryDownloaderManager manager : downloadQueue) {
            if (x.downloader().getId() == manager.downloader().getId()) {
                manager.downloader().setStatus(GalleryDownloaderV2.Status.NOT_STARTED);
                givePriority(manager.downloader());
                return;
            }
        }
        for (DownloadObserver observer : globalObservers) {
            x.downloader().addObserver(observer);
        }
        downloadQueue.add(x);
        for (DownloadObserver observer : globalObservers) {
            observer.triggerUpdateProgress(x.downloader(), 0, Math.max(1, x.downloader().getEnd() - x.downloader().getStart() + 1));
        }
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
        CopyOnWriteArrayList<GalleryDownloaderV2> downloaders = new CopyOnWriteArrayList<>();
        for (GalleryDownloaderManager manager : downloadQueue)
            downloaders.add(manager.downloader());
        return downloaders;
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
        GalleryDownloaderManager manager = findManagerFromDownloader(downloader);
        if (manager == null) return;
        if (cancel)
            downloader.setStatus(GalleryDownloaderV2.Status.CANCELED);
        downloadQueue.remove(manager);
    }

    public static void givePriority(GalleryDownloaderV2 downloader) {
        GalleryDownloaderManager manager = findManagerFromDownloader(downloader);
        if (manager == null) return;
        downloadQueue.remove(manager);
        downloadQueue.add(0, manager);
    }
}
