package com.example.secureprofile;

import android.app.Application;
import android.util.Log;

/**
 * Application class – initializes managers and enforces security configurations.
 *
 * On create, validates the existing session. If the session is expired,
 * triggers automatic cleanup to ensure no stale sensitive data persists.
 */
public class App extends Application {

    private static final String TAG = "App";

    private SessionManager sessionManager;
    private static App instance;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;

        sessionManager = new SessionManager(this);

        // Validate session on app start – expired sessions are cleaned up
        if (!sessionManager.validateSession()) {
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Expired session cleaned up on app start");
            }
        }

        // Suppress third-party SDK logging in production builds
        if (!BuildConfig.DEBUG) {
            configureProductionLogging();
        }

        if (BuildConfig.DEBUG) {
            Log.d(TAG, "App initialized");
        }
    }

    /**
     * Returns the global SessionManager instance.
     */
    public SessionManager getSessionManager() {
        return sessionManager;
    }

    /**
     * Returns the singleton App instance.
     */
    public static App getInstance() {
        return instance;
    }

    /**
     * Configures restrictive logging for third-party SDKs in production.
     */
    private void configureProductionLogging() {
        // Example: set Firebase logging level to minimal
        // Firebase.setLogLevel(Logger.Level.ERROR);

        // Disable verbose logging from common libraries
        java.util.logging.Logger.getLogger("").setLevel(java.util.logging.Level.WARNING);
    }
}
