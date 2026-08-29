package com.secureapp;

import android.app.Application;

import com.secureapp.data.AppDatabase;
import com.secureapp.session.SessionManager;
import com.secureapp.util.Logger;

/**
 * Application entry point.
 *
 * Initialises singletons eagerly so the first Activity launch is fast.
 * No permissions are requested here — all permission requests are
 * user-triggered from specific Activities.
 */
public class SecureAppApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        // Initialise encrypted session storage (lazy — first call warms it)
        SessionManager.getInstance(this);

        // Warm the database
        AppDatabase.getInstance(this);

        Logger.debug("Application initialised");
    }
}
