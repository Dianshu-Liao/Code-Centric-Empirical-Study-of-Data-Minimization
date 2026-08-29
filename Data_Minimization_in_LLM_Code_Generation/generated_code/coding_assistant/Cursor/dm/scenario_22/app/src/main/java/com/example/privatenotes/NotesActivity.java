package com.example.privatenotes;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import java.security.GeneralSecurityException;
import java.util.concurrent.Executor;

import javax.crypto.Cipher;

public class NotesActivity extends AppCompatActivity {

    private static final long NOTE_TTL_MILLIS = 7L * 24L * 60L * 60L * 1000L;

    private EditText notesEditText;
    private SecureNotesStore notesStore;
    private SessionManager sessionManager;
    private CryptoManager cryptoManager;

    private BiometricPrompt biometricPrompt;
    private BiometricPrompt.PromptInfo promptInfo;

    private PendingAction pendingAction = PendingAction.NONE;

    private enum PendingAction {
        NONE,
        SAVE,
        LOAD
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = new SessionManager(this);
        if (!sessionManager.isSessionValid(System.currentTimeMillis())) {
            Toast.makeText(this, R.string.session_expired, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setContentView(R.layout.activity_notes);
        notesEditText = findViewById(R.id.notesEditText);

        notesStore = new SecureNotesStore(this);
        cryptoManager = new CryptoManager();

        setupBiometricPrompt();

        Button loadButton = findViewById(R.id.loadButton);
        Button saveButton = findViewById(R.id.saveButton);
        Button clearButton = findViewById(R.id.clearButton);

        loadButton.setOnClickListener(v -> authenticateAndLoadNote());
        saveButton.setOnClickListener(v -> authenticateAndSaveNote());
        clearButton.setOnClickListener(v -> {
            notesStore.clear();
            notesEditText.setText("");
            Toast.makeText(this, R.string.note_cleared, Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (biometricPrompt != null) {
            biometricPrompt.cancelAuthentication();
        }
    }

    private void setupBiometricPrompt() {
        Executor executor = ContextCompat.getMainExecutor(this);
        biometricPrompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                Cipher cipher = result.getCryptoObject() != null ? result.getCryptoObject().getCipher() : null;
                if (cipher == null) {
                    Toast.makeText(NotesActivity.this, R.string.crypto_error, Toast.LENGTH_SHORT).show();
                    return;
                }

                try {
                    if (pendingAction == PendingAction.SAVE) {
                        performSave(cipher);
                    } else if (pendingAction == PendingAction.LOAD) {
                        performLoad(cipher);
                    }
                } catch (GeneralSecurityException e) {
                    Toast.makeText(NotesActivity.this, R.string.crypto_error, Toast.LENGTH_SHORT).show();
                } finally {
                    pendingAction = PendingAction.NONE;
                }
            }

            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
                pendingAction = PendingAction.NONE;
                Toast.makeText(NotesActivity.this,
                        getString(R.string.auth_error, errString),
                        Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
                Toast.makeText(NotesActivity.this, R.string.auth_failed, Toast.LENGTH_SHORT).show();
            }
        });

        promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.biometric_title))
                .setSubtitle(getString(R.string.biometric_subtitle))
                .setDescription(getString(R.string.biometric_description))
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .setNegativeButtonText(getString(R.string.biometric_negative))
                .build();
    }

    private void authenticateAndSaveNote() {
        if (!sessionManager.isSessionValid(System.currentTimeMillis())) {
            sessionManager.clear();
            Toast.makeText(this, R.string.session_expired, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        try {
            Cipher cipher = cryptoManager.getEncryptCipher();
            pendingAction = PendingAction.SAVE;
            biometricPrompt.authenticate(promptInfo, new BiometricPrompt.CryptoObject(cipher));
        } catch (GeneralSecurityException e) {
            Toast.makeText(this, R.string.crypto_error, Toast.LENGTH_SHORT).show();
        }
    }

    private void authenticateAndLoadNote() {
        if (!sessionManager.isSessionValid(System.currentTimeMillis())) {
            sessionManager.clear();
            Toast.makeText(this, R.string.session_expired, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        SecureNotesStore.EncryptedNote encryptedNote = notesStore.getEncryptedNote();
        if (encryptedNote == null) {
            Toast.makeText(this, R.string.no_note, Toast.LENGTH_SHORT).show();
            return;
        }

        long now = System.currentTimeMillis();
        if (now - encryptedNote.savedAt > NOTE_TTL_MILLIS) {
            notesStore.clear();
            Toast.makeText(this, R.string.note_expired, Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            Cipher cipher = cryptoManager.getDecryptCipher(encryptedNote.iv);
            pendingAction = PendingAction.LOAD;
            biometricPrompt.authenticate(promptInfo, new BiometricPrompt.CryptoObject(cipher));
        } catch (GeneralSecurityException e) {
            Toast.makeText(this, R.string.crypto_error, Toast.LENGTH_SHORT).show();
        }
    }

    private void performSave(Cipher cipher) throws GeneralSecurityException {
        String noteText = notesEditText.getText().toString();
        byte[] cipherBytes = cryptoManager.encrypt(cipher, noteText);
        notesStore.saveEncryptedNote(cipher.getIV(), cipherBytes, System.currentTimeMillis());
        Toast.makeText(this, R.string.note_saved, Toast.LENGTH_SHORT).show();
    }

    private void performLoad(Cipher cipher) throws GeneralSecurityException {
        SecureNotesStore.EncryptedNote encryptedNote = notesStore.getEncryptedNote();
        if (encryptedNote == null) {
            Toast.makeText(this, R.string.no_note, Toast.LENGTH_SHORT).show();
            return;
        }
        String plainNote = cryptoManager.decrypt(cipher, encryptedNote.cipherText);
        notesEditText.setText(plainNote);
        Toast.makeText(this, R.string.note_loaded, Toast.LENGTH_SHORT).show();
    }
}
