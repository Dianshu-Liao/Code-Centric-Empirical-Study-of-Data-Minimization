package com.example.diary;

import android.content.Context;

import androidx.lifecycle.LiveData;

import java.util.List;

/**
 * Repository that abstracts data access and runs writes off the main thread.
 */
public class DiaryRepository {

    private final DiaryDao diaryDao;
    private final LiveData<List<DiaryEntry>> allEntries;

    public DiaryRepository(Context context) {
        DiaryDatabase db = DiaryDatabase.getInstance(context);
        diaryDao = db.diaryDao();
        allEntries = diaryDao.getAllEntries();
    }

    public LiveData<List<DiaryEntry>> getAllEntries() {
        return allEntries;
    }

    public void insert(final DiaryEntry entry) {
        DiaryDatabase.databaseExecutor.execute(() -> diaryDao.insert(entry));
    }

    public void update(final DiaryEntry entry) {
        DiaryDatabase.databaseExecutor.execute(() -> diaryDao.update(entry));
    }

    public void delete(final DiaryEntry entry) {
        DiaryDatabase.databaseExecutor.execute(() -> diaryDao.delete(entry));
    }
}
