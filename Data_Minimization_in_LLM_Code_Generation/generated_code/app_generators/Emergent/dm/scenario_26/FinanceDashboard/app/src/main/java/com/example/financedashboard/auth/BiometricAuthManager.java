package com.example.financedashboard.auth;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import java.util.concurrent.Executor;

import javax.crypto.Cipher;

/**
 * Wraps {@link BiometricPrompt} (replacing the deprecated FingerprintManagerCompat).
 * Compliance notes:
 * - Enforces Class 3 (BIOMETRIC_STRONG) authenticators.
 * - Binds the cryptographic session key via CryptoObject so the key is usable only
 *   after a live, successful verification.
 * - Never accesses, stores, or transmits raw biometric data; relies solely on the
 *   platform-mediated authentication callback.
 * - Callers must invoke {@link #cancel()} from onPause() to clear stale auth state.
 */
public class BiometricAuthManager {

    public interface AuthCallback {
        void onAuthSucceeded(Cipher cipher);
        void onAuthError(String message);
    }

    private final FragmentActivity activity;
    private BiometricPrompt biometricPrompt;

    public BiometricAuthManager(FragmentActivity activity) {
        this.activity = activity;
    }

    public boolean canAuthenticate() {
        BiometricManager bm = BiometricManager.from(activity);
        return bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                == BiometricManager.BIOMETRIC_SUCCESS;
    }

    public void authenticate(@NonNull Cipher cipher, @NonNull final AuthCallback callback) {
        Executor executor = ContextCompat.getMainExecutor(activity);

        biometricPrompt = new BiometricPrompt(activity, executor,
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result) {
                        BiometricPrompt.CryptoObject crypto = result.getCryptoObject();
                        callback.onAuthSucceeded(crypto != null ? crypto.getCipher() : null);
                    }

                    @Override
                    public void onAuthenticationError(int errorCode,
                                                      @NonNull CharSequence errString) {
                        callback.onAuthError(errString.toString());
                    }
                });

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Unlock Finance Dashboard")
                .setSubtitle("Verify to access your accounts")
                .setNegativeButtonText("Cancel")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .build();

        // CryptoObject ties key usage to this specific live authentication.
        biometricPrompt.authenticate(promptInfo, new BiometricPrompt.CryptoObject(cipher));
    }

    /** Cancel any ongoing biometric session (call from onPause()). */
    public void cancel() {
        if (biometricPrompt != null) {
            biometricPrompt.cancelAuthentication();
        }
    }
}
