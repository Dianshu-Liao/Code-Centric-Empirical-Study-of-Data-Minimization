package com.weatherapp.worker;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.weatherapp.data.WeatherDatabase;
import com.weatherapp.util.LogUtils;

import java.util.concurrent.TimeUnit;

/**
 * Periodic worker that purges expired weather cache entries.
 *
 * Scheduled via WorkManager with a 6-hour interval.
 * Only deletes rows older than the 30-minute cache TTL.
 * Location data is therefore automatically removed from local storage
 * within ~30 minutes of being written.
 */
public class CacheCleanupWorker extends Worker {

    private static final String TAG = "CacheCleanup";
    static final long CACHE_TTL_MS = TimeUnit.MINUTES.toMillis(30);

    public CacheCleanupWorker(@NonNull Context context,
                              @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        try {
            WeatherDatabase db = WeatherDatabase.getInstance(getApplicationContext());
            long threshold = System.currentTimeMillis() - CACHE_TTL_MS;
            int deleted = db.weatherDao().deleteExpired(threshold);
            LogUtils.d(TAG, "Periodic cleanup: removed " + deleted + " expired entries");
            return Result.success();
        } catch (Exception e) {
            LogUtils.e(TAG, "Cleanup failed", e);
            return Result.retry();
        }
    }
}
