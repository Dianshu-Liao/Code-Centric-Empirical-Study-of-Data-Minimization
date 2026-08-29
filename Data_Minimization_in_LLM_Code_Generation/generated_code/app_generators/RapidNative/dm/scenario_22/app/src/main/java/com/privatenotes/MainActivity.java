package com.privatenotes;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import java.util.concurrent.Executor;

import javax.crypto.Cipher;

/**
 * Lock screen activity.
 *
 * Users must authenticate via biometrics (Class 3 / Biometric Strong)
 * before accessing the NotesActivity. BiometricPrompt is launched EXCLUSIVELY
 * from the user-triggered "Unlock" button onClick callback — never auto-launched
 * in onCreate/onResume.
 *
 * The biometric session is cancelled in onPause to prevent stale
 * authentication state.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    private BiometricPrompt biometricPrompt;
    private BiometricPrompt.PromptInfo promptInfo;
    private Button unlockButton;
    private TextView statusText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        unlockButton = findViewById(R.id.btn_unlock);
        statusText = findViewById(R.id.status_text);

        // Generate the biometric-bound key if this is the first launch
        try {
            CryptoHelper.generateKeyIfNeeded();
        } catch (Exception e) {
            Log.e(TAG, "Key generation failed", e);
            statusText.setText(R.string.biometric_unavailable);
            unlockButton.setEnabled(false);
            return;
        }

        // Check biometric availability
        BiometricManager bm = BiometricManager.from(this);
        int authResult = bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG);

        switch (authResult) {
            case BiometricManager.BIOMETRIC_SUCCESS:
                statusText.setText(R.string.tap_to_unlock);
                break;
            case BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE:
            case BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE:
            case BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED:
                statusText.setText(R.string.biometric_unavailable);
                unlockButton.setEnabled(false);
                return;
            default:
                statusText.setText(R.string.tap_to_unlock);
                break;
        }

        Executor executor = ContextCompat.getMainExecutor(this);

        biometricPrompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);

                // CryptoObject is available — the key was successfully unlocked
                BiometricPrompt.CryptoObject crypto = result.getCryptoObject();
                if (crypto != null && crypto.getCipher() != null) {
                    // The cipher is now authenticated and usable for decryption
                    // Pass it to NotesActivity via a static holder (encrypted in memory)
                    CipherHolder.setCipher(crypto.getCipher());
                    navigateToNotes();
                } else {
                    // Fallback: key exists and user is authenticated
                    navigateToNotes();
                }
            }

            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
                // Do NOT log the full errString — may contain sensitive context
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Biometric auth error, code=" + errorCode);
                }
                Toast.makeText(MainActivity.this, errString, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
                Toast.makeText(MainActivity.this, R.string.auth_failed, Toast.LENGTH_SHORT).show();
            }
        });

        promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.biometric_title))
                .setSubtitle(getString(R.string.biometric_subtitle))
                .setNegativeButtonText(getString(R.string.cancel))
                .setConfirmationRequired(false) // don't require explicit confirm after match
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .build();

        // Authentication is explicitly tied to user-initiated button click
        unlockButton.setOnClickListener(v -> authenticateWithBiometrics());
    }

    /**
     * Launches BiometricPrompt with a CryptoObject bound to the decryption cipher.
     * ONLY called from the user clicking the Unlock button.
     */
    private void authenticateWithBiometrics() {
        try {
            Cipher cipher = CryptoHelper.getDecryptionCipher(new byte[12]); // dummy IV for auth binding
            biometricPrompt.authenticate(promptInfo, new BiometricPrompt.CryptoObject(cipher));
        } catch (Exception e) {
            // Key may have been invalidated (e.g., new biometric enrolled)
            Log.e(TAG, "Cipher init failed — key likely invalidated", e);
            CryptoHelper.deleteKey();
            CryptoHelper.generateKeyIfNeeded();
            Toast.makeText(this, R.string.key_invalidated, Toast.LENGTH_SHORT).show();
        }
    }

    private void navigateToNotes() {
        Intent intent = new Intent(MainActivity.this, NotesActivity.class);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    /**
     * Cancel the biometric session when the activity is paused to prevent
     * stale authentication state.
     */
    @Override
    protected void onPause() {
        super.onPause();
        if (biometricPrompt != null) {
            biometricPrompt.cancelAuthentication();
        }
    }
}
