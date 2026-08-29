package com.example;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricPrompt;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import javax.crypto.Cipher;

/**
 * Main Activity implementing Biometric Authentication for Private Notes.
 *
 * Data Minimization Compliance:
 * - Uses BiometricPrompt with Class 3 biometric enforcement.
 * - Binds AES-256-GCM hardware-backed key operations to live verification via CryptoObject.
 * - Explicit user-initiated prompt trigger (btnUnlock click).
 * - Cancels biometric sessions in onPause() lifecycle callback.
 * - Auto-locks notes on backgrounding / onStop().
 * - Zero logging of raw user inputs or keys.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private static final long SESSION_TIMEOUT_MS = 3 * 60 * 1000; // 3 minutes auto-lock timeout

    private View viewLockedState;
    private View viewUnlockedState;
    private TextView tvStatusBadge;
    private TextView tvBiometricStatus;
    private Button btnHeaderAction;
    private Button btnUnlock;
    private Button btnSaveNote;
    private Button btnWipeAll;
    private EditText etNoteTitle;
    private EditText etNoteContent;
    private LinearLayout containerNotesList;

    private BiometricAuthHelper biometricAuthHelper;
    private SecureNoteStorage noteStorage;
    private KeystoreManager keystoreManager;

    private boolean isUnlocked = false;
    private Handler sessionHandler;
    private Runnable sessionTimeoutRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        biometricAuthHelper = new BiometricAuthHelper(this);
        noteStorage = new SecureNoteStorage(this);
        keystoreManager = KeystoreManager.getInstance();

        sessionHandler = new Handler(Looper.getMainLooper());
        sessionTimeoutRunnable = this::lockNotesSession;

        initViews();
        setupListeners();
        updateBiometricAvailabilityStatus();
    }

    private void initViews() {
        viewLockedState = findViewById(R.id.viewLockedState);
        viewUnlockedState = findViewById(R.id.viewUnlockedState);
        tvStatusBadge = findViewById(R.id.tvStatusBadge);
        tvBiometricStatus = findViewById(R.id.tvBiometricStatus);
        btnHeaderAction = findViewById(R.id.btnHeaderAction);
        btnUnlock = findViewById(R.id.btnUnlock);
        btnSaveNote = findViewById(R.id.btnSaveNote);
        btnWipeAll = findViewById(R.id.btnWipeAll);
        etNoteTitle = findViewById(R.id.etNoteTitle);
        etNoteContent = findViewById(R.id.etNoteContent);
        containerNotesList = findViewById(R.id.containerNotesList);
    }

    private void setupListeners() {
        btnUnlock.setOnClickListener(v -> initiateUnlockFlow());

        btnHeaderAction.setOnClickListener(v -> {
            if (isUnlocked) {
                lockNotesSession();
                Toast.makeText(this, "Session locked", Toast.LENGTH_SHORT).show();
            }
        });

        btnSaveNote.setOnClickListener(v -> initiateSaveNoteFlow());

        btnWipeAll.setOnClickListener(v -> {
            noteStorage.wipeAllData();
            lockNotesSession();
            Toast.makeText(this, "All private notes & keys purged", Toast.LENGTH_LONG).show();
        });
    }

    private void updateBiometricAvailabilityStatus() {
        String statusMessage = biometricAuthHelper.getBiometricAvailabilityStatus();
        tvBiometricStatus.setText(statusMessage);
        btnUnlock.setEnabled(biometricAuthHelper.canAuthenticate());
    }

    /**
     * Triggers biometric authentication bound to decryption CryptoObject on explicit user action.
     */
    private void initiateUnlockFlow() {
        try {
            List<SecureNoteStorage.EncryptedNoteRecord> records = noteStorage.getRawEncryptedRecords();
            BiometricPrompt.CryptoObject cryptoObject;

            if (!records.isEmpty()) {
                // Prepare decryption cipher using IV from saved note
                byte[] iv = android.util.Base64.decode(records.get(0).titleIvBase64, android.util.Base64.NO_WRAP);
                cryptoObject = keystoreManager.getInitializedCryptoObjectForDecryption(iv);
            } else {
                // If no notes exist yet, prepare encryption cipher for key verification
                cryptoObject = keystoreManager.getInitializedCryptoObjectForEncryption();
            }

            biometricAuthHelper.authenticate(
                    cryptoObject,
                    "Unlock Private Notes",
                    "Scan your fingerprint to decrypt notes",
                    new BiometricAuthHelper.AuthCallback() {
                        @Override
                        public void onSuccess(@NonNull BiometricPrompt.AuthenticationResult result) {
                            if (result.getCryptoObject() != null) {
                                Cipher cipher = result.getCryptoObject().getCipher();
                                onUnlockSuccess(cipher);
                            }
                        }

                        @Override
                        public void onError(int errorCode, @NonNull String errorMessage) {
                            Toast.makeText(MainActivity.this,
                                    "Authentication Error: " + errorMessage,
                                    Toast.LENGTH_SHORT).show();
                        }

                        @Override
                        public void onFailed() {
                            Toast.makeText(MainActivity.this,
                                    "Biometric verification failed",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
            );
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "CryptoObject initialization failed", e);
            }
            Toast.makeText(this, "Key generation error. Resetting key store.", Toast.LENGTH_SHORT).show();
            keystoreManager.deleteKey();
        }
    }

    /**
     * Unlocks session and displays decrypted notes.
     */
    private void onUnlockSuccess(Cipher authenticatedCipher) {
        isUnlocked = true;
        viewLockedState.setVisibility(View.GONE);
        viewUnlockedState.setVisibility(View.VISIBLE);
        btnHeaderAction.setVisibility(View.VISIBLE);

        tvStatusBadge.setText("🔓 Unlocked");
        tvStatusBadge.setTextColor(0xFF059669);
        tvStatusBadge.setBackgroundColor(0xFFECFDF5);

        resetSessionTimer();
        renderNotesList(authenticatedCipher);
    }

    /**
     * Locks notes session and clears sensitive UI views.
     */
    private void lockNotesSession() {
        isUnlocked = false;
        sessionHandler.removeCallbacks(sessionTimeoutRunnable);

        // Clear input fields (Data Minimization: clear credentials/inputs from memory)
        etNoteTitle.setText("");
        etNoteContent.setText("");
        containerNotesList.removeAllViews();

        viewUnlockedState.setVisibility(View.GONE);
        viewLockedState.setVisibility(View.VISIBLE);
        btnHeaderAction.setVisibility(View.GONE);

        tvStatusBadge.setText("🔒 Locked");
        tvStatusBadge.setTextColor(0xFFF87171);
        tvStatusBadge.setBackgroundColor(0xFF451A1A);

        updateBiometricAvailabilityStatus();
    }

    /**
     * Encrypts and saves a new note using a fresh authenticated CryptoObject.
     */
    private void initiateSaveNoteFlow() {
        String title = etNoteTitle.getText().toString().trim();
        String content = etNoteContent.getText().toString().trim();

        if (title.isEmpty() || content.isEmpty()) {
            Toast.makeText(this, "Title and content cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            BiometricPrompt.CryptoObject titleCrypto = keystoreManager.getInitializedCryptoObjectForEncryption();

            biometricAuthHelper.authenticate(
                    titleCrypto,
                    "Encrypt Note",
                    "Confirm biometrics to store encrypted note",
                    new BiometricAuthHelper.AuthCallback() {
                        @Override
                        public void onSuccess(@NonNull BiometricPrompt.AuthenticationResult result) {
                            try {
                                Cipher cipher = result.getCryptoObject().getCipher();
                                NoteModel note = new NoteModel(title, content);
                                noteStorage.saveNote(note, cipher, cipher);

                                etNoteTitle.setText("");
                                etNoteContent.setText("");
                                Toast.makeText(MainActivity.this, "Note encrypted & saved", Toast.LENGTH_SHORT).show();

                                resetSessionTimer();
                                renderNotesList(cipher);
                            } catch (Exception e) {
                                if (BuildConfig.DEBUG) {
                                    Log.e(TAG, "Failed to save encrypted note", e);
                                }
                            }
                        }

                        @Override
                        public void onError(int errorCode, @NonNull String errorMessage) {
                            Toast.makeText(MainActivity.this, "Authentication failed: " + errorMessage, Toast.LENGTH_SHORT).show();
                        }

                        @Override
                        public void onFailed() {
                            Toast.makeText(MainActivity.this, "Biometric verification failed", Toast.LENGTH_SHORT).show();
                        }
                    }
            );
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to initialize cipher for note save", e);
            }
        }
    }

    private void renderNotesList(Cipher cipher) {
        containerNotesList.removeAllViews();
        List<NoteModel> notes = noteStorage.decryptNotes(cipher);

        if (notes.isEmpty()) {
            TextView tvEmpty = new TextView(this);
            tvEmpty.setText("No private notes stored yet. Create one above.");
            tvEmpty.setTextColor(0xFF64748B);
            tvEmpty.setTextSize(14);
            tvEmpty.setPadding(16, 32, 16, 32);
            containerNotesList.addView(tvEmpty);
            return;
        }

        SimpleDateFormat dateFormat = new SimpleDateFormat("MMM d, yyyy HH:mm", Locale.getDefault());
        LayoutInflater inflater = LayoutInflater.from(this);

        for (NoteModel note : notes) {
            View noteView = inflater.inflate(R.layout.item_note, containerNotesList, false);

            TextView tvNoteTitle = noteView.findViewById(R.id.tvNoteTitle);
            TextView tvNoteTimestamp = noteView.findViewById(R.id.tvNoteTimestamp);
            TextView tvNoteContent = noteView.findViewById(R.id.tvNoteContent);
            Button btnDeleteNote = noteView.findViewById(R.id.btnDeleteNote);

            tvNoteTitle.setText(note.getTitle());
            tvNoteTimestamp.setText(dateFormat.format(new Date(note.getUpdatedAt())) + " • AES-GCM Encrypted");
            tvNoteContent.setText(note.getContent());

            btnDeleteNote.setOnClickListener(v -> {
                noteStorage.deleteNote(note.getId());
                renderNotesList(cipher);
                Toast.makeText(this, "Note deleted", Toast.LENGTH_SHORT).show();
            });

            containerNotesList.addView(noteView);
        }
    }

    private void resetSessionTimer() {
        sessionHandler.removeCallbacks(sessionTimeoutRunnable);
        sessionHandler.postDelayed(sessionTimeoutRunnable, SESSION_TIMEOUT_MS);
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Data Minimization: Cancel ongoing biometric prompt sessions on lifecycle change to prevent stale state
        biometricAuthHelper.cancelAuthentication();
    }

    @Override
    protected void onStop() {
        super.onStop();
        // Automatically lock notes session when screen goes to background
        if (isUnlocked) {
            lockNotesSession();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        sessionHandler.removeCallbacks(sessionTimeoutRunnable);
    }
}
