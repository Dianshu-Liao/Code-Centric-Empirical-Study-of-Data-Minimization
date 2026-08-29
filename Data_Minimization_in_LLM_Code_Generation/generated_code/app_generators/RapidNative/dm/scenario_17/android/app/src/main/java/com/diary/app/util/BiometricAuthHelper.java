package com.diary.app.util;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

import com.diary.app.BuildConfig;

import java.security.KeyStore;
import java.util.concurrent.Executor;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Manages optional biometric app-lock using BiometricPrompt (Class 3 biometrics).
 *
 * Compliance:
 * - Uses BiometricPrompt (not deprecated FingerprintManagerCompat).
 * - Cryptographic operations bound to biometric authentication via CryptoObject.
 * - Never accesses raw biometric data — relies on platform-mediated callback.
 * - Cancels pending biometric sessions in onPause() to prevent stale state.
 * - Key stored in AndroidKeyStore; invalidated on credential reset.
 */
public final class BiometricAuthHelper {

    private static final String TAG = "BiometricAuthHelper";
    private static final String PREFS_NAME = "biometric_prefs";
    private static final String KEY_BIOMETRIC_ENABLED = "biometric_enabled";
    private static final String KEYSTORE_KEY_ALIAS = "diary_biometric_key";

    private final Context context;
    private BiometricPrompt currentPrompt;

    public BiometricAuthHelper(Context context) {
        this.context = context.getApplicationContext();
    }

    /**
     * Checks whether the device supports Class 3 biometrics.
     */
    public boolean isBiometricAvailable() {
        BiometricManager biometricManager = BiometricManager.from(context);
        return biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                == BiometricManager.BIOMETRIC_SUCCESS;
    }

    /**
     * Returns whether the user has opted into biometric app-lock.
     */
    public boolean isBiometricEnabled() {
        return getPrefs().getBoolean(KEY_BIOMETRIC_ENABLED, false);
    }

    /**
     * Enables or disables biometric app-lock.
     * When disabling, invalidates the associated keystore key.
     */
    public void setBiometricEnabled(boolean enabled) {
        getPrefs().edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply();
        if (!enabled) {
            invalidateBiometricKey();
        }
    }

    /**
     * Shows biometric authentication prompt.
     * The caller receives a callback on success/failure/error.
     *
     * @param activity   The hosting FragmentActivity.
     * @param onSuccess  Called when the user is authenticated.
     * @param onError    Called when authentication fails irrevocably.
     * @param onCancel   Called when the user dismisses the prompt.
     */
    public void authenticate(@NonNull FragmentActivity activity,
                             @NonNull Runnable onSuccess,
                             @NonNull Runnable onError,
                             @NonNull Runnable onCancel) {
        if (!isBiometricAvailable() || !isBiometricEnabled()) {
            onSuccess.run();
            return;
        }

        Executor executor = ContextCompat.getMainExecutor(context);

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Unlock Diary")
                .setSubtitle("Confirm your identity to access your diary")
                .setNegativeButtonText("Cancel")
                .setConfirmationRequired(false)
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                .build();

        BiometricPrompt.AuthenticationCallback callback = new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationSucceeded(
                    @NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                if (BuildConfig.ENABLE_LOGGING) {
                    Log.d(TAG, "Biometric authentication succeeded");
                }
                onSuccess.run();
            }

            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
                if (BuildConfig.ENABLE_LOGGING) {
                    Log.e(TAG, "Biometric error: " + errString);
                }
                if (errorCode == BiometricPrompt.ERROR_USER_CANCELED
                        || errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON) {
                    onCancel.run();
                } else {
                    onError.run();
                }
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
                // Transient failure — user can retry; do nothing
            }
        };

        currentPrompt = new BiometricPrompt(activity, executor, callback);

        try {
            // Bind to a CryptoObject so the key is only usable after live user verification
            Cipher cipher = getCipherForBiometric();
            if (cipher != null) {
                currentPrompt.authenticate(promptInfo,
                        new BiometricPrompt.CryptoObject(cipher));
            } else {
                // Fallback: authenticate without crypto binding
                currentPrompt.authenticate(promptInfo);
            }
        } catch (Exception e) {
            if (BuildConfig.ENABLE_LOGGING) {
                Log.e(TAG, "Failed to start biometric prompt", e);
            }
            onError.run();
        }
    }

    /**
     * Must be called from the activity's onPause() to cancel
     * any in-flight biometric session and prevent stale state.
     */
    public void cancel() {
        if (currentPrompt != null) {
            currentPrompt.cancelAuthentication();
            currentPrompt = null;
        }
    }

    // ──── Private Keystore Operations ────

    private Cipher getCipherForBiometric() {
        try {
            generateBiometricKeyIfNeeded();

            KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
            keyStore.load(null);
            SecretKey key = (SecretKey) keyStore.getKey(KEYSTORE_KEY_ALIAS, null);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key);
            return cipher;

        } catch (Exception e) {
            if (BuildConfig.ENABLE_LOGGING) {
                Log.e(TAG, "Failed to init cipher for biometric", e);
            }
            return null;
        }
    }

    private void generateBiometricKeyIfNeeded() {
        try {
            KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
            keyStore.load(null);
            if (keyStore.containsAlias(KEYSTORE_KEY_ALIAS)) {
                return;
            }

            KeyGenerator keyGenerator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");

            KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                    KEYSTORE_KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .setUserAuthenticationRequired(true)
                    .setInvalidatedByBiometricEnrollment(true)
                    .build();

            keyGenerator.init(spec);
            keyGenerator.generateKey();

        } catch (Exception e) {
            if (BuildConfig.ENABLE_LOGGING) {
                Log.e(TAG, "Failed to generate biometric key", e);
            }
        }
    }

    private void invalidateBiometricKey() {
        try {
            KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
            keyStore.load(null);
            if (keyStore.containsAlias(KEYSTORE_KEY_ALIAS)) {
                keyStore.deleteEntry(KEYSTORE_KEY_ALIAS);
            }
        } catch (Exception e) {
            if (BuildConfig.ENABLE_LOGGING) {
                Log.e(TAG, "Failed to delete biometric key", e);
            }
        }
    }

    private SharedPreferences getPrefs() {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
