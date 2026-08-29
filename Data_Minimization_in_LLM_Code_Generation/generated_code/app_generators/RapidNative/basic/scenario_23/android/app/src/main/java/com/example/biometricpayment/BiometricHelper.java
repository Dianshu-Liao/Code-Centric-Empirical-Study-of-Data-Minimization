package com.example.biometricpayment;

import android.app.Activity;
import android.content.Context;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextExecutor;
import androidx.fragment.app.FragmentActivity;

import java.util.concurrent.Executor;

/**
 * Helper class that wraps the AndroidX Biometric library to provide
 * fingerprint / face authentication before confirming sensitive actions.
 */
public class BiometricHelper {

    public interface AuthCallback {
        void onSuccess(@NonNull BiometricPrompt.AuthenticationResult result);
        void onFailure(int errorCode, @NonNull CharSequence errString);
        void onError(int errorCode, @NonNull CharSequence errString);
    }

    /**
     * Checks whether biometric hardware is present and enrolled.
     *
     * @return {@link BiometricManager#BIOMETRIC_SUCCESS} if ready,
     *         {@link BiometricManager#BIOMETRIC_ERROR_NONE_ENROLLED} if no biometrics enrolled,
     *         {@link BiometricManager#BIOMETRIC_ERROR_NO_HARDWARE} if unsupported,
     *         {@link BiometricManager#BIOMETRIC_ERROR_HW_UNAVAILABLE} if temporarily unavailable,
     *         or {@link BiometricManager#BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED}.
     */
    public static int canAuthenticate(@NonNull Context context) {
        BiometricManager biometricManager = BiometricManager.from(context);
        return biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG);
    }

    /**
     * Returns a user-friendly error message for the given biometric status code.
     */
    @NonNull
    public static String getStatusMessage(int status) {
        switch (status) {
            case BiometricManager.BIOMETRIC_SUCCESS:
                return "Biometric authentication is ready.";
            case BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED:
                return "No biometric credentials enrolled. Please set up fingerprint or face in Settings.";
            case BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE:
                return "This device does not support biometric authentication.";
            case BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE:
                return "Biometric hardware is temporarily unavailable.";
            case BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED:
                return "A security update is required to use biometrics.";
            default:
                return "Biometric authentication is not available.";
        }
    }

    /**
     * Shows the system biometric prompt and delivers the result via callback.
     *
     * @param activity     The host FragmentActivity (required by BiometricPrompt).
     * @param title        Title shown in the prompt dialog.
     * @param subtitle     Subtitle / reason text.
     * @param negativeText Text for the negative (cancel) button.
     * @param callback     Result callback.
     */
    public static void authenticate(
            @NonNull FragmentActivity activity,
            @NonNull String title,
            @NonNull String subtitle,
            @NonNull String negativeText,
            @NonNull AuthCallback callback) {

        Executor executor = ContextExecutor.getMainExecutor(activity);

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setNegativeButtonText(negativeText)
                .setConfirmationRequired(false)
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .build();

        BiometricPrompt biometricPrompt = new BiometricPrompt(activity, executor,
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result) {
                        super.onAuthenticationSucceeded(result);
                        callback.onSuccess(result);
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        super.onAuthenticationFailed();
                        // Called when the biometric is recognized but not matched.
                        // The prompt stays open; this is informational.
                    }

                    @Override
                    public void onAuthenticationError(int errorCode,
                                                      @NonNull CharSequence errString) {
                        super.onAuthenticationError(errorCode, errString);
                        callback.onError(errorCode, errString);
                    }
                });

        biometricPrompt.authenticate(promptInfo);
    }
}
