package com.example.biometricauth.auth;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.fragment.app.FragmentActivity;

import java.util.concurrent.Executor;

import javax.crypto.Cipher;

/**
 * Thin wrapper around {@link BiometricPrompt}.
 *
 * Compliance choices:
 * <ul>
 *   <li>Uses {@link BiometricPrompt} (not the deprecated {@code FingerprintManagerCompat})
 *       and enforces {@code BIOMETRIC_STRONG} (Class 3).</li>
 *   <li>Sensitive crypto is bound to authentication via a {@link BiometricPrompt.CryptoObject};
 *       the unlocked {@link Cipher} is only returned on a successful, live verification.</li>
 *   <li>Raw biometric data is never accessed, stored or transmitted; the app relies solely
 *       on the platform authentication callback.</li>
 *   <li>{@link #cancel()} lets the caller drop an in-flight prompt from lifecycle callbacks
 *       (e.g. {@code onPause()}) to avoid stale authentication state.</li>
 * </ul>
 */
public final class BiometricAuthManager {

    public static final int AUTHENTICATORS = BiometricManager.Authenticators.BIOMETRIC_STRONG;

    public interface Callback {
        /** @param cipher the authenticated cipher, ready for a single crypto operation */
        void onSuccess(@NonNull Cipher cipher);

        void onError(int errorCode, @NonNull CharSequence errorMessage);

        void onFailed();
    }

    private final FragmentActivity activity;
    private BiometricPrompt biometricPrompt;

    public BiometricAuthManager(FragmentActivity activity) {
        this.activity = activity;
    }

    public boolean canAuthenticate() {
        int result = BiometricManager.from(activity).canAuthenticate(AUTHENTICATORS);
        return result == BiometricManager.BIOMETRIC_SUCCESS;
    }

    public int authenticationStatus() {
        return BiometricManager.from(activity).canAuthenticate(AUTHENTICATORS);
    }

    /**
     * Launches the prompt in response to an explicit user action. The prompt is bound to
     * {@code cipher} through a {@link BiometricPrompt.CryptoObject}.
     */
    public void authenticate(@NonNull String title,
                             @NonNull String subtitle,
                             @NonNull String negativeButton,
                             @NonNull Cipher cipher,
                             @NonNull final Callback callback) {
        Executor executor = androidx.core.content.ContextCompat.getMainExecutor(activity);

        biometricPrompt = new BiometricPrompt(activity, executor,
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result) {
                        BiometricPrompt.CryptoObject crypto = result.getCryptoObject();
                        if (crypto != null && crypto.getCipher() != null) {
                            callback.onSuccess(crypto.getCipher());
                        } else {
                            callback.onFailed();
                        }
                    }

                    @Override
                    public void onAuthenticationError(
                            int errorCode, @NonNull CharSequence errString) {
                        callback.onError(errorCode, errString);
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        callback.onFailed();
                    }
                });

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setNegativeButtonText(negativeButton)
                .setAllowedAuthenticators(AUTHENTICATORS)
                .setConfirmationRequired(true)
                .build();

        biometricPrompt.authenticate(promptInfo, new BiometricPrompt.CryptoObject(cipher));
    }

    /** Cancels an in-flight authentication. Safe to call when nothing is pending. */
    public void cancel() {
        if (biometricPrompt != null) {
            biometricPrompt.cancelAuthentication();
        }
    }
}
