package com.trikoma.app.utility;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;

import com.trikoma.app.R;
import com.trikoma.app.settings.Global;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class Utility {
    public static final Random RANDOM = new Random(System.nanoTime());
    public static final String ORIGINAL_URL = "nhentai.net";

    public static String getBaseUrl() {
        return "https://" + Utility.getHost() + "/";
    }

    public static String getApiBaseUrl() {
        return getBaseUrl() + "api/v2/";
    }

    public static String getHost() {
        return Global.getMirror();
    }

    public static void threadSleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LogUtility.d("Sleep interrupted", e);
        }
    }

    public static long writeStreamToFile(InputStream inputStream, File filePath) throws IOException {
        try (inputStream;
             FileOutputStream outputStream = new FileOutputStream(filePath)) {
            int read;
            long totalByte = 0;
            byte[] bytes = new byte[65536];
            while ((read = inputStream.read(bytes)) != -1) {
                outputStream.write(bytes, 0, read);
                totalByte += read;
            }
            outputStream.flush();
            return totalByte;
        }
    }

    public static boolean copyFile(@NonNull File source, @NonNull File dest) {
        if (!source.exists()) return false;
        File parent = dest.getParentFile();
        if (parent != null && !parent.exists()) {
            //noinspection ResultOfMethodCallIgnored
            parent.mkdirs();
        }
        try (InputStream in = new FileInputStream(source);
             FileOutputStream out = new FileOutputStream(dest)) {
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
            }
            out.flush();
            return true;
        } catch (IOException e) {
            LogUtility.e("Error copying file", e);
            return false;
        }
    }

    public static boolean sendImageFile(Context context, @NonNull File sourceFile, @NonNull String ext, @Nullable String text) {
        context = context.getApplicationContext();
        String safeExt = (ext.isEmpty() || ext.length() > 5) ? "jpg" : ext.toLowerCase(Locale.US);
        String mime;
        switch (safeExt) {
            case "png": mime = "image/png"; break;
            case "webp": mime = "image/webp"; break;
            case "gif": mime = "image/gif"; break;
            default: mime = "image/jpeg"; break;
        }
        try {
            File shareDir = new File(context.getCacheDir(), "share");
            //noinspection ResultOfMethodCallIgnored
            shareDir.mkdirs();
            File tempFile = File.createTempFile("toSend", "." + safeExt, shareDir);
            tempFile.deleteOnExit();
            if (!copyFile(sourceFile, tempFile)) return false;

            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            if (text != null) shareIntent.putExtra(Intent.EXTRA_TEXT, text);
            Uri x = FileProvider.getUriForFile(context, context.getPackageName() + ".provider", tempFile);
            shareIntent.putExtra(Intent.EXTRA_STREAM, x);
            shareIntent.setType(mime);
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            List<ResolveInfo> resInfoList = context.getPackageManager().queryIntentActivities(shareIntent, PackageManager.MATCH_DEFAULT_ONLY);
            for (ResolveInfo resolveInfo : resInfoList) {
                String packageName = resolveInfo.activityInfo.packageName;
                context.grantUriPermission(packageName, x, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            }
            shareIntent = Intent.createChooser(shareIntent, context.getString(R.string.share_with));
            shareIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(shareIntent);
            return true;
        } catch (IOException e) {
            LogUtility.e("Error sharing image file", e);
            return false;
        }
    }
}
