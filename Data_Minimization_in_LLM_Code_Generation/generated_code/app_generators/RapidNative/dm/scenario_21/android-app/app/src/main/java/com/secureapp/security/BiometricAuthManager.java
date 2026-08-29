package com.secureapp.security;

import android.app.Activity;
import android.os.CancellationSignal;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import com.secureapp.util.Logger;

import java.security.GeneralSecurityException;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.NoSuchProviderException;
import java.util.concurrent.Executor;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;

/**
 * Biometric authentication manager using BiometricPrompt (Class 3 biometrics).
 *
 * Binds cryptographic operations to live user verification via CryptoObject.
 * Never accesses, stores, or transmits raw biometric data.
 * Cancels ongoing sessions in lifecycle callbacks.
 */
public class BiometricAuthManager {

    private static final String BIOMETRIC_KEY_ALIAS = "session_biometric_key";

    private final FragmentActivity activity;
    private final Executor mainExecutor;
    private BiometricPrompt biometricPrompt;
    private CancellationSignal cancellationSignal;

    public BiometricAuthManager(FragmentActivity activity) {
        this.activity = activity;
        this.mainExecutor = ContextCompat.getMainExecutor(activity);
    }

    /**
     * Authenticate the user with biometrics and, on success, run a
     * cryptographic operation that proves a live finger/face was present.
     *
     * @param title       Dialog title
     * @param subtitle    Dialog subtitle
     * @param negativeText Text for the negative button
     * @param callback    Called on success with the decrypted session secret
     */
    public void authenticate(
            String title,
            String subtitle,
            String negativeText,
            BiometricCallback callback) {

        Cipher cipher;
        try {
            SecretKey key = CryptoHelper.getOrCreateKey(BIOMETRIC_KEY_ALIAS);
            cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key);
        } catch (Exception e) {
            Logger.error("Failed to initialise biometric cipher", e);
            callback.onError("Biometric setup failed");
            return;
        }

        BiometricPrompt.CryptoObject cryptoObject = new BiometricPrompt.CryptoObject(cipher);

        BiometricPrompt.AuthenticationCallback authCallback =
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result) {
                        super.onAuthenticationSucceeded(result);
                        Logger.debug("Biometric authentication succeeded");

                        // The cipher inside the CryptoObject is now usable —
                        // proving live user presence.
                        BiometricPrompt.CryptoObject resultCrypto =
                                result.getCryptoObject();
                        if (resultCrypto != null && resultCrypto.getCipher() != null) {
                            callback.onSuccess(resultCrypto.getCipher());
                        } else {
                            callback.onError("CryptoObject missing after auth");
                        }
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        super.onAuthenticationFailed();
                        Logger.debug("Biometric authentication failed");
                        callback.onFailed();
                    }

                    @Override
                    public void onAuthenticationError(int errorCode,
                                                      @NonNull CharSequence errString) {
                        super.onAuthenticationError(errorCode, errString);
                        Logger.warn("Biometric error: " + errString);
                        callback.onError(errString.toString());
                    }
                };

        biometricPrompt = new BiometricPrompt(activity, mainExecutor, authCallback);

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setNegativeButtonText(negativeText)
                .setConfirmationRequired(false)
                .build();

        cancellationSignal = new CancellationSignal();
        biometricPrompt.authenticate(promptInfo, cryptoObject, cancellationSignal);
    }

    /**
     * Cancel any in-flight biometric prompt.
     * MUST be called from onPause() / onStop() to prevent stale auth state.
     */
    public void cancel() {
        if (cancellationSignal != null) {
            if (!cancellationSignal.isCanceled()) {
                cancellationSignal.cancel();
            }
            cancellationSignal = null;
        }
        biometricPrompt = null;
    }

    /**
     * Remove the biometric-bound key (on logout or credential reset).
     */
    public void invalidateKey() {
        try {
            CryptoHelper.deleteKey(BIOMETRIC_KEY_ALIAS);
            Logger.debug("Biometric key invalidated");
        } catch (Exception e) {
            Logger.error("Failed to delete biometric key", e);
        }
    }

    // --- Callback interface ---

    public interface BiometricCallback {
        void onSuccess(Cipher validatedCipher);
        void onFailed();
        void onError(String message);
    }
}
