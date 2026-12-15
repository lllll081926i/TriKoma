package com.trikoma.app.settings;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * nHentai 鉴权凭据仓库（直接复用全局硬件加密引擎 SecurePrefsCrypto，零重复密钥管理）。
 */
public final class AuthStore {
    private static final String AUTH_PREFERENCES = "Auth";
    private static final String KEY_TYPE = "type";
    private static final String KEY_SECRET = "secret";
    private static final String KEY_REFRESH_TOKEN = "refresh_token";
    private static final String KEY_VALID = "valid";

    private static final class Snapshot {
        @Nullable
        final AuthCredentials credentials;
        final boolean valid;

        Snapshot(@Nullable AuthCredentials credentials, boolean valid) {
            this.credentials = credentials;
            this.valid = valid;
        }
    }

    @Nullable
    private static volatile Snapshot cached;

    private AuthStore() {
    }

    @NonNull
    private static SharedPreferences getPreferences(@NonNull Context context) {
        return context.getApplicationContext().getSharedPreferences(AUTH_PREFERENCES, Context.MODE_PRIVATE);
    }

    @NonNull
    private static Snapshot loadSnapshot(@NonNull Context context) {
        Snapshot local = cached;
        if (local != null) return local;
        synchronized (AuthStore.class) {
            local = cached;
            if (local != null) return local;
            SharedPreferences preferences = getPreferences(context);
            String typeName = preferences.getString(KEY_TYPE, null);
            String secret = SecurePrefsCrypto.decrypt(preferences.getString(KEY_SECRET, null));
            if (typeName == null || secret.trim().isEmpty()) {
                local = new Snapshot(null, false);
            } else {
                String rawRefresh = SecurePrefsCrypto.decrypt(preferences.getString(KEY_REFRESH_TOKEN, null));
                String refresh = rawRefresh.trim().isEmpty() ? null : rawRefresh.trim();
                try {
                    AuthCredentials creds = new AuthCredentials(AuthCredentials.Type.valueOf(typeName), secret.trim(), refresh);
                    boolean valid = !preferences.contains(KEY_VALID) || preferences.getBoolean(KEY_VALID, false);
                    local = new Snapshot(creds, valid);
                } catch (IllegalArgumentException ignore) {
                    preferences.edit().clear().apply();
                    local = new Snapshot(null, false);
                }
            }
            cached = local;
            return local;
        }
    }

    public static void saveApiKey(@NonNull Context context, @NonNull String apiKey, boolean valid) {
        String normalized = apiKey.trim();
        AuthCredentials creds = new AuthCredentials(AuthCredentials.Type.API_KEY, normalized, null);
        synchronized (AuthStore.class) {
            cached = new Snapshot(creds, valid);
            getPreferences(context).edit()
                .putString(KEY_TYPE, AuthCredentials.Type.API_KEY.name())
                .putString(KEY_SECRET, SecurePrefsCrypto.encrypt(normalized))
                .remove(KEY_REFRESH_TOKEN)
                .putBoolean(KEY_VALID, valid)
                .apply();
        }
        AuthStateStore.notifyChanged();
    }

    public static void saveUserTokens(
        @NonNull Context context,
        @NonNull String accessToken,
        @Nullable String refreshToken,
        boolean valid
    ) {
        String trimmedAccess = accessToken.trim();
        String trimmedRefresh = (refreshToken != null && !refreshToken.trim().isEmpty()) ? refreshToken.trim() : null;
        AuthCredentials creds = new AuthCredentials(AuthCredentials.Type.USER_TOKEN, trimmedAccess, trimmedRefresh);
        synchronized (AuthStore.class) {
            cached = new Snapshot(creds, valid);
            SharedPreferences.Editor editor = getPreferences(context).edit()
                .putString(KEY_TYPE, AuthCredentials.Type.USER_TOKEN.name())
                .putString(KEY_SECRET, SecurePrefsCrypto.encrypt(trimmedAccess))
                .putBoolean(KEY_VALID, valid);
            if (trimmedRefresh != null) {
                editor.putString(KEY_REFRESH_TOKEN, SecurePrefsCrypto.encrypt(trimmedRefresh));
            } else {
                editor.remove(KEY_REFRESH_TOKEN);
            }
            editor.apply();
        }
        AuthStateStore.notifyChanged();
    }

    public static void clear(@NonNull Context context) {
        synchronized (AuthStore.class) {
            cached = new Snapshot(null, false);
            getPreferences(context).edit().clear().apply();
        }
        AuthStateStore.notifyChanged();
    }

    @Nullable
    public static AuthCredentials getCredentials(@NonNull Context context) {
        return loadSnapshot(context).credentials;
    }

    public static boolean hasCredentials(@NonNull Context context) {
        return loadSnapshot(context).credentials != null;
    }

    public static boolean hasApiKey(@NonNull Context context) {
        return loadSnapshot(context).credentials != null;
    }

    public static boolean hasUserToken(@NonNull Context context) {
        AuthCredentials credentials = loadSnapshot(context).credentials;
        return credentials != null && credentials.getType() == AuthCredentials.Type.USER_TOKEN;
    }

    public static boolean hasValidApiKey(@NonNull Context context) {
        Snapshot snap = loadSnapshot(context);
        return snap.credentials != null && snap.valid;
    }

    public static void setApiKeyValidation(@NonNull Context context, boolean valid) {
        Snapshot snap = loadSnapshot(context);
        if (snap.credentials == null || snap.valid == valid) return;
        synchronized (AuthStore.class) {
            Snapshot cur = loadSnapshot(context);
            if (cur.credentials == null || cur.valid == valid) return;
            cached = new Snapshot(cur.credentials, valid);
            getPreferences(context).edit().putBoolean(KEY_VALID, valid).apply();
        }
        AuthStateStore.notifyChanged();
    }

    @Nullable
    public static String getApiKey(@NonNull Context context) {
        AuthCredentials credentials = loadSnapshot(context).credentials;
        if (credentials == null || credentials.getType() != AuthCredentials.Type.API_KEY) return null;
        return credentials.getSecret();
    }

    @Nullable
    public static String getRefreshToken(@NonNull Context context) {
        AuthCredentials credentials = loadSnapshot(context).credentials;
        if (credentials == null || credentials.getType() != AuthCredentials.Type.USER_TOKEN) return null;
        return credentials.getRefreshToken();
    }

    @Nullable
    public static String getAuthorizationHeader(@NonNull Context context) {
        AuthCredentials credentials = loadSnapshot(context).credentials;
        return credentials == null ? null : credentials.toAuthorizationHeader();
    }
}
