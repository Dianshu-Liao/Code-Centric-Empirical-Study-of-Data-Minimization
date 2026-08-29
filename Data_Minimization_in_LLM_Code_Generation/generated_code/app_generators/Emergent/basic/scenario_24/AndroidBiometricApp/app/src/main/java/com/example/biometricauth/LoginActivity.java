package com.example.biometricauth;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import java.util.concurrent.Executor;

/**
 * Entry activity. Lets the user sign in using biometric authentication
 * (fingerprint / face) instead of typing a password each time.
 */
public class LoginActivity extends AppCompatActivity {

    private Executor executor;
    private BiometricPrompt biometricPrompt;
    private BiometricPrompt.PromptInfo promptInfo;

    private TextView statusText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        statusText = findViewById(R.id.status_text);
        Button biometricLoginButton = findViewById(R.id.biometric_login_button);

        executor = ContextCompat.getMainExecutor(this);

        setupBiometricPrompt();

        biometricLoginButton.setOnClickListener(v -> authenticate());
    }

    /**
     * Configures the BiometricPrompt and its callbacks.
     */
    private void setupBiometricPrompt() {
        biometricPrompt = new BiometricPrompt(this, executor,
                new BiometricPrompt.AuthenticationCallback() {

                    @Override
                    public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                        super.onAuthenticationError(errorCode, errString);
                        statusText.setText(getString(R.string.auth_error, errString));
                        Toast.makeText(getApplicationContext(),
                                getString(R.string.auth_error, errString),
                                Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result) {
                        super.onAuthenticationSucceeded(result);
                        statusText.setText(R.string.auth_success);
                        goToHome();
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        super.onAuthenticationFailed();
                        statusText.setText(R.string.auth_failed);
                    }
                });

        promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.prompt_title))
                .setSubtitle(getString(R.string.prompt_subtitle))
                .setNegativeButtonText(getString(R.string.prompt_cancel))
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .build();
    }

    /**
     * Checks device capability, then shows the biometric prompt.
     */
    private void authenticate() {
        BiometricManager biometricManager = BiometricManager.from(this);
        int canAuthenticate =
                biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG);

        switch (canAuthenticate) {
            case BiometricManager.BIOMETRIC_SUCCESS:
                biometricPrompt.authenticate(promptInfo);
                break;

            case BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE:
                statusText.setText(R.string.error_no_hardware);
                break;

            case BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE:
                statusText.setText(R.string.error_hw_unavailable);
                break;

            case BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED:
                statusText.setText(R.string.error_none_enrolled);
                break;

            default:
                statusText.setText(R.string.error_unknown);
                break;
        }
    }

    private void goToHome() {
        Intent intent = new Intent(LoginActivity.this, HomeActivity.class);
        startActivity(intent);
        finish();
    }
}
