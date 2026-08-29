package com.example.encryptednotes;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.encryptednotes.crypto.CryptoManager;
import com.example.encryptednotes.data.Note;
import com.example.encryptednotes.data.NoteRepository;
import com.example.encryptednotes.util.SecureLog;

import java.util.Collections;
import java.util.List;

/**
 * Lists note titles. Decryption happens within the short authenticated window
 * granted by the last biometric unlock. If that window has expired the read
 * throws {@code UserNotAuthenticatedException} and we route back to the lock
 * screen for a fresh unlock.
 */
public class NoteListActivity extends AppCompatActivity {

    private static final String TAG = "NoteList";

    private NoteRepository repository;
    private NoteAdapter adapter;
    private TextView emptyView;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_note_list);

        repository = new NoteRepository(this);
        emptyView = findViewById(R.id.empty_text);

        RecyclerView list = findViewById(R.id.note_list);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NoteAdapter(this::openNote);
        list.setAdapter(adapter);

        Button addButton = findViewById(R.id.add_button);
        addButton.setOnClickListener(v -> openNote(0L));

        Button logoutButton = findViewById(R.id.logout_button);
        logoutButton.setOnClickListener(v -> logout());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadNotes();
    }

    private void loadNotes() {
        try {
            List<Note> notes = repository.listNotes();
            adapter.submit(notes);
            emptyView.setVisibility(notes.isEmpty() ? View.VISIBLE : View.GONE);
        } catch (Exception e) {
            if (CryptoManager.isAuthRequired(e)) {
                SecureLog.d(TAG, "Session expired; returning to lock screen");
                adapter.submit(Collections.emptyList());
                finish();   // back to MainActivity to re-authenticate
            } else {
                SecureLog.e(TAG, "Failed to load notes");
            }
        }
    }

    private void openNote(long id) {
        Intent intent = new Intent(this, NoteEditActivity.class);
        intent.putExtra(NoteEditActivity.EXTRA_NOTE_ID, id);
        startActivity(intent);
    }

    /**
     * Logout = full local cleanup: all encrypted rows and the master key are
     * removed, then we return to the lock screen.
     */
    private void logout() {
        try {
            repository.wipeAll();
        } catch (Exception e) {
            SecureLog.e(TAG, "Wipe failed");
        }
        finish();
    }
}
