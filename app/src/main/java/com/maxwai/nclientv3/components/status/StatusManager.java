package com.maxwai.nclientv3.components.status;

import androidx.annotation.Nullable;

import com.maxwai.nclientv3.async.database.Queries;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class StatusManager {
    public static final String DEFAULT_STATUS = "None";
    private static final ConcurrentHashMap<String, Status> statusMap = new ConcurrentHashMap<>();
    private static final AtomicInteger changeVersion = new AtomicInteger(0);

    public static int getVersion() {
        return changeVersion.get();
    }

    public static Status getByName(String name) {
        return name == null ? null : statusMap.get(name);
    }

    /**
     * Populates the in-memory map when reading existing rows from SQLite (no redundant DB re-insert).
     */
    public static Status putLoaded(String name, int color) {
        Status status = new Status(color, name);
        statusMap.put(status.name, status);
        return status;
    }

    public static void clear() {
        statusMap.clear();
        changeVersion.incrementAndGet();
    }

    public static Status add(String name, int color) {
        return add(new Status(color, name));
    }

    static Status add(Status status) {
        Queries.StatusTable.insert(status);
        statusMap.put(status.name, status);
        changeVersion.incrementAndGet();
        return status;
    }

    public static void remove(Status status) {
        Queries.StatusTable.remove(status.name);
        statusMap.remove(status.name);
        changeVersion.incrementAndGet();
    }

    public static List<String> getNames() {
        List<String> st = new ArrayList<>(statusMap.keySet());
        st.sort(String::compareToIgnoreCase);
        st.remove(DEFAULT_STATUS);
        return st;
    }

    public static List<Status> toList() {
        ArrayList<Status> statuses = new ArrayList<>(statusMap.values());
        statuses.sort((o1, o2) -> o1.name.compareToIgnoreCase(o2.name));
        statuses.remove(getByName(DEFAULT_STATUS));
        return statuses;
    }

    public static Status updateStatus(@Nullable Status oldStatus, String newName, int newColor) {
        if (oldStatus == null)
            return add(newName, newColor);
        Status newStatus = new Status(newColor, newName);
        Queries.StatusTable.update(oldStatus, newStatus);
        statusMap.remove(oldStatus.name);
        statusMap.put(newStatus.name, newStatus);
        changeVersion.incrementAndGet();
        return newStatus;
    }
}
