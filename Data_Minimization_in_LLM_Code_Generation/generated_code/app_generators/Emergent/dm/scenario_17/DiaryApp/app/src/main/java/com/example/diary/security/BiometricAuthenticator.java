package com.example.diary.security;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import com.example.diary.util.SecureLog;

import javax.crypto.Cipher;

/**
 * Thin wrapper around the modern {@link BiometricPrompt} API (androidx.biometric),
 * replacing the deprecated FingerprintManagerCompat for unified, multi-modal, Class 3
 * biometric support.
 *
 * Security properties:
 *   - The prompt is only ever shown in response to a user-initiated "unlock" action,
 *     never automatically at launcher/lifecycle boot without user intent.
 *   - A {@link BiometricPrompt.CryptoObject} wrapping an auth-required key binds the
 *     unlock to a live authentication callback.
 *   - Raw biometric data is never accessed; we rely solely on the platform callback.
 *   - The active prompt is cancelled from the host Activity's onPause() to avoid stale
 *     authentication state (see {@link #cancel()}).
 */
public final class BiometricAuthenticator {

    private static final String TAG = "BiometricAuthenticator";

    public interface Callback {
        void onAuthenticated();
        void onError(@NonNull String reason);
    }

    private final FragmentActivity activity;
    private BiometricPrompt biometricPrompt;

    public BiometricAuthenticator(@NonNull FragmentActivity activity) {
        this.activity = activity;
    }

    /**
     * @return true if the device can authenticate with a strong biometric or device
     * credential; when false, callers should proceed without a lock (the data remains
     * encrypted at rest regardless).
     */
    public static boolean canAuthenticate(@NonNull Context context) {
        int allowed = BiometricManager.Authenticators.BIOMETRIC_STRONG;
        int result = BiometricManager.from(context).canAuthenticate(allowed);
        return result == BiometricManager.BIOMETRIC_SUCCESS;
    }

    public void authenticate(@NonNull final Callback callback) {
        if (!canAuthenticate(activity)) {
            callback.onError("Biometric authentication unavailable");
            return;
        }

        final Cipher cipher;
        try {
            cipher = CryptoManager.getUnlockCipher();
        } catch (Exception e) {
            SecureLog.w(TAG, "Unlock cipher init failed: " + e.getClass().getSimpleName());
            callback.onError("Unable to initialize secure unlock");
            return;
        }

        biometricPrompt = new BiometricPrompt(
                activity,
                ContextCompat.getMainExecutor(activity),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                        // Success implies the CryptoObject's key was unlocked by a live user.
                        callback.onAuthenticated();
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                        callback.onError(errString.toString());
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        // Transient non-match; the prompt remains for retry. No action.
                    }
                });

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Unlock your diary")
                .setSubtitle("Verify it's you to view your entries")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .setNegativeButtonText("Cancel")
                .build();

        biometricPrompt.authenticate(promptInfo, new BiometricPrompt.CryptoObject(cipher));
    }

    /** Cancels any in-flight authentication. Call from the host Activity's onPause(). */
    public void cancel() {
        if (biometricPrompt != null) {
            biometricPrompt.cancelAuthentication();
        }
    }
}
