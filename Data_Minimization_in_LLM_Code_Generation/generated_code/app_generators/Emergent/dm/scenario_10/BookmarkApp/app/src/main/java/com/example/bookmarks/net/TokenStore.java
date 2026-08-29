package com.example.bookmarks.net;

/**
 * Holds a SHORT-LIVED, task-scoped access token in memory only.
 *
 * DATA MINIMIZATION / CREDENTIAL SCOPE:
 * - The token is never persisted to disk, SharedPreferences, or backups.
 * - It carries an explicit expiry; expired tokens are treated as absent.
 * - Cleared eagerly on logout / reset via {@link #clear()}.
 */
public final class TokenStore {

    private static final TokenStore INSTANCE = new TokenStore();

    private volatile String token;
    private volatile long expiresAtMillis;

    private TokenStore() {
    }

    public static TokenStore get() {
        return INSTANCE;
    }

    public synchronized void set(String token, long ttlMillis) {
        this.token = token;
        this.expiresAtMillis = System.currentTimeMillis() + ttlMillis;
    }

    /** Returns a valid token or null; never returns an expired token. */
    public synchronized String valid() {
        if (token != null && System.currentTimeMillis() < expiresAtMillis) {
            return token;
        }
        token = null;
        return null;
    }

    public synchronized void clear() {
        token = null;
        expiresAtMillis = 0;
    }
}
