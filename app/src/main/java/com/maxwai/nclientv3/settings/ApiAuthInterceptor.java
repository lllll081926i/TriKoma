package com.maxwai.nclientv3.settings;

import android.content.Context;

import androidx.annotation.NonNull;

import com.maxwai.nclientv3.BuildConfig;
import com.maxwai.nclientv3.utility.LogUtility;
import com.maxwai.nclientv3.utility.Utility;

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
            r.header("User-Agent", "NClientV4/" + BuildConfig.VERSION_NAME + " (https://github.com/lllll081926i/NClientV4)");
        }

        if (request.header("Authorization") != null) {
            return chain.proceed(r.build());
        }

        if (!AuthStore.hasValidApiKey(context)) {
            return chain.proceed(r.build());
        }

        String authorization = AuthStore.getAuthorizationHeader(context);
        if (authorization == null) {
            return chain.proceed(r.build());
        }

        Request authenticated = r.header("Authorization", authorization).build();
        Response response = chain.proceed(authenticated);

        // User Token 过期返回 401 时，自动调用 /api/v2/auth/refresh 旋转刷新并重放一次请求
        if (response.code() == 401 && AuthStore.hasUserToken(context)) {
            String newHeader = tryRefreshUserToken(authorization);
            if (newHeader != null) {
                response.close();
                Request retried = authenticated.newBuilder()
                    .header("Authorization", newHeader)
                    .build();
                Response retryResponse = chain.proceed(retried);
                if (retryResponse.code() == 401 || retryResponse.code() == 403) {
                    AuthStore.setApiKeyValidation(context, false);
                } else if (retryResponse.isSuccessful()) {
                    AuthStore.setApiKeyValidation(context, true);
                }
                return retryResponse;
            }
        }

        if (response.code() == 401 || response.code() == 403) {
            AuthStore.setApiKeyValidation(context, false);
        } else if (response.isSuccessful()) {
            AuthStore.setApiKeyValidation(context, true);
        }
        return response;
    }

    private String tryRefreshUserToken(@NonNull String failedAuthHeader) {
        synchronized (REFRESH_LOCK) {
            String currentHeader = AuthStore.getAuthorizationHeader(context);
            if (currentHeader != null && !currentHeader.equals(failedAuthHeader) && AuthStore.hasValidApiKey(context)) {
                return currentHeader;
            }
            String refreshToken = AuthStore.getRefreshToken(context);
            if (refreshToken == null || refreshToken.isEmpty()) {
                return null;
            }
            try {
                JSONObject payload = new JSONObject();
                payload.put("refresh_token", refreshToken);
                Request refreshReq = new Request.Builder()
                    .url(Utility.getApiBaseUrl() + "auth/refresh")
                    .header("User-Agent", "NClientV4/" + BuildConfig.VERSION_NAME + " (https://github.com/lllll081926i/NClientV4)")
                    .post(RequestBody.create(payload.toString(), JSON_TYPE))
                    .build();
                OkHttpClient refreshClient = new OkHttpClient.Builder().build();
                try (Response resp = refreshClient.newCall(refreshReq).execute()) {
                    if (!resp.isSuccessful() || resp.body() == null) {
                        return null;
                    }
                    JSONObject json = new JSONObject(resp.body().string());
                    String newAccess = json.optString("access_token", "");
                    String newRefresh = json.optString("refresh_token", "");
                    if (newAccess.isEmpty()) return null;
                    AuthStore.saveUserTokens(context, newAccess, newRefresh.isEmpty() ? refreshToken : newRefresh, true);
                    return AuthStore.getAuthorizationHeader(context);
                }
            } catch (Exception e) {
                LogUtility.w("Failed to refresh user token", e);
                return null;
            }
        }
    }
}
