package com.maxwai.nclientv3.settings;

import android.Manifest;
import android.app.Notification;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationManagerCompat;

import com.maxwai.nclientv3.R;
import com.maxwai.nclientv3.utility.LogUtility;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.atomic.AtomicInteger;

public class NotificationSettings {

    private static final Deque<Integer> notificationArray = new ArrayDeque<>();
    private static final Object LOCK = new Object();
    private static volatile NotificationSettings notificationSettings;
    private static final AtomicInteger notificationIdSeq = new AtomicInteger(999);
    private static volatile int maximumNotification = 25;
    private final NotificationManagerCompat notificationManager;

    private NotificationSettings(NotificationManagerCompat notificationManager) {
        this.notificationManager = notificationManager;
    }

    public static int getNotificationId() {
        return notificationIdSeq.getAndIncrement();
    }

    public static void initializeNotificationManager(Context context) {
        notificationSettings = new NotificationSettings(NotificationManagerCompat.from(context.getApplicationContext()));
        maximumNotification = context.getSharedPreferences("Settings", 0).getInt(context.getString(R.string.preference_key_maximum_notification), 25);
        trimArray();
    }

    private static NotificationSettings ensureManager(Context context) {
        NotificationSettings local = notificationSettings;
        if (local == null && context != null) {
            initializeNotificationManager(context);
            local = notificationSettings;
        }
        return local;
    }

    public static void notify(Context context, int notificationId, Notification notification) {
        if (maximumNotification == 0) return;
        NotificationSettings settings = ensureManager(context);
        if (settings == null) return;
        synchronized (LOCK) {
            notificationArray.remove(notificationId);
            notificationArray.addLast(notificationId);
            trimArrayLocked(settings);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            && ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        settings.notificationManager.notify(notificationId, notification);
    }

    public static void cancel(int notificationId) {
        NotificationSettings settings = notificationSettings;
        if (settings != null) {
            settings.notificationManager.cancel(notificationId);
        }
        synchronized (LOCK) {
            notificationArray.remove(notificationId);
        }
    }

    private static void trimArray() {
        NotificationSettings settings = notificationSettings;
        if (settings == null) return;
        synchronized (LOCK) {
            trimArrayLocked(settings);
        }
    }

    private static void trimArrayLocked(NotificationSettings settings) {
        while (notificationArray.size() > maximumNotification) {
            Integer first = notificationArray.pollFirst();
            if (first != null) {
                settings.notificationManager.cancel(first);
            }
        }
    }
}
