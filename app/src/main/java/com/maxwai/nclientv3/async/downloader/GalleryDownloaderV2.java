package com.maxwai.nclientv3.async.downloader;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.maxwai.nclientv3.R;
import com.maxwai.nclientv3.api.InspectorV3;
import com.maxwai.nclientv3.api.components.Gallery;
import com.maxwai.nclientv3.api.local.LocalGallery;
import com.maxwai.nclientv3.async.database.Queries;
import com.maxwai.nclientv3.settings.Global;
import com.maxwai.nclientv3.utility.LogUtility;
import com.maxwai.nclientv3.utility.Utility;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

public class GalleryDownloaderV2 {
    public static final String DUPLICATE_EXTENSION = ".DUP";
    public static final Pattern ID_FILE = Pattern.compile("^\\.\\d{1,10}$");
    private static final int CONCURRENT_PAGE_WORKERS = 4;
    private static final int MAX_RETRIES_PER_PAGE = 3;

    private final Context context;
    private final int id;
    private final CopyOnWriteArraySet<DownloadObserver> observers = new CopyOnWriteArraySet<>();
    private final ConcurrentLinkedQueue<PageContainer> urls = new ConcurrentLinkedQueue<>();
    private final AtomicInteger remainingCount = new AtomicInteger(0);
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

    public GalleryDownloaderV2(Context context, Gallery gallery, int start, int end) {
        this(context, gallery.getTitle(), gallery.getCover(), gallery.getId());
        this.start = start;
        this.end = end;
        setGallery(gallery);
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
        if (!file.exists()) return true;
        if (new File(file, "." + id).exists()) return true;
        File[] files = file.listFiles((dir, name) -> ID_FILE.matcher(name).matches());
        if (files != null && files.length > 0) return false;
        LocalGallery localGallery = new LocalGallery(file);
        return localGallery.getId() == id;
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
        Queries.DownloadTable.addGallery(this);
        if (start == -1) start = 0;
        if (end == -1) end = Math.max(0, gallery.getPageCount() - 1);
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
        setStatus(Status.DOWNLOADING);
        for (DownloadObserver observer : observers) observer.triggerStartDownload(this);
    }

    private void onEnd() {
        setStatus(Status.FINISHED);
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

    public void setStatus(Status status) {
        if (this.status == status) return;
        this.status = status;
        if (status == Status.CANCELED) {
            onCancel();
            Global.indexGalleryFolder(id, null);
            Global.recursiveDelete(folder);
            Queries.DownloadTable.removeGallery(id);
        }
    }

    public void download() {
        initDownload();
        if (status == Status.PAUSED || status == Status.CANCELED) return;
        onStart();
        if (urls.isEmpty()) {
            onEnd();
            return;
        }

        int workers = Math.min(CONCURRENT_PAGE_WORKERS, Math.max(1, urls.size()));
        ExecutorService pool = Executors.newFixedThreadPool(workers);
        List<Future<?>> futures = new ArrayList<>(workers);
        AtomicInteger failedPages = new AtomicInteger(0);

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
                            // Failed after bounded retries: do not spin infinitely and deadlock queue
                            failedPages.incrementAndGet();
                            remainingCount.decrementAndGet();
                            onUpdate();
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
            pool.shutdownNow();
        }

        if (status == Status.PAUSED) {
            onPause();
            return;
        }
        if (status == Status.CANCELED) {
            onCancel();
            return;
        }
        if (failedPages.get() > 0 && urls.isEmpty()) {
            LogUtility.w("Gallery " + id + " finished with " + failedPages.get() + " failed pages");
        }
        onEnd();
    }

    private boolean downloadPageWithRetry(PageContainer page) {
        for (int attempt = 0; attempt < MAX_RETRIES_PER_PAGE; attempt++) {
            if (status != Status.DOWNLOADING) return false;
            if (savePage(page)) return true;
            if (status != Status.DOWNLOADING) return false;
            if (attempt + 1 < MAX_RETRIES_PER_PAGE) {
                Utility.threadSleep(250L << attempt);
            }
        }
        return false;
    }

    private boolean isCorrupted(File file) {
        String path = file.getAbsolutePath();
        String lower = path.toLowerCase(Locale.US);
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return Global.isJPEGCorrupted(path);
        }
        if (file.length() < 16L) return true;
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, options);
        return options.outWidth <= 0 || options.outHeight <= 0;
    }

    private boolean savePage(PageContainer page) {
        if (page == null || folder == null) return true;
        File filePath = new File(folder, page.getPageName());
        if (filePath.exists() && !isCorrupted(filePath)) return true;
        File tempFile = new File(folder, page.getPageName() + ".part");
        try (Response r = Global.getGlideClient(context).newCall(new Request.Builder().url(page.url.toString()).build()).execute()) {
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
            if (written <= 0 || (expectedSize > 0 && written != expectedSize) || isCorrupted(tempFile)) {
                //noinspection ResultOfMethodCallIgnored
                tempFile.delete();
                return false;
            }
            if (filePath.exists()) {
                //noinspection ResultOfMethodCallIgnored
                filePath.delete();
            }
            if (!tempFile.renameTo(filePath)) {
                //noinspection ResultOfMethodCallIgnored
                tempFile.delete();
                return false;
            }
            return true;
        } catch (IOException e) {
            //noinspection ResultOfMethodCallIgnored
            tempFile.delete();
            LogUtility.w("Failed downloading page " + page.page + ": " + e.getMessage());
        }
        return false;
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
            File filePath = new File(folder, item.getPageName());
            if (!filePath.exists() || isCorrupted(filePath)) {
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
        folder = findFolder(Global.DOWNLOADFOLDER, title, id);
        if (!folder.exists() && !folder.mkdirs()) {
            return;
        }
        Global.indexGalleryFolder(id, folder);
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
            idFile.createNewFile();
        }
    }

    private void writeNoMedia() throws IOException {
        File nomedia = new File(folder, ".nomedia");
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(nomedia), 8192)) {
            gallery.jsonWrite(writer);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        GalleryDownloaderV2 that = (GalleryDownloaderV2) o;

        if (id != that.id) return false;
        return Objects.equals(folder, that.folder);
    }

    @Override
    public int hashCode() {
        int result = id;
        result = 31 * result + (folder != null ? folder.hashCode() : 0);
        return result;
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
