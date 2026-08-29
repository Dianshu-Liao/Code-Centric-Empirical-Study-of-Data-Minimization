package com.example;

import android.content.Context;
import android.os.CancellationSignal;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import java.util.concurrent.Executor;

/**
 * Encapsulates BiometricPrompt interactions:
 * - Uses BiometricPrompt for Class 3 biometric enforcement.
 * - Binds live verification to CryptoObject.
 * - Manages lifecycle cancellation via CancellationSignal on pause.
 * - Never stores or accesses raw biometric data.
 */
public class BiometricAuthHelper {

    private static final String TAG = "BiometricAuthHelper";

    public interface AuthCallback {
        void onSuccess(@NonNull BiometricPrompt.AuthenticationResult result);
        void onError(int errorCode, @NonNull String errorMessage);
        void onFailed();
    }

    private final FragmentActivity activity;
    private CancellationSignal cancellationSignal;
    private BiometricPrompt biometricPrompt;

    public BiometricAuthHelper(@NonNull FragmentActivity activity) {
        this.activity = activity;
    }

    /**
     * Checks if biometric hardware and enrolled credentials are available.
     */
    public boolean canAuthenticate() {
        BiometricManager biometricManager = BiometricManager.from(activity);
        int canAuthenticate = biometricManager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG);
        return canAuthenticate == BiometricManager.BIOMETRIC_SUCCESS;
    }

    /**
     * Returns descriptive status if biometric setup is missing or unavailable.
     */
    public String getBiometricAvailabilityStatus() {
        BiometricManager biometricManager = BiometricManager.from(activity);
        int status = biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG);
        switch (status) {
            case BiometricManager.BIOMETRIC_SUCCESS:
                return "Biometric hardware is ready";
            case BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE:
                return "No biometric features available on this device";
            case BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE:
                return "Biometric hardware is currently unavailable";
            case BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED:
                return "No biometric credentials enrolled in device settings";
            default:
                return "Biometric authentication status unknown";
        }
    }

    /**
     * Prompts the user for biometric authentication bound to the provided CryptoObject.
     */
    public void authenticate(@NonNull BiometricPrompt.CryptoObject cryptoObject,
                             @NonNull String title,
                             @NonNull String subtitle,
                             @NonNull AuthCallback callback) {

        Executor executor = ContextCompat.getMainExecutor(activity);

        biometricPrompt = new BiometricPrompt(activity, executor,
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result) {
                        super.onAuthenticationSucceeded(result);
                        cancellationSignal = null;
                        callback.onSuccess(result);
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                        super.onAuthenticationError(errorCode, errString);
                        cancellationSignal = null;
                        callback.onError(errorCode, errString.toString());
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        super.onAuthenticationFailed();
                        callback.onFailed();
                    }
                });

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setNegativeButtonText("Cancel")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .build();

        cancellationSignal = new CancellationSignal();
        biometricPrompt.authenticate(promptInfo, cryptoObject);
    }

    /**
     * Cancels active biometric authentication sessions to prevent stale state on lifecycle events (e.g., onPause).
     */
    public void cancelAuthentication() {
        if (cancellationSignal != null && !cancellationSignal.isCanceled()) {
            cancellationSignal.cancel();
            cancellationSignal = null;
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Active biometric prompt session cancelled due to lifecycle change");
            }
        }
    }
}
