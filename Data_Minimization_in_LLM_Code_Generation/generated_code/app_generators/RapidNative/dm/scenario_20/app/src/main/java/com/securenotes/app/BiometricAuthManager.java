package com.securenotes.app;

import android.app.Activity;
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
 * Wraps {@link BiometricPrompt} for biometric-bound cryptographic operations.
 *
 * - Uses BiometricPrompt (Class 3 biometric enforcement on API 29+).
 * - Binds decryption to biometric via {@link BiometricPrompt.CryptoObject}.
 * - Cancels prompts on lifecycle pause to prevent stale auth state.
 * - Never accesses raw biometric data — relies solely on the platform callback.
 */
public final class BiometricAuthManager {

    private static final String TAG = "BiometricAuthManager";

    private final FragmentActivity activity;
    private BiometricPrompt currentPrompt;
    private volatile boolean promptActive = false;

    public BiometricAuthManager(FragmentActivity activity) {
        this.activity = activity;
    }

    /**
     * Checks whether the device can authenticate with strong biometrics.
     */
    public boolean canAuthenticate() {
        BiometricManager manager = BiometricManager.from(activity);
        int result = manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG);
        return result == BiometricManager.BIOMETRIC_SUCCESS;
    }

    /**
     * Shows the biometric prompt bound to a decryption {@link Cipher}.
     * The cipher is only usable after successful biometric verification.
     *
     * @param cipher   the cipher initialised for decryption (bound to the biometric-authenticated key).
     * @param callback receives the decrypted cipher after successful authentication.
     */
    public void authenticateForDecryption(
            @NonNull Cipher cipher,
            @NonNull BiometricCallback callback) {

        if (!canAuthenticate()) {
            callback.onError("Biometric authentication is not available on this device.");
            return;
        }

        Executor executor = ContextCompat.getMainExecutor(activity);

        BiometricPrompt.AuthenticationCallback authCallback =
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(
                            @NonNull BiometricPrompt.AuthenticationResult result) {
                        promptActive = false;
                        if (BuildConfig.DEBUG) {
                            Log.d(TAG, "Biometric authentication succeeded");
                        }
                        // The cipher is now usable
                        Cipher authenticatedCipher =
                                result.getCryptoObject() != null
                                        ? result.getCryptoObject().getCipher()
                                        : cipher;
                        callback.onAuthenticated(authenticatedCipher);
                    }

                    @Override
                    public void onAuthenticationError(int errorCode,
                                                      @NonNull CharSequence errString) {
                        promptActive = false;
                        if (BuildConfig.DEBUG) {
                            Log.d(TAG, "Biometric error [" + errorCode + "]: " + errString);
                        }
                        callback.onError(errString.toString());
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        if (BuildConfig.DEBUG) {
                            Log.d(TAG, "Biometric attempt failed — not recognised");
                        }
                        // Android plays a "not recognised" haptic — no need to notify the app
                    }
                };

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Unlock Secure Notes")
                .setSubtitle("Confirm your identity to decrypt your notes")
                .setNegativeButtonText("Cancel")
                // Class 3 biometrics only
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .build();

        currentPrompt = new BiometricPrompt(activity, executor, authCallback);
        promptActive = true;
        currentPrompt.authenticate(promptInfo, new BiometricPrompt.CryptoObject(cipher));
    }

    /**
     * Cancels an in-flight biometric prompt.
     * Call from {@link Activity#onPause()} to prevent stale authentication state.
     */
    public void cancelPrompt() {
        if (currentPrompt != null && promptActive) {
            currentPrompt.cancelAuthenticationRequest();
            promptActive = false;
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Biometric prompt cancelled (lifecycle pause)");
            }
        }
    }

    /**
     * Callback for biometric authentication results.
     */
    public interface BiometricCallback {
        void onAuthenticated(@NonNull Cipher authenticatedCipher);
        void onError(@NonNull String errorMessage);
    }
}
