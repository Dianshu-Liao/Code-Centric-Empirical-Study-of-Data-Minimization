package com.secureapp;

import android.app.Application;

import com.secureapp.security.SecureStorage;

public class SecureApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        SecureStorage.getInstance(this);

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_URGENT_DISPLAY);
        }
    }

    @Override
    public void onTerminate() {
        super.onTerminate();
    }
}
