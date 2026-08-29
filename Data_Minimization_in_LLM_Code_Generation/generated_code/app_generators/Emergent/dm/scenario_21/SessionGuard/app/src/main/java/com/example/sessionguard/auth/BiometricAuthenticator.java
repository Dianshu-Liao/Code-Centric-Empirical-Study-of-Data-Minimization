package com.example.sessionguard.auth;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import java.util.concurrent.Executor;

import javax.crypto.Cipher;

/**
 * Thin wrapper around {@link BiometricPrompt}.
 *
 * Compliance:
 *  - Uses {@link BiometricPrompt} (Class 3 / {@code BIOMETRIC_STRONG}) instead of the
 *    deprecated FingerprintManager.
 *  - Binds the crypto operation to live verification via {@link BiometricPrompt.CryptoObject};
 *    the authorized {@link Cipher} is returned only after successful authentication.
 *  - Raw biometric data is never accessed, stored, or transmitted — only the platform
 *    callback result is used.
 *  - {@link #cancel()} is invoked from lifecycle callbacks to drop stale auth state.
 */
public final class BiometricAuthenticator {

    public interface Callback {
        void onSuccess(@NonNull Cipher authorizedCipher);
        void onError(@NonNull String message);
        void onCancelled();
    }

    private final FragmentActivity activity;
    private BiometricPrompt prompt;

    public BiometricAuthenticator(FragmentActivity activity) {
        this.activity = activity;
    }

    public static boolean canAuthenticate(FragmentActivity activity) {
        int result = BiometricManager.from(activity)
                .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG);
        return result == BiometricManager.BIOMETRIC_SUCCESS;
    }

    public void authenticate(@NonNull String title,
                             @NonNull Cipher cipher,
                             @NonNull final Callback callback) {
        Executor executor = ContextCompat.getMainExecutor(activity);

        prompt = new BiometricPrompt(activity, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                BiometricPrompt.CryptoObject crypto = result.getCryptoObject();
                if (crypto != null && crypto.getCipher() != null) {
                    callback.onSuccess(crypto.getCipher());
                } else {
                    callback.onError("Authorized cipher unavailable");
                }
            }

            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                if (errorCode == BiometricPrompt.ERROR_USER_CANCELED
                        || errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON
                        || errorCode == BiometricPrompt.ERROR_CANCELED) {
                    callback.onCancelled();
                } else {
                    callback.onError(errString.toString());
                }
            }
        });

        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle("Verify to access your session secret")
                .setNegativeButtonText("Cancel")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .setConfirmationRequired(true)
                .build();

        // CryptoObject binding: the cipher becomes usable only after this succeeds.
        prompt.authenticate(info, new BiometricPrompt.CryptoObject(cipher));
    }

    /** Cancel any in-flight prompt to prevent stale authentication state (call from onPause). */
    public void cancel() {
        if (prompt != null) {
            prompt.cancelAuthentication();
        }
    }
}
