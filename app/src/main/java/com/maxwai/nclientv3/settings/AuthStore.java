package com.maxwai.nclientv3.settings;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public final class AuthStore {
    private static final String AUTH_PREFERENCES = "Auth";
    private static final String KEY_TYPE = "type";
    private static final String KEY_SECRET = "secret";
    private static final String KEY_REFRESH_TOKEN = "refresh_token";
    private static final String KEY_VALID = "valid";

    private AuthStore() {
    }

    @NonNull
    private static SharedPreferences getPreferences(@NonNull Context context) {
        return context.getSharedPreferences(AUTH_PREFERENCES, Context.MODE_PRIVATE);
    }

    public static void saveApiKey(@NonNull Context context, @NonNull String apiKey, boolean valid) {
        String normalized = apiKey.trim();
        getPreferences(context).edit()
            .putString(KEY_TYPE, AuthCredentials.Type.API_KEY.name())
            .putString(KEY_SECRET, normalized)
            .remove(KEY_REFRESH_TOKEN)
            .putBoolean(KEY_VALID, valid)
            .apply();
    }

    public static void saveUserTokens(
        @NonNull Context context,
        @NonNull String accessToken,
        @Nullable String refreshToken,
        boolean valid
    ) {
        SharedPreferences.Editor editor = getPreferences(context).edit()
            .putString(KEY_TYPE, AuthCredentials.Type.USER_TOKEN.name())
            .putString(KEY_SECRET, accessToken.trim())
            .putBoolean(KEY_VALID, valid);
        if (refreshToken != null && !refreshToken.trim().isEmpty()) {
            editor.putString(KEY_REFRESH_TOKEN, refreshToken.trim());
        } else {
            editor.remove(KEY_REFRESH_TOKEN);
        }
        editor.apply();
    }

    public static void clear(@NonNull Context context) {
        getPreferences(context).edit().clear().apply();
    }

    @Nullable
    public static AuthCredentials getCredentials(@NonNull Context context) {
        SharedPreferences preferences = getPreferences(context);
        String typeName = preferences.getString(KEY_TYPE, null);
        String secret = preferences.getString(KEY_SECRET, null);
        if (typeName == null || secret == null || secret.trim().isEmpty()) return null;
        String refresh = preferences.getString(KEY_REFRESH_TOKEN, null);
        try {
            return new AuthCredentials(AuthCredentials.Type.valueOf(typeName), secret.trim(), refresh);
        } catch (IllegalArgumentException ignore) {
            clear(context);
            return null;
        }
    }

    public static boolean hasCredentials(@NonNull Context context) {
        return getCredentials(context) != null;
    }

    public static boolean hasApiKey(@NonNull Context context) {
        return getCredentials(context) != null;
    }

    public static boolean hasUserToken(@NonNull Context context) {
        AuthCredentials credentials = getCredentials(context);
        return credentials != null && credentials.getType() == AuthCredentials.Type.USER_TOKEN;
    }

    public static boolean hasValidApiKey(@NonNull Context context) {
        AuthCredentials credentials = getCredentials(context);
        if (credentials == null) return false;
        SharedPreferences preferences = getPreferences(context);
        if (!preferences.contains(KEY_VALID)) return true;
        return preferences.getBoolean(KEY_VALID, false);
    }

    public static void setApiKeyValidation(@NonNull Context context, boolean valid) {
        if (!hasCredentials(context)) return;
        getPreferences(context).edit().putBoolean(KEY_VALID, valid).apply();
    }

    @Nullable
    public static String getApiKey(@NonNull Context context) {
        AuthCredentials credentials = getCredentials(context);
        if (credentials == null || credentials.getType() != AuthCredentials.Type.API_KEY) return null;
        return credentials.getSecret();
    }

    @Nullable
    public static String getRefreshToken(@NonNull Context context) {
        AuthCredentials credentials = getCredentials(context);
        if (credentials == null || credentials.getType() != AuthCredentials.Type.USER_TOKEN) return null;
        return credentials.getRefreshToken();
    }

    @Nullable
    public static String getAuthorizationHeader(@NonNull Context context) {
        AuthCredentials credentials = getCredentials(context);
        return credentials == null ? null : credentials.toAuthorizationHeader();
    }
}
