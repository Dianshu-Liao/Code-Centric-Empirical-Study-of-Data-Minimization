package com.example.biometricauth;

import android.app.Activity;
import android.content.Context;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import java.util.concurrent.Executor;

import javax.crypto.Cipher;

/**
 * BiometricAuthHelper encapsulates BiometricPrompt usage with CryptoObject binding.
 * Uses androidx.biometric (not deprecated FingerprintManagerCompat) for
 * unified multi-modal support and Class 3 biometric enforcement.
 */
public class BiometricAuthHelper {

    private static final String TAG = "BiometricAuthHelper";

    private final FragmentActivity activity;
    private final CryptoHelper cryptoHelper;
    private BiometricPrompt biometricPrompt;
    private AuthCallback callback;

    /**
     * Callback interface for biometric authentication results.
     */
    public interface AuthCallback {
        void onAuthenticationSuccess();
        void onAuthenticationError(int errorCode, @NonNull CharSequence errString);
        void onAuthenticationFailed();
    }

    public BiometricAuthHelper(FragmentActivity activity) {
        this.activity = activity;
        this.cryptoHelper = new CryptoHelper();
    }

    /**
     * Checks whether biometric authentication can be performed on this device.
     *
     * @param context Application context.
     * @return BiometricManager result code.
     */
    public static int canAuthenticate(Context context) {
        BiometricManager biometricManager = BiometricManager.from(context);
        return biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG);
    }

    /**
     * Displays the biometric prompt to the user.
     * The prompt is bound to a CryptoObject so the key is only usable
     * after live user verification.
     *
     * @param title    Prompt title.
     * @param subtitle Prompt subtitle.
     * @param callback Result callback.
     */
    public void authenticate(
            @NonNull String title,
            @NonNull String subtitle,
            @NonNull AuthCallback callback) {

        this.callback = callback;

        final Cipher cipher = cryptoHelper.getEncryptCipher();
        if (cipher == null) {
            callback.onAuthenticationError(
                    BiometricPrompt.ERROR_HW_UNAVAILABLE,
                    "Unable to initialize cryptographic cipher");
            return;
        }

        final Executor executor = ContextCompat.getMainExecutor(activity);

        final BiometricPrompt.AuthenticationCallback authCallback =
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result) {
                        super.onAuthenticationSucceeded(result);
                        // Use result.getCryptoObject() to access the verified cipher
                        // No raw biometric data is ever accessed, stored, or transmitted
                        if (callback != null) {
                            callback.onAuthenticationSuccess();
                        }
                    }

                    @Override
                    public void onAuthenticationError(
                            int errorCode, @NonNull CharSequence errString) {
                        super.onAuthenticationError(errorCode, errString);
                        if (BuildConfig.DEBUG_LOG) {
                            Log.w(TAG, "Authentication error: " + errorCode);
                        }
                        if (callback != null) {
                            callback.onAuthenticationError(errorCode, errString);
                        }
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        super.onAuthenticationFailed();
                        if (callback != null) {
                            callback.onAuthenticationFailed();
                        }
                    }
                };

        final BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setNegativeButtonText("Cancel")
                // Strong biometric only — Class 3
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .build();

        biometricPrompt = new BiometricPrompt(activity, executor, authCallback);
        biometricPrompt.authenticate(promptInfo, new BiometricPrompt.CryptoObject(cipher));
    }

    /**
     * Cancels the ongoing biometric prompt.
     * Must be called in onPause() to prevent stale authentication state.
     */
    public void cancel() {
        if (biometricPrompt != null) {
            biometricPrompt.cancelAuthentication();
            biometricPrompt = null;
        }
    }

    /**
     * Checks whether a biometric-bound key is enrolled in the keystore.
     */
    public boolean isKeyAvailable() {
        return cryptoHelper.isKeyAvailable();
    }

    /**
     * Deletes the biometric-bound key. Call on logout or credential reset.
     */
    public void deleteKey() {
        cryptoHelper.deleteKey();
    }
}
