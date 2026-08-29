package com.example.biometriclogin;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import java.util.concurrent.Executor;

public class BiometricAuthManager {

    public interface AuthResultCallback {
        void onAuthSuccess();

        void onAuthError(@NonNull String message);
    }

    private static final int AUTHENTICATORS = BiometricManager.Authenticators.BIOMETRIC_STRONG;

    private final AppCompatActivity activity;
    private final Context context;

    public BiometricAuthManager(@NonNull AppCompatActivity activity) {
        this.activity = activity;
        this.context = activity.getApplicationContext();
    }

    public boolean isBiometricAvailable() {
        BiometricManager biometricManager = BiometricManager.from(context);
        int result = biometricManager.canAuthenticate(AUTHENTICATORS);
        return result == BiometricManager.BIOMETRIC_SUCCESS;
    }

    @NonNull
    public String getAvailabilityMessage() {
        BiometricManager biometricManager = BiometricManager.from(context);
        int result = biometricManager.canAuthenticate(AUTHENTICATORS);
        switch (result) {
            case BiometricManager.BIOMETRIC_SUCCESS:
                return "Biometric authentication is available.";
            case BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE:
                return "No biometric hardware found on this device.";
            case BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE:
                return "Biometric hardware is currently unavailable.";
            case BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED:
                return "No biometric credential enrolled on this device.";
            default:
                return "Biometric authentication is not available.";
        }
    }

    public void authenticate(@NonNull final AuthResultCallback callback) {
        if (!isBiometricAvailable()) {
            callback.onAuthError(getAvailabilityMessage());
            return;
        }

        Executor executor = ContextCompat.getMainExecutor(activity);
        BiometricPrompt.AuthenticationCallback promptCallback = new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
                callback.onAuthError(errString.toString());
            }

            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                callback.onAuthSuccess();
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
                callback.onAuthError("Biometric not recognized. Try again.");
            }
        };

        BiometricPrompt biometricPrompt = new BiometricPrompt(activity, executor, promptCallback);
        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Sign in")
                .setSubtitle("Authenticate with your biometric credential")
                .setDescription("Use fingerprint or face unlock to continue.")
                .setNegativeButtonText("Cancel")
                .setAllowedAuthenticators(AUTHENTICATORS)
                .build();

        biometricPrompt.authenticate(promptInfo);
    }
}
