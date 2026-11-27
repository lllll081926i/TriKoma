package com.maxwai.nclientv3.settings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public final class AuthCredentials {
    public enum Type {
        API_KEY,
        USER_TOKEN
    }

    @NonNull
    private final Type type;
    @NonNull
    private final String secret;
    @Nullable
    private final String refreshToken;

    public AuthCredentials(@NonNull Type type, @NonNull String secret) {
        this(type, secret, null);
    }

    public AuthCredentials(@NonNull Type type, @NonNull String secret, @Nullable String refreshToken) {
        this.type = type;
        this.secret = secret;
        this.refreshToken = refreshToken;
    }

    @NonNull
    public Type getType() {
        return type;
    }

    @NonNull
    public String getSecret() {
        return secret;
    }

    @Nullable
    public String getRefreshToken() {
        return refreshToken;
    }

    @NonNull
    public String toAuthorizationHeader() {
        if (type == Type.USER_TOKEN) {
            return "User " + secret;
        }
        return "Key " + secret;
    }
}
