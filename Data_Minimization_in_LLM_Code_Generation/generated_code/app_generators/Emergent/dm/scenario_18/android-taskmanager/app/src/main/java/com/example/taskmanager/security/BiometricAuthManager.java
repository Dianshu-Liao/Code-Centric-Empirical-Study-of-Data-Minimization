package com.example.taskmanager.security;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import javax.crypto.Cipher;

/**
 * Thin wrapper over androidx {@link BiometricPrompt} (the recommended, unified
 * API — NOT the deprecated {@code FingerprintManagerCompat}).
 *
 * Enforces Class 3 (BIOMETRIC_STRONG) and binds the sensitive cryptographic
 * operation to a live authentication via {@link BiometricPrompt.CryptoObject}.
 * Raw biometric data is never accessed; only the platform callback is used.
 * The active prompt is cancellable so callers can dismiss it in {@code onPause}.
 */
public final class BiometricAuthManager {

    public interface Callback {
        void onAuthenticated(@NonNull Cipher authorizedCipher);
        void onError(@NonNull CharSequence message, boolean permanent);
    }

    private final AppCompatActivity activity;
    private BiometricPrompt prompt;

    public BiometricAuthManager(AppCompatActivity activity) {
        this.activity = activity;
    }

    public static boolean canAuthenticate(AppCompatActivity activity) {
        int result = BiometricManager.from(activity)
                .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG);
        return result == BiometricManager.BIOMETRIC_SUCCESS;
    }

    public static boolean noneEnrolled(AppCompatActivity activity) {
        return BiometricManager.from(activity)
                .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED;
    }

    /**
     * Launches the prompt bound to {@code cipher}. Must be invoked from a
     * user-initiated action (e.g. an "Unlock" button), never from a lifecycle
     * callback, to comply with the no-implicit-request policy.
     */
    public void authenticate(String title, String subtitle, @NonNull Cipher cipher,
                             @NonNull Callback cb) {
        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .setNegativeButtonText("Cancel")
                .setConfirmationRequired(true)
                .build();

        prompt = new BiometricPrompt(activity,
                ContextCompat.getMainExecutor(activity),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result) {
                        BiometricPrompt.CryptoObject co = result.getCryptoObject();
                        if (co != null && co.getCipher() != null) {
                            cb.onAuthenticated(co.getCipher());
                        } else {
                            cb.onError("Authentication returned no crypto object", false);
                        }
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                        boolean permanent =
                                errorCode == BiometricPrompt.ERROR_NO_BIOMETRICS
                                        || errorCode == BiometricPrompt.ERROR_HW_NOT_PRESENT
                                        || errorCode == BiometricPrompt.ERROR_HW_UNAVAILABLE;
                        cb.onError(errString, permanent);
                    }
                });

        prompt.authenticate(info, new BiometricPrompt.CryptoObject(cipher));
    }

    /** Cancels any in-flight prompt. Call from {@code onPause()}. */
    public void cancel() {
        if (prompt != null) {
            prompt.cancelAuthentication();
        }
    }
}
