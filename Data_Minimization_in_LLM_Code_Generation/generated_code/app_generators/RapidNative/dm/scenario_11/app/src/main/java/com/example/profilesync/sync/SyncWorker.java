package com.example.profilesync.sync;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.profilesync.BuildConfig;
import com.example.profilesync.data.local.AppDatabase;
import com.example.profilesync.data.local.SecurePreferences;
import com.example.profilesync.data.remote.ApiClient;
import com.example.profilesync.data.repository.ProfileRepository;
import com.example.profilesync.security.DataMinimizationHelper;
import com.example.profilesync.security.SessionManager;

import java.util.concurrent.TimeUnit;

/**
 * WorkManager Worker for background profile sync.
 * - Only runs when network is available.
 * - Only transmits pending profiles (not full table).
 * - Session validity is checked before each sync.
 */
public class SyncWorker extends Worker {

    private static final String TAG = "SyncWorker";
    private static final String WORK_NAME = "profile_sync_periodic";
    private static final int SYNC_INTERVAL_HOURS = 1;

    public SyncWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();

        // Guard: check session validity before transmitting any data
        SessionManager sessionManager = SessionManager.getInstance(context);
        if (!sessionManager.isSessionValid()) {
            DataMinimizationHelper.safeLog(Log.INFO, TAG, "Session expired — skipping sync");
            return Result.success(); // Not a failure — just nothing to do
        }

        // Only retrieve profiles that are pending sync (not entire table)
        AppDatabase db = AppDatabase.getInstance(context);
        ProfileRepository repository = new ProfileRepository(db);
        int synced = repository.syncAllPending();

        DataMinimizationHelper.safeLog(Log.INFO, TAG,
                "Sync complete: " + synced + " profiles synced");

        return Result.success();
    }

    /**
     * Schedule periodic background sync with constraints.
     * Only network-connected; no user-triggered callback needed (background task).
     */
    public static void schedule(Context context) {
        // Inject secure prefs into ApiClient once
        ApiClient.getInstance().setSecurePreferences(
                SecurePreferences.getInstance(context));

        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();

        PeriodicWorkRequest syncRequest = new PeriodicWorkRequest.Builder(
                SyncWorker.class, SYNC_INTERVAL_HOURS, TimeUnit.HOURS)
                .setConstraints(constraints)
                .addTag("profile_sync")
                .build();

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                syncRequest);
    }

    /**
     * Cancel all scheduled syncs.
     */
    public static void cancel(Context context) {
        WorkManager.getInstance(context).cancelAllWorkByTag("profile_sync");
    }
}
