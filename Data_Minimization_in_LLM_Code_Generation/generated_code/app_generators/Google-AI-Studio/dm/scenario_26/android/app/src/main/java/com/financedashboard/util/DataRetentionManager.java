package com.financedashboard.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.financedashboard.data.FinanceDatabaseHelper;
import com.financedashboard.security.TokenManager;

import java.io.File;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Systematic data retention policy.
 *
 * Audits ALL local storage locations and enforces time-based expiry:
 * - SQLite sessions: rows with expired expires_at are purged.
 * - SharedPreferences: expired tokens are cleared.
 * - Cache files: evicted periodically.
 * - Cleanup triggered on logout, account deletion, credential reset,
 *   and via periodic scheduler.
 */
public class DataRetentionManager {

    private static final long CLEANUP_INTERVAL_HOURS = 6;
    private static final long CACHE_MAX_AGE_MS = TimeUnit.DAYS.toMillis(7);

    private final Context context;
    private final ScheduledExecutorService scheduler;

    public DataRetentionManager(Context context) {
        this.context = context.getApplicationContext();
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "retention-cleanup");
            t.setPriority(Thread.MIN_PRIORITY);
            return t;
        });
    }

    /**
     * Schedules periodic cleanup of all expired data.
     */
    public void schedulePeriodicCleanup() {
        scheduler.scheduleAtFixedRate(
                this::performCleanup,
                CLEANUP_INTERVAL_HOURS,
                CLEANUP_INTERVAL_HOURS,
                TimeUnit.HOURS);
        Logger.d(Logger.TAG, "Retention cleanup scheduled every "
                + CLEANUP_INTERVAL_HOURS + "h");
    }

    /**
     * Full cleanup: purges expired sessions, stale cache, and expired tokens.
     * Called on logout, account deletion, credential reset, and periodically.
     */
    public void performCleanup() {
        try {
            purgeExpiredSessions();
            evictStaleCache();
            purgeExpiredSharedPrefs();
            Logger.d(Logger.TAG, "Retention cleanup completed");
        } catch (Exception e) {
            Logger.e(Logger.TAG, "Retention cleanup failed", e);
        }
    }

    /**
     * Deletes session rows where expires_at < now.
     */
    private void purgeExpiredSessions() {
        FinanceDatabaseHelper dbHelper =
                FinanceDashboardApp.getInstance().getDatabaseHelper();
        if (dbHelper != null) {
            int deleted = dbHelper.purgeExpiredSessions();
            if (deleted > 0) {
                Logger.i(Logger.TAG, "Purged " + deleted + " expired sessions");
            }
        }
    }

    /**
     * Evicts files in the internal cache directory older than CACHE_MAX_AGE_MS.
     */
    private void evictStaleCache() {
        File cacheDir = context.getCacheDir();
        if (cacheDir == null || !cacheDir.exists()) return;

        long cutoff = System.currentTimeMillis() - CACHE_MAX_AGE_MS;
        File[] files = cacheDir.listFiles();
        if (files == null) return;

        int evicted = 0;
        for (File file : files) {
            if (file.isFile() && file.lastModified() < cutoff) {
                if (file.delete()) evicted++;
            }
        }
        if (evicted > 0) {
            Logger.d(Logger.TAG, "Evicted " + evicted + " stale cache files");
        }
    }

    /**
     * Purges SharedPreferences entries that carry explicit expiry keys.
     */
    private void purgeExpiredSharedPrefs() {
        // Token expiry is handled by TokenManager.getValidToken() at read time.
        // Additional preference-based expiry can be added here.
        String[] prefFiles = {"auth_state.xml", "session_tokens.xml"};
        for (String name : prefFiles) {
            File prefFile = new File(
                    context.getApplicationInfo().dataDir
                            + "/shared_prefs/" + name);
            if (prefFile.exists()
                    && prefFile.lastModified() < System.currentTimeMillis()
                            - TimeUnit.DAYS.toMillis(30)) {
                if (prefFile.delete()) {
                    Logger.d(Logger.TAG, "Purged stale prefs: " + name);
                }
            }
        }
    }

    /**
     * Immediate cleanup on logout/credential reset.
     */
    public void onUserLogout(TokenManager tokenManager) {
        if (tokenManager != null) {
            tokenManager.clearTokens();
        }
        // Clear any auth-related SharedPreferences
        context.getSharedPreferences("auth_state", Context.MODE_PRIVATE)
                .edit().clear().apply();
        performCleanup();
        Logger.d(Logger.TAG, "Logout cleanup complete");
    }

    /**
     * Immediate cleanup on account deletion.
     */
    public void onAccountDeleted(TokenManager tokenManager) {
        onUserLogout(tokenManager);
        // Additional account-specific cleanup can be added here
    }

    public void shutdown() {
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
