package com.example.privatenotes;

import android.content.Context;

import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

public final class BiometricAuthUtil {

    private BiometricAuthUtil() {}

    // Strong biometrics; allow device credential fallback for accessibility.
    public static final int AUTHENTICATORS =
            androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
                    | androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL;

    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "private_notes_aes_gcm_key_v1";

    public static java.util.concurrent.Executor getMainExecutor(Context context) {
        return ContextCompat.getMainExecutor(context);
    }

    public static BiometricPrompt.PromptInfo buildPromptInfo(Context context) {
        return new BiometricPrompt.PromptInfo.Builder()
                .setTitle(context.getString(R.string.auth_title))
                .setSubtitle(context.getString(R.string.auth_subtitle))
                .setAllowedAuthenticators(AUTHENTICATORS)
                .build();
    }

    public static BiometricPrompt.CryptoObject createCryptoObjectForAuth() {
        try {
            ensureKey();
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            SecretKey key = getKey();
            // For auth binding: init cipher; actual encryption uses EncryptedSharedPreferences.
            cipher.init(Cipher.ENCRYPT_MODE, key);
            return new BiometricPrompt.CryptoObject(cipher);
        } catch (Exception e) {
            // If crypto object fails, BiometricPrompt can still run without it,
            // but requirement asks to bind crypto ops; rethrow as runtime.
            throw new RuntimeException(e);
        }
    }

    private static void ensureKey() throws Exception {
        KeyStore ks = KeyStore.getInstance(ANDROID_KEYSTORE);
        ks.load(null);
        if (ks.containsAlias(KEY_ALIAS)) return;

        KeyGenerator keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);

        KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                // Bind key usage to user authentication.
                .setUserAuthenticationRequired(true)
                // Require auth for every use (0 seconds).
                .setUserAuthenticationValidityDurationSeconds(0)
                .build();

        keyGenerator.init(spec);
        keyGenerator.generateKey();
    }

    private static SecretKey getKey() throws Exception {
        KeyStore ks = KeyStore.getInstance(ANDROID_KEYSTORE);
        ks.load(null);
        return ((SecretKey) ks.getKey(KEY_ALIAS, null));
    }
}
