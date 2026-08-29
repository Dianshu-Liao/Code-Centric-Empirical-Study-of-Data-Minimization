package com.example.securecodestore.security;

import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Log;

import com.example.securecodestore.BuildConfig;

import java.io.IOException;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.NoSuchProviderException;
import java.security.UnrecoverableKeyException;
import java.security.cert.CertificateException;
import java.util.Objects;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.KeyGenerator;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public class CryptoManager {

    private static final String KEY_ALIAS = "verification_code_key";
    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String TRANSFORMATION = KeyProperties.KEY_ALGORITHM_AES + "/" + KeyProperties.BLOCK_MODE_GCM + "/" + KeyProperties.ENCRYPTION_PADDING_NONE;
    private static final int GCM_TAG_LENGTH = 128;

    private KeyStore keyStore;

    public CryptoManager() {
        try {
            keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
            keyStore.load(null);
        } catch (KeyStoreException | CertificateException | NoSuchAlgorithmException | IOException e) {
            // Logging: Guard log statements to suppress sensitive output in production.
            if (BuildConfig.DEBUG) {
                Log.e("CryptoManager", "Failed to initialize KeyStore", e);
            }
            // In a real app, handle this failure gracefully.
            throw new RuntimeException("Failed to initialize KeyStore", e);
        }
    }

    /**
     * Cryptography: Use hardware-backed keystores (AndroidKeyStore).
     * This method gets or creates a secret key within the AndroidKeyStore,
     * preventing key material from being exposed to application memory.
     */
    private SecretKey getOrCreateSecretKey() throws NoSuchProviderException, NoSuchAlgorithmException, InvalidAlgorithmParameterException, KeyStoreException {
        if (!keyStore.containsAlias(KEY_ALIAS)) {
            final KeyGenerator keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);

            final KeyGenParameterSpec.Builder builder = new KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    // Cryptography: Bind sensitive keys to user authentication.
                    .setUserAuthenticationRequired(true);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                // Invalidate key if new biometrics are enrolled
                builder.setInvalidatedByBiometricEnrollment(true);
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                // Auth validity duration. 0 means auth is required for every use.
                builder.setUserAuthenticationValidityDurationSeconds(0);
            }

            keyGenerator.init(builder.build());
            keyGenerator.generateKey();
        }

        try {
            return (SecretKey) keyStore.getKey(KEY_ALIAS, null);
        } catch (KeyStoreException | NoSuchAlgorithmException | UnrecoverableKeyException e) {
            // This should not happen if the key was just created.
            throw new RuntimeException("Failed to get key from KeyStore", e);
        }
    }

    public Cipher getCipherForEncryption() {
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey());
            return cipher;
        } catch (Exception e) {
            throw new RuntimeException("Failed to get cipher for encryption", e);
        }
    }

    public Cipher getCipherForDecryption(byte[] iv) {
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            GCMParameterSpec spec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), spec);
            return cipher;
        } catch (Exception e) {
            throw new RuntimeException("Failed to get cipher for decryption", e);
        }
    }

    public EncryptedData encrypt(String plaintext, Cipher cipher) {
        try {
            byte[] encryptedBytes = cipher.doFinal(plaintext.getBytes());
            return new EncryptedData(encryptedBytes, cipher.getIV());
        } catch (IllegalBlockSizeException | BadPaddingException e) {
            throw new RuntimeException("Encryption failed", e);
        }
    }

    public String decrypt(byte[] ciphertext, Cipher cipher) {
        try {
            byte[] decryptedBytes = cipher.doFinal(ciphertext);
            return new String(decryptedBytes);
        } catch (IllegalBlockSizeException | BadPaddingException e) {
            throw new RuntimeException("Decryption failed", e);
        }
    }

    public static class EncryptedData {
        public final byte[] ciphertext;
        public final byte[] iv;

        EncryptedData(byte[] ciphertext, byte[] iv) {
            this.ciphertext = ciphertext;
            this.iv = iv;
        }
    }
}
