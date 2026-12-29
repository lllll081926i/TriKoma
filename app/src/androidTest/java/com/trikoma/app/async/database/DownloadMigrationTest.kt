package com.trikoma.app.async.database

import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DownloadMigrationTest {
    @Test
    fun onlyExistingTasksArePausedDuringMigration() {
        SQLiteDatabase.create(null as SQLiteDatabase.CursorFactory?).use { db ->
            db.execSQL("CREATE TABLE Downloads (id_gallery INTEGER PRIMARY KEY)")
            db.execSQL("CREATE TABLE UnifiedDownload (gallery_id TEXT PRIMARY KEY)")
            db.execSQL("INSERT INTO Downloads VALUES (1)")
            db.execSQL("INSERT INTO UnifiedDownload VALUES ('old')")
            DatabaseHelper.upgradeDownloads(db)
            db.execSQL("INSERT INTO Downloads (id_gallery) VALUES (2)")
            DatabaseHelper.upgradeDownloads(db)
            db.rawQuery("SELECT paused FROM Downloads ORDER BY id_gallery", null).use {
                it.moveToFirst()
                assertEquals(1, it.getInt(0))
                it.moveToNext()
                assertEquals(0, it.getInt(0))
            }
            db.rawQuery("SELECT generation FROM UnifiedDownload", null).use {
                it.moveToFirst()
                assertEquals("", it.getString(0))
            }
        }
    }
}
