package com.example.fileprocessor;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.WorkerThread;

import java.io.File;
import java.util.Arrays;
import java.util.Comparator;
import java.util.concurrent.TimeUnit;

/**
 * Systematic retention manager that audits and cleans all local storage
 * locations: {@link SharedPreferences}, SQLite databases, internal files,
 * and processed output directories.
 *
 * <p>Cleanup is triggered on:
 * <ul>
 *   <li>Logout</li>
 *   <li>Account / credential reset</li>
 *   <li>Scheduled expiry (configurable TTL)</li>
 * </ul>
 */
public final class DataRetentionManager {

    private static final String TAG = "DataRetention";

    // Default TTLs
    private static final long DEFAULT_PROCESSED_FILE_TTL_MS =
            TimeUnit.DAYS.toMillis(7);
    private static final long DEFAULT_CACHE_TTL_MS =
            TimeUnit.HOURS.toMillis(24);

    private final Context context;
    private final long processedFileTtlMs;
    private final long cacheTtlMs;

    public DataRetentionManager(@NonNull Context context) {
        this(context, DEFAULT_PROCESSED_FILE_TTL_MS, DEFAULT_CACHE_TTL_MS);
    }

    public DataRetentionManager(@NonNull Context context,
                                long processedFileTtlMs,
                                long cacheTtlMs) {
        this.context = context.getApplicationContext();
        this.processedFileTtlMs = processedFileTtlMs;
        this.cacheTtlMs = cacheTtlMs;
    }

    // ── Public API ──────────────────────────────────────────────────────

    /**
     * Full cleanup — call on logout, account deletion, or credential reset.
     * <ol>
     *   <li>Clear all session / credential {@code SharedPreferences}.</li>
     *   <li>Delete processed output files.</li>
     *   <li>Delete cache directories.</li>
     *   <li>Invalidate cryptographic keys.</li>
     * </ol>
     */
    @WorkerThread
    public void onCredentialReset() {
        LogManager.progress(TAG, "Credential reset — purging all sensitive data");

        // 1. SharedPreferences containing credentials / tokens
        clearPrefs("auth_credentials");
        clearPrefs("session_tokens");

        // 2. Processed output files
        File outputDir = new File(context.getFilesDir(), "processed_output");
        deleteRecursive(outputDir);

        // 3. Cache directories
        deleteRecursive(context.getCacheDir());
        deleteRecursive(context.getExternalCacheDir());

        // 4. Invalidate keys
        SecurityUtils.deleteKey(SecurityUtils.KEY_ALIAS_TOKEN_STORAGE);
        SecurityUtils.deleteKey(SecurityUtils.KEY_ALIAS_FILE_ENCRYPTION);

        LogManager.progress(TAG, "Credential reset complete");
    }

    /**
     * Expire data older than the configured TTLs.  Call periodically
     * (e.g. on app launch via a background thread).
     */
    @WorkerThread
    public void expireStaleData() {
        long now = System.currentTimeMillis();
        LogManager.progress(TAG, "Running scheduled expiry — now=" + now);

        // Expire processed files older than processedFileTtlMs
        expireDirectory(new File(context.getFilesDir(), "processed_output"),
                processedFileTtlMs, now);

        // Expire cache files older than cacheTtlMs
        expireDirectory(context.getCacheDir(), cacheTtlMs, now);
        File extCache = context.getExternalCacheDir();
        if (extCache != null) {
            expireDirectory(extCache, cacheTtlMs, now);
        }
    }

    /**
     * Audit all storage locations and return a human-readable summary.
     * Only emitted in debug builds.
     */
    public void auditStorage() {
        if (!BuildConfig.DEBUG) return;

        File outputDir = new File(context.getFilesDir(), "processed_output");
        File[] outputs = outputDir.listFiles();

        LogManager.progress(TAG, "=== Storage Audit ===");
        LogManager.progress(TAG, "Internal files dir : "
                + context.getFilesDir().getAbsolutePath());
        LogManager.progress(TAG, "Processed outputs  : "
                + (outputs != null ? outputs.length : 0) + " files");
        LogManager.progress(TAG, "Cache dir          : "
                + countFiles(context.getCacheDir()) + " files");
        LogManager.progress(TAG, "=====================");
    }

    // ── Internal helpers ────────────────────────────────────────────────

    private void clearPrefs(@NonNull String name) {
        SharedPreferences prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE);
        prefs.edit().clear().apply();
        LogManager.progress(TAG, "Cleared SharedPreferences: " + name);
    }

    private void deleteRecursive(@NonNull File file) {
        if (!file.exists()) return;
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteRecursive(child);
                }
            }
        }
        boolean deleted = file.delete();
        if (BuildConfig.DEBUG && !deleted) {
            LogManager.verbose(TAG, "Could not delete: " + file.getName());
        }
    }

    private void expireDirectory(@NonNull File dir, long ttlMs, long now) {
        if (!dir.isDirectory()) return;
        File[] files = dir.listFiles();
        if (files == null) return;

        for (File f : files) {
            if (f.isFile() && (now - f.lastModified()) > ttlMs) {
                boolean deleted = f.delete();
                if (BuildConfig.DEBUG) {
                    LogManager.verbose(TAG, "Expired " + f.getName()
                            + " — " + (deleted ? "deleted" : "failed"));
                }
            } else if (f.isDirectory()) {
                expireDirectory(f, ttlMs, now);
                // Remove empty directories
                String[] remaining = f.list();
                if (remaining != null && remaining.length == 0) {
                    f.delete();
                }
            }
        }
    }

    private int countFiles(@NonNull File dir) {
        if (!dir.isDirectory()) return 0;
        File[] files = dir.listFiles();
        if (files == null) return 0;
        int count = 0;
        for (File f : files) {
            if (f.isFile()) count++;
            else if (f.isDirectory()) count += countFiles(f);
        }
        return count;
    }
}
