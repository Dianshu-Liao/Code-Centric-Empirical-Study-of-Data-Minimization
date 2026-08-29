package com.example.taskmanager.security;

import javax.crypto.SecretKey;

/**
 * Holds the unwrapped data-encryption key (DEK) for the duration of an unlocked
 * session only. The DEK exists in memory and is never persisted in the clear.
 * It is cleared on lock / logout / reset and can be re-derived only through a
 * fresh biometric unlock.
 */
public final class Session {

    private static volatile SecretKey dek;

    private Session() {}

    public static synchronized void setDek(SecretKey key) {
        dek = key;
    }

    public static synchronized SecretKey getDek() {
        return dek;
    }

    public static synchronized boolean isUnlocked() {
        return dek != null;
    }

    /** Drops the in-memory DEK reference (best-effort scrub for a SecretKey). */
    public static synchronized void clear() {
        dek = null;
    }
}
