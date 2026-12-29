package com.trikoma.app.async.database;

import android.annotation.SuppressLint;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteStatement;
import android.net.Uri;
import android.util.SparseArray;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.trikoma.app.api.InspectorV3;
import com.trikoma.app.api.SimpleGallery;
import com.trikoma.app.api.components.Gallery;
import com.trikoma.app.api.components.GalleryData;
import com.trikoma.app.api.components.GenericGallery;
import com.trikoma.app.api.components.Tag;
import com.trikoma.app.api.components.TagList;
import com.trikoma.app.api.enums.ApiRequestType;
import com.trikoma.app.api.enums.Language;
import com.trikoma.app.api.enums.TagStatus;
import com.trikoma.app.api.enums.TagType;
import com.trikoma.app.api.enums.TitleType;
import com.trikoma.app.async.downloader.GalleryDownloaderManager;
import com.trikoma.app.async.downloader.GalleryDownloaderV2;
import com.trikoma.app.components.classes.Bookmark;
import com.trikoma.app.components.status.Status;
import com.trikoma.app.components.status.StatusManager;
import com.trikoma.app.settings.Global;
import com.trikoma.app.settings.TagV2;
import com.trikoma.app.utility.LogUtility;

import org.json.JSONException;

import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@SuppressLint("Range")
public class Queries {

    static volatile SQLiteDatabase db;

    public static void setDb(SQLiteDatabase database) {
        db = database;
    }

    @Nullable
    private static SQLiteDatabase activeDb() {
        SQLiteDatabase current = db;
        if (current != null && current.isOpen()) return current;
        current = com.trikoma.app.settings.Database.ensureOpen();
        return (current != null && current.isOpen()) ? current : null;
    }

    public static int getColumnFromName(Cursor cursor, String name) {
        return cursor.getColumnIndex(name);
    }

    /**
     * @noinspection unused
     */
    public static class DebugDatabase {
        private static void dumpTable(String name, FileWriter sb) throws IOException {

            String query = "SELECT * FROM " + name;
            sb.write("DUMPING: ");
            sb.write(name);
            try (Cursor c = db.rawQuery(query, null)) {
                sb.write(" count: ");
                sb.write("" + c.getCount());
                sb.write(": ");
                if (c.moveToFirst()) {
                    do {
                        sb.write(DatabaseUtils.dumpCurrentRowToString(c));
                    } while (c.moveToNext());
                }
            }
            sb.append("END DUMPING\n");
        }
    }

    /**
     * Table with information about the galleries
     */
    public static class GalleryTable {
        public static final String TABLE_NAME = "Gallery";
        public static final String DROP_TABLE = "DROP TABLE IF EXISTS " + TABLE_NAME;
        public static final String IDGALLERY = "idGallery";
        public static final String TITLE_ENG = "title_eng";
        public static final String TITLE_JP = "title_jp";
        public static final String TITLE_PRETTY = "title_pretty";
        public static final String FAVORITE_COUNT = "favorite_count";
        public static final String MEDIAID = "mediaId";
        public static final String FAVORITE = "favorite";
        public static final String PAGES = "pages";
        public static final String UPLOAD = "upload";
        public static final String MAX_WIDTH = "maxW";
        public static final String MAX_HEIGHT = "maxH";
        public static final String MIN_WIDTH = "minW";
        public static final String MIN_HEIGHT = "minH";
        static final String CREATE_TABLE = "CREATE TABLE IF NOT EXISTS `Gallery` ( " +
            "`idGallery`      INT               NOT NULL PRIMARY KEY , " +
            "`title_eng`      TINYTEXT          NOT NULL, " +
            "`title_jp`       TINYTEXT          NOT NULL, " +
            "`title_pretty`   TINYTEXT          NOT NULL, " +
            "`favorite_count` INT               NOT NULL, " +
            "`mediaId`        INT               NOT NULL, " +
            "`pages`          TEXT              NOT NULL," +
            "`upload`         UNSIGNED BIG INT  NOT NULL," +//Date
            "`maxW`           INT               NOT NULL," +
            "`maxH`           INT               NOT NULL," +
            "`minW`           INT               NOT NULL," +
            "`minH`           INT               NOT NULL" +
            ");";

        public static void clearGalleries() {
            if (db == null || !db.isOpen()) return;
            db.beginTransactionNonExclusive();
            try {
                db.delete(GalleryTable.TABLE_NAME, String.format(Locale.US,
                        "%s NOT IN (SELECT %s FROM %s) AND " +
                            "%s NOT IN (SELECT %s FROM %s) AND " +
                            "%s NOT IN (SELECT %s FROM %s)",
                        GalleryTable.IDGALLERY, DownloadTable.ID_GALLERY, DownloadTable.TABLE_NAME,
                        GalleryTable.IDGALLERY, FavoriteTable.ID_GALLERY, FavoriteTable.TABLE_NAME,
                        GalleryTable.IDGALLERY, StatusMangaTable.GALLERY, StatusMangaTable.TABLE_NAME)
                    , null);
                db.delete(GalleryBridgeTable.TABLE_NAME, String.format(Locale.US,
                        "%s NOT IN (SELECT %s FROM %s)",
                        GalleryBridgeTable.ID_GALLERY, GalleryTable.IDGALLERY, GalleryTable.TABLE_NAME)
                    , null);
                db.delete(FavoriteTable.TABLE_NAME, String.format(Locale.US,
                        "%s NOT IN (SELECT %s FROM %s)",
                        FavoriteTable.ID_GALLERY, GalleryTable.IDGALLERY, GalleryTable.TABLE_NAME)
                    , null);
                db.delete(DownloadTable.TABLE_NAME, String.format(Locale.US,
                        "%s NOT IN (SELECT %s FROM %s)",
                        DownloadTable.ID_GALLERY, GalleryTable.IDGALLERY, GalleryTable.TABLE_NAME)
                    , null);
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        }

        /**
         * Retrieve gallery using the id
         *
         * @param id id of the gallery to retrieve
         */
        public static Gallery galleryFromId(Context context, int id) {
            try (Cursor cursor = db.query(true, TABLE_NAME, null, IDGALLERY + "=?", new String[]{"" + id}, null, null, null, null)) {
                Gallery g = null;
                if (cursor.moveToFirst()) {
                    g = cursorToGallery(context, cursor);
                }
                return g;
            }
        }

        /**
         * Retrieve all galleries inside the DB
         */
        public static List<Gallery> getAllGalleries(Context context) {
            String query = "SELECT * FROM " + TABLE_NAME;
            try (Cursor cursor = db.rawQuery(query, null)) {
                List<Gallery> galleries = new ArrayList<>(cursor.getCount());
                if (cursor.moveToFirst()) {
                    do {
                        galleries.add(cursorToGallery(context, cursor));
                    } while (cursor.moveToNext());
                }
                return galleries;
            }
        }

        public static void insert(GenericGallery gallery) {
            if (db == null || !db.isOpen() || gallery == null) return;
            ContentValues values = new ContentValues(12);
            GalleryData data = gallery.getGalleryData();
            values.put(IDGALLERY, gallery.getId());
            values.put(TITLE_ENG, data.getTitle(TitleType.ENGLISH));
            values.put(TITLE_JP, data.getTitle(TitleType.JAPANESE));
            values.put(TITLE_PRETTY, data.getTitle(TitleType.PRETTY));
            values.put(FAVORITE_COUNT, data.getFavoriteCount());
            values.put(MEDIAID, data.getMediaId());
            values.put(PAGES, data.createPagePath());
            values.put(UPLOAD, data.getUploadDate().getTime());
            values.put(MAX_WIDTH, gallery.getMaxSize().getWidth());
            values.put(MAX_HEIGHT, gallery.getMaxSize().getHeight());
            values.put(MIN_WIDTH, gallery.getMinSize().getWidth());
            values.put(MIN_HEIGHT, gallery.getMinSize().getHeight());
            db.beginTransactionNonExclusive();
            try {
                // 严禁使用 CONFLICT_REPLACE：外键 ON DELETE CASCADE 会静默清空 Favorite/StatusManga/Downloads！
                long rowId = db.insertWithOnConflict(TABLE_NAME, null, values, SQLiteDatabase.CONFLICT_IGNORE);
                if (rowId == -1L && gallery instanceof Gallery) {
                    values.remove(IDGALLERY);
                    db.update(TABLE_NAME, values, IDGALLERY + "=?", new String[]{String.valueOf(gallery.getId())});
                }
                TagTable.insertTagsForGallery(data);
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        }

        /**
         * Convert a cursor pointing to galleries to a list of galleries using 1 batched tag query (eliminates N+1).
         */
        public static List<Gallery> cursorToList(Context context, Cursor cursor) {
            int count = cursor.getCount();
            List<Gallery> galleries = new ArrayList<>(count);
            if (count == 0 || !cursor.moveToFirst()) return galleries;
            int idIdx = cursor.getColumnIndex(IDGALLERY);
            List<Integer> ids = new ArrayList<>(count);
            do {
                ids.add(cursor.getInt(idIdx));
            } while (cursor.moveToNext());

            SparseArray<TagList> tagLists = GalleryBridgeTable.getTagsForGalleries(ids);
            if (cursor.moveToFirst()) {
                do {
                    int gid = cursor.getInt(idIdx);
                    TagList tl = tagLists.get(gid);
                    galleries.add(new Gallery(context, cursor, tl != null ? tl : new TagList()));
                } while (cursor.moveToNext());
            }
            return galleries;
        }


        public static void delete(int id) {
            if (db == null || !db.isOpen()) return;
            db.beginTransactionNonExclusive();
            try {
                db.delete(TABLE_NAME, IDGALLERY + "=?", new String[]{"" + id});
                GalleryBridgeTable.deleteGallery(id);
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        }


        /**
         * Convert a row of a cursor to a {@link Gallery}
         */
        public static Gallery cursorToGallery(Context context, Cursor cursor) {
            return new Gallery(context, cursor, GalleryBridgeTable.getTagsForGallery(cursor.getInt(getColumnFromName(cursor, IDGALLERY))));
        }

        /**
         * Insert max and min size of a certain {@link Gallery}
         */
        public static void updateSizes(@Nullable Gallery gallery) {
            if (gallery == null) return;
            ContentValues values = new ContentValues(4);
            values.put(MAX_WIDTH, gallery.getMaxSize().getWidth());
            values.put(MAX_HEIGHT, gallery.getMaxSize().getHeight());
            values.put(MIN_WIDTH, gallery.getMinSize().getWidth());
            values.put(MIN_HEIGHT, gallery.getMinSize().getHeight());
            db.updateWithOnConflict("Gallery", values, IDGALLERY + "=?", new String[]{"" + gallery.getId()}, SQLiteDatabase.CONFLICT_IGNORE);
        }


    }

    public static class TagTable {
        public static final String TABLE_NAME = "Tags";
        /**
         * @noinspection unused
         */
        public static final String DROP_TABLE = "DROP TABLE IF EXISTS " + TABLE_NAME;
        static final String CREATE_TABLE = "CREATE TABLE IF NOT EXISTS `Tags` (" +
            " `idTag` INT  NOT NULL PRIMARY KEY," +
            " `name` TEXT NOT NULL , " +
            "`type` TINYINT(1) NOT NULL , " +
            "`count` INT NOT NULL," +
            "`status` TINYINT(1) NOT NULL," +
            "`online` TINYINT(1) NOT NULL DEFAULT 0);";

        static final String IDTAG = "idTag";
        static final String NAME = "name";
        static final String TYPE = "type";
        static final String COUNT = "count";
        static final String STATUS = "status";
        static final String ONLINE = "online";

        /**
         * Convert a {@link Cursor} row to a {@link Tag}
         */
        public static Tag cursorToTag(Cursor cursor) {
            return new Tag(
                cursor.getString(cursor.getColumnIndex(NAME)),
                cursor.getInt(cursor.getColumnIndex(COUNT)),
                cursor.getInt(cursor.getColumnIndex(IDTAG)),
                TagType.values[cursor.getInt(cursor.getColumnIndex(TYPE))],
                TagStatus.values()[cursor.getInt(cursor.getColumnIndex(STATUS))]
            );
        }

        /**
         * Fetch all rows inside a {@link Cursor} and convert them into a {@link Tag}
         * The {@link Cursor} passed as parameter is closed
         */
        private static List<Tag> getTagsFromCursor(Cursor cursor) {
            try (cursor) {
                List<Tag> tags = new ArrayList<>(cursor.getCount());
                if (cursor.moveToFirst()) {
                    int nameIdx = cursor.getColumnIndex(NAME);
                    int countIdx = cursor.getColumnIndex(COUNT);
                    int idIdx = cursor.getColumnIndex(IDTAG);
                    int typeIdx = cursor.getColumnIndex(TYPE);
                    int statusIdx = cursor.getColumnIndex(STATUS);
                    TagStatus[] statuses = TagStatus.values();
                    do {
                        tags.add(new Tag(
                            cursor.getString(nameIdx),
                            cursor.getInt(countIdx),
                            cursor.getInt(idIdx),
                            TagType.values[cursor.getInt(typeIdx)],
                            statuses[cursor.getInt(statusIdx)]
                        ));
                    } while (cursor.moveToNext());
                }
                return tags;
            }
        }

        /**
         * Paginated tag filter query (LIMIT/OFFSET + SQL-side count filter) to avoid materializing 40k+ rows in RAM.
         */
        public static List<Tag> getFilterPage(@NonNull String query, @Nullable TagType type, boolean online, boolean sortByName, int limit, int offset) {
            StringBuilder sql = new StringBuilder("SELECT * FROM ").append(TABLE_NAME).append(" WHERE ");
            sql.append(COUNT).append(">=? ");
            if (!query.isEmpty())
                sql.append("AND ").append(NAME).append(" LIKE ? ");
            if (type != null)
                sql.append("AND ").append(TYPE).append("=? ");
            if (online)
                sql.append("AND ").append(ONLINE).append("=1 ");
            if (!online && type == null)
                sql.append("AND ").append(STATUS).append("!=0 ");

            sql.append("ORDER BY ");
            if (!sortByName) sql.append(COUNT).append(" DESC,");
            sql.append(NAME).append(" ASC LIMIT ? OFFSET ?");

            ArrayList<String> list = new ArrayList<>(5);
            list.add(String.valueOf(TagV2.getMinCount()));
            if (!query.isEmpty()) list.add('%' + query + '%');
            if (type != null) list.add(String.valueOf(type.getId()));
            list.add(String.valueOf(limit));
            list.add(String.valueOf(offset));
            return getTagsFromCursor(db.rawQuery(sql.toString(), list.toArray(new String[0])));
        }

        /**
         * Return a cursor which points to a list of {@link Tag} which have certain properties
         *
         * @param query      Retrieve only tags which contains a certain string
         * @param type       If not null only tags which are of a specific {@link TagType}
         * @param online     Retrieve only tags which have been blacklisted from the main site
         * @param sortByName sort by name or by count
         */
        public static Cursor getFilterCursor(@NonNull String query, TagType type, boolean online, boolean sortByName) {
            return getFilterCursor(query, type, online, sortByName, -1);
        }

        @Nullable
        public static Cursor getFilterCursor(@NonNull String query, TagType type, boolean online, boolean sortByName, int limit) {
            SQLiteDatabase database = activeDb();
            if (database == null) return null;
            //create query
            StringBuilder sql = new StringBuilder("SELECT * FROM ").append(TABLE_NAME);
            sql.append(" WHERE ");
            sql.append(COUNT).append(">=? ");                                        //min tag count
            if (!query.isEmpty())
                sql.append("AND ").append(NAME).append(" LIKE ? ");  //query if is used
            if (type != null)
                sql.append("AND ").append(TYPE).append("=? ");            //type if is used
            if (online)
                sql.append("AND ").append(ONLINE).append("=1 ");              //retrieve only online tags
            if (!online && type == null)
                sql.append("AND ").append(STATUS).append("!=0 ");//retrieve only used tags

            sql.append("ORDER BY ");                                                 //sort first by name if provided, the for count
            if (!sortByName) sql.append(COUNT).append(" DESC,");
            sql.append(NAME).append(" ASC");
            if (limit > 0) {
                sql.append(" LIMIT ").append(limit);
            }

            //create parameter list
            ArrayList<String> list = new ArrayList<>(3);
            list.add("" + TagV2.getMinCount());               //minium tags (always provided)
            if (!query.isEmpty()) list.add('%' + query + '%');    //query
            if (type != null) list.add("" + type.getId());      //type of the tag
            return database.rawQuery(sql.toString(), list.toArray(new String[0]));
        }

        /**
         * Returns a List of all tags of a specific type and which have a min count
         *
         * @param type The type to fetch
         */
        public static List<Tag> getAllTagOfType(TagType type) {
            SQLiteDatabase database = activeDb();
            if (database == null || type == null) return new ArrayList<>();
            String query = "SELECT * FROM " + TABLE_NAME + " WHERE " + TYPE + " = ? AND " + COUNT + " >= ?";
            return getTagsFromCursor(database.rawQuery(query, new String[]{"" + type.getId(), "" + TagV2.getMinCount()}));
        }

        /**
         * Returns a List of all tags of a specific type
         *
         * @param type The type to fetch
         */
        public static List<Tag> getTrueAllType(TagType type) {
            SQLiteDatabase database = activeDb();
            if (database == null || type == null) return new ArrayList<>();
            String query = "SELECT * FROM " + TABLE_NAME + " WHERE " + TYPE + " = ?";
            return getTagsFromCursor(database.rawQuery(query, new String[]{"" + type.getId()}));
        }

        /**
         * Returns a List of all tags of a specific status.
         * Uses literal `status != 0` when querying ACCEPTED/AVOIDED so SQLite partial index `idx_tags_status` hits 100%.
         */
        public static List<Tag> getAllStatus(TagStatus status) {
            SQLiteDatabase database = activeDb();
            if (database == null || status == null) return new ArrayList<>();
            int ord = status.ordinal();
            String query = (ord != 0)
                ? "SELECT * FROM " + TABLE_NAME + " WHERE " + STATUS + " != 0 AND " + STATUS + " = " + ord
                : "SELECT * FROM " + TABLE_NAME + " WHERE " + STATUS + " = 0";
            return getTagsFromCursor(database.rawQuery(query, null));
        }

        /**
         * Returns a List of all tags which are AVOIDED or ACCEPTED (hits partial index `idx_tags_status`).
         */
        public static List<Tag> getAllFiltered() {
            SQLiteDatabase database = activeDb();
            if (database == null) return new ArrayList<>();
            String query = "SELECT * FROM " + TABLE_NAME + " WHERE " + STATUS + " != 0";
            return getTagsFromCursor(database.rawQuery(query, null));
        }

        /**
         * Returns a List of all tags which are AVOIDED or ACCEPTED of a specific type (hits partial index `idx_tags_status`).
         */
        public static List<Tag> getAllFilteredByType(TagType type) {
            SQLiteDatabase database = activeDb();
            if (database == null || type == null) return new ArrayList<>();
            String query = "SELECT * FROM " + TABLE_NAME + " WHERE " + STATUS + " != 0 AND " + TYPE + " = ?";
            return getTagsFromCursor(database.rawQuery(query, new String[]{"" + type.getId()}));
        }

        /**
         * Counts preferred/avoided tags via partial index without allocating Tag objects.
         */
        public static int countPreferred(boolean includeAvoided) {
            SQLiteDatabase database = activeDb();
            if (database == null) return 0;
            String query = includeAvoided
                ? "SELECT COUNT(*) FROM " + TABLE_NAME + " WHERE " + STATUS + " != 0"
                : "SELECT COUNT(*) FROM " + TABLE_NAME + " WHERE " + STATUS + " != 0 AND " + STATUS + " = " + TagStatus.ACCEPTED.ordinal();
            try (Cursor c = database.rawQuery(query, null)) {
                return c.moveToFirst() ? c.getInt(0) : 0;
            }
        }

        /**
         * Returns a List of all tags which have been blacklisted from the site
         */
        public static List<Tag> getAllOnlineBlacklisted() {
            SQLiteDatabase database = activeDb();
            if (database == null) return new ArrayList<>();
            String query = "SELECT * FROM " + TABLE_NAME + " WHERE " + ONLINE + " = 1";
            List<Tag> t = getTagsFromCursor(database.rawQuery(query, null));
            for (Tag t1 : t) t1.setStatus(TagStatus.AVOIDED);
            return t;
        }

        /**
         * Returns true if the tag has been blacklisted form the main site
         */
        public static boolean isBlackListed(Tag tag) {
            SQLiteDatabase database = activeDb();
            if (database == null || tag == null) return false;
            String query = "SELECT " + IDTAG + " FROM " + TABLE_NAME + " WHERE " + IDTAG + "=? AND " + ONLINE + "=1";
            try (Cursor c = database.rawQuery(query, new String[]{"" + tag.getId()})) {
                return c.moveToFirst();
            }
        }

        /**
         * Returns the tag which has a specific if, null if it does not exists
         */
        @Nullable
        public static Tag getTagById(int id) {
            SQLiteDatabase database = activeDb();
            if (database == null) return null;
            String query = "SELECT * FROM " + TABLE_NAME + " WHERE " + IDTAG + " = ?";
            try (Cursor c = database.rawQuery(query, new String[]{"" + id})) {
                Tag t = null;
                if (c.moveToFirst()) t = cursorToTag(c);
                return t;
            }
        }

        public static void updateStatus(int id, TagStatus status) {
            SQLiteDatabase database = activeDb();
            if (database == null || status == null) return;
            ContentValues values = new ContentValues(1);
            values.put(STATUS, status.ordinal());
            database.updateWithOnConflict(TABLE_NAME, values, IDTAG + "=?", new String[]{"" + id}, SQLiteDatabase.CONFLICT_IGNORE);
        }

        /**
         * Update status and count of a specific tag in a single transaction.
         */
        public static int updateTag(Tag tag) {
            SQLiteDatabase database = activeDb();
            if (database == null || tag == null) return 0;
            database.beginTransactionNonExclusive();
            try {
                insert(tag);
                ContentValues values = new ContentValues(2);
                values.put(STATUS, tag.getStatus().ordinal());
                values.put(COUNT, tag.getCount());
                int updated = database.updateWithOnConflict(TABLE_NAME, values, IDTAG + "=?", new String[]{"" + tag.getId()}, SQLiteDatabase.CONFLICT_IGNORE);
                database.setTransactionSuccessful();
                return updated;
            } finally {
                database.endTransaction();
            }
        }

        public static void insert(Tag tag, boolean replace) {
            SQLiteDatabase database = activeDb();
            if (database == null || tag == null || tag.getType() == null) return;
            ContentValues values = new ContentValues(5);
            values.put(IDTAG, tag.getId());
            values.put(NAME, tag.getName());
            values.put(TYPE, tag.getType().getId());
            values.put(COUNT, tag.getCount());
            values.put(STATUS, tag.getStatus().ordinal());

            database.insertWithOnConflict(TABLE_NAME, null, values, replace ? SQLiteDatabase.CONFLICT_REPLACE : SQLiteDatabase.CONFLICT_IGNORE);
        }

        public static void insert(Tag tag) {
            insert(tag, false);
        }

        public static void insertAll(@NonNull Collection<Tag> tags) {
            if (tags.isEmpty() || db == null || !db.isOpen()) return;
            db.beginTransactionNonExclusive();
            try (SQLiteStatement stmt = db.compileStatement(
                "INSERT OR IGNORE INTO " + TABLE_NAME + " (" + IDTAG + "," + NAME + "," + TYPE + "," + COUNT + "," + STATUS + ") VALUES (?,?,?,?,?)")) {
                for (Tag tag : tags) {
                    if (tag == null || tag.getType() == null) continue;
                    stmt.clearBindings();
                    stmt.bindLong(1, tag.getId());
                    stmt.bindString(2, tag.getName());
                    stmt.bindLong(3, tag.getType().getId());
                    stmt.bindLong(4, tag.getCount());
                    stmt.bindLong(5, tag.getStatus().ordinal());
                    stmt.executeInsert();
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        }

        /**
         * Upserts scraped tags while preserving user-set `status` AND online blacklist flag `online`.
         * Compatible with SQLite < 3.24 (Android 8/9/10 API 26-29) by using prepared UPDATE + INSERT OR IGNORE.
         */
        public static void upsertScrape(@NonNull List<Tag> tags) {
            if (tags.isEmpty() || db == null || !db.isOpen()) return;
            db.beginTransactionNonExclusive();
            try (SQLiteStatement updateStmt = db.compileStatement(
                     "UPDATE " + TABLE_NAME + " SET " + NAME + "=?," + COUNT + "=?," + TYPE + "=? WHERE " + IDTAG + "=?");
                 SQLiteStatement insertStmt = db.compileStatement(
                     "INSERT OR IGNORE INTO " + TABLE_NAME + " (" + IDTAG + "," + NAME + "," + TYPE + "," + COUNT + "," + STATUS + ") VALUES (?,?,?,?,?)")) {
                for (Tag tag : tags) {
                    if (tag == null || tag.getType() == null) continue;
                    updateStmt.clearBindings();
                    updateStmt.bindString(1, tag.getName());
                    updateStmt.bindLong(2, tag.getCount());
                    updateStmt.bindLong(3, tag.getType().getId());
                    updateStmt.bindLong(4, tag.getId());
                    int rows = updateStmt.executeUpdateDelete();
                    if (rows == 0) {
                        insertStmt.clearBindings();
                        insertStmt.bindLong(1, tag.getId());
                        insertStmt.bindString(2, tag.getName());
                        insertStmt.bindLong(3, tag.getType().getId());
                        insertStmt.bindLong(4, tag.getCount());
                        insertStmt.bindLong(5, tag.getStatus().ordinal());
                        insertStmt.executeInsert();
                    }
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        }

        @NonNull
        public static SparseArray<Tag> getTagMapByIds(@NonNull Collection<Integer> ids) {
            SparseArray<Tag> map = new SparseArray<>(ids.size());
            if (ids.isEmpty() || db == null || !db.isOpen()) return map;
            List<Integer> idList = new ArrayList<>(ids);
            final int chunkSize = 500;
            TagStatus[] statuses = TagStatus.values();
            for (int start = 0; start < idList.size(); start += chunkSize) {
                int end = Math.min(start + chunkSize, idList.size());
                StringBuilder sb = new StringBuilder((end - start) * 7);
                for (int i = start; i < end; i++) {
                    if (i > start) sb.append(',');
                    sb.append(idList.get(i));
                }
                String query = "SELECT " + IDTAG + "," + NAME + "," + COUNT + "," + TYPE + "," + STATUS +
                    " FROM " + TABLE_NAME + " WHERE " + IDTAG + " IN (" + sb + ")";
                try (Cursor c = db.rawQuery(query, null)) {
                    if (c.moveToFirst()) {
                        do {
                            int id = c.getInt(0);
                            Tag t = new Tag(
                                c.getString(1),
                                c.getInt(2),
                                id,
                                TagType.values[c.getInt(3)],
                                statuses[c.getInt(4)]
                            );
                            map.put(id, t);
                        } while (c.moveToNext());
                    }
                }
            }
            return map;
        }

        public static void updateBlacklistedTag(Tag tag, boolean online) {
            if (db == null || !db.isOpen() || tag == null) return;
            ContentValues values = new ContentValues(1);
            values.put(ONLINE, online ? 1 : 0);
            db.updateWithOnConflict(TABLE_NAME, values, IDTAG + "=?", new String[]{"" + tag.getId()}, SQLiteDatabase.CONFLICT_IGNORE);
        }

        public static void removeAllBlacklisted() {
            if (db == null || !db.isOpen()) return;
            ContentValues values = new ContentValues(1);
            values.put(ONLINE, 0);
            db.updateWithOnConflict(TABLE_NAME, values, ONLINE + "!=0", null, SQLiteDatabase.CONFLICT_IGNORE);
        }

        public static void replaceOnlineBlacklist(@NonNull List<Tag> tags) {
            if (db == null || !db.isOpen()) return;
            db.beginTransactionNonExclusive();
            try {
                ContentValues clear = new ContentValues(1);
                clear.put(ONLINE, 0);
                db.updateWithOnConflict(TABLE_NAME, clear, ONLINE + "!=0", null, SQLiteDatabase.CONFLICT_IGNORE);
                try (SQLiteStatement insertStmt = db.compileStatement(
                         "INSERT OR IGNORE INTO " + TABLE_NAME + " (" + IDTAG + "," + NAME + "," + TYPE + "," + COUNT + "," + STATUS + "," + ONLINE + ") VALUES (?,?,?,?,?,1)");
                     SQLiteStatement markStmt = db.compileStatement(
                         "UPDATE " + TABLE_NAME + " SET " + ONLINE + "=1 WHERE " + IDTAG + "=?")) {
                    for (Tag tag : tags) {
                        if (tag == null || tag.getType() == null) continue;
                        insertStmt.clearBindings();
                        insertStmt.bindLong(1, tag.getId());
                        insertStmt.bindString(2, tag.getName());
                        insertStmt.bindLong(3, tag.getType().getId());
                        insertStmt.bindLong(4, tag.getCount());
                        insertStmt.bindLong(5, tag.getStatus().ordinal());
                        insertStmt.executeInsert();

                        markStmt.clearBindings();
                        markStmt.bindLong(1, tag.getId());
                        markStmt.executeUpdateDelete();
                    }
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        }

        public static void resetAllStatus() {
            if (db == null || !db.isOpen()) return;
            ContentValues values = new ContentValues(1);
            values.put(STATUS, TagStatus.DEFAULT.ordinal());
            db.updateWithOnConflict(TABLE_NAME, values, STATUS + "!=0", null, SQLiteDatabase.CONFLICT_IGNORE);
        }

        /**
         * Get the first <code>count</code> tags of <code>type</code>, ordered by tag count
         */
        public static List<Tag> getTopTags(TagType type, int count) {
            SQLiteDatabase database = activeDb();
            if (database == null || type == null) return new ArrayList<>();
            String query = "SELECT * FROM " + TABLE_NAME + " WHERE " + TYPE + "=? ORDER BY " + COUNT + " DESC LIMIT ?;";
            Cursor cursor = database.rawQuery(query, new String[]{"" + type.getId(), "" + count});
            return TagTable.getTagsFromCursor(cursor);
        }

        /**
         * Retrieve the status of a tag from the DB and set it
         *
         * @return the status if the tag exists, null otherwise
         */
        @Nullable
        public static TagStatus getStatus(Tag tag) {
            SQLiteDatabase database = activeDb();
            if (database == null || tag == null) return null;
            String query = "SELECT " + STATUS + " FROM " + TABLE_NAME +
                " WHERE " + IDTAG + " =?";
            try (Cursor c = database.rawQuery(query, new String[]{"" + tag.getId()})) {
                TagStatus status = null;
                if (c.moveToFirst()) {
                    status = TagStatus.values()[c.getInt(0)];
                    tag.setStatus(status);
                }
                return status;
            }
        }

        @Nullable
        public static Tag getTagFromTagName(String name) {
            SQLiteDatabase database = activeDb();
            if (database == null || name == null) return null;
            Tag tag = null;
            try (Cursor cursor = database.query(TABLE_NAME, null, NAME + "=?", new String[]{name}, null, null, null)) {
                if (cursor.moveToFirst()) tag = cursorToTag(cursor);
                return tag;
            }
        }

        /**
         * @param tagString a comma-separated list of integers (maybe vulnerable)
         * @return the tags with id contained inside the list
         */
        public static TagList getTagsFromListOfInt(String tagString) {
            TagList tags = new TagList();
            SQLiteDatabase database = activeDb();
            if (database == null || tagString == null || tagString.trim().isEmpty()) return tags;
            String query = "SELECT * FROM " + TABLE_NAME + " WHERE " + IDTAG + " IN (" + tagString + ")";
            try (Cursor cursor = database.rawQuery(query, null)) {
                if (cursor.moveToFirst()) {
                    int nameIdx = cursor.getColumnIndex(NAME);
                    int countIdx = cursor.getColumnIndex(COUNT);
                    int idIdx = cursor.getColumnIndex(IDTAG);
                    int typeIdx = cursor.getColumnIndex(TYPE);
                    int statusIdx = cursor.getColumnIndex(STATUS);
                    TagStatus[] statuses = TagStatus.values();
                    do {
                        tags.addTag(new Tag(
                            cursor.getString(nameIdx),
                            cursor.getInt(countIdx),
                            cursor.getInt(idIdx),
                            TagType.values[cursor.getInt(typeIdx)],
                            statuses[cursor.getInt(statusIdx)]
                        ));
                    } while (cursor.moveToNext());
                }
            }
            return tags;
        }

        /**
         * Return a list of tags which contain name and are of a certain type
         */
        public static List<Tag> search(String name, TagType type) {
            SQLiteDatabase database = activeDb();
            if (database == null || name == null || type == null) return new ArrayList<>();
            String query = "SELECT * FROM " + TABLE_NAME + " WHERE " + NAME + " LIKE ? AND " + TYPE + "=?";
            LogUtility.d(query);
            Cursor c = database.rawQuery(query, new String[]{'%' + name + '%', "" + type.getId()});
            return getTagsFromCursor(c);
        }

        /**
         * Search a tag by name and type
         *
         * @return The Tag if found, null otehrwise
         */
        @Nullable
        public static Tag searchTag(String name, TagType type) {
            SQLiteDatabase database = activeDb();
            if (database == null || name == null || type == null) return null;
            Tag tag = null;
            String query = "SELECT * FROM " + TABLE_NAME + " WHERE " + NAME + " = ? AND " + TYPE + "=?";
            LogUtility.d(query);
            try (Cursor c = database.rawQuery(query, new String[]{name, "" + type.getId()})) {
                if (c.moveToFirst()) tag = cursorToTag(c);
                return tag;
            }
        }

        /**
         * Insert all tags owned by a gallery and link it using {@link GalleryBridgeTable} via prepared statements.
         */
        public static void insertTagsForGallery(GalleryData gallery) {
            if (db == null || !db.isOpen() || gallery == null) return;
            TagList tags = gallery.getTags();
            if (tags == null) return;
            try (SQLiteStatement tagStmt = db.compileStatement(
                     "INSERT OR IGNORE INTO " + TABLE_NAME + " (" + IDTAG + "," + NAME + "," + TYPE + "," + COUNT + "," + STATUS + ") VALUES (?,?,?,?,?)");
                 SQLiteStatement bridgeStmt = db.compileStatement(
                     "INSERT OR IGNORE INTO " + GalleryBridgeTable.TABLE_NAME + " (" + GalleryBridgeTable.ID_GALLERY + "," + GalleryBridgeTable.ID_TAG + ") VALUES (?,?)")) {
                int gid = gallery.getId();
                for (TagType t : TagType.values) {
                    int len = tags.getCount(t);
                    for (int i = 0; i < len; i++) {
                        Tag tag = tags.getTag(t, i);
                        if (tag == null || tag.getType() == null) continue;
                        tagStmt.clearBindings();
                        tagStmt.bindLong(1, tag.getId());
                        tagStmt.bindString(2, tag.getName());
                        tagStmt.bindLong(3, tag.getType().getId());
                        tagStmt.bindLong(4, tag.getCount());
                        tagStmt.bindLong(5, tag.getStatus().ordinal());
                        tagStmt.executeInsert();

                        bridgeStmt.clearBindings();
                        bridgeStmt.bindLong(1, gid);
                        bridgeStmt.bindLong(2, tag.getId());
                        bridgeStmt.executeInsert();
                    }
                }
            }
        }

        /*To avoid conflict between the import process and the ScrapeTags*/
        public static void insertScrape(List<Tag> tags, boolean b) {
            if (db.isOpen()){
                db.beginTransaction();
                try {
                    for (Tag tag : tags) {
                        insert(tag, b);
                    }
                    db.setTransactionSuccessful();
                } finally {
                    db.endTransaction();
                }
            }
        }
    }

    public static class DownloadTable {
        public static final String ID_GALLERY = "id_gallery";
        public static final String RANGE_START = "range_start";
        public static final String RANGE_END = "range_end";
        public static final String TABLE_NAME = "Downloads";
        /**
         * @noinspection unused
         */
        public static final String DROP_TABLE = "DROP TABLE IF EXISTS " + TABLE_NAME;
        static final String CREATE_TABLE = "CREATE TABLE IF NOT EXISTS `Downloads` (" +
            "`id_gallery`  INT NOT NULL PRIMARY KEY , " +
            "`range_start` INT NOT NULL," +
            "`range_end`   INT NOT NULL," +
            "`paused` INTEGER NOT NULL DEFAULT 0," +
            "FOREIGN KEY(`id_gallery`) REFERENCES `Gallery`(`idGallery`) ON UPDATE CASCADE ON DELETE CASCADE" +
            "); ";

        public static void setPaused(int id, boolean paused) {
            ContentValues values = new ContentValues();
            values.put("paused", paused ? 1 : 0);
            db.update(TABLE_NAME, values, ID_GALLERY + "=?", new String[]{String.valueOf(id)});
        }

        public static void addGallery(GalleryDownloaderV2 downloader) {
            if (db == null || !db.isOpen() || downloader == null) return;
            Gallery gallery = downloader.getGallery();
            if (gallery == null) return;
            db.beginTransactionNonExclusive();
            try {
                Queries.GalleryTable.insert(gallery);
                ContentValues values = new ContentValues(3);
                values.put(ID_GALLERY, gallery.getId());
                values.put(RANGE_START, downloader.getStart());
                values.put(RANGE_END, downloader.getEnd());
                db.insertWithOnConflict(TABLE_NAME, null, values, SQLiteDatabase.CONFLICT_REPLACE);
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        }

        public static void removeGallery(int id) {
            if (db == null || !db.isOpen()) return;
            db.beginTransactionNonExclusive();
            try {
                db.delete(TABLE_NAME, ID_GALLERY + "=?", new String[]{"" + id});
                boolean referencedElsewhere = Queries.FavoriteTable.isFavorite(id)
                    || Queries.StatusMangaTable.hasStatus(id);
                if (!referencedElsewhere) {
                    Queries.GalleryTable.delete(id);
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        }

        public static List<GalleryDownloaderManager> getAllDownloads(Context context) {
            List<GalleryDownloaderManager> managers = new ArrayList<>();
            if (db == null || !db.isOpen()) return managers;
            String q = "SELECT * FROM %s INNER JOIN %s ON %s=%s";
            String query = String.format(Locale.US, q, GalleryTable.TABLE_NAME, DownloadTable.TABLE_NAME, GalleryTable.IDGALLERY, DownloadTable.ID_GALLERY);
            try (Cursor c = db.rawQuery(query, null)) {
                int count = c.getCount();
                if (count == 0 || !c.moveToFirst()) return managers;
                int idIdx = c.getColumnIndex(GalleryTable.IDGALLERY);
                int startIdx = c.getColumnIndex(RANGE_START);
                int endIdx = c.getColumnIndex(RANGE_END);
                List<Integer> ids = new ArrayList<>(count);
                do {
                    ids.add(c.getInt(idIdx));
                } while (c.moveToNext());
                SparseArray<TagList> tagLists = GalleryBridgeTable.getTagsForGalleries(ids);
                if (c.moveToFirst()) {
                    do {
                        int gid = c.getInt(idIdx);
                        TagList tl = tagLists.get(gid);
                        Gallery x = new Gallery(context, c, tl != null ? tl : new TagList());
                        GalleryDownloaderManager manager = new GalleryDownloaderManager(context, x,
                            c.getInt(startIdx), c.getInt(endIdx), true);
                        manager.downloader().restorePaused(c.getInt(c.getColumnIndexOrThrow("paused")) != 0);
                        managers.add(manager);
                    } while (c.moveToNext());
                }
                return managers;
            }
        }
    }

    public static class HistoryTable {
        public static final String ID = "id";
        public static final String MEDIAID = "mediaId";
        public static final String TITLE = "title";
        public static final String THUMB = "thumbType";
        public static final String TIME = "time";
        public static final String TABLE_NAME = "History";
        /**
         * @noinspection unused
         */
        public static final String DROP_TABLE = "DROP TABLE IF EXISTS " + TABLE_NAME;
        static final String CREATE_TABLE = "CREATE TABLE IF NOT EXISTS `History`(" +
            "`id` INT NOT NULL PRIMARY KEY," +
            "`mediaId` INT NOT NULL," +
            "`title` TEXT NOT NULL," +
            "`thumbType` TINYINT(1) NOT NULL," +
            "`time` INT NOT NULL" +
            ");";

        public static final class HistoryEntry {
            @NonNull
            public final SimpleGallery gallery;
            public final long time;

            public HistoryEntry(@NonNull SimpleGallery gallery, long time) {
                this.gallery = gallery;
                this.time = time;
            }
        }

        public static void addGallery(SimpleGallery gallery) {
            if (db == null || !db.isOpen() || gallery == null || gallery.getId() <= 0) return;
            ContentValues values = new ContentValues(5);
            values.put(ID, gallery.getId());
            values.put(MEDIAID, gallery.getMediaId());
            values.put(TITLE, gallery.getTitle());
            values.put(THUMB, gallery.getThumbnail().toString());
            values.put(TIME, new Date().getTime());
            db.insertWithOnConflict(TABLE_NAME, null, values, SQLiteDatabase.CONFLICT_REPLACE);
            cleanHistory();
        }

        public static List<SimpleGallery> getHistory() {
            ArrayList<SimpleGallery> galleries = new ArrayList<>();
            if (db == null || !db.isOpen()) return galleries;
            try (Cursor c = db.query(TABLE_NAME, null, null, null, null, null, TIME + " DESC", "" + Global.getMaxHistory())) {
                if (c.moveToFirst()) {
                    do {
                        galleries.add(new SimpleGallery(c));
                    } while (c.moveToNext());
                }
                galleries.trimToSize();
            }
            return galleries;
        }

        @NonNull
        public static List<HistoryEntry> getHistoryWithTimestamps() {
            ArrayList<HistoryEntry> entries = new ArrayList<>();
            if (db == null || !db.isOpen()) return entries;
            try (Cursor c = db.query(TABLE_NAME, null, null, null, null, null, TIME + " DESC", "" + Global.getMaxHistory())) {
                int timeIdx = c.getColumnIndex(TIME);
                if (c.moveToFirst()) {
                    do {
                        SimpleGallery sg = new SimpleGallery(c);
                        long ts = timeIdx >= 0 ? c.getLong(timeIdx) : 0L;
                        entries.add(new HistoryEntry(sg, ts));
                    } while (c.moveToNext());
                }
                entries.trimToSize();
            }
            return entries;
        }

        public static void emptyHistory() {
            if (db == null || !db.isOpen()) return;
            db.delete(TABLE_NAME, null, null);
        }

        public static void removeGallery(int id) {
            if (db == null || !db.isOpen() || id <= 0) return;
            db.delete(TABLE_NAME, ID + "=?", new String[]{String.valueOf(id)});
        }

        public static void cleanHistory() {
            int max = Math.max(1, Global.getMaxHistory());
            db.execSQL(
                "DELETE FROM " + TABLE_NAME + " WHERE " + ID + " NOT IN (SELECT " + ID + " FROM " + TABLE_NAME + " ORDER BY " + TIME + " DESC, rowid DESC LIMIT ?)",
                new Object[]{max}
            );
        }
    }

    /**
     * Indexed SQLite search history table.
     */
    public static class SearchHistoryTable {
        public static final String TABLE_NAME = "SearchHistory";
        static final String QUERY = "query";
        static final String TIME = "time";
        static final String CREATE_TABLE = "CREATE TABLE IF NOT EXISTS `SearchHistory`(" +
            "`query` TEXT NOT NULL PRIMARY KEY," +
            "`time` INT NOT NULL" +
            ");";
        private static final int MAX_ENTRIES = 100;

        public static void add(@Nullable Context context, @NonNull String query) {
            if (db == null || !db.isOpen()) return;
            String trimmed = query.trim();
            if (trimmed.isEmpty()) return;
            ContentValues values = new ContentValues(2);
            values.put(QUERY, trimmed);
            values.put(TIME, System.currentTimeMillis());
            db.insertWithOnConflict(TABLE_NAME, null, values, SQLiteDatabase.CONFLICT_REPLACE);
            db.execSQL(
                "DELETE FROM " + TABLE_NAME + " WHERE " + QUERY + " NOT IN (SELECT " + QUERY + " FROM " + TABLE_NAME + " ORDER BY " + TIME + " DESC LIMIT ?)",
                new Object[]{MAX_ENTRIES}
            );
        }

        @NonNull
        public static List<String> getAll(@Nullable Context context, int limit) {
            List<String> list = new ArrayList<>();
            if (db == null || !db.isOpen()) return list;
            try (Cursor c = db.query(TABLE_NAME, new String[]{QUERY}, null, null, null, null, TIME + " DESC", limit > 0 ? String.valueOf(limit) : null)) {
                if (c.moveToFirst()) {
                    do {
                        list.add(c.getString(0));
                    } while (c.moveToNext());
                }
            }
            return list;
        }

        @NonNull
        public static List<String> search(@Nullable Context context, @NonNull String prefixOrPart, int limit) {
            List<String> list = new ArrayList<>();
            if (db == null || !db.isOpen()) return list;
            String q = prefixOrPart.trim();
            if (q.isEmpty()) return getAll(context, limit);
            try (Cursor c = db.query(TABLE_NAME, new String[]{QUERY}, QUERY + " LIKE ?", new String[]{'%' + q + '%'}, null, null, TIME + " DESC", String.valueOf(limit))) {
                if (c.moveToFirst()) {
                    do {
                        list.add(c.getString(0));
                    } while (c.moveToNext());
                }
            }
            return list;
        }

        public static void delete(@NonNull String query) {
            if (db == null || !db.isOpen()) return;
            db.delete(TABLE_NAME, QUERY + "=?", new String[]{query});
        }

        public static void clear(@Nullable Context context) {
            if (db == null || !db.isOpen()) return;
            db.delete(TABLE_NAME, null, null);
        }
    }

    public static class BookmarkTable {
        public static final String TABLE_NAME = "Bookmark";
        /**
         * @noinspection unused
         */
        public static final String DROP_TABLE = "DROP TABLE IF EXISTS " + TABLE_NAME;
        static final String URL = "url";
        static final String PAGE = "page";
        static final String TYPE = "type";
        static final String TAG_ID = "tagId";
        static final String CREATE_TABLE = "CREATE TABLE IF NOT EXISTS `Bookmark`(" +
            "`url` TEXT NOT NULL UNIQUE," +
            "`page` INT NOT NULL," +
            "`type` INT NOT NULL," +
            "`tagId` INT NOT NULL" +
            ");";

        public static void deleteBookmark(String url) {
            LogUtility.d("Deleted: " + db.delete(TABLE_NAME, URL + "=?", new String[]{url}));
        }

        public static void addBookmark(InspectorV3 inspector) {
            Tag tag = inspector.getTag();
            ContentValues values = new ContentValues(4);
            values.put(URL, inspector.getUrl());
            values.put(PAGE, inspector.getPage());
            values.put(TYPE, inspector.getRequestType().ordinal());
            values.put(TAG_ID, tag == null ? 0 : tag.getId());
            LogUtility.d("ADDED: " + inspector.getUrl());
            db.insertWithOnConflict(TABLE_NAME, null, values, SQLiteDatabase.CONFLICT_IGNORE);
        }

        public static int countBookmarks() {
            if (db == null || !db.isOpen()) return 0;
            try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_NAME, null)) {
                return c.moveToFirst() ? c.getInt(0) : 0;
            }
        }

        public static List<Bookmark> getBookmarks() {
            String query = "SELECT * FROM " + TABLE_NAME;
            try (Cursor cursor = db.rawQuery(query, null)) {
                List<Bookmark> bookmarks = new ArrayList<>(cursor.getCount());
                if (cursor.moveToFirst()) {
                    int urlIdx = cursor.getColumnIndex(URL);
                    int pageIdx = cursor.getColumnIndex(PAGE);
                    int typeIdx = cursor.getColumnIndex(TYPE);
                    int tagIdx = cursor.getColumnIndex(TAG_ID);
                    do {
                        bookmarks.add(new Bookmark(
                            cursor.getString(urlIdx),
                            cursor.getInt(pageIdx),
                            ApiRequestType.values[cursor.getInt(typeIdx)],
                            cursor.getInt(tagIdx)
                        ));
                    } while (cursor.moveToNext());
                }
                return bookmarks;
            }
        }
    }

    public static class GalleryBridgeTable {
        public static final String TABLE_NAME = "GalleryTags";
        /**
         * @noinspection unused
         */
        public static final String DROP_TABLE = "DROP TABLE IF EXISTS " + TABLE_NAME;
        static final String CREATE_TABLE = "CREATE TABLE IF NOT EXISTS `GalleryTags` (" +
            "`id_gallery` INT NOT NULL , " +
            "`id_tag` INT NOT NULL ," +
            "PRIMARY KEY (`id_gallery`, `id_tag`), " +
            "FOREIGN KEY(`id_gallery`) REFERENCES `Gallery`(`idGallery`) ON UPDATE CASCADE ON DELETE CASCADE , " +
            "FOREIGN KEY(`id_tag`) REFERENCES `Tags`(`idTag`) ON UPDATE CASCADE ON DELETE RESTRICT );";

        static final String ID_GALLERY = "id_gallery";
        static final String ID_TAG = "id_tag";

        static void insert(int galleryId, int tagId) {
            ContentValues values = new ContentValues(2);
            values.put(ID_GALLERY, galleryId);
            values.put(ID_TAG, tagId);
            db.insertWithOnConflict(TABLE_NAME, null, values, SQLiteDatabase.CONFLICT_IGNORE);
        }

        public static void deleteGallery(int id) {
            db.delete(TABLE_NAME, ID_GALLERY + "=?", new String[]{"" + id});
        }

        static Cursor getTagCursorForGallery(int id) {
            String query = String.format(Locale.US, "SELECT * FROM %s WHERE %s IN (SELECT %s FROM %s WHERE %s=%d)",
                TagTable.TABLE_NAME,
                TagTable.IDTAG,
                GalleryBridgeTable.ID_TAG,
                GalleryBridgeTable.TABLE_NAME,
                GalleryBridgeTable.ID_GALLERY,
                id
            );
            return db.rawQuery(query, null);
        }

        public static TagList getTagsForGallery(int id) {
            if (db == null || !db.isOpen()) return new TagList();
            Cursor c = getTagCursorForGallery(id);
            TagList tagList = new TagList();
            List<Tag> tags = TagTable.getTagsFromCursor(c);
            tagList.addTags(tags);
            return tagList;
        }

        /**
         * Batches tag loading for a set of gallery IDs into 1 SQL JOIN per 500 IDs (eliminates N+1 queries).
         */
        @NonNull
        public static SparseArray<TagList> getTagsForGalleries(@NonNull Collection<Integer> galleryIds) {
            SparseArray<TagList> result = new SparseArray<>(galleryIds.size());
            if (galleryIds.isEmpty() || db == null || !db.isOpen()) return result;
            List<Integer> list = new ArrayList<>(galleryIds);
            TagStatus[] statuses = TagStatus.values();
            final int chunk = 500;
            for (int start = 0; start < list.size(); start += chunk) {
                int end = Math.min(start + chunk, list.size());
                StringBuilder sb = new StringBuilder((end - start) * 7);
                for (int i = start; i < end; i++) {
                    if (i > start) sb.append(',');
                    sb.append(list.get(i));
                }
                String sql = "SELECT gt." + ID_GALLERY + ", t." + TagTable.IDTAG + ", t." + TagTable.NAME +
                    ", t." + TagTable.COUNT + ", t." + TagTable.TYPE + ", t." + TagTable.STATUS +
                    " FROM " + TABLE_NAME + " gt INNER JOIN " + TagTable.TABLE_NAME + " t ON gt." + ID_TAG + "=t." + TagTable.IDTAG +
                    " WHERE gt." + ID_GALLERY + " IN (" + sb + ")";
                try (Cursor c = db.rawQuery(sql, null)) {
                    if (c.moveToFirst()) {
                        do {
                            int gid = c.getInt(0);
                            TagList tl = result.get(gid);
                            if (tl == null) {
                                tl = new TagList();
                                result.put(gid, tl);
                            }
                            tl.addTag(new Tag(
                                c.getString(2),
                                c.getInt(3),
                                c.getInt(1),
                                TagType.values[c.getInt(4)],
                                statuses[c.getInt(5)]
                            ));
                        } while (c.moveToNext());
                    }
                }
            }
            return result;
        }
    }

    public static class FavoriteTable {
        public static final String TABLE_NAME = "Favorite";
        /**
         * @noinspection unused
         */
        public static final String DROP_TABLE = "DROP TABLE IF EXISTS " + TABLE_NAME;
        static final String CREATE_TABLE = "CREATE TABLE IF NOT EXISTS `Favorite` (" +
            "`id_gallery` INT NOT NULL PRIMARY KEY , " +
            "`time` INT NOT NULL," +
            "FOREIGN KEY(`id_gallery`) REFERENCES `Gallery`(`idGallery`) ON UPDATE CASCADE ON DELETE CASCADE);";

        static final String ID_GALLERY = "id_gallery";
        static final String TIME = "time";

        static String titleTypeToColumn(TitleType type) {
            switch (type) {
                case PRETTY:
                    return GalleryTable.TITLE_PRETTY;
                case ENGLISH:
                    return GalleryTable.TITLE_ENG;
                case JAPANESE:
                    return GalleryTable.TITLE_JP;
            }
            return "";
        }

        static void insert(int galleryId) {
            if (db == null || !db.isOpen()) return;
            ContentValues values = new ContentValues(2);
            values.put(ID_GALLERY, galleryId);
            values.put(TIME, new Date().getTime());
            db.insertWithOnConflict(TABLE_NAME, null, values, SQLiteDatabase.CONFLICT_IGNORE);
        }

        public static boolean isFavorite(int id) {
            if (db == null || !db.isOpen()) return false;
            String query = "SELECT 1 FROM " + TABLE_NAME + " WHERE " + ID_GALLERY + "=? LIMIT 1";
            try (Cursor c = db.rawQuery(query, new String[]{"" + id})) {
                return c.moveToFirst();
            }
        }
    }

    public static class ResumeTable {
        public static final String TABLE_NAME = "Resume";
        /**
         * @noinspection unused
         */
        public static final String DROP_TABLE = "DROP TABLE IF EXISTS " + TABLE_NAME;
        static final String CREATE_TABLE = "CREATE TABLE IF NOT EXISTS `Resume` (" +
            "`id_gallery` INT NOT NULL PRIMARY KEY , " +
            "`page` INT NOT NULL" +
            ");";
        static final String ID_GALLERY = "id_gallery";
        static final String PAGE = "page";

        public static void insert(int id, int page) {
            if (id < 0 || db == null || !db.isOpen()) return;
            ContentValues values = new ContentValues(2);
            values.put(ID_GALLERY, id);
            values.put(PAGE, page);
            db.insertWithOnConflict(TABLE_NAME, null, values, SQLiteDatabase.CONFLICT_REPLACE);
            LogUtility.d("Added bookmark to page " + page + " of id " + id);
        }

        public static int pageFromId(int id) {
            if (id < 0 || db == null || !db.isOpen()) return -1;
            int val = -1;
            try (Cursor c = db.query(TABLE_NAME, new String[]{PAGE}, ID_GALLERY + "= ?", new String[]{"" + id}, null, null, null)) {
                if (c.moveToFirst())
                    val = c.getInt(c.getColumnIndex(PAGE));
                return val;
            }
        }

        public static Map<Integer, Integer> getPagesForIds(@NonNull Collection<Integer> ids) {
            Map<Integer, Integer> map = new HashMap<>(ids.size());
            if (ids.isEmpty() || db == null || !db.isOpen()) return map;
            List<Integer> list = new ArrayList<>(ids);
            final int chunk = 500;
            for (int start = 0; start < list.size(); start += chunk) {
                int end = Math.min(start + chunk, list.size());
                StringBuilder sb = new StringBuilder((end - start) * 7);
                for (int i = start; i < end; i++) {
                    if (i > start) sb.append(',');
                    sb.append(list.get(i));
                }
                String query = "SELECT " + ID_GALLERY + "," + PAGE + " FROM " + TABLE_NAME +
                    " WHERE " + ID_GALLERY + " IN (" + sb + ")";
                try (Cursor c = db.rawQuery(query, null)) {
                    if (c.moveToFirst()) {
                        do {
                            int page = c.getInt(1);
                            if (page > 0) map.put(c.getInt(0), page);
                        } while (c.moveToNext());
                    }
                }
            }
            return map;
        }

        public static void remove(int id) {
            if (db == null || !db.isOpen()) return;
            db.delete(TABLE_NAME, ID_GALLERY + "= ?", new String[]{"" + id});
        }

    }

    public static class StatusMangaTable {
        public static final String TABLE_NAME = "StatusManga";
        /**
         * @noinspection unused
         */
        public static final String DROP_TABLE = "DROP TABLE IF EXISTS " + TABLE_NAME;
        static final String CREATE_TABLE = "CREATE TABLE IF NOT EXISTS `StatusManga` (" +
            "`gallery` INT NOT NULL PRIMARY KEY, " +
            "`name` TINYTEXT NOT NULL, " +
            "`time` INT NOT NULL," +
            "FOREIGN KEY(`gallery`) REFERENCES `" + GalleryTable.TABLE_NAME + "`(`" + GalleryTable.IDGALLERY + "`) ON UPDATE CASCADE ON DELETE CASCADE," +
            "FOREIGN KEY(`name`) REFERENCES `" + StatusTable.TABLE_NAME + "`(`" + StatusTable.NAME + "`) ON UPDATE CASCADE ON DELETE CASCADE" +
            ");";
        static final String NAME = "name";
        static final String GALLERY = "gallery";
        static final String TIME = "time";

        public static void insert(GenericGallery gallery, Status status) {
            if (db == null || !db.isOpen() || gallery == null || status == null) return;
            db.beginTransactionNonExclusive();
            try {
                ContentValues values = new ContentValues(3);
                GalleryTable.insert(gallery);
                StatusTable.insert(status);
                values.put(NAME, status.name);
                values.put(GALLERY, gallery.getId());
                values.put(TIME, new Date().getTime());
                db.insertWithOnConflict(TABLE_NAME, null, values, SQLiteDatabase.CONFLICT_REPLACE);
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        }

        public static boolean hasStatus(int id) {
            if (db == null || !db.isOpen()) return false;
            try (Cursor c = db.rawQuery("SELECT 1 FROM " + TABLE_NAME + " WHERE " + GALLERY + "=? LIMIT 1", new String[]{"" + id})) {
                return c.moveToFirst();
            }
        }

        public static void remove(int id) {
            if (db == null || !db.isOpen()) return;
            db.delete(TABLE_NAME, GALLERY + "=?", new String[]{"" + id});
        }

        @NonNull
        public static Status getStatus(int id) {
            if (db == null || !db.isOpen()) {
                return StatusManager.getByName(StatusManager.DEFAULT_STATUS);
            }
            try (Cursor cursor = db.query(TABLE_NAME, new String[]{NAME}, GALLERY + "=?", new String[]{"" + id}, null, null, null)) {
                Status status;
                if (cursor.moveToFirst())
                    status = StatusManager.getByName(cursor.getString(cursor.getColumnIndex(NAME)));
                else
                    status = StatusManager.getByName(StatusManager.DEFAULT_STATUS);
                return status;
            }
        }

        public static void insert(GenericGallery gallery, String s) {
            insert(gallery, StatusManager.getByName(s));
        }

        public static void update(Status oldStatus, Status newStatus) {
            if (db == null || !db.isOpen() || oldStatus == null || newStatus == null) return;
            ContentValues values = new ContentValues(1);
            values.put(NAME, newStatus.name);
            values.put(TIME, new Date().getTime());
            db.update(TABLE_NAME, values, NAME + "=?", new String[]{oldStatus.name});
        }

        public static Cursor getGalleryOfStatus(String name, String filter, boolean sortByTitle) {
            String orderBy = sortByTitle ? FavoriteTable.titleTypeToColumn(Global.getTitleType()) : TIME + " DESC";
            if (filter == null || filter.isEmpty()) {
                String query = String.format(Locale.US, "SELECT * FROM %s INNER JOIN %s ON %s=%s WHERE %s=? ORDER BY %s",
                    GalleryTable.TABLE_NAME, StatusMangaTable.TABLE_NAME,
                    GalleryTable.IDGALLERY, StatusMangaTable.GALLERY,
                    StatusMangaTable.NAME, orderBy);
                return db.rawQuery(query, new String[]{name});
            }
            String query = String.format(Locale.US, "SELECT * FROM %s INNER JOIN %s ON %s=%s WHERE %s=? AND (%s LIKE ? OR %s LIKE ? OR %s LIKE ?) ORDER BY %s",
                GalleryTable.TABLE_NAME, StatusMangaTable.TABLE_NAME,
                GalleryTable.IDGALLERY, StatusMangaTable.GALLERY,
                StatusMangaTable.NAME,
                GalleryTable.TITLE_ENG, GalleryTable.TITLE_JP, GalleryTable.TITLE_PRETTY,
                orderBy
            );
            String likeFilter = '%' + filter + '%';
            return db.rawQuery(query, new String[]{name, likeFilter, likeFilter, likeFilter});
        }

        @NonNull
        public static List<Gallery> getGalleriesOfStatus(Context context, String name, String filter, boolean sortByTitle) {
            if (db == null || !db.isOpen()) return new ArrayList<>();
            try (Cursor c = getGalleryOfStatus(name, filter, sortByTitle)) {
                return GalleryTable.cursorToList(context, c);
            }
        }

        public static int getCountPerStatus(String name) {
            if (db == null || !db.isOpen() || name == null) return 0;
            String query = String.format("SELECT COUNT(*) FROM %s WHERE %s = ?",
                StatusMangaTable.TABLE_NAME,
                StatusMangaTable.NAME);
            LogUtility.d(query);
            int value = -1;
            try (Cursor cursor = db.rawQuery(query, new String[]{name})) {
                if (cursor.moveToFirst()) {
                    value = cursor.getInt(0);
                }
                return value;
            }
        }

        @NonNull
        public static Map<Integer, Status> getStatusesForIds(@NonNull Collection<Integer> ids) {
            Map<Integer, Status> map = new HashMap<>(ids.size());
            if (ids.isEmpty() || db == null || !db.isOpen()) return map;
            List<Integer> list = new ArrayList<>(ids);
            final int chunk = 500;
            for (int start = 0; start < list.size(); start += chunk) {
                int end = Math.min(start + chunk, list.size());
                StringBuilder sb = new StringBuilder((end - start) * 7);
                for (int i = start; i < end; i++) {
                    if (i > start) sb.append(',');
                    sb.append(list.get(i));
                }
                String query = "SELECT " + GALLERY + "," + NAME + " FROM " + TABLE_NAME +
                    " WHERE " + GALLERY + " IN (" + sb + ")";
                try (Cursor c = db.rawQuery(query, null)) {
                    if (c.moveToFirst()) {
                        do {
                            Status st = StatusManager.getByName(c.getString(1));
                            if (st != null && !StatusManager.DEFAULT_STATUS.equals(st.name)) {
                                map.put(c.getInt(0), st);
                            }
                        } while (c.moveToNext());
                    }
                }
            }
            return map;
        }

        @NonNull
        public static Map<String, Integer> getAllCounts() {
            Map<String, Integer> counts = new HashMap<>();
            if (db == null || !db.isOpen()) return counts;
            try (Cursor c = db.rawQuery("SELECT " + NAME + ", COUNT(*) FROM " + TABLE_NAME + " GROUP BY " + NAME, null)) {
                if (c.moveToFirst()) {
                    do {
                        counts.put(c.getString(0), c.getInt(1));
                    } while (c.moveToNext());
                }
            }
            return counts;
        }

        public static void removeStatus(String name) {
            if (db == null || !db.isOpen() || name == null) return;
            db.delete(TABLE_NAME, NAME + "=?", new String[]{name});
        }
    }

    public static class StatusTable {
        public static final String TABLE_NAME = "Status";
        /**
         * @noinspection unused
         */
        public static final String DROP_TABLE = "DROP TABLE IF EXISTS " + TABLE_NAME;
        static final String CREATE_TABLE = "CREATE TABLE IF NOT EXISTS `Status` (" +
            "`name` TINYTEXT NOT NULL PRIMARY KEY, " +
            "`color` INT NOT NULL " +
            ");";
        static final String NAME = "name";
        static final String COLOR = "color";

        public static void insert(Status status) {
            if (db == null || !db.isOpen() || status == null) return;
            ContentValues values = new ContentValues(2);
            values.put(NAME, status.name);
            values.put(COLOR, status.color);
            db.insertWithOnConflict(TABLE_NAME, null, values, SQLiteDatabase.CONFLICT_IGNORE);
        }

        public static void remove(String name) {
            if (db == null || !db.isOpen()) return;
            db.beginTransactionNonExclusive();
            try {
                db.delete(TABLE_NAME, NAME + "= ?", new String[]{name});
                StatusMangaTable.removeStatus(name);
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        }

        public static void initStatuses() {
            if (db == null || !db.isOpen()) return;
            try (Cursor cursor = db.rawQuery("SELECT * FROM " + TABLE_NAME, null)) {
                if (cursor.moveToFirst()) {
                    int nameIdx = cursor.getColumnIndex(NAME);
                    int colorIdx = cursor.getColumnIndex(COLOR);
                    do {
                        StatusManager.putLoaded(
                            cursor.getString(nameIdx),
                            cursor.getInt(colorIdx)
                        );
                    } while (cursor.moveToNext());
                }
            }
        }

        public static void update(Status oldStatus, Status newStatus) {
            if (db == null || !db.isOpen()) return;
            ContentValues values = new ContentValues(2);
            values.put(NAME, newStatus.name);
            values.put(COLOR, newStatus.color);
            db.beginTransactionNonExclusive();
            try {
                db.update(TABLE_NAME, values, NAME + "=?", new String[]{oldStatus.name});
                StatusMangaTable.update(oldStatus, newStatus);
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        }
    }

    public static class FavoriteFolderTable {
        public static final String FOLDER_TABLE = "FavoriteFolder";
        public static final String ITEM_TABLE = "FavoriteFolderItem";

        static final String CREATE_FOLDER_TABLE = "CREATE TABLE IF NOT EXISTS `FavoriteFolder` (" +
            "`id` INTEGER PRIMARY KEY AUTOINCREMENT, " +
            "`name` TEXT NOT NULL UNIQUE, " +
            "`color` INT NOT NULL, " +
            "`created_at` INT NOT NULL" +
            ");";

        static final String CREATE_ITEM_TABLE = "CREATE TABLE IF NOT EXISTS `FavoriteFolderItem` (" +
            "`gallery_id` INT NOT NULL, " +
            "`folder_id` INTEGER NOT NULL, " +
            "`title` TEXT NOT NULL DEFAULT '', " +
            "`media_id` INT NOT NULL DEFAULT 0, " +
            "`thumbnail` TEXT NOT NULL DEFAULT '', " +
            "`language` INT NOT NULL DEFAULT 0, " +
            "`added_at` INT NOT NULL, " +
            "PRIMARY KEY(`gallery_id`, `folder_id`), " +
            "FOREIGN KEY(`folder_id`) REFERENCES `FavoriteFolder`(`id`) ON UPDATE CASCADE ON DELETE CASCADE" +
            ");";

        public static final class FolderRecord {
            public final long id;
            public final String name;
            public final int color;
            public final int count;

            public FolderRecord(long id, String name, int color, int count) {
                this.id = id;
                this.name = name;
                this.color = color;
                this.count = count;
            }
        }

        public static List<FolderRecord> getAllFolders() {
            List<FolderRecord> list = new ArrayList<>();
            if (db == null || !db.isOpen()) return list;
            String query = "SELECT f.id, f.name, f.color, COUNT(i.gallery_id) AS item_count " +
                "FROM " + FOLDER_TABLE + " f LEFT JOIN " + ITEM_TABLE + " i ON f.id = i.folder_id " +
                "GROUP BY f.id ORDER BY f.created_at ASC, f.id ASC";
            try (Cursor c = db.rawQuery(query, null)) {
                if (c.moveToFirst()) {
                    do {
                        list.add(new FolderRecord(
                            c.getLong(0),
                            c.getString(1),
                            c.getInt(2),
                            c.getInt(3)
                        ));
                    } while (c.moveToNext());
                }
            }
            return list;
        }

        public static long createFolder(@NonNull String name, int color) {
            if (db == null || !db.isOpen()) return -1L;
            String trimmed = name.trim();
            if (trimmed.isEmpty()) return -1L;
            ContentValues values = new ContentValues(3);
            values.put("name", trimmed);
            values.put("color", color);
            values.put("created_at", System.currentTimeMillis());
            return db.insertWithOnConflict(FOLDER_TABLE, null, values, SQLiteDatabase.CONFLICT_IGNORE);
        }

        public static boolean renameFolder(long folderId, @NonNull String newName, int color) {
            if (db == null || !db.isOpen()) return false;
            String trimmed = newName.trim();
            if (trimmed.isEmpty()) return false;
            ContentValues values = new ContentValues(2);
            values.put("name", trimmed);
            values.put("color", color);
            try {
                return db.update(FOLDER_TABLE, values, "id=?", new String[]{String.valueOf(folderId)}) > 0;
            } catch (Exception e) {
                LogUtility.w("Rename folder conflict", e);
                return false;
            }
        }

        public static void deleteFolder(long folderId) {
            if (db == null || !db.isOpen()) return;
            db.beginTransactionNonExclusive();
            try {
                db.delete(ITEM_TABLE, "folder_id=?", new String[]{String.valueOf(folderId)});
                db.delete(FOLDER_TABLE, "id=?", new String[]{String.valueOf(folderId)});
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        }

        public static List<Long> getFolderIdsForGallery(int galleryId) {
            List<Long> ids = new ArrayList<>();
            if (db == null || !db.isOpen() || galleryId <= 0) return ids;
            try (Cursor c = db.rawQuery("SELECT folder_id FROM " + ITEM_TABLE + " WHERE gallery_id=?", new String[]{String.valueOf(galleryId)})) {
                if (c.moveToFirst()) {
                    do {
                        ids.add(c.getLong(0));
                    } while (c.moveToNext());
                }
            }
            return ids;
        }

        public static Map<Integer, Set<Long>> getAllGalleryFolderMap() {
            Map<Integer, Set<Long>> map = new HashMap<>();
            if (db == null || !db.isOpen()) return map;
            try (Cursor c = db.rawQuery("SELECT gallery_id, folder_id FROM " + ITEM_TABLE, null)) {
                if (c.moveToFirst()) {
                    do {
                        int gid = c.getInt(0);
                        long fid = c.getLong(1);
                        map.computeIfAbsent(gid, k -> new HashSet<>()).add(fid);
                    } while (c.moveToNext());
                }
            }
            return map;
        }

        public static void setGalleryInFolder(
            int galleryId,
            long folderId,
            boolean inFolder,
            @Nullable String title,
            int mediaId,
            @Nullable String thumbnail,
            int languageOrdinal
        ) {
            if (db == null || !db.isOpen() || galleryId <= 0) return;
            if (!inFolder) {
                db.delete(ITEM_TABLE, "gallery_id=? AND folder_id=?", new String[]{String.valueOf(galleryId), String.valueOf(folderId)});
                return;
            }
            ContentValues values = new ContentValues(7);
            values.put("gallery_id", galleryId);
            values.put("folder_id", folderId);
            values.put("title", title != null ? title : ("#" + galleryId));
            values.put("media_id", mediaId);
            values.put("thumbnail", thumbnail != null ? thumbnail : "");
            values.put("language", languageOrdinal);
            values.put("added_at", System.currentTimeMillis());
            db.insertWithOnConflict(ITEM_TABLE, null, values, SQLiteDatabase.CONFLICT_REPLACE);
        }

        public static void refreshGallerySnapshot(
            int galleryId,
            @NonNull String title,
            int mediaId,
            @NonNull String thumbnail,
            int languageOrdinal
        ) {
            if (db == null || !db.isOpen() || galleryId <= 0) return;
            ContentValues values = new ContentValues(4);
            values.put("title", title);
            values.put("media_id", mediaId);
            values.put("thumbnail", thumbnail);
            values.put("language", languageOrdinal);
            db.update(ITEM_TABLE, values, "gallery_id=?", new String[]{String.valueOf(galleryId)});
        }

        public static void refreshGallerySnapshotsBatch(@NonNull List<SimpleGallery> items) {
            if (items.isEmpty() || db == null || !db.isOpen()) return;
            db.beginTransactionNonExclusive();
            try (SQLiteStatement stmt = db.compileStatement(
                "UPDATE " + ITEM_TABLE + " SET title=?, media_id=?, thumbnail=?, language=? WHERE gallery_id=?")) {
                for (SimpleGallery sg : items) {
                    if (sg == null || sg.getId() <= 0) continue;
                    stmt.clearBindings();
                    stmt.bindString(1, sg.getTitle());
                    stmt.bindLong(2, sg.getMediaId());
                    Uri thumb = sg.getThumbnail();
                    stmt.bindString(3, thumb != null ? thumb.toString() : "");
                    stmt.bindLong(4, sg.getLanguage().ordinal());
                    stmt.bindLong(5, sg.getId());
                    stmt.executeUpdateDelete();
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        }

        public static void removeGalleryFromAllFolders(int galleryId) {
            if (db == null || !db.isOpen() || galleryId <= 0) return;
            db.delete(ITEM_TABLE, "gallery_id=?", new String[]{String.valueOf(galleryId)});
        }

        public static List<SimpleGallery> getFolderGalleries(long folderId) {
            List<SimpleGallery> items = new ArrayList<>();
            if (db == null || !db.isOpen()) return items;
            Language[] langs = Language.values();
            String query = "SELECT gallery_id, title, media_id, thumbnail, language FROM " + ITEM_TABLE +
                " WHERE folder_id=? ORDER BY added_at DESC";
            try (Cursor c = db.rawQuery(query, new String[]{String.valueOf(folderId)})) {
                if (c.moveToFirst()) {
                    do {
                        int gid = c.getInt(0);
                        String title = c.getString(1);
                        int mediaId = c.getInt(2);
                        String thumb = c.getString(3);
                        int langIdx = c.getInt(4);
                        Language lang = (langIdx >= 0 && langIdx < langs.length) ? langs[langIdx] : Language.UNKNOWN;
                        Uri thumbUri = thumb != null && !thumb.isEmpty() ? Uri.parse(thumb) : Uri.EMPTY;
                        items.add(new SimpleGallery(title != null ? title : ("#" + gid), gid, mediaId, thumbUri, lang, new TagList()));
                    } while (c.moveToNext());
                }
            }
            return items;
        }
    }
}
