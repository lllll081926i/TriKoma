package com.maxwai.nclientv3.async.converters;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.SystemClock;
import android.provider.DocumentsContract;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.content.FileProvider;
import androidx.work.Data;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.WorkRequest;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.maxwai.nclientv3.R;
import com.maxwai.nclientv3.api.local.LocalGallery;
import com.maxwai.nclientv3.files.GalleryFolder;
import com.maxwai.nclientv3.files.PageFile;
import com.maxwai.nclientv3.settings.Global;
import com.maxwai.nclientv3.settings.NotificationSettings;
import com.maxwai.nclientv3.utility.LogUtility;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class CreatePdfOrZip extends Worker {
    private static final String FOLDER_PATH_KEY = "GALLERY_FOLDER_PATH";
    private static final String PDF_OR_ZIP_KEY = "PDF_OR_ZIP";
    private static final int IO_BUFFER_SIZE = 65536;
    private static final long PROGRESS_NOTIFY_INTERVAL_MS = 400L;
    private static final int MAX_FALLBACK_DECODE_DIM = 2400;

    private int notId;
    private int totalPage;
    private long lastNotifyTimeMs;
    private NotificationCompat.Builder notification;

    public CreatePdfOrZip(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    public static void startWork(Context context, LocalGallery gallery, boolean pdf) {
        if (gallery == null) return;
        File dir = gallery.getDirectory();
        WorkRequest createPdfOrZipWorkRequest = new OneTimeWorkRequest.Builder(CreatePdfOrZip.class)
            .setInputData(new Data.Builder()
                .putString(FOLDER_PATH_KEY, dir.getAbsolutePath())
                .putBoolean(PDF_OR_ZIP_KEY, pdf)
                .build())
            .build();
        WorkManager.getInstance(context.getApplicationContext()).enqueue(createPdfOrZipWorkRequest);
    }

    public static boolean hasPDFCapabilities() {
        return true;
    }

    @NonNull
    @Override
    public Result doWork() {
        notId = NotificationSettings.getNotificationId();
        if (!getInputData().hasKeyWithValueOfType(PDF_OR_ZIP_KEY, Boolean.class)) {
            return Result.failure();
        }
        boolean pdf = getInputData().getBoolean(PDF_OR_ZIP_KEY, false);
        String folderPath = getInputData().getString(FOLDER_PATH_KEY);
        if (folderPath == null || folderPath.isEmpty()) {
            return Result.failure();
        }
        File folder = new File(folderPath);
        if (!folder.exists() || !folder.isDirectory()) {
            return Result.failure();
        }
        LocalGallery gallery = new LocalGallery(folder, true);
        if (!gallery.isValid()) {
            return Result.failure();
        }
        totalPage = Math.max(1, gallery.getPageCount());
        preExecute(gallery.getDirectory(), pdf);
        return pdf ? createStreamingPdf(gallery) : createZip(gallery);
    }

    /**
     * Parses JPEG SOF marker to detect true color component count:
     * 1 -> /DeviceGray (B&W manga), 4 -> /DeviceCMYK, otherwise /DeviceRGB.
     */
    private static String detectJpegColorSpace(File jpegFile) {
        try (InputStream is = new BufferedInputStream(new FileInputStream(jpegFile), 4096)) {
            int b1 = is.read();
            int b2 = is.read();
            if (b1 != 0xFF || b2 != 0xD8) return "/DeviceRGB";
            while (true) {
                int markerPrefix = is.read();
                if (markerPrefix == -1) break;
                if (markerPrefix != 0xFF) continue;
                int marker = is.read();
                while (marker == 0xFF) marker = is.read();
                if (marker == -1 || marker == 0xD9 || marker == 0xDA) break;
                if (marker == 0x01 || (marker >= 0xD0 && marker <= 0xD7)) continue;
                int lenHi = is.read();
                int lenLo = is.read();
                if (lenHi == -1 || lenLo == -1) break;
                int segLen = (lenHi << 8) | lenLo;
                if (segLen < 2) break;
                boolean isSof = (marker >= 0xC0 && marker <= 0xC3)
                    || (marker >= 0xC5 && marker <= 0xC7)
                    || (marker >= 0xC9 && marker <= 0xCB)
                    || (marker >= 0xCD && marker <= 0xCF);
                if (isSof && segLen >= 8) {
                    // precision (1) + height (2) + width (2) + numComponents (1)
                    for (int k = 0; k < 5; k++) {
                        if (is.read() == -1) return "/DeviceRGB";
                    }
                    int components = is.read();
                    if (components == 1) return "/DeviceGray";
                    if (components == 4) return "/DeviceCMYK";
                    return "/DeviceRGB";
                }
                long toSkip = segLen - 2L;
                while (toSkip > 0) {
                    long skipped = is.skip(toSkip);
                    if (skipped <= 0) {
                        if (is.read() == -1) return "/DeviceRGB";
                        skipped = 1;
                    }
                    toSkip -= skipped;
                }
            }
        } catch (IOException ignore) {
        }
        return "/DeviceRGB";
    }

    private static String safeExportBaseName(LocalGallery gallery) {
        String raw = gallery.getTrueTitle();
        if (raw == null || raw.trim().isEmpty()) raw = gallery.getTitle();
        return raw.replaceAll("[/\\\\:*?\"<>|]+", "_").trim();
    }

    /**
     * Streams a spec-compliant PDF 1.4 directly to disk with O(1) RAM:
     * - JPEG pages are embedded verbatim as /DCTDecode streams with exact color space (/DeviceGray, /DeviceRGB, /DeviceCMYK).
     * - Non-JPEG pages (PNG/WebP/GIF) are decoded one-at-a-time with bounded RGB_565 downsampling,
     *   JPEG-encoded into a small reusable buffer, streamed directly via writeTo(), and immediately recycled.
     */
    private Result createStreamingPdf(LocalGallery gallery) {
        File pdfDir = Global.PDFFOLDER;
        GalleryFolder galleryFolder = gallery.getGalleryFolder();
        if (pdfDir == null || galleryFolder == null) return Result.failure();
        //noinspection ResultOfMethodCallIgnored
        pdfDir.mkdirs();
        String baseName = safeExportBaseName(gallery);
        File finalPath = new File(pdfDir, baseName + ".pdf");
        File tmpFile = new File(pdfDir, baseName + ".pdf.tmp");

        try (CountingOutputStream out = new CountingOutputStream(
            new BufferedOutputStream(new FileOutputStream(tmpFile), IO_BUFFER_SIZE))) {
            // PDF header + binary marker
            out.writeBytes("%PDF-1.4\n%\u00E2\u00E3\u00CF\u00D3\n");

            List<Long> objOffsets = new ArrayList<>(totalPage * 3 + 4);
            // Reserve 1-based object IDs: 1 = Catalog, 2 = Pages tree
            objOffsets.add(0L); // idx 0 -> obj 1 (filled at end)
            objOffsets.add(0L); // idx 1 -> obj 2 (filled at end)

            List<Integer> pageObjIds = new ArrayList<>(totalPage);
            byte[] ioBuf = new byte[IO_BUFFER_SIZE];
            ByteArrayOutputStream jpegScratch = new ByteArrayOutputStream(131072);
            BitmapFactory.Options boundsOpts = new BitmapFactory.Options();

            int processed = 0;
            for (PageFile pageFile : galleryFolder) {
                if (isStopped()) {
                    throw new IOException("Export stopped");
                }
                if (pageFile == null || !pageFile.exists()) continue;

                boundsOpts.inJustDecodeBounds = true;
                boundsOpts.inSampleSize = 1;
                boundsOpts.outWidth = 0;
                boundsOpts.outHeight = 0;
                boundsOpts.outMimeType = null;
                BitmapFactory.decodeFile(pageFile.getAbsolutePath(), boundsOpts);
                int imgW = boundsOpts.outWidth;
                int imgH = boundsOpts.outHeight;
                if (imgW <= 0 || imgH <= 0) continue;

                boolean isRawJpeg = "image/jpeg".equalsIgnoreCase(boundsOpts.outMimeType);
                int jpegLen;
                boolean useScratch = false;
                String colorSpace = "/DeviceRGB";
                int finalW = imgW;
                int finalH = imgH;

                if (isRawJpeg && pageFile.length() > 0 && pageFile.length() <= Integer.MAX_VALUE) {
                    jpegLen = (int) pageFile.length();
                    colorSpace = detectJpegColorSpace(pageFile);
                } else {
                    // Convert non-JPEG (PNG/WebP/GIF) page safely in O(1) memory
                    int sample = 1;
                    while ((imgW / sample) > MAX_FALLBACK_DECODE_DIM || (imgH / sample) > MAX_FALLBACK_DECODE_DIM) {
                        sample *= 2;
                    }
                    BitmapFactory.Options decodeOpts = new BitmapFactory.Options();
                    decodeOpts.inSampleSize = sample;
                    decodeOpts.inPreferredConfig = Bitmap.Config.RGB_565;
                    Bitmap bmp = BitmapFactory.decodeFile(pageFile.getAbsolutePath(), decodeOpts);
                    if (bmp == null) continue;
                    finalW = bmp.getWidth();
                    finalH = bmp.getHeight();
                    jpegScratch.reset();
                    bmp.compress(Bitmap.CompressFormat.JPEG, 92, jpegScratch);
                    bmp.recycle();
                    useScratch = true;
                    jpegLen = jpegScratch.size();
                }

                // Image XObject
                int imgObjId = objOffsets.size() + 1;
                objOffsets.add(out.position());
                out.writeAscii(String.format(
                    Locale.US,
                    "%d 0 obj\n<< /Type /XObject /Subtype /Image /Width %d /Height %d /ColorSpace %s /BitsPerComponent 8 /Filter /DCTDecode /Length %d >>\nstream\n",
                    imgObjId, finalW, finalH, colorSpace, jpegLen
                ));
                if (useScratch) {
                    jpegScratch.writeTo(out);
                } else {
                    try (FileInputStream fis = new FileInputStream(pageFile)) {
                        int n;
                        while ((n = fis.read(ioBuf)) != -1) {
                            out.write(ioBuf, 0, n);
                        }
                    }
                }
                out.writeAscii("\nendstream\nendobj\n");

                // Page content stream drawing XObject full-bleed
                String content = String.format(Locale.US, "q\n%d 0 0 %d 0 0 cm\n/Im0 Do\nQ\n", finalW, finalH);
                byte[] contentBytes = content.getBytes(StandardCharsets.US_ASCII);
                int contentObjId = objOffsets.size() + 1;
                objOffsets.add(out.position());
                out.writeAscii(String.format(Locale.US, "%d 0 obj\n<< /Length %d >>\nstream\n", contentObjId, contentBytes.length));
                out.write(contentBytes, 0, contentBytes.length);
                out.writeAscii("endstream\nendobj\n");

                // Page dictionary
                int pageObjId = objOffsets.size() + 1;
                objOffsets.add(out.position());
                out.writeAscii(String.format(
                    Locale.US,
                    "%d 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 %d %d] /Resources << /XObject << /Im0 %d 0 R >> >> /Contents %d 0 R >>\nendobj\n",
                    pageObjId, finalW, finalH, imgObjId, contentObjId
                ));
                pageObjIds.add(pageObjId);

                processed++;
                notifyProgressThrottled(totalPage, processed);
            }

            // Write Pages tree (obj 2)
            objOffsets.set(1, out.position());
            StringBuilder kids = new StringBuilder(pageObjIds.size() * 8);
            for (int pid : pageObjIds) {
                kids.append(pid).append(" 0 R ");
            }
            out.writeAscii(String.format(
                Locale.US,
                "2 0 obj\n<< /Type /Pages /Kids [ %s] /Count %d >>\nendobj\n",
                kids, pageObjIds.size()
            ));

            // Write Catalog (obj 1)
            objOffsets.set(0, out.position());
            out.writeAscii("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");

            // Write xref table
            long xrefOffset = out.position();
            int totalObjs = objOffsets.size() + 1;
            out.writeAscii(String.format(Locale.US, "xref\n0 %d\n0000000000 65535 f \n", totalObjs));
            for (long off : objOffsets) {
                out.writeAscii(String.format(Locale.US, "%010d 00000 n \n", off));
            }
            out.writeAscii(String.format(
                Locale.US,
                "trailer\n<< /Size %d /Root 1 0 R >>\nstartxref\n%d\n%%%%EOF\n",
                totalObjs, xrefOffset
            ));
            out.flush();
        } catch (IOException e) {
            //noinspection ResultOfMethodCallIgnored
            tmpFile.delete();
            notification.setContentTitle(getApplicationContext().getString(R.string.error_pdf));
            notification.setContentText(getApplicationContext().getString(R.string.failed));
            notification.setProgress(0, 0, false);
            NotificationSettings.notify(getApplicationContext(), notId, notification.build());
            LogUtility.e(new RuntimeException("Error generating PDF file", e));
            return Result.failure();
        }

        if (finalPath.exists()) {
            //noinspection ResultOfMethodCallIgnored
            finalPath.delete();
        }
        if (!tmpFile.renameTo(finalPath)) {
            //noinspection ResultOfMethodCallIgnored
            tmpFile.delete();
            LogUtility.w("Failed renaming temp PDF to " + finalPath);
            return Result.failure();
        }

        mirrorToCustomExportTree(finalPath, "application/pdf", baseName + ".pdf");
        notification.setProgress(0, 0, false);
        notification.setContentTitle(getApplicationContext().getString(R.string.created_pdf));
        notification.setContentText(gallery.getTitle());
        createIntentOpen(finalPath, true);
        NotificationSettings.notify(getApplicationContext(), notId, notification.build());
        return Result.success();
    }

    private Result createZip(LocalGallery gallery) {
        File zipDir = Global.ZIPFOLDER;
        GalleryFolder galleryFolder = gallery.getGalleryFolder();
        if (zipDir == null || galleryFolder == null) return Result.failure();
        //noinspection ResultOfMethodCallIgnored
        zipDir.mkdirs();
        String baseName = safeExportBaseName(gallery);
        File file = new File(zipDir, baseName + ".zip");
        File tmpFile = new File(zipDir, baseName + ".zip.tmp");
        try {
            try (ZipOutputStream out = new ZipOutputStream(
                new BufferedOutputStream(new FileOutputStream(tmpFile), IO_BUFFER_SIZE))) {
                // Manga images (JPG/PNG/WebP) are already compressed; avoid burning CPU on level 9 deflation
                out.setLevel(Deflater.NO_COMPRESSION);
                byte[] buffer = new byte[IO_BUFFER_SIZE];
                int read;
                int processed = 0;
                for (PageFile actual : galleryFolder) {
                    if (isStopped()) {
                        throw new IOException("Export stopped");
                    }
                    if (actual == null || !actual.exists()) continue;
                    ZipEntry entry = new ZipEntry(actual.getName());
                    try (FileInputStream in = new FileInputStream(actual)) {
                        out.putNextEntry(entry);
                        while ((read = in.read(buffer)) != -1) {
                            out.write(buffer, 0, read);
                        }
                    }
                    out.closeEntry();
                    processed++;
                    notifyProgressThrottled(totalPage, processed);
                }
                out.flush();
            }
            if (file.exists()) {
                //noinspection ResultOfMethodCallIgnored
                file.delete();
            }
            if (!tmpFile.renameTo(file)) {
                throw new IOException("Failed renaming temp ZIP");
            }
            mirrorToCustomExportTree(file, "application/zip", baseName + ".zip");
            postExecuteZip(true, gallery, null, file);
            return Result.success();
        } catch (IOException e) {
            //noinspection ResultOfMethodCallIgnored
            tmpFile.delete();
            LogUtility.e(e.getLocalizedMessage(), e);
            postExecuteZip(false, gallery, e.getLocalizedMessage(), null);
            return Result.failure();
        }
    }

    private void notifyProgressThrottled(int max, int current) {
        long now = SystemClock.elapsedRealtime();
        if (current < max && now - lastNotifyTimeMs < PROGRESS_NOTIFY_INTERVAL_MS) return;
        lastNotifyTimeMs = now;
        notification.setProgress(max, current, false);
        NotificationSettings.notify(getApplicationContext(), notId, notification.build());
    }

    private void postExecuteZip(boolean success, LocalGallery gallery, String localizedMessage, File file) {
        notification.setProgress(0, 0, false)
            .setContentTitle(success ? getApplicationContext().getString(R.string.created_zip) : getApplicationContext().getString(R.string.failed_zip));
        if (!success) {
            notification.setStyle(new NotificationCompat.BigTextStyle()
                .bigText(gallery.getTitle())
                .setSummaryText(localizedMessage));
        } else {
            createIntentOpen(file, false);
        }
        NotificationSettings.notify(getApplicationContext(), notId, notification.build());
    }

    private void createIntentOpen(File finalPath, boolean pdf) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW);
            Uri apkURI = FileProvider.getUriForFile(
                getApplicationContext(), getApplicationContext().getPackageName() + ".provider", finalPath);
            i.setDataAndType(apkURI, pdf ? "application/pdf" : "application/zip");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NO_HISTORY);
            List<ResolveInfo> resInfoList = getApplicationContext().getPackageManager().queryIntentActivities(i, PackageManager.MATCH_DEFAULT_ONLY);
            for (ResolveInfo resolveInfo : resInfoList) {
                String packageName = resolveInfo.activityInfo.packageName;
                getApplicationContext().grantUriPermission(packageName, apkURI, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            }
            notification.setContentIntent(PendingIntent.getActivity(getApplicationContext(), notId, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        } catch (IllegalArgumentException ignore) {
        }
    }

    private void preExecute(File file, boolean pdf) {
        lastNotifyTimeMs = SystemClock.elapsedRealtime();
        notification = new NotificationCompat.Builder(getApplicationContext(), pdf ? Global.CHANNEL_ID2 : Global.CHANNEL_ID3);
        notification.setSmallIcon(pdf ? R.drawable.ic_pdf : R.drawable.ic_archive)
            .setOnlyAlertOnce(true)
            .setContentText(pdf ? getApplicationContext().getString(R.string.parsing_pages) : file.getName())
            .setContentTitle(getApplicationContext().getString(pdf ? R.string.channel2_title : R.string.channel3_title))
            .setProgress(totalPage, 0, false)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS);
        if (pdf) {
            notification.setStyle(new NotificationCompat.BigTextStyle().bigText(file.getName()));
        }
        NotificationSettings.notify(getApplicationContext(), notId, notification.build());
    }

    private void mirrorToCustomExportTree(File sourceFile, String mimeType, String displayName) {
        Uri treeUri = Global.getCustomExportTreeUri(getApplicationContext());
        if (treeUri == null || sourceFile == null || !sourceFile.exists()) return;
        try {
            String docId = DocumentsContract.getTreeDocumentId(treeUri);
            Uri parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId);
            Uri destUri = DocumentsContract.createDocument(
                getApplicationContext().getContentResolver(),
                parentDocUri,
                mimeType,
                displayName
            );
            if (destUri == null) return;
            try (FileInputStream in = new FileInputStream(sourceFile);
                 OutputStream out = getApplicationContext().getContentResolver().openOutputStream(destUri)) {
                if (out == null) return;
                byte[] buf = new byte[IO_BUFFER_SIZE];
                int len;
                while ((len = in.read(buf)) != -1) {
                    out.write(buf, 0, len);
                }
                out.flush();
            }
        } catch (Exception e) {
            LogUtility.w("Failed mirroring export to custom SAF tree", e);
        }
    }

    private static final class CountingOutputStream extends OutputStream {
        private final OutputStream delegate;
        private long count;

        CountingOutputStream(OutputStream delegate) {
            this.delegate = delegate;
        }

        long position() {
            return count;
        }

        void writeAscii(String s) throws IOException {
            byte[] b = s.getBytes(StandardCharsets.US_ASCII);
            write(b, 0, b.length);
        }

        void writeBytes(String s) throws IOException {
            byte[] b = s.getBytes(StandardCharsets.ISO_8859_1);
            write(b, 0, b.length);
        }

        @Override
        public void write(int b) throws IOException {
            delegate.write(b);
            count++;
        }

        @Override
        public void write(@NonNull byte[] b, int off, int len) throws IOException {
            delegate.write(b, off, len);
            count += len;
        }

        @Override
        public void flush() throws IOException {
            delegate.flush();
        }

        @Override
        public void close() throws IOException {
            delegate.close();
        }
    }
}
