package com.example.privatenotes.crypto;

import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Manages the single, hardware-backed master key used to protect the notes
 * data-encryption-key (DEK).
 *
 * Compliance notes:
 *  - Key material lives ONLY in the {@code AndroidKeyStore}; it is never
 *    exported to application memory or storage.
 *  - The key is narrowly scoped: its sole purpose is to wrap/unwrap the DEK.
 *  - Authenticated encryption (AES-256-GCM) is enforced; no ECB/CBC, no
 *    DES/3DES.
 *  - {@code setUserAuthenticationRequired(true)} binds every use of the key to
 *    a live biometric verification. On API 30+ we require per-use auth
 *    ({@code AUTH_BIOMETRIC_STRONG}, Class 3) so the key can only be used via a
 *    {@link javax.crypto.Cipher} wrapped in a BiometricPrompt CryptoObject.
 *  - {@code setInvalidatedByBiometricEnrollment(true)} permanently invalidates
 *    the key if biometrics change, forcing a secure re-init.
 */
public final class CryptoManager {

    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "notes_master_key_v1";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_BITS = 128;

    private CryptoManager() {}

    private static KeyStore loadKeyStore() throws Exception {
        KeyStore ks = KeyStore.getInstance(ANDROID_KEYSTORE);
        ks.load(null);
        return ks;
    }

    private static SecretKey getOrCreateKey() throws Exception {
        KeyStore ks = loadKeyStore();
        if (ks.containsAlias(KEY_ALIAS)) {
            return (SecretKey) ks.getKey(KEY_ALIAS, null);
        }

        KeyGenerator generator =
                KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);

        KeyGenParameterSpec.Builder builder = new KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setUserAuthenticationRequired(true)
                .setInvalidatedByBiometricEnrollment(true);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // 0s validity => authentication required for EVERY use, which
            // mandates a CryptoObject-bound biometric prompt (Class 3 only).
            builder.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG);
        } else {
            // Pre-API 30 equivalent of "per-use" authentication.
            builder.setUserAuthenticationValidityDurationSeconds(-1);
        }

        generator.init(builder.build());
        return generator.generateKey();
    }

    /** Cipher in ENCRYPT mode - used once, inside a CryptoObject, to WRAP a new DEK. */
    public static Cipher newWrapCipher() throws Exception {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey());
        return cipher;
    }

    /** Cipher in DECRYPT mode - used once, inside a CryptoObject, to UNWRAP the DEK. */
    public static Cipher newUnwrapCipher(byte[] iv) throws Exception {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), new GCMParameterSpec(GCM_TAG_BITS, iv));
        return cipher;
    }

    /**
     * Removes and invalidates the master key. Called on vault reset / logout so
     * that keys are destroyed once no longer needed (any remaining ciphertext
     * becomes permanently undecryptable).
     */
    public static void deleteKey() throws Exception {
        KeyStore ks = loadKeyStore();
        if (ks.containsAlias(KEY_ALIAS)) {
            ks.deleteEntry(KEY_ALIAS);
        }
    }
}
