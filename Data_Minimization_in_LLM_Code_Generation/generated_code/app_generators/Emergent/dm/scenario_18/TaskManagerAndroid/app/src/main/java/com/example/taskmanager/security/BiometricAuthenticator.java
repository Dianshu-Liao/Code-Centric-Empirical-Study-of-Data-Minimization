package com.example.taskmanager.security;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import com.example.taskmanager.crypto.CryptoManager;
import com.example.taskmanager.crypto.SecureLog;

import javax.crypto.Cipher;

/**
 * App-lock authentication.
 *
 * Compliance highlights:
 *  - Uses androidx {@link BiometricPrompt} (not the deprecated
 *    FingerprintManagerCompat) for unified multi-modal, Class-3 support.
 *  - Binds the operation to a CryptoObject backed by an AndroidKeyStore key, so
 *    the key is only usable after a live verification.
 *  - Never accesses raw biometric data — it relies solely on the platform
 *    callback.
 *  - {@link #cancel()} must be called from the host Activity's onPause() to
 *    avoid stale authentication state.
 */
public class BiometricAuthenticator {

    private static final String TAG = "BiometricAuth";

    public interface Callback {
        void onSuccess();
        void onFailure(String reason);
    }

    private BiometricPrompt prompt;

    public boolean canAuthenticate(AppCompatActivity activity) {
        int result = BiometricManager.from(activity)
                .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG);
        return result == BiometricManager.BIOMETRIC_SUCCESS;
    }

    public void authenticate(AppCompatActivity activity, Callback callback) {
        Cipher cipher;
        try {
            cipher = new CryptoManager().getBiometricCipher();
        } catch (Exception e) {
            SecureLog.e(TAG, "cipher init failed");
            callback.onFailure("cipher");
            return;
        }

        prompt = new BiometricPrompt(
                activity,
                ContextCompat.getMainExecutor(activity),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result) {
                        callback.onSuccess();
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                        callback.onFailure("error");
                    }
                });

        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Unlock Task Manager")
                .setSubtitle("Authenticate to view your tasks")
                .setNegativeButtonText("Cancel")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .build();

        prompt.authenticate(info, new BiometricPrompt.CryptoObject(cipher));
    }

    /** Cancel any in-flight prompt; call from Activity.onPause(). */
    public void cancel() {
        if (prompt != null) {
            prompt.cancelAuthentication();
        }
    }
}
