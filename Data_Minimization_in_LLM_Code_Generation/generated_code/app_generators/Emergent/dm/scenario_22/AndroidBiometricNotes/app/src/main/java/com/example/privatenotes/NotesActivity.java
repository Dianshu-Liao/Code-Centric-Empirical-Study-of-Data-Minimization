package com.example.privatenotes;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.privatenotes.data.Note;
import com.example.privatenotes.data.NotesRepository;
import com.example.privatenotes.util.SecureLog;
import com.example.privatenotes.vault.SecureVault;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

/**
 * The private notes screen, reachable only after a successful biometric unlock.
 *
 * Compliance:
 *  - Guards on {@link SecureVault#isUnlocked()} and refuses to run without a
 *    live session.
 *  - FLAG_SECURE prevents screenshots / recents thumbnails of decrypted content.
 *  - Locks the vault (zeroes the DEK) in {@link #onPause()} and finishes, so
 *    returning to the app always requires re-authentication.
 *  - Purges time-expired notes on entry.
 */
public class NotesActivity extends AppCompatActivity implements NoteAdapter.Listener {

    private static final String TAG = "NotesActivity";

    private NotesRepository repository;
    private NoteAdapter adapter;
    private View emptyView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Keep decrypted content off screenshots and the recents preview.
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE);

        if (!SecureVault.get().isUnlocked()) {
            finish();
            return;
        }

        setContentView(R.layout.activity_notes);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        repository = new NotesRepository(this);
        repository.purgeExpired();

        emptyView = findViewById(R.id.empty_view);
        RecyclerView list = findViewById(R.id.notes_list);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NoteAdapter(this);
        list.setAdapter(adapter);

        FloatingActionButton addButton = findViewById(R.id.add_button);
        addButton.setOnClickListener(v -> showEditor(null));

        loadNotes();
    }

    private void loadNotes() {
        if (!SecureVault.get().isUnlocked()) {
            finish();
            return;
        }
        List<Note> notes = repository.getAllNotes(SecureVault.get().dek());
        adapter.submit(notes);
        emptyView.setVisibility(notes.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showEditor(final Note existing) {
        View content = LayoutInflater.from(this).inflate(R.layout.dialog_note_editor, null);
        EditText titleInput = content.findViewById(R.id.editor_title);
        EditText bodyInput = content.findViewById(R.id.editor_body);

        if (existing != null) {
            titleInput.setText(existing.title);
            bodyInput.setText(existing.body);
        }

        new AlertDialog.Builder(this)
                .setTitle(existing == null ? R.string.add_note : R.string.notes_title)
                .setView(content)
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    String title = titleInput.getText().toString().trim();
                    String body = bodyInput.getText().toString();
                    if (title.isEmpty() && body.trim().isEmpty()) {
                        return;
                    }
                    try {
                        byte[] dek = SecureVault.get().dek();
                        if (existing == null) {
                            repository.insertNote(dek, title, body);
                        } else {
                            repository.updateNote(dek, existing.id, title, body);
                        }
                        loadNotes();
                    } catch (Exception e) {
                        SecureLog.e(TAG, "save note failed", e);
                        Toast.makeText(this, "Could not save note", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    public void onOpen(Note note) {
        showEditor(note);
    }

    @Override
    public void onRequestDelete(final Note note) {
        new AlertDialog.Builder(this)
                .setMessage(R.string.delete_confirm)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    repository.deleteNote(note.id);
                    loadNotes();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, 1, 0, R.string.lock_now)
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == 1) {
            lockAndExit();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Auto-lock: wipe the in-memory key whenever we leave the foreground.
        lockAndExit();
    }

    private void lockAndExit() {
        SecureVault.get().lock();
        if (!isFinishing()) {
            finish();
        }
    }
}
