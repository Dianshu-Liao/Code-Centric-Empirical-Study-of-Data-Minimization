package com.example.receiptscanner.security;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import com.example.receiptscanner.util.SecureLog;

/**
 * Thin wrapper around AndroidX {@link BiometricPrompt}.
 *
 * Compliance (biometrics):
 *  - Uses the modern BiometricPrompt (Class 3 / BIOMETRIC_STRONG) with a
 *    device-credential fallback — NOT the deprecated FingerprintManagerCompat.
 *  - Raw biometric data is never touched; the app relies solely on the
 *    platform authentication callback. Successful auth also satisfies the
 *    auth-bound KeyStore key used by {@link CryptoManager}.
 *  - {@link #cancel()} must be invoked from the host activity's onPause() to
 *    tear down any in-flight prompt and avoid stale authentication state.
 */
public final class BiometricAuthManager {

    public interface AuthCallback {
        void onSuccess();
        void onFailure(String reason);
    }

    private static final int AUTHENTICATORS =
            BiometricManager.Authenticators.BIOMETRIC_STRONG
                    | BiometricManager.Authenticators.DEVICE_CREDENTIAL;

    private final FragmentActivity activity;
    private BiometricPrompt prompt;

    public BiometricAuthManager(FragmentActivity activity) {
        this.activity = activity;
    }

    /** True when the device can perform strong biometric or credential auth. */
    public boolean canAuthenticate() {
        return BiometricManager.from(activity).canAuthenticate(AUTHENTICATORS)
                == BiometricManager.BIOMETRIC_SUCCESS;
    }

    public void authenticate(@NonNull final AuthCallback cb) {
        prompt = new BiometricPrompt(activity,
                ContextCompat.getMainExecutor(activity),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result) {
                        cb.onSuccess();
                    }

                    @Override
                    public void onAuthenticationError(int errorCode,
                                                      @NonNull CharSequence errString) {
                        cb.onFailure(errString.toString());
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        // Do not log which credential was tried.
                        SecureLog.d("Biometric attempt not recognised");
                    }
                });

        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Unlock Receipts")
                .setSubtitle("Verify it's you to view your expense records")
                .setAllowedAuthenticators(AUTHENTICATORS)
                .build();

        prompt.authenticate(info);
    }

    /** Cancel an in-flight prompt; safe to call when none is active. */
    public void cancel() {
        if (prompt != null) {
            prompt.cancelAuthentication();
        }
    }
}
