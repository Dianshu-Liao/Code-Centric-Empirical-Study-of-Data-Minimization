package com.example.financedashboard.security;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import java.util.concurrent.Executor;

import javax.crypto.Cipher;

public class BiometricAuthManager {

    public interface Callback {
        void onAuthenticated();

        void onError(String message);
    }

    private BiometricPrompt biometricPrompt;

    public void authenticateForSessionUnlock(@NonNull AppCompatActivity activity,
                                             @NonNull Cipher cipher,
                                             @NonNull Callback callback) {
        Executor executor = ContextCompat.getMainExecutor(activity);
        biometricPrompt = new BiometricPrompt(activity, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                callback.onAuthenticated();
            }

            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                callback.onError(errString.toString());
            }

            @Override
            public void onAuthenticationFailed() {
                callback.onError("Biometric authentication failed");
            }
        });

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Unlock session")
                .setSubtitle("Confirm your identity to access sensitive session data")
                .setAllowedAuthenticators(androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
                        | androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                .build();

        biometricPrompt.authenticate(promptInfo, new BiometricPrompt.CryptoObject(cipher));
    }

    public static boolean isBiometricReady(@NonNull Context context) {
        androidx.biometric.BiometricManager manager = androidx.biometric.BiometricManager.from(context);
        int result = manager.canAuthenticate(
                androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
                        | androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
        );
        return result == androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS;
    }

    public void cancel() {
        if (biometricPrompt != null) {
            biometricPrompt.cancelAuthentication();
        }
    }
}
