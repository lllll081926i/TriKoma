package com.maxwai.nclientv3.api.components;

import android.net.Uri;
import android.os.Parcel;
import android.os.Parcelable;
import android.util.JsonReader;
import android.util.JsonToken;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.maxwai.nclientv3.api.enums.ImageType;
import com.maxwai.nclientv3.components.classes.Size;
import com.maxwai.nclientv3.utility.Utility;

import java.io.IOException;

public class Page implements Parcelable {
    public static final Creator<Page> CREATOR = new Creator<>() {
        @Override
        public Page createFromParcel(Parcel in) {
            return new Page(in);
        }

        @Override
        public Page[] newArray(int size) {
            return new Page[size];
        }
    };
    private final int page;
    private final ImageType imageType;
    @Nullable
    private String rawPath;
    @Nullable
    private String rawThumbPath;
    @Nullable
    private transient volatile Uri cachedPathUri;
    @Nullable
    private transient volatile Uri cachedThumbUri;
    private int width;
    private int height;

    Page() {
        this.imageType = ImageType.PAGE;
        this.page = 0;
    }

    public Page(ImageType type, JsonReader reader) throws IOException {
        this(type, reader, 0);
    }

    public Page(ImageType type, Uri path) {
        this(type, path, null, 0);
    }

    public Page(ImageType type, @Nullable String rawPath, @Nullable String rawThumbPath, int page) {
        this.imageType = type;
        this.rawPath = rawPath;
        this.rawThumbPath = rawThumbPath;
        this.page = page;
    }

    public Page(ImageType type, @Nullable String rawPath, @Nullable String rawThumbPath, int page, int width, int height) {
        this.imageType = type;
        this.rawPath = rawPath;
        this.rawThumbPath = rawThumbPath;
        this.page = page;
        this.width = width;
        this.height = height;
    }

    public Page(ImageType type, Uri path, @Nullable Uri thumbPath, int page) {
        this.imageType = type;
        this.cachedPathUri = path;
        this.rawPath = path != null ? path.toString() : null;
        this.cachedThumbUri = thumbPath;
        this.rawThumbPath = thumbPath != null ? thumbPath.toString() : null;
        this.page = page;
    }

    public Page(ImageType type, JsonReader reader, int page) throws IOException {
        this.imageType = type;
        this.page = page;
        reader.beginObject();
        while (reader.peek() != JsonToken.END_OBJECT) {
            switch (reader.nextName()) {
                case "path":
                    rawPath = reader.nextString();
                    break;
                case "thumbnail":
                    rawThumbPath = reader.nextString();
                    break;
                case "width":
                    width = reader.nextInt();
                    break;
                case "height":
                    height = reader.nextInt();
                    break;
                default:
                    reader.skipValue();
                    break;
            }
        }
        reader.endObject();
    }

    protected Page(Parcel in) {
        page = in.readInt();
        width = in.readInt();
        height = in.readInt();
        rawPath = in.readString();
        String thumbString = in.readString();
        rawThumbPath = (thumbString == null || thumbString.isEmpty()) ? null : thumbString;
        imageType = ImageType.values()[in.readByte()];
    }

    @Nullable
    private static Uri resolveUri(@Nullable String raw, String subdomainPrefix) {
        if (raw == null || raw.isEmpty()) return null;
        if (raw.startsWith("http://") || raw.startsWith("https://") || raw.startsWith("file://") || raw.startsWith("content://")) {
            return Uri.parse(raw);
        }
        String trimmed = raw.startsWith("/") ? raw.substring(1) : raw;
        return Uri.parse("https://" + subdomainPrefix + "." + Utility.getHost() + "/" + trimmed);
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeInt(page);
        dest.writeInt(width);
        dest.writeInt(height);
        dest.writeString(rawPath == null ? "" : rawPath);
        dest.writeString(rawThumbPath == null ? "" : rawThumbPath);
        dest.writeByte((byte) (imageType == null ? ImageType.PAGE.ordinal() : imageType.ordinal()));
    }

    public Uri getImagePath() {
        Uri uri = cachedPathUri;
        if (uri == null) {
            String prefix = imageType == ImageType.PAGE ? "i1" : "t1";
            uri = resolveUri(rawPath, prefix);
            cachedPathUri = uri;
        }
        return uri;
    }

    public void setImagePath(Uri path) {
        this.cachedPathUri = path;
        this.rawPath = path != null ? path.toString() : null;
    }

    @NonNull
    public Uri getThumbnailPath() {
        if (rawThumbPath == null) {
            Uri img = getImagePath();
            return img != null ? img : Uri.EMPTY;
        }
        Uri uri = cachedThumbUri;
        if (uri == null) {
            uri = resolveUri(rawThumbPath, "t1");
            cachedThumbUri = uri;
        }
        return uri != null ? uri : Uri.EMPTY;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public Size getSize() {
        return new Size(width, height);
    }

    @NonNull
    @Override
    public String toString() {
        return "Page{" +
            "page=" + page +
            ", path=" + rawPath +
            ", thumbPath=" + rawThumbPath +
            ", imageType=" + imageType +
            ", size=" + width + "x" + height +
            '}';
    }
}
