package com.example.scenario15;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

import java.io.File;

public final class DataRetentionManager {

    private static final String PREF_NAME = "user_prefs";
    private static final String KEY_LAST_IMPORT_TS = "last_import_ts";
    private static final long IMPORT_TTL_MS = 24L * 60L * 60L * 1000L;
    private static final String CACHE_DIR_NAME = "import_cache";

    private DataRetentionManager() {
    }

    public static void recordImportTimestamp(@NonNull Context context, long timestampMs) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().putLong(KEY_LAST_IMPORT_TS, timestampMs).apply();
    }

    public static void cleanupExpiredData(@NonNull Context context, long nowMs) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        long lastTs = prefs.getLong(KEY_LAST_IMPORT_TS, -1L);
        if (lastTs > 0L && nowMs - lastTs > IMPORT_TTL_MS) {
            prefs.edit().remove(KEY_LAST_IMPORT_TS).apply();
            clearCacheFiles(context.getDir(CACHE_DIR_NAME, Context.MODE_PRIVATE));
            SafeLogger.info("Expired import metadata and cache cleared.");
        }
    }

    private static void clearCacheFiles(@NonNull File dir) {
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        for (File file : files) {
            if (file.isFile()) {
                //noinspection ResultOfMethodCallIgnored
                file.delete();
            }
        }
    }
}
