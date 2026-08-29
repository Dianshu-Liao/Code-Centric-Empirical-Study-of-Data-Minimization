package com.example.securenotes;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import com.example.securenotes.crypto.CryptoManager;
import com.example.securenotes.data.NoteRepository;
import com.example.securenotes.model.EncryptedNote;

import java.security.GeneralSecurityException;
import java.util.concurrent.Executor;

import javax.crypto.Cipher;

public class MainActivity extends AppCompatActivity {
    private enum PendingAction {
        NONE,
        ENCRYPT_SAVE,
        DECRYPT
    }

    private EditText inputNote;
    private EditText inputNoteId;
    private TextView statusView;

    private NoteRepository noteRepository;
    private CryptoManager cryptoManager;
    private BiometricPrompt biometricPrompt;
    private BiometricPrompt.PromptInfo promptInfo;
    private PendingAction pendingAction = PendingAction.NONE;
    private String pendingPlaintext;
    private EncryptedNote pendingEncryptedNote;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        inputNote = findViewById(R.id.input_note);
        inputNoteId = findViewById(R.id.input_note_id);
        statusView = findViewById(R.id.text_status);
        Button buttonEncryptSave = findViewById(R.id.button_encrypt_save);
        Button buttonDecrypt = findViewById(R.id.button_decrypt);
        Button buttonDelete = findViewById(R.id.button_delete);
        Button buttonDeleteExpired = findViewById(R.id.button_delete_expired);

        noteRepository = new NoteRepository(this);
        cryptoManager = new CryptoManager();
        Executor executor = ContextCompat.getMainExecutor(this);

        biometricPrompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
                showStatus(getString(R.string.status_auth_error, errString));
                clearPendingAuthState();
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
                showStatus(getString(R.string.status_auth_failed));
            }

            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                Cipher authCipher = result.getCryptoObject() != null ? result.getCryptoObject().getCipher() : null;
                if (authCipher == null) {
                    showStatus(getString(R.string.status_crypto_error));
                    clearPendingAuthState();
                    return;
                }

                if (pendingAction == PendingAction.ENCRYPT_SAVE) {
                    handleEncryptSuccess(authCipher);
                } else if (pendingAction == PendingAction.DECRYPT) {
                    handleDecryptSuccess(authCipher);
                } else {
                    showStatus(getString(R.string.status_crypto_error));
                }
                clearPendingAuthState();
            }
        });

        promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.biometric_title))
                .setSubtitle(getString(R.string.biometric_subtitle))
                .setNegativeButtonText(getString(R.string.biometric_cancel))
                .build();

        buttonEncryptSave.setOnClickListener(v -> encryptAndSaveNote());
        buttonDecrypt.setOnClickListener(v -> decryptNote());
        buttonDelete.setOnClickListener(v -> deleteNote());
        buttonDeleteExpired.setOnClickListener(v -> deleteExpiredNotes());

        int deleted = noteRepository.deleteExpired(System.currentTimeMillis());
        showStatus(getString(R.string.status_ready, deleted));
    }

    @Override
    protected void onPause() {
        super.onPause();
        biometricPrompt.cancelAuthentication();
        clearPendingAuthState();
    }

    private void encryptAndSaveNote() {
        if (!isBiometricReady()) {
            return;
        }

        String noteText = inputNote.getText().toString().trim();
        if (TextUtils.isEmpty(noteText)) {
            inputNote.setError(getString(R.string.error_empty_note));
            return;
        }

        Cipher cipher;
        try {
            cipher = cryptoManager.buildEncryptCipher();
        } catch (GeneralSecurityException e) {
            showStatus(getString(R.string.status_crypto_error));
            return;
        }

        pendingAction = PendingAction.ENCRYPT_SAVE;
        pendingPlaintext = noteText;
        pendingEncryptedNote = null;
        BiometricPrompt.CryptoObject cryptoObject = new BiometricPrompt.CryptoObject(cipher);
        biometricPrompt.authenticate(promptInfo, cryptoObject);
    }

    private void decryptNote() {
        if (!isBiometricReady()) {
            return;
        }

        Long noteId = parseNoteId();
        if (noteId == null) {
            inputNoteId.setError(getString(R.string.error_invalid_note_id));
            return;
        }

        EncryptedNote encryptedNote = noteRepository.getActiveNoteById(noteId, System.currentTimeMillis());
        if (encryptedNote == null) {
            showStatus(getString(R.string.status_note_not_found));
            return;
        }

        Cipher cipher;
        try {
            cipher = cryptoManager.buildDecryptCipher(encryptedNote.getIv());
        } catch (GeneralSecurityException e) {
            showStatus(getString(R.string.status_crypto_error));
            return;
        }

        pendingAction = PendingAction.DECRYPT;
        pendingEncryptedNote = encryptedNote;
        pendingPlaintext = null;
        BiometricPrompt.CryptoObject cryptoObject = new BiometricPrompt.CryptoObject(cipher);
        biometricPrompt.authenticate(promptInfo, cryptoObject);
    }

    private void deleteNote() {
        Long noteId = parseNoteId();
        if (noteId == null) {
            inputNoteId.setError(getString(R.string.error_invalid_note_id));
            return;
        }
        int deleted = noteRepository.deleteById(noteId);
        showStatus(getString(R.string.status_deleted, deleted));
    }

    private void deleteExpiredNotes() {
        int deleted = noteRepository.deleteExpired(System.currentTimeMillis());
        showStatus(getString(R.string.status_expired_deleted, deleted));
    }

    private Long parseNoteId() {
        String raw = inputNoteId.getText().toString().trim();
        if (TextUtils.isEmpty(raw)) {
            return null;
        }
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private boolean isBiometricReady() {
        BiometricManager biometricManager = BiometricManager.from(this);
        int result = biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG);
        if (result == BiometricManager.BIOMETRIC_SUCCESS) {
            return true;
        }
        Toast.makeText(this, getString(R.string.error_biometric_unavailable), Toast.LENGTH_SHORT).show();
        return false;
    }

    private void showStatus(String message) {
        statusView.setText(message);
    }

    private void handleEncryptSuccess(Cipher authCipher) {
        if (TextUtils.isEmpty(pendingPlaintext)) {
            showStatus(getString(R.string.status_crypto_error));
            return;
        }
        try {
            CryptoManager.EncryptionResult encrypted = cryptoManager.encryptWithCipher(authCipher, pendingPlaintext);
            long now = System.currentTimeMillis();
            long noteId = noteRepository.saveEncryptedNote(encrypted.getIv(), encrypted.getCiphertext(), now);
            inputNoteId.setText(String.valueOf(noteId));
            inputNote.setText("");
            showStatus(getString(R.string.status_saved, noteId));
        } catch (GeneralSecurityException ex) {
            showStatus(getString(R.string.status_crypto_error));
        }
    }

    private void handleDecryptSuccess(Cipher authCipher) {
        if (pendingEncryptedNote == null) {
            showStatus(getString(R.string.status_crypto_error));
            return;
        }
        try {
            String plaintext = cryptoManager.decryptWithCipher(authCipher, pendingEncryptedNote.getCiphertext());
            inputNote.setText(plaintext);
            showStatus(getString(R.string.status_decrypted, pendingEncryptedNote.getId()));
        } catch (GeneralSecurityException ex) {
            showStatus(getString(R.string.status_decrypt_failed));
        }
    }

    private void clearPendingAuthState() {
        pendingAction = PendingAction.NONE;
        pendingPlaintext = null;
        pendingEncryptedNote = null;
    }
}
