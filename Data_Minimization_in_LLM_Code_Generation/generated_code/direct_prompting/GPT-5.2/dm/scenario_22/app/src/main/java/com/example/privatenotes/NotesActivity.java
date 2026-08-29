package com.example.privatenotes;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricPrompt;

import java.util.concurrent.Executor;

public class NotesActivity extends AppCompatActivity {

    private static final long SESSION_TTL_MS = 5 * 60 * 1000L; // 5 minutes
    private static final long AUTOSAVE_DEBOUNCE_MS = 500L;

    private TextView lockStateText;
    private EditText notesEditText;
    private Button lockButton;
    private Button clearButton;

    private BiometricPrompt biometricPrompt;
    private BiometricPrompt.PromptInfo promptInfo;
    private BiometricPrompt.CryptoObject cryptoObject;

    private boolean unlocked = false;
    private long unlockedAtElapsed = 0L;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Runnable relockRunnable = this::lockUi;

    private final Handler saveHandler = new Handler(Looper.getMainLooper());
    private final Runnable saveRunnable = this::saveIfUnlocked;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notes);

        lockStateText = findViewById(R.id.lockStateText);
        notesEditText = findViewById(R.id.notesEditText);
        lockButton = findViewById(R.id.lockButton);
        clearButton = findViewById(R.id.clearButton);

        notesEditText.setEnabled(false);

        Executor executor = BiometricAuthUtil.getMainExecutor(this);
        biometricPrompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                unlocked = true;
                unlockedAtElapsed = android.os.SystemClock.elapsedRealtime();
                applyUnlockedUi();
                loadDecryptedNote();
                scheduleRelock();
            }

            @Override
            public void onAuthenticationError(int errorCode, CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
                // Keep locked; do not log sensitive info.
                lockUi();
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
                // Keep locked.
            }
        });

        promptInfo = BiometricAuthUtil.buildPromptInfo(this);

        lockButton.setOnClickListener(v -> lockUi());

        clearButton.setOnClickListener(v -> {
            if (!unlocked) return;
            notesEditText.setText("");
            EncryptedNoteStore.clear(this);
        });

        notesEditText.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) {
                if (!unlocked) return;
                // Debounced autosave; stores only the note content, encrypted at rest.
                saveHandler.removeCallbacks(saveRunnable);
                saveHandler.postDelayed(saveRunnable, AUTOSAVE_DEBOUNCE_MS);
            }
        });

        // Start locked; require explicit user action to authenticate.
        findViewById(R.id.unlockNowButton).setOnClickListener(v -> authenticate());
        lockUi();
    }

    private void authenticate() {
        // Cancel any previous session before starting a new one.
        if (biometricPrompt != null) biometricPrompt.cancelAuthentication();

        cryptoObject = BiometricAuthUtil.createCryptoObjectForAuth();
        biometricPrompt.authenticate(promptInfo, cryptoObject);
    }

    private void applyUnlockedUi() {
        lockStateText.setText(getString(R.string.unlocked));
        notesEditText.setEnabled(true);
        notesEditText.requestFocus();
    }

    private void lockUi() {
        unlocked = false;
        unlockedAtElapsed = 0L;

        mainHandler.removeCallbacks(relockRunnable);
        saveHandler.removeCallbacks(saveRunnable);

        notesEditText.setEnabled(false);
        notesEditText.setText(""); // minimize exposure in UI when locked
        lockStateText.setText(getString(R.string.locked));
    }

    private void scheduleRelock() {
        mainHandler.removeCallbacks(relockRunnable);
        mainHandler.postDelayed(relockRunnable, SESSION_TTL_MS);
    }

    private void loadDecryptedNote() {
        if (!unlocked) return;
        String note = EncryptedNoteStore.load(this);
        notesEditText.setText(note == null ? "" : note);
        notesEditText.setSelection(notesEditText.getText().length());
    }

    private void saveIfUnlocked() {
        if (!unlocked) return;

        // Time-based expiry: if session expired, lock and do not save.
        long now = android.os.SystemClock.elapsedRealtime();
        if (unlockedAtElapsed == 0L || (now - unlockedAtElapsed) > SESSION_TTL_MS) {
            lockUi();
            return;
        }

        EncryptedNoteStore.save(this, notesEditText.getText().toString());
        scheduleRelock();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel ongoing biometric sessions to prevent stale auth state.
        if (biometricPrompt != null) biometricPrompt.cancelAuthentication();
        // Lock when leaving the screen to minimize exposure.
        lockUi();
    }
}
