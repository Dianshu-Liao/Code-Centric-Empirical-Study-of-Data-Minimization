package com.example.draftmessages.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.example.draftmessages.data.Draft;
import com.example.draftmessages.data.DraftRepository;

import java.util.List;

/**
 * Exposes drafts to the UI and forwards persistence actions to the repository.
 */
public class DraftViewModel extends AndroidViewModel {

    private final DraftRepository repository;
    private final LiveData<List<Draft>> allDrafts;

    public DraftViewModel(@NonNull Application application) {
        super(application);
        repository = new DraftRepository(application);
        allDrafts = repository.getAllDrafts();
    }

    public LiveData<List<Draft>> getAllDrafts() {
        return allDrafts;
    }

    public void loadDraft(long id, DraftRepository.OnDraftLoaded callback) {
        repository.getDraftById(id, callback);
    }

    public void insert(Draft draft, DraftRepository.OnInserted callback) {
        repository.insert(draft, callback);
    }

    public void update(Draft draft) {
        repository.update(draft);
    }

    public void delete(Draft draft) {
        repository.delete(draft);
    }

    public void deleteById(long id) {
        repository.deleteById(id);
    }
}
