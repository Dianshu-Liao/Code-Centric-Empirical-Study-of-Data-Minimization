package com.example.taskmanager.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import com.example.taskmanager.crypto.CryptoManager;
import com.example.taskmanager.crypto.SecureLog;
import com.example.taskmanager.data.TaskContract.TaskEntry;
import com.example.taskmanager.prefs.UserPreferences;

import java.io.File;

/**
 * Centralized retention / cleanup policy. Rather than isolated point fixes, this
 * class audits every local storage location — SQLite DB, SharedPreferences,
 * internal cache and AndroidKeyStore — so cleanup is systematic.
 */
public class RetentionManager {

    private static final String TAG = "RetentionManager";

    /** Completed tasks are retained for 30 days, then purged. */
    public static final long COMPLETED_TTL_MS = 30L * 24 * 60 * 60 * 1000;

    private final TaskDbHelper helper;

    public RetentionManager(Context context) {
        this.helper = new TaskDbHelper(context.getApplicationContext());
    }

    /** Time-based expiry: delete rows whose retention deadline has passed. */
    public int purgeExpired() {
        SQLiteDatabase db = helper.getWritableDatabase();
        return db.delete(TaskEntry.TABLE,
                TaskEntry.COL_EXPIRES_AT + " > 0 AND " + TaskEntry.COL_EXPIRES_AT + " <= ?",
                new String[] { String.valueOf(System.currentTimeMillis()) });
    }

    /**
     * Full local wipe for logout / account-deletion / credential-reset events.
     * Covers user-generated content, config, cache and cryptographic keys.
     */
    public void wipeAllUserData(Context context) {
        Context app = context.getApplicationContext();

        // 1. User-generated content (SQLite).
        app.deleteDatabase(TaskDbHelper.DB_NAME);

        // 2. Preferences + scoped/resettable identifier.
        UserPreferences.get(app).clearAll();

        // 3. Reconstructible cache.
        clearDir(app.getCacheDir());

        // 4. Cryptographic keys — invalidate so any residual ciphertext is
        //    permanently unreadable.
        try {
            new CryptoManager().deleteAllKeys();
        } catch (Exception e) {
            SecureLog.e(TAG, "key wipe failed");
        }
    }

    private void clearDir(File dir) {
        if (dir == null || !dir.isDirectory()) {
            return;
        }
        File[] children = dir.listFiles();
        if (children == null) {
            return;
        }
        for (File child : children) {
            if (child.isDirectory()) {
                clearDir(child);
            }
            //noinspection ResultOfMethodCallIgnored
            child.delete();
        }
    }
}
