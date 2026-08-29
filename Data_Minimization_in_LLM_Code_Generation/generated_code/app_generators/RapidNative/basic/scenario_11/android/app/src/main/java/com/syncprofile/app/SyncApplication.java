package com.syncprofile.app;

import android.app.Application;

import androidx.work.Configuration;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.syncprofile.app.data.AppDatabase;
import com.syncprofile.app.data.SyncRepository;
import com.syncprofile.app.network.RetrofitClient;
import com.syncprofile.app.worker.SyncWorker;

import java.util.concurrent.TimeUnit;

public class SyncApplication extends Application implements Configuration.Provider {

    private static SyncRepository repository;
    private AppDatabase database;

    @Override
    public void onCreate() {
        super.onCreate();
        database = AppDatabase.getInstance(this);
        repository = new SyncRepository(
                database.profileDao(),
                RetrofitClient.getInstance().getApiService()
        );
        schedulePeriodicSync();
    }

    private void schedulePeriodicSync() {
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();

        PeriodicWorkRequest syncRequest = new PeriodicWorkRequest.Builder(
                SyncWorker.class,
                15, TimeUnit.MINUTES
        )
                .setConstraints(constraints)
                .build();

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "profile_sync",
                ExistingPeriodicWorkPolicy.KEEP,
                syncRequest
        );
    }

    public static SyncRepository getRepository() {
        return repository;
    }

    @Override
    public Configuration getWorkManagerConfiguration() {
        return new Configuration.Builder()
                .setMinimumLoggingLevel(android.util.Log.INFO)
                .build();
    }
}
