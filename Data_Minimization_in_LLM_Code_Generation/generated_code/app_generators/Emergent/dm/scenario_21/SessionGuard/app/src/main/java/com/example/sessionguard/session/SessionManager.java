package com.example.sessionguard.session;

import android.content.Context;

import com.example.sessionguard.crypto.KeystoreManager;
import com.example.sessionguard.data.SessionStore;
import com.example.sessionguard.util.AppIdentifier;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

import javax.crypto.Cipher;

/**
 * Coordinates session lifecycle: mint a short-lived token, encrypt it under a
 * biometric-bound AndroidKeyStore key, persist ciphertext, and clean everything up.
 *
 * Compliance:
 *  - Session tokens are short-lived and task-scoped (see {@link #SESSION_TTL_MILLIS});
 *    no long-lived credentials are minted or stored.
 *  - Secrets are encrypted at rest with AES-GCM before touching SQLite.
 *  - Expired records are purged on every access (time-based retention).
 *  - {@link #logout()} performs a systematic cleanup across all local storage locations
 *    (SQLite session store, AndroidKeyStore key, and the resettable identifier).
 */
public final class SessionManager {

    private static final long SESSION_TTL_MILLIS = 15 * 60 * 1000L; // 15 minutes

    private final Context appContext;
    private final SessionStore store;

    public SessionManager(Context context) {
        this.appContext = context.getApplicationContext();
        this.store = new SessionStore(this.appContext);
    }

    /** Mints a fresh, random, short-lived session token (no hardware identifiers involved). */
    public String mintSessionToken() {
        byte[] raw = new byte[32];
        new SecureRandom().nextBytes(raw);
        StringBuilder sb = new StringBuilder(raw.length * 2);
        for (byte b : raw) {
            sb.append(Character.forDigit((b >> 4) & 0xF, 16));
            sb.append(Character.forDigit(b & 0xF, 16));
        }
        return sb.toString();
    }

    public Cipher newEncryptCipher() throws Exception {
        return KeystoreManager.getEncryptCipher();
    }

    public Cipher newDecryptCipher(byte[] iv) throws Exception {
        return KeystoreManager.getDecryptCipher(iv);
    }

    /** Encrypts and stores the session token using a cipher already authorized by biometrics. */
    public void persistSession(String username, String token, Cipher authorizedCipher) throws Exception {
        store.purgeExpired(System.currentTimeMillis());
        byte[] iv = authorizedCipher.getIV();
        byte[] ciphertext = authorizedCipher.doFinal(token.getBytes(StandardCharsets.UTF_8));
        long expiresAt = System.currentTimeMillis() + SESSION_TTL_MILLIS;
        store.saveSession(new SessionRecord(username, iv, ciphertext, expiresAt));
    }

    public SessionRecord getActiveSessionRecord() {
        long now = System.currentTimeMillis();
        store.purgeExpired(now);
        return store.getActiveSession(now);
    }

    /** Decrypts the stored token using a cipher already authorized by biometrics. */
    public String revealToken(SessionRecord record, Cipher authorizedCipher) throws Exception {
        byte[] plain = authorizedCipher.doFinal(record.ciphertext);
        return new String(plain, StandardCharsets.UTF_8);
    }

    /** Systematic cleanup on logout / account deletion / credential reset. */
    public void logout() {
        store.clearAll();
        try {
            KeystoreManager.deleteKey();
        } catch (Exception ignored) {
            // Key already absent — nothing recoverable remains.
        }
        AppIdentifier.reset(appContext);
    }
}
