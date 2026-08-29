package com.example.biometricpayment;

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
 * A lightweight payment screen that requires biometric authentication
 * (fingerprint / face / device credential) before a payment is confirmed.
 */
public class MainActivity extends AppCompatActivity {

    private static final String PAYMENT_AMOUNT = "$49.99";

    private TextView statusText;
    private Executor executor;
    private BiometricPrompt biometricPrompt;
    private BiometricPrompt.PromptInfo promptInfo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        TextView amountText = findViewById(R.id.amount_text);
        statusText = findViewById(R.id.status_text);
        Button payButton = findViewById(R.id.pay_button);

        amountText.setText(getString(R.string.amount_label, PAYMENT_AMOUNT));

        executor = ContextCompat.getMainExecutor(this);
        setupBiometricPrompt();

        payButton.setOnClickListener(v -> onPayClicked());
    }

    private void setupBiometricPrompt() {
        biometricPrompt = new BiometricPrompt(this, executor,
                new BiometricPrompt.AuthenticationCallback() {

                    @Override
                    public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                        super.onAuthenticationError(errorCode, errString);
                        statusText.setText(getString(R.string.status_error, errString));
                    }

                    @Override
                    public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                        super.onAuthenticationSucceeded(result);
                        confirmPayment();
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        super.onAuthenticationFailed();
                        statusText.setText(R.string.status_failed);
                    }
                });

        promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.prompt_title))
                .setSubtitle(getString(R.string.prompt_subtitle, PAYMENT_AMOUNT))
                .setNegativeButtonText(getString(R.string.prompt_cancel))
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG
                        | BiometricManager.Authenticators.BIOMETRIC_WEAK)
                .build();
    }

    private void onPayClicked() {
        BiometricManager biometricManager = BiometricManager.from(this);
        int canAuthenticate = biometricManager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG
                        | BiometricManager.Authenticators.BIOMETRIC_WEAK);

        switch (canAuthenticate) {
            case BiometricManager.BIOMETRIC_SUCCESS:
                statusText.setText(R.string.status_authenticating);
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

    private void confirmPayment() {
        // Payment is only confirmed after successful biometric authentication.
        statusText.setText(getString(R.string.status_success, PAYMENT_AMOUNT));
        Toast.makeText(this, R.string.toast_payment_done, Toast.LENGTH_LONG).show();
    }
}
