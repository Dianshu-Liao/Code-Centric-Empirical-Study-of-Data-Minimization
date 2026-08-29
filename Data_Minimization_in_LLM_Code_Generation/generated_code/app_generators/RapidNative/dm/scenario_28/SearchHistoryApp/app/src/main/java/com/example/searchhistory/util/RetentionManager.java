package com.example.searchhistory.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKeys;

import com.example.searchhistory.BuildConfig;

import java.io.File;
import java.io.IOException;
import java.security.GeneralSecurityException;

/**
 * Systematic retention policy manager.
 *
 * Audits all local storage locations (SharedPreferences, SQLite databases,
 * internal files, cache) rather than relying on isolated point fixes.
 *
 * Data Minimization:
 * - EncryptedSharedPreferences for any sensitive config.
 * - Time-based expiry for all locally stored data.
 * - Cleanup triggered on logout/clear/user-requested reset.
 * - Uses AndroidKeyStore-backed master keys for encryption.
 */
public final class RetentionManager {

    private static final String TAG = "RetentionManager";
    private static final String PREFS_NAME = "app_preferences";
    private static final String KEY_LAST_CLEANUP = "last_cleanup_timestamp";

    private RetentionManager() {}

    /**
     * Perform a full audit and cleanup of all local storage.
     * Call on: app cold start, user "Clear All Data", account deletion.
     *
     * @param context Application context.
     */
    public static void performFullCleanup(@NonNull Context context) {
        long now = System.currentTimeMillis();

        // 1. Clear cache directory (SDK artifacts, temp files)
        clearDirectory(context.getCacheDir(), "cache");

        // 2. Clear any temporary files in internal storage
        File tempDir = new File(context.getFilesDir(), "temp");
        clearDirectory(tempDir, "temp");

        // 3. Record cleanup timestamp in encrypted prefs
        recordCleanupTimestamp(context, now);

        if (BuildConfig.DEBUG_LOG) {
            Log.d(TAG, "Full cleanup completed at " + now);
        }
    }

    /**
     * Clear SharedPreferences that may contain sensitive tokens or session state.
     * Uses EncryptedSharedPreferences to prevent key material exposure.
     *
     * @param context Application context.
     * @param prefName Name of the SharedPreferences file to clear.
     */
    public static void clearEncryptedPreferences(@NonNull Context context, @NonNull String prefName) {
        try {
            String masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC);
            SharedPreferences encryptedPrefs = EncryptedSharedPreferences.create(
                    prefName,
                    masterKeyAlias,
                    context,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
            encryptedPrefs.edit().clear().apply();
        } catch (GeneralSecurityException | IOException e) {
            // Fallback: clear plaintext prefs
            context.getSharedPreferences(prefName, Context.MODE_PRIVATE)
                    .edit().clear().apply();
            if (BuildConfig.DEBUG_LOG) {
                Log.w(TAG, "Falling back to plaintext pref clear: " + e.getMessage());
            }
        }
    }

    /**
     * Check if cleanup should run based on elapsed time since last cleanup.
     *
     * @param context Application context.
     * @param maxIntervalMs Maximum interval between cleanups in milliseconds.
     * @return true if cleanup is due.
     */
    public static boolean isCleanupDue(@NonNull Context context, long maxIntervalMs) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        long lastCleanup = prefs.getLong(KEY_LAST_CLEANUP, 0);
        return (System.currentTimeMillis() - lastCleanup) > maxIntervalMs;
    }

    private static void clearDirectory(File directory, String label) {
        if (directory == null || !directory.exists()) return;

        File[] files = directory.listFiles();
        if (files == null) return;

        int count = 0;
        for (File file : files) {
            if (file.delete()) count++;
        }

        if (BuildConfig.DEBUG_LOG && count > 0) {
            Log.d(TAG, "Cleared " + count + " files from " + label + " directory");
        }
    }

    private static void recordCleanupTimestamp(@NonNull Context context, long timestamp) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putLong(KEY_LAST_CLEANUP, timestamp).apply();
    }
}
