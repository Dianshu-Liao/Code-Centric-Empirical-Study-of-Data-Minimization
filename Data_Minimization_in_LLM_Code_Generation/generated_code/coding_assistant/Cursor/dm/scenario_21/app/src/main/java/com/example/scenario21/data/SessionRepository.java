package com.example.scenario21.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.scenario21.security.SecureCryptoManager;

import java.io.File;
import java.security.GeneralSecurityException;

import javax.crypto.Cipher;

public final class SessionRepository {
    private static final String PREF_NAME = "secure_session_prefs";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_ISSUED_AT = "issued_at";
    private static final String KEY_EXPIRES_AT = "expires_at";
    private static final String KEY_TOKEN_IV = "token_iv";
    private static final String KEY_TOKEN_CIPHER = "token_cipher";

    private final Context appContext;
    private final SharedPreferences prefs;
    private final SessionDatabaseHelper databaseHelper;
    private final SecureCryptoManager cryptoManager;

    public SessionRepository(Context context) {
        this.appContext = context.getApplicationContext();
        this.prefs = appContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        this.databaseHelper = new SessionDatabaseHelper(appContext);
        this.cryptoManager = new SecureCryptoManager();
    }

    public void saveSession(SessionRecord record, Cipher authenticatedCipher) throws GeneralSecurityException {
        SecureCryptoManager.EncryptedPayload payload = cryptoManager.encryptWithCipher(
                authenticatedCipher,
                record.getAccessToken()
        );

        prefs.edit()
                .putString(KEY_USERNAME, record.getUsername())
                .putLong(KEY_ISSUED_AT, record.getIssuedAt())
                .putLong(KEY_EXPIRES_AT, record.getExpiresAt())
                .putString(KEY_TOKEN_IV, payload.ivB64)
                .putString(KEY_TOKEN_CIPHER, payload.cipherB64)
                .apply();

        databaseHelper.replaceSessionMetadata(record.getUsername(), record.getIssuedAt(), record.getExpiresAt());
    }

    public SessionRecord getActiveSession() {
        cleanupExpiredData();

        String username = prefs.getString(KEY_USERNAME, null);
        long issuedAt = prefs.getLong(KEY_ISSUED_AT, -1L);
        long expiresAt = prefs.getLong(KEY_EXPIRES_AT, -1L);
        String ivB64 = prefs.getString(KEY_TOKEN_IV, null);
        String cipherB64 = prefs.getString(KEY_TOKEN_CIPHER, null);

        if (username == null || issuedAt < 0 || expiresAt < 0 || ivB64 == null || cipherB64 == null) {
            return null;
        }

        long now = System.currentTimeMillis();
        if (now >= expiresAt) {
            clearLocalSession();
            return null;
        }

        return new SessionRecord(0L, username, null, issuedAt, expiresAt);
    }

    public SessionRecord getActiveSessionMetadata() {
        cleanupExpiredData();
        return databaseHelper.getActiveSessionMetadata(System.currentTimeMillis());
    }

    public void logout() {
        clearLocalSession();
    }

    public void clearAllUserDataForAccountDeletion() {
        clearLocalSession();
        clearAppCache();
    }

    private void cleanupExpiredData() {
        long now = System.currentTimeMillis();
        databaseHelper.deleteExpired(now);

        long expiresAt = prefs.getLong(KEY_EXPIRES_AT, -1L);
        if (expiresAt > 0 && now >= expiresAt) {
            clearLocalSession();
        }
    }

    private void clearLocalSession() {
        prefs.edit().clear().apply();
        databaseHelper.deleteAll();
        try {
            cryptoManager.invalidateKey();
        } catch (GeneralSecurityException ignored) {
        }
    }

    private void clearAppCache() {
        deleteFilesRecursively(appContext.getCacheDir());
    }

    private void deleteFilesRecursively(File file) {
        if (file == null || !file.exists()) {
            return;
        }
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteFilesRecursively(child);
                }
            }
        }
        if (!file.delete()) {
            // Ignore failures; best effort cleanup.
        }
    }
}
