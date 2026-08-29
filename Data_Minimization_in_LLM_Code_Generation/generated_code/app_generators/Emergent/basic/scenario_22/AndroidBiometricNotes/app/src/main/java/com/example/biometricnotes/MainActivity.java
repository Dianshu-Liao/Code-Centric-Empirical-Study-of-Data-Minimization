package com.example.biometricnotes;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;

import java.util.concurrent.Executor;

/**
 * Lock screen. Requires biometric (or device credential) authentication
 * before granting access to the private notes list.
 */
public class MainActivity extends AppCompatActivity {

    // Combine strong/weak biometrics with device credential (PIN/pattern/password) fallback.
    private static final int AUTHENTICATORS =
            BiometricManager.Authenticators.BIOMETRIC_STRONG
                    | BiometricManager.Authenticators.BIOMETRIC_WEAK
                    | BiometricManager.Authenticators.DEVICE_CREDENTIAL;

    private BiometricPrompt biometricPrompt;
    private BiometricPrompt.PromptInfo promptInfo;

    private TextView statusText;
    private MaterialButton unlockButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusText = findViewById(R.id.status_text);
        unlockButton = findViewById(R.id.unlock_button);

        setupBiometricPrompt();

        unlockButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                authenticate();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Prompt automatically when the lock screen becomes visible.
        authenticate();
    }

    private void setupBiometricPrompt() {
        Executor executor = ContextCompat.getMainExecutor(this);

        biometricPrompt = new BiometricPrompt(this, executor,
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result) {
                        super.onAuthenticationSucceeded(result);
                        openNotes();
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                        super.onAuthenticationError(errorCode, errString);
                        if (errorCode == BiometricPrompt.ERROR_USER_CANCELED
                                || errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON
                                || errorCode == BiometricPrompt.ERROR_CANCELED) {
                            statusText.setText(R.string.status_locked);
                        } else {
                            statusText.setText(getString(R.string.status_error, errString));
                        }
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        super.onAuthenticationFailed();
                        statusText.setText(R.string.status_failed);
                    }
                });

        promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.prompt_title))
                .setSubtitle(getString(R.string.prompt_subtitle))
                .setAllowedAuthenticators(AUTHENTICATORS)
                .build();
    }

    private void authenticate() {
        BiometricManager biometricManager = BiometricManager.from(this);
        int canAuthenticate = biometricManager.canAuthenticate(AUTHENTICATORS);

        switch (canAuthenticate) {
            case BiometricManager.BIOMETRIC_SUCCESS:
                statusText.setText(R.string.status_prompting);
                biometricPrompt.authenticate(promptInfo);
                break;

            case BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE:
            case BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE:
                statusText.setText(R.string.status_no_hardware);
                break;

            case BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED:
                statusText.setText(R.string.status_none_enrolled);
                break;

            default:
                statusText.setText(R.string.status_unavailable);
                break;
        }
    }

    private void openNotes() {
        startActivity(new Intent(MainActivity.this, NotesActivity.class));
    }
}
