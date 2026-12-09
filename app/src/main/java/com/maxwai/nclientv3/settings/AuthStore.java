package com.maxwai.nclientv3.settings;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.maxwai.nclientv3.utility.LogUtility;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public final class AuthStore {
    private static final String AUTH_PREFERENCES = "Auth";
    private static final String KEY_TYPE = "type";
    private static final String KEY_SECRET = "secret";
    private static final String KEY_REFRESH_TOKEN = "refresh_token";
    private static final String KEY_VALID = "valid";

    private static final String KEYSTORE_PROVIDER = "AndroidKeyStore";
    private static final String KEY_ALIAS = "nclientv4_auth_aes_v1";
    private static final String ENC_PREFIX = "enc:v1:";
    private static final String AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_BITS = 128;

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

    @Nullable
    private static SecretKey getOrCreateKey() {
        try {
            KeyStore ks = KeyStore.getInstance(KEYSTORE_PROVIDER);
            ks.load(null);
            if (ks.containsAlias(KEY_ALIAS)) {
                KeyStore.Entry entry = ks.getEntry(KEY_ALIAS, null);
                if (entry instanceof KeyStore.SecretKeyEntry) {
                    return ((KeyStore.SecretKeyEntry) entry).getSecretKey();
                }
            }
            KeyGenerator gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER);
            KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build();
            gen.init(spec);
            return gen.generateKey();
        } catch (Exception e) {
            LogUtility.w("Keystore unavailable, falling back to private SharedPreferences", e);
            return null;
        }
    }

    @NonNull
    private static String encryptForStorage(@NonNull String plaintext) {
        SecretKey key = getOrCreateKey();
        if (key == null) return plaintext;
        try {
            Cipher cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key);
            byte[] iv = cipher.getIV();
            byte[] encrypted = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            return ENC_PREFIX
                + Base64.encodeToString(iv, Base64.NO_WRAP)
                + ":"
                + Base64.encodeToString(encrypted, Base64.NO_WRAP);
        } catch (Exception e) {
            LogUtility.w("Auth encrypt failed, falling back to private SharedPreferences", e);
            return plaintext;
        }
    }

    @Nullable
    private static String decryptFromStorage(@Nullable String stored) {
        if (stored == null) return null;
        if (!stored.startsWith(ENC_PREFIX)) {
            return stored;
        }
        String body = stored.substring(ENC_PREFIX.length());
        int sep = body.indexOf(':');
        if (sep <= 0) return null;
        SecretKey key = getOrCreateKey();
        if (key == null) return null;
        try {
            byte[] iv = Base64.decode(body.substring(0, sep), Base64.NO_WRAP);
            byte[] ciphertext = Base64.decode(body.substring(sep + 1), Base64.NO_WRAP);
            Cipher cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] plain = cipher.doFinal(ciphertext);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (Exception e) {
            LogUtility.w("Auth decrypt failed (keystore reset?)", e);
            return null;
        }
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
            String rawSecret = preferences.getString(KEY_SECRET, null);
            String secret = decryptFromStorage(rawSecret);
            if (typeName == null || secret == null || secret.trim().isEmpty()) {
                local = new Snapshot(null, false);
            } else {
                String rawRefresh = preferences.getString(KEY_REFRESH_TOKEN, null);
                String refresh = decryptFromStorage(rawRefresh);
                try {
                    AuthCredentials creds = new AuthCredentials(AuthCredentials.Type.valueOf(typeName), secret.trim(), refresh);
                    boolean valid = !preferences.contains(KEY_VALID) || preferences.getBoolean(KEY_VALID, false);
                    local = new Snapshot(creds, valid);
                    // 透明将历史明文凭据升级为 Android Keystore AES-GCM 密文
                    if (!rawSecret.startsWith(ENC_PREFIX) || (rawRefresh != null && !rawRefresh.startsWith(ENC_PREFIX))) {
                        SharedPreferences.Editor migrate = preferences.edit()
                            .putString(KEY_SECRET, encryptForStorage(secret.trim()));
                        if (refresh != null && !refresh.trim().isEmpty()) {
                            migrate.putString(KEY_REFRESH_TOKEN, encryptForStorage(refresh.trim()));
                        }
                        migrate.apply();
                    }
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
                .putString(KEY_SECRET, encryptForStorage(normalized))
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
                .putString(KEY_SECRET, encryptForStorage(trimmedAccess))
                .putBoolean(KEY_VALID, valid);
            if (trimmedRefresh != null) {
                editor.putString(KEY_REFRESH_TOKEN, encryptForStorage(trimmedRefresh));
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
