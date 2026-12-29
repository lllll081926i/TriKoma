package com.trikoma.app.api.components;

import android.os.Parcel;
import android.os.Parcelable;

import com.trikoma.app.api.enums.TagStatus;
import com.trikoma.app.api.enums.TagType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class TagList implements Parcelable {

    public static final Creator<TagList> CREATOR = new Creator<>() {
        @Override
        public TagList createFromParcel(Parcel in) {
            return new TagList(in);
        }

        @Override
        public TagList[] newArray(int size) {
            return new TagList[size];
        }
    };
    private final Tags[] tagList = new Tags[TagType.values.length];

    protected TagList(Parcel in) {
        ArrayList<Tag> list = new ArrayList<>();
        in.readTypedList(list, Tag.CREATOR);
        addTags(list);
    }

    public TagList() {
        // Buckets are allocated lazily in addTag() to save ~8 ArrayList allocations per card
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeTypedList(getAllTagsList());
    }

    public Set<Tag> getAllTagsSet() {
        int total = 0;
        for (Tags t : tagList) if (t != null) total += t.size();
        HashSet<Tag> tags = new HashSet<>(Math.max(4, total * 4 / 3 + 1));
        for (Tags t : tagList) if (t != null) tags.addAll(t);
        return tags;
    }

    public List<Tag> getAllTagsList() {
        int total = 0;
        for (Tags t : tagList) if (t != null) total += t.size();
        List<Tag> tags = new ArrayList<>(total);
        for (Tags t : tagList) if (t != null) tags.addAll(t);
        return tags;
    }

    public int getCount(TagType type) {
        Tags bucket = tagList[type.getId()];
        return bucket == null ? 0 : bucket.size();
    }

    public Tag getTag(TagType type, int index) {
        return tagList[type.getId()].get(index);
    }

    public void addTag(Tag tag) {
        if (tag == null || tag.getType() == null) return;
        int id = tag.getType().getId();
        Tags bucket = tagList[id];
        if (bucket == null) {
            bucket = new Tags(tag.getType() == TagType.TAG ? 6 : 2);
            tagList[id] = bucket;
        }
        bucket.add(tag);
    }

    public void addTags(Collection<? extends Tag> tags) {
        for (Tag t : tags) addTag(t);
    }

    public List<Tag> retrieveForType(TagType type) {
        Tags bucket = tagList[type.getId()];
        return bucket == null ? java.util.Collections.emptyList() : bucket;
    }

    public void sort(Comparator<Tag> comparator) {
        for (Tags t : tagList) if (t != null) t.sort(comparator);
    }

    public boolean hasTag(Tag tag) {
        if (tag == null || tag.getType() == null) return false;
        Tags bucket = tagList[tag.getType().getId()];
        return bucket != null && bucket.contains(tag);
    }

    public boolean hasTags(Collection<Tag> tags) {
        for (Tag tag : tags) {
            if (hasTag(tag) == (tag.getStatus() == TagStatus.AVOIDED)) {
                return false;
            }
        }
        return true;
    }

    public static boolean matchesIds(Set<Integer> ids, Collection<Tag> conditions) {
        for (Tag condition : conditions) {
            if (ids.contains(condition.getId()) == (condition.getStatus() == TagStatus.AVOIDED)) return false;
        }
        return true;
    }

    public static class Tags extends ArrayList<Tag> {

        public Tags() {
            super(2);
        }

        public Tags(int initialCapacity) {
            super(initialCapacity);
        }

    }
}
