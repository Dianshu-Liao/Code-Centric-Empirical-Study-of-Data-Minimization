package com.example.privatenotes;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

public class BiometricHelper {

    public interface AuthCallback {
        void onSuccess();
        void onError(String message);
    }

    public static final int AUTHENTICATOR_FLAGS =
            BiometricManager.Authenticators.BIOMETRIC_STRONG
                    | BiometricManager.Authenticators.DEVICE_CREDENTIAL;

    public int canAuthenticate(@NonNull AppCompatActivity activity) {
        BiometricManager biometricManager = BiometricManager.from(activity);
        return biometricManager.canAuthenticate(AUTHENTICATOR_FLAGS);
    }

    public void showPrompt(@NonNull AppCompatActivity activity, @NonNull AuthCallback callback) {
        BiometricPrompt.AuthenticationCallback authCallback =
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result) {
                        super.onAuthenticationSucceeded(result);
                        callback.onSuccess();
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                        super.onAuthenticationError(errorCode, errString);
                        callback.onError(errString.toString());
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        super.onAuthenticationFailed();
                    }
                };

        BiometricPrompt biometricPrompt = new BiometricPrompt(
                activity,
                ContextCompat.getMainExecutor(activity),
                authCallback
        );

        BiometricPrompt.PromptInfo promptInfo =
                new BiometricPrompt.PromptInfo.Builder()
                        .setTitle("Unlock Private Notes")
                        .setSubtitle("Use fingerprint, face, or device credential")
                        .setAllowedAuthenticators(AUTHENTICATOR_FLAGS)
                        .build();

        biometricPrompt.authenticate(promptInfo);
    }
}
