package com.example.biometricpayment;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import java.util.concurrent.Executor;

public class MainActivity extends AppCompatActivity {

    private TextView statusText;
    private Button payButton;

    private Executor executor;
    private BiometricPrompt biometricPrompt;
    private BiometricPrompt.PromptInfo promptInfo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusText = findViewById(R.id.statusText);
        payButton = findViewById(R.id.payButton);

        executor = ContextCompat.getMainExecutor(this);

        biometricPrompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
                statusText.setText("Authentication error: " + errString);
                payButton.setEnabled(true);
            }

            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                statusText.setText("Payment confirmed.");
                payButton.setEnabled(true);
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
                statusText.setText("Authentication failed. Try again.");
            }
        });

        promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.biometric_title))
                .setSubtitle(getString(R.string.biometric_subtitle))
                .setDescription(getString(R.string.biometric_description))
                .setNegativeButtonText(getString(R.string.biometric_cancel))
                .build();

        payButton.setOnClickListener(v -> startPaymentFlow());
    }

    private void startPaymentFlow() {
        payButton.setEnabled(false);

        BiometricManager biometricManager = BiometricManager.from(this);
        int canAuth = biometricManager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG
                        | BiometricManager.Authenticators.BIOMETRIC_WEAK
        );

        if (canAuth == BiometricManager.BIOMETRIC_SUCCESS) {
            statusText.setText("Authenticate to confirm payment...");
            biometricPrompt.authenticate(promptInfo);
        } else if (canAuth == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED) {
            statusText.setText("No biometrics enrolled. Please enroll biometrics in device settings.");
            payButton.setEnabled(true);
        } else if (canAuth == BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE) {
            statusText.setText("No biometric hardware available on this device.");
            payButton.setEnabled(true);
        } else if (canAuth == BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE) {
            statusText.setText("Biometric hardware is currently unavailable.");
            payButton.setEnabled(true);
        } else {
            statusText.setText("Biometric authentication is not available.");
            payButton.setEnabled(true);
        }
    }
}
