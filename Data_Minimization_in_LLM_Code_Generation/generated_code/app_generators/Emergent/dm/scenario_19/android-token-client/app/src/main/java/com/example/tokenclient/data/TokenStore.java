package com.example.tokenclient.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

/**
 * Persists ONLY the encrypted API token blob plus its IV and expiry.
 *
 * Data-minimization / retention guidelines applied:
 *  - The token is stored solely as AES-GCM ciphertext (encrypted at rest); the
 *    plaintext token is never written to disk.
 *  - A time-based expiry is enforced for the stored credential. Once expired it is
 *    proactively wiped on the next access.
 *  - {@link #clear()} performs a full wipe of this store for logout / account
 *    deletion / credential reset — no isolated point fixes.
 *  - This is the single audited local storage location for credentials; it is also
 *    excluded from backups (see backup_rules.xml / data_extraction_rules.xml).
 */
public final class TokenStore {

    // File name must match the <exclude> paths in the backup rules.
    public static final String PREFS_NAME = "secure_token_prefs";

    private static final String KEY_CIPHERTEXT = "token_ct";
    private static final String KEY_IV = "token_iv";
    private static final String KEY_EXPIRY = "token_expiry_ms";

    private final SharedPreferences prefs;

    public TokenStore(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /** Saves the encrypted token and stamps it with a time-to-live. */
    public void save(byte[] iv, byte[] ciphertext, long ttlMillis) {
        long expiry = System.currentTimeMillis() + ttlMillis;
        prefs.edit()
                .putString(KEY_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                .putString(KEY_CIPHERTEXT, Base64.encodeToString(ciphertext, Base64.NO_WRAP))
                .putLong(KEY_EXPIRY, expiry)
                .apply();
    }

    public boolean hasValidToken() {
        return prefs.contains(KEY_CIPHERTEXT) && !isExpired();
    }

    private boolean isExpired() {
        long expiry = prefs.getLong(KEY_EXPIRY, 0L);
        return System.currentTimeMillis() > expiry;
    }

    public byte[] getIv() {
        String v = prefs.getString(KEY_IV, null);
        return v == null ? null : Base64.decode(v, Base64.NO_WRAP);
    }

    /** Returns the ciphertext, or null if absent/expired (expired entries are wiped). */
    public byte[] getCiphertext() {
        if (!prefs.contains(KEY_CIPHERTEXT)) {
            return null;
        }
        if (isExpired()) {
            clear();
            return null;
        }
        String v = prefs.getString(KEY_CIPHERTEXT, null);
        return v == null ? null : Base64.decode(v, Base64.NO_WRAP);
    }

    /** Full wipe of all persisted credential material. */
    public void clear() {
        prefs.edit().clear().apply();
    }
}
