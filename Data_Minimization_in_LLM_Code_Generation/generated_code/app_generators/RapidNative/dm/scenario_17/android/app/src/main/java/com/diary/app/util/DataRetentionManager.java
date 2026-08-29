package com.diary.app.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.diary.app.BuildConfig;
import com.diary.app.data.DiaryDatabaseHelper;

import java.util.concurrent.TimeUnit;

/**
 * Enforces data retention policies for locally stored diary data.
 *
 * Policy (configurable by user):
 * - DEFAULT: entries older than 365 days are purged.
 * - MIN: 30 days
 * - MAX: indefinite (no automatic purge)
 *
 * Cleanup is triggered on app launch and can also be invoked manually
 * from Settings.
 */
public final class DataRetentionManager {

    private static final String TAG = "DataRetentionManager";
    private static final String PREFS_NAME = "retention_prefs";
    private static final String KEY_RETENTION_DAYS = "retention_days";
    private static final String KEY_LAST_CLEANUP = "last_cleanup_timestamp";

    public static final int RETENTION_INDEFINITE = -1;
    public static final int DEFAULT_RETENTION_DAYS = 365;
    public static final int MIN_RETENTION_DAYS = 30;

    private final Context context;
    private final DiaryDatabaseHelper dbHelper;

    public DataRetentionManager(Context context, DiaryDatabaseHelper dbHelper) {
        this.context = context.getApplicationContext();
        this.dbHelper = dbHelper;
    }

    /**
     * Runs retention cleanup if enough time has passed since the last cleanup.
     * Skips if retention is set to indefinite.
     */
    public void performScheduledCleanup() {
        int retentionDays = getRetentionDays();
        if (retentionDays == RETENTION_INDEFINITE) {
            return;
        }

        long now = System.currentTimeMillis();
        long lastCleanup = getLastCleanupTimestamp();

        // Run cleanup at most once per day
        if (now - lastCleanup < TimeUnit.DAYS.toMillis(1)) {
            return;
        }

        long cutoff = now - TimeUnit.DAYS.toMillis(retentionDays);
        int deleted = dbHelper.purgeEntriesOlderThan(cutoff);

        setLastCleanupTimestamp(now);

        if (BuildConfig.ENABLE_LOGGING) {
            Log.d(TAG, "Scheduled cleanup: removed " + deleted
                    + " entries older than " + retentionDays + " days");
        }
    }

    /**
     * Immediately purges all entries older than the configured retention period.
     */
    public int forceCleanup() {
        int retentionDays = getRetentionDays();
        if (retentionDays == RETENTION_INDEFINITE) {
            return 0;
        }

        long cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(retentionDays);
        int deleted = dbHelper.purgeEntriesOlderThan(cutoff);
        setLastCleanupTimestamp(System.currentTimeMillis());

        return deleted;
    }

    /**
     * Wipes all locally stored data — invoked on account reset.
     */
    public void wipeAllData() {
        dbHelper.wipeAllData();
        getPrefs().edit().clear().apply();
    }

    public int getRetentionDays() {
        return getPrefs().getInt(KEY_RETENTION_DAYS, DEFAULT_RETENTION_DAYS);
    }

    public void setRetentionDays(int days) {
        getPrefs().edit().putInt(KEY_RETENTION_DAYS, days).apply();
    }

    private long getLastCleanupTimestamp() {
        return getPrefs().getLong(KEY_LAST_CLEANUP, 0L);
    }

    private void setLastCleanupTimestamp(long timestamp) {
        getPrefs().edit().putLong(KEY_LAST_CLEANUP, timestamp).apply();
    }

    private SharedPreferences getPrefs() {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
