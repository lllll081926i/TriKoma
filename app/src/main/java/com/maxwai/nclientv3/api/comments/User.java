package com.maxwai.nclientv3.api.comments;

import android.net.Uri;
import android.os.Parcel;
import android.os.Parcelable;
import android.util.JsonReader;
import android.util.JsonToken;

import com.maxwai.nclientv3.utility.Utility;

import java.io.IOException;
import java.util.Locale;

public class User implements Parcelable {
    public static final Creator<User> CREATOR = new Creator<>() {
        @Override
        public User createFromParcel(Parcel in) {
            return new User(in);
        }

        @Override
        public User[] newArray(int size) {
            return new User[size];
        }
    };
    private int id;
    private String username, avatarUrl;

    public User(JsonReader reader) throws IOException {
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
                case "username":
                    if (reader.peek() == JsonToken.NULL) {
                        reader.nextNull();
                    } else {
                        username = reader.nextString();
                    }
                    break;
                case "avatar_url":
                    if (reader.peek() == JsonToken.NULL) {
                        reader.nextNull();
                    } else {
                        avatarUrl = reader.nextString();
                    }
                    break;
                default:
                    reader.skipValue();
                    break;
            }
        }
        reader.endObject();
    }

    protected User(Parcel in) {
        id = in.readInt();
        username = in.readString();
        avatarUrl = in.readString();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeInt(id);
        dest.writeString(username);
        dest.writeString(avatarUrl);
    }

    public int getId() {
        return id;
    }

    public Uri getAvatarUrl() {
        if (avatarUrl == null || avatarUrl.isEmpty()) {
            return null;
        }
        if (avatarUrl.startsWith("http://") || avatarUrl.startsWith("https://")) {
            return Uri.parse(avatarUrl);
        }
        String normalized = avatarUrl.startsWith("/") ? avatarUrl.substring(1) : avatarUrl;
        return Uri.parse(String.format(Locale.US, "https://i.%s/%s", Utility.getHost(), normalized));
    }

    public String getUsername() {
        return username != null ? username : "Anonymous";
    }
}
