package com.example;

import android.app.Application;

import androidx.lifecycle.LiveData;

import java.util.List;

public class NoteRepository {
    private final NoteDao noteDao;

    public NoteRepository(Application application) {
        AppDatabase db = AppDatabase.getDatabase(application);
        noteDao = db.noteDao();
    }

    public LiveData<List<Note>> getAllNotes(String sortOrder) {
        if ("date_asc".equals(sortOrder)) {
            return noteDao.getAllNotesSortedDateAsc();
        } else if ("title_asc".equals(sortOrder)) {
            return noteDao.getAllNotesSortedTitleAsc();
        } else {
            return noteDao.getAllNotesSortedDateDesc();
        }
    }

    public LiveData<List<Note>> searchNotes(String query) {
        return noteDao.searchNotes(query);
    }

    public void insert(Note note) {
        AppDatabase.databaseWriteExecutor.execute(() -> noteDao.insert(note));
    }

    public void update(Note note) {
        AppDatabase.databaseWriteExecutor.execute(() -> noteDao.update(note));
    }

    public void delete(Note note) {
        AppDatabase.databaseWriteExecutor.execute(() -> noteDao.delete(note));
    }

    public void deleteAllNotes() {
        AppDatabase.databaseWriteExecutor.execute(noteDao::deleteAllNotes);
    }
}
