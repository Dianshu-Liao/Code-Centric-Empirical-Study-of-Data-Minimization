package com.example.profilesync.security;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import javax.crypto.Cipher;

/**
 * Thin wrapper over {@link BiometricPrompt} that authenticates the user and hands back an
 * authenticated {@link Cipher} (via CryptoObject) for a single sensitive crypto operation.
 *
 * Compliance highlights:
 *  - Uses {@link BiometricPrompt} (not the deprecated FingerprintManagerCompat).
 *  - Enforces Class 3 / {@code BIOMETRIC_STRONG}, which is required for CryptoObject-bound keys.
 *  - Binds the crypto operation to a live authentication via CryptoObject.
 *  - Never touches raw biometric data; relies entirely on the platform callback.
 *  - {@link #cancel()} lets the host Activity tear down a stale session in onPause().
 */
public final class BiometricAuthenticator {

    private static final int AUTHENTICATORS = BiometricManager.Authenticators.BIOMETRIC_STRONG;

    public interface Callback {
        void onSuccess(@NonNull Cipher cipher);

        void onFailure(@NonNull CharSequence reason);
    }

    private BiometricPrompt prompt;

    /** @return true if strong (Class 3) biometrics can be used right now. */
    public boolean canAuthenticate(@NonNull FragmentActivity activity) {
        BiometricManager manager = BiometricManager.from(activity);
        return manager.canAuthenticate(AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS;
    }

    public void authenticate(@NonNull FragmentActivity activity,
                             @NonNull Cipher cipher,
                             @NonNull String title,
                             @NonNull String subtitle,
                             @NonNull String negativeButton,
                             @NonNull final Callback callback) {

        prompt = new BiometricPrompt(
                activity,
                ContextCompat.getMainExecutor(activity),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result) {
                        BiometricPrompt.CryptoObject crypto = result.getCryptoObject();
                        if (crypto != null && crypto.getCipher() != null) {
                            callback.onSuccess(crypto.getCipher());
                        } else {
                            callback.onFailure("Authentication produced no crypto object");
                        }
                    }

                    @Override
                    public void onAuthenticationError(int errorCode,
                                                      @NonNull CharSequence errString) {
                        callback.onFailure(errString);
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        // Non-terminal: user can retry within the same prompt. No action needed.
                    }
                });

        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setAllowedAuthenticators(AUTHENTICATORS)
                .setNegativeButtonText(negativeButton)
                .setConfirmationRequired(true)
                .build();

        prompt.authenticate(info, new BiometricPrompt.CryptoObject(cipher));
    }

    /** Cancels any in-flight prompt; call from the host Activity's onPause(). */
    public void cancel() {
        if (prompt != null) {
            prompt.cancelAuthentication();
            prompt = null;
        }
    }
}
