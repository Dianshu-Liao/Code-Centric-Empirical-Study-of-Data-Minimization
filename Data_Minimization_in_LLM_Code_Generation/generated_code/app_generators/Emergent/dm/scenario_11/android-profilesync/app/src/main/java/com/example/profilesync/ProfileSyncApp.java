package com.example.profilesync;

import android.app.Application;

import com.example.profilesync.util.SecureLog;

/**
 * Application entry point.
 *
 * Data-minimization notes:
 *  - No analytics/ads SDKs are initialized here; there is no "collect-all-on-launch" logic.
 *  - Third-party SDK logging is forced to its most restrictive level in release builds
 *    (see {@link com.example.profilesync.network.ApiClient} for the OkHttp logging config).
 *  - No permissions are requested from a lifecycle/launcher context; every permission-backed
 *    feature is triggered only by an explicit user action in the UI.
 */
public class ProfileSyncApp extends Application {

    private static final String TAG = "ProfileSyncApp";

    @Override
    public void onCreate() {
        super.onCreate();
        SecureLog.d(TAG, "Application started");
    }
}
