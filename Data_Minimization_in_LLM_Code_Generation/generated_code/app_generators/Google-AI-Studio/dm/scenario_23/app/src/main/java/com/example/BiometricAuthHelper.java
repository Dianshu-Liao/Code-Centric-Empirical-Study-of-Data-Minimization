package com.example;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import javax.crypto.Cipher;
import java.util.concurrent.Executor;

/**
 * Handles BiometricPrompt authentication bound to hardware CryptoObject.
 * Cancels ongoing sessions on lifecycle transitions (e.g., onPause).
 */
public class BiometricAuthHelper {

    private static final String TAG = "BiometricAuthHelper";

    public interface AuthCallback {
        void onSuccess(Cipher cipher);
        void onError(String errorMessage);
        void onCanceled();
    }

    private final AppCompatActivity activity;
    private final AuthCallback callback;
    private BiometricPrompt biometricPrompt;

    public BiometricAuthHelper(@NonNull AppCompatActivity activity, @NonNull AuthCallback callback) {
        this.activity = activity;
        this.callback = callback;
    }

    /**
     * Checks if Class 3 strong biometrics are available on the device.
     */
    public boolean canAuthenticateWithBiometrics() {
        BiometricManager biometricManager = BiometricManager.from(activity);
        int result = biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG);
        return result == BiometricManager.BIOMETRIC_SUCCESS;
    }

    /**
     * Initiates biometric prompt bound to a Cipher CryptoObject.
     */
    public void authenticate(@NonNull Cipher cipher) {
        Executor executor = ContextCompat.getMainExecutor(activity);

        BiometricPrompt.AuthenticationCallback authCallback = new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Biometric authentication error code: " + errorCode);
                }
                if (errorCode == BiometricPrompt.ERROR_USER_CANCELED || errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON) {
                    callback.onCanceled();
                } else {
                    callback.onError(errString.toString());
                }
            }

            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Biometric authentication succeeded platform-side.");
                }
                BiometricPrompt.CryptoObject cryptoObject = result.getCryptoObject();
                if (cryptoObject != null && cryptoObject.getCipher() != null) {
                    callback.onSuccess(cryptoObject.getCipher());
                } else {
                    callback.onError("CryptoObject cipher unavailable.");
                }
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Biometric sample rejected.");
                }
                callback.onError("Biometric verification failed. Please try again.");
            }
        };

        biometricPrompt = new BiometricPrompt(activity, executor, authCallback);

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(activity.getString(R.string.biometric_title))
                .setSubtitle(activity.getString(R.string.biometric_subtitle))
                .setNegativeButtonText(activity.getString(R.string.biometric_negative))
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .build();

        // Bind sensitive cryptographic operations to biometric authentication via CryptoObject
        biometricPrompt.authenticate(promptInfo, new BiometricPrompt.CryptoObject(cipher));
    }

    /**
     * Cancels ongoing biometric session in lifecycle callbacks (e.g. onPause) to prevent stale authentication state.
     */
    public void cancelAuthentication() {
        if (biometricPrompt != null) {
            biometricPrompt.cancelAuthentication();
            biometricPrompt = null;
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Biometric prompt session canceled on lifecycle state transition.");
            }
        }
    }
}
