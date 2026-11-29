package com.maxwai.nclientv3.api.comments;

import android.net.Uri;
import android.os.Build;
import android.os.Parcel;
import android.os.Parcelable;
import android.util.JsonReader;
import android.util.JsonToken;

import java.io.IOException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Date;

public class Comment implements Parcelable {
    public static final Creator<Comment> CREATOR = new Creator<>() {
        @Override
        public Comment createFromParcel(Parcel in) {
            return new Comment(in);
        }

        @Override
        public Comment[] newArray(int size) {
            return new Comment[size];
        }
    };
    private int id;
    private User poster;
    private Date postDate;
    private String body;

    public Comment(JsonReader reader) throws IOException {
        reader.beginObject();
        while (reader.peek() != JsonToken.END_OBJECT) {
            switch (reader.nextName()) {
                case "id":
                    if (reader.peek() == JsonToken.NULL) {
                        reader.nextNull();
                    } else {
                        id = reader.nextInt();
                    }
                    break;
                case "post_date":
                    JsonToken token = reader.peek();
                    if (token == JsonToken.NULL) {
                        reader.nextNull();
                    } else if (token == JsonToken.NUMBER) {
                        postDate = new Date(reader.nextLong() * 1000L);
                    } else if (token == JsonToken.STRING) {
                        postDate = parseDateString(reader.nextString());
                    } else {
                        reader.skipValue();
                    }
                    break;
                case "body":
                    if (reader.peek() == JsonToken.NULL) {
                        reader.nextNull();
                    } else {
                        body = reader.nextString();
                    }
                    break;
                case "poster":
                    if (reader.peek() == JsonToken.NULL) {
                        reader.nextNull();
                    } else {
                        poster = new User(reader);
                    }
                    break;
                default:
                    reader.skipValue();
                    break;
            }
        }
        reader.endObject();
    }

    private static Date parseDateString(String raw) {
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        try {
            return new Date(Long.parseLong(raw) * 1000L);
        } catch (NumberFormatException ignored) {
        }
        try {
            return Date.from(Instant.parse(raw));
        } catch (Exception ignored) {
        }
        try {
            return Date.from(OffsetDateTime.parse(raw).toInstant());
        } catch (Exception ignored) {
        }
        return null;
    }

    protected Comment(Parcel in) {
        id = in.readInt();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            poster = in.readParcelable(User.class.getClassLoader(), User.class);
        } else {
            poster = in.readParcelable(User.class.getClassLoader());
        }
        body = in.readString();
        postDate = new Date(in.readLong());
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeInt(id);
        dest.writeParcelable(poster, flags);
        dest.writeString(body);
        dest.writeLong(postDate != null ? postDate.getTime() : 0L);
    }

    public int getId() {
        return id;
    }

    public Date getPostDate() {
        return postDate;
    }

    public String getComment() {
        return body != null ? body : "";
    }

    public int getPosterId() {
        return poster != null ? poster.getId() : -1;
    }

    public String getUsername() {
        return poster != null ? poster.getUsername() : "Anonymous";
    }

    public Uri getAvatarUrl() {
        return poster != null ? poster.getAvatarUrl() : null;
    }
}
