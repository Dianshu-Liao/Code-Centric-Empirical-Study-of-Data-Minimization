package com.example.diary.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

import java.util.concurrent.TimeUnit;

/**
 * Systematic local-retention policy.
 *
 * A single place that audits local storage for expired sensitive data instead of
 * scattered point fixes. The retention window is user-configurable and stored as a
 * non-sensitive integer flag in SharedPreferences.
 *
 * Default = {@link #RETENTION_DISABLED} (0) so user-generated content is preserved
 * for continuity; when the user opts into a window, older entries are purged on every
 * app start.
 */
public final class RetentionManager {

    public static final String PREFS_NAME = "diary_settings"; // holds only non-sensitive flags
    public static final String KEY_RETENTION_DAYS = "retention_days";
    public static final int RETENTION_DISABLED = 0;

    private RetentionManager() {
    }

    public static SharedPreferences prefs(@NonNull Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static int getRetentionDays(@NonNull Context context) {
        return prefs(context).getInt(KEY_RETENTION_DAYS, RETENTION_DISABLED);
    }

    public static void setRetentionDays(@NonNull Context context, int days) {
        prefs(context).edit().putInt(KEY_RETENTION_DAYS, Math.max(0, days)).apply();
    }

    /**
     * Purges entries older than the configured retention window. Returns the number of
     * removed rows (0 if retention is disabled).
     */
    public static int purgeExpired(@NonNull Context context, @NonNull DiaryRepository repository) {
        int days = getRetentionDays(context);
        if (days <= RETENTION_DISABLED) {
            return 0;
        }
        long cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(days);
        return repository.deleteOlderThan(cutoff);
    }
}
