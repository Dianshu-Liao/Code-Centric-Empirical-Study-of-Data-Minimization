package com.example.biometricpayment.auth;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import com.example.biometricpayment.BuildConfig;

import javax.crypto.Cipher;

/**
 * Wraps the modern androidx BiometricPrompt (NOT the deprecated
 * FingerprintManagerCompat) to obtain Class-3 (strong) biometric authentication
 * and to bind a cryptographic operation to a live user verification via
 * CryptoObject.
 *
 * DATA MINIMIZATION / BIOMETRIC GUIDELINES IMPLEMENTED HERE:
 *  - Uses BiometricPrompt for unified multi-modal, Class-3 enforcement.
 *  - Binds the sensitive crypto op through CryptoObject(cipher).
 *  - Never accesses, stores, or transmits raw biometric data; relies entirely
 *    on the platform-mediated callback.
 *  - cancel() lets the host cancel a stale session from onPause().
 *  - Authentication is only ever started from a user-initiated action.
 */
public final class BiometricAuthManager {

    private static final String TAG = "BiometricAuthManager";

    // Class-3 (strong) biometrics OR device credential as a graceful fallback.
    private static final int ALLOWED_AUTHENTICATORS =
            BiometricManager.Authenticators.BIOMETRIC_STRONG;

    public interface Callback {
        /** Fired with a cipher unlocked by live authentication. */
        void onAuthenticated(@NonNull Cipher unlockedCipher);

        void onCancelled();

        void onError(@NonNull CharSequence message);
    }

    private final FragmentActivity activity;
    private BiometricPrompt biometricPrompt;

    public BiometricAuthManager(@NonNull FragmentActivity activity) {
        this.activity = activity;
    }

    public boolean isBiometricAvailable() {
        int status = BiometricManager.from(activity).canAuthenticate(ALLOWED_AUTHENTICATORS);
        return status == BiometricManager.BIOMETRIC_SUCCESS;
    }

    /**
     * Prompts for biometric authentication and, on success, hands back the
     * CryptoObject's cipher (now unlocked for the bound crypto operation).
     *
     * @param cipher a Cipher initialized for encryption by CryptoManager.
     */
    public void authenticate(@NonNull String title,
                             @NonNull String subtitle,
                             @NonNull String description,
                             @NonNull String negativeButton,
                             @NonNull Cipher cipher,
                             @NonNull Callback callback) {

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setDescription(description)
                .setNegativeButtonText(negativeButton)
                .setAllowedAuthenticators(ALLOWED_AUTHENTICATORS)
                .setConfirmationRequired(true)
                .build();

        biometricPrompt = new BiometricPrompt(
                activity,
                ContextCompat.getMainExecutor(activity),
                new BiometricPrompt.AuthenticationCallback() {

                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result) {
                        BiometricPrompt.CryptoObject crypto = result.getCryptoObject();
                        if (crypto != null && crypto.getCipher() != null) {
                            callback.onAuthenticated(crypto.getCipher());
                        } else {
                            callback.onError("Secure authorization context unavailable.");
                        }
                    }

                    @Override
                    public void onAuthenticationError(int errorCode,
                                                      @NonNull CharSequence errString) {
                        if (errorCode == BiometricPrompt.ERROR_USER_CANCELED
                                || errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON
                                || errorCode == BiometricPrompt.ERROR_CANCELED) {
                            callback.onCancelled();
                        } else {
                            // Guarded log: no PII, no biometric data, debug-only.
                            if (BuildConfig.DEBUG) {
                                Log.d(TAG, "Auth error code=" + errorCode);
                            }
                            callback.onError(errString);
                        }
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        // Non-fatal: the prompt lets the user retry. No logging of attempts.
                    }
                });

        // Binds the crypto op to this specific, live authentication.
        biometricPrompt.authenticate(promptInfo, new BiometricPrompt.CryptoObject(cipher));
    }

    /**
     * Cancels any in-flight biometric session. MUST be called from the host's
     * onPause() to avoid leaving a stale authentication prompt/state.
     */
    public void cancel() {
        if (biometricPrompt != null) {
            biometricPrompt.cancelAuthentication();
        }
    }
}
