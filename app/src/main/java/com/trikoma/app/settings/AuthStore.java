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

    static final class Snapshot {
        @Nullable
        final AuthCredentials credentials;
        final boolean valid;
        final long generation;

        Snapshot(@Nullable AuthCredentials credentials, boolean valid, long generation) {
            this.credentials = credentials;
            this.valid = valid;
            this.generation = generation;
        }

        boolean canRetry(Snapshot current) {
            return generation == current.generation && current.valid && current.credentials != null;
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
    static Snapshot loadSnapshot(@NonNull Context context) {
        Snapshot local = cached;
        if (local != null) return local;
        synchronized (AuthStore.class) {
            local = cached;
            if (local != null) return local;
            SharedPreferences preferences = getPreferences(context);
            String typeName = preferences.getString(KEY_TYPE, null);
            String secret = SecurePrefsCrypto.decrypt(preferences.getString(KEY_SECRET, null));
            if (typeName == null || secret.trim().isEmpty()) {
                local = new Snapshot(null, false, 0L);
            } else {
                String rawRefresh = SecurePrefsCrypto.decrypt(preferences.getString(KEY_REFRESH_TOKEN, null));
                String refresh = rawRefresh.trim().isEmpty() ? null : rawRefresh.trim();
                try {
                    AuthCredentials creds = new AuthCredentials(AuthCredentials.Type.valueOf(typeName), secret.trim(), refresh);
                    boolean valid = !preferences.contains(KEY_VALID) || preferences.getBoolean(KEY_VALID, false);
                    local = new Snapshot(creds, valid, 0L);
                } catch (IllegalArgumentException ignore) {
                    preferences.edit().clear().apply();
                    local = new Snapshot(null, false, 0L);
                }
            }
            cached = local;
            return local;
        }
    }

    public static long generation() {
        Snapshot current = cached;
        return current == null ? 0L : current.generation;
    }

    private static void changeAccount(@Nullable AuthCredentials credentials, boolean valid) {
        cached = new Snapshot(credentials, valid, generation() + 1);
        Login.updateUser(null);
        CloudFavoritesStore.INSTANCE.clearSessionOverrides();
    }

    public static void saveApiKey(@NonNull Context context, @NonNull String apiKey, boolean valid) {
        String normalized = apiKey.trim();
        AuthCredentials creds = new AuthCredentials(AuthCredentials.Type.API_KEY, normalized, null);
        synchronized (AuthStore.class) {
            getPreferences(context).edit()
                .putString(KEY_TYPE, AuthCredentials.Type.API_KEY.name())
                .putString(KEY_SECRET, SecurePrefsCrypto.encrypt(normalized))
                .remove(KEY_REFRESH_TOKEN)
                .putBoolean(KEY_VALID, valid)
                .apply();
            changeAccount(creds, valid);
        }
    }

    public static void saveUserTokens(
        @NonNull Context context,
        @NonNull String accessToken,
        @Nullable String refreshToken,
        boolean valid
    ) {
        storeTokens(context, accessToken, refreshToken, valid, null);
    }

    @Nullable
    static Snapshot storeTokens(
        @NonNull Context context, @NonNull String accessToken, @Nullable String refreshToken,
        boolean valid, @Nullable Snapshot expected
    ) {
        String trimmedAccess = accessToken.trim();
        String trimmedRefresh = (refreshToken != null && !refreshToken.trim().isEmpty()) ? refreshToken.trim() : null;
        AuthCredentials creds = new AuthCredentials(AuthCredentials.Type.USER_TOKEN, trimmedAccess, trimmedRefresh);
        synchronized (AuthStore.class) {
            if (expected != null && expected != cached) return null;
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
            if (expected == null) {
                changeAccount(creds, valid);
            } else {
                cached = new Snapshot(creds, valid, expected.generation);
                AuthStateStore.notifyChanged();
            }
            return cached;
        }
    }

    public static void clear(@NonNull Context context) {
        synchronized (AuthStore.class) {
            getPreferences(context).edit().clear().apply();
            changeAccount(null, false);
        }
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

    static void invalidate(@NonNull Context context, Snapshot expected) {
        synchronized (AuthStore.class) {
            if (cached != expected || !expected.valid) return;
            cached = new Snapshot(expected.credentials, false, expected.generation);
            getPreferences(context).edit().putBoolean(KEY_VALID, false).apply();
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
