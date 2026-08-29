package com.example;

import android.content.Context;
import android.content.SharedPreferences;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;

/**
 * Manages local user session, encrypted authentication secret vault,
 * time-based session expiry, and session eviction/purging on logout.
 */
public class SecureSessionManager {

    private static final String TAG = "SecureSessionManager";
    private static final String PREF_NAME = "secure_session_prefs";
    private static final String KEY_ENCRYPTED_SECRET = "enc_auth_secret";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_SESSION_TOKEN = "enc_session_token";
    private static final String KEY_EXPIRY_TIMESTAMP = "session_expiry_time";

    private static final String KEY_ALIAS_SECRET_VAULT = "vault_master_key";
    private static final String KEY_ALIAS_SESSION_TOKEN = "session_token_key";

    // Standard session time-to-live: 15 minutes in milliseconds
    public static final long DEFAULT_SESSION_TTL_MS = 15 * 60 * 1000L;

    private final SharedPreferences prefs;
    private final CryptoManager cryptoManager;
    private final SessionDatabaseHelper dbHelper;

    public SecureSessionManager(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        this.cryptoManager = new CryptoManager();
        this.dbHelper = new SessionDatabaseHelper(context.getApplicationContext());

        // Perform time-based cleanup of expired local storage upon initialization
        checkAndPurgeIfExpired();
    }

    /**
     * Creates a new user session with short-lived session token and encrypted auth secret.
     */
    public boolean createSession(String userId, String rawSecretVaultData) {
        long now = System.currentTimeMillis();
        long expiryTime = now + DEFAULT_SESSION_TTL_MS;

        // Generate a random scoped session identifier
        String sessionToken = UUID.randomUUID().toString();

        // Encrypt secret vault data using hardware-backed AES-256-GCM
        String encryptedSecret = cryptoManager.encrypt(KEY_ALIAS_SECRET_VAULT, rawSecretVaultData);
        String encryptedToken = cryptoManager.encrypt(KEY_ALIAS_SESSION_TOKEN, sessionToken);

        if (encryptedSecret == null || encryptedToken == null) {
            AppLogger.e(TAG, "Failed to encrypt credentials during session creation", null);
            return false;
        }

        prefs.edit()
                .putString(KEY_USER_ID, userId)
                .putString(KEY_ENCRYPTED_SECRET, encryptedSecret)
                .putString(KEY_SESSION_TOKEN, encryptedToken)
                .putLong(KEY_EXPIRY_TIMESTAMP, expiryTime)
                .apply();

        // Record session hash in database for session audit tracking
        String tokenHash = hashSha256(sessionToken);
        dbHelper.insertSessionRecord(userId, tokenHash, now, expiryTime);

        AppLogger.i(TAG, "New secure session created with TTL: " + (DEFAULT_SESSION_TTL_MS / 1000) + "s");
        return true;
    }

    /**
     * Checks if a session is currently active and unexpired.
     */
    public boolean isSessionActive() {
        long expiryTime = prefs.getLong(KEY_EXPIRY_TIMESTAMP, 0L);
        long now = System.currentTimeMillis();

        if (expiryTime <= now || prefs.getString(KEY_USER_ID, null) == null) {
            checkAndPurgeIfExpired();
            return false;
        }
        return true;
    }

    /**
     * Retrieves current active user ID if session is valid.
     */
    public String getActiveUserId() {
        if (!isSessionActive()) {
            return null;
        }
        return prefs.getString(KEY_USER_ID, null);
    }

    /**
     * Retrieves and decrypts the stored auth secret vault payload if session is valid.
     */
    public String getDecryptedAuthSecret() {
        if (!isSessionActive()) {
            AppLogger.w(TAG, "Attempted secret retrieval while session is inactive or expired");
            return null;
        }

        String encryptedSecret = prefs.getString(KEY_ENCRYPTED_SECRET, null);
        if (encryptedSecret == null) return null;

        return cryptoManager.decrypt(KEY_ALIAS_SECRET_VAULT, encryptedSecret);
    }

    /**
     * Calculates remaining session lifetime in seconds.
     */
    public long getRemainingSessionSeconds() {
        long expiryTime = prefs.getLong(KEY_EXPIRY_TIMESTAMP, 0L);
        long now = System.currentTimeMillis();
        long diff = expiryTime - now;
        return diff > 0 ? diff / 1000 : 0;
    }

    /**
     * Checks if session has passed expiry time and performs complete local state eviction.
     */
    public void checkAndPurgeIfExpired() {
        long expiryTime = prefs.getLong(KEY_EXPIRY_TIMESTAMP, 0L);
        long now = System.currentTimeMillis();

        if (expiryTime > 0 && now >= expiryTime) {
            AppLogger.i(TAG, "Session time-to-live expired. Evicting session and credentials.");
            clearLocalSession();
        }

        // Also clean up database records
        dbHelper.purgeExpiredSessions(now);
    }

    /**
     * Logout / Reset event: Immediately revokes session, purges preferences, revokes database records,
     * and invalidates hardware keystore keys.
     */
    public void logout() {
        String userId = prefs.getString(KEY_USER_ID, null);
        if (userId != null) {
            dbHelper.revokeAllUserSessions(userId);
        }

        clearLocalSession();

        // Invalidate key material from AndroidKeyStore
        cryptoManager.deleteKey(KEY_ALIAS_SECRET_VAULT);
        cryptoManager.deleteKey(KEY_ALIAS_SESSION_TOKEN);

        AppLogger.i(TAG, "User logged out. All session tokens and keys invalidated.");
    }

    private void clearLocalSession() {
        prefs.edit().clear().apply();
    }

    private String hashSha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            return "HASH_ERROR";
        }
    }
}
