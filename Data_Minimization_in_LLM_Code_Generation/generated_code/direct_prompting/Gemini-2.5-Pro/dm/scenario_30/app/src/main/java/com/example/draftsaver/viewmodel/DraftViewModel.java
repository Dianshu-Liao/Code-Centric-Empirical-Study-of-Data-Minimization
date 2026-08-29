package com.example.draftsaver.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.example.draftsaver.db.AppDatabase;
import com.example.draftsaver.db.Draft;
import com.example.draftsaver.db.DraftDao;

import java.util.List;
import java.util.concurrent.TimeUnit;

public class DraftViewModel extends AndroidViewModel {

    private final DraftDao draftDao;
    private final LiveData<List<Draft>> allDrafts;

    public DraftViewModel(@NonNull Application application) {
        super(application);
        AppDatabase db = AppDatabase.getDatabase(application);
        draftDao = db.draftDao();
        allDrafts = draftDao.getAllDrafts();
    }

    public LiveData<List<Draft>> getAllDrafts() {
        return allDrafts;
    }

    public void insert(Draft draft) {
        AppDatabase.databaseWriteExecutor.execute(() -> draftDao.insert(draft));
    }

    public void delete(Draft draft) {
        AppDatabase.databaseWriteExecutor.execute(() -> draftDao.deleteById(draft.id));
    }

    /**
     * DATA MINIMIZATION: DATA RETENTION
     * This method enforces a data retention policy. Here, we define "old" as
     * anything older than 30 days.
     */
    public void cleanOldDrafts() {
        long cutoffMillis = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(30);
        AppDatabase.databaseWriteExecutor.execute(() -> draftDao.deleteOlderThan(cutoffMillis));
    }
}
