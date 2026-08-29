package com.example.otpvault.crypto;

import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.KeyStoreException;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Handles all cryptographic operations for the vault.
 *
 * Compliance notes (data minimization / key management):
 * <ul>
 *     <li>Keys live in the hardware-backed {@code AndroidKeyStore}; raw key material
 *         is never exposed to application memory or storage and is never hardcoded.</li>
 *     <li>Uses authenticated encryption (AES-256-GCM). Weak algorithms/modes
 *         (DES/3DES/ECB/CBC) are never used.</li>
 *     <li>The key is bound to user authentication (biometric / strong auth) and is
 *         only usable inside a {@code CryptoObject} session, i.e. after a live
 *         verification callback.</li>
 *     <li>The key has a single narrowly-scoped purpose: encrypt/decrypt OTP records.</li>
 *     <li>{@link #deleteKey()} invalidates the key on logout / credential reset.</li>
 * </ul>
 */
public final class CryptoManager {

    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "otp_vault_record_key";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH_BITS = 128;
    private static final int KEY_SIZE_BITS = 256;

    private final KeyStore keyStore;

    public CryptoManager() throws GeneralSecurityException, IOException {
        keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
        keyStore.load(null);
    }

    private SecretKey getOrCreateKey() throws GeneralSecurityException {
        if (keyStore.containsAlias(KEY_ALIAS)) {
            SecretKey existing = (SecretKey) keyStore.getKey(KEY_ALIAS, null);
            if (existing != null) {
                return existing;
            }
        }

        KeyGenerator keyGenerator =
                KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);

        KeyGenParameterSpec.Builder builder = new KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_SIZE_BITS)
                // Every use of the key must be authorized by a fresh authentication.
                .setUserAuthenticationRequired(true)
                .setRandomizedEncryptionRequired(true);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // 0 second validity => authentication required for every single operation,
            // enforced through a CryptoObject-bound BiometricPrompt.
            builder.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG);
        } else {
            //noinspection deprecation
            builder.setUserAuthenticationValidityDurationSeconds(-1);
        }

        keyGenerator.init(builder.build());
        return keyGenerator.generateKey();
    }

    /**
     * Returns a Cipher initialized for encryption. It must be wrapped in a
     * {@code BiometricPrompt.CryptoObject} and only used after the auth callback.
     */
    public Cipher createEncryptCipher() throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey());
        return cipher;
    }

    /**
     * Returns a Cipher initialized for decryption with the record's stored IV.
     * It must be wrapped in a {@code BiometricPrompt.CryptoObject}.
     */
    public Cipher createDecryptCipher(byte[] iv) throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(),
                new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
        return cipher;
    }

    /** Removes the key so previously stored ciphertext becomes permanently unusable. */
    public void deleteKey() throws KeyStoreException {
        if (keyStore.containsAlias(KEY_ALIAS)) {
            keyStore.deleteEntry(KEY_ALIAS);
        }
    }
}
