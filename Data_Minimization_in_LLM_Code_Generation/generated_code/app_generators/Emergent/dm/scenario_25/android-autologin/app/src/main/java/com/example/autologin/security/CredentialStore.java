package com.example.autologin.security;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import com.example.autologin.model.Credentials;
import com.example.autologin.util.SecureLog;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

import javax.crypto.Cipher;

/**
 * Persists the encrypted credential blob and enforces a retention policy.
 *
 * <p>Data minimization applied:</p>
 * <ul>
 *   <li>Stores ONLY the GCM ciphertext, its IV and a creation timestamp.
 *       The plaintext key never touches this file (it stays in
 *       AndroidKeyStore).</li>
 *   <li>Time-based expiry: stored credentials are treated as absent once
 *       {@link #MAX_AGE_MILLIS} has elapsed, and are proactively cleared.</li>
 *   <li>{@link #clear()} performs a full cleanup (ciphertext, IV, timestamp
 *       AND the keystore key) and is the single place invoked on logout,
 *       account deletion and credential reset.</li>
 *   <li>The username and password are joined with a control character and
 *       encrypted as one blob — nothing is stored in the clear.</li>
 * </ul>
 */
public final class CredentialStore {

    private static final String PREFS_NAME = "auto_login_secure_store";
    private static final String KEY_CIPHERTEXT = "cred_ct";
    private static final String KEY_IV = "cred_iv";
    private static final String KEY_CREATED_AT = "cred_created_at";

    // Retention policy: credentials expire 14 days after they were saved.
    private static final long MAX_AGE_MILLIS = TimeUnit.DAYS.toMillis(14);

    private static final char FIELD_SEPARATOR = '\u0000';

    private final SharedPreferences prefs;
    private final CredentialCryptoManager cryptoManager;

    public CredentialStore(Context context, CredentialCryptoManager cryptoManager) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.cryptoManager = cryptoManager;
    }

    /** True only if a non-expired encrypted credential blob is present. */
    public boolean hasValidCredentials() {
        if (!prefs.contains(KEY_CIPHERTEXT) || !prefs.contains(KEY_IV)) {
            return false;
        }
        if (isExpired()) {
            SecureLog.d("Stored credentials expired; clearing.");
            clear();
            return false;
        }
        return true;
    }

    private boolean isExpired() {
        long createdAt = prefs.getLong(KEY_CREATED_AT, 0L);
        return createdAt <= 0L
                || (System.currentTimeMillis() - createdAt) > MAX_AGE_MILLIS;
    }

    /** IV needed to build the decrypt cipher for the biometric session. */
    public byte[] getStoredIv() {
        String ivB64 = prefs.getString(KEY_IV, null);
        if (ivB64 == null) {
            return null;
        }
        return Base64.decode(ivB64, Base64.NO_WRAP);
    }

    /**
     * Encrypts and persists the given credentials using a cipher that has
     * already been unlocked by BiometricPrompt.
     */
    public void save(Credentials credentials, Cipher encryptCipher) throws Exception {
        byte[] plaintext = joinFields(credentials);
        try {
            byte[] ciphertext = encryptCipher.doFinal(plaintext);
            byte[] iv = encryptCipher.getIV();

            prefs.edit()
                    .putString(KEY_CIPHERTEXT, Base64.encodeToString(ciphertext, Base64.NO_WRAP))
                    .putString(KEY_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                    .putLong(KEY_CREATED_AT, System.currentTimeMillis())
                    .apply();
        } finally {
            java.util.Arrays.fill(plaintext, (byte) 0);
        }
    }

    /**
     * Decrypts the stored blob using a cipher already unlocked by
     * BiometricPrompt and returns the recovered credentials.
     */
    public Credentials load(Cipher decryptCipher) throws Exception {
        String ctB64 = prefs.getString(KEY_CIPHERTEXT, null);
        if (ctB64 == null) {
            return null;
        }
        byte[] ciphertext = Base64.decode(ctB64, Base64.NO_WRAP);
        byte[] plaintext = decryptCipher.doFinal(ciphertext);
        try {
            return splitFields(plaintext);
        } finally {
            java.util.Arrays.fill(plaintext, (byte) 0);
        }
    }

    /**
     * Full retention cleanup: wipes the encrypted blob, IV, timestamp and the
     * AndroidKeyStore key. Called on logout / account deletion / reset.
     */
    public void clear() {
        prefs.edit()
                .remove(KEY_CIPHERTEXT)
                .remove(KEY_IV)
                .remove(KEY_CREATED_AT)
                .apply();
        try {
            cryptoManager.deleteKey();
        } catch (Exception e) {
            SecureLog.e("Failed to delete credential key", e);
        }
    }

    private byte[] joinFields(Credentials credentials) {
        StringBuilder sb = new StringBuilder();
        sb.append(credentials.getUsername());
        sb.append(FIELD_SEPARATOR);
        sb.append(credentials.getPassword());
        byte[] bytes = sb.toString().getBytes(StandardCharsets.UTF_8);
        // Best-effort wipe of the temporary builder contents.
        sb.setLength(0);
        return bytes;
    }

    private Credentials splitFields(byte[] plaintext) {
        String joined = new String(plaintext, StandardCharsets.UTF_8);
        int sep = joined.indexOf(FIELD_SEPARATOR);
        if (sep < 0) {
            return null;
        }
        String username = joined.substring(0, sep);
        char[] password = joined.substring(sep + 1).toCharArray();
        return new Credentials(username, password);
    }
}
