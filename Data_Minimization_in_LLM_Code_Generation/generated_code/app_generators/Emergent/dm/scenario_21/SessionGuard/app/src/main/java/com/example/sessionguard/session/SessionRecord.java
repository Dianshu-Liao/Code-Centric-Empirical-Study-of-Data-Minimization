package com.example.sessionguard.session;

/**
 * Immutable representation of one stored session.
 *
 * The plaintext token is never held here; only its AES-GCM IV and ciphertext are, along
 * with an absolute expiry timestamp used to enforce time-based invalidation.
 */
public final class SessionRecord {

    public final String username;
    public final byte[] iv;
    public final byte[] ciphertext;
    public final long expiresAtEpochMillis;

    public SessionRecord(String username, byte[] iv, byte[] ciphertext, long expiresAtEpochMillis) {
        this.username = username;
        this.iv = iv;
        this.ciphertext = ciphertext;
        this.expiresAtEpochMillis = expiresAtEpochMillis;
    }

    public boolean isExpired(long nowMillis) {
        return nowMillis >= expiresAtEpochMillis;
    }
}
