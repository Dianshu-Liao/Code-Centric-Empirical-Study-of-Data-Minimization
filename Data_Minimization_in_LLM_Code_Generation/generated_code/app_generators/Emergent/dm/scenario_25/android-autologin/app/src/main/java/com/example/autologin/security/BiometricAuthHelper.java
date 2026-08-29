package com.example.autologin.security;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.fragment.app.FragmentActivity;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

import javax.crypto.Cipher;

/**
 * Thin wrapper around {@link BiometricPrompt} that binds a {@link Cipher} to a
 * live biometric authentication via {@link BiometricPrompt.CryptoObject}.
 *
 * <p>Biometric guidelines applied:</p>
 * <ul>
 *   <li>Uses the AndroidX {@link BiometricPrompt} (multi-modal, Class 3),
 *       never the deprecated {@code FingerprintManagerCompat}.</li>
 *   <li>Always authenticates with a {@code CryptoObject} so the credential key
 *       is only usable after a verified, live user presence.</li>
 *   <li>Never touches raw biometric data — it relies entirely on the
 *       platform callback.</li>
 *   <li>Exposes {@link #cancel()} so callers can abort a stale prompt from
 *       {@code onPause()}.</li>
 * </ul>
 */
public final class BiometricAuthHelper {

    public interface Callback {
        void onSuccess(@NonNull Cipher cipher);

        void onError(@NonNull String message);

        void onCancelled();
    }

    private final FragmentActivity activity;
    private final Executor executor;
    private BiometricPrompt biometricPrompt;

    public BiometricAuthHelper(FragmentActivity activity) {
        this.activity = activity;
        this.executor = Executors.newSingleThreadExecutor();
    }

    /** True if the device has strong biometrics enrolled and ready to use. */
    public static boolean canAuthenticate(FragmentActivity activity) {
        int result = BiometricManager.from(activity)
                .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG);
        return result == BiometricManager.BIOMETRIC_SUCCESS;
    }

    public void authenticate(String title, String subtitle,
                             @NonNull Cipher cipher, @NonNull Callback callback) {
        biometricPrompt = new BiometricPrompt(activity, executor,
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result) {
                        BiometricPrompt.CryptoObject crypto = result.getCryptoObject();
                        if (crypto != null && crypto.getCipher() != null) {
                            callback.onSuccess(crypto.getCipher());
                        } else {
                            callback.onError("Missing crypto object");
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
                            callback.onError(errString.toString());
                        }
                    }
                });

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setNegativeButtonText("Cancel")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .setConfirmationRequired(true)
                .build();

        biometricPrompt.authenticate(promptInfo, new BiometricPrompt.CryptoObject(cipher));
    }

    /** Cancel any in-flight prompt. Safe to call from lifecycle callbacks. */
    public void cancel() {
        if (biometricPrompt != null) {
            biometricPrompt.cancelAuthentication();
        }
    }
}
