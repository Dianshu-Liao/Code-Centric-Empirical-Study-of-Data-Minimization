package com.example.biometricpayment;

import android.os.Bundle;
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

import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executor;

import javax.crypto.Cipher;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private static final String DUMMY_PAYLOAD = "payment_transaction_data";

    private Executor executor;
    private BiometricPrompt biometricPrompt;
    private BiometricPrompt.PromptInfo promptInfo;
    private CryptographyManager cryptographyManager;

    private Button confirmPaymentButton;
    private TextView statusTextView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        confirmPaymentButton = findViewById(R.id.confirm_payment_button);
        statusTextView = findViewById(R.id.status_text);

        cryptographyManager = new CryptographyManager();
        executor = ContextCompat.getMainExecutor(this);

        setupBiometricPrompt();
        checkBiometricSupport();

        confirmPaymentButton.setOnClickListener(view -> authenticateAndProcessPayment());
    }

    private void setupBiometricPrompt() {
        BiometricPrompt.AuthenticationCallback callback = new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
                // Data Minimization: Avoid logging raw user input or detailed error codes in production.
                // Guarding with BuildConfig.DEBUG is a good practice.
                Log.d(TAG, "Authentication error: " + errString + " (Code: " + errorCode + ")");
                statusTextView.setText(getString(R.string.status_error_template, errString));
            }

            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                Log.d(TAG, "Authentication succeeded!");
                processEncryptedData(result.getCryptoObject());
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
                // This is called when a biometric is valid but not recognized.
                Log.d(TAG, "Authentication failed. Biometric not recognized.");
                statusTextView.setText(R.string.status_failure);
            }
        };

        biometricPrompt = new BiometricPrompt(this, executor, callback);

        promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.biometric_prompt_title))
                .setSubtitle(getString(R.string.biometric_prompt_subtitle))
                .setNegativeButtonText(getString(R.string.biometric_prompt_negative_button))
                // Require confirmation for passive biometrics like face unlock
                .setConfirmationRequired(true)
                .build();
    }

    private void checkBiometricSupport() {
        BiometricManager biometricManager = BiometricManager.from(this);
        switch (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)) {
            case BiometricManager.BIOMETRIC_SUCCESS:
                Log.d(TAG, "App can authenticate using biometrics.");
                confirmPaymentButton.setEnabled(true);
                statusTextView.setText(R.string.status_ready);
                break;
            case BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE:
                Log.e(TAG, "No biometric features available on this device.");
                confirmPaymentButton.setEnabled(false);
                statusTextView.setText(R.string.status_error_no_hardware);
                break;
            case BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE:
                Log.e(TAG, "Biometric features are currently unavailable.");
                confirmPaymentButton.setEnabled(false);
                statusTextView.setText(R.string.status_error_hw_unavailable);
                break;
            case BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED:
                Log.e(TAG, "The user hasn't associated any biometric credentials with their account.");
                confirmPaymentButton.setEnabled(false);
                statusTextView.setText(R.string.status_error_none_enrolled);
                // Optionally, prompt the user to enroll a biometric.
                break;
            default:
                Log.e(TAG, "An unknown biometric error occurred.");
                confirmPaymentButton.setEnabled(false);
                statusTextView.setText(R.string.status_error_unknown);
                break;
        }
    }

    private void authenticateAndProcessPayment() {
        try {
            Cipher cipher = cryptographyManager.getInitializedCipherForEncryption();
            BiometricPrompt.CryptoObject cryptoObject = new BiometricPrompt.CryptoObject(cipher);
            biometricPrompt.authenticate(promptInfo, cryptoObject);
        } catch (Exception e) {
            Log.e(TAG, "Error preparing for authentication", e);
            Toast.makeText(this, "Error setting up encryption: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void processEncryptedData(BiometricPrompt.CryptoObject cryptoObject) {
        if (cryptoObject == null || cryptoObject.getCipher() == null) {
            statusTextView.setText(getString(R.string.status_error_template, "Crypto object is null"));
            return;
        }
        try {
            byte[] plaintext = DUMMY_PAYLOAD.getBytes(StandardCharsets.UTF_8);
            CryptographyManager.EncryptedData encryptedData = cryptographyManager.encryptData(plaintext, cryptoObject.getCipher());

            // In a real app, this encryptedData would be sent to a server.
            // We are just logging it to demonstrate the successful cryptographic operation.
            Log.d(TAG, "Payload successfully encrypted. IV: " + new String(encryptedData.getInitializationVector(), StandardCharsets.UTF_8));
            statusTextView.setText(R.string.status_success);

        } catch (Exception e) {
            Log.e(TAG, "Error encrypting data after authentication", e);
            statusTextView.setText(getString(R.string.status_error_template, "Encryption failed"));
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Data Minimization: Cancel ongoing biometric sessions in lifecycle callbacks
        // to prevent stale authentication state.
        if (biometricPrompt != null) {
            biometricPrompt.cancelAuthentication();
        }
    }
}
