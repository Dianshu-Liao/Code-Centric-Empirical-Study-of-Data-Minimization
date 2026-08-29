package com.example.taskmanager.crypto;

import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Central cryptography for at-rest protection.
 *
 * Compliance highlights:
 *  - Keys live only in the hardware-backed AndroidKeyStore; key material is
 *    never exposed to app memory/storage and is never hardcoded.
 *  - Uses authenticated encryption (AES-256-GCM); no ECB/CBC/DES/3DES.
 *  - Two narrowly scoped keys: one for data-at-rest (task notes) and one that
 *    is bound to biometric authentication for the app-lock. Keys are not reused
 *    across purposes.
 *  - deleteAllKeys() invalidates keys on logout / credential reset.
 */
public final class CryptoManager {

    private static final String KEYSTORE = "AndroidKeyStore";
    private static final String DATA_KEY_ALIAS = "task_manager_data_key";
    private static final String BIOMETRIC_KEY_ALIAS = "task_manager_biometric_key";

    private static final String TRANSFORMATION =
            KeyProperties.KEY_ALGORITHM_AES + "/"
                    + KeyProperties.BLOCK_MODE_GCM + "/"
                    + KeyProperties.ENCRYPTION_PADDING_NONE;

    private static final int GCM_TAG_BITS = 128;
    private static final int IV_LENGTH = 12; // 96-bit nonce for GCM

    // ------------------------------------------------------------------
    // Data-at-rest key (encrypts task notes stored in SQLite)
    // ------------------------------------------------------------------

    public String encrypt(String plaintext) throws Exception {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateDataKey());
        byte[] iv = cipher.getIV();
        byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
        ByteBuffer buffer = ByteBuffer.allocate(iv.length + ciphertext.length);
        buffer.put(iv);
        buffer.put(ciphertext);
        return Base64.encodeToString(buffer.array(), Base64.NO_WRAP);
    }

    public String decrypt(String stored) throws Exception {
        byte[] all = Base64.decode(stored, Base64.NO_WRAP);
        byte[] iv = Arrays.copyOfRange(all, 0, IV_LENGTH);
        byte[] ciphertext = Arrays.copyOfRange(all, IV_LENGTH, all.length);
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateDataKey(),
                new GCMParameterSpec(GCM_TAG_BITS, iv));
        return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
    }

    private SecretKey getOrCreateDataKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance(KEYSTORE);
        keyStore.load(null);
        if (keyStore.containsAlias(DATA_KEY_ALIAS)) {
            return ((KeyStore.SecretKeyEntry) keyStore.getEntry(DATA_KEY_ALIAS, null))
                    .getSecretKey();
        }
        KeyGenerator generator =
                KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE);
        generator.init(new KeyGenParameterSpec.Builder(
                DATA_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build());
        return generator.generateKey();
    }

    // ------------------------------------------------------------------
    // Biometric-bound key (used only by the app-lock CryptoObject)
    // ------------------------------------------------------------------

    /**
     * Returns a Cipher initialized with a key that can only be used after a
     * live biometric verification. Passed to BiometricPrompt via CryptoObject.
     */
    public Cipher getBiometricCipher() throws Exception {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateBiometricKey());
        return cipher;
    }

    private SecretKey getOrCreateBiometricKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance(KEYSTORE);
        keyStore.load(null);
        if (keyStore.containsAlias(BIOMETRIC_KEY_ALIAS)) {
            return ((KeyStore.SecretKeyEntry) keyStore.getEntry(BIOMETRIC_KEY_ALIAS, null))
                    .getSecretKey();
        }
        KeyGenParameterSpec.Builder builder = new KeyGenParameterSpec.Builder(
                BIOMETRIC_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setUserAuthenticationRequired(true)          // key usable only after auth
                .setInvalidatedByBiometricEnrollment(true);   // invalidate if biometrics change
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG);
        }
        KeyGenerator generator =
                KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE);
        generator.init(builder.build());
        return generator.generateKey();
    }

    // ------------------------------------------------------------------
    // Key lifecycle
    // ------------------------------------------------------------------

    /** Removes keys on logout / account deletion / credential reset. */
    public void deleteAllKeys() throws Exception {
        KeyStore keyStore = KeyStore.getInstance(KEYSTORE);
        keyStore.load(null);
        if (keyStore.containsAlias(DATA_KEY_ALIAS)) {
            keyStore.deleteEntry(DATA_KEY_ALIAS);
        }
        if (keyStore.containsAlias(BIOMETRIC_KEY_ALIAS)) {
            keyStore.deleteEntry(BIOMETRIC_KEY_ALIAS);
        }
    }
}
