package com.trikoma.app.settings;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.trikoma.app.async.database.DatabaseHelper;
import com.trikoma.app.async.database.Queries;
import com.trikoma.app.utility.LogUtility;

public class Database {
    private static final Object INIT_LOCK = new Object();
    private static volatile Context appContext;
    private static volatile SQLiteDatabase database;

    public static void setAppContext(@NonNull Context context) {
        appContext = context.getApplicationContext();
    }

    @Nullable
    public static SQLiteDatabase getDatabase() {
        return database;
    }

    @Nullable
    public static SQLiteDatabase ensureOpen() {
        SQLiteDatabase current = database;
        if (current != null && current.isOpen()) return current;
        Context ctx = appContext;
        if (ctx == null) return null;
        synchronized (INIT_LOCK) {
            current = database;
            if (current != null && current.isOpen()) return current;
            //noinspection resource
            new DatabaseHelper(ctx).getWritableDatabase();
            return database;
        }
    }

    public static void setDatabase(SQLiteDatabase database) {
        Database.database = database;
        LogUtility.d("SETTED database" + database);
        setDBForTables(database);
        Queries.StatusTable.initStatuses();
    }

    private static void setDBForTables(SQLiteDatabase database) {
        Queries.setDb(database);
    }

}
