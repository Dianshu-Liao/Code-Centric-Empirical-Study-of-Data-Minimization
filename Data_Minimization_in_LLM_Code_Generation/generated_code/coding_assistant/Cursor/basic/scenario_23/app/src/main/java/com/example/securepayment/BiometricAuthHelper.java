package com.example.securepayment;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

public class BiometricAuthHelper {

    public interface AuthCallback {
        void onSuccess();
        void onError(String message);
    }

    public static final int AUTHENTICATORS =
            BiometricManager.Authenticators.BIOMETRIC_STRONG
                    | BiometricManager.Authenticators.DEVICE_CREDENTIAL;

    public int canAuthenticate(@NonNull AppCompatActivity activity) {
        return BiometricManager.from(activity).canAuthenticate(AUTHENTICATORS);
    }

    public void authenticateForPayment(
            @NonNull AppCompatActivity activity,
            @NonNull AuthCallback callback
    ) {
        BiometricPrompt.AuthenticationCallback promptCallback =
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result
                    ) {
                        super.onAuthenticationSucceeded(result);
                        callback.onSuccess();
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                        super.onAuthenticationError(errorCode, errString);
                        callback.onError(errString.toString());
                    }
                };

        BiometricPrompt prompt = new BiometricPrompt(
                activity,
                ContextCompat.getMainExecutor(activity),
                promptCallback
        );

        BiometricPrompt.PromptInfo promptInfo =
                new BiometricPrompt.PromptInfo.Builder()
                        .setTitle("Confirm Payment")
                        .setSubtitle("Verify your identity to authorize this payment")
                        .setAllowedAuthenticators(AUTHENTICATORS)
                        .build();

        prompt.authenticate(promptInfo);
    }
}
