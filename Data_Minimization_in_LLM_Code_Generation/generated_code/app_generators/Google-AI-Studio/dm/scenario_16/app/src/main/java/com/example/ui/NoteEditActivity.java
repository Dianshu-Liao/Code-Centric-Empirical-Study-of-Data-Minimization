package com.example.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.R;
import com.example.db.NotesDbHelper;
import com.example.model.AppSettings;
import com.example.model.Note;
import com.example.security.BiometricAuthHelper;
import com.example.security.SecurityUtils;
import com.example.storage.SettingsManager;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputEditText;

public class NoteEditActivity extends AppCompatActivity {

    private NotesDbHelper dbHelper;
    private SettingsManager settingsManager;
    private BiometricAuthHelper biometricHelper;

    private TextInputEditText etTitle;
    private TextInputEditText etContent;
    private Button btnSave;
    private Button btnDelete;

    private long currentNoteId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_note_edit);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationIcon(android.R.drawable.ic_menu_revert);
        toolbar.setNavigationOnClickListener(v -> finish());

        dbHelper = new NotesDbHelper(this);
        settingsManager = new SettingsManager(this);
        biometricHelper = new BiometricAuthHelper();

        etTitle = findViewById(R.id.etNoteTitle);
        etContent = findViewById(R.id.etNoteContent);
        btnSave = findViewById(R.id.btnSave);
        btnDelete = findViewById(R.id.btnDelete);

        currentNoteId = getIntent().getLongExtra("NOTE_ID", -1);

        AppSettings settings = settingsManager.getSettings();

        if (currentNoteId != -1) {
            toolbar.setTitle(R.string.title_edit_note);
            btnDelete.setVisibility(View.VISIBLE);

            if (settings.isHardwareEncryption() && BiometricAuthHelper.isBiometricAvailable(this)) {
                // Biometric protection callback
                biometricHelper.authenticate(this, new BiometricAuthHelper.AuthCallback() {
                    @Override
                    public void onSuccess() {
                        loadExistingNote(settings.isHardwareEncryption());
                    }

                    @Override
                    public void onFailure(String error) {
                        Toast.makeText(NoteEditActivity.this, "Authentication required: " + error, Toast.LENGTH_SHORT).show();
                        finish();
                    }
                });
            } else {
                loadExistingNote(settings.isHardwareEncryption());
            }
        } else {
            toolbar.setTitle(R.string.title_add_note);
        }

        btnSave.setOnClickListener(v -> saveNote());
        btnDelete.setOnClickListener(v -> deleteNote());
    }

    private void loadExistingNote(boolean decrypt) {
        Note note = dbHelper.getNoteById(currentNoteId, decrypt);
        if (note != null) {
            etTitle.setText(note.getTitle());
            etContent.setText(note.getContent());
        } else {
            Toast.makeText(this, "Note not found", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void saveNote() {
        String title = etTitle.getText() != null ? etTitle.getText().toString().trim() : "";
        String content = etContent.getText() != null ? etContent.getText().toString().trim() : "";

        if (title.isEmpty() && content.isEmpty()) {
            Toast.makeText(this, "Cannot save empty note", Toast.LENGTH_SHORT).show();
            return;
        }

        AppSettings settings = settingsManager.getSettings();
        boolean encrypt = settings.isHardwareEncryption();

        if (currentNoteId == -1) {
            Note newNote = new Note(title, content, System.currentTimeMillis(), "General");
            long id = dbHelper.insertNote(newNote, encrypt);
            SecurityUtils.logDebug("Created new note ID: " + id);
        } else {
            Note updatedNote = new Note(currentNoteId, title, content, System.currentTimeMillis(), "General");
            dbHelper.updateNote(updatedNote, encrypt);
            SecurityUtils.logDebug("Updated note ID: " + currentNoteId);
        }

        finish();
    }

    private void deleteNote() {
        if (currentNoteId != -1) {
            dbHelper.deleteNote(currentNoteId);
            SecurityUtils.logDebug("Deleted note ID: " + currentNoteId);
            finish();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel ongoing biometric prompt to prevent stale state in accordance with compliance guidelines
        if (biometricHelper != null) {
            biometricHelper.cancelAuthentication();
        }
    }
}
