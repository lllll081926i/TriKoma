package com.trikoma.app.settings;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.trikoma.app.R;
import com.trikoma.app.api.components.Tag;
import com.trikoma.app.async.database.Queries;
import com.trikoma.app.loginapi.LoadTags;
import com.trikoma.app.loginapi.User;
import com.trikoma.app.utility.Utility;

import java.util.concurrent.atomic.AtomicBoolean;

import okhttp3.HttpUrl;

public class Login {
    public static HttpUrl BASE_HTTP_URL;
    private static volatile User user;
    private static volatile boolean accountTag;
    private static volatile Context appContext;
    private static volatile long tagGeneration = -1;
    private static final AtomicBoolean userFetchInFlight = new AtomicBoolean(false);

    public static void initLogin(@NonNull Context context) {
        appContext = context.getApplicationContext();
        reloadTagPreference(context);
        BASE_HTTP_URL = HttpUrl.get(Utility.getBaseUrl());
    }

    static void reloadTagPreference(Context context) {
        SharedPreferences preferences = context.getSharedPreferences("Settings", 0);
        accountTag = preferences.getBoolean(context.getString(R.string.preference_key_use_account_tag), false);
    }

    public static boolean useAccountTag() {
        return accountTag && hasAccountTags();
    }

    public static boolean hasAccountTags() {
        return isLogged() && tagGeneration == AuthStore.generation();
    }

    public static synchronized void replaceAccountTags(java.util.List<Tag> tags, long generation) {
        if (generation != AuthStore.generation() || !isLogged()) return;
        Queries.TagTable.replaceOnlineBlacklist(tags);
        tagGeneration = generation;
        AuthStateStore.notifyChanged();
    }

    public static void clearOnlineTags() {
        Queries.TagTable.removeAllBlacklisted();
    }

    public static void addOnlineTag(Tag tag) {
        Queries.TagTable.insert(tag);
        Queries.TagTable.updateBlacklistedTag(tag, true);
    }

    public static void removeOnlineTag(Tag tag) {
        Queries.TagTable.updateBlacklistedTag(tag, false);
    }

    public static boolean isLogged(@Nullable Context context) {
        Context authContext = context != null ? context.getApplicationContext() : appContext;
        if (authContext != null && AuthStore.hasValidApiKey(authContext)) {
            if (context != null && user == null && userFetchInFlight.compareAndSet(false, true)) {
                final Context appCtx = context.getApplicationContext();
                User.createUser(appCtx, loaded -> {
                    userFetchInFlight.set(false);
                    if (loaded != null) {
                        new LoadTags(appCtx).start();
                    }
                });
            }
            return true;
        }
        return false;
    }

    public static boolean isLogged() {
        return isLogged(null);
    }


    public static User getUser() {
        return user;
    }

    public static void updateUser(User user) {
        Login.user = user;
        AuthStateStore.notifyChanged();
    }

    public static boolean updateUserIfCurrent(User user, long generation) {
        synchronized (AuthStore.class) {
            if (generation != AuthStore.generation() || !isLogged()) return false;
            updateUser(user);
            return true;
        }
    }


    public static boolean isOnlineTags(Tag tag) {
        return hasAccountTags() && Queries.TagTable.isBlackListed(tag);
    }

}
