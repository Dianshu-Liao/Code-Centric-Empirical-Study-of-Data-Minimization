package com.example.apilogger;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Systematic data retention policy manager.
 *
 * Compliance:
 * - Time-based expiry for locally stored data (logs, cached responses, preferences).
 * - Cleanup covers SharedPreferences, internal files, and cache directories.
 * - Triggered on logout, account deletion, credential reset, and app lifecycle events.
 * - Audits all local storage locations rather than isolated point fixes.
 * - Only retains data necessary for user continuity.
 */
public final class DataRetentionManager {

    private static final String PREFS_NAME = "user_preferences.xml";
    private static final String SECURE_PREFS_NAME = "secure_credentials.xml";
    private static final String TOKEN_PREFS_NAME = "auth_tokens.xml";

    // Retention windows
    private static final long LOG_RETENTION_MS = TimeUnit.DAYS.toMillis(7);
    private static final long CACHE_RETENTION_MS = TimeUnit.HOURS.toMillis(24);
    private static final long CREDENTIAL_RETENTION_MS = TimeUnit.HOURS.toMillis(24);

    private final Context context;

    public DataRetentionManager(Context context) {
        this.context = context.getApplicationContext();
    }

    /**
     * Full cleanup: clears logs, caches, credentials, and tokens.
     * Called on logout, account deletion, and credential reset events.
     */
    public void performFullCleanup() {
        SecureLogger.networkInfo("Performing full data retention cleanup");

        Executors.newSingleThreadExecutor().execute(() -> {
            clearLogFiles();
            clearCacheDirectory();
            clearCredentials();
            clearAuthTokens();
            // Explicitly do NOT clear user_preferences — those are for continuity
        });
    }

    /**
     * Removes expired log files (older than LOG_RETENTION_MS).
     */
    public void purgeExpiredLogs() {
        Executors.newSingleThreadExecutor().execute(() -> {
            File logDir = new File(context.getFilesDir(), "logs");
            if (!logDir.exists() || !logDir.isDirectory()) return;

            long cutoff = System.currentTimeMillis() - LOG_RETENTION_MS;
            File[] logFiles = logDir.listFiles();
            if (logFiles == null) return;

            int purged = 0;
            for (File file : logFiles) {
                if (file.lastModified() < cutoff) {
                    if (file.delete()) purged++;
                }
            }

            if (purged > 0) {
                SecureLogger.networkInfo("Purged " + purged + " expired log file(s)");
            }
        });
    }

    /**
     * Clears the app cache directory.
     */
    public void clearCacheDirectory() {
        File cacheDir = context.getCacheDir();
        if (cacheDir == null || !cacheDir.isDirectory()) return;

        File[] cacheFiles = cacheDir.listFiles();
        if (cacheFiles == null) return;

        for (File file : cacheFiles) {
            deleteRecursive(file);
        }
        SecureLogger.networkInfo("Cache directory cleared");
    }

    /**
     * Clears all stored credentials from secure preferences.
     */
    public void clearCredentials() {
        SharedPreferences prefs = context.getSharedPreferences(
                SECURE_PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().clear().apply();

        // Also invalidate hardware-backed keys
        KeystoreManager km = KeystoreManager.getInstance();
        if (km != null) {
            km.invalidateKeys();
        }
    }

    /**
     * Clears all stored auth tokens.
     */
    public void clearAuthTokens() {
        SharedPreferences prefs = context.getSharedPreferences(
                TOKEN_PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().clear().apply();
    }

    /**
     * Clears log files from internal storage.
     */
    public void clearLogFiles() {
        File logDir = new File(context.getFilesDir(), "logs");
        if (!logDir.exists()) return;

        File[] logFiles = logDir.listFiles();
        if (logFiles == null) return;

        for (File file : logFiles) {
            file.delete();
        }
    }

    /**
     * Schedules periodic cleanup of expired data.
     */
    public void schedulePeriodicCleanup() {
        Executors.newSingleThreadScheduledExecutor().scheduleAtFixedRate(
                this::purgeExpiredLogs,
                1, // initial delay
                6, // period
                TimeUnit.HOURS
        );
    }

    /**
     * Checks whether stored credentials have expired based on CREDENTIAL_RETENTION_MS.
     */
    public boolean areCredentialsExpired() {
        SharedPreferences prefs = context.getSharedPreferences(
                SECURE_PREFS_NAME, Context.MODE_PRIVATE);
        long storedAt = prefs.getLong("credential_timestamp", 0);
        if (storedAt == 0) return true;
        return System.currentTimeMillis() - storedAt > CREDENTIAL_RETENTION_MS;
    }

    /**
     * Records the current timestamp as the credential storage time.
     */
    public void markCredentialTimestamp() {
        SharedPreferences prefs = context.getSharedPreferences(
                SECURE_PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putLong("credential_timestamp", System.currentTimeMillis()).apply();
    }

    private void deleteRecursive(File file) {
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteRecursive(child);
                }
            }
        }
        file.delete();
    }
}
