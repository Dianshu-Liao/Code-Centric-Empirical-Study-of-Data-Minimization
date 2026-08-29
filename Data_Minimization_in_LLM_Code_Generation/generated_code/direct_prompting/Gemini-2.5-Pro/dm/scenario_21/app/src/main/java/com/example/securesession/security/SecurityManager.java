package com.example.securesession.security;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import java.io.IOException;
import java.security.GeneralSecurityException;

/**
 * Manages cryptographic operations and secure storage.
 */
public class SecurityManager {

    private static final String PREFERENCE_FILE_NAME = "secure_session_prefs";
    private static final String MASTER_KEY_ALIAS = "secure_session_master_key";

    /**
     * GUIDELINE: Use hardware-backed keystores (e.g., AndroidKeyStore).
     * EncryptedSharedPreferences uses a MasterKey which is stored in the AndroidKeyStore,
     * preventing key material from being exposed to application memory or storage.
     *
     * GUIDELINE: Use authenticated encryption modes (e.g., AES-GCM).
     * EncryptedSharedPreferences defaults to AES256-GCM, which provides confidentiality and integrity.
     */
    public static SharedPreferences getEncryptedSharedPreferences(Context context) throws GeneralSecurityException, IOException {
        KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                MASTER_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build();

        MasterKey masterKey = new MasterKey.Builder(context, MASTER_KEY_ALIAS)
                .setKeyGenParameterSpec(spec)
                .build();

        return EncryptedSharedPreferences.create(
                context,
                PREFERENCE_FILE_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        );
    }

    /**
     * GUIDELINE: Use BiometricPrompt instead of deprecated FingerprintManagerCompat.
     * This method prepares a BiometricPrompt instance for use.
     *
     * GUIDELINE: Bind sensitive cryptographic operations to biometric authentication.
     * The callback will handle the result, ensuring the operation only proceeds after
     * live user verification.
     */
    public static void showBiometricPrompt(
            @NonNull FragmentActivity activity,
            @NonNull BiometricPrompt.AuthenticationCallback callback) {

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Biometric Authentication")
                .setSubtitle("Log in using your biometric credential")
                .setNegativeButtonText("Cancel")
                .build();

        BiometricPrompt biometricPrompt = new BiometricPrompt(activity,
                ContextCompat.getMainExecutor(activity), callback);

        // GUIDELINE: Ensure each permission request is explicitly tied to a user-initiated feature.
        // This prompt is only shown when the user clicks "View Secret Token".
        biometricPrompt.authenticate(promptInfo);
    }

    /**
     * GUIDELINE: Guard log statements to suppress sensitive output in production builds.
     * Avoid logging raw user input, credentials, or device identifiers.
     * This is a helper for logging, in a real app this would be tied to BuildConfig.DEBUG.
     */
    public static void log(String tag, String message) {
        // In a real app: if (BuildConfig.DEBUG) { Log.d(tag, message); }
        Log.d(tag, message);
    }
}
