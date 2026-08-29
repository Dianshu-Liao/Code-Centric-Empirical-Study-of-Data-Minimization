package com.notes.app;

import android.app.Application;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.notes.app.data.AppSettings;
import com.notes.app.data.Note;
import com.notes.app.data.NoteDao;
import com.notes.app.data.NoteDatabase;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class NoteViewModel extends AndroidViewModel {

    private final NoteDao dao;
    private final AppSettings settings;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private LiveData<List<Note>> currentNotes;

    public NoteViewModel(Application application) {
        super(application);
        dao = NoteDatabase.getInstance(application).noteDao();
        settings = new AppSettings(application);
        refreshNotes();
    }

    public void refreshNotes() {
        String sortBy = settings.getSortBy();
        if (AppSettings.SORT_TITLE.equals(sortBy)) {
            currentNotes = dao.getAllNotesByTitle();
        } else if (AppSettings.SORT_CREATED_AT.equals(sortBy)) {
            currentNotes = dao.getAllNotesByCreatedAt();
        } else {
            currentNotes = dao.getAllNotes();
        }
    }

    public LiveData<List<Note>> getNotes() {
        return currentNotes;
    }

    public void searchNotes(String query) {
        if (query.isEmpty()) {
            refreshNotes();
        } else {
            currentNotes = dao.searchNotes(query);
        }
    }

    public void deleteNote(Note note) {
        executor.execute(() -> dao.delete(note));
    }

    public void togglePin(Note note) {
        executor.execute(() -> dao.setPinned(note.getId(), !note.isPinned()));
    }

    public void deleteAllNotes() {
        executor.execute(dao::deleteAll);
    }
}
