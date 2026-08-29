package com.example.diary;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import java.util.List;

/**
 * ViewModel exposing diary data to the UI and surviving configuration changes.
 */
public class DiaryViewModel extends AndroidViewModel {

    private final DiaryRepository repository;
    private final LiveData<List<DiaryEntry>> allEntries;

    public DiaryViewModel(@NonNull Application application) {
        super(application);
        repository = new DiaryRepository(application);
        allEntries = repository.getAllEntries();
    }

    public LiveData<List<DiaryEntry>> getAllEntries() {
        return allEntries;
    }

    public void insert(DiaryEntry entry) {
        repository.insert(entry);
    }

    public void update(DiaryEntry entry) {
        repository.update(entry);
    }

    public void delete(DiaryEntry entry) {
        repository.delete(entry);
    }
}
