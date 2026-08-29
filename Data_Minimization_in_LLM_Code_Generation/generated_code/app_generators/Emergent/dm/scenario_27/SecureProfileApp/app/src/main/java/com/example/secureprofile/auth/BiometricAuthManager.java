package com.example.secureprofile.auth;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import java.util.concurrent.Executor;

import javax.crypto.Cipher;

/**
 * Wraps BiometricPrompt (Class 3 / strong biometrics) and binds crypto operations
 * to live user verification via a CryptoObject.
 *
 *  - Uses BiometricPrompt, not the deprecated FingerprintManagerCompat.
 *  - Never touches raw biometric data; relies on the platform callback only.
 *  - cancel() is called from the host Activity's onPause() to drop stale sessions.
 */
public final class BiometricAuthManager {

    public interface Callback {
        void onSuccess(Cipher cipher);

        void onError(CharSequence message);
    }

    private final FragmentActivity activity;
    private BiometricPrompt biometricPrompt;

    public BiometricAuthManager(FragmentActivity activity) {
        this.activity = activity;
    }

    /** Returns true if a strong biometric is available and enrolled. */
    public boolean canAuthenticate() {
        int result = BiometricManager.from(activity)
                .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG);
        return result == BiometricManager.BIOMETRIC_SUCCESS;
    }

    public void authenticate(Cipher cipher, String title, String subtitle, final Callback callback) {
        Executor executor = ContextCompat.getMainExecutor(activity);

        biometricPrompt = new BiometricPrompt(activity, executor,
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result) {
                        BiometricPrompt.CryptoObject cryptoObject = result.getCryptoObject();
                        callback.onSuccess(cryptoObject != null ? cryptoObject.getCipher() : null);
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                        callback.onError(errString);
                    }
                });

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setConfirmationRequired(true)
                // CryptoObject requires a strong (Class 3) authenticator.
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .setNegativeButtonText("Cancel")
                .build();

        // Binding the Cipher ensures the key is only usable after verification.
        biometricPrompt.authenticate(promptInfo, new BiometricPrompt.CryptoObject(cipher));
    }

    /** Cancels an in-flight prompt to avoid stale authentication state. */
    public void cancel() {
        if (biometricPrompt != null) {
            biometricPrompt.cancelAuthentication();
        }
    }
}
