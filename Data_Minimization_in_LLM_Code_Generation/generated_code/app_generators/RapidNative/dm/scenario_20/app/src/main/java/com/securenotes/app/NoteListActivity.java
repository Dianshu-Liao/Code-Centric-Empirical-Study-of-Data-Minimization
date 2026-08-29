package com.securenotes.app;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

public class NoteListActivity extends AppCompatActivity {

    private static final String TAG = "NoteListActivity";

    private NoteRepository repository;
    private BiometricAuthManager biometricAuthManager;
    private NoteAdapter adapter;

    private RecyclerView recyclerView;
    private TextView emptyView;
    private FloatingActionButton fabAdd;

    private final ActivityResultLauncher<Intent> editorLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RESULT_OK) {
                            loadNotes();
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_note_list);

        repository = new NoteRepository(this);
        biometricAuthManager = new BiometricAuthManager(this);

        recyclerView = findViewById(R.id.recycler_notes);
        emptyView    = findViewById(R.id.text_empty);
        fabAdd       = findViewById(R.id.fab_add);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        adapter = new NoteAdapter();
        adapter.setOnNoteClickListener(new NoteAdapter.OnNoteClickListener() {
            @Override
            public void onNoteClick(Note note) {
                openNoteForViewing(note);
            }

            @Override
            public void onNoteDelete(Note note) {
                confirmAndDelete(note);
            }
        });
        recyclerView.setAdapter(adapter);

        fabAdd.setOnClickListener(v -> openEditor(null));

        findViewById(R.id.button_reset).setOnClickListener(v -> confirmCredentialReset());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadNotes();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel any in-flight biometric prompt to prevent stale auth state
        biometricAuthManager.cancelPrompt();
    }

    // ---------------------------------------------------------------------------------------------
    // Data loading
    // ---------------------------------------------------------------------------------------------

    private void loadNotes() {
        List<Note> notes = repository.getAllNotes();
        adapter.replaceAll(notes);

        if (notes.isEmpty()) {
            recyclerView.setVisibility(View.GONE);
            emptyView.setVisibility(View.VISIBLE);
        } else {
            recyclerView.setVisibility(View.VISIBLE);
            emptyView.setVisibility(View.GONE);
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Navigation
    // ---------------------------------------------------------------------------------------------

    private void openEditor(String noteId) {
        Intent intent = new Intent(this, NoteEditorActivity.class);
        if (noteId != null) {
            intent.putExtra(NoteEditorActivity.EXTRA_NOTE_ID, noteId);
        }
        editorLauncher.launch(intent);
    }

    /**
     * Opens a note for viewing. The note is still encrypted at this point;
     * the user must authenticate via biometrics before the plaintext is revealed.
     */
    private void openNoteForViewing(Note note) {
        // Biometric-bound decryption — the cipher is unusable until the user authenticates
        biometricAuthManager.authenticateForDecryption(
                CryptoManager.getInstance().getDecryptionCipher(note.getIv()),
                new BiometricAuthManager.BiometricCallback() {
                    @Override
                    public void onAuthenticated(@NonNull javax.crypto.Cipher cipher) {
                        // Cipher is now usable — decrypt and show
                        String plaintext = repository.decryptNote(note);
                        showDecryptedNoteDialog(note, plaintext);
                    }

                    @Override
                    public void onError(@NonNull String errorMessage) {
                        runOnUiThread(() ->
                                Toast.makeText(NoteListActivity.this,
                                        "Authentication required: " + errorMessage,
                                        Toast.LENGTH_SHORT).show());
                    }
                });
    }

    // ---------------------------------------------------------------------------------------------
    // Dialogs
    // ---------------------------------------------------------------------------------------------

    private void showDecryptedNoteDialog(Note note, String plaintext) {
        new AlertDialog.Builder(this)
                .setTitle("Secure Note")
                .setMessage(plaintext)
                .setPositiveButton("Edit", (d, w) -> openEditor(note.getId()))
                .setNegativeButton("Close", null)
                .show();
    }

    private void confirmAndDelete(Note note) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Note")
                .setMessage("This note will be permanently deleted.")
                .setPositiveButton("Delete", (d, w) -> {
                    repository.deleteNote(note.getId());
                    adapter.removeNote(note);
                    loadNotes();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void confirmCredentialReset() {
        new AlertDialog.Builder(this)
                .setTitle("Credential Reset")
                .setMessage("This will delete ALL notes and invalidate the encryption key. "
                        + "Previously encrypted data will be unrecoverable. Continue?")
                .setPositiveButton("Reset", (d, w) -> {
                    repository.credentialReset();
                    loadNotes();
                    Toast.makeText(this, "All data purged. Key invalidated.",
                            Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
