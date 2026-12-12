package com.maxwai.nclientv3.loginapi;

import android.content.Context;
import android.util.JsonReader;
import android.util.JsonToken;

import androidx.annotation.NonNull;

import com.maxwai.nclientv3.api.InspectorV3;
import com.maxwai.nclientv3.api.components.Tag;
import com.maxwai.nclientv3.api.enums.TagType;
import com.maxwai.nclientv3.async.database.Queries;
import com.maxwai.nclientv3.settings.Global;
import com.maxwai.nclientv3.settings.Login;
import com.maxwai.nclientv3.utility.LogUtility;
import com.maxwai.nclientv3.utility.Utility;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import okhttp3.Request;
import okhttp3.Response;

public class LoadTags implements Runnable {
    @NonNull
    private final Context context;

    public LoadTags(@NonNull Context context) {
        this.context = context.getApplicationContext();
    }

    public void start() {
        InspectorV3.INSPECTOR_EXECUTOR.execute(this);
    }

    private List<Tag> readTags(JsonReader jr) throws IOException {
        List<Tag> collected = new ArrayList<>();
        jr.beginObject();
        while (jr.peek() != JsonToken.END_OBJECT) {
            if (jr.nextName().equals("tags")) {
                jr.beginArray();
                while (jr.peek() != JsonToken.END_ARRAY) {
                    Tag tt = new Tag(jr);
                    if (tt.getType() != TagType.LANGUAGE && tt.getType() != TagType.CATEGORY) {
                        collected.add(tt);
                    }
                }
                jr.endArray();
            } else {
                jr.skipValue();
            }
        }
        jr.endObject();
        return collected;
    }

    @Override
    public void run() {
        if (Login.getUser() == null) return;
        String url = Utility.getApiBaseUrl() + "blacklist";
        LogUtility.d(url);
        try (Response response = Global.getClient(context).newCall(new Request.Builder().url(url).build()).execute()) {
            if (!response.isSuccessful() || response.body() == null) return;
            JsonReader json = new JsonReader(response.body().charStream());
            List<Tag> tags = readTags(json);
            Queries.TagTable.replaceOnlineBlacklist(tags);
        } catch (IOException | RuntimeException e) {
            LogUtility.e("Error getting blacklisted Tags from website", e);
        }
    }
}
