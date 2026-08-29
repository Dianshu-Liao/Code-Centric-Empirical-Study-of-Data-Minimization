package com.example.profilesync.data;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import android.util.Log;

import com.example.profilesync.BuildConfig;

import java.io.IOException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.NoSuchProviderException;
import java.security.UnrecoverableEntryException;
import java.security.cert.CertificateException;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * GUIDELINE COMPLIANCE:
 * - Use hardware-backed keystores (AndroidKeyStore) to prevent key material exposure.
 * - Avoid storing cryptographic keys in application-accessible storage.
 * - Assign each key a narrowly scoped purpose (here, "profile_key").
 * - Use authenticated encryption modes (AES-GCM) for confidentiality and integrity.
 * - Avoid deprecated algorithms (DES) and insecure modes (ECB).
 */
public class CryptographyManager {

    private static final String TAG = "CryptographyManager";
    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "user_profile_key";
    private static final String TRANSFORMATION = KeyProperties.KEY_ALGORITHM_AES + "/" +
            KeyProperties.BLOCK_MODE_GCM + "/" +
            KeyProperties.ENCRYPTION_PADDING_NONE;
    private static final int GCM_TAG_LENGTH = 128; // in bits

    private KeyStore keyStore;

    public CryptographyManager() {
        try {
            keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);
        } catch (KeyStoreException | CertificateException | NoSuchAlgorithmException | IOException e) {
            throw new RuntimeException("Failed to initialize KeyStore", e);
        }
    }

    private SecretKey getOrCreateSecretKey() throws Exception {
        if (!keyStore.containsAlias(KEY_ALIAS)) {
            final KeyGenerator keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);
            final KeyGenParameterSpec keyGenParameterSpec = new KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256) // AES-256
                    .build();
            keyGenerator.init(keyGenParameterSpec);
            return keyGenerator.generateKey();
        } else {
            KeyStore.SecretKeyEntry secretKeyEntry = (KeyStore.SecretKeyEntry) keyStore.getEntry(KEY_ALIAS, null);
            return secretKeyEntry.getSecretKey();
        }
    }

    public EncryptedData encrypt(String plaintext) {
        try {
            SecretKey secretKey = getOrCreateSecretKey();
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);
            byte[] ciphertext = cipher.doFinal(plaintext.getBytes());
            byte[] iv = cipher.getIV();
            return new EncryptedData(
                    Base64.encodeToString(ciphertext, Base64.DEFAULT),
                    Base64.encodeToString(iv, Base64.DEFAULT)
            );
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Encryption failed", e);
            }
            return null;
        }
    }

    public String decrypt(EncryptedData encryptedData) {
        try {
            SecretKey secretKey = getOrCreateSecretKey();
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            byte[] iv = Base64.decode(encryptedData.getIvBase64(), Base64.DEFAULT);
            GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, spec);
            byte[] ciphertext = Base64.decode(encryptedData.getCiphertextBase64(), Base64.DEFAULT);
            byte[] decryptedBytes = cipher.doFinal(ciphertext);
            return new String(decryptedBytes);
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Decryption failed", e);
            }
            return null;
        }
    }

    /**
     * GUIDELINE COMPLIANCE:
     * - Remove or invalidate keys when they are no longer needed (e.g., on logout).
     */
    public void deleteSecretKey() {
        try {
            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS);
            }
        } catch (KeyStoreException e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Failed to delete secret key", e);
            }
        }
    }

    public static class EncryptedData {
        private final String ciphertextBase64;
        private final String ivBase64;

        EncryptedData(String ciphertextBase64, String ivBase64) {
            this.ciphertextBase64 = ciphertextBase64;
            this.ivBase64 = ivBase64;
        }

        public String getCiphertextBase64() {
            return ciphertextBase64;
        }

        public String getIvBase64() {
            return ivBase64;
        }
    }
}
