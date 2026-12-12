package com.maxwai.nclientv3.api.components;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Parcel;
import android.util.JsonReader;
import android.util.JsonWriter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.maxwai.nclientv3.api.SimpleGallery;
import com.maxwai.nclientv3.api.enums.Language;
import com.maxwai.nclientv3.api.enums.SpecialTagIds;
import com.maxwai.nclientv3.api.enums.TagStatus;
import com.maxwai.nclientv3.api.enums.TagType;
import com.maxwai.nclientv3.api.enums.TitleType;
import com.maxwai.nclientv3.async.database.Queries;
import com.maxwai.nclientv3.components.classes.Size;
import com.maxwai.nclientv3.files.GalleryFolder;
import com.maxwai.nclientv3.files.PageFile;
import com.maxwai.nclientv3.settings.Global;
import com.maxwai.nclientv3.utility.LogUtility;

import org.json.JSONObject;

import java.io.IOException;
import java.io.StringReader;
import java.io.Writer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

public class Gallery extends GenericGallery {
    private static final Pattern INVALID_PATH_CHARS = Pattern.compile("[/|\\\\*\"'?:<>\\s]+");
    public static final Creator<Gallery> CREATOR = new Creator<>() {
        @Override
        public Gallery createFromParcel(Parcel in) {
            LogUtility.d("Reading to parcel");
            return new Gallery(in);
        }

        @Override
        public Gallery[] newArray(int size) {
            return new Gallery[size];
        }
    };
    @NonNull
    private final GalleryData galleryData;
    @Nullable
    private volatile GalleryFolder folder;
    private volatile boolean folderResolved;
    private final boolean onlineFavorite;
    private final boolean relatedLoaded;
    private List<SimpleGallery> related;
    private Language language = Language.UNKNOWN;
    private Size maxSize, minSize;

    public Gallery(Context context, String json, List<SimpleGallery> relatedList, boolean isFavorite) throws IOException {
        JsonReader reader = new JsonReader(new StringReader(json));
        this.relatedLoaded = relatedList != null;
        this.related = relatedList != null ? relatedList : Collections.emptyList();
        this.maxSize = new Size(0, 0);
        this.minSize = new Size(Integer.MAX_VALUE, Integer.MAX_VALUE);
        galleryData = new GalleryData(reader, true);
        folder = GalleryFolder.fromId(context, galleryData.getId());
        folderResolved = true;
        calculateSizes(galleryData);
        language = loadLanguage(getTags());
        onlineFavorite = isFavorite;
    }

    public Gallery(Context context, @NonNull JSONObject json, List<SimpleGallery> relatedList, boolean isFavorite) {
        this.relatedLoaded = relatedList != null;
        this.related = relatedList != null ? relatedList : Collections.emptyList();
        this.maxSize = new Size(0, 0);
        this.minSize = new Size(Integer.MAX_VALUE, Integer.MAX_VALUE);
        galleryData = new GalleryData(json, true);
        folder = GalleryFolder.fromId(context, galleryData.getId());
        folderResolved = true;
        calculateSizes(galleryData);
        language = loadLanguage(getTags());
        onlineFavorite = isFavorite;
    }

    public Gallery(Context context, Cursor cursor, TagList tags) {
        maxSize = new Size(
            cursor.getInt(Queries.getColumnFromName(cursor, Queries.GalleryTable.MAX_WIDTH)),
            cursor.getInt(Queries.getColumnFromName(cursor, Queries.GalleryTable.MAX_HEIGHT))
        );
        minSize = new Size(
            cursor.getInt(Queries.getColumnFromName(cursor, Queries.GalleryTable.MIN_WIDTH)),
            cursor.getInt(Queries.getColumnFromName(cursor, Queries.GalleryTable.MIN_HEIGHT))
        );
        galleryData = new GalleryData(context, cursor, tags);
        // Lazy folder resolution avoids O(N*D) filesystem scans when reading rows from SQLite
        folder = null;
        folderResolved = false;
        related = Collections.emptyList();
        relatedLoaded = false;
        this.language = loadLanguage(tags);
        onlineFavorite = false;
    }

    private Gallery() {
        onlineFavorite = false;
        galleryData = GalleryData.fakeData();
        folder = null;
        folderResolved = true;
        related = Collections.emptyList();
        relatedLoaded = false;
        maxSize = new Size(0, 0);
        minSize = new Size(0, 0);
    }

    public Gallery(Parcel in) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            maxSize = in.readParcelable(Size.class.getClassLoader(), Size.class);
            minSize = in.readParcelable(Size.class.getClassLoader(), Size.class);
            galleryData = Objects.requireNonNull(in.readParcelable(GalleryData.class.getClassLoader(), GalleryData.class));
            folder = in.readParcelable(GalleryFolder.class.getClassLoader(), GalleryFolder.class);
        } else {
            maxSize = in.readParcelable(Size.class.getClassLoader());
            minSize = in.readParcelable(Size.class.getClassLoader());
            galleryData = Objects.requireNonNull(in.readParcelable(GalleryData.class.getClassLoader()));
            folder = in.readParcelable(GalleryFolder.class.getClassLoader());
        }
        folderResolved = folder != null;
        related = new ArrayList<>();
        in.readTypedList(related, SimpleGallery.CREATOR);
        relatedLoaded = !related.isEmpty();
        onlineFavorite = in.readByte() == 1;
        language = loadLanguage(getTags());
    }

    public static String getPathTitle(@Nullable String title, @NonNull String defaultValue) {
        if (title == null) return defaultValue;
        return INVALID_PATH_CHARS.matcher(title).replaceAll(" ").trim();
    }

    public static String getPathTitle(@Nullable String title) {
        return getPathTitle(title, "");
    }

    public static Language loadLanguage(TagList tags) {
        for (Tag tag : tags.retrieveForType(TagType.LANGUAGE)) {
            switch (tag.getId()) {
                case SpecialTagIds.LANGUAGE_JAPANESE:
                    return Language.JAPANESE;
                case SpecialTagIds.LANGUAGE_ENGLISH:
                    return Language.ENGLISH;
                case SpecialTagIds.LANGUAGE_CHINESE:
                    return Language.CHINESE;
            }
        }
        return Language.UNKNOWN;
    }

    public static Gallery emptyGallery() {
        return new Gallery();
    }

    private void calculateSizes(GalleryData galleryData) {
        for (Page page : galleryData.getPages()) {
            int w = page.getWidth();
            int h = page.getHeight();
            if (w > maxSize.getWidth()) maxSize.setWidth(w);
            if (h > maxSize.getHeight()) maxSize.setHeight(h);
            if (w < minSize.getWidth()) minSize.setWidth(w);
            if (h < minSize.getHeight()) minSize.setHeight(h);
        }
    }

    public boolean isOnlineFavorite() {
        return onlineFavorite;
    }

    @NonNull
    public String getPathTitle() {
        return getPathTitle(getTitle());
    }

    public Uri getCover() {
        if (Global.getDownloadPolicy() == Global.DataUsageType.THUMBNAIL) return getThumbnail();
        return galleryData.getCover().getThumbnailPath();
    }

    public Uri getThumbnail() {
        return galleryData.getThumbnail().getThumbnailPath();
    }

    private @Nullable
    Uri getFileUri(int page) {
        GalleryFolder resolved = getGalleryFolder();
        if (resolved == null) return null;
        PageFile f = resolved.getPage(page + 1);
        if (f == null) return null;
        return f.toUri();
    }

    public Uri getPageUrl(int page) {
        if (Global.getDownloadPolicy() == Global.DataUsageType.THUMBNAIL) return getLowPage(page);
        Uri uri = getFileUri(page);
        if (uri != null) return uri;
        return getHighPage(page);
    }

    public Uri getHighPage(int page) {
        return getPage(page).getImagePath();
    }

    public Uri getLowPage(int page) {
        Uri uri = getFileUri(page);
        if (uri != null) return uri;
        return getPage(page).getThumbnailPath();
    }

    private Page getPage(int index) {
        return galleryData.getPage(index);
    }

    public SimpleGallery toSimpleGallery() {
        return new SimpleGallery(this);
    }

    public boolean isRelatedLoaded() {
        return relatedLoaded;
    }

    public List<SimpleGallery> getRelated() {
        return related;
    }

    @Override
    public boolean isValid() {
        return galleryData.isValid();
    }

    @Override
    public Size getMaxSize() {
        return maxSize;
    }

    @Override
    public Size getMinSize() {
        return minSize;
    }

    @Override
    public GalleryFolder getGalleryFolder() {
        if (!folderResolved) {
            folder = GalleryFolder.fromId(null, galleryData.getId());
            folderResolved = true;
        }
        return folder;
    }

    @NonNull
    @Override
    public String getTitle() {
        String x = getTitle(Global.getTitleType());
        if (x.length() > 2) return x;
        if ((x = getTitle(TitleType.PRETTY)).length() > 2) return x;
        if ((x = getTitle(TitleType.ENGLISH)).length() > 2) return x;
        if ((x = getTitle(TitleType.JAPANESE)).length() > 2) return x;
        return "Unnamed";
    }

    public String getTitle(TitleType x) {
        return galleryData.getTitle(x);
    }

    public Language getLanguage() {
        return language;
    }

    public Date getUploadDate() {
        return galleryData.getUploadDate();
    }

    public int getFavoriteCount() {
        return galleryData.getFavoriteCount();
    }

    @Override
    public int getId() {
        return galleryData.getId();
    }

    public TagList getTags() {
        return galleryData.getTags();
    }

    @Override
    public int getPageCount() {
        return galleryData.getPageCount();
    }

    @Override
    public Type getType() {
        return Type.COMPLETE;
    }

    public int getMediaId() {
        return galleryData.getMediaId();
    }

    public boolean hasIgnoredTags(Set<Tag> s) {
        for (Tag t : getTags().getAllTagsSet())
            if (s.contains(t)) {
                LogUtility.d("Found: " + s + ",," + t.toQueryTag());
                return true;
            }
        return false;
    }

    public boolean hasIgnoredTags() {
        Set<Tag> tags = new HashSet<>(Queries.TagTable.getAllStatus(TagStatus.AVOIDED));
        if (Global.removeAvoidedGalleries())
            tags.addAll(Queries.TagTable.getAllOnlineBlacklisted());
        return hasIgnoredTags(tags);
    }

    @Override
    public boolean hasGalleryData() {
        return true;
    }

    @NonNull
    @Override
    public GalleryData getGalleryData() {
        return galleryData;
    }

    public void jsonWrite(Writer ww) throws IOException {
        //images aren't saved
        JsonWriter writer = new JsonWriter(ww);
        writer.beginObject();
        writer.name("id").value(getId());
        writer.name("media_id").value(getMediaId());
        writer.name("upload_date").value(getUploadDate().getTime() / 1000);
        writer.name("num_favorites").value(getFavoriteCount());
        toJsonTitle(writer);
        toJsonTags(writer);

        writer.endObject();
        writer.flush();
    }

    private void toJsonTags(JsonWriter writer) throws IOException {
        writer.name("tags");
        writer.beginArray();
        for (Tag t : getTags().getAllTagsSet())
            t.writeJson(writer);
        writer.endArray();
    }

    private void toJsonTitle(JsonWriter writer) throws IOException {
        String title;
        writer.name("title");
        writer.beginObject();
        if ((title = getTitle(TitleType.JAPANESE)) != null)
            writer.name("japanese").value(title);
        if ((title = getTitle(TitleType.PRETTY)) != null)
            writer.name("pretty").value(title);
        if ((title = getTitle(TitleType.ENGLISH)) != null)
            writer.name("english").value(title);
        writer.endObject();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeParcelable(maxSize, flags);
        dest.writeParcelable(minSize, flags);
        dest.writeParcelable(galleryData, flags);
        dest.writeParcelable(folder, flags);
        dest.writeTypedList(related);
        dest.writeByte((byte) (onlineFavorite ? 1 : 0));
    }

    @NonNull
    @Override
    public String toString() {
        return "Gallery{" +
            "galleryData=" + galleryData +
            ", language=" + language +
            ", maxSize=" + maxSize +
            ", minSize=" + minSize +
            ", onlineFavorite=" + onlineFavorite +
            '}';
    }
}
