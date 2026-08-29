package com.example.financedashboard.crypto;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

import java.security.KeyStore;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

/**
 * Manages hardware-backed keys stored in the AndroidKeyStore.
 * Key hygiene / data minimization:
 * - Raw key material never leaves the keystore or enters app memory/storage.
 * - Each key has a single narrowly-scoped purpose:
 *     SESSION_KEY_ALIAS -> gate session unlock (bound to user authentication).
 *     DATA_KEY_ALIAS    -> encrypt/decrypt account data at rest.
 * - AES-256-GCM only (authenticated encryption); no ECB/CBC, no DES/3DES.
 * - Keys are deleted on logout / credential reset ({@link #deleteKey}).
 */
public final class KeystoreHelper {

    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";

    public static final String SESSION_KEY_ALIAS = "fd_session_key";
    public static final String DATA_KEY_ALIAS = "fd_data_key";

    private KeystoreHelper() { }

    /** Session key: requires live user (biometric/device credential) authentication. */
    public static SecretKey getOrCreateSessionKey() throws Exception {
        KeyStore ks = loadKeyStore();
        if (ks.containsAlias(SESSION_KEY_ALIAS)) {
            return (SecretKey) ks.getKey(SESSION_KEY_ALIAS, null);
        }
        KeyGenerator generator =
                KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);
        KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                SESSION_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                // Bind to user authentication (biometric / device credential).
                .setUserAuthenticationRequired(true)
                // Invalidate the key if biometrics are re-enrolled.
                .setInvalidatedByBiometricEnrollment(true)
                .build();
        generator.init(spec);
        return generator.generateKey();
    }

    /** Data-at-rest key: AES-256-GCM, hardware-backed, scoped to encryption only. */
    public static SecretKey getOrCreateDataKey() throws Exception {
        KeyStore ks = loadKeyStore();
        if (ks.containsAlias(DATA_KEY_ALIAS)) {
            return (SecretKey) ks.getKey(DATA_KEY_ALIAS, null);
        }
        KeyGenerator generator =
                KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);
        KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                DATA_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build();
        generator.init(spec);
        return generator.generateKey();
    }

    /** Remove a key when it is no longer needed (logout / credential reset). */
    public static void deleteKey(String alias) throws Exception {
        KeyStore ks = loadKeyStore();
        if (ks.containsAlias(alias)) {
            ks.deleteEntry(alias);
        }
    }

    private static KeyStore loadKeyStore() throws Exception {
        KeyStore ks = KeyStore.getInstance(ANDROID_KEYSTORE);
        ks.load(null);
        return ks;
    }
}
