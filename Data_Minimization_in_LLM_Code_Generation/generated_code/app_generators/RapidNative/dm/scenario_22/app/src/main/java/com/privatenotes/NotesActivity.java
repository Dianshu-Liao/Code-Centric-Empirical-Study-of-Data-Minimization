package com.privatenotes;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Private notes screen — only accessible after biometric authentication.
 *
 * All note content is encrypted at rest using AES-256-GCM.
 * Decrypted plaintext is held only in memory during the session
 * and is never written to disk.
 *
 * The screen locks immediately on back-press; the cipher is cleared
 * and the user must re-authenticate to return.
 */
public class NotesActivity extends AppCompatActivity {

    private static final String TAG = "NotesActivity";
    private static final int PAGE_SIZE = 50;

    private NotesDatabaseHelper dbHelper;
    private NotesAdapter adapter;
    private RecyclerView recyclerView;
    private FloatingActionButton fab;
    private View emptyView;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notes);

        dbHelper = new NotesDatabaseHelper(this);

        recyclerView = findViewById(R.id.notes_recycler);
        fab = findViewById(R.id.fab_add_note);
        emptyView = findViewById(R.id.empty_state);

        adapter = new NotesAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        adapter.setOnDeleteListener(note -> confirmAndDelete(note));

        fab.setOnClickListener(v -> showAddNoteDialog());

        // Lock the app on back press — clear the cipher
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                lockAndExit();
            }
        });

        loadNotes();
    }

    /**
     * Loads all notes from the database with bounded pagination.
     * Decryption is performed off the main thread.
     */
    private void loadNotes() {
        executor.execute(() -> {
            List<Note> notes = dbHelper.getAllNotes(PAGE_SIZE, 0);

            // Decrypt each note in memory
            for (Note note : notes) {
                try {
                    byte[] plaintext = CryptoHelper.decrypt(note.getEncryptedContent());
                    note.setDecryptedContent(new String(plaintext, StandardCharsets.UTF_8));
                } catch (Exception e) {
                    if (BuildConfig.DEBUG) {
                        Log.e(TAG, "Decryption failed for note id=" + note.getId(), e);
                    }
                    note.setDecryptedContent("[decryption failed]");
                }
            }

            runOnUiThread(() -> {
                adapter.setNotes(notes);
                updateEmptyState(notes.isEmpty());
            });
        });
    }

    /**
     * Adds a new note — encrypts the plaintext immediately.
     * Plaintext never touches the database.
     */
    private void addNote(String plaintext) {
        if (TextUtils.isEmpty(plaintext.trim())) return;

        executor.execute(() -> {
            try {
                byte[] plainBytes = plaintext.getBytes(StandardCharsets.UTF_8);
                byte[] encrypted = CryptoHelper.encrypt(plainBytes);
                dbHelper.insertNote(encrypted);
            } catch (Exception e) {
                Log.e(TAG, "Failed to encrypt and store note", e);
                runOnUiThread(() ->
                        Toast.makeText(this, R.string.save_failed, Toast.LENGTH_SHORT).show());
                return;
            }

            runOnUiThread(this::loadNotes);
        });
    }

    private void confirmAndDelete(Note note) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_note_title)
                .setMessage(R.string.delete_note_message)
                .setPositiveButton(R.string.delete, (dialog, which) -> deleteNote(note))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void deleteNote(Note note) {
        executor.execute(() -> {
            dbHelper.deleteNote(note.getId());
            runOnUiThread(this::loadNotes);
        });
    }

    private void showAddNoteDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_note, null);
        EditText input = dialogView.findViewById(R.id.note_input);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.new_note)
                .setView(dialogView)
                .setPositiveButton(R.string.save, (d, which) -> {
                    String text = input.getText() != null ? input.getText().toString() : "";
                    addNote(text);
                })
                .setNegativeButton(R.string.cancel, null)
                .create();

        dialog.show();
    }

    private void updateEmptyState(boolean empty) {
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    /**
     * Clear the cipher and finish the activity.
     * The user must re-authenticate to return.
     */
    private void lockAndExit() {
        CipherHolder.clear();
        finish();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        CipherHolder.clear();
        executor.shutdownNow();
        if (dbHelper != null) {
            dbHelper.close();
        }
    }
}
