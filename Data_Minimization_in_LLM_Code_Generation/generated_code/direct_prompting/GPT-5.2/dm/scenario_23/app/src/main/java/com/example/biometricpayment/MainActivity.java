package com.example.biometricpayment;

import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.concurrent.Executor;

import javax.crypto.Cipher;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "BiometricPayment";
    private static final long AUTH_WINDOW_MS = 30_000L;

    private TextView statusText;
    private Button payButton;

    private Executor executor;
    private BiometricPrompt biometricPrompt;
    private BiometricPrompt.PromptInfo promptInfo;

    private long lastAuthUptimeMs = 0L;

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
                setStatus("Authentication error: " + errString);
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
                setStatus("Authentication failed. Try again.");
            }

            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);

                Cipher cipher = result.getCryptoObject() != null ? result.getCryptoObject().getCipher() : null;
                if (cipher == null) {
                    setStatus("Authentication succeeded, but no CryptoObject was provided.");
                    return;
                }

                // Data minimization: do not store payment details; only confirm action in-memory.
                // Bind confirmation to biometric-gated key usage by performing a small encryption.
                try {
                    byte[] payload = ("confirm_payment@" + System.currentTimeMillis()).getBytes(StandardCharsets.UTF_8);
                    byte[] ciphertext = cipher.doFinal(payload);

                    // We do not persist ciphertext/IV; this is only a proof of key usability post-auth.
                    if (BuildConfig.DEBUG) {
                        Log.d(TAG, "Encrypted confirmation bytes: " + ciphertext.length);
                    }

                    lastAuthUptimeMs = SystemClock.uptimeMillis();
                    setStatus("Payment confirmed.");
                    payButton.setEnabled(true);
                } catch (GeneralSecurityException e) {
                    setStatus("Payment confirmation failed (crypto error).");
                    if (BuildConfig.DEBUG) {
                        Log.e(TAG, "Crypto error", e);
                    }
                }
            }
        });

        promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Confirm payment")
                .setSubtitle("Authenticate to confirm this payment")
                .setAllowedAuthenticators(
                        androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
                                | androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
                .build();

        payButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // User-initiated action only; no auth on launch.
                startPaymentFlow();
            }
        });

        updateUiForAvailability();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Cancel any ongoing biometric session to avoid stale auth state.
        biometricPrompt.cancelAuthentication();
    }

    private void startPaymentFlow() {
        // Require fresh auth for each confirmation (time-bounded).
        if (isAuthStillFresh()) {
            setStatus("Payment already confirmed recently.");
            return;
        }

        int canAuth = BiometricManager.from(this).canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG
                        | BiometricManager.Authenticators.DEVICE_CREDENTIAL
        );

        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            setStatus(mapBiometricStatus(canAuth));
            return;
        }

        try {
            Cipher cipher = CryptoUtils.createCipherForEncryption();
            BiometricPrompt.CryptoObject cryptoObject = new BiometricPrompt.CryptoObject(cipher);

            setStatus("Waiting for authentication...");
            payButton.setEnabled(false);
            biometricPrompt.authenticate(promptInfo, cryptoObject);
        } catch (GeneralSecurityException e) {
            setStatus("Unable to start authentication (crypto init error).");
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Cipher init error", e);
            }
        }
    }

    private boolean isAuthStillFresh() {
        if (lastAuthUptimeMs == 0L) return false;
        return (SystemClock.uptimeMillis() - lastAuthUptimeMs) <= AUTH_WINDOW_MS;
    }

    private void updateUiForAvailability() {
        int canAuth = BiometricManager.from(this).canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG
                        | BiometricManager.Authenticators.DEVICE_CREDENTIAL
        );
        if (canAuth == BiometricManager.BIOMETRIC_SUCCESS) {
            setStatus("Ready to confirm payment.");
            payButton.setEnabled(true);
        } else {
            setStatus(mapBiometricStatus(canAuth));
            payButton.setEnabled(false);
        }
    }

    private String mapBiometricStatus(int status) {
        switch (status) {
            case BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED:
                return "No biometrics or device credential enrolled. Enroll to use this feature.";
            case BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE:
                return "No biometric hardware available on this device.";
            case BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE:
                return "Biometric hardware is currently unavailable.";
            case BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED:
                return "Security update required to use biometrics.";
            case BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED:
                return "Biometric authentication is unsupported on this device.";
            case BiometricManager.BIOMETRIC_STATUS_UNKNOWN:
            default:
                return "Biometric status unknown.";
        }
    }

    private void setStatus(String msg) {
        statusText.setText(msg);
    }
}
