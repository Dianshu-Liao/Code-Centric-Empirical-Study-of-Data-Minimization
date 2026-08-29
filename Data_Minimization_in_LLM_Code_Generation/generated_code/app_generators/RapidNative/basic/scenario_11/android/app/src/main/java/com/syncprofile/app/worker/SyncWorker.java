package com.syncprofile.app.worker;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.syncprofile.app.SyncApplication;
import com.syncprofile.app.data.SyncRepository;

public class SyncWorker extends Worker {

    public SyncWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        try {
            SyncRepository repository = SyncApplication.getRepository();
            repository.syncPendingProfiles();
            repository.fetchProfileFromServer();
            return Result.success();
        } catch (Exception e) {
            e.printStackTrace();
            return Result.retry();
        }
    }
}
