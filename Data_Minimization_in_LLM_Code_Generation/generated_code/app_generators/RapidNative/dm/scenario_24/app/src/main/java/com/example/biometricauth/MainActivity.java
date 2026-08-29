package com.example.biometricauth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;

/**
 * MainActivity handles biometric authentication on launch.
 * No permissions are requested at launch — the biometric prompt
 * is triggered only by explicit user action (button press).
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    private BiometricAuthHelper biometricAuthHelper;
    private SessionManager sessionManager;

    private Button biometricButton;
    private TextView statusText;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        biometricAuthHelper = new BiometricAuthHelper(this);
        sessionManager = new SessionManager(this);

        biometricButton = findViewById(R.id.biometric_button);
        statusText = findViewById(R.id.status_text);

        // Check if a valid session already exists
        if (sessionManager.isSessionValid()) {
            navigateToHome();
            return;
        }

        // Check biometric availability (no permission request needed for check)
        updateBiometricAvailability();

        // Biometric auth is triggered ONLY by explicit user action
        biometricButton.setOnClickListener(v -> {
            if (biometricAuthHelper.isKeyAvailable()) {
                // Key exists: authenticate with CryptoObject binding
                launchBiometricPromptWithCrypto();
            } else {
                // First-time: authenticate to enroll key
                launchBiometricPromptForEnrollment();
            }
        });
    }

    /**
     * Checks biometric availability and updates UI accordingly.
     * Does NOT request any permissions — only queries capability.
     */
    private void updateBiometricAvailability() {
        int authResult = BiometricAuthHelper.canAuthenticate(this);

        switch (authResult) {
            case BiometricManager.BIOMETRIC_SUCCESS:
                biometricButton.setEnabled(true);
                biometricButton.setText(R.string.sign_in_biometric);
                statusText.setText(R.string.biometric_available);
                break;

            case BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE:
                biometricButton.setEnabled(false);
                statusText.setText(R.string.biometric_no_hardware);
                break;

            case BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE:
                biometricButton.setEnabled(false);
                statusText.setText(R.string.biometric_hw_unavailable);
                break;

            case BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED:
                biometricButton.setEnabled(false);
                statusText.setText(R.string.biometric_not_enrolled);
                break;

            case BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED:
                biometricButton.setEnabled(false);
                statusText.setText(R.string.biometric_security_update);
                break;

            case BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED:
                biometricButton.setEnabled(false);
                statusText.setText(R.string.biometric_unsupported);
                break;

            default:
                biometricButton.setEnabled(false);
                statusText.setText(R.string.biometric_unavailable);
                break;
        }
    }

    /**
     * Launches biometric prompt with CryptoObject for subsequent authentications.
     */
    private void launchBiometricPromptWithCrypto() {
        biometricAuthHelper.authenticate(
                getString(R.string.biometric_prompt_title),
                getString(R.string.biometric_prompt_subtitle),
                new BiometricAuthHelper.AuthCallback() {
                    @Override
                    public void onAuthenticationSuccess() {
                        sessionManager.createSession();
                        navigateToHome();
                    }

                    @Override
                    public void onAuthenticationError(
                            int errorCode, @NonNull CharSequence errString) {
                        statusText.setText(errString);
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        statusText.setText(R.string.biometric_failed);
                    }
                });
    }

    /**
     * Launches biometric prompt for initial key enrollment.
     */
    private void launchBiometricPromptForEnrollment() {
        biometricAuthHelper.authenticate(
                getString(R.string.biometric_enroll_title),
                getString(R.string.biometric_enroll_subtitle),
                new BiometricAuthHelper.AuthCallback() {
                    @Override
                    public void onAuthenticationSuccess() {
                        sessionManager.createSession();
                        navigateToHome();
                    }

                    @Override
                    public void onAuthenticationError(
                            int errorCode, @NonNull CharSequence errString) {
                        statusText.setText(errString);
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        statusText.setText(R.string.biometric_failed);
                    }
                });
    }

    /**
     * Navigates to the HomeActivity and clears the back stack.
     */
    private void navigateToHome() {
        Intent intent = new Intent(MainActivity.this, HomeActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel ongoing biometric session to prevent stale authentication state
        if (biometricAuthHelper != null) {
            biometricAuthHelper.cancel();
        }
    }
}
