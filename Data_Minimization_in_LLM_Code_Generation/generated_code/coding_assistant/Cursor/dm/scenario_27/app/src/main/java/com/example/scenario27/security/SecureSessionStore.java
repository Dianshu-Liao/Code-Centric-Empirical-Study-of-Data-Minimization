package com.example.scenario27.security;

import android.content.Context;
import android.content.SharedPreferences;

import java.security.GeneralSecurityException;

public class SecureSessionStore {
    private static final String PREF_NAME = "secure_session";
    private static final String KEY_TOKEN = "k_token";
    private static final String KEY_TOKEN_IV = "k_token_iv";
    private static final String KEY_EXPIRES_AT = "k_expires_at";
    private static final String KEY_USER_ID = "k_user_id";

    private final SharedPreferences preferences;
    private final TokenCipher tokenCipher;

    public SecureSessionStore(Context context) {
        this.preferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        this.tokenCipher = new TokenCipher();
    }

    public void saveToken(String userId, String token, long expiresAtEpochMillis) throws GeneralSecurityException {
        TokenCipher.EncryptedPayload payload = tokenCipher.encrypt(token);
        preferences.edit()
                .putString(KEY_USER_ID, userId)
                .putString(KEY_TOKEN_IV, payload.ivBase64)
                .putString(KEY_TOKEN, payload.cipherTextBase64)
                .putLong(KEY_EXPIRES_AT, expiresAtEpochMillis)
                .apply();
    }

    public SessionToken loadValidToken(String userId, long nowEpochMillis) throws GeneralSecurityException {
        String storedUserId = preferences.getString(KEY_USER_ID, null);
        if (storedUserId == null || !storedUserId.equals(userId)) {
            return null;
        }
        long expiresAt = preferences.getLong(KEY_EXPIRES_AT, -1L);
        if (expiresAt <= nowEpochMillis) {
            clear();
            return null;
        }
        String iv = preferences.getString(KEY_TOKEN_IV, null);
        String encrypted = preferences.getString(KEY_TOKEN, null);
        if (iv == null || encrypted == null) {
            clear();
            return null;
        }
        String token = tokenCipher.decrypt(new TokenCipher.EncryptedPayload(iv, encrypted));
        return new SessionToken(storedUserId, token, expiresAt);
    }

    public void clear() {
        preferences.edit().clear().apply();
        try {
            tokenCipher.deleteKey();
        } catch (GeneralSecurityException ignored) {
            // Best-effort key invalidation.
        }
    }

    public static class SessionToken {
        public final String userId;
        public final String token;
        public final long expiresAtEpochMillis;

        public SessionToken(String userId, String token, long expiresAtEpochMillis) {
            this.userId = userId;
            this.token = token;
            this.expiresAtEpochMillis = expiresAtEpochMillis;
        }
    }
}
