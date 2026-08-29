package com.securelogin;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;
import android.util.Log;

import java.nio.charset.StandardCharsets;

/**
 * Manages encrypted credential storage with time-based expiry.
 *
 * Data minimization compliance:
 * - Credentials are encrypted at rest via AES-256-GCM (CryptoHelper).
 * - Stored in app-private SharedPreferences (not accessible to other apps).
 * - Time-based expiry enforced on every read.
 * - Excluded from backups via backup_rules.xml.
 * - Cleaned up on logout/credential reset.
 */
public class CredentialsManager {

    private static final String TAG = "CredentialsManager";
    private static final String PREFS_NAME = "com.securelogin.credentials_prefs";
    private static final String KEY_ENCRYPTED_USERNAME = "encrypted_username";
    private static final String KEY_ENCRYPTED_PASSWORD = "encrypted_password";
    private static final String KEY_STORED_AT_MILLIS = "stored_at_millis";

    // Credentials expire after 7 days (configurable)
    private static final long CREDENTIAL_EXPIRY_MILLIS = 7 * 24 * 60 * 60 * 1000L;

    private final SharedPreferences prefs;

    public CredentialsManager(Context context) {
        // Use MODE_PRIVATE — data is isolated to this app
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Stores encrypted credentials with a timestamp for expiry tracking.
     *
     * @param username Plaintext username (never logged).
     * @param password Plaintext password (never logged).
     */
    public void storeCredentials(String username, String password) {
        if (username == null || password == null) return;

        byte[] encryptedUsername = CryptoHelper.encrypt(
                username.getBytes(StandardCharsets.UTF_8));
        byte[] encryptedPassword = CryptoHelper.encrypt(
                password.getBytes(StandardCharsets.UTF_8));

        if (encryptedUsername == null || encryptedPassword == null) {
            if (BuildConfig.ENABLE_DEBUG_LOGGING && Log.isLoggable(TAG, Log.ERROR)) {
                Log.e(TAG, "Encryption failed, credentials not stored");
            }
            return;
        }

        prefs.edit()
                .putString(KEY_ENCRYPTED_USERNAME,
                        Base64.encodeToString(encryptedUsername, Base64.NO_WRAP))
                .putString(KEY_ENCRYPTED_PASSWORD,
                        Base64.encodeToString(encryptedPassword, Base64.NO_WRAP))
                .putLong(KEY_STORED_AT_MILLIS, System.currentTimeMillis())
                .apply();

        if (BuildConfig.ENABLE_DEBUG_LOGGING && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, "Credentials stored (encrypted)");
        }
    }

    /**
     * Retrieves stored credentials if they exist and have not expired.
     *
     * @return Credentials object containing username and password, or null if
     *         no credentials are stored or they have expired.
     */
    public Credentials getCredentials() {
        String encryptedUsernameB64 = prefs.getString(KEY_ENCRYPTED_USERNAME, null);
        String encryptedPasswordB64 = prefs.getString(KEY_ENCRYPTED_PASSWORD, null);
        long storedAt = prefs.getLong(KEY_STORED_AT_MILLIS, 0);

        if (encryptedUsernameB64 == null || encryptedPasswordB64 == null || storedAt == 0) {
            return null;
        }

        // Enforce time-based expiry
        if (System.currentTimeMillis() - storedAt > CREDENTIAL_EXPIRY_MILLIS) {
            if (BuildConfig.ENABLE_DEBUG_LOGGING && Log.isLoggable(TAG, Log.INFO)) {
                Log.i(TAG, "Stored credentials expired, clearing");
            }
            clearCredentials();
            return null;
        }

        byte[] encryptedUsername = Base64.decode(encryptedUsernameB64, Base64.NO_WRAP);
        byte[] encryptedPassword = Base64.decode(encryptedPasswordB64, Base64.NO_WRAP);

        byte[] usernameBytes = CryptoHelper.decrypt(encryptedUsername);
        byte[] passwordBytes = CryptoHelper.decrypt(encryptedPassword);

        if (usernameBytes == null || passwordBytes == null) {
            if (BuildConfig.ENABLE_DEBUG_LOGGING && Log.isLoggable(TAG, Log.ERROR)) {
                Log.e(TAG, "Decryption failed, clearing corrupted credentials");
            }
            clearCredentials();
            return null;
        }

        return new Credentials(
                new String(usernameBytes, StandardCharsets.UTF_8),
                new String(passwordBytes, StandardCharsets.UTF_8)
        );
    }

    /**
     * Returns whether valid (non-expired) credentials are stored.
     */
    public boolean hasValidCredentials() {
        return getCredentials() != null;
    }

    /**
     * Clears all stored credentials and their metadata.
     * Called on logout, credential reset, or expiry.
     */
    public void clearCredentials() {
        prefs.edit()
                .remove(KEY_ENCRYPTED_USERNAME)
                .remove(KEY_ENCRYPTED_PASSWORD)
                .remove(KEY_STORED_AT_MILLIS)
                .apply();
        if (BuildConfig.ENABLE_DEBUG_LOGGING && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, "Credentials cleared");
        }
    }

    /**
     * Simple data class for decrypted credentials.
     * Never logged or persisted in plaintext.
     */
    public static class Credentials {
        public final String username;
        public final String password;

        Credentials(String username, String password) {
            this.username = username;
            this.password = password;
        }
    }
}
