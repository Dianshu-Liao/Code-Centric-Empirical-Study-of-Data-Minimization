package com.securelogin;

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
 * Handles biometric authentication using BiometricPrompt (AndroidX).
 *
 * Data minimization compliance:
 * - Uses BiometricPrompt (not deprecated FingerprintManagerCompat).
 * - Binds crypto operations to biometric via CryptoObject.
 * - Never accesses, stores, or transmits raw biometric data.
 * - Cancels ongoing sessions in lifecycle callbacks.
 * - Requires Class 3 biometric strength when available.
 */
public class BiometricHelper {

    private static final String TAG = "BiometricHelper";

    private BiometricPrompt biometricPrompt;
    private final FragmentActivity activity;
    private final BiometricCallback callback;
    private boolean isAuthenticating = false;

    /**
     * Callback interface for biometric authentication results.
     */
    public interface BiometricCallback {
        void onBiometricSuccess();
        void onBiometricError(String errorMessage);
        void onBiometricFailed();
    }

    public BiometricHelper(FragmentActivity activity, BiometricCallback callback) {
        this.activity = activity;
        this.callback = callback;
    }

    /**
     * Checks whether biometric authentication is available on this device.
     *
     * @return true if the device has biometric hardware and enrolled biometrics.
     */
    public static boolean isBiometricAvailable(Context context) {
        BiometricManager biometricManager = BiometricManager.from(context);
        int result = biometricManager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG);
        return result == BiometricManager.BIOMETRIC_SUCCESS;
    }

    /**
     * Creates and shows the BiometricPrompt.
     * The prompt is shown only in response to a user-initiated action (button press).
     *
     * @param title       Prompt title shown to the user.
     * @param subtitle    Prompt subtitle.
     * @param cipher      Cipher bound to biometric authentication via CryptoObject,
     *                    or null if no crypto binding is needed.
     */
    public void authenticate(@NonNull String title,
                             @NonNull String subtitle,
                             Cipher cipher) {
        if (isAuthenticating) {
            if (BuildConfig.ENABLE_DEBUG_LOGGING && Log.isLoggable(TAG, Log.DEBUG)) {
                Log.d(TAG, "Authentication already in progress, ignoring duplicate request");
            }
            return;
        }

        Executor executor = ContextCompat.getMainExecutor(activity);

        BiometricPrompt.PromptInfo.Builder promptBuilder = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setNegativeButtonText("Cancel");

        // Require strong biometric (Class 3) on API 30+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            promptBuilder.setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG);
        }

        BiometricPrompt.PromptInfo promptInfo = promptBuilder.build();

        BiometricPrompt.AuthenticationCallback authCallback =
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result) {
                        super.onAuthenticationSucceeded(result);
                        isAuthenticating = false;
                        if (BuildConfig.ENABLE_DEBUG_LOGGING && Log.isLoggable(TAG, Log.DEBUG)) {
                            Log.d(TAG, "Biometric authentication succeeded");
                        }
                        callback.onBiometricSuccess();
                    }

                    @Override
                    public void onAuthenticationError(int errorCode,
                                                      @NonNull CharSequence errString) {
                        super.onAuthenticationError(errorCode, errString);
                        isAuthenticating = false;
                        if (BuildConfig.ENABLE_DEBUG_LOGGING && Log.isLoggable(TAG, Log.ERROR)) {
                            Log.e(TAG, "Biometric error [" + errorCode + "]: " + errString);
                        }
                        callback.onBiometricError(errString.toString());
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        super.onAuthenticationFailed();
                        if (BuildConfig.ENABLE_DEBUG_LOGGING && Log.isLoggable(TAG, Log.DEBUG)) {
                            Log.d(TAG, "Biometric authentication failed (non-fatal)");
                        }
                        callback.onBiometricFailed();
                    }
                };

        biometricPrompt = new BiometricPrompt(activity, executor, authCallback);

        isAuthenticating = true;

        if (cipher != null) {
            // Bind biometric to crypto operation — key only usable after live user verification
            biometricPrompt.authenticate(promptInfo,
                    new BiometricPrompt.CryptoObject(cipher));
        } else {
            biometricPrompt.authenticate(promptInfo);
        }
    }

    /**
     * Cancels any ongoing biometric authentication.
     * MUST be called from onPause() to prevent stale authentication state.
     */
    public void cancelAuthentication() {
        if (biometricPrompt != null && isAuthenticating) {
            biometricPrompt.cancelAuthentication();
            isAuthenticating = false;
            if (BuildConfig.ENABLE_DEBUG_LOGGING && Log.isLoggable(TAG, Log.DEBUG)) {
                Log.d(TAG, "Biometric authentication cancelled");
            }
        }
    }

    public boolean isAuthenticating() {
        return isAuthenticating;
    }
}
