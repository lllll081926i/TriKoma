package com.maxwai.nclientv3.async.database.export;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.util.JsonReader;

import androidx.annotation.NonNull;

import com.maxwai.nclientv3.async.database.Queries;
import com.maxwai.nclientv3.components.status.StatusManager;
import com.maxwai.nclientv3.settings.Database;
import com.maxwai.nclientv3.utility.LogUtility;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class Importer {
    private static void importSharedPreferences(Context context, String sharedName, InputStream stream) throws IOException {
        JsonReader reader = new JsonReader(new InputStreamReader(stream));
        if (sharedName.contains("/")) {
            String[] names = sharedName.split("/");
            sharedName = names[names.length - 1];
        }
        SharedPreferences.Editor editor = context.getSharedPreferences(sharedName, 0).edit();
        reader.beginObject();
        while (reader.hasNext()) {
            String name = reader.nextName();
            reader.beginObject();
            Exporter.SharedType type = Exporter.SharedType.valueOf(reader.nextName());
            switch (type) {
                case STRING:
                    editor.putString(name, reader.nextString());
                    break;
                case INT:
                    editor.putInt(name, reader.nextInt());
                    break;
                case FLOAT:
                    editor.putFloat(name, (float) reader.nextDouble());
                    break;
                case LONG:
                    editor.putLong(name, reader.nextLong());
                    break;
                case BOOLEAN:
                    editor.putBoolean(name, reader.nextBoolean());
                    break;
                case STRING_SET:
                    Set<String> strings = new HashSet<>();
                    reader.beginArray();
                    while (reader.hasNext())
                        strings.add(reader.nextString());
                    reader.endArray();
                    editor.putStringSet(name, strings);
                    break;
            }
            reader.endObject();
        }
        editor.apply();
    }

    private static boolean isAllowedTable(String tableName) {
        for (String schema : Exporter.SCHEMAS) {
            if (schema.equals(tableName)) return true;
        }
        return false;
    }

    private static void importDB(InputStream stream) throws IOException {
        SQLiteDatabase db = Database.getDatabase();
        if (db == null)
            throw new IOException("Can't import Database, don't have database connection yet");
        // Temporarily disable FK checks during bulk restore so table order in backup ZIP never fails on RESTRICT/CASCADE.
        db.setForeignKeyConstraintsEnabled(false);
        db.beginTransactionNonExclusive();
        try {
            JsonReader reader = new JsonReader(new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8), 32768));
            reader.beginObject();
            while (reader.hasNext()) {
                String tableName = reader.nextName();
                if (!isAllowedTable(tableName)) {
                    reader.skipValue();
                    continue;
                }
                db.delete(tableName, null, null);
                reader.beginArray();
                while (reader.hasNext()) {
                    reader.beginObject();
                    ContentValues values = new ContentValues();
                    while (reader.hasNext()) {
                        String fieldName = reader.nextName();
                        switch (reader.peek()) {
                            case NULL:
                                values.putNull(fieldName);
                                reader.nextNull();
                                break;
                            case NUMBER:
                                String rawNum = reader.nextString();
                                if (rawNum.contains(".") || rawNum.contains("e") || rawNum.contains("E")) {
                                    values.put(fieldName, Double.parseDouble(rawNum));
                                } else {
                                    values.put(fieldName, Long.parseLong(rawNum));
                                }
                                break;
                            case STRING:
                                values.put(fieldName, reader.nextString());
                                break;
                            default:
                                reader.skipValue();
                                break;
                        }
                    }
                    db.insertWithOnConflict(tableName, null, values, SQLiteDatabase.CONFLICT_REPLACE);
                    reader.endObject();
                }
                reader.endArray();
            }

            reader.endObject();
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
            db.setForeignKeyConstraintsEnabled(true);
        }
        StatusManager.clear();
        Queries.StatusTable.initStatuses();
    }

    public static void importData(@NonNull Context context, Uri selectedFile) throws IOException {
        InputStream stream = context.getContentResolver().openInputStream(selectedFile);
        if (stream == null) throw new IOException("Unable to open backup stream");
        try (ZipInputStream inputStream = new ZipInputStream(stream)) {
            ZipEntry entry;
            while ((entry = inputStream.getNextEntry()) != null) {
                String name = entry.getName();
                if (name == null || name.contains("..")) {
                    inputStream.closeEntry();
                    continue;
                }
                LogUtility.d("Importing: " + name);
                if (Exporter.DB_ZIP_FILE.equals(name)) {
                    importDB(inputStream);
                } else if (name.endsWith(".json") && name.length() > 5) {
                    String shared = name.substring(0, name.length() - 5);
                    importSharedPreferences(context, shared, inputStream);
                }
                inputStream.closeEntry();
            }
        }
    }
}
