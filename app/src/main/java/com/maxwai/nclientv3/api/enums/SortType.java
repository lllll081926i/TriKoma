package com.maxwai.nclientv3.api.enums;

import androidx.annotation.Nullable;

import com.maxwai.nclientv3.R;

public enum SortType {
    RECENT_ALL_TIME(R.string.sort_recent, null),
    POPULAR_ALL_TIME(R.string.sort_popular_all_time, "popular"),
    POPULAR_WEEKLY(R.string.sort_popular_week, "popular-week"),
    POPULAR_DAILY(R.string.sort_popular_day, "popular-today"),
    POPULAR_MONTH(R.string.sort_popoular_month, "popular-month");


    private final int nameId;
    @Nullable
    private final String urlAddition;

    SortType(int nameId, @Nullable String urlAddition) {
        this.nameId = nameId;
        this.urlAddition = urlAddition;
    }


    public static SortType findFromAddition(@Nullable String addition) {
        if (addition == null || addition.isEmpty())
            return SortType.RECENT_ALL_TIME;

        // Check exact match first, then longest-prefix contains match so "popular-week" is never hijacked by "popular".
        SortType bestMatch = null;
        int bestLen = 0;
        for (SortType t : SortType.values()) {
            String url = t.getUrlAddition();
            if (url == null) continue;
            if (addition.equals(url)) return t;
            if (addition.contains(url) && url.length() > bestLen) {
                bestMatch = t;
                bestLen = url.length();
            }
        }

        return bestMatch != null ? bestMatch : SortType.RECENT_ALL_TIME;
    }

    public int getNameId() {
        return nameId;
    }

    @Nullable
    public String getUrlAddition() {
        return urlAddition;
    }
}
