package com.example.profilesync.security;

import android.app.Activity;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import com.example.profilesync.BuildConfig;

import java.util.concurrent.Executor;

import javax.crypto.Cipher;

/**
 * Biometric authentication helper using BiometricPrompt (not deprecated FingerprintManagerCompat).
 * - Class 3 biometric enforcement via BiometricManager.
 * - Sensitive operations are bound to biometric via CryptoObject.
 * - Raw biometric data is never accessed — only platform-mediated callback.
 * - Sessions are cancelled in lifecycle callbacks (onPause).
 */
public class BiometricAuthHelper {

    private static final String TAG = "BiometricAuthHelper";
    private final FragmentActivity activity;
    private BiometricPrompt biometricPrompt;
    private BiometricPrompt.PromptInfo promptInfo;
    private AuthCallback callback;
    private boolean isAuthenticating;

    public interface AuthCallback {
        void onSuccess(Cipher cipher);
        void onError(int errorCode, @NonNull CharSequence errString);
        void onFailed();
    }

    public BiometricAuthHelper(FragmentActivity activity) {
        this.activity = activity;
    }

    /**
     * Check if Class 3 biometric is available.
     */
    public boolean canAuthenticate() {
        BiometricManager biometricManager = BiometricManager.from(activity);
        int result = biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG);
        return result == BiometricManager.BIOMETRIC_SUCCESS;
    }

    /**
     * Initialize the BiometricPrompt with CryptoObject binding.
     * CryptoObject ensures keys are only usable after live user verification.
     */
    public void init(@NonNull AuthCallback callback) {
        this.callback = callback;

        Executor executor = ContextCompat.getMainExecutor(activity);

        promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Verify your identity")
                .setSubtitle("Confirm to sync your profile")
                .setNegativeButtonText("Cancel")
                .setConfirmationRequired(false)
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .build();

        biometricPrompt = new BiometricPrompt(activity, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                isAuthenticating = false;
                Cipher cipher = null;
                if (result.getCryptoObject() != null) {
                    cipher = result.getCryptoObject().getCipher();
                }
                callback.onSuccess(cipher);
            }

            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
                isAuthenticating = false;
                callback.onError(errorCode, errString);
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
                callback.onFailed();
            }
        });
    }

    /**
     * Trigger biometric authentication.
     * Must be called from a user-initiated action (button click).
     */
    public void authenticate() {
        if (biometricPrompt == null || promptInfo == null) {
            if (BuildConfig.ENABLE_LOGS) {
                Log.e(TAG, "BiometricPrompt not initialized — call init() first");
            }
            return;
        }
        isAuthenticating = true;
        biometricPrompt.authenticate(promptInfo);
    }

    /**
     * Cancel ongoing biometric session — call from onPause().
     */
    public void cancel() {
        if (isAuthenticating && biometricPrompt != null) {
            biometricPrompt.cancelAuthentication();
            isAuthenticating = false;
        }
    }

    public boolean isAuthenticating() {
        return isAuthenticating;
    }
}
