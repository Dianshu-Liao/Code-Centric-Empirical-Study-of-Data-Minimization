package com.securelogin;

import android.app.Application;
import android.util.Log;

/**
 * Application class — minimal initialization.
 * No preemptive permission requests; each feature requests what it needs
 * at the point of user interaction.
 */
public class App extends Application {

    private static final String TAG = "SecureLoginApp";

    @Override
    public void onCreate() {
        super.onCreate();
        if (BuildConfig.ENABLE_DEBUG_LOGGING && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, "Application initialized");
        }
    }
}
