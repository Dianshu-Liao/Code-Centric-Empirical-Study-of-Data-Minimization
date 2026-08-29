package com.example.scenario16notes;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.scenario16notes.data.Note;
import com.example.scenario16notes.data.NotesRepository;

public class EditNoteActivity extends AppCompatActivity {
    private NotesRepository repository;
    private EditText etTitle;
    private EditText etContent;
    private long editingNoteId = -1L;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_note);

        repository = new NotesRepository(this);
        etTitle = findViewById(R.id.etTitle);
        etContent = findViewById(R.id.etContent);

        Button btnSave = findViewById(R.id.btnSaveNote);
        Button btnDelete = findViewById(R.id.btnDeleteNote);

        editingNoteId = getIntent().getLongExtra(MainActivity.EXTRA_NOTE_ID, -1L);
        if (editingNoteId > 0) {
            Note note = repository.getNoteById(editingNoteId);
            if (note != null) {
                etTitle.setText(note.getTitle());
                etContent.setText(note.getContent());
            }
            btnDelete.setEnabled(true);
        } else {
            btnDelete.setEnabled(false);
        }

        btnSave.setOnClickListener(v -> saveNote());
        btnDelete.setOnClickListener(v -> deleteNote());
    }

    private void saveNote() {
        String title = etTitle.getText().toString().trim();
        String content = etContent.getText().toString().trim();

        if (TextUtils.isEmpty(title) || TextUtils.isEmpty(content)) {
            Toast.makeText(this, R.string.error_note_required, Toast.LENGTH_SHORT).show();
            return;
        }

        int retentionDays = readRetentionDays();
        boolean success;
        if (editingNoteId > 0) {
            success = repository.updateNote(editingNoteId, title, content, retentionDays);
        } else {
            success = repository.insertNote(title, content, retentionDays) > 0;
        }

        if (success) {
            setResult(RESULT_OK);
            finish();
        } else {
            Toast.makeText(this, R.string.error_save_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private void deleteNote() {
        if (editingNoteId <= 0) {
            return;
        }
        boolean deleted = repository.deleteNote(editingNoteId);
        if (deleted) {
            setResult(RESULT_OK);
            finish();
        } else {
            Toast.makeText(this, R.string.error_delete_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private int readRetentionDays() {
        SharedPreferences prefs = getSharedPreferences(NotesRepository.SETTINGS_PREFS, MODE_PRIVATE);
        return prefs.getInt(NotesRepository.KEY_RETENTION_DAYS, NotesRepository.DEFAULT_RETENTION_DAYS);
    }
}
