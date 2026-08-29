package com.example.draftmessages.data;

import android.content.Context;

import androidx.lifecycle.LiveData;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Mediates between the ViewModel and the Room DAO, running writes off the main thread.
 */
public class DraftRepository {

    private final DraftDao draftDao;
    private final LiveData<List<Draft>> allDrafts;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public DraftRepository(Context context) {
        AppDatabase db = AppDatabase.getInstance(context);
        draftDao = db.draftDao();
        allDrafts = draftDao.getAllDrafts();
    }

    public LiveData<List<Draft>> getAllDrafts() {
        return allDrafts;
    }

    public interface OnDraftLoaded {
        void onLoaded(Draft draft);
    }

    public void getDraftById(long id, OnDraftLoaded callback) {
        executor.execute(() -> {
            Draft draft = draftDao.getDraftById(id);
            callback.onLoaded(draft);
        });
    }

    public interface OnInserted {
        void onInserted(long id);
    }

    public void insert(Draft draft, OnInserted callback) {
        executor.execute(() -> {
            long id = draftDao.insert(draft);
            if (callback != null) {
                callback.onInserted(id);
            }
        });
    }

    public void update(Draft draft) {
        executor.execute(() -> draftDao.update(draft));
    }

    public void delete(Draft draft) {
        executor.execute(() -> draftDao.delete(draft));
    }

    public void deleteById(long id) {
        executor.execute(() -> draftDao.deleteById(id));
    }
}
