package com.example;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import java.util.concurrent.Executor;
import javax.crypto.Cipher;

/**
 * Handles biometric authentication using BiometricPrompt with Class 3 enforcement.
 * Binds sensitive cryptographic operations via CryptoObject and cancels active sessions in lifecycle callbacks.
 */
public class BiometricAuthHelper {

    private static final String TAG = "BiometricAuthHelper";

    public interface BiometricCallback {
        void onSuccess(BiometricPrompt.CryptoObject cryptoObject);
        void onError(String errorMessage);
        void onFailed();
    }

    private final FragmentActivity activity;
    private BiometricPrompt biometricPrompt;

    public BiometricAuthHelper(FragmentActivity activity) {
        this.activity = activity;
    }

    /**
     * Checks if Class 3 biometric authentication is available on device.
     */
    public boolean canAuthenticate() {
        BiometricManager biometricManager = BiometricManager.from(activity);
        int result = biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG);
        return result == BiometricManager.BIOMETRIC_SUCCESS;
    }

    /**
     * Prompts user for biometric verification bound to a Cipher CryptoObject.
     */
    public void authenticateWithCrypto(Cipher cipher, final BiometricCallback callback) {
        Executor executor = ContextCompat.getMainExecutor(activity);

        biometricPrompt = new BiometricPrompt(activity, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
                AppLogger.w(TAG, "Biometric authentication error: " + errString);
                callback.onError(errString.toString());
            }

            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                AppLogger.i(TAG, "Biometric authentication succeeded");
                callback.onSuccess(result.getCryptoObject());
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
                AppLogger.w(TAG, "Biometric authentication failed");
                callback.onFailed();
            }
        });

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Authenticate to Access Vault")
                .setSubtitle("Confirm your identity using Class 3 biometrics")
                .setNegativeButtonText("Cancel")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .build();

        if (cipher != null) {
            biometricPrompt.authenticate(promptInfo, new BiometricPrompt.CryptoObject(cipher));
        } else {
            biometricPrompt.authenticate(promptInfo);
        }
    }

    /**
     * Cancels active biometric prompts when activity pauses to prevent stale authentication state.
     */
    public void cancelAuthentication() {
        if (biometricPrompt != null) {
            biometricPrompt.cancelAuthentication();
            biometricPrompt = null;
            AppLogger.i(TAG, "Ongoing biometric authentication session cancelled");
        }
    }
}
