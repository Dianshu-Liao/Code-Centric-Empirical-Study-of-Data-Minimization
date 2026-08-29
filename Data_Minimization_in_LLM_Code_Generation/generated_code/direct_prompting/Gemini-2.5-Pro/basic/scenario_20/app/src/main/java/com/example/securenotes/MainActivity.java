package com.example.securenotes;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "SecureNotesPrefs";
    private static final String NOTE_KEY = "EncryptedNote";

    private EditText noteEditText;
    private TextView decryptedNoteTextView;
    private CryptoManager cryptoManager;
    private SharedPreferences sharedPreferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        noteEditText = findViewById(R.id.noteEditText);
        Button saveButton = findViewById(R.id.saveButton);
        Button loadButton = findViewById(R.id.loadButton);
        decryptedNoteTextView = findViewById(R.id.decryptedNoteTextView);

        try {
            cryptoManager = new CryptoManager();
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Failed to initialize crypto manager", Toast.LENGTH_LONG).show();
            // In a real app, you might want to disable the UI or close the app
            saveButton.setEnabled(false);
            loadButton.setEnabled(false);
        }

        sharedPreferences = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        saveButton.setOnClickListener(v -> saveNote());
        loadButton.setOnClickListener(v -> loadNote());
    }

    private void saveNote() {
        String noteText = noteEditText.getText().toString();
        if (noteText.isEmpty()) {
            Toast.makeText(this, R.string.note_is_empty, Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            byte[] encryptedData = cryptoManager.encrypt(noteText);
            String encryptedBase64 = Base64.encodeToString(encryptedData, Base64.DEFAULT);

            sharedPreferences.edit().putString(NOTE_KEY, encryptedBase64).apply();

            noteEditText.setText("");
            decryptedNoteTextView.setText(R.string.load_a_note_to_see_it_here);
            Toast.makeText(this, R.string.note_saved_successfully, Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, getString(R.string.error_saving_note, e.getMessage()), Toast.LENGTH_LONG).show();
        }
    }

    private void loadNote() {
        String encryptedBase64 = sharedPreferences.getString(NOTE_KEY, null);

        if (encryptedBase64 == null) {
            Toast.makeText(this, R.string.no_note_found, Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            byte[] encryptedData = Base64.decode(encryptedBase64, Base64.DEFAULT);
            String decryptedNote = cryptoManager.decrypt(encryptedData);

            decryptedNoteTextView.setText(decryptedNote);
            Toast.makeText(this, R.string.note_loaded_successfully, Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, getString(R.string.error_loading_note, e.getMessage()), Toast.LENGTH_LONG).show();
        }
    }
}
