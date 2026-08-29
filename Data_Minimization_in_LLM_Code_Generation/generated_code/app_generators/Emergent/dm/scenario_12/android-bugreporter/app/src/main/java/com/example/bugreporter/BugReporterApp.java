package com.example.bugreporter;

import android.app.Application;

import com.example.bugreporter.data.DataRetentionManager;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Application entry point.
 *
 * <p>On startup it runs only <i>time-based cleanup</i> of expired local data.
 * It performs no permission requests and collects no data in this lifecycle
 * callback, satisfying the guideline against launcher/lifecycle-triggered
 * permission or data access.</p>
 */
public final class BugReporterApp extends Application {

    private final ExecutorService backgroundExecutor = Executors.newSingleThreadExecutor();

    @Override
    public void onCreate() {
        super.onCreate();
        backgroundExecutor.execute(() -> DataRetentionManager.purgeExpired(this));
    }
}
