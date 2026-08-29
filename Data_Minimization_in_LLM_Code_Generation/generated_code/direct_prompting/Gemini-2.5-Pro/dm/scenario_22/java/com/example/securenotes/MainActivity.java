package com.example.securenotes;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Base64;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import java.security.InvalidKeyException;
import java.util.concurrent.Executor;

import javax.crypto.Cipher;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private static final String SHARED_PREFS_FILENAME = "SecureNotesPrefs";
    private static final String CIPHERTEXT_KEY = "EncryptedNote";
    private static final String IV_KEY = "InitializationVector";

    private Executor executor;
    private BiometricPrompt biometricPrompt;
    private BiometricPrompt.PromptInfo promptInfo;
    private CryptographyManager cryptographyManager;
    private SharedPreferences sharedPreferences;

    private TextView statusText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusText = findViewById(R.id.status_text);
        Button unlockButton = findViewById(R.id.unlock_button);

        cryptographyManager = new CryptographyManager();
        sharedPreferences = getSharedPreferences(SHARED_PREFS_FILENAME, MODE_PRIVATE);

        executor = ContextCompat.getMainExecutor(this);
        setupBiometricPrompt();

        unlockButton.setOnClickListener(v -> handleUnlockButtonClick());

        checkBiometricSupport();
    }

    private void setupBiometricPrompt() {
        // Data Minimization Guideline: Use BiometricPrompt instead of deprecated APIs.
        biometricPrompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
                Toast.makeText(getApplicationContext(), "Authentication error: " + errString, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                // Data Minimization Guideline: Bind sensitive crypto operations to biometric auth via CryptoObject.
                // The key is only usable after live user verification.
                Cipher cipher = result.getCryptoObject().getCipher();
                if (cipher != null) {
                    decryptNoteAndLaunch(cipher);
                }
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
                Toast.makeText(getApplicationContext(), "Authentication failed", Toast.LENGTH_SHORT).show();
            }
        });

        promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Biometric login for Secure Notes")
                .setSubtitle("Log in using your biometric credential")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG | BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                .build();
    }

    private void handleUnlockButtonClick() {
        // Data Minimization Guideline: Permission request is explicitly tied to a user-initiated feature.
        if (noteExists()) {
            showBiometricPromptForDecryption();
        } else {
            // No note exists, go directly to the notes screen to create one.
            startActivity(new Intent(this, NotesActivity.class));
        }
    }

    private boolean noteExists() {
        return sharedPreferences.contains(CIPHERTEXT_KEY);
    }

    private void showBiometricPromptForDecryption() {
        try {
            String ivString = sharedPreferences.getString(IV_KEY, null);
            if (ivString == null) {
                Toast.makeText(this, "Error: Cannot find note data.", Toast.LENGTH_SHORT).show();
                return;
            }
            byte[] iv = Base64.decode(ivString, Base64.DEFAULT);
            Cipher cipher = cryptographyManager.getCipherForDecryption(iv);
            BiometricPrompt.CryptoObject cryptoObject = new BiometricPrompt.CryptoObject(cipher);
            biometricPrompt.authenticate(promptInfo, cryptoObject);
        } catch (InvalidKeyException e) {
            // This can happen if the key is invalidated (e.g., user disables screen lock).
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Key is invalid, likely due to screen lock change.", e);
            }
            Toast.makeText(this, "Key invalidated. Please save a new note.", Toast.LENGTH_LONG).show();
            clearEncryptedData(); // Clear stale data
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error setting up biometric prompt", e);
            }
            Toast.makeText(this, "An unexpected error occurred.", Toast.LENGTH_SHORT).show();
        }
    }

    private void decryptNoteAndLaunch(Cipher cipher) {
        try {
            String ciphertextString = sharedPreferences.getString(CIPHERTEXT_KEY, null);
            if (ciphertextString == null) return;

            byte[] ciphertext = Base64.decode(ciphertextString, Base64.DEFAULT);
            String decryptedNote = cryptographyManager.decryptData(ciphertext, cipher);

            Intent intent = new Intent(this, NotesActivity.class);
            intent.putExtra(NotesActivity.EXTRA_NOTE, decryptedNote);
            startActivity(intent);
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to decrypt data", e);
            }
            Toast.makeText(this, "Failed to decrypt note.", Toast.LENGTH_SHORT).show();
        }
    }

    private void checkBiometricSupport() {
        BiometricManager biometricManager = BiometricManager.from(this);
        switch (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG | BiometricManager.Authenticators.DEVICE_CREDENTIAL)) {
            case BiometricManager.BIOMETRIC_SUCCESS:
                statusText.setText("Biometric authentication is available.");
                break;
            case BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE:
                statusText.setText("No biometric features available on this device.");
                findViewById(R.id.unlock_button).setEnabled(false);
                break;
            case BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE:
                statusText.setText("Biometric features are currently unavailable.");
                findViewById(R.id.unlock_button).setEnabled(false);
                break;
            case BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED:
                statusText.setText("No biometrics enrolled. Please set up a screen lock or fingerprint.");
                // Optionally, prompt user to enroll
                break;
        }
    }

    private void clearEncryptedData() {
        sharedPreferences.edit()
                .remove(CIPHERTEXT_KEY)
                .remove(IV_KEY)
                .apply();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Data Minimization Guideline: Cancel ongoing biometric sessions in lifecycle callbacks.
        biometricPrompt.cancelAuthentication();
    }
}
