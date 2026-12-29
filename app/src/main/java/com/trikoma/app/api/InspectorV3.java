package com.trikoma.app.api;

import android.content.Context;
import android.os.Build;
import android.os.Parcel;
import android.os.Parcelable;
import android.util.SparseArray;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.trikoma.app.api.components.Gallery;
import com.trikoma.app.api.components.GenericGallery;
import com.trikoma.app.api.components.Ranges;
import com.trikoma.app.api.components.Tag;
import com.trikoma.app.api.components.TagList;
import com.trikoma.app.api.enums.ApiRequestType;
import com.trikoma.app.api.enums.Language;
import com.trikoma.app.api.enums.SortType;
import com.trikoma.app.api.enums.SpecialTagIds;
import com.trikoma.app.api.enums.TagStatus;
import com.trikoma.app.api.enums.TagType;
import com.trikoma.app.api.local.LocalGallery;
import com.trikoma.app.async.database.Queries;
import com.trikoma.app.settings.Global;
import com.trikoma.app.settings.Login;
import com.trikoma.app.utility.LogUtility;
import com.trikoma.app.utility.Utility;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.net.URLEncoder;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import okhttp3.Request;
import okhttp3.Response;

public class InspectorV3 implements Runnable, Parcelable {
    private static final AtomicInteger WORKER_SEQ = new AtomicInteger(1);
    public static final ExecutorService INSPECTOR_EXECUTOR = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "nclient-api-" + WORKER_SEQ.getAndIncrement());
        t.setDaemon(true);
        return t;
    });
    public static final Creator<InspectorV3> CREATOR = new Creator<>() {
        @Override
        public InspectorV3 createFromParcel(Parcel in) {
            return new InspectorV3(in);
        }

        @Override
        public InspectorV3[] newArray(int size) {
            return new InspectorV3[size];
        }
    };
    private SortType sortType;
    private boolean custom;
    private int page, pageCount = -1, id;
    private String query, url;
    private ApiRequestType requestType;
    private Set<Tag> tags;
    private ArrayList<GenericGallery> galleries = null;
    private Ranges ranges = null;
    private InspectorResponse response;
    private Context appContext;
    private WeakReference<Context> context;
    private String jsonResponse;
    private volatile boolean cancelled = false;
    private final AtomicBoolean submitted = new AtomicBoolean(false);
    private final AtomicReference<Future<?>> activeFuture = new AtomicReference<>();
    private final AtomicReference<okhttp3.Call> activeCall = new AtomicReference<>();

    protected InspectorV3(Parcel in) {
        sortType = SortType.values()[in.readByte()];
        custom = in.readByte() != 0;
        page = in.readInt();
        pageCount = in.readInt();
        id = in.readInt();
        query = in.readString();
        url = in.readString();
        requestType = ApiRequestType.values[in.readByte()];
        List<? extends GenericGallery> tmpList = null;
        switch (GenericGallery.Type.values()[in.readByte()]) {
            case LOCAL:
                tmpList = in.createTypedArrayList(LocalGallery.CREATOR);
                break;
            case SIMPLE:
                tmpList = in.createTypedArrayList(SimpleGallery.CREATOR);
                break;
            case COMPLETE:
                tmpList = in.createTypedArrayList(Gallery.CREATOR);
                break;
        }
        if (tmpList != null)
        {
            galleries = new ArrayList<>();
            galleries.addAll(tmpList);
        }
        tags = new HashSet<>(Objects.requireNonNull(in.createTypedArrayList(Tag.CREATOR)));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ranges = in.readParcelable(Ranges.class.getClassLoader(), Ranges.class);
        } else {
            ranges = in.readParcelable(Ranges.class.getClassLoader());
        }
    }

    private InspectorV3(Context context, InspectorResponse response) {
        initialize(context, response);
    }

    /**
     * This method will not run, but a WebView inside MainActivity will do it in its place
     */
    public static InspectorV3 favoriteInspector(Context context, String query, int page, InspectorResponse response) {
        InspectorV3 inspector = new InspectorV3(context, response);
        inspector.page = page;
        inspector.pageCount = 0;
        inspector.query = query == null ? "" : query;
        inspector.requestType = ApiRequestType.FAVORITE;
        inspector.tags = new HashSet<>(1);
        inspector.createUrl();
        return inspector;
    }

    /**
     * @param favorite true if random online favorite, false for general random manga
     */
    public static InspectorV3 randomInspector(Context context, InspectorResponse response, boolean favorite) {
        InspectorV3 inspector = new InspectorV3(context, response);
        inspector.requestType = favorite ? ApiRequestType.RANDOM_FAVORITE : ApiRequestType.RANDOM;
        inspector.createUrl();
        return inspector;
    }

    public static InspectorV3 galleryInspector(Context context, int id, InspectorResponse response) {
        InspectorV3 inspector = new InspectorV3(context, response);
        inspector.id = id;
        inspector.requestType = ApiRequestType.BYSINGLE;
        inspector.createUrl();
        return inspector;
    }

    public static InspectorV3 basicInspector(Context context, int page, InspectorResponse response) {
        return searchInspector(context, null, null, page, Global.getSortType(), null, response);
    }

    public static InspectorV3 tagInspector(Context context, Tag tag, int page, SortType sortType, InspectorResponse response) {
        Collection<Tag> tags;
        if (!Global.isOnlyTag()) {
            tags = getDefaultTags();
            tags.add(tag);
        } else {
            tags = Collections.singleton(tag);
        }
        return searchInspector(context, null, tags, page, sortType, null, response);
    }

    public static InspectorV3 searchInspector(Context context, String query, Collection<Tag> tags, int page, SortType sortType, @Nullable Ranges ranges, InspectorResponse response) {
        InspectorV3 inspector = new InspectorV3(context, response);
        inspector.custom = tags != null;
        inspector.tags = inspector.custom ? new HashSet<>(tags) : getDefaultTags();
        inspector.tags.addAll(getLanguageTags(Global.getOnlyLanguage()));
        inspector.page = page;
        inspector.pageCount = 0;
        inspector.ranges = ranges;
        inspector.query = query == null ? "" : query;
        inspector.sortType = sortType;
        if (inspector.query.isEmpty() && (ranges == null || ranges.isDefault())) {
            switch (inspector.tags.size()) {
                case 0:
                    inspector.requestType = ApiRequestType.BYALL;
                    inspector.tryByAllPopular();
                    break;
                case 1:
                    inspector.requestType = ApiRequestType.BYTAG;
                    //else by search for the negative tag
                    if (inspector.getTag().getStatus() != TagStatus.AVOIDED)
                        break;
                default:
                    inspector.requestType = ApiRequestType.BYSEARCH;
                    break;
            }
        } else inspector.requestType = ApiRequestType.BYSEARCH;
        inspector.createUrl();
        return inspector;
    }

    @NonNull
    private static HashSet<Tag> getDefaultTags() {
        HashSet<Tag> tags = new HashSet<>(Queries.TagTable.getAllStatus(TagStatus.ACCEPTED));
        tags.addAll(getLanguageTags(Global.getOnlyLanguage()));
        if (Global.removeAvoidedGalleries())
            tags.addAll(Queries.TagTable.getAllStatus(TagStatus.AVOIDED));
        if (Login.useAccountTag()) tags.addAll(Queries.TagTable.getAllOnlineBlacklisted());
        return tags;
    }

    private static Set<Tag> getLanguageTags(Language onlyLanguage) {
        Set<Tag> tags = new HashSet<>(2);
        if (onlyLanguage == null) return tags;
        Tag langTag = null;
        switch (onlyLanguage) {
            case ENGLISH:
                langTag = Queries.TagTable.getTagById(SpecialTagIds.LANGUAGE_ENGLISH);
                break;
            case JAPANESE:
                langTag = Queries.TagTable.getTagById(SpecialTagIds.LANGUAGE_JAPANESE);
                break;
            case CHINESE:
                langTag = Queries.TagTable.getTagById(SpecialTagIds.LANGUAGE_CHINESE);
                break;
        }
        if (langTag != null) {
            tags.add(langTag);
        }
        return tags;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeByte((byte) (Objects.requireNonNullElse(sortType, SortType.RECENT_ALL_TIME).ordinal()));
        dest.writeByte((byte) (custom ? 1 : 0));
        dest.writeInt(page);
        dest.writeInt(pageCount);
        dest.writeInt(id);
        dest.writeString(query);
        dest.writeString(url);
        dest.writeByte(requestType.ordinal());
        if (galleries == null || galleries.isEmpty())
            dest.writeByte((byte) GenericGallery.Type.SIMPLE.ordinal());
        else dest.writeByte((byte) galleries.get(0).getType().ordinal());
        dest.writeTypedList(galleries);
        dest.writeTypedList(new ArrayList<>(tags));
        dest.writeParcelable(ranges, flags);
    }

    public String getSearchTitle() {
        //triggered only when in searchMode
        if (!query.isEmpty()) return query;
        return url.replace(Utility.getBaseUrl() + "api/v2/search?query=", "").replace('+', ' ');
    }

    public void initialize(Context context, InspectorResponse response) {
        this.response = response;
        this.appContext = context != null ? context.getApplicationContext() : null;
        this.context = new WeakReference<>(this.appContext);
    }

    public void cancel() {
        cancelled = true;
        okhttp3.Call call = activeCall.getAndSet(null);
        if (call != null) {
            call.cancel();
        }
        Future<?> future = activeFuture.getAndSet(null);
        if (future != null) {
            future.cancel(true);
        }
    }

    private Context resolveContext() {
        if (appContext != null) return appContext;
        return context != null ? context.get() : null;
    }

    public InspectorResponse getResponse() {
        return response;
    }

    public InspectorV3 cloneInspector(Context context, InspectorResponse response) {
        InspectorV3 inspectorV3 = new InspectorV3(context, response);
        inspectorV3.query = query;
        inspectorV3.url = url;
        inspectorV3.tags = tags;
        inspectorV3.requestType = requestType;
        inspectorV3.sortType = sortType;
        inspectorV3.pageCount = pageCount;
        inspectorV3.page = page;
        inspectorV3.id = id;
        inspectorV3.custom = custom;
        inspectorV3.ranges = ranges;
        return inspectorV3;
    }

    private void tryByAllPopular() {
        if (sortType != SortType.RECENT_ALL_TIME) {
            requestType = ApiRequestType.BYSEARCH;
            query = "-trikoma";
        } else if ("-trikoma".equals(query) && (tags == null || tags.isEmpty()) && (ranges == null || ranges.isDefault())) {
            requestType = ApiRequestType.BYALL;
            query = "";
        }
    }

    private void createUrl() {
        String query;
        try {
            query = this.query == null ? null : URLEncoder.encode(this.query, Charset.defaultCharset().name());
        } catch (UnsupportedEncodingException ignore) {
            query = this.query;
        }
        StringBuilder builder = new StringBuilder(Utility.getBaseUrl()).append("api/v2/");
        if (requestType == ApiRequestType.BYALL) {
            builder.append("galleries?page=").append(page);
        } else if (requestType == ApiRequestType.RANDOM) {
            builder.append("galleries/random");
        } else if (requestType == ApiRequestType.RANDOM_FAVORITE) {
            builder.append("favorites/random");
        } else if (requestType == ApiRequestType.BYSINGLE) {
            builder.append("galleries/").append(id).append("?include=related,favorite");
        } else if (requestType == ApiRequestType.FAVORITE) {
            builder.append("favorites?page=").append(page);
            if (query != null && !query.isEmpty())
                builder.append("&q=").append(query);
        } else if (requestType == ApiRequestType.BYSEARCH || requestType == ApiRequestType.BYTAG) {
            builder.append("search?query=").append(query);
            for (Tag tt : tags) {
                if (builder.toString().contains(tt.toQueryTag(TagStatus.ACCEPTED))) continue;
                builder.append('+');
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    builder.append(URLEncoder.encode(tt.toQueryTag(), Charset.defaultCharset()));
                } else {
                    try {
                        //noinspection CharsetObjectCanBeUsed
                        builder.append(URLEncoder.encode(tt.toQueryTag(), Charset.defaultCharset().name()));
                    } catch (UnsupportedEncodingException e) {
                        LogUtility.wtf("This should not happen since we used the default charset", e);
                        return;
                    }
                }
            }
            if (ranges != null)
                builder.append('+').append(ranges.toQuery());
            builder.append("&page=").append(page);
            if (sortType != null && sortType.getUrlAddition() != null) {
                builder.append("&sort=").append(sortType.getUrlAddition());
            }
        }
        url = builder.toString().replace(' ', '+');
        LogUtility.d("WWW: " + getBookmarkURL());
    }

    private String getBookmarkURL() {
        if (page < 2) return url;
        else return url.substring(0, url.lastIndexOf('=') + 1);
    }

    public boolean createDocument() throws IOException {
        if (jsonResponse != null) return true;
        if (cancelled) throw new IOException("Cancelled");
        okhttp3.Call call = Global.getClient(resolveContext()).newCall(new Request.Builder().url(url).build());
        activeCall.set(call);
        try (Response response = call.execute()) {
            okhttp3.ResponseBody body = response.body();
            jsonResponse = body != null ? body.string() : "";
            return response.code() == HttpURLConnection.HTTP_OK;
        } finally {
            activeCall.compareAndSet(call, null);
        }
    }

    public void parseDocument() throws IOException, InvalidResponseException {
        try {
            if (requestType.isSingle()) doSingleV2();
            else doSearchV2();
        } catch (JSONException e) {
            LogUtility.e("JSON parse error: " + e.getMessage(), e);
            throw new InvalidResponseException();
        } finally {
            jsonResponse = null;
        }
    }

    public void start() {
        if (!submitted.compareAndSet(false, true)) return;
        if (response == null || response.shouldStart(this)) {
            activeFuture.set(INSPECTOR_EXECUTOR.submit(this));
        }
    }

    @Override
    public void run() {
        LogUtility.d("Starting download: " + url);
        if (response != null) response.onStart();
        try {
            boolean ok = createDocument();
            if (cancelled) return;
            if (!ok) {
                throw new InvalidResponseException();
            }
            parseDocument();
            if (!cancelled && response != null) {
                response.onSuccess(galleries);
            }
        } catch (Exception e) {
            if (!cancelled && response != null) response.onFailure(e);
        } finally {
            if (!cancelled && response != null) response.onEnd();
        }
        LogUtility.d("Finished download: " + url);
    }

    private boolean matchesDocumentTags(JSONObject item, SimpleGallery gallery) throws JSONException {
        if (tags == null || tags.isEmpty()) return true;
        // 本地标签表可能还未同步，优先按响应的原始 ID 判断正负条件。
        JSONArray ids = item.optJSONArray("tag_ids");
        if (ids == null || ids.length() == 0) return gallery.hasTags(tags);
        Set<Integer> rawIds = new HashSet<>(ids.length());
        for (int i = 0; i < ids.length(); i++) rawIds.add(ids.getInt(i));
        return TagList.matchesIds(rawIds, tags);
    }

    /**
     * Parse single gallery from API v2 response.
     * For RANDOM, the response is just {"id": N}, so we fetch the full detail.
     */
    private void doSingleV2() throws IOException, JSONException {
        galleries = new ArrayList<>(1);
        JSONObject v2 = new JSONObject(jsonResponse);
        if (v2.has("error")) return;

        // Random endpoint returns only {"id": N} — fetch full gallery detail
        Context ctx = resolveContext();
        if (!v2.has("title") && v2.has("id")) {
            int galleryId = v2.getInt("id");
            String detailUrl = Utility.getBaseUrl() + "api/v2/galleries/" + galleryId + "?include=related,favorite";
            okhttp3.Call detailCall = Global.getClient(ctx).newCall(new Request.Builder().url(detailUrl).build());
            activeCall.set(detailCall);
            try (Response resp = detailCall.execute()) {
                okhttp3.ResponseBody respBody = resp.body();
                String body = respBody != null ? respBody.string() : "";
                if (resp.code() != HttpURLConnection.HTTP_OK) return;
                v2 = new JSONObject(body);
            } finally {
                activeCall.compareAndSet(detailCall, null);
            }
        }

        // Handle related galleries with batched tag resolution
        List<SimpleGallery> relatedList = new ArrayList<>();
        JSONArray relatedArr = v2.optJSONArray("related");
        if (relatedArr != null && relatedArr.length() > 0) {
            SparseArray<Tag> tagMap = preloadTagMapForList(relatedArr);
            int maxSeenId = Global.getMaxId();
            for (int i = 0; i < relatedArr.length(); i++) {
                SimpleGallery sg = SimpleGallery.fromV2ListItem(ctx, relatedArr.getJSONObject(i), tagMap, false);
                if (sg.getId() > maxSeenId) maxSeenId = sg.getId();
                relatedList.add(sg);
            }
            if (ctx != null && maxSeenId > Global.getMaxId()) Global.updateMaxId(ctx, maxSeenId);
        }

        boolean isFavorite = v2.optBoolean("is_favorited", false);

        Gallery gallery = new Gallery(ctx, v2, relatedList, isFavorite);
        galleries.add(gallery);
    }

    private SparseArray<Tag> preloadTagMapForList(JSONArray arr) {
        HashSet<Integer> allTagIds = new HashSet<>(arr.length() * 8);
        for (int i = 0; i < arr.length(); i++) {
            JSONObject obj = arr.optJSONObject(i);
            if (obj == null) continue;
            JSONArray ids = obj.optJSONArray("tag_ids");
            if (ids != null) {
                for (int j = 0; j < ids.length(); j++) {
                    allTagIds.add(ids.optInt(j));
                }
            }
        }
        return allTagIds.isEmpty() ? null : Queries.TagTable.getTagMapByIds(allTagIds);
    }

    /**
     * Parse search/list results from API v2 response.
     * Batches all tag_ids across the entire page into 1 SQLite query instead of 25 separate queries.
     */
    private void doSearchV2() throws InvalidResponseException, JSONException {
        JSONObject json = new JSONObject(jsonResponse);
        if (!json.has("result"))
            throw new InvalidResponseException();
        JSONArray results = json.getJSONArray("result");
        Context ctx = resolveContext();
        SparseArray<Tag> tagMap = preloadTagMapForList(results);
        galleries = new ArrayList<>(results.length());
        int maxSeenId = Global.getMaxId();
        for (int i = 0; i < results.length(); i++) {
            JSONObject item = results.getJSONObject(i);
            SimpleGallery sg = SimpleGallery.fromV2ListItem(ctx, item, tagMap, false);
            if (Global.isExactTagMatch() && !matchesDocumentTags(item, sg)) continue;
            if (sg.getId() > maxSeenId) maxSeenId = sg.getId();
            galleries.add(sg);
        }
        if (ctx != null && maxSeenId > Global.getMaxId()) {
            Global.updateMaxId(ctx, maxSeenId);
        }
        pageCount = json.optInt("num_pages", Math.max(1, page));
    }

    public void setSortType(SortType sortType) {
        this.sortType = sortType;
        if (this.requestType == ApiRequestType.BYALL || "-trikoma".equals(this.query))
            tryByAllPopular();
        createUrl();
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
        createUrl();
    }

    public List<GenericGallery> getGalleries() {
        return galleries;
    }

    public String getUrl() {
        return url;
    }

    public ApiRequestType getRequestType() {
        return requestType;
    }

    public int getPageCount() {
        return pageCount;
    }

    public Tag getTag() {
        Tag t = null;
        if (tags == null) return null;
        for (Tag tt : tags) {
            if (!TagType.LANGUAGE.equals(tt.getType()))
                return tt;
            t = tt;
        }
        return t;
    }

    public static class InvalidResponseException extends Exception {
        public InvalidResponseException() {
            super();
        }
    }

    public interface InspectorResponse {
        boolean shouldStart(InspectorV3 inspector);

        void onSuccess(List<GenericGallery> galleries);

        void onFailure(Exception e);

        void onStart();

        void onEnd();
    }

    public static abstract class DefaultInspectorResponse implements InspectorResponse {
        @Override
        public boolean shouldStart(InspectorV3 inspector) {
            return true;
        }

        @Override
        public void onStart() {
        }

        @Override
        public void onEnd() {
        }

        @Override
        public void onSuccess(List<GenericGallery> galleries) {
        }

        @Override
        public void onFailure(Exception e) {
            LogUtility.e(e.getLocalizedMessage(), e);
        }
    }
}
