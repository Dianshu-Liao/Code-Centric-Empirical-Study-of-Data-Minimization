package com.financedashboard;

import android.app.Application;
import android.util.Log;

import com.financedashboard.data.FinanceDatabaseHelper;
import com.financedashboard.security.CryptoManager;
import com.financedashboard.util.DataRetentionManager;
import com.financedashboard.util.Logger;

/**
 * Application entry point.
 * Initializes singletons: database, crypto manager, and the data retention scheduler.
 */
public class FinanceDashboardApp extends Application {

    private static FinanceDashboardApp instance;
    private FinanceDatabaseHelper databaseHelper;
    private CryptoManager cryptoManager;
    private DataRetentionManager retentionManager;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;

        // Log init only in debug builds — data minimization compliance
        if (Logger.isEnabled()) {
            Log.d(Logger.TAG, "FinanceDashboardApp onCreate");
        }

        databaseHelper = new FinanceDatabaseHelper(this);
        cryptoManager = new CryptoManager();
        retentionManager = new DataRetentionManager(this);

        // Schedule periodic cleanup of expired data
        retentionManager.schedulePeriodicCleanup();
    }

    public static FinanceDashboardApp getInstance() {
        return instance;
    }

    public FinanceDatabaseHelper getDatabaseHelper() {
        return databaseHelper;
    }

    public CryptoManager getCryptoManager() {
        return cryptoManager;
    }

    public DataRetentionManager getRetentionManager() {
        return retentionManager;
    }
}
