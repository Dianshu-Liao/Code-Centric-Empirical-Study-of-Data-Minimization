package com.example.taskmanager;

import android.app.Application;

import com.example.taskmanager.data.RetentionManager;

/**
 * Application entry point.
 *
 * Data-minimization note: this launcher/lifecycle context requests NO runtime
 * permissions. There is deliberately no "request-all-on-launch" strategy here;
 * every permission is requested later from an explicit, user-initiated feature
 * callback (see AddTaskActivity / SettingsActivity and PERMISSIONS.md).
 */
public class TaskManagerApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        // Enforce the local retention policy on startup: purge time-expired rows.
        new RetentionManager(this).purgeExpired();
    }
}
