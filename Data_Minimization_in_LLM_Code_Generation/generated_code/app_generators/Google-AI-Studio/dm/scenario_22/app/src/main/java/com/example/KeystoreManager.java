package com.example;

import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import android.util.Log;

import androidx.biometric.BiometricPrompt;

import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Manages cryptographic operations adhering to Data Minimization & Compliance Guidelines:
 * - Uses AndroidKeyStore for hardware-backed secret key storage.
 * - Uses AES-256 in GCM mode (authenticated encryption) instead of unauthenticated modes.
 * - Binds cryptographic operations to live user authentication via CryptoObject.
 * - Suppresses logging of sensitive credentials or keys.
 */
public class KeystoreManager {

    private static final String TAG = "KeystoreManager";
    private static final String KEYSTORE_PROVIDER = "AndroidKeyStore";
    private static final String KEY_ALIAS = "BiometricPrivateNotesKey_v1";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH = 128;

    private static KeystoreManager instance;

    private KeystoreManager() {}

    public static synchronized KeystoreManager getInstance() {
        if (instance == null) {
            instance = new KeystoreManager();
        }
        return instance;
    }

    /**
     * Retrieves or generates the hardware-backed secret key bound to user authentication.
     */
    public SecretKey getOrCreateSecretKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
        keyStore.load(null);

        if (keyStore.containsAlias(KEY_ALIAS)) {
            return (SecretKey) keyStore.getKey(KEY_ALIAS, null);
        }

        KeyGenerator keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER);

        KeyGenParameterSpec.Builder builder = new KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setUserAuthenticationRequired(true);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG);
        } else {
            // For older API levels, fallback to standard user authentication validity
            builder.setUserAuthenticationValidityDurationSeconds(-1); // Requires auth for every use
        }

        keyGenerator.init(builder.build());
        return keyGenerator.generateKey();
    }

    /**
     * Prepares an encryption cipher and wraps it in a BiometricPrompt.CryptoObject.
     */
    public BiometricPrompt.CryptoObject getInitializedCryptoObjectForEncryption() throws Exception {
        SecretKey secretKey = getOrCreateSecretKey();
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, secretKey);
        return new BiometricPrompt.CryptoObject(cipher);
    }

    /**
     * Prepares a decryption cipher with the specified IV and wraps it in a BiometricPrompt.CryptoObject.
     */
    public BiometricPrompt.CryptoObject getInitializedCryptoObjectForDecryption(byte[] iv) throws Exception {
        SecretKey secretKey = getOrCreateSecretKey();
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
        cipher.init(Cipher.DECRYPT_MODE, secretKey, spec);
        return new BiometricPrompt.CryptoObject(cipher);
    }

    /**
     * Encrypts plaintext bytes using authenticated cipher from BiometricPrompt.CryptoObject.
     */
    public EncryptedData encrypt(String plainText, Cipher cipher) throws Exception {
        if (cipher == null) {
            throw new IllegalArgumentException("Cipher must be initialized via CryptoObject");
        }
        byte[] cipherText = cipher.doFinal(plainText.getBytes("UTF-8"));
        byte[] iv = cipher.getIV();
        return new EncryptedData(cipherText, iv);
    }

    /**
     * Decrypts ciphertext bytes using authenticated cipher from BiometricPrompt.CryptoObject.
     */
    public String decrypt(byte[] cipherText, Cipher cipher) throws Exception {
        if (cipher == null) {
            throw new IllegalArgumentException("Cipher must be initialized via CryptoObject");
        }
        byte[] plainTextBytes = cipher.doFinal(cipherText);
        return new String(plainTextBytes, "UTF-8");
    }

    /**
     * Container holding ciphertext and initialization vector (IV).
     */
    public static class EncryptedData {
        private final byte[] cipherText;
        private final byte[] iv;

        public EncryptedData(byte[] cipherText, byte[] iv) {
            this.cipherText = cipherText;
            this.iv = iv;
        }

        public byte[] getCipherText() {
            return cipherText;
        }

        public byte[] getIv() {
            return iv;
        }

        public String getCipherTextBase64() {
            return Base64.encodeToString(cipherText, Base64.NO_WRAP);
        }

        public String getIvBase64() {
            return Base64.encodeToString(iv, Base64.NO_WRAP);
        }
    }

    /**
     * Securely invalidates key material if reset is requested.
     */
    public void deleteKey() {
        try {
            KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
            keyStore.load(null);
            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS);
            }
        } catch (Exception e) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error deleting key entry from AndroidKeyStore", e);
            }
        }
    }
}
