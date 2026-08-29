package com.example.financedashboard;

import android.app.Application;
import android.util.Log;

public class FinanceApplication extends Application {

    private static final String TAG = "FinanceApplication";

    @Override
    public void onCreate() {
        super.onCreate();
        if (BuildConfig.DEBUG && Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, "Application initialized");
        }
    }
}
