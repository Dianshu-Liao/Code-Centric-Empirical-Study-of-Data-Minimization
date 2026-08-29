package com.example.securenotes;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class MainActivity extends AppCompatActivity {
    private TextInputEditText noteEditText;
    private TextView statusText;

    private NoteCryptoManager noteCryptoManager;
    private EncryptedNoteStorage encryptedNoteStorage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        noteEditText = findViewById(R.id.noteEditText);
        statusText = findViewById(R.id.statusText);
        MaterialButton saveButton = findViewById(R.id.saveButton);
        MaterialButton loadButton = findViewById(R.id.loadButton);
        MaterialButton clearButton = findViewById(R.id.clearButton);

        noteCryptoManager = new NoteCryptoManager();
        encryptedNoteStorage = new EncryptedNoteStorage(this);

        saveButton.setOnClickListener(v -> saveNote());
        loadButton.setOnClickListener(v -> loadNote());
        clearButton.setOnClickListener(v -> clearNote());
    }

    private void saveNote() {
        String note = noteEditText.getText() == null ? "" : noteEditText.getText().toString();
        if (TextUtils.isEmpty(note.trim())) {
            updateStatus(getString(R.string.status_error_prefix, "note is empty"));
            return;
        }

        try {
            NoteCryptoManager.EncryptedPayload payload = noteCryptoManager.encrypt(note);
            encryptedNoteStorage.save(payload);
            updateStatus(getString(R.string.status_saved));
        } catch (Exception e) {
            updateStatus(getString(R.string.status_error_prefix, safeMessage(e)));
        }
    }

    private void loadNote() {
        try {
            NoteCryptoManager.EncryptedPayload payload = encryptedNoteStorage.load();
            if (payload == null) {
                noteEditText.setText("");
                updateStatus(getString(R.string.status_missing_note));
                return;
            }

            String decrypted = noteCryptoManager.decrypt(payload);
            noteEditText.setText(decrypted);
            noteEditText.setSelection(decrypted.length());
            updateStatus(getString(R.string.status_loaded));
        } catch (Exception e) {
            updateStatus(getString(R.string.status_error_prefix, safeMessage(e)));
        }
    }

    private void clearNote() {
        encryptedNoteStorage.clear();
        noteEditText.setText("");
        updateStatus(getString(R.string.status_cleared));
    }

    private void updateStatus(String message) {
        statusText.setText(message);
    }

    private String safeMessage(Exception e) {
        String message = e.getMessage();
        return TextUtils.isEmpty(message) ? "unknown error" : message;
    }
}
