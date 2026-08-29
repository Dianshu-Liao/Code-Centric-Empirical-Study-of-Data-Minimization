package com.taskmanager.app;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;

/**
 * Application class — initializes notification channels and triggers
 * retention cleanup on cold start if enabled by user preference.
 */
public class TaskManagerApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        NotificationHelper.createNotificationChannel(this);
        runRetentionCleanupIfEnabled();
    }

    /**
     * Execute cleanup of expired/completed tasks on app start if the user
     * has enabled auto-cleanup in preferences. Runs synchronously on the
     * calling thread since the operation is lightweight.
     */
    private void runRetentionCleanupIfEnabled() {
        SecurePreferences prefs = SecurePreferences.getInstance(this);
        if (prefs.getAutoCleanup()) {
            int retentionDays = prefs.getCleanupDays();
            if (retentionDays <= 0) retentionDays = 30;
            DatabaseHelper db = DatabaseHelper.getInstance(this);
            int deleted = db.cleanupCompletedTasks(retentionDays);
            db.cleanupExpiredPendingTasks(retentionDays * 2); // Pending tasks get double retention
            if (BuildConfig.DEBUG_LOG && deleted > 0) {
                android.util.Log.d("TaskManagerApp",
                        "Auto-cleanup removed " + deleted + " completed tasks");
            }
        }
    }
}
