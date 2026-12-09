package com.maxwai.nclientv3.api.components;


import android.os.Parcel;
import android.os.Parcelable;
import android.util.JsonReader;
import android.util.JsonToken;
import android.util.JsonWriter;

import androidx.annotation.NonNull;

import com.maxwai.nclientv3.api.enums.TagStatus;
import com.maxwai.nclientv3.api.enums.TagType;

import java.io.IOException;

@SuppressWarnings("unused")
public class Tag implements Parcelable {
    public static final Creator<Tag> CREATOR = new Creator<>() {
        @Override
        public Tag createFromParcel(Parcel in) {
            return new Tag(in);
        }

        @Override
        public Tag[] newArray(int size) {
            return new Tag[size];
        }
    };
    private String name;
    private int count, id;
    private TagType type;
    private TagStatus status = TagStatus.DEFAULT;

    public Tag(String text) {
        int c1 = text.indexOf(',');
        int c2 = text.indexOf(',', c1 + 1);
        int c3 = text.indexOf(',', c2 + 1);
        this.count = Integer.parseInt(text.substring(0, c1));
        this.id = Integer.parseInt(text.substring(c1 + 1, c2));
        this.type = TagType.values[Integer.parseInt(text.substring(c2 + 1, c3))];
        this.name = text.substring(c3 + 1);
    }

    public Tag(String name, int count, int id, TagType type, TagStatus status) {
        this.name = name;
        this.count = count;
        this.id = id;
        this.type = type;
        this.status = status;
    }

    public Tag(JsonReader jr) throws IOException {
        jr.beginObject();
        while (jr.peek() != JsonToken.END_OBJECT) {
            switch (jr.nextName()) {
                case "count":
                    count = jr.nextInt();
                    break;
                case "type":
                    type = TagType.typeByName(jr.nextString());
                    break;
                case "id":
                    id = jr.nextInt();
                    break;
                case "name":
                    name = jr.nextString();
                    break;
                case "slug":
                    jr.skipValue();
                    break;
                default:
                    jr.skipValue();
                    break;
            }
        }
        jr.endObject();
    }

    private Tag(Parcel in) {
        name = in.readString();
        count = in.readInt();
        id = in.readInt();
        int typeId = in.readByte() & 0xFF;
        type = (typeId >= 0 && typeId < TagType.values.length) ? TagType.values[typeId] : TagType.UNKNOWN;
        status = TagStatus.values()[in.readByte()];
    }

    public String toQueryTag(TagStatus status) {
        StringBuilder builder = new StringBuilder();
        if (status == TagStatus.AVOIDED)
            builder.append('-');
        builder
            .append(type.getSingle())
            .append(':')
            .append('"')
            .append(name)
            .append('"');
        return builder.toString();
    }

    public String toQueryTag() {
        return toQueryTag(status);
    }

    public String getName() {
        return name;
    }

    public int getCount() {
        return count;
    }

    public TagStatus getStatus() {
        return status;
    }

    public void setStatus(TagStatus status) {
        this.status = status;
    }

    public int getId() {
        return id;
    }

    public TagStatus updateStatus() {
        switch (status) {
            case AVOIDED:
                return status = TagStatus.DEFAULT;
            case DEFAULT:
                return status = TagStatus.ACCEPTED;
            case ACCEPTED:
                return status = TagStatus.AVOIDED;
        }
        return null;
    }

    void writeJson(JsonWriter writer) throws IOException {
        writer.beginObject();
        writer.name("count").value(count);
        writer.name("type").value(getTypeSingleName());
        writer.name("id").value(id);
        writer.name("name").value(name);
        writer.endObject();
    }

    public TagType getType() {
        return type;
    }

    public String getTypeSingleName() {
        return type.getSingle();
    }


    @NonNull
    @Override
    public String toString() {
        return "Tag{" +
            "name='" + name + '\'' +
            ", count=" + count +
            ", id=" + id +
            ", type=" + type +
            ", status=" + status +
            '}';
    }

    public String toScrapedString() {
        return new StringBuilder(32)
            .append(count).append(',')
            .append(id).append(',')
            .append(type.getId()).append(',')
            .append(name)
            .toString();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        Tag tag = (Tag) o;

        return id == tag.id;
    }

    @Override
    public int hashCode() {
        return id;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel parcel, int flags) {
        parcel.writeString(name);
        parcel.writeInt(count);
        parcel.writeInt(id);
        parcel.writeByte(type != null ? type.getId() : TagType.UNKNOWN.getId());
        parcel.writeByte((byte) status.ordinal());
    }
}
