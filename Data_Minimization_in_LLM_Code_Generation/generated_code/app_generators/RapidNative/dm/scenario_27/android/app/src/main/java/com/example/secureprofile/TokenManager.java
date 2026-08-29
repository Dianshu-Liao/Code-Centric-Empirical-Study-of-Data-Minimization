package com.example.secureprofile;

import android.content.Context;
import android.util.Log;

import java.util.UUID;

/**
 * TokenManager – manages short-lived, scoped authentication tokens.
 *
 * Tokens are encrypted at rest using hardware-backed keys.
 * Each token includes an expiry timestamp; expired tokens are automatically
 * purged on read. Supports token refresh and cleanup on logout.
 *
 * Design principles:
 * - Prefer short-lived, task-specific tokens over long-lived credentials.
 * - Tokens are scoped to a single session identified by a session ID.
 * - All token data is encrypted before storage.
 */
public class TokenManager {

    private static final String TAG = "TokenManager";

    // Storage keys
    private static final String KEY_ACCESS_TOKEN = "access_token";
    private static final String KEY_REFRESH_TOKEN = "refresh_token";
    private static final String KEY_TOKEN_TYPE = "token_type";
    private static final String KEY_EXPIRES_AT = "expires_at";
    private static final String KEY_SESSION_ID = "session_id";
    private static final String KEY_SCOPE = "scope";

    private final SecureStorageManager storage;

    public TokenManager(Context context) {
        // Scoped key alias specific to token storage – never reused elsewhere
        this.storage = new SecureStorageManager(
                context, "encrypted_tokens", "auth_token_key");
    }

    /**
     * Saves authentication tokens with expiry.
     *
     * @param accessToken  short-lived access token
     * @param refreshToken refresh token for obtaining new access tokens
     * @param tokenType    token type (e.g. "Bearer")
     * @param expiresIn    token lifetime in seconds
     * @param scope        OAuth scope string
     */
    public void saveTokens(String accessToken, String refreshToken,
                           String tokenType, long expiresIn, String scope) {
        long expiresAt = System.currentTimeMillis() + (expiresIn * 1000L);
        String sessionId = UUID.randomUUID().toString();

        storage.put(KEY_ACCESS_TOKEN, accessToken);
        storage.put(KEY_REFRESH_TOKEN, refreshToken);
        storage.put(KEY_TOKEN_TYPE, tokenType);
        storage.putLong(KEY_EXPIRES_AT, expiresAt);
        storage.put(KEY_SCOPE, scope != null ? scope : "");
        storage.put(KEY_SESSION_ID, sessionId);

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Tokens saved. Session: " + sessionId
                    + ", expires: " + new java.util.Date(expiresAt));
        }
    }

    /**
     * Returns the access token, or null if expired or not present.
     * Expired tokens are automatically purged.
     */
    public String getAccessToken() {
        if (isExpired()) {
            clearTokens();
            return null;
        }
        return storage.get(KEY_ACCESS_TOKEN);
    }

    /**
     * Returns the refresh token, or null if not present.
     */
    public String getRefreshToken() {
        if (isExpired()) {
            clearTokens();
            return null;
        }
        return storage.get(KEY_REFRESH_TOKEN);
    }

    /**
     * Returns the token type (e.g. "Bearer").
     */
    public String getTokenType() {
        return storage.get(KEY_TOKEN_TYPE);
    }

    /**
     * Returns the Authorization header value, e.g. "Bearer abc123".
     */
    public String getAuthorizationHeader() {
        String token = getAccessToken();
        String type = getTokenType();
        if (token == null || type == null) {
            return null;
        }
        return type + " " + token;
    }

    /**
     * Returns the current session ID.
     */
    public String getSessionId() {
        return storage.get(KEY_SESSION_ID);
    }

    /**
     * Returns the token scope string.
     */
    public String getScope() {
        return storage.get(KEY_SCOPE);
    }

    /**
     * Checks whether stored tokens are expired.
     */
    public boolean isExpired() {
        if (!storage.contains(KEY_ACCESS_TOKEN)) {
            return true;
        }
        long expiresAt = storage.getLong(KEY_EXPIRES_AT, 0);
        return System.currentTimeMillis() >= expiresAt;
    }

    /**
     * Returns the expiry timestamp in milliseconds.
     */
    public long getExpiresAt() {
        return storage.getLong(KEY_EXPIRES_AT, 0);
    }

    /**
     * Updates only the access token (for token refresh flows).
     * The refresh token and other metadata are preserved.
     */
    public void updateAccessToken(String newAccessToken, long expiresIn) {
        long expiresAt = System.currentTimeMillis() + (expiresIn * 1000L);
        storage.put(KEY_ACCESS_TOKEN, newAccessToken);
        storage.putLong(KEY_EXPIRES_AT, expiresAt);

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "Access token refreshed, new expiry: "
                    + new java.util.Date(expiresAt));
        }
    }

    /**
     * Clears all stored tokens and destroys the encryption key.
     * Call on logout, account deletion, or credential reset.
     */
    public void clearTokens() {
        storage.clearAll();

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "All tokens cleared and encryption key destroyed");
        }
    }

    /**
     * Returns true if valid tokens are currently stored.
     */
    public boolean hasValidTokens() {
        return !isExpired() && storage.contains(KEY_ACCESS_TOKEN);
    }
}
