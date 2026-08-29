package com.example.securelogin.auth;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import com.example.securelogin.util.SecureLog;
import com.example.securelogin.util.SecureLog.AuthFailureReason;

/**
 * Optional, strictly user-initiated biometric unlock.
 *
 * Biometric guidelines applied:
 *  - Uses {@link BiometricPrompt} (not the deprecated FingerprintManagerCompat)
 *    and requests Class 3 (strong) biometrics.
 *  - Raw biometric data is never accessed/stored; the app relies entirely on the
 *    platform callback.
 *  - The prompt is only shown in response to an explicit user action (a button
 *    tap) — never from launcher/lifecycle contexts.
 *  - The ongoing authentication is cancelled in the caller's onPause() via
 *    {@link #cancel()} to avoid stale authentication state.
 */
public final class BiometricAuthHelper {

    public interface Callback {
        void onSuccess();
        void onFailure();
    }

    private final FragmentActivity activity;
    private BiometricPrompt prompt;

    public BiometricAuthHelper(FragmentActivity activity) {
        this.activity = activity;
    }

    public boolean canAuthenticate() {
        int status = BiometricManager.from(activity)
                .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG);
        return status == BiometricManager.BIOMETRIC_SUCCESS;
    }

    /** Must be invoked only from a user-triggered callback (e.g. button onClick). */
    public void authenticate(@NonNull String title, @NonNull String subtitle,
                             @NonNull String cancelLabel, @NonNull Callback callback) {
        if (!canAuthenticate()) {
            SecureLog.authFailure(AuthFailureReason.BIOMETRIC_UNAVAILABLE);
            callback.onFailure();
            return;
        }

        prompt = new BiometricPrompt(activity,
                ContextCompat.getMainExecutor(activity),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result) {
                        callback.onSuccess();
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                        SecureLog.authFailure(AuthFailureReason.BIOMETRIC_REJECTED);
                        callback.onFailure();
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        SecureLog.authFailure(AuthFailureReason.BIOMETRIC_REJECTED);
                    }
                });

        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setNegativeButtonText(cancelLabel)
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .build();

        prompt.authenticate(info);
    }

    /** Cancels any in-flight prompt; call from onPause() to clear stale state. */
    public void cancel() {
        if (prompt != null) {
            prompt.cancelAuthentication();
        }
    }
}
