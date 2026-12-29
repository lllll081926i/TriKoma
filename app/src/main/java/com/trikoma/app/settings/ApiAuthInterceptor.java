package com.trikoma.app.settings;

import android.content.Context;

import androidx.annotation.NonNull;

import com.trikoma.app.BuildConfig;
import com.trikoma.app.utility.LogUtility;
import com.trikoma.app.utility.Utility;

import org.json.JSONObject;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class ApiAuthInterceptor implements Interceptor {
    private static final MediaType JSON_TYPE = MediaType.get("application/json; charset=utf-8");
    private static final Object REFRESH_LOCK = new Object();
    private final boolean logRequests;
    @NonNull
    private final Context context;

    public ApiAuthInterceptor(@NonNull Context context, boolean logRequests) {
        this.context = context.getApplicationContext();
        this.logRequests = logRequests;
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request request = chain.request();
        if (logRequests)
            LogUtility.d("Requested url: " + request.url());

        if (!request.url().encodedPath().startsWith("/api/v2/")) {
            return chain.proceed(request);
        }

        Request.Builder r = request.newBuilder();
        if (request.header("User-Agent") == null) {
            r.header("User-Agent", "TriKoma/" + BuildConfig.VERSION_NAME + " (https://github.com/lllll081926i/TriKoma)");
        }

        if (request.header("Authorization") != null) {
            return chain.proceed(r.build());
        }

        AuthStore.Snapshot session = AuthStore.loadSnapshot(context);
        if (!session.valid || session.credentials == null) {
            return chain.proceed(r.build());
        }

        Request authenticated = r.header("Authorization", session.credentials.toAuthorizationHeader()).build();
        Response response = chain.proceed(authenticated);

        if (response.code() == 401 && session.credentials.getType() == AuthCredentials.Type.USER_TOKEN) {
            AuthStore.Snapshot refreshed = tryRefreshUserToken(session);
            if (refreshed != null && refreshed.credentials != null && refreshed == AuthStore.loadSnapshot(context)) {
                response.close();
                Request retried = authenticated.newBuilder()
                    .header("Authorization", refreshed.credentials.toAuthorizationHeader())
                    .build();
                session = refreshed;
                response = chain.proceed(retried);
            }
        }

        if (session.generation != AuthStore.generation()) {
            response.close();
            throw new IOException("账号已切换，已忽略旧请求");
        }
        if (response.code() == 401 || response.code() == 403) {
            AuthStore.invalidate(context, session);
        }
        return response;
    }

    private AuthStore.Snapshot tryRefreshUserToken(AuthStore.Snapshot failed) {
        synchronized (REFRESH_LOCK) {
            AuthStore.Snapshot current = AuthStore.loadSnapshot(context);
            if (!failed.canRetry(current) || current.credentials == null) return null;
            if (current != failed) return current;
            String refreshToken = current.credentials.getRefreshToken();
            if (refreshToken == null || refreshToken.isEmpty()) {
                return null;
            }
            try {
                JSONObject payload = new JSONObject();
                payload.put("refresh_token", refreshToken);
                Request refreshReq = new Request.Builder()
                    .url(Utility.getApiBaseUrl() + "auth/refresh")
                    .header("User-Agent", "TriKoma/" + BuildConfig.VERSION_NAME + " (https://github.com/lllll081926i/TriKoma)")
                    .post(RequestBody.create(payload.toString(), JSON_TYPE))
                    .build();
                OkHttpClient refreshClient = Global.getRefreshClient(context);
                try (Response resp = refreshClient.newCall(refreshReq).execute()) {
                    if (!resp.isSuccessful() || resp.body() == null) {
                        return null;
                    }
                    JSONObject json = new JSONObject(resp.body().string());
                    String newAccess = json.optString("access_token", "");
                    String newRefresh = json.optString("refresh_token", "");
                    if (newAccess.isEmpty()) return null;
                    return AuthStore.storeTokens(context, newAccess,
                        newRefresh.isEmpty() ? refreshToken : newRefresh, true, current);
                }
            } catch (Exception e) {
                LogUtility.w("Failed to refresh user token", e);
                return null;
            }
        }
    }
}
