package com.example.taskmanager.util;

import android.content.Context;

import com.example.taskmanager.data.TaskRepository;
import com.example.taskmanager.prefs.AppPreferences;
import com.example.taskmanager.security.CryptoManager;
import com.example.taskmanager.security.SecretVault;
import com.example.taskmanager.security.Session;

/**
 * Systematic retention & cleanup policy that audits EVERY local storage
 * location (SQLite, internal files, SharedPreferences, AndroidKeyStore, and the
 * in-memory session) rather than fixing them in isolation.
 */
public final class RetentionPolicy {

    private static final String TAG = "RetentionPolicy";
    private static final long DAY_MILLIS = 24L * 60L * 60L * 1000L;

    private RetentionPolicy() {}

    /** Time-based expiry of completed tasks; run on each successful unlock. */
    public static void enforce(Context ctx) {
        int days = AppPreferences.getRetentionDays(ctx);
        long cutoff = System.currentTimeMillis() - days * DAY_MILLIS;
        int purged = new TaskRepository(ctx).purgeExpiredCompleted(cutoff);
        SecureLog.d(TAG, "Purged expired completed tasks count=" + purged);
    }

    /**
     * Full cleanup on logout / account deletion / credential reset. Wipes:
     *   - all task rows and the database file (SQLite),
     *   - the wrapped-key vault (internal file),
     *   - the AndroidKeyStore master key,
     *   - the in-memory session DEK,
     *   - all SharedPreferences.
     */
    public static void wipeAllLocalData(Context ctx) {
        try {
            new TaskRepository(ctx).wipeAll();
            ctx.deleteDatabase("tasks.db");
            SecretVault.wipe(ctx);
            Session.clear();
            CryptoManager.deleteKey();
            AppPreferences.clear(ctx);
            SecureLog.i(TAG, "Local data wipe completed");
        } catch (Exception e) {
            SecureLog.e(TAG, "Local data wipe encountered an error", e);
        }
    }

    /** Lock the session without deleting persisted (encrypted) data. */
    public static void lockSession() {
        Session.clear();
    }
}
