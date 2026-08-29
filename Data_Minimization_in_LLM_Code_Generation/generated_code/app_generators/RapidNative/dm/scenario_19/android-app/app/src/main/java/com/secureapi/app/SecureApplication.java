package com.secureapi.app;

import android.app.Application;
import android.util.Log;

/**
 * Application entry point.
 * Initialises the TokenManager singleton so encrypted
 * storage is ready before any Activity needs it.
 */
public final class SecureApplication extends Application {

    private static final String TAG = "SecureApplication";

    @Override
    public void onCreate() {
        super.onCreate();
        TokenManager.init(this);
        if (BuildConfig.LOG_ENABLED && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, "TokenManager initialised with AndroidKeyStore-backed storage.");
        }
    }

    @Override
    public void onTerminate() {
        // Invalidate any lingering key material on process exit
        TokenManager.getInstance().invalidateKeys();
        super.onTerminate();
    }
}
