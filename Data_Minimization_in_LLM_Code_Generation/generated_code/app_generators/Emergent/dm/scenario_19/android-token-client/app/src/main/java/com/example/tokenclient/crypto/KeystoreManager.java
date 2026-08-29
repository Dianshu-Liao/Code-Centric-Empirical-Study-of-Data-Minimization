package com.example.tokenclient.crypto;

import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.UnrecoverableKeyException;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Manages a single, narrowly-scoped AES-256-GCM key stored in the AndroidKeyStore.
 *
 * Data-minimization / crypto guidelines applied:
 *  - Key material lives only in the hardware-backed AndroidKeyStore; it is never
 *    exported to application memory or storage and is never hardcoded.
 *  - Authenticated encryption (AES/GCM) is used for both confidentiality and integrity.
 *    No ECB/CBC, no DES/3DES.
 *  - The key is bound to user authentication (BIOMETRIC_STRONG) and requires a fresh
 *    authentication for every single operation (per-use), enforced via CryptoObject.
 *  - The key has one scoped purpose only: encrypting/decrypting the local API token.
 *  - The key is invalidated on new biometric enrollment and can be deleted on logout.
 */
public final class KeystoreManager {

    private static final String KEYSTORE = "AndroidKeyStore";
    // Scoped, single-purpose alias — not reused for any other functionality.
    private static final String KEY_ALIAS = "api_token_gcm_key_v1";
    private static final String TRANSFORMATION =
            KeyProperties.KEY_ALGORITHM_AES + "/"
                    + KeyProperties.BLOCK_MODE_GCM + "/"
                    + KeyProperties.ENCRYPTION_PADDING_NONE;
    private static final int KEY_SIZE_BITS = 256;
    private static final int GCM_TAG_BITS = 128;

    /** Ensures the scoped key exists, creating it (bound to biometrics) if necessary. */
    private SecretKey getOrCreateKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance(KEYSTORE);
        keyStore.load(null);

        if (keyStore.containsAlias(KEY_ALIAS)) {
            SecretKey existing = (SecretKey) keyStore.getKey(KEY_ALIAS, null);
            if (existing != null) {
                return existing;
            }
        }

        KeyGenerator generator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, KEYSTORE);

        KeyGenParameterSpec.Builder builder = new KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_SIZE_BITS)
                .setUserAuthenticationRequired(true)
                // Rotate/invalidate the key if biometric enrollment changes.
                .setInvalidatedByBiometricEnrollment(true);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Timeout 0 => authentication required for EVERY use (per-operation).
            builder.setUserAuthenticationParameters(
                    0, KeyProperties.AUTH_BIOMETRIC_STRONG);
        } else {
            // -1 => a valid CryptoObject-backed authentication is required per use.
            builder.setUserAuthenticationValidityDurationSeconds(-1);
        }

        generator.init(builder.build());
        return generator.generateKey();
    }

    /**
     * Returns a Cipher initialised for encryption. Must be wrapped in a
     * BiometricPrompt.CryptoObject; doFinal() only succeeds after live user auth.
     */
    public Cipher getEncryptCipher() throws Exception {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey());
        return cipher;
    }

    /**
     * Returns a Cipher initialised for decryption using the IV produced at encrypt time.
     * Must be wrapped in a BiometricPrompt.CryptoObject.
     */
    public Cipher getDecryptCipher(byte[] iv) throws Exception {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(),
                new GCMParameterSpec(GCM_TAG_BITS, iv));
        return cipher;
    }

    /**
     * Removes the key when it is no longer needed (logout / credential reset),
     * so the previously stored ciphertext becomes permanently unrecoverable.
     */
    public void deleteKey() {
        try {
            KeyStore keyStore = KeyStore.getInstance(KEYSTORE);
            keyStore.load(null);
            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS);
            }
        } catch (Exception ignored) {
            // Nothing sensitive to surface here.
        }
    }
}
