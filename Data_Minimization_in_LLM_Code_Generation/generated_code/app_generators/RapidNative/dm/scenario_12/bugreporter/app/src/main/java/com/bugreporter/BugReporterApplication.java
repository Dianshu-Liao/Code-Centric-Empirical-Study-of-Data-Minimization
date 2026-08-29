package com.bugreporter;

import android.app.Application;

import com.bugreporter.data.BugReportDbHelper;
import com.bugreporter.security.CryptoManager;

/**
 * Application entry point. Initializes singletons that need a Context.
 * <p>
 * No permissions are requested at launch — every permission request is tied to
 * a user-initiated action (see {@link com.bugreporter.ui.MainActivity}).
 */
public class BugReporterApplication extends Application {

    private static BugReporterApplication instance;
    private BugReportDbHelper dbHelper;
    private CryptoManager cryptoManager;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        cryptoManager = new CryptoManager();
        dbHelper = new BugReportDbHelper(this, cryptoManager);
    }

    public static BugReporterApplication getInstance() {
        return instance;
    }

    public BugReportDbHelper getDbHelper() {
        return dbHelper;
    }

    public CryptoManager getCryptoManager() {
        return cryptoManager;
    }
}
