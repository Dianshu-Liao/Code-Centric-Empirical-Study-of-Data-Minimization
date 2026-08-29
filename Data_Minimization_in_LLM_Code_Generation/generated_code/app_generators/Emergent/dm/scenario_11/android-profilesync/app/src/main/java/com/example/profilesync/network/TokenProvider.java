package com.example.profilesync.network;

import androidx.annotation.NonNull;

import java.security.SecureRandom;
import java.util.concurrent.TimeUnit;

/**
 * Supplies short-lived, task-scoped bearer tokens for the sync feature.
 *
 * Data-minimization / credential-scope highlights:
 *  - Tokens are SHORT-LIVED (default 5 min) and refreshed on demand — no long-lived credential.
 *  - Tokens are held ONLY in memory; they are never written to SharedPreferences, SQLite, files,
 *    or backups.
 *  - {@link #invalidate()} clears the token on logout / credential reset.
 *
 * In production, {@link #mint()} would be replaced by an exchange with the auth server that
 * returns a token scoped narrowly to the "profile sync" operation.
 */
public final class TokenProvider {

    private static final long TOKEN_TTL_MILLIS = TimeUnit.MINUTES.toMillis(5);
    private static final SecureRandom RANDOM = new SecureRandom();

    private volatile String token;
    private volatile long expiresAtMillis;

    public synchronized String bearerHeader() {
        long now = System.currentTimeMillis();
        if (token == null || now >= expiresAtMillis) {
            token = mint();
            expiresAtMillis = now + TOKEN_TTL_MILLIS;
        }
        return "Bearer " + token;
    }

    public synchronized void invalidate() {
        token = null;
        expiresAtMillis = 0L;
    }

    @NonNull
    private static String mint() {
        byte[] raw = new byte[32];
        RANDOM.nextBytes(raw);
        StringBuilder sb = new StringBuilder(raw.length * 2);
        for (byte b : raw) {
            sb.append(Character.forDigit((b >> 4) & 0xF, 16));
            sb.append(Character.forDigit(b & 0xF, 16));
        }
        return sb.toString();
    }
}
