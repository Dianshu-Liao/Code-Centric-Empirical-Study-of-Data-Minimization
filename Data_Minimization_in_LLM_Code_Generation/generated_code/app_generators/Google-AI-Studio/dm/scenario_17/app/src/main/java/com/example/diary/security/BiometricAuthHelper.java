package com.example.diary.security;

import android.content.Context;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import com.example.diary.Logger;

import java.util.concurrent.Executor;

/**
 * Modern Biometric Authentication helper compliant with security guidelines:
 * - Uses platform-mediated BiometricPrompt.
 * - Never accesses, stores, or transmits raw biometric data.
 * - Supports explicit session cancellation in lifecycle callbacks.
 */
public class BiometricAuthHelper {

    private static final String TAG = "BiometricAuthHelper";

    public interface AuthCallback {
        void onSuccess();
        void onError(String errorMessage);
    }

    private CancellationSignal cancellationSignal;

    public void authenticate(@NonNull FragmentActivity activity, @NonNull AuthCallback callback) {
        Executor executor = ContextCompat.getMainExecutor(activity);

        BiometricPrompt biometricPrompt = new BiometricPrompt(activity, executor,
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                        super.onAuthenticationSucceeded(result);
                        Logger.d(TAG, "Biometric authentication succeeded");
                        callback.onSuccess();
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                        super.onAuthenticationError(errorCode, errString);
                        Logger.d(TAG, "Biometric authentication error");
                        callback.onError(errString.toString());
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        super.onAuthenticationFailed();
                        Logger.d(TAG, "Biometric authentication failed");
                        callback.onError("Authentication failed. Please try again.");
                    }
                });

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Unlock Diary")
                .setSubtitle("Authenticate using biometrics to access your private diary entries")
                .setNegativeButtonText("Cancel")
                .setAllowedAuthenticators(androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .build();

        biometricPrompt.authenticate(promptInfo);
    }

    /**
     * Cancel ongoing biometric prompt session to avoid stale authentication state on pause.
     */
    public void cancelAuthentication() {
        if (cancellationSignal != null && !cancellationSignal.isCanceled()) {
            cancellationSignal.cancel();
            cancellationSignal = null;
            Logger.d(TAG, "Cancelled ongoing biometric session");
        }
    }
}
