package com.example.minnotes.ui;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;

import androidx.appcompat.app.AppCompatActivity;

import com.example.minnotes.R;
import com.example.minnotes.data.Note;
import com.example.minnotes.data.NoteRepository;
import com.example.minnotes.data.SettingsRepository;

public class EditNoteActivity extends AppCompatActivity {

    public static final String EXTRA_NOTE_ID = "note_id";

    private NoteRepository noteRepository;
    private SettingsRepository settingsRepository;

    private EditText titleEdit;
    private EditText bodyEdit;

    private long noteId = -1L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        noteRepository = new NoteRepository(this);
        settingsRepository = new SettingsRepository(this);

        setContentView(R.layout.activity_edit_note);

        titleEdit = findViewById(R.id.titleEdit);
        bodyEdit = findViewById(R.id.bodyEdit);
        Button saveButton = findViewById(R.id.saveButton);
        Button deleteButton = findViewById(R.id.deleteButton);

        noteId = getIntent().getLongExtra(EXTRA_NOTE_ID, -1L);

        if (noteId > 0) {
            // Data minimization: fetch only required columns for edit.
            Note n = noteRepository.getNoteById(noteId);
            if (n != null) {
                titleEdit.setText(n.title);
                bodyEdit.setText(n.body);
            }
        } else {
            deleteButton.setEnabled(false);
        }

        saveButton.setOnClickListener(v -> saveAndFinish());

        deleteButton.setOnClickListener(v -> {
            if (noteId > 0) {
                noteRepository.deleteNoteById(noteId);
            }
            finish();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        float sizeSp = settingsRepository.getTextSizeSp();
        titleEdit.setTextSize(sizeSp);
        bodyEdit.setTextSize(sizeSp);
    }

    private void saveAndFinish() {
        String title = titleEdit.getText() == null ? "" : titleEdit.getText().toString();
        String body = bodyEdit.getText() == null ? "" : bodyEdit.getText().toString();

        // Data minimization: avoid storing empty notes.
        if (TextUtils.isEmpty(title.trim()) && TextUtils.isEmpty(body.trim())) {
            if (noteId > 0) {
                noteRepository.deleteNoteById(noteId);
            }
            finish();
            return;
        }

        if (noteId > 0) {
            noteRepository.updateNote(noteId, title, body);
        } else {
            noteRepository.insertNote(title, body);
        }
        finish();
    }
}
