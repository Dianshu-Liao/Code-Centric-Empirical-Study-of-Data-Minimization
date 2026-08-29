package com.paymentapp.biometric;

import android.app.Activity;
import android.content.Context;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import java.util.concurrent.Executor;

import javax.crypto.Cipher;

/**
 * Helper for BiometricPrompt-based authentication.
 *
 * - Uses BiometricPrompt (not deprecated FingerprintManagerCompat).
 * - Binds cryptographic operations to biometric via CryptoObject,
 *   ensuring keys are only usable after live user verification.
 * - Enforces Class 3 (strong) biometric via
 *   setAllowedAuthenticators(BIOMETRIC_STRONG).
 * - Cancels ongoing sessions in onPause() to prevent stale state.
 * - No raw biometric data is ever accessed, stored, or transmitted.
 * - Permission USE_BIOMETRIC is only requested when the user taps "Pay".
 */
public final class BiometricHelper {

    private final FragmentActivity activity;
    private final Callback callback;
    private final CryptoManager cryptoManager;
    private BiometricPrompt biometricPrompt;

    public interface Callback {
        void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result);
        void onAuthenticationFailed();
        void onAuthenticationError(int errorCode, @NonNull CharSequence errString);
    }

    public BiometricHelper(@NonNull FragmentActivity activity, @NonNull Callback callback) {
        this.activity = activity;
        this.callback = callback;
        this.cryptoManager = CryptoManager.getInstance();
    }

    /**
     * Checks whether the device can authenticate with strong biometrics.
     * Must be called before showBiometricPrompt().
     */
    public boolean canAuthenticate() {
        BiometricManager biometricManager = BiometricManager.from(activity);
        int result = biometricManager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG);
        return result == BiometricManager.BIOMETRIC_SUCCESS;
    }

    /**
     * Displays the biometric prompt, bound to a CryptoObject for
     * cryptographic payment signing.
     */
    public void showBiometricPrompt(@NonNull String title,
                                    @NonNull String subtitle,
                                    @NonNull String negativeButtonText) {
        Cipher cipher = cryptoManager.getCipherForEncryption();
        if (cipher == null) {
            callback.onAuthenticationError(
                    BiometricPrompt.ERROR_HW_UNAVAILABLE,
                    "Unable to initialize secure hardware.");
            return;
        }

        BiometricPrompt.CryptoObject cryptoObject = new BiometricPrompt.CryptoObject(cipher);

        Executor executor = ContextCompat.getMainExecutor(activity);

        BiometricPrompt.AuthenticationCallback authCallback =
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result) {
                        super.onAuthenticationSucceeded(result);
                        callback.onAuthenticationSucceeded(result);
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        super.onAuthenticationFailed();
                        callback.onAuthenticationFailed();
                    }

                    @Override
                    public void onAuthenticationError(int errorCode,
                                                      @NonNull CharSequence errString) {
                        super.onAuthenticationError(errorCode, errString);
                        callback.onAuthenticationError(errorCode, errString);
                    }
                };

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setNegativeButtonText(negativeButtonText)
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .setConfirmationRequired(false)
                .build();

        biometricPrompt = new BiometricPrompt(activity, executor, authCallback);
        biometricPrompt.authenticate(promptInfo, cryptoObject);
    }

    /**
     * Cancels the in-progress biometric prompt.
     * Must be called from onPause() to prevent stale authentication state.
     */
    public void cancelAuthentication() {
        if (biometricPrompt != null) {
            biometricPrompt.cancelAuthentication();
        }
    }
}
