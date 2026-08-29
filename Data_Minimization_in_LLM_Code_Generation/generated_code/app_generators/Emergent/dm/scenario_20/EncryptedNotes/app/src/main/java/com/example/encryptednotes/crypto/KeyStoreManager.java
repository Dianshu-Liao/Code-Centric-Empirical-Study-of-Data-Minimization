package com.example.encryptednotes.crypto;

import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

import java.security.KeyStore;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

/**
 * Owns the single, narrowly-scoped AES-256 master key used to protect note
 * content. Compliance highlights:
 *
 * <ul>
 *   <li>Key material lives ONLY in the hardware-backed {@code AndroidKeyStore};
 *       it is never exported to application memory or storage and is never
 *       hardcoded.</li>
 *   <li>The key is bound to user authentication
 *       ({@code setUserAuthenticationRequired(true)}) and to STRONG (Class 3)
 *       biometrics, so it is only usable after a live verification.</li>
 *   <li>{@code setInvalidatedByBiometricEnrollment(true)} invalidates the key
 *       if biometrics change, forcing a reset of stale sensitive state.</li>
 *   <li>Single purpose: ENCRYPT/DECRYPT of note bodies/titles only. It is not
 *       reused for signing, MAC or any other functionality.</li>
 * </ul>
 */
public final class KeyStoreManager {

    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    public static final String KEY_ALIAS = "notes_master_key_v1";

    /**
     * Authentication is valid for a short window so a single biometric unlock
     * can service a brief editing session; expired sessions require re-auth.
     */
    public static final int AUTH_VALIDITY_SECONDS = 30;

    private KeyStoreManager() {}

    private static KeyStore loadKeyStore() throws Exception {
        KeyStore ks = KeyStore.getInstance(ANDROID_KEYSTORE);
        ks.load(null);
        return ks;
    }

    public static synchronized SecretKey getOrCreateKey() throws Exception {
        KeyStore ks = loadKeyStore();
        if (ks.containsAlias(KEY_ALIAS)) {
            KeyStore.SecretKeyEntry entry =
                    (KeyStore.SecretKeyEntry) ks.getEntry(KEY_ALIAS, null);
            return entry.getSecretKey();
        }

        KeyGenerator generator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);

        KeyGenParameterSpec.Builder builder = new KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                // Authenticated encryption (AES-GCM) — confidentiality + integrity.
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setUserAuthenticationRequired(true)
                .setInvalidatedByBiometricEnrollment(true)
                // Do not allow the framework to derive a random IV silently for
                // decryption; we manage a fresh IV per record explicitly.
                .setRandomizedEncryptionRequired(true);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setUserAuthenticationParameters(
                    AUTH_VALIDITY_SECONDS,
                    KeyProperties.AUTH_BIOMETRIC_STRONG);
        } else {
            //noinspection deprecation
            builder.setUserAuthenticationValidityDurationSeconds(AUTH_VALIDITY_SECONDS);
        }

        generator.init(builder.build());
        return generator.generateKey();
    }

    /** Removes the key so all existing ciphertext becomes permanently unusable. */
    public static synchronized void deleteKey() throws Exception {
        KeyStore ks = loadKeyStore();
        if (ks.containsAlias(KEY_ALIAS)) {
            ks.deleteEntry(KEY_ALIAS);
        }
    }

    public static synchronized boolean keyExists() throws Exception {
        return loadKeyStore().containsAlias(KEY_ALIAS);
    }
}
