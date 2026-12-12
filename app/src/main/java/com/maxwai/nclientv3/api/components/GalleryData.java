package com.maxwai.nclientv3.api.components;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Parcel;
import android.os.Parcelable;
import android.util.JsonReader;
import android.util.JsonToken;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.maxwai.nclientv3.api.enums.ImageType;
import com.maxwai.nclientv3.api.enums.SpecialTagIds;
import com.maxwai.nclientv3.api.enums.TagStatus;
import com.maxwai.nclientv3.api.enums.TagType;
import com.maxwai.nclientv3.api.enums.TitleType;
import com.maxwai.nclientv3.async.database.Queries;
import com.maxwai.nclientv3.files.GalleryFolder;
import com.maxwai.nclientv3.utility.Utility;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

public class GalleryData implements Parcelable {
    public static final Creator<GalleryData> CREATOR = new Creator<>() {
        @Override
        public GalleryData createFromParcel(Parcel in) {
            return new GalleryData(in);
        }

        @Override
        public GalleryData[] newArray(int size) {
            return new GalleryData[size];
        }
    };
    @NonNull
    private Date uploadDate;
    private int favoriteCount, id, pageCount, mediaId;
    @NonNull
    private String[] titles;
    @NonNull
    private TagList tags;
    @NonNull
    private Page cover, thumbnail;
    @NonNull
    private ArrayList<Page> pages;
    private boolean valid = true;
    private boolean checkedExt = false;
    private boolean changedInfo = false;

    private GalleryData() {
        uploadDate = new Date(0);
        titles = new String[]{"", "", ""};
        tags = new TagList();
        cover = new Page();
        thumbnail = new Page();
        pages = new ArrayList<>(0);
    }

    public GalleryData(JsonReader jr) throws IOException {
        this(jr, true);
    }

    public GalleryData(JsonReader jr, boolean persistTagsToDb) throws IOException {
        uploadDate = new Date(0);
        titles = new String[]{"", "", ""};
        tags = new TagList();
        cover = new Page();
        thumbnail = new Page();
        pages = new ArrayList<>();
        parseJSON(jr, persistTagsToDb);
    }

    /**
     * Direct JSONObject constructor used by InspectorV3.doSingleV2() — eliminates re-serializing and double-parsing JSON.
     */
    public GalleryData(@NonNull JSONObject obj, boolean persistTagsToDb) {
        uploadDate = new Date(obj.optLong("upload_date", 0L) * 1000L);
        favoriteCount = obj.optInt("num_favorites", 0);
        pageCount = obj.optInt("num_pages", 0);
        String mediaStr = obj.optString("media_id", "");
        int parsedMedia = 0;
        if (!mediaStr.isEmpty()) {
            try {
                parsedMedia = Integer.parseInt(mediaStr);
            } catch (NumberFormatException ignored) {
                parsedMedia = obj.optInt("media_id", 0);
            }
        } else {
            parsedMedia = obj.optInt("media_id", 0);
        }
        mediaId = parsedMedia;
        id = obj.optInt("id", SpecialTagIds.INVALID_ID);
        if (obj.has("error")) valid = false;

        titles = new String[]{"", "", ""};
        JSONObject titleObj = obj.optJSONObject("title");
        if (titleObj != null) {
            setTitle(TitleType.JAPANESE, titleObj.isNull("japanese") ? "" : titleObj.optString("japanese", ""));
            setTitle(TitleType.ENGLISH, titleObj.isNull("english") ? "" : titleObj.optString("english", ""));
            setTitle(TitleType.PRETTY, titleObj.isNull("pretty") ? "" : titleObj.optString("pretty", ""));
        }

        JSONObject coverObj = obj.optJSONObject("cover");
        cover = coverObj != null
            ? new Page(ImageType.COVER, coverObj.optString("path", null), coverObj.optString("thumbnail", null), 0, coverObj.optInt("width", 0), coverObj.optInt("height", 0))
            : new Page();
        JSONObject thumbObj = obj.optJSONObject("thumbnail");
        thumbnail = thumbObj != null
            ? new Page(ImageType.THUMBNAIL, thumbObj.optString("path", null), thumbObj.optString("thumbnail", null), 0, thumbObj.optInt("width", 0), thumbObj.optInt("height", 0))
            : new Page();

        JSONArray pagesArr = obj.optJSONArray("pages");
        if (pagesArr != null && pagesArr.length() > 0) {
            int len = pagesArr.length();
            pages = new ArrayList<>(len);
            for (int i = 0; i < len; i++) {
                JSONObject p = pagesArr.optJSONObject(i);
                if (p == null) continue;
                pages.add(new Page(
                    ImageType.PAGE,
                    p.isNull("path") ? null : p.optString("path", null),
                    p.isNull("thumbnail") ? null : p.optString("thumbnail", null),
                    i,
                    p.optInt("width", 0),
                    p.optInt("height", 0)
                ));
            }
            if (pageCount <= 0) pageCount = pages.size();
        } else {
            pages = new ArrayList<>(0);
        }

        tags = new TagList();
        JSONArray tagsArr = obj.optJSONArray("tags");
        if (tagsArr != null && tagsArr.length() > 0) {
            List<Tag> batch = persistTagsToDb ? new ArrayList<>(tagsArr.length()) : null;
            for (int i = 0; i < tagsArr.length(); i++) {
                JSONObject t = tagsArr.optJSONObject(i);
                if (t == null) continue;
                TagType type = TagType.typeByName(t.optString("type", ""));
                if (type == null) continue;
                Tag created = new Tag(
                    t.optString("name", ""),
                    t.optInt("count", 0),
                    t.optInt("id", 0),
                    type,
                    TagStatus.DEFAULT
                );
                if (batch != null) batch.add(created);
                tags.addTag(created);
            }
            if (batch != null && !batch.isEmpty()) {
                Queries.TagTable.insertAll(batch);
            }
            tags.sort((o1, o2) -> o2.getCount() - o1.getCount());
        }
    }

    public GalleryData(@Nullable Context ignored, Cursor cursor, @NonNull TagList tagList) {
        id = cursor.getInt(Queries.getColumnFromName(cursor, Queries.GalleryTable.IDGALLERY));
        mediaId = cursor.getInt(Queries.getColumnFromName(cursor, Queries.GalleryTable.MEDIAID));
        favoriteCount = cursor.getInt(Queries.getColumnFromName(cursor, Queries.GalleryTable.FAVORITE_COUNT));

        titles = new String[]{"", "", ""};
        titles[TitleType.JAPANESE.ordinal()] = cursor.getString(Queries.getColumnFromName(cursor, Queries.GalleryTable.TITLE_JP));
        titles[TitleType.PRETTY.ordinal()] = cursor.getString(Queries.getColumnFromName(cursor, Queries.GalleryTable.TITLE_PRETTY));
        titles[TitleType.ENGLISH.ordinal()] = cursor.getString(Queries.getColumnFromName(cursor, Queries.GalleryTable.TITLE_ENG));

        uploadDate = new Date(cursor.getLong(Queries.getColumnFromName(cursor, Queries.GalleryTable.UPLOAD)));
        cover = new Page();
        thumbnail = new Page();
        pages = new ArrayList<>(0);
        readPagePath(cursor.getString(Queries.getColumnFromName(cursor, Queries.GalleryTable.PAGES)));
        pageCount = pages.size();
        this.tags = tagList;
    }

    protected GalleryData(Parcel in) {
        uploadDate = new Date(in.readLong());
        favoriteCount = in.readInt();
        id = in.readInt();
        pageCount = in.readInt();
        mediaId = in.readInt();
        titles = Objects.requireNonNull(in.createStringArray());
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            tags = Objects.requireNonNull(in.readParcelable(TagList.class.getClassLoader(), TagList.class));
            cover = Objects.requireNonNull(in.readParcelable(Page.class.getClassLoader(), Page.class));
            thumbnail = Objects.requireNonNull(in.readParcelable(Page.class.getClassLoader(), Page.class));
        } else {
            tags = Objects.requireNonNull(in.readParcelable(TagList.class.getClassLoader()));
            cover = Objects.requireNonNull(in.readParcelable(Page.class.getClassLoader()));
            thumbnail = Objects.requireNonNull(in.readParcelable(Page.class.getClassLoader()));
        }
        pages = Objects.requireNonNull(in.createTypedArrayList(Page.CREATOR));
        valid = in.readByte() != 0;
    }

    public static GalleryData fakeData() {
        GalleryData galleryData = new GalleryData();
        galleryData.id = SpecialTagIds.INVALID_ID;
        galleryData.favoriteCount = -1;
        galleryData.pageCount = -1;
        galleryData.mediaId = SpecialTagIds.INVALID_ID;
        galleryData.pages.trimToSize();
        galleryData.valid = false;
        return galleryData;
    }

    public boolean hasUpdatedInfo() {
        return changedInfo;
    }

    private void parseJSON(JsonReader jr, boolean persistTagsToDb) throws IOException {
        jr.beginObject();
        while (jr.peek() != JsonToken.END_OBJECT) {
            switch (jr.nextName()) {
                case "upload_date":
                    uploadDate = new Date(jr.nextLong() * 1000);
                    break;
                case "num_favorites":
                    favoriteCount = jr.nextInt();
                    break;
                case "num_pages":
                    pageCount = jr.nextInt();
                    break;
                case "media_id":
                    if (jr.peek() == JsonToken.STRING) {
                        mediaId = Integer.parseInt(jr.nextString());
                    } else {
                        mediaId = jr.nextInt();
                    }
                    break;
                case "id":
                    id = jr.nextInt();
                    break;
                case "cover":
                    cover = new Page(ImageType.COVER, jr);
                    break;
                case "thumbnail":
                    thumbnail = new Page(ImageType.THUMBNAIL, jr);
                    break;
                case "pages":
                    int actualPage = 0;
                    jr.beginArray();
                    while (jr.hasNext())
                        pages.add(new Page(ImageType.PAGE, jr, actualPage++));
                    jr.endArray();
                    pages.trimToSize();
                    break;
                case "title":
                    readTitles(jr);
                    break;
                case "tags":
                    readTags(jr, persistTagsToDb);
                    break;
                case "error":
                    jr.skipValue();
                    valid = false;
                    break;
                default:
                    jr.skipValue();
                    break;
            }
        }
        jr.endObject();
    }

    private void setTitle(TitleType type, @Nullable String title) {
        titles[type.ordinal()] = title != null ? title : "";
    }

    private void readTitles(JsonReader jr) throws IOException {
        jr.beginObject();
        while (jr.peek() != JsonToken.END_OBJECT) {
            switch (jr.nextName()) {
                case "japanese":
                    setTitle(TitleType.JAPANESE, jr.peek() != JsonToken.NULL ? jr.nextString() : "");
                    break;
                case "english":
                    setTitle(TitleType.ENGLISH, jr.peek() != JsonToken.NULL ? jr.nextString() : "");
                    break;
                case "pretty":
                    setTitle(TitleType.PRETTY, jr.peek() != JsonToken.NULL ? jr.nextString() : "");
                    break;
                default:
                    jr.skipValue();
                    break;
            }
            if (jr.peek() == JsonToken.NULL) jr.skipValue();
        }
        jr.endObject();
    }

    private void readTags(JsonReader jr, boolean persistTagsToDb) throws IOException {
        List<Tag> batch = persistTagsToDb ? new ArrayList<>(16) : null;
        jr.beginArray();
        while (jr.hasNext()) {
            Tag createdTag = new Tag(jr);
            if (batch != null) batch.add(createdTag);
            tags.addTag(createdTag);
        }
        jr.endArray();
        if (batch != null && !batch.isEmpty()) {
            Queries.TagTable.insertAll(batch);
        }
        tags.sort((o1, o2) -> o2.getCount() - o1.getCount());
    }

    @NonNull
    public Date getUploadDate() {
        return uploadDate;
    }

    public int getFavoriteCount() {
        return favoriteCount;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getPageCount() {
        return pageCount;
    }

    public void setPageInfo(GalleryFolder folder) {
        this.pageCount = folder.getPageCount();
        if (pageCount > 0) {
            Uri firstPage = folder.getFirstPage().toUri();
            this.cover.setImagePath(firstPage);
            this.thumbnail.setImagePath(firstPage);
        }
    }

    public void setCheckedExt() {
        checkedExt = true;
    }

    public int getMediaId() {
        return mediaId;
    }

    public String getTitle(TitleType type) {
        return titles[type.ordinal()];
    }

    @NonNull
    public TagList getTags() {
        return tags;
    }

    @NonNull
    public Page getCover() {
        return cover;
    }

    @NonNull
    public Page getThumbnail() {
        return thumbnail;
    }

    public Page getPage(int index) {
        return pages.get(index);
    }

    @NonNull
    public ArrayList<Page> getPages() {
        return pages;
    }

    public boolean isValid() {
        return valid;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public boolean getCheckedExt() {
        return checkedExt;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeLong(uploadDate.getTime());
        dest.writeInt(favoriteCount);
        dest.writeInt(id);
        dest.writeInt(pageCount);
        dest.writeInt(mediaId);
        dest.writeStringArray(titles);
        dest.writeParcelable(tags, flags);
        dest.writeParcelable(cover, flags);
        dest.writeParcelable(thumbnail, flags);
        dest.writeTypedList(pages);
        dest.writeByte((byte) (valid ? 1 : 0));
    }

    private String truncateUrl(@Nullable Uri uri) {
        if (uri == null) return "";
        String output = uri.toString();
        int idx = output.lastIndexOf('/');
        return idx >= 0 ? output.substring(idx) : output;
    }

    public String createPagePath() {
        StringBuilder sb = new StringBuilder(64 + pages.size() * 12);
        sb.append(pages.size()).append(';')
            .append(truncateUrl(cover.getThumbnailPath())).append(';')
            .append(truncateUrl(thumbnail.getThumbnailPath())).append(';');
        if (pages.isEmpty()) return sb.toString();
        for (Page page : pages) {
            sb.append(truncateUrl(page.getImagePath())).append(';');
        }
        return sb.toString();
    }

    private void readPagePathNew(String path) {
        String[] parts = path.split(";");
        if (parts.length < 3) return;
        int pageCountParsed = Math.max(0, parts.length - 3);
        pages = new ArrayList<>(pageCountParsed);
        if (parts[1].startsWith("http")) {
            changedInfo = true;
            cover = new Page(ImageType.COVER, parts[1], null, 0);
            thumbnail = new Page(ImageType.THUMBNAIL, parts[2], null, 0);
            int absolutePage = 0;
            for (int i = 3; i < parts.length; i++) {
                pages.add(new Page(ImageType.PAGE, parts[i], null, absolutePage++));
            }
            return;
        }
        String host = Utility.getHost();
        String thumbPrefix = "https://t1." + host + "/galleries/" + mediaId;
        String imgPrefix = "https://i1." + host + "/galleries/" + mediaId;
        cover = new Page(ImageType.COVER, thumbPrefix + parts[1], null, 0);
        thumbnail = new Page(ImageType.THUMBNAIL, thumbPrefix + parts[2], null, 0);
        int absolutePage = 0;
        for (int i = 3; i < parts.length; i++) {
            pages.add(new Page(ImageType.PAGE, imgPrefix + parts[i], null, absolutePage++));
        }
    }

    private void readPagePath(@Nullable String path) {
        if (path != null && path.contains(";") && path.contains("/")) {
            readPagePathNew(path);
            return;
        }
        // Legacy pre-v2 compact format: never block caller/main thread with synchronous network join().
        changedInfo = false;
        valid = false;
    }

    @NonNull
    @Override
    public String toString() {
        return "GalleryData{id=" + id + ", pageCount=" + pageCount + ", mediaId=" + mediaId + ", valid=" + valid + '}';
    }
}
