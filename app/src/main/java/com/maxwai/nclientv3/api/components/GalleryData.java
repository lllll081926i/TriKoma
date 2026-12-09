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
import com.maxwai.nclientv3.api.enums.TitleType;
import com.maxwai.nclientv3.async.database.Queries;
import com.maxwai.nclientv3.files.GalleryFolder;
import com.maxwai.nclientv3.utility.Utility;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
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
    private Date uploadDate = new Date(0);
    private int favoriteCount, id, pageCount, mediaId;
    @NonNull
    private String[] titles = new String[]{"", "", ""};
    @NonNull
    private TagList tags = new TagList();
    @NonNull
    private Page cover = new Page(), thumbnail = new Page();
    @NonNull
    private ArrayList<Page> pages = new ArrayList<>();
    private boolean valid = true;
    private boolean checkedExt = false;
    private boolean changedInfo = false;
    private boolean isDeleted = false;

    private GalleryData() {
    }

    public GalleryData(JsonReader jr) throws IOException {
        this(jr, true);
    }

    public GalleryData(JsonReader jr, boolean persistTagsToDb) throws IOException {
        parseJSON(jr, persistTagsToDb);
    }

    public GalleryData(@Nullable Context ignored, Cursor cursor, @NonNull TagList tagList) {
        id = cursor.getInt(Queries.getColumnFromName(cursor, Queries.GalleryTable.IDGALLERY));
        mediaId = cursor.getInt(Queries.getColumnFromName(cursor, Queries.GalleryTable.MEDIAID));
        favoriteCount = cursor.getInt(Queries.getColumnFromName(cursor, Queries.GalleryTable.FAVORITE_COUNT));

        titles[TitleType.JAPANESE.ordinal()] = cursor.getString(Queries.getColumnFromName(cursor, Queries.GalleryTable.TITLE_JP));
        titles[TitleType.PRETTY.ordinal()] = cursor.getString(Queries.getColumnFromName(cursor, Queries.GalleryTable.TITLE_PRETTY));
        titles[TitleType.ENGLISH.ordinal()] = cursor.getString(Queries.getColumnFromName(cursor, Queries.GalleryTable.TITLE_ENG));

        uploadDate = new Date(cursor.getLong(Queries.getColumnFromName(cursor, Queries.GalleryTable.UPLOAD)));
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

    public boolean isDeleted() {
        return isDeleted;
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
        if (parts[1].startsWith("http")) {
            changedInfo = true;
            cover = new Page(ImageType.COVER, Uri.parse(parts[1]));
            thumbnail = new Page(ImageType.THUMBNAIL, Uri.parse(parts[2]));
            int absolutePage = 0;
            for (int i = 3; i < parts.length; i++) {
                pages.add(new Page(ImageType.PAGE, Uri.parse(parts[i]), null, absolutePage++));
            }
            return;
        }
        String host = Utility.getHost();
        cover = new Page(ImageType.COVER, Uri.parse("https://t1." + host + "/galleries/" + mediaId + parts[1]));
        thumbnail = new Page(ImageType.THUMBNAIL, Uri.parse("https://t1." + host + "/galleries/" + mediaId + parts[2]));
        int absolutePage = 0;
        for (int i = 3; i < parts.length; i++) {
            pages.add(new Page(ImageType.PAGE, Uri.parse("https://i1." + host + "/galleries/" + mediaId + parts[i]), null, absolutePage++));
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
