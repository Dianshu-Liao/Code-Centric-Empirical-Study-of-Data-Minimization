package com.notesapp;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.notesapp.data.NoteDao;
import com.notesapp.data.NotesDatabaseHelper;
import com.notesapp.model.Note;
import com.notesapp.security.CryptoManager;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class EditNoteActivity extends AppCompatActivity {

    public static final String EXTRA_NOTE_ID = "note_id";
    private static final long NEW_NOTE = -1L;

    private TextInputEditText editTitle;
    private TextInputEditText editContent;
    private TextView btnSave;
    private MaterialToolbar toolbar;

    private NoteDao noteDao;
    private long noteId = NEW_NOTE;
    private Note existingNote;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_note);

        editTitle = findViewById(R.id.edit_title);
        editContent = findViewById(R.id.edit_content);
        btnSave = findViewById(R.id.btn_save);
        toolbar = findViewById(R.id.toolbar_edit);

        noteId = getIntent().getLongExtra(EXTRA_NOTE_ID, NEW_NOTE);

        toolbar.setNavigationOnClickListener(v -> finish());
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_delete && noteId != NEW_NOTE) {
                confirmDelete();
                return true;
            }
            return false;
        });

        btnSave.setOnClickListener(v -> saveNote());

        executor.execute(() -> {
            try {
                CryptoManager.getInstance().initKey();
            } catch (GeneralSecurityException | IOException ignored) {}
            NotesDatabaseHelper dbHelper = NotesDatabaseHelper.getInstance(this);
            noteDao = new NoteDao(dbHelper.getWritableDatabase(), CryptoManager.getInstance());

            if (noteId != NEW_NOTE) {
                existingNote = noteDao.getById(noteId);
                mainHandler.post(this::populateFields);
            } else {
                mainHandler.post(() -> toolbar.setTitle(R.string.new_note));
            }
        });
    }

    private void populateFields() {
        if (existingNote != null) {
            editTitle.setText(existingNote.getTitle());
            editContent.setText(existingNote.getContent());
            toolbar.setTitle(R.string.edit_note);
        }
    }

    private void saveNote() {
        String title = editTitle.getText() != null
            ? editTitle.getText().toString().trim()
            : "";
        String content = editContent.getText() != null
            ? editContent.getText().toString()
            : "";

        if (title.isEmpty()) {
            editTitle.setError(getString(R.string.title_hint));
            return;
        }

        btnSave.setEnabled(false);

        executor.execute(() -> {
            long now = System.currentTimeMillis();

            if (noteId == NEW_NOTE) {
                Note note = new Note(0, title, content, now, now);
                noteDao.insert(note);
            } else {
                Note note = new Note(
                    noteId, title, content,
                    existingNote != null ? existingNote.getCreatedAt() : now,
                    now);
                noteDao.update(note);
            }

            mainHandler.post(() -> {
                setResult(RESULT_OK);
                finish();
            });
        });
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_confirm_title)
            .setMessage(R.string.delete_confirm_message)
            .setPositiveButton(R.string.delete, (dialog, which) -> {
                executor.execute(() -> {
                    noteDao.delete(noteId);
                    mainHandler.post(() -> {
                        setResult(RESULT_OK);
                        finish();
                    });
                });
            })
            .setNegativeButton(R.string.cancel, null)
            .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
