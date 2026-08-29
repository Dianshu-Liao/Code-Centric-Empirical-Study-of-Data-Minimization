package com.example.securenotes;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Base64;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import javax.crypto.Cipher;

public class NotesActivity extends AppCompatActivity {

    private static final String TAG = "NotesActivity";
    public static final String EXTRA_NOTE = "EXTRA_NOTE";
    private static final String SHARED_PREFS_FILENAME = "SecureNotesPrefs";
    private static final String CIPHERTEXT_KEY = "EncryptedNote";
    private static final String IV_KEY = "InitializationVector";

    private EditText notesEditText;
    private CryptographyManager cryptographyManager;
    private SharedPreferences sharedPreferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notes);

        notesEditText = findViewById(R.id.notes_edit_text);
        Button saveButton = findViewById(R.id.save_button);
        Button clearButton = findViewById(R.id.clear_button);

        cryptographyManager = new CryptographyManager();
        sharedPreferences = getSharedPreferences(SHARED_PREFS_FILENAME, MODE_PRIVATE);

        // Display the decrypted note if it was passed from MainActivity
        String decryptedNote = getIntent().getStringExtra(EXTRA_NOTE);
        if (decryptedNote != null) {
            notesEditText.setText(decryptedNote);
        }

        saveButton.setOnClickListener(v -> saveNote());
        clearButton.setOnClickListener(v -> clearAndLock());
    }

    private void saveNote() {
        String noteText = notesEditText.getText().toString();

        if (noteText.isEmpty()) {
            Toast.makeText(this, "Note is empty, nothing to save.", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            // Data Minimization Guideline: Encrypt sensitive data at rest.
            Cipher cipher = cryptographyManager.getCipherForEncryption();
            CryptographyManager.EncryptedData encryptedData = cryptographyManager.encryptData(noteText, cipher);

            // Data Minimization Guideline: Avoid logging raw user input.
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Saving encrypted note.");
            }

            // Store the encrypted data and IV in SharedPreferences
            // Base64 encoding is used to safely store binary data as a string.
            String ciphertextString = Base64.encodeToString(encryptedData.ciphertext, Base64.DEFAULT);
            String ivString = Base64.encodeToString(encryptedData.initializationVector, Base64.DEFAULT);

            sharedPreferences.edit()
                    .putString(CIPHERTEXT_KEY, ciphertextString)
                    .putString(IV_KEY, ivString)
                    .apply();

            Toast.makeText(this, "Note saved and locked.", Toast.LENGTH_SHORT).show();
            finish();

        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error saving note", e);
            }
            Toast.makeText(this, "Error: Could not save note.", Toast.LENGTH_SHORT).show();
        }
    }

    private void clearAndLock() {
        // Data Minimization Guideline: Trigger credential and session cleanup on user action.
        sharedPreferences.edit()
                .remove(CIPHERTEXT_KEY)
                .remove(IV_KEY)
                .apply();

        notesEditText.setText("");
        Toast.makeText(this, "Note cleared and locked.", Toast.LENGTH_SHORT).show();
        finish();
    }
}
