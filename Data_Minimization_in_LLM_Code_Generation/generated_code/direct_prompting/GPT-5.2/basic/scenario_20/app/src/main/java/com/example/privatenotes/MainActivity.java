package com.example.privatenotes;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.privatenotes.crypto.CryptoManager;
import com.example.privatenotes.data.NoteStorage;
import com.example.privatenotes.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private CryptoManager cryptoManager;
    private NoteStorage noteStorage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        cryptoManager = new CryptoManager(this);
        noteStorage = new NoteStorage(this);

        binding.btnSave.setOnClickListener(v -> saveNote());
        binding.btnLoad.setOnClickListener(v -> loadNote());
        binding.btnClear.setOnClickListener(v -> clearAll());

        loadNote();
    }

    private void setBusy(boolean busy) {
        binding.progress.setVisibility(busy ? View.VISIBLE : View.GONE);
        binding.btnSave.setEnabled(!busy);
        binding.btnLoad.setEnabled(!busy);
        binding.btnClear.setEnabled(!busy);
        binding.etNote.setEnabled(!busy);
    }

    private void saveNote() {
        setBusy(true);
        new Thread(() -> {
            try {
                String plaintext = binding.etNote.getText() != null ? binding.etNote.getText().toString() : "";
                byte[] encrypted = cryptoManager.encrypt(plaintext.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                noteStorage.saveEncryptedNote(encrypted);

                runOnUiThread(() -> Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show());
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, "Save failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
            } finally {
                runOnUiThread(() -> setBusy(false));
            }
        }).start();
    }

    private void loadNote() {
        setBusy(true);
        new Thread(() -> {
            try {
                byte[] encrypted = noteStorage.loadEncryptedNote();
                final String text;
                if (encrypted == null || encrypted.length == 0) {
                    text = "";
                } else {
                    byte[] decrypted = cryptoManager.decrypt(encrypted);
                    text = new String(decrypted, java.nio.charset.StandardCharsets.UTF_8);
                }
                runOnUiThread(() -> binding.etNote.setText(text));
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, "Load failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
            } finally {
                runOnUiThread(() -> setBusy(false));
            }
        }).start();
    }

    private void clearAll() {
        setBusy(true);
        new Thread(() -> {
            try {
                noteStorage.clear();
                runOnUiThread(() -> {
                    binding.etNote.setText("");
                    Toast.makeText(this, "Cleared", Toast.LENGTH_SHORT).show();
                });
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, "Clear failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
            } finally {
                runOnUiThread(() -> setBusy(false));
            }
        }).start();
    }
}
