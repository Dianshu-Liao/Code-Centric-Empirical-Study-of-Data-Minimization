package com.example.profilesync.security;

import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

import java.security.GeneralSecurityException;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Manages a single AES-256-GCM key stored in the hardware-backed AndroidKeyStore.
 *
 * Compliance highlights:
 *  - Authenticated encryption (AES/GCM) — confidentiality + integrity. No CBC/ECB, no DES/3DES.
 *  - Key material lives only in AndroidKeyStore; it is never exposed to app memory or storage
 *    and is never hardcoded.
 *  - The key is bound to user authentication ({@code setUserAuthenticationRequired(true)}), so it
 *    is only usable inside a live BiometricPrompt CryptoObject session.
 *  - The key has a single, narrowly scoped purpose (encrypt/decrypt of the local profile record)
 *    and is not reused for other functionality.
 *  - {@link #deleteKey()} invalidates the key on logout / credential reset.
 */
public final class CryptoManager {

    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "profile_aes_gcm_key_v1";
    private static final String TRANSFORMATION =
            KeyProperties.KEY_ALGORITHM_AES + "/"
                    + KeyProperties.BLOCK_MODE_GCM + "/"
                    + KeyProperties.ENCRYPTION_PADDING_NONE;
    private static final int GCM_TAG_LENGTH_BITS = 128;
    private static final int KEY_SIZE_BITS = 256;

    /** Creates the key on first use. No-op if it already exists. */
    public void ensureKey() throws GeneralSecurityException {
        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);
            if (keyStore.containsAlias(KEY_ALIAS)) {
                return;
            }

            KeyGenerator generator =
                    KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);

            KeyGenParameterSpec.Builder builder = new KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(KEY_SIZE_BITS)
                    // Every use must be preceded by a fresh biometric authentication.
                    .setUserAuthenticationRequired(true)
                    // Keystore generates a random IV per encryption (no IV reuse).
                    .setRandomizedEncryptionRequired(true);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                // Invalidate the key if biometrics are re-enrolled (anti-tamper).
                builder.setInvalidatedByBiometricEnrollment(true);
            }

            generator.init(builder.build());
            generator.generateKey();
        } catch (GeneralSecurityException e) {
            throw e;
        } catch (Exception e) {
            throw new GeneralSecurityException("Unable to create AndroidKeyStore key", e);
        }
    }

    /**
     * Returns an ENCRYPT-mode cipher to be wrapped in a BiometricPrompt.CryptoObject.
     * The GCM IV becomes available via {@link Cipher#getIV()} after a successful doFinal().
     */
    public Cipher newEncryptCipher() throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, loadKey());
        return cipher;
    }

    /**
     * Returns a DECRYPT-mode cipher bound to the stored per-record IV, to be wrapped in a
     * BiometricPrompt.CryptoObject.
     */
    public Cipher newDecryptCipher(byte[] iv) throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, loadKey(), new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
        return cipher;
    }

    /** Removes the key so previously encrypted data becomes permanently unreadable. */
    public void deleteKey() throws GeneralSecurityException {
        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);
            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS);
            }
        } catch (Exception e) {
            throw new GeneralSecurityException("Unable to delete AndroidKeyStore key", e);
        }
    }

    private SecretKey loadKey() throws GeneralSecurityException {
        try {
            KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);
            SecretKey key = (SecretKey) keyStore.getKey(KEY_ALIAS, null);
            if (key == null) {
                throw new GeneralSecurityException("Encryption key not initialized");
            }
            return key;
        } catch (GeneralSecurityException e) {
            throw e;
        } catch (Exception e) {
            throw new GeneralSecurityException("Unable to load AndroidKeyStore key", e);
        }
    }
}
