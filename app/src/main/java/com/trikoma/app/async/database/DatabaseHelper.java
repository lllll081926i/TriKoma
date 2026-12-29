package com.trikoma.app.async.database;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.graphics.Color;

import com.trikoma.app.R;
import com.trikoma.app.api.components.Tag;
import com.trikoma.app.api.enums.SpecialTagIds;
import com.trikoma.app.api.enums.TagStatus;
import com.trikoma.app.api.enums.TagType;
import com.trikoma.app.components.status.StatusManager;
import com.trikoma.app.settings.Database;
import com.trikoma.app.utility.LogUtility;

/**
 * TriKoma 统一本地数据库（WAL + NORMAL 同步 + 内存临时表 + 全表索引，零历史迁移包袱）。
 */
public class DatabaseHelper extends SQLiteOpenHelper {
    static final String DATABASE_NAME = "TriKoma.db";
    private static final int DATABASE_VERSION = 2;
    private final Context context;

    public DatabaseHelper(Context context1) {
        super(context1.getApplicationContext(), DATABASE_NAME, null, DATABASE_VERSION);
        this.context = context1.getApplicationContext();
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.enableWriteAheadLogging();
        db.setForeignKeyConstraintsEnabled(true);
        db.execSQL("PRAGMA synchronous=NORMAL");
        db.execSQL("PRAGMA temp_store=MEMORY");
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        createAllTables(db);
        createIndexes(db);
        createUnifiedIndexes(db);
        Database.setDatabase(db);
        insertLanguageTags();
        insertCategoryTags();
        insertDefaultStatus();
    }

    private void createIndexes(SQLiteDatabase db) {
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_tags_type_count_name ON Tags(type, count DESC, name ASC)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_tags_type_name ON Tags(type, name ASC)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_tags_status ON Tags(status) WHERE status != 0");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_tags_online ON Tags(online) WHERE online = 1");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_tags_name ON Tags(name)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_gallery_tags_tag ON GalleryTags(id_tag)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_statusmanga_name_time ON StatusManga(name, time DESC)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_favfolderitem_folder_added ON FavoriteFolderItem(folder_id, added_at DESC)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_history_time ON History(time DESC)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_favorite_time ON Favorite(time DESC)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_search_history_time ON SearchHistory(time DESC)");
    }

    private void createUnifiedIndexes(SQLiteDatabase db) {
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_uhistory_source_time ON UnifiedHistory(source_id, time DESC)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_uhistory_time ON UnifiedHistory(time DESC)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_uresume_source_gid_time ON UnifiedResume(source_id, gallery_id, updated_at DESC)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_ufav_source_time ON UnifiedFavorite(source_id, time DESC)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_udownload_source_time ON UnifiedDownload(source_id, updated_at DESC)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_udownload_time ON UnifiedDownload(updated_at DESC)");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_usearch_source_time ON UnifiedSearchHistory(source_id, time DESC)");
    }

    private void createUnifiedMultiSourceTables(SQLiteDatabase db) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS UnifiedHistory(" +
                "source_id TEXT NOT NULL, " +
                "gallery_id TEXT NOT NULL, " +
                "token TEXT NOT NULL DEFAULT '', " +
                "title TEXT NOT NULL DEFAULT '', " +
                "cover_url TEXT NOT NULL DEFAULT '', " +
                "subtitle TEXT NOT NULL DEFAULT '', " +
                "page_count INT NOT NULL DEFAULT 0, " +
                "last_chapter_id TEXT NOT NULL DEFAULT '', " +
                "time INT NOT NULL DEFAULT 0, " +
                "PRIMARY KEY(source_id, gallery_id))"
        );
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS UnifiedResume(" +
                "source_id TEXT NOT NULL, " +
                "gallery_id TEXT NOT NULL, " +
                "chapter_id TEXT NOT NULL DEFAULT '', " +
                "page_index INT NOT NULL DEFAULT 0, " +
                "updated_at INT NOT NULL DEFAULT 0, " +
                "PRIMARY KEY(source_id, gallery_id, chapter_id))"
        );
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS UnifiedFavorite(" +
                "source_id TEXT NOT NULL, " +
                "gallery_id TEXT NOT NULL, " +
                "token TEXT NOT NULL DEFAULT '', " +
                "title TEXT NOT NULL DEFAULT '', " +
                "cover_url TEXT NOT NULL DEFAULT '', " +
                "subtitle TEXT NOT NULL DEFAULT '', " +
                "page_count INT NOT NULL DEFAULT 0, " +
                "folder_id TEXT NOT NULL DEFAULT 'local', " +
                "fav_note TEXT NOT NULL DEFAULT '', " +
                "time INT NOT NULL DEFAULT 0, " +
                "PRIMARY KEY(source_id, gallery_id))"
        );
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS UnifiedDownload(" +
                "source_id TEXT NOT NULL, " +
                "gallery_id TEXT NOT NULL, " +
                "token TEXT NOT NULL DEFAULT '', " +
                "chapter_id TEXT NOT NULL DEFAULT '', " +
                "chapter_title TEXT NOT NULL DEFAULT '', " +
                "title TEXT NOT NULL DEFAULT '', " +
                "cover_url TEXT NOT NULL DEFAULT '', " +
                "dir_path TEXT NOT NULL DEFAULT '', " +
                "page_count INT NOT NULL DEFAULT 0, " +
                "downloaded_count INT NOT NULL DEFAULT 0, " +
                "status INT NOT NULL DEFAULT 0, " +
                "generation TEXT NOT NULL DEFAULT '', " +
                "updated_at INT NOT NULL DEFAULT 0, " +
                "PRIMARY KEY(source_id, gallery_id, chapter_id))"
        );
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS UnifiedSearchHistory(" +
                "source_id TEXT NOT NULL, " +
                "query TEXT NOT NULL, " +
                "time INT NOT NULL DEFAULT 0, " +
                "PRIMARY KEY(source_id, query))"
        );
    }

    private void createAllTables(SQLiteDatabase db) {
        db.execSQL(Queries.GalleryTable.CREATE_TABLE);
        db.execSQL(Queries.TagTable.CREATE_TABLE);
        db.execSQL(Queries.GalleryBridgeTable.CREATE_TABLE);
        db.execSQL(Queries.BookmarkTable.CREATE_TABLE);
        db.execSQL(Queries.DownloadTable.CREATE_TABLE);
        db.execSQL(Queries.HistoryTable.CREATE_TABLE);
        db.execSQL(Queries.FavoriteTable.CREATE_TABLE);
        db.execSQL(Queries.ResumeTable.CREATE_TABLE);
        db.execSQL(Queries.StatusTable.CREATE_TABLE);
        db.execSQL(Queries.StatusMangaTable.CREATE_TABLE);
        db.execSQL(Queries.FavoriteFolderTable.CREATE_FOLDER_TABLE);
        db.execSQL(Queries.FavoriteFolderTable.CREATE_ITEM_TABLE);
        db.execSQL(Queries.SearchHistoryTable.CREATE_TABLE);
        createUnifiedMultiSourceTables(db);
    }

    private void insertCategoryTags() {
        Tag[] types = {
            new Tag("doujinshi", 0, 33172, TagType.CATEGORY, TagStatus.DEFAULT),
            new Tag("manga", 0, 33173, TagType.CATEGORY, TagStatus.DEFAULT),
            new Tag("misc", 0, 97152, TagType.CATEGORY, TagStatus.DEFAULT),
            new Tag("western", 0, 34125, TagType.CATEGORY, TagStatus.DEFAULT),
            new Tag("non-h", 0, 34065, TagType.CATEGORY, TagStatus.DEFAULT),
            new Tag("artistcg", 0, 36320, TagType.CATEGORY, TagStatus.DEFAULT),
        };
        for (Tag t : types) Queries.TagTable.insert(t);
    }

    private void insertLanguageTags() {
        Tag[] languages = {
            new Tag("english", 0, SpecialTagIds.LANGUAGE_ENGLISH, TagType.LANGUAGE, TagStatus.DEFAULT),
            new Tag("japanese", 0, SpecialTagIds.LANGUAGE_JAPANESE, TagType.LANGUAGE, TagStatus.DEFAULT),
            new Tag("chinese", 0, SpecialTagIds.LANGUAGE_CHINESE, TagType.LANGUAGE, TagStatus.DEFAULT),
        };
        for (Tag t : languages) Queries.TagTable.insert(t);
    }

    private void insertDefaultStatus() {
        StatusManager.add(context.getString(R.string.default_status_1), Color.BLUE);
        StatusManager.add(context.getString(R.string.default_status_2), Color.GREEN);
        StatusManager.add(context.getString(R.string.default_status_3), Color.YELLOW);
        StatusManager.add(context.getString(R.string.default_status_4), Color.RED);
        StatusManager.add(context.getString(R.string.default_status_5), Color.GRAY);
        StatusManager.add(StatusManager.DEFAULT_STATUS, Color.BLACK);
    }

    private static boolean hasColumn(SQLiteDatabase db, String table, String column) {
        try (Cursor cursor = db.query(table, null, null, null, null, null, null, "0")) {
            return cursor.getColumnIndex(column) >= 0;
        }
    }

    static void upgradeDownloads(SQLiteDatabase db) {
        if (!hasColumn(db, "UnifiedDownload", "generation")) {
            db.execSQL("ALTER TABLE UnifiedDownload ADD COLUMN generation TEXT NOT NULL DEFAULT ''");
        }
        if (!hasColumn(db, "Downloads", "paused")) {
            db.execSQL("ALTER TABLE Downloads ADD COLUMN paused INTEGER NOT NULL DEFAULT 0");
            // 旧任务没有保存用户意图，仅将升级前已有的任务置为暂停。
            db.execSQL("UPDATE Downloads SET paused = 1");
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        createAllTables(db);
        if (oldVersion < 2) upgradeDownloads(db);
        Database.setDatabase(db);
        createIndexes(db);
        createUnifiedIndexes(db);
    }

    @Override
    public void onDowngrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        LogUtility.w("Downgrading database from " + oldVersion + " to " + newVersion);
        createAllTables(db);
        createIndexes(db);
        createUnifiedIndexes(db);
    }

    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        try {
            db.execSQL("PRAGMA journal_size_limit = 4194304");
        } catch (Throwable ignored) {
        }
        Database.setDatabase(db);
    }
}
