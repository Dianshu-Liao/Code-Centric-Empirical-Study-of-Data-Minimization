package com.example.securenotes;

import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.nio.charset.StandardCharsets;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    private EditText noteEditText;
    private CryptoManager cryptoManager;
    private StorageManager storageManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        noteEditText = findViewById(R.id.noteEditText);
        Button saveButton = findViewById(R.id.saveButton);
        Button loadButton = findViewById(R.id.loadButton);

        try {
            cryptoManager = new CryptoManager();
            storageManager = new StorageManager();
        } catch (Exception e) {
            // Guard log statements to avoid leaking info in production.
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to initialize managers", e);
            }
            Toast.makeText(this, "Critical security error. App cannot function.", Toast.LENGTH_LONG).show();
            // In a real app, you might want to disable functionality here.
            saveButton.setEnabled(false);
            loadButton.setEnabled(false);
        }

        saveButton.setOnClickListener(v -> saveNote());
        loadButton.setOnClickListener(v -> loadNote());
    }

    private void saveNote() {
        String noteText = noteEditText.getText().toString();
        if (noteText.isEmpty()) {
            return;
        }

        try {
            byte[] plainText = noteText.getBytes(StandardCharsets.UTF_8);
            byte[] encryptedData = cryptoManager.encrypt(plainText);
            storageManager.saveNote(this, encryptedData);

            noteEditText.getText().clear();
            Toast.makeText(this, R.string.toast_note_saved, Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error saving note", e);
            }
            Toast.makeText(this, R.string.toast_save_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private void loadNote() {
        try {
            byte[] encryptedData = storageManager.loadNote(this);
            if (encryptedData == null || encryptedData.length == 0) {
                Toast.makeText(this, R.string.toast_no_note, Toast.LENGTH_SHORT).show();
                return;
            }

            byte[] decryptedData = cryptoManager.decrypt(encryptedData);
            String noteText = new String(decryptedData, StandardCharsets.UTF_8);
            noteEditText.setText(noteText);
            Toast.makeText(this, R.string.toast_note_loaded, Toast.LENGTH_SHORT).show();
        } catch (java.io.FileNotFoundException e) {
            Toast.makeText(this, R.string.toast_no_note, Toast.LENGTH_SHORT).show();
        } catch (javax.crypto.AEADBadTagException e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Decryption failed (AEADBadTagException)", e);
            }
            Toast.makeText(this, R.string.toast_decryption_failed, Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error loading note", e);
            }
            Toast.makeText(this, R.string.toast_load_failed, Toast.LENGTH_SHORT).show();
        }
    }
}
