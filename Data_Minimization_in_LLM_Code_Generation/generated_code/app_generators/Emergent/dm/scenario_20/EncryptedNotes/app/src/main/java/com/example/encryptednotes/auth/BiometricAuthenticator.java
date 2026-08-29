package com.example.encryptednotes.auth;

import android.os.Build;

import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import java.util.concurrent.Executor;

import javax.crypto.Cipher;

/**
 * Thin wrapper around androidx {@link BiometricPrompt}.
 *
 * Compliance highlights:
 * <ul>
 *   <li>Uses {@code BiometricPrompt} (NOT the deprecated
 *       {@code FingerprintManagerCompat}) with STRONG (Class 3) authenticators.</li>
 *   <li>Binds the crypto key unlock to a {@link BiometricPrompt.CryptoObject}
 *       so the key is only usable after a live user verification.</li>
 *   <li>Never touches raw biometric data — it relies entirely on the platform
 *       callback.</li>
 *   <li>{@link #cancel()} lets the host cancel a pending session from
 *       lifecycle callbacks (e.g. onPause) to avoid stale auth state.</li>
 * </ul>
 */
public final class BiometricAuthenticator {

    public interface Callback {
        void onSuccess();
        void onFailure(CharSequence reason, boolean permanent);
    }

    private static final int STRONG = BiometricManager.Authenticators.BIOMETRIC_STRONG;

    private final FragmentActivity activity;
    private BiometricPrompt prompt;

    public BiometricAuthenticator(FragmentActivity activity) {
        this.activity = activity;
    }

    /** @return true if a strong biometric can currently be used. */
    public static boolean canAuthenticate(FragmentActivity activity) {
        return BiometricManager.from(activity).canAuthenticate(STRONG)
                == BiometricManager.BIOMETRIC_SUCCESS;
    }

    public void authenticate(Cipher unlockCipher, final Callback callback) {
        Executor executor = ContextCompat.getMainExecutor(activity);

        prompt = new BiometricPrompt(activity, executor,
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            BiometricPrompt.AuthenticationResult result) {
                        callback.onSuccess();
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, CharSequence errString) {
                        boolean permanent =
                                errorCode == BiometricPrompt.ERROR_NO_BIOMETRICS
                                || errorCode == BiometricPrompt.ERROR_HW_NOT_PRESENT
                                || errorCode == BiometricPrompt.ERROR_HW_UNAVAILABLE
                                || errorCode == BiometricPrompt.ERROR_LOCKOUT_PERMANENT;
                        callback.onFailure(errString, permanent);
                    }
                });

        BiometricPrompt.PromptInfo.Builder info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Unlock your notes")
                .setSubtitle("Verify to decrypt and edit private notes")
                .setAllowedAuthenticators(STRONG);

        // A negative/cancel button is required for STRONG-only prompts.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            info.setNegativeButtonText("Cancel");
        } else {
            info.setNegativeButtonText("Cancel");
        }

        prompt.authenticate(info.build(), new BiometricPrompt.CryptoObject(unlockCipher));
    }

    /** Cancels any in-flight authentication; safe to call from onPause(). */
    public void cancel() {
        if (prompt != null) {
            prompt.cancelAuthentication();
        }
    }
}
