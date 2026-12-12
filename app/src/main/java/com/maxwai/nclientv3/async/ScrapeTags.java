package com.maxwai.nclientv3.async;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.JsonReader;

import androidx.annotation.NonNull;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.maxwai.nclientv3.api.components.Tag;
import com.maxwai.nclientv3.api.enums.TagStatus;
import com.maxwai.nclientv3.api.enums.TagType;
import com.maxwai.nclientv3.async.database.Queries;
import com.maxwai.nclientv3.settings.Global;
import com.maxwai.nclientv3.utility.LogUtility;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

public class ScrapeTags extends Worker {
    private static final String UNIQUE_WORK_NAME = "nclient_scrape_tags";
    private static final long DAYS_UNTIL_SCRAPE = 7L;
    private static final String DATA_FOLDER = "https://raw.githubusercontent.com/maxwai/NClientV3/main/data/";
    private static final String TAGS = DATA_FOLDER + "tags.json";
    private static final String VERSION = DATA_FOLDER + "tagsVersion";

    public ScrapeTags(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    public static void startWork(Context context) {
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(ScrapeTags.class).build();
        WorkManager.getInstance(context.getApplicationContext())
            .enqueueUniqueWork(UNIQUE_WORK_NAME, ExistingWorkPolicy.KEEP, request);
    }

    private int getNewVersionCode() throws IOException {
        try (Response x = Global.getClient(getApplicationContext()).newCall(new Request.Builder().url(VERSION).build()).execute()) {
            if (!x.isSuccessful()) return -1;
            ResponseBody body = x.body();
            if (body == null) return -1;
            try {
                return Integer.parseInt(body.string().trim());
            } catch (NumberFormatException e) {
                LogUtility.e("Unable to convert tagsVersion", e);
            }
        }
        return -1;
    }

    @NonNull
    @Override
    public Result doWork() {
        SharedPreferences preferences = getApplicationContext().getSharedPreferences("Settings", 0);
        long nowMs = System.currentTimeMillis();
        long lastMs = preferences.getLong("lastSync", 0L);
        int lastVersion = preferences.getInt("lastTagsVersion", -1);
        if (!enoughDayPassed(nowMs, lastMs)) {
            return Result.success();
        }

        LogUtility.d("Scraping tags");
        int newVersion;
        try {
            newVersion = getNewVersionCode();
            if (newVersion < 0) return Result.success();
            if (lastVersion > -1 && lastVersion >= newVersion) {
                preferences.edit().putLong("lastSync", nowMs).apply();
                return Result.success();
            }
            fetchTagsStreaming();
        } catch (IOException e) {
            LogUtility.w("Error updating Tags", e);
            return Result.failure();
        }
        LogUtility.d("End scraping");
        preferences.edit()
            .putLong("lastSync", nowMs)
            .putInt("lastTagsVersion", newVersion)
            .apply();
        return Result.success();
    }

    /**
     * Streams the 2.3MB tags.json via JsonReader (~16KB RAM instead of 40MB DOM)
     * and upserts in batches while preserving local status AND online blacklist flags.
     */
    private void fetchTagsStreaming() throws IOException {
        try (Response x = Global.getClient(getApplicationContext())
            .newCall(new Request.Builder().url(TAGS).build())
            .execute()) {
            if (!x.isSuccessful()) {
                throw new IOException("HTTP " + x.code() + " fetching tags.json");
            }
            ResponseBody body = x.body();
            if (body == null) return;
            final int batchSize = 2000;
            List<Tag> batch = new ArrayList<>(batchSize);
            try (JsonReader reader = new JsonReader(new BufferedReader(new InputStreamReader(body.byteStream(), StandardCharsets.UTF_8), 16384))) {
                reader.beginArray();
                while (reader.hasNext() && !isStopped()) {
                    reader.beginArray();
                    int id = reader.nextInt();
                    String name = reader.nextString();
                    int count = reader.nextInt();
                    int typeIdx = reader.nextInt();
                    while (reader.hasNext()) reader.skipValue();
                    reader.endArray();
                    TagType type = (typeIdx >= 0 && typeIdx < TagType.values.length) ? TagType.values[typeIdx] : TagType.UNKNOWN;
                    batch.add(new Tag(name, count, id, type, TagStatus.DEFAULT));
                    if (batch.size() >= batchSize) {
                        Queries.TagTable.upsertScrape(batch);
                        batch.clear();
                    }
                }
                reader.endArray();
            }
            if (!batch.isEmpty()) {
                Queries.TagTable.upsertScrape(batch);
                batch.clear();
            }
        }
    }

    private boolean enoughDayPassed(long nowMs, long lastMs) {
        if (lastMs <= 0L) return true;
        long days = TimeUnit.MILLISECONDS.toDays(Math.max(0L, nowMs - lastMs));
        return days >= DAYS_UNTIL_SCRAPE;
    }
}
