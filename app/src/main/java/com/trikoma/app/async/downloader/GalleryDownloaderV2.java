package com.trikoma.app.async.downloader;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.trikoma.app.R;
import com.trikoma.app.api.InspectorV3;
import com.trikoma.app.api.components.Gallery;
import com.trikoma.app.api.local.LocalGallery;
import com.trikoma.app.async.database.Queries;
import com.trikoma.app.settings.Global;
import com.trikoma.app.files.DownloadFiles;
import com.trikoma.app.utility.LogUtility;
import com.trikoma.app.utility.Utility;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import okhttp3.Call;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

public class GalleryDownloaderV2 {
    public static final String DUPLICATE_EXTENSION = ".DUP";
    private static final int CONCURRENT_PAGE_WORKERS = 4;
    private static final int MAX_RETRIES_PER_PAGE = 3;

    private final Context context;
    private final int id;
    private final CopyOnWriteArraySet<DownloadObserver> observers = new CopyOnWriteArraySet<>();
    private final ConcurrentLinkedQueue<PageContainer> urls = new ConcurrentLinkedQueue<>();
    private final Set<Call> activeCalls = ConcurrentHashMap.newKeySet();
    private final AtomicInteger remainingCount = new AtomicInteger(0);
    private final AtomicBoolean activeDownloading = new AtomicBoolean(false);
    private volatile Status status = Status.NOT_STARTED;
    private volatile String title;
    private volatile Uri thumbnail;
    private int start = -1, end = -1;
    private volatile Gallery gallery;
    private volatile File folder;
    private volatile boolean initialized = false;

    public GalleryDownloaderV2(Context context, @Nullable String title, @Nullable Uri thumbnail, int id) {
        this.context = context.getApplicationContext();
        this.id = id;
        this.thumbnail = thumbnail;
        this.title = Gallery.getPathTitle(title, this.context.getString(R.string.download_gallery));
    }

    public GalleryDownloaderV2(Context context, Gallery gallery, int start, int end, boolean restored) {
        this(context, gallery.getTitle(), gallery.getCover(), gallery.getId());
        this.start = start;
        this.end = end;
        if (restored) {
            this.gallery = gallery;
            this.title = gallery.getPathTitle();
            this.thumbnail = gallery.getThumbnail();
        } else setGallery(gallery);
    }

    private static File findFolder(File downloadfolder, String pathTitle, int id) {
        File folder = new File(downloadfolder, pathTitle);
        if (usableFolder(folder, id)) return folder;
        int i = 1;
        do {
            folder = new File(downloadfolder, pathTitle + DUPLICATE_EXTENSION + (i++));
        } while (!usableFolder(folder, id));
        return folder;
    }

    private static boolean usableFolder(File file, int id) {
        return !file.exists() || new File(file, "." + id).isFile();
    }

    public boolean hasData() {
        return gallery != null;
    }

    public void removeObserver(DownloadObserver observer) {
        observers.remove(observer);
    }

    public File getFolder() {
        return folder;
    }

    public Gallery getGallery() {
        return gallery;
    }

    private void setGallery(Gallery gallery) {
        this.gallery = gallery;
        title = gallery.getPathTitle();
        thumbnail = gallery.getThumbnail();
        if (start == -1) start = 0;
        if (end == -1) end = Math.max(0, gallery.getPageCount() - 1);
        Queries.DownloadTable.addGallery(this);
    }

    private int getTotalPage() {
        return Math.max(1, end - start + 1);
    }

    public int getPercentage() {
        if (gallery == null) return 0;
        int total = getTotalPage();
        int rem = remainingCount.get();
        if (!initialized) return 0;
        if (rem <= 0) return status == Status.FINISHED ? 100 : 0;
        return Math.max(0, Math.min(100, ((total - rem) * 100) / total));
    }

    private void onStart() {
        for (DownloadObserver observer : observers) observer.triggerStartDownload(this);
    }

    private void onEnd() {
        synchronized (this) {
            if (status != Status.DOWNLOADING) return;
            status = Status.FINISHED;
        }
        if (folder != null) {
            Global.indexGalleryFolder(id, folder);
        }
        for (DownloadObserver observer : observers) observer.triggerEndDownload(this);
        Queries.DownloadTable.removeGallery(id);
    }

    private void onUpdate() {
        int total = getTotalPage();
        int reach = Math.max(0, total - remainingCount.get());
        for (DownloadObserver observer : observers)
            observer.triggerUpdateProgress(this, reach, total);
    }

    private void onCancel() {
        for (DownloadObserver observer : observers) observer.triggerCancelDownload(this);
    }

    private void onPause() {
        for (DownloadObserver observer : observers) observer.triggerPauseDownload(this);
    }

    public LocalGallery localGallery() {
        if (status != Status.FINISHED || folder == null) return null;
        return new LocalGallery(folder);
    }

    public String getTitle() {
        return title;
    }

    public void addObserver(DownloadObserver observer) {
        if (observer == null) return;
        observers.add(observer);
    }

    public int getId() {
        return id;
    }

    public int getStart() {
        return start;
    }

    public int getEnd() {
        return end;
    }

    @NonNull
    public String getPathTitle() {
        return title;
    }

    @NonNull
    public String getTruePathTitle() {
        return title;
    }

    /**
     * @return true if gallery metadata is available, false otherwise
     */
    public boolean downloadGalleryData() {
        if (this.gallery != null) return true;
        InspectorV3 inspector = InspectorV3.galleryInspector(context, id, null);
        try {
            if (!inspector.createDocument()) return false;
            inspector.parseDocument();
            if (inspector.getGalleries() == null || inspector.getGalleries().isEmpty())
                return false;
            Gallery g = (Gallery) inspector.getGalleries().get(0);
            if (g.isValid())
                setGallery(g);
            return g.isValid();
        } catch (Exception e) {
            LogUtility.e("Error while downloading gallery metadata", e);
            return false;
        }
    }

    public Uri getThumbnail() {
        return thumbnail;
    }

    public boolean canBeFetched() {
        return status != Status.FINISHED && status != Status.PAUSED && status != Status.CANCELED;
    }

    public Status getStatus() {
        return status;
    }

    void cancelActiveCalls() {
        for (Call c : activeCalls) {
            c.cancel();
        }
        activeCalls.clear();
    }

    private void cleanupCanceledResources() {
        if (folder == null) folder = Global.findGalleryFolder(context, id);
        Global.indexGalleryFolder(id, null);
        if (folder != null) {
            DownloadFiles.hide(context, folder);
            DownloadFiles.removeOwned(context, ownerId(), folder);
        }
    }

    private volatile boolean userPaused;

    public boolean isUserPaused() {
        return userPaused;
    }

    public void restorePaused(boolean paused) {
        userPaused = paused;
        status = paused ? Status.PAUSED : Status.NOT_STARTED;
    }

    public void setUserPaused(boolean paused) {
        userPaused = paused;
        Queries.DownloadTable.setPaused(id, paused);
        setStatus(paused ? Status.PAUSED : Status.NOT_STARTED);
        DownloadQueue.notifyStateChanged();
    }

    private String ownerId() {
        return "nhentai:" + id;
    }

    public void setStatus(Status status) {
        synchronized (this) {
            if (this.status == status || this.status == Status.CANCELED || this.status == Status.FINISHED) return;
            if (status == Status.CANCELED) Queries.DownloadTable.removeGallery(id);
            this.status = status;
        }
        if (status == Status.PAUSED || status == Status.CANCELED) {
            cancelActiveCalls();
        }
        if (status == Status.CANCELED && !activeDownloading.get()) {
            onCancel();
            cleanupCanceledResources();
        }
    }

    public void download(java.util.function.BooleanSupplier stopped) {
        if (!activeDownloading.compareAndSet(false, true)) return;
        try {
            if (!canBeFetched() || stopped.getAsBoolean()) return;
            initDownload();
            synchronized (this) {
                if (!canBeFetched() || stopped.getAsBoolean()) return;
                status = Status.DOWNLOADING;
            }
            onStart();
            if (urls.isEmpty()) {
                if (folder == null || !folder.isDirectory() || !initialized || gallery.getPageCount() <= start) {
                    setStatus(Status.PAUSED);
                    onPause();
                    return;
                }
                onEnd();
                return;
            }

            int workers = Math.min(CONCURRENT_PAGE_WORKERS, Math.max(1, urls.size()));
            ExecutorService pool = Executors.newFixedThreadPool(workers);
            List<Future<?>> futures = new ArrayList<>(workers);
            ConcurrentLinkedQueue<PageContainer> failedQueue = new ConcurrentLinkedQueue<>();

            try {
                for (int w = 0; w < workers; w++) {
                    futures.add(pool.submit(() -> {
                        while (status == Status.DOWNLOADING) {
                            PageContainer page = urls.poll();
                            if (page == null) break;
                            boolean ok = downloadPageWithRetry(page);
                            if (ok) {
                                remainingCount.decrementAndGet();
                                onUpdate();
                            } else if (status == Status.DOWNLOADING) {
                                // Keep failed page for resume instead of silently declaring gallery finished
                                failedQueue.add(page);
                            } else {
                                // Paused or canceled mid-download: put back so resume picks it up
                                urls.add(page);
                                break;
                            }
                        }
                    }));
                }
                for (Future<?> f : futures) {
                    try {
                        f.get();
                    } catch (Exception e) {
                        LogUtility.w("Download worker interrupted", e);
                    }
                }
            } finally {
                cancelActiveCalls();
                pool.shutdownNow();
            }

            if (status == Status.CANCELED) return;
            if (!failedQueue.isEmpty()) {
                urls.addAll(failedQueue);
                remainingCount.set(urls.size());
                LogUtility.w("Gallery " + id + " paused with " + failedQueue.size() + " failed pages for retry");
                setStatus(Status.PAUSED);
                onPause();
                return;
            }
            if (remainingCount.get() != 0 && status == Status.DOWNLOADING) {
                initialized = false;
                setStatus(Status.PAUSED);
            }
            if (status == Status.PAUSED || !urls.isEmpty() || status != Status.DOWNLOADING) {
                onPause();
                return;
            }
            onEnd();
        } finally {
            activeDownloading.set(false);
            if (status == Status.CANCELED) {
                onCancel();
                cleanupCanceledResources();
            }
        }
    }

    private boolean downloadPageWithRetry(PageContainer page) {
        for (int attempt = 0; attempt < MAX_RETRIES_PER_PAGE; attempt++) {
            if (status != Status.DOWNLOADING) return false;
            if (savePage(page)) return true;
            if (status != Status.DOWNLOADING) return false;
            if (attempt + 1 < MAX_RETRIES_PER_PAGE) {
                Utility.threadSleep(500L << attempt);
            }
        }
        return false;
    }

    private boolean isCorrupted(File file, String effectiveFileName) {
        String lower = effectiveFileName.toLowerCase(Locale.US);
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return Global.isJPEGCorrupted(file.getAbsolutePath());
        }
        if (file.length() < 16L) return true;
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getAbsolutePath(), options);
        return options.outWidth <= 0 || options.outHeight <= 0;
    }

    private boolean savePage(PageContainer page) {
        if (page == null || folder == null) return false;
        String pageName = page.getPageName();
        File filePath = new File(folder, pageName);
        if (filePath.exists() && !isCorrupted(filePath, pageName)) {
            try {
                DownloadFiles.export(context, ownerId(), filePath);
                return true;
            } catch (Exception e) {
                return false;
            }
        }
        File tempFile = new File(folder, pageName + "." + java.util.UUID.randomUUID() + ".part");
        Call call = Global.getGlideClient(context).newCall(new Request.Builder().url(page.url.toString()).build());
        activeCalls.add(call);
        try (Response r = call.execute()) {
            if (!r.isSuccessful()) {
                return false;
            }
            ResponseBody body = r.body();
            if (body == null) return false;
            long expectedSize = -1L;
            String clHeader = r.header("Content-Length");
            if (clHeader != null) {
                try {
                    expectedSize = Long.parseLong(clHeader.trim());
                } catch (NumberFormatException ignore) {
                }
            }
            long written = Utility.writeStreamToFile(body.byteStream(), tempFile);
            if (written <= 0 || (expectedSize > 0 && written != expectedSize) || isCorrupted(tempFile, pageName)) {
                //noinspection ResultOfMethodCallIgnored
                tempFile.delete();
                return false;
            }
            if (status != Status.DOWNLOADING || (filePath.exists() && !DownloadFiles.owns(context, ownerId(), filePath))
                || !tempFile.renameTo(filePath)) {
                //noinspection ResultOfMethodCallIgnored
                tempFile.delete();
                return false;
            }
            DownloadFiles.track(context, ownerId(), filePath);
            DownloadFiles.export(context, ownerId(), filePath);
            return true;
        } catch (Exception e) {
            //noinspection ResultOfMethodCallIgnored
            tempFile.delete();
            if (status == Status.DOWNLOADING) {
                LogUtility.w("Failed downloading page " + page.page + ": " + e.getMessage());
            }
        } finally {
            activeCalls.remove(call);
        }
        return false;
    }

    public synchronized void updateRangeAndReset(@Nullable Gallery newGallery, int newStart, int newEnd) {
        if (newGallery != null) {
            this.gallery = newGallery;
            this.title = Gallery.getPathTitle(newGallery.getTitle(), this.context.getString(R.string.download_gallery));
            this.thumbnail = newGallery.getCover();
        }
        if (newStart >= 0 && newEnd >= newStart) {
            this.start = newStart;
            this.end = newEnd;
        }
        this.initialized = false;
        this.urls.clear();
        this.remainingCount.set(0);
        this.userPaused = false;
        this.status = Status.NOT_STARTED;
    }

    public synchronized void initDownload() {
        if (initialized || gallery == null) return;
        initialized = true;
        createFolder();
        createPages();
        checkPages();
    }

    private void checkPages() {
        if (folder == null) return;
        List<PageContainer> pending = new ArrayList<>(urls.size());
        PageContainer item;
        while ((item = urls.poll()) != null) {
            String pageName = item.getPageName();
            File filePath = new File(folder, pageName);
            if (!filePath.exists() || isCorrupted(filePath, pageName) || DownloadFiles.INSTANCE.tree(context).length() > 0) {
                pending.add(item);
            }
        }
        urls.addAll(pending);
        remainingCount.set(pending.size());
    }

    private void createPages() {
        urls.clear();
        for (int i = start; i <= end && i < gallery.getPageCount(); i++) {
            Uri pageUri = gallery.getHighPage(i);
            if (pageUri != null) {
                urls.add(new PageContainer(i + 1, pageUri));
            }
        }
        remainingCount.set(urls.size());
    }

    private void createFolder() {
        String name = title.isEmpty() || title.equals(".") || title.equals("..") ? "NH-" + id : title;
        folder = findFolder(Global.DOWNLOADFOLDER, name, id);
        if (!folder.exists() && !folder.mkdirs()) {
            return;
        }
        Global.indexGalleryFolder(id, folder);
        DownloadFiles.unhide(context, folder);
        DownloadFiles.restore(context, ownerId(), folder);
        try {
            writeNoMedia();
            createIdFile();
        } catch (IOException e) {
            LogUtility.e("Error creating base files", e);
        }
    }

    private void createIdFile() throws IOException {
        File idFile = new File(folder, "." + id);
        if (!idFile.exists()) {
            //noinspection ResultOfMethodCallIgnored
            if (idFile.createNewFile()) DownloadFiles.track(context, ownerId(), idFile);
        }
    }

    private void writeNoMedia() throws IOException {
        File nomedia = new File(folder, ".nomedia");
        if (nomedia.exists() && !DownloadFiles.owns(context, ownerId(), nomedia)) return;
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(nomedia), 8192)) {
            gallery.jsonWrite(writer);
        }
        DownloadFiles.track(context, ownerId(), nomedia);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        GalleryDownloaderV2 that = (GalleryDownloaderV2) o;
        return id == that.id;
    }

    @Override
    public int hashCode() {
        return id;
    }

    public enum Status {NOT_STARTED, DOWNLOADING, PAUSED, FINISHED, CANCELED}

    public static class PageContainer {
        public final int page;
        public final Uri url;

        public PageContainer(int page, Uri url) {
            this.page = page;
            this.url = url;
        }

        public String getPageName() {
            String fileName = Objects.requireNonNull(url.getLastPathSegment());
            int dot = fileName.lastIndexOf('.');
            String ext = dot >= 0 ? fileName.substring(dot + 1) : "jpg";
            return String.format(Locale.US, "%03d.%s", page, ext);
        }
    }
}
