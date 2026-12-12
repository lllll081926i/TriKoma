package com.maxwai.nclientv3.api;

import android.annotation.SuppressLint;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Parcel;
import android.util.SparseArray;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.maxwai.nclientv3.api.components.Gallery;
import com.maxwai.nclientv3.api.components.GalleryData;
import com.maxwai.nclientv3.api.components.GenericGallery;
import com.maxwai.nclientv3.api.components.Tag;
import com.maxwai.nclientv3.api.components.TagList;
import com.maxwai.nclientv3.api.enums.Language;
import com.maxwai.nclientv3.api.enums.TagStatus;
import com.maxwai.nclientv3.api.enums.TagType;
import com.maxwai.nclientv3.async.database.Queries;
import com.maxwai.nclientv3.components.classes.Size;
import com.maxwai.nclientv3.files.GalleryFolder;
import com.maxwai.nclientv3.settings.Global;
import com.maxwai.nclientv3.utility.LogUtility;
import com.maxwai.nclientv3.utility.Utility;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Collection;

public class SimpleGallery extends GenericGallery {
    public static final Creator<SimpleGallery> CREATOR = new Creator<>() {
        @Override
        public SimpleGallery createFromParcel(Parcel in) {
            return new SimpleGallery(in);
        }

        @Override
        public SimpleGallery[] newArray(int size) {
            return new SimpleGallery[size];
        }
    };
    private final String title;
    private final Uri thumbnail;
    private final int id, mediaId, pageCount;
    private Language language = Language.UNKNOWN;
    private TagList tags;

    public SimpleGallery(Parcel in) {
        title = in.readString();
        id = in.readInt();
        mediaId = in.readInt();
        pageCount = in.readInt();
        String thumbStr = in.readString();
        thumbnail = (thumbStr == null || thumbStr.isEmpty()) ? Uri.EMPTY : Uri.parse(thumbStr);
        language = Language.values()[in.readByte()];
        tags = new TagList();
    }

    @SuppressLint("Range")
    public SimpleGallery(Cursor c) {
        title = c.getString(c.getColumnIndex(Queries.HistoryTable.TITLE));
        id = c.getInt(c.getColumnIndex(Queries.HistoryTable.ID));
        mediaId = c.getInt(c.getColumnIndex(Queries.HistoryTable.MEDIAID));
        pageCount = 0;
        thumbnail = Uri.parse(c.getString(c.getColumnIndex(Queries.HistoryTable.THUMB)));
    }

    public SimpleGallery(String title, int id, int mediaId, Uri thumbnail, Language language, TagList tags) {
        this(title, id, mediaId, 0, thumbnail, language, tags);
    }

    public SimpleGallery(String title, int id, int mediaId, int pageCount, Uri thumbnail, Language language, TagList tags) {
        this.title = title;
        this.id = id;
        this.mediaId = mediaId;
        this.pageCount = Math.max(0, pageCount);
        this.thumbnail = thumbnail;
        this.language = language != null ? language : Language.UNKNOWN;
        this.tags = tags != null ? tags : new TagList();
    }

    public SimpleGallery(Gallery gallery) {
        title = gallery.getTitle();
        mediaId = gallery.getMediaId();
        id = gallery.getId();
        pageCount = gallery.getPageCount();
        thumbnail = gallery.getThumbnail();
    }

    /**
     * Create a SimpleGallery from API v2 GalleryListItem JSON.
     * v2 list items have: id, media_id(string), thumbnail(path string),
     * english_title, japanese_title, tag_ids(int array), num_pages
     */
    public static SimpleGallery fromV2ListItem(Context context, JSONObject json) throws JSONException {
        return fromV2ListItem(context, json, null, true);
    }

    public static SimpleGallery fromV2ListItem(
        @Nullable Context context,
        JSONObject json,
        @Nullable SparseArray<Tag> preloadedTags,
        boolean updateMaxIdImmediately
    ) throws JSONException {
        int id = json.getInt("id");
        int mediaId;
        try {
            mediaId = Integer.parseInt(json.getString("media_id"));
        } catch (NumberFormatException e) {
            mediaId = 0;
        }
        String englishTitle = json.optString("english_title", "");
        String japaneseTitle = json.optString("japanese_title", "");
        int numPages = json.optInt("num_pages", 0);
        JSONObject titleObj = json.optJSONObject("title");
        com.maxwai.nclientv3.api.enums.TitleType prefType = Global.getTitleType();
        String title;
        if (titleObj != null) {
            String pretty = titleObj.optString("pretty", "");
            String english = titleObj.optString("english", "");
            String japanese = titleObj.optString("japanese", "");
            if (prefType == com.maxwai.nclientv3.api.enums.TitleType.JAPANESE && !japanese.isEmpty()) {
                title = japanese;
            } else if (prefType == com.maxwai.nclientv3.api.enums.TitleType.ENGLISH && !english.isEmpty()) {
                title = english;
            } else {
                title = !pretty.isEmpty() ? pretty : (!english.isEmpty() ? english : japanese);
            }
        } else {
            if (prefType == com.maxwai.nclientv3.api.enums.TitleType.JAPANESE && !japaneseTitle.isEmpty()) {
                title = japaneseTitle;
            } else {
                title = !englishTitle.isEmpty() ? englishTitle : japaneseTitle;
            }
        }
        String thumbPath = json.optString("thumbnail", "");
        JSONArray tagIdsArr = json.optJSONArray("tag_ids");
        TagList tags;
        Language language = Language.UNKNOWN;
        if (tagIdsArr != null && tagIdsArr.length() > 0) {
            if (preloadedTags != null) {
                tags = new TagList();
                for (int i = 0; i < tagIdsArr.length(); i++) {
                    Tag t = preloadedTags.get(tagIdsArr.getInt(i));
                    if (t != null) tags.addTag(t);
                }
            } else {
                StringBuilder sb = new StringBuilder(tagIdsArr.length() * 6);
                for (int i = 0; i < tagIdsArr.length(); i++) {
                    if (i > 0) sb.append(',');
                    sb.append(tagIdsArr.getInt(i));
                }
                tags = Queries.TagTable.getTagsFromListOfInt(sb.toString());
            }
            language = Gallery.loadLanguage(tags);
        } else {
            JSONArray tagsArray = json.optJSONArray("tags");
            if (tagsArray != null && tagsArray.length() > 0) {
                tags = new TagList();
                java.util.ArrayList<Tag> batch = new java.util.ArrayList<>(tagsArray.length());
                for (int i = 0; i < tagsArray.length(); i++) {
                    JSONObject tagObj = tagsArray.getJSONObject(i);
                    Tag tag = new Tag(
                        tagObj.getString("name"),
                        tagObj.optInt("count", 0),
                        tagObj.getInt("id"),
                        TagType.typeByName(tagObj.getString("type")),
                        TagStatus.DEFAULT
                    );
                    tags.addTag(tag);
                    batch.add(tag);
                }
                Queries.TagTable.insertAll(batch);
                language = Gallery.loadLanguage(tags);
            } else {
                tags = new TagList();
            }
        }
        if (updateMaxIdImmediately && context != null && id > Global.getMaxId()) {
            Global.updateMaxId(context, id);
        }
        Uri thumbUri;
        if (thumbPath.startsWith("http://") || thumbPath.startsWith("https://")) {
            thumbUri = Uri.parse(thumbPath);
        } else {
            String trimmed = thumbPath.startsWith("/") ? thumbPath.substring(1) : thumbPath;
            thumbUri = Uri.parse("https://t1." + Utility.getHost() + "/" + trimmed);
        }
        return new SimpleGallery(title, id, mediaId, numPages, thumbUri, language, tags);
    }

    public boolean hasTags(Collection<Tag> tags) {
        return this.tags != null && this.tags.hasTags(tags);
    }

    public Language getLanguage() {
        return language;
    }

    public boolean hasIgnoredTags(String s) {
        if (tags == null || s == null || s.isEmpty()) return false;
        for (TagType type : TagType.values) {
            int count = tags.getCount(type);
            for (int i = 0; i < count; i++) {
                Tag t = tags.getTag(type, i);
                if (s.contains(t.toQueryTag(TagStatus.AVOIDED))) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public int getId() {
        return id;
    }

    @Override
    public Type getType() {
        return Type.SIMPLE;
    }

    @Override
    public int getPageCount() {
        return pageCount;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SimpleGallery that = (SimpleGallery) o;
        return id == that.id;
    }

    @Override
    public int hashCode() {
        return id;
    }

    @Override
    public boolean isValid() {
        return id > 0;
    }

    @Override
    @NonNull
    public String getTitle() {
        return title;
    }

    @Override
    public Size getMaxSize() {
        return null;
    }

    @Override
    public Size getMinSize() {
        return null;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(title);
        dest.writeInt(id);
        dest.writeInt(mediaId);
        dest.writeInt(pageCount);
        dest.writeString(thumbnail != null ? thumbnail.toString() : "");
        dest.writeByte((byte) language.ordinal());
        //TAGS AREN'T WRITTEN
    }

    public Uri getThumbnail() {
        return thumbnail;
    }

    public TagList getTagList() {
        return tags;
    }

    public int getMediaId() {
        return mediaId;
    }

    @Override
    public GalleryFolder getGalleryFolder() {
        return null;
    }

    @NonNull
    @Override
    public String toString() {
        return "SimpleGallery{" +
            "language=" + language +
            ", title='" + title + '\'' +
            ", thumbnail=" + thumbnail +
            ", id=" + id +
            ", mediaId=" + mediaId +
            '}';
    }

    @Override
    public boolean hasGalleryData() {
        return false;
    }

    @Override
    public GalleryData getGalleryData() {
        return null;
    }
}
