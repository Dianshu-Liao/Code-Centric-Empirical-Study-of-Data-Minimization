package com.example;

import android.content.Context;
import android.os.CancellationSignal;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import java.util.concurrent.Executor;

/**
 * Encapsulates BiometricPrompt interactions following platform biometric guidelines.
 * Relying strictly on platform-mediated callbacks without handling raw biometric data.
 */
public class BiometricAuthHelper {

    private static final String TAG = "BiometricAuthHelper";

    public interface AuthCallback {
        void onSuccess(@NonNull BiometricPrompt.AuthenticationResult result);
        void onError(int errorCode, @NonNull CharSequence errString);
        void onFailed();
    }

    private final Context context;
    private CancellationSignal cancellationSignal;

    public BiometricAuthHelper(@NonNull Context context) {
        this.context = context.getApplicationContext();
    }

    /**
     * Checks whether strong biometric hardware is available and enrolled.
     */
    public boolean canAuthenticate() {
        BiometricManager biometricManager = BiometricManager.from(context);
        int canAuth = biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG);
        return canAuth == BiometricManager.BIOMETRIC_SUCCESS;
    }

    public int getBiometricStatus() {
        BiometricManager biometricManager = BiometricManager.from(context);
        return biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG);
    }

    /**
     * Launches platform BiometricPrompt bound to a CryptoObject.
     */
    public void authenticate(@NonNull FragmentActivity activity,
                             @NonNull BiometricPrompt.CryptoObject cryptoObject,
                             @NonNull AuthCallback callback) {

        Executor executor = ContextCompat.getMainExecutor(activity);

        BiometricPrompt biometricPrompt = new BiometricPrompt(activity, executor,
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                        super.onAuthenticationSucceeded(result);
                        logDebug("Biometric authentication succeeded");
                        callback.onSuccess(result);
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                        super.onAuthenticationError(errorCode, errString);
                        logDebug("Biometric authentication error [" + errorCode + "]: " + errString);
                        callback.onError(errorCode, errString);
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        super.onAuthenticationFailed();
                        logDebug("Biometric authentication failed");
                        callback.onFailed();
                    }
                });

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Biometric Sign-In")
                .setSubtitle("Authenticate using your fingerprint or face to access your account")
                .setNegativeButtonText("Cancel")
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .build();

        biometricPrompt.authenticate(promptInfo, cryptoObject);
    }

    /**
     * Cancels active biometric prompts when Activity pauses to prevent stale state.
     */
    public void cancelAuthentication() {
        if (cancellationSignal != null && !cancellationSignal.isCanceled()) {
            cancellationSignal.cancel();
            cancellationSignal = null;
            logDebug("Active biometric session canceled on lifecycle pause");
        }
    }

    private void logDebug(String message) {
        if (BuildConfig.DEBUG) {
            Log.d(TAG, message);
        }
    }
}
